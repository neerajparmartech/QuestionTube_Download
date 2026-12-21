package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class SupabaseErrorDto(
    val error: String? = null,
    @Json(name = "error_description") val errorDescription: String? = null,
    val message: String? = null,
    val msg: String? = null,
)

@JsonClass(generateAdapter = true)
data class AuthUserDto(
    val id: String? = null,
    val email: String? = null,
    val phone: String? = null,
    @Json(name = "user_metadata") val userMetadata: Map<String, Any?>? = null,
)

@JsonClass(generateAdapter = true)
data class AuthResponseDto(
    @Json(name = "access_token") val accessToken: String? = null,
    @Json(name = "refresh_token") val refreshToken: String? = null,
    val user: AuthUserDto? = null,
)

@JsonClass(generateAdapter = true)
data class AuthSignUpRequest(
    val email: String,
    val password: String,
    val data: Map<String, String> = emptyMap(),
)

@JsonClass(generateAdapter = true)
data class AuthLoginRequest(
    val email: String,
    val password: String,
)

@JsonClass(generateAdapter = true)
data class RefreshTokenRequest(
    @Json(name = "refresh_token") val refreshToken: String,
)

@JsonClass(generateAdapter = true)
data class GsProfileDto(
    val id: String? = null,
    val role: String? = null,
    val phone: String? = null,
    @Json(name = "full_name") val fullName: String? = null,
    @Json(name = "preferred_lang") val preferredLang: String? = null,
    val state: String? = null,
    val district: String? = null,
    val tehsil: String? = null,
    @Json(name = "city_or_village") val cityOrVillage: String? = null,
    val locality: String? = null,
    val pincode: String? = null,
    @Json(name = "address_line") val addressLine: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    @Json(name = "avatar_url") val avatarUrl: String? = null,
    @Json(name = "created_at") val createdAt: String? = null,
)

@JsonClass(generateAdapter = true)
data class GsProfileUpsertRequest(
    val id: String,
    val role: String,
    val phone: String,
    @Json(name = "full_name") val fullName: String,
    @Json(name = "preferred_lang") val preferredLang: String,
    val state: String = "",
    val district: String = "",
    val tehsil: String = "",
    @Json(name = "city_or_village") val cityOrVillage: String = "",
    val locality: String = "",
    val pincode: String = "",
    @Json(name = "address_line") val addressLine: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
)

@JsonClass(generateAdapter = true)
data class GsProfilePatchRequest(
    @Json(name = "full_name") val fullName: String? = null,
    @Json(name = "preferred_lang") val preferredLang: String? = null,
    val role: String? = null,
    val state: String? = null,
    val district: String? = null,
    val tehsil: String? = null,
    @Json(name = "city_or_village") val cityOrVillage: String? = null,
    val locality: String? = null,
    val pincode: String? = null,
    @Json(name = "address_line") val addressLine: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
)

@JsonClass(generateAdapter = true)
data class GsSettingsDto(
    val id: Int? = null,
    @Json(name = "default_commission_percent") val defaultCommissionPercent: Double? = null,
    @Json(name = "marketplace_free_mode") val marketplaceFreeMode: Boolean? = null,
    @Json(name = "support_phone") val supportPhone: String? = null,
    @Json(name = "support_whatsapp") val supportWhatsapp: String? = null,
)

@JsonClass(generateAdapter = true)
data class GsSettingsPatchRequest(
    @Json(name = "default_commission_percent") val defaultCommissionPercent: Double,
    @Json(name = "marketplace_free_mode") val marketplaceFreeMode: Boolean,
    @Json(name = "support_phone") val supportPhone: String,
    @Json(name = "support_whatsapp") val supportWhatsapp: String,
)

