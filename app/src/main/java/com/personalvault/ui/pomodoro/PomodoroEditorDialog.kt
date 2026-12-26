package com.personalvault.ui.pomodoro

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personalvault.data.local.entity.HabitEntity
import com.personalvault.domain.pomodoro.model.PomodoroTimer

private val ObsidianBg = Color(0xFF0D0E12)
private val CardBg = Color(0xFF16171D)
private val MintAccent = Color(0xFF32D7C0)
private val SteelBg = Color(0xFF22252F)
private val TextWhite = Color(0xFFF5F5F7)
private val TextMuted = Color(0xFF8E92A8)

@Composable
fun PomodoroEditorDialog(
    initialTimer: PomodoroTimer?,
    availableHabits: List<HabitEntity>,
    onDismiss: () -> Unit,
    onSave: (PomodoroTimer) -> Unit
) {
    var name by remember { mutableStateOf(initialTimer?.name ?: "Focus Block") }
    var durationMinutesText by remember {
        mutableStateOf(((initialTimer?.durationSeconds ?: (25 * 60)) / 60).toString())
    }
    var vibrate by remember { mutableStateOf(initialTimer?.vibrate ?: true) }
    var selectedHabitId by remember { mutableStateOf(initialTimer?.linkedHabitId) }
    var isHabitDropdownExpanded by remember { mutableStateOf(false) }

    val selectedHabit = availableHabits.firstOrNull { it.id == selectedHabitId }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardBg,
        title = {
            Text(
                text = if (initialTimer == null) "New Pomodoro Timer" else "Edit Pomodoro Timer",
                color = TextWhite,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Name Input
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Timer Name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MintAccent,
                        unfocusedBorderColor = SteelBg,
                        focusedLabelColor = MintAccent,
                        unfocusedLabelColor = TextMuted,
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Duration Input (in minutes)
                OutlinedTextField(
                    value = durationMinutesText,
                    onValueChange = { input ->
                        if (input.all { it.isDigit() }) {
                            durationMinutesText = input
                        }
                    },
                    label = { Text("Duration (minutes)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MintAccent,
                        unfocusedBorderColor = SteelBg,
                        focusedLabelColor = MintAccent,
                        unfocusedLabelColor = TextMuted,
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Vibrate switch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Vibrate on Complete",
                        color = TextWhite,
                        fontSize = 14.sp
                    )
                    Switch(
                        checked = vibrate,
                        onCheckedChange = { vibrate = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MintAccent,
                            checkedTrackColor = CardBg,
                            uncheckedThumbColor = TextMuted,
                            uncheckedTrackColor = SteelBg
                        )
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Habit Link Picker
                Text(
                    text = "Link to Habit (Optional)",
                    color = TextMuted,
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(6.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(SteelBg)
                        .border(1.dp, Color(0xFF2E3342), RoundedCornerShape(8.dp))
                        .clickable { isHabitDropdownExpanded = true }
                        .padding(horizontal = 12.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = selectedHabit?.name ?: "None (Unlinked)",
                        color = if (selectedHabit != null) MintAccent else TextWhite,
                        fontSize = 14.sp
                    )

                    DropdownMenu(
                        expanded = isHabitDropdownExpanded,
                        onDismissRequest = { isHabitDropdownExpanded = false },
                        modifier = Modifier.background(CardBg)
                    ) {
                        DropdownMenuItem(
                            text = { Text("None (Unlinked)", color = TextMuted) },
                            onClick = {
                                selectedHabitId = null
                                isHabitDropdownExpanded = false
                            }
                        )
                        availableHabits.forEach { habit ->
                            DropdownMenuItem(
                                text = { Text(habit.name, color = TextWhite) },
                                onClick = {
                                    selectedHabitId = habit.id
                                    isHabitDropdownExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val minutes = durationMinutesText.toIntOrNull()?.coerceIn(1, 480) ?: 25
                    val updated = PomodoroTimer(
                        id = initialTimer?.id ?: 0L,
                        name = name.ifBlank { "Focus Block" },
                        durationSeconds = minutes * 60,
                        soundUri = initialTimer?.soundUri,
                        vibrate = vibrate,
                        linkedHabitId = selectedHabitId,
                        sortOrder = initialTimer?.sortOrder ?: 0
                    )
                    onSave(updated)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MintAccent,
                    contentColor = ObsidianBg
                ),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextMuted)
            }
        }
    )
}

