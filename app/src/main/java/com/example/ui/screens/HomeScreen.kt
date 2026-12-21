package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.model.AppLang
import com.example.domain.model.CouponItem
import com.example.domain.model.ServiceCategory
import com.example.domain.model.ServiceProvider
import com.example.ui.components.LanguageToggleChip
import com.example.ui.components.categoryIconFor
import com.example.ui.components.formatInr
import com.example.ui.components.launchDialer
import com.example.ui.components.launchWhatsApp
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.BrandAmberWarning
import com.example.ui.theme.BrandBluePrimary
import com.example.ui.theme.BrandBlueVibrant
import com.example.ui.theme.BrandGreenContainer
import com.example.ui.theme.BrandGreenSuccess
import com.example.ui.theme.BrandOrangeAccent
import com.example.ui.theme.BrandOrangeContainer
import com.example.ui.theme.BrandOrangeDeep
import com.example.ui.viewmodel.GharSevaUiState

@Composable
fun HomeScreen(
    state: GharSevaUiState,
    onToggleLang: () -> Unit,
    onOpenLocation: () -> Unit,
    onSearchChange: (String) -> Unit,
    onSelectCategoryFilter: (String?) -> Unit,
    onBookCategory: (ServiceCategory) -> Unit,
    onBookProvider: (ServiceProvider, ServiceCategory) -> Unit,
    onJoinAsProvider: () -> Unit,
    onRefresh: () -> Unit,
    onSpeakText: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val lang = state.lang
    val locationLabel = state.activeLocation.shortDisplay.ifBlank {
        AppStrings.t(lang, "Select Village / Town / City", "अपना गाँव / कस्बा / शहर चुनें")
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        // Blue gradient Marketplace Header with Location + Language + Search
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(BrandBluePrimary, BrandBlueVibrant)))
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Surface(
                        onClick = onOpenLocation,
                        color = Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("home_location_button"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(end = 8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(BrandOrangeAccent, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Filled.LocationOn,
                                    contentDescription = "Location",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "GharSeva India",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Icon(
                                        Icons.Filled.KeyboardArrowDown,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Text(
                                    text = locationLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.9f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    LanguageToggleChip(lang = lang, onToggle = onToggleLang)
                }

                // Search Bar
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = {
                        Text(
                            AppStrings.searchHint(lang),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = BrandBluePrimary) },
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (state.searchQuery.isNotBlank()) {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Clear search")
                                }
                            }
                            com.example.ui.components.VoiceMicIconButton(
                                lang = lang,
                                promptText = AppStrings.t(lang, "Speak a service name", "सेवा का नाम बोलिए"),
                                testTag = "home_search_mic",
                                onResult = onSearchChange,
                            )
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        focusedBorderColor = BrandOrangeAccent,
                        unfocusedBorderColor = Color.Transparent,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_search_input"),
                )
            }
        }

        // Clean retry banner only if services fail to load
        if (!state.errorMessage.isNullOrBlank() && state.categories.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = AppStrings.t(
                                lang,
                                "Unable to load services. Please check connection.",
                                "सेवाएँ लोड नहीं हो सकीं। कृपया दोबारा कोशिश करें।",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                        )
                        OutlinedButton(onClick = onRefresh, modifier = Modifier.heightIn(min = 48.dp)) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(AppStrings.t(lang, "Retry", "फिर कोशिश"))
                        }
                    }
                }
            }
        }

        // Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .height(172.dp)
                    .clip(RoundedCornerShape(22.dp)),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_gharseva_hero_1797845669794),
                    contentDescription = "Trusted home services across India",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0xE00A355C),
                                    Color(0x990A355C),
                                    Color.Transparent,
                                ),
                            ),
                        ),
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Surface(
                        color = BrandOrangeAccent,
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Text(
                            text = AppStrings.freeBookingBadge(lang),
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = AppStrings.t(
                                lang,
                                "Har Gaon, Har Shahar\nGhar Baithe Seva",
                                "हर गाँव, हर शहर\nघर बैठे भरोसेमंद सेवा",
                            ),
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                        )
                        Text(
                            text = AppStrings.t(
                                lang,
                                "22+ services • Local verified professionals",
                                "22+ सेवाएँ • आपके पास सत्यापित कारीगर",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.9f),
                        )
                    }
                }
            }
        }

        // Featured Service Showcase Cards
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                FeaturedVisualCard(
                    imageRes = R.drawable.img_gharseva_ac_elec_1797845672959,
                    title = AppStrings.t(lang, "AC & Electrical", "एसी और बिजली"),
                    subtitle = AppStrings.t(lang, "From ₹149", "₹149 से शुरू"),
                    modifier = Modifier.weight(1f),
                    onClick = {
                        state.activeCategories.firstOrNull { it.slug == "ac_repair" || it.slug == "electrician" }
                            ?.let(onBookCategory)
                    },
                )
                FeaturedVisualCard(
                    imageRes = R.drawable.img_gharseva_cleaning_1797845671366,
                    title = AppStrings.t(lang, "Deep Cleaning", "डीप क्लीनिंग"),
                    subtitle = AppStrings.t(lang, "From ₹299", "₹299 से शुरू"),
                    modifier = Modifier.weight(1f),
                    onClick = {
                        state.activeCategories.firstOrNull { it.slug == "home_cleaning" || it.slug == "deep_cleaning" }
                            ?.let(onBookCategory)
                    },
                )
            }
            Spacer(Modifier.height(14.dp))
        }

        // Active Coupons Carousel
        val activeCoupons = state.coupons.filter { it.isActive }
        if (activeCoupons.isNotEmpty()) {
            item {
                Text(
                    text = AppStrings.activeOffers(lang),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(activeCoupons, key = { it.id }) { coupon ->
                        CouponCard(coupon = coupon, lang = lang)
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }

        // All 22+ Service Categories Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${AppStrings.popularServices(lang)} (${state.filteredCategories.size})",
                    style = MaterialTheme.typography.titleMedium,
                )
                if (state.selectedCategoryFilter != null) {
                    Text(
                        text = AppStrings.t(lang, "All", "सभी"),
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }

        if (state.isLoading && state.categories.isEmpty()) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        } else {
            // Render clean 2-column category grid inside LazyColumn
            val rows = state.filteredCategories.chunked(2)
            items(rows) { pair ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    pair.forEach { cat ->
                        ServiceCategoryCard(
                            category = cat,
                            lang = lang,
                            selected = state.selectedCategoryFilter == cat.slug,
                            onSelect = { onSelectCategoryFilter(if (state.selectedCategoryFilter == cat.slug) null else cat.slug) },
                            onBook = { onBookCategory(cat) },
                            onSpeak = {
                                val price = cat.basePriceInr.toInt()
                                val text = if (lang == AppLang.HINDI) {
                                    "${cat.localizedName(lang)}, शुरुआती शुल्क $price रुपये। ${cat.localizedDesc(lang)}"
                                } else {
                                    "${cat.nameEn}, starting at $price rupees. ${cat.descriptionEn}"
                                }
                                onSpeakText(text)
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        // Nearby Verified Providers Section
        item {
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = AppStrings.nearbyProviders(lang),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                if (state.selectedCategoryFilter != null) {
                    FilterChip(
                        selected = true,
                        onClick = { onSelectCategoryFilter(null) },
                        label = { Text(AppStrings.t(lang, "Clear", "हटाएं")) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
        }

        val providers = state.nearbyApprovedProviders
        if (!state.hasSelectedLocation) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = BrandOrangeAccent,
                            modifier = Modifier.size(34.dp),
                        )
                        Text(
                            text = AppStrings.t(
                                lang,
                                "Select your city, town or village to see only local verified providers.",
                                "सिर्फ अपने शहर, कस्बे या गाँव के सत्यापित कारीगर देखने के लिए लोकेशन चुनें।",
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = onOpenLocation,
                            colors = ButtonDefaults.buttonColors(containerColor = BrandBluePrimary),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("home_select_city_button"),
                        ) {
                            Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(AppStrings.t(lang, "Select Your City / Village", "अपना शहर / गाँव चुनें"))
                        }
                    }
                }
            }
        } else if (providers.isEmpty()) {
            val activeCity = state.activeLocation.cityOrVillage
                .ifBlank { state.activeLocation.district }
                .ifBlank { state.activeLocation.pincode }
                .ifBlank { state.activeLocation.state }
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            Icons.Filled.Build,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp),
                        )
                        Text(
                            text = AppStrings.t(
                                lang,
                                "No verified providers in $activeCity yet. You can still book and local pros will be notified!",
                                "$activeCity में अभी कोई सत्यापित कारीगर उपलब्ध नहीं है। आप फिर भी बुकिंग कर सकते हैं!",
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else {
            items(providers.take(15), key = { it.id }) { provider ->
                val firstCat = state.activeCategories.firstOrNull { it.slug in provider.categories }
                    ?: state.activeCategories.firstOrNull()
                ProviderMarketplaceCard(
                    provider = provider,
                    isLocalMatch = true,
                    lang = lang,
                    categories = state.activeCategories,
                    onCall = { launchDialer(context, provider.phone) },
                    onWhatsApp = {
                        launchWhatsApp(
                            context,
                            provider.whatsapp.ifBlank { provider.phone },
                            "Namaste ${provider.ownerName}, mujhe GharSeva India par service chahiye.",
                        )
                    },
                    onBook = { if (firstCat != null) onBookProvider(provider, firstCat) },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                )
            }
        }

        // Join as Service Provider Callout
        item {
            Spacer(Modifier.height(14.dp))
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.img_gharseva_provider_join_1797845670826),
                        contentDescription = "Join GharSeva India as service professional",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(RoundedCornerShape(16.dp)),
                    )
                    Text(
                        text = AppStrings.t(
                            lang,
                            "Are you a skilled technician or worker?",
                            "क्या आप बिजली मिस्त्री, प्लंबर या कारीगर हैं?",
                        ),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = AppStrings.t(
                            lang,
                            "Register free from any village, kasba or city. Zero subscription fee!",
                            "किसी भी गाँव, कस्बे या शहर से मुफ़्त जुड़ें। कोई सब्सक्रिप्शन शुल्क नहीं!",
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = onJoinAsProvider,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("home_join_provider_button"),
                    ) {
                        Text(AppStrings.t(lang, "Register as Service Provider (Free)", "कारीगर के रूप में मुफ़्त जुड़ें"))
                    }
                }
            }
        }
    }
}

@Composable
private fun FeaturedVisualCard(
    imageRes: Int,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 2.dp,
        modifier = modifier.height(112.dp),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = imageRes),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC092642)))),
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp),
            ) {
                Text(title, color = Color.White, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                Text(subtitle, color = BrandOrangeContainer, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun CouponCard(coupon: CouponItem, lang: AppLang) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = BrandOrangeContainer,
        border = BorderStroke(1.dp, BrandOrangeAccent.copy(alpha = 0.45f)),
        modifier = Modifier.width(240.dp),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Filled.LocalOffer,
                contentDescription = null,
                tint = BrandOrangeDeep,
                modifier = Modifier.size(26.dp),
            )
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = coupon.code,
                    style = MaterialTheme.typography.labelLarge,
                    color = BrandOrangeDeep,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = coupon.localizedTitle(lang),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ServiceCategoryCard(
    category: ServiceCategory,
    lang: AppLang,
    selected: Boolean,
    onSelect: () -> Unit,
    onBook: () -> Unit,
    onSpeak: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        onClick = onBook,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) BrandOrangeAccent else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier.testTag("category_card_${category.slug}"),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(
                        imageVector = categoryIconFor(category.iconKey),
                        contentDescription = category.nameEn,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(9.dp),
                    )
                }
                Text(
                    text = formatInr(category.basePriceInr),
                    style = MaterialTheme.typography.titleSmall,
                    color = BrandOrangeDeep,
                    fontWeight = FontWeight.Bold,
                )
            }
            Text(
                text = category.localizedName(lang),
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = category.localizedDesc(lang),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = AppStrings.bookNow(lang),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    com.example.ui.components.SpeakTextIconButton(
                        onClick = onSpeak,
                        contentDescription = if (lang == AppLang.HINDI) "सुनें" else "Speak service details",
                        testTag = "speak_category_${category.slug}",
                    )
                    Surface(
                        onClick = onSelect,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                            Text(
                                text = if (selected) "✓" else AppStrings.t(lang, "Pros", "कारीगर"),
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProviderMarketplaceCard(
    provider: ServiceProvider,
    isLocalMatch: Boolean,
    lang: AppLang,
    categories: List<ServiceCategory>,
    onCall: () -> Unit,
    onWhatsApp: () -> Unit,
    onBook: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (provider.photoUrl.startsWith("http")) {
                    AsyncImage(
                        model = provider.photoUrl,
                        contentDescription = provider.businessName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = provider.businessName.take(1).uppercase(),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = provider.businessName,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Icon(
                            Icons.Filled.Verified,
                            contentDescription = "Verified",
                            tint = BrandGreenSuccess,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Text(
                        text = "${provider.cityOrVillage}, ${provider.district} • ${provider.pincode}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Star, contentDescription = null, tint = BrandAmberWarning, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(2.dp))
                            Text(
                                text = if (provider.ratingsCount > 0) "${provider.ratingAvg} (${provider.ratingsCount})" else "New",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        if (isLocalMatch) {
                            Box(
                                modifier = Modifier
                                    .background(BrandGreenContainer, RoundedCornerShape(999.dp))
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    text = AppStrings.t(lang, "Nearby", "पास में"),
                                    color = BrandGreenSuccess,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }

            val catLabels = provider.categories.take(3).map { slug ->
                categories.firstOrNull { it.slug == slug }?.localizedName(lang) ?: slug
            }
            if (catLabels.isNotEmpty()) {
                Text(
                    text = catLabels.joinToString(" • "),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            val contactPhone = provider.phone.trim()
            val contactWhatsapp = provider.whatsapp.trim().ifBlank { contactPhone }
            if (contactPhone.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Filled.Call, contentDescription = null, tint = BrandBluePrimary, modifier = Modifier.size(15.dp))
                    Text(
                        text = contactPhone + if (contactWhatsapp.isNotBlank() && contactWhatsapp != contactPhone) " • WA: $contactWhatsapp" else "",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (contactPhone.isNotBlank()) {
                    OutlinedButton(
                        onClick = onCall,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(AppStrings.call(lang), maxLines = 1)
                    }
                }
                if (contactWhatsapp.isNotBlank()) {
                    OutlinedButton(
                        onClick = onWhatsApp,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Filled.Chat, contentDescription = null, tint = BrandGreenSuccess, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(AppStrings.whatsapp(lang), maxLines = 1)
                    }
                }
                Button(
                    onClick = onBook,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Text(AppStrings.t(lang, "Book", "बुक"), maxLines = 1)
                }
            }
        }
    }
}
