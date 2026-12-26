package com.personalvault.ui.screens.money.statistics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personalvault.data.local.model.TransactionType
import com.personalvault.domain.engine.StatisticsCalculationEngine
import com.personalvault.ui.screens.money.MoneyFormatter
import com.personalvault.ui.screens.money.components.OverviewCardContainer
import com.personalvault.ui.theme.BorderOutline
import com.personalvault.ui.theme.CrispWhite
import com.personalvault.ui.theme.ElevatedSteel
import com.personalvault.ui.theme.ElevatedSurface
import com.personalvault.ui.theme.ProgressRail
import com.personalvault.ui.theme.SlateGraphite
import com.personalvault.ui.theme.SlateGray
import java.time.LocalDate

@Composable
fun WhereItWentCard(
    breakdown: StatisticsCalculationEngine.CategoryBreakdownResult,
    activeMode: TransactionType,
    currency: String,
    onSelectMode: (TransactionType) -> Unit,
    onCategoryClick: (Long?) -> Unit,
    modifier: Modifier = Modifier
) {
    OverviewCardContainer(modifier = modifier) {
        // Title + Expenses / Income segmented pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Where it went",
                color = CrispWhite,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF1D1F27))
                    .border(1.dp, BorderOutline, RoundedCornerShape(12.dp))
                    .padding(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(
                    TransactionType.EXPENSE to "Expenses",
                    TransactionType.INCOME to "Income"
                ).forEach { (mode, label) ->
                    val selected = activeMode == mode
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (selected) ElevatedSurface else Color.Transparent)
                            .clickable { onSelectMode(mode) }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (selected) CrispWhite else SlateGray,
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Concentric Double-Ring Donut
        Box(
            modifier = Modifier
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier.size(204.dp),
                contentAlignment = Alignment.Center
            ) {
                DoubleRingDonutCanvas(
                    slices = breakdown.slices,
                    modifier = Modifier.matchParentSize()
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (activeMode == TransactionType.INCOME) "Earned" else "Spent",
                        color = SlateGray,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = MoneyFormatter.formatCurrency(breakdown.totalAmount, currency),
                        color = CrispWhite,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    val catWord = if (breakdown.categoryCount == 1) "category" else "categories"
                    Text(
                        text = "${breakdown.categoryCount} $catWord",
                        color = SlateGray,
                        fontSize = 12.sp
                    )
                }
            }
        }

        if (breakdown.slices.isEmpty()) {
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = if (activeMode == TransactionType.INCOME) {
                    "No settled income in this period."
                } else {
                    "No settled expenses in this period."
                },
                color = SlateGray,
                fontSize = 13.sp,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
            return@OverviewCardContainer
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Interactive Category Breakdown Rows
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            breakdown.slices.forEach { slice ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onCategoryClick(slice.categoryId) }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color(slice.colorHex))
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = slice.name,
                        color = CrispWhite,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(
                        modifier = Modifier
                            .width(52.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(100.dp))
                            .background(ProgressRail)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(slice.fraction.coerceIn(0.04f, 1f))
                                .height(4.dp)
                                .clip(RoundedCornerShape(100.dp))
                                .background(Color(slice.colorHex))
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = MoneyFormatter.formatCurrency(slice.amount, currency),
                        color = CrispWhite,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "${slice.percentage}%",
                        color = SlateGray,
                        fontSize = 13.sp,
                        textAlign = TextAlign.End,
                        modifier = Modifier.width(34.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Tap a category to open it",
            color = SlateGray,
            fontSize = 13.sp
        )
    }
}