@JsonClass(generateAdapter = true)
data class GsCategoryDto(
    val id: Long? = null,
    val slug: String? = null,
    @Json(name = "name_en") val nameEn: String? = null,
    @Json(name = "name_hi") val nameHi: String? = null,
    @Json(name = "description_en") val descriptionEn: String? = null,
    @Json(name = "description_hi") val descriptionHi: String? = null,
    @Json(name = "icon_key") val iconKey: String? = null,
    @Json(name = "base_price_inr") val basePriceInr: Double? = null,
    @Json(name = "is_active") val isActive: Boolean? = null,
    @Json(name = "sort_order") val sortOrder: Int? = null,
)

@JsonClass(generateAdapter = true)
data class GsCategoryCreateRequest(
    val slug: String,
    @Json(name = "name_en") val nameEn: String,
    @Json(name = "name_hi") val nameHi: String,
    @Json(name = "description_en") val descriptionEn: String = "",
    @Json(name = "description_hi") val descriptionHi: String = "",
    @Json(name = "icon_key") val iconKey: String = "build",
    @Json(name = "base_price_inr") val basePriceInr: Double,
    @Json(name = "is_active") val isActive: Boolean = true,
    @Json(name = "sort_order") val sortOrder: Int = 50,
)

@JsonClass(generateAdapter = true)
data class GsCategoryPatchRequest(
    @Json(name = "base_price_inr") val basePriceInr: Double? = null,
    @Json(name = "is_active") val isActive: Boolean? = null,
    @Json(name = "name_en") val nameEn: String? = null,
    @Json(name = "name_hi") val nameHi: String? = null,
)

@JsonClass(generateAdapter = true)
data class GsLocationDto(
    val id: Long? = null,
    val state: String? = null,
    val district: String? = null,
    val tehsil: String? = null,
    @Json(name = "place_name") val placeName: String? = null,
    @Json(name = "place_type") val placeType: String? = null,
    val pincode: String? = null,
    @Json(name = "is_active") val isActive: Boolean? = null,
)

@JsonClass(generateAdapter = true)
data class GsLocationCreateRequest(
    val state: String,
    val district: String,
    val tehsil: String = "",
    @Json(name = "place_name") val placeName: String,
    @Json(name = "place_type") val placeType: String = "Village",
    val pincode: String,
    @Json(name = "is_active") val isActive: Boolean = true,
)

@JsonClass(generateAdapter = true)
data class GsProviderDto(
    val id: Long? = null,
    @Json(name = "user_id") val userId: String? = null,
    @Json(name = "business_name") val businessName: String? = null,
    @Json(name = "owner_name") val ownerName: String? = null,
    val phone: String? = null,
    val whatsapp: String? = null,
    val categories: List<String>? = null,
    val bio: String? = null,
    @Json(name = "experience_years") val experienceYears: Int? = null,
    val state: String? = null,
    val district: String? = null,
    val tehsil: String? = null,
    @Json(name = "city_or_village") val cityOrVillage: String? = null,
    val pincode: String? = null,
    @Json(name = "service_areas") val serviceAreas: List<String>? = null,
    @Json(name = "working_hours") val workingHours: String? = null,
    @Json(name = "is_available") val isAvailable: Boolean? = null,
    @Json(name = "verification_status") val verificationStatus: String? = null,
    @Json(name = "admin_note") val adminNote: String? = null,
    @Json(name = "id_doc_type") val idDocType: String? = null,
    @Json(name = "id_doc_url") val idDocUrl: String? = null,
    @Json(name = "photo_url") val photoUrl: String? = null,
    @Json(name = "rating_avg") val ratingAvg: Double? = null,
    @Json(name = "ratings_count") val ratingsCount: Int? = null,
    @Json(name = "completed_jobs") val completedJobs: Int? = null,
    @Json(name = "total_earnings_inr") val totalEarningsInr: Double? = null,
)

