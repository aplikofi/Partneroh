package com.personalvault.ui.screens.habits

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.personalvault.data.local.entity.HabitEntity
import com.personalvault.data.local.entity.HabitLogEntity
import com.personalvault.data.local.model.EvaluationType
import com.personalvault.data.local.model.LogStatus
import com.personalvault.data.repository.HabitRepository
import com.personalvault.data.repository.SortPreferencesRepository
import com.personalvault.domain.engine.HabitEvaluationEngine
import com.personalvault.domain.engine.TaskHabitSorter
import com.personalvault.ui.util.ChecklistJsonUtils
import com.personalvault.ui.util.DateUtils
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

enum class HabitsTab {
    ACTIVE,
    ARCHIVED
}

data class DayHistoryItem(
    val date: LocalDate,
    val timestamp: Long,
    val dayNumber: String,
    val isToday: Boolean,
    val isCompleted: Boolean,
    val isPartial: Boolean = false,
    val completedChecklistIds: Set<String> = emptySet()
)

data class HabitWithHistoryUiModel(
    val habit: HabitEntity,
    val dayHistory: List<DayHistoryItem>,
    val compactGridHistory: List<DayHistoryItem>,
    val completionPercentage: Int
)

@OptIn(ExperimentalCoroutinesApi::class)
class HabitsViewModel(
    private val habitRepository: HabitRepository,
    private val sortPreferencesRepository: SortPreferencesRepository
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(HabitsTab.ACTIVE)
    val selectedTab: StateFlow<HabitsTab> = _selectedTab.asStateFlow()

    private val currentDateFlow = MutableStateFlow(LocalDate.now())

    val last7Days: StateFlow<List<LocalDate>> = currentDateFlow
        .map { today -> DateUtils.getLast7Days(today) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = DateUtils.getLast7Days()
        )

    fun refreshDateIfNeeded() {
        val today = LocalDate.now()
        if (currentDateFlow.value != today) {
            currentDateFlow.value = today
        }
    }

    val habitsWithHistory: StateFlow<List<HabitWithHistoryUiModel>> = currentDateFlow.flatMapLatest { today ->
        val days7 = DateUtils.getLast7Days(today)
        val days28 = DateUtils.getLastNDays(28, today)
        val start28DaysTimestamp = DateUtils.normalizeToStartOfDay(days28.first())
        val end28DaysTimestamp = DateUtils.normalizeToStartOfDay(days28.last())

        combine(
            _selectedTab,
            habitRepository.getAllHabitsStream(),
            habitRepository.getLogsForDateRangeStream(start28DaysTimestamp, end28DaysTimestamp),
            sortPreferencesRepository.sortPreferencesStream
        ) { tab, allHabits, logs, sortPreferences ->
            val isArchivedTarget = tab == HabitsTab.ARCHIVED
            val filteredHabits = allHabits.filter { it.isArchived == isArchivedTarget }

            val logsByHabitAndDate: Map<Long, Map<Long, HabitLogEntity>> = logs
                .groupBy { it.habitId }
                .mapValues { (_, habitLogs) -> habitLogs.associateBy { it.dateTimestamp } }

            val list = filteredHabits.map { habit ->
                val dateMap = logsByHabitAndDate[habit.id].orEmpty()

                fun buildDayHistory(date: LocalDate): DayHistoryItem {
                    val timestamp = DateUtils.normalizeToStartOfDay(date)
                    val log = dateMap[timestamp]
                    val evaluated = HabitEvaluationEngine.evaluateHabitLog(habit, log)
                    val checkedIds = if (habit.evaluationType == EvaluationType.CHECKLIST) {
                        ChecklistJsonUtils.deserializeCompletedIds(log?.completedChecklistItemIdsJson)
                    } else {
                        emptySet()
                    }
                    return DayHistoryItem(
                        date = date,
                        timestamp = timestamp,
                        dayNumber = DateUtils.formatDayOfMonth(date),
                        isToday = date == today,
                        isCompleted = evaluated == LogStatus.COMPLETED,
                        isPartial = evaluated == LogStatus.PARTIAL,
                        completedChecklistIds = checkedIds
                    )
                }

                val history = days7.map(::buildDayHistory)
                val compactHistory = days28.map(::buildDayHistory)
                val completedDays = history.count { it.isCompleted }
                val percentage = (completedDays * 100) / 7

                HabitWithHistoryUiModel(
                    habit = habit,
                    dayHistory = history,
                    compactGridHistory = compactHistory,
                    completionPercentage = percentage
                )
            }

            TaskHabitSorter.sortHabitsWithHistory(list, sortPreferences)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun onSelectTab(tab: HabitsTab) {
        _selectedTab.value = tab
    }

    fun toggleCompletionForDate(habitId: Long, dateTimestamp: Long, currentCompleted: Boolean) {
        viewModelScope.launch {
            val habit = habitRepository.getHabitById(habitId)
            // Checklist habits cannot be completed via 1-tap toggle
            if (habit?.evaluationType == EvaluationType.CHECKLIST) return@launch

            if (currentCompleted) {
                habitRepository.deleteLogForDate(habitId, dateTimestamp)
            } else {
                val existingLog = habitRepository.getLogForHabitAndDate(habitId, dateTimestamp)
                val target = habit?.let { HabitEvaluationEngine.resolveCompletionTarget(it) } ?: 1.0
                habitRepository.insertOrUpdateLog(
                    HabitLogEntity(
                        id = existingLog?.id ?: 0L,
                        habitId = habitId,
                        dateTimestamp = dateTimestamp,
                        status = LogStatus.COMPLETED,
                        valueLogged = target,
                        noteText = existingLog?.noteText,
                        completedChecklistItemIdsJson = existingLog?.completedChecklistItemIdsJson
                    )
                )
            }
        }
    }

    fun toggleChecklistItemForDate(
        habitId: Long,
        dateTimestamp: Long,
        itemId: String,
        isDone: Boolean
    ) {
        viewModelScope.launch {
            habitRepository.toggleHabitChecklistItem(
                habitId = habitId,
                dateTimestamp = dateTimestamp,
                itemId = itemId,
                isDone = isDone
            )
        }
    }

    fun archiveHabit(habitId: Long, archive: Boolean) {
        viewModelScope.launch {
            habitRepository.setHabitArchived(habitId, archive)
        }
    }

    fun deleteHabit(habit: HabitEntity) {
        viewModelScope.launch {
            habitRepository.deleteHabit(habit)
        }
    }

    companion object {
        fun provideFactory(
            habitRepository: HabitRepository,
            sortPreferencesRepository: SortPreferencesRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return HabitsViewModel(habitRepository, sortPreferencesRepository) as T
            }
        }
    }
}
