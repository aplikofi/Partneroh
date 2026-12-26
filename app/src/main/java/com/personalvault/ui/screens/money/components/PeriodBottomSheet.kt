package com.personalvault.ui.screens.money.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personalvault.domain.engine.DateRange
import com.personalvault.ui.theme.BorderOutline
import com.personalvault.ui.theme.CrispWhite
import com.personalvault.ui.theme.ElevatedSteel
import com.personalvault.ui.theme.FocusEmerald
import com.personalvault.ui.theme.ProgressRail
import com.personalvault.ui.theme.SlateGraphite
import com.personalvault.ui.theme.SlateGray
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

enum class PeriodFilter(val label: String) {
    TODAY("Today"),
    THIS_WEEK("This week"),
    THIS_MONTH("This month"),
    THIS_YEAR("This year"),
    ALL_TIME("All time")
}

data class ResolvedPeriodBounds(
    val period: PeriodFilter,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val chartEndDate: LocalDate,
    val fullRange: DateRange,
    val chartRange: DateRange,
    val displayLabel: String,
    val canNavigateBack: Boolean,
    val canNavigateForward: Boolean
)

private val monthYearFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)
private val dayMonthFormatter = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
private val fullDateFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)

@JvmOverloads
fun resolvePeriodBounds(
    period: PeriodFilter,
    offset: Int = 0,
    earliestTransactionEpoch: Long? = null,
    referenceDate: LocalDate = LocalDate.now(),
    zoneId: ZoneId = ZoneId.systemDefault(),
    firstDayOfWeek: DayOfWeek = DayOfWeek.SUNDAY
): ResolvedPeriodBounds {
    val safeOffset = offset.coerceAtMost(0)

    val startDate: LocalDate
    val endDate: LocalDate
    val displayLabel: String
    val canNavigateBack: Boolean
    val canNavigateForward: Boolean

    when (period) {
        PeriodFilter.TODAY -> {
            val targetDate = referenceDate.plusDays(safeOffset.toLong())
            startDate = targetDate
            endDate = targetDate
            displayLabel = when (safeOffset) {
                0 -> "Today"
                -1 -> "Yesterday"
                else -> targetDate.format(fullDateFormatter)
            }
            canNavigateBack = true
            canNavigateForward = safeOffset < 0
        }

        PeriodFilter.THIS_WEEK -> {
            val anchorDate = referenceDate.plusWeeks(safeOffset.toLong())
            val startDay = if (firstDayOfWeek == DayOfWeek.MONDAY) DayOfWeek.MONDAY else DayOfWeek.SUNDAY
            val endDay = if (startDay == DayOfWeek.MONDAY) DayOfWeek.SUNDAY else DayOfWeek.SATURDAY
            startDate = anchorDate.with(TemporalAdjusters.previousOrSame(startDay))
            endDate = anchorDate.with(TemporalAdjusters.nextOrSame(endDay))
            displayLabel = formatWeekLabel(startDate, endDate)
            canNavigateBack = true
            canNavigateForward = safeOffset < 0
        }

        PeriodFilter.THIS_MONTH -> {
            val targetMonth = YearMonth.from(referenceDate).plusMonths(safeOffset.toLong())
            startDate = targetMonth.atDay(1)
            endDate = targetMonth.atEndOfMonth()
            displayLabel = targetMonth.format(monthYearFormatter)
            canNavigateBack = true
            canNavigateForward = safeOffset < 0
        }

        PeriodFilter.THIS_YEAR -> {
            val targetYear = referenceDate.year + safeOffset
            startDate = LocalDate.of(targetYear, 1, 1)
            endDate = LocalDate.of(targetYear, 12, 31)
            displayLabel = targetYear.toString()
            canNavigateBack = true
            canNavigateForward = safeOffset < 0
        }

        PeriodFilter.ALL_TIME -> {
            val earliestDate = earliestTransactionEpoch?.let {
                Instant.ofEpochMilli(it).atZone(zoneId).toLocalDate()
            } ?: referenceDate.minusDays(29)
            startDate = if (earliestDate.isAfter(referenceDate)) referenceDate else earliestDate
            endDate = referenceDate
            displayLabel = "All time"
            canNavigateBack = false
            canNavigateForward = false
        }
    }

    val chartEndDate = when {
        endDate.isAfter(referenceDate) && !startDate.isAfter(referenceDate) -> referenceDate
        else -> endDate
    }

    val startEpoch = startDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
    val endEpoch = endDate.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1L
    val chartEndEpoch = chartEndDate.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1L

    return ResolvedPeriodBounds(
        period = period,
        startDate = startDate,
        endDate = endDate,
        chartEndDate = chartEndDate,
        fullRange = DateRange(startEpoch = startEpoch, endEpoch = endEpoch),
        chartRange = DateRange(startEpoch = startEpoch, endEpoch = chartEndEpoch),
        displayLabel = displayLabel,
        canNavigateBack = canNavigateBack,
        canNavigateForward = canNavigateForward
    )
}

private fun formatWeekLabel(start: LocalDate, end: LocalDate): String {
    return when {
        start.year != end.year -> "${start.format(fullDateFormatter)} – ${end.format(fullDateFormatter)}"
        start.month != end.month -> "${start.format(dayMonthFormatter)} – ${end.format(fullDateFormatter)}"
        else -> "${start.dayOfMonth} – ${end.format(fullDateFormatter)}"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeriodBottomSheet(
    selectedPeriod: PeriodFilter,
    onSelectPeriod: (PeriodFilter) -> Unit,
    onDismissRequest: () -> Unit,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = SlateGraphite,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 24.dp)
        ) {
            // Header row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 20.dp, top = 20.dp, bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Period",
                    color = CrispWhite,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )

                IconButton(
                    onClick = onDismissRequest,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(ElevatedSteel)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close period picker",
                        tint = SlateGray,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Filter rows container
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(ProgressRail)
                    .border(1.dp, BorderOutline, RoundedCornerShape(16.dp))
            ) {
                val options = PeriodFilter.entries
                options.forEachIndexed { index, period ->
                    val isSelected = period == selectedPeriod
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelectPeriod(period)
                                onDismissRequest()
                            }
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = period.label,
                            color = CrispWhite,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected",
                                tint = FocusEmerald,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    if (index < options.lastIndex) {
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = BorderOutline
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

