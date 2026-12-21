package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.AppLang
import com.example.domain.model.UserRole
import com.example.ui.components.LanguageToggleChip
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.BrandBluePrimary
import com.example.ui.theme.BrandBlueVibrant
import com.example.ui.viewmodel.AuthMode

@Composable
fun AuthScreen(
    lang: AppLang,
    mode: AuthMode,
    isBusy: Boolean,
    errorMessage: String?,
    onToggleLang: () -> Unit,
    onToggleMode: () -> Unit,
    onLogin: (mobile: String, password: String) -> Unit,
    onSignUp: (mobile: String, password: String, fullName: String, role: UserRole) -> Unit,
    onBack: () -> Unit,
) {
    var mobile by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var role by remember { mutableStateOf(UserRole.CUSTOMER) }
    var showPassword by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .background(Brush.verticalGradient(listOf(BrandBluePrimary, BrandBlueVibrant))),
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_gharseva_hero_1797845669794),
                contentDescription = "GharSeva India technician",
                contentScale = ContentScale.Crop,
                alpha = 0.25f,
                modifier = Modifier.fillMaxSize(),
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("auth_back_button")) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White,
                        )
                    }
                    LanguageToggleChip(lang = lang, onToggle = onToggleLang)
                }
                Spacer(Modifier.weight(1f))
                Text(
                    text = "GharSeva India",
                    style = MaterialTheme.typography.displaySmall,
                    color = Color.White,
                )
                Text(
                    text = AppStrings.brandTagline(lang),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.92f),
                )
                Spacer(Modifier.height(14.dp))
            }
        }

        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = if (mode == AuthMode.LOGIN) {
                        AppStrings.t(lang, "Mobile Login", "मोबाइल नंबर से लॉग इन")
                    } else {
                        AppStrings.t(lang, "Free Account Registration", "मुफ़्त नया खाता बनाएं")
                    },
                    style = MaterialTheme.typography.headlineSmall,
                )

                if (mode == AuthMode.SIGNUP) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilterChip(
                            selected = role == UserRole.CUSTOMER,
                            onClick = { role = UserRole.CUSTOMER },
                            leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            label = { Text(AppStrings.t(lang, "Customer", "ग्राहक")) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("role_customer_chip"),
                        )
                        FilterChip(
                            selected = role == UserRole.PROVIDER,
                            onClick = { role = UserRole.PROVIDER },
                            leadingIcon = { Icon(Icons.Filled.Build, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            label = { Text(AppStrings.t(lang, "Provider", "कारीगर")) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("role_provider_chip"),
                        )
                    }

                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text(AppStrings.t(lang, "Full Name *", "पूरा नाम *")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("auth_name_input"),
                    )
                }

                OutlinedTextField(
                    value = mobile,
                    onValueChange = { mobile = it.filter { ch -> ch.isDigit() }.take(10) },
                    label = { Text(AppStrings.t(lang, "10-Digit Mobile Number *", "10 अंकों का मोबाइल नंबर *")) },
                    leadingIcon = { Icon(Icons.Filled.PhoneAndroid, contentDescription = null) },
                    prefix = { Text("+91 ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("auth_mobile_input"),
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(AppStrings.t(lang, "Password (min 6 chars) *", "पासवर्ड (कम से कम 6 अक्षर) *")) },
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = "Toggle password",
                            )
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("auth_password_input"),
                )

                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }

                Button(
                    onClick = {
                        if (mode == AuthMode.LOGIN) onLogin(mobile, password)
                        else onSignUp(mobile, password, fullName, role)
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("auth_submit_button"),
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        text = if (mode == AuthMode.LOGIN) {
                            AppStrings.t(lang, "Log In Securely", "सुरक्षित लॉग इन करें")
                        } else {
                            AppStrings.t(lang, "Register Free", "मुफ़्त रजिस्टर करें")
                        },
                        fontWeight = FontWeight.Bold,
                    )
                }

                TextButton(
                    onClick = onToggleMode,
                    modifier = Modifier.align(Alignment.CenterHorizontally).heightIn(min = 48.dp).testTag("auth_switch_mode"),
                ) {
                    Text(
                        text = if (mode == AuthMode.LOGIN) {
                            AppStrings.t(lang, "New here? Create Free Account", "नए हैं? मुफ़्त खाता बनाएं")
                        } else {
                            AppStrings.t(lang, "Already registered? Log In", "पहले से खाता है? लॉग इन करें")
                        },
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                Text(
                    text = AppStrings.t(
                        lang,
                        "100% Free registration for customers & service providers. Zero SMS OTP delay.",
                        "ग्राहक व कारीगर दोनों के लिए 100% मुफ़्त रजिस्ट्रेशन।",
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
