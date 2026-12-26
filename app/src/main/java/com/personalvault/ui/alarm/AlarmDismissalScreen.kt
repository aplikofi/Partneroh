package com.personalvault.ui.alarm

import android.text.format.DateFormat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personalvault.domain.alarm.model.ChallengeType
import com.personalvault.domain.alarm.puzzle.MathProblem
import com.personalvault.domain.alarm.puzzle.MemoryGridPuzzle
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ObsidianBg = Color(0xFF0D0E12)
private val CardSurface = Color(0xFF16171D)
private val ElevatedPill = Color(0xFF22252F)
private val MintAccent = Color(0xFF32D7C0)
private val OnMint = Color(0xFF003831)
private val CoralRed = Color(0xFFFF5A5F)
private val MutedText = Color(0xFF8E92A2)

/**
 * Full-screen lockscreen dismissal UI. Strictly contains zero snooze, dismiss, or skip buttons;
 * the alarm can only be silenced by completing every configured challenge round.
 */
@Composable
fun AlarmDismissalScreen(
    uiState: AlarmDismissalUiState,
    muteRemainingSeconds: Int,
    onMathDigit: (Char) -> Unit,
    onMathBackspace: () -> Unit,
    onMathClear: () -> Unit,
    onMathSubmit: () -> Unit,
    onMemoryTileTap: (Int) -> Unit,
    onReplayPattern: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val use24Hour = remember(context) { DateFormat.is24HourFormat(context) }

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            val millisToNextSecond = 1_000L - (nowMillis % 1_000L)
            delay(millisToNextSecond.coerceIn(200L, 1_000L))
        }
    }

    val liveClockText = remember(nowMillis, use24Hour) {
        val pattern = if (use24Hour) "HH:mm" else "h:mm a"
        Instant.ofEpochMilli(nowMillis)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern(pattern, Locale.getDefault()))
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .systemBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        val alarm = uiState.alarm
        if (alarm == null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MintAccent)
            }
            return@Box
        }

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // 1. Header: Live Clock, Label, Escalation Badge & Round Progress
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (uiState.isEscalation) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(CoralRed.copy(alpha = 0.18f))
                            .border(1.dp, CoralRed.copy(alpha = 0.7f), RoundedCornerShape(50))
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "WAKE-UP CHECK FAILED — ESCALATED",
                            color = CoralRed,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.7.sp
                        )
                    }
                }

                Text(
                    text = liveClockText,
                    color = Color.White,
                    fontSize = 48.sp,
                    fontWeight = FontWeight.Bold,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )

                Text(
                    text = alarm.label.ifBlank { "Alarm" },
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(ElevatedPill)
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Challenge ${uiState.currentRound} of ${uiState.totalRounds}",
                            color = MintAccent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                    }
                }

                // 2. Audio-Mute Countdown Indicator
                AudioMuteIndicator(muteRemainingSeconds = muteRemainingSeconds)
            }

            // 3. Challenge Content (Math or Memory Grid)
            when (alarm.challengeType) {
                ChallengeType.MATH -> {
                    MathChallengeSection(
                        problem = uiState.currentMathProblem,
                        mathInput = uiState.mathInput,
                        isErrorShake = uiState.isErrorShake,
                        isCompleting = uiState.isCompleting,
                        onDigit = onMathDigit,
                        onBackspace = onMathBackspace,
                        onClear = onMathClear,
                        onSubmit = onMathSubmit
                    )
                }

                ChallengeType.MEMORY_GRID -> {
                    MemoryGridChallengeSection(
                        puzzle = uiState.currentMemoryPuzzle,
                        phase = uiState.memoryPhase,
                        selectedIndices = uiState.selectedTileIndices,
                        wrongTileIndex = uiState.wrongTileIndex,
                        isCompleting = uiState.isCompleting,
                        onTileTap = onMemoryTileTap,
                        onReplayPattern = onReplayPattern
                    )
                }
            }
        }
    }
}

@Composable
private fun AudioMuteIndicator(muteRemainingSeconds: Int) {
    val isMuted = muteRemainingSeconds > 0
    val animatedProgress by animateFloatAsState(
        targetValue = if (isMuted) (muteRemainingSeconds.coerceIn(0, 12) / 12f) else 0f,
        label = "muteProgress"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(if (isMuted) MintAccent.copy(alpha = 0.16f) else CoralRed.copy(alpha = 0.14f))
                .padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
            Text(
                text = if (isMuted) {
                    "Audio paused while solving • ${muteRemainingSeconds}s"
                } else {
                    "Tap below to pause audio while solving"
                },
                color = if (isMuted) MintAccent else CoralRed,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
        }

        if (isMuted) {
            LinearProgressIndicator(
                progress = { animatedProgress },
                color = MintAccent,
                trackColor = ElevatedPill,
                modifier = Modifier
                    .fillMaxWidth(0.7f)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
            )
        }
    }
}

