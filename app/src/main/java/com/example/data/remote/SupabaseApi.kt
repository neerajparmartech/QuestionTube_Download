package com.example.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Query

interface SupabaseApi {

    // ---------- Auth ----------
    @POST("auth/v1/signup")
    suspend fun signUp(@Body body: AuthSignUpRequest): Response<AuthResponseDto>

    @POST("auth/v1/token?grant_type=password")
    suspend fun login(@Body body: AuthLoginRequest): Response<AuthResponseDto>

    @POST("auth/v1/token?grant_type=refresh_token")
    suspend fun refreshToken(@Body body: RefreshTokenRequest): Response<AuthResponseDto>

    // ---------- RPC ----------
    @POST("rest/v1/rpc/gs_has_admin")
    suspend fun hasAdmin(
        @Header("Authorization") authHeader: String? = null,
    ): Response<Boolean>

    @POST("rest/v1/rpc/gs_claim_first_admin")
    suspend fun claimFirstAdmin(
        @Header("Authorization") authHeader: String,
    ): Response<Boolean>

    // ---------- Profiles ----------
    @GET("rest/v1/gs_profiles")
    suspend fun getProfiles(
        @Header("Authorization") authHeader: String,
        @Query("select") select: String = "*",
        @Query("id") idFilter: String? = null,
        @Query("order") order: String = "created_at.desc",
        @Query("limit") limit: Int = 200,
    ): Response<List<GsProfileDto>>

    @Headers("Prefer: resolution=merge-duplicates,return=representation")
    @POST("rest/v1/gs_profiles")
    suspend fun upsertProfile(
        @Header("Authorization") authHeader: String,
        @Body body: GsProfileUpsertRequest,
    ): Response<List<GsProfileDto>>

    @Headers("Prefer: return=representation")
    @PATCH("rest/v1/gs_profiles")
    suspend fun updateProfile(
        @Header("Authorization") authHeader: String,
        @Query("id") idFilter: String,
        @Body body: GsProfilePatchRequest,
    ): Response<List<GsProfileDto>>

    // ---------- Settings ----------
    @GET("rest/v1/gs_settings")
    suspend fun getSettings(
        @Header("Authorization") authHeader: String? = null,
        @Query("select") select: String = "*",
        @Query("id") idFilter: String = "eq.1",
    ): Response<List<GsSettingsDto>>

    @Headers("Prefer: return=representation")
    @PATCH("rest/v1/gs_settings")
    suspend fun updateSettings(
        @Header("Authorization") authHeader: String,
        @Query("id") idFilter: String = "eq.1",
        @Body body: GsSettingsPatchRequest,
    ): Response<List<GsSettingsDto>>

    // ---------- Categories ----------
    @GET("rest/v1/gs_service_categories")
    suspend fun getCategories(
        @Header("Authorization") authHeader: String? = null,
        @Query("select") select: String = "*",
        @Query("order") order: String = "sort_order.asc,name_en.asc",
        @Query("limit") limit: Int = 200,
    ): Response<List<GsCategoryDto>>

    @Headers("Prefer: return=representation")
    @POST("rest/v1/gs_service_categories")
    suspend fun createCategory(
        @Header("Authorization") authHeader: String,
        @Body body: GsCategoryCreateRequest,
    ): Response<List<GsCategoryDto>>

    @Headers("Prefer: return=representation")
    @PATCH("rest/v1/gs_service_categories")
    suspend fun updateCategory(
        @Header("Authorization") authHeader: String,
        @Query("id") idFilter: String,
        @Body body: GsCategoryPatchRequest,
    ): Response<List<GsCategoryDto>>

    // ---------- Locations ----------
    @GET("rest/v1/gs_locations")
    suspend fun getLocations(
        @Header("Authorization") authHeader: String? = null,
        @Query("select") select: String = "*",
        @Query("order") order: String = "state.asc,district.asc,place_name.asc",
        @Query("limit") limit: Int = 300,
    ): Response<List<GsLocationDto>>

    @Headers("Prefer: return=representation")
    @POST("rest/v1/gs_locations")
    suspend fun createLocation(
        @Header("Authorization") authHeader: String,
        @Body body: GsLocationCreateRequest,
    ): Response<List<GsLocationDto>>

