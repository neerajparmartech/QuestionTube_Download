package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.model.AppLang
import com.example.domain.model.Booking
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.BrandBluePrimary
import com.example.ui.theme.BrandBlueVibrant
import com.example.ui.theme.BrandError
import com.example.ui.theme.BrandGreenContainer
import com.example.ui.theme.BrandGreenSuccess
import com.example.ui.theme.BrandOrangeAccent
import com.example.ui.theme.BrandOrangeContainer
import com.example.ui.theme.BrandOrangeDeep
import kotlinx.coroutines.delay

/**
 * Ola / Uber style full-attention incoming order alert overlay with countdown timer,
 * pulsing bell, TTS replay, mute, and large one-tap Accept / Reject buttons.
 */
@Composable
fun IncomingOrderAlertOverlay(
    booking: Booking,
    lang: AppLang,
    isDemo: Boolean,
    onAccept: () -> Unit,
    onReject: () -> Unit,
    onReplayVoice: () -> Unit,
    onMuteSound: () -> Unit,
    onTimeout: () -> Unit,
) {
    val totalSeconds = 45
    var secondsLeft by remember(booking.id) { mutableIntStateOf(totalSeconds) }

    LaunchedEffect(booking.id) {
        while (secondsLeft > 0) {
            delay(1_000L)
            secondsLeft -= 1
        }
        onTimeout()
    }

    val pulse = rememberInfiniteTransition(label = "order_pulse")
    val scale by pulse.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.16f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 550),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "bell_scale",
    )

    Dialog(
        onDismissRequest = { /* Force explicit Accept/Reject/Mute like Ola/Uber */ },
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = false, dismissOnClickOutside = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(BrandBluePrimary, BrandBlueVibrant)))
                .padding(20.dp),
            contentAlignment = Alignment.Center,
        ) {
            Card(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 14.dp),
                modifier = Modifier.fillMaxWidth().testTag("incoming_order_alert_card"),
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    if (isDemo) {
                        Surface(color = BrandOrangeContainer, shape = RoundedCornerShape(999.dp)) {
                            Text(
                                text = AppStrings.t(lang, "TEST ALERT PREVIEW", "टेस्ट अलर्ट प्रीव्यू"),
                                color = BrandOrangeDeep,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .scale(scale)
                            .background(BrandOrangeAccent, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = "New order ringing",
                            tint = Color.White,
                            modifier = Modifier.size(40.dp),
                        )
                    }

                    Text(
                        text = AppStrings.t(lang, "New Order in Your City!", "आपके शहर में नयी बुकिंग!"),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = BrandBluePrimary,
                        textAlign = TextAlign.Center,
                    )

                    Text(
                        text = "${AppStrings.t(lang, "Respond in", "समय शेष")} ${secondsLeft}s",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (secondsLeft <= 10) BrandError else BrandOrangeDeep,
                        fontWeight = FontWeight.Bold,
                    )
                    LinearProgressIndicator(
                        progress = { secondsLeft.toFloat() / totalSeconds.toFloat() },
                        color = if (secondsLeft <= 10) BrandError else BrandOrangeAccent,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth().height(8.dp),
                    )

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = booking.localizedServiceName(lang),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f),
                                )
                                Surface(color = BrandGreenContainer, shape = RoundedCornerShape(10.dp)) {
                                    Text(
                                        text = formatInr(booking.finalPriceInr),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = BrandGreenSuccess,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }
                            Text(
                                text = "${AppStrings.t(lang, "Customer", "ग्राहक")}: ${booking.customerName}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Row(verticalAlignment = Alignment.Top) {
                                Icon(
                                    Icons.Filled.LocationOn,
                                    contentDescription = null,
                                    tint = BrandOrangeAccent,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = booking.fullAddress.ifBlank { "${booking.cityOrVillage}, ${booking.district}" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                text = "${booking.bookingType.uppercase()} • ${booking.paymentMethod.uppercase()} • ${booking.scheduledDate} ${booking.scheduledTime}",
                                style = MaterialTheme.typography.labelSmall,
                                color = BrandBluePrimary,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }

                    // Voice replay + Mute controls
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = onReplayVoice,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("order_alert_speak_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(AppStrings.t(lang, "Speak", "सुनाएँ"))
                        }
                        OutlinedButton(
                            onClick = onMuteSound,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("order_alert_mute_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.VolumeOff, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(AppStrings.t(lang, "Mute", "म्यूट"))
                        }
                    }

                    // Huge Accept / Reject buttons
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = onReject,
                            modifier = Modifier.weight(1f).heightIn(min = 56.dp).testTag("order_alert_reject_button"),
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = null, tint = BrandError)
                            Spacer(Modifier.width(6.dp))
                            Text(AppStrings.t(lang, "REJECT", "अस्वीकार"), color = BrandError, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = onAccept,
                            colors = ButtonDefaults.buttonColors(containerColor = BrandGreenSuccess),
                            modifier = Modifier.weight(1.35f).heightIn(min = 56.dp).testTag("order_alert_accept_button"),
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(AppStrings.t(lang, "ACCEPT ORDER", "स्वीकार करें"), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
