package com.personalvault.ui.screens.money.statistics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personalvault.domain.engine.StatisticsCalculationEngine
import com.personalvault.ui.screens.money.MoneyFormatter
import com.personalvault.ui.screens.money.components.OverviewCardContainer
import com.personalvault.ui.theme.BorderOutline
import com.personalvault.ui.theme.CrispWhite
import com.personalvault.ui.theme.ExpenseRed
import com.personalvault.ui.theme.FocusEmerald
import com.personalvault.ui.theme.IncomeGreen
import com.personalvault.ui.theme.SlateGray
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun StatisticsCashFlowCard(
    cashFlow: StatisticsCalculationEngine.CashFlowAnalytics,
    currency: String,
    modifier: Modifier = Modifier
) {
    val shortDateFormatter = DateTimeFormatter.ofPattern("EEE d MMM", Locale.ENGLISH)

    OverviewCardContainer(modifier = modifier) {
        Text(
            text = "Cash flow",
            color = CrispWhite,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = "Running net above, spending below",
            color = SlateGray,
            fontSize = 13.sp
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (cashFlow.buckets.isNotEmpty()) {
            CashFlowDualCanvas(
                buckets = cashFlow.buckets,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Evenly aligned X-axis ticks measured using actual label widths
            val density = LocalDensity.current
            val horizontalInsetPx = with(density) { 8.dp.toPx() }
            val totalBuckets = (cashFlow.buckets.size - 1).coerceAtLeast(1)
            Layout(
                content = {
                    cashFlow.axisLabels.forEach { (_, text) ->
                        Text(
                            text = text,
                            color = SlateGray,
                            fontSize = 11.sp,
                            maxLines = 1
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { measurables, constraints ->
                val looseConstraints = constraints.copy(minWidth = 0, minHeight = 0)
                val placeables = measurables.map { it.measure(looseConstraints) }
                val height = placeables.maxOfOrNull { it.height } ?: 0
                val width = constraints.maxWidth
                val usableWidth = (width - horizontalInsetPx * 2f).coerceAtLeast(1f)
                layout(width, height) {
                    placeables.forEachIndexed { i, placeable ->
                        val idx = cashFlow.axisLabels[i].first
                        val maxLeft = (width - placeable.width).coerceAtLeast(0).toFloat()
                        val rawLeft = when {
                            idx == 0 -> 0f
                            idx == totalBuckets -> maxLeft
                            else -> {
                                val frac = idx.toFloat() / totalBuckets.toFloat()
                                val centerX = horizontalInsetPx + frac * usableWidth
                                centerX - placeable.width / 2f
                            }
                        }
                        placeable.placeRelative(rawLeft.coerceIn(0f, maxLeft).roundToInt(), 0)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Daily average",
                    color = SlateGray,
                    fontSize = 13.sp
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = MoneyFormatter.formatCurrency(cashFlow.dailyAverageSpend, currency),
                    color = CrispWhite,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Highest day",
                    color = SlateGray,
                    fontSize = 13.sp
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = MoneyFormatter.formatCurrency(cashFlow.highestSpendAmount, currency),
                    color = CrispWhite,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                cashFlow.highestSpendDate?.let { date ->
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = date.format(shortDateFormatter),
                        color = SlateGray,
                        fontSize = 12.sp
                    )
                }
            }

            Column(modifier = Modifier.weight(0.85f)) {
                Text(
                    text = "Income days",
                    color = SlateGray,
                    fontSize = 13.sp
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = cashFlow.incomeDaysCount.toString(),
                    color = CrispWhite,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        val highestDate = cashFlow.highestSpendDate
        if (highestDate != null && cashFlow.highestSpendAmount > 0.0) {
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "${highestDate.format(shortDateFormatter)} alone was ${cashFlow.highestSpendSharePercent}% of spending.",
                color = CrispWhite.copy(alpha = 0.88f),
                fontSize = 14.sp,
                lineHeight = 20.sp
            )
        }
    }
}

@Composable
private fun CashFlowDualCanvas(
    buckets: List<StatisticsCalculationEngine.CashFlowDayBucket>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (buckets.isEmpty()) return@Canvas

        val count = buckets.size
        val topSectionHeight = size.height * 0.46f
        val dotY = size.height * 0.54f
        val barTopY = size.height * 0.60f
        val barBottomY = size.height * 0.98f
        val barMaxHeight = (barBottomY - barTopY).coerceAtLeast(1f)

        val nets = buckets.map { it.cumulativeNet }
        val minNet = nets.minOrNull() ?: 0.0
        val maxNet = nets.maxOrNull() ?: 0.0
        val netRange = (maxNet - minNet).takeIf { it > 0.001 } ?: 1.0

        val netLinePath = Path()
        val netFillPath = Path()
        val horizontalInset = 8.dp.toPx()
        val chartWidth = (size.width - horizontalInset * 2f).coerceAtLeast(1f)
        val stepX = if (count > 1) chartWidth / (count - 1).toFloat() else 0f

        buckets.forEachIndexed { idx, bucket ->
            val x = horizontalInset + idx * stepX
            val normalizedNet = ((bucket.cumulativeNet - minNet) / netRange).toFloat().coerceIn(0f, 1f)
            val y = 6.dp.toPx() + (topSectionHeight - 10.dp.toPx()) * (1f - normalizedNet)
            if (idx == 0) {
                netLinePath.moveTo(x, y)
                netFillPath.moveTo(x, topSectionHeight)
                netFillPath.lineTo(x, y)
            } else {
                netLinePath.lineTo(x, y)
                netFillPath.lineTo(x, y)
            }
        }
        val lastX = horizontalInset + (count - 1) * stepX
        netFillPath.lineTo(lastX, topSectionHeight)
        netFillPath.close()

        drawPath(
            path = netFillPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    FocusEmerald.copy(alpha = 0.24f),
                    FocusEmerald.copy(alpha = 0.05f)
                ),
                startY = 0f,
                endY = topSectionHeight
            )
        )
        drawPath(
            path = netLinePath,
            color = FocusEmerald,
            style = Stroke(
                width = 2.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        // Subtle baseline below running net area
        drawLine(
            color = BorderOutline.copy(alpha = 0.7f),
            start = Offset(horizontalInset, topSectionHeight),
            end = Offset(size.width - horizontalInset, topSectionHeight),
            strokeWidth = 1.dp.toPx()
        )

        // Baseline for bottom daily spending bars
        drawLine(
            color = BorderOutline,
            start = Offset(horizontalInset, barBottomY),
            end = Offset(size.width - horizontalInset, barBottomY),
            strokeWidth = 1.dp.toPx()
        )

        val maxExpense = buckets.maxOfOrNull { it.dailyExpense }?.takeIf { it > 0.0 } ?: 1.0
        val barWidth = (chartWidth / count.coerceAtLeast(1) * 0.58f).coerceIn(4.dp.toPx(), 14.dp.toPx())
        val dotRadius = 3.dp.toPx()

        buckets.forEachIndexed { idx, bucket ->
            val centerX = horizontalInset + idx * stepX
            if (bucket.hasIncome) {
                drawCircle(
                    color = IncomeGreen,
                    radius = dotRadius,
                    center = Offset(centerX, dotY)
                )
            }
            if (bucket.dailyExpense > 0.0) {
                val frac = (bucket.dailyExpense / maxExpense).toFloat().coerceIn(0.06f, 1f)
                val barHeight = barMaxHeight * frac
                drawRoundRect(
                    color = ExpenseRed.copy(alpha = 0.72f),
                    topLeft = Offset(centerX - barWidth / 2f, barBottomY - barHeight),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )
            }
        }
    }
}

@Composable
fun IncomeToSpendingCard(
    flow: StatisticsCalculationEngine.IncomeToSpendingFlow,
    currency: String,
    modifier: Modifier = Modifier
) {
    OverviewCardContainer(modifier = modifier) {
        Text(
            text = "Income to spending",
            color = CrispWhite,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(2.dp))

        val subtitle = when {
            flow.totalIncome > 0.0 -> "Where ${MoneyFormatter.formatCurrency(flow.totalIncome, currency)} of income went."
            flow.totalExpense > 0.0 -> "Spending of ${MoneyFormatter.formatCurrency(flow.totalExpense, currency)} with no recorded income."
            else -> "No income or expense flows yet."
        }
        Text(
            text = subtitle,
            color = SlateGray,
            fontSize = 13.sp
        )

        if (flow.incomeSources.isEmpty() && flow.expenseDestinations.isEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Add settled income or expense transactions to visualize how money flows.",
                color = SlateGray,
                fontSize = 13.sp
            )
            return@OverviewCardContainer
        }

        Spacer(modifier = Modifier.height(18.dp))

        val leftNodes = compactFlowNodes(flow.incomeSources, maxNodes = 4)
        val rightNodes = compactFlowNodes(flow.expenseDestinations, maxNodes = 5)
        val diagramHeight = max(210, max(leftNodes.size, rightNodes.size) * 52).dp

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(diagramHeight)
        ) {
            val density = LocalDensity.current
            val totalHeightPx = with(density) { maxHeight.toPx() }
            val nodeGapPx = with(density) { 2.dp.toPx() }
            val minSlicePx = with(density) { 4.dp.toPx() }
            val labelGapPx = with(density) { 4.dp.toPx() }
            val leftSpans = computeNodeSpans(leftNodes, totalHeightPx, gapPx = nodeGapPx, minSlicePx = minSlicePx)
            val rightSpans = computeNodeSpans(rightNodes, totalHeightPx, gapPx = nodeGapPx, minSlicePx = minSlicePx)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                // Left labels (Income sources)
                SankeyLabelColumn(
                    spans = leftSpans,
                    currency = currency,
                    labelGapPx = labelGapPx,
                    alignEnd = true,
                    highlightSaved = false,
                    modifier = Modifier
                        .weight(0.30f)
                        .height(diagramHeight)
                        .padding(end = 8.dp)
                )

                // Center Sankey Canvas
                Canvas(
                    modifier = Modifier
                        .weight(0.40f)
                        .height(diagramHeight)
                ) {
                    val leftBarW = 6.dp.toPx()
                    val spineW = 8.dp.toPx()
                    val rightBarW = 6.dp.toPx()

                    val leftBarX = 0f
                    val spineX = (size.width - spineW) / 2f
                    val rightBarX = size.width - rightBarW

                    // Left ribbons: from left bar -> center spine
                    var spineLeftCursor = 0f
                    val leftActiveTotal = leftSpans.sumOf { it.height.toDouble() }.toFloat().coerceAtLeast(1f)
                    leftSpans.forEach { span ->
                        val bandH = (span.height / leftActiveTotal) * size.height
                        val dstTop = spineLeftCursor
                        val dstBottom = (spineLeftCursor + bandH).coerceAtMost(size.height)
                        spineLeftCursor = dstBottom

                        val nodeColor = Color(span.node.colorHex)
                        drawSankeyBand(
                            x1 = leftBarX + leftBarW,
                            y1Top = span.topY,
                            y1Bottom = span.bottomY,
                            x2 = spineX,
                            y2Top = dstTop,
                            y2Bottom = dstBottom,
                            color = nodeColor.copy(alpha = 0.24f)
                        )
                        drawRoundRect(
                            color = nodeColor,
                            topLeft = Offset(leftBarX, span.topY),
                            size = Size(leftBarW, (span.bottomY - span.topY).coerceAtLeast(4f)),
                            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                        )
                    }

                    // Right ribbons: from center spine -> right bars
                    var spineRightCursor = 0f
                    val rightActiveTotal = rightSpans.sumOf { it.height.toDouble() }.toFloat().coerceAtLeast(1f)
                    rightSpans.forEach { span ->
                        val bandH = (span.height / rightActiveTotal) * size.height
                        val srcTop = spineRightCursor
                        val srcBottom = (spineRightCursor + bandH).coerceAtMost(size.height)
                        spineRightCursor = srcBottom

                        val nodeColor = Color(span.node.colorHex)
                        val isSaved = span.node.categoryId == -1L
                        val ribbonAlpha = if (isSaved) 0.30f else 0.22f
                        drawSankeyBand(
                            x1 = spineX + spineW,
                            y1Top = srcTop,
                            y1Bottom = srcBottom,
                            x2 = rightBarX,
                            y2Top = span.topY,
                            y2Bottom = span.bottomY,
                            color = nodeColor.copy(alpha = ribbonAlpha)
                        )
                        drawRoundRect(
                            color = nodeColor,
                            topLeft = Offset(rightBarX, span.topY),
                            size = Size(rightBarW, (span.bottomY - span.topY).coerceAtLeast(4f)),
                            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                        )
                    }

                    // Center emerald spine
                    drawRoundRect(
                        color = FocusEmerald,
                        topLeft = Offset(spineX, 0f),
                        size = Size(spineW, size.height),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                }

                // Right labels (Spending categories + Saved)
                SankeyLabelColumn(
                    spans = rightSpans,
                    currency = currency,
                    labelGapPx = labelGapPx,
                    alignEnd = false,
                    highlightSaved = true,
                    modifier = Modifier
                        .weight(0.30f)
                        .height(diagramHeight)
                        .padding(start = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun SankeyLabelColumn(
    spans: List<FlowNodeSpan>,
    currency: String,
    labelGapPx: Float,
    alignEnd: Boolean,
    highlightSaved: Boolean,
    modifier: Modifier = Modifier
) {
    val textAlign = if (alignEnd) TextAlign.End else TextAlign.Start
    val horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start

    Layout(
        content = {
            spans.forEach { span ->
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = horizontalAlignment
                ) {
                    Text(
                        text = span.node.label,
                        color = if (highlightSaved && span.node.categoryId == -1L) IncomeGreen else CrispWhite,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = textAlign
                    )
                    Text(
                        text = MoneyFormatter.formatCurrency(span.node.amount, currency),
                        color = SlateGray,
                        fontSize = 12.sp,
                        maxLines = 1,
                        textAlign = textAlign
                    )
                }
            }
        },
        modifier = modifier
    ) { measurables, constraints ->
        val childConstraints = constraints.copy(minHeight = 0)
        val placeables = measurables.map { it.measure(childConstraints) }
        val containerHeight = constraints.maxHeight.toFloat()
        val tops = FloatArray(placeables.size)

        var prevBottom = 0f
        for (i in placeables.indices) {
            val h = placeables[i].height.toFloat()
            val idealTop = spans[i].midY - h / 2f
            val placedTop = max(idealTop, prevBottom)
                .coerceIn(0f, (containerHeight - h).coerceAtLeast(0f))
            tops[i] = placedTop
            prevBottom = placedTop + h + labelGapPx
        }

        // Pull overlapping bottom-clamped labels upward so none collide or overflow
        var nextBottomLimit = containerHeight
        for (i in placeables.indices.reversed()) {
            val h = placeables[i].height.toFloat()
            val maxAllowedTop = (nextBottomLimit - h).coerceAtLeast(0f)
            if (tops[i] > maxAllowedTop) {
                tops[i] = maxAllowedTop
            }
            nextBottomLimit = (tops[i] - labelGapPx).coerceAtLeast(0f)
        }

        layout(constraints.maxWidth, constraints.maxHeight) {
            placeables.forEachIndexed { i, placeable ->
                placeable.placeRelative(0, tops[i].roundToInt())
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSankeyBand(
    x1: Float,
    y1Top: Float,
    y1Bottom: Float,
    x2: Float,
    y2Top: Float,
    y2Bottom: Float,
    color: Color
) {
    val midX = (x1 + x2) / 2f
    val path = Path().apply {
        moveTo(x1, y1Top)
        cubicTo(midX, y1Top, midX, y2Top, x2, y2Top)
        lineTo(x2, y2Bottom)
        cubicTo(midX, y2Bottom, midX, y1Bottom, x1, y1Bottom)
        close()
    }
    drawPath(path = path, color = color)
}

private data class FlowNodeSpan(
    val node: StatisticsCalculationEngine.FlowNode,
    val topY: Float,
    val bottomY: Float
) {
    val height: Float get() = bottomY - topY
    val midY: Float get() = (topY + bottomY) / 2f
}

private fun computeNodeSpans(
    nodes: List<StatisticsCalculationEngine.FlowNode>,
    totalHeightPx: Float,
    gapPx: Float,
    minSlicePx: Float
): List<FlowNodeSpan> {
    if (nodes.isEmpty()) return emptyList()
    val totalGap = gapPx * (nodes.size - 1)
    val available = (totalHeightPx - totalGap).coerceAtLeast(nodes.size * minSlicePx)
    val sumFrac = nodes.sumOf { it.fractionOfSource.toDouble() }.toFloat().coerceAtLeast(0.001f)

    val rawHeights = nodes.map { max(minSlicePx, (it.fractionOfSource / sumFrac) * available) }
    val scale = available / rawHeights.sum().coerceAtLeast(1f)
    val scaled = rawHeights.map { it * scale }

    val spans = mutableListOf<FlowNodeSpan>()
    var y = 0f
    nodes.forEachIndexed { idx, node ->
        val h = scaled[idx]
        spans.add(FlowNodeSpan(node = node, topY = y, bottomY = y + h))
        y += h + gapPx
    }
    return spans
}

private fun compactFlowNodes(
    nodes: List<StatisticsCalculationEngine.FlowNode>,
    maxNodes: Int
): List<StatisticsCalculationEngine.FlowNode> {
    if (nodes.size <= maxNodes) return nodes
    val saved = nodes.firstOrNull { it.categoryId == -1L }
    val regular = nodes.filter { it.categoryId != -1L }
    val keepCount = if (saved != null) maxNodes - 2 else maxNodes - 1
    val head = regular.take(keepCount)
    val tail = regular.drop(keepCount)
    val otherNode = StatisticsCalculationEngine.FlowNode(
        categoryId = -2L,
        label = "Other",
        amount = tail.sumOf { it.amount },
        colorHex = 0xFF7B7F90L,
        fractionOfSource = tail.sumOf { it.fractionOfSource.toDouble() }.toFloat()
    )
    return buildList {
        addAll(head)
        if (tail.isNotEmpty()) add(otherNode)
        if (saved != null) add(saved)
    }
}

