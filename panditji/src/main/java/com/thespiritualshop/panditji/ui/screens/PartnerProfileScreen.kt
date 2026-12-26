package com.thespiritualshop.panditji.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.thespiritualshop.panditji.data.PartnerProfile
import com.thespiritualshop.panditji.data.PartnerVerificationStatus
import com.thespiritualshop.panditji.ui.theme.*
import com.thespiritualshop.panditji.viewmodel.PartnerUiState

@Composable
fun PartnerProfileScreen(
    uiState: PartnerUiState,
    notificationsGranted: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onSendTestNotification: () -> Unit,
    onToggleLanguage: () -> Unit,
    onUpdateApplication: (PartnerProfile) -> Unit,
    onLogout: () -> Unit
) {
    val profile = uiState.profile ?: return
    val isHindi = uiState.isHindi
    var showEditForm by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (showEditForm) {
            PartnerRegistrationFormCard(
                initialProfile = profile,
                isHindi = isHindi,
                isLoading = uiState.isLoading,
                includeAccountEmailField = false,
                submitLabel = if (isHindi) "अपडेट सबमिट करें" else "Resubmit Application",
                onSubmit = { updated ->
                    onUpdateApplication(updated)
                    showEditForm = false
                },
                onCancel = { showEditForm = false }
            )
            return@Column
        }

        // Profile Summary Header
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    if (profile.profileImageUrl.isNotBlank()) {
                        AsyncImage(
                            model = profile.profileImageUrl,
                            contentDescription = profile.fullName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            Icons.Outlined.SelfImprovement,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = profile.fullName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = profile.email.ifBlank { uiState.userEmail },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = when (profile.verificationStatus) {
                            PartnerVerificationStatus.APPROVED -> PanditEmeraldSoft
                            PartnerVerificationStatus.REJECTED -> PanditDangerSoft
                            PartnerVerificationStatus.PENDING -> PanditGoldSoft
                        }
                    ) {
                        Text(
                            text = profile.verificationStatus.label(isHindi),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = when (profile.verificationStatus) {
                                PartnerVerificationStatus.APPROVED -> PanditEmerald
                                PartnerVerificationStatus.REJECTED -> PanditDangerRed
                                PartnerVerificationStatus.PENDING -> PanditBurntOrangeDark
                            },
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // Info Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ProfileRow(if (isHindi) "मोबाइल" else "Mobile", profile.mobile)
                ProfileRow(if (isHindi) "योग्यता" else "Qualification", profile.qualification.ifBlank { "—" })
                ProfileRow(if (isHindi) "अनुभव" else "Experience", "${profile.experienceYears} years")
                ProfileRow(if (isHindi) "शहर / राज्य" else "Location", profile.currentLocation.ifBlank { "—" })
                ProfileRow(if (isHindi) "उपलब्ध समय" else "Hours", profile.availabilityTimeFrame)
                ProfileRow(if (isHindi) "शुरुआती दक्षिणा" else "Base Dakshina", "₹${profile.startingPrice}")
                ProfileRow(if (isHindi) "पूजा कौशल" else "Skills", profile.skills.joinToString(", ").ifBlank { "—" })
                ProfileRow(if (isHindi) "भाषाएँ" else "Languages", profile.languages.joinToString(", ").ifBlank { "—" })
            }
        }

        if (profile.verificationStatus != PartnerVerificationStatus.APPROVED) {
            OutlinedButton(
                onClick = { showEditForm = true },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (isHindi) "रजिस्ट्रेशन विवरण सुधारें" else "Edit & Resubmit Registration")
            }
        }

        // Notification Settings & Test
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isHindi) "पूजा बुकिंग नोटिफिकेशन" else "Puja Booking Notifications",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (notificationsGranted) (if (isHindi) "चालू" else "ON") else (if (isHindi) "बंद" else "OFF"),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (notificationsGranted) PanditEmerald else PanditDangerRed,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (!notificationsGranted) {
                    Button(
                        onClick = onRequestNotificationPermission,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (isHindi) "नोटिफिकेशन अनुमति चालू करें" else "Enable Notification Alerts")
                    }
                }
                OutlinedButton(
                    onClick = onSendTestNotification,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("partner_test_notification_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Outlined.Notifications, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (isHindi) "टेस्ट नोटिफिकेशन भेजें" else "Send Test Notification Alert")
                }
            }
        }

        // Language toggle
        OutlinedButton(
            onClick = onToggleLanguage,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Outlined.Translate, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(if (isHindi) "Switch to English" else "भाषा बदलें: हिंदी")
        }

        // Logout Button
        Button(
            onClick = onLogout,
            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("partner_logout_button"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PanditDangerRed)
        ) {
            Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(if (isHindi) "लॉगआउट करें" else "Logout", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ProfileRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(0.38f))
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, modifier = Modifier.weight(0.62f))
    }
}
