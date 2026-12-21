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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.domain.model.AppLang
import com.example.domain.model.BookingStatus
import com.example.domain.model.MarketplaceSettings
import com.example.domain.model.ServiceCategory
import com.example.domain.model.UserRole
import com.example.domain.model.VerificationStatus
import com.example.ui.components.BookingStatusBadge
import com.example.ui.components.VerificationBadge
import com.example.ui.components.formatInr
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
fun AdminPanelScreen(
    state: GharSevaUiState,
    onRefresh: () -> Unit,
    onClaimFirstAdmin: () -> Unit,
    onVerifyProvider: (providerId: Long, status: VerificationStatus, note: String) -> Unit,
    onUpdateBooking: (bookingId: Long, status: BookingStatus, reason: String?) -> Unit,
    onAddCategory: (nameEn: String, nameHi: String, price: Double, desc: String, iconKey: String) -> Unit,
    onUpdateCategory: (categoryId: Long, price: Double?, isActive: Boolean?) -> Unit,
    onAddLocation: (state: String, district: String, tehsil: String, placeName: String, placeType: String, pincode: String) -> Unit,
    onAddCoupon: (code: String, titleEn: String, titleHi: String, pct: Double, maxDisc: Double, minOrder: Double) -> Unit,
    onToggleCoupon: (id: Long, active: Boolean) -> Unit,
    onUpdateSettings: (MarketplaceSettings) -> Unit,
    onResolveComplaint: (id: Long, status: String, reply: String) -> Unit,
) {
    val lang = state.lang
    val isAdmin = state.session?.role == UserRole.ADMIN

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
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
                    AppStrings.superAdmin(lang),
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    AppStrings.t(lang, "All-India marketplace control center", "अखिल भारतीय मार्केटप्लेस प्रबंधन"),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.88f),
                )
            }
            IconButton(onClick = onRefresh, modifier = Modifier.testTag("admin_refresh_button")) {
                Icon(Icons.Filled.Refresh, contentDescription = "Refresh", tint = Color.White)
            }
        }

        if (!isAdmin) {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(48.dp), tint = BrandBluePrimary)
                        Text(
                            AppStrings.t(lang, "Super Admin Access Only", "केवल सुपर एडमिन के लिए"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        if (state.session != null && !state.hasAdmin) {
                            Text(
                                AppStrings.t(lang, "No admin is configured yet. Claim first-run owner rights below.", "अभी कोई एडमिन नहीं है। नीचे क्लिक कर सक्रिय करें।"),
                                style = MaterialTheme.typography.bodySmall,
                            )
                            Button(onClick = onClaimFirstAdmin, modifier = Modifier.heightIn(min = 48.dp)) {
                                Text(AppStrings.t(lang, "Activate Super Admin", "सुपर एडमिन सक्रिय करें"))
                            }
                        } else {
                            Text(
                                AppStrings.t(lang, "Sign in with your Super Admin account to manage the marketplace.", "कृपया अपने सुपर एडमिन खाते से लॉग इन करें।"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            return@Column
        }

        var selectedTab by remember { mutableIntStateOf(0) }
        val tabs = listOf(
            "Overview",
            "Providers (${state.adminAnalytics.pendingProviders})",
            "Bookings",
            "Services",
            "Locations",
            "Offers & Fees",
            "Complaints",
        )

        ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 12.dp, containerColor = MaterialTheme.colorScheme.surface) {
            tabs.forEachIndexed { idx, label ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(label, maxLines = 1, fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Medium) },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("admin_tab_$idx"),
                )
            }
        }

        when (selectedTab) {
            0 -> AdminOverviewTab(state)
            1 -> AdminProvidersTab(state, onVerifyProvider)
            2 -> AdminBookingsTab(state, onUpdateBooking)
            3 -> AdminServicesTab(state, onAddCategory, onUpdateCategory)
            4 -> AdminLocationsTab(state, onAddLocation)
            5 -> AdminOffersSettingsTab(state, onAddCoupon, onToggleCoupon, onUpdateSettings)
            6 -> AdminComplaintsUsersTab(state, onResolveComplaint)
        }
    }
}

