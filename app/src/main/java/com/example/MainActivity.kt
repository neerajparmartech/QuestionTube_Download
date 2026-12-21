package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.AppLang
import com.example.domain.model.BookingStatus
import com.example.domain.model.MainTab
import com.example.domain.model.ThemePreference
import com.example.domain.model.VerificationStatus
import com.example.ui.components.BookingBottomSheet
import com.example.ui.components.IncomingOrderAlertOverlay
import com.example.ui.components.LocationSelectorSheet
import com.example.ui.i18n.AppStrings
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BookingsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ProviderDashboardScreen
import com.example.ui.screens.SupportScreen
import com.example.ui.theme.GharSevaTheme
import com.example.ui.viewmodel.GharSevaViewModel
import com.example.util.OnlineOrderMonitorService
import com.example.util.OrderAlertManager
import com.example.util.VoiceSpeaker

class MainActivity : ComponentActivity() {

    private val viewModel: GharSevaViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val darkTheme = when (state.themePreference) {
                ThemePreference.DARK -> true
                ThemePreference.LIGHT -> false
                ThemePreference.SYSTEM -> isSystemInDarkTheme()
            }

            GharSevaTheme(darkTheme = darkTheme) {
                GharSevaApp(viewModel = viewModel)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        OnlineOrderMonitorService.isAppInForeground = true
    }

    override fun onStop() {
        OnlineOrderMonitorService.isAppInForeground = false
        super.onStop()
    }
}

