package com.thespiritualshop.panditji.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.thespiritualshop.panditji.data.BookingStatus
import com.thespiritualshop.panditji.data.PartnerBooking
import com.thespiritualshop.panditji.data.PartnerCatalogDefaults
import com.thespiritualshop.panditji.ui.theme.*
import com.thespiritualshop.panditji.viewmodel.PartnerUiState

private enum class BookingFilter(val labelEn: String, val labelHi: String) {
    ALL("All", "सभी"),
    PENDING("Pending", "नए"),
    CONFIRMED("Confirmed", "कन्फर्म"),
    HISTORY("Completed / Closed", "पूर्ण / रद्द")
}

@Composable
fun PartnerBookingsScreen(
    uiState: PartnerUiState,
    initialConfirmBooking: PartnerBooking? = null,
    onConsumeInitialConfirm: () -> Unit = {},
    onConfirmBooking: (PartnerBooking, samagriVerified: Boolean, arrivalTimeFrame: String, note: String) -> Unit,
    onDeclineBooking: (PartnerBooking, reason: String) -> Unit,
    onMarkCompleted: (PartnerBooking) -> Unit
) {
    val isHindi = uiState.isHindi
    var filter by remember { mutableStateOf(BookingFilter.ALL) }
    var confirmTarget by remember { mutableStateOf<PartnerBooking?>(null) }
    var declineTarget by remember { mutableStateOf<PartnerBooking?>(null) }

    LaunchedEffect(initialConfirmBooking) {
        if (initialConfirmBooking != null) {
            confirmTarget = initialConfirmBooking
            onConsumeInitialConfirm()
        }
    }

    val filtered = remember(uiState.bookings, filter) {
        when (filter) {
            BookingFilter.ALL -> uiState.bookings
            BookingFilter.PENDING -> uiState.bookings.filter { it.isActionPending }
            BookingFilter.CONFIRMED -> uiState.bookings.filter { it.status == BookingStatus.CONFIRMED }
            BookingFilter.HISTORY -> uiState.bookings.filter {
                it.status == BookingStatus.COMPLETED || it.status == BookingStatus.CANCELLED
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(BookingFilter.entries) { f ->
                val count = when (f) {
                    BookingFilter.ALL -> uiState.bookings.size
                    BookingFilter.PENDING -> uiState.pendingBookingsCount
                    BookingFilter.CONFIRMED -> uiState.confirmedBookingsCount
                    BookingFilter.HISTORY -> uiState.bookings.count {
                        it.status == BookingStatus.COMPLETED || it.status == BookingStatus.CANCELLED
                    }
                }
                FilterChip(
                    selected = filter == f,
                    onClick = { filter = f },
                    label = { Text("${if (isHindi) f.labelHi else f.labelEn} ($count)") },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.EventNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(48.dp)
                    )
                    Text(
                        text = if (isHindi) "इस सूची में कोई पूजा बुकिंग नहीं है" else "No Puja bookings in this filter",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isHindi) "ग्राहक द्वारा पूजा बुक करते ही यहाँ दिखेगी।" else "Incoming devotee requests from The Spiritual Shop appear here in real time.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filtered, key = { it.bookingId }) { booking ->
                    PartnerBookingCard(
                        booking = booking,
                        isHindi = isHindi,
                        isLoading = uiState.isLoading,
                        onConfirm = { confirmTarget = booking },
                        onDecline = { declineTarget = booking },
                        onComplete = { onMarkCompleted(booking) }
                    )
                }
            }
        }
    }

    confirmTarget?.let { target ->
        ConfirmBookingDialog(
            booking = target,
            isHindi = isHindi,
            onDismiss = { confirmTarget = null },
            onConfirm = { samagriOk, arrivalSlot, note ->
                onConfirmBooking(target, samagriOk, arrivalSlot, note)
                confirmTarget = null
            }
        )
    }

    declineTarget?.let { target ->
        DeclineBookingDialog(
            booking = target,
            isHindi = isHindi,
            onDismiss = { declineTarget = null },
            onDecline = { reason ->
                onDeclineBooking(target, reason)
                declineTarget = null
            }
        )
    }
}

