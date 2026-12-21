package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bathtub
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Carpenter
import androidx.compose.material.icons.filled.Chair
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Countertops
import androidx.compose.material.icons.filled.FormatPaint
import androidx.compose.material.icons.filled.HomeRepairService
import androidx.compose.material.icons.filled.Hvac
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.LocalLaundryService
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.PestControl
import androidx.compose.material.icons.filled.Plumbing
import androidx.compose.material.icons.filled.Power
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Water
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Yard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppLang
import com.example.domain.model.BookingStatus
import com.example.domain.model.VerificationStatus
import com.example.ui.theme.BrandAmberContainer
import com.example.ui.theme.BrandAmberWarning
import com.example.ui.theme.BrandBlueContainer
import com.example.ui.theme.BrandBluePrimary
import com.example.ui.theme.BrandError
import com.example.ui.theme.BrandErrorContainer
import com.example.ui.theme.BrandGreenContainer
import com.example.ui.theme.BrandGreenSuccess
import com.example.ui.theme.BrandOrangeContainer
import com.example.ui.theme.BrandOrangeDeep
import java.net.URLEncoder
import kotlin.math.roundToInt

fun categoryIconFor(iconKey: String): ImageVector = when (iconKey.lowercase()) {
    "bolt" -> Icons.Filled.Bolt
    "plumbing" -> Icons.Filled.Plumbing
    "carpenter" -> Icons.Filled.Carpenter
    "ac_unit" -> Icons.Filled.AcUnit
    "hvac" -> Icons.Filled.Hvac
    "kitchen" -> Icons.Filled.Kitchen
    "local_laundry_service" -> Icons.Filled.LocalLaundryService
    "water_drop" -> Icons.Filled.WaterDrop
    "cleaning_services" -> Icons.Filled.CleaningServices
    "auto_awesome" -> Icons.Filled.AutoAwesome
    "bathtub" -> Icons.Filled.Bathtub
    "countertops" -> Icons.Filled.Countertops
    "chair" -> Icons.Filled.Chair
    "pest_control" -> Icons.Filled.PestControl
    "format_paint" -> Icons.Filled.FormatPaint
    "videocam" -> Icons.Filled.Videocam
    "power" -> Icons.Filled.Power
    "battery_charging_full" -> Icons.Filled.BatteryChargingFull
    "water" -> Icons.Filled.Water
    "home_repair_service" -> Icons.Filled.HomeRepairService
    "local_shipping" -> Icons.Filled.LocalShipping
    "yard" -> Icons.Filled.Yard
    else -> Icons.Filled.Build
}

fun formatInr(amount: Double): String {
    val rounded = amount.roundToInt()
    return if (kotlin.math.abs(amount - rounded) < 0.01) "₹$rounded" else "₹${"%.2f".format(amount)}"
}

fun launchDialer(context: Context, phone: String) {
    val clean = phone.filter { it.isDigit() || it == '+' }
    if (clean.isBlank()) return
    runCatching {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean"))
        context.startActivity(intent)
    }.onFailure {
        Toast.makeText(context, "No dialer app available", Toast.LENGTH_SHORT).show()
    }
}

fun launchWhatsApp(context: Context, phone: String, message: String = "Namaste! GharSeva India se sampark kar raha hoon.") {
    val digits = phone.filter { it.isDigit() }
    val withCc = if (digits.length == 10) "91$digits" else digits
    if (withCc.isBlank()) return
    runCatching {
        val encoded = URLEncoder.encode(message, "UTF-8")
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$withCc?text=$encoded"))
        context.startActivity(intent)
    }.onFailure {
        Toast.makeText(context, "WhatsApp not available on device", Toast.LENGTH_SHORT).show()
    }
}

fun launchUpiPayment(
    context: Context,
    payeeName: String,
    amountInr: Double,
    note: String,
) {
    val encodedName = URLEncoder.encode(payeeName, "UTF-8")
    val encodedNote = URLEncoder.encode(note, "UTF-8")
    val uri = Uri.parse("upi://pay?pn=$encodedName&am=${"%.2f".format(amountInr)}&cu=INR&tn=$encodedNote")
    runCatching {
        context.startActivity(Intent.createChooser(Intent(Intent.ACTION_VIEW, uri), "Pay with UPI"))
    }.onFailure {
        Toast.makeText(context, "No UPI app installed. You can pay cash after service.", Toast.LENGTH_LONG).show()
    }
}

@Composable
fun LanguageToggleChip(
    lang: AppLang,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(999.dp),
        color = Color.White.copy(alpha = 0.18f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag("language_toggle_button"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.Translate,
                contentDescription = "Switch language",
                tint = Color.White,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = if (lang == AppLang.HINDI) "EN" else "हिंदी",
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
fun BookingStatusBadge(status: BookingStatus, lang: AppLang) {
    val (bg, fg, labelEn, labelHi) = when (status) {
        BookingStatus.PENDING -> Quad(BrandAmberContainer, BrandAmberWarning, "Pending", "प्रतीक्षारत")
        BookingStatus.ACCEPTED -> Quad(BrandBlueContainer, BrandBluePrimary, "Accepted", "स्वीकृत")
        BookingStatus.ON_THE_WAY -> Quad(BrandOrangeContainer, BrandOrangeDeep, "On the Way", "रास्ते में")
        BookingStatus.IN_PROGRESS -> Quad(BrandBlueContainer, BrandBluePrimary, "Working", "काम चालू")
        BookingStatus.COMPLETED -> Quad(BrandGreenContainer, BrandGreenSuccess, "Completed", "पूर्ण")
        BookingStatus.CANCELLED -> Quad(BrandErrorContainer, BrandError, "Cancelled", "रद्द")
        BookingStatus.REJECTED -> Quad(BrandErrorContainer, BrandError, "Rejected", "अस्वीकृत")
    }
    Box(
        modifier = Modifier
            .background(bg, RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(
            text = if (lang == AppLang.HINDI) labelHi else labelEn,
            color = fg,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
fun VerificationBadge(status: VerificationStatus, lang: AppLang) {
    val (bg, fg, labelEn, labelHi) = when (status) {
        VerificationStatus.APPROVED -> Quad(BrandGreenContainer, BrandGreenSuccess, "Verified", "सत्यापित")
        VerificationStatus.PENDING -> Quad(BrandAmberContainer, BrandAmberWarning, "Pending Review", "सत्यापन लंबित")
        VerificationStatus.REJECTED -> Quad(BrandErrorContainer, BrandError, "Rejected", "अस्वीकृत")
    }
    Box(
        modifier = Modifier
            .background(bg, RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(
            text = if (lang == AppLang.HINDI) labelHi else labelEn,
            color = fg,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
        )
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
