package com.example.ui.screens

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.domain.model.Booking
import com.example.domain.model.BookingStatus
import com.example.ui.components.BookingStatusBadge
import com.example.ui.components.formatInr
import com.example.ui.components.launchDialer
import com.example.ui.components.launchUpiPayment
import com.example.ui.components.launchWhatsApp
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.BrandAmberWarning
import com.example.ui.theme.BrandBluePrimary
import com.example.ui.theme.BrandError
import com.example.ui.theme.BrandGreenSuccess
import com.example.ui.viewmodel.GharSevaUiState

@Composable
fun BookingsScreen(
    state: GharSevaUiState,
    onLoginClick: () -> Unit,
    onRefresh: () -> Unit,
    onCancelBooking: (bookingId: Long, reason: String) -> Unit,
    onMarkPaid: (bookingId: Long) -> Unit,
    onSubmitReview: (bookingId: Long, providerId: String, rating: Int, comment: String) -> Unit,
    onOpenSupport: () -> Unit,
) {
    val context = LocalContext.current
    val lang = state.lang
    var cancelTarget by remember { mutableStateOf<Booking?>(null) }
    var cancelReason by remember { mutableStateOf("") }
    var reviewTarget by remember { mutableStateOf<Booking?>(null) }
    var ratingValue by remember { mutableIntStateOf(5) }
    var reviewComment by remember { mutableStateOf("") }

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
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(
                    text = AppStrings.navBookings(lang),
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                )
                Text(
                    text = AppStrings.t(lang, "Live tracking • auto-refreshes every 15s", "लाइव स्थिति • हर 15 सेकंड में अपडेट"),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.85f),
                )
            }
            IconButton(onClick = onRefresh, modifier = Modifier.testTag("bookings_refresh_button")) {
                Icon(Icons.Filled.Refresh, contentDescription = "Refresh bookings", tint = Color.White)
            }
        }

        if (state.session == null) {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Filled.EventNote, contentDescription = null, tint = BrandBluePrimary, modifier = Modifier.size(48.dp))
                    Text(
                        text = AppStrings.t(lang, "Login to view and track your bookings", "अपनी बुकिंग देखने के लिए लॉग इन करें"),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Button(
                        onClick = onLoginClick,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(AppStrings.t(lang, "Mobile Login", "मोबाइल लॉग इन"))
                    }
                }
            }
        } else if (state.myCustomerBookings.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Filled.EventNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(48.dp))
                    Text(
                        text = AppStrings.noBookingsYet(lang),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(state.myCustomerBookings, key = { it.id }) { booking ->
                    val contactCall = booking.providerPhone.ifBlank { state.settings.supportPhone }
                    val contactWa = booking.providerPhone.ifBlank { state.settings.supportWhatsapp }
                    CustomerBookingCard(
                        booking = booking,
                        contactPhone = contactCall,
                        contactWhatsapp = contactWa,
                        lang = lang,
                        onCall = { launchDialer(context, contactCall) },
                        onWhatsApp = {
                            launchWhatsApp(
                                context,
                                contactWa,
                                "Namaste, Booking #${booking.id} (${booking.serviceNameEn}) ke baare mein baat karni hai.",
                            )
                        },
                        onPayUpi = {
                            launchUpiPayment(
                                context,
                                booking.providerName.ifBlank { "GharSeva India" },
                                booking.finalPriceInr,
                                "GharSeva Booking #${booking.id}",
                            )
                            onMarkPaid(booking.id)
                        },
                        onCancel = { cancelTarget = booking; cancelReason = "" },
                        onRate = { reviewTarget = booking; ratingValue = 5; reviewComment = "" },
                        onSupport = onOpenSupport,
                    )
                }
            }
        }
    }

    cancelTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { cancelTarget = null },
            title = { Text(AppStrings.t(lang, "Cancel Booking #${target.id}?", "बुकिंग #${target.id} रद्द करें?")) },
            text = {
                OutlinedTextField(
                    value = cancelReason,
                    onValueChange = { cancelReason = it },
                    label = { Text(AppStrings.t(lang, "Reason (optional)", "कारण (वैकल्पिक)")) },
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCancelBooking(target.id, cancelReason.ifBlank { "Cancelled by customer" })
                        cancelTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandError),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(AppStrings.t(lang, "Yes, Cancel", "हाँ, रद्द करें"))
                }
            },
            dismissButton = {
                TextButton(onClick = { cancelTarget = null }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(AppStrings.t(lang, "Keep", "नहीं"))
                }
            },
        )
    }

    reviewTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { reviewTarget = null },
            title = { Text(AppStrings.t(lang, "Rate ${target.providerName.ifBlank { "Provider" }}", "रेटिंग दें")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
                        (1..5).forEach { star ->
                            IconButton(onClick = { ratingValue = star }) {
                                Icon(
                                    imageVector = if (star <= ratingValue) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                    contentDescription = "$star star",
                                    tint = BrandAmberWarning,
                                    modifier = Modifier.size(30.dp),
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = reviewComment,
                        onValueChange = { reviewComment = it },
                        label = { Text(AppStrings.t(lang, "Share your experience", "अपना अनुभव लिखें")) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val pid = target.providerId
                        if (pid != null) {
                            onSubmitReview(target.id, pid, ratingValue, reviewComment)
                        }
                        reviewTarget = null
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(AppStrings.submit(lang))
                }
            },
            dismissButton = {
                TextButton(onClick = { reviewTarget = null }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(AppStrings.cancel(lang))
                }
            },
        )
    }
}

@Composable
private fun CustomerBookingCard(
    booking: Booking,
    contactPhone: String,
    contactWhatsapp: String,
    lang: AppLang,
    onCall: () -> Unit,
    onWhatsApp: () -> Unit,
    onPayUpi: () -> Unit,
    onCancel: () -> Unit,
    onRate: () -> Unit,
    onSupport: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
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
                        text = "#${booking.id} • ${booking.localizedServiceName(lang)}",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = "${booking.scheduledDate} • ${booking.scheduledTime} (${booking.bookingType.uppercase()})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                BookingStatusBadge(status = booking.status, lang = lang)
            }

            if (booking.providerName.isNotBlank()) {
                Text(
                    text = "${AppStrings.t(lang, "Provider", "कारीगर")}: ${booking.providerName}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Text(
                text = booking.fullAddress,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = "${AppStrings.t(lang, "Payable", "राशि")}: ${formatInr(booking.finalPriceInr)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = BrandBluePrimary,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "${if (booking.paymentMethod == "upi_online") "UPI" else "Cash"} • ${booking.paymentStatus.uppercase()}",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (booking.paymentStatus == "paid") BrandGreenSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            HorizontalDivider()

            if (contactPhone.isNotBlank() || contactWhatsapp.isNotBlank()) {
                if (contactPhone.isNotBlank()) {
                    Text(
                        text = "📞 $contactPhone" + if (booking.providerPhone.isBlank()) " (${AppStrings.t(lang, "Support", "सहायता")})" else "",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = BrandBluePrimary,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (contactPhone.isNotBlank()) {
                        OutlinedButton(onClick = onCall, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(AppStrings.call(lang))
                        }
                    }
                    if (contactWhatsapp.isNotBlank()) {
                        OutlinedButton(onClick = onWhatsApp, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Icon(Icons.Filled.Chat, contentDescription = null, tint = BrandGreenSuccess, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(AppStrings.whatsapp(lang))
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (booking.status in setOf(BookingStatus.PENDING, BookingStatus.ACCEPTED)) {
                    OutlinedButton(
                        onClick = onCancel,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Text(AppStrings.cancel(lang), color = BrandError)
                    }
                }
                if (booking.paymentMethod == "upi_online" && booking.paymentStatus != "paid" &&
                    booking.status !in setOf(BookingStatus.CANCELLED, BookingStatus.REJECTED)
                ) {
                    Button(
                        onClick = onPayUpi,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Filled.Payment, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Pay UPI")
                    }
                }
                if (booking.status == BookingStatus.COMPLETED && !booking.ratingSubmitted && booking.providerId != null) {
                    Button(
                        onClick = onRate,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Filled.Star, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(AppStrings.t(lang, "Rate", "रेटिंग"))
                    }
                }
            }

            TextButton(onClick = onSupport, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(AppStrings.t(lang, "Need help or complaint?", "मदद या शिकायत दर्ज करें?"))
            }
        }
    }
}
