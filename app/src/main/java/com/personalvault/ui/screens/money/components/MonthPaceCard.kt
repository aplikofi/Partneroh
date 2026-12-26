package com.personalvault.ui.screens.money.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personalvault.ui.screens.money.MonthPaceUiState
import com.personalvault.ui.screens.money.PaceComparisonSentiment
import com.personalvault.ui.theme.CrispWhite
import com.personalvault.ui.theme.ElevatedSteel
import com.personalvault.ui.theme.ElevatedSurface
import com.personalvault.ui.theme.ExpenseRed
import com.personalvault.ui.theme.FocusEmerald
import com.personalvault.ui.theme.IncomeGreen
import com.personalvault.ui.theme.ProgressRail
import com.personalvault.ui.theme.SlateGray

@Composable
fun MonthPaceCard(
    state: MonthPaceUiState,
    modifier: Modifier = Modifier
) {
    OverviewCardContainer(modifier = modifier) {
        Text(
            text = "THIS MONTH SO FAR",
            color = SlateGray,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Day ${state.daysElapsed} of ${state.totalDaysInMonth}",
            color = CrispWhite,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium
        )

        if (state.comparisonBadgeText.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            val badgeBg = when (state.sentiment) {
                PaceComparisonSentiment.BETTER -> IncomeGreen.copy(alpha = 0.16f)
                PaceComparisonSentiment.WORSE -> ExpenseRed.copy(alpha = 0.16f)
                PaceComparisonSentiment.NEUTRAL -> ElevatedSteel
            }
            val badgeTextColor = when (state.sentiment) {
                PaceComparisonSentiment.BETTER -> IncomeGreen
                PaceComparisonSentiment.WORSE -> ExpenseRed
                PaceComparisonSentiment.NEUTRAL -> SlateGray
            }
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(badgeBg)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = state.comparisonBadgeText,
                    color = badgeTextColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Dual-progress rail (month elapsed time + spend pace vs baseline)
        DualProgressPaceRail(
            dayProgressFraction = state.dayProgressFraction,
            spendProgressFraction = state.spendProgressFraction,
            isOverPace = state.isOverPace
        )

        Spacer(modifier = Modifier.height(16.dp))

        // 3-Column Metrics Grid
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PaceMetricColumn(
                label = "Spent",
                value = state.spentFormatted,
                subtitle = state.priorSameDaySubtitle,
                modifier = Modifier.weight(1.15f)
            )
            PaceMetricColumn(
                label = "Earned",
                value = state.earnedFormatted,
                subtitle = null,
                modifier = Modifier.weight(0.95f)
            )
            PaceMetricColumn(
                label = "Per day",
                value = state.perDayFormatted,
                subtitle = state.usualDailySubtitle,
                modifier = Modifier.weight(0.95f)
            )
        }

        if (state.projectedSummaryText.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = state.projectedSummaryText,
                color = SlateGray,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
        }
    }
}

@Composable
private fun DualProgressPaceRail(
    dayProgressFraction: Float,
    spendProgressFraction: Float,
    isOverPace: Boolean
) {
    val spendBarColor = if (isOverPace) ExpenseRed else FocusEmerald
    val dayBarColor = ElevatedSurface

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(10.dp)
    ) {
        val trackHeight = 5.dp.toPx()
        val trackY = (size.height - trackHeight) / 2f
        val radius = CornerRadius(trackHeight / 2f, trackHeight / 2f)

        // Base inactive rail
        drawRoundRect(
            color = ProgressRail,
            topLeft = Offset(0f, trackY),
            size = Size(size.width, trackHeight),
            cornerRadius = radius
        )

        // Elapsed day reference fill / marker
        val clampedDay = dayProgressFraction.coerceIn(0f, 1f)
        if (clampedDay > 0f) {
            val dayWidth = (size.width * clampedDay).coerceAtLeast(trackHeight)
            drawRoundRect(
                color = if (spendProgressFraction <= 0f) FocusEmerald else dayBarColor,
                topLeft = Offset(0f, trackY),
                size = Size(dayWidth, trackHeight),
                cornerRadius = radius
            )
        }

        // Actual spend pace fill
        val clampedSpend = spendProgressFraction.coerceIn(0f, 1f)
        if (clampedSpend > 0f) {
            val spendWidth = (size.width * clampedSpend).coerceAtLeast(trackHeight)
            drawRoundRect(
                color = spendBarColor,
                topLeft = Offset(0f, trackY),
                size = Size(spendWidth, trackHeight),
                cornerRadius = radius
            )
        }

        // Elapsed day vertical tick mark
        if (clampedDay > 0f && clampedDay < 1f) {
            val tickX = size.width * clampedDay
            drawLine(
                color = CrispWhite.copy(alpha = 0.45f),
                start = Offset(tickX, 0f),
                end = Offset(tickX, size.height),
                strokeWidth = 1.5.dp.toPx()
            )
        }
    }
}

@Composable
private fun PaceMetricColumn(
    label: String,
    value: String,
    subtitle: String?,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            color = SlateGray,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            color = CrispWhite,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                color = SlateGray,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