@Composable
private fun GharSevaApp(viewModel: GharSevaViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val voiceSpeaker = remember { VoiceSpeaker(context) }
    val orderAlertManager = remember { OrderAlertManager(context) }

    var notifPermissionGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) == PackageManager.PERMISSION_GRANTED,
        )
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        notifPermissionGranted = granted
    }

    DisposableEffect(Unit) {
        onDispose {
            orderAlertManager.stopIncomingOrderAlert()
            voiceSpeaker.shutdown()
        }
    }

    LaunchedEffect(state.session?.userId) {
        if (state.session != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            notifPermissionGranted = granted
            if (!granted) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val shouldRunMonitor = state.session != null &&
        state.isSupabaseConfigured &&
        state.myProvider != null &&
        state.myProvider?.isAvailable == true &&
        state.myProvider?.verificationStatus != VerificationStatus.REJECTED &&
        state.voiceAlertsEnabled

    LaunchedEffect(shouldRunMonitor, state.lang, notifPermissionGranted) {
        if (shouldRunMonitor) {
            if (notifPermissionGranted) {
                OnlineOrderMonitorService.start(context, state.lang)
            }
        } else {
            OnlineOrderMonitorService.stop(context)
        }
    }

    LaunchedEffect(state.voiceAnnouncement) {
        val text = state.voiceAnnouncement
        if (!text.isNullOrBlank()) {
            voiceSpeaker.speak(text, state.lang)
            viewModel.clearVoiceAnnouncement()
        }
    }

    LaunchedEffect(state.customerStatusNotification) {
        val pair = state.customerStatusNotification
        if (pair != null) {
            orderAlertManager.showStatusNotification(
                title = AppStrings.t(state.lang, "GharSeva Booking Update", "घरसेवा बुकिंग अपडेट"),
                body = pair.second,
                notificationId = pair.first,
            )
            viewModel.clearCustomerStatusNotification()
        }
    }

    LaunchedEffect(state.activeOrderAlert?.id) {
        val alertOrder = state.activeOrderAlert
        if (alertOrder != null) {
            orderAlertManager.startIncomingOrderAlert(
                booking = alertOrder,
                lang = state.lang,
                soundEnabled = state.voiceAlertsEnabled,
            )
            if (state.voiceAlertsEnabled) {
                voiceSpeaker.speak(
                    OrderAlertManager.buildIncomingOrderAnnouncement(alertOrder, state.lang),
                    state.lang,
                )
            }
        } else {
            orderAlertManager.stopIncomingOrderAlert()
        }
    }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    if (state.showAuthScreen) {
        BackHandler { viewModel.closeAuthScreen() }
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(snackbarHostState) },
        ) { padding ->
            Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                AuthScreen(
                    lang = state.lang,
                    mode = state.authMode,
                    isBusy = state.isBusy,
                    errorMessage = state.errorMessage,
                    onToggleLang = viewModel::toggleLanguage,
                    onToggleMode = viewModel::toggleAuthMode,
                    onLogin = viewModel::login,
                    onSignUp = viewModel::signUp,
                    onBack = viewModel::closeAuthScreen,
                )
            }
        }
        return
    }

    if (state.showSupportScreen) {
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(snackbarHostState) },
        ) { padding ->
            Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                SupportScreen(
                    state = state,
                    onBack = viewModel::closeSupportScreen,
                    onSubmitComplaint = viewModel::submitComplaint,
                    onLoginClick = {
                        viewModel.closeSupportScreen()
                        viewModel.openAuthScreen()
                    },
                )
            }
        }
        return
    }

    if (state.currentTab != MainTab.HOME) {
        BackHandler { viewModel.selectTab(MainTab.HOME) }
    }

    val lang = state.lang

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = state.currentTab == MainTab.HOME,
                    onClick = { viewModel.selectTab(MainTab.HOME) },
                    icon = {
                        Icon(
                            if (state.currentTab == MainTab.HOME) Icons.Filled.Home else Icons.Outlined.Home,
                            contentDescription = AppStrings.navHome(lang),
                        )
                    },
                    label = { Text(AppStrings.navHome(lang), maxLines = 1) },
                    modifier = Modifier.testTag("nav_home"),
                )
                NavigationBarItem(
                    selected = state.currentTab == MainTab.BOOKINGS,
                    onClick = { viewModel.selectTab(MainTab.BOOKINGS) },
                    icon = {
                        Icon(
                            if (state.currentTab == MainTab.BOOKINGS) Icons.Filled.EventNote else Icons.Outlined.EventNote,
                            contentDescription = AppStrings.navBookings(lang),
                        )
                    },
                    label = { Text(AppStrings.navBookings(lang), maxLines = 1) },
                    modifier = Modifier.testTag("nav_bookings"),
                )
                NavigationBarItem(
                    selected = state.currentTab == MainTab.PROVIDER,
                    onClick = { viewModel.selectTab(MainTab.PROVIDER) },
                    icon = {
                        Icon(
                            if (state.currentTab == MainTab.PROVIDER) Icons.Filled.Build else Icons.Outlined.Build,
                            contentDescription = AppStrings.navProvider(lang),
                        )
                    },
                    label = { Text(AppStrings.navProvider(lang), maxLines = 1) },
                    modifier = Modifier.testTag("nav_provider"),
                )
                NavigationBarItem(
                    selected = state.currentTab == MainTab.PROFILE,
                    onClick = { viewModel.selectTab(MainTab.PROFILE) },
                    icon = {
                        Icon(
                            if (state.currentTab == MainTab.PROFILE) Icons.Filled.Person else Icons.Outlined.Person,
                            contentDescription = AppStrings.navProfile(lang),
                        )
                    },
                    label = { Text(AppStrings.navProfile(lang), maxLines = 1) },
                    modifier = Modifier.testTag("nav_profile"),
                )
            }
        },
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            when (state.currentTab) {
                MainTab.HOME -> HomeScreen(
                    state = state,
                    onToggleLang = viewModel::toggleLanguage,
                    onOpenLocation = viewModel::openLocationSheet,
                    onSearchChange = viewModel::setSearchQuery,
                    onSelectCategoryFilter = viewModel::selectCategoryFilter,
                    onBookCategory = { cat -> viewModel.openBookingSheet(cat) },
                    onBookProvider = { prov, cat -> viewModel.openBookingSheet(cat, prov) },
                    onJoinAsProvider = { viewModel.selectTab(MainTab.PROVIDER) },
                    onRefresh = { viewModel.refreshAll(silent = false) },
                    onSpeakText = { text -> voiceSpeaker.speak(text, state.lang) },
                )

                MainTab.BOOKINGS -> BookingsScreen(
                    state = state,
                    onLoginClick = { viewModel.openAuthScreen() },
                    onRefresh = { viewModel.refreshAll(silent = false) },
                    onCancelBooking = { id, reason ->
                        viewModel.updateBookingStatus(id, BookingStatus.CANCELLED, cancelReason = reason)
                    },
                    onMarkPaid = { id ->
                        val booking = state.bookings.firstOrNull { it.id == id }
                        viewModel.updateBookingStatus(
                            id,
                            booking?.status ?: BookingStatus.PENDING,
                            paymentStatus = "paid",
                        )
                    },
                    onSubmitReview = viewModel::submitReview,
                    onOpenSupport = viewModel::openSupportScreen,
                )

                MainTab.PROVIDER -> ProviderDashboardScreen(
                    state = state,
                    onLoginClick = { viewModel.openAuthScreen() },
                    onRefresh = { viewModel.refreshAll(silent = false) },
                    onOpenLocation = viewModel::openLocationSheet,
                    onUploadImage = { uri, kind, cb -> viewModel.uploadPickerImage(context, uri, kind, cb) },
                    onSaveProvider = viewModel::registerProvider,
                    onToggleAvailability = viewModel::toggleAvailability,
                    onUpdateJobStatus = { id, status, assign ->
                        viewModel.updateBookingStatus(id, status, assignToMe = assign)
                    },
                    onToggleVoiceAlerts = viewModel::setVoiceAlertsEnabled,
                )

                MainTab.PROFILE -> ProfileScreen(
                    state = state,
                    onLoginClick = { viewModel.openAuthScreen() },
                    onToggleLang = viewModel::toggleLanguage,
                    onThemeChange = viewModel::setThemePreference,
                    onOpenLocation = viewModel::openLocationSheet,
                    onOpenSupport = viewModel::openSupportScreen,
                    onLogout = viewModel::logout,
                    onToggleVoiceAlerts = viewModel::setVoiceAlertsEnabled,
                )
            }
        }
    }

    if (state.showLocationSheet) {
        LocationSelectorSheet(
            lang = state.lang,
            initialLocation = state.activeLocation,
            directoryLocations = state.locations,
            onDetectGps = { cb -> viewModel.detectGpsLocation(context, cb) },
            onSave = viewModel::saveUserLocation,
            onDismiss = viewModel::closeLocationSheet,
        )
    }

    val targetCategory = state.bookingTargetCategory
    val activeSession = state.session
    if (targetCategory != null && activeSession != null) {
        BookingBottomSheet(
            lang = state.lang,
            session = activeSession,
            category = targetCategory,
            provider = state.bookingTargetProvider,
            activeLocation = state.activeLocation,
            coupons = state.coupons,
            settings = state.settings,
            isBusy = state.isBusy,
            onOpenLocation = viewModel::openLocationSheet,
            onConfirm = { bookingType, date, time, coupon, paymentMethod, name, phone, loc, notes ->
                viewModel.createBooking(
                    category = targetCategory,
                    provider = state.bookingTargetProvider,
                    bookingType = bookingType,
                    scheduledDate = date,
                    scheduledTime = time,
                    coupon = coupon,
                    paymentMethod = paymentMethod,
                    customerName = name,
                    customerPhone = phone,
                    location = loc,
                    notes = notes,
                )
            },
            onDismiss = viewModel::closeBookingSheet,
        )
    }

    val incomingOrder = state.activeOrderAlert
    if (incomingOrder != null) {
        IncomingOrderAlertOverlay(
            booking = incomingOrder,
            lang = state.lang,
            onAccept = {
                orderAlertManager.stopIncomingOrderAlert()
                voiceSpeaker.stop()
                viewModel.updateBookingStatus(incomingOrder.id, BookingStatus.ACCEPTED, assignToMe = true)
                viewModel.selectTab(MainTab.PROVIDER)
                viewModel.dismissOrderAlert()
            },
            onReject = {
                orderAlertManager.stopIncomingOrderAlert()
                voiceSpeaker.stop()
                viewModel.updateBookingStatus(incomingOrder.id, BookingStatus.REJECTED, assignToMe = false)
                viewModel.dismissOrderAlert()
            },
            onReplayVoice = {
                voiceSpeaker.speak(
                    OrderAlertManager.buildIncomingOrderAnnouncement(incomingOrder, state.lang),
                    state.lang,
                )
            },
            onMuteSound = {
                orderAlertManager.stopIncomingOrderAlert()
                voiceSpeaker.stop()
            },
            onTimeout = {
                orderAlertManager.stopIncomingOrderAlert()
                voiceSpeaker.stop()
                viewModel.dismissOrderAlert()
            },
        )
    }
}
