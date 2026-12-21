package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppLang
import com.example.domain.model.CouponItem
import com.example.domain.model.MarketplaceSettings
import com.example.domain.model.ServiceCategory
import com.example.domain.model.ServiceProvider
import com.example.domain.model.UserLocation
import com.example.domain.model.UserSession
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.BrandGreenContainer
import com.example.ui.theme.BrandGreenSuccess

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookingBottomSheet(
    lang: AppLang,
    session: UserSession,
    category: ServiceCategory,
    provider: ServiceProvider?,
    activeLocation: UserLocation,
    coupons: List<CouponItem>,
    settings: MarketplaceSettings,
    isBusy: Boolean,
    onOpenLocation: () -> Unit,
    onConfirm: (
        bookingType: String,
        scheduledDate: String,
        scheduledTime: String,
        coupon: CouponItem?,
        paymentMethod: String,
        customerName: String,
        customerPhone: String,
        location: UserLocation,
        notes: String,
    ) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var bookingType by remember { mutableStateOf("instant") }
    var scheduledDate by remember { mutableStateOf("Tomorrow") }
    var scheduledTime by remember { mutableStateOf("10:00 AM") }
    var paymentMethod by remember { mutableStateOf("cash") }
    var selectedCoupon by remember { mutableStateOf<CouponItem?>(null) }
    var customerName by remember { mutableStateOf(session.fullName) }
    var customerPhone by remember { mutableStateOf(session.phone.removePrefix("+91")) }
    var addressLine by remember(activeLocation.addressLine) { mutableStateOf(activeLocation.addressLine) }
    var locality by remember(activeLocation.locality) { mutableStateOf(activeLocation.locality) }
    var village by remember(activeLocation.cityOrVillage) { mutableStateOf(activeLocation.cityOrVillage) }
    var district by remember(activeLocation.district) { mutableStateOf(activeLocation.district) }
    var state by remember(activeLocation.state) { mutableStateOf(activeLocation.state) }
    var pincode by remember(activeLocation.pincode) { mutableStateOf(activeLocation.pincode) }
    var notes by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    val basePrice = category.basePriceInr
    val discount = selectedCoupon?.computeDiscount(basePrice) ?: 0.0
    val total = (basePrice - discount).coerceAtLeast(0.0)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = categoryIconFor(category.iconKey),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(12.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = category.localizedName(lang),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = if (provider != null) {
                            "${provider.businessName} • ${provider.cityOrVillage}"
                        } else {
                            AppStrings.t(lang, "Auto-match nearby verified provider", "पास के भरोसेमंद कारीगर को भेजा जाएगा")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = formatInr(basePrice),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                )
            }

            if (provider != null) {
                Surface(
                    color = BrandGreenContainer,
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.Verified, contentDescription = null, tint = BrandGreenSuccess, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "${provider.ownerName} • ${provider.experienceYears} yr exp • ${provider.workingHours}",
                            style = MaterialTheme.typography.labelMedium,
                            color = BrandGreenSuccess,
                        )
                    }
                }
            }

            // Booking Type
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = bookingType == "instant",
                    onClick = { bookingType = "instant" },
                    label = { Text(AppStrings.instantService(lang)) },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                )
                FilterChip(
                    selected = bookingType == "scheduled",
                    onClick = { bookingType = "scheduled" },
                    label = { Text(AppStrings.scheduledService(lang)) },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                )
            }

            if (bookingType == "scheduled") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = scheduledDate,
                        onValueChange = { scheduledDate = it },
                        label = { Text(AppStrings.t(lang, "Date", "तारीख")) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = scheduledTime,
                        onValueChange = { scheduledTime = it },
                        label = { Text(AppStrings.t(lang, "Time", "समय")) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Customer details & full address
            OutlinedTextField(
                value = customerName,
                onValueChange = { customerName = it },
                label = { Text(AppStrings.t(lang, "Customer Name *", "ग्राहक का नाम *")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("booking_name_field"),
            )
            OutlinedTextField(
                value = customerPhone,
                onValueChange = { customerPhone = it.filter { ch -> ch.isDigit() }.take(10) },
                label = { Text(AppStrings.t(lang, "Mobile Number (10 digits) *", "मोबाइल नंबर *")) },
                prefix = { Text("+91 ") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("booking_phone_field"),
            )

            Surface(
                onClick = onOpenLocation,
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (state.isNotBlank()) "$village, $district, $state - $pincode"
                        else AppStrings.t(lang, "Tap to select village/city/PIN", "गाँव / शहर / पिन कोड चुनें"),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = AppStrings.t(lang, "Change", "बदलें"),
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }

            OutlinedTextField(
                value = addressLine,
                onValueChange = { addressLine = it },
                label = { Text(AppStrings.t(lang, "House No. / Street / Landmark *", "मकान नंबर / गली / पहचान *")) },
                trailingIcon = {
                    VoiceMicIconButton(
                        lang = lang,
                        promptText = AppStrings.t(lang, "Speak your address", "अपना पता बोलिए"),
                        testTag = "booking_address_mic",
                        onResult = { spoken -> addressLine = if (addressLine.isBlank()) spoken else "$addressLine, $spoken" },
                    )
                },
                modifier = Modifier.fillMaxWidth().testTag("booking_address_field"),
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(AppStrings.t(lang, "Problem details (optional)", "समस्या बताएं (वैकल्पिक)")) },
                trailingIcon = {
                    VoiceMicIconButton(
                        lang = lang,
                        promptText = AppStrings.t(lang, "Describe your problem", "अपनी समस्या बोलिए"),
                        testTag = "booking_notes_mic",
                        onResult = { spoken -> notes = if (notes.isBlank()) spoken else "$notes $spoken" },
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            )

            // Coupons
            val activeCoupons = coupons.filter { it.isActive }
            if (activeCoupons.isNotEmpty()) {
                Text(
                    text = AppStrings.t(lang, "Apply Offer Coupon", "कूपन ऑफर लगाएं"),
                    style = MaterialTheme.typography.titleSmall,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    activeCoupons.take(3).forEach { c ->
                        FilterChip(
                            selected = selectedCoupon?.id == c.id,
                            onClick = { selectedCoupon = if (selectedCoupon?.id == c.id) null else c },
                            leadingIcon = { Icon(Icons.Filled.LocalOffer, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("${c.code} (${c.discountPercent.toInt()}%)") },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
            }

            // Payment Method
            Text(
                text = AppStrings.t(lang, "Payment Method", "भुगतान का तरीका"),
                style = MaterialTheme.typography.titleSmall,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = paymentMethod == "cash",
                    onClick = { paymentMethod = "cash" },
                    label = { Text(AppStrings.cashPayment(lang)) },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                )
                FilterChip(
                    selected = paymentMethod == "upi_online",
                    onClick = { paymentMethod = "upi_online" },
                    label = { Text(AppStrings.upiPayment(lang)) },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                )
            }

            HorizontalDivider()

            // Summary
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                PriceRow(AppStrings.t(lang, "Service charge", "सेवा शुल्क"), formatInr(basePrice))
                if (discount > 0) {
                    PriceRow(
                        AppStrings.t(lang, "Coupon (${selectedCoupon?.code})", "कूपन छूट"),
                        "-${formatInr(discount)}",
                        valueColor = BrandGreenSuccess,
                    )
                }
                PriceRow(
                    AppStrings.t(lang, "Booking fee", "बुकिंग शुल्क"),
                    AppStrings.t(lang, "₹0 (Free)", "₹0 (मुफ़्त)"),
                    valueColor = BrandGreenSuccess,
                )
                if (!settings.marketplaceFreeMode && settings.defaultCommissionPercent > 0) {
                    PriceRow(
                        AppStrings.t(lang, "Platform fee included", "प्लेटफॉर्म शुल्क शामिल"),
                        "${settings.defaultCommissionPercent}%",
                    )
                }
                PriceRow(
                    AppStrings.t(lang, "Total Payable", "कुल देय राशि"),
                    formatInr(total),
                    bold = true,
                )
            }

            if (localError != null) {
                Text(localError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = {
                    val loc = UserLocation(
                        state = state.ifBlank { activeLocation.state },
                        district = district.ifBlank { activeLocation.district },
                        tehsil = activeLocation.tehsil,
                        cityOrVillage = village.ifBlank { activeLocation.cityOrVillage },
                        locality = locality.ifBlank { activeLocation.locality },
                        pincode = pincode.ifBlank { activeLocation.pincode },
                        addressLine = addressLine,
                    )
                    if (!loc.isComplete) {
                        localError = AppStrings.t(lang, "Please select your full village/city & PIN first.", "कृपया पहले अपना गाँव/शहर व पिन कोड चुनें।")
                    } else if (addressLine.trim().length < 3) {
                        localError = AppStrings.t(lang, "Enter your house/street landmark.", "कृपया अपना मकान नंबर / पता लिखें।")
                    } else {
                        localError = null
                        onConfirm(
                            bookingType,
                            if (bookingType == "scheduled") scheduledDate else "Today",
                            if (bookingType == "scheduled") scheduledTime else "ASAP",
                            selectedCoupon,
                            paymentMethod,
                            customerName,
                            customerPhone,
                            loc,
                            notes,
                        )
                    }
                },
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("confirm_booking_button"),
            ) {
                Text(
                    text = if (isBusy) AppStrings.t(lang, "Booking...", "बुक हो रहा है...") else "${AppStrings.confirmBooking(lang)} • ${formatInr(total)}",
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun PriceRow(
    label: String,
    value: String,
    bold: Boolean = false,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        )
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
            color = valueColor,
        )
    }
}
