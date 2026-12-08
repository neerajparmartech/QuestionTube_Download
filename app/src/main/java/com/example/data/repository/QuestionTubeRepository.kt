package com.example.data.repository

import com.example.data.local.SessionStore
import com.example.data.remote.AuthSignInRequest
import com.example.data.remote.AuthSignUpRequest
import com.example.data.remote.ChatMessageDto
import com.example.data.remote.ChatMessageInsertDto
import com.example.data.remote.ProfileDto
import com.example.data.remote.ProfileUpsertDto
import com.example.data.remote.QuestionAnswerDto
import com.example.data.remote.QuestionAnswerInsertDto
import com.example.data.remote.QuestionCommentDto
import com.example.data.remote.QuestionCommentInsertDto
import com.example.data.remote.QuestionCountsPatchDto
import com.example.data.remote.QuestionDto
import com.example.data.remote.QuestionInsertDto
import com.example.data.remote.QuestionLikeDto
import com.example.data.remote.QuestionLikeInsertDto
import com.example.data.remote.RefreshTokenRequest
import com.example.data.remote.SupabaseApi
import com.example.data.remote.SupabaseClient
import com.example.data.remote.SupabaseConfig
import com.example.data.remote.UserFollowDto
import com.example.data.remote.UserFollowInsertDto
import com.example.data.remote.UserMetadataDto
import com.example.data.remote.WithdrawalRequestDto
import com.example.data.remote.WithdrawalRequestInsertDto
import com.example.domain.model.ChatMessage
import com.example.domain.model.CommunityUser
import com.example.domain.model.QuestionComment
import com.example.domain.model.QuestionItem
import com.example.domain.model.ThemePreference
import com.example.domain.model.UserSession
import com.example.domain.model.WithdrawalRequest
import com.example.domain.model.WithdrawalStatus
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.Response
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

data class FeedBundle(
    val questions: List<QuestionItem>,
    val communityUsers: List<CommunityUser>,
    val followersCount: Int,
    val followingCount: Int,
    val withdrawals: List<WithdrawalRequest> = emptyList(),
    val hasMoreQuestions: Boolean = false,
)

