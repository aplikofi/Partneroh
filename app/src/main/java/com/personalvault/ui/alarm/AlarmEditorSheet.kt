package com.personalvault.ui.alarm

import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personalvault.data.local.entity.HabitEntity
import com.personalvault.domain.alarm.model.Alarm
import com.personalvault.domain.alarm.model.ChallengeDifficulty
import com.personalvault.domain.alarm.model.ChallengeType
import com.personalvault.ui.components.form.FormIcons
import com.personalvault.ui.security.BiometricLockManager
import java.time.DayOfWeek

private val ObsidianBg = Color(0xFF0D0E12)
private val CardSurface = Color(0xFF16171D)
private val ElevatedInput = Color(0xFF22252F)
private val MintAccent = Color(0xFF32D7C0)
private val OnMint = Color(0xFF003831)
private val MutedText = Color(0xFF8E92A2)

private val WEEKDAYS_ORDERED = listOf(
    DayOfWeek.MONDAY to "M",
    DayOfWeek.TUESDAY to "T",
    DayOfWeek.WEDNESDAY to "W",
    DayOfWeek.THURSDAY to "T",
    DayOfWeek.FRIDAY to "F",
    DayOfWeek.SATURDAY to "S",
    DayOfWeek.SUNDAY to "S"
)

private val WAKE_UP_DELAY_PRESETS = listOf(0, 3, 5, 10, 15)
private val WAKE_UP_TIMEOUT_PRESETS = listOf(60, 90)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AlarmEditorSheet(
    editorState: AlarmEditorState,
    availableHabits: List<HabitEntity>,
    onDismiss: () -> Unit,
    onSave: (Alarm) -> Unit
) {
    val context = LocalContext.current
    val initialAlarm = editorState.alarm
    val is24Hour = remember(context) { DateFormat.is24HourFormat(context) }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val timePickerState = rememberTimePickerState(
        initialHour = initialAlarm.hour,
        initialMinute = initialAlarm.minute,
        is24Hour = is24Hour
    )

    var daysMask by rememberSaveable(initialAlarm) { mutableIntStateOf(initialAlarm.daysOfWeekMask) }
    var label by rememberSaveable(initialAlarm) { mutableStateOf(initialAlarm.label) }
    var ringtoneUri by rememberSaveable(initialAlarm) { mutableStateOf(initialAlarm.ringtoneUri) }
    var vibrate by rememberSaveable(initialAlarm) { mutableStateOf(initialAlarm.vibrate) }
    var challengeType by rememberSaveable(initialAlarm) { mutableStateOf(initialAlarm.challengeType) }
    var challengeDifficulty by rememberSaveable(initialAlarm) { mutableStateOf(initialAlarm.challengeDifficulty) }
    var challengeCount by rememberSaveable(initialAlarm) { mutableIntStateOf(initialAlarm.challengeCount) }
    var wakeUpDelayMinutes by rememberSaveable(initialAlarm) {
        mutableIntStateOf(initialAlarm.wakeUpCheckDelayMinutes)
    }
    var wakeUpTimeoutSeconds by rememberSaveable(initialAlarm) {
        mutableIntStateOf(initialAlarm.wakeUpCheckTimeoutSeconds)
    }
    var linkedHabitId by rememberSaveable(initialAlarm) { mutableStateOf(initialAlarm.linkedHabitId) }

    var showChallengePreview by remember { mutableStateOf(false) }
    var habitMenuExpanded by remember { mutableStateOf(false) }

    val ringtoneTitle = remember(ringtoneUri, context) {
        if (ringtoneUri == null) {
            "Default (Settings)"
        } else {
            runCatching {
                RingtoneManager.getRingtone(context, Uri.parse(ringtoneUri))?.getTitle(context)
            }.getOrNull()?.takeIf { it.isNotBlank() } ?: "Custom ringtone"
        }
    }

    val ringtonePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            @Suppress("DEPRECATION")
            val pickedUri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            } else {
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            ringtoneUri = if (pickedUri == null || RingtoneManager.isDefault(pickedUri)) {
                null
            } else {
                pickedUri.toString()
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianBg,
        contentColor = Color.White,
        dragHandle = null
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top sheet header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CardSurface)
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (editorState.isEditing) "Edit Alarm" else "New Puzzle Alarm",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Icon(
                    imageVector = FormIcons.Close,
                    contentDescription = "Close",
                    tint = MutedText,
                    modifier = Modifier
                        .size(22.dp)
                        .clickable(onClick = onDismiss)
                )
            }

            // Scrollable configuration body
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Time Picker Card
                EditorSectionCard {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        TimePicker(
                            state = timePickerState,
                            colors = TimePickerDefaults.colors(
                                clockDialColor = ElevatedInput,
                                clockDialSelectedContentColor = OnMint,
                                clockDialUnselectedContentColor = Color.White,
                                selectorColor = MintAccent,
                                containerColor = CardSurface,
                                periodSelectorBorderColor = ElevatedInput,
                                periodSelectorSelectedContainerColor = MintAccent.copy(alpha = 0.22f),
                                periodSelectorUnselectedContainerColor = ElevatedInput,
                                periodSelectorSelectedContentColor = MintAccent,
                                periodSelectorUnselectedContentColor = MutedText,
                                timeSelectorSelectedContainerColor = MintAccent.copy(alpha = 0.22f),
                                timeSelectorUnselectedContainerColor = ElevatedInput,
                                timeSelectorSelectedContentColor = MintAccent,
                                timeSelectorUnselectedContentColor = Color.White
                            )
                        )
                    }
                }

                // Repeat Days Selector
                EditorSectionCard {
                    SectionLabel("REPEAT DAYS")
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        WEEKDAYS_ORDERED.forEach { (day, shortLabel) ->
                            val bit = Alarm.dayBit(day)
                            val isSelected = (daysMask and bit) != 0
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(if (isSelected) MintAccent else ElevatedInput)
                                    .clickable {
                                        daysMask = if (isSelected) daysMask and bit.inv() else daysMask or bit
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = shortLabel,
                                    color = if (isSelected) OnMint else Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (daysMask == 0) "One-time alarm" else "Repeats weekly on selected days",
                        color = MutedText,
                        fontSize = 12.sp
                    )
                }

                // Label, Sound & Vibration
                EditorSectionCard {
                    SectionLabel("LABEL & SOUND")
                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = label,
                        onValueChange = { label = it },
                        placeholder = { Text("Alarm label (optional)", color = MutedText) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MintAccent,
                            unfocusedBorderColor = ElevatedInput,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedContainerColor = ElevatedInput,
                            unfocusedContainerColor = ElevatedInput
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ElevatedInput)
                            .clickable {
                                BiometricLockManager.suppressNextRelock()
                                val existingUri = ringtoneUri?.let { runCatching { Uri.parse(it) }.getOrNull() }
                                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                                val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Select Alarm Ringtone")
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, existingUri)
                                }
                                ringtonePickerLauncher.launch(intent)
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = FormIcons.Speaker,
                                contentDescription = null,
                                tint = MintAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Column {
                                Text(
                                    text = "Ringtone",
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = ringtoneTitle,
                                    color = MutedText,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (ringtoneUri != null) {
                            Text(
                                text = "Reset",
                                color = MintAccent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { ringtoneUri = null }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        } else {
                            Icon(
                                imageVector = FormIcons.ChevronRight,
                                contentDescription = null,
                                tint = MutedText,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = FormIcons.Vibration,
                                contentDescription = null,
                                tint = MintAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Vibrate",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Switch(
                            checked = vibrate,
                            onCheckedChange = { vibrate = it },
                            colors = mintSwitchColors()
                        )
                    }
                }

                // Dismissal Challenge Configurator
                EditorSectionCard {
                    SectionLabel("DISMISSAL CHALLENGE")
                    Spacer(modifier = Modifier.height(10.dp))

                    SegmentedPillRow(
                        options = listOf(
                            ChallengeType.MATH to "Arithmetic Math",
                            ChallengeType.MEMORY_GRID to "Memory Grid"
                        ),
                        selected = challengeType,
                        onSelect = { challengeType = it }
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    SegmentedPillRow(
                        options = listOf(
                            ChallengeDifficulty.EASY to "Easy",
                            ChallengeDifficulty.MEDIUM to "Medium",
                            ChallengeDifficulty.HARD to "Hard"
                        ),
                        selected = challengeDifficulty,
                        onSelect = { challengeDifficulty = it }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Rounds",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            (1..5).forEach { count ->
                                val selected = challengeCount == count
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(if (selected) MintAccent else ElevatedInput)
                                        .clickable { challengeCount = count },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = count.toString(),
                                        color = if (selected) OnMint else Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedButton(
                        onClick = { showChallengePreview = true },
                        border = BorderStroke(1.dp, MintAccent),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Test Challenge",
                            color = MintAccent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Post-Dismissal Wake-Up Check
                EditorSectionCard {
                    SectionLabel("POST-DISMISSAL WAKE-UP CHECK")
                    Spacer(modifier = Modifier.height(10.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        WAKE_UP_DELAY_PRESETS.forEach { presetMinutes ->
                            val isSelected = wakeUpDelayMinutes == presetMinutes
                            val labelText = if (presetMinutes == 0) "Off" else "${presetMinutes}m"
                            SelectableChip(
                                text = labelText,
                                selected = isSelected,
                                onClick = { wakeUpDelayMinutes = presetMinutes }
                            )
                        }
                    }

                    if (wakeUpDelayMinutes > 0) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Response window",
                            color = MutedText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            WAKE_UP_TIMEOUT_PRESETS.forEach { seconds ->
                                SelectableChip(
                                    text = "${seconds}s",
                                    selected = wakeUpTimeoutSeconds == seconds,
                                    onClick = { wakeUpTimeoutSeconds = seconds },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // Optional Habit Link
                EditorSectionCard {
                    SectionLabel("LINKED HABIT (OPTIONAL)")
                    Spacer(modifier = Modifier.height(10.dp))

                    val selectedHabitName = remember(linkedHabitId, availableHabits) {
                        availableHabits.firstOrNull { it.id == linkedHabitId }?.name ?: "None"
                    }

                    Box(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(ElevatedInput)
                                .clickable { habitMenuExpanded = true }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = selectedHabitName,
                                color = if (linkedHabitId != null) MintAccent else Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = FormIcons.ChevronRight,
                                contentDescription = null,
                                tint = MutedText,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = habitMenuExpanded,
                            onDismissRequest = { habitMenuExpanded = false },
                            containerColor = CardSurface
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "None",
                                        color = if (linkedHabitId == null) MintAccent else Color.White
                                    )
                                },
                                onClick = {
                                    linkedHabitId = null
                                    habitMenuExpanded = false
                                }
                            )
                            availableHabits.forEach { habit ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = habit.name,
                                            color = if (linkedHabitId == habit.id) MintAccent else Color.White
                                        )
                                    },
                                    onClick = {
                                        linkedHabitId = habit.id
                                        habitMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (wakeUpDelayMinutes > 0) {
                            "Marks habit complete after passing Wake-Up Check"
                        } else {
                            "Marks habit complete upon alarm dismissal"
                        },
                        color = MutedText,
                        fontSize = 12.sp
                    )
                }
            }

            // Sticky Bottom Bar
            HorizontalDivider(color = ElevatedInput, thickness = 1.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CardSurface)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(text = "Cancel", color = MutedText, fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = {
                        val updatedAlarm = initialAlarm.copy(
                            hour = timePickerState.hour,
                            minute = timePickerState.minute,
                            daysOfWeekMask = daysMask,
                            label = label.trim(),
                            isEnabled = true,
                            ringtoneUri = ringtoneUri,
                            vibrate = vibrate,
                            challengeType = challengeType,
                            challengeDifficulty = challengeDifficulty,
                            challengeCount = challengeCount,
                            wakeUpCheckDelayMinutes = wakeUpDelayMinutes,
                            wakeUpCheckTimeoutSeconds = wakeUpTimeoutSeconds,
                            linkedHabitId = linkedHabitId
                        )
                        onSave(updatedAlarm)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MintAccent,
                        contentColor = OnMint
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.6f)
                        .height(48.dp)
                ) {
                    Text(text = "Save Alarm", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
        }
    }

    if (showChallengePreview) {
        ChallengePreviewDialog(
            challengeType = challengeType,
            difficulty = challengeDifficulty,
            onDismiss = { showChallengePreview = false }
        )
    }
}

@Composable
private fun EditorSectionCard(
    content: @Composable () -> Unit
) {
    Surface(
        color = CardSurface,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            content()
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        color = MutedText,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.8.sp
    )
}

@Composable
private fun <T> SegmentedPillRow(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ElevatedInput)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (isSelected) MintAccent else Color.Transparent)
                    .clickable { onSelect(value) }
                    .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = if (isSelected) OnMint else Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SelectableChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) MintAccent.copy(alpha = 0.2f) else ElevatedInput)
            .border(
                width = 1.dp,
                color = if (selected) MintAccent else Color.Transparent,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (selected) MintAccent else Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
internal fun mintSwitchColors() = SwitchDefaults.colors(
    checkedThumbColor = OnMint,
    checkedTrackColor = MintAccent,
    uncheckedThumbColor = MutedText,
    uncheckedTrackColor = ElevatedInput,
    uncheckedBorderColor = Color.Transparent
)

