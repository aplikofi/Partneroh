package com.personalvault.ui.screens.tasks

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.personalvault.data.local.entity.HabitEntity
import com.personalvault.data.local.entity.HabitLogEntity
import com.personalvault.data.local.entity.TaskEntity
import com.personalvault.data.local.model.EvaluationType
import com.personalvault.data.local.model.LogStatus
import com.personalvault.data.local.model.SortPreferences
import com.personalvault.data.preferences.AppPreferencesRepository
import com.personalvault.data.repository.HabitRepository
import com.personalvault.data.repository.SortPreferencesRepository
import com.personalvault.data.repository.TaskRepository
import com.personalvault.domain.engine.HabitEvaluationEngine
import com.personalvault.domain.engine.HabitScheduleEvaluator
import com.personalvault.domain.engine.TaskHabitSorter
import com.personalvault.ui.util.ChecklistJsonUtils
import com.personalvault.ui.util.DateUtils
import com.personalvault.util.FeedbackManager
import com.personalvault.util.ReminderScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

enum class TasksTab {
    SINGLE,
    PERIODIC
}

enum class ViewMode {
    LIST,
    GRID
}

data class DateGroupedTasks(
    val dateHeader: String,
    val dateMillis: Long,
    val tasks: List<TaskEntity>
)

data class PeriodicTaskUiModel(
    val habit: HabitEntity,
    val status: LogStatus?,
    val isCompleted: Boolean,
    val isPartial: Boolean,
    val isCarriedOver: Boolean,
    val carriedOverFromLabel: String?,
    val counterBadge: String?,
    val progressPercentage: Int,
    val currentLoggedValue: Double,
    val completedChecklistIds: Set<String>
)

