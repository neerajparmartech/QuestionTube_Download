package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppLang
import com.example.domain.model.ThemePreference
import com.example.domain.model.UserRole
import com.example.ui.components.launchDialer
import com.example.ui.components.launchWhatsApp
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.BrandBluePrimary
import com.example.ui.theme.BrandGreenContainer
import com.example.ui.theme.BrandGreenSuccess
import com.example.ui.theme.BrandOrangeContainer
import com.example.ui.theme.BrandOrangeDeep
import com.example.ui.viewmodel.GharSevaUiState

@Composable
fun ProfileScreen(
    state: GharSevaUiState,
    onLoginClick: () -> Unit,
    onToggleLang: () -> Unit,
    onThemeChange: (ThemePreference) -> Unit,
    onOpenLocation: () -> Unit,
    onOpenSupport: () -> Unit,
    onOpenDbSetup: () -> Unit,
    onClaimFirstAdmin: () -> Unit,
    onOpenAdmin: () -> Unit,
    onLogout: () -> Unit,
    onToggleVoiceAlerts: (Boolean) -> Unit = {},
) {
    val lang = state.lang
    val session = state.session

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BrandBluePrimary)
                    .statusBarsPadding()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .background(Color.White.copy(alpha = 0.2f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(32.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(
                            text = session?.fullName ?: AppStrings.t(lang, "Welcome Guest", "नमस्ते अतिथि"),
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                        )
                        Text(
                            text = if (session != null) "${session.phone} • ${session.role.name}" else AppStrings.brandTagline(lang),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.88f),
                        )
                    }
                }
                if (session == null) {
                    Button(
                        onClick = onLoginClick,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("profile_login_button"),
                    ) {
                        Text(AppStrings.t(lang, "Login / Free Register", "लॉग इन / मुफ़्त रजिस्टर करें"), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // First-run Admin bootstrap button (shown strictly when DB has ZERO admins!)
        if (session != null && !state.hasAdmin && session.role != UserRole.ADMIN) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = BrandOrangeContainer),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = AppStrings.t(lang, "First-Run Admin Setup", "पहली बार एडमिन सेटअप"),
                            style = MaterialTheme.typography.titleSmall,
                            color = BrandOrangeDeep,
                        )
                        Text(
                            text = AppStrings.t(
                                lang,
                                "No Super Admin exists yet. Claim owner admin rights once — this locks automatically after setup.",
                                "अभी कोई सुपर एडमिन नहीं है। एक बार अपना एडमिन खाता सक्रिय करें।",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Button(
                            onClick = onClaimFirstAdmin,
                            enabled = !state.isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = BrandOrangeDeep),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("claim_admin_button"),
                        ) {
                            Text(AppStrings.t(lang, "Activate Super Admin", "सुपर एडमिन सक्रिय करें"))
                        }
                    }
                }
            }
        }

        if (session?.role == UserRole.ADMIN) {
            item {
                ProfileRowCard(
                    icon = Icons.Filled.AdminPanelSettings,
                    title = AppStrings.superAdmin(lang),
                    subtitle = AppStrings.t(lang, "Approve providers, manage pricing, locations & reports", "कारीगर सत्यापन, रेट, क्षेत्र व रिपोर्ट देखें"),
                    onClick = onOpenAdmin,
                )
            }
        }

        item {
            ProfileRowCard(
                icon = Icons.Filled.LocationOn,
                title = AppStrings.selectLocation(lang),
                subtitle = state.activeLocation.shortDisplay.ifBlank { AppStrings.t(lang, "Set your village, town or city PIN", "गाँव, कस्बा या शहर पिन सेट करें") },
                onClick = onOpenLocation,
            )
        }

        item {
            ProfileRowCard(
                icon = Icons.Filled.Translate,
                title = AppStrings.t(lang, "Language / भाषा", "भाषा / Language"),
                subtitle = if (lang == AppLang.HINDI) "हिंदी (Tap for English)" else "English (हिंदी के लिए दबाएं)",
                onClick = onToggleLang,
            )
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(AppStrings.t(lang, "App Theme", "थीम चुनें"), style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemePreference.entries.forEach { pref ->
                            FilterChip(
                                selected = state.themePreference == pref,
                                onClick = { onThemeChange(pref) },
                                label = { Text(pref.name.lowercase().replaceFirstChar { it.uppercase() }) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            AppStrings.t(lang, "Voice & Order Alerts", "आवाज़ और ऑर्डर अलर्ट"),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            AppStrings.t(
                                lang,
                                "Read bookings aloud & ring like Ola/Uber",
                                "बुकिंग बोलकर सुनाएँ और ओला/उबर जैसी घंटी बजाएँ",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    androidx.compose.material3.Switch(
                        checked = state.voiceAlertsEnabled,
                        onCheckedChange = onToggleVoiceAlerts,
                        modifier = Modifier.testTag("profile_voice_alerts_switch"),
                    )
                }
            }
        }

        item {
            ProfileRowCard(
                icon = Icons.Filled.SupportAgent,
                title = AppStrings.supportComplaints(lang),
                subtitle = AppStrings.t(lang, "Call, WhatsApp or raise a complaint", "कॉल, व्हाट्सएप या शिकायत दर्ज करें"),
                onClick = onOpenSupport,
            )
        }

        item {
            ProfileRowCard(
                icon = Icons.Filled.Storage,
                title = AppStrings.t(lang, "Database Setup Guide", "डेटाबेस सेटअप गाइड"),
                subtitle = "supabase/gharseva_schema.sql",
                onClick = onOpenDbSetup,
            )
        }

        if (session != null) {
            item {
                OutlinedButton(
                    onClick = onLogout,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .heightIn(min = 48.dp)
                        .testTag("profile_logout_button"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(AppStrings.logout(lang))
                }
            }
        }
    }
}

@Composable
private fun ProfileRowCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .heightIn(min = 64.dp),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun SupportScreen(
    state: GharSevaUiState,
    onBack: () -> Unit,
    onSubmitComplaint: (bookingId: Long?, subject: String, description: String) -> Unit,
    onLoginClick: () -> Unit,
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val lang = state.lang
    var subject by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var bookingIdText by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(BrandBluePrimary)
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Text(
                text = AppStrings.supportComplaints(lang),
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
            )
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { launchDialer(context, state.settings.supportPhone) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(AppStrings.call(lang))
                    }
                    Button(
                        onClick = {
                            launchWhatsApp(context, state.settings.supportWhatsapp, "Namaste GharSeva Support, mujhe madad chahiye.")
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BrandGreenSuccess),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(AppStrings.whatsapp(lang))
                    }
                }
            }

            if (state.session == null) {
                item {
                    Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(AppStrings.t(lang, "Login to submit or track complaints", "शिकायत दर्ज करने के लिए लॉग इन करें"))
                            Button(onClick = onLoginClick, modifier = Modifier.heightIn(min = 48.dp)) {
                                Text(AppStrings.t(lang, "Login", "लॉग इन"))
                            }
                        }
                    }
                }
            } else {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(AppStrings.t(lang, "Raise a Complaint", "शिकायत दर्ज करें"), style = MaterialTheme.typography.titleMedium)
                            OutlinedTextField(
                                value = bookingIdText,
                                onValueChange = { bookingIdText = it.filter { ch -> ch.isDigit() } },
                                label = { Text(AppStrings.t(lang, "Booking ID (optional)", "बुकिंग नंबर (वैकल्पिक)")) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = subject,
                                onValueChange = { subject = it },
                                label = { Text(AppStrings.t(lang, "Subject *", "विषय *")) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = description,
                                onValueChange = { description = it },
                                label = { Text(AppStrings.t(lang, "Describe your issue *", "समस्या विस्तार से लिखें *")) },
                                trailingIcon = {
                                    com.example.ui.components.VoiceMicIconButton(
                                        lang = lang,
                                        promptText = AppStrings.t(lang, "Speak your complaint", "अपनी शिकायत बोलिए"),
                                        testTag = "complaint_voice_mic",
                                        onResult = { spoken -> description = if (description.isBlank()) spoken else "$description $spoken" },
                                    )
                                },
                                minLines = 3,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Button(
                                onClick = {
                                    onSubmitComplaint(bookingIdText.toLongOrNull(), subject, description)
                                    subject = ""
                                    description = ""
                                    bookingIdText = ""
                                },
                                enabled = !state.isBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("submit_complaint_button"),
                            ) {
                                Text(AppStrings.submit(lang))
                            }
                        }
                    }
                }

                items(state.complaints, key = { it.id }) { c ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("#${c.id} • ${c.subject}", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                Box(
                                    modifier = Modifier
                                        .background(if (c.status == "resolved") BrandGreenContainer else BrandOrangeContainer, RoundedCornerShape(999.dp))
                                        .padding(horizontal = 8.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        c.status.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (c.status == "resolved") BrandGreenSuccess else BrandOrangeDeep,
                                    )
                                }
                            }
                            Text(c.description, style = MaterialTheme.typography.bodySmall)
                            if (c.adminReply.isNotBlank()) {
                                Text(
                                    "${AppStrings.t(lang, "Admin Reply", "एडमिन जवाब")}: ${c.adminReply}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BrandBluePrimary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
