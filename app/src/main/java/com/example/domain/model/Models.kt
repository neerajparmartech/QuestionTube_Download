package com.example.domain.model

enum class AppLang(val code: String, val label: String) {
    HINDI("hi", "हिंदी"),
    ENGLISH("en", "EN"),
}

enum class UserRole(val dbValue: String) {
    CUSTOMER("customer"),
    PROVIDER("provider"),
    ADMIN("admin");

    companion object {
        fun fromDb(raw: String?): UserRole = when (raw?.lowercase()) {
            "admin" -> ADMIN
            "provider" -> PROVIDER
            else -> CUSTOMER
        }
    }
}

enum class VerificationStatus(val dbValue: String) {
    PENDING("pending"),
    APPROVED("approved"),
    REJECTED("rejected");

    companion object {
        fun fromDb(raw: String?): VerificationStatus = when (raw?.lowercase()) {
            "approved" -> APPROVED
            "rejected" -> REJECTED
            else -> PENDING
        }
    }
}

enum class BookingStatus(val dbValue: String) {
    PENDING("pending"),
    ACCEPTED("accepted"),
    ON_THE_WAY("on_the_way"),
    IN_PROGRESS("in_progress"),
    COMPLETED("completed"),
    CANCELLED("cancelled"),
    REJECTED("rejected");

    companion object {
        fun fromDb(raw: String?): BookingStatus = entries.firstOrNull {
            it.dbValue.equals(raw, ignoreCase = true)
        } ?: PENDING
    }
}

enum class MainTab {
    HOME,
    BOOKINGS,
    PROVIDER,
    ADMIN,
    PROFILE,
}

enum class ThemePreference {
    SYSTEM,
    LIGHT,
    DARK,
}

data class UserLocation(
    val state: String = "",
    val district: String = "",
    val tehsil: String = "",
    val cityOrVillage: String = "",
    val locality: String = "",
    val pincode: String = "",
    val addressLine: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
) {
    val isComplete: Boolean
        get() = state.isNotBlank() && district.isNotBlank() && cityOrVillage.isNotBlank() && pincode.length == 6

    val shortDisplay: String
        get() = buildList {
            if (locality.isNotBlank()) add(locality)
            if (cityOrVillage.isNotBlank()) add(cityOrVillage)
            if (district.isNotBlank() && district != cityOrVillage) add(district)
            if (pincode.isNotBlank()) add(pincode)
        }.joinToString(", ").ifBlank { state }
}

data class UserSession(
    val userId: String,
    val email: String,
    val phone: String,
    val fullName: String,
    val role: UserRole,
    val preferredLang: AppLang,
    val location: UserLocation,
    val accessToken: String,
    val refreshToken: String,
)

data class ServiceCategory(
    val id: Long,
    val slug: String,
    val nameEn: String,
    val nameHi: String,
    val descriptionEn: String,
    val descriptionHi: String,
    val iconKey: String,
    val basePriceInr: Double,
    val isActive: Boolean,
    val sortOrder: Int,
) {
    fun localizedName(lang: AppLang): String = if (lang == AppLang.HINDI && nameHi.isNotBlank()) nameHi else nameEn
    fun localizedDesc(lang: AppLang): String = if (lang == AppLang.HINDI && descriptionHi.isNotBlank()) descriptionHi else descriptionEn
}

data class LocationDirectoryItem(
    val id: Long,
    val state: String,
    val district: String,
    val tehsil: String,
    val placeName: String,
    val placeType: String,
    val pincode: String,
    val isActive: Boolean,
)