    // ---------- Providers ----------
    @GET("rest/v1/gs_providers")
    suspend fun getProviders(
        @Header("Authorization") authHeader: String? = null,
        @Query("select") select: String = "*",
        @Query("user_id") userIdFilter: String? = null,
        @Query("order") order: String = "rating_avg.desc,completed_jobs.desc,created_at.desc",
        @Query("limit") limit: Int = 250,
    ): Response<List<GsProviderDto>>

    @Headers("Prefer: resolution=merge-duplicates,return=representation")
    @POST("rest/v1/gs_providers")
    suspend fun upsertProvider(
        @Header("Authorization") authHeader: String,
        @Query("on_conflict") onConflict: String = "user_id",
        @Body body: GsProviderUpsertRequest,
    ): Response<List<GsProviderDto>>

    @Headers("Prefer: return=representation")
    @PATCH("rest/v1/gs_providers")
    suspend fun updateProvider(
        @Header("Authorization") authHeader: String,
        @Query("id") idFilter: String? = null,
        @Query("user_id") userIdFilter: String? = null,
        @Body body: GsProviderPatchRequest,
    ): Response<List<GsProviderDto>>

    // ---------- Bookings ----------
    @GET("rest/v1/gs_bookings")
    suspend fun getBookings(
        @Header("Authorization") authHeader: String,
        @Query("select") select: String = "*",
        @Query("order") order: String = "created_at.desc",
        @Query("limit") limit: Int = 250,
    ): Response<List<GsBookingDto>>

    @Headers("Prefer: return=representation")
    @POST("rest/v1/gs_bookings")
    suspend fun createBooking(
        @Header("Authorization") authHeader: String,
        @Body body: GsBookingCreateRequest,
    ): Response<List<GsBookingDto>>

    @Headers("Prefer: return=representation")
    @PATCH("rest/v1/gs_bookings")
    suspend fun updateBooking(
        @Header("Authorization") authHeader: String,
        @Query("id") idFilter: String,
        @Body body: GsBookingPatchRequest,
    ): Response<List<GsBookingDto>>

    // ---------- Reviews ----------
    @GET("rest/v1/gs_reviews")
    suspend fun getReviews(
        @Header("Authorization") authHeader: String? = null,
        @Query("select") select: String = "*",
        @Query("provider_id") providerIdFilter: String? = null,
        @Query("order") order: String = "created_at.desc",
        @Query("limit") limit: Int = 200,
    ): Response<List<GsReviewDto>>

    @Headers("Prefer: return=representation")
    @POST("rest/v1/gs_reviews")
    suspend fun createReview(
        @Header("Authorization") authHeader: String,
        @Body body: GsReviewCreateRequest,
    ): Response<List<GsReviewDto>>

    // ---------- Complaints ----------
    @GET("rest/v1/gs_complaints")
    suspend fun getComplaints(
        @Header("Authorization") authHeader: String,
        @Query("select") select: String = "*",
        @Query("order") order: String = "created_at.desc",
        @Query("limit") limit: Int = 200,
    ): Response<List<GsComplaintDto>>

    @Headers("Prefer: return=representation")
    @POST("rest/v1/gs_complaints")
    suspend fun createComplaint(
        @Header("Authorization") authHeader: String,
        @Body body: GsComplaintCreateRequest,
    ): Response<List<GsComplaintDto>>

    @Headers("Prefer: return=representation")
    @PATCH("rest/v1/gs_complaints")
    suspend fun updateComplaint(
        @Header("Authorization") authHeader: String,
        @Query("id") idFilter: String,
        @Body body: GsComplaintPatchRequest,
    ): Response<List<GsComplaintDto>>

    // ---------- Coupons ----------
    @GET("rest/v1/gs_coupons")
    suspend fun getCoupons(
        @Header("Authorization") authHeader: String? = null,
        @Query("select") select: String = "*",
        @Query("order") order: String = "created_at.desc",
        @Query("limit") limit: Int = 100,
    ): Response<List<GsCouponDto>>

    @Headers("Prefer: return=representation")
    @POST("rest/v1/gs_coupons")
    suspend fun createCoupon(
        @Header("Authorization") authHeader: String,
        @Body body: GsCouponCreateRequest,
    ): Response<List<GsCouponDto>>

    @Headers("Prefer: return=representation")
    @PATCH("rest/v1/gs_coupons")
    suspend fun updateCoupon(
        @Header("Authorization") authHeader: String,
        @Query("id") idFilter: String,
        @Body body: GsCouponPatchRequest,
    ): Response<List<GsCouponDto>>
}