@JsonClass(generateAdapter = true)
data class GsProviderUpsertRequest(
    @Json(name = "user_id") val userId: String,
    @Json(name = "business_name") val businessName: String,
    @Json(name = "owner_name") val ownerName: String,
    val phone: String,
    val whatsapp: String,
    val categories: List<String>,
    val bio: String,
    @Json(name = "experience_years") val experienceYears: Int,
    val state: String,
    val district: String,
    val tehsil: String,
    @Json(name = "city_or_village") val cityOrVillage: String,
    val pincode: String,
    @Json(name = "service_areas") val serviceAreas: List<String>,
    @Json(name = "working_hours") val workingHours: String,
    @Json(name = "is_available") val isAvailable: Boolean,
    @Json(name = "id_doc_type") val idDocType: String,
    @Json(name = "id_doc_url") val idDocUrl: String,
    @Json(name = "photo_url") val photoUrl: String,
)

@JsonClass(generateAdapter = true)
data class GsProviderPatchRequest(
    @Json(name = "is_available") val isAvailable: Boolean? = null,
    @Json(name = "working_hours") val workingHours: String? = null,
    @Json(name = "verification_status") val verificationStatus: String? = null,
    @Json(name = "admin_note") val adminNote: String? = null,
)

@JsonClass(generateAdapter = true)
data class GsBookingDto(
    val id: Long? = null,
    @Json(name = "customer_id") val customerId: String? = null,
    @Json(name = "provider_id") val providerId: String? = null,
    @Json(name = "provider_name") val providerName: String? = null,
    @Json(name = "provider_phone") val providerPhone: String? = null,
    @Json(name = "category_slug") val categorySlug: String? = null,
    @Json(name = "service_name_en") val serviceNameEn: String? = null,
    @Json(name = "service_name_hi") val serviceNameHi: String? = null,
    @Json(name = "booking_type") val bookingType: String? = null,
    @Json(name = "scheduled_date") val scheduledDate: String? = null,
    @Json(name = "scheduled_time") val scheduledTime: String? = null,
    val status: String? = null,
    @Json(name = "price_inr") val priceInr: Double? = null,
    @Json(name = "discount_inr") val discountInr: Double? = null,
    @Json(name = "commission_inr") val commissionInr: Double? = null,
    @Json(name = "final_price_inr") val finalPriceInr: Double? = null,
    @Json(name = "coupon_code") val couponCode: String? = null,
    @Json(name = "payment_method") val paymentMethod: String? = null,
    @Json(name = "payment_status") val paymentStatus: String? = null,
    @Json(name = "customer_name") val customerName: String? = null,
    @Json(name = "customer_phone") val customerPhone: String? = null,
    val state: String? = null,
    val district: String? = null,
    val tehsil: String? = null,
    @Json(name = "city_or_village") val cityOrVillage: String? = null,
    val locality: String? = null,
    val pincode: String? = null,
    @Json(name = "address_line") val addressLine: String? = null,
    val notes: String? = null,
    @Json(name = "cancel_reason") val cancelReason: String? = null,
    @Json(name = "rating_submitted") val ratingSubmitted: Boolean? = null,
    @Json(name = "created_at") val createdAt: String? = null,
)

@JsonClass(generateAdapter = true)
data class GsBookingCreateRequest(
    @Json(name = "customer_id") val customerId: String,
    @Json(name = "provider_id") val providerId: String? = null,
    @Json(name = "provider_name") val providerName: String = "",
    @Json(name = "provider_phone") val providerPhone: String = "",
    @Json(name = "category_slug") val categorySlug: String,
    @Json(name = "service_name_en") val serviceNameEn: String,
    @Json(name = "service_name_hi") val serviceNameHi: String,
    @Json(name = "booking_type") val bookingType: String,
    @Json(name = "scheduled_date") val scheduledDate: String,
    @Json(name = "scheduled_time") val scheduledTime: String,
    val status: String = "pending",
    @Json(name = "price_inr") val priceInr: Double,
    @Json(name = "discount_inr") val discountInr: Double,
    @Json(name = "commission_inr") val commissionInr: Double,
    @Json(name = "final_price_inr") val finalPriceInr: Double,
    @Json(name = "coupon_code") val couponCode: String,
    @Json(name = "payment_method") val paymentMethod: String,
    @Json(name = "payment_status") val paymentStatus: String = "pending",
    @Json(name = "customer_name") val customerName: String,
    @Json(name = "customer_phone") val customerPhone: String,
    val state: String,
    val district: String,
    val tehsil: String,
    @Json(name = "city_or_village") val cityOrVillage: String,
    val locality: String,
    val pincode: String,
    @Json(name = "address_line") val addressLine: String,
    val notes: String,
)

