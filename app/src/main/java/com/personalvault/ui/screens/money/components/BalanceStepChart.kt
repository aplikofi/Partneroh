package com.personalvault.ui.screens.money.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personalvault.domain.engine.BalanceDataPoint
import com.personalvault.ui.theme.FocusEmerald
import com.personalvault.ui.theme.SlateGray
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

private val xAxisDateFormatter = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)

@Composable
fun BalanceStepChart(
    dataPoints: List<BalanceDataPoint>,
    periodMin: Double,
    periodMax: Double,
    modifier: Modifier = Modifier,
    lineColor: Color = FocusEmerald
) {
    val axisLabels = remember(dataPoints) {
        buildXAxisLabels(dataPoints)
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp)
        ) {
            val verticalPadding = 12.dp.toPx()
            val trailingDotRadius = 4.dp.toPx()
            val strokeWidthPx = 2.5.dp.toPx()

            val usableWidth = (size.width - trailingDotRadius).coerceAtLeast(1f)
            val usableHeight = (size.height - (verticalPadding * 2f)).coerceAtLeast(1f)
            val middleY = size.height / 2f

            if (dataPoints.isEmpty()) {
                drawLine(
                    color = lineColor.copy(alpha = 0.6f),
                    start = Offset(0f, middleY),
                    end = Offset(usableWidth, middleY),
                    strokeWidth = strokeWidthPx,
                    cap = StrokeCap.Round
                )
                return@Canvas
            }

            val range = periodMax - periodMin
            val isFlat = dataPoints.size == 1 || abs(range) < 1e-6

            if (isFlat) {
                val fillPath = Path().apply {
                    moveTo(0f, middleY)
                    lineTo(usableWidth, middleY)
                    lineTo(usableWidth, size.height)
                    lineTo(0f, size.height)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(lineColor.copy(alpha = 0.12f), Color.Transparent),
                        startY = middleY,
                        endY = size.height
                    )
                )
                drawLine(
                    color = lineColor,
                    start = Offset(0f, middleY),
                    end = Offset(usableWidth, middleY),
                    strokeWidth = strokeWidthPx,
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = lineColor,
                    radius = trailingDotRadius,
                    center = Offset(usableWidth, middleY)
                )
                return@Canvas
            }

            val minTime = dataPoints.first().timestamp
            val maxTime = dataPoints.last().timestamp
            val timeSpan = (maxTime - minTime).toDouble()

            val coordinates = dataPoints.mapIndexed { index, point ->
                val xFraction = if (timeSpan > 0.0) {
                    ((point.timestamp - minTime).toDouble() / timeSpan).toFloat().coerceIn(0f, 1f)
                } else {
                    index.toFloat() / (dataPoints.size - 1).toFloat()
                }
                val yFraction = ((point.balance - periodMin) / range).toFloat().coerceIn(0f, 1f)
                Offset(
                    x = xFraction * usableWidth,
                    y = verticalPadding + usableHeight * (1f - yFraction)
                )
            }

            val strokePath = Path().apply {
                moveTo(coordinates.first().x, coordinates.first().y)
                for (i in 0 until coordinates.lastIndex) {
                    val nextX = coordinates[i + 1].x
                    val currentY = coordinates[i].y
                    val nextY = coordinates[i + 1].y
                    lineTo(nextX, currentY)
                    lineTo(nextX, nextY)
                }
            }

            val fillPath = Path().apply {
                addPath(strokePath)
                lineTo(coordinates.last().x, size.height)
                lineTo(coordinates.first().x, size.height)
                close()
            }

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(lineColor.copy(alpha = 0.12f), Color.Transparent),
                    startY = verticalPadding,
                    endY = size.height
                )
            )

            drawPath(
                path = strokePath,
                color = lineColor,
                style = Stroke(
                    width = strokeWidthPx,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )

            drawCircle(
                color = lineColor,
                radius = trailingDotRadius,
                center = coordinates.last()
            )
        }

        if (axisLabels.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = if (axisLabels.size == 1) {
                    Arrangement.Center
                } else {
                    Arrangement.SpaceBetween
                }
            ) {
                axisLabels.forEach { label ->
                    Text(
                        text = label,
                        color = SlateGray,
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private fun buildXAxisLabels(dataPoints: List<BalanceDataPoint>): List<String> {
    if (dataPoints.isEmpty()) return emptyList()
    if (dataPoints.size == 1) {
        return listOf(dataPoints.first().date.format(xAxisDateFormatter))
    }

    val targetCount = minOf(5, dataPoints.size)
    val lastIndex = dataPoints.lastIndex
    val step = if (targetCount > 1) lastIndex / (targetCount - 1) else 1

    val indices = (0 until targetCount).map { slot ->
        if (dataPoints.size >= 28 && targetCount == 5) {
            (slot * step).coerceAtMost(lastIndex)
        } else {
            (slot * lastIndex) / (targetCount - 1)
        }
    }.distinct()

    return indices.map { idx ->
        dataPoints[idx].date.format(xAxisDateFormatter)
    }
}

