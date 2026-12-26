package com.personalvault.data.repository

import androidx.room.withTransaction
import com.personalvault.data.local.AppDatabase
import com.personalvault.data.local.dao.HabitDao
import com.personalvault.data.local.dao.HabitDailyNoteDao
import com.personalvault.data.local.dao.HabitLogDao
import com.personalvault.data.local.entity.HabitDailyNoteEntity
import com.personalvault.data.local.entity.HabitEntity
import com.personalvault.data.local.entity.HabitLogEntity
import com.personalvault.data.local.model.EvaluationType
import com.personalvault.data.local.model.FrequencyType
import com.personalvault.data.local.model.LogStatus
import com.personalvault.data.local.model.PeriodUnit
import com.personalvault.data.local.model.StopwatchGoalType
import com.personalvault.domain.engine.HabitEvaluationEngine
import com.personalvault.domain.engine.HabitScheduleEvaluator
import com.personalvault.ui.util.ChecklistJsonUtils
import com.personalvault.ui.util.DateUtils
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface HabitRepository {
    fun getHabitsStream(isPeriodic: Boolean, isArchived: Boolean = false): Flow<List<HabitEntity>>
    fun getAllHabitsStream(): Flow<List<HabitEntity>>
    fun getAllHabitsIncludingPeriodicStream(): Flow<List<HabitEntity>>
    fun getHabitByIdStream(id: Long): Flow<HabitEntity?>
    suspend fun insertHabit(habit: HabitEntity): Long
    suspend fun updateHabit(habit: HabitEntity)
    suspend fun updateHabitDescription(habitId: Long, description: String?)
    suspend fun deleteHabit(habit: HabitEntity)
    suspend fun setHabitArchived(habitId: Long, archived: Boolean)
    suspend fun insertOrUpdateLog(log: HabitLogEntity)
    suspend fun getLogForHabitAndDate(habitId: Long, dateTimestamp: Long): HabitLogEntity?
    suspend fun deleteLogForDate(habitId: Long, dateTimestamp: Long)
    fun getLogsForDateStream(dateTimestamp: Long): Flow<List<HabitLogEntity>>
    fun getLogsForDateRangeStream(startDate: Long, endDate: Long): Flow<List<HabitLogEntity>>
    fun getLogsBetweenStream(startMillis: Long, endMillis: Long): Flow<List<HabitLogEntity>>
    fun getLogsForHabitBetweenStream(habitId: Long, startMillis: Long, endMillis: Long): Flow<List<HabitLogEntity>>
    fun getLogsForHabitStream(habitId: Long): Flow<List<HabitLogEntity>>
    fun getAllLogsStream(): Flow<List<HabitLogEntity>>
    suspend fun calculateCurrentStreak(habitId: Long): Int

    // Daily reflection notes
    fun getDailyNoteStream(habitId: Long, dateMillis: Long): Flow<HabitDailyNoteEntity?>
    suspend fun getDailyNote(habitId: Long, dateMillis: Long): HabitDailyNoteEntity?
    suspend fun insertOrUpdateDailyNote(note: HabitDailyNoteEntity): Long
    suspend fun deleteDailyNote(habitId: Long, dateMillis: Long)
    suspend fun markHabitCompletedForToday(habitId: Long)
    suspend fun getHabitById(id: Long): HabitEntity?
    suspend fun creditTimerDurationToHabit(
        habitId: Long,
        durationSeconds: Int,
        dateTimestamp: Long = DateUtils.getTodayStartOfDayMillis()
    ): HabitLogEntity?
    suspend fun saveLoggedHabitValue(
        habitId: Long,
        value: Double,
        dateTimestamp: Long = DateUtils.getTodayStartOfDayMillis()
    ): HabitLogEntity?
    suspend fun toggleHabitChecklistItem(
        habitId: Long,
        dateTimestamp: Long,
        itemId: String,
        isDone: Boolean,
        seedCompletedIds: Set<String> = emptySet()
    ): HabitLogEntity?
}

