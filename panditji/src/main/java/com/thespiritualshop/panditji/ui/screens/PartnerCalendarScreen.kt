package com.thespiritualshop.panditji.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.thespiritualshop.panditji.data.PartnerBooking
import com.thespiritualshop.panditji.ui.theme.*
import com.thespiritualshop.panditji.viewmodel.PartnerUiState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private data class MonthChartPoint(
    val label: String,
    val earnings: Int,
    val bookingsCount: Int,
    val isCurrent: Boolean
)

@Composable
fun PartnerCalendarScreen(
    uiState: PartnerUiState,
    onOpenBookingConfirm: (PartnerBooking) -> Unit
) {
    val isHindi = uiState.isHindi
    var displayYear by remember { mutableIntStateOf(Calendar.getInstance().get(Calendar.YEAR)) }
    var displayMonth by remember { mutableIntStateOf(Calendar.getInstance().get(Calendar.MONTH)) }
    var selectedDay by remember { mutableIntStateOf(Calendar.getInstance().get(Calendar.DAY_OF_MONTH)) }

    val monthCal = remember(displayYear, displayMonth) {
        Calendar.getInstance().apply {
            set(Calendar.YEAR, displayYear)
            set(Calendar.MONTH, displayMonth)
            set(Calendar.DAY_OF_MONTH, 1)
        }
    }
    val monthTitle = remember(displayYear, displayMonth) {
        SimpleDateFormat("MMMM yyyy", Locale.ENGLISH).format(monthCal.time)
    }
    val daysInMonth = remember(displayYear, displayMonth) {
        monthCal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }
    val firstDayOffset = remember(displayYear, displayMonth) {
        monthCal.get(Calendar.DAY_OF_WEEK) - 1 // Sun = 0
    }

    val bookingsByDay = remember(uiState.bookings, displayYear, displayMonth) {
        val map = mutableMapOf<Int, MutableList<PartnerBooking>>()
        uiState.bookings.forEach { booking ->
            val ymd = booking.parsedYearMonthDay()
            if (ymd != null && ymd.first == displayYear && ymd.second == displayMonth) {
                map.getOrPut(ymd.third) { mutableListOf() }.add(booking)
            }
        }
        map
    }

    val monthEarnings = remember(bookingsByDay) {
        bookingsByDay.values.flatten().filter { it.isEarningCounted }.sumOf { it.dakshinaAmount }
    }
    val monthConfirmedCount = remember(bookingsByDay) {
        bookingsByDay.values.flatten().count { it.isEarningCounted }
    }
    val monthPendingCount = remember(bookingsByDay) {
        bookingsByDay.values.flatten().count { it.isActionPending }
    }

    val sixMonthSeries = remember(uiState.bookings, displayYear, displayMonth) {
        val shortFmt = SimpleDateFormat("MMM", Locale.ENGLISH)
        (5 downTo 0).map { offset ->
            val c = Calendar.getInstance().apply {
                set(Calendar.YEAR, displayYear)
                set(Calendar.MONTH, displayMonth)
                set(Calendar.DAY_OF_MONTH, 1)
                add(Calendar.MONTH, -offset)
            }
            val cy = c.get(Calendar.YEAR)
            val cm = c.get(Calendar.MONTH)
            val matching = uiState.bookings.filter {
                val ymd = it.parsedYearMonthDay()
                ymd != null && ymd.first == cy && ymd.second == cm && it.isEarningCounted
            }
            MonthChartPoint(
                label = shortFmt.format(c.time),
                earnings = matching.sumOf { it.dakshinaAmount },
                bookingsCount = matching.size,
                isCurrent = offset == 0
            )
        }
    }

    val selectedDayBookings = bookingsByDay[selectedDay].orEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Monthly Header & Switcher Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondary),
            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.tertiary)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            if (displayMonth == 0) {
                                displayMonth = 11; displayYear -= 1
                            } else {
                                displayMonth -= 1
                            }
                            selectedDay = 1
                        },
                        modifier = Modifier.testTag("calendar_prev_month")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Previous Month",
                            tint = PanditPureWhite
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Outlined.CalendarMonth, contentDescription = null, tint = PanditGoldSoft, modifier = Modifier.size(20.dp))
                        Text(
                            text = monthTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = PanditPureWhite,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(
                        onClick = {
                            if (displayMonth == 11) {
                                displayMonth = 0; displayYear += 1
                            } else {
                                displayMonth += 1
                            }
                            selectedDay = 1
                        },
                        modifier = Modifier.testTag("calendar_next_month")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Next Month",
                            tint = PanditPureWhite
                        )
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    MonthMetric(
                        label = if (isHindi) "इस माह की अर्निंग" else "Month Earnings",
                        value = "₹$monthEarnings"
                    )
                    MonthMetric(
                        label = if (isHindi) "कन्फर्म / पूर्ण" else "Confirmed",
                        value = "$monthConfirmedCount"
                    )
                    MonthMetric(
                        label = if (isHindi) "पेंडिंग अनुरोध" else "Pending",
                        value = "$monthPendingCount"
                    )
                }
            }
        }

        // Interactive Monthly Calendar Grid
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val weekLabels = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
                Row(modifier = Modifier.fillMaxWidth()) {
                    weekLabels.forEach { dayName ->
                        Text(
                            text = dayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                val totalCells = firstDayOffset + daysInMonth
                val rowCount = (totalCells + 6) / 7
                for (r in 0 until rowCount) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (c in 0 until 7) {
                            val cellIndex = r * 7 + c
                            val dayNum = cellIndex - firstDayOffset + 1
                            if (dayNum < 1 || dayNum > daysInMonth) {
                                Spacer(modifier = Modifier.weight(1f).height(52.dp))
                            } else {
                                val dayList = bookingsByDay[dayNum].orEmpty()
                                val dayEarning = dayList.filter { it.isEarningCounted }.sumOf { it.dakshinaAmount }
                                val hasPending = dayList.any { it.isActionPending }
                                val isSelected = dayNum == selectedDay

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = when {
                                        isSelected -> MaterialTheme.colorScheme.primary
                                        dayEarning > 0 -> PanditEmeraldSoft
                                        hasPending -> PanditGoldSoft
                                        else -> MaterialTheme.colorScheme.background
                                    },
                                    border = if (isSelected) null else BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 52.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { selectedDay = dayNum }
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxSize().padding(vertical = 4.dp, horizontal = 2.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "$dayNum",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) PanditPureWhite else MaterialTheme.colorScheme.onSurface
                                        )
                                        if (dayEarning > 0) {
                                            Text(
                                                text = "₹${formatCompact(dayEarning)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isSelected) PanditGoldSoft else PanditEmerald,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1
                                            )
                                        } else if (dayList.isNotEmpty()) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(if (isSelected) PanditPureWhite else PanditBurntOrange)
                                            )
                                        } else {
                                            Spacer(Modifier.height(10.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Selected Day Bookings Breakdown
        Text(
            text = if (isHindi) "$selectedDay $monthTitle की पूजा (${selectedDayBookings.size})"
            else "Bookings on $selectedDay $monthTitle (${selectedDayBookings.size})",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.secondary,
            fontWeight = FontWeight.Bold
        )
        if (selectedDayBookings.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.Event, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = if (isHindi) "इस तारीख पर कोई पूजा बुकिंग दर्ज नहीं है।" else "No bookings recorded for this date.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            selectedDayBookings.forEach { booking ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(booking.pujaType, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${booking.customerName} • ${booking.preferredTime} • ${booking.status.label(isHindi)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("₹${booking.dakshinaAmount}", style = MaterialTheme.typography.titleMedium, color = PanditEmerald, fontWeight = FontWeight.Bold)
                            if (booking.isActionPending) {
                                TextButton(
                                    onClick = { onOpenBookingConfirm(booking) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(if (isHindi) "कन्फर्म" else "Confirm")
                                }
                            }
                        }
                    }
                }
            }
        }

        // 6-Month Earnings Trend Chart (Native Compose Canvas)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (isHindi) "पिछले 6 महीनों की अर्निंग" else "6-Month Earnings Trend",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary
                )
                val maxVal = (sixMonthSeries.maxOfOrNull { it.earnings } ?: 0).coerceAtLeast(1000)
                val primaryColor = MaterialTheme.colorScheme.primary
                val accentColor = PanditEmerald
                val trackColor = MaterialTheme.colorScheme.outlineVariant

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                ) {
                    val slotW = size.width / sixMonthSeries.size
                    val barW = slotW * 0.48f
                    sixMonthSeries.forEachIndexed { idx, point ->
                        val left = idx * slotW + (slotW - barW) / 2f
                        drawRoundRect(
                            color = trackColor,
                            topLeft = Offset(left, 0f),
                            size = Size(barW, size.height),
                            cornerRadius = CornerRadius(10f, 10f)
                        )
                        val ratio = (point.earnings.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                        val barH = if (point.earnings > 0) (size.height * ratio).coerceAtLeast(14f) else 6f
                        drawRoundRect(
                            color = if (point.isCurrent) accentColor else primaryColor,
                            topLeft = Offset(left, size.height - barH),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(10f, 10f)
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth()) {
                    sixMonthSeries.forEach { pt ->
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "₹${formatCompact(pt.earnings)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (pt.isCurrent) PanditEmerald else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = pt.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthMetric(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = PanditGoldSoft, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = PanditPureWhite.copy(alpha = 0.85f))
    }
}

private fun formatCompact(amount: Int): String = when {
    amount >= 100000 -> String.format(Locale.US, "%.1fL", amount / 100000.0)
    amount >= 1000 -> String.format(Locale.US, "%.1fk", amount / 1000.0)
    else -> "$amount"
}