@Composable
private fun AdminOverviewTab(state: GharSevaUiState) {
    val a = state.adminAnalytics
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiCard("Customers", "${a.totalCustomers}", BrandBluePrimary, Modifier.weight(1f))
                KpiCard("Approved Providers", "${a.approvedProviders}", BrandGreenSuccess, Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiCard("Pending KYC", "${a.pendingProviders}", BrandOrangeDeep, Modifier.weight(1f))
                KpiCard("Open Complaints", "${a.openComplaints}", BrandError, Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiCard("Active Bookings", "${a.activeBookings}", BrandBluePrimary, Modifier.weight(1f))
                KpiCard("Completed", "${a.completedBookings}", BrandGreenSuccess, Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiCard("Total GMV", formatInr(a.grossMerchandiseValueInr), BrandBluePrimary, Modifier.weight(1f))
                KpiCard("Commission", formatInr(a.totalCommissionInr), BrandOrangeDeep, Modifier.weight(1f))
            }
        }
        item {
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Marketplace Mode", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        text = if (state.settings.marketplaceFreeMode) {
                            "Free Launch Active • Commission: ${state.settings.defaultCommissionPercent}% • 0 mandatory fee"
                        } else {
                            "Commission Mode • Rate: ${state.settings.defaultCommissionPercent}%"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text("Cancelled / Rejected Bookings: ${a.cancelledBookings}", style = MaterialTheme.typography.bodySmall)
                    Text("Active Service Categories: ${state.activeCategories.size} / ${state.categories.size}", style = MaterialTheme.typography.bodySmall)
                    Text("Seeded / Added Locations: ${state.locations.size}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun KpiCard(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = color)
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun AdminProvidersTab(
    state: GharSevaUiState,
    onVerifyProvider: (Long, VerificationStatus, String) -> Unit,
) {
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (state.providers.isEmpty()) {
            item { Text("No providers registered yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        items(state.providers, key = { it.id }) { p ->
            var note by remember(p.id) { mutableStateOf(p.adminNote) }
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            if (p.photoUrl.isNotBlank()) {
                                AsyncImage(
                                    model = p.photoUrl,
                                    contentDescription = p.businessName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(44.dp).clip(CircleShape),
                                )
                                Spacer(Modifier.width(10.dp))
                            }
                            Column {
                                Text(p.businessName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("${p.ownerName} • ${p.phone}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        VerificationBadge(status = p.verificationStatus, lang = AppLang.ENGLISH)
                    }
                    Text("📍 ${p.cityOrVillage}, ${p.district}, ${p.state} - ${p.pincode}", style = MaterialTheme.typography.bodySmall)
                    if (p.serviceAreas.isNotEmpty()) {
                        Text("Areas: ${p.serviceAreas.joinToString(", ")}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("Services: ${p.categories.joinToString(", ")}", style = MaterialTheme.typography.labelSmall)
                    Text("ID: ${p.idDocType} • ${if (p.idDocUrl.isNotBlank()) "Uploaded ✓" else "Not uploaded"}", style = MaterialTheme.typography.labelSmall)
                    if (p.idDocUrl.isNotBlank()) {
                        AsyncImage(
                            model = p.idDocUrl,
                            contentDescription = "ID Document",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().heightIn(max = 120.dp).clip(RoundedCornerShape(10.dp)),
                        )
                    }
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Admin Note (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onVerifyProvider(p.id, VerificationStatus.APPROVED, note) },
                            colors = ButtonDefaults.buttonColors(containerColor = BrandGreenSuccess),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Approve")
                        }
                        OutlinedButton(
                            onClick = { onVerifyProvider(p.id, VerificationStatus.REJECTED, note) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = null, tint = BrandError, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Reject", color = BrandError)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminBookingsTab(
    state: GharSevaUiState,
    onUpdateBooking: (Long, BookingStatus, String?) -> Unit,
) {
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (state.bookings.isEmpty()) {
            item { Text("No bookings yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        items(state.bookings, key = { it.id }) { b ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("#${b.id} • ${b.serviceNameEn}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        BookingStatusBadge(b.status, AppLang.ENGLISH)
                    }
                    Text("Customer: ${b.customerName} (${b.customerPhone})", style = MaterialTheme.typography.bodySmall)
                    Text("Provider: ${b.providerName.ifBlank { "Unassigned" }}", style = MaterialTheme.typography.bodySmall)
                    Text("📍 ${b.fullAddress}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${formatInr(b.finalPriceInr)} • ${b.paymentMethod.uppercase()} (${b.paymentStatus})", style = MaterialTheme.typography.labelLarge, color = BrandBluePrimary)
                    if (b.status in setOf(BookingStatus.PENDING, BookingStatus.ACCEPTED, BookingStatus.ON_THE_WAY, BookingStatus.IN_PROGRESS)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onUpdateBooking(b.id, BookingStatus.COMPLETED, null) },
                                colors = ButtonDefaults.buttonColors(containerColor = BrandGreenSuccess),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            ) { Text("Complete") }
                            OutlinedButton(
                                onClick = { onUpdateBooking(b.id, BookingStatus.CANCELLED, "Cancelled by Admin") },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            ) { Text("Cancel", color = BrandError) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminServicesTab(
    state: GharSevaUiState,
    onAddCategory: (String, String, Double, String, String) -> Unit,
    onUpdateCategory: (Long, Double?, Boolean?) -> Unit,
) {
    var nameEn by remember { mutableStateOf("") }
    var nameHi by remember { mutableStateOf("") }
    var priceText by remember { mutableStateOf("299") }
    var desc by remember { mutableStateOf("") }
    var editTarget by remember { mutableStateOf<ServiceCategory?>(null) }
    var editPrice by remember { mutableStateOf("") }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Add New Service Category", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = nameEn, onValueChange = { nameEn = it }, label = { Text("Name (EN)") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = nameHi, onValueChange = { nameHi = it }, label = { Text("नाम (HI)") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = priceText,
                            onValueChange = { priceText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("Price ₹") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(0.6f),
                        )
                        OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Short Description") }, singleLine = true, modifier = Modifier.weight(1.4f))
                    }
                    Button(
                        onClick = {
                            val p = priceText.toDoubleOrNull() ?: 199.0
                            if (nameEn.isNotBlank()) {
                                onAddCategory(nameEn.trim(), nameHi.ifBlank { nameEn }.trim(), p, desc.trim(), "build")
                                nameEn = ""
                                nameHi = ""
                                desc = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BrandOrangeAccent),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add Category")
                    }
                }
            }
        }
        items(state.categories, key = { it.id }) { cat ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${cat.nameEn} (${cat.nameHi})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(formatInr(cat.basePriceInr), style = MaterialTheme.typography.labelLarge, color = BrandBluePrimary)
                    }
                    TextButton(onClick = {
                        editTarget = cat
                        editPrice = cat.basePriceInr.toInt().toString()
                    }) { Text("Edit ₹") }
                    Switch(
                        checked = cat.isActive,
                        onCheckedChange = { active -> onUpdateCategory(cat.id, null, active) },
                    )
                }
            }
        }
    }

    editTarget?.let { cat ->
        AlertDialog(
            onDismissRequest = { editTarget = null },
            title = { Text("Update Price: ${cat.nameEn}") },
            text = {
                OutlinedTextField(
                    value = editPrice,
                    onValueChange = { editPrice = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Base Price (INR)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                )
            },
            confirmButton = {
                Button(onClick = {
                    editPrice.toDoubleOrNull()?.let { onUpdateCategory(cat.id, it, null) }
                    editTarget = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editTarget = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun AdminLocationsTab(
    state: GharSevaUiState,
    onAddLocation: (String, String, String, String, String, String) -> Unit,
) {
    var locState by remember { mutableStateOf("") }
    var district by remember { mutableStateOf("") }
    var tehsil by remember { mutableStateOf("") }
    var placeName by remember { mutableStateOf("") }
    var placeType by remember { mutableStateOf("Village") }
    var pincode by remember { mutableStateOf("") }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Add Village / Kasba / Town / City / PIN", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = locState, onValueChange = { locState = it }, label = { Text("State / UT *") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = district, onValueChange = { district = it }, label = { Text("District *") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = tehsil, onValueChange = { tehsil = it }, label = { Text("Tehsil / Block") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = placeName, onValueChange = { placeName = it }, label = { Text("Village / City *") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = placeType, onValueChange = { placeType = it }, label = { Text("Type (Village/Kasba)") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(
                            value = pincode,
                            onValueChange = { pincode = it.filter { ch -> ch.isDigit() }.take(6) },
                            label = { Text("PIN Code *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Button(
                        onClick = {
                            if (locState.isNotBlank() && district.isNotBlank() && placeName.isNotBlank() && pincode.length == 6) {
                                onAddLocation(locState.trim(), district.trim(), tehsil.trim(), placeName.trim(), placeType.ifBlank { "Village" }.trim(), pincode)
                                placeName = ""
                                pincode = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) { Text("Add Location") }
                }
            }
        }
        items(state.locations, key = { it.id }) { loc ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${loc.placeName} (${loc.placeType})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("${loc.tehsil.ifBlank { "-" }}, ${loc.district}, ${loc.state}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(loc.pincode, style = MaterialTheme.typography.labelLarge, color = BrandBluePrimary, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun AdminOffersSettingsTab(
    state: GharSevaUiState,
    onAddCoupon: (String, String, String, Double, Double, Double) -> Unit,
    onToggleCoupon: (Long, Boolean) -> Unit,
    onUpdateSettings: (MarketplaceSettings) -> Unit,
) {
    var commission by remember(state.settings.defaultCommissionPercent) { mutableStateOf(state.settings.defaultCommissionPercent.toString()) }
    var freeMode by remember(state.settings.marketplaceFreeMode) { mutableStateOf(state.settings.marketplaceFreeMode) }
    var supportPhone by remember(state.settings.supportPhone) { mutableStateOf(state.settings.supportPhone) }
    var supportWa by remember(state.settings.supportWhatsapp) { mutableStateOf(state.settings.supportWhatsapp) }

    var code by remember { mutableStateOf("") }
    var titleEn by remember { mutableStateOf("") }
    var pct by remember { mutableStateOf("10") }
    var maxDisc by remember { mutableStateOf("150") }
    var minOrder by remember { mutableStateOf("199") }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Commission & Support Settings", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Free Launch Mode (0% fee)", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = freeMode, onCheckedChange = { freeMode = it })
                    }
                    OutlinedTextField(
                        value = commission,
                        onValueChange = { commission = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Commission % (for future monetization)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(value = supportPhone, onValueChange = { supportPhone = it }, label = { Text("Support Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = supportWa, onValueChange = { supportWa = it }, label = { Text("Support WhatsApp") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            onUpdateSettings(
                                MarketplaceSettings(
                                    defaultCommissionPercent = commission.toDoubleOrNull() ?: 0.0,
                                    marketplaceFreeMode = freeMode,
                                    supportPhone = supportPhone.trim(),
                                    supportWhatsapp = supportWa.trim(),
                                ),
                            )
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) { Text("Save Settings") }
                }
            }
        }
        item {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Create Promo Coupon", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = code, onValueChange = { code = it.uppercase() }, label = { Text("CODE *") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = titleEn, onValueChange = { titleEn = it }, label = { Text("Offer Title") }, singleLine = true, modifier = Modifier.weight(1.4f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = pct, onValueChange = { pct = it.filter { c -> c.isDigit() } }, label = { Text("% Off") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = maxDisc, onValueChange = { maxDisc = it.filter { c -> c.isDigit() } }, label = { Text("Max ₹") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = minOrder, onValueChange = { minOrder = it.filter { c -> c.isDigit() } }, label = { Text("Min ₹") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Button(
                        onClick = {
                            if (code.isNotBlank()) {
                                onAddCoupon(
                                    code.trim(),
                                    titleEn.ifBlank { "${pct}% Off" },
                                    titleEn.ifBlank { "${pct}% छूट" },
                                    pct.toDoubleOrNull() ?: 10.0,
                                    maxDisc.toDoubleOrNull() ?: 100.0,
                                    minOrder.toDoubleOrNull() ?: 199.0,
                                )
                                code = ""
                                titleEn = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BrandOrangeAccent),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) { Text("Create Coupon") }
                }
            }
        }
        items(state.coupons, key = { it.id }) { cp ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${cp.code} • ${cp.discountPercent.toInt()}% OFF", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("${cp.titleEn} (Min ${formatInr(cp.minOrderInr)}, Max ${formatInr(cp.maxDiscountInr)})", style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(checked = cp.isActive, onCheckedChange = { onToggleCoupon(cp.id, it) })
                }
            }
        }
    }
}

@Composable
private fun AdminComplaintsUsersTab(
    state: GharSevaUiState,
    onResolveComplaint: (Long, String, String) -> Unit,
) {
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Text("Customer Complaints (${state.complaints.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        items(state.complaints, key = { it.id }) { c ->
            var reply by remember(c.id) { mutableStateOf(c.adminReply) }
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("#${c.id} • ${c.subject}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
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
                    Text("${c.userName} (${c.userPhone})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(c.description, style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(value = reply, onValueChange = { reply = it }, label = { Text("Admin Reply") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = { onResolveComplaint(c.id, "resolved", reply.ifBlank { "Resolved by support." }) },
                        colors = ButtonDefaults.buttonColors(containerColor = BrandGreenSuccess),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) { Text("Mark Resolved") }
                }
            }
        }
        item {
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            Text("Registered Users (${state.adminProfiles.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        items(state.adminProfiles, key = { it.id }) { u ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(u.fullName.ifBlank { "User" }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("${u.phone} • ${listOf(u.cityOrVillage, u.district, u.state).filter { it.isNotBlank() }.joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
                    }
                    Text(u.role.name, style = MaterialTheme.typography.labelSmall, color = BrandBluePrimary, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
