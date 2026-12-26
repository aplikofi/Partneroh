package com.personalvault.domain.engine

import com.personalvault.data.local.entity.HabitEntity
import com.personalvault.data.local.entity.HabitLogEntity
import com.personalvault.data.local.entity.TaskEntity
import com.personalvault.data.local.model.FrequencyType
import com.personalvault.data.local.model.LogStatus
import com.personalvault.data.local.model.PeriodUnit
import com.personalvault.ui.util.DateUtils
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.util.Locale

data class TaskDateVisibility(
    val isVisible: Boolean,
    val isCarriedOver: Boolean,
    val designatedDate: LocalDate
)

data class PeriodicTaskDateResolution(
    val isVisible: Boolean,
    val isCarriedOver: Boolean,
    val designatedDate: LocalDate?,
    val effectiveLog: HabitLogEntity?
)

object HabitScheduleEvaluator {

    /**
     * Determines if a habit is scheduled to be performed on the given dateMillis.
     */
    fun isHabitScheduledForDate(
        habit: HabitEntity,
        dateMillis: Long,
        completedCountInPeriod: Int = 0
    ): Boolean {
        val targetDate = DateUtils.toLocalDate(dateMillis)
        val startDate = DateUtils.toLocalDate(habit.startDate)

        if (targetDate.isBefore(startDate)) return false
        if (habit.endDate != null) {
            val endDate = DateUtils.toLocalDate(habit.endDate)
            if (targetDate.isAfter(endDate)) return false
        }

        return when (habit.frequency) {
            FrequencyType.HOURLY,
            FrequencyType.DAILY -> true

            FrequencyType.WEEKLY -> completedCountInPeriod < 1

            FrequencyType.MONTHLY -> completedCountInPeriod < 1

            FrequencyType.REPEAT_N_DAYS -> {
                val daysDiff = ChronoUnit.DAYS.between(startDate, targetDate)
                val n = (habit.frequencyNValue ?: 2).coerceAtLeast(1)
                daysDiff >= 0 && (daysDiff % n == 0L)
            }

            FrequencyType.SPECIFIC_DAYS -> {
                val weekday = targetDate.dayOfWeek.name.take(3)
                val mask = habit.frequencyDaysMask?.split(",")?.map { it.trim().uppercase(Locale.US) } ?: emptyList()
                mask.contains(weekday)
            }

            FrequencyType.SPECIFIC_DAYS_OF_YEAR -> {
                val targetMmDd = String.format(Locale.US, "%02d-%02d", targetDate.monthValue, targetDate.dayOfMonth)
                val json = habit.specificDaysOfYearJson ?: return false
                parseDaysOfYearJson(json).contains(targetMmDd)
            }

            FrequencyType.DAYS_PER_PERIOD -> {
                val quota = habit.periodDaysCount ?: 1
                completedCountInPeriod < quota
            }
        }
    }

    /**
     * Determines whether a single [TaskEntity] should appear on Today's page for [selectedDate],
     * including carry-over to subsequent days up to [today] when uncompleted.
     */
    fun resolveTaskVisibilityForDate(
        task: TaskEntity,
        selectedDate: LocalDate,
        today: LocalDate = LocalDate.now()
    ): TaskDateVisibility {
        val startDate = DateUtils.toLocalDate(task.startDate)
        val dueDate = task.dueDate?.let { DateUtils.toLocalDate(it) }
        val activeStart = if (dueDate != null && dueDate.isBefore(startDate)) dueDate else startDate
        val designatedDate = dueDate ?: startDate

        if (task.isCompleted) {
            val completedDay = task.completedDateTimestamp?.let { DateUtils.toLocalDate(it) } ?: designatedDate
            return TaskDateVisibility(
                isVisible = selectedDate == completedDay,
                isCarriedOver = false,
                designatedDate = designatedDate
            )
        }

        if (selectedDate.isBefore(activeStart)) {
            return TaskDateVisibility(isVisible = false, isCarriedOver = false, designatedDate = designatedDate)
        }

        val isVisible = if (!selectedDate.isAfter(today)) {
            true
        } else {
            selectedDate == activeStart || (dueDate != null && !selectedDate.isAfter(dueDate))
        }

        val isCarriedOver = isVisible && selectedDate.isAfter(designatedDate)
        return TaskDateVisibility(
            isVisible = isVisible,
            isCarriedOver = isCarriedOver,
            designatedDate = designatedDate
        )
    }

