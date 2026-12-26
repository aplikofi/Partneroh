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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personalvault.domain.engine.StatisticsCalculationEngine
import com.personalvault.ui.components.form.CategoryIconCatalog
import com.personalvault.ui.screens.money.MoneyFormatter
import com.personalvault.ui.screens.money.MoneyIcons
import com.personalvault.ui.screens.money.components.OverviewCardContainer
import com.personalvault.ui.screens.money.transactions.ChangesDirectionFilter
import com.personalvault.ui.theme.BorderOutline
import com.personalvault.ui.theme.CrispWhite
import com.personalvault.ui.theme.ElevatedSteel
import com.personalvault.ui.theme.ElevatedSurface
import com.personalvault.ui.theme.ExpenseRed
import com.personalvault.ui.theme.FocusEmerald
import com.personalvault.ui.theme.IncomeGreen
import com.personalvault.ui.theme.ProgressRail
import com.personalvault.ui.theme.SlateGray
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

@Composable
fun WhenYouSpendCard(
    patterns: StatisticsCalculationEngine.TimeSpendingPatternsResult,
    currency: String,
    modifier: Modifier = Modifier
) {
    OverviewCardContainer(modifier = modifier) {
        Text(
            text = "When you spend",
            color = CrispWhite,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = "Average day, by weekday",
            color = SlateGray,
            fontSize = 13.sp
        )

        Spacer(modifier = Modifier.height(18.dp))

        // 7-Column Weekday Vertical Bars (Sun .. Sat)
        val maxAvg = patterns.weekdayAverages.maxOfOrNull { it.averageSpend }?.takeIf { it > 0.0 } ?: 1.0
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(128.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            patterns.weekdayAverages.forEach { day ->
                val barFraction = if (day.averageSpend > 0.0) {
                    (day.averageSpend / maxAvg).toFloat().coerceIn(0.08f, 1f)
                } else {
                    0.04f
                }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    if (day.isPeak && day.averageSpend > 0.0) {
                        Text(
                            text = MoneyFormatter.formatCurrency(day.averageSpend, currency),
                            color = FocusEmerald,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Clip
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                    } else {
                        Spacer(modifier = Modifier.height(18.dp))
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(barFraction)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (day.isPeak && day.averageSpend > 0.0) {
                                        FocusEmerald
                                    } else {
                                        ElevatedSurface
                                    }
                                )
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = day.shortLabel,
                        color = if (day.isPeak && day.averageSpend > 0.0) CrispWhite else SlateGray,
                        fontSize = 12.sp,
                        fontWeight = if (day.isPeak && day.averageSpend > 0.0) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Time of day section
        Text(
            text = "Time of day",
            color = CrispWhite.copy(alpha = 0.85f),
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.height(10.dp))

        // Multi-segment Horizontal Bar
        val nonZeroSlices = patterns.timeOfDaySlices.filter { it.fraction > 0f }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
                .clip(RoundedCornerShape(100.dp))
                .background(ProgressRail),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (nonZeroSlices.isEmpty()) {
                Box(modifier = Modifier.fillMaxWidth().fillMaxHeight().background(ProgressRail))
            } else {
                nonZeroSlices.forEach { slice ->
                    val segColor = when {
                        slice.isPeak -> FocusEmerald
                        slice.bucket == StatisticsCalculationEngine.TimeOfDayBucket.AFTERNOON -> Color(0xFF2B8075)
                        slice.bucket == StatisticsCalculationEngine.TimeOfDayBucket.MORNING -> Color(0xFF215E57)
                        slice.bucket == StatisticsCalculationEngine.TimeOfDayBucket.EVENING -> Color(0xFF1A4641)
                        else -> Color(0xFF2E9C8E)
                    }
                    Box(
                        modifier = Modifier
                            .weight(slice.fraction.coerceAtLeast(0.02f))
                            .fillMaxHeight()
                            .background(segColor)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 4 Bucket Percentages Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            patterns.timeOfDaySlices.forEach { slice ->
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = slice.bucket.label,
                        color = if (slice.isPeak) FocusEmerald else SlateGray,
                        fontSize = 12.sp,
                        fontWeight = if (slice.isPeak) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "${slice.percentage}%",
                        color = CrispWhite,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Dynamic Timing Insights
        val peakWeekday = patterns.peakWeekday
        val peakTime = patterns.peakTimeBucket
        if (peakWeekday != null && peakWeekday.averageSpend > 0.0) {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "${peakWeekday.fullLabel} is your most expensive day — about ${MoneyFormatter.formatCurrency(peakWeekday.averageSpend, currency)} on average.",
                color = CrispWhite.copy(alpha = 0.88f),
                fontSize = 14.sp,
                lineHeight = 20.sp
            )
        }
        if (peakTime != null && peakTime.percentage > 0) {
            Spacer(modifier = Modifier.height(8.dp))
            val timePhrase = when (peakTime.bucket) {
                StatisticsCalculationEngine.TimeOfDayBucket.MORNING -> "in the morning"
                StatisticsCalculationEngine.TimeOfDayBucket.AFTERNOON -> "in the afternoon"
                StatisticsCalculationEngine.TimeOfDayBucket.EVENING -> "in the evening"
                StatisticsCalculationEngine.TimeOfDayBucket.NIGHT -> "at night"
            }
            Text(
                text = "${peakTime.percentage}% of your spending is $timePhrase.",
                color = CrispWhite.copy(alpha = 0.88f),
                fontSize = 14.sp,
                lineHeight = 20.sp
            )
        }
    }
}

@Composable
fun WhatChangedCard(
    changes: StatisticsCalculationEngine.PeriodChangesResult,
    directionFilter: ChangesDirectionFilter,
    currency: String,
    onToggleDirection: (ChangesDirectionFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    OverviewCardContainer(modifier = modifier) {
        Text(
            text = "What changed",
            color = CrispWhite,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = if (changes.hasComparison) {
                "vs ${changes.priorLabel}"
            } else {
                "Period-over-period comparison is unavailable for All time"
            },
            color = SlateGray,
            fontSize = 13.sp
        )

        if (!changes.hasComparison) {
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Switch to Day, Week, Month, or Year to compare spending against the prior period.",
                color = SlateGray,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
            return@OverviewCardContainer
        }

        if (changes.deltas.isEmpty()) {
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "No expense changes recorded between these two periods.",
                color = SlateGray,
                fontSize = 13.sp
            )
            return@OverviewCardContainer
        }

        Spacer(modifier = Modifier.height(16.dp))

        val visibleDeltas = when (directionFilter) {
            ChangesDirectionFilter.ALL -> changes.deltas
            ChangesDirectionFilter.SPENT_LESS -> changes.deltas.filter { it.deltaAmount < -0.005 }
            ChangesDirectionFilter.SPENT_MORE -> changes.deltas.filter { it.deltaAmount > 0.005 }
        }.take(8)

        val maxAbsDelta = changes.deltas.maxOfOrNull { abs(it.deltaAmount) }?.takeIf { it > 0.0 } ?: 1.0

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (visibleDeltas.isEmpty()) {
                Text(
                    text = "No categories in this filter.",
                    color = SlateGray,
                    fontSize = 13.sp
                )
            } else {
                visibleDeltas.forEach { delta ->
                    val isLess = delta.deltaAmount <= 0.0
                    val barFraction = (abs(delta.deltaAmount) / maxAbsDelta).toFloat().coerceIn(0.03f, 1f)
                    val deltaColor = if (isLess) IncomeGreen else ExpenseRed

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = delta.name,
                            color = CrispWhite,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(0.34f)
                        )

                        // Bidirectional diverging bar around center spine
                        Canvas(
                            modifier = Modifier
                                .weight(0.38f)
                                .height(18.dp)
                                .padding(horizontal = 6.dp)
                        ) {
                            val centerX = size.width / 2f
                            drawLine(
                                color = BorderOutline,
                                start = Offset(centerX, 0f),
                                end = Offset(centerX, size.height),
                                strokeWidth = 1.dp.toPx()
                            )
                            val halfW = (size.width / 2f) - 2.dp.toPx()
                            val barW = (halfW * barFraction).coerceAtLeast(2.dp.toPx())
                            val barTop = 2.dp.toPx()
                            val barH = size.height - 4.dp.toPx()
                            val topLeftX = if (isLess) centerX - barW else centerX
                            drawRoundRect(
                                color = deltaColor,
                                topLeft = Offset(topLeftX, barTop),
                                size = Size(barW, barH),
                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                            )
                        }

                        Text(
                            text = MoneyFormatter.formatSignedDelta(delta.deltaAmount, currency),
                            color = deltaColor,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(0.28f)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Interactive directional filters: ◂ Spent less | Spent more ▸
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val lessSelected = directionFilter == ChangesDirectionFilter.SPENT_LESS
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (lessSelected) IncomeGreen.copy(alpha = 0.14f) else Color.Transparent)
                    .clickable { onToggleDirection(ChangesDirectionFilter.SPENT_LESS) }
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "◂  Spent less",
                    color = IncomeGreen,
                    fontSize = 12.sp,
                    fontWeight = if (lessSelected) FontWeight.Bold else FontWeight.SemiBold
                )
            }

            val moreSelected = directionFilter == ChangesDirectionFilter.SPENT_MORE
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (moreSelected) ExpenseRed.copy(alpha = 0.14f) else Color.Transparent)
                    .clickable { onToggleDirection(ChangesDirectionFilter.SPENT_MORE) }
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "Spent more  ▸",
                    color = ExpenseRed,
                    fontSize = 12.sp,
                    fontWeight = if (moreSelected) FontWeight.Bold else FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Summary Row: Total change | New categories
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Total change",
                    color = SlateGray,
                    fontSize = 13.sp
                )
                Spacer(modifier = Modifier.height(3.dp))
                val deltaStr = MoneyFormatter.formatSignedDelta(changes.totalDeltaAmount, currency)
                val pctStr = changes.totalDeltaPercent?.let { pct ->
                    val sign = if (pct > 0) "+" else if (pct < 0) "−" else ""
                    " · $sign${abs(pct)}%"
                } ?: ""
                Text(
                    text = "$deltaStr$pctStr",
                    color = if (changes.totalDeltaAmount <= 0.0) IncomeGreen else ExpenseRed,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            if (changes.newCategoryNames.isNotEmpty()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "New",
                        color = SlateGray,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = changes.newCategoryNames.take(2).joinToString(", "),
                        color = CrispWhite,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        val absDeltaFormatted = MoneyFormatter.formatCurrency(abs(changes.totalDeltaAmount), currency)
        val topMoverSuffix = changes.topMoverName?.let { ", mostly $it." } ?: "."
        val changeSentence = when {
            changes.totalDeltaAmount < -0.5 ->
                "Spending is down $absDeltaFormatted on last period$topMoverSuffix"
            changes.totalDeltaAmount > 0.5 ->
                "Spending is up $absDeltaFormatted on last period$topMoverSuffix"
            else ->
                "Spending matched the prior period closely."
        }
        Text(
            text = changeSentence,
            color = CrispWhite.copy(alpha = 0.88f),
            fontSize = 14.sp,
            lineHeight = 20.sp
        )
    }
}

@Composable
fun ExpensePatternsCard(
    patterns: StatisticsCalculationEngine.ExpensePatternsResult,
    currency: String,
    onEditExpense: (accountId: Long, transactionId: Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val shortDateFormatter = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)

    OverviewCardContainer(modifier = modifier) {
        Text(
            text = "Patterns",
            color = CrispWhite,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(2.dp))
        val expenseWord = if (patterns.expenseCount == 1) "expense" else "expenses"
        Text(
            text = "${patterns.expenseCount} $expenseWord this period",
            color = SlateGray,
            fontSize = 13.sp
        )

        if (patterns.expenseCount == 0) {
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Record expenses to uncover frequency and ticket-size patterns.",
                color = SlateGray,
                fontSize = 13.sp
            )
            return@OverviewCardContainer
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 3-Column Metrics Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(0.95f)) {
                Text(
                    text = "Average entry",
                    color = SlateGray,
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = MoneyFormatter.formatCurrency(patterns.averageEntry, currency),
                    color = CrispWhite,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Column(modifier = Modifier.weight(1.05f)) {
                Text(
                    text = "Under ${MoneyFormatter.formatCurrency(patterns.smallExpenseThreshold, currency)}",
                    color = SlateGray,
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${patterns.smallExpenseCount} · ${MoneyFormatter.formatCurrency(patterns.smallExpenseTotal, currency)}",
                    color = CrispWhite,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${patterns.smallExpensePercentOfSpend}% of spend",
                    color = SlateGray,
                    fontSize = 12.sp
                )
            }

            Column(modifier = Modifier.weight(1.1f)) {
                Text(
                    text = "Most frequent",
                    color = SlateGray,
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                val freq = patterns.mostFrequent
                if (freq != null) {
                    Text(
                        text = "${freq.title} ×${freq.count}",
                        color = CrispWhite,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${MoneyFormatter.formatCurrency(freq.totalAmount, currency)} · avg ${MoneyFormatter.formatCurrency(freq.averageAmount, currency)}",
                        color = SlateGray,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    Text(
                        text = "—",
                        color = CrispWhite,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        if (patterns.largestExpenses.isNotEmpty()) {
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = "LARGEST",
                color = SlateGray,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(10.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF1A1C24))
                    .border(1.dp, BorderOutline, RoundedCornerShape(14.dp))
            ) {
                patterns.largestExpenses.forEachIndexed { index, entry ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onEditExpense(entry.accountId, entry.transactionId) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(ElevatedSteel),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = CategoryIconCatalog.resolveIcon(entry.iconName),
                                contentDescription = entry.categoryName,
                                tint = SlateGray,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.title,
                                color = CrispWhite,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${entry.categoryName} · ${entry.date.format(shortDateFormatter)} · ${entry.accountName}",
                                color = SlateGray,
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Text(
                            text = MoneyFormatter.formatSignedDelta(-entry.amount, entry.currency),
                            color = CrispWhite,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Edit transaction",
                            tint = SlateGray,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    if (index < patterns.largestExpenses.lastIndex) {
                        HorizontalDivider(color = BorderOutline.copy(alpha = 0.7f))
                    }
                }
            }
        }
    }
}

@Composable
fun FlowByAccountCard(
    accountFlows: StatisticsCalculationEngine.AccountFlowsResult,
    currency: String,
    onAccountClick: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    OverviewCardContainer(modifier = modifier) {
        Text(
            text = "Flow by account",
            color = CrispWhite,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = "In and out, in each account’s own currency",
            color = SlateGray,
            fontSize = 13.sp
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (accountFlows.accounts.isEmpty()) {
            Text(
                text = "No settled account inflows or outflows in this period.",
                color = SlateGray,
                fontSize = 13.sp
            )
            return@OverviewCardContainer
        }

        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            accountFlows.accounts.forEach { acct ->
                val acctColor = Color(acct.colorArgb)
                val totalFlow = (acct.inAmount + acct.outAmount).coerceAtLeast(0.001)
                val inFraction = (acct.inAmount / totalFlow).toFloat().coerceIn(0f, 1f)
                val outFraction = (acct.outAmount / totalFlow).toFloat().coerceIn(0f, 1f)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onAccountClick(acct.accountId) }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(acctColor.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = MoneyIcons.resolveAccountIcon(acct.iconKey, acct.accountType),
                            contentDescription = acct.accountName,
                            tint = acctColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = acct.accountName,
                                color = CrispWhite,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = MoneyFormatter.formatSignedDelta(acct.netDelta, acct.currency),
                                color = if (acct.netDelta >= 0.0) IncomeGreen else ExpenseRed,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        // Dual-ratio horizontal inflow (green) + outflow (red) bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(100.dp))
                                .background(ProgressRail),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            if (inFraction > 0f) {
                                Box(
                                    modifier = Modifier
                                        .weight(inFraction)
                                        .fillMaxHeight()
                                        .background(IncomeGreen)
                                )
                            }
                            if (outFraction > 0f) {
                                Box(
                                    modifier = Modifier
                                        .weight(outFraction)
                                        .fillMaxHeight()
                                        .background(ExpenseRed)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${acct.typeLabel} · ${acct.currency}",
                                color = SlateGray,
                                fontSize = 12.sp
                            )
                            Text(
                                text = "in ${MoneyFormatter.formatCurrency(acct.inAmount, acct.currency)} · " +
                                    "out ${MoneyFormatter.formatCurrency(acct.outAmount, acct.currency)}",
                                color = SlateGray,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }

        if (accountFlows.transferCount > 0) {
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = MoneyIcons.SwapHoriz,
                    contentDescription = "Transfers",
                    tint = SlateGray,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                val transferWord = if (accountFlows.transferCount == 1) "transfer" else "transfers"
                Text(
                    text = "${accountFlows.transferCount} $transferWord moved ${MoneyFormatter.formatCurrency(accountFlows.totalTransferred, currency)} between your accounts — not counted as income or spending.",
                    color = SlateGray,
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
            }
        }
    }
}

