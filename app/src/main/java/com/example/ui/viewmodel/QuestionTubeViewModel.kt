package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.SessionStore
import com.example.data.repository.QuestionTubeRepository
import com.example.domain.model.ActivityNotification
import com.example.domain.model.ChatMessage
import com.example.domain.model.CommunityUser
import com.example.domain.model.ConnectionsTab
import com.example.domain.model.EarningsSummary
import com.example.domain.model.MainTab
import com.example.domain.model.QuestionItem
import com.example.domain.model.ThemePreference
import com.example.domain.model.UserSession
import com.example.domain.model.WithdrawalRequest
import com.example.domain.model.WithdrawalStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AuthMode {
    LOGIN,
    SIGNUP,
}

sealed interface FeedUiState {
    data object Loading : FeedUiState
    data class Ready(val questions: List<QuestionItem>) : FeedUiState
    data class Error(val message: String, val cached: List<QuestionItem> = emptyList()) : FeedUiState
}

data class QuestionTubeUiState(
    val isSupabaseConfigured: Boolean = false,
    val authInitializing: Boolean = true,
    val session: UserSession? = null,
    val authMode: AuthMode = AuthMode.LOGIN,
    val authUsername: String = "",
    val authPassword: String = "",
    val authConfirmPassword: String = "",
    val authBusy: Boolean = false,
    val authError: String? = null,
    val currentTab: MainTab = MainTab.HOME,
    val selectedCategory: String = "All",
    val searchQuery: String = "",
    val feedState: FeedUiState = FeedUiState.Loading,
    val isRefreshing: Boolean = false,
    val hasMoreQuestions: Boolean = false,
    val isLoadingMore: Boolean = false,
    val expandedCommentQuestionId: String? = null,
    val commentDrafts: Map<String, String> = emptyMap(),
    val pendingLikeIds: Set<String> = emptySet(),
    val pendingAnswerIds: Set<String> = emptySet(),
    val pendingCommentIds: Set<String> = emptySet(),
    // Followers & Following
    val communityUsers: List<CommunityUser> = emptyList(),
    val followersCount: Int = 0,
    val followingCount: Int = 0,
    val pendingFollowUserIds: Set<String> = emptySet(),
    val showConnectionsSheet: Boolean = false,
    val connectionsTab: ConnectionsTab = ConnectionsTab.FOLLOWERS,
    // Chat
    val showChatScreen: Boolean = false,
    val isChatInboxView: Boolean = true,
    val activeChatPeerId: String? = null,
    val chatMessages: List<ChatMessage> = emptyList(),
    val chatLoading: Boolean = false,
    val chatError: String? = null,
    val chatDraft: String = "",
    val isSendingChat: Boolean = false,
    // Create screen form state
    val newQuestionText: String = "",
    val newExplanationText: String = "",
    val newOptions: List<String> = listOf("", "", "", ""),
    val newCorrectIndex: Int = 0,
    val newCategory: String = "Science",
    val isPublishing: Boolean = false,
    // Withdrawals (manual payout)
    val withdrawalRequests: List<WithdrawalRequest> = emptyList(),
    val upiInput: String = "",
    val isSubmittingWithdrawal: Boolean = false,
    val withdrawalError: String? = null,
    // Overlays / secondary screens
    val showNotificationsSheet: Boolean = false,
    val showSettingsSheet: Boolean = false,
    val showSqlSetupDialog: Boolean = false,
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val snackbarMessage: String? = null,
) {
    val allQuestions: List<QuestionItem>
        get() = when (feedState) {
            is FeedUiState.Ready -> feedState.questions
            is FeedUiState.Error -> feedState.cached
            FeedUiState.Loading -> emptyList()
        }

    val filteredHomeQuestions: List<QuestionItem>
        get() = allQuestions.filter {
            selectedCategory == "All" || it.category.equals(selectedCategory, ignoreCase = true)
        }

    val filteredExploreQuestions: List<QuestionItem>
        get() {
            val q = searchQuery.trim().lowercase()
            if (q.isEmpty()) return allQuestions
            return allQuestions.filter { item ->
                item.question.lowercase().contains(q) ||
                    item.category.lowercase().contains(q) ||
                    item.creatorName.lowercase().contains(q) ||
                    item.creatorUsername.lowercase().contains(q)
            }
        }

    val followersList: List<CommunityUser>
        get() = communityUsers.filter { it.isFollowingMe }

    val followingList: List<CommunityUser>
        get() = communityUsers.filter { it.amIFollowing }

    val activeThreadMessages: List<ChatMessage>
        get() {
            val myId = session?.userId.orEmpty()
            val peerId = activeChatPeerId
            return if (peerId == null) {
                chatMessages.filter { it.recipientId == null }
            } else {
                chatMessages.filter { msg ->
                    (msg.senderId == myId && msg.recipientId == peerId) ||
                        (msg.senderId == peerId && msg.recipientId == myId)
                }
            }
        }

    val myPublishedCount: Int
        get() = allQuestions.count { it.isOwner }

    val myAnsweredCount: Int
        get() = allQuestions.count { it.selectedOptionByMe != null }

    val myCorrectCount: Int
        get() = allQuestions.count { it.selectedOptionByMe != null && it.selectedOptionByMe == it.correctIndex }

    val myLikedCount: Int
        get() = allQuestions.count { it.isLikedByMe }

    val earningsSummary: EarningsSummary
        get() {
            val answersOnMine = allQuestions.filter { it.isOwner }.sumOf { it.answersCount }
            val creatorShare = answersOnMine * 0.50
            val solverShare = myCorrectCount * 0.25
            val grossEarned = creatorShare + solverShare
            val pendingWithdrawal = withdrawalRequests
                .filter { it.status == WithdrawalStatus.PENDING }
                .sumOf { it.amountInr }
            val totalPaidOut = withdrawalRequests
                .filter { it.status == WithdrawalStatus.PAID }
                .sumOf { it.amountInr }
            val available = (grossEarned - pendingWithdrawal - totalPaidOut).coerceAtLeast(0.0)
            return EarningsSummary(
                totalInr = available,
                grossEarnedInr = grossEarned,
                pendingWithdrawalInr = pendingWithdrawal,
                totalPaidOutInr = totalPaidOut,
                creatorShareInr = creatorShare,
                solverShareInr = solverShare,
                totalAnswersOnMyQuestions = answersOnMine,
                myCorrectAnswers = myCorrectCount,
                followersCount = maxOf(followersCount, followersList.size),
            )
        }

    val notifications: List<ActivityNotification>
        get() {
            val items = mutableListOf<ActivityNotification>()
            val currentSession = session
            if (currentSession != null) {
                items += ActivityNotification(
                    id = "welcome",
                    title = "Welcome, ${currentSession.displayName}!",
                    body = "Your QuestionTube profile (@${currentSession.username}) is live.",
                    timeAgo = "Active",
                    isHighlight = true,
                )
            }
            if (followersCount > 0) {
                items += ActivityNotification(
                    id = "followers",
                    title = "$followersCount follower${if (followersCount == 1) "" else "s"} on QuestionTube",
                    body = "Tap Followers on your Profile to view and chat with your community.",
                    timeAgo = "Community",
                )
            }
            if (myPublishedCount > 0) {
                val totalViews = allQuestions.filter { it.isOwner }.sumOf { it.answersCount }
                items += ActivityNotification(
                    id = "creator_stats",
                    title = "$myPublishedCount published question${if (myPublishedCount == 1) "" else "s"}",
                    body = "Your questions have received $totalViews total answers from the community.",
                    timeAgo = "Live",
                )
            } else {
                items += ActivityNotification(
                    id = "create_prompt",
                    title = "Publish your first question",
                    body = "Earn a 50% creator share when community members answer your quizzes.",
                    timeAgo = "Tip",
                )
            }
            if (myCorrectCount > 0) {
                items += ActivityNotification(
                    id = "accuracy",
                    title = "$myCorrectCount correct answer${if (myCorrectCount == 1) "" else "s"} recorded",
                    body = "Keep answering daily questions to grow your solver reward share.",
                    timeAgo = "Synced",
                )
            }
            return items
        }
}

