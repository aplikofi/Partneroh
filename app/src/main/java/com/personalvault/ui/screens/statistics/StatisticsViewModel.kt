package com.personalvault.ui.screens.statistics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.personalvault.data.local.entity.HabitEntity
import com.personalvault.data.local.entity.HabitLogEntity
import com.personalvault.data.local.model.LogStatus
import com.personalvault.data.repository.HabitRepository
import com.personalvault.domain.engine.HabitEvaluationEngine
import com.personalvault.ui.util.DateUtils
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

enum class StatsPeriod {
    WEEK,
    MONTH,
    YEAR,
    ALL_TIME
}

data class DayStatsPoint(
    val date: LocalDate,
    val dateLabel: String,
    val timestamp: Long,
    val completedCount: Int,
    val failedCount: Int,
    val skippedCount: Int,
    val totalCount: Int
)

data class HabitProgressItem(
    val habitId: Long,
    val habitName: String,
    val percentage: Int
)

data class StatisticsUiState(
    val period: StatsPeriod = StatsPeriod.WEEK,
    val startDate: LocalDate = LocalDate.now().minusDays(6),
    val endDate: LocalDate = LocalDate.now(),
    val dateRangeText: String = "",
    val successRate: Int = 0,
    val completedCount: Int = 0,
    val skippedCount: Int = 0,
    val failedCount: Int = 0,
    val habitProgressList: List<HabitProgressItem> = emptyList(),
    val completedPercentage: Float = 0f,
    val failedPercentage: Float = 0f,
    val skippedPercentage: Float = 100f,
    val dailyPoints: List<DayStatsPoint> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
class StatisticsViewModel(
    private val habitRepository: HabitRepository,
    private val targetHabitId: Long? = null
) : ViewModel() {

    private val _selectedPeriod = MutableStateFlow(StatsPeriod.WEEK)
    val selectedPeriod: StateFlow<StatsPeriod> = _selectedPeriod.asStateFlow()

    private val _referenceDate = MutableStateFlow(LocalDate.now())
    val referenceDate: StateFlow<LocalDate> = _referenceDate.asStateFlow()

    private val earliestAllTimeDate = combine(
        habitRepository.getAllHabitsStream(),
        habitRepository.getAllLogsStream()
    ) { allHabits, allLogs ->
        val scopedHabits = if (targetHabitId != null) {
            allHabits.filter { it.id == targetHabitId }
        } else {
            allHabits.filter { !it.isArchived }
        }
        val activeIds = scopedHabits.map { it.id }.toSet()
        val minHabitDate = scopedHabits.minOfOrNull { DateUtils.toLocalDate(it.startDate) }
        val minLogDate = allLogs
            .filter { it.habitId in activeIds }
            .minOfOrNull { DateUtils.toLocalDate(it.dateTimestamp) }
        listOfNotNull(minHabitDate, minLogDate).minOrNull()
    }

    // Selected time window calculation
    private val timeWindow = combine(_selectedPeriod, _referenceDate, earliestAllTimeDate) { period, refDate, earliestDate ->
        when (period) {
            StatsPeriod.WEEK -> {
                val end = refDate
                val start = refDate.minusDays(6)
                Pair(start, end)
            }
            StatsPeriod.MONTH -> {
                val start = refDate.withDayOfMonth(1)
                val end = refDate.withDayOfMonth(refDate.lengthOfMonth())
                Pair(start, end)
            }
            StatsPeriod.YEAR -> {
                val start = refDate.withDayOfYear(1)
                val end = refDate.withDayOfYear(refDate.lengthOfYear())
                Pair(start, end)
            }
            StatsPeriod.ALL_TIME -> {
                val start = (earliestDate ?: refDate.minusMonths(1)).coerceAtMost(refDate)
                val end = refDate
                Pair(start, end)
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = Pair(LocalDate.now().minusDays(6), LocalDate.now())
    )

    // Stream of logs in the current window
    private val logsStream = timeWindow.flatMapLatest { (start, end) ->
        val startMillis = DateUtils.normalizeToStartOfDay(start)
        val endMillis = DateUtils.normalizeToStartOfDay(end)
        habitRepository.getLogsForDateRangeStream(startMillis, endMillis)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val uiState: StateFlow<StatisticsUiState> = combine(
        timeWindow,
        _selectedPeriod,
        habitRepository.getAllHabitsStream(),
        logsStream
    ) { (start, end), period, allHabits, logs ->
        val activeHabits = if (targetHabitId != null) {
            allHabits.filter { it.id == targetHabitId }
        } else {
            allHabits.filter { !it.isArchived }
        }
        val activeHabitIds = activeHabits.map { it.id }.toSet()
        val activeHabitsMap = activeHabits.associateBy { it.id }

        val scopedLogs = logs.filter { it.habitId in activeHabitIds }

        val rangeText = if (period == StatsPeriod.ALL_TIME) {
            "All Time"
        } else {
            "${DateUtils.formatStatsDate(start)} – ${DateUtils.formatStatsDate(end)}"
        }

        // Generate discrete days across the period
        val daysList = mutableListOf<LocalDate>()
        var curr = start
        while (!curr.isAfter(end)) {
            daysList.add(curr)
            curr = curr.plusDays(1)
        }

        // Map logs by dateTimestamp
        val logsByDate = scopedLogs.groupBy { it.dateTimestamp }
        val logsByHabit = scopedLogs.groupBy { it.habitId }
        val today = LocalDate.now()

        var totalCompleted = 0
        var totalFailed = 0
        var totalSkipped = 0

        val points = daysList.map { date ->
            val timestamp = DateUtils.normalizeToStartOfDay(date)
            val dayLogs = (logsByDate[timestamp] ?: emptyList()).distinctBy { it.habitId }
            val dayStatuses = dayLogs.mapNotNull { log ->
                activeHabitsMap[log.habitId]?.let { HabitEvaluationEngine.evaluateHabitLog(it, log) } ?: log.status
            }

            val completed = dayStatuses.count { it == LogStatus.COMPLETED }
            val failed = dayStatuses.count { it == LogStatus.FAILED }
            val explicitSkipped = dayStatuses.count { it == LogStatus.SKIPPED }

            // If in the past/today, active habits without completed/failed/explicitSkipped count as skipped
            val pendingOrSkipped = if (!date.isAfter(today)) {
                maxOf(0, activeHabits.size - (completed + failed + explicitSkipped))
            } else 0
            val daySkipped = explicitSkipped + pendingOrSkipped

            totalCompleted += completed
            totalFailed += failed
            totalSkipped += daySkipped

            DayStatsPoint(
                date = date,
                dateLabel = DateUtils.formatChartAxisDate(date),
                timestamp = timestamp,
                completedCount = completed,
                failedCount = failed,
                skippedCount = daySkipped,
                totalCount = activeHabits.size
            )
        }

        val totalActions = totalCompleted + totalFailed + totalSkipped
        val successRate = if (totalActions == 0) 0 else ((totalCompleted * 100) / totalActions)

        val completedPct = if (totalActions == 0) 0f else (totalCompleted * 100f / totalActions)
        val failedPct = if (totalActions == 0) 0f else (totalFailed * 100f / totalActions)
        val skippedPct = if (totalActions == 0) 100f else (totalSkipped * 100f / totalActions)

        // Habit Progress Summary List
        val habitProgress = activeHabits.map { habit ->
            val habitLogs = logsByHabit[habit.id] ?: emptyList()
            val completedDays = habitLogs.count { log ->
                HabitEvaluationEngine.evaluateHabitLog(habit, log) == LogStatus.COMPLETED
            }
            val totalDays = maxOf(1, daysList.size)
            val pct = ((completedDays * 100) / totalDays).coerceIn(0, 100)
            HabitProgressItem(
                habitId = habit.id,
                habitName = habit.name,
                percentage = pct
            )
        }

        StatisticsUiState(
            period = period,
            startDate = start,
            endDate = end,
            dateRangeText = rangeText,
            successRate = successRate,
            completedCount = totalCompleted,
            skippedCount = totalSkipped,
            failedCount = totalFailed,
            habitProgressList = habitProgress,
            completedPercentage = completedPct,
            failedPercentage = failedPct,
            skippedPercentage = skippedPct,
            dailyPoints = points
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = StatisticsUiState()
    )

    fun onSelectPeriod(period: StatsPeriod) {
        _selectedPeriod.value = period
    }

    fun previousPeriod() {
        val curr = _referenceDate.value
        _referenceDate.value = when (_selectedPeriod.value) {
            StatsPeriod.WEEK -> curr.minusDays(7)
            StatsPeriod.MONTH -> curr.minusMonths(1)
            StatsPeriod.YEAR -> curr.minusYears(1)
            StatsPeriod.ALL_TIME -> curr
        }
    }

    fun nextPeriod() {
        val curr = _referenceDate.value
        _referenceDate.value = when (_selectedPeriod.value) {
            StatsPeriod.WEEK -> curr.plusDays(7)
            StatsPeriod.MONTH -> curr.plusMonths(1)
            StatsPeriod.YEAR -> curr.plusYears(1)
            StatsPeriod.ALL_TIME -> curr
        }
    }

    companion object {
        fun provideFactory(
            habitRepository: HabitRepository,
            targetHabitId: Long? = null
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return StatisticsViewModel(habitRepository, targetHabitId) as T
            }
        }
    }
}