    /**
     * Resolves a Periodic Task ([HabitEntity] with `isPeriodicTask = true`) for [selectedDate],
     * carrying uncompleted occurrences forward to subsequent days up to [today] until completed or skipped.
     */
    fun resolvePeriodicTaskForDate(
        habit: HabitEntity,
        selectedDate: LocalDate,
        today: LocalDate,
        logsForHabit: List<HabitLogEntity>
    ): PeriodicTaskDateResolution {
        val targetTimestamp = DateUtils.normalizeToStartOfDay(selectedDate)
        val logOnSelected = logsForHabit.firstOrNull { it.dateTimestamp == targetTimestamp }

        val completedCountInPeriod = when (habit.frequency) {
            FrequencyType.DAYS_PER_PERIOD -> {
                val unit = habit.periodUnit ?: PeriodUnit.WEEK
                val (start, end) = getPeriodBounds(targetTimestamp, unit)
                logsForHabit.count { it.dateTimestamp in start..end && it.status == LogStatus.COMPLETED }
            }
            FrequencyType.WEEKLY -> {
                val (start, end) = getPeriodBounds(targetTimestamp, PeriodUnit.WEEK)
                logsForHabit.count { it.dateTimestamp in start..end && it.status == LogStatus.COMPLETED }
            }
            FrequencyType.MONTHLY -> {
                val (start, end) = getPeriodBounds(targetTimestamp, PeriodUnit.MONTH)
                logsForHabit.count { it.dateTimestamp in start..end && it.status == LogStatus.COMPLETED }
            }
            else -> 0
        }

        val isDirectlyScheduled = isHabitScheduledForDate(
            habit = habit,
            dateMillis = targetTimestamp,
            completedCountInPeriod = completedCountInPeriod
        )

        if (isDirectlyScheduled) {
            val effectiveLog = logOnSelected ?: if (!selectedDate.isAfter(today)) {
                findCarryOverPartialLog(habit, selectedDate, logsForHabit)
            } else null

            return PeriodicTaskDateResolution(
                isVisible = true,
                isCarriedOver = false,
                designatedDate = selectedDate,
                effectiveLog = effectiveLog
            )
        }

        if (logOnSelected != null) {
            return PeriodicTaskDateResolution(
                isVisible = true,
                isCarriedOver = false,
                designatedDate = selectedDate,
                effectiveLog = logOnSelected
            )
        }

        if (selectedDate.isAfter(today)) {
            return PeriodicTaskDateResolution(
                isVisible = false,
                isCarriedOver = false,
                designatedDate = null,
                effectiveLog = null
            )
        }

        val startDate = DateUtils.toLocalDate(habit.startDate)
        val endDate = habit.endDate?.let { DateUtils.toLocalDate(it) }
        val scanCeiling = listOfNotNull(selectedDate.minusDays(1), endDate).minOrNull()
            ?: selectedDate.minusDays(1)

        if (scanCeiling.isBefore(startDate)) {
            return PeriodicTaskDateResolution(false, false, null, null)
        }

        val lastScheduledDate = findMostRecentScheduledDate(habit, startDate, scanCeiling)
            ?: return PeriodicTaskDateResolution(false, false, null, null)

        val lastScheduledTs = DateUtils.normalizeToStartOfDay(lastScheduledDate)
        val dayBeforeSelectedTs = DateUtils.normalizeToStartOfDay(selectedDate.minusDays(1))

        val logsInWindow = logsForHabit.filter {
            it.dateTimestamp in lastScheduledTs..dayBeforeSelectedTs
        }

        val wasResolvedInWindow = when (habit.frequency) {
            FrequencyType.WEEKLY -> {
                val (pStart, pEnd) = getPeriodBounds(lastScheduledTs, PeriodUnit.WEEK)
                logsForHabit.any { it.dateTimestamp in pStart..pEnd && it.status == LogStatus.COMPLETED }
            }
            FrequencyType.MONTHLY -> {
                val (pStart, pEnd) = getPeriodBounds(lastScheduledTs, PeriodUnit.MONTH)
                logsForHabit.any { it.dateTimestamp in pStart..pEnd && it.status == LogStatus.COMPLETED }
            }
            FrequencyType.DAYS_PER_PERIOD -> {
                val unit = habit.periodUnit ?: PeriodUnit.WEEK
                val quota = habit.periodDaysCount ?: 1
                val (pStart, pEnd) = getPeriodBounds(lastScheduledTs, unit)
                logsForHabit.count { it.dateTimestamp in pStart..pEnd && it.status == LogStatus.COMPLETED } >= quota
            }
            else -> logsInWindow.any {
                it.status == LogStatus.COMPLETED || it.status == LogStatus.SKIPPED
            }
        }

        if (wasResolvedInWindow) {
            return PeriodicTaskDateResolution(false, false, null, null)
        }

        val carriedPartialLog = logsInWindow
            .filter { it.status == LogStatus.PARTIAL }
            .maxByOrNull { it.dateTimestamp }

        return PeriodicTaskDateResolution(
            isVisible = true,
            isCarriedOver = true,
            designatedDate = lastScheduledDate,
            effectiveLog = carriedPartialLog
        )
    }