@Composable
private fun DoubleRingDonutCanvas(
    slices: List<StatisticsCalculationEngine.CategorySlice>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val outerStroke = 14.dp.toPx()
        val innerStroke = 14.dp.toPx()
        val ringGap = 5.dp.toPx()

        val outerInset = outerStroke / 2f
        val outerSize = Size(size.width - outerStroke, size.height - outerStroke)

        val innerRadiusOffset = outerStroke + ringGap + innerStroke / 2f
        val innerSize = Size(size.width - innerRadiusOffset * 2f, size.height - innerRadiusOffset * 2f)

        if (slices.isEmpty()) {
            drawArc(
                color = ElevatedSteel,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(outerInset, outerInset),
                size = outerSize,
                style = Stroke(width = outerStroke)
            )
            drawArc(
                color = ElevatedSteel.copy(alpha = 0.7f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(innerRadiusOffset, innerRadiusOffset),
                size = innerSize,
                style = Stroke(width = innerStroke)
            )
            return@Canvas
        }

        val gapDegrees = if (slices.size > 1) 3.0f else 0f
        var startAngle = -90f
        slices.forEach { slice ->
            val rawSweep = slice.fraction * 360f
            val sweep = (rawSweep - gapDegrees).coerceAtLeast(2.5f)
            val sliceColor = Color(slice.colorHex)

            drawArc(
                color = sliceColor,
                startAngle = startAngle + gapDegrees / 2f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = Offset(outerInset, outerInset),
                size = outerSize,
                style = Stroke(width = outerStroke, cap = StrokeCap.Butt)
            )
            drawArc(
                color = sliceColor.copy(alpha = 0.88f),
                startAngle = startAngle + gapDegrees / 2f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = Offset(innerRadiusOffset, innerRadiusOffset),
                size = innerSize,
                style = Stroke(width = innerStroke, cap = StrokeCap.Butt)
            )
            startAngle += rawSweep
        }
    }
}

private val HEATMAP_COLORS = listOf(
    Color(0xFF23252F), // Tier 0: No spend
    Color(0xFF422227), // Tier 1: Low
    Color(0xFF763239), // Tier 2: Moderate
    Color(0xFFB34C54), // Tier 3: High
    Color(0xFFFF6B6E)  // Tier 4: Peak
)

@Composable
fun SpendingRhythmCard(
    rhythm: StatisticsCalculationEngine.SpendingRhythmResult,
    onDayClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    OverviewCardContainer(modifier = modifier) {
        Text(
            text = "Spending rhythm",
            color = CrispWhite,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = "Darker days cost more · tap a day to open it",
            color = SlateGray,
            fontSize = 13.sp
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Day-of-week header (Sunday .. Saturday)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("S", "M", "T", "W", "T", "F", "S").forEach { dayChar ->
                Text(
                    text = dayChar,
                    color = SlateGray,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 7-column Calendar Matrix
        val rows = rhythm.cells.chunked(7)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            rows.forEach { week ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    week.forEach { cell ->
                        if (cell.dayOfMonth == null || cell.date == null) {
                            Spacer(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                            )
                        } else {
                            val tier = cell.intensityTier.coerceIn(0, 4)
                            val fillColor = if (tier == 0 && !cell.isInPeriod) {
                                Color(0xFF1B1D26)
                            } else {
                                HEATMAP_COLORS[tier]
                            }
                            val numColor = when {
                                tier == 4 -> Color(0xFF180C0E)
                                tier >= 1 -> CrispWhite
                                else -> SlateGray
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(fillColor)
                                    .clickable { onDayClick(cell.date) }
                                    .padding(end = 6.dp, bottom = 5.dp),
                                contentAlignment = Alignment.BottomEnd
                            ) {
                                Text(
                                    text = cell.dayOfMonth.toString(),
                                    color = numColor,
                                    fontSize = 12.sp,
                                    fontWeight = if (tier >= 2) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Footer: No-spend days + Less ... More Legend
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "No-spend days: ${rhythm.noSpendDays}",
                color = SlateGray,
                fontSize = 13.sp
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Less",
                    color = SlateGray,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(end = 2.dp)
                )
                (1..4).forEach { tier ->
                    Box(
                        modifier = Modifier
                            .size(11.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(HEATMAP_COLORS[tier])
                    )
                }
                Text(
                    text = "More",
                    color = SlateGray,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(start = 2.dp)
                )
            }
        }
    }
}

