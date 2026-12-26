package com.personalvault.ui.screens.statistics.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personalvault.ui.screens.statistics.DayStatsPoint
import com.personalvault.ui.theme.CrispWhite
import com.personalvault.ui.theme.ElevatedSteel
import com.personalvault.ui.theme.FocusEmerald
import com.personalvault.ui.theme.SlateGraphite
import com.personalvault.ui.theme.SlateGray
import com.personalvault.ui.theme.TacticalAmber

/**
 * 1. Donut Chart: Habit Status Distribution
 * Matches Summary 2.jpeg
 */
@Composable
fun HabitStatusDistributionCard(
    completedPercentage: Float,
    failedPercentage: Float,
    skippedPercentage: Float,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SlateGraphite)
            .border(1.dp, ElevatedSteel, RoundedCornerShape(16.dp))
            .padding(18.dp)
    ) {
        Text(
            text = "Habit Status Distribution",
            color = CrispWhite,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 20.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            // Compose Canvas Donut Chart
            Box(
                modifier = Modifier.size(136.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(136.dp)) {
                    val strokeWidth = 26.dp.toPx()
                    val arcSize = size.width - strokeWidth
                    val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)

                    if (completedPercentage == 0f && failedPercentage == 0f && skippedPercentage == 0f) {
                        // Empty / default neutral state
                        drawArc(
                            color = TacticalAmber,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = Size(arcSize, arcSize),
                            style = Stroke(width = strokeWidth)
                        )
                    } else {
                        var startAngle = -90f

                        // Completed Arc (Focus Emerald)
                        if (completedPercentage > 0f) {
                            val sweep = (completedPercentage / 100f) * 360f
                            drawArc(
                                color = FocusEmerald,
                                startAngle = startAngle,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = topLeft,
                                size = Size(arcSize, arcSize),
                                style = Stroke(width = strokeWidth)
                            )
                            startAngle += sweep
                        }

                        // Failed Arc (Coral Red)
                        if (failedPercentage > 0f) {
                            val sweep = (failedPercentage / 100f) * 360f
                            drawArc(
                                color = Color(0xFFEF4444),
                                startAngle = startAngle,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = topLeft,
                                size = Size(arcSize, arcSize),
                                style = Stroke(width = strokeWidth)
                            )
                            startAngle += sweep
                        }

                        // Skipped Arc (Tactical Amber)
                        if (skippedPercentage > 0f) {
                            val sweep = (skippedPercentage / 100f) * 360f
                            drawArc(
                                color = TacticalAmber,
                                startAngle = startAngle,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = topLeft,
                                size = Size(arcSize, arcSize),
                                style = Stroke(width = strokeWidth)
                            )
                        }
                    }
                }
            }

            // Legend Rows matching Summary 2.jpeg
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                LegendItem(
                    color = FocusEmerald,
                    label = "Completed",
                    percentage = completedPercentage.toInt()
                )
                LegendItem(
                    color = Color(0xFFEF4444),
                    label = "Failed",
                    percentage = failedPercentage.toInt()
                )
                LegendItem(
                    color = TacticalAmber,
                    label = "Skipped",
                    percentage = skippedPercentage.toInt()
                )
            }
        }
    }
}

@Composable
private fun LegendItem(color: Color, label: String, percentage: Int) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = "$label: $percentage%",
            color = CrispWhite,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

/**
 * 2. Vertical Bar Chart: Habit Status by Day
 * Matches Summary 2.jpeg & Summary 3.jpeg
 */
