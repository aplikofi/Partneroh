package com.personalvault.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

private val MatteBlackBase = Color(0xFF14151C)
private val MatteBlackMid = Color(0xFF0F1015)
private val MatteBlackEdge = Color(0xFF06070A)
private val SpecularHighlightPrimary = Color(0xFF383C4A)
private val SpecularHighlightSecondary = Color(0xFF2C303C)
private val SeamGrooveDark = Color(0xFF040507)
private val SeamCatchLight = Color(0xFF2A2D36)
private val SeamCatchDefaultColor = SeamCatchLight.copy(alpha = 0.65f)
private val TickBlockWhite = Color(0xFFF2F4F8)
private val TickSubWhite = Color(0xFFD8DCE6)
private val MintGlow = Color(0xFF32D7C0)

private val GroundShadowColors = listOf(
    Color(0xB5000000),
    Color(0x60000000),
    Color.Transparent
)
private val EggBodyColors = listOf(
    MatteBlackBase,
    MatteBlackMid,
    MatteBlackEdge
)
private val SpecularPrimaryColors = listOf(
    Color.Transparent,
    SpecularHighlightPrimary.copy(alpha = 0.46f),
    Color.Transparent
)
private val SpecularSecondaryColors = listOf(
    Color.Transparent,
    SpecularHighlightSecondary.copy(alpha = 0.26f),
    Color.Transparent
)
private val RimShadowColors = listOf(
    Color(0x99000000),
    Color.Transparent,
    Color.Transparent,
    Color(0x99000000)
)
private val TickLabelBaseStyle = TextStyle(
    color = TickBlockWhite,
    fontSize = 11.sp,
    fontWeight = FontWeight.Bold,
    fontFamily = FontFamily.SansSerif
)
private val BrandLabelTextStyle = TextStyle(
    color = TickSubWhite.copy(alpha = 0.88f),
    fontSize = 9.sp,
    fontWeight = FontWeight.Bold,
    letterSpacing = 1.8.sp,
    fontFamily = FontFamily.SansSerif
)

/**
 * Photorealistic mechanical matte-black egg timer component matching precision physical product design.
 *
 * @param currentMinutes The active minutes aligned with the stationary pointer (e.g. fractional remaining minutes).
 * @param isRunning Whether the timer is currently actively counting down.
 * @param isRinging Whether the timer reached 00:00 and is alarming.
 * @param isInteractive Whether the user can drag horizontally to rotate the upper dome and set time.
 * @param labelTitle Optional branding or preset title stamped below the pointer (e.g., "TIMER", "FOCUS").
 * @param maxMinutes Maximum writable minutes on the scale band (default 60).
 * @param onMinutesChanged Callback invoked when user twists/drags the mechanical egg.
 * @param modifier Composable modifier for sizing.
 */