class TasksViewModel(
    private val taskRepository: TaskRepository,
    private val habitRepository: HabitRepository,
    private val sortPreferencesRepository: SortPreferencesRepository,
    private val preferencesRepository: AppPreferencesRepository
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(TasksTab.SINGLE)
    val selectedTab: StateFlow<TasksTab> = _selectedTab.asStateFlow()

    private val _viewMode = MutableStateFlow(ViewMode.LIST)
    val viewMode: StateFlow<ViewMode> = _viewMode.asStateFlow()

    private val _todayAnchor = MutableStateFlow(LocalDate.now())

    private var lastHideCompletedPref = preferencesRepository.preferences.value.hideCompletedActivities

    private val _showCompleted = MutableStateFlow(!lastHideCompletedPref)
    val showCompleted: StateFlow<Boolean> = _showCompleted.asStateFlow()

    init {
        viewModelScope.launch {
            preferencesRepository.preferences.collect { prefs ->
                if (prefs.hideCompletedActivities != lastHideCompletedPref) {
                    lastHideCompletedPref = prefs.hideCompletedActivities
                    _showCompleted.value = !prefs.hideCompletedActivities
                }
            }
        }
    }

    fun refreshDateIfNeeded() {
        val now = LocalDate.now()
        if (_todayAnchor.value != now) {
            _todayAnchor.value = now
        }
    }

    val sortPreferences: StateFlow<SortPreferences> = sortPreferencesRepository.sortPreferencesStream
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = SortPreferences()
        )

    val singleTasks: StateFlow<List<TaskEntity>> = combine(
        taskRepository.getSingleTasksStream(),
        sortPreferencesRepository.sortPreferencesStream,
        _showCompleted
    ) { rawTasks, preferences, showComp ->
        val filtered = if (showComp) rawTasks else rawTasks.filter { !it.isCompleted }
        TaskHabitSorter.sortTasks(filtered, preferences)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val groupedSingleTasks: StateFlow<List<DateGroupedTasks>> = combine(
        singleTasks,
        sortPreferencesRepository.sortPreferencesStream
    ) { tasks, preferences ->
        val grouped = tasks.groupBy { task ->
            val dateMillis = task.dueDate ?: task.startDate
            DateUtils.normalizeToStartOfDay(DateUtils.toLocalDate(dateMillis))
        }

        val sortedDates = grouped.keys.sortedDescending()

        sortedDates.map { dateMillis ->
            val tasksForDate = grouped[dateMillis] ?: emptyList()
            DateGroupedTasks(
                dateHeader = DateUtils.formatTaskGroupDate(dateMillis),
                dateMillis = dateMillis,
                tasks = TaskHabitSorter.sortTasks(tasksForDate, preferences)
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val periodicTasks: StateFlow<List<PeriodicTaskUiModel>> = combine(
        habitRepository.getHabitsStream(isPeriodic = true),
        habitRepository.getAllLogsStream(),
        sortPreferencesRepository.sortPreferencesStream,
        _todayAnchor,
        _showCompleted
    ) { rawHabits, allLogs, preferences, today, showComp ->
        val sortedHabits = TaskHabitSorter.sortPeriodicHabits(rawHabits, preferences)
        val logsByHabit = allLogs.groupBy { it.habitId }
        val todayTs = DateUtils.normalizeToStartOfDay(today)

        val models = sortedHabits.map { habit ->
            val habitLogs = logsByHabit[habit.id].orEmpty()
            val resolution = HabitScheduleEvaluator.resolvePeriodicTaskForDate(
                habit = habit,
                selectedDate = today,
                today = today,
                logsForHabit = habitLogs
            )
            val effectiveLog = if (resolution.isVisible) {
                resolution.effectiveLog
            } else {
                habitLogs.firstOrNull { it.dateTimestamp == todayTs }
            }
            val status = HabitEvaluationEngine.evaluateHabitLog(habit, effectiveLog)
            val checkedIds = if (habit.evaluationType == EvaluationType.CHECKLIST) {
                ChecklistJsonUtils.deserializeCompletedIds(effectiveLog?.completedChecklistItemIdsJson)
            } else {
                emptySet()
            }
            val currentVal = if (habit.evaluationType == EvaluationType.CHECKLIST) {
                checkedIds.size.toDouble()
            } else {
                effectiveLog?.valueLogged ?: 0.0
            }

            PeriodicTaskUiModel(
                habit = habit,
                status = status,
                isCompleted = status == LogStatus.COMPLETED,
                isPartial = status == LogStatus.PARTIAL,
                isCarriedOver = resolution.isVisible && resolution.isCarriedOver,
                carriedOverFromLabel = if (resolution.isVisible && resolution.isCarriedOver && resolution.designatedDate != null) {
                    "From ${DateUtils.formatChartAxisDate(resolution.designatedDate)}"
                } else null,
                counterBadge = HabitEvaluationEngine.formatHabitCounterBadge(habit, effectiveLog),
                progressPercentage = HabitEvaluationEngine.calculateHabitProgress(habit, effectiveLog),
                currentLoggedValue = currentVal,
                completedChecklistIds = checkedIds
            )
        }
        if (showComp) models else models.filter { !it.isCompleted }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun onSelectTab(tab: TasksTab) {
        _selectedTab.value = tab
    }

    fun onToggleViewMode() {
        _viewMode.value = if (_viewMode.value == ViewMode.LIST) ViewMode.GRID else ViewMode.LIST
    }

    fun onToggleShowCompleted() {
        _showCompleted.value = !_showCompleted.value
    }

    fun toggleTaskCompletion(task: TaskEntity, context: Context? = null) {
        if (task.evaluationType != EvaluationType.YES_NO) return

        viewModelScope.launch {
            val newCompleted = !task.isCompleted
            if (context != null) {
                FeedbackManager.triggerTapHaptic(context)
                if (newCompleted) {
                    FeedbackManager.playCompletionSound(context)
                }
            }
            val todayTs = DateUtils.normalizeToStartOfDay(_todayAnchor.value)
            taskRepository.setTaskCompleted(
                taskId = task.id,
                completed = newCompleted,
                completedDateTimestamp = if (newCompleted) todayTs else null
            )
            if (newCompleted && context != null) {
                ReminderScheduler.cancelReminder(context, task.id, isHabit = false)
            }
        }
    }

    fun toggleTaskChecklistItem(task: TaskEntity, itemId: String, isDone: Boolean, context: Context? = null) {
        viewModelScope.launch {
            val todayTs = DateUtils.normalizeToStartOfDay(_todayAnchor.value)
            val updated = taskRepository.toggleTaskChecklistItem(
                taskId = task.id,
                itemId = itemId,
                isDone = isDone,
                completedDateTimestamp = todayTs
            )
            if (updated?.isCompleted == true && context != null) {
                FeedbackManager.playCompletionSound(context)
                ReminderScheduler.cancelReminder(context, task.id, isHabit = false)
            }
        }
    }

    fun saveTaskLoggedValue(task: TaskEntity, value: Double, context: Context? = null) {
        viewModelScope.launch {
            val todayTs = DateUtils.normalizeToStartOfDay(_todayAnchor.value)
            val updated = taskRepository.saveLoggedTaskValue(task.id, value, todayTs)
            if (updated?.isCompleted == true && context != null) {
                FeedbackManager.playCompletionSound(context)
                ReminderScheduler.cancelReminder(context, task.id, isHabit = false)
            }
        }
    }

    fun togglePeriodicYesNo(model: PeriodicTaskUiModel, context: Context? = null) {
        if (model.habit.evaluationType != EvaluationType.YES_NO) return

        val todayTs = DateUtils.normalizeToStartOfDay(_todayAnchor.value)
        viewModelScope.launch {
            if (context != null) {
                FeedbackManager.triggerTapHaptic(context)
            }
            if (model.isCompleted) {
                habitRepository.deleteLogForDate(model.habit.id, todayTs)
            } else {
                val existingLog = habitRepository.getLogForHabitAndDate(model.habit.id, todayTs)
                habitRepository.insertOrUpdateLog(
                    HabitLogEntity(
                        id = existingLog?.id ?: 0L,
                        habitId = model.habit.id,
                        dateTimestamp = todayTs,
                        status = LogStatus.COMPLETED,
                        valueLogged = 1.0,
                        noteText = existingLog?.noteText,
                        completedChecklistItemIdsJson = existingLog?.completedChecklistItemIdsJson
                    )
                )
                if (context != null) {
                    FeedbackManager.playCompletionSound(context)
                    ReminderScheduler.cancelForToday(context, model.habit.id, isHabit = true)
                }
            }
        }
    }

    fun togglePeriodicChecklistItem(
        model: PeriodicTaskUiModel,
        itemId: String,
        isDone: Boolean,
        context: Context? = null
    ) {
        val todayTs = DateUtils.normalizeToStartOfDay(_todayAnchor.value)
        viewModelScope.launch {
            val updatedLog = habitRepository.toggleHabitChecklistItem(
                habitId = model.habit.id,
                dateTimestamp = todayTs,
                itemId = itemId,
                isDone = isDone,
                seedCompletedIds = model.completedChecklistIds
            )
            if (updatedLog?.status == LogStatus.COMPLETED && context != null) {
                FeedbackManager.playCompletionSound(context)
                ReminderScheduler.cancelForToday(context, model.habit.id, isHabit = true)
            }
        }
    }

    fun savePeriodicLoggedValue(habit: HabitEntity, value: Double, context: Context? = null) {
        val todayTs = DateUtils.normalizeToStartOfDay(_todayAnchor.value)
        viewModelScope.launch {
            val updated = habitRepository.saveLoggedHabitValue(habit.id, value, todayTs)
            if (updated?.status == LogStatus.COMPLETED && context != null) {
                FeedbackManager.playCompletionSound(context)
                ReminderScheduler.cancelForToday(context, habit.id, isHabit = true)
            }
        }
    }

    fun deleteTask(task: TaskEntity, context: Context? = null) {
        viewModelScope.launch {
            taskRepository.deleteTask(task)
            if (context != null) {
                ReminderScheduler.cancelReminder(context, task.id, isHabit = false)
            }
        }
    }

    fun deletePeriodicTask(habit: HabitEntity, context: Context? = null) {
        viewModelScope.launch {
            habitRepository.deleteHabit(habit)
            if (context != null) {
                ReminderScheduler.cancelReminder(context, habit.id, isHabit = true)
            }
        }
    }

    companion object {
        fun provideFactory(
            taskRepository: TaskRepository,
            habitRepository: HabitRepository,
            sortPreferencesRepository: SortPreferencesRepository,
            preferencesRepository: AppPreferencesRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return TasksViewModel(
                    taskRepository,
                    habitRepository,
                    sortPreferencesRepository,
                    preferencesRepository
                ) as T
            }
        }
    }
}
