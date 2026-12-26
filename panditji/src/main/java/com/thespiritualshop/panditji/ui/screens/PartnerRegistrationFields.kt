package com.thespiritualshop.panditji.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.thespiritualshop.panditji.data.PartnerCatalogDefaults
import com.thespiritualshop.panditji.data.PartnerProfile
import com.thespiritualshop.panditji.ui.theme.*
import java.io.ByteArrayOutputStream

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PartnerRegistrationFormCard(
    initialProfile: PartnerProfile,
    isHindi: Boolean,
    isLoading: Boolean,
    includeAccountEmailField: Boolean,
    submitLabel: String,
    onSubmit: (PartnerProfile) -> Unit,
    onCancel: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var firstName by remember(initialProfile) { mutableStateOf(initialProfile.firstName) }
    var lastName by remember(initialProfile) { mutableStateOf(initialProfile.lastName) }
    var dob by remember(initialProfile) { mutableStateOf(initialProfile.dateOfBirth.ifBlank { "01/01/1990" }) }
    var gender by remember(initialProfile) { mutableStateOf(initialProfile.gender.ifBlank { "Male" }) }
    var mobile by remember(initialProfile) { mutableStateOf(initialProfile.mobile) }
    var whatsapp by remember(initialProfile) { mutableStateOf(initialProfile.whatsappNumber) }
    var email by remember(initialProfile) { mutableStateOf(initialProfile.email) }
    var qualification by remember(initialProfile) { mutableStateOf(initialProfile.qualification) }
    var experience by remember(initialProfile) { mutableStateOf(initialProfile.experienceYears.toString()) }
    var startingPrice by remember(initialProfile) { mutableStateOf(initialProfile.startingPrice.toString()) }
    var city by remember(initialProfile) { mutableStateOf(initialProfile.city) }
    var state by remember(initialProfile) { mutableStateOf(initialProfile.state) }
    var address by remember(initialProfile) { mutableStateOf(initialProfile.address) }
    var fromTime by remember(initialProfile) { mutableStateOf(initialProfile.availableFromTime.ifBlank { "06:00 AM" }) }
    var toTime by remember(initialProfile) { mutableStateOf(initialProfile.availableToTime.ifBlank { "09:00 PM" }) }
    var bio by remember(initialProfile) { mutableStateOf(initialProfile.bio) }
    var profileImageUrl by remember(initialProfile) { mutableStateOf(initialProfile.profileImageUrl) }
    val selectedSkills = remember(initialProfile) {
        mutableStateListOf<String>().apply {
            if (initialProfile.skills.isNotEmpty()) addAll(initialProfile.skills)
            else addAll(listOf("Griha Pravesh", "Satyanarayan Katha"))
        }
    }
    val selectedLanguages = remember(initialProfile) {
        mutableStateListOf<String>().apply {
            if (initialProfile.languages.isNotEmpty()) addAll(initialProfile.languages)
            else addAll(listOf("Hindi", "Sanskrit"))
        }
    }
    var holderName by remember(initialProfile) { mutableStateOf(initialProfile.bankAccountHolderName) }
    var bankName by remember(initialProfile) { mutableStateOf(initialProfile.bankName) }
    var accountNumber by remember(initialProfile) { mutableStateOf(initialProfile.bankAccountNumber) }
    var ifscCode by remember(initialProfile) { mutableStateOf(initialProfile.bankIfscCode) }
    var upiId by remember(initialProfile) { mutableStateOf(initialProfile.upiId) }
    var upiLink by remember(initialProfile) { mutableStateOf(initialProfile.upiLink) }
    var localError by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            encodeCompressedImage(context, uri)?.let { encoded ->
                profileImageUrl = encoded
            }
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Photo Picker Section (Zero storage permission)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    if (profileImageUrl.isNotBlank()) {
                        AsyncImage(
                            model = profileImageUrl,
                            contentDescription = "Pandit Ji Profile Photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.SelfImprovement,
                            contentDescription = "Default Profile Avatar",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (isHindi) "प्रोफ़ाइल फ़ोटो" else "Profile Photo",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !isLoading,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("partner_pick_photo_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isHindi) "फ़ोटो चुनें" else "Choose Photo")
                    }
                }
            }

            SectionHeader(if (isHindi) "व्यक्तिगत जानकारी" else "Personal Details")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = firstName,
                    onValueChange = { firstName = it; localError = null },
                    label = { Text(if (isHindi) "पहला नाम *" else "First Name *") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("reg_first_name")
                )
                OutlinedTextField(
                    value = lastName,
                    onValueChange = { lastName = it; localError = null },
                    label = { Text(if (isHindi) "उपनाम *" else "Last Name *") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("reg_last_name")
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = dob,
                    onValueChange = { dob = it; localError = null },
                    label = { Text(if (isHindi) "जन्म तिथि" else "DOB (DD/MM/YYYY)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = gender,
                    onValueChange = { gender = it },
                    label = { Text(if (isHindi) "लिंग" else "Gender") },
                    singleLine = true,
                    modifier = Modifier.weight(0.8f)
                )
            }
            OutlinedTextField(
                value = mobile,
                onValueChange = { mobile = it.filter(Char::isDigit).take(10); localError = null },
                label = { Text(if (isHindi) "मोबाइल नंबर *" else "Mobile Number *") },
                leadingIcon = { Icon(Icons.Outlined.Phone, contentDescription = null) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("reg_mobile")
            )
            OutlinedTextField(
                value = whatsapp,
                onValueChange = { whatsapp = it.filter(Char::isDigit).take(10) },
                label = { Text(if (isHindi) "व्हाट्सएप नंबर" else "WhatsApp Number (Optional)") },
                leadingIcon = { Icon(Icons.Outlined.Chat, contentDescription = null) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            if (includeAccountEmailField) {
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it; localError = null },
                    label = { Text(if (isHindi) "ईमेल *" else "Email *") },
                    leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            SectionHeader(if (isHindi) "योग्यता व पूजा कौशल" else "Qualification & Puja Skills")
            OutlinedTextField(
                value = qualification,
                onValueChange = { qualification = it },
                label = { Text(if (isHindi) "योग्यता (उदा. शास्त्री, आचार्य)" else "Qualification (e.g. Shastri, Acharya)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = experience,
                    onValueChange = { experience = it.filter(Char::isDigit).take(2) },
                    label = { Text(if (isHindi) "अनुभव (वर्ष)" else "Experience (Yrs)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = startingPrice,
                    onValueChange = { startingPrice = it.filter(Char::isDigit).take(6) },
                    label = { Text(if (isHindi) "शुरुआती दक्षिणा ₹" else "Base Dakshina ₹") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Text(
                text = if (isHindi) "पूजा विशेषज्ञता चुनें *" else "Select Puja Specializations *",
                style = MaterialTheme.typography.labelLarge
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PartnerCatalogDefaults.pujaSkills.forEach { skill ->
                    val active = skill in selectedSkills
                    FilterChip(
                        selected = active,
                        onClick = {
                            if (active) selectedSkills.remove(skill) else selectedSkills.add(skill)
                        },
                        label = { Text(skill, style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
            Text(
                text = if (isHindi) "भाषाएँ चुनें *" else "Select Languages *",
                style = MaterialTheme.typography.labelLarge
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PartnerCatalogDefaults.languages.forEach { lang ->
                    val active = lang in selectedLanguages
                    FilterChip(
                        selected = active,
                        onClick = {
                            if (active) selectedLanguages.remove(lang) else selectedLanguages.add(lang)
                        },
                        label = { Text(lang, style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            SectionHeader(if (isHindi) "पता व उपलब्धता समय" else "Location & Availability Hours")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it; localError = null },
                    label = { Text(if (isHindi) "शहर *" else "City *") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("reg_city")
                )
                OutlinedTextField(
                    value = state,
                    onValueChange = { state = it; localError = null },
                    label = { Text(if (isHindi) "राज्य *" else "State *") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("reg_state")
                )
            }
            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                label = { Text(if (isHindi) "पूरा पता" else "Full Address") },
                singleLine = false,
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = fromTime,
                    onValueChange = { fromTime = it },
                    label = { Text(if (isHindi) "समय से" else "Available From") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = toTime,
                    onValueChange = { toTime = it },
                    label = { Text(if (isHindi) "समय तक" else "Available To") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            OutlinedTextField(
                value = bio,
                onValueChange = { bio = it },
                label = { Text(if (isHindi) "संक्षिप्त परिचय (बायो)" else "Short Bio / Experience Summary") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )

            SectionHeader(if (isHindi) "बैंक व UPI भुगतान विवरण (निजी)" else "Private Bank & UPI Payout Details")
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = PanditEmeraldSoft,
                border = BorderStroke(1.dp, PanditEmerald.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.Lock, contentDescription = null, tint = PanditEmerald, modifier = Modifier.size(18.dp))
                    Text(
                        text = if (isHindi) {
                            "आपकी बैंक व UPI जानकारी पूरी तरह निजी है और ग्राहकों को कभी नहीं दिखती।"
                        } else {
                            "Your bank & UPI details stay strictly private and are never shown to customers."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = PanditInkDark
                    )
                }
            }
            OutlinedTextField(
                value = holderName,
                onValueChange = { holderName = it },
                label = { Text(if (isHindi) "खाताधारक का नाम" else "Account Holder Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = bankName,
                onValueChange = { bankName = it },
                label = { Text(if (isHindi) "बैंक का नाम" else "Bank Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = accountNumber,
                onValueChange = { accountNumber = it.filter(Char::isDigit).take(24) },
                label = { Text(if (isHindi) "बैंक खाता संख्या" else "Bank Account Number") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = ifscCode,
                onValueChange = { ifscCode = it.uppercase().take(11) },
                label = { Text(if (isHindi) "IFSC कोड" else "IFSC Code") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = upiId,
                onValueChange = { upiId = it.trim() },
                label = { Text(if (isHindi) "UPI ID / UPI नंबर" else "UPI ID / UPI Number") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = upiLink,
                onValueChange = { upiLink = it.trim() },
                label = { Text(if (isHindi) "UPI भुगतान लिंक (वैकल्पिक)" else "UPI Payment Link (Optional)") },
                placeholder = { Text("upi://pay?pa=name@upi&pn=PanditJi") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (localError != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = PanditDangerSoft,
                    border = BorderStroke(1.dp, PanditDangerRed.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = localError.orEmpty(),
                        color = PanditDangerRed,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                if (onCancel != null) {
                    OutlinedButton(
                        onClick = onCancel,
                        enabled = !isLoading,
                        modifier = Modifier.weight(1f).height(50.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(if (isHindi) "रद्द करें" else "Cancel")
                    }
                }
                Button(
                    onClick = {
                        when {
                            firstName.isBlank() || lastName.isBlank() ->
                                localError = if (isHindi) "कृपया पहला नाम और उपनाम भरें।" else "Please enter your first and last name."
                            mobile.length < 10 ->
                                localError = if (isHindi) "कृपया सही 10 अंकों का मोबाइल नंबर डालें।" else "Please enter a valid 10-digit mobile number."
                            city.isBlank() || state.isBlank() ->
                                localError = if (isHindi) "कृपया शहर और राज्य का नाम भरें।" else "Please enter your city and state."
                            selectedSkills.isEmpty() ->
                                localError = if (isHindi) "कृपया कम से कम 1 पूजा कौशल चुनें।" else "Please select at least 1 Puja specialization."
                            selectedLanguages.isEmpty() ->
                                localError = if (isHindi) "कृपया कम से कम 1 भाषा चुनें।" else "Please select at least 1 language."
                            else -> onSubmit(
                                initialProfile.copy(
                                    firstName = firstName.trim(),
                                    lastName = lastName.trim(),
                                    dateOfBirth = dob.trim(),
                                    gender = gender.trim().ifBlank { "Male" },
                                    mobile = mobile.trim(),
                                    whatsappNumber = whatsapp.trim().ifBlank { mobile.trim() },
                                    email = email.trim(),
                                    qualification = qualification.trim(),
                                    experienceYears = experience.toIntOrNull() ?: 5,
                                    startingPrice = startingPrice.toIntOrNull()?.coerceAtLeast(100) ?: 2100,
                                    skills = selectedSkills.toList(),
                                    languages = selectedLanguages.toList(),
                                    city = city.trim(),
                                    state = state.trim(),
                                    currentLocation = "${city.trim()}, ${state.trim()}",
                                    address = address.trim(),
                                    availableFromTime = fromTime.trim().ifBlank { "06:00 AM" },
                                    availableToTime = toTime.trim().ifBlank { "09:00 PM" },
                                    availabilityTimeFrame = "${fromTime.trim().ifBlank { "06:00 AM" }} to ${toTime.trim().ifBlank { "09:00 PM" }} • All Days",
                                    bio = bio.trim(),
                                    profileImageUrl = profileImageUrl,
                                    bankAccountHolderName = holderName.trim(),
                                    bankName = bankName.trim(),
                                    bankAccountNumber = accountNumber.trim(),
                                    bankIfscCode = ifscCode.trim().uppercase(),
                                    upiId = upiId.trim(),
                                    upiLink = upiLink.trim()
                                )
                            )
                        }
                    },
                    enabled = !isLoading,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("partner_registration_submit_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Text(submitLabel, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Column(modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(Modifier.height(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.secondary,
            fontWeight = FontWeight.Bold
        )
    }
}

private fun encodeCompressedImage(context: Context, uri: Uri): String? {
    return try {
        val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
        val original = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size) ?: return null
        val maxSide = 480
        val scale = minOf(1f, maxSide.toFloat() / maxOf(original.width, original.height).toFloat())
        val targetW = (original.width * scale).toInt().coerceAtLeast(1)
        val targetH = (original.height * scale).toInt().coerceAtLeast(1)
        val resized = Bitmap.createScaledBitmap(original, targetW, targetH, true)
        val out = ByteArrayOutputStream()
        resized.compress(Bitmap.CompressFormat.JPEG, 76, out)
        val base64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        "data:image/jpeg;base64,$base64"
    } catch (_: Exception) {
        null
    }
}