@Composable
fun MechanicalEggTimer(
    currentMinutes: Float,
    modifier: Modifier = Modifier,
    isRunning: Boolean = false,
    isRinging: Boolean = false,
    isInteractive: Boolean = true,
    labelTitle: String = "TIMER",
    maxMinutes: Int = 60,
    onMinutesChanged: (Float) -> Unit = {}
) {
    val textMeasurer = rememberTextMeasurer()
    val view = LocalView.current
    val density = LocalDensity.current

    val pulseScaleState: State<Float>
    val glowAlphaState: State<Float>
    if (isRinging) {
        val infiniteTransition = rememberInfiniteTransition(label = "EggRingingTransition")
        pulseScaleState = infiniteTransition.animateFloat(
            initialValue = 0.98f,
            targetValue = 1.03f,
            animationSpec = infiniteRepeatable(
                animation = tween(800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "PulseScale"
        )
        glowAlphaState = infiniteTransition.animateFloat(
            initialValue = 0.3f,
            targetValue = 0.85f,
            animationSpec = infiniteRepeatable(
                animation = tween(800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "GlowAlpha"
        )
    } else {
        pulseScaleState = remember { mutableFloatStateOf(1f) }
        glowAlphaState = remember { mutableFloatStateOf(0f) }
    }

    val currentMinutesState by rememberUpdatedState(currentMinutes)
    val maxMinutesState by rememberUpdatedState(maxMinutes)
    val isRingingState by rememberUpdatedState(isRinging)
    val onMinutesChangedState by rememberUpdatedState(onMinutesChanged)

    var isDragging by remember { mutableStateOf(false) }
    var dragMinutesAccumulator by remember { mutableFloatStateOf(currentMinutes) }
    var lastHapticMinute by remember { mutableIntStateOf(currentMinutes.roundToInt()) }

    if (!isDragging) {
        dragMinutesAccumulator = currentMinutes
        lastHapticMinute = currentMinutes.roundToInt()
    }

    val tickLayouts = remember(textMeasurer, maxMinutes) {
        buildMap {
            for (m in 0..maxMinutes step 5) {
                put(m, textMeasurer.measure(text = m.toString(), style = TickLabelBaseStyle))
            }
        }
    }
    val brandLayout1 = remember(textMeasurer, labelTitle) {
        textMeasurer.measure(labelTitle.uppercase(), style = BrandLabelTextStyle)
    }
    val brandLayout2 = remember(textMeasurer) {
        textMeasurer.measure("MIN", style = BrandLabelTextStyle)
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                val scaleFactor = if (isRingingState) pulseScaleState.value else 1f
                scaleX = scaleFactor
                scaleY = scaleFactor
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .pointerInput(isInteractive) {
                    if (!isInteractive) return@pointerInput

                    val pixelsPerMinute = with(density) { 14.dp.toPx() }
                    detectHorizontalDragGestures(
                        onDragStart = {
                            isDragging = true
                            dragMinutesAccumulator = currentMinutesState
                            lastHapticMinute = currentMinutesState.roundToInt()
                        },
                        onDragEnd = {
                            isDragging = false
                            val finalMin = dragMinutesAccumulator
                                .roundToInt()
                                .toFloat()
                                .coerceIn(1f, maxMinutesState.toFloat())
                            dragMinutesAccumulator = finalMin
                            onMinutesChangedState(finalMin)
                        },
                        onDragCancel = {
                            isDragging = false
                            val finalMin = dragMinutesAccumulator
                                .roundToInt()
                                .toFloat()
                                .coerceIn(1f, maxMinutesState.toFloat())
                            dragMinutesAccumulator = finalMin
                            onMinutesChangedState(finalMin)
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            // Dragging left rotates dial clockwise to increase minutes
                            val deltaMinutes = -dragAmount / pixelsPerMinute
                            val newMins = (dragMinutesAccumulator + deltaMinutes)
                                .coerceIn(0f, maxMinutesState.toFloat())
                            dragMinutesAccumulator = newMins
                            val roundedMin = newMins.roundToInt()

                            if (roundedMin != lastHapticMinute) {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                lastHapticMinute = roundedMin
                            }
                            onMinutesChangedState(newMins)
                        }
                    )
                }
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    val centerX = w / 2f

                    // Key vertical landmarks for 3D egg geometry
                    val topY = h * 0.05f
                    val equatorY = h * 0.54f
                    val seamY = h * 0.58f
                    val baseY = h * 0.92f
                    val eggRadiusX = w * 0.44f
                    val baseRadiusX = w * 0.22f
                    val seamCurveDrop = 9.dp.toPx()
                    val seamHalfW = eggRadiusX * 0.98f

                    val dp1_2 = 1.2.dp.toPx()
                    val dp1_5 = 1.5.dp.toPx()
                    val dp2 = 2.dp.toPx()
                    val dp2_4 = 2.4.dp.toPx()
                    val dp2_8 = 2.8.dp.toPx()
                    val dp3 = 3.dp.toPx()
                    val dp4 = 4.dp.toPx()
                    val dp5 = 5.dp.toPx()
                    val dp8 = 8.dp.toPx()
                    val dp14 = 14.dp.toPx()
                    val dp16 = 16.dp.toPx()

                    // Cached brushes
                    val shadowBrush = Brush.radialGradient(
                        colors = GroundShadowColors,
                        center = Offset(centerX, baseY + dp4),
                        radius = (w * 0.34f).coerceAtLeast(1f)
                    )
                    val shadowTopLeft = Offset(centerX - w * 0.34f, baseY - dp2)
                    val shadowSize = Size(w * 0.68f, dp16)

                    val baseFillBrush = Brush.radialGradient(
                        colors = EggBodyColors,
                        center = Offset(centerX, equatorY),
                        radius = (w * 0.68f).coerceAtLeast(1f)
                    )
                    val specularPrimaryBrush = Brush.horizontalGradient(
                        colors = SpecularPrimaryColors,
                        startX = w * 0.22f,
                        endX = w * 0.50f
                    )
                    val specularPrimaryTopLeft = Offset(w * 0.20f, topY)
                    val specularPrimarySize = Size(w * 0.32f, baseY - topY)

                    val specularSecondaryBrush = Brush.horizontalGradient(
                        colors = SpecularSecondaryColors,
                        startX = w * 0.52f,
                        endX = w * 0.76f
                    )
                    val specularSecondaryTopLeft = Offset(w * 0.50f, topY)
                    val specularSecondarySize = Size(w * 0.28f, baseY - topY)

                    val rimShadowBrush = Brush.horizontalGradient(
                        colors = RimShadowColors,
                        startX = 0f,
                        endX = w.coerceAtLeast(1f)
                    )

                    // Cached strokes
                    val seamStroke = Stroke(width = dp2_4, cap = StrokeCap.Round)
                    val catchLightStroke = Stroke(width = dp1_2, cap = StrokeCap.Round)

                    // 2. Full-bodied 3D egg geometry path with tapered rounded dome & flattened base
                    val eggPath = Path().apply {
                        moveTo(centerX, topY)
                        // Upper dome right curve down to equator
                        cubicTo(
                            centerX + eggRadiusX * 0.62f, topY,
                            centerX + eggRadiusX, equatorY - h * 0.12f,
                            centerX + eggRadiusX, equatorY
                        )
                        // Down to right seam notch
                        lineTo(seamHalfW + centerX, seamY)
                        lineTo(seamHalfW + centerX - dp2, seamY) // inward 2dp notch

                        // Lower half right curve down to flattened base
                        cubicTo(
                            centerX + eggRadiusX * 0.96f, seamY + h * 0.14f,
                            centerX + baseRadiusX * 1.35f, baseY - dp4,
                            centerX + baseRadiusX, baseY
                        )
                        // Flattened base resting contour
                        quadraticTo(
                            centerX, baseY + dp3,
                            centerX - baseRadiusX, baseY
                        )
                        // Lower half left curve up to seam notch
                        cubicTo(
                            centerX - baseRadiusX * 1.35f, baseY - dp4,
                            centerX - eggRadiusX * 0.96f, seamY + h * 0.14f,
                            centerX - seamHalfW + dp2, seamY
                        )
                        lineTo(centerX - seamHalfW, seamY) // inward 2dp notch

                        // Upper dome left curve back to apex
                        cubicTo(
                            centerX - eggRadiusX, equatorY,
                            centerX - eggRadiusX * 0.62f, topY,
                            centerX, topY
                        )
                        close()
                    }

                    // 6. Split Equatorial Seam Line Groove paths
                    val seamPath = Path().apply {
                        moveTo(centerX - seamHalfW, seamY)
                        quadraticTo(
                            centerX, seamY + seamCurveDrop,
                            centerX + seamHalfW, seamY
                        )
                    }
                    val catchLightPath = Path().apply {
                        moveTo(centerX - seamHalfW + dp3, seamY + dp1_2)
                        quadraticTo(
                            centerX, seamY + seamCurveDrop + dp1_2,
                            centerX + seamHalfW - dp3, seamY + dp1_2
                        )
                    }

                    // 8. Stationary Lower Half Pointer Triangle (▲)
                    val triangleApexY = seamY + seamCurveDrop + dp3
                    val triangleHeight = dp8
                    val triangleHalfWidth = dp5
                    val pointerTriangle = Path().apply {
                        moveTo(centerX, triangleApexY)
                        lineTo(centerX + triangleHalfWidth, triangleApexY + triangleHeight)
                        lineTo(centerX - triangleHalfWidth, triangleApexY + triangleHeight)
                        close()
                    }

                    // 9. Precomputed Branding/Status text offsets
                    val textStartY = triangleApexY + triangleHeight + dp8
                    val brandPos1 = Offset(centerX - brandLayout1.size.width / 2f, textStartY)
                    val brandPos2 = Offset(
                        centerX - brandLayout2.size.width / 2f,
                        textStartY + brandLayout1.size.height + dp2
                    )

                    val cylinderRadiusX = seamHalfW * 0.95f
                    val visibleAngleRad = 85f * (PI.toFloat() / 180f)

                    onDrawBehind {
                        // 1. Soft ground contact shadow underneath base
                        drawOval(
                            brush = shadowBrush,
                            topLeft = shadowTopLeft,
                            size = shadowSize
                        )

                        // Clip all lighting and details strictly inside the opaque 3D egg silhouette
                        clipPath(eggPath) {
                            // 3. Satin Matte-Black Base Fill
                            drawRect(brush = baseFillBrush, size = size)

                            // 4. Primary Vertical-Elliptical Studio Specular Softbox Highlight
                            drawOval(
                                brush = specularPrimaryBrush,
                                topLeft = specularPrimaryTopLeft,
                                size = specularPrimarySize
                            )

                            // 5. Secondary Studio Specular Fill Highlight
                            drawOval(
                                brush = specularSecondaryBrush,
                                topLeft = specularSecondaryTopLeft,
                                size = specularSecondarySize
                            )

                            // Subtle Outer Edge Rim Shadow Vignette (gives spherical volume)
                            drawRect(brush = rimShadowBrush, size = size)

                            // Dark core line of seam groove
                            drawPath(
                                path = seamPath,
                                color = SeamGrooveDark,
                                style = seamStroke
                            )

                            // Subtle bottom catch-light capturing light on lower lip
                            drawPath(
                                path = catchLightPath,
                                color = if (isRingingState) {
                                    MintGlow.copy(alpha = glowAlphaState.value)
                                } else {
                                    SeamCatchDefaultColor
                                },
                                style = catchLightStroke
                            )

                            // 7. 3D Cylindrical Rotating Scale Band (Immediately ABOVE the seam on the Upper Dome)
                            val displayMinutes = if (isDragging) dragMinutesAccumulator else currentMinutesState
                            val maxMins = maxMinutesState
                            val anglePerMinute = (2f * PI.toFloat()) / maxMins.toFloat().coerceAtLeast(1f)

                            val minMinute = (displayMinutes - 18).toInt().coerceAtLeast(0)
                            val maxMinute = (displayMinutes + 18).toInt().coerceAtMost(maxMins)

                            for (m in minMinute..maxMinute) {
                                val deltaMinutes = m - displayMinutes
                                val theta = deltaMinutes * anglePerMinute

                                if (abs(theta) <= visibleAngleRad) {
                                    val cosTheta = cos(theta)
                                    val sinTheta = sin(theta)

                                    val x = centerX + cylinderRadiusX * sinTheta
                                    val yBase = seamY - dp4 + seamCurveDrop * cosTheta
                                    val alpha = (cosTheta.coerceIn(0f, 1f)).pow(1.35f)

                                    val isFiveMin = m % 5 == 0

                                    if (isFiveMin) {
                                        // Bold rectangular block for 5-minute ticks
                                        val tickH = dp14 * (0.80f + 0.20f * cosTheta)
                                        val tickW = (dp2_8 * cosTheta).coerceAtLeast(1.2f)

                                        drawRect(
                                            color = TickBlockWhite.copy(alpha = alpha),
                                            topLeft = Offset(x - tickW / 2f, yBase - tickH),
                                            size = Size(tickW, tickH)
                                        )

                                        // Bold crisp white uppercase numeral label directly above 5-min block
                                        val baseLayout = tickLayouts[m]
                                        if (baseLayout != null) {
                                            val textScale = cosTheta.coerceAtLeast(0.65f)
                                            val scaledW = baseLayout.size.width * textScale
                                            val scaledH = baseLayout.size.height * textScale
                                            withTransform({
                                                translate(
                                                    left = x - scaledW / 2f,
                                                    top = yBase - tickH - scaledH - dp2
                                                )
                                                scale(
                                                    scaleX = textScale,
                                                    scaleY = textScale,
                                                    pivot = Offset.Zero
                                                )
                                            }) {
                                                drawText(
                                                    textLayoutResult = baseLayout,
                                                    color = TickBlockWhite,
                                                    alpha = alpha
                                                )
                                            }
                                        }
                                    } else {
                                        // Thinner, shorter bar for 1-minute intervals
                                        val tickH = dp8 * (0.80f + 0.20f * cosTheta)
                                        val tickW = (dp1_5 * cosTheta).coerceAtLeast(0.8f)

                                        drawRect(
                                            color = TickSubWhite.copy(alpha = alpha * 0.85f),
                                            topLeft = Offset(x - tickW / 2f, yBase - tickH),
                                            size = Size(tickW, tickH)
                                        )
                                    }
                                }
                            }

                            // 8. Stationary Pointer Triangle
                            drawPath(
                                path = pointerTriangle,
                                color = TickBlockWhite
                            )

                            // 9. Compact Stacked Uppercase White Branding/Status Text below Pointer (▲)
                            drawText(textLayoutResult = brandLayout1, topLeft = brandPos1)
                            drawText(textLayoutResult = brandLayout2, topLeft = brandPos2)
                        }
                    }
                }
        )
    }
}

