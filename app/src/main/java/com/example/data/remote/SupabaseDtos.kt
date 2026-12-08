package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class AuthSignUpRequest(
    val email: String,
    val password: String,
    val data: UserMetadataDto? = null,
)

@JsonClass(generateAdapter = true)
data class AuthSignInRequest(
    val email: String,
    val password: String,
)

@JsonClass(generateAdapter = true)
data class RefreshTokenRequest(
    @Json(name = "refresh_token") val refreshToken: String,
)

@JsonClass(generateAdapter = true)
data class UserMetadataDto(
    val username: String? = null,
    @Json(name = "display_name") val displayName: String? = null,
)

@JsonClass(generateAdapter = true)
data class AuthUserDto(
    val id: String,
    val email: String? = null,
    @Json(name = "user_metadata") val userMetadata: UserMetadataDto? = null,
)

@JsonClass(generateAdapter = true)
data class AuthSessionDto(
    @Json(name = "access_token") val accessToken: String? = null,
    @Json(name = "refresh_token") val refreshToken: String? = null,
    @Json(name = "expires_in") val expiresIn: Long? = null,
    @Json(name = "token_type") val tokenType: String? = null,
    val user: AuthUserDto? = null,
)

@JsonClass(generateAdapter = true)
data class SignUpResponseDto(
    @Json(name = "access_token") val accessToken: String? = null,
    @Json(name = "refresh_token") val refreshToken: String? = null,
    val user: AuthUserDto? = null,
    val session: AuthSessionDto? = null,
    val id: String? = null,
    val email: String? = null,
)

@JsonClass(generateAdapter = true)
data class ProfileDto(
    val id: String? = null,
    val username: String? = null,
    @Json(name = "display_name") val displayName: String? = null,
    val bio: String? = null,
    @Json(name = "earnings_inr") val earningsInr: Double? = null,
    @Json(name = "created_at") val createdAt: String? = null,
)

@JsonClass(generateAdapter = true)
data class ProfileUpsertDto(
    val id: String,
    val username: String,
    @Json(name = "display_name") val displayName: String,
    val bio: String,
)

@JsonClass(generateAdapter = true)
data class QuestionDto(
    val id: String? = null,
    @Json(name = "user_id") val userId: String? = null,
    val question: String? = null,
    @Json(name = "option_a") val optionA: String? = null,
    @Json(name = "option_b") val optionB: String? = null,
    @Json(name = "option_c") val optionC: String? = null,
    @Json(name = "option_d") val optionD: String? = null,
    @Json(name = "correct_option") val correctOption: Int? = null,
    val explanation: String? = null,
    val category: String? = null,
    @Json(name = "likes_count") val likesCount: Int? = null,
    @Json(name = "answers_count") val answersCount: Int? = null,
    @Json(name = "created_at") val createdAt: String? = null,
)

@JsonClass(generateAdapter = true)
data class QuestionInsertDto(
    @Json(name = "user_id") val userId: String,
    val question: String,
    @Json(name = "option_a") val optionA: String,
    @Json(name = "option_b") val optionB: String,
    @Json(name = "option_c") val optionC: String,
    @Json(name = "option_d") val optionD: String,
    @Json(name = "correct_option") val correctOption: Int,
    val explanation: String,
    val category: String,
)

@JsonClass(generateAdapter = true)
data class QuestionCountsPatchDto(
    @Json(name = "likes_count") val likesCount: Int? = null,
    @Json(name = "answers_count") val answersCount: Int? = null,
)

@JsonClass(generateAdapter = true)
data class QuestionAnswerDto(
    val id: String? = null,
    @Json(name = "question_id") val questionId: String? = null,
    @Json(name = "user_id") val userId: String? = null,
    @Json(name = "selected_option") val selectedOption: Int? = null,
    @Json(name = "is_correct") val isCorrect: Boolean? = null,
    @Json(name = "created_at") val createdAt: String? = null,
)

@JsonClass(generateAdapter = true)
data class QuestionAnswerInsertDto(
    @Json(name = "question_id") val questionId: String,
    @Json(name = "user_id") val userId: String,
    @Json(name = "selected_option") val selectedOption: Int,
    @Json(name = "is_correct") val isCorrect: Boolean,
)

@JsonClass(generateAdapter = true)
data class QuestionLikeDto(
    val id: String? = null,
    @Json(name = "question_id") val questionId: String? = null,
    @Json(name = "user_id") val userId: String? = null,
    @Json(name = "created_at") val createdAt: String? = null,
)

@JsonClass(generateAdapter = true)
data class QuestionLikeInsertDto(
    @Json(name = "question_id") val questionId: String,
    @Json(name = "user_id") val userId: String,
)

@JsonClass(generateAdapter = true)
data class QuestionCommentDto(
    val id: String? = null,
    @Json(name = "question_id") val questionId: String? = null,
    @Json(name = "user_id") val userId: String? = null,
    @Json(name = "author_name") val authorName: String? = null,
    val body: String? = null,
    @Json(name = "created_at") val createdAt: String? = null,
)

@JsonClass(generateAdapter = true)
data class QuestionCommentInsertDto(
    @Json(name = "question_id") val questionId: String,
    @Json(name = "user_id") val userId: String,
    @Json(name = "author_name") val authorName: String,
    val body: String,
)

@JsonClass(generateAdapter = true)
data class UserFollowDto(
    val id: String? = null,
    @Json(name = "follower_id") val followerId: String? = null,
    @Json(name = "following_id") val followingId: String? = null,
    @Json(name = "created_at") val createdAt: String? = null,
)

@JsonClass(generateAdapter = true)
data class UserFollowInsertDto(
    @Json(name = "follower_id") val followerId: String,
    @Json(name = "following_id") val followingId: String,
)

@JsonClass(generateAdapter = true)
data class ChatMessageDto(
    val id: String? = null,
    @Json(name = "sender_id") val senderId: String? = null,
    @Json(name = "recipient_id") val recipientId: String? = null,
    @Json(name = "sender_name") val senderName: String? = null,
    @Json(name = "sender_username") val senderUsername: String? = null,
    val body: String? = null,
    @Json(name = "created_at") val createdAt: String? = null,
)

@JsonClass(generateAdapter = true)
data class ChatMessageInsertDto(
    @Json(name = "sender_id") val senderId: String,
    @Json(name = "recipient_id") val recipientId: String?,
    @Json(name = "sender_name") val senderName: String,
    @Json(name = "sender_username") val senderUsername: String,
    val body: String,
)

@JsonClass(generateAdapter = true)
data class WithdrawalRequestDto(
    val id: String? = null,
    @Json(name = "user_id") val userId: String? = null,
    val username: String? = null,
    @Json(name = "upi_id") val upiId: String? = null,
    @Json(name = "amount_inr") val amountInr: Double? = null,
    val status: String? = null,
    @Json(name = "admin_note") val adminNote: String? = null,
    @Json(name = "created_at") val createdAt: String? = null,
)

@JsonClass(generateAdapter = true)
data class WithdrawalRequestInsertDto(
    @Json(name = "user_id") val userId: String,
    val username: String,
    @Json(name = "upi_id") val upiId: String,
    @Json(name = "amount_inr") val amountInr: Double,
    val status: String = "pending",
)

@JsonClass(generateAdapter = true)
data class SupabaseErrorDto(
    val message: String? = null,
    val msg: String? = null,
    val error: String? = null,
    @Json(name = "error_description") val errorDescription: String? = null,
    val hint: String? = null,
)
