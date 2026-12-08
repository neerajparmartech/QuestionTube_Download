package com.example.domain.model

enum class MainTab {
    HOME,
    EXPLORE,
    CREATE,
    EARNINGS,
    PROFILE,
}

enum class ThemePreference {
    SYSTEM,
    LIGHT,
    DARK,
}

enum class ConnectionsTab {
    FOLLOWERS,
    FOLLOWING,
    PEOPLE,
}

data class UserSession(
    val userId: String,
    val email: String,
    val username: String,
    val displayName: String,
    val bio: String,
    val accessToken: String,
    val refreshToken: String,
)

data class CommunityUser(
    val userId: String,
    val username: String,
    val displayName: String,
    val bio: String,
    val amIFollowing: Boolean,
    val isFollowingMe: Boolean,
)

data class QuestionComment(
    val id: String,
    val authorName: String,
    val body: String,
    val timeAgo: String,
)

data class QuestionItem(
    val id: String,
    val userId: String,
    val creatorName: String,
    val creatorUsername: String,
    val category: String,
    val timeAgo: String,
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
    val likesCount: Int,
    val answersCount: Int,
    val isLikedByMe: Boolean,
    val isFollowingCreator: Boolean,
    val selectedOptionByMe: Int?,
    val comments: List<QuestionComment>,
    val isOwner: Boolean,
)

data class ChatMessage(
    val id: String,
    val senderId: String,
    val recipientId: String?,
    val senderName: String,
    val senderUsername: String,
    val body: String,
    val timeAgo: String,
    val isMine: Boolean,
)

enum class WithdrawalStatus {
    PENDING,
    PAID,
    REJECTED,
}

data class WithdrawalRequest(
    val id: String,
    val upiId: String,
    val amountInr: Double,
    val status: WithdrawalStatus,
    val adminNote: String?,
    val timeAgo: String,
)

data class ActivityNotification(
    val id: String,
    val title: String,
    val body: String,
    val timeAgo: String,
    val isHighlight: Boolean = false,
)

data class EarningsSummary(
    val totalInr: Double,
    val grossEarnedInr: Double,
    val pendingWithdrawalInr: Double,
    val totalPaidOutInr: Double,
    val creatorShareInr: Double,
    val solverShareInr: Double,
    val totalAnswersOnMyQuestions: Int,
    val myCorrectAnswers: Int,
    val followersCount: Int = 0,
    val minimumWithdrawInr: Double = 200.0,
    val minimumFollowers: Int = 50,
) {
    val progressToMinimum: Float
        get() = (totalInr / minimumWithdrawInr).toFloat().coerceIn(0f, 1f)

    val followersProgress: Float
        get() = (followersCount.toFloat() / minimumFollowers.toFloat()).coerceIn(0f, 1f)

    val hasMinimumBalance: Boolean
        get() = totalInr >= minimumWithdrawInr

    val hasMinimumFollowers: Boolean
        get() = followersCount >= minimumFollowers

    val canRequestWithdrawal: Boolean
        get() = hasMinimumBalance && hasMinimumFollowers
}