class QuestionTubeViewModel(application: Application) : AndroidViewModel(application) {

    private val sessionStore = SessionStore(application.applicationContext)
    private val repository = QuestionTubeRepository(sessionStore)

    private val _uiState = MutableStateFlow(
        QuestionTubeUiState(isSupabaseConfigured = repository.isSupabaseConfigured),
    )
    val uiState: StateFlow<QuestionTubeUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.themePreferenceFlow.collectLatest { pref ->
                _uiState.update { it.copy(themePreference = pref) }
            }
        }
        viewModelScope.launch {
            repository.sessionFlow.collectLatest { session ->
                val previousUserId = _uiState.value.session?.userId
                _uiState.update {
                    it.copy(
                        authInitializing = false,
                        session = session,
                        authError = null,
                    )
                }
                if (session != null && session.userId != previousUserId) {
                    refreshFeed()
                } else if (session == null) {
                    _uiState.update {
                        it.copy(
                            feedState = FeedUiState.Loading,
                            currentTab = MainTab.HOME,
                            showNotificationsSheet = false,
                            showSettingsSheet = false,
                            showConnectionsSheet = false,
                            showChatScreen = false,
                            chatMessages = emptyList(),
                            withdrawalRequests = emptyList(),
                            upiInput = "",
                            withdrawalError = null,
                        )
                    }
                }
            }
        }
    }

    fun onAuthModeToggle() {
        _uiState.update {
            it.copy(
                authMode = if (it.authMode == AuthMode.LOGIN) AuthMode.SIGNUP else AuthMode.LOGIN,
                authError = null,
            )
        }
    }

    fun onAuthUsernameChanged(value: String) {
        _uiState.update { it.copy(authUsername = value, authError = null) }
    }

    fun onAuthPasswordChanged(value: String) {
        _uiState.update { it.copy(authPassword = value, authError = null) }
    }

    fun onAuthConfirmPasswordChanged(value: String) {
        _uiState.update { it.copy(authConfirmPassword = value, authError = null) }
    }

    fun submitAuth() {
        val state = _uiState.value
        if (state.authBusy) return
        _uiState.update { it.copy(authBusy = true, authError = null) }

        viewModelScope.launch {
            val result = if (state.authMode == AuthMode.SIGNUP) {
                repository.signUp(
                    usernameOrEmail = state.authUsername,
                    password = state.authPassword,
                    confirmPassword = state.authConfirmPassword,
                )
            } else {
                repository.logIn(
                    usernameOrEmail = state.authUsername,
                    password = state.authPassword,
                )
            }

            result.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            authBusy = false,
                            authPassword = "",
                            authConfirmPassword = "",
                            authError = null,
                            snackbarMessage = if (state.authMode == AuthMode.SIGNUP) {
                                "Welcome to QuestionTube!"
                            } else {
                                "Signed in to QuestionTube"
                            },
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            authBusy = false,
                            authError = err.message ?: "Authentication failed. Please try again.",
                        )
                    }
                },
            )
        }
    }

    fun logOut() {
        viewModelScope.launch {
            repository.logOut()
            _uiState.update {
                it.copy(
                    currentTab = MainTab.HOME,
                    showSettingsSheet = false,
                    showNotificationsSheet = false,
                    showConnectionsSheet = false,
                    showChatScreen = false,
                    snackbarMessage = "Signed out",
                )
            }
        }
    }

    fun selectTab(tab: MainTab) {
        _uiState.update { it.copy(currentTab = tab) }
    }

    fun selectCategory(category: String) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun refreshFeed(isPullRefresh: Boolean = false) {
        viewModelScope.launch {
            val existing = _uiState.value.allQuestions
            _uiState.update {
                it.copy(
                    isRefreshing = isPullRefresh,
                    feedState = if (!isPullRefresh && existing.isEmpty()) FeedUiState.Loading else it.feedState,
                )
            }
            repository.fetchFeed().fold(
                onSuccess = { bundle ->
                    _uiState.update {
                        it.copy(
                            isRefreshing = false,
                            feedState = FeedUiState.Ready(bundle.questions),
                            communityUsers = bundle.communityUsers,
                            followersCount = bundle.followersCount,
                            followingCount = bundle.followingCount,
                            withdrawalRequests = bundle.withdrawals,
                            hasMoreQuestions = bundle.hasMoreQuestions,
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isRefreshing = false,
                            feedState = FeedUiState.Error(
                                message = err.message ?: "Unable to connect to QuestionTube. Please try again.",
                                cached = existing,
                            ),
                        )
                    }
                },
            )
        }
    }

    fun loadMoreQuestions() {
        val state = _uiState.value
        if (state.isLoadingMore || !state.hasMoreQuestions) return
        val existing = state.allQuestions
        _uiState.update { it.copy(isLoadingMore = true) }

        viewModelScope.launch {
            repository.fetchMoreQuestions(existing.size).fold(
                onSuccess = { (moreItems, hasMore) ->
                    val existingIds = existing.map { it.id }.toSet()
                    val merged = existing + moreItems.filterNot { existingIds.contains(it.id) }
                    _uiState.update {
                        it.copy(
                            isLoadingMore = false,
                            hasMoreQuestions = hasMore,
                            feedState = FeedUiState.Ready(merged),
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoadingMore = false,
                            snackbarMessage = err.message ?: "Unable to load more questions.",
                        )
                    }
                },
            )
        }
    }

    fun answerQuestion(question: QuestionItem, selectedIndex: Int) {
        if (question.selectedOptionByMe != null) return
        if (_uiState.value.pendingAnswerIds.contains(question.id)) return

        val previousList = _uiState.value.allQuestions
        updateQuestionInState(question.id) { item ->
            item.copy(
                selectedOptionByMe = selectedIndex,
                answersCount = item.answersCount + 1,
            )
        }
        _uiState.update { it.copy(pendingAnswerIds = it.pendingAnswerIds + question.id) }

        viewModelScope.launch {
            repository.submitAnswer(question, selectedIndex).fold(
                onSuccess = {
                    _uiState.update { it.copy(pendingAnswerIds = it.pendingAnswerIds - question.id) }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            pendingAnswerIds = it.pendingAnswerIds - question.id,
                            feedState = FeedUiState.Ready(previousList),
                            snackbarMessage = err.message ?: "Failed to save your answer. Please try again.",
                        )
                    }
                },
            )
        }
    }

    fun toggleLike(question: QuestionItem) {
        if (_uiState.value.pendingLikeIds.contains(question.id)) return

        val previousList = _uiState.value.allQuestions
        val optimisticLiked = !question.isLikedByMe
        updateQuestionInState(question.id) { item ->
            item.copy(
                isLikedByMe = optimisticLiked,
                likesCount = if (optimisticLiked) item.likesCount + 1 else maxOf(0, item.likesCount - 1),
            )
        }
        _uiState.update { it.copy(pendingLikeIds = it.pendingLikeIds + question.id) }

        viewModelScope.launch {
            repository.toggleLike(question).fold(
                onSuccess = {
                    _uiState.update { it.copy(pendingLikeIds = it.pendingLikeIds - question.id) }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            pendingLikeIds = it.pendingLikeIds - question.id,
                            feedState = FeedUiState.Ready(previousList),
                            snackbarMessage = err.message ?: "Failed to update like.",
                        )
                    }
                },
            )
        }
    }

    fun toggleFollowUser(targetUserId: String, currentlyFollowing: Boolean) {
        if (targetUserId.isBlank()) return
        if (targetUserId == _uiState.value.session?.userId) return
        if (_uiState.value.pendingFollowUserIds.contains(targetUserId)) return

        val nextFollowing = !currentlyFollowing
        val prevUsers = _uiState.value.communityUsers
        val prevQuestions = _uiState.value.allQuestions
        val prevFollowingCount = _uiState.value.followingCount

        // Optimistic update across both feed cards and community list
        _uiState.update { state ->
            val updatedUsers = state.communityUsers.map { user ->
                if (user.userId == targetUserId) user.copy(amIFollowing = nextFollowing) else user
            }
            val updatedQuestions = state.allQuestions.map { q ->
                if (q.userId == targetUserId) q.copy(isFollowingCreator = nextFollowing) else q
            }
            val delta = if (nextFollowing) 1 else -1
            state.copy(
                communityUsers = updatedUsers,
                feedState = if (state.feedState is FeedUiState.Ready) FeedUiState.Ready(updatedQuestions) else state.feedState,
                followingCount = (state.followingCount + delta).coerceAtLeast(0),
                pendingFollowUserIds = state.pendingFollowUserIds + targetUserId,
            )
        }

        viewModelScope.launch {
            repository.toggleFollow(targetUserId, currentlyFollowing).fold(
                onSuccess = {
                    _uiState.update { it.copy(pendingFollowUserIds = it.pendingFollowUserIds - targetUserId) }
                },
                onFailure = { err ->
                    _uiState.update { state ->
                        state.copy(
                            communityUsers = prevUsers,
                            feedState = if (state.feedState is FeedUiState.Ready) FeedUiState.Ready(prevQuestions) else state.feedState,
                            followingCount = prevFollowingCount,
                            pendingFollowUserIds = state.pendingFollowUserIds - targetUserId,
                            snackbarMessage = err.message ?: "Could not update follow status.",
                        )
                    }
                },
            )
        }
    }

    fun openConnections(tab: ConnectionsTab) {
        _uiState.update { it.copy(showConnectionsSheet = true, connectionsTab = tab) }
    }

    fun selectConnectionsTab(tab: ConnectionsTab) {
        _uiState.update { it.copy(connectionsTab = tab) }
    }

    fun closeConnections() {
        _uiState.update { it.copy(showConnectionsSheet = false) }
    }

    // Chat actions
    fun openChatInbox() {
        _uiState.update {
            it.copy(
                showChatScreen = true,
                isChatInboxView = true,
                activeChatPeerId = null,
                showConnectionsSheet = false,
            )
        }
        refreshChat()
    }

    fun openCommunityChat() {
        _uiState.update {
            it.copy(
                showChatScreen = true,
                isChatInboxView = false,
                activeChatPeerId = null,
                showConnectionsSheet = false,
            )
        }
        refreshChat()
    }

    fun openDirectChat(peerUserId: String) {
        _uiState.update {
            it.copy(
                showChatScreen = true,
                isChatInboxView = false,
                activeChatPeerId = peerUserId,
                showConnectionsSheet = false,
            )
        }
        refreshChat()
    }

    fun backFromChatThread() {
        _uiState.update { it.copy(isChatInboxView = true, activeChatPeerId = null) }
    }

    fun closeChatScreen() {
        _uiState.update { it.copy(showChatScreen = false) }
    }

    fun onChatDraftChange(value: String) {
        _uiState.update { it.copy(chatDraft = value) }
    }

    fun refreshChat(silent: Boolean = false) {
        viewModelScope.launch {
            if (!silent && _uiState.value.chatMessages.isEmpty()) {
                _uiState.update { it.copy(chatLoading = true, chatError = null) }
            }
            repository.fetchChatMessages().fold(
                onSuccess = { messages ->
                    _uiState.update {
                        it.copy(
                            chatLoading = false,
                            chatError = null,
                            chatMessages = messages,
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            chatLoading = false,
                            chatError = err.message ?: "Unable to load messages.",
                        )
                    }
                },
            )
        }
    }

    fun sendChatMessage() {
        val state = _uiState.value
        val draft = state.chatDraft.trim()
        if (draft.isBlank() || state.isSendingChat) return

        _uiState.update { it.copy(isSendingChat = true) }
        viewModelScope.launch {
            repository.sendChatMessage(state.activeChatPeerId, draft).fold(
                onSuccess = { created ->
                    _uiState.update {
                        it.copy(
                            isSendingChat = false,
                            chatDraft = "",
                            chatMessages = it.chatMessages + created,
                            chatError = null,
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isSendingChat = false,
                            snackbarMessage = err.message ?: "Could not send message.",
                        )
                    }
                },
            )
        }
    }

    fun toggleCommentSection(questionId: String) {
        _uiState.update {
            it.copy(
                expandedCommentQuestionId = if (it.expandedCommentQuestionId == questionId) null else questionId,
            )
        }
    }

    fun onCommentDraftChanged(questionId: String, text: String) {
        _uiState.update {
            it.copy(commentDrafts = it.commentDrafts + (questionId to text))
        }
    }

    fun submitComment(questionId: String) {
        val draft = _uiState.value.commentDrafts[questionId].orEmpty().trim()
        if (draft.isBlank()) return
        if (_uiState.value.pendingCommentIds.contains(questionId)) return

        _uiState.update { it.copy(pendingCommentIds = it.pendingCommentIds + questionId) }
        viewModelScope.launch {
            repository.addComment(questionId, draft).fold(
                onSuccess = { comment ->
                    updateQuestionInState(questionId) { item ->
                        item.copy(comments = item.comments + comment)
                    }
                    _uiState.update {
                        it.copy(
                            pendingCommentIds = it.pendingCommentIds - questionId,
                            commentDrafts = it.commentDrafts + (questionId to ""),
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            pendingCommentIds = it.pendingCommentIds - questionId,
                            snackbarMessage = err.message ?: "Could not post comment.",
                        )
                    }
                },
            )
        }
    }

    fun deleteQuestion(questionId: String) {
        viewModelScope.launch {
            repository.deleteQuestion(questionId).fold(
                onSuccess = {
                    val remaining = _uiState.value.allQuestions.filterNot { it.id == questionId }
                    _uiState.update {
                        it.copy(
                            feedState = FeedUiState.Ready(remaining),
                            snackbarMessage = "Question deleted from QuestionTube",
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(snackbarMessage = err.message ?: "Unable to delete question.")
                    }
                },
            )
        }
    }

    // Create screen handlers
    fun onNewQuestionChanged(value: String) {
        _uiState.update { it.copy(newQuestionText = value) }
    }

    fun onNewExplanationChanged(value: String) {
        _uiState.update { it.copy(newExplanationText = value) }
    }

    fun onNewOptionChanged(index: Int, value: String) {
        _uiState.update { state ->
            val updated = state.newOptions.toMutableList()
            if (index in updated.indices) updated[index] = value
            state.copy(newOptions = updated)
        }
    }

    fun onNewCorrectIndexChanged(index: Int) {
        _uiState.update { it.copy(newCorrectIndex = index.coerceIn(0, 3)) }
    }

    fun onNewCategoryChanged(category: String) {
        _uiState.update { it.copy(newCategory = category) }
    }

    fun publishQuestion() {
        val state = _uiState.value
        if (state.isPublishing) return
        _uiState.update { it.copy(isPublishing = true) }

        viewModelScope.launch {
            repository.publishQuestion(
                questionText = state.newQuestionText,
                explanationText = state.newExplanationText,
                options = state.newOptions,
                correctIndex = state.newCorrectIndex,
                category = state.newCategory,
            ).fold(
                onSuccess = { created ->
                    val currentList = _uiState.value.allQuestions
                    _uiState.update {
                        it.copy(
                            isPublishing = false,
                            feedState = FeedUiState.Ready(listOf(created) + currentList),
                            newQuestionText = "",
                            newExplanationText = "",
                            newOptions = listOf("", "", "", ""),
                            newCorrectIndex = 0,
                            currentTab = MainTab.HOME,
                            selectedCategory = "All",
                            snackbarMessage = "Published to QuestionTube!",
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isPublishing = false,
                            snackbarMessage = err.message ?: "Unable to publish question.",
                        )
                    }
                },
            )
        }
    }

    fun updateProfile(displayName: String, bio: String) {
        viewModelScope.launch {
            repository.updateProfile(displayName, bio).fold(
                onSuccess = { updatedSession ->
                    _uiState.update { state ->
                        val updatedList = state.allQuestions.map { q ->
                            if (q.isOwner) q.copy(creatorName = updatedSession.displayName) else q
                        }
                        state.copy(
                            session = updatedSession,
                            feedState = if (state.feedState is FeedUiState.Ready) {
                                FeedUiState.Ready(updatedList)
                            } else {
                                state.feedState
                            },
                            showSettingsSheet = false,
                            snackbarMessage = "Profile updated on QuestionTube",
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(snackbarMessage = err.message ?: "Unable to update profile.")
                    }
                },
            )
        }
    }

    fun setThemePreference(preference: ThemePreference) {
        viewModelScope.launch {
            repository.setThemePreference(preference)
        }
    }

    fun setNotificationsVisible(visible: Boolean) {
        _uiState.update { it.copy(showNotificationsSheet = visible) }
    }

    fun setSettingsVisible(visible: Boolean) {
        _uiState.update { it.copy(showSettingsSheet = visible) }
    }

    fun setSqlSetupDialogVisible(visible: Boolean) {
        _uiState.update { it.copy(showSqlSetupDialog = visible) }
    }

    fun onUpiInputChanged(value: String) {
        _uiState.update { it.copy(upiInput = value, withdrawalError = null) }
    }

    fun submitWithdrawalRequest() {
        val state = _uiState.value
        if (state.isSubmittingWithdrawal) return
        val summary = state.earningsSummary
        if (!summary.hasMinimumBalance) {
            _uiState.update {
                it.copy(withdrawalError = "Minimum ₹200.00 available balance required to request payout.")
            }
            return
        }
        if (!summary.hasMinimumFollowers) {
            _uiState.update {
                it.copy(
                    withdrawalError = "Minimum ${summary.minimumFollowers} followers required to unlock payouts (${summary.followersCount}/${summary.minimumFollowers}).",
                )
            }
            return
        }

        _uiState.update { it.copy(isSubmittingWithdrawal = true, withdrawalError = null) }
        viewModelScope.launch {
            repository.submitWithdrawalRequest(state.upiInput, summary.totalInr, state.followersCount).fold(
                onSuccess = { created ->
                    _uiState.update {
                        it.copy(
                            isSubmittingWithdrawal = false,
                            upiInput = "",
                            withdrawalError = null,
                            withdrawalRequests = listOf(created) + it.withdrawalRequests,
                            snackbarMessage = "Payout request submitted! Your available balance is now ₹0.00 while we process it manually.",
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isSubmittingWithdrawal = false,
                            withdrawalError = err.message ?: "Unable to submit payout request.",
                        )
                    }
                },
            )
        }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    private fun updateQuestionInState(
        questionId: String,
        transform: (QuestionItem) -> QuestionItem,
    ) {
        _uiState.update { state ->
            val updated = state.allQuestions.map { if (it.id == questionId) transform(it) else it }
            state.copy(feedState = FeedUiState.Ready(updated))
        }
    }
}
