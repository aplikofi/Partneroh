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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personalvault.ui.screens.money.MoneyIcons
import com.personalvault.ui.screens.money.TotalBalanceUiState
import com.personalvault.ui.theme.BorderOutline
import com.personalvault.ui.theme.CrispWhite
import com.personalvault.ui.theme.ElevatedSteel
import com.personalvault.ui.theme.ExpenseRed
import com.personalvault.ui.theme.FocusEmerald
import com.personalvault.ui.theme.SlateGraphite
import com.personalvault.ui.theme.SlateGray

@Composable
fun TotalBalanceCard(
    state: TotalBalanceUiState,
    onPreviousPeriod: () -> Unit,
    onNextPeriod: () -> Unit,
    onOpenPeriodPicker: () -> Unit,
    onOptionsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SlateGraphite)
            .border(1.dp, BorderOutline, RoundedCornerShape(16.dp))
            .padding(18.dp)
    ) {
        // Top Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "TOTAL BALANCE",
                color = SlateGray,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp
            )

            IconButton(
                onClick = onOptionsClick,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = MoneyIcons.MoreHoriz,
                    contentDescription = "Total balance options",
                    tint = SlateGray,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Main Balance Figure
        Text(
            text = state.displayBalanceFormatted,
            color = CrispWhite,
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        // Optional Delta Indicator
        val deltaFormatted = state.periodDeltaFormatted
        if (deltaFormatted != null) {
            Spacer(modifier = Modifier.height(4.dp))
            val isPositive = state.periodDelta >= 0.0
            val arrow = if (isPositive) "↑" else "↓"
            val deltaColor = if (isPositive) FocusEmerald else ExpenseRed

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (state.periodDeltaDateLabel.isNotEmpty()) {
                    Text(
                        text = "${state.periodDeltaDateLabel}  ",
                        color = SlateGray,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                Text(
                    text = "$arrow $deltaFormatted",
                    color = deltaColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Period Navigator Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            PeriodChevronButton(
                enabled = state.canNavigateBack,
                onClick = onPreviousPeriod
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Previous period",
                    tint = if (state.canNavigateBack) CrispWhite else SlateGray.copy(alpha = 0.45f),
                    modifier = Modifier.size(20.dp)
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onOpenPeriodPicker)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = state.periodLabel,
                    color = CrispWhite,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            PeriodChevronButton(
                enabled = state.canNavigateForward,
                onClick = onNextPeriod
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Next period",
                    tint = if (state.canNavigateForward) CrispWhite else SlateGray.copy(alpha = 0.45f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Orthogonal Step-Line Canvas Chart
        BalanceStepChart(
            dataPoints = state.stepPoints,
            periodMin = state.chartMinBalance,
            periodMax = state.chartMaxBalance,
            lineColor = FocusEmerald
        )

        // Optional Dynamic Scheduled Notice
        val noticeText = state.scheduledNoticeText
        if (!noticeText.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = noticeText,
                color = SlateGray,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 3-Column Footer Metrics
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BalanceMetricColumn(
                label = "Opening",
                amountText = state.openingBalanceFormatted,
                dateText = state.openingDateLabel,
                modifier = Modifier.weight(1f)
            )
            BalanceMetricColumn(
                label = "Lowest",
                amountText = state.lowestBalanceFormatted,
                dateText = state.lowestDateLabel,
                modifier = Modifier.weight(1f)
            )
            BalanceMetricColumn(
                label = "Highest",
                amountText = state.highestBalanceFormatted,
                dateText = state.highestDateLabel,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun PeriodChevronButton(
    enabled: Boolean,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(if (enabled) ElevatedSteel else ElevatedSteel.copy(alpha = 0.45f))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun BalanceMetricColumn(
    label: String,
    amountText: String,
    dateText: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            color = SlateGray,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = amountText,
            color = CrispWhite,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (dateText.isNotEmpty()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = dateText,
                color = SlateGray,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

