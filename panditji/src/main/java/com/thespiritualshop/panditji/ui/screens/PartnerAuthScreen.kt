package com.thespiritualshop.panditji.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.thespiritualshop.panditji.R
import com.thespiritualshop.panditji.data.PartnerProfile
import com.thespiritualshop.panditji.ui.theme.*

private enum class AuthMode { LOGIN, SIGNUP, REGISTER }

@Composable
fun PartnerAuthScreen(
    isLoading: Boolean,
    isHindi: Boolean,
    serverError: String?,
    statusMessage: String?,
    onToggleLanguage: () -> Unit,
    onClearError: () -> Unit,
    onSignIn: (email: String, password: String) -> Unit,
    onSignUp: (email: String, password: String, profile: PartnerProfile?) -> Unit,
    onSendResetEmail: (email: String, onSent: () -> Unit) -> Unit
) {
    var mode by remember { mutableStateOf(AuthMode.LOGIN) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }
    var showForgotDialog by remember { mutableStateOf(false) }

    val displayedError = localError ?: serverError

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                OutlinedButton(
                    onClick = onToggleLanguage,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.height(48.dp).testTag("auth_language_toggle")
                ) {
                    Icon(Icons.Outlined.Translate, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isHindi) "English" else "हिंदी")
                }
            }

            // Brand Header Card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.65f)),
                shadowElevation = 2.dp
            ) {
                Image(
                    painter = painterResource(R.drawable.img_brand_logo),
                    contentDescription = "The Spiritual Shop Pandit Ji Partner Logo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(width = 180.dp, height = 84.dp)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = if (isHindi) "पंडित जी पार्टनर ऐप" else "Pandit Ji Partner App",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.secondary,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.app_tagline),
                fontFamily = DevanagariFontFamily,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(18.dp))

            // 3 Mode Switcher Pills: Login | Sign Up | New Registration
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(14.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(
                    AuthMode.LOGIN to (if (isHindi) "लॉगिन" else "Login"),
                    AuthMode.SIGNUP to (if (isHindi) "साइन अप" else "Sign Up"),
                    AuthMode.REGISTER to (if (isHindi) "नया रजिस्ट्रेशन" else "Register")
                ).forEach { (tabMode, label) ->
                    val selected = mode == tabMode
                    Surface(
                        onClick = {
                            mode = tabMode
                            localError = null
                            onClearError()
                        },
                        shape = RoundedCornerShape(11.dp),
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("auth_tab_${tabMode.name.lowercase()}")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                maxLines = 2
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            if (statusMessage != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = PanditEmeraldSoft,
                    border = BorderStroke(1.dp, PanditEmerald.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                ) {
                    Text(
                        text = statusMessage,
                        color = PanditInkDark,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (displayedError != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = PanditDangerSoft,
                    border = BorderStroke(1.dp, PanditDangerRed.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                ) {
                    Text(
                        text = displayedError,
                        color = PanditDangerRed,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // Account Email + Password Card (for all 3 tabs)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = when (mode) {
                            AuthMode.LOGIN -> if (isHindi) "पंडित जी लॉगिन" else "Pandit Ji Login"
                            AuthMode.SIGNUP -> if (isHindi) "नया अकाउंट साइन अप" else "Create Partner Account"
                            AuthMode.REGISTER -> if (isHindi) "स्टेप 1: लॉगिन ईमेल व पासवर्ड" else "Step 1: Login Email & Password"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.Bold
                    )

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it; localError = null; onClearError() },
                        label = { Text(if (isHindi) "ईमेल पता" else "Email Address") },
                        leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        enabled = !isLoading,
                        modifier = Modifier.fillMaxWidth().testTag("partner_auth_email")
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it; localError = null; onClearError() },
                        label = { Text(if (isHindi) "पासवर्ड (कम से कम 6 अक्षर)" else "Password (min 6 chars)") },
                        leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = "Toggle Password Visibility"
                                )
                            }
                        },
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        enabled = !isLoading,
                        modifier = Modifier.fillMaxWidth().testTag("partner_auth_password")
                    )

                    if (mode != AuthMode.LOGIN) {
                        OutlinedTextField(
                            value = confirmPassword,
                            onValueChange = { confirmPassword = it; localError = null },
                            label = { Text(if (isHindi) "पासवर्ड दोबारा लिखें" else "Confirm Password") },
                            leadingIcon = { Icon(Icons.Outlined.LockOpen, contentDescription = null) },
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            enabled = !isLoading,
                            modifier = Modifier.fillMaxWidth().testTag("partner_auth_confirm_password")
                        )
                    }

                    if (mode == AuthMode.LOGIN) {
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                            TextButton(
                                onClick = { showForgotDialog = true },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(if (isHindi) "पासवर्ड भूल गए?" else "Forgot Password?")
                            }
                        }

                        Button(
                            onClick = {
                                val cleanEmail = email.trim()
                                when {
                                    cleanEmail.isBlank() || !cleanEmail.contains("@") ->
                                        localError = if (isHindi) "कृपया सही ईमेल डालें।" else "Please enter a valid email address."
                                    password.length < 6 ->
                                        localError = if (isHindi) "पासवर्ड कम से कम 6 अक्षरों का होना चाहिए।" else "Password must be at least 6 characters."
                                    else -> onSignIn(cleanEmail, password)
                                }
                            },
                            enabled = !isLoading,
                            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("partner_login_submit"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                            } else {
                                Text(if (isHindi) "लॉगिन करें" else "Login to Partner App", fontWeight = FontWeight.Bold)
                            }
                        }
                    } else if (mode == AuthMode.SIGNUP) {
                        Button(
                            onClick = {
                                val cleanEmail = email.trim()
                                when {
                                    cleanEmail.isBlank() || !cleanEmail.contains("@") ->
                                        localError = if (isHindi) "कृपया सही ईमेल डालें।" else "Please enter a valid email address."
                                    password.length < 6 ->
                                        localError = if (isHindi) "पासवर्ड कम से कम 6 अक्षरों का होना चाहिए।" else "Password must be at least 6 characters."
                                    password != confirmPassword ->
                                        localError = if (isHindi) "दोनों पासवर्ड एक जैसे होने चाहिए।" else "Passwords do not match."
                                    else -> onSignUp(cleanEmail, password, null)
                                }
                            },
                            enabled = !isLoading,
                            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("partner_signup_submit"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                            } else {
                                Text(if (isHindi) "साइन अप करें" else "Create Account (Sign Up)", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            if (mode == AuthMode.REGISTER) {
                Spacer(Modifier.height(14.dp))
                Text(
                    text = if (isHindi) "स्टेप 2: पंडित जी प्रोफ़ाइल, बैंक व UPI विवरण" else "Step 2: Pandit Ji Profile, Bank & UPI Details",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                PartnerRegistrationFormCard(
                    initialProfile = PartnerProfile(email = email.trim()),
                    isHindi = isHindi,
                    isLoading = isLoading,
                    includeAccountEmailField = false,
                    submitLabel = if (isHindi) "रजिस्ट्रेशन सबमिट करें" else "Submit New Registration",
                    onSubmit = { regProfile ->
                        val cleanEmail = email.trim()
                        when {
                            cleanEmail.isBlank() || !cleanEmail.contains("@") ->
                                localError = if (isHindi) "कृपया ऊपर सही ईमेल पता भरें।" else "Please enter a valid email address in Step 1 above."
                            password.length < 6 ->
                                localError = if (isHindi) "कृपया ऊपर कम से कम 6 अक्षरों का पासवर्ड भरें।" else "Please enter a password (min 6 characters) in Step 1 above."
                            password != confirmPassword ->
                                localError = if (isHindi) "स्टेप 1 में दोनों पासवर्ड समान नहीं हैं।" else "Passwords in Step 1 do not match."
                            else -> onSignUp(cleanEmail, password, regProfile.copy(email = cleanEmail))
                        }
                    }
                )
            }

            Spacer(Modifier.height(20.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, PanditWalletBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text = if (isHindi) {
                            "द स्पिरिचुअल शॉप कस्टमर ऐप से जुड़ी कोई भी नई पूजा बुकिंग सीधे इस ऐप में नोटिफिकेशन के साथ मिलेगी।"
                        } else {
                            "Connected live to The Spiritual Shop Customer App — every new Puja booking sends an instant notification here."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }

    if (showForgotDialog) {
        var resetEmail by remember { mutableStateOf(email.trim()) }
        AlertDialog(
            onDismissRequest = { showForgotDialog = false },
            title = { Text(if (isHindi) "पासवर्ड रीसेट करें" else "Reset Password") },
            text = {
                OutlinedTextField(
                    value = resetEmail,
                    onValueChange = { resetEmail = it },
                    label = { Text(if (isHindi) "रजिस्टर्ड ईमेल" else "Registered Email") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (resetEmail.contains("@")) {
                        onSendResetEmail(resetEmail.trim()) { showForgotDialog = false }
                    }
                }) {
                    Text(if (isHindi) "लिंक भेजें" else "Send Link")
                }
            },
            dismissButton = {
                TextButton(onClick = { showForgotDialog = false }) {
                    Text(if (isHindi) "रद्द करें" else "Cancel")
                }
            }
        )
    }
}
