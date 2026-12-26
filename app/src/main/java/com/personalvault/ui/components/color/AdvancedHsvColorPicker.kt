package com.personalvault.ui.components.color

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.personalvault.ui.theme.ElevatedSteel
import com.personalvault.ui.theme.SlateGraphite

private val HueSpectrumColors = listOf(
    Color.Red,
    Color.Yellow,
    Color.Green,
    Color.Cyan,
    Color.Blue,
    Color.Magenta,
    Color.Red
)
private val CheckerLightColor = Color(0xFFD1D5DB)
private val CheckerDarkColor = Color(0xFF9CA3AF)

val PRESET_PALETTE_COLORS = listOf(
    // Row 1: Vibrant Reds, Pinks, Purples
    Color(0xFFFF3B30), Color(0xFFFF2D55), Color(0xFFFF375F), Color(0xFFAF52DE), Color(0xFFBF5AF2), Color(0xFF5856D6),
    // Row 2: Blues, Teals, Greens
    Color(0xFF007AFF), Color(0xFF32ADE6), Color(0xFF30B0C7), Color(0xFF00C7BE), Color(0xFF34C759), Color(0xFF30D158),
    // Row 3: Yellows, Oranges, Grays
    Color(0xFFFFCC00), Color(0xFFFF9500), Color(0xFFFF6434), Color(0xFFAC8E68), Color(0xFF8E8E93), Color(0xFF64D2FF),
    // Row 4: Peach, Lavender, Tones
    Color(0xFFFFB340), Color(0xFF7D7AFF), Color(0xFF5E5CE6), Color(0xFFE5437D), Color(0xFF40C8E0), Color(0xFF63E6E2)
)

/**
 * Reusable Production-Ready HSV Color Picker matching `_design_ref/create cat 1.jpeg`.
 * Includes 2D Saturation/Value gradient canvas, Hue slider, Alpha slider,
 * live preview swatch, and 4x6 preset color palette.
 */
