package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.model.AppLang
import com.example.domain.model.Booking
import com.example.domain.model.BookingStatus
import com.example.domain.model.ReviewItem
import com.example.domain.model.ServiceCategory
import com.example.domain.model.ServiceProvider
import com.example.domain.model.UserLocation
import com.example.domain.model.VerificationStatus
import com.example.ui.components.BookingStatusBadge
import com.example.ui.components.VerificationBadge
import com.example.ui.components.formatInr
import com.example.ui.components.launchDialer
import com.example.ui.components.launchWhatsApp
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.BrandBluePrimary
import com.example.ui.theme.BrandBlueVibrant
import com.example.ui.theme.BrandError
import com.example.ui.theme.BrandGreenContainer
import com.example.ui.theme.BrandGreenSuccess
import com.example.ui.theme.BrandOrangeAccent
import com.example.ui.theme.BrandOrangeContainer
import com.example.ui.theme.BrandOrangeDeep
import com.example.ui.viewmodel.GharSevaUiState

@Composable
fun ProviderDashboardScreen(
    state: GharSevaUiState,
    onLoginClick: () -> Unit,
    onRefresh: () -> Unit,
    onOpenLocation: () -> Unit,
    onUploadImage: (Uri, String, (String) -> Unit) -> Unit,
    onSaveProvider: (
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
    ) -> Unit,
    onToggleAvailability: (Boolean, String?) -> Unit,
    onUpdateJobStatus: (bookingId: Long, status: BookingStatus, assignToMe: Boolean) -> Unit,
    onToggleVoiceAlerts: (Boolean) -> Unit = {},
) {
    val lang = state.lang
    val session = state.session
    val provider = state.myProvider

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(BrandBluePrimary, BrandBlueVibrant)))
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = AppStrings.providerDashboard(lang),
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = if (provider != null) {
                        provider.businessName
                    } else {
                        AppStrings.t(lang, "Free registration • 0% launch fee", "मुफ़्त रजिस्ट्रेशन • ₹0 शुल्क")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.88f),
                )
            }
            if (session != null) {
                IconButton(onClick = onRefresh, modifier = Modifier.testTag("provider_refresh_button")) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh", tint = Color.White)
                }
            }
        }

        if (session == null) {
            ProviderGuestIntro(lang = lang, onLoginClick = onLoginClick)
            return@Column
        }

        var selectedTab by remember(provider == null) { mutableIntStateOf(if (provider == null) 3 else 0) }
        val tabs = listOf(
            AppStrings.t(lang, "New Jobs (${state.incomingProviderJobs.size})", "नई जॉब (${state.incomingProviderJobs.size})"),
            AppStrings.t(lang, "My Jobs (${state.activeProviderJobs.size})", "मेरी जॉब (${state.activeProviderJobs.size})"),
            AppStrings.t(lang, "Reviews (${state.myProviderReviews.size})", "रिव्यू (${state.myProviderReviews.size})"),
            AppStrings.t(lang, "Profile & ID", "प्रोफ़ाइल व ID"),
        )

        if (provider != null) {
            ProviderSummaryStrip(
                lang = lang,
                provider = provider,
                voiceAlertsEnabled = state.voiceAlertsEnabled,
                onToggleAvailability = { avail -> onToggleAvailability(avail, provider.workingHours) },
                onToggleVoiceAlerts = onToggleVoiceAlerts,
            )
        }

        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            edgePadding = 12.dp,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            tabs.forEachIndexed { idx, label ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(label, maxLines = 1, fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Medium) },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("provider_tab_$idx"),
                )
            }
        }

        when (selectedTab) {
            0 -> ProviderJobsList(
                lang = lang,
                jobs = state.incomingProviderJobs,
                isIncoming = true,
                canAcceptJobs = provider != null && provider.verificationStatus != VerificationStatus.REJECTED,
                isRejected = provider?.verificationStatus == VerificationStatus.REJECTED,
                isBusy = state.isBusy,
                emptyText = AppStrings.t(
                    lang,
                    "No new customer bookings right now. Keep Online status ON to receive nearby jobs.",
                    "अभी कोई नई बुकिंग नहीं है। पास की जॉब पाने के लिए ऑनलाइन चालू रखें।",
                ),
                onAction = { id, status, assign -> onUpdateJobStatus(id, status, assign) },
            )

            1 -> ProviderJobsList(
                lang = lang,
                jobs = state.activeProviderJobs,
                isIncoming = false,
                canAcceptJobs = provider != null && provider.verificationStatus != VerificationStatus.REJECTED,
                isRejected = provider?.verificationStatus == VerificationStatus.REJECTED,
                isBusy = state.isBusy,
                emptyText = AppStrings.t(
                    lang,
                    "No active or completed jobs yet.",
                    "अभी कोई चालू या पूर्ण जॉब नहीं है।",
                ),
                onAction = { id, status, assign -> onUpdateJobStatus(id, status, assign) },
            )

            2 -> ProviderReviewsList(lang = lang, reviews = state.myProviderReviews)

            3 -> ProviderRegistrationForm(
                lang = lang,
                initialName = session.fullName,
                initialPhone = session.phone.removePrefix("+91"),
                activeLocation = state.activeLocation,
                categories = state.activeCategories,
                existingProvider = provider,
                isBusy = state.isBusy,
                onOpenLocation = onOpenLocation,
                onUploadImage = onUploadImage,
                onSave = onSaveProvider,
            )
        }
    }
}