class OfflineHabitRepository(
    private val habitDao: HabitDao,
    private val habitLogDao: HabitLogDao,
    private val habitDailyNoteDao: HabitDailyNoteDao,
    private val database: AppDatabase? = null
) : HabitRepository {

    private suspend inline fun <T> runInTransaction(crossinline block: suspend () -> T): T {
        return if (database != null) {
            database.withTransaction { block() }
        } else {
            block()
        }
    }

    override fun getHabitsStream(isPeriodic: Boolean, isArchived: Boolean): Flow<List<HabitEntity>> {
        return habitDao.getHabitsFlow(isPeriodic, isArchived)
    }

    override fun getAllHabitsStream(): Flow<List<HabitEntity>> {
        return habitDao.getAllHabitsFlow()
    }

    override fun getAllHabitsIncludingPeriodicStream(): Flow<List<HabitEntity>> {
        return habitDao.getAllHabitsIncludingPeriodicFlow()
    }

    override fun getHabitByIdStream(id: Long): Flow<HabitEntity?> {
        return habitDao.getHabitById(id)
    }

    override suspend fun insertHabit(habit: HabitEntity): Long {
        return habitDao.insertHabit(habit)
    }

    override suspend fun updateHabit(habit: HabitEntity) = runInTransaction {
        habitDao.updateHabit(habit)
        if (habit.evaluationType == EvaluationType.CHECKLIST) {
            val todayTimestamp = DateUtils.getTodayStartOfDayMillis()
            val todayLog = habitLogDao.getLogForHabitAndDate(habit.id, todayTimestamp)
            if (todayLog != null && todayLog.status != LogStatus.FAILED && todayLog.status != LogStatus.SKIPPED) {
                val validIds = ChecklistJsonUtils.deserializeChecklist(habit.checklistItemsJson)
                    .map { it.id }
                    .toSet()
                val checkedIds = ChecklistJsonUtils.deserializeCompletedIds(todayLog.completedChecklistItemIdsJson)
                    .intersect(validIds)
                val progress = ChecklistJsonUtils.evaluateItemsAgainstIds(
                    items = ChecklistJsonUtils.deserializeChecklist(habit.checklistItemsJson),
                    completedIds = checkedIds
                )
                if (progress.doneCount == 0 && todayLog.noteText.isNullOrBlank()) {
                    habitLogDao.deleteLogForDate(habit.id, todayTimestamp)
                } else {
                    val newStatus = when {
                        progress.isAllDone -> LogStatus.COMPLETED
                        progress.doneCount > 0 -> LogStatus.PARTIAL
                        else -> LogStatus.SKIPPED
                    }
                    habitLogDao.insertOrUpdateLog(
                        todayLog.copy(
                            status = newStatus,
                            valueLogged = progress.doneCount.toDouble(),
                            completedChecklistItemIdsJson = ChecklistJsonUtils.serializeCompletedIds(checkedIds)
                        )
                    )
                }
            }
        }
    }

    override suspend fun updateHabitDescription(habitId: Long, description: String?) {
        habitDao.updateDescription(habitId, description)
    }

    override suspend fun deleteHabit(habit: HabitEntity) = runInTransaction {
        habitDailyNoteDao.deleteAllNotesForHabit(habit.id)
        habitDao.deleteHabit(habit)
    }

    override suspend fun setHabitArchived(habitId: Long, archived: Boolean) {
        habitDao.setHabitArchived(habitId, archived)
    }

    override suspend fun getLogForHabitAndDate(habitId: Long, dateTimestamp: Long): HabitLogEntity? {
        return habitLogDao.getLogForHabitAndDate(habitId, dateTimestamp)
    }

    override suspend fun insertOrUpdateLog(log: HabitLogEntity) = runInTransaction {
        val logToSave = if (log.id == 0L) {
            val existing = habitLogDao.getLogForHabitAndDate(log.habitId, log.dateTimestamp)
            if (existing != null) {
                log.copy(
                    id = existing.id,
                    noteText = log.noteText ?: existing.noteText
                )
            } else {
                log
            }
        } else {
            log
        }
        habitLogDao.insertOrUpdateLog(logToSave)
    }

    override suspend fun deleteLogForDate(habitId: Long, dateTimestamp: Long) {
        habitLogDao.deleteLogForDate(habitId, dateTimestamp)
    }

    override fun getLogsForDateStream(dateTimestamp: Long): Flow<List<HabitLogEntity>> {
        return habitLogDao.getLogsForDate(dateTimestamp)
    }

    override fun getLogsForDateRangeStream(startDate: Long, endDate: Long): Flow<List<HabitLogEntity>> {
        return habitLogDao.getLogsForDateRange(startDate, endDate)
    }

    override fun getLogsBetweenStream(startMillis: Long, endMillis: Long): Flow<List<HabitLogEntity>> {
        return habitLogDao.getLogsBetween(startMillis, endMillis)
    }

    override fun getLogsForHabitBetweenStream(habitId: Long, startMillis: Long, endMillis: Long): Flow<List<HabitLogEntity>> {
        return habitLogDao.getLogsForHabitBetween(habitId, startMillis, endMillis)
    }

    override fun getLogsForHabitStream(habitId: Long): Flow<List<HabitLogEntity>> {
        return habitLogDao.getLogsForHabit(habitId)
    }

    override fun getAllLogsStream(): Flow<List<HabitLogEntity>> {
        return habitLogDao.getAllLogs()
    }

    override fun getDailyNoteStream(habitId: Long, dateMillis: Long): Flow<HabitDailyNoteEntity?> {
        return habitDailyNoteDao.getNoteForDateStream(habitId, dateMillis)
    }

    override suspend fun getDailyNote(habitId: Long, dateMillis: Long): HabitDailyNoteEntity? {
        return habitDailyNoteDao.getNoteForDate(habitId, dateMillis)
    }

    override suspend fun insertOrUpdateDailyNote(note: HabitDailyNoteEntity): Long {
        return habitDailyNoteDao.insertOrUpdateNote(note)
    }

    override suspend fun deleteDailyNote(habitId: Long, dateMillis: Long) {
        habitDailyNoteDao.deleteNoteForDate(habitId, dateMillis)
    }

    override suspend fun markHabitCompletedForToday(habitId: Long) = runInTransaction {
        val habit = habitDao.getHabitByIdDirect(habitId) ?: return@runInTransaction
        if (habit.evaluationType == EvaluationType.CHECKLIST) return@runInTransaction
        val todayTimestamp = DateUtils.getTodayStartOfDayMillis()
        val existingLog = habitLogDao.getLogForHabitAndDate(habitId, todayTimestamp)
        val target = HabitEvaluationEngine.resolveCompletionTarget(habit)
        habitLogDao.insertOrUpdateLog(
            HabitLogEntity(
                id = existingLog?.id ?: 0L,
                habitId = habitId,
                dateTimestamp = todayTimestamp,
                status = LogStatus.COMPLETED,
                valueLogged = target,
                noteText = existingLog?.noteText,
                completedChecklistItemIdsJson = existingLog?.completedChecklistItemIdsJson
            )
        )
    }

    override suspend fun getHabitById(id: Long): HabitEntity? {
        return habitDao.getHabitByIdDirect(id)
    }

    override suspend fun creditTimerDurationToHabit(
        habitId: Long,
        durationSeconds: Int,
        dateTimestamp: Long
    ): HabitLogEntity? =
        runInTransaction {
            val habit = habitDao.getHabitByIdDirect(habitId) ?: return@runInTransaction null
            val existingLog = habitLogDao.getLogForHabitAndDate(habitId, dateTimestamp)

            // Checklist habits can only complete via checking every checklist item
            if (habit.evaluationType == EvaluationType.CHECKLIST) {
                return@runInTransaction existingLog
            }

            val addedValue = when (habit.evaluationType) {
                EvaluationType.TIMER -> durationSeconds / 60.0
                EvaluationType.STOPWATCH -> when (habit.stopwatchGoalType ?: StopwatchGoalType.ANY_ACTIVITY) {
                    StopwatchGoalType.TIME_GOAL,
                    StopwatchGoalType.ANY_ACTIVITY -> durationSeconds.toDouble()
                    StopwatchGoalType.SESSION_GOAL -> 1.0
                }
                EvaluationType.YES_NO,
                EvaluationType.CHECKLIST -> 1.0
                EvaluationType.NUMERIC_VALUE -> durationSeconds / 60.0
            }

            val currentValue = existingLog?.valueLogged ?: 0.0
            val newValue = currentValue + addedValue
            val status = HabitEvaluationEngine.evaluateHabitStatus(habit, newValue) ?: LogStatus.COMPLETED

            val updatedLog = HabitLogEntity(
                id = existingLog?.id ?: 0L,
                habitId = habitId,
                dateTimestamp = dateTimestamp,
                status = status,
                valueLogged = newValue,
                noteText = existingLog?.noteText,
                completedChecklistItemIdsJson = existingLog?.completedChecklistItemIdsJson
            )
            habitLogDao.insertOrUpdateLog(updatedLog)
            updatedLog
        }

    override suspend fun saveLoggedHabitValue(
        habitId: Long,
        value: Double,
        dateTimestamp: Long
    ): HabitLogEntity? = runInTransaction {
        val habit = habitDao.getHabitByIdDirect(habitId) ?: return@runInTransaction null
        if (habit.evaluationType == EvaluationType.CHECKLIST) {
            return@runInTransaction habitLogDao.getLogForHabitAndDate(habitId, dateTimestamp)
        }
        if (value <= 0.0) {
            habitLogDao.deleteLogForDate(habitId, dateTimestamp)
            return@runInTransaction null
        }
        val existingLog = habitLogDao.getLogForHabitAndDate(habitId, dateTimestamp)
        val evaluatedStatus = HabitEvaluationEngine.evaluateHabitStatus(habit, value) ?: LogStatus.PARTIAL
        val updatedLog = HabitLogEntity(
            id = existingLog?.id ?: 0L,
            habitId = habitId,
            dateTimestamp = dateTimestamp,
            status = evaluatedStatus,
            valueLogged = value,
            noteText = existingLog?.noteText,
            completedChecklistItemIdsJson = existingLog?.completedChecklistItemIdsJson
        )
        habitLogDao.insertOrUpdateLog(updatedLog)
        updatedLog
    }

    override suspend fun toggleHabitChecklistItem(
        habitId: Long,
        dateTimestamp: Long,
        itemId: String,
        isDone: Boolean,
        seedCompletedIds: Set<String>
    ): HabitLogEntity? = runInTransaction {
        val habit = habitDao.getHabitByIdDirect(habitId) ?: return@runInTransaction null
        val items = ChecklistJsonUtils.deserializeChecklist(habit.checklistItemsJson)
        if (items.isEmpty()) return@runInTransaction null

        val validItemIds = items.map { it.id }.toSet()
        val existingLog = habitLogDao.getLogForHabitAndDate(habitId, dateTimestamp)
        val currentChecked = if (existingLog != null) {
            ChecklistJsonUtils.deserializeCompletedIds(existingLog.completedChecklistItemIdsJson)
        } else {
            seedCompletedIds
        }.intersect(validItemIds).toMutableSet()

        if (itemId in validItemIds) {
            if (isDone) currentChecked.add(itemId) else currentChecked.remove(itemId)
        }

        val progress = ChecklistJsonUtils.evaluateItemsAgainstIds(items, currentChecked)
        if (progress.doneCount == 0) {
            if (existingLog != null && !existingLog.noteText.isNullOrBlank()) {
                val cleared = existingLog.copy(
                    status = LogStatus.SKIPPED,
                    valueLogged = 0.0,
                    completedChecklistItemIdsJson = ChecklistJsonUtils.serializeCompletedIds(emptySet())
                )
                habitLogDao.insertOrUpdateLog(cleared)
                return@runInTransaction cleared
            } else {
                habitLogDao.deleteLogForDate(habitId, dateTimestamp)
                return@runInTransaction null
            }
        }

        val newStatus = if (progress.isAllDone) LogStatus.COMPLETED else LogStatus.PARTIAL
        val updatedLog = HabitLogEntity(
            id = existingLog?.id ?: 0L,
            habitId = habitId,
            dateTimestamp = dateTimestamp,
            status = newStatus,
            valueLogged = progress.doneCount.toDouble(),
            noteText = existingLog?.noteText,
            completedChecklistItemIdsJson = ChecklistJsonUtils.serializeCompletedIds(currentChecked)
        )
        habitLogDao.insertOrUpdateLog(updatedLog)
        updatedLog
    }

    override suspend fun calculateCurrentStreak(habitId: Long): Int {
        val habit = habitDao.getHabitByIdDirect(habitId) ?: return 0
        val logs = habitLogDao.getLogsForHabitList(habitId)
        val logsByDate = logs.associateBy { it.dateTimestamp }

        val startDate = DateUtils.toLocalDate(habit.startDate)
        val today = LocalDate.now()
        val todayTimestamp = DateUtils.normalizeToStartOfDay(today)
        val todayLog = logsByDate[todayTimestamp]

        val todayStatus = HabitEvaluationEngine.evaluateHabitLog(habit, todayLog)
        if (todayStatus == LogStatus.FAILED) {
            return 0
        }

        var streak = 0
        var checkDate: LocalDate
        if (todayStatus == LogStatus.COMPLETED) {
            streak++
            checkDate = today.minusDays(1)
        } else {
            checkDate = today.minusDays(1)
        }

        var steps = 0
        while (!checkDate.isBefore(startDate) && steps < 36500) {
            steps++
            val ts = DateUtils.normalizeToStartOfDay(checkDate)
            val log = logsByDate[ts]

            when (HabitEvaluationEngine.evaluateHabitLog(habit, log)) {
                LogStatus.COMPLETED -> streak++
                LogStatus.FAILED -> break
                LogStatus.SKIPPED -> {
                    // Explicit skip preserves streak without incrementing
                }
                else -> {
                    val completedCountInPeriod = when (habit.frequency) {
                        FrequencyType.DAYS_PER_PERIOD -> {
                            val unit = habit.periodUnit ?: PeriodUnit.WEEK
                            val (pStart, pEnd) = HabitScheduleEvaluator.getPeriodBounds(ts, unit)
                            logs.count { it.dateTimestamp in pStart..pEnd && it.status == LogStatus.COMPLETED }
                        }
                        FrequencyType.WEEKLY -> {
                            val (pStart, pEnd) = HabitScheduleEvaluator.getPeriodBounds(ts, PeriodUnit.WEEK)
                            logs.count { it.dateTimestamp in pStart..pEnd && it.status == LogStatus.COMPLETED }
                        }
                        FrequencyType.MONTHLY -> {
                            val (pStart, pEnd) = HabitScheduleEvaluator.getPeriodBounds(ts, PeriodUnit.MONTH)
                            logs.count { it.dateTimestamp in pStart..pEnd && it.status == LogStatus.COMPLETED }
                        }
                        else -> 0
                    }
                    val isScheduled = HabitScheduleEvaluator.isHabitScheduledForDate(
                        habit = habit,
                        dateMillis = ts,
                        completedCountInPeriod = completedCountInPeriod
                    )
                    if (isScheduled) {
                        break
                    }
                }
            }
            checkDate = checkDate.minusDays(1)
        }

        return streak
    }
}