data class ServiceProvider(
    val id: Long,
    val userId: String,
    val businessName: String,
    val ownerName: String,
    val phone: String,
    val whatsapp: String,
    val categories: List<String>,
    val bio: String,
    val experienceYears: Int,
    val state: String,
    val district: String,
    val tehsil: String,
    val cityOrVillage: String,
    val pincode: String,
    val serviceAreas: List<String>,
    val workingHours: String,
    val isAvailable: Boolean,
    val verificationStatus: VerificationStatus,
    val adminNote: String,
    val idDocType: String,
    val idDocUrl: String,
    val photoUrl: String,
    val ratingAvg: Double,
    val ratingsCount: Int,
    val completedJobs: Int,
    val totalEarningsInr: Double,
) {
    fun servesLocation(loc: UserLocation): Boolean {
        if (loc.state.isBlank()) return true
        if (loc.pincode.length == 6 && (pincode == loc.pincode || serviceAreas.any { it.contains(loc.pincode, ignoreCase = true) })) {
            return true
        }
        if (loc.cityOrVillage.isNotBlank() && (
                cityOrVillage.equals(loc.cityOrVillage, ignoreCase = true) ||
                    serviceAreas.any { it.equals(loc.cityOrVillage, ignoreCase = true) }
                )
        ) {
            return true
        }
        if (loc.district.isNotBlank() && district.equals(loc.district, ignoreCase = true)) {
            return true
        }
        return false
    }
}

data class Booking(
    val id: Long,
    val customerId: String,
    val providerId: String?,
    val providerName: String,
    val providerPhone: String,
    val categorySlug: String,
    val serviceNameEn: String,
    val serviceNameHi: String,
    val bookingType: String,
    val scheduledDate: String,
    val scheduledTime: String,
    val status: BookingStatus,
    val priceInr: Double,
    val discountInr: Double,
    val commissionInr: Double,
    val finalPriceInr: Double,
    val couponCode: String,
    val paymentMethod: String,
    val paymentStatus: String,
    val customerName: String,
    val customerPhone: String,
    val state: String,
    val district: String,
    val tehsil: String,
    val cityOrVillage: String,
    val locality: String,
    val pincode: String,
    val addressLine: String,
    val notes: String,
    val cancelReason: String,
    val ratingSubmitted: Boolean,
    val createdAt: String,
) {
    fun localizedServiceName(lang: AppLang): String =
        if (lang == AppLang.HINDI && serviceNameHi.isNotBlank()) serviceNameHi else serviceNameEn

    val fullAddress: String
        get() = listOf(addressLine, locality, cityOrVillage, tehsil, district, state, pincode)
            .filter { it.isNotBlank() }
            .joinToString(", ")
}

data class ReviewItem(
    val id: Long,
    val bookingId: Long,
    val customerId: String,
    val customerName: String,
    val providerId: String,
    val rating: Int,
    val comment: String,
    val createdAt: String,
)

data class ComplaintItem(
    val id: Long,
    val userId: String,
    val userName: String,
    val userPhone: String,
    val bookingId: Long?,
    val subject: String,
    val description: String,
    val status: String,
    val adminReply: String,
    val createdAt: String,
)

data class CouponItem(
    val id: Long,
    val code: String,
    val titleEn: String,
    val titleHi: String,
    val discountPercent: Double,
    val maxDiscountInr: Double,
    val minOrderInr: Double,
    val isActive: Boolean,
) {
    fun localizedTitle(lang: AppLang): String =
        if (lang == AppLang.HINDI && titleHi.isNotBlank()) titleHi else titleEn

    fun computeDiscount(orderAmount: Double): Double {
        if (!isActive || orderAmount < minOrderInr) return 0.0
        val raw = orderAmount * (discountPercent / 100.0)
        return raw.coerceAtMost(maxDiscountInr).coerceAtMost(orderAmount)
    }
}

data class MarketplaceSettings(
    val defaultCommissionPercent: Double = 0.0,
    val marketplaceFreeMode: Boolean = true,
    val supportPhone: String = "+919999999999",
    val supportWhatsapp: String = "919999999999",
)

data class AdminProfileItem(
    val id: String,
    val role: UserRole,
    val phone: String,
    val fullName: String,
    val state: String,
    val district: String,
    val cityOrVillage: String,
    val pincode: String,
)

data class AdminAnalytics(
    val totalCustomers: Int,
    val totalProviders: Int,
    val pendingProviders: Int,
    val approvedProviders: Int,
    val totalBookings: Int,
    val activeBookings: Int,
    val completedBookings: Int,
    val cancelledBookings: Int,
    val grossMerchandiseValueInr: Double,
    val totalCommissionInr: Double,
    val openComplaints: Int,
)