@Composable
private fun ProviderGuestIntro(lang: AppLang, onLoginClick: () -> Unit) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    Image(
                        painter = painterResource(R.drawable.img_gharseva_provider_join_1797845670826),
                        contentDescription = "Join GharSeva India as Service Provider",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().height(190.dp),
                    )
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = AppStrings.t(lang, "Grow Your Service Business Across India", "अपने काम को पूरे गाँव व शहर तक बढ़ाएँ"),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = AppStrings.t(
                                lang,
                                "Register free as an Electrician, Plumber, AC Mechanic, Cleaner, Painter, Carpenter or any local technician. Serve multiple nearby villages, kasbas and towns with zero compulsory subscription.",
                                "इलेक्ट्रीशियन, प्लंबर, एसी मैकेनिक, सफाईकर्मी, पेंटर या कारीगर के रूप में मुफ़्त जुड़ें। पास के गाँव, कस्बों व शहरों से सीधी बुकिंग पाएँ — बिना किसी शुल्क के।",
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = onLoginClick,
                            colors = ButtonDefaults.buttonColors(containerColor = BrandOrangeAccent),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("provider_join_login_button"),
                        ) {
                            Text(
                                AppStrings.t(lang, "Login / Register Free as Provider", "कारीगर के रूप में मुफ़्त रजिस्टर करें"),
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProviderSummaryStrip(
    lang: AppLang,
    provider: ServiceProvider,
    voiceAlertsEnabled: Boolean,
    onToggleAvailability: (Boolean) -> Unit,
    onToggleVoiceAlerts: (Boolean) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VerificationBadge(status = provider.verificationStatus, lang = lang)
                if (provider.adminNote.isNotBlank()) {
                    Text(
                        provider.adminNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (provider.isAvailable) AppStrings.t(lang, "Online", "ऑनलाइन") else AppStrings.t(lang, "Offline", "ऑफ़लाइन"),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (provider.isAvailable) BrandGreenSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.width(6.dp))
                Switch(
                    checked = provider.isAvailable,
                    onCheckedChange = onToggleAvailability,
                    modifier = Modifier.testTag("provider_availability_switch"),
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            ProviderStatCard(
                label = AppStrings.t(lang, "Earnings", "कमाई"),
                value = formatInr(provider.totalEarningsInr),
                modifier = Modifier.weight(1f),
            )
            ProviderStatCard(
                label = AppStrings.t(lang, "Completed", "पूर्ण काम"),
                value = "${provider.completedJobs}",
                modifier = Modifier.weight(1f),
            )
            ProviderStatCard(
                label = AppStrings.t(lang, "Rating", "रेटिंग"),
                value = if (provider.ratingsCount > 0) "${"%.1f".format(provider.ratingAvg)}★" else "New",
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (voiceAlertsEnabled) {
                        AppStrings.t(lang, "Order Sound & Voice: ON", "ऑर्डर घंटी व आवाज़: चालू")
                    } else {
                        AppStrings.t(lang, "Order Sound & Voice: OFF", "ऑर्डर घंटी व आवाज़: बंद")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (voiceAlertsEnabled) BrandGreenSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold,
                )
                if (provider.isAvailable && voiceAlertsEnabled) {
                    Text(
                        text = AppStrings.t(
                            lang,
                            "Background alert active (works when minimized or locked)",
                            "बैकग्राउंड अलर्ट चालू (ऐप बंद/लॉक स्क्रीन पर भी घंटी बजेगी)",
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Switch(
                checked = voiceAlertsEnabled,
                onCheckedChange = onToggleVoiceAlerts,
                modifier = Modifier.testTag("provider_voice_alert_switch"),
            )
        }
    }
}

@Composable
private fun ProviderStatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = BrandBluePrimary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ProviderJobsList(
    lang: AppLang,
    jobs: List<Booking>,
    isIncoming: Boolean,
    canAcceptJobs: Boolean,
    isRejected: Boolean,
    isBusy: Boolean,
    emptyText: String,
    onAction: (bookingId: Long, status: BookingStatus, assignToMe: Boolean) -> Unit,
) {
    val context = LocalContext.current
    if (jobs.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize().padding(28.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Filled.WorkOutline, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(emptyText, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (isIncoming && isRejected) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = BrandOrangeContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = AppStrings.t(
                            lang,
                            "This provider profile is currently disabled.",
                            "यह कारीगर प्रोफ़ाइल अभी बंद है।",
                        ),
                        color = BrandOrangeDeep,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
        } else if (isIncoming && !canAcceptJobs) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = BrandOrangeContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = AppStrings.t(
                            lang,
                            "Complete your Provider Profile first to accept bookings in your city.",
                            "अपने शहर की बुकिंग स्वीकार करने के लिए पहले अपनी कारीगर प्रोफ़ाइल पूरी करें।",
                        ),
                        color = BrandOrangeDeep,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
        }
        items(jobs, key = { it.id }) { booking ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "#${booking.id} • ${booking.localizedServiceName(lang)}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                "${booking.bookingType.uppercase()} • ${booking.scheduledDate} ${booking.scheduledTime}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        BookingStatusBadge(status = booking.status, lang = lang)
                    }

                    HorizontalDivider()

                    Text(
                        text = "${AppStrings.t(lang, "Customer", "ग्राहक")}: ${booking.customerName}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "📍 ${booking.fullAddress}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (booking.notes.isNotBlank()) {
                        Text(
                            text = "${AppStrings.t(lang, "Note", "नोट")}: ${booking.notes}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = formatInr(booking.finalPriceInr),
                            style = MaterialTheme.typography.titleMedium,
                            color = BrandBluePrimary,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "${booking.paymentMethod.uppercase()} • ${booking.paymentStatus.uppercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    // Customer Contact buttons with visible real phone number
                    if (booking.customerPhone.isNotBlank()) {
                        Text(
                            text = "📞 ${booking.customerPhone}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = BrandBluePrimary,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { launchDialer(context, booking.customerPhone) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            ) {
                                Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(AppStrings.call(lang))
                            }
                            OutlinedButton(
                                onClick = {
                                    launchWhatsApp(
                                        context,
                                        booking.customerPhone,
                                        "Namaste ${booking.customerName}, main GharSeva India se aapki booking #${booking.id} (${booking.serviceNameEn}) ke liye sampark kar raha hoon.",
                                    )
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            ) {
                                Icon(Icons.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp), tint = BrandGreenSuccess)
                                Spacer(Modifier.width(6.dp))
                                Text(AppStrings.whatsapp(lang))
                            }
                        }
                    }

                    // Status Progression Actions
                    if (isIncoming) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { onAction(booking.id, BookingStatus.REJECTED, false) },
                                enabled = !isBusy,
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("reject_job_${booking.id}"),
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = null, tint = BrandError, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(AppStrings.t(lang, "Reject", "अस्वीकार"), color = BrandError)
                            }
                            Button(
                                onClick = { onAction(booking.id, BookingStatus.ACCEPTED, true) },
                                enabled = !isBusy && canAcceptJobs,
                                colors = ButtonDefaults.buttonColors(containerColor = BrandGreenSuccess),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("accept_job_${booking.id}"),
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(AppStrings.t(lang, "Accept", "स्वीकार करें"))
                            }
                        }
                    } else {
                        when (booking.status) {
                            BookingStatus.ACCEPTED -> Button(
                                onClick = { onAction(booking.id, BookingStatus.ON_THE_WAY, false) },
                                enabled = !isBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = BrandOrangeAccent),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            ) {
                                Text(AppStrings.t(lang, "Mark On the Way", "रास्ते में हूँ"))
                            }

                            BookingStatus.ON_THE_WAY -> Button(
                                onClick = { onAction(booking.id, BookingStatus.IN_PROGRESS, false) },
                                enabled = !isBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = BrandBluePrimary),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            ) {
                                Text(AppStrings.t(lang, "Start Work", "काम शुरू करें"))
                            }

                            BookingStatus.IN_PROGRESS -> Button(
                                onClick = { onAction(booking.id, BookingStatus.COMPLETED, false) },
                                enabled = !isBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = BrandGreenSuccess),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            ) {
                                Text(AppStrings.t(lang, "Mark Job Completed", "काम पूरा हुआ"))
                            }

                            else -> Unit
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProviderReviewsList(lang: AppLang, reviews: List<ReviewItem>) {
    if (reviews.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(28.dp), contentAlignment = Alignment.Center) {
            Text(
                AppStrings.t(lang, "No customer reviews yet.", "अभी कोई ग्राहक रिव्यू नहीं है।"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(reviews, key = { it.id }) { rev ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(rev.customerName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Star, contentDescription = null, tint = BrandOrangeAccent, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(2.dp))
                            Text("${rev.rating}/5", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        }
                    }
                    if (rev.comment.isNotBlank()) {
                        Text(rev.comment, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProviderRegistrationForm(
    lang: AppLang,
    initialName: String,
    initialPhone: String,
    activeLocation: UserLocation,
    categories: List<ServiceCategory>,
    existingProvider: ServiceProvider?,
    isBusy: Boolean,
    onOpenLocation: () -> Unit,
    onUploadImage: (Uri, String, (String) -> Unit) -> Unit,
    onSave: (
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
    ) -> Unit,
) {
    var businessName by remember(existingProvider?.id) {
        mutableStateOf(existingProvider?.businessName ?: "$initialName Services")
    }
    var phone by remember(existingProvider?.id) {
        mutableStateOf(existingProvider?.phone?.removePrefix("+91") ?: initialPhone)
    }
    var whatsapp by remember(existingProvider?.id) {
        mutableStateOf(existingProvider?.whatsapp?.removePrefix("+91") ?: initialPhone)
    }
    var selectedCategories by remember(existingProvider?.id) {
        mutableStateOf(existingProvider?.categories?.toSet() ?: setOf("electrician"))
    }
    var bio by remember(existingProvider?.id) { mutableStateOf(existingProvider?.bio ?: "") }
    var experienceYears by remember(existingProvider?.id) {
        mutableStateOf((existingProvider?.experienceYears ?: 2).toString())
    }
    var serviceAreasRaw by remember(existingProvider?.id) {
        mutableStateOf(existingProvider?.serviceAreas?.joinToString(", ") ?: "")
    }
    var workingHours by remember(existingProvider?.id) {
        mutableStateOf(existingProvider?.workingHours ?: "8:00 AM - 8:00 PM")
    }
    var isAvailable by remember(existingProvider?.id) {
        mutableStateOf(existingProvider?.isAvailable ?: true)
    }
    var idDocType by remember(existingProvider?.id) {
        mutableStateOf(existingProvider?.idDocType?.ifBlank { "Aadhaar Card" } ?: "Aadhaar Card")
    }
    var photoUrl by remember(existingProvider?.id) { mutableStateOf(existingProvider?.photoUrl ?: "") }
    var idDocUrl by remember(existingProvider?.id) { mutableStateOf(existingProvider?.idDocUrl ?: "") }
    var localError by remember { mutableStateOf<String?>(null) }

    val baseLocation = remember(existingProvider?.id, activeLocation) {
        if (activeLocation.isComplete) {
            activeLocation
        } else if (existingProvider != null && existingProvider.state.isNotBlank()) {
            UserLocation(
                state = existingProvider.state,
                district = existingProvider.district,
                tehsil = existingProvider.tehsil,
                cityOrVillage = existingProvider.cityOrVillage,
                pincode = existingProvider.pincode,
            )
        } else {
            activeLocation
        }
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            onUploadImage(uri, "profile") { url -> photoUrl = url }
        }
    }
    val idDocPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            onUploadImage(uri, "id_doc") { url -> idDocUrl = url }
        }
    }

    val idTypes = listOf("Aadhaar Card", "PAN Card", "Voter ID", "Driving Licence")

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = if (existingProvider == null) {
                            AppStrings.t(lang, "Free Service Provider Registration", "मुफ़्त कारीगर रजिस्ट्रेशन")
                        } else {
                            AppStrings.t(lang, "Update Provider Profile & KYC", "प्रोफ़ाइल व पहचान दस्तावेज़ अपडेट करें")
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )

                    OutlinedTextField(
                        value = businessName,
                        onValueChange = { businessName = it },
                        label = { Text(AppStrings.t(lang, "Shop / Service Name *", "दुकान / सेवा का नाम *")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("provider_business_name"),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it.filter { ch -> ch.isDigit() }.take(10) },
                            label = { Text(AppStrings.t(lang, "Phone *", "फ़ोन *")) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = whatsapp,
                            onValueChange = { whatsapp = it.filter { ch -> ch.isDigit() }.take(10) },
                            label = { Text(AppStrings.t(lang, "WhatsApp Chat *", "व्हाट्सएप चैट *")) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    // Primary Location Picker button
                    Surface(
                        onClick = onOpenLocation,
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("provider_pick_location"),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.LocationOn, contentDescription = null, tint = BrandOrangeAccent)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    AppStrings.t(lang, "Base Village / Town / City & PIN *", "मुख्य गाँव / कस्बा / शहर व पिन *"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    baseLocation.shortDisplay.ifBlank { AppStrings.t(lang, "Tap to select location", "स्थान चुनने के लिए दबाएँ") },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = serviceAreasRaw,
                        onValueChange = { serviceAreasRaw = it },
                        label = { Text(AppStrings.t(lang, "Nearby Villages / Towns / PINs Served", "अन्य गाँव / कस्बे / पिन कोड (कॉमा से लिखें)")) },
                        placeholder = { Text("e.g. Rampur, Sadar Bazar, 226001") },
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = experienceYears,
                            onValueChange = { experienceYears = it.filter { ch -> ch.isDigit() }.take(2) },
                            label = { Text(AppStrings.t(lang, "Exp (Years)", "अनुभव (साल)")) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = workingHours,
                            onValueChange = { workingHours = it },
                            label = { Text(AppStrings.t(lang, "Working Hours", "काम का समय")) },
                            singleLine = true,
                            modifier = Modifier.weight(1.4f),
                        )
                    }

                    OutlinedTextField(
                        value = bio,
                        onValueChange = { bio = it },
                        label = { Text(AppStrings.t(lang, "Short Bio / Skills", "अपने काम के बारे में लिखें")) },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    // Multi-select Service Categories
                    Text(
                        text = AppStrings.t(lang, "Select Your Services (${selectedCategories.size})", "अपनी सेवाएँ चुनें (${selectedCategories.size})"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        categories.forEach { cat ->
                            val isSel = cat.slug in selectedCategories
                            FilterChip(
                                selected = isSel,
                                onClick = {
                                    selectedCategories = if (isSel) {
                                        if (selectedCategories.size > 1) selectedCategories - cat.slug else selectedCategories
                                    } else {
                                        selectedCategories + cat.slug
                                    }
                                },
                                label = { Text(cat.localizedName(lang), maxLines = 1) },
                                modifier = Modifier.heightIn(min = 48.dp),
                            )
                        }
                    }

                    HorizontalDivider()

                    // Photo & ID Document Upload (Zero-permission Android Photo Picker)
                    Text(
                        text = AppStrings.t(lang, "Profile Photo & ID (Optional)", "फ़ोटो व पहचान पत्र (वैकल्पिक)"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        idTypes.forEach { type ->
                            FilterChip(
                                selected = idDocType == type,
                                onClick = { idDocType = type },
                                label = { Text(type) },
                                modifier = Modifier.heightIn(min = 48.dp),
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        UploadTile(
                            title = AppStrings.t(lang, "Profile Photo", "प्रोफ़ाइल फ़ोटो"),
                            url = photoUrl,
                            icon = Icons.Filled.Person,
                            onClick = {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            modifier = Modifier.weight(1f).testTag("upload_provider_photo"),
                        )
                        UploadTile(
                            title = AppStrings.t(lang, "ID Document", "पहचान पत्र"),
                            url = idDocUrl,
                            icon = Icons.Filled.Badge,
                            onClick = {
                                idDocPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            modifier = Modifier.weight(1f).testTag("upload_provider_id"),
                        )
                    }

                    if (!localError.isNullOrBlank()) {
                        Text(localError!!, color = BrandError, style = MaterialTheme.typography.bodySmall)
                    }

                    Button(
                        onClick = {
                            when {
                                businessName.isBlank() -> localError = AppStrings.t(lang, "Enter shop or service name.", "सेवा का नाम लिखें।")
                                phone.length < 10 -> localError = AppStrings.t(lang, "Enter valid 10-digit mobile number.", "सही 10 अंकों का मोबाइल नंबर लिखें।")
                                baseLocation.state.isBlank() || baseLocation.district.isBlank() ->
                                    localError = AppStrings.t(lang, "Please select your base location first.", "कृपया पहले अपना स्थान चुनें।")
                                selectedCategories.isEmpty() ->
                                    localError = AppStrings.t(lang, "Select at least one service category.", "कम से कम एक सेवा चुनें।")
                                else -> {
                                    localError = null
                                    onSave(
                                        businessName.trim(),
                                        phone.trim(),
                                        whatsapp.ifBlank { phone }.trim(),
                                        selectedCategories.toList(),
                                        bio.trim(),
                                        experienceYears.toIntOrNull() ?: 1,
                                        baseLocation,
                                        serviceAreasRaw.trim(),
                                        workingHours.ifBlank { "8:00 AM - 8:00 PM" }.trim(),
                                        isAvailable,
                                        idDocType,
                                        idDocUrl,
                                        photoUrl,
                                    )
                                }
                            }
                        },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = BrandOrangeAccent),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("save_provider_button"),
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Text(
                                text = if (existingProvider == null) {
                                    AppStrings.t(lang, "Register Free as Provider", "मुफ़्त कारीगर रजिस्टर करें")
                                } else {
                                    AppStrings.t(lang, "Save Profile Changes", "बदलाव सेव करें")
                                },
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UploadTile(
    title: String,
    url: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (url.isNotBlank()) BrandGreenContainer else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, if (url.isNotBlank()) BrandGreenSuccess else MaterialTheme.colorScheme.outline),
        modifier = modifier.heightIn(min = 112.dp),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (url.isNotBlank()) {
                AsyncImage(
                    model = url,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(52.dp).clip(CircleShape),
                )
            } else {
                Icon(icon, contentDescription = null, tint = BrandBluePrimary, modifier = Modifier.size(28.dp))
                Spacer(Modifier.height(4.dp))
                Icon(Icons.Filled.CloudUpload, contentDescription = null, tint = BrandOrangeAccent, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (url.isNotBlank()) "$title ✓" else title,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (url.isNotBlank()) BrandGreenSuccess else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