@Composable
private fun PartnerBookingCard(
    booking: PartnerBooking,
    isHindi: Boolean,
    isLoading: Boolean,
    onConfirm: () -> Unit,
    onDecline: () -> Unit,
    onComplete: () -> Unit
) {
    val context = LocalContext.current
    val badgeBg = when (booking.status) {
        BookingStatus.UPCOMING -> PanditGoldSoft
        BookingStatus.CONFIRMED -> PanditEmeraldSoft
        BookingStatus.COMPLETED -> PanditInfoBlueSoft
        BookingStatus.CANCELLED -> PanditDangerSoft
    }
    val badgeText = when (booking.status) {
        BookingStatus.UPCOMING -> PanditBurntOrangeDark
        BookingStatus.CONFIRMED -> PanditEmerald
        BookingStatus.COMPLETED -> PanditInfoBlue
        BookingStatus.CANCELLED -> PanditDangerRed
    }

    Card(
        modifier = Modifier.fillMaxWidth().testTag("partner_booking_card_${booking.bookingId}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, if (booking.isActionPending) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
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
                Surface(shape = RoundedCornerShape(8.dp), color = badgeBg) {
                    Text(
                        text = booking.status.label(isHindi),
                        color = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = "₹${booking.dakshinaAmount}",
                    style = MaterialTheme.typography.titleLarge,
                    color = PanditEmerald,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                text = booking.pujaType,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.secondary
            )
            Text(
                text = "${if (isHindi) "यजमान:" else "Client:"} ${booking.customerName}  •  #${booking.bookingId}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = "${if (isHindi) "तिथि:" else "Date:"} ${booking.preferredDate}  •  ${booking.preferredTime}\n" +
                    "${if (isHindi) "स्थान:" else "Address:"} ${booking.address}, ${booking.city} ${booking.pinCode}\n" +
                    "${if (isHindi) "सामग्री:" else "Samagri:"} ${booking.samagriOption.label(isHindi)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (booking.specialRequirements.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.background,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "${if (isHindi) "विशेष अनुरोध:" else "Note:"} ${booking.specialRequirements}",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }

            if (booking.displayArrivalTime.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = PanditEmeraldSoft,
                    border = BorderStroke(1.dp, PanditEmerald.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.AccessTime, contentDescription = null, tint = PanditEmerald, modifier = Modifier.size(18.dp))
                        Text(
                            text = if (isHindi) "आपका आने का समय: ${booking.displayArrivalTime}" else "Your Arrival Time Frame: ${booking.displayArrivalTime}",
                            style = MaterialTheme.typography.labelMedium,
                            color = PanditInkDark,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                if (booking.mobile.isNotBlank()) {
                    OutlinedButton(
                        onClick = {
                            val dial = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${booking.mobile}"))
                            runCatching { context.startActivity(dial) }
                        },
                        modifier = Modifier.height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.Call, contentDescription = "Call client", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isHindi) "कॉल" else "Call")
                    }
                }

                if (booking.isActionPending) {
                    OutlinedButton(
                        onClick = onDecline,
                        enabled = !isLoading,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("booking_decline_${booking.bookingId}"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = PanditDangerRed),
                        border = BorderStroke(1.dp, PanditDangerRed)
                    ) {
                        Text(if (isHindi) "अस्वीकार" else "Decline")
                    }
                    Button(
                        onClick = onConfirm,
                        enabled = !isLoading,
                        modifier = Modifier.weight(1.3f).height(48.dp).testTag("booking_confirm_${booking.bookingId}"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(if (isHindi) "कन्फर्म करें" else "Agree & Confirm")
                    }
                } else if (booking.status == BookingStatus.CONFIRMED) {
                    Button(
                        onClick = onComplete,
                        enabled = !isLoading,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("booking_complete_${booking.bookingId}"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PanditEmerald)
                    ) {
                        Icon(Icons.Outlined.TaskAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isHindi) "पूजा पूर्ण चिह्नित करें" else "Mark Completed")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConfirmBookingDialog(
    booking: PartnerBooking,
    isHindi: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (samagriVerified: Boolean, arrivalTimeFrame: String, customNote: String) -> Unit
) {
    var selectedSlot by remember { mutableStateOf(PartnerCatalogDefaults.arrivalTimeSlots.first()) }
    var customTimeFrame by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var samagriVerified by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isHindi) "पूजा स्वीकार करें व समय बताएं" else "Agree & Set Arrival Time Frame",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${booking.pujaType}\n${booking.customerName} • ${booking.preferredDate} (${booking.preferredTime})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = if (isHindi) "आने का समय स्लॉट चुनें:" else "Select Your Arrival Time Frame:",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PartnerCatalogDefaults.arrivalTimeSlots.forEach { slot ->
                        FilterChip(
                            selected = customTimeFrame.isBlank() && selectedSlot == slot,
                            onClick = {
                                selectedSlot = slot
                                customTimeFrame = ""
                            },
                            label = { Text(slot, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = customTimeFrame,
                    onValueChange = { customTimeFrame = it },
                    label = { Text(if (isHindi) "या कस्टम समय लिखें" else "Or Custom Time Frame") },
                    placeholder = { Text("e.g. 09:15 AM - 09:45 AM") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("confirm_custom_arrival_input")
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = samagriVerified,
                        onCheckedChange = { samagriVerified = it }
                    )
                    Text(
                        text = if (isHindi) "पूजन सामग्री विकल्प सत्यापित किया (${booking.samagriOption.label(true)})"
                        else "Verified Samagri choice (${booking.samagriOption.label(false)})",
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(if (isHindi) "यजमान के लिए संदेश (वैकल्पिक)" else "Message for Client (Optional)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val finalSlot = customTimeFrame.trim().ifBlank { selectedSlot }
                    onConfirm(samagriVerified, finalSlot, note.trim())
                },
                modifier = Modifier.testTag("confirm_booking_send_button")
            ) {
                Text(if (isHindi) "कन्फर्म व नोटिफाई करें" else "Confirm & Notify")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isHindi) "रद्द करें" else "Cancel")
            }
        }
    )
}

@Composable
private fun DeclineBookingDialog(
    booking: PartnerBooking,
    isHindi: Boolean,
    onDismiss: () -> Unit,
    onDecline: (reason: String) -> Unit
) {
    var reason by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isHindi) "बुकिंग अस्वीकार करें?" else "Decline This Booking?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "${booking.pujaType} — ${booking.customerName}",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text(if (isHindi) "कारण (वैकल्पिक)" else "Reason (Optional)") },
                    placeholder = { Text(if (isHindi) "उस समय पहले से बुकिंग है" else "Already booked at that time") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onDecline(reason.trim().ifBlank { "Unavailable for the selected slot." }) },
                colors = ButtonDefaults.buttonColors(containerColor = PanditDangerRed)
            ) {
                Text(if (isHindi) "अस्वीकार करें" else "Decline")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isHindi) "वापस" else "Back")
            }
        }
    )
}
