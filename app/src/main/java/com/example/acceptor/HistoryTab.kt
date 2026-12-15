package com.example.acceptor

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class HistoryFilter(val label: String) {
    TODAY("Today"),
    YESTERDAY("Yesterday"),
    WEEK("This Week"),
    MONTH("This Month"),
    CUSTOM("Custom")
}

data class DateRange(
    val startMillis: Long,
    val endMillis: Long,
    val label: String
)

@Composable
fun HistoryTab(context: Context) {
    var filter by remember { mutableStateOf(HistoryFilter.TODAY) }
    var offset by remember { mutableStateOf(0) }
    val customRangeDays = 7

    LaunchedEffect(filter) { offset = 0 }

    val range = remember(filter, offset) {
        computeRange(filter, offset, customRangeDays)
    }
    val startMillis = range.startMillis
    val endMillis = range.endMillis
    val dateLabel = range.label

    val rides = remember(filter, offset) {
        RideHistory.getRidesInRange(context, startMillis, endMillis)
    }
    val totalEarnings = rides.sumOf { it.fare }

    // Theme colors
    val surfaceColor = AppColors.surface
    val textColor = AppColors.text
    val textMuted = AppColors.textMuted
    val accentColor = AppColors.accent
    val borderColor = AppColors.border

    Column(modifier = Modifier.fillMaxSize()) {
        Card(colors = CardDefaults.cardColors(containerColor = surfaceColor)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "‹",
                        color = accentColor,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clickable { offset -= 1 }
                            .padding(horizontal = 12.dp)
                    )

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "${rides.size} orders",
                            color = textColor,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            dateLabel,
                            color = textMuted,
                            fontSize = 12.sp
                        )
                    }

                    Text(
                        "›",
                        color = if (offset < 0) accentColor else textMuted.copy(alpha = 0.5f),
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clickable(enabled = offset < 0) { offset += 1 }
                            .padding(horizontal = 12.dp)
                    )
                }

                Spacer(Modifier.height(8.dp))

                Text(
                    "₹$totalEarnings",
                    color = AppColors.success,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            HistoryFilter.values().forEach { f ->
                FilterChip(
                    selected = filter == f,
                    onClick = { filter = f },
                    label = {
                        Text(
                            f.label,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = surfaceColor,
                        labelColor = textMuted,
                        selectedContainerColor = accentColor,
                        selectedLabelColor = if (AppTheme.isDark.value)
                            Color(0xFF0A1628) else Color.White
                    )
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        SectionLabel("Recent Rides")

        if (rides.isEmpty()) {
            EmptyHistoryState()
        } else {
            var expandedId by remember { mutableStateOf<Long?>(null) }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(rides, key = { it.timestamp }) { ride ->
                    RideRowItem(
                        ride = ride,
                        expanded = expandedId == ride.timestamp,
                        onToggle = {
                            expandedId = if (expandedId == ride.timestamp)
                                null else ride.timestamp
                        }
                    )
                }
            }
        }
    }
}

private fun computeRange(
    filter: HistoryFilter,
    offset: Int,
    customRangeDays: Int
): DateRange {
    return when (filter) {
        HistoryFilter.TODAY -> {
            val start = RideHistory.startOfDay(offset)
            val end = RideHistory.endOfDay(offset)
            val label = when (offset) {
                0 -> "Today · " + RideHistory.formatDayLabel(start)
                -1 -> "Yesterday · " + RideHistory.formatDayLabel(start)
                1 -> "Tomorrow · " + RideHistory.formatDayLabel(start)
                else -> RideHistory.formatDayLabel(start)
            }
            DateRange(start, end, label)
        }
        HistoryFilter.YESTERDAY -> {
            val start = RideHistory.startOfDay(offset - 1)
            val end = RideHistory.endOfDay(offset - 1)
            DateRange(start, end, RideHistory.formatDayLabel(start))
        }
        HistoryFilter.WEEK -> {
            val start = RideHistory.startOfWeek(offset)
            val end = RideHistory.endOfWeek(offset)
            val startLabel = RideHistory.formatDayShort(start)
            val endLabel = RideHistory.formatDayShort(end - 1)
            DateRange(start, end, "$startLabel – $endLabel")
        }
        HistoryFilter.MONTH -> {
            val start = RideHistory.startOfMonth(offset)
            val end = RideHistory.endOfMonth(offset)
            val label = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
                .format(Date(start))
            DateRange(start, end, label)
        }
        HistoryFilter.CUSTOM -> {
            val base = RideHistory.startOfDay(offset * customRangeDays)
            val end = base + customRangeDays * 24L * 60 * 60 * 1000
            val startLabel = RideHistory.formatDayShort(base)
            val endLabel = RideHistory.formatDayShort(end - 1)
            DateRange(base, end, "$startLabel – $endLabel")
        }
    }
}

@Composable
fun RideRowItem(
    ride: Ride,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    val surfaceColor = AppColors.surface
    val borderColor = AppColors.border
    val textColor = AppColors.text
    val textMuted = AppColors.textMuted
    val accentColor = AppColors.accent

    Card(
        colors = CardDefaults.cardColors(containerColor = surfaceColor),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle() }
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(
                            color = if (AppTheme.isDark.value)
                                Color(0xFF1A1A1A) else Color(0xFFE0E6ED),
                            shape = RoundedCornerShape(10.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    val initials = ride.orderType
                        .split(" ")
                        .mapNotNull { it.firstOrNull()?.uppercaseChar() }
                        .joinToString("")
                        .take(2)
                        .ifBlank { "BK" }
                    Text(
                        initials,
                        color = Color(0xFFFFC107),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        ride.orderType,
                        color = textColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Text(
                        RideHistory.formatTime(ride.timestamp),
                        color = textMuted,
                        fontSize = 12.sp
                    )
                }

                Text(
                    "₹${ride.fare}",
                    color = AppColors.success,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(Modifier.padding(top = 10.dp)) {
                    HorizontalDivider(color = borderColor)
                    Spacer(Modifier.height(10.dp))
                    DetailRow("Pickup", ride.pickup.ifBlank { "—" })
                    Spacer(Modifier.height(6.dp))
                    DetailRow("Drop", ride.drop.ifBlank { "—" })
                }
            }
        }
    }
}

@Composable
fun DetailRow(label: String, value: String) {
    val textMuted = AppColors.textMuted

    Row {
        Text(
            "$label: ",
            color = AppColors.accent,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            value,
            color = textMuted,
            fontSize = 12.sp
        )
    }
}

@Composable
fun EmptyHistoryState() {
    val textColor = AppColors.text
    val textMuted = AppColors.textMuted

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("📋", fontSize = 48.sp)
        Spacer(Modifier.height(12.dp))
        Text("No rides in this period", color = textColor,
            fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text("Accepted orders will appear here",
            color = textMuted, fontSize = 13.sp)
    }
}