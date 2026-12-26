package com.personalvault.ui.components.calendar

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personalvault.ui.components.form.FormIcons
import com.personalvault.ui.theme.CrispWhite
import com.personalvault.ui.theme.ElevatedSteel
import com.personalvault.ui.theme.FocusEmerald
import com.personalvault.ui.theme.SlateGraphite
import com.personalvault.ui.theme.SlateGray
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

private val LavenderAccent = Color(0xFF8B5CF6)

private data class CalendarDay(
    val date: LocalDate,
    val isCurrentMonth: Boolean
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectDateSheet(
    initialDate: LocalDate = LocalDate.now(),
    completedDates: Set<LocalDate> = emptySet(),
    onDateSelected: (LocalDate) -> Unit,
    onDismissRequest: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var currentYearMonth by remember { mutableStateOf(YearMonth.from(initialDate)) }
    var selectedDate by remember { mutableStateOf(initialDate) }

    val today = remember { LocalDate.now() }
    val context = androidx.compose.ui.platform.LocalContext.current
    val firstDayOfWeek = remember {
        runCatching {
            (context.applicationContext as com.personalvault.PersonalVaultApp)
                .container.preferencesRepository.preferences.value.firstDayOfWeek
        }.getOrDefault(DayOfWeek.SUNDAY)
    }

    val weekdays = remember(firstDayOfWeek) {
        if (firstDayOfWeek == DayOfWeek.MONDAY) {
            listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN")
        } else {
            listOf("SUN", "MON", "TUE", "WED", "THU", "FRI", "SAT")
        }
    }

    val gridDays = remember(currentYearMonth, firstDayOfWeek) {
        val days = mutableListOf<CalendarDay>()

        val firstDayOfMonth = currentYearMonth.atDay(1)
        val leadingCount = if (firstDayOfWeek == DayOfWeek.MONDAY) {
            firstDayOfMonth.dayOfWeek.value - 1
        } else {
            if (firstDayOfMonth.dayOfWeek == DayOfWeek.SUNDAY) 0 else firstDayOfMonth.dayOfWeek.value
        }

        // Trailing days from previous month
        val prevYearMonth = currentYearMonth.minusMonths(1)
        val prevDaysCount = prevYearMonth.lengthOfMonth()
        for (i in (leadingCount - 1) downTo 0) {
            val d = prevYearMonth.atDay(prevDaysCount - i)
            days.add(CalendarDay(date = d, isCurrentMonth = false))
        }

        // Days of current month
        val daysInCurrentMonth = currentYearMonth.lengthOfMonth()
        for (day in 1..daysInCurrentMonth) {
            days.add(CalendarDay(date = currentYearMonth.atDay(day), isCurrentMonth = true))
        }

        // Leading days of next month to complete the row
        val remainder = days.size % 7
        if (remainder != 0) {
            val nextDaysCount = 7 - remainder
            val nextYearMonth = currentYearMonth.plusMonths(1)
            for (day in 1..nextDaysCount) {
                days.add(CalendarDay(date = nextYearMonth.atDay(day), isCurrentMonth = false))
            }
        }

        days
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = SlateGraphite,
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 20.dp)
        ) {
            // 1. HEADER ROW matching Date selection.jpeg
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Select Date",
                    color = CrispWhite,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(ElevatedSteel)
                        .clickable(onClick = onDismissRequest),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = FormIcons.Close,
                        contentDescription = "Close",
                        tint = CrispWhite,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 2. MONTH NAVIGATOR ROW matching Date selection.jpeg
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(ElevatedSteel)
                        .clickable { currentYearMonth = currentYearMonth.minusMonths(1) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = FormIcons.ChevronLeft,
                        contentDescription = "Previous Month",
                        tint = CrispWhite,
                        modifier = Modifier.size(18.dp)
                    )
                }

                val monthName = currentYearMonth.month.getDisplayName(TextStyle.FULL, Locale.getDefault())
                Text(
                    text = "$monthName ${currentYearMonth.year}",
                    color = CrispWhite,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(ElevatedSteel)
                        .clickable { currentYearMonth = currentYearMonth.plusMonths(1) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = FormIcons.ChevronRight,
                        contentDescription = "Next Month",
                        tint = CrispWhite,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // 3. WEEKDAY HEADER ROW: SUN MON TUE WED THU FRI SAT
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                weekdays.forEach { dayName ->
                    Text(
                        text = dayName,
                        color = SlateGray,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 4. CALENDAR GRID (7 columns)
            val rows = gridDays.chunked(7)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rows.forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        week.forEach { calDay ->
                            val isSelected = calDay.date == selectedDate
                            val isToday = calDay.date == today
                            val hasCompletedLog = completedDates.contains(calDay.date)

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                isSelected -> LavenderAccent
                                                else -> Color.Transparent
                                            }
                                        )
                                        .then(
                                            if (isToday && !isSelected) {
                                                Modifier.border(1.5.dp, FocusEmerald, CircleShape)
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .clickable {
                                            selectedDate = calDay.date
                                            if (!calDay.isCurrentMonth) {
                                                currentYearMonth = YearMonth.from(calDay.date)
                                            }
                                            onDateSelected(calDay.date)
                                            onDismissRequest()
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = calDay.date.dayOfMonth.toString(),
                                            color = when {
                                                isSelected -> CrispWhite
                                                calDay.isCurrentMonth -> CrispWhite
                                                else -> SlateGray.copy(alpha = 0.45f)
                                            },
                                            fontSize = 16.sp,
                                            fontWeight = if (isSelected || calDay.isCurrentMonth) FontWeight.SemiBold else FontWeight.Normal
                                        )

                                        if (hasCompletedLog && !isSelected) {
                                            Box(
                                                modifier = Modifier
                                                    .size(4.dp)
                                                    .clip(CircleShape)
                                                    .background(FocusEmerald)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // 5. BOTTOM ACTION: Full-width "TODAY" button matching Date selection.jpeg
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(ElevatedSteel)
                    .clickable {
                        selectedDate = today
                        currentYearMonth = YearMonth.from(today)
                        onDateSelected(today)
                        onDismissRequest()
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "TODAY",
                    color = CrispWhite,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