@Composable
fun AdvancedHsvColorPicker(
    initialColor: Color,
    onColorChanged: (Color) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val initialHsv = remember(initialColor) {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(initialColor.toArgb(), hsv)
        Triple(hsv[0], hsv[1], hsv[2])
    }

    var hue by remember { mutableFloatStateOf(initialHsv.first) }
    var saturation by remember { mutableFloatStateOf(initialHsv.second) }
    var value by remember { mutableFloatStateOf(initialHsv.third) }
    var alpha by remember { mutableFloatStateOf(initialColor.alpha) }

    LaunchedEffect(initialColor) {
        val currentArgb = Color.hsv(hue, saturation, value, alpha).toArgb()
        if (initialColor.toArgb() != currentArgb) {
            hue = initialHsv.first
            saturation = initialHsv.second
            value = initialHsv.third
            alpha = initialColor.alpha
        }
    }

    val verticalBlackBrush = remember {
        Brush.verticalGradient(colors = listOf(Color.Transparent, Color.Black))
    }
    val svHorizontalBrush = remember(hue) {
        Brush.horizontalGradient(colors = listOf(Color.White, Color.hsv(hue, 1f, 1f)))
    }
    val hueGradientBrush = remember {
        Brush.horizontalGradient(colors = HueSpectrumColors)
    }
    val alphaOverlayBrush = remember(hue, saturation, value) {
        Brush.horizontalGradient(
            colors = listOf(
                Color.hsv(hue, saturation, value, 0f),
                Color.hsv(hue, saturation, value, 1f)
            )
        )
    }
    val svThumbStroke = remember(density) {
        Stroke(width = with(density) { 3.dp.toPx() })
    }
    val sliderThumbStroke = remember(density) {
        Stroke(width = with(density) { 2.5.dp.toPx() })
    }

    fun updateColor(h: Float, s: Float, v: Float, a: Float) {
        hue = h
        saturation = s
        value = v
        alpha = a
        val currentColor = Color.hsv(h, s, v, a)
        onColorChanged(currentColor)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SlateGraphite)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. 2D SATURATION / VALUE GRADIENT CANVAS
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .clip(RoundedCornerShape(14.dp))
        ) {
            Canvas(
                modifier = Modifier
                    .matchParentSize()
                    .pointerInput(hue) {
                        detectTapGestures { offset ->
                            val s = (offset.x / size.width).coerceIn(0f, 1f)
                            val v = (1f - (offset.y / size.height)).coerceIn(0f, 1f)
                            updateColor(hue, s, v, alpha)
                        }
                    }
                    .pointerInput(hue) {
                        detectDragGestures { change, _ ->
                            change.consume()
                            val s = (change.position.x / size.width).coerceIn(0f, 1f)
                            val v = (1f - (change.position.y / size.height)).coerceIn(0f, 1f)
                            updateColor(hue, s, v, alpha)
                        }
                    }
            ) {
                // Horizontal White -> Pure Hue gradient
                drawRect(brush = svHorizontalBrush)

                // Vertical Transparent -> Black gradient (multiplied)
                drawRect(brush = verticalBlackBrush)

                // Draggable White Ring Thumb
                val thumbX = saturation * size.width
                val thumbY = (1f - value) * size.height
                val currentThumbColor = Color.hsv(hue, saturation, value, 1f)

                drawCircle(
                    color = Color.White,
                    radius = 12.dp.toPx(),
                    center = Offset(thumbX, thumbY),
                    style = svThumbStroke
                )
                drawCircle(
                    color = currentThumbColor,
                    radius = 9.dp.toPx(),
                    center = Offset(thumbX, thumbY)
                )
            }
        }

        // 2. CONTROLS ROW: Live Swatch + Sliders Stack
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Live Preview Swatch
            Box(
                modifier = Modifier
                    .size(width = 64.dp, height = 56.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.hsv(hue, saturation, value, alpha))
                    .border(1.dp, ElevatedSteel, RoundedCornerShape(12.dp))
            )

            // Sliders Stack
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Rainbow Hue Slider (0° - 360°)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(22.dp)
                        .clip(CircleShape)
                ) {
                    Canvas(
                        modifier = Modifier
                            .matchParentSize()
                            .pointerInput(Unit) {
                                detectTapGestures { offset ->
                                    val h = (offset.x / size.width * 360f).coerceIn(0f, 360f)
                                    updateColor(h, saturation, value, alpha)
                                }
                            }
                            .pointerInput(Unit) {
                                detectDragGestures { change, _ ->
                                    change.consume()
                                    val h = (change.position.x / size.width * 360f).coerceIn(0f, 360f)
                                    updateColor(h, saturation, value, alpha)
                                }
                            }
                    ) {
                        drawRect(brush = hueGradientBrush)

                        // Circular Thumb
                        val thumbX = (hue / 360f) * size.width
                        drawCircle(
                            color = Color.White,
                            radius = 11.dp.toPx(),
                            center = Offset(thumbX, size.height / 2),
                            style = sliderThumbStroke
                        )
                        drawCircle(
                            color = Color.hsv(hue, 1f, 1f),
                            radius = 8.5.dp.toPx(),
                            center = Offset(thumbX, size.height / 2)
                        )
                    }
                }

                // Alpha / Opacity Slider (0f - 1f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(22.dp)
                        .clip(CircleShape)
                ) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .pointerInput(hue, saturation, value) {
                                detectTapGestures { offset ->
                                    val a = (offset.x / size.width).coerceIn(0f, 1f)
                                    updateColor(hue, saturation, value, a)
                                }
                            }
                            .pointerInput(hue, saturation, value) {
                                detectDragGestures { change, _ ->
                                    change.consume()
                                    val a = (change.position.x / size.width).coerceIn(0f, 1f)
                                    updateColor(hue, saturation, value, a)
                                }
                            }
                            .drawWithCache {
                                // Checkerboard background pattern cached by size & density
                                val squareSize = 6.dp.toPx()
                                val cols = (size.width / squareSize).toInt() + 1
                                val rows = (size.height / squareSize).toInt() + 1
                                val checkerPath = Path().apply {
                                    for (r in 0 until rows) {
                                        for (c in 0 until cols) {
                                            if ((r + c) % 2 == 0) {
                                                val left = c * squareSize
                                                val top = r * squareSize
                                                addRect(
                                                    Rect(
                                                        left = left,
                                                        top = top,
                                                        right = left + squareSize,
                                                        bottom = top + squareSize
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }
                                val thumbOuterRadius = 11.dp.toPx()
                                val thumbInnerRadius = 8.5.dp.toPx()

                                onDrawBehind {
                                    drawRect(color = CheckerDarkColor)
                                    drawPath(path = checkerPath, color = CheckerLightColor)

                                    // Transparent to current color gradient overlay
                                    drawRect(brush = alphaOverlayBrush)

                                    // Circular Thumb
                                    val thumbX = alpha * size.width
                                    val centerY = size.height / 2f
                                    drawCircle(
                                        color = Color.White,
                                        radius = thumbOuterRadius,
                                        center = Offset(thumbX, centerY),
                                        style = sliderThumbStroke
                                    )
                                    drawCircle(
                                        color = Color.hsv(hue, saturation, value, alpha),
                                        radius = thumbInnerRadius,
                                        center = Offset(thumbX, centerY)
                                    )
                                }
                            }
                    )
                }
            }
        }

        // 3. PRESET COLOR PALETTE GRID (4 rows x 6 columns) matching create cat 1.jpeg
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val currentRgb = Color.hsv(hue, saturation, value).toArgb() and 0x00FFFFFF
            val rows = remember { PRESET_PALETTE_COLORS.chunked(6) }
            rows.forEach { rowColors ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    rowColors.forEach { presetColor ->
                        val isSelected = (presetColor.toArgb() and 0x00FFFFFF) == currentRgb

                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(presetColor)
                                .border(
                                    width = if (isSelected) 2.5.dp else 0.dp,
                                    color = if (isSelected) Color.White else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable {
                                    val hsv = FloatArray(3)
                                    android.graphics.Color.colorToHSV(presetColor.toArgb(), hsv)
                                    updateColor(hsv[0], hsv[1], hsv[2], 1f)
                                }
                        )
                    }
                }
            }
        }
    }
}

