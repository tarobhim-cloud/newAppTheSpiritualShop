package com.thespiritualshop.panditji.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.thespiritualshop.panditji.data.PartnerBooking
import com.thespiritualshop.panditji.data.PartnerProfile
import com.thespiritualshop.panditji.data.PartnerVerificationStatus
import com.thespiritualshop.panditji.ui.theme.*
import com.thespiritualshop.panditji.viewmodel.PartnerUiState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun PartnerHomeScreen(
    uiState: PartnerUiState,
    onToggleLive: (Boolean) -> Unit,
    onUpdateAvailability: (from: String, to: String, city: String, state: String) -> Unit,
    onOpenBookings: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenWallet: () -> Unit,
    onConfirmQuick: (PartnerBooking) -> Unit
) {
    val profile = uiState.profile ?: return
    val isHindi = uiState.isHindi
    var showSlotDialog by remember { mutableStateOf(false) }

    val currentMonthEarnings = remember(uiState.bookings) {
        val now = Calendar.getInstance()
        val y = now.get(Calendar.YEAR)
        val m = now.get(Calendar.MONTH)
        uiState.bookings
            .filter { it.isEarningCounted }
            .filter { b ->
                val ymd = b.parsedYearMonthDay()
                ymd != null && ymd.first == y && ymd.second == m
            }
            .sumOf { it.dakshinaAmount }
    }
    val currentMonthName = remember {
        SimpleDateFormat("MMMM yyyy", Locale.ENGLISH).format(Calendar.getInstance().time)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Greeting + Go LIVE Online / Offline Hero Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (profile.isLiveOnline) PanditEmeraldSoft else MaterialTheme.colorScheme.surface
            ),
            border = BorderStroke(
                1.5.dp,
                if (profile.isLiveOnline) PanditEmerald else MaterialTheme.colorScheme.outline
            )
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (isHindi) "नमस्कार, ${profile.fullName}" else "Namaskar, ${profile.fullName}",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (profile.isLiveOnline) PanditEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                            )
                            Text(
                                text = when {
                                    profile.verificationStatus != PartnerVerificationStatus.APPROVED ->
                                        profile.verificationStatus.label(isHindi)
                                    profile.isLiveOnline ->
                                        if (isHindi) "ऑनलाइन (LIVE) • बुकिंग चालू हैं" else "ONLINE (LIVE) • Accepting Bookings"
                                    else ->
                                        if (isHindi) "ऑफलाइन • लाइव आने के लिए बटन दबाएं" else "OFFLINE • Turn ON to receive bookings"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (profile.isLiveOnline) PanditEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Switch(
                        checked = profile.isLiveOnline,
                        onCheckedChange = { onToggleLive(it) },
                        enabled = !uiState.isLoading && profile.verificationStatus == PartnerVerificationStatus.APPROVED,
                        modifier = Modifier.testTag("partner_online_offline_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = PanditPureWhite,
                            checkedTrackColor = PanditEmerald,
                            uncheckedThumbColor = PanditPureWhite,
                            uncheckedTrackColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        )
                    )
                }

                // Online / Offline pill quick toggle buttons
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { onToggleLive(true) },
                        enabled = !uiState.isLoading && profile.verificationStatus == PartnerVerificationStatus.APPROVED && !profile.isLiveOnline,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("partner_go_online_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PanditEmerald,
                            disabledContainerColor = if (profile.isLiveOnline) PanditEmerald else MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Icon(Icons.Outlined.RadioButtonChecked, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isHindi) "ऑनलाइन" else "Go Online", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { onToggleLive(false) },
                        enabled = !uiState.isLoading && profile.isLiveOnline,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("partner_go_offline_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.PauseCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isHindi) "ऑफलाइन" else "Go Offline", fontWeight = FontWeight.Bold)
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                        Icon(Icons.Outlined.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text(
                            text = "${profile.availabilityTimeFrame}\n${profile.currentLocation}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(
                        onClick = { showSlotDialog = true },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(if (isHindi) "बदलें" else "Edit")
                    }
                }
            }
        }

        // Verification banner if pending or rejected
        if (profile.verificationStatus != PartnerVerificationStatus.APPROVED) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (profile.verificationStatus == PartnerVerificationStatus.REJECTED) PanditDangerSoft else PanditGoldSoft,
                border = BorderStroke(
                    1.dp,
                    if (profile.verificationStatus == PartnerVerificationStatus.REJECTED) PanditDangerRed else PanditGoldRing
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (profile.verificationStatus == PartnerVerificationStatus.REJECTED) Icons.Outlined.ErrorOutline else Icons.Outlined.HourglassTop,
                        contentDescription = null,
                        tint = if (profile.verificationStatus == PartnerVerificationStatus.REJECTED) PanditDangerRed else PanditBurntOrangeDark
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = profile.verificationStatus.label(isHindi),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = profile.adminNotes.ifBlank {
                                if (isHindi) "एडमिन द्वारा सत्यापन होते ही आप ONLINE हो सकेंगे और नई पूजा बुकिंग स्वीकार कर पाएंगे।"
                                else "Once Admin verifies your profile, you can go ONLINE and accept live Puja bookings."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // 2x2 KPI Summary Grid
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            PartnerKpiCard(
                title = if (isHindi) "नई बुकिंग" else "Pending Alerts",
                value = uiState.pendingBookingsCount.toString(),
                subtitle = if (isHindi) "जवाब बाकी" else "Need Action",
                icon = Icons.Outlined.NotificationsActive,
                highlight = uiState.pendingBookingsCount > 0,
                modifier = Modifier.weight(1f),
                onClick = onOpenBookings
            )
            PartnerKpiCard(
                title = currentMonthName,
                value = "₹$currentMonthEarnings",
                subtitle = if (isHindi) "मासिक अर्निंग" else "Monthly Earning",
                icon = Icons.Outlined.CalendarMonth,
                highlight = false,
                modifier = Modifier.weight(1f),
                onClick = onOpenCalendar
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            PartnerKpiCard(
                title = if (isHindi) "कन्फर्म पूजा" else "Confirmed",
                value = uiState.confirmedBookingsCount.toString(),
                subtitle = if (isHindi) "आने वाली" else "Upcoming",
                icon = Icons.Outlined.EventAvailable,
                highlight = false,
                modifier = Modifier.weight(1f),
                onClick = onOpenBookings
            )
            PartnerKpiCard(
                title = if (isHindi) "कुल वॉलेट" else "Total Wallet",
                value = "₹${uiState.totalConfirmedEarnings}",
                subtitle = if (isHindi) "बैंक व UPI देखें" else "Bank & UPI",
                icon = Icons.Outlined.AccountBalanceWallet,
                highlight = false,
                modifier = Modifier.weight(1f),
                onClick = onOpenWallet
            )
        }

        // Latest Pending Puja Request quick-action card
        val pendingList = uiState.bookings.filter { it.isActionPending }
        if (pendingList.isNotEmpty()) {
            Text(
                text = if (isHindi) "तुरंत कार्रवाई आवश्यक (${pendingList.size})" else "Action Required (${pendingList.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.secondary
            )
            pendingList.take(2).forEach { booking ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = booking.pujaType,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "₹${booking.dakshinaAmount}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = PanditEmerald
                            )
                        }
                        Text(
                            text = "${booking.customerName} • ${booking.preferredDate} • ${booking.preferredTime}\n${booking.city} (${booking.samagriOption.label(isHindi)})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = { onConfirmQuick(booking) },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isHindi) "स्वीकार करें व समय बताएं" else "Agree & Set Arrival Time")
                        }
                    }
                }
            }
        } else {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.Verified, contentDescription = null, tint = PanditEmerald, modifier = Modifier.size(28.dp))
                    Column {
                        Text(
                            text = if (isHindi) "कोई नया अनुरोध पेंडिंग नहीं" else "All Caught Up!",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isHindi) "नई पूजा बुक होते ही तुरंत नोटिफिकेशन आएगा।" else "New bookings from devotees will trigger an instant alert here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Payout readiness hint
        if (!profile.hasBankDetails && !profile.hasUpiDetails) {
            Surface(
                onClick = onOpenWallet,
                shape = RoundedCornerShape(16.dp),
                color = PanditInfoBlueSoft,
                border = BorderStroke(1.dp, PanditInfoBlue.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.AccountBalance, contentDescription = null, tint = PanditInfoBlue)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isHindi) "बैंक / UPI विवरण जोड़ें" else "Add Bank & UPI Details",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = PanditInfoBlue
                        )
                        Text(
                            text = if (isHindi) "दक्षिणा पेआउट प्राप्त करने के लिए वॉलेट में बैंक और UPI नंबर डालें।" else "Add your bank account or UPI ID/Link in Wallet to receive dakshina payouts.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = PanditInfoBlue)
                }
            }
        }
    }

    if (showSlotDialog) {
        var from by remember { mutableStateOf(profile.availableFromTime) }
        var to by remember { mutableStateOf(profile.availableToTime) }
        var city by remember { mutableStateOf(profile.city) }
        var state by remember { mutableStateOf(profile.state) }
        AlertDialog(
            onDismissRequest = { showSlotDialog = false },
            title = { Text(if (isHindi) "उपलब्धता समय व शहर" else "Update Availability & Location") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = from, onValueChange = { from = it }, label = { Text("From Time") }, singleLine = true)
                    OutlinedTextField(value = to, onValueChange = { to = it }, label = { Text("To Time") }, singleLine = true)
                    OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City") }, singleLine = true)
                    OutlinedTextField(value = state, onValueChange = { state = it }, label = { Text("State") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateAvailability(from, to, city, state)
                    showSlotDialog = false
                }) {
                    Text(if (isHindi) "सेव करें" else "Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSlotDialog = false }) {
                    Text(if (isHindi) "रद्द करें" else "Cancel")
                }
            }
        )
    }
}

@Composable
private fun PartnerKpiCard(
    title: String,
    value: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    highlight: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = modifier.heightIn(min = 104.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (highlight) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.secondary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
