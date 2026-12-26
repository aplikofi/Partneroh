package com.personalvault.ui.screens.today

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.personalvault.data.local.entity.CategoryEntity
import com.personalvault.data.local.entity.HabitEntity
import com.personalvault.data.local.entity.HabitLogEntity
import com.personalvault.data.local.entity.TaskEntity
import com.personalvault.data.local.model.EvaluationType
import com.personalvault.data.local.model.FrequencyType
import com.personalvault.data.local.model.LogStatus
import com.personalvault.data.local.model.PeriodUnit
import com.personalvault.data.preferences.AppPreferencesRepository
import com.personalvault.data.preferences.AppPreferencesState
import com.personalvault.data.repository.CategoryRepository
import com.personalvault.data.repository.HabitRepository
import com.personalvault.data.repository.OfflineCategoryRepository
import com.personalvault.data.repository.SortPreferencesRepository
import com.personalvault.data.repository.TaskRepository
import com.personalvault.domain.engine.HabitEvaluationEngine
import com.personalvault.domain.engine.HabitScheduleEvaluator
import com.personalvault.domain.engine.TaskHabitSorter
import com.personalvault.ui.util.ChecklistJsonUtils
import com.personalvault.ui.util.DateUtils
import com.personalvault.util.FeedbackManager
import com.personalvault.util.ReminderScheduler
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

enum class ItemDisplayStatus {
    PENDING,
    COMPLETED,
    PARTIAL,
    FAILED
}

