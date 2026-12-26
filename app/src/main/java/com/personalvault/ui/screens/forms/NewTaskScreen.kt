package com.personalvault.ui.screens.forms

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personalvault.PersonalVaultApp
import com.personalvault.data.local.entity.TaskEntity
import com.personalvault.data.local.model.PriorityLevel
import com.personalvault.ui.components.form.CategoryPickerSheet
import com.personalvault.ui.components.form.EvaluationTypeSection
import com.personalvault.ui.components.form.FormDatePickerDialog
import com.personalvault.ui.components.form.FormIcons
import com.personalvault.ui.components.form.FormRowSelector
import com.personalvault.ui.components.form.FormSectionCard
import com.personalvault.ui.components.form.FormTextField
import com.personalvault.ui.components.form.FormToggleRow
import com.personalvault.ui.components.form.FormTopBar
import com.personalvault.ui.components.form.NewReminderSheet
import com.personalvault.ui.components.form.PriorityPickerSheet
import com.personalvault.ui.components.form.SectionBadge
import com.personalvault.ui.components.form.getCategoryInfo
import com.personalvault.ui.components.form.rememberEvaluationFormState
import com.personalvault.ui.theme.CrispWhite
import com.personalvault.ui.theme.DeepObsidian
import com.personalvault.ui.theme.ElevatedSteel
import com.personalvault.ui.theme.FocusEmerald
import com.personalvault.ui.theme.SlateGray
import com.personalvault.ui.theme.TacticalAmber
import com.personalvault.ui.util.DateUtils
import com.personalvault.util.ReminderScheduler
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewTaskScreen(
    taskIdToEdit: Long? = null,
    onBack: () -> Unit,
    onNavigateToCategories: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val taskRepository = remember {
        (context.applicationContext as PersonalVaultApp).container.taskRepository
    }

    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Other") }
    var startDate by remember { mutableLongStateOf(DateUtils.getTodayStartOfDayMillis()) }
    var hasDueDate by remember { mutableStateOf(false) }
    var dueDate by remember { mutableLongStateOf(DateUtils.getTodayStartOfDayMillis() + 24 * 60 * 60 * 1000) }
    var priority by remember { mutableStateOf(PriorityLevel.DEFAULT) }
    var description by remember { mutableStateOf("") }
    var notesEnabled by remember { mutableStateOf(false) }
    var existingTask by remember { mutableStateOf<TaskEntity?>(null) }

    val evaluationState = rememberEvaluationFormState()

    // Reminder state
    var reminderEnabled by remember { mutableStateOf(false) }
    var reminderHour by remember { mutableStateOf<Int?>(null) }
    var reminderMinute by remember { mutableStateOf<Int?>(null) }
    var reminderType by remember { mutableStateOf("Notification") }
    var reminderSound by remember { mutableStateOf(true) }
    var reminderVibration by remember { mutableStateOf(true) }
    var showReminderSheet by remember { mutableStateOf(false) }

    // Picker state
    var showCategoryPicker by remember { mutableStateOf(false) }
    var showPriorityPicker by remember { mutableStateOf(false) }
    var showStartDatePicker by remember { mutableStateOf(false) }
    var showDueDatePicker by remember { mutableStateOf(false) }

    LaunchedEffect(taskIdToEdit) {
        if (taskIdToEdit != null) {
            val existing = taskRepository.getTaskById(taskIdToEdit)
            if (existing != null) {
                existingTask = existing
                name = existing.name
                category = existing.category
                startDate = existing.startDate
                hasDueDate = existing.dueDate != null
                dueDate = existing.dueDate ?: (existing.startDate + 24 * 60 * 60 * 1000L)
                priority = existing.priority
                description = existing.description ?: ""
                notesEnabled = existing.notesEnabled
                reminderEnabled = existing.reminderEnabled
                reminderHour = existing.reminderHour
                reminderMinute = existing.reminderMinute
                reminderType = existing.reminderType
                reminderSound = existing.reminderSound
                reminderVibration = existing.reminderVibration
                evaluationState.populateFrom(
                    evalType = existing.evaluationType,
                    targetNumericValue = existing.targetNumericValue,
                    targetUnitValue = existing.targetUnit,
                    goalTypeValue = existing.goalType,
                    timerDurationMinutes = existing.timerDurationMinutes,
                    timerCompletionGoalValue = existing.timerCompletionGoal,
                    timerCustomGoalMinutes = existing.timerCustomGoalMinutes,
                    stopwatchGoalTypeValue = existing.stopwatchGoalType,
                    stopwatchTargetValue = existing.stopwatchTargetValue,
                    checklistJson = existing.checklistItemsJson
                )
            }
        }
    }

    fun onSave() {
        if (name.isBlank()) {
            Toast.makeText(context, "Please enter a task name", Toast.LENGTH_SHORT).show()
            return
        }

        val evalSpec = evaluationState.buildSpecOrError { errMsg ->
            Toast.makeText(context, errMsg, Toast.LENGTH_SHORT).show()
        } ?: return

        val preserved = existingTask
        val task = TaskEntity(
            id = preserved?.id ?: (taskIdToEdit ?: 0L),
            name = name.trim(),
            category = category,
            startDate = startDate,
            dueDate = if (hasDueDate) maxOf(dueDate, startDate) else null,
            priority = priority,
            isCompleted = preserved?.isCompleted ?: false,
            evaluationType = evalSpec.evaluationType,
            targetNumericValue = evalSpec.targetNumericValue,
            targetUnit = evalSpec.targetUnit,
            goalType = evalSpec.goalType,
            timerDurationMinutes = evalSpec.timerDurationMinutes,
            timerCompletionGoal = evalSpec.timerCompletionGoal,
            timerCustomGoalMinutes = evalSpec.timerCustomGoalMinutes,
            stopwatchGoalType = evalSpec.stopwatchGoalType,
            stopwatchTargetValue = evalSpec.stopwatchTargetValue,
            checklistItemsJson = evalSpec.checklistItemsJson,
            loggedValue = preserved?.loggedValue ?: 0.0,
            completedDateTimestamp = preserved?.completedDateTimestamp,
            description = description.ifBlank { null },
            notesEnabled = notesEnabled,
            reminderEnabled = reminderEnabled,
            reminderHour = reminderHour,
            reminderMinute = reminderMinute,
            reminderType = reminderType,
            reminderSound = reminderSound,
            reminderVibration = reminderVibration,
            reminderTimesJson = preserved?.reminderTimesJson,
            manualOrderIndex = preserved?.manualOrderIndex ?: 0,
            createdAt = preserved?.createdAt ?: System.currentTimeMillis()
        )

        coroutineScope.launch {
            val savedId = if (taskIdToEdit != null) {
                taskRepository.updateTask(task.copy(id = taskIdToEdit))
                taskIdToEdit
            } else {
                taskRepository.insertTask(task)
            }
            if (reminderEnabled && reminderHour != null && reminderMinute != null) {
                ReminderScheduler.clearCancelledForToday(context, savedId, isHabit = false)
                ReminderScheduler.scheduleReminder(
                    context = context,
                    id = savedId,
                    isHabit = false,
                    title = task.name,
                    hour = reminderHour!!,
                    minute = reminderMinute!!,
                    reminderType = reminderType,
                    sound = reminderSound,
                    vibration = reminderVibration
                )
            } else if (taskIdToEdit != null) {
                ReminderScheduler.cancelReminder(context, savedId, isHabit = false)
            }
            onBack()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = DeepObsidian,
        topBar = {
            FormTopBar(
                title = if (taskIdToEdit != null) "Edit Task" else "New Task",
                onBack = onBack,
                onSave = ::onSave,
                isSaveEnabled = name.isNotBlank()
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 32.dp)
        ) {
            // General Information
            FormSectionCard(
                title = "General information",
                badge = SectionBadge.REQUIRED
            ) {
                FormTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = "Task name",
                    placeholder = "e.g., Submit project report"
                )

                Spacer(modifier = Modifier.height(14.dp))

                val catInfo = getCategoryInfo(category)
                FormRowSelector(
                    title = "Category",
                    value = category,
                    icon = catInfo.icon,
                    iconBgColor = catInfo.containerColor,
                    iconTintColor = catInfo.iconColor,
                    onClick = { showCategoryPicker = true }
                )

                Spacer(modifier = Modifier.height(8.dp))

                FormRowSelector(
                    title = "Start date",
                    value = DateUtils.formatDate(startDate),
                    icon = FormIcons.Calendar,
                    iconBgColor = Color(0x3360A5FA),
                    iconTintColor = Color(0xFF60A5FA),
                    onClick = { showStartDatePicker = true }
                )

                Spacer(modifier = Modifier.height(8.dp))

                FormRowSelector(
                    title = "Priority",
                    value = priority.name.lowercase().replaceFirstChar { it.uppercase() },
                    icon = FormIcons.Flag,
                    iconBgColor = Color(0x33F59E0B),
                    iconTintColor = TacticalAmber,
                    onClick = { showPriorityPicker = true }
                )

                Spacer(modifier = Modifier.height(8.dp))

                FormToggleRow(
                    title = "Due date",
                    checked = hasDueDate,
                    onCheckedChange = { hasDueDate = it }
                )

                AnimatedVisibility(visible = hasDueDate) {
                    Column {
                        Spacer(modifier = Modifier.height(6.dp))
                        FormRowSelector(
                            title = "Select due date",
                            value = DateUtils.formatDate(dueDate),
                            icon = FormIcons.Calendar,
                            iconBgColor = Color(0x33EF4444),
                            iconTintColor = Color(0xFFF87171),
                            onClick = { showDueDatePicker = true }
                        )
                    }
                }
            }

            // Evaluation Type Section
            EvaluationTypeSection(
                state = evaluationState,
                activityLabel = "task"
            )

            // Reminders Section
            FormSectionCard(
                title = "Reminder",
                badge = SectionBadge.OPTIONAL
            ) {
                if (reminderEnabled && reminderHour != null && reminderMinute != null) {
                    val period = if (reminderHour!! >= 12) "PM" else "AM"
                    val h12 = when (val h = reminderHour!! % 12) {
                        0 -> 12
                        else -> h
                    }
                    val timeStr = String.format(Locale.getDefault(), "%d:%02d %s", h12, reminderMinute!!, period)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ElevatedSteel)
                            .clickable { showReminderSheet = true }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "$timeStr • $reminderType",
                                color = CrispWhite,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Sound: ${if (reminderSound) "On" else "Off"}, Vibration: ${if (reminderVibration) "On" else "Off"}",
                                color = SlateGray,
                                fontSize = 12.sp
                            )
                        }
                        IconButton(
                            onClick = { reminderEnabled = false },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = FormIcons.Delete,
                                contentDescription = "Remove reminder",
                                tint = Color(0xFFF87171),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showReminderSheet = true }
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = FormIcons.Plus,
                            contentDescription = "Add reminder",
                            tint = FocusEmerald,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Add reminder",
                            color = FocusEmerald,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Other
            FormSectionCard(
                title = "Other",
                badge = SectionBadge.OPTIONAL
            ) {
                FormTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = "Description / Details",
                    placeholder = "Add context or instructions...",
                    singleLine = false,
                    maxLines = 4
                )

                Spacer(modifier = Modifier.height(12.dp))

                FormToggleRow(
                    title = "Enable notes",
                    subtitle = "Prompt for optional notes upon task completion",
                    checked = notesEnabled,
                    onCheckedChange = { notesEnabled = it }
                )
            }
        }
    }

    // Modal Pickers
    if (showCategoryPicker) {
        CategoryPickerSheet(
            selectedCategory = category,
            onCategorySelected = { category = it },
            onDismissRequest = { showCategoryPicker = false },
            onManageCategoriesClick = onNavigateToCategories
        )
    }

    if (showPriorityPicker) {
        PriorityPickerSheet(
            selectedPriority = priority,
            onPrioritySelected = { priority = it },
            onDismissRequest = { showPriorityPicker = false }
        )
    }

    if (showStartDatePicker) {
        FormDatePickerDialog(
            initialDateMillis = startDate,
            onDateSelected = { startDate = it },
            onDismissRequest = { showStartDatePicker = false }
        )
    }

    if (showDueDatePicker) {
        FormDatePickerDialog(
            initialDateMillis = dueDate,
            onDateSelected = { dueDate = it },
            onDismissRequest = { showDueDatePicker = false }
        )
    }

    if (showReminderSheet) {
        NewReminderSheet(
            initialHour = reminderHour,
            initialMinute = reminderMinute,
            initialType = reminderType,
            initialSound = reminderSound,
            initialVibration = reminderVibration,
            onSaveReminder = { h, m, type, sound, vibration ->
                reminderEnabled = true
                reminderHour = h
                reminderMinute = m
                reminderType = type
                reminderSound = sound
                reminderVibration = vibration
            },
            onDismissRequest = { showReminderSheet = false }
        )
    }
}
