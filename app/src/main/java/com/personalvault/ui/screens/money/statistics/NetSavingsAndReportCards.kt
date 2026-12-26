package com.personalvault.ui.screens.money.statistics

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personalvault.domain.engine.StatisticsCalculationEngine
import com.personalvault.ui.screens.money.MoneyFormatter
import com.personalvault.ui.screens.money.components.OverviewCardContainer
import com.personalvault.ui.screens.money.transactions.StatisticsUiState
import com.personalvault.ui.security.BiometricLockManager
import com.personalvault.ui.theme.BorderOutline
import com.personalvault.ui.theme.CrispWhite
import com.personalvault.ui.theme.DeepObsidian
import com.personalvault.ui.theme.ElevatedSteel
import com.personalvault.ui.theme.ExpenseRed
import com.personalvault.ui.theme.FocusEmerald
import com.personalvault.ui.theme.IncomeGreen
import com.personalvault.ui.theme.OnPrimaryMint
import com.personalvault.ui.theme.ProgressRail
import com.personalvault.ui.theme.SlateGraphite
import com.personalvault.ui.theme.SlateGray
import kotlin.math.abs

@Composable
fun NetSavingsCard(
    summary: StatisticsCalculationEngine.NetSavingsSummary,
    currency: String,
    modifier: Modifier = Modifier
) {
    OverviewCardContainer(modifier = modifier) {
        // Header Row: NET + comparison pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "NET",
                color = SlateGray,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.sp
            )

            val vsPct = summary.vsPriorPercent
            val vsLabel = summary.vsPriorLabel
            if (vsPct != null && vsLabel != null) {
                val isPositiveDelta = vsPct >= 0
                val pillBg = if (isPositiveDelta) Color(0xFF142E24) else Color(0xFF331B1E)
                val pillFg = if (isPositiveDelta) IncomeGreen else ExpenseRed
                val arrow = if (isPositiveDelta) "↑" else "↓"
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(100.dp))
                        .background(pillBg)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "$arrow ${abs(vsPct)}% vs $vsLabel",
                        color = pillFg,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Hero Net Row + Running Sparkline
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = MoneyFormatter.formatSignedDelta(summary.netAmount, currency),
                    color = if (summary.netAmount >= 0.0) IncomeGreen else ExpenseRed,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "of ${MoneyFormatter.formatCurrency(summary.totalIncome, currency)} earned",
                    color = SlateGray,
                    fontSize = 14.sp
                )
            }

            if (summary.sparklineValues.size >= 2) {
                NetSparklineCanvas(
                    values = summary.sparklineValues,
                    modifier = Modifier
                        .width(120.dp)
                        .height(48.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Metrics Strip: Income | Expenses | Savings rate ring
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Income",
                    color = SlateGray,
                    fontSize = 13.sp
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = MoneyFormatter.formatCurrency(summary.totalIncome, currency),
                    color = CrispWhite,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${summary.incomeCount} ${if (summary.incomeCount == 1) "entry" else "entries"}",
                    color = SlateGray,
                    fontSize = 12.sp
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Expenses",
                    color = SlateGray,
                    fontSize = 13.sp
                )
                Spacer(modifier = Modifier.height(3.dp))
                val expenseFormatted = if (summary.totalExpense > 0.0) {
                    "−${MoneyFormatter.formatCurrency(summary.totalExpense, currency)}"
                } else {
                    MoneyFormatter.formatCurrency(0.0, currency)
                }
                Text(
                    text = expenseFormatted,
                    color = CrispWhite,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${summary.expenseCount} ${if (summary.expenseCount == 1) "entry" else "entries"}",
                    color = SlateGray,
                    fontSize = 12.sp
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                SavingsRateRing(
                    percent = summary.savingsRatePercent,
                    modifier = Modifier.size(52.dp)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Savings rate",
                    color = SlateGray,
                    fontSize = 12.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Dynamic Insight Prose
        val largestCatPart = if (summary.largestExpenseCategoryName != null && summary.totalExpense > 0.0) {
            " ${summary.largestExpenseCategoryName} was the largest cost, ${summary.largestExpenseCategorySharePercent}% of spending."
        } else {
            ""
        }
        val leadPart = when {
            summary.totalIncome > 0.0 && summary.netAmount >= 0.0 ->
                "You kept ${summary.savingsRatePercent}% of what you earned."
            summary.totalIncome > 0.0 ->
                "Spending exceeded income by ${MoneyFormatter.formatCurrency(abs(summary.netAmount), currency)}."
            summary.totalExpense > 0.0 ->
                "No income recorded this period."
            else ->
                "No settled income or expenses yet."
        }

        Text(
            text = "$leadPart$largestCatPart",
            color = CrispWhite.copy(alpha = 0.88f),
            fontSize = 14.sp,
            lineHeight = 20.sp
        )
    }
}

@Composable
private fun NetSparklineCanvas(
    values: List<Double>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (values.size < 2) return@Canvas
        val minVal = values.minOrNull() ?: 0.0
        val maxVal = values.maxOrNull() ?: 0.0
        val range = (maxVal - minVal).takeIf { it > 0.001 } ?: 1.0
        val topPad = 4.dp.toPx()
        val bottomPad = 4.dp.toPx()
        val usableHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)
        val stepX = size.width / (values.size - 1).coerceAtLeast(1)

        val linePath = Path()
        val fillPath = Path()

        values.forEachIndexed { idx, value ->
            val x = idx * stepX
            val normalized = ((value - minVal) / range).toFloat().coerceIn(0f, 1f)
            val y = topPad + usableHeight * (1f - normalized)
            if (idx == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }
        fillPath.lineTo((values.size - 1) * stepX, size.height)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    FocusEmerald.copy(alpha = 0.28f),
                    FocusEmerald.copy(alpha = 0.04f)
                )
            )
        )
        drawPath(
            path = linePath,
            color = FocusEmerald,
            style = Stroke(
                width = 2.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

@Composable
private fun SavingsRateRing(
    percent: Int,
    modifier: Modifier = Modifier
) {
    val clamped = percent.coerceIn(0, 100)
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val strokeWidth = 4.5.dp.toPx()
            val inset = strokeWidth / 2f
            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
            drawArc(
                color = ElevatedSteel,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokeWidth)
            )
            if (clamped > 0) {
                drawArc(
                    color = FocusEmerald,
                    startAngle = -90f,
                    sweepAngle = 360f * (clamped / 100f),
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }
        }
        Text(
            text = "$clamped%",
            color = CrispWhite,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun PeriodReportBannerCard(
    periodLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SlateGraphite)
            .border(1.dp, BorderOutline, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(ElevatedSteel),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(18.dp)) {
                val stroke = 1.6.dp.toPx()
                drawRoundRect(
                    color = SlateGray,
                    topLeft = Offset(stroke / 2f, stroke / 2f),
                    size = Size(size.width - stroke, size.height - stroke),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                    style = Stroke(width = stroke)
                )
                val barW = 1.8.dp.toPx()
                drawLine(
                    color = SlateGray,
                    start = Offset(size.width * 0.30f, size.height * 0.42f),
                    end = Offset(size.width * 0.30f, size.height * 0.72f),
                    strokeWidth = barW,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = FocusEmerald,
                    start = Offset(size.width * 0.50f, size.height * 0.28f),
                    end = Offset(size.width * 0.50f, size.height * 0.72f),
                    strokeWidth = barW,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = SlateGray,
                    start = Offset(size.width * 0.70f, size.height * 0.50f),
                    end = Offset(size.width * 0.70f, size.height * 0.72f),
                    strokeWidth = barW,
                    cap = StrokeCap.Round
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Your $periodLabel report",
                color = CrispWhite,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "A few cards to look back on, or share.",
                color = SlateGray,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = "Open report",
            tint = SlateGray,
            modifier = Modifier.size(20.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeriodReportBottomSheet(
    state: StatisticsUiState,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val currency = state.primaryCurrency

    val summaryText = buildReportShareText(state)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DeepObsidian,
        contentColor = CrispWhite,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Your ${state.periodLabel} report",
                        color = CrispWhite,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Highlights computed from your settled ledger",
                        color = SlateGray,
                        fontSize = 13.sp
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = SlateGray
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ReportHighlightCard(
                    eyebrow = "NET & SAVINGS",
                    headline = MoneyFormatter.formatSignedDelta(state.netSummary.netAmount, currency),
                    headlineColor = if (state.netSummary.netAmount >= 0) IncomeGreen else ExpenseRed,
                    detail = "Income ${MoneyFormatter.formatCurrency(state.netSummary.totalIncome, currency)} · " +
                        "Expenses ${MoneyFormatter.formatCurrency(state.netSummary.totalExpense, currency)} · " +
                        "${state.netSummary.savingsRatePercent}% savings rate"
                )

                val topSlice = state.categoryBreakdown.slices.firstOrNull()
                if (topSlice != null) {
                    ReportHighlightCard(
                        eyebrow = "TOP CATEGORY",
                        headline = "${topSlice.name} (${topSlice.percentage}%)",
                        headlineColor = CrispWhite,
                        detail = "${MoneyFormatter.formatCurrency(topSlice.amount, currency)} across ${state.categoryBreakdown.categoryCount} categories"
                    )
                }

                if (state.cashFlow.highestSpendDate != null) {
                    ReportHighlightCard(
                        eyebrow = "PEAK SPENDING DAY",
                        headline = MoneyFormatter.formatCurrency(state.cashFlow.highestSpendAmount, currency),
                        headlineColor = ExpenseRed,
                        detail = "${state.cashFlow.highestSpendDate} accounted for ${state.cashFlow.highestSpendSharePercent}% of period spending · Daily avg ${MoneyFormatter.formatCurrency(state.cashFlow.dailyAverageSpend, currency)}"
                    )
                }

                val peakDay = state.timePatterns.peakWeekday
                val peakSlot = state.timePatterns.peakTimeBucket
                if (peakDay != null || peakSlot != null) {
                    val dayText = peakDay?.let {
                        "${it.fullLabel} (${MoneyFormatter.formatCurrency(it.averageSpend, currency)} avg)"
                    } ?: ""
                    val slotText = peakSlot?.let {
                        "${it.percentage}% ${it.bucket.label.lowercase()}"
                    } ?: ""
                    ReportHighlightCard(
                        eyebrow = "TIMING HABITS",
                        headline = listOf(dayText, slotText).filter { it.isNotEmpty() }.joinToString(" · "),
                        headlineColor = FocusEmerald,
                        detail = "No-spend days this month: ${state.spendingRhythm.noSpendDays}"
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = BorderOutline)
            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        clipboardManager.setText(AnnotatedString(summaryText))
                        Toast.makeText(context, "Report summary copied", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, BorderOutline)
                ) {
                    Text("Copy summary", color = CrispWhite, fontWeight = FontWeight.SemiBold)
                }

                Button(
                    onClick = {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "${state.periodLabel} Financial Report")
                            putExtra(Intent.EXTRA_TEXT, summaryText)
                        }
                        BiometricLockManager.suppressNextRelock()
                        runCatching {
                            context.startActivity(Intent.createChooser(sendIntent, "Share report"))
                        }
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FocusEmerald,
                        contentColor = OnPrimaryMint
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ReportHighlightCard(
    eyebrow: String,
    headline: String,
    headlineColor: Color,
    detail: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(SlateGraphite)
            .border(1.dp, BorderOutline, RoundedCornerShape(14.dp))
            .padding(14.dp)
    ) {
        Text(
            text = eyebrow,
            color = SlateGray,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = headline,
            color = headlineColor,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = detail,
            color = SlateGray,
            fontSize = 13.sp,
            lineHeight = 18.sp
        )
    }
}

private fun buildReportShareText(state: StatisticsUiState): String {
    val c = state.primaryCurrency
    val lines = mutableListOf(
        "Personal Vault — ${state.periodLabel} Report",
        "Net: ${MoneyFormatter.formatSignedDelta(state.netSummary.netAmount, c)} (${state.netSummary.savingsRatePercent}% savings rate)",
        "Income: ${MoneyFormatter.formatCurrency(state.netSummary.totalIncome, c)} (${state.netSummary.incomeCount} entries)",
        "Expenses: ${MoneyFormatter.formatCurrency(state.netSummary.totalExpense, c)} (${state.netSummary.expenseCount} entries)"
    )
    state.netSummary.largestExpenseCategoryName?.let { cat ->
        lines.add("Top spend category: $cat (${state.netSummary.largestExpenseCategorySharePercent}%)")
    }
    state.cashFlow.highestSpendDate?.let { date ->
        lines.add("Peak spend day: $date (${MoneyFormatter.formatCurrency(state.cashFlow.highestSpendAmount, c)})")
    }
    lines.add("No-spend days: ${state.spendingRhythm.noSpendDays}")
    return lines.joinToString("\n")
}

