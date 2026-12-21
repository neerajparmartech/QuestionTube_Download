package com.example.data.repository

import com.example.data.remote.AuthLoginRequest
import com.example.data.remote.AuthSignUpRequest
import com.example.data.remote.GsBookingCreateRequest
import com.example.data.remote.GsBookingDto
import com.example.data.remote.GsBookingPatchRequest
import com.example.data.remote.GsCategoryCreateRequest
import com.example.data.remote.GsCategoryDto
import com.example.data.remote.GsCategoryPatchRequest
import com.example.data.remote.GsComplaintCreateRequest
import com.example.data.remote.GsComplaintDto
import com.example.data.remote.GsComplaintPatchRequest
import com.example.data.remote.GsCouponCreateRequest
import com.example.data.remote.GsCouponDto
import com.example.data.remote.GsCouponPatchRequest
import com.example.data.remote.GsLocationCreateRequest
import com.example.data.remote.GsLocationDto
import com.example.data.remote.GsProfileDto
import com.example.data.remote.GsProfilePatchRequest
import com.example.data.remote.GsProfileUpsertRequest
import com.example.data.remote.GsProviderDto
import com.example.data.remote.GsProviderPatchRequest
import com.example.data.remote.GsProviderUpsertRequest
import com.example.data.remote.GsReviewCreateRequest
import com.example.data.remote.GsReviewDto
import com.example.data.remote.GsSettingsDto
import com.example.data.remote.GsSettingsPatchRequest
import com.example.data.remote.RefreshTokenRequest
import com.example.data.remote.SupabaseApi
import com.example.data.remote.SupabaseClient
import com.example.data.remote.SupabaseConfig
import com.example.domain.model.AdminProfileItem
import com.example.domain.model.AppLang
import com.example.domain.model.Booking
import com.example.domain.model.BookingStatus
import com.example.domain.model.ComplaintItem
import com.example.domain.model.CouponItem
import com.example.domain.model.LocationDirectoryItem
import com.example.domain.model.MarketplaceSettings
import com.example.domain.model.ReviewItem
import com.example.domain.model.ServiceCategory
import com.example.domain.model.ServiceProvider
import com.example.domain.model.UserLocation
import com.example.domain.model.UserRole
import com.example.domain.model.UserSession
import com.example.domain.model.VerificationStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class MarketplaceSnapshot(
    val categories: List<ServiceCategory>,
    val providers: List<ServiceProvider>,
    val locations: List<LocationDirectoryItem>,
    val coupons: List<CouponItem>,
    val settings: MarketplaceSettings,
    val reviews: List<ReviewItem>,
    val hasAdmin: Boolean,
)

data class AuthBundle(
    val bookings: List<Booking>,
    val complaints: List<ComplaintItem>,
    val myProvider: ServiceProvider?,
    val adminProfiles: List<AdminProfileItem>,
)

