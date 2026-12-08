package com.example.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Query

interface SupabaseApi {

    @POST("auth/v1/signup")
    suspend fun signUp(
        @Body request: AuthSignUpRequest,
    ): Response<SignUpResponseDto>

    @POST("auth/v1/token?grant_type=password")
    suspend fun signInWithPassword(
        @Body request: AuthSignInRequest,
    ): Response<AuthSessionDto>

    @POST("auth/v1/token?grant_type=refresh_token")
    suspend fun refreshToken(
        @Body request: RefreshTokenRequest,
    ): Response<AuthSessionDto>

    @POST("auth/v1/logout")
    suspend fun logout(
        @Header("Authorization") authorization: String,
    ): Response<Unit>

    @GET("auth/v1/user")
    suspend fun getCurrentUser(
        @Header("Authorization") authorization: String,
    ): Response<AuthUserDto>

    @GET("rest/v1/profiles")
    suspend fun getProfiles(
        @Header("Authorization") authorization: String,
        @Query("select") select: String = "id,username,display_name,bio,earnings_inr,created_at",
    ): Response<List<ProfileDto>>

    @POST("rest/v1/profiles")
    suspend fun upsertProfile(
        @Header("Authorization") authorization: String,
        @Header("Prefer") prefer: String = "resolution=merge-duplicates,return=representation",
        @Body profile: ProfileUpsertDto,
    ): Response<List<ProfileDto>>

    @GET("rest/v1/questions")
    suspend fun getQuestions(
        @Header("Authorization") authorization: String,
        @Query("select") select: String = "*",
        @Query("order") order: String? = "created_at.desc",
        @Query("limit") limit: Int = 100,
        @Query("offset") offset: Int = 0,
    ): Response<List<QuestionDto>>

    @POST("rest/v1/questions")
    suspend fun createQuestion(
        @Header("Authorization") authorization: String,
        @Header("Prefer") prefer: String = "return=representation",
        @Body question: QuestionInsertDto,
    ): Response<List<QuestionDto>>

    @PATCH("rest/v1/questions")
    suspend fun updateQuestionCounts(
        @Header("Authorization") authorization: String,
        @Query("id") idFilter: String,
        @Body patch: QuestionCountsPatchDto,
    ): Response<Unit>

    @DELETE("rest/v1/questions")
    suspend fun deleteQuestion(
        @Header("Authorization") authorization: String,
        @Query("id") idFilter: String,
        @Query("user_id") userIdFilter: String,
    ): Response<Unit>

    @GET("rest/v1/question_answers")
    suspend fun getQuestionAnswers(
        @Header("Authorization") authorization: String,
        @Query("select") select: String = "*",
    ): Response<List<QuestionAnswerDto>>

    @POST("rest/v1/question_answers")
    suspend fun submitAnswer(
        @Header("Authorization") authorization: String,
        @Header("Prefer") prefer: String = "resolution=ignore-duplicates,return=representation",
        @Body answer: QuestionAnswerInsertDto,
    ): Response<List<QuestionAnswerDto>>

    @GET("rest/v1/question_likes")
    suspend fun getQuestionLikes(
        @Header("Authorization") authorization: String,
        @Query("select") select: String = "*",
    ): Response<List<QuestionLikeDto>>

    @POST("rest/v1/question_likes")
    suspend fun addLike(
        @Header("Authorization") authorization: String,
        @Header("Prefer") prefer: String = "resolution=ignore-duplicates,return=representation",
        @Body like: QuestionLikeInsertDto,
    ): Response<List<QuestionLikeDto>>

    @DELETE("rest/v1/question_likes")
    suspend fun removeLike(
        @Header("Authorization") authorization: String,
        @Query("question_id") questionIdFilter: String,
        @Query("user_id") userIdFilter: String,
    ): Response<Unit>

    @GET("rest/v1/question_comments")
    suspend fun getQuestionComments(
        @Header("Authorization") authorization: String,
        @Query("select") select: String = "*",
        @Query("order") order: String = "created_at.asc",
    ): Response<List<QuestionCommentDto>>

    @POST("rest/v1/question_comments")
    suspend fun addComment(
        @Header("Authorization") authorization: String,
        @Header("Prefer") prefer: String = "return=representation",
        @Body comment: QuestionCommentInsertDto,
    ): Response<List<QuestionCommentDto>>

    @GET("rest/v1/user_follows")
    suspend fun getFollows(
        @Header("Authorization") authorization: String,
        @Query("select") select: String = "*",
    ): Response<List<UserFollowDto>>

    @POST("rest/v1/user_follows")
    suspend fun followUser(
        @Header("Authorization") authorization: String,
        @Header("Prefer") prefer: String = "resolution=ignore-duplicates,return=representation",
        @Body follow: UserFollowInsertDto,
    ): Response<List<UserFollowDto>>

    @DELETE("rest/v1/user_follows")
    suspend fun unfollowUser(
        @Header("Authorization") authorization: String,
        @Query("follower_id") followerIdFilter: String,
        @Query("following_id") followingIdFilter: String,
    ): Response<Unit>

    @GET("rest/v1/chat_messages")
    suspend fun getChatMessages(
        @Header("Authorization") authorization: String,
        @Query("select") select: String = "*",
        @Query("order") order: String = "created_at.asc",
        @Query("limit") limit: Int = 200,
    ): Response<List<ChatMessageDto>>

    @POST("rest/v1/chat_messages")
    suspend fun sendChatMessage(
        @Header("Authorization") authorization: String,
        @Header("Prefer") prefer: String = "return=representation",
        @Body message: ChatMessageInsertDto,
    ): Response<List<ChatMessageDto>>

    @GET("rest/v1/withdrawal_requests")
    suspend fun getWithdrawalRequests(
        @Header("Authorization") authorization: String,
        @Query("user_id") userIdFilter: String,
        @Query("select") select: String = "*",
        @Query("order") order: String = "created_at.desc",
    ): Response<List<WithdrawalRequestDto>>

    @POST("rest/v1/withdrawal_requests")
    suspend fun createWithdrawalRequest(
        @Header("Authorization") authorization: String,
        @Header("Prefer") prefer: String = "return=representation",
        @Body request: WithdrawalRequestInsertDto,
    ): Response<List<WithdrawalRequestDto>>
}
