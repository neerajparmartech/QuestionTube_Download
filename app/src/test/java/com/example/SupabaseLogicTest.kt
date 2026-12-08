package com.example

import com.example.data.remote.ChatMessageDto
import com.example.data.remote.QuestionDto
import com.example.data.remote.SupabaseClient
import com.example.data.remote.UserFollowDto
import com.example.data.remote.WithdrawalRequestDto
import com.example.data.repository.QuestionTubeRepository
import com.example.domain.model.ChatMessage
import com.example.domain.model.CommunityUser
import com.example.domain.model.QuestionItem
import com.example.domain.model.UserSession
import com.example.domain.model.WithdrawalRequest
import com.example.domain.model.WithdrawalStatus
import com.example.ui.viewmodel.FeedUiState
import com.example.ui.viewmodel.QuestionTubeUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class SupabaseLogicTest {

    @Test
    fun `parseUsernameAndEmail accepts valid username and maps to synthetic email`() {
        val result = QuestionTubeRepository.parseUsernameAndEmail("Alex_Quiz99")
        assertNotNull(result)
        assertEquals("alex_quiz99@questiontube.app", result?.first)
        assertEquals("alex_quiz99", result?.second)
    }

    @Test
    fun `parseUsernameAndEmail accepts standard email`() {
        val result = QuestionTubeRepository.parseUsernameAndEmail("Reader@Example.com")
        assertNotNull(result)
        assertEquals("reader@example.com", result?.first)
        assertEquals("reader", result?.second)
    }

    @Test
    fun `parseUsernameAndEmail rejects short or invalid usernames`() {
        assertNull(QuestionTubeRepository.parseUsernameAndEmail("ab"))
        assertNull(QuestionTubeRepository.parseUsernameAndEmail("invalid user!"))
    }

    @Test
    fun `moshi adapter parses numeric bigint and uuid string question ids`() {
        val adapter = SupabaseClient.moshi.adapter(QuestionDto::class.java)
        val numericIdJson = """
            {
              "id": 42,
              "user_id": "user-uuid-123",
              "question": "Which planet is red?",
              "option_a": "Venus",
              "option_b": "Mars",
              "option_c": "Jupiter",
              "option_d": "Mercury",
              "correct_option": 1,
              "explanation": "Iron oxide on its surface.",
              "category": "Science"
            }
        """.trimIndent()

        val parsedNumeric = adapter.fromJson(numericIdJson)
        assertNotNull(parsedNumeric)
        assertEquals("42", parsedNumeric?.id)
        assertEquals(1, parsedNumeric?.correctOption)

        val uuidIdJson = numericIdJson.replace("\"id\": 42", "\"id\": \"9c2b1a00-1234-5678-9012-abcdef123456\"")
        val parsedUuid = adapter.fromJson(uuidIdJson)
        assertNotNull(parsedUuid)
        assertEquals("9c2b1a00-1234-5678-9012-abcdef123456", parsedUuid?.id)
    }

    @Test
    fun `moshi parses follow and chat message dtos`() {
        val followAdapter = SupabaseClient.moshi.adapter(UserFollowDto::class.java)
        val followDto = followAdapter.fromJson(
            """{"id": 7, "follower_id": "u1", "following_id": "u2"}""",
        )
        assertEquals("7", followDto?.id)
        assertEquals("u1", followDto?.followerId)
        assertEquals("u2", followDto?.followingId)

        val chatAdapter = SupabaseClient.moshi.adapter(ChatMessageDto::class.java)
        val loungeDto = chatAdapter.fromJson(
            """{"id": "m1", "sender_id": "u1", "recipient_id": null, "body": "Hello all!"}""",
        )
        assertEquals("m1", loungeDto?.id)
        assertNull(loungeDto?.recipientId)
        assertEquals("Hello all!", loungeDto?.body)
    }

    @Test
    fun `ui state filters followers, following, and active chat thread correctly`() {
        val session = UserSession("me", "me@questiontube.app", "me_user", "Me", "", "tok", "ref")
        val users = listOf(
            CommunityUser("u1", "alice", "Alice", "", amIFollowing = true, isFollowingMe = false),
            CommunityUser("u2", "bob", "Bob", "", amIFollowing = false, isFollowingMe = true),
            CommunityUser("u3", "cara", "Cara", "", amIFollowing = true, isFollowingMe = true),
        )
        val messages = listOf(
            ChatMessage("1", "u1", null, "Alice", "alice", "Community hi", "1m", false),
            ChatMessage("2", "me", "u1", "Me", "me_user", "Hey Alice", "1m", true),
            ChatMessage("3", "u2", "me", "Bob", "bob", "Hey from Bob", "1m", false),
        )

        val loungeState = QuestionTubeUiState(
            session = session,
            communityUsers = users,
            chatMessages = messages,
            activeChatPeerId = null,
        )
        assertEquals(2, loungeState.followersList.size)
        assertEquals(2, loungeState.followingList.size)
        assertEquals(1, loungeState.activeThreadMessages.size)
        assertEquals("Community hi", loungeState.activeThreadMessages.first().body)

        val dmState = loungeState.copy(activeChatPeerId = "u1")
        assertEquals(1, dmState.activeThreadMessages.size)
        assertEquals("Hey Alice", dmState.activeThreadMessages.first().body)
    }

    @Test
    fun `moshi parses withdrawal request dto and ui state resets balance to zero on pending or paid payout`() {
        val adapter = SupabaseClient.moshi.adapter(WithdrawalRequestDto::class.java)
        val dto = adapter.fromJson(
            """{"id": 9, "user_id": "me", "username": "me_user", "upi_id": "me@upi", "amount_inr": 250.0, "status": "paid", "admin_note": "UTR123"}""",
        )
        assertEquals("9", dto?.id)
        assertEquals("me@upi", dto?.upiId)
        assertEquals(250.0, dto?.amountInr ?: 0.0, 0.001)
        assertEquals("paid", dto?.status)

        val ownedQuestion = QuestionItem(
            id = "q1",
            userId = "me",
            creatorName = "Me",
            creatorUsername = "@me",
            category = "Science",
            timeAgo = "Now",
            question = "Test?",
            options = listOf("A", "B", "C", "D"),
            correctIndex = 0,
            explanation = "Exp",
            likesCount = 0,
            answersCount = 400, // 400 * 0.50 = 200.00 INR
            isLikedByMe = false,
            isFollowingCreator = false,
            selectedOptionByMe = null,
            comments = emptyList(),
            isOwner = true,
        )

        val beforeWithdraw = QuestionTubeUiState(
            feedState = FeedUiState.Ready(listOf(ownedQuestion)),
            withdrawalRequests = emptyList(),
        )
        assertEquals(200.0, beforeWithdraw.earningsSummary.totalInr, 0.001)

        val afterPaid = beforeWithdraw.copy(
            withdrawalRequests = listOf(
                WithdrawalRequest("w1", "me@upi", 200.0, WithdrawalStatus.PAID, "UTR123", "Just now"),
            ),
        )
        assertEquals(0.0, afterPaid.earningsSummary.totalInr, 0.001)
        assertEquals(200.0, afterPaid.earningsSummary.totalPaidOutInr, 0.001)

        val afterRejected = beforeWithdraw.copy(
            withdrawalRequests = listOf(
                WithdrawalRequest("w2", "me@upi", 200.0, WithdrawalStatus.REJECTED, "Invalid UPI", "Just now"),
            ),
        )
        assertEquals(200.0, afterRejected.earningsSummary.totalInr, 0.001)
    }

    @Test
    fun `earnings summary requires both 200 inr balance and 50 followers for withdrawal eligibility`() {
        val ownedQuestion = QuestionItem(
            id = "q1",
            userId = "me",
            creatorName = "Me",
            creatorUsername = "@me",
            category = "Science",
            timeAgo = "Now",
            question = "Test?",
            options = listOf("A", "B", "C", "D"),
            correctIndex = 0,
            explanation = "Exp",
            likesCount = 0,
            answersCount = 400, // 200.00 INR
            isLikedByMe = false,
            isFollowingCreator = false,
            selectedOptionByMe = null,
            comments = emptyList(),
            isOwner = true,
        )
        val fortyNineFollowers = (1..49).map { idx ->
            CommunityUser(
                userId = "u$idx",
                username = "user$idx",
                displayName = "User $idx",
                bio = "",
                amIFollowing = false,
                isFollowingMe = true,
            )
        }
        val state49 = QuestionTubeUiState(
            feedState = FeedUiState.Ready(listOf(ownedQuestion)),
            communityUsers = fortyNineFollowers,
        )
        assertEquals(49, state49.earningsSummary.followersCount)
        assertEquals(false, state49.earningsSummary.hasMinimumFollowers)
        assertEquals(true, state49.earningsSummary.hasMinimumBalance)
        assertEquals(false, state49.earningsSummary.canRequestWithdrawal)

        val fiftyFollowers = fortyNineFollowers + CommunityUser(
            userId = "u50",
            username = "user50",
            displayName = "User 50",
            bio = "",
            amIFollowing = false,
            isFollowingMe = true,
        )
        val state50 = state49.copy(communityUsers = fiftyFollowers)
        assertEquals(50, state50.earningsSummary.followersCount)
        assertEquals(true, state50.earningsSummary.hasMinimumFollowers)
        assertEquals(true, state50.earningsSummary.canRequestWithdrawal)
    }
}