@JsonClass(generateAdapter = true)
data class GsBookingPatchRequest(
    val status: String? = null,
    @Json(name = "provider_id") val providerId: String? = null,
    @Json(name = "provider_name") val providerName: String? = null,
    @Json(name = "provider_phone") val providerPhone: String? = null,
    @Json(name = "payment_status") val paymentStatus: String? = null,
    @Json(name = "cancel_reason") val cancelReason: String? = null,
)

@JsonClass(generateAdapter = true)
data class GsReviewDto(
    val id: Long? = null,
    @Json(name = "booking_id") val bookingId: Long? = null,
    @Json(name = "customer_id") val customerId: String? = null,
    @Json(name = "customer_name") val customerName: String? = null,
    @Json(name = "provider_id") val providerId: String? = null,
    val rating: Int? = null,
    val comment: String? = null,
    @Json(name = "created_at") val createdAt: String? = null,
)

@JsonClass(generateAdapter = true)
data class GsReviewCreateRequest(
    @Json(name = "booking_id") val bookingId: Long,
    @Json(name = "customer_id") val customerId: String,
    @Json(name = "customer_name") val customerName: String,
    @Json(name = "provider_id") val providerId: String,
    val rating: Int,
    val comment: String,
)

@JsonClass(generateAdapter = true)
data class GsComplaintDto(
    val id: Long? = null,
    @Json(name = "user_id") val userId: String? = null,
    @Json(name = "user_name") val userName: String? = null,
    @Json(name = "user_phone") val userPhone: String? = null,
    @Json(name = "booking_id") val bookingId: Long? = null,
    val subject: String? = null,
    val description: String? = null,
    val status: String? = null,
    @Json(name = "admin_reply") val adminReply: String? = null,
    @Json(name = "created_at") val createdAt: String? = null,
)

@JsonClass(generateAdapter = true)
data class GsComplaintCreateRequest(
    @Json(name = "user_id") val userId: String,
    @Json(name = "user_name") val userName: String,
    @Json(name = "user_phone") val userPhone: String,
    @Json(name = "booking_id") val bookingId: Long? = null,
    val subject: String,
    val description: String,
)

@JsonClass(generateAdapter = true)
data class GsComplaintPatchRequest(
    val status: String,
    @Json(name = "admin_reply") val adminReply: String,
)

@JsonClass(generateAdapter = true)
data class GsCouponDto(
    val id: Long? = null,
    val code: String? = null,
    @Json(name = "title_en") val titleEn: String? = null,
    @Json(name = "title_hi") val titleHi: String? = null,
    @Json(name = "discount_percent") val discountPercent: Double? = null,
    @Json(name = "max_discount_inr") val maxDiscountInr: Double? = null,
    @Json(name = "min_order_inr") val minOrderInr: Double? = null,
    @Json(name = "is_active") val isActive: Boolean? = null,
)

@JsonClass(generateAdapter = true)
data class GsCouponCreateRequest(
    val code: String,
    @Json(name = "title_en") val titleEn: String,
    @Json(name = "title_hi") val titleHi: String,
    @Json(name = "discount_percent") val discountPercent: Double,
    @Json(name = "max_discount_inr") val maxDiscountInr: Double,
    @Json(name = "min_order_inr") val minOrderInr: Double,
    @Json(name = "is_active") val isActive: Boolean = true,
)

@JsonClass(generateAdapter = true)
data class GsCouponPatchRequest(
    @Json(name = "is_active") val isActive: Boolean,
)