    private fun findCarryOverPartialLog(
        habit: HabitEntity,
        selectedDate: LocalDate,
        logsForHabit: List<HabitLogEntity>
    ): HabitLogEntity? {
        if (habit.frequency == FrequencyType.DAILY || habit.frequency == FrequencyType.HOURLY) {
            return null
        }
        val startDate = DateUtils.toLocalDate(habit.startDate)
        val scanCeiling = selectedDate.minusDays(1)
        if (scanCeiling.isBefore(startDate)) return null
        val prevScheduled = findMostRecentScheduledDate(habit, startDate, scanCeiling) ?: return null
        val prevTs = DateUtils.normalizeToStartOfDay(prevScheduled)
        val ceilingTs = DateUtils.normalizeToStartOfDay(scanCeiling)
        val windowLogs = logsForHabit.filter { it.dateTimestamp in prevTs..ceilingTs }
        if (windowLogs.any { it.status == LogStatus.COMPLETED || it.status == LogStatus.SKIPPED }) {
            return null
        }
        return windowLogs.filter { it.status == LogStatus.PARTIAL }.maxByOrNull { it.dateTimestamp }
    }

    private fun findMostRecentScheduledDate(
        habit: HabitEntity,
        startDate: LocalDate,
        ceilingDate: LocalDate
    ): LocalDate? {
        var cursor = ceilingDate
        var steps = 0
        while (!cursor.isBefore(startDate) && steps < 366) {
            val ts = DateUtils.normalizeToStartOfDay(cursor)
            if (isHabitScheduledForDate(habit, ts, completedCountInPeriod = 0)) {
                return cursor
            }
            cursor = cursor.minusDays(1)
            steps++
        }
        return null
    }

    fun getPeriodBounds(dateMillis: Long, periodUnit: PeriodUnit): Pair<Long, Long> {
        val date = DateUtils.toLocalDate(dateMillis)
        return when (periodUnit) {
            PeriodUnit.WEEK -> {
                val monday = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                val sunday = date.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
                val startMillis = DateUtils.normalizeToStartOfDay(monday)
                val endMillis = DateUtils.normalizeToStartOfDay(sunday) + (24 * 60 * 60 * 1000L - 1)
                Pair(startMillis, endMillis)
            }
            PeriodUnit.MONTH -> {
                val firstDay = date.withDayOfMonth(1)
                val lastDay = date.with(TemporalAdjusters.lastDayOfMonth())
                val startMillis = DateUtils.normalizeToStartOfDay(firstDay)
                val endMillis = DateUtils.normalizeToStartOfDay(lastDay) + (24 * 60 * 60 * 1000L - 1)
                Pair(startMillis, endMillis)
            }
            PeriodUnit.YEAR -> {
                val firstDay = LocalDate.of(date.year, 1, 1)
                val lastDay = LocalDate.of(date.year, 12, 31)
                val startMillis = DateUtils.normalizeToStartOfDay(firstDay)
                val endMillis = DateUtils.normalizeToStartOfDay(lastDay) + (24 * 60 * 60 * 1000L - 1)
                Pair(startMillis, endMillis)
            }
        }
    }

    fun serializeDaysOfYear(days: List<String>): String {
        return days.joinToString(prefix = "[", postfix = "]") { "\"$it\"" }
    }

    fun parseDaysOfYearJson(json: String?): List<String> {
        if (json.isNullOrBlank()) return emptyList()
        val cleaned = json.trim().removeSurrounding("[", "]")
        if (cleaned.isBlank()) return emptyList()
        return cleaned.split(",").map { it.trim().removeSurrounding("\"").trim() }.filter { it.isNotEmpty() }
    }
}
