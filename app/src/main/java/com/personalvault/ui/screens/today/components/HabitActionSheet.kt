package com.personalvault.ui.screens.today.components

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personalvault.PersonalVaultApp
import com.personalvault.data.local.entity.HabitDailyNoteEntity
import com.personalvault.data.local.entity.HabitEntity
import com.personalvault.ui.components.calendar.SelectDateSheet
import com.personalvault.ui.components.form.FormIcons
import com.personalvault.ui.components.form.FormTextField
import com.personalvault.ui.components.form.NewReminderSheet
import com.personalvault.ui.components.form.getCategoryInfo
import com.personalvault.ui.security.BiometricLockManager
import com.personalvault.ui.theme.CrispWhite
import com.personalvault.ui.theme.ElevatedSteel
import com.personalvault.ui.theme.FocusEmerald
import com.personalvault.ui.theme.SlateGraphite
import com.personalvault.ui.theme.SlateGray
import com.personalvault.ui.util.DateUtils
import com.personalvault.util.ReminderScheduler
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import java.time.LocalDate

private val CoralRed = Color(0xFFEF4444)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitActionSheet(
    habit: HabitEntity,
    selectedDate: LocalDate,
    onNavigateToEdit: (Long) -> Unit,
    onNavigateToStats: (Long) -> Unit,
    onDateSelected: (LocalDate) -> Unit,
    onDismissRequest: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val habitRepository = remember {
        (context.applicationContext as PersonalVaultApp).container.habitRepository
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var showReminderSheet by remember { mutableStateOf(false) }
    var showDescriptionDialog by remember { mutableStateOf(false) }
    var showNoteDialog by remember { mutableStateOf(false) }
    var showCalendarSheet by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    // Completed dates set for the calendar view
    var completedDatesForHabit by remember { mutableStateOf<Set<LocalDate>>(emptySet()) }

    LaunchedEffect(habit.id) {
        val logs = habitRepository.getLogsForHabitStream(habit.id).firstOrNull() ?: emptyList()
        completedDatesForHabit = logs
            .filter { it.status == com.personalvault.data.local.model.LogStatus.COMPLETED }
            .map { DateUtils.toLocalDate(it.dateTimestamp) }
            .toSet()
    }

    val catInfo = getCategoryInfo(habit.category)

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = SlateGraphite,
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 20.dp)
        ) {
            // 1. HEADER ROW matching Habit description.jpeg
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Category icon box
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(catInfo.containerColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = catInfo.icon,
                            contentDescription = habit.category,
                            tint = catInfo.iconColor,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Column {
                        Text(
                            text = habit.name,
                            color = CrispWhite,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        // "Habit" badge pill
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(ElevatedSteel)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (habit.isPeriodicTask) "Periodic Task" else "Habit",
                                color = SlateGray,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                // Close button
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

            Spacer(modifier = Modifier.height(20.dp))

            // 2. GROUPED CARD HOLDING 8 ROWS matching Habit description.jpeg
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(ElevatedSteel.copy(alpha = 0.5f))
            ) {
                // Row 1: Add reminder
                ActionSheetRow(
                    icon = FormIcons.Bell,
                    label = if (habit.reminderEnabled) "Edit reminder" else "Add reminder",
                    onClick = { showReminderSheet = true }
                )

                HorizontalDivider(color = SlateGraphite, thickness = 1.dp)

                // Row 2: Add description ...
                ActionSheetRow(
                    icon = FormIcons.Document,
                    label = if (!habit.description.isNullOrBlank()) "View / edit description ..." else "Add description ...",
                    onClick = { showDescriptionDialog = true }
                )

                HorizontalDivider(color = SlateGraphite, thickness = 1.dp)

                // Row 3: Add note ...
                ActionSheetRow(
                    icon = FormIcons.Note,
                    label = "Add note ...",
                    onClick = { showNoteDialog = true }
                )

                HorizontalDivider(color = SlateGraphite, thickness = 1.dp)

                // Row 4: Calendar
                ActionSheetRow(
                    icon = FormIcons.Calendar,
                    label = "Calendar",
                    onClick = { showCalendarSheet = true }
                )

                HorizontalDivider(color = SlateGraphite, thickness = 1.dp)

                // Row 5: Statistics
                ActionSheetRow(
                    icon = FormIcons.Stats,
                    label = "Statistics",
                    onClick = {
                        onDismissRequest()
                        onNavigateToStats(habit.id)
                    }
                )

                HorizontalDivider(color = SlateGraphite, thickness = 1.dp)

                // Row 6: Share
                ActionSheetRow(
                    icon = FormIcons.Share,
                    label = "Share",
                    onClick = {
                        coroutineScope.launch {
                            val streak = habitRepository.calculateCurrentStreak(habit.id)
                            shareHabitStats(context, habit.name, streak)
                        }
                    }
                )

                HorizontalDivider(color = SlateGraphite, thickness = 1.dp)

                // Row 7: Edit
                ActionSheetRow(
                    icon = FormIcons.Edit,
                    label = "Edit",
                    onClick = {
                        onDismissRequest()
                        onNavigateToEdit(habit.id)
                    }
                )

                HorizontalDivider(color = SlateGraphite, thickness = 1.dp)

                // Row 8: Delete (in Coral Red)
                ActionSheetRow(
                    icon = FormIcons.Delete,
                    label = "Delete",
                    tint = CoralRed,
                    onClick = { showDeleteConfirmDialog = true }
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }

    // Reminder Sheet
    if (showReminderSheet) {
        NewReminderSheet(
            initialHour = habit.reminderHour,
            initialMinute = habit.reminderMinute,
            initialType = habit.reminderType,
            initialSound = habit.reminderSound,
            initialVibration = habit.reminderVibration,
            onSaveReminder = { h, m, type, sound, vibration ->
                coroutineScope.launch {
                    val updated = habit.copy(
                        reminderEnabled = true,
                        reminderHour = h,
                        reminderMinute = m,
                        reminderType = type,
                        reminderSound = sound,
                        reminderVibration = vibration
                    )
                    habitRepository.updateHabit(updated)
                    ReminderScheduler.clearCancelledForToday(context, habit.id, isHabit = true)
                    ReminderScheduler.scheduleReminder(
                        context = context,
                        id = habit.id,
                        isHabit = true,
                        title = habit.name,
                        hour = h,
                        minute = m,
                        reminderType = type,
                        sound = sound,
                        vibration = vibration
                    )
                    Toast.makeText(context, "Reminder updated", Toast.LENGTH_SHORT).show()
                }
            },
            onDismissRequest = { showReminderSheet = false }
        )
    }

    // Description Dialog
    if (showDescriptionDialog) {
        var descriptionText by remember { mutableStateOf(habit.description ?: "") }

        AlertDialog(
            onDismissRequest = { showDescriptionDialog = false },
            containerColor = SlateGraphite,
            title = {
                Text(
                    text = "Habit Description",
                    color = CrispWhite,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column {
                    Text(
                        text = "Description helps clarify your intention and triggers:",
                        color = SlateGray,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(bottom = 10.dp)
                    )
                    FormTextField(
                        value = descriptionText,
                        onValueChange = { descriptionText = it },
                        placeholder = "e.g., Sit comfortably with eyes closed for 15 minutes.",
                        singleLine = false,
                        maxLines = 4
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        coroutineScope.launch {
                            habitRepository.updateHabitDescription(habit.id, descriptionText.trim().ifBlank { null })
                            Toast.makeText(context, "Description saved", Toast.LENGTH_SHORT).show()
                        }
                        showDescriptionDialog = false
                    }
                ) {
                    Text("Save", color = FocusEmerald, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDescriptionDialog = false }) {
                    Text("Cancel", color = SlateGray)
                }
            }
        )
    }

    // Daily Note Dialog
    if (showNoteDialog) {
        val todayTimestamp = remember { DateUtils.normalizeToStartOfDay(selectedDate) }
        var noteText by remember { mutableStateOf("") }
        var isLoaded by remember { mutableStateOf(false) }

        LaunchedEffect(habit.id, todayTimestamp) {
            val existing = habitRepository.getDailyNote(habit.id, todayTimestamp)
            noteText = existing?.note ?: ""
            isLoaded = true
        }

        if (isLoaded) {
            AlertDialog(
                onDismissRequest = { showNoteDialog = false },
                containerColor = SlateGraphite,
                title = {
                    Text(
                        text = "Daily Reflection Note",
                        color = CrispWhite,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column {
                        Text(
                            text = "Reflect on ${habit.name} for ${DateUtils.formatDayOfMonth(selectedDate)} ${selectedDate.month}:",
                            color = SlateGray,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(bottom = 10.dp)
                        )
                        FormTextField(
                            value = noteText,
                            onValueChange = { noteText = it },
                            placeholder = "How did it go today? Any obstacles or wins?",
                            singleLine = false,
                            maxLines = 5
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            coroutineScope.launch {
                                if (noteText.isBlank()) {
                                    habitRepository.deleteDailyNote(habit.id, todayTimestamp)
                                } else {
                                    habitRepository.insertOrUpdateDailyNote(
                                        HabitDailyNoteEntity(
                                            habitId = habit.id,
                                            dateMillis = todayTimestamp,
                                            note = noteText.trim()
                                        )
                                    )
                                }
                                Toast.makeText(context, "Note saved", Toast.LENGTH_SHORT).show()
                            }
                            showNoteDialog = false
                        }
                    ) {
                        Text("Save Note", color = FocusEmerald, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showNoteDialog = false }) {
                        Text("Cancel", color = SlateGray)
                    }
                }
            )
        }
    }

    // Habit Calendar Sheet
    if (showCalendarSheet) {
        SelectDateSheet(
            initialDate = selectedDate,
            completedDates = completedDatesForHabit,
            onDateSelected = { clickedDate ->
                onDateSelected(clickedDate)
                showCalendarSheet = false
                onDismissRequest()
            },
            onDismissRequest = { showCalendarSheet = false }
        )
    }

    // Delete Confirmation Dialog
    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            containerColor = SlateGraphite,
            title = {
                Text(
                    text = "Delete Habit",
                    color = CoralRed,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Are you sure you want to delete \"${habit.name}\"? All history, notes, and log records will be permanently removed.",
                    color = CrispWhite,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        coroutineScope.launch {
                            ReminderScheduler.cancelReminder(context, habit.id, isHabit = true)
                            habitRepository.deleteHabit(habit)
                            Toast.makeText(context, "\"${habit.name}\" deleted", Toast.LENGTH_SHORT).show()
                            showDeleteConfirmDialog = false
                            onDismissRequest()
                        }
                    }
                ) {
                    Text("Delete", color = CoralRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text("Cancel", color = SlateGray)
                }
            }
        )
    }
}

@Composable
private fun ActionSheetRow(
    icon: ImageVector,
    label: String,
    tint: Color = CrispWhite,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = label,
            color = tint,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

private fun shareHabitStats(context: Context, habitName: String, streak: Int) {
    val streakText = if (streak > 0) "I'm on a $streak-day streak" else "I'm building consistency"
    val shareBody = "$streakText for $habitName on Personal Vault! 🔥"

    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Habit Progress: $habitName")
        putExtra(Intent.EXTRA_TEXT, shareBody)
    }
    BiometricLockManager.suppressNextRelock()
    runCatching {
        context.startActivity(Intent.createChooser(intent, "Share Habit Progress"))
    }
}
