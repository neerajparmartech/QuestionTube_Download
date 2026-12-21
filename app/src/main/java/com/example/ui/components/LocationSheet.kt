package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.domain.data.IndiaLocations
import com.example.domain.model.AppLang
import com.example.domain.model.LocationDirectoryItem
import com.example.domain.model.UserLocation
import com.example.ui.i18n.AppStrings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocationSelectorSheet(
    lang: AppLang,
    initialLocation: UserLocation,
    directoryLocations: List<LocationDirectoryItem>,
    onDetectGps: ((UserLocation?) -> Unit) -> Unit,
    onSave: (UserLocation) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var state by remember { mutableStateOf(initialLocation.state) }
    var district by remember { mutableStateOf(initialLocation.district) }
    var tehsil by remember { mutableStateOf(initialLocation.tehsil) }
    var cityOrVillage by remember { mutableStateOf(initialLocation.cityOrVillage) }
    var locality by remember { mutableStateOf(initialLocation.locality) }
    var pincode by remember { mutableStateOf(initialLocation.pincode) }
    var addressLine by remember { mutableStateOf(initialLocation.addressLine) }
    var lat by remember { mutableStateOf(initialLocation.latitude) }
    var lng by remember { mutableStateOf(initialLocation.longitude) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var stateExpanded by remember { mutableStateOf(false) }
    var districtExpanded by remember { mutableStateOf(false) }

    val districtsForState = remember(state) { IndiaLocations.districtsFor(state) }

    val applyDetected: (UserLocation?) -> Unit = { detected ->
        if (detected != null) {
            if (detected.state.isNotBlank()) state = detected.state
            if (detected.district.isNotBlank()) district = detected.district
            if (detected.cityOrVillage.isNotBlank()) cityOrVillage = detected.cityOrVillage
            if (detected.locality.isNotBlank()) locality = detected.locality
            if (detected.pincode.length == 6) pincode = detected.pincode
            if (detected.addressLine.isNotBlank()) addressLine = detected.addressLine
            lat = detected.latitude
            lng = detected.longitude
            errorMsg = null
        }
    }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            onDetectGps(applyDetected)
        } else {
            errorMsg = AppStrings.t(
                lang,
                "Location permission denied. Enter manually below.",
                "लोकेशन अनुमति नहीं मिली। कृपया नीचे अपना पता लिखें।",
            )
        }
    }

    val quickSuggestions = remember(pincode, directoryLocations) {
        if (pincode.length >= 3) {
            directoryLocations.filter { it.pincode.startsWith(pincode) }.take(4)
        } else {
            emptyList()
        }
    }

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
                Icon(
                    Icons.Filled.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(26.dp),
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = AppStrings.selectLocation(lang),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = AppStrings.t(
                            lang,
                            "Villages, kasbas, towns, cities & all 36 States/UTs",
                            "गाँव, कस्बा, शहर व सभी 36 राज्य/केंद्र शासित प्रदेश",
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            OutlinedButton(
                onClick = {
                    val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                    val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                    if (hasFine || hasCoarse) {
                        onDetectGps(applyDetected)
                    } else {
                        permLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION,
                            ),
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("detect_gps_button"),
            ) {
                Icon(Icons.Filled.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(AppStrings.detectGps(lang))
            }

            // State dropdown
            ExposedDropdownMenuBox(
                expanded = stateExpanded,
                onExpandedChange = { stateExpanded = !stateExpanded },
            ) {
                OutlinedTextField(
                    value = state,
                    onValueChange = { state = it },
                    readOnly = true,
                    label = { Text(AppStrings.t(lang, "State / UT *", "राज्य / केंद्र शासित प्रदेश *")) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = stateExpanded) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor()
                        .testTag("location_state_field"),
                )
                ExposedDropdownMenu(
                    expanded = stateExpanded,
                    onDismissRequest = { stateExpanded = false },
                ) {
                    IndiaLocations.allStates.forEach { st ->
                        DropdownMenuItem(
                            text = { Text(st) },
                            onClick = {
                                state = st
                                district = ""
                                stateExpanded = false
                            },
                        )
                    }
                }
            }

            // District (dropdown + manual typing allowed!)
            ExposedDropdownMenuBox(
                expanded = districtExpanded && districtsForState.isNotEmpty(),
                onExpandedChange = { districtExpanded = !districtExpanded },
            ) {
                OutlinedTextField(
                    value = district,
                    onValueChange = { district = it },
                    label = { Text(AppStrings.t(lang, "District *", "ज़िला *")) },
                    trailingIcon = {
                        if (districtsForState.isNotEmpty()) {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = districtExpanded)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor()
                        .testTag("location_district_field"),
                )
                if (districtsForState.isNotEmpty()) {
                    ExposedDropdownMenu(
                        expanded = districtExpanded,
                        onDismissRequest = { districtExpanded = false },
                    ) {
                        districtsForState.forEach { d ->
                            DropdownMenuItem(
                                text = { Text(d) },
                                onClick = {
                                    district = d
                                    districtExpanded = false
                                },
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = tehsil,
                onValueChange = { tehsil = it },
                label = { Text(AppStrings.t(lang, "Tehsil / Block", "तहसील / ब्लॉक")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = cityOrVillage,
                onValueChange = { cityOrVillage = it },
                label = { Text(AppStrings.t(lang, "Village / Kasba / Town / City *", "गाँव / कस्बा / शहर *")) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("location_city_field"),
            )

            OutlinedTextField(
                value = locality,
                onValueChange = { locality = it },
                label = { Text(AppStrings.t(lang, "Locality / Ward / Mohalla", "मोहल्ला / वार्ड / कॉलोनी")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = pincode,
                onValueChange = { pincode = it.filter { ch -> ch.isDigit() }.take(6) },
                label = { Text(AppStrings.t(lang, "6-Digit PIN Code *", "6 अंकों का पिन कोड *")) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("location_pin_field"),
            )

            if (quickSuggestions.isNotEmpty()) {
                Text(
                    text = AppStrings.t(lang, "Quick match from directory:", "डायरेक्टरी से मिले स्थान:"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                quickSuggestions.forEach { loc ->
                    Surface(
                        onClick = {
                            state = loc.state
                            district = loc.district
                            tehsil = loc.tehsil
                            cityOrVillage = loc.placeName
                            pincode = loc.pincode
                        },
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "${loc.placeName} (${loc.placeType}), ${loc.district}, ${loc.state} - ${loc.pincode}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = addressLine,
                onValueChange = { addressLine = it },
                label = { Text(AppStrings.t(lang, "House No. / Landmark", "मकान नंबर / नज़दीकी पहचान")) },
                modifier = Modifier.fillMaxWidth(),
            )

            if (errorMsg != null) {
                Text(
                    text = errorMsg!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

            Button(
                onClick = {
                    val result = UserLocation(
                        state = state.trim(),
                        district = district.trim(),
                        tehsil = tehsil.trim(),
                        cityOrVillage = cityOrVillage.trim(),
                        locality = locality.trim(),
                        pincode = pincode.trim(),
                        addressLine = addressLine.trim(),
                        latitude = lat,
                        longitude = lng,
                    )
                    if (!result.isComplete) {
                        errorMsg = AppStrings.t(
                            lang,
                            "Please fill State, District, Village/City, and 6-digit PIN code.",
                            "कृपया राज्य, ज़िला, गाँव/शहर और 6 अंकों का पिन कोड भरें।",
                        )
                    } else {
                        onSave(result)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("save_location_button"),
            ) {
                Text(AppStrings.saveLocation(lang), fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}