class GharSevaRepository(
    private val api: SupabaseApi = SupabaseClient.api,
) {

    val isConfigured: Boolean
        get() = SupabaseConfig.isConfigured

    private fun bearer(token: String): String = "Bearer $token"

    companion object {
        /**
         * Normalizes an Indian mobile input to 10 digits (accepts "+91 9876543210", "09876543210", "9876543210").
         */
        fun normalizeIndianMobile(raw: String): String? {
            val digits = raw.filter { it.isDigit() }
            val ten = when {
                digits.length == 10 -> digits
                digits.length == 11 && digits.startsWith("0") -> digits.drop(1)
                digits.length == 12 && digits.startsWith("91") -> digits.drop(2)
                else -> return null
            }
            return if (ten.first() in '5'..'9') ten else null
        }

        fun mobileToSyntheticEmail(tenDigitMobile: String): String =
            "mobile_$tenDigitMobile@gharseva.in"

        fun slugify(input: String): String =
            input.trim().lowercase()
                .replace(Regex("[^a-z0-9]+"), "_")
                .trim('_')
                .ifBlank { "service_${System.currentTimeMillis() % 10000}" }
    }

    // ---------- Auth ----------
    suspend fun signUpWithMobile(
        rawMobile: String,
        password: String,
        fullName: String,
        role: UserRole,
        lang: AppLang,
        location: UserLocation,
    ): Result<UserSession> = withContext(Dispatchers.IO) {
        runCatching {
            require(isConfigured) { "Supabase keys not configured in Secrets panel." }
            val mobile = normalizeIndianMobile(rawMobile)
                ?: throw IllegalArgumentException("Enter a valid 10-digit Indian mobile number.")
            require(password.length >= 6) { "Password must be at least 6 characters." }
            val cleanName = fullName.trim().ifBlank { "GharSeva User" }
            val email = mobileToSyntheticEmail(mobile)
            val safeRole = if (role == UserRole.ADMIN) UserRole.CUSTOMER else role

            val res = api.signUp(
                AuthSignUpRequest(
                    email = email,
                    password = password,
                    data = mapOf(
                        "phone" to "+91$mobile",
                        "full_name" to cleanName,
                        "role" to safeRole.dbValue,
                    ),
                ),
            )
            if (!res.isSuccessful) {
                val msg = SupabaseClient.parseErrorMessage(res.errorBody()?.string(), "Signup failed (${res.code()})")
                throw IllegalStateException(msg)
            }
            val body = res.body() ?: throw IllegalStateException("Empty auth response.")
            val token = body.accessToken
                ?: throw IllegalStateException("Turn OFF 'Confirm email' in Supabase Auth → Providers → Email for instant mobile signup.")
            val userId = body.user?.id ?: throw IllegalStateException("Missing user ID.")

            val profileRes = api.upsertProfile(
                authHeader = bearer(token),
                body = GsProfileUpsertRequest(
                    id = userId,
                    role = safeRole.dbValue,
                    phone = "+91$mobile",
                    fullName = cleanName,
                    preferredLang = lang.code,
                    state = location.state,
                    district = location.district,
                    tehsil = location.tehsil,
                    cityOrVillage = location.cityOrVillage,
                    locality = location.locality,
                    pincode = location.pincode,
                    addressLine = location.addressLine,
                    latitude = location.latitude,
                    longitude = location.longitude,
                ),
            )
            if (!profileRes.isSuccessful) {
                val err = SupabaseClient.parseErrorMessage(profileRes.errorBody()?.string(), "Could not save profile.")
                throw IllegalStateException("Run supabase/gharseva_schema.sql first! ($err)")
            }

            UserSession(
                userId = userId,
                email = email,
                phone = "+91$mobile",
                fullName = cleanName,
                role = safeRole,
                preferredLang = lang,
                location = location,
                accessToken = token,
                refreshToken = body.refreshToken.orEmpty(),
            )
        }
    }

    suspend fun loginWithMobile(
        rawMobile: String,
        password: String,
        fallbackLang: AppLang,
    ): Result<UserSession> = withContext(Dispatchers.IO) {
        runCatching {
            require(isConfigured) { "Supabase keys not configured in Secrets panel." }
            val mobile = normalizeIndianMobile(rawMobile)
                ?: throw IllegalArgumentException("Enter a valid 10-digit Indian mobile number.")
            val email = mobileToSyntheticEmail(mobile)
            val res = api.login(AuthLoginRequest(email = email, password = password))
            if (!res.isSuccessful) {
                val msg = SupabaseClient.parseErrorMessage(res.errorBody()?.string(), "Invalid mobile number or password.")
                throw IllegalStateException(msg)
            }
            val body = res.body() ?: throw IllegalStateException("Empty login response.")
            val token = body.accessToken ?: throw IllegalStateException("Missing access token.")
            val userId = body.user?.id ?: throw IllegalStateException("Missing user ID.")

            val profile = fetchMyProfile(token, userId).getOrNull()
            val role = UserRole.fromDb(profile?.role)
            val lang = if (profile?.preferredLang == AppLang.ENGLISH.code) AppLang.ENGLISH
            else if (profile?.preferredLang == AppLang.HINDI.code) AppLang.HINDI
            else fallbackLang
            val loc = UserLocation(
                state = profile?.state.orEmpty(),
                district = profile?.district.orEmpty(),
                tehsil = profile?.tehsil.orEmpty(),
                cityOrVillage = profile?.cityOrVillage.orEmpty(),
                locality = profile?.locality.orEmpty(),
                pincode = profile?.pincode.orEmpty(),
                addressLine = profile?.addressLine.orEmpty(),
                latitude = profile?.latitude,
                longitude = profile?.longitude,
            )

            UserSession(
                userId = userId,
                email = email,
                phone = profile?.phone?.ifBlank { "+91$mobile" } ?: "+91$mobile",
                fullName = profile?.fullName?.ifBlank { "GharSeva User" } ?: "GharSeva User",
                role = role,
                preferredLang = lang,
                location = loc,
                accessToken = token,
                refreshToken = body.refreshToken.orEmpty(),
            )
        }
    }

    suspend fun refreshSession(session: UserSession): Result<UserSession> = withContext(Dispatchers.IO) {
        runCatching {
            require(session.refreshToken.isNotBlank()) { "No refresh token." }
            val res = api.refreshToken(RefreshTokenRequest(session.refreshToken))
            if (!res.isSuccessful) throw IllegalStateException("Session expired. Please login again.")
            val body = res.body() ?: throw IllegalStateException("Empty refresh response.")
            val token = body.accessToken ?: throw IllegalStateException("Missing token.")
            session.copy(
                accessToken = token,
                refreshToken = body.refreshToken.orEmpty().ifBlank { session.refreshToken },
            )
        }
    }

    suspend fun fetchMyProfile(token: String, userId: String): Result<GsProfileDto?> = withContext(Dispatchers.IO) {
        runCatching {
            val res = api.getProfiles(authHeader = bearer(token), idFilter = "eq.$userId", limit = 1)
            if (!res.isSuccessful) throw IllegalStateException("Profile fetch failed (${res.code()})")
            res.body()?.firstOrNull()
        }
    }

    suspend fun updateProfile(
        session: UserSession,
        fullName: String? = null,
        lang: AppLang? = null,
        location: UserLocation? = null,
        roleSwitch: UserRole? = null,
    ): Result<UserSession> = withContext(Dispatchers.IO) {
        runCatching {
            val safeRole = roleSwitch?.takeIf { it != UserRole.ADMIN }
            val patch = GsProfilePatchRequest(
                fullName = fullName?.trim(),
                preferredLang = lang?.code,
                role = safeRole?.dbValue,
                state = location?.state,
                district = location?.district,
                tehsil = location?.tehsil,
                cityOrVillage = location?.cityOrVillage,
                locality = location?.locality,
                pincode = location?.pincode,
                addressLine = location?.addressLine,
                latitude = location?.latitude,
                longitude = location?.longitude,
            )
            val res = api.updateProfile(bearer(session.accessToken), "eq.${session.userId}", patch)
            if (!res.isSuccessful) {
                val msg = SupabaseClient.parseErrorMessage(res.errorBody()?.string(), "Profile update failed.")
                throw IllegalStateException(msg)
            }
            session.copy(
                fullName = fullName?.trim() ?: session.fullName,
                preferredLang = lang ?: session.preferredLang,
                location = location ?: session.location,
                role = safeRole ?: session.role,
            )
        }
    }

    suspend fun claimFirstAdmin(token: String): Result<Boolean> = withContext(Dispatchers.IO) {
        runCatching {
            val res = api.claimFirstAdmin(bearer(token))
            if (!res.isSuccessful) {
                val msg = SupabaseClient.parseErrorMessage(res.errorBody()?.string(), "Could not claim admin role.")
                throw IllegalStateException(msg)
            }
            res.body() == true
        }
    }

    // ---------- Public Marketplace Data ----------
    suspend fun fetchMarketplace(accessToken: String?): Result<MarketplaceSnapshot> = withContext(Dispatchers.IO) {
        runCatching {
            require(isConfigured) { "Supabase keys not configured." }
            val auth = accessToken?.takeIf { it.isNotBlank() }?.let(::bearer)
            val catsRes = api.getCategories(authHeader = auth)
            if (!catsRes.isSuccessful) {
                val msg = SupabaseClient.parseErrorMessage(catsRes.errorBody()?.string(), "Database error (${catsRes.code()})")
                throw IllegalStateException("Please run supabase/gharseva_schema.sql in Supabase SQL Editor. ($msg)")
            }
            val providersRes = api.getProviders(authHeader = auth)
            val locsRes = api.getLocations(authHeader = auth)
            val couponsRes = api.getCoupons(authHeader = auth)
            val settingsRes = api.getSettings(authHeader = auth)
            val reviewsRes = api.getReviews(authHeader = auth)
            val hasAdminRes = runCatching { api.hasAdmin(authHeader = auth) }.getOrNull()

            MarketplaceSnapshot(
                categories = catsRes.body().orEmpty().mapNotNull(::toCategory),
                providers = providersRes.body().orEmpty().mapNotNull(::toProvider),
                locations = locsRes.body().orEmpty().mapNotNull(::toLocation),
                coupons = couponsRes.body().orEmpty().mapNotNull(::toCoupon),
                settings = settingsRes.body()?.firstOrNull()?.let(::toSettings) ?: MarketplaceSettings(),
                reviews = reviewsRes.body().orEmpty().mapNotNull(::toReview),
                hasAdmin = hasAdminRes?.takeIf { it.isSuccessful }?.body() ?: true,
            )
        }
    }

    // ---------- Authenticated Bundle ----------
    suspend fun fetchUserBundle(session: UserSession): Result<AuthBundle> = withContext(Dispatchers.IO) {
        runCatching {
            val auth = bearer(session.accessToken)
            val bookingsRes = api.getBookings(authHeader = auth)
            val complaintsRes = api.getComplaints(authHeader = auth)
            val myProvRes = api.getProviders(authHeader = auth, userIdFilter = "eq.${session.userId}", limit = 1)
            val adminProfiles = if (session.role == UserRole.ADMIN) {
                api.getProfiles(authHeader = auth, limit = 250).body().orEmpty().mapNotNull(::toAdminProfile)
            } else {
                emptyList()
            }
            AuthBundle(
                bookings = bookingsRes.body().orEmpty().mapNotNull(::toBooking),
                complaints = complaintsRes.body().orEmpty().mapNotNull(::toComplaint),
                myProvider = myProvRes.body()?.firstOrNull()?.let(::toProvider),
                adminProfiles = adminProfiles,
            )
        }
    }

    // ---------- Media Upload (Profile Photo / ID Doc) ----------
    suspend fun uploadMedia(
        accessToken: String,
        userId: String,
        kind: String,
        bytes: ByteArray,
        mimeType: String = "image/jpeg",
    ): Result<String> = withContext(Dispatchers.IO) {
        val ext = if (mimeType.contains("png")) "png" else "jpg"
        val path = "$userId/${kind}_${System.currentTimeMillis()}.$ext"
        SupabaseClient.uploadMediaBytes(accessToken, path, bytes, mimeType)
    }

    // ---------- Provider Actions ----------
    suspend fun registerOrUpdateProvider(
        session: UserSession,
        businessName: String,
        phone: String,
        whatsapp: String,
        categories: List<String>,
        bio: String,
        experienceYears: Int,
        location: UserLocation,
        serviceAreasRaw: String,
        workingHours: String,
        isAvailable: Boolean,
        idDocType: String,
        idDocUrl: String,
        photoUrl: String,
    ): Result<ServiceProvider> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanMobile = normalizeIndianMobile(phone)
                ?: throw IllegalArgumentException("Enter a valid 10-digit mobile number.")
            val cleanWa = normalizeIndianMobile(whatsapp.ifBlank { cleanMobile }) ?: cleanMobile
            require(businessName.trim().length >= 2) { "Enter your shop or full name." }
            require(categories.isNotEmpty()) { "Select at least one service category." }
            require(location.isComplete) { "Complete State, District, Village/City, and 6-digit PIN code." }

            val areas = serviceAreasRaw
                .split(",", "\n")
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .distinct()
                .ifEmpty { listOf(location.cityOrVillage, location.pincode) }

            val res = api.upsertProvider(
                authHeader = bearer(session.accessToken),
                body = GsProviderUpsertRequest(
                    userId = session.userId,
                    businessName = businessName.trim(),
                    ownerName = session.fullName,
                    phone = "+91$cleanMobile",
                    whatsapp = "91$cleanWa",
                    categories = categories,
                    bio = bio.trim(),
                    experienceYears = experienceYears.coerceIn(0, 60),
                    state = location.state,
                    district = location.district,
                    tehsil = location.tehsil,
                    cityOrVillage = location.cityOrVillage,
                    pincode = location.pincode,
                    serviceAreas = areas,
                    workingHours = workingHours.trim().ifBlank { "08:00 AM - 08:00 PM" },
                    isAvailable = isAvailable,
                    idDocType = idDocType,
                    idDocUrl = idDocUrl,
                    photoUrl = photoUrl,
                ),
            )
            if (!res.isSuccessful) {
                val msg = SupabaseClient.parseErrorMessage(res.errorBody()?.string(), "Provider registration failed.")
                throw IllegalStateException(msg)
            }
            val dto = res.body()?.firstOrNull() ?: throw IllegalStateException("Empty provider response.")
            // Upgrade profile role to provider so dashboard unlocks seamlessly
            runCatching {
                api.updateProfile(
                    bearer(session.accessToken),
                    "eq.${session.userId}",
                    GsProfilePatchRequest(role = UserRole.PROVIDER.dbValue),
                )
            }
            toProvider(dto) ?: throw IllegalStateException("Invalid provider record.")
        }
    }

    suspend fun toggleProviderAvailability(
        token: String,
        providerUserId: String,
        isAvailable: Boolean,
        workingHours: String? = null,
    ): Result<ServiceProvider> = withContext(Dispatchers.IO) {
        runCatching {
            val res = api.updateProvider(
                authHeader = bearer(token),
                userIdFilter = "eq.$providerUserId",
                body = GsProviderPatchRequest(isAvailable = isAvailable, workingHours = workingHours),
            )
            if (!res.isSuccessful) {
                throw IllegalStateException(SupabaseClient.parseErrorMessage(res.errorBody()?.string(), "Update failed."))
            }
            toProvider(res.body()?.firstOrNull() ?: throw IllegalStateException("Not found."))!!
        }
    }

    // ---------- Booking Actions ----------
    suspend fun createBooking(
        session: UserSession,
        category: ServiceCategory,
        provider: ServiceProvider?,
        bookingType: String,
        scheduledDate: String,
        scheduledTime: String,
        coupon: CouponItem?,
        settings: MarketplaceSettings,
        paymentMethod: String,
        customerName: String,
        customerPhone: String,
        location: UserLocation,
        notes: String,
    ): Result<Booking> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanPhone = normalizeIndianMobile(customerPhone)
                ?: throw IllegalArgumentException("Enter a valid 10-digit contact number.")
            require(customerName.trim().length >= 2) { "Enter customer name." }
            require(location.isComplete) { "Enter State, District, Village/City and 6-digit PIN code." }
            require(location.addressLine.trim().length >= 3) { "Enter house/landmark address." }

            val base = category.basePriceInr
            val discount = coupon?.computeDiscount(base) ?: 0.0
            val finalPrice = (base - discount).coerceAtLeast(0.0)
            val commission = if (settings.marketplaceFreeMode) 0.0 else (finalPrice * settings.defaultCommissionPercent / 100.0)

            val res = api.createBooking(
                authHeader = bearer(session.accessToken),
                body = GsBookingCreateRequest(
                    customerId = session.userId,
                    providerId = provider?.userId,
                    providerName = provider?.businessName.orEmpty(),
                    providerPhone = provider?.phone.orEmpty(),
                    categorySlug = category.slug,
                    serviceNameEn = category.nameEn,
                    serviceNameHi = category.nameHi,
                    bookingType = bookingType,
                    scheduledDate = scheduledDate,
                    scheduledTime = scheduledTime,
                    status = "pending",
                    priceInr = base,
                    discountInr = discount,
                    commissionInr = commission,
                    finalPriceInr = finalPrice,
                    couponCode = if (discount > 0) coupon?.code.orEmpty() else "",
                    paymentMethod = paymentMethod,
                    paymentStatus = "pending",
                    customerName = customerName.trim(),
                    customerPhone = "+91$cleanPhone",
                    state = location.state,
                    district = location.district,
                    tehsil = location.tehsil,
                    cityOrVillage = location.cityOrVillage,
                    locality = location.locality,
                    pincode = location.pincode,
                    addressLine = location.addressLine.trim(),
                    notes = notes.trim(),
                ),
            )
            if (!res.isSuccessful) {
                throw IllegalStateException(SupabaseClient.parseErrorMessage(res.errorBody()?.string(), "Booking failed."))
            }
            toBooking(res.body()?.firstOrNull() ?: throw IllegalStateException("Empty booking response."))!!
        }
    }

    suspend fun updateBookingStatus(
        token: String,
        bookingId: Long,
        status: BookingStatus,
        assignProvider: ServiceProvider? = null,
        cancelReason: String? = null,
        paymentStatus: String? = null,
    ): Result<Booking> = withContext(Dispatchers.IO) {
        runCatching {
            val res = api.updateBooking(
                authHeader = bearer(token),
                idFilter = "eq.$bookingId",
                body = GsBookingPatchRequest(
                    status = status.dbValue,
                    providerId = assignProvider?.userId,
                    providerName = assignProvider?.businessName,
                    providerPhone = assignProvider?.phone,
                    cancelReason = cancelReason,
                    paymentStatus = paymentStatus,
                ),
            )
            if (!res.isSuccessful) {
                throw IllegalStateException(SupabaseClient.parseErrorMessage(res.errorBody()?.string(), "Booking update failed."))
            }
            toBooking(res.body()?.firstOrNull() ?: throw IllegalStateException("Booking not found."))!!
        }
    }

    // ---------- Reviews & Complaints ----------
    suspend fun submitReview(
        session: UserSession,
        bookingId: Long,
        providerId: String,
        rating: Int,
        comment: String,
    ): Result<ReviewItem> = withContext(Dispatchers.IO) {
        runCatching {
            require(rating in 1..5) { "Select rating between 1 and 5 stars." }
            val res = api.createReview(
                authHeader = bearer(session.accessToken),
                body = GsReviewCreateRequest(
                    bookingId = bookingId,
                    customerId = session.userId,
                    customerName = session.fullName,
                    providerId = providerId,
                    rating = rating,
                    comment = comment.trim(),
                ),
            )
            if (!res.isSuccessful) {
                throw IllegalStateException(SupabaseClient.parseErrorMessage(res.errorBody()?.string(), "Review failed."))
            }
            toReview(res.body()?.firstOrNull() ?: throw IllegalStateException("Empty review."))!!
        }
    }

    suspend fun submitComplaint(
        session: UserSession,
        bookingId: Long?,
        subject: String,
        description: String,
    ): Result<ComplaintItem> = withContext(Dispatchers.IO) {
        runCatching {
            require(subject.trim().length >= 3) { "Enter a short subject." }
            require(description.trim().length >= 5) { "Describe your issue briefly." }
            val res = api.createComplaint(
                authHeader = bearer(session.accessToken),
                body = GsComplaintCreateRequest(
                    userId = session.userId,
                    userName = session.fullName,
                    userPhone = session.phone,
                    bookingId = bookingId,
                    subject = subject.trim(),
                    description = description.trim(),
                ),
            )
            if (!res.isSuccessful) {
                throw IllegalStateException(SupabaseClient.parseErrorMessage(res.errorBody()?.string(), "Complaint failed."))
            }
            toComplaint(res.body()?.firstOrNull() ?: throw IllegalStateException("Empty complaint."))!!
        }
    }

    // ---------- Admin Actions ----------
    suspend fun adminVerifyProvider(
        token: String,
        providerId: Long,
        status: VerificationStatus,
        adminNote: String,
    ): Result<ServiceProvider> = withContext(Dispatchers.IO) {
        runCatching {
            val res = api.updateProvider(
                authHeader = bearer(token),
                idFilter = "eq.$providerId",
                body = GsProviderPatchRequest(verificationStatus = status.dbValue, adminNote = adminNote.trim()),
            )
            if (!res.isSuccessful) {
                throw IllegalStateException(SupabaseClient.parseErrorMessage(res.errorBody()?.string(), "Verification update failed."))
            }
            toProvider(res.body()?.firstOrNull() ?: throw IllegalStateException("Provider missing."))!!
        }
    }

    suspend fun adminAddCategory(
        token: String,
        nameEn: String,
        nameHi: String,
        priceInr: Double,
        descriptionEn: String,
        iconKey: String,
    ): Result<ServiceCategory> = withContext(Dispatchers.IO) {
        runCatching {
            require(nameEn.isNotBlank() && nameHi.isNotBlank()) { "Enter English and Hindi names." }
            require(priceInr >= 0) { "Enter a valid price." }
            val res = api.createCategory(
                authHeader = bearer(token),
                body = GsCategoryCreateRequest(
                    slug = slugify(nameEn),
                    nameEn = nameEn.trim(),
                    nameHi = nameHi.trim(),
                    descriptionEn = descriptionEn.trim(),
                    descriptionHi = descriptionEn.trim(),
                    iconKey = iconKey,
                    basePriceInr = priceInr,
                ),
            )
            if (!res.isSuccessful) {
                throw IllegalStateException(SupabaseClient.parseErrorMessage(res.errorBody()?.string(), "Category add failed."))
            }
            toCategory(res.body()?.firstOrNull() ?: throw IllegalStateException("Empty category."))!!
        }
    }

    suspend fun adminUpdateCategory(
        token: String,
        categoryId: Long,
        priceInr: Double? = null,
        isActive: Boolean? = null,
    ): Result<ServiceCategory> = withContext(Dispatchers.IO) {
        runCatching {
            val res = api.updateCategory(
                authHeader = bearer(token),
                idFilter = "eq.$categoryId",
                body = GsCategoryPatchRequest(basePriceInr = priceInr, isActive = isActive),
            )
            if (!res.isSuccessful) {
                throw IllegalStateException(SupabaseClient.parseErrorMessage(res.errorBody()?.string(), "Category update failed."))
            }
            toCategory(res.body()?.firstOrNull() ?: throw IllegalStateException("Missing category."))!!
        }
    }

    suspend fun adminAddLocation(
        token: String,
        state: String,
        district: String,
        tehsil: String,
        placeName: String,
        placeType: String,
        pincode: String,
    ): Result<LocationDirectoryItem> = withContext(Dispatchers.IO) {
        runCatching {
            require(state.isNotBlank() && district.isNotBlank() && placeName.isNotBlank()) { "Fill state, district, and place name." }
            require(pincode.length == 6 && pincode.all { it.isDigit() }) { "Enter valid 6-digit PIN code." }
            val res = api.createLocation(
                authHeader = bearer(token),
                body = GsLocationCreateRequest(
                    state = state.trim(),
                    district = district.trim(),
                    tehsil = tehsil.trim(),
                    placeName = placeName.trim(),
                    placeType = placeType,
                    pincode = pincode.trim(),
                ),
            )
            if (!res.isSuccessful) {
                throw IllegalStateException(SupabaseClient.parseErrorMessage(res.errorBody()?.string(), "Location add failed."))
            }
            toLocation(res.body()?.firstOrNull() ?: throw IllegalStateException("Empty location."))!!
        }
    }

    suspend fun adminAddCoupon(
        token: String,
        code: String,
        titleEn: String,
        titleHi: String,
        discountPercent: Double,
        maxDiscountInr: Double,
        minOrderInr: Double,
    ): Result<CouponItem> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanCode = code.trim().uppercase().filter { it.isLetterOrDigit() }
            require(cleanCode.length >= 3) { "Coupon code must be at least 3 chars." }
            require(discountPercent in 1.0..90.0) { "Discount must be 1% to 90%." }
            val res = api.createCoupon(
                authHeader = bearer(token),
                body = GsCouponCreateRequest(
                    code = cleanCode,
                    titleEn = titleEn.trim().ifBlank { "$discountPercent% Off" },
                    titleHi = titleHi.trim().ifBlank { "$discountPercent% छूट" },
                    discountPercent = discountPercent,
                    maxDiscountInr = maxDiscountInr.coerceAtLeast(0.0),
                    minOrderInr = minOrderInr.coerceAtLeast(0.0),
                ),
            )
            if (!res.isSuccessful) {
                throw IllegalStateException(SupabaseClient.parseErrorMessage(res.errorBody()?.string(), "Coupon add failed."))
            }
            toCoupon(res.body()?.firstOrNull() ?: throw IllegalStateException("Empty coupon."))!!
        }
    }

    suspend fun adminToggleCoupon(token: String, id: Long, active: Boolean): Result<CouponItem> = withContext(Dispatchers.IO) {
        runCatching {
            val res = api.updateCoupon(bearer(token), "eq.$id", GsCouponPatchRequest(active))
            if (!res.isSuccessful) throw IllegalStateException("Coupon toggle failed.")
            toCoupon(res.body()?.firstOrNull() ?: throw IllegalStateException("Missing coupon."))!!
        }
    }

    suspend fun adminUpdateSettings(token: String, settings: MarketplaceSettings): Result<MarketplaceSettings> = withContext(Dispatchers.IO) {
        runCatching {
            val res = api.updateSettings(
                authHeader = bearer(token),
                body = GsSettingsPatchRequest(
                    defaultCommissionPercent = settings.defaultCommissionPercent.coerceIn(0.0, 50.0),
                    marketplaceFreeMode = settings.marketplaceFreeMode,
                    supportPhone = settings.supportPhone.trim(),
                    supportWhatsapp = settings.supportWhatsapp.filter { it.isDigit() },
                ),
            )
            if (!res.isSuccessful) throw IllegalStateException("Settings update failed.")
            res.body()?.firstOrNull()?.let(::toSettings) ?: settings
        }
    }

    suspend fun adminResolveComplaint(
        token: String,
        id: Long,
        status: String,
        reply: String,
    ): Result<ComplaintItem> = withContext(Dispatchers.IO) {
        runCatching {
            val res = api.updateComplaint(
                authHeader = bearer(token),
                idFilter = "eq.$id",
                body = GsComplaintPatchRequest(status = status, adminReply = reply.trim()),
            )
            if (!res.isSuccessful) throw IllegalStateException("Complaint update failed.")
            toComplaint(res.body()?.firstOrNull() ?: throw IllegalStateException("Missing complaint."))!!
        }
    }

    // ---------- DTO Mappers ----------
    private fun toCategory(d: GsCategoryDto): ServiceCategory? {
        val id = d.id ?: return null
        val slug = d.slug ?: return null
        return ServiceCategory(
            id = id,
            slug = slug,
            nameEn = d.nameEn.orEmpty(),
            nameHi = d.nameHi.orEmpty().ifBlank { d.nameEn.orEmpty() },
            descriptionEn = d.descriptionEn.orEmpty(),
            descriptionHi = d.descriptionHi.orEmpty().ifBlank { d.descriptionEn.orEmpty() },
            iconKey = d.iconKey.orEmpty().ifBlank { "build" },
            basePriceInr = d.basePriceInr ?: 199.0,
            isActive = d.isActive ?: true,
            sortOrder = d.sortOrder ?: 0,
        )
    }

    private fun toLocation(d: GsLocationDto): LocationDirectoryItem? {
        val id = d.id ?: return null
        return LocationDirectoryItem(
            id = id,
            state = d.state.orEmpty(),
            district = d.district.orEmpty(),
            tehsil = d.tehsil.orEmpty(),
            placeName = d.placeName.orEmpty(),
            placeType = d.placeType.orEmpty().ifBlank { "Village" },
            pincode = d.pincode.orEmpty(),
            isActive = d.isActive ?: true,
        )
    }

    private fun toProvider(d: GsProviderDto): ServiceProvider? {
        val id = d.id ?: return null
        val uid = d.userId ?: return null
        return ServiceProvider(
            id = id,
            userId = uid,
            businessName = d.businessName.orEmpty(),
            ownerName = d.ownerName.orEmpty(),
            phone = d.phone.orEmpty(),
            whatsapp = d.whatsapp.orEmpty(),
            categories = d.categories.orEmpty(),
            bio = d.bio.orEmpty(),
            experienceYears = d.experienceYears ?: 0,
            state = d.state.orEmpty(),
            district = d.district.orEmpty(),
            tehsil = d.tehsil.orEmpty(),
            cityOrVillage = d.cityOrVillage.orEmpty(),
            pincode = d.pincode.orEmpty(),
            serviceAreas = d.serviceAreas.orEmpty(),
            workingHours = d.workingHours.orEmpty().ifBlank { "08:00 AM - 08:00 PM" },
            isAvailable = d.isAvailable ?: true,
            verificationStatus = VerificationStatus.fromDb(d.verificationStatus),
            adminNote = d.adminNote.orEmpty(),
            idDocType = d.idDocType.orEmpty().ifBlank { "Aadhaar Card" },
            idDocUrl = d.idDocUrl.orEmpty(),
            photoUrl = d.photoUrl.orEmpty(),
            ratingAvg = d.ratingAvg ?: 0.0,
            ratingsCount = d.ratingsCount ?: 0,
            completedJobs = d.completedJobs ?: 0,
            totalEarningsInr = d.totalEarningsInr ?: 0.0,
        )
    }

    private fun toBooking(d: GsBookingDto): Booking? {
        val id = d.id ?: return null
        return Booking(
            id = id,
            customerId = d.customerId.orEmpty(),
            providerId = d.providerId,
            providerName = d.providerName.orEmpty(),
            providerPhone = d.providerPhone.orEmpty(),
            categorySlug = d.categorySlug.orEmpty(),
            serviceNameEn = d.serviceNameEn.orEmpty(),
            serviceNameHi = d.serviceNameHi.orEmpty().ifBlank { d.serviceNameEn.orEmpty() },
            bookingType = d.bookingType.orEmpty().ifBlank { "instant" },
            scheduledDate = d.scheduledDate.orEmpty(),
            scheduledTime = d.scheduledTime.orEmpty(),
            status = BookingStatus.fromDb(d.status),
            priceInr = d.priceInr ?: 0.0,
            discountInr = d.discountInr ?: 0.0,
            commissionInr = d.commissionInr ?: 0.0,
            finalPriceInr = d.finalPriceInr ?: 0.0,
            couponCode = d.couponCode.orEmpty(),
            paymentMethod = d.paymentMethod.orEmpty().ifBlank { "cash" },
            paymentStatus = d.paymentStatus.orEmpty().ifBlank { "pending" },
            customerName = d.customerName.orEmpty(),
            customerPhone = d.customerPhone.orEmpty(),
            state = d.state.orEmpty(),
            district = d.district.orEmpty(),
            tehsil = d.tehsil.orEmpty(),
            cityOrVillage = d.cityOrVillage.orEmpty(),
            locality = d.locality.orEmpty(),
            pincode = d.pincode.orEmpty(),
            addressLine = d.addressLine.orEmpty(),
            notes = d.notes.orEmpty(),
            cancelReason = d.cancelReason.orEmpty(),
            ratingSubmitted = d.ratingSubmitted ?: false,
            createdAt = d.createdAt.orEmpty(),
        )
    }

    private fun toReview(d: GsReviewDto): ReviewItem? {
        val id = d.id ?: return null
        return ReviewItem(
            id = id,
            bookingId = d.bookingId ?: 0L,
            customerId = d.customerId.orEmpty(),
            customerName = d.customerName.orEmpty(),
            providerId = d.providerId.orEmpty(),
            rating = d.rating ?: 5,
            comment = d.comment.orEmpty(),
            createdAt = d.createdAt.orEmpty(),
        )
    }

    private fun toComplaint(d: GsComplaintDto): ComplaintItem? {
        val id = d.id ?: return null
        return ComplaintItem(
            id = id,
            userId = d.userId.orEmpty(),
            userName = d.userName.orEmpty(),
            userPhone = d.userPhone.orEmpty(),
            bookingId = d.bookingId,
            subject = d.subject.orEmpty(),
            description = d.description.orEmpty(),
            status = d.status.orEmpty().ifBlank { "open" },
            adminReply = d.adminReply.orEmpty(),
            createdAt = d.createdAt.orEmpty(),
        )
    }

    private fun toCoupon(d: GsCouponDto): CouponItem? {
        val id = d.id ?: return null
        val code = d.code ?: return null
        return CouponItem(
            id = id,
            code = code,
            titleEn = d.titleEn.orEmpty(),
            titleHi = d.titleHi.orEmpty().ifBlank { d.titleEn.orEmpty() },
            discountPercent = d.discountPercent ?: 0.0,
            maxDiscountInr = d.maxDiscountInr ?: 0.0,
            minOrderInr = d.minOrderInr ?: 0.0,
            isActive = d.isActive ?: true,
        )
    }

    private fun toSettings(d: GsSettingsDto): MarketplaceSettings = MarketplaceSettings(
        defaultCommissionPercent = d.defaultCommissionPercent ?: 0.0,
        marketplaceFreeMode = d.marketplaceFreeMode ?: true,
        supportPhone = d.supportPhone.orEmpty().ifBlank { "+919999999999" },
        supportWhatsapp = d.supportWhatsapp.orEmpty().ifBlank { "919999999999" },
    )

    private fun toAdminProfile(d: GsProfileDto): AdminProfileItem? {
        val id = d.id ?: return null
        return AdminProfileItem(
            id = id,
            role = UserRole.fromDb(d.role),
            phone = d.phone.orEmpty(),
            fullName = d.fullName.orEmpty(),
            state = d.state.orEmpty(),
            district = d.district.orEmpty(),
            cityOrVillage = d.cityOrVillage.orEmpty(),
            pincode = d.pincode.orEmpty(),
        )
    }
}
