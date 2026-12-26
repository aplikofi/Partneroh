package com.personalvault.ui.alarm

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.personalvault.domain.alarm.model.ChallengeDifficulty
import com.personalvault.domain.alarm.model.ChallengeType
import com.personalvault.domain.alarm.puzzle.MathPuzzleGenerator
import com.personalvault.domain.alarm.puzzle.MemoryGridGenerator
import kotlinx.coroutines.delay

private val ObsidianBg = Color(0xFF0D0E12)
private val CardSurface = Color(0xFF16171D)
private val ElevatedPill = Color(0xFF22252F)
private val MintAccent = Color(0xFF32D7C0)
private val OnMint = Color(0xFF003831)
private val CoralRed = Color(0xFFFF5A5F)

/**
 * Interactive one-round puzzle preview dialog launched from [AlarmEditorSheet] so users can
 * test the configured [ChallengeType] and [ChallengeDifficulty] before saving.
 */
@Composable
fun ChallengePreviewDialog(
    challengeType: ChallengeType,
    difficulty: ChallengeDifficulty,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = CardSurface,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, ElevatedPill),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = if (challengeType == ChallengeType.MATH) {
                        "Test Math Challenge"
                    } else {
                        "Test Memory Grid"
                    },
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Difficulty: ${difficulty.name.lowercase().replaceFirstChar { it.uppercase() }}",
                    color = MintAccent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )

                when (challengeType) {
                    ChallengeType.MATH -> MathPreviewBody(difficulty = difficulty)
                    ChallengeType.MEMORY_GRID -> MemoryGridPreviewBody(difficulty = difficulty)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(text = "Close", color = Color(0xFF8E92A2))
                    }
                }
            }
        }
    }
}

@Composable
private fun MathPreviewBody(difficulty: ChallengeDifficulty) {
    var roundKey by remember { mutableIntStateOf(0) }
    val problem = remember(difficulty, roundKey) {
        MathPuzzleGenerator.generate(difficulty)
    }
    var answerInput by remember(roundKey) { mutableStateOf("") }
    var feedback by remember(roundKey) { mutableStateOf<Boolean?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(ObsidianBg)
                .padding(vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = problem.expression,
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold
            )
        }

        OutlinedTextField(
            value = answerInput,
            onValueChange = { input ->
                if (input.all { it.isDigit() }) {
                    answerInput = input
                    feedback = null
                }
            },
            label = { Text("Your answer") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MintAccent,
                unfocusedBorderColor = ElevatedPill,
                focusedLabelColor = MintAccent,
                unfocusedLabelColor = Color(0xFF8E92A2),
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedContainerColor = ElevatedPill,
                unfocusedContainerColor = ElevatedPill
            ),
            modifier = Modifier.fillMaxWidth()
        )

        feedback?.let { isCorrect ->
            Text(
                text = if (isCorrect) "Correct! Challenge solved." else "Not quite — try again.",
                color = if (isCorrect) MintAccent else CoralRed,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = { roundKey++ },
                border = BorderStroke(1.dp, ElevatedPill),
                modifier = Modifier.weight(1f)
            ) {
                Text("New Problem", color = Color.White)
            }
            Button(
                onClick = {
                    val parsed = answerInput.toIntOrNull()
                    feedback = parsed != null && parsed == problem.answer
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MintAccent,
                    contentColor = OnMint
                ),
                modifier = Modifier.weight(1f)
            ) {
                Text("Check", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun MemoryGridPreviewBody(difficulty: ChallengeDifficulty) {
    var roundKey by remember { mutableIntStateOf(0) }
    val puzzle = remember(difficulty, roundKey) {
        MemoryGridGenerator.generate(difficulty)
    }
    var isMemorizing by remember(roundKey) { mutableStateOf(true) }
    var selectedIndices by remember(roundKey) { mutableStateOf(emptySet<Int>()) }
    var feedback by remember(roundKey) { mutableStateOf<Boolean?>(null) }

    LaunchedEffect(roundKey) {
        isMemorizing = true
        delay(1_600L)
        isMemorizing = false
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = when {
                isMemorizing -> "Memorize the highlighted tiles..."
                feedback == true -> "Pattern matched!"
                feedback == false -> "Incorrect pattern — adjust your selection or retry."
                else -> "Tap the ${puzzle.targetIndices.size} tiles you saw."
            },
            color = when (feedback) {
                true -> MintAccent
                false -> CoralRed
                null -> Color(0xFF8E92A2)
            },
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(ObsidianBg)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            for (row in 0 until puzzle.gridSize) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (col in 0 until puzzle.gridSize) {
                        val index = row * puzzle.gridSize + col
                        val isHighlighted = if (isMemorizing) {
                            index in puzzle.targetIndices
                        } else {
                            index in selectedIndices
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isHighlighted) MintAccent else ElevatedPill)
                                .clickable(enabled = !isMemorizing) {
                                    feedback = null
                                    selectedIndices = if (index in selectedIndices) {
                                        selectedIndices - index
                                    } else {
                                        selectedIndices + index
                                    }
                                }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(2.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = { roundKey++ },
                border = BorderStroke(1.dp, ElevatedPill),
                modifier = Modifier.weight(1f)
            ) {
                Text("Replay", color = Color.White)
            }
            Button(
                onClick = {
                    feedback = puzzle.validateSelection(selectedIndices)
                },
                enabled = !isMemorizing,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MintAccent,
                    contentColor = OnMint
                ),
                modifier = Modifier.weight(1f)
            ) {
                Text("Verify", fontWeight = FontWeight.Bold)
            }
        }
    }
}

