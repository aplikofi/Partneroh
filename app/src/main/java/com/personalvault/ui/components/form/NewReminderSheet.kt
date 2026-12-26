package com.personalvault.ui.components.form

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personalvault.ui.theme.CrispWhite
import com.personalvault.ui.theme.DeepObsidian
import com.personalvault.ui.theme.ElevatedSteel
import com.personalvault.ui.theme.FocusEmerald
import com.personalvault.ui.theme.SlateGraphite
import com.personalvault.ui.theme.SlateGray
import com.personalvault.ui.theme.TacticalAmber
import java.time.LocalTime
import java.util.Locale

/**
 * "New reminder" Modal Bottom Sheet matching `_design_ref/Reminder Creation.jpeg` 1:1
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewReminderSheet(
    initialHour: Int? = null,
    initialMinute: Int? = null,
    initialType: String = "Notification",
    initialSound: Boolean = true,
    initialVibration: Boolean = true,
    onSaveReminder: (hour: Int, minute: Int, type: String, sound: Boolean, vibration: Boolean) -> Unit,
    onDismissRequest: () -> Unit,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
) {
    // Dynamic default: current device time rounded to next hour
    val now = remember { LocalTime.now() }
    val defaultHour = remember { initialHour ?: ((now.hour + 1) % 24) }
    val defaultMinute = remember { initialMinute ?: 0 }

    var hour by remember { mutableIntStateOf(defaultHour) }
    var minute by remember { mutableIntStateOf(defaultMinute) }
    var reminderType by remember { mutableStateOf(initialType) }
    var soundEnabled by remember { mutableStateOf(initialSound) }
    var vibrationEnabled by remember { mutableStateOf(initialVibration) }

    var showTimePicker by remember { mutableStateOf(false) }

    fun format12Hour(h: Int, m: Int): String {
        val period = if (h >= 12) "PM" else "AM"
        val h12 = when (val mod = h % 12) {
            0 -> 12
            else -> mod
        }
        return String.format(Locale.getDefault(), "%d:%02d %s", h12, m, period)
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = DeepObsidian,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 24.dp, bottom = 36.dp)
        ) {
            // HEADER ROW: "New reminder" + Circular Close (✕) Button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "New reminder",
                    color = CrispWhite,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(ElevatedSteel)
                        .clickable(onClick = onDismissRequest),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = FormIcons.Close,
                        contentDescription = "Close",
                        tint = CrispWhite,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // UPPER GROUPED CARD: Reminder time & Reminder type
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(SlateGraphite)
                    .border(1.dp, ElevatedSteel, RoundedCornerShape(16.dp))
            ) {
                // Row 1: Reminder time
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showTimePicker = true }
                        .padding(horizontal = 16.dp, vertical = 18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Reminder time",
                        color = CrispWhite,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = format12Hour(hour, minute),
                            color = CrispWhite,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Icon(
                            imageVector = FormIcons.ChevronRight,
                            contentDescription = null,
                            tint = SlateGray,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                HorizontalDivider(
                    color = ElevatedSteel.copy(alpha = 0.5f),
                    thickness = 1.dp,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                // Row 2: Reminder type
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            reminderType = if (reminderType == "Notification") "Alarm" else "Notification"
                        }
                        .padding(horizontal = 16.dp, vertical = 18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Reminder type",
                        color = CrispWhite,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = reminderType,
                            color = if (reminderType == "Alarm") TacticalAmber else CrispWhite,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Icon(
                            imageVector = FormIcons.ChevronRight,
                            contentDescription = null,
                            tint = SlateGray,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // LOWER GROUPED CARD: Sound & Vibration toggles
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(SlateGraphite)
                    .border(1.dp, ElevatedSteel, RoundedCornerShape(16.dp))
            ) {
                // Row 1: Sound toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = FormIcons.Speaker,
                            contentDescription = null,
                            tint = if (soundEnabled) FocusEmerald else SlateGray,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Sound",
                            color = CrispWhite,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Switch(
                        checked = soundEnabled,
                        onCheckedChange = { soundEnabled = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = CrispWhite,
                            checkedTrackColor = FocusEmerald,
                            uncheckedThumbColor = SlateGray,
                            uncheckedTrackColor = ElevatedSteel
                        )
                    )
                }

                HorizontalDivider(
                    color = ElevatedSteel.copy(alpha = 0.5f),
                    thickness = 1.dp,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                // Row 2: Vibration toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = FormIcons.Vibration,
                            contentDescription = null,
                            tint = if (vibrationEnabled) FocusEmerald else SlateGray,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Vibration",
                            color = CrispWhite,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Switch(
                        checked = vibrationEnabled,
                        onCheckedChange = { vibrationEnabled = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = CrispWhite,
                            checkedTrackColor = FocusEmerald,
                            uncheckedThumbColor = SlateGray,
                            uncheckedTrackColor = ElevatedSteel
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // BOTTOM FULL-WIDTH SAVE BUTTON
            Button(
                onClick = {
                    onSaveReminder(hour, minute, reminderType, soundEnabled, vibrationEnabled)
                    onDismissRequest()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(26.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = FocusEmerald,
                    contentColor = DeepObsidian
                )
            ) {
                Text(
                    text = "Save",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    if (showTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = hour,
            initialMinute = minute,
            is24Hour = false
        )

        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        hour = timePickerState.hour
                        minute = timePickerState.minute
                        showTimePicker = false
                    }
                ) {
                    Text("OK", color = FocusEmerald, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text("Cancel", color = SlateGray)
                }
            },
            text = {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TimePicker(
                        state = timePickerState,
                        colors = TimePickerDefaults.colors(
                            clockDialColor = ElevatedSteel,
                            clockDialSelectedContentColor = DeepObsidian,
                            clockDialUnselectedContentColor = CrispWhite,
                            selectorColor = FocusEmerald,
                            containerColor = SlateGraphite,
                            periodSelectorBorderColor = ElevatedSteel,
                            periodSelectorSelectedContainerColor = FocusEmerald,
                            periodSelectorUnselectedContainerColor = ElevatedSteel,
                            periodSelectorSelectedContentColor = DeepObsidian,
                            periodSelectorUnselectedContentColor = CrispWhite,
                            timeSelectorSelectedContainerColor = FocusEmerald,
                            timeSelectorUnselectedContainerColor = ElevatedSteel,
                            timeSelectorSelectedContentColor = DeepObsidian,
                            timeSelectorUnselectedContentColor = CrispWhite
                        )
                    )
                }
            },
            containerColor = SlateGraphite,
            shape = RoundedCornerShape(20.dp)
        )
    }
}