@Composable
private fun MathChallengeSection(
    problem: MathProblem?,
    mathInput: String,
    isErrorShake: Boolean,
    isCompleting: Boolean,
    onDigit: (Char) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onSubmit: () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        // Problem + Answer Box Card
        Surface(
            color = CardSurface,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, ElevatedPill),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = problem?.let { "${it.expression} = ?" } ?: "",
                    color = Color.White,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(ElevatedPill)
                        .border(
                            width = 2.dp,
                            color = when {
                                isErrorShake -> CoralRed
                                mathInput.isNotEmpty() -> MintAccent
                                else -> Color.Transparent
                            },
                            shape = RoundedCornerShape(14.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = mathInput.ifEmpty { "Enter answer" },
                        color = if (mathInput.isEmpty()) MutedText else Color.White,
                        fontSize = if (mathInput.isEmpty()) 16.sp else 26.sp,
                        fontWeight = FontWeight.Bold,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }
            }
        }

        // Built-in 3x4 Tactile Keypad (no system soft keyboard)
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            val digitRows = listOf(
                listOf('1', '2', '3'),
                listOf('4', '5', '6'),
                listOf('7', '8', '9')
            )
            digitRows.forEach { rowDigits ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    rowDigits.forEach { digit ->
                        KeypadKey(
                            label = digit.toString(),
                            containerColor = CardSurface,
                            contentColor = Color.White,
                            enabled = !isCompleting,
                            onClick = { onDigit(digit) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                KeypadKey(
                    label = "⌫",
                    containerColor = ElevatedPill,
                    contentColor = Color.White,
                    enabled = !isCompleting,
                    onClick = onBackspace,
                    onLongClick = onClear,
                    modifier = Modifier.weight(1f)
                )
                KeypadKey(
                    label = "0",
                    containerColor = CardSurface,
                    contentColor = Color.White,
                    enabled = !isCompleting,
                    onClick = { onDigit('0') },
                    modifier = Modifier.weight(1f)
                )
                KeypadKey(
                    label = "Submit",
                    containerColor = MintAccent,
                    contentColor = OnMint,
                    enabled = !isCompleting && mathInput.isNotEmpty(),
                    onClick = onSubmit,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun KeypadKey(
    label: String,
    containerColor: Color,
    contentColor: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null
) {
    Surface(
        color = if (enabled) containerColor else containerColor.copy(alpha = 0.45f),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .height(60.dp)
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                enabled = enabled,
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                color = if (enabled) contentColor else contentColor.copy(alpha = 0.5f),
                fontSize = if (label.length > 2) 15.sp else 22.sp,
                fontWeight = FontWeight.Bold,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
        }
    }
}

@Composable
private fun MemoryGridChallengeSection(
    puzzle: MemoryGridPuzzle?,
    phase: MemoryPhase,
    selectedIndices: Set<Int>,
    wrongTileIndex: Int?,
    isCompleting: Boolean,
    onTileTap: (Int) -> Unit,
    onReplayPattern: () -> Unit
) {
    if (puzzle == null) return

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        val phaseBanner = when (phase) {
            MemoryPhase.MEMORIZING -> "Memorize the pattern..."
            MemoryPhase.RECALLING ->
                "Tap the highlighted tiles (${selectedIndices.size}/${puzzle.targetIndices.size})"
            MemoryPhase.ERROR_FEEDBACK -> "Wrong tile — watch the pattern again"
        }
        val phaseColor = when (phase) {
            MemoryPhase.MEMORIZING -> MintAccent
            MemoryPhase.RECALLING -> Color.White
            MemoryPhase.ERROR_FEEDBACK -> CoralRed
        }

        Text(
            text = phaseBanner,
            color = phaseColor,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )

        Surface(
            color = CardSurface,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(
                width = 1.5.dp,
                color = if (phase == MemoryPhase.ERROR_FEEDBACK) CoralRed else ElevatedPill
            ),
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (row in 0 until puzzle.gridSize) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (col in 0 until puzzle.gridSize) {
                            val index = row * puzzle.gridSize + col
                            val isWrong = phase == MemoryPhase.ERROR_FEEDBACK && wrongTileIndex == index
                            val isLit = when (phase) {
                                MemoryPhase.MEMORIZING -> index in puzzle.targetIndices
                                MemoryPhase.RECALLING -> index in selectedIndices
                                MemoryPhase.ERROR_FEEDBACK -> index in selectedIndices
                            }
                            val tileColor = when {
                                isWrong -> CoralRed
                                isLit -> MintAccent
                                else -> ElevatedPill
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(tileColor)
                                    .clickable(
                                        enabled = !isCompleting && phase == MemoryPhase.RECALLING,
                                        onClick = { onTileTap(index) }
                                    )
                            )
                        }
                    }
                }
            }
        }

        OutlinedButton(
            onClick = onReplayPattern,
            enabled = !isCompleting,
            border = BorderStroke(1.dp, MintAccent),
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Replay Pattern",
                color = MintAccent,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
