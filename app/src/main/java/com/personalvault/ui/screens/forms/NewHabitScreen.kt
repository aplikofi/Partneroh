package com.personalvault.ui.screens.forms

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personalvault.PersonalVaultApp
import com.personalvault.data.local.entity.HabitEntity
import com.personalvault.data.local.model.ChecklistItem
import com.personalvault.data.local.model.EvaluationType
import com.personalvault.data.local.model.FrequencyType
import com.personalvault.data.local.model.GoalType
import com.personalvault.data.local.model.PeriodUnit
import com.personalvault.data.local.model.PriorityLevel
import com.personalvault.data.local.model.StopwatchGoalType
import com.personalvault.data.local.model.TimerCompletionGoal
import com.personalvault.domain.engine.HabitScheduleEvaluator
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
import com.personalvault.ui.components.form.PeriodUnitPickerSheet
import com.personalvault.ui.components.form.PriorityPickerSheet
import com.personalvault.ui.components.form.SectionBadge
import com.personalvault.ui.components.form.SelectMonthDaySheet
import com.personalvault.ui.components.form.getCategoryInfo
import com.personalvault.ui.components.form.rememberEvaluationFormState
import com.personalvault.ui.theme.CrispWhite
import com.personalvault.ui.theme.DeepObsidian
import com.personalvault.ui.theme.ElevatedSteel
import com.personalvault.ui.theme.FocusEmerald
import com.personalvault.ui.theme.SlateGraphite
import com.personalvault.ui.theme.SlateGray
import com.personalvault.ui.theme.TacticalAmber
import com.personalvault.ui.util.ChecklistJsonUtils
import com.personalvault.ui.util.DateUtils
import com.personalvault.util.ReminderScheduler
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewHabitScreen(
    isPeriodicTask: Boolean,
    habitIdToEdit: Long? = null,
    onBack: () -> Unit,
    onNavigateToCategories: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val habitRepository = remember {
        (context.applicationContext as PersonalVaultApp).container.habitRepository
    }

    // Form State
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Other") }
    var startDate by remember { mutableLongStateOf(DateUtils.getTodayStartOfDayMillis()) }
    var hasEndDate by remember { mutableStateOf(false) }
    var endDate by remember { mutableLongStateOf(DateUtils.getTodayStartOfDayMillis() + 30L * 24 * 60 * 60 * 1000) }
    var priority by remember { mutableStateOf(PriorityLevel.DEFAULT) }

    // Frequency State
    var frequency by remember { mutableStateOf(FrequencyType.DAILY) }
    var frequencyNValueText by remember { mutableStateOf("2") }
    val selectedDaysOfWeek = remember { mutableStateListOf("MON", "WED", "FRI") }
    var periodDaysCountText by remember { mutableStateOf("2") }
    var periodUnit by remember { mutableStateOf(PeriodUnit.WEEK) }
    val specificDaysOfYearList = remember { mutableStateListOf<String>() }
    var showPeriodPicker by remember { mutableStateOf(false) }
    var showAddDayOfYearSheet by remember { mutableStateOf(false) }

    // Evaluation Type State
    val evaluationState = rememberEvaluationFormState()

    // Extra Goals (Habits only)
    var weeklyGoalText by remember { mutableStateOf("") }
    var monthlyGoalText by remember { mutableStateOf("") }
    var yearlyGoalText by remember { mutableStateOf("") }
    var allTimeGoalText by remember { mutableStateOf("") }
    var activeGoalDialogType by remember { mutableStateOf<GoalDialogType?>(null) }

    // Reminders & Notes
    var reminderEnabled by remember { mutableStateOf(false) }
    var reminderHour by remember { mutableStateOf<Int?>(null) }
    var reminderMinute by remember { mutableStateOf<Int?>(null) }
    var reminderType by remember { mutableStateOf("Notification") }
    var reminderSound by remember { mutableStateOf(true) }
    var reminderVibration by remember { mutableStateOf(true) }
    var showReminderSheet by remember { mutableStateOf(false) }
    var description by remember { mutableStateOf("") }
    var notesEnabled by remember { mutableStateOf(false) }

    // Picker Sheets state
    var showCategoryPicker by remember { mutableStateOf(false) }
    var showPriorityPicker by remember { mutableStateOf(false) }
    var showStartDatePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }
    var existingHabit by remember { mutableStateOf<HabitEntity?>(null) }

    val screenTitle = if (habitIdToEdit != null) {
        if (isPeriodicTask) "Edit Periodic Task" else "Edit Habit"
    } else {
        if (isPeriodicTask) "New Periodic Task" else "New Habit"
    }

    LaunchedEffect(habitIdToEdit) {
        if (habitIdToEdit != null) {
            val existing = habitRepository.getHabitByIdStream(habitIdToEdit).firstOrNull()
            if (existing != null) {
                existingHabit = existing
                name = existing.name
                category = existing.category
                startDate = existing.startDate
                hasEndDate = existing.endDate != null
                endDate = existing.endDate ?: (existing.startDate + 30L * 24 * 60 * 60 * 1000)
                priority = existing.priority
                frequency = existing.frequency
                frequencyNValueText = (existing.frequencyNValue ?: 2).toString()
                existing.frequencyDaysMask?.split(",")?.let {
                    selectedDaysOfWeek.clear()
                    selectedDaysOfWeek.addAll(it)
                }
                periodDaysCountText = (existing.periodDaysCount ?: 2).toString()
                periodUnit = existing.periodUnit ?: PeriodUnit.WEEK
                existing.specificDaysOfYearJson?.let {
                    specificDaysOfYearList.clear()
                    specificDaysOfYearList.addAll(HabitScheduleEvaluator.parseDaysOfYearJson(it))
                }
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
                weeklyGoalText = existing.weeklyGoal?.toString() ?: ""
                monthlyGoalText = existing.monthlyGoal?.toString() ?: ""
                yearlyGoalText = existing.yearlyGoal?.toString() ?: ""
                allTimeGoalText = existing.allTimeGoal?.toString() ?: ""
                description = existing.description ?: ""
                notesEnabled = existing.notesEnabled
                reminderEnabled = existing.reminderEnabled
                reminderHour = existing.reminderHour
                reminderMinute = existing.reminderMinute
                reminderType = existing.reminderType
                reminderSound = existing.reminderSound
                reminderVibration = existing.reminderVibration
            }
        }
    }

    fun onSave() {
        if (name.isBlank()) {
            Toast.makeText(context, "Please enter a name", Toast.LENGTH_SHORT).show()
            return
        }

        val nVal = frequencyNValueText.toIntOrNull()?.coerceAtLeast(1)
        val daysMask = if (frequency == FrequencyType.SPECIFIC_DAYS) {
            selectedDaysOfWeek.joinToString(",")
        } else null

        val evalSpec = evaluationState.buildSpecOrError { errMsg ->
            Toast.makeText(context, errMsg, Toast.LENGTH_SHORT).show()
        } ?: return

        val specificDaysOfYearJson = if (frequency == FrequencyType.SPECIFIC_DAYS_OF_YEAR) {
            HabitScheduleEvaluator.serializeDaysOfYear(specificDaysOfYearList)
        } else null

        val preserved = existingHabit
        val entity = HabitEntity(
            id = preserved?.id ?: (habitIdToEdit ?: 0L),
            isPeriodicTask = isPeriodicTask,
            isArchived = preserved?.isArchived ?: false,
            name = name.trim(),
            category = category,
            startDate = startDate,
            endDate = if (hasEndDate) maxOf(endDate, startDate) else null,
            priority = priority,
            frequency = frequency,
            frequencyNValue = nVal,
            frequencyDaysMask = daysMask,
            periodDaysCount = if (frequency == FrequencyType.DAYS_PER_PERIOD) periodDaysCountText.toIntOrNull() ?: 2 else null,
            periodUnit = if (frequency == FrequencyType.DAYS_PER_PERIOD) periodUnit else null,
            specificDaysOfYearJson = specificDaysOfYearJson,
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
            weeklyGoal = weeklyGoalText.toDoubleOrNull(),
            monthlyGoal = monthlyGoalText.toDoubleOrNull(),
            yearlyGoal = yearlyGoalText.toDoubleOrNull(),
            allTimeGoal = allTimeGoalText.toDoubleOrNull(),
            description = description.ifBlank { null },
            notesEnabled = notesEnabled,
            reminderEnabled = reminderEnabled,
            reminderHour = reminderHour,
            reminderMinute = reminderMinute,
            reminderType = reminderType,
            reminderSound = reminderSound,
            reminderVibration = reminderVibration,
            manualOrderIndex = preserved?.manualOrderIndex ?: 0,
            createdAt = preserved?.createdAt ?: System.currentTimeMillis()
        )

        coroutineScope.launch {
            if (habitIdToEdit != null) {
                val updatedEntity = entity.copy(id = habitIdToEdit)
                habitRepository.updateHabit(updatedEntity)
                if (reminderEnabled && reminderHour != null && reminderMinute != null) {
                    ReminderScheduler.clearCancelledForToday(context, habitIdToEdit, isHabit = true)
                    ReminderScheduler.scheduleReminder(
                        context = context,
                        id = habitIdToEdit,
                        isHabit = true,
                        title = entity.name,
                        hour = reminderHour!!,
                        minute = reminderMinute!!,
                        reminderType = reminderType,
                        sound = reminderSound,
                        vibration = reminderVibration
                    )
                } else {
                    ReminderScheduler.cancelReminder(context, habitIdToEdit, isHabit = true)
                }
            } else {
                val habitId = habitRepository.insertHabit(entity)
                if (reminderEnabled && reminderHour != null && reminderMinute != null) {
                    ReminderScheduler.clearCancelledForToday(context, habitId, isHabit = true)
                    ReminderScheduler.scheduleReminder(
                        context = context,
                        id = habitId,
                        isHabit = true,
                        title = entity.name,
                        hour = reminderHour!!,
                        minute = reminderMinute!!,
                        reminderType = reminderType,
                        sound = reminderSound,
                        vibration = reminderVibration
                    )
                }
            }
            onBack()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = DeepObsidian,
        topBar = {
            FormTopBar(
                title = screenTitle,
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
            // SECTION 1: General Information (matching form_general.jpg)
            FormSectionCard(
                title = "General information",
                badge = SectionBadge.REQUIRED
            ) {
                FormTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = if (isPeriodicTask) "Task name" else "Habit name",
                    placeholder = if (isPeriodicTask) "e.g., Clean bathroom" else "e.g., Drink water"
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
                    title = "End date",
                    checked = hasEndDate,
                    onCheckedChange = { hasEndDate = it }
                )

                AnimatedVisibility(visible = hasEndDate) {
                    Column {
                        Spacer(modifier = Modifier.height(6.dp))
                        FormRowSelector(
                            title = "Select end date",
                            value = DateUtils.formatDate(endDate),
                            icon = FormIcons.Calendar,
                            iconBgColor = Color(0x33EF4444),
                            iconTintColor = Color(0xFFF87171),
                            onClick = { showEndDatePicker = true }
                        )
                    }
                }
            }

            // SECTION 2: Frequency Selector (matching form_general.jpg & form_evaluation.jpg)
            FormSectionCard(title = "Frequency") {
                val availableFrequencies = listOf(
                    FrequencyType.DAILY to "Daily",
                    FrequencyType.WEEKLY to "Weekly",
                    FrequencyType.MONTHLY to "Monthly",
                    FrequencyType.REPEAT_N_DAYS to "Repeat (Every N days)",
                    FrequencyType.DAYS_PER_PERIOD to "Some days per period",
                    FrequencyType.SPECIFIC_DAYS_OF_YEAR to "Specific days of the year",
                    FrequencyType.SPECIFIC_DAYS to "Specific days of week",
                    FrequencyType.HOURLY to "Hourly (Every day)"
                )

                availableFrequencies.forEach { (freq, label) ->
                    val isSelected = frequency == freq
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) ElevatedSteel else Color.Transparent)
                            .clickable { frequency = freq }
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = label,
                            color = CrispWhite,
                            fontSize = 15.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                        )
                        if (isSelected) {
                            Icon(
                                imageVector = FormIcons.Check,
                                contentDescription = "Selected",
                                tint = FocusEmerald,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }

                // If REPEAT_N_DAYS is selected: show interval input
                AnimatedVisibility(visible = frequency == FrequencyType.REPEAT_N_DAYS) {
                    Column(modifier = Modifier.padding(top = 8.dp)) {
                        FormTextField(
                            value = frequencyNValueText,
                            onValueChange = { frequencyNValueText = it.filter { char -> char.isDigit() } },
                            label = "Interval in days (N)",
                            placeholder = "e.g., 3",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                    }
                }

                // If SPECIFIC_DAYS is selected: show day toggles
                AnimatedVisibility(visible = frequency == FrequencyType.SPECIFIC_DAYS) {
                    val days = listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        days.forEach { day ->
                            val isDaySelected = selectedDaysOfWeek.contains(day)
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(if (isDaySelected) FocusEmerald else ElevatedSteel)
                                    .clickable {
                                        if (isDaySelected) {
                                            if (selectedDaysOfWeek.size > 1) selectedDaysOfWeek.remove(day)
                                        } else {
                                            selectedDaysOfWeek.add(day)
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = day.take(1),
                                    color = if (isDaySelected) DeepObsidian else CrispWhite,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // If DAYS_PER_PERIOD is selected matching days per period.jpeg
                AnimatedVisibility(visible = frequency == FrequencyType.DAYS_PER_PERIOD) {
                    Column(modifier = Modifier.padding(top = 10.dp)) {
                        Text(
                            text = "Days",
                            color = SlateGray,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                        FormTextField(
                            value = periodDaysCountText,
                            onValueChange = { periodDaysCountText = it.filter { c -> c.isDigit() } },
                            placeholder = "e.g., 2",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        val periodLabel = when (periodUnit) {
                            PeriodUnit.WEEK -> "Week"
                            PeriodUnit.MONTH -> "Month"
                            PeriodUnit.YEAR -> "Year"
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(ElevatedSteel)
                                .clickable { showPeriodPicker = true }
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Per",
                                color = CrispWhite,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = periodLabel,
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
                    }
                }

                // If SPECIFIC_DAYS_OF_YEAR is selected matching days of year.jpeg
                AnimatedVisibility(visible = frequency == FrequencyType.SPECIFIC_DAYS_OF_YEAR) {
                    Column(modifier = Modifier.padding(top = 10.dp)) {
                        if (specificDaysOfYearList.isNotEmpty()) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(bottom = 10.dp)
                            ) {
                                specificDaysOfYearList.forEach { mmDd ->
                                    val parts = mmDd.split("-")
                                    val monthName = Month.of(parts[0].toInt()).getDisplayName(TextStyle.FULL, Locale.getDefault())
                                    val dayNum = parts[1].toInt()
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(ElevatedSteel)
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "$monthName $dayNum",
                                            color = CrispWhite,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Icon(
                                            imageVector = FormIcons.Close,
                                            contentDescription = "Remove date",
                                            tint = Color(0xFFF87171),
                                            modifier = Modifier
                                                .size(18.dp)
                                                .clickable { specificDaysOfYearList.remove(mmDd) }
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { showAddDayOfYearSheet = true }
                                .padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.Start,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = FormIcons.Plus,
                                contentDescription = "Add a day",
                                tint = FocusEmerald,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Add a day",
                                color = FocusEmerald,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Info Banner Card matching form_evaluation.jpg
                FrequencyInfoCard(frequency = frequency)
            }

            // SECTION 3: Evaluation Type (shared across habits, periodic tasks, and single tasks)
            EvaluationTypeSection(
                state = evaluationState,
                activityLabel = if (isPeriodicTask) "periodic task" else "habit"
            )

            // SECTION 4: Extra goals (Habits only) matching New Habit.jpeg
            if (!isPeriodicTask) {
                FormSectionCard(
                    title = "Extra goals"
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // 1. Weekly goal
                        ExtraGoalRow(
                            title = "Weekly goal",
                            value = weeklyGoalText,
                            onOpenDialog = { activeGoalDialogType = GoalDialogType.WEEKLY },
                            onClear = { weeklyGoalText = "" }
                        )

                        HorizontalDivider(
                            color = SlateGraphite,
                            thickness = 1.dp
                        )

                        // 2. Monthly goal
                        ExtraGoalRow(
                            title = "Monthly goal",
                            value = monthlyGoalText,
                            onOpenDialog = { activeGoalDialogType = GoalDialogType.MONTHLY },
                            onClear = { monthlyGoalText = "" }
                        )

                        HorizontalDivider(
                            color = SlateGraphite,
                            thickness = 1.dp
                        )

                        // 3. Yearly goal
                        ExtraGoalRow(
                            title = "Yearly goal",
                            value = yearlyGoalText,
                            onOpenDialog = { activeGoalDialogType = GoalDialogType.YEARLY },
                            onClear = { yearlyGoalText = "" }
                        )

                        HorizontalDivider(
                            color = SlateGraphite,
                            thickness = 1.dp
                        )

                        // 4. All time goal
                        ExtraGoalRow(
                            title = "All time goal",
                            value = allTimeGoalText,
                            onOpenDialog = { activeGoalDialogType = GoalDialogType.ALL_TIME },
                            onClear = { allTimeGoalText = "" }
                        )
                    }
                }
            }

            // SECTION 5: Reminders matching New Habit.jpeg / Periodic task pg2.jpeg
            FormSectionCard(
                title = "Reminders",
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
                            .clip(RoundedCornerShape(10.dp))
                            .background(ElevatedSteel)
                            .clickable { showReminderSheet = true }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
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

                    Spacer(modifier = Modifier.height(10.dp))
                }

                // Centered "(+) Add reminder" button matching New Habit.jpeg
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showReminderSheet = true }
                        .padding(vertical = 10.dp),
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

            // SECTION 6: Other matching New Habit.jpeg / Periodic task pg2.jpeg
            FormSectionCard(
                title = "Other",
                badge = SectionBadge.OPTIONAL
            ) {
                Text(
                    text = "Description",
                    color = SlateGray,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(bottom = 6.dp)
                )

                FormTextField(
                    value = description,
                    onValueChange = { description = it },
                    placeholder = "Add description",
                    singleLine = false,
                    maxLines = 4
                )

                Spacer(modifier = Modifier.height(16.dp))

                FormToggleRow(
                    title = "Notes",
                    subtitle = "Add notes to reflect on your habit on a daily or selected day basis.",
                    checked = notesEnabled,
                    onCheckedChange = { notesEnabled = it }
                )
            }
        }
    }

    // Modal Sheets & Dialogs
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

    if (showEndDatePicker) {
        FormDatePickerDialog(
            initialDateMillis = endDate,
            onDateSelected = { endDate = it },
            onDismissRequest = { showEndDatePicker = false }
        )
    }

    activeGoalDialogType?.let { goalType ->
        val (dialogTitle, currentVal) = when (goalType) {
            GoalDialogType.WEEKLY -> "Weekly goal" to weeklyGoalText
            GoalDialogType.MONTHLY -> "Monthly goal" to monthlyGoalText
            GoalDialogType.YEARLY -> "Yearly goal" to yearlyGoalText
            GoalDialogType.ALL_TIME -> "All time goal" to allTimeGoalText
        }

        GoalInputDialog(
            title = dialogTitle,
            initialValue = currentVal,
            onDismiss = { activeGoalDialogType = null },
            onConfirm = { newVal ->
                when (goalType) {
                    GoalDialogType.WEEKLY -> weeklyGoalText = newVal
                    GoalDialogType.MONTHLY -> monthlyGoalText = newVal
                    GoalDialogType.YEARLY -> yearlyGoalText = newVal
                    GoalDialogType.ALL_TIME -> allTimeGoalText = newVal
                }
            }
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

    if (showPeriodPicker) {
        PeriodUnitPickerSheet(
            selectedUnit = periodUnit,
            onUnitSelected = { periodUnit = it },
            onDismissRequest = { showPeriodPicker = false }
        )
    }

    if (showAddDayOfYearSheet) {
        SelectMonthDaySheet(
            initialMonth = 11,
            initialDay = 8,
            onSaveDate = { month, day ->
                val dateStr = String.format(Locale.US, "%02d-%02d", month, day)
                if (!specificDaysOfYearList.contains(dateStr)) {
                    specificDaysOfYearList.add(dateStr)
                }
            },
            onDismissRequest = { showAddDayOfYearSheet = false }
        )
    }
}

enum class GoalDialogType {
    WEEKLY,
    MONTHLY,
    YEARLY,
    ALL_TIME
}

@Composable
private fun ExtraGoalRow(
    title: String,
    value: String,
    onOpenDialog: () -> Unit,
    onClear: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenDialog)
            .padding(vertical = 14.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            color = CrispWhite,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = if (value.isBlank()) "No goal" else value,
                color = if (value.isBlank()) SlateGray else FocusEmerald,
                fontSize = 14.sp,
                fontWeight = if (value.isBlank()) FontWeight.Normal else FontWeight.SemiBold
            )

            IconButton(
                onClick = onClear,
                modifier = Modifier.size(24.dp)
            ) {
                Icon(
                    imageVector = FormIcons.Delete,
                    contentDescription = "Clear goal",
                    tint = SlateGray.copy(alpha = 0.7f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun GoalInputDialog(
    title: String,
    initialValue: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var text by remember { mutableStateOf(initialValue) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SlateGraphite,
        title = {
            Text(
                text = title,
                color = CrispWhite,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                Text(
                    text = "Set cumulative target number for this period:",
                    color = SlateGray,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                FormTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = "Target",
                    placeholder = "e.g., 5",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(text.trim())
                    onDismiss()
                }
            ) {
                Text("Save", color = FocusEmerald, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = SlateGray)
            }
        }
    )
}

@Composable
private fun FrequencyInfoCard(frequency: FrequencyType) {
    val (title, bullet1, bullet2) = when (frequency) {
        FrequencyType.HOURLY -> Triple(
            "Hourly",
            "Track this activity multiple times throughout each day.",
            "(Optional) Log discrete hourly sessions or check-ins."
        )
        FrequencyType.DAILY -> Triple(
            "Daily",
            "You can track this habit every day.",
            "(Optional) Set a reminder to notify you once per day at your chosen time."
        )
        FrequencyType.WEEKLY -> Triple(
            "Weekly",
            "Goal evaluated on a weekly calendar basis.",
            "Complete on any day of the week to satisfy the weekly target."
        )
        FrequencyType.MONTHLY -> Triple(
            "Monthly",
            "Single periodic milestone per calendar month.",
            "Great for bills, deep cleaning, or monthly reviews."
        )
        FrequencyType.REPEAT_N_DAYS -> Triple(
            "Repeat Interval",
            "Triggers dynamically every N days after the start date.",
            "Provides a rhythmic cycle independent of calendar weeks."
        )
        FrequencyType.DAYS_PER_PERIOD -> Triple(
            "Some days per period",
            "Set a target number of days to complete this habit within a selected period (week, month, or year).",
            "Track your consistency without feeling restricted by fixed days."
        )
        FrequencyType.SPECIFIC_DAYS_OF_YEAR -> Triple(
            "Specific days of the year",
            "Complete this habit only on chosen dates throughout the year.",
            "Ideal for annual milestones, birthdays, holidays, or specific events."
        )
        FrequencyType.SPECIFIC_DAYS -> Triple(
            "Specific Days",
            "Active only on designated days of the week.",
            "Other days will be excluded from streak calculations."
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ElevatedSteel.copy(alpha = 0.6f))
            .border(1.dp, ElevatedSteel, RoundedCornerShape(12.dp))
            .padding(14.dp)
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = FormIcons.Info,
                    contentDescription = null,
                    tint = Color(0xFF818CF8),
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = title,
                    color = Color(0xFF818CF8),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "• $bullet1",
                color = CrispWhite.copy(alpha = 0.85f),
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "• $bullet2",
                color = SlateGray,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
        }
    }
}
