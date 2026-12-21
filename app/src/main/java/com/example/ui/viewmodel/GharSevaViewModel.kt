package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.SessionStore
import com.example.data.repository.GharSevaRepository
import com.example.domain.data.IndiaLocations
import com.example.domain.model.AdminAnalytics
import com.example.domain.model.AdminProfileItem
import com.example.domain.model.AppLang
import com.example.domain.model.Booking
import com.example.domain.model.BookingStatus
import com.example.domain.model.ComplaintItem
import com.example.domain.model.CouponItem
import com.example.domain.model.LocationDirectoryItem
import com.example.domain.model.MainTab
import com.example.domain.model.MarketplaceSettings
import com.example.domain.model.ReviewItem
import com.example.domain.model.ServiceCategory
import com.example.domain.model.ServiceProvider
import com.example.domain.model.ThemePreference
import com.example.domain.model.UserLocation
import com.example.domain.model.UserRole
import com.example.domain.model.UserSession
import com.example.domain.model.VerificationStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AuthMode {
    LOGIN,
    SIGNUP,
}

data class GharSevaUiState(
    val isSupabaseConfigured: Boolean = false,
    val isInitializing: Boolean = true,
    val isLoading: Boolean = false,
    val isBusy: Boolean = false,
    val lang: AppLang = AppLang.HINDI,
    val themePreference: ThemePreference = ThemePreference.LIGHT,
    val session: UserSession? = null,
    val savedLocation: UserLocation = UserLocation(),
    val currentTab: MainTab = MainTab.HOME,
    val searchQuery: String = "",
    val selectedCategoryFilter: String? = null,
    // Public marketplace data
    val categories: List<ServiceCategory> = emptyList(),
    val providers: List<ServiceProvider> = emptyList(),
    val locations: List<LocationDirectoryItem> = emptyList(),
    val coupons: List<CouponItem> = emptyList(),
    val settings: MarketplaceSettings = MarketplaceSettings(),
    val reviews: List<ReviewItem> = emptyList(),
    val hasAdmin: Boolean = true,
    // Auth & user data
    val authMode: AuthMode = AuthMode.LOGIN,
    val showAuthScreen: Boolean = false,
    val bookings: List<Booking> = emptyList(),
    val complaints: List<ComplaintItem> = emptyList(),
    val myProvider: ServiceProvider? = null,
    val adminProfiles: List<AdminProfileItem> = emptyList(),
    // Overlays / modals
    val showLocationSheet: Boolean = false,
    val bookingTargetCategory: ServiceCategory? = null,
    val bookingTargetProvider: ServiceProvider? = null,
    val showSupportScreen: Boolean = false,
    val showDbSetupDialog: Boolean = false,
    val voiceAlertsEnabled: Boolean = true,
    val activeOrderAlert: Booking? = null,
    val activeOrderAlertIsDemo: Boolean = false,
    val voiceAnnouncement: String? = null,
    val customerStatusNotification: Pair<Int, String>? = null,
    val errorMessage: String? = null,
    val snackbarMessage: String? = null,
) {
    val activeLocation: UserLocation
        get() = session?.location?.takeIf { it.state.isNotBlank() } ?: savedLocation

    val activeCategories: List<ServiceCategory>
        get() = categories.filter { it.isActive }

    val filteredCategories: List<ServiceCategory>
        get() {
            val q = searchQuery.trim().lowercase()
            if (q.isEmpty()) return activeCategories
            return activeCategories.filter {
                it.nameEn.lowercase().contains(q) ||
                    it.nameHi.lowercase().contains(q) ||
                    it.descriptionEn.lowercase().contains(q) ||
                    it.descriptionHi.lowercase().contains(q)
            }
        }

    val nearbyApprovedProviders: List<ServiceProvider>
        get() {
            val approved = providers.filter { it.verificationStatus == VerificationStatus.APPROVED }
            val catFilter = selectedCategoryFilter
            val byCategory = if (catFilter.isNullOrBlank()) approved else approved.filter { catFilter in it.categories }
            val loc = activeLocation
            if (loc.state.isBlank()) return byCategory
            val exactLocal = byCategory.filter { it.servesLocation(loc) }
            val others = byCategory.filterNot { it.servesLocation(loc) }
            return exactLocal + others
        }

    val myCustomerBookings: List<Booking>
        get() {
            val uid = session?.userId ?: return emptyList()
            return bookings.filter { it.customerId == uid }
        }

    val incomingProviderJobs: List<Booking>
        get() {
            val uid = session?.userId ?: return emptyList()
            val myCats = myProvider?.categories.orEmpty().toSet()
            return bookings.filter { b ->
                b.status == BookingStatus.PENDING &&
                    (b.providerId == uid || (b.providerId == null && (myCats.isEmpty() || b.categorySlug in myCats)))
            }
        }

    val activeProviderJobs: List<Booking>
        get() {
            val uid = session?.userId ?: return emptyList()
            return bookings.filter { b -> b.providerId == uid && b.status != BookingStatus.PENDING }
        }

    val myProviderReviews: List<ReviewItem>
        get() {
            val uid = session?.userId ?: return emptyList()
            return reviews.filter { it.providerId == uid }
        }

    val adminAnalytics: AdminAnalytics
        get() = AdminAnalytics(
            totalCustomers = adminProfiles.count { it.role == UserRole.CUSTOMER },
            totalProviders = providers.size,
            pendingProviders = providers.count { it.verificationStatus == VerificationStatus.PENDING },
            approvedProviders = providers.count { it.verificationStatus == VerificationStatus.APPROVED },
            totalBookings = bookings.size,
            activeBookings = bookings.count {
                it.status in setOf(BookingStatus.PENDING, BookingStatus.ACCEPTED, BookingStatus.ON_THE_WAY, BookingStatus.IN_PROGRESS)
            },
            completedBookings = bookings.count { it.status == BookingStatus.COMPLETED },
            cancelledBookings = bookings.count { it.status in setOf(BookingStatus.CANCELLED, BookingStatus.REJECTED) },
            grossMerchandiseValueInr = bookings.filter { it.status == BookingStatus.COMPLETED }.sumOf { it.finalPriceInr },
            totalCommissionInr = bookings.filter { it.status == BookingStatus.COMPLETED }.sumOf { it.commissionInr },
            openComplaints = complaints.count { it.status != "resolved" },
        )
}

class GharSevaViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = GharSevaRepository()
    private val store = SessionStore(application.applicationContext)
    private var initialBookingsSeeded = false
    private val seenPendingOrderIds = mutableSetOf<Long>()
    private val seenBookingStatuses = mutableMapOf<Long, BookingStatus>()

    private val _uiState = MutableStateFlow(
        GharSevaUiState(isSupabaseConfigured = repo.isConfigured),
    )
    val uiState: StateFlow<GharSevaUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            store.langFlow.collectLatest { lang ->
                _uiState.update { it.copy(lang = lang) }
            }
        }
        viewModelScope.launch {
            store.themePreferenceFlow.collectLatest { pref ->
                _uiState.update { it.copy(themePreference = pref) }
            }
        }
        viewModelScope.launch {
            store.savedLocationFlow.collectLatest { loc ->
                _uiState.update { it.copy(savedLocation = loc) }
            }
        }
        viewModelScope.launch {
            store.voiceAlertsEnabledFlow.collectLatest { enabled ->
                _uiState.update { it.copy(voiceAlertsEnabled = enabled) }
            }
        }
        viewModelScope.launch {
            val savedSession = store.getSession()
            _uiState.update { it.copy(session = savedSession, isInitializing = false) }
            refreshAll(silent = false)
            if (savedSession != null) {
                refreshTokenIfNeeded(savedSession)
            }
            // Fast Ola/Uber-style polling for live new orders & booking status updates every 6s
            while (true) {
                delay(6_000L)
                if (_uiState.value.session != null && _uiState.value.isSupabaseConfigured) {
                    refreshAll(silent = true)
                }
            }
        }
    }

    private suspend fun refreshTokenIfNeeded(current: UserSession) {
        repo.refreshSession(current).onSuccess { fresh ->
            store.saveSession(fresh)
            _uiState.update { it.copy(session = fresh) }
            refreshAll(silent = true)
        }
    }

    fun refreshAll(silent: Boolean = false) {
        if (!repo.isConfigured) {
            _uiState.update { it.copy(isLoading = false, showDbSetupDialog = false) }
            return
        }
        viewModelScope.launch {
            if (!silent) _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val session = _uiState.value.session
            repo.fetchMarketplace(session?.accessToken)
                .onSuccess { snap ->
                    _uiState.update {
                        it.copy(
                            categories = snap.categories,
                            providers = snap.providers,
                            locations = snap.locations,
                            coupons = snap.coupons,
                            settings = snap.settings,
                            reviews = snap.reviews,
                            hasAdmin = snap.hasAdmin,
                            isLoading = false,
                            errorMessage = null,
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = if (silent) it.errorMessage else err.message,
                        )
                    }
                }

            if (session != null) {
                repo.fetchMyProfile(session.accessToken, session.userId).onSuccess { profile ->
                    if (profile != null) {
                        val syncedRole = UserRole.fromDb(profile.role)
                        if (syncedRole != session.role) {
                            val updated = session.copy(role = syncedRole)
                            store.saveSession(updated)
                            _uiState.update { it.copy(session = updated) }
                        }
                    }
                }
                val latestSession = _uiState.value.session ?: session
                repo.fetchUserBundle(latestSession).onSuccess { bundle ->
                    val currentState = _uiState.value
                    val provider = bundle.myProvider ?: currentState.myProvider
                    var triggeredOrder: Booking? = null
                    var statusNotif: Pair<Int, String>? = null
                    var spokenUpdate: String? = null

                    if (!initialBookingsSeeded) {
                        bundle.bookings.forEach { b ->
                            seenPendingOrderIds.add(b.id)
                            seenBookingStatuses[b.id] = b.status
                        }
                        initialBookingsSeeded = true
                    } else {
                        // Detect brand new incoming city/area orders for online providers
                        if (provider != null && provider.isAvailable && currentState.activeOrderAlert == null) {
                            val myCats = provider.categories.toSet()
                            val provLoc = UserLocation(
                                state = provider.state,
                                district = provider.district,
                                cityOrVillage = provider.cityOrVillage,
                                pincode = provider.pincode,
                            )
                            triggeredOrder = bundle.bookings.firstOrNull { b ->
                                b.status == BookingStatus.PENDING &&
                                    b.id !in seenPendingOrderIds &&
                                    b.customerId != latestSession.userId &&
                                    (b.providerId == latestSession.userId || (
                                        b.providerId == null &&
                                            (myCats.isEmpty() || b.categorySlug in myCats) &&
                                            (provLoc.state.isBlank() || provider.servesLocation(
                                                UserLocation(
                                                    state = b.state,
                                                    district = b.district,
                                                    cityOrVillage = b.cityOrVillage,
                                                    pincode = b.pincode,
                                                ),
                                            ))
                                        ))
                            }
                        }

                        // Detect status transitions for customer bookings
                        bundle.bookings.firstOrNull { b ->
                            b.customerId == latestSession.userId &&
                                seenBookingStatuses[b.id] != null &&
                                seenBookingStatuses[b.id] != b.status
                        }?.let { changed ->
                            val msg = if (currentState.lang == AppLang.HINDI) {
                                "बुकिंग #${changed.id} अपडेट: ${changed.localizedServiceName(currentState.lang)} अब ${changed.status.name.replace('_', ' ')} है।"
                            } else {
                                "Booking #${changed.id} (${changed.serviceNameEn}) is now ${changed.status.dbValue.replace('_', ' ')}."
                            }
                            statusNotif = changed.id.toInt() to msg
                            if (currentState.voiceAlertsEnabled) spokenUpdate = msg
                        }

                        bundle.bookings.forEach { b ->
                            seenPendingOrderIds.add(b.id)
                            seenBookingStatuses[b.id] = b.status
                        }
                    }

                    _uiState.update {
                        it.copy(
                            bookings = bundle.bookings,
                            complaints = bundle.complaints,
                            myProvider = bundle.myProvider,
                            adminProfiles = bundle.adminProfiles,
                            activeOrderAlert = triggeredOrder ?: it.activeOrderAlert,
                            activeOrderAlertIsDemo = if (triggeredOrder != null) false else it.activeOrderAlertIsDemo,
                            customerStatusNotification = statusNotif ?: it.customerStatusNotification,
                            voiceAnnouncement = spokenUpdate ?: it.voiceAnnouncement,
                        )
                    }
                }
            }
        }
    }

    // ---------- Navigation & UI ----------
    fun selectTab(tab: MainTab) {
        _uiState.update { it.copy(currentTab = tab, showSupportScreen = false) }
        if (tab == MainTab.BOOKINGS || tab == MainTab.PROVIDER || tab == MainTab.ADMIN) {
            refreshAll(silent = true)
        }
    }

    fun openAuthScreen(mode: AuthMode = AuthMode.LOGIN) {
        _uiState.update { it.copy(showAuthScreen = true, authMode = mode, errorMessage = null) }
    }

    fun closeAuthScreen() {
        _uiState.update { it.copy(showAuthScreen = false, errorMessage = null) }
    }

    fun toggleAuthMode() {
        _uiState.update {
            it.copy(
                authMode = if (it.authMode == AuthMode.LOGIN) AuthMode.SIGNUP else AuthMode.LOGIN,
                errorMessage = null,
            )
        }
    }

    fun toggleLanguage() {
        val next = if (_uiState.value.lang == AppLang.HINDI) AppLang.ENGLISH else AppLang.HINDI
        _uiState.update { it.copy(lang = next) }
        viewModelScope.launch {
            store.setLanguage(next)
            _uiState.value.session?.let { s ->
                repo.updateProfile(s, lang = next).onSuccess { store.saveSession(it) }
            }
        }
    }

    fun setThemePreference(pref: ThemePreference) {
        viewModelScope.launch { store.setThemePreference(pref) }
    }

    fun setSearchQuery(q: String) {
        _uiState.update { it.copy(searchQuery = q) }
    }

    fun selectCategoryFilter(slug: String?) {
        _uiState.update { it.copy(selectedCategoryFilter = slug) }
    }

    fun openLocationSheet() {
        _uiState.update { it.copy(showLocationSheet = true) }
    }

    fun closeLocationSheet() {
        _uiState.update { it.copy(showLocationSheet = false) }
    }

    fun openBookingSheet(category: ServiceCategory, provider: ServiceProvider? = null) {
        if (_uiState.value.session == null) {
            _uiState.update {
                it.copy(
                    showAuthScreen = true,
                    authMode = AuthMode.LOGIN,
                    snackbarMessage = if (it.lang == AppLang.HINDI) {
                        "बुकिंग करने के लिए मोबाइल नंबर से लॉग इन करें"
                    } else {
                        "Please login with your mobile number to book"
                    },
                )
            }
            return
        }
        _uiState.update { it.copy(bookingTargetCategory = category, bookingTargetProvider = provider) }
    }

    fun closeBookingSheet() {
        _uiState.update { it.copy(bookingTargetCategory = null, bookingTargetProvider = null) }
    }

    fun openSupportScreen() {
        _uiState.update { it.copy(showSupportScreen = true) }
    }

    fun closeSupportScreen() {
        _uiState.update { it.copy(showSupportScreen = false) }
    }

    fun setShowDbSetupDialog(show: Boolean) {
        _uiState.update { it.copy(showDbSetupDialog = show) }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun showMessage(msg: String) {
        _uiState.update { it.copy(snackbarMessage = msg) }
    }

    fun setVoiceAlertsEnabled(enabled: Boolean) {
        _uiState.update { it.copy(voiceAlertsEnabled = enabled) }
        viewModelScope.launch { store.setVoiceAlertsEnabled(enabled) }
    }

    fun announceText(text: String) {
        _uiState.update { it.copy(voiceAnnouncement = text) }
    }

    fun clearVoiceAnnouncement() {
        _uiState.update { it.copy(voiceAnnouncement = null) }
    }

    fun clearCustomerStatusNotification() {
        _uiState.update { it.copy(customerStatusNotification = null) }
    }

    fun dismissOrderAlert() {
        _uiState.update { it.copy(activeOrderAlert = null, activeOrderAlertIsDemo = false) }
    }

    fun triggerTestOrderAlert() {
        val state = _uiState.value
        val loc = state.activeLocation
        val city = loc.cityOrVillage.ifBlank { state.myProvider?.cityOrVillage ?: "Lucknow" }
        val district = loc.district.ifBlank { state.myProvider?.district ?: "Lucknow" }
        val pin = loc.pincode.ifBlank { state.myProvider?.pincode ?: "226001" }
        val sampleCat = state.activeCategories.firstOrNull()
        val demoBooking = Booking(
            id = 9999L,
            customerId = "demo_customer",
            providerId = state.session?.userId,
            providerName = state.myProvider?.businessName ?: "Your Service",
            providerPhone = state.myProvider?.phone ?: "",
            categorySlug = sampleCat?.slug ?: "electrician",
            serviceNameEn = sampleCat?.nameEn ?: "Electrician",
            serviceNameHi = sampleCat?.nameHi ?: "इलेक्ट्रीशियन",
            bookingType = "instant",
            scheduledDate = "Today",
            scheduledTime = "ASAP",
            status = BookingStatus.PENDING,
            priceInr = sampleCat?.basePriceInr ?: 199.0,
            discountInr = 0.0,
            commissionInr = 0.0,
            finalPriceInr = sampleCat?.basePriceInr ?: 199.0,
            couponCode = "",
            paymentMethod = "cash",
            paymentStatus = "pending",
            customerName = "Ramesh Kumar",
            customerPhone = "+919876543210",
            state = loc.state.ifBlank { "Uttar Pradesh" },
            district = district,
            tehsil = loc.tehsil,
            cityOrVillage = city,
            locality = loc.locality.ifBlank { "Main Market" },
            pincode = pin,
            addressLine = "Near Gandhi Chowk",
            notes = "Urgent fan & switch board repair",
            cancelReason = "",
            ratingSubmitted = false,
            createdAt = "",
        )
        _uiState.update { it.copy(activeOrderAlert = demoBooking, activeOrderAlertIsDemo = true) }
    }

    // ---------- Auth ----------
    fun signUp(
        mobile: String,
        password: String,
        fullName: String,
        role: UserRole,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            repo.signUpWithMobile(
                rawMobile = mobile,
                password = password,
                fullName = fullName,
                role = role,
                lang = _uiState.value.lang,
                location = _uiState.value.activeLocation,
            ).onSuccess { session ->
                store.saveSession(session)
                _uiState.update {
                    it.copy(
                        session = session,
                        isBusy = false,
                        showAuthScreen = false,
                        currentTab = if (role == UserRole.PROVIDER) MainTab.PROVIDER else MainTab.HOME,
                        snackbarMessage = if (it.lang == AppLang.HINDI) {
                            "स्वागत है, ${session.fullName}!"
                        } else {
                            "Welcome to GharSeva India, ${session.fullName}!"
                        },
                    )
                }
                refreshAll(silent = true)
            }.onFailure { err ->
                _uiState.update { it.copy(isBusy = false, errorMessage = err.message) }
            }
        }
    }

    fun login(mobile: String, password: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            repo.loginWithMobile(mobile, password, _uiState.value.lang)
                .onSuccess { session ->
                    store.saveSession(session)
                    _uiState.update {
                        it.copy(
                            session = session,
                            lang = session.preferredLang,
                            isBusy = false,
                            showAuthScreen = false,
                            snackbarMessage = if (session.preferredLang == AppLang.HINDI) {
                                "लॉग इन सफल! नमस्ते ${session.fullName}"
                            } else {
                                "Logged in! Welcome back ${session.fullName}"
                            },
                        )
                    }
                    refreshAll(silent = true)
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isBusy = false, errorMessage = err.message) }
                }
        }
    }

    fun logout() {
        viewModelScope.launch {
            store.clearSession()
            initialBookingsSeeded = false
            seenPendingOrderIds.clear()
            seenBookingStatuses.clear()
            _uiState.update {
                it.copy(
                    session = null,
                    bookings = emptyList(),
                    complaints = emptyList(),
                    myProvider = null,
                    adminProfiles = emptyList(),
                    activeOrderAlert = null,
                    activeOrderAlertIsDemo = false,
                    currentTab = MainTab.HOME,
                    showSupportScreen = false,
                )
            }
            refreshAll(silent = true)
        }
    }

    fun claimFirstAdmin() {
        val session = _uiState.value.session ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            repo.claimFirstAdmin(session.accessToken)
                .onSuccess { claimed ->
                    if (claimed) {
                        val updated = session.copy(role = UserRole.ADMIN)
                        store.saveSession(updated)
                        _uiState.update {
                            it.copy(
                                session = updated,
                                hasAdmin = true,
                                isBusy = false,
                                currentTab = MainTab.ADMIN,
                                snackbarMessage = "Super Admin access activated!",
                            )
                        }
                        refreshAll(silent = true)
                    } else {
                        _uiState.update {
                            it.copy(
                                hasAdmin = true,
                                isBusy = false,
                                snackbarMessage = "An admin already exists for this marketplace.",
                            )
                        }
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isBusy = false, snackbarMessage = err.message) }
                }
        }
    }

    // ---------- Location ----------
    fun saveUserLocation(location: UserLocation) {
        viewModelScope.launch {
            store.saveLocation(location)
            _uiState.update { it.copy(savedLocation = location, showLocationSheet = false) }
            val session = _uiState.value.session
            if (session != null) {
                repo.updateProfile(session, location = location).onSuccess { updated ->
                    store.saveSession(updated)
                    _uiState.update { it.copy(session = updated) }
                }
            }
            showMessage(
                if (_uiState.value.lang == AppLang.HINDI) {
                    "स्थान सेव हो गया: ${location.shortDisplay}"
                } else {
                    "Location saved: ${location.shortDisplay}"
                },
            )
        }
    }

    fun detectGpsLocation(context: Context, onResult: (UserLocation?) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            IndiaLocations.detectCurrentLocation(context)
                .onSuccess { loc ->
                    _uiState.update { it.copy(isBusy = false) }
                    onResult(loc)
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isBusy = false, snackbarMessage = err.message) }
                    onResult(null)
                }
        }
    }

    // ---------- Bookings ----------
    fun createBooking(
        category: ServiceCategory,
        provider: ServiceProvider?,
        bookingType: String,
        scheduledDate: String,
        scheduledTime: String,
        coupon: CouponItem?,
        paymentMethod: String,
        customerName: String,
        customerPhone: String,
        location: UserLocation,
        notes: String,
    ) {
        val session = _uiState.value.session ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            repo.createBooking(
                session = session,
                category = category,
                provider = provider,
                bookingType = bookingType,
                scheduledDate = scheduledDate,
                scheduledTime = scheduledTime,
                coupon = coupon,
                settings = _uiState.value.settings,
                paymentMethod = paymentMethod,
                customerName = customerName,
                customerPhone = customerPhone,
                location = location,
                notes = notes,
            ).onSuccess { booking ->
                store.saveLocation(location)
                seenPendingOrderIds.add(booking.id)
                seenBookingStatuses[booking.id] = booking.status
                val confirmMsg = if (_uiState.value.lang == AppLang.HINDI) {
                    "बुकिंग #${booking.id} पक्की हो गई! ${booking.localizedServiceName(AppLang.HINDI)}।"
                } else {
                    "Booking #${booking.id} confirmed for ${booking.serviceNameEn}!"
                }
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        savedLocation = location,
                        bookingTargetCategory = null,
                        bookingTargetProvider = null,
                        currentTab = MainTab.BOOKINGS,
                        bookings = listOf(booking) + it.bookings,
                        voiceAnnouncement = if (it.voiceAlertsEnabled) confirmMsg else null,
                        snackbarMessage = confirmMsg,
                    )
                }
                refreshAll(silent = true)
            }.onFailure { err ->
                _uiState.update { it.copy(isBusy = false, snackbarMessage = err.message) }
            }
        }
    }

    fun updateBookingStatus(
        bookingId: Long,
        status: BookingStatus,
        assignToMe: Boolean = false,
        cancelReason: String? = null,
        paymentStatus: String? = null,
    ) {
        val session = _uiState.value.session ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val assignProvider = if (assignToMe) _uiState.value.myProvider else null
            repo.updateBookingStatus(
                token = session.accessToken,
                bookingId = bookingId,
                status = status,
                assignProvider = assignProvider,
                cancelReason = cancelReason,
                paymentStatus = paymentStatus,
            ).onSuccess { updated ->
                _uiState.update { state ->
                    state.copy(
                        isBusy = false,
                        bookings = state.bookings.map { if (it.id == updated.id) updated else it },
                        snackbarMessage = if (state.lang == AppLang.HINDI) {
                            "बुकिंग स्थिति अपडेट हो गई: ${status.name}"
                        } else {
                            "Booking updated to ${status.dbValue.replace('_', ' ')}"
                        },
                    )
                }
                refreshAll(silent = true)
            }.onFailure { err ->
                _uiState.update { it.copy(isBusy = false, snackbarMessage = err.message) }
            }
        }
    }

    fun submitReview(bookingId: Long, providerId: String, rating: Int, comment: String) {
        val session = _uiState.value.session ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            repo.submitReview(session, bookingId, providerId, rating, comment)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            snackbarMessage = if (it.lang == AppLang.HINDI) "रिव्यू के लिए धन्यवाद!" else "Thank you for your review!",
                        )
                    }
                    refreshAll(silent = true)
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isBusy = false, snackbarMessage = err.message) }
                }
        }
    }

    fun submitComplaint(bookingId: Long?, subject: String, description: String) {
        val session = _uiState.value.session ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            repo.submitComplaint(session, bookingId, subject, description)
                .onSuccess { item ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            complaints = listOf(item) + it.complaints,
                            snackbarMessage = if (it.lang == AppLang.HINDI) "शिकायत दर्ज हो गई (#${item.id})" else "Complaint submitted (#${item.id})",
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isBusy = false, snackbarMessage = err.message) }
                }
        }
    }

    // ---------- Provider Registration & Media Upload ----------
    fun uploadPickerImage(context: Context, uri: Uri, kind: String, onUploaded: (String) -> Unit) {
        val session = _uiState.value.session ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
                    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: throw IllegalStateException("Could not read selected image.")
                    require(bytes.size <= 5 * 1024 * 1024) { "Image must be under 5 MB." }
                    repo.uploadMedia(session.accessToken, session.userId, kind, bytes, mime).getOrThrow()
                }
            }
            result.onSuccess { url ->
                _uiState.update { it.copy(isBusy = false, snackbarMessage = "Image uploaded!") }
                onUploaded(url)
            }.onFailure { err ->
                _uiState.update { it.copy(isBusy = false, snackbarMessage = err.message) }
            }
        }
    }

    fun registerProvider(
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
    ) {
        val session = _uiState.value.session ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            repo.registerOrUpdateProvider(
                session = session,
                businessName = businessName,
                phone = phone,
                whatsapp = whatsapp,
                categories = categories,
                bio = bio,
                experienceYears = experienceYears,
                location = location,
                serviceAreasRaw = serviceAreasRaw,
                workingHours = workingHours,
                isAvailable = isAvailable,
                idDocType = idDocType,
                idDocUrl = idDocUrl,
                photoUrl = photoUrl,
            ).onSuccess { provider ->
                val updatedSession = if (session.role == UserRole.CUSTOMER) {
                    session.copy(role = UserRole.PROVIDER, location = location)
                } else {
                    session.copy(location = location)
                }
                store.saveSession(updatedSession)
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        session = updatedSession,
                        myProvider = provider,
                        snackbarMessage = if (it.lang == AppLang.HINDI) {
                            "प्रोफ़ाइल सेव हो गई! एडमिन सत्यापन के बाद आप लाइव होंगे।"
                        } else {
                            "Provider profile saved! Pending admin verification."
                        },
                    )
                }
                refreshAll(silent = true)
            }.onFailure { err ->
                _uiState.update { it.copy(isBusy = false, snackbarMessage = err.message) }
            }
        }
    }

    fun toggleAvailability(available: Boolean, workingHours: String? = null) {
        val session = _uiState.value.session ?: return
        viewModelScope.launch {
            repo.toggleProviderAvailability(session.accessToken, session.userId, available, workingHours)
                .onSuccess { updated ->
                    _uiState.update {
                        it.copy(
                            myProvider = updated,
                            snackbarMessage = if (available) "You are now Online" else "You are now Offline",
                        )
                    }
                    refreshAll(silent = true)
                }
                .onFailure { err -> showMessage(err.message ?: "Update failed") }
        }
    }

    // ---------- Super Admin Actions ----------
    fun adminVerifyProvider(providerId: Long, status: VerificationStatus, note: String = "") {
        val session = _uiState.value.session ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            repo.adminVerifyProvider(session.accessToken, providerId, status, note)
                .onSuccess {
                    _uiState.update { it.copy(isBusy = false, snackbarMessage = "Provider marked ${status.dbValue}") }
                    refreshAll(silent = true)
                }
                .onFailure { err -> _uiState.update { it.copy(isBusy = false, snackbarMessage = err.message) } }
        }
    }

    fun adminAddCategory(nameEn: String, nameHi: String, price: Double, desc: String, iconKey: String) {
        val session = _uiState.value.session ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            repo.adminAddCategory(session.accessToken, nameEn, nameHi, price, desc, iconKey)
                .onSuccess {
                    _uiState.update { it.copy(isBusy = false, snackbarMessage = "Service category added!") }
                    refreshAll(silent = true)
                }
                .onFailure { err -> _uiState.update { it.copy(isBusy = false, snackbarMessage = err.message) } }
        }
    }

    fun adminUpdateCategory(categoryId: Long, price: Double? = null, isActive: Boolean? = null) {
        val session = _uiState.value.session ?: return
        viewModelScope.launch {
            repo.adminUpdateCategory(session.accessToken, categoryId, price, isActive)
                .onSuccess {
                    showMessage("Category updated")
                    refreshAll(silent = true)
                }
                .onFailure { err -> showMessage(err.message ?: "Update failed") }
        }
    }

    fun adminAddLocation(
        state: String,
        district: String,
        tehsil: String,
        placeName: String,
        placeType: String,
        pincode: String,
    ) {
        val session = _uiState.value.session ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            repo.adminAddLocation(session.accessToken, state, district, tehsil, placeName, placeType, pincode)
                .onSuccess {
                    _uiState.update { it.copy(isBusy = false, snackbarMessage = "Location added!") }
                    refreshAll(silent = true)
                }
                .onFailure { err -> _uiState.update { it.copy(isBusy = false, snackbarMessage = err.message) } }
        }
    }

    fun adminAddCoupon(code: String, titleEn: String, titleHi: String, pct: Double, maxDisc: Double, minOrder: Double) {
        val session = _uiState.value.session ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            repo.adminAddCoupon(session.accessToken, code, titleEn, titleHi, pct, maxDisc, minOrder)
                .onSuccess {
                    _uiState.update { it.copy(isBusy = false, snackbarMessage = "Coupon $code created!") }
                    refreshAll(silent = true)
                }
                .onFailure { err -> _uiState.update { it.copy(isBusy = false, snackbarMessage = err.message) } }
        }
    }

    fun adminToggleCoupon(id: Long, active: Boolean) {
        val session = _uiState.value.session ?: return
        viewModelScope.launch {
            repo.adminToggleCoupon(session.accessToken, id, active)
                .onSuccess {
                    showMessage("Coupon updated")
                    refreshAll(silent = true)
                }
                .onFailure { err -> showMessage(err.message ?: "Failed") }
        }
    }

    fun adminUpdateSettings(settings: MarketplaceSettings) {
        val session = _uiState.value.session ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            repo.adminUpdateSettings(session.accessToken, settings)
                .onSuccess { saved ->
                    _uiState.update { it.copy(isBusy = false, settings = saved, snackbarMessage = "Settings saved!") }
                }
                .onFailure { err -> _uiState.update { it.copy(isBusy = false, snackbarMessage = err.message) } }
        }
    }

    fun adminResolveComplaint(id: Long, status: String, reply: String) {
        val session = _uiState.value.session ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            repo.adminResolveComplaint(session.accessToken, id, status, reply)
                .onSuccess {
                    _uiState.update { it.copy(isBusy = false, snackbarMessage = "Complaint updated") }
                    refreshAll(silent = true)
                }
                .onFailure { err -> _uiState.update { it.copy(isBusy = false, snackbarMessage = err.message) } }
        }
    }
}