data class TodayItemUiModel(
    val id: Long,
    val title: String,
    val category: String,
    val isHabit: Boolean,
    val isPeriodicTask: Boolean = false,
    val evaluationType: EvaluationType = EvaluationType.YES_NO,
    val status: ItemDisplayStatus,
    val isCompleted: Boolean,
    val progressPercentage: Int,
    val counterBadge: String?,
    val scheduledTime: String?,
    val currentLoggedValue: Double = 0.0,
    val completedChecklistIds: Set<String> = emptySet(),
    val isCarriedOver: Boolean = false,
    val carriedOverFromLabel: String? = null,
    val rawHabit: HabitEntity? = null,
    val rawTask: TaskEntity? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class TodayViewModel(
    private val taskRepository: TaskRepository,
    private val habitRepository: HabitRepository,
    private val sortPreferencesRepository: SortPreferencesRepository,
    private val preferencesRepository: AppPreferencesRepository? = null,
    private val categoryRepository: CategoryRepository? = null
) : ViewModel() {

    private val _selectedDate = MutableStateFlow(LocalDate.now())
    val selectedDate: StateFlow<LocalDate> = _selectedDate.asStateFlow()

    private val _todayAnchor = MutableStateFlow(LocalDate.now())

    private val _selectedFilter = MutableStateFlow<String?>(null)
    val selectedFilter: StateFlow<String?> = _selectedFilter.asStateFlow()

    val categories: StateFlow<List<CategoryEntity>> =
        (categoryRepository?.categoriesStream ?: flowOf(OfflineCategoryRepository.DEFAULT_CATEGORY_ENTITIES))
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = OfflineCategoryRepository.DEFAULT_CATEGORY_ENTITIES
            )

    private data class TodayControlsTuple(
        val sortPrefs: com.personalvault.data.local.model.SortPreferences,
        val filter: String?,
        val date: LocalDate,
        val todayAnchor: LocalDate,
        val appPrefs: AppPreferencesState
    )

    private val preferencesAndFilterFlow = combine(
        sortPreferencesRepository.sortPreferencesStream,
        _selectedFilter,
        _selectedDate,
        _todayAnchor,
        preferencesRepository?.preferences ?: flowOf(AppPreferencesState())
    ) { sortPrefs, filter, date, todayAnchor, appPrefs ->
        TodayControlsTuple(sortPrefs, filter, date, todayAnchor, appPrefs)
    }

    val todayItems: StateFlow<List<TodayItemUiModel>> = combine(
        habitRepository.getAllHabitsIncludingPeriodicStream(),
        taskRepository.getSingleTasksStream(),
        habitRepository.getAllLogsStream(),
        preferencesAndFilterFlow
    ) { habits, tasks, allLogs, controls ->
        val (sortPreferences, filter, date, todayAnchor, appPrefs) = controls
        val targetTimestamp = DateUtils.normalizeToStartOfDay(date)
        val logsByHabit = allLogs.groupBy { it.habitId }
        val logMap = allLogs.filter { it.dateTimestamp == targetTimestamp }.associateBy { it.habitId }

        val habitUiModels = habits
            .filter { !it.isArchived }
            .mapNotNull { habit ->
                val effectiveLog: HabitLogEntity?
                val isCarriedOver: Boolean
                val carriedFromLabel: String?

                if (habit.isPeriodicTask) {
                    val resolution = HabitScheduleEvaluator.resolvePeriodicTaskForDate(
                        habit = habit,
                        selectedDate = date,
                        today = todayAnchor,
                        logsForHabit = logsByHabit[habit.id].orEmpty()
                    )
                    if (!resolution.isVisible) {
                        return@mapNotNull null
                    }
                    effectiveLog = resolution.effectiveLog
                    isCarriedOver = resolution.isCarriedOver
                    carriedFromLabel = if (isCarriedOver && resolution.designatedDate != null) {
                        "From ${DateUtils.formatChartAxisDate(resolution.designatedDate)}"
                    } else null
                } else {
                    val completedCountInPeriod = when (habit.frequency) {
                        FrequencyType.DAYS_PER_PERIOD -> {
                            val unit = habit.periodUnit ?: PeriodUnit.WEEK
                            val (start, end) = HabitScheduleEvaluator.getPeriodBounds(targetTimestamp, unit)
                            allLogs.count { it.habitId == habit.id && it.dateTimestamp in start..end && it.status == LogStatus.COMPLETED }
                        }
                        FrequencyType.WEEKLY -> {
                            val (start, end) = HabitScheduleEvaluator.getPeriodBounds(targetTimestamp, PeriodUnit.WEEK)
                            allLogs.count { it.habitId == habit.id && it.dateTimestamp in start..end && it.status == LogStatus.COMPLETED }
                        }
                        FrequencyType.MONTHLY -> {
                            val (start, end) = HabitScheduleEvaluator.getPeriodBounds(targetTimestamp, PeriodUnit.MONTH)
                            allLogs.count { it.habitId == habit.id && it.dateTimestamp in start..end && it.status == LogStatus.COMPLETED }
                        }
                        else -> 0
                    }

                    val isScheduled = HabitScheduleEvaluator.isHabitScheduledForDate(
                        habit = habit,
                        dateMillis = targetTimestamp,
                        completedCountInPeriod = completedCountInPeriod
                    )
                    val log = logMap[habit.id]
                    if (!isScheduled && log == null) {
                        return@mapNotNull null
                    }
                    effectiveLog = log
                    isCarriedOver = false
                    carriedFromLabel = null
                }

                val evaluatedStatus = HabitEvaluationEngine.evaluateHabitLog(habit, effectiveLog)
                val displayStatus = evaluatedStatus.toDisplayStatus()
                val loggedVal = if (habit.evaluationType == EvaluationType.CHECKLIST) {
                    ChecklistJsonUtils.evaluateHabitChecklist(
                        habit.checklistItemsJson,
                        effectiveLog?.completedChecklistItemIdsJson
                    ).doneCount.toDouble()
                } else {
                    effectiveLog?.valueLogged ?: 0.0
                }
                val checkedIds = if (habit.evaluationType == EvaluationType.CHECKLIST) {
                    ChecklistJsonUtils.deserializeCompletedIds(effectiveLog?.completedChecklistItemIdsJson)
                } else {
                    emptySet()
                }
                val progress = HabitEvaluationEngine.calculateHabitProgress(habit, effectiveLog)
                val counter = HabitEvaluationEngine.formatHabitCounterBadge(habit, effectiveLog)

                TodayItemUiModel(
                    id = habit.id,
                    title = habit.name,
                    category = habit.category,
                    isHabit = true,
                    isPeriodicTask = habit.isPeriodicTask,
                    evaluationType = habit.evaluationType,
                    status = displayStatus,
                    isCompleted = displayStatus == ItemDisplayStatus.COMPLETED,
                    progressPercentage = progress,
                    counterBadge = counter,
                    scheduledTime = null,
                    currentLoggedValue = loggedVal,
                    completedChecklistIds = checkedIds,
                    isCarriedOver = isCarriedOver,
                    carriedOverFromLabel = carriedFromLabel,
                    rawHabit = habit
                )
            }

        val taskUiModels = tasks.mapNotNull { task ->
            val visibility = HabitScheduleEvaluator.resolveTaskVisibilityForDate(
                task = task,
                selectedDate = date,
                today = todayAnchor
            )
            if (!visibility.isVisible) {
                return@mapNotNull null
            }

            val evaluatedStatus = HabitEvaluationEngine.evaluateTaskStatus(task)
            val displayStatus = evaluatedStatus.toDisplayStatus()
            val progress = HabitEvaluationEngine.calculateTaskProgress(task)
            val counter = HabitEvaluationEngine.formatTaskCounterBadge(task)
            val checkedIds = if (task.evaluationType == EvaluationType.CHECKLIST) {
                ChecklistJsonUtils.deserializeChecklist(task.checklistItemsJson)
                    .filter { it.isDone }
                    .map { it.id }
                    .toSet()
            } else {
                emptySet()
            }
            val currentVal = if (task.evaluationType == EvaluationType.CHECKLIST) {
                checkedIds.size.toDouble()
            } else {
                task.loggedValue
            }

            TodayItemUiModel(
                id = task.id,
                title = task.name,
                category = task.category,
                isHabit = false,
                isPeriodicTask = false,
                evaluationType = task.evaluationType,
                status = displayStatus,
                isCompleted = displayStatus == ItemDisplayStatus.COMPLETED,
                progressPercentage = progress,
                counterBadge = counter,
                scheduledTime = null,
                currentLoggedValue = currentVal,
                completedChecklistIds = checkedIds,
                isCarriedOver = visibility.isCarriedOver,
                carriedOverFromLabel = if (visibility.isCarriedOver) {
                    "From ${DateUtils.formatChartAxisDate(visibility.designatedDate)}"
                } else null,
                rawTask = task
            )
        }

        val allItems = habitUiModels + taskUiModels

        val filtered = when {
            filter == null -> {
                if (appPrefs.hideCompletedActivities) allItems.filter { !it.isCompleted } else allItems
            }
            filter == FILTER_COMPLETED -> allItems.filter { it.isCompleted }
            else -> allItems.filter {
                it.category.equals(filter, ignoreCase = true) &&
                    (!appPrefs.hideCompletedActivities || !it.isCompleted)
            }
        }

        TaskHabitSorter.sortTodayItems(filtered, sortPreferences)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun refreshDateIfNeeded() {
        val now = LocalDate.now()
        if (_todayAnchor.value != now) {
            val wasViewingPreviousToday = _selectedDate.value == _todayAnchor.value
            _todayAnchor.value = now
            if (wasViewingPreviousToday) {
                _selectedDate.value = now
            }
        }
    }

    fun onSelectDate(date: LocalDate) {
        _selectedDate.value = date
    }

    fun onSelectFilter(filter: String?) {
        _selectedFilter.update { current -> if (current == filter) null else filter }
    }

    private fun cancelOrRolloverHabitReminder(context: Context?, habit: HabitEntity?) {
        if (context == null || habit == null || _selectedDate.value != LocalDate.now()) return
        ReminderScheduler.cancelForToday(context, habit.id, isHabit = true)
        if (habit.reminderEnabled && habit.reminderHour != null && habit.reminderMinute != null) {
            ReminderScheduler.scheduleTomorrowBaseReminder(
                context = context,
                id = habit.id,
                title = habit.name,
                hour = habit.reminderHour,
                minute = habit.reminderMinute,
                reminderType = habit.reminderType,
                sound = habit.reminderSound,
                vibration = habit.reminderVibration
            )
        }
    }

    fun toggleItemCompletion(
        item: TodayItemUiModel,
        context: Context? = null,
        onCelebration: (String, Int) -> Unit = { _, _ -> }
    ) {
        // Strict rule: Checklist items can never be marked complete via 1-tap toggle
        if (item.evaluationType == EvaluationType.CHECKLIST) return

        val dateTimestamp = DateUtils.normalizeToStartOfDay(_selectedDate.value)
        viewModelScope.launch {
            if (item.isHabit) {
                when (item.status) {
                    ItemDisplayStatus.PENDING,
                    ItemDisplayStatus.PARTIAL -> {
                        val existingLog = habitRepository.getLogForHabitAndDate(item.id, dateTimestamp)
                        val target = item.rawHabit?.let { HabitEvaluationEngine.resolveCompletionTarget(it) } ?: 1.0
                        habitRepository.insertOrUpdateLog(
                            HabitLogEntity(
                                id = existingLog?.id ?: 0L,
                                habitId = item.id,
                                dateTimestamp = dateTimestamp,
                                status = LogStatus.COMPLETED,
                                valueLogged = target,
                                noteText = existingLog?.noteText,
                                completedChecklistItemIdsJson = existingLog?.completedChecklistItemIdsJson
                            )
                        )
                        context?.let {
                            cancelOrRolloverHabitReminder(it, item.rawHabit)
                            FeedbackManager.playCompletionSound(it)
                        }
                        if (!item.isPeriodicTask) {
                            val streak = habitRepository.calculateCurrentStreak(item.id)
                            onCelebration(item.title, streak.coerceAtLeast(1))
                        }
                    }
                    ItemDisplayStatus.COMPLETED -> {
                        val existingLog = habitRepository.getLogForHabitAndDate(item.id, dateTimestamp)
                        habitRepository.insertOrUpdateLog(
                            HabitLogEntity(
                                id = existingLog?.id ?: 0L,
                                habitId = item.id,
                                dateTimestamp = dateTimestamp,
                                status = LogStatus.FAILED,
                                valueLogged = 0.0,
                                noteText = existingLog?.noteText,
                                completedChecklistItemIdsJson = existingLog?.completedChecklistItemIdsJson
                            )
                        )
                        cancelOrRolloverHabitReminder(context, item.rawHabit)
                    }
                    ItemDisplayStatus.FAILED -> {
                        habitRepository.deleteLogForDate(item.id, dateTimestamp)
                    }
                }
            } else {
                item.rawTask?.let { task ->
                    val newCompleted = !task.isCompleted
                    taskRepository.setTaskCompleted(
                        taskId = task.id,
                        completed = newCompleted,
                        completedDateTimestamp = if (newCompleted) dateTimestamp else null
                    )
                    if (newCompleted && context != null) {
                        if (_selectedDate.value == LocalDate.now()) {
                            ReminderScheduler.cancelReminder(context, task.id, isHabit = false)
                        }
                        FeedbackManager.playCompletionSound(context)
                    }
                }
            }
        }
    }

    fun toggleChecklistItem(
        item: TodayItemUiModel,
        checklistItemId: String,
        isDone: Boolean,
        context: Context? = null,
        onCelebration: (String, Int) -> Unit = { _, _ -> }
    ) {
        val dateTimestamp = DateUtils.normalizeToStartOfDay(_selectedDate.value)
        viewModelScope.launch {
            if (item.isHabit) {
                val updatedLog = habitRepository.toggleHabitChecklistItem(
                    habitId = item.id,
                    dateTimestamp = dateTimestamp,
                    itemId = checklistItemId,
                    isDone = isDone,
                    seedCompletedIds = item.completedChecklistIds
                )
                if (updatedLog?.status == LogStatus.COMPLETED) {
                    context?.let {
                        cancelOrRolloverHabitReminder(it, item.rawHabit)
                        FeedbackManager.playCompletionSound(it)
                    }
                    if (!item.isPeriodicTask) {
                        val streak = habitRepository.calculateCurrentStreak(item.id)
                        onCelebration(item.title, streak.coerceAtLeast(1))
                    } else {
                        onCelebration(item.title, 1)
                    }
                }
            } else {
                val updatedTask = taskRepository.toggleTaskChecklistItem(
                    taskId = item.id,
                    itemId = checklistItemId,
                    isDone = isDone,
                    completedDateTimestamp = dateTimestamp
                )
                if (updatedTask?.isCompleted == true) {
                    context?.let {
                        if (_selectedDate.value == LocalDate.now()) {
                            ReminderScheduler.cancelReminder(it, item.id, isHabit = false)
                        }
                        FeedbackManager.playCompletionSound(it)
                    }
                    onCelebration(item.title, 1)
                }
            }
        }
    }

    fun logNumericValue(
        habit: HabitEntity,
        value: Double,
        context: Context? = null,
        onCelebration: (String, Int) -> Unit
    ) {
        val dateTimestamp = DateUtils.normalizeToStartOfDay(_selectedDate.value)
        viewModelScope.launch {
            val saved = habitRepository.saveLoggedHabitValue(habit.id, value, dateTimestamp)
            if (saved?.status == LogStatus.COMPLETED) {
                notifyHabitCompleted(habit, context, onCelebration)
            }
        }
    }

    fun logTaskValue(
        task: TaskEntity,
        value: Double,
        context: Context? = null,
        onCelebration: (String, Int) -> Unit
    ) {
        val dateTimestamp = DateUtils.normalizeToStartOfDay(_selectedDate.value)
        viewModelScope.launch {
            val saved = taskRepository.saveLoggedTaskValue(task.id, value, dateTimestamp)
            if (saved?.isCompleted == true) {
                notifyTaskCompleted(task, context, onCelebration)
            }
        }
    }

    fun onSessionSaved(
        item: TodayItemUiModel,
        savedValue: Double,
        context: Context? = null,
        onCelebration: (String, Int) -> Unit
    ) {
        viewModelScope.launch {
            if (item.isHabit && item.rawHabit != null) {
                val status = HabitEvaluationEngine.evaluateHabitStatus(item.rawHabit, savedValue)
                if (status == LogStatus.COMPLETED) {
                    notifyHabitCompleted(item.rawHabit, context, onCelebration)
                }
            } else if (!item.isHabit && item.rawTask != null) {
                val status = HabitEvaluationEngine.evaluateTaskStatus(
                    item.rawTask.copy(loggedValue = savedValue, isCompleted = false)
                )
                if (status == LogStatus.COMPLETED) {
                    notifyTaskCompleted(item.rawTask, context, onCelebration)
                }
            }
        }
    }

    private suspend fun notifyHabitCompleted(
        habit: HabitEntity,
        context: Context?,
        onCelebration: (String, Int) -> Unit
    ) {
        context?.let {
            cancelOrRolloverHabitReminder(it, habit)
            FeedbackManager.playCompletionSound(it)
        }
        if (!habit.isPeriodicTask) {
            val streak = habitRepository.calculateCurrentStreak(habit.id)
            onCelebration(habit.name, streak.coerceAtLeast(1))
        } else {
            onCelebration(habit.name, 1)
        }
    }

    private fun notifyTaskCompleted(
        task: TaskEntity,
        context: Context?,
        onCelebration: (String, Int) -> Unit
    ) {
        context?.let {
            if (_selectedDate.value == LocalDate.now()) {
                ReminderScheduler.cancelReminder(it, task.id, isHabit = false)
            }
            FeedbackManager.playCompletionSound(it)
        }
        onCelebration(task.name, 1)
    }

    fun setHabitStatus(
        item: TodayItemUiModel,
        status: LogStatus,
        context: Context? = null,
        onCelebration: (String, Int) -> Unit = { _, _ -> }
    ) {
        if (item.evaluationType == EvaluationType.CHECKLIST && status == LogStatus.COMPLETED) return

        val dateTimestamp = DateUtils.normalizeToStartOfDay(_selectedDate.value)
        val target = item.rawHabit?.let { HabitEvaluationEngine.resolveCompletionTarget(it) } ?: 1.0
        viewModelScope.launch {
            val existingLog = habitRepository.getLogForHabitAndDate(item.id, dateTimestamp)
            habitRepository.insertOrUpdateLog(
                HabitLogEntity(
                    id = existingLog?.id ?: 0L,
                    habitId = item.id,
                    dateTimestamp = dateTimestamp,
                    status = status,
                    valueLogged = if (status == LogStatus.COMPLETED) target else 0.0,
                    noteText = existingLog?.noteText,
                    completedChecklistItemIdsJson = existingLog?.completedChecklistItemIdsJson
                )
            )
            if (status == LogStatus.COMPLETED || status == LogStatus.FAILED) {
                cancelOrRolloverHabitReminder(context, item.rawHabit)
            }
            if (status == LogStatus.COMPLETED) {
                context?.let { FeedbackManager.playCompletionSound(it) }
                val streak = if (!item.isPeriodicTask) habitRepository.calculateCurrentStreak(item.id) else 1
                onCelebration(item.title, streak.coerceAtLeast(1))
            }
        }
    }

    fun clearHabitStatus(habitId: Long) {
        val dateTimestamp = DateUtils.normalizeToStartOfDay(_selectedDate.value)
        viewModelScope.launch {
            habitRepository.deleteLogForDate(habitId, dateTimestamp)
        }
    }

    fun deleteItem(item: TodayItemUiModel) {
        viewModelScope.launch {
            if (item.isHabit) {
                item.rawHabit?.let { habitRepository.deleteHabit(it) }
            } else {
                item.rawTask?.let { taskRepository.deleteTask(it) }
            }
        }
    }

    private fun LogStatus?.toDisplayStatus(): ItemDisplayStatus = when (this) {
        LogStatus.COMPLETED -> ItemDisplayStatus.COMPLETED
        LogStatus.PARTIAL -> ItemDisplayStatus.PARTIAL
        LogStatus.FAILED,
        LogStatus.SKIPPED -> ItemDisplayStatus.FAILED
        null -> ItemDisplayStatus.PENDING
    }

    companion object {
        const val FILTER_COMPLETED = "__COMPLETED__"

        fun provideFactory(
            taskRepository: TaskRepository,
            habitRepository: HabitRepository,
            sortPreferencesRepository: SortPreferencesRepository,
            preferencesRepository: AppPreferencesRepository? = null,
            categoryRepository: CategoryRepository? = null
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return TodayViewModel(
                    taskRepository = taskRepository,
                    habitRepository = habitRepository,
                    sortPreferencesRepository = sortPreferencesRepository,
                    preferencesRepository = preferencesRepository,
                    categoryRepository = categoryRepository
                ) as T
            }
        }
    }
}
