package com.personalvault.data.repository

import androidx.room.withTransaction
import com.personalvault.data.local.AppDatabase
import com.personalvault.data.local.dao.TaskDao
import com.personalvault.data.local.entity.TaskEntity
import com.personalvault.data.local.model.EvaluationType
import com.personalvault.data.local.model.LogStatus
import com.personalvault.data.local.model.StopwatchGoalType
import com.personalvault.domain.engine.HabitEvaluationEngine
import com.personalvault.ui.util.ChecklistJsonUtils
import com.personalvault.ui.util.DateUtils
import kotlinx.coroutines.flow.Flow

interface TaskRepository {
    fun getSingleTasksStream(): Flow<List<TaskEntity>>
    suspend fun getTaskById(taskId: Long): TaskEntity?
    suspend fun insertTask(task: TaskEntity): Long
    suspend fun updateTask(task: TaskEntity)
    suspend fun deleteTask(task: TaskEntity)
    suspend fun setTaskCompleted(
        taskId: Long,
        completed: Boolean,
        completedDateTimestamp: Long? = if (completed) DateUtils.getTodayStartOfDayMillis() else null
    )
    suspend fun toggleTaskChecklistItem(
        taskId: Long,
        itemId: String,
        isDone: Boolean,
        completedDateTimestamp: Long = DateUtils.getTodayStartOfDayMillis()
    ): TaskEntity?
    suspend fun saveLoggedTaskValue(
        taskId: Long,
        value: Double,
        completedDateTimestamp: Long = DateUtils.getTodayStartOfDayMillis()
    ): TaskEntity?
    suspend fun creditTimerDurationToTask(
        taskId: Long,
        durationSeconds: Int,
        completedDateTimestamp: Long = DateUtils.getTodayStartOfDayMillis()
    ): TaskEntity?
}

class OfflineTaskRepository(
    private val taskDao: TaskDao,
    private val database: AppDatabase? = null
) : TaskRepository {

    private suspend inline fun <T> runInTransaction(crossinline block: suspend () -> T): T {
        return if (database != null) {
            database.withTransaction { block() }
        } else {
            block()
        }
    }

    override fun getSingleTasksStream(): Flow<List<TaskEntity>> {
        return taskDao.getSingleTasksFlow()
    }

    override suspend fun getTaskById(taskId: Long): TaskEntity? {
        return taskDao.getTaskByIdDirect(taskId)
    }

    override suspend fun insertTask(task: TaskEntity): Long {
        return taskDao.insertTask(task)
    }

    override suspend fun updateTask(task: TaskEntity) = runInTransaction {
        val sanitized = if (task.evaluationType == EvaluationType.CHECKLIST) {
            val progress = ChecklistJsonUtils.evaluateTaskChecklist(task.checklistItemsJson)
            task.copy(
                loggedValue = progress.doneCount.toDouble(),
                isCompleted = progress.isAllDone,
                completedDateTimestamp = if (progress.isAllDone) {
                    task.completedDateTimestamp ?: DateUtils.getTodayStartOfDayMillis()
                } else {
                    null
                }
            )
        } else {
            task
        }
        taskDao.updateTask(sanitized)
    }

    override suspend fun deleteTask(task: TaskEntity) {
        taskDao.deleteTask(task)
    }

    override suspend fun setTaskCompleted(
        taskId: Long,
        completed: Boolean,
        completedDateTimestamp: Long?
    ) = runInTransaction {
        val existing = taskDao.getTaskByIdDirect(taskId) ?: return@runInTransaction
        if (existing.evaluationType == EvaluationType.CHECKLIST) {
            // Checklist tasks can only complete when every checklist item is done
            return@runInTransaction
        }
        val ts = if (completed) (completedDateTimestamp ?: DateUtils.getTodayStartOfDayMillis()) else null
        taskDao.setTaskCompleted(taskId, completed, ts)
    }

    override suspend fun toggleTaskChecklistItem(
        taskId: Long,
        itemId: String,
        isDone: Boolean,
        completedDateTimestamp: Long
    ): TaskEntity? = runInTransaction {
        val existing = taskDao.getTaskByIdDirect(taskId) ?: return@runInTransaction null
        if (existing.evaluationType != EvaluationType.CHECKLIST) return@runInTransaction existing

        val (updatedJson, progress) = ChecklistJsonUtils.toggleTaskChecklistItem(
            itemsJson = existing.checklistItemsJson,
            itemId = itemId,
            isDone = isDone
        )
        val completed = progress.isAllDone
        val updated = existing.copy(
            checklistItemsJson = updatedJson,
            loggedValue = progress.doneCount.toDouble(),
            isCompleted = completed,
            completedDateTimestamp = if (completed) completedDateTimestamp else null
        )
        taskDao.updateTask(updated)
        updated
    }

    override suspend fun saveLoggedTaskValue(
        taskId: Long,
        value: Double,
        completedDateTimestamp: Long
    ): TaskEntity? = runInTransaction {
        val existing = taskDao.getTaskByIdDirect(taskId) ?: return@runInTransaction null
        if (existing.evaluationType == EvaluationType.CHECKLIST) return@runInTransaction existing

        val safeValue = value.coerceAtLeast(0.0)
        val temp = existing.copy(loggedValue = safeValue, isCompleted = false)
        val status = if (safeValue <= 0.0 && existing.evaluationType != EvaluationType.YES_NO) {
            null
        } else {
            HabitEvaluationEngine.evaluateTaskStatus(temp)
        }
        val isCompleted = status == LogStatus.COMPLETED
        val updated = existing.copy(
            loggedValue = safeValue,
            isCompleted = isCompleted,
            completedDateTimestamp = if (isCompleted) completedDateTimestamp else null
        )
        taskDao.updateTask(updated)
        updated
    }

    override suspend fun creditTimerDurationToTask(
        taskId: Long,
        durationSeconds: Int,
        completedDateTimestamp: Long
    ): TaskEntity? = runInTransaction {
        val existing = taskDao.getTaskByIdDirect(taskId) ?: return@runInTransaction null
        if (existing.evaluationType == EvaluationType.CHECKLIST) return@runInTransaction existing

        val addedValue = when (existing.evaluationType) {
            EvaluationType.TIMER -> durationSeconds / 60.0
            EvaluationType.STOPWATCH -> when (existing.stopwatchGoalType ?: StopwatchGoalType.ANY_ACTIVITY) {
                StopwatchGoalType.TIME_GOAL,
                StopwatchGoalType.ANY_ACTIVITY -> durationSeconds.toDouble()
                StopwatchGoalType.SESSION_GOAL -> 1.0
            }
            EvaluationType.YES_NO,
            EvaluationType.CHECKLIST -> 1.0
            EvaluationType.NUMERIC_VALUE -> durationSeconds / 60.0
        }
        val newValue = existing.loggedValue + addedValue
        saveLoggedTaskValue(taskId, newValue, completedDateTimestamp)
    }
}