class QuestionTubeRepository(
    private val sessionStore: SessionStore,
    private val api: SupabaseApi = SupabaseClient.api,
) {
    private val refreshMutex = Mutex()
    val sessionFlow: Flow<UserSession?> = sessionStore.sessionFlow
    val themePreferenceFlow: Flow<ThemePreference> = sessionStore.themePreferenceFlow

    val isSupabaseConfigured: Boolean
        get() = SupabaseConfig.isConfigured

    suspend fun setThemePreference(preference: ThemePreference) {
        sessionStore.setThemePreference(preference)
    }

    suspend fun signUp(
        usernameOrEmail: String,
        password: String,
        confirmPassword: String,
    ): Result<UserSession> {
        if (!SupabaseConfig.isConfigured) {
            return Result.failure(IllegalStateException("Cloud configuration is missing. Add SUPABASE_URL and SUPABASE_ANON_KEY in AI Studio Secrets."))
        }

        val cleanedInput = usernameOrEmail.trim()
        val (email, username) = parseUsernameAndEmail(cleanedInput)
            ?: return Result.failure(IllegalArgumentException("Username must be 3–20 letters, numbers, or underscores (or a valid email)."))

        if (password.length < 6) {
            return Result.failure(IllegalArgumentException("Password must be at least 6 characters."))
        }
        if (password != confirmPassword) {
            return Result.failure(IllegalArgumentException("Passwords do not match."))
        }

        return runCatching {
            val response = api.signUp(
                AuthSignUpRequest(
                    email = email,
                    password = password,
                    data = UserMetadataDto(
                        username = username,
                        displayName = username,
                    ),
                ),
            )
            if (!response.isSuccessful) {
                val msg = SupabaseClient.parseErrorMessage(
                    response.errorBody()?.string(),
                    "Unable to create account (${response.code()}).",
                )
                throw IllegalStateException(msg)
            }

            val body = response.body() ?: throw IllegalStateException("Empty signup response from QuestionTube.")
            val accessToken = body.accessToken ?: body.session?.accessToken
            val refreshToken = body.refreshToken ?: body.session?.refreshToken.orEmpty()
            val user = body.user ?: body.session?.user

            if (accessToken.isNullOrBlank() || user == null) {
                throw IllegalStateException(
                    "Account created! Please check your email to confirm your account before logging in.",
                )
            }

            val session = UserSession(
                userId = user.id,
                email = user.email ?: email,
                username = user.userMetadata?.username ?: username,
                displayName = user.userMetadata?.displayName ?: username,
                bio = "Learning, sharing and growing every day",
                accessToken = accessToken,
                refreshToken = refreshToken,
            )

            // Best-effort profile row creation
            runCatching {
                api.upsertProfile(
                    authorization = "Bearer ${session.accessToken}",
                    profile = ProfileUpsertDto(
                        id = session.userId,
                        username = session.username,
                        displayName = session.displayName,
                        bio = session.bio,
                    ),
                )
            }

            sessionStore.saveSession(session)
            session
        }
    }

    suspend fun logIn(
        usernameOrEmail: String,
        password: String,
    ): Result<UserSession> {
        if (!SupabaseConfig.isConfigured) {
            return Result.failure(IllegalStateException("Cloud configuration is missing. Add SUPABASE_URL and SUPABASE_ANON_KEY in AI Studio Secrets."))
        }

        val cleanedInput = usernameOrEmail.trim()
        val (email, fallbackUsername) = parseUsernameAndEmail(cleanedInput)
            ?: return Result.failure(IllegalArgumentException("Enter a valid username (3–20 characters) or email."))

        if (password.isBlank()) {
            return Result.failure(IllegalArgumentException("Please enter your password."))
        }

        return runCatching {
            val response = api.signInWithPassword(
                AuthSignInRequest(email = email, password = password),
            )
            if (!response.isSuccessful) {
                val msg = SupabaseClient.parseErrorMessage(
                    response.errorBody()?.string(),
                    "Invalid login credentials.",
                )
                throw IllegalStateException(msg)
            }

            val authData = response.body() ?: throw IllegalStateException("Empty login response.")
            val accessToken = authData.accessToken
                ?: throw IllegalStateException("Missing access token in login response.")
            val user = authData.user
                ?: throw IllegalStateException("Missing user info in login response.")

            val metaUsername = user.userMetadata?.username ?: fallbackUsername
            val metaDisplay = user.userMetadata?.displayName ?: metaUsername

            var displayName = metaDisplay
            var bio = "Learning, sharing and growing every day"
            var resolvedUsername = metaUsername

            // Ensure or fetch profile row
            runCatching {
                val profilesResp = api.getProfiles("Bearer $accessToken")
                if (profilesResp.isSuccessful) {
                    val mine = profilesResp.body()?.firstOrNull { it.id == user.id }
                    if (mine != null) {
                        resolvedUsername = mine.username?.takeIf { it.isNotBlank() } ?: resolvedUsername
                        displayName = mine.displayName?.takeIf { it.isNotBlank() } ?: displayName
                        bio = mine.bio?.takeIf { it.isNotBlank() } ?: bio
                    } else {
                        api.upsertProfile(
                            authorization = "Bearer $accessToken",
                            profile = ProfileUpsertDto(
                                id = user.id,
                                username = resolvedUsername,
                                displayName = displayName,
                                bio = bio,
                            ),
                        )
                    }
                }
            }

            val session = UserSession(
                userId = user.id,
                email = user.email ?: email,
                username = resolvedUsername,
                displayName = displayName,
                bio = bio,
                accessToken = accessToken,
                refreshToken = authData.refreshToken.orEmpty(),
            )
            sessionStore.saveSession(session)
            session
        }
    }

    suspend fun logOut() {
        val current = sessionStore.getSession()
        if (current != null && SupabaseConfig.isConfigured) {
            runCatching {
                api.logout("Bearer ${current.accessToken}")
            }
        }
        sessionStore.clearSession()
    }

    suspend fun fetchFeed(): Result<FeedBundle> {
        if (!SupabaseConfig.isConfigured) {
            return Result.failure(IllegalStateException("QuestionTube cloud keys are not configured."))
        }
        val session = sessionStore.getSession()
            ?: return Result.failure(IllegalStateException("Not signed in."))

        return runCatching {
            coroutineScope {
                val questionsDeferred = async {
                    val primaryResp = executeWithRefresh(session) { token ->
                        api.getQuestions("Bearer $token", order = "created_at.desc", limit = PAGE_SIZE, offset = 0)
                    }
                    if (primaryResp.code() == 400) {
                        executeWithRefresh(session) { token ->
                            api.getQuestions("Bearer $token", order = null, limit = PAGE_SIZE, offset = 0)
                        }
                    } else {
                        primaryResp
                    }
                }
                val profilesDeferred = async {
                    runCatching { executeWithRefresh(session) { token -> api.getProfiles("Bearer $token") } }.getOrNull()
                }
                val answersDeferred = async {
                    runCatching { executeWithRefresh(session) { token -> api.getQuestionAnswers("Bearer $token") } }.getOrNull()
                }
                val likesDeferred = async {
                    runCatching { executeWithRefresh(session) { token -> api.getQuestionLikes("Bearer $token") } }.getOrNull()
                }
                val commentsDeferred = async {
                    runCatching { executeWithRefresh(session) { token -> api.getQuestionComments("Bearer $token") } }.getOrNull()
                }
                val followsDeferred = async {
                    runCatching { executeWithRefresh(session) { token -> api.getFollows("Bearer $token") } }.getOrNull()
                }
                val withdrawalsDeferred = async {
                    runCatching {
                        executeWithRefresh(session) { token ->
                            api.getWithdrawalRequests("Bearer $token", userIdFilter = "eq.${session.userId}")
                        }
                    }.getOrNull()
                }

                val questionsResp = questionsDeferred.await()
                if (!questionsResp.isSuccessful) {
                    val rawErr = questionsResp.errorBody()?.string()
                    val parsedMsg = SupabaseClient.parseErrorMessage(
                        rawErr,
                        "Could not load questions (HTTP ${questionsResp.code()}).",
                    )
                    val friendlyMsg = when {
                        parsedMsg.contains("permission denied", ignoreCase = true) || questionsResp.code() == 403 ->
                            "Database permissions need setup. Tap 'SQL Schema' below and run the script."
                        questionsResp.code() == 404 || parsedMsg.contains("schema cache", ignoreCase = true) ||
                            parsedMsg.contains("does not exist", ignoreCase = true) ->
                            "QuestionTube tables are not set up yet. Tap 'SQL Schema' below to create them."
                        questionsResp.code() == 401 ->
                            "Session expired (HTTP 401): $parsedMsg"
                        else -> "HTTP ${questionsResp.code()}: $parsedMsg"
                    }
                    throw IllegalStateException(friendlyMsg)
                }

                val questionsList: List<QuestionDto> = questionsResp.body().orEmpty()
                val profilesMap: Map<String, ProfileDto> = profilesDeferred.await()
                    ?.takeIf { it.isSuccessful }
                    ?.body()
                    .orEmpty()
                    .mapNotNull { profile -> profile.id?.let { id -> id to profile } }
                    .toMap()

                val answersByQuestion: Map<String, List<QuestionAnswerDto>> = answersDeferred.await()
                    ?.takeIf { it.isSuccessful }
                    ?.body()
                    .orEmpty()
                    .filter { !it.questionId.isNullOrBlank() }
                    .groupBy { it.questionId.orEmpty() }

                val likesByQuestion: Map<String, List<QuestionLikeDto>> = likesDeferred.await()
                    ?.takeIf { it.isSuccessful }
                    ?.body()
                    .orEmpty()
                    .filter { !it.questionId.isNullOrBlank() }
                    .groupBy { it.questionId.orEmpty() }

                val commentsByQuestion: Map<String, List<QuestionCommentDto>> = commentsDeferred.await()
                    ?.takeIf { it.isSuccessful }
                    ?.body()
                    .orEmpty()
                    .filter { !it.questionId.isNullOrBlank() }
                    .groupBy { it.questionId.orEmpty() }

                val allFollows: List<UserFollowDto> = followsDeferred.await()
                    ?.takeIf { it.isSuccessful }
                    ?.body()
                    .orEmpty()

                val latestSession = sessionStore.getSession() ?: session

                val followingIds = allFollows
                    .filter { it.followerId == latestSession.userId }
                    .mapNotNull { it.followingId }
                    .toSet()

                val followerIds = allFollows
                    .filter { it.followingId == latestSession.userId }
                    .mapNotNull { it.followerId }
                    .toSet()

                val questionItems = questionsList.mapNotNull { dto ->
                    val qId = dto.id?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    val qUserId = dto.userId.orEmpty()
                    val isOwner = qUserId.isNotBlank() && qUserId == latestSession.userId
                    val profile = profilesMap[qUserId]
                    val creatorName = when {
                        isOwner -> latestSession.displayName
                        !profile?.displayName.isNullOrBlank() -> profile.displayName.orEmpty()
                        !profile?.username.isNullOrBlank() -> profile.username.orEmpty()
                        qUserId.isBlank() -> "QuestionTube GK"
                        else -> "Community Creator"
                    }
                    val creatorUsername = when {
                        isOwner -> "@${latestSession.username}"
                        !profile?.username.isNullOrBlank() -> "@${profile.username}"
                        qUserId.isNotBlank() -> "@creator_${qUserId.take(6)}"
                        else -> "@questiontube"
                    }

                    val answersForQ = answersByQuestion[qId].orEmpty()
                    val likesForQ = likesByQuestion[qId].orEmpty()
                    val commentsForQ = commentsByQuestion[qId].orEmpty()

                    val myAnswer = answersForQ.firstOrNull { it.userId == latestSession.userId }
                    val isLikedByMe = likesForQ.any { it.userId == latestSession.userId }

                    QuestionItem(
                        id = qId,
                        userId = qUserId,
                        creatorName = creatorName,
                        creatorUsername = creatorUsername,
                        category = dto.category?.takeIf { it.isNotBlank() } ?: "General",
                        timeAgo = formatRelativeTime(dto.createdAt),
                        question = dto.question?.takeIf { it.isNotBlank() } ?: "Untitled question",
                        options = listOf(
                            dto.optionA.orEmpty(),
                            dto.optionB.orEmpty(),
                            dto.optionC.orEmpty(),
                            dto.optionD.orEmpty(),
                        ),
                        correctIndex = (dto.correctOption ?: 0).coerceIn(0, 3),
                        explanation = dto.explanation?.takeIf { it.isNotBlank() } ?: "No explanation provided.",
                        likesCount = maxOf(dto.likesCount ?: 0, likesForQ.size),
                        answersCount = maxOf(dto.answersCount ?: 0, answersForQ.size),
                        isLikedByMe = isLikedByMe,
                        isFollowingCreator = qUserId.isNotBlank() && followingIds.contains(qUserId),
                        selectedOptionByMe = myAnswer?.selectedOption,
                        comments = commentsForQ.mapNotNull { c ->
                            val bodyText = c.body?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                            QuestionComment(
                                id = c.id?.takeIf { it.isNotBlank() } ?: "${qId}_${c.userId.orEmpty()}_${c.createdAt.orEmpty()}",
                                authorName = c.authorName?.takeIf { it.isNotBlank() } ?: "Member",
                                body = bodyText,
                                timeAgo = formatRelativeTime(c.createdAt),
                            )
                        },
                        isOwner = isOwner,
                    )
                }

                // Merge profiles + known IDs (from questions or follows) into CommunityUser list
                val allOtherUserIds = (
                    profilesMap.keys +
                        questionsList.mapNotNull { it.userId } +
                        followerIds +
                        followingIds
                    ).filter { it.isNotBlank() && it != latestSession.userId }.distinct()

                val communityUsers = allOtherUserIds.map { uid ->
                    val p = profilesMap[uid]
                    val uname = p?.username?.takeIf { it.isNotBlank() } ?: "creator_${uid.take(6)}"
                    val dname = p?.displayName?.takeIf { it.isNotBlank() } ?: uname
                    val ubio = p?.bio?.takeIf { it.isNotBlank() } ?: "QuestionTube community member"
                    CommunityUser(
                        userId = uid,
                        username = uname,
                        displayName = dname,
                        bio = ubio,
                        amIFollowing = followingIds.contains(uid),
                        isFollowingMe = followerIds.contains(uid),
                    )
                }.sortedBy { it.displayName.lowercase(Locale.US) }

                val withdrawalsList = withdrawalsDeferred.await()
                    ?.takeIf { it.isSuccessful }
                    ?.body()
                    .orEmpty()
                    .mapNotNull { mapWithdrawalDto(it) }

                FeedBundle(
                    questions = questionItems,
                    communityUsers = communityUsers,
                    followersCount = followerIds.size,
                    followingCount = followingIds.size,
                    withdrawals = withdrawalsList,
                    hasMoreQuestions = questionsList.size >= PAGE_SIZE,
                )
            }
        }
    }

    suspend fun fetchMoreQuestions(offset: Int): Result<Pair<List<QuestionItem>, Boolean>> {
        if (!SupabaseConfig.isConfigured) {
            return Result.failure(IllegalStateException("QuestionTube cloud keys are not configured."))
        }
        val session = sessionStore.getSession()
            ?: return Result.failure(IllegalStateException("Not signed in."))

        return runCatching {
            coroutineScope {
                val questionsDeferred = async {
                    val primaryResp = executeWithRefresh(session) { token ->
                        api.getQuestions("Bearer $token", order = "created_at.desc", limit = PAGE_SIZE, offset = offset)
                    }
                    if (primaryResp.code() == 400) {
                        executeWithRefresh(session) { token ->
                            api.getQuestions("Bearer $token", order = null, limit = PAGE_SIZE, offset = offset)
                        }
                    } else {
                        primaryResp
                    }
                }
                val profilesDeferred = async {
                    runCatching { executeWithRefresh(session) { token -> api.getProfiles("Bearer $token") } }.getOrNull()
                }
                val answersDeferred = async {
                    runCatching { executeWithRefresh(session) { token -> api.getQuestionAnswers("Bearer $token") } }.getOrNull()
                }
                val likesDeferred = async {
                    runCatching { executeWithRefresh(session) { token -> api.getQuestionLikes("Bearer $token") } }.getOrNull()
                }
                val commentsDeferred = async {
                    runCatching { executeWithRefresh(session) { token -> api.getQuestionComments("Bearer $token") } }.getOrNull()
                }
                val followsDeferred = async {
                    runCatching { executeWithRefresh(session) { token -> api.getFollows("Bearer $token") } }.getOrNull()
                }

                val questionsResp = questionsDeferred.await()
                if (!questionsResp.isSuccessful) {
                    throw IllegalStateException("Unable to load more questions (HTTP ${questionsResp.code()}).")
                }

                val questionsList = questionsResp.body().orEmpty()
                val profilesMap = profilesDeferred.await()?.takeIf { it.isSuccessful }?.body().orEmpty()
                    .mapNotNull { p -> p.id?.let { id -> id to p } }.toMap()
                val answersByQ = answersDeferred.await()?.takeIf { it.isSuccessful }?.body().orEmpty()
                    .filter { !it.questionId.isNullOrBlank() }.groupBy { it.questionId.orEmpty() }
                val likesByQ = likesDeferred.await()?.takeIf { it.isSuccessful }?.body().orEmpty()
                    .filter { !it.questionId.isNullOrBlank() }.groupBy { it.questionId.orEmpty() }
                val commentsByQ = commentsDeferred.await()?.takeIf { it.isSuccessful }?.body().orEmpty()
                    .filter { !it.questionId.isNullOrBlank() }.groupBy { it.questionId.orEmpty() }
                val allFollows = followsDeferred.await()?.takeIf { it.isSuccessful }?.body().orEmpty()
                val latestSession = sessionStore.getSession() ?: session
                val followingIds = allFollows.filter { it.followerId == latestSession.userId }.mapNotNull { it.followingId }.toSet()

                val items = questionsList.mapNotNull { dto ->
                    val qId = dto.id?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    val qUserId = dto.userId.orEmpty()
                    val isOwner = qUserId.isNotBlank() && qUserId == latestSession.userId
                    val profile = profilesMap[qUserId]
                    val creatorName = when {
                        isOwner -> latestSession.displayName
                        !profile?.displayName.isNullOrBlank() -> profile.displayName.orEmpty()
                        !profile?.username.isNullOrBlank() -> profile.username.orEmpty()
                        qUserId.isBlank() -> "QuestionTube GK"
                        else -> "Community Creator"
                    }
                    val creatorUsername = when {
                        isOwner -> "@${latestSession.username}"
                        !profile?.username.isNullOrBlank() -> "@${profile.username}"
                        qUserId.isNotBlank() -> "@creator_${qUserId.take(6)}"
                        else -> "@questiontube"
                    }
                    val answersForQ = answersByQ[qId].orEmpty()
                    val likesForQ = likesByQ[qId].orEmpty()
                    val commentsForQ = commentsByQ[qId].orEmpty()
                    QuestionItem(
                        id = qId,
                        userId = qUserId,
                        creatorName = creatorName,
                        creatorUsername = creatorUsername,
                        category = dto.category?.takeIf { it.isNotBlank() } ?: "General",
                        timeAgo = formatRelativeTime(dto.createdAt),
                        question = dto.question?.takeIf { it.isNotBlank() } ?: "Untitled question",
                        options = listOf(dto.optionA.orEmpty(), dto.optionB.orEmpty(), dto.optionC.orEmpty(), dto.optionD.orEmpty()),
                        correctIndex = (dto.correctOption ?: 0).coerceIn(0, 3),
                        explanation = dto.explanation?.takeIf { it.isNotBlank() } ?: "No explanation provided.",
                        likesCount = maxOf(dto.likesCount ?: 0, likesForQ.size),
                        answersCount = maxOf(dto.answersCount ?: 0, answersForQ.size),
                        isLikedByMe = likesForQ.any { it.userId == latestSession.userId },
                        isFollowingCreator = qUserId.isNotBlank() && followingIds.contains(qUserId),
                        selectedOptionByMe = answersForQ.firstOrNull { it.userId == latestSession.userId }?.selectedOption,
                        comments = commentsForQ.mapNotNull { c ->
                            val bodyText = c.body?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                            QuestionComment(
                                id = c.id?.takeIf { it.isNotBlank() } ?: "${qId}_${c.userId.orEmpty()}_${c.createdAt.orEmpty()}",
                                authorName = c.authorName?.takeIf { it.isNotBlank() } ?: "Member",
                                body = bodyText,
                                timeAgo = formatRelativeTime(c.createdAt),
                            )
                        },
                        isOwner = isOwner,
                    )
                }
                items to (questionsList.size >= PAGE_SIZE)
            }
        }
    }

    suspend fun submitWithdrawalRequest(
        upiId: String,
        amountInr: Double,
        followersCount: Int,
    ): Result<WithdrawalRequest> {
        val cleanUpi = upiId.trim()
        if (!UPI_REGEX.matches(cleanUpi)) {
            return Result.failure(IllegalArgumentException("Enter a valid UPI ID (e.g., name@upi)."))
        }
        val roundedAmount = (amountInr * 100.0).roundToInt() / 100.0
        if (roundedAmount < 200.0) {
            return Result.failure(IllegalArgumentException("Minimum ₹200.00 available balance is required to request payout."))
        }
        if (followersCount < MIN_WITHDRAW_FOLLOWERS) {
            return Result.failure(
                IllegalArgumentException("Minimum $MIN_WITHDRAW_FOLLOWERS followers required to request payout ($followersCount/$MIN_WITHDRAW_FOLLOWERS)."),
            )
        }
        val session = sessionStore.getSession()
            ?: return Result.failure(IllegalStateException("Please log in again."))

        return runCatching {
            val resp = executeWithRefresh(session) { token ->
                api.createWithdrawalRequest(
                    authorization = "Bearer $token",
                    request = WithdrawalRequestInsertDto(
                        userId = session.userId,
                        username = session.username,
                        upiId = cleanUpi,
                        amountInr = roundedAmount,
                        status = "pending",
                    ),
                )
            }
            if (!resp.isSuccessful) {
                val parsedMsg = SupabaseClient.parseErrorMessage(
                    resp.errorBody()?.string(),
                    "Unable to submit payout request (HTTP ${resp.code()}).",
                )
                val friendly = when {
                    resp.code() == 404 || parsedMsg.contains("does not exist", ignoreCase = true) ||
                        parsedMsg.contains("schema cache", ignoreCase = true) ->
                        "Payout table is not set up yet. Open Profile → Database setup guide and run the SQL script."
                    resp.code() == 403 || parsedMsg.contains("row-level security", ignoreCase = true) ->
                        "Withdrawal requires at least 50 followers and ₹200.00 available balance."
                    else -> parsedMsg
                }
                throw IllegalStateException(friendly)
            }
            val created = resp.body()?.firstOrNull()
            WithdrawalRequest(
                id = created?.id?.takeIf { it.isNotBlank() } ?: "wd_${System.currentTimeMillis()}",
                upiId = created?.upiId ?: cleanUpi,
                amountInr = created?.amountInr ?: roundedAmount,
                status = parseWithdrawalStatus(created?.status),
                adminNote = created?.adminNote,
                timeAgo = "Just now",
            )
        }
    }

    private fun mapWithdrawalDto(dto: WithdrawalRequestDto): WithdrawalRequest? {
        val id = dto.id?.takeIf { it.isNotBlank() } ?: return null
        val upi = dto.upiId?.takeIf { it.isNotBlank() } ?: return null
        val amt = dto.amountInr ?: return null
        return WithdrawalRequest(
            id = id,
            upiId = upi,
            amountInr = amt,
            status = parseWithdrawalStatus(dto.status),
            adminNote = dto.adminNote?.takeIf { it.isNotBlank() },
            timeAgo = formatRelativeTime(dto.createdAt),
        )
    }

    private fun parseWithdrawalStatus(raw: String?): WithdrawalStatus {
        return when (raw?.trim()?.lowercase(Locale.US)) {
            "paid" -> WithdrawalStatus.PAID
            "rejected" -> WithdrawalStatus.REJECTED
            else -> WithdrawalStatus.PENDING
        }
    }

    suspend fun toggleFollow(targetUserId: String, currentlyFollowing: Boolean): Result<Boolean> {
        val session = sessionStore.getSession()
            ?: return Result.failure(IllegalStateException("Please log in again."))
        if (targetUserId.isBlank() || targetUserId == session.userId) {
            return Result.failure(IllegalArgumentException("Cannot follow yourself."))
        }

        return runCatching {
            val nextFollowing = !currentlyFollowing
            val resp = if (nextFollowing) {
                executeWithRefresh(session) { token ->
                    api.followUser(
                        authorization = "Bearer $token",
                        follow = UserFollowInsertDto(
                            followerId = session.userId,
                            followingId = targetUserId,
                        ),
                    )
                }
            } else {
                executeWithRefresh(session) { token ->
                    api.unfollowUser(
                        authorization = "Bearer $token",
                        followerIdFilter = "eq.${session.userId}",
                        followingIdFilter = "eq.$targetUserId",
                    )
                }
            }
            if (!resp.isSuccessful) {
                val msg = SupabaseClient.parseErrorMessage(
                    resp.errorBody()?.string(),
                    "Unable to update follow status.",
                )
                throw IllegalStateException(msg)
            }
            nextFollowing
        }
    }

    suspend fun fetchChatMessages(): Result<List<ChatMessage>> {
        val session = sessionStore.getSession()
            ?: return Result.failure(IllegalStateException("Please log in again."))

        return runCatching {
            val resp = executeWithRefresh(session) { token ->
                api.getChatMessages("Bearer $token")
            }
            if (!resp.isSuccessful) {
                val parsedMsg = SupabaseClient.parseErrorMessage(
                    resp.errorBody()?.string(),
                    "Could not load messages (HTTP ${resp.code()}).",
                )
                val friendly = if (resp.code() == 404 || parsedMsg.contains("does not exist", ignoreCase = true) ||
                    parsedMsg.contains("schema cache", ignoreCase = true)
                ) {
                    "Chat table is not set up yet. Open Profile → Database setup guide and run the SQL script."
                } else {
                    parsedMsg
                }
                throw IllegalStateException(friendly)
            }

            val latestSession = sessionStore.getSession() ?: session
            resp.body().orEmpty().mapNotNull { dto: ChatMessageDto ->
                val bodyText = dto.body?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val senderId = dto.senderId.orEmpty()
                ChatMessage(
                    id = dto.id?.takeIf { it.isNotBlank() } ?: "${senderId}_${dto.createdAt.orEmpty()}",
                    senderId = senderId,
                    recipientId = dto.recipientId?.takeIf { it.isNotBlank() },
                    senderName = dto.senderName?.takeIf { it.isNotBlank() } ?: "Member",
                    senderUsername = dto.senderUsername?.takeIf { it.isNotBlank() } ?: "user",
                    body = bodyText,
                    timeAgo = formatRelativeTime(dto.createdAt),
                    isMine = senderId == latestSession.userId,
                )
            }
        }
    }

    suspend fun sendChatMessage(recipientId: String?, body: String): Result<ChatMessage> {
        val cleanBody = body.trim().replace(Regex("\\s+"), " ")
        if (cleanBody.isBlank()) {
            return Result.failure(IllegalArgumentException("Message cannot be empty."))
        }
        val session = sessionStore.getSession()
            ?: return Result.failure(IllegalStateException("Please log in again."))

        return runCatching {
            val resp = executeWithRefresh(session) { token ->
                api.sendChatMessage(
                    authorization = "Bearer $token",
                    message = ChatMessageInsertDto(
                        senderId = session.userId,
                        recipientId = recipientId,
                        senderName = session.displayName,
                        senderUsername = session.username,
                        body = cleanBody,
                    ),
                )
            }
            if (!resp.isSuccessful) {
                val msg = SupabaseClient.parseErrorMessage(
                    resp.errorBody()?.string(),
                    "Unable to send message.",
                )
                throw IllegalStateException(msg)
            }
            val created = resp.body()?.firstOrNull()
            ChatMessage(
                id = created?.id?.takeIf { it.isNotBlank() } ?: "msg_${System.currentTimeMillis()}",
                senderId = session.userId,
                recipientId = recipientId,
                senderName = session.displayName,
                senderUsername = session.username,
                body = created?.body ?: cleanBody,
                timeAgo = "Just now",
                isMine = true,
            )
        }
    }

    suspend fun publishQuestion(
        questionText: String,
        explanationText: String,
        options: List<String>,
        correctIndex: Int,
        category: String,
    ): Result<QuestionItem> {
        val cleanQuestion = questionText.trim().replace(Regex("\\s+"), " ")
        val cleanExplanation = explanationText.trim().replace(Regex("\\s+"), " ")
        val cleanOptions = options.map { it.trim().replace(Regex("\\s+"), " ") }

        if (cleanQuestion.isBlank() || cleanExplanation.isBlank() || cleanOptions.size != 4 || cleanOptions.any { it.isBlank() }) {
            return Result.failure(IllegalArgumentException("Please enter the question, explanation, and all four options."))
        }
        if (correctIndex !in 0..3) {
            return Result.failure(IllegalArgumentException("Please pick a valid correct option (A–D)."))
        }

        val session = sessionStore.getSession()
            ?: return Result.failure(IllegalStateException("Please log in again."))

        return runCatching {
            val response = executeWithRefresh(session) { token ->
                api.createQuestion(
                    authorization = "Bearer $token",
                    question = QuestionInsertDto(
                        userId = session.userId,
                        question = cleanQuestion,
                        optionA = cleanOptions[0],
                        optionB = cleanOptions[1],
                        optionC = cleanOptions[2],
                        optionD = cleanOptions[3],
                        correctOption = correctIndex,
                        explanation = cleanExplanation,
                        category = category.ifBlank { "General" },
                    ),
                )
            }
            if (!response.isSuccessful) {
                val msg = SupabaseClient.parseErrorMessage(
                    response.errorBody()?.string(),
                    "Unable to publish question (${response.code()}).",
                )
                throw IllegalStateException(msg)
            }

            val created = response.body()?.firstOrNull()
                ?: throw IllegalStateException("Question saved, but response body was empty.")

            QuestionItem(
                id = created.id ?: "${System.currentTimeMillis()}",
                userId = created.userId ?: session.userId,
                creatorName = session.displayName,
                creatorUsername = "@${session.username}",
                category = created.category?.takeIf { it.isNotBlank() } ?: category,
                timeAgo = "Just now",
                question = created.question ?: cleanQuestion,
                options = listOf(
                    created.optionA ?: cleanOptions[0],
                    created.optionB ?: cleanOptions[1],
                    created.optionC ?: cleanOptions[2],
                    created.optionD ?: cleanOptions[3],
                ),
                correctIndex = (created.correctOption ?: correctIndex).coerceIn(0, 3),
                explanation = created.explanation ?: cleanExplanation,
                likesCount = 0,
                answersCount = 0,
                isLikedByMe = false,
                isFollowingCreator = false,
                selectedOptionByMe = null,
                comments = emptyList(),
                isOwner = true,
            )
        }
    }

    suspend fun submitAnswer(
        question: QuestionItem,
        selectedOption: Int,
    ): Result<Unit> {
        val session = sessionStore.getSession()
            ?: return Result.failure(IllegalStateException("Please log in again."))

        return runCatching {
            val isCorrect = selectedOption == question.correctIndex
            val resp = executeWithRefresh(session) { token ->
                api.submitAnswer(
                    authorization = "Bearer $token",
                    answer = QuestionAnswerInsertDto(
                        questionId = question.id,
                        userId = session.userId,
                        selectedOption = selectedOption,
                        isCorrect = isCorrect,
                    ),
                )
            }
            if (!resp.isSuccessful) {
                val msg = SupabaseClient.parseErrorMessage(
                    resp.errorBody()?.string(),
                    "Unable to record answer.",
                )
                throw IllegalStateException(msg)
            }
            runCatching {
                executeWithRefresh(session) { token ->
                    api.updateQuestionCounts(
                        authorization = "Bearer $token",
                        idFilter = "eq.${question.id}",
                        patch = QuestionCountsPatchDto(answersCount = question.answersCount + 1),
                    )
                }
            }
        }
    }

    suspend fun toggleLike(question: QuestionItem): Result<Boolean> {
        val session = sessionStore.getSession()
            ?: return Result.failure(IllegalStateException("Please log in again."))

        return runCatching {
            val nextLiked = !question.isLikedByMe
            val resp = if (nextLiked) {
                executeWithRefresh(session) { token ->
                    api.addLike(
                        authorization = "Bearer $token",
                        like = QuestionLikeInsertDto(
                            questionId = question.id,
                            userId = session.userId,
                        ),
                    )
                }
            } else {
                executeWithRefresh(session) { token ->
                    api.removeLike(
                        authorization = "Bearer $token",
                        questionIdFilter = "eq.${question.id}",
                        userIdFilter = "eq.${session.userId}",
                    )
                }
            }
            if (!resp.isSuccessful) {
                val msg = SupabaseClient.parseErrorMessage(
                    resp.errorBody()?.string(),
                    "Unable to update like.",
                )
                throw IllegalStateException(msg)
            }
            val nextCount = if (nextLiked) question.likesCount + 1 else maxOf(0, question.likesCount - 1)
            runCatching {
                executeWithRefresh(session) { token ->
                    api.updateQuestionCounts(
                        authorization = "Bearer $token",
                        idFilter = "eq.${question.id}",
                        patch = QuestionCountsPatchDto(likesCount = nextCount),
                    )
                }
            }
            nextLiked
        }
    }

    suspend fun addComment(
        questionId: String,
        body: String,
    ): Result<QuestionComment> {
        val cleanBody = body.trim().replace(Regex("\\s+"), " ")
        if (cleanBody.isBlank()) {
            return Result.failure(IllegalArgumentException("Comment cannot be empty."))
        }

        val session = sessionStore.getSession()
            ?: return Result.failure(IllegalStateException("Please log in again."))

        return runCatching {
            val resp = executeWithRefresh(session) { token ->
                api.addComment(
                    authorization = "Bearer $token",
                    comment = QuestionCommentInsertDto(
                        questionId = questionId,
                        userId = session.userId,
                        authorName = session.displayName,
                        body = cleanBody,
                    ),
                )
            }
            if (!resp.isSuccessful) {
                val msg = SupabaseClient.parseErrorMessage(
                    resp.errorBody()?.string(),
                    "Unable to post comment.",
                )
                throw IllegalStateException(msg)
            }
            val created = resp.body()?.firstOrNull()
            QuestionComment(
                id = created?.id?.ifBlank { "${questionId}_${System.currentTimeMillis()}" }
                    ?: "${questionId}_${System.currentTimeMillis()}",
                authorName = created?.authorName ?: session.displayName,
                body = created?.body ?: cleanBody,
                timeAgo = "Just now",
            )
        }
    }

    suspend fun deleteQuestion(questionId: String): Result<Unit> {
        val session = sessionStore.getSession()
            ?: return Result.failure(IllegalStateException("Please log in again."))

        return runCatching {
            val resp = executeWithRefresh(session) { token ->
                api.deleteQuestion(
                    authorization = "Bearer $token",
                    idFilter = "eq.$questionId",
                    userIdFilter = "eq.${session.userId}",
                )
            }
            if (!resp.isSuccessful) {
                val msg = SupabaseClient.parseErrorMessage(
                    resp.errorBody()?.string(),
                    "Unable to delete question.",
                )
                throw IllegalStateException(msg)
            }
        }
    }

    suspend fun updateProfile(displayName: String, bio: String): Result<UserSession> {
        val cleanName = displayName.trim().take(40)
        val cleanBio = bio.trim().take(160)
        if (cleanName.isBlank()) {
            return Result.failure(IllegalArgumentException("Display name cannot be empty."))
        }
        val session = sessionStore.getSession()
            ?: return Result.failure(IllegalStateException("Please log in again."))

        return runCatching {
            val resp = executeWithRefresh(session) { token ->
                api.upsertProfile(
                    authorization = "Bearer $token",
                    profile = ProfileUpsertDto(
                        id = session.userId,
                        username = session.username,
                        displayName = cleanName,
                        bio = cleanBio,
                    ),
                )
            }
            if (!resp.isSuccessful) {
                val msg = SupabaseClient.parseErrorMessage(
                    resp.errorBody()?.string(),
                    "Unable to update profile on QuestionTube.",
                )
                throw IllegalStateException(msg)
            }
            sessionStore.updateProfileDetails(cleanName, cleanBio)
            session.copy(displayName = cleanName, bio = cleanBio)
        }
    }

    private suspend fun <T> executeWithRefresh(
        initialSession: UserSession,
        block: suspend (String) -> Response<T>,
    ): Response<T> {
        val currentSession = sessionStore.getSession() ?: initialSession
        val firstResponse = block(currentSession.accessToken)
        if (firstResponse.code() != 401 || currentSession.refreshToken.isBlank()) {
            return firstResponse
        }

        val refreshedAccess = refreshMutex.withLock {
            val latest = sessionStore.getSession() ?: currentSession
            if (latest.accessToken != currentSession.accessToken) {
                return@withLock latest.accessToken
            }

            val refreshResp = runCatching {
                api.refreshToken(RefreshTokenRequest(latest.refreshToken))
            }.getOrNull()

            val refreshed = refreshResp?.takeIf { it.isSuccessful }?.body()
            val newAccess = refreshed?.accessToken
            if (newAccess.isNullOrBlank()) {
                sessionStore.clearSession()
                return@withLock null
            }

            val updatedSession = latest.copy(
                accessToken = newAccess,
                refreshToken = refreshed.refreshToken ?: latest.refreshToken,
            )
            sessionStore.saveSession(updatedSession)
            newAccess
        } ?: return firstResponse

        return block(refreshedAccess)
    }

    companion object {
        const val PAGE_SIZE = 100
        const val MIN_WITHDRAW_FOLLOWERS = 50
        private val USERNAME_REGEX = Regex("^[a-zA-Z0-9_]{3,20}$")
        private val EMAIL_REGEX = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
        private val UPI_REGEX = Regex("^[a-zA-Z0-9._-]{2,64}@[a-zA-Z0-9.-]{2,32}$")

        fun parseUsernameAndEmail(input: String): Pair<String, String>? {
            val trimmed = input.trim()
            if (trimmed.contains("@")) {
                if (!EMAIL_REGEX.matches(trimmed)) return null
                val prefix = trimmed.substringBefore("@").lowercase(Locale.US)
                    .replace(Regex("[^a-z0-9_]"), "_")
                    .take(20)
                    .ifBlank { "user" }
                return trimmed.lowercase(Locale.US) to prefix
            }
            if (!USERNAME_REGEX.matches(trimmed)) return null
            val lower = trimmed.lowercase(Locale.US)
            return "$lower@questiontube.app" to lower
        }

        fun formatRelativeTime(isoTimestamp: String?): String {
            if (isoTimestamp.isNullOrBlank()) return "Recently"
            val patterns = listOf(
                "yyyy-MM-dd'T'HH:mm:ss.SSSSSSXXX",
                "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
                "yyyy-MM-dd'T'HH:mm:ssXXX",
                "yyyy-MM-dd'T'HH:mm:ss.SSSSSS'Z'",
                "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
                "yyyy-MM-dd'T'HH:mm:ss'Z'",
            )
            var parsed: Date? = null
            for (pattern in patterns) {
                val sdf = SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                parsed = runCatching { sdf.parse(isoTimestamp) }.getOrNull()
                if (parsed != null) break
            }
            val date = parsed ?: return "Recently"
            val diffSeconds = ((System.currentTimeMillis() - date.time) / 1000L).coerceAtLeast(0L)
            return when {
                diffSeconds < 60L -> "Just now"
                diffSeconds < 3600L -> "${diffSeconds / 60L}m ago"
                diffSeconds < 86400L -> "${diffSeconds / 3600L}h ago"
                diffSeconds < 604800L -> "${diffSeconds / 86400L}d ago"
                else -> SimpleDateFormat("MMM d", Locale.US).format(date)
            }
        }
    }
}