@Composable
fun HabitStatusByDayCard(
    dailyPoints: List<DayStatsPoint>,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SlateGraphite)
            .border(1.dp, ElevatedSteel, RoundedCornerShape(16.dp))
            .padding(18.dp)
    ) {
        Text(
            text = "Habit Status by Day",
            color = CrispWhite,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        val rawMax = dailyPoints.maxOfOrNull { it.completedCount + it.skippedCount + it.failedCount } ?: 6
        val maxVal = if (rawMax <= 0) 6 else if (rawMax % 2 == 0) rawMax else rawMax + 1

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
        ) {
            // Y-Axis Labels
            Column(
                modifier = Modifier
                    .width(24.dp)
                    .height(170.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text(text = "$maxVal", color = SlateGray, fontSize = 11.sp)
                Text(text = "${(maxVal * 2) / 3}", color = SlateGray, fontSize = 11.sp)
                Text(text = "${maxVal / 3}", color = SlateGray, fontSize = 11.sp)
                Text(text = "0", color = SlateGray, fontSize = 11.sp)
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Canvas drawing Dashed Grid and Bars
            Column(modifier = Modifier.weight(1f)) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                ) {
                    val chartHeight = size.height
                    val chartWidth = size.width
                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)

                    // Draw 4 dashed horizontal guide lines
                    val steps = 3
                    for (i in 0..steps) {
                        val y = (chartHeight / steps) * i
                        drawLine(
                            color = ElevatedSteel,
                            start = Offset(0f, y),
                            end = Offset(chartWidth, y),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = dashEffect
                        )
                    }

                    // Draw Stacked Vertical Bars (Completed bottom, Failed middle, Skipped top)
                    if (dailyPoints.isNotEmpty()) {
                        val barWidth = 14.dp.toPx()
                        val cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        val stepX = chartWidth / dailyPoints.size

                        dailyPoints.forEachIndexed { index, point ->
                            val totalDay = point.completedCount + point.skippedCount + point.failedCount
                            if (totalDay > 0) {
                                val barHeight = (totalDay.toFloat() / maxVal.toFloat()) * chartHeight
                                val x = (index * stepX) + (stepX / 2f) - (barWidth / 2f)
                                val barTop = chartHeight - barHeight

                                val barClipPath = Path().apply {
                                    addRoundRect(
                                        RoundRect(
                                            left = x,
                                            top = barTop,
                                            right = x + barWidth,
                                            bottom = chartHeight,
                                            cornerRadius = cornerRadius
                                        )
                                    )
                                }

                                clipPath(barClipPath) {
                                    var cursorY = chartHeight
                                    if (point.completedCount > 0) {
                                        val segH = (point.completedCount.toFloat() / maxVal.toFloat()) * chartHeight
                                        cursorY -= segH
                                        drawRect(
                                            color = FocusEmerald,
                                            topLeft = Offset(x, cursorY),
                                            size = Size(barWidth, segH)
                                        )
                                    }
                                    if (point.failedCount > 0) {
                                        val segH = (point.failedCount.toFloat() / maxVal.toFloat()) * chartHeight
                                        cursorY -= segH
                                        drawRect(
                                            color = Color(0xFFEF4444),
                                            topLeft = Offset(x, cursorY),
                                            size = Size(barWidth, segH)
                                        )
                                    }
                                    if (point.skippedCount > 0) {
                                        val segH = (cursorY - barTop).coerceAtLeast(0f)
                                        if (segH > 0f) {
                                            drawRect(
                                                color = TacticalAmber.copy(alpha = 0.72f),
                                                topLeft = Offset(x, barTop),
                                                size = Size(barWidth, segH)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // X-Axis Date Labels Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Pick sample dates to display on X axis
                    val displayIndices = when {
                        dailyPoints.size <= 4 -> dailyPoints.indices.toList()
                        else -> listOf(0, dailyPoints.size / 3, (2 * dailyPoints.size) / 3, dailyPoints.size - 1)
                    }

                    dailyPoints.forEachIndexed { index, point ->
                        if (displayIndices.contains(index)) {
                            Text(
                                text = point.dateLabel,
                                color = SlateGray,
                                fontSize = 11.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 3. Interactive Line Chart: Habit Progress Over Time with Tap Tooltip
 * Matches Summary 3.jpeg
 */
@Composable
fun HabitProgressOverTimeCard(
    dailyPoints: List<DayStatsPoint>,
    modifier: Modifier = Modifier
) {
    var selectedIndex by remember(dailyPoints) { mutableStateOf<Int?>(null) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SlateGraphite)
            .border(1.dp, ElevatedSteel, RoundedCornerShape(16.dp))
            .padding(18.dp)
    ) {
        Text(
            text = "Habit Progress Over Time",
            color = CrispWhite,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        val rawMax = dailyPoints.maxOfOrNull { it.completedCount } ?: 6
        val maxVal = if (rawMax <= 0) 6 else if (rawMax % 2 == 0) rawMax else rawMax + 1

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
            ) {
                // Y-Axis Labels
                Column(
                    modifier = Modifier
                        .width(24.dp)
                        .height(170.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.End
                ) {
                    Text(text = "$maxVal", color = SlateGray, fontSize = 11.sp)
                    Text(text = "${(maxVal * 2) / 3}", color = SlateGray, fontSize = 11.sp)
                    Text(text = "${maxVal / 3}", color = SlateGray, fontSize = 11.sp)
                    Text(text = "0", color = SlateGray, fontSize = 11.sp)
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Canvas Line Chart with Tap Gestures
                Column(modifier = Modifier.weight(1f)) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .pointerInput(dailyPoints) {
                                detectTapGestures { tapOffset ->
                                    if (dailyPoints.isNotEmpty()) {
                                        val stepX = size.width / dailyPoints.size
                                        val tappedIndex = (tapOffset.x / stepX).toInt().coerceIn(0, dailyPoints.size - 1)
                                        selectedIndex = if (selectedIndex == tappedIndex) null else tappedIndex
                                    }
                                }
                            }
                    ) {
                        val chartHeight = size.height
                        val chartWidth = size.width
                        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)

                        // Draw dashed horizontal lines
                        val steps = 3
                        for (i in 0..steps) {
                            val y = (chartHeight / steps) * i
                            drawLine(
                                color = ElevatedSteel,
                                start = Offset(0f, y),
                                end = Offset(chartWidth, y),
                                strokeWidth = 1.dp.toPx(),
                                pathEffect = dashEffect
                            )
                        }

                        if (dailyPoints.isNotEmpty()) {
                            val stepX = chartWidth / dailyPoints.size
                            val linePath = Path()
                            val nodeOffsets = mutableListOf<Offset>()

                            dailyPoints.forEachIndexed { index, point ->
                                val ratio = (point.completedCount.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                                val x = (index * stepX) + (stepX / 2f)
                                val y = chartHeight - (ratio * chartHeight)
                                val offset = Offset(x, y)
                                nodeOffsets.add(offset)

                                if (index == 0) {
                                    linePath.moveTo(x, y)
                                } else {
                                    linePath.lineTo(x, y)
                                }
                            }

                            // Draw Connecting Trend Line
                            drawPath(
                                path = linePath,
                                color = TacticalAmber,
                                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                            )

                            // Draw Circular Nodes
                            nodeOffsets.forEachIndexed { index, offset ->
                                val isSelected = selectedIndex == index
                                val nodeColor = if (isSelected) FocusEmerald else TacticalAmber

                                drawCircle(
                                    color = nodeColor,
                                    radius = if (isSelected) 6.dp.toPx() else 4.5.dp.toPx(),
                                    center = offset
                                )
                                drawCircle(
                                    color = CrispWhite,
                                    radius = 2.dp.toPx(),
                                    center = offset
                                )
                            }
                        }
                    }

                    // X-Axis Date Labels Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val displayIndices = when {
                            dailyPoints.size <= 4 -> dailyPoints.indices.toList()
                            else -> listOf(0, dailyPoints.size / 3, (2 * dailyPoints.size) / 3, dailyPoints.size - 1)
                        }

                        dailyPoints.forEachIndexed { index, point ->
                            if (displayIndices.contains(index)) {
                                Text(
                                    text = point.dateLabel,
                                    color = SlateGray,
                                    fontSize = 11.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            // Interactive Floating Tooltip Card matching Summary 3.jpeg
            selectedIndex?.let { idx ->
                val point = dailyPoints.getOrNull(idx)
                if (point != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .clip(RoundedCornerShape(12.dp))
                            .background(ElevatedSteel)
                            .border(1.dp, SlateGraphite, RoundedCornerShape(12.dp))
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            horizontalAlignment = Alignment.Start
                        ) {
                            Text(
                                text = point.dateLabel,
                                color = CrispWhite,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(bottom = 2.dp)
                            )
                            Row(
                                modifier = Modifier.width(130.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(text = "Completed", color = SlateGray, fontSize = 13.sp)
                                Text(text = "${point.completedCount}", color = FocusEmerald, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                            Row(
                                modifier = Modifier.width(130.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(text = "Failed", color = SlateGray, fontSize = 13.sp)
                                Text(text = "${point.failedCount}", color = Color(0xFFEF4444), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                            Row(
                                modifier = Modifier.width(130.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(text = "Skipped", color = SlateGray, fontSize = 13.sp)
                                Text(text = "${point.skippedCount}", color = TacticalAmber, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

