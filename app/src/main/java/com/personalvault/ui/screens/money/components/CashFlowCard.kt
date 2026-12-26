package com.personalvault.ui.screens.money.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personalvault.domain.engine.MonthlyCashFlowBar
import com.personalvault.ui.screens.money.CashFlowUiState
import com.personalvault.ui.screens.money.MoneyIcons
import com.personalvault.ui.theme.BorderOutline
import com.personalvault.ui.theme.CrispWhite
import com.personalvault.ui.theme.ExpenseRed
import com.personalvault.ui.theme.FocusEmerald
import com.personalvault.ui.theme.IncomeGreen
import com.personalvault.ui.theme.ProgressRail
import com.personalvault.ui.theme.SlateGray
import kotlin.math.abs

@Composable
fun CashFlowCard(
    state: CashFlowUiState,
    onSelectMonthIndex: (Int) -> Unit,
    onOptionsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OverviewCardContainer(modifier = modifier) {
        OverviewUppercaseHeader(
            title = "CASH FLOW",
            subtitle = state.selectedMonthFullLabel,
            trailingIcon = MoneyIcons.MoreHoriz,
            trailingContentDescription = "Cash flow options",
            onTrailingClick = onOptionsClick
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Net row + comparison pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "Net",
                    color = SlateGray,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = state.netFormatted,
                    color = if (state.isNetNegative) ExpenseRed else CrispWhite,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            val compText = state.comparisonDeltaFormatted
            if (!compText.isNullOrEmpty()) {
                val pillBg = if (state.isComparisonPositive) {
                    IncomeGreen.copy(alpha = 0.16f)
                } else {
                    ExpenseRed.copy(alpha = 0.16f)
                }
                val pillTextColor = if (state.isComparisonPositive) IncomeGreen else ExpenseRed
                val arrow = if (state.isComparisonPositive) "↑" else "↓"

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(pillBg)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$arrow $compText",
                        color = pillTextColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Comparative In vs Out Horizontal Rails
        ComparativeCashFlowRailRow(
            label = "In",
            fraction = state.inRailFraction,
            fillColor = IncomeGreen,
            amountText = state.totalInFormatted
        )
        Spacer(modifier = Modifier.height(10.dp))
        ComparativeCashFlowRailRow(
            label = "Out",
            fraction = state.outRailFraction,
            fillColor = ExpenseRed,
            amountText = state.totalOutFormatted
        )

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = "Net, last six months",
            color = SlateGray,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )

        Spacer(modifier = Modifier.height(12.dp))

        // 6-Month Dual-Color Bar Chart
        SixMonthCashFlowBarChart(
            bars = state.bars,
            selectedIndex = state.selectedBarIndex,
            onSelectIndex = onSelectMonthIndex
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "A period below zero draws downward in red · tap one to inspect",
            color = SlateGray,
            fontSize = 12.sp,
            lineHeight = 16.sp
        )
    }
}

@Composable
private fun ComparativeCashFlowRailRow(
    label: String,
    fraction: Float,
    fillColor: Color,
    amountText: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = SlateGray,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.width(34.dp)
        )

        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
                .padding(horizontal = 8.dp)
        ) {
            val radius = CornerRadius(size.height / 2f, size.height / 2f)
            drawRoundRect(
                color = ProgressRail,
                topLeft = Offset.Zero,
                size = size,
                cornerRadius = radius
            )
            val clamped = fraction.coerceIn(0f, 1f)
            if (clamped > 0f) {
                val fillW = (size.width * clamped).coerceAtLeast(size.height)
                drawRoundRect(
                    color = fillColor,
                    topLeft = Offset.Zero,
                    size = Size(fillW, size.height),
                    cornerRadius = radius
                )
            }
        }

        Text(
            text = amountText,
            color = CrispWhite,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SixMonthCashFlowBarChart(
    bars: List<MonthlyCashFlowBar>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp)
                .pointerInput(bars) {
                    detectTapGestures { offset ->
                        if (bars.isNotEmpty()) {
                            val colWidth = size.width / bars.size.toFloat()
                            val tappedIndex = (offset.x / colWidth).toInt().coerceIn(0, bars.lastIndex)
                            onSelectIndex(tappedIndex)
                        }
                    }
                }
        ) {
            if (bars.isEmpty()) return@Canvas

            val baselineY = size.height / 2f
            val maxHalfHeight = (size.height / 2f) - 6.dp.toPx()
            val maxAbsDelta = bars.maxOfOrNull { abs(it.netDelta) }?.takeIf { it > 0.0 } ?: 1.0
            val columnWidth = size.width / bars.size.toFloat()
            val barWidth = (columnWidth * 0.72f).coerceAtLeast(10.dp.toPx())
            val corner = CornerRadius(4.dp.toPx(), 4.dp.toPx())

            // Subtle zero reference line
            drawLine(
                color = BorderOutline,
                start = Offset(0f, baselineY),
                end = Offset(size.width, baselineY),
                strokeWidth = 1.dp.toPx()
            )

            bars.forEachIndexed { index, bar ->
                val isSelected = index == selectedIndex
                val colLeft = index * columnWidth + (columnWidth - barWidth) / 2f
                val delta = bar.netDelta

                if (abs(delta) < 1e-6) {
                    val tickHeight = 2.dp.toPx()
                    val tickColor = if (isSelected) FocusEmerald else IncomeGreen.copy(alpha = 0.45f)
                    drawRoundRect(
                        color = tickColor,
                        topLeft = Offset(colLeft, baselineY - tickHeight / 2f),
                        size = Size(barWidth, tickHeight),
                        cornerRadius = CornerRadius(tickHeight / 2f, tickHeight / 2f)
                    )
                } else {
                    val ratio = (abs(delta) / maxAbsDelta).toFloat().coerceIn(0f, 1f)
                    val barHeight = (ratio * maxHalfHeight).coerceAtLeast(4.dp.toPx())
                    val isPositive = delta > 0.0
                    val baseColor = if (isPositive) IncomeGreen else ExpenseRed
                    val fillColor = if (isSelected) baseColor else baseColor.copy(alpha = 0.48f)
                    val topY = if (isPositive) baselineY - barHeight else baselineY

                    drawRoundRect(
                        color = fillColor,
                        topLeft = Offset(colLeft, topY),
                        size = Size(barWidth, barHeight),
                        cornerRadius = corner
                    )
                }
            }
        }

        if (bars.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                bars.forEachIndexed { index, bar ->
                    val isSelected = index == selectedIndex
                    Text(
                        text = bar.monthLabel,
                        color = if (isSelected) FocusEmerald else SlateGray,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onSelectIndex(index) }
                            .padding(vertical = 2.dp)
                    )
                }
            }
        }
    }
}

