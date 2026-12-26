package com.personalvault.domain.engine

import com.personalvault.data.local.entity.HabitEntity
import com.personalvault.data.local.entity.HabitLogEntity
import com.personalvault.data.local.entity.TaskEntity
import com.personalvault.data.local.model.EvaluationType
import com.personalvault.data.local.model.GoalType
import com.personalvault.data.local.model.LogStatus
import com.personalvault.data.local.model.StopwatchGoalType
import com.personalvault.data.local.model.TimerCompletionGoal
import com.personalvault.ui.util.ChecklistJsonUtils

/**
 * Shared pure-Kotlin evaluation engine for both Habits/Periodic Tasks ([HabitEntity])
 * and Single Tasks ([TaskEntity]).
 */
object HabitEvaluationEngine {

    private data class EvaluationSpec(
        val evaluationType: EvaluationType,
        val targetNumericValue: Double?,
        val targetUnit: String?,
        val goalType: GoalType?,
        val timerDurationMinutes: Int?,
        val timerCompletionGoal: TimerCompletionGoal?,
        val timerCustomGoalMinutes: Int?,
        val stopwatchGoalType: StopwatchGoalType?,
        val stopwatchTargetValue: Double?,
        val checklistItemsJson: String?
    )

    private fun HabitEntity.toSpec(): EvaluationSpec = EvaluationSpec(
        evaluationType = evaluationType,
        targetNumericValue = targetNumericValue,
        targetUnit = targetUnit,
        goalType = goalType,
        timerDurationMinutes = timerDurationMinutes,
        timerCompletionGoal = timerCompletionGoal,
        timerCustomGoalMinutes = timerCustomGoalMinutes,
        stopwatchGoalType = stopwatchGoalType,
        stopwatchTargetValue = stopwatchTargetValue,
        checklistItemsJson = checklistItemsJson
    )

    private fun TaskEntity.toSpec(): EvaluationSpec = EvaluationSpec(
        evaluationType = evaluationType,
        targetNumericValue = targetNumericValue,
        targetUnit = targetUnit,
        goalType = goalType,
        timerDurationMinutes = timerDurationMinutes,
        timerCompletionGoal = timerCompletionGoal,
        timerCustomGoalMinutes = timerCustomGoalMinutes,
        stopwatchGoalType = stopwatchGoalType,
        stopwatchTargetValue = stopwatchTargetValue,
        checklistItemsJson = checklistItemsJson
    )

    /**
     * Evaluates the LogStatus for a habit given its configured evaluation rules and logged value.
     * Returns null if unlogged/pending.
     */
    fun evaluateHabitStatus(habit: HabitEntity, valueLogged: Double?): LogStatus? {
        return evaluateSpecStatus(habit.toSpec(), valueLogged, completedChecklistIdsJson = null)
    }

    /**
     * Evaluates a [HabitEntity] against its [HabitLogEntity] for a given date.
     * For [EvaluationType.CHECKLIST], completion strictly requires every checklist item ID to be
     * present in [HabitLogEntity.completedChecklistItemIdsJson].
     */
    fun evaluateHabitLog(habit: HabitEntity, log: HabitLogEntity?): LogStatus? {
        if (log == null) return null
        if (log.status == LogStatus.FAILED || log.status == LogStatus.SKIPPED) {
            return log.status
        }
        return if (habit.evaluationType == EvaluationType.CHECKLIST) {
            evaluateChecklistIdsStatus(habit.checklistItemsJson, log.completedChecklistItemIdsJson)
        } else {
            log.status
        }
    }

    fun evaluateChecklistIdsStatus(itemsJson: String?, completedIdsJson: String?): LogStatus? {
        val progress = ChecklistJsonUtils.evaluateHabitChecklist(itemsJson, completedIdsJson)
        return when {
            progress.totalCount == 0 -> null
            progress.isAllDone -> LogStatus.COMPLETED
            progress.doneCount > 0 -> LogStatus.PARTIAL
            else -> null
        }
    }

    /**
     * Evaluates a [TaskEntity]'s status from its configured evaluation type and persisted progress.
     */
    fun evaluateTaskStatus(task: TaskEntity): LogStatus? {
        return when (task.evaluationType) {
            EvaluationType.YES_NO -> if (task.isCompleted) LogStatus.COMPLETED else null
            EvaluationType.CHECKLIST -> {
                val progress = ChecklistJsonUtils.evaluateTaskChecklist(task.checklistItemsJson)
                when {
                    progress.totalCount == 0 -> null
                    progress.isAllDone -> LogStatus.COMPLETED
                    progress.doneCount > 0 -> LogStatus.PARTIAL
                    else -> null
                }
            }
            else -> {
                val evaluated = evaluateSpecStatus(
                    spec = task.toSpec(),
                    valueLogged = if (task.loggedValue > 0.0 || task.isCompleted) task.loggedValue else null,
                    completedChecklistIdsJson = null
                )
                if (task.isCompleted && evaluated == null) LogStatus.COMPLETED else evaluated
            }
        }
    }

    private fun evaluateSpecStatus(
        spec: EvaluationSpec,
        valueLogged: Double?,
        completedChecklistIdsJson: String?
    ): LogStatus? {
        if (valueLogged == null && completedChecklistIdsJson == null) return null

        return when (spec.evaluationType) {
            EvaluationType.YES_NO -> {
                val v = valueLogged ?: return null
                when {
                    v >= 1.0 -> LogStatus.COMPLETED
                    v == 0.0 -> LogStatus.FAILED
                    else -> null
                }
            }

            EvaluationType.NUMERIC_VALUE -> {
                val v = valueLogged ?: return null
                val target = spec.targetNumericValue ?: 1.0
                when (spec.goalType ?: GoalType.AT_LEAST) {
                    GoalType.AT_LEAST -> when {
                        v <= 0.0 -> null
                        v >= target -> LogStatus.COMPLETED
                        else -> LogStatus.PARTIAL
                    }
                    GoalType.AT_MOST -> when {
                        v <= target -> LogStatus.COMPLETED
                        else -> LogStatus.FAILED
                    }
                    GoalType.EXACTLY -> when {
                        v <= 0.0 -> null
                        v == target -> LogStatus.COMPLETED
                        v < target -> LogStatus.PARTIAL
                        else -> LogStatus.FAILED
                    }
                }
            }

            EvaluationType.TIMER -> {
                val v = valueLogged ?: return null
                val targetMinutes = if (spec.timerCompletionGoal == TimerCompletionGoal.CUSTOM_GOAL) {
                    (spec.timerCustomGoalMinutes?.toDouble() ?: 1.0)
                } else {
                    (spec.timerDurationMinutes?.toDouble() ?: spec.targetNumericValue ?: 25.0)
                }

                when {
                    v <= 0.0 -> null
                    v >= targetMinutes -> LogStatus.COMPLETED
                    else -> LogStatus.PARTIAL
                }
            }

            EvaluationType.STOPWATCH -> {
                val v = valueLogged ?: return null
                when (spec.stopwatchGoalType ?: StopwatchGoalType.ANY_ACTIVITY) {
                    StopwatchGoalType.ANY_ACTIVITY -> if (v > 0.0) LogStatus.COMPLETED else null
                    StopwatchGoalType.TIME_GOAL -> {
                        val targetSeconds = spec.stopwatchTargetValue ?: 60.0
                        when {
                            v <= 0.0 -> null
                            v >= targetSeconds -> LogStatus.COMPLETED
                            else -> LogStatus.PARTIAL
                        }
                    }
                    StopwatchGoalType.SESSION_GOAL -> {
                        val targetSessions = spec.stopwatchTargetValue ?: 1.0
                        when {
                            v <= 0.0 -> null
                            v >= targetSessions -> LogStatus.COMPLETED
                            else -> LogStatus.PARTIAL
                        }
                    }
                }
            }

            EvaluationType.CHECKLIST -> {
                if (completedChecklistIdsJson != null) {
                    evaluateChecklistIdsStatus(spec.checklistItemsJson, completedChecklistIdsJson)
                } else {
                    val items = ChecklistJsonUtils.deserializeChecklist(spec.checklistItemsJson)
                    if (items.isEmpty()) return null
                    val v = valueLogged ?: return null
                    val total = items.size.toDouble()
                    when {
                        v <= 0.0 -> null
                        v >= total -> LogStatus.COMPLETED
                        else -> LogStatus.PARTIAL
                    }
                }
            }
        }
    }

    /**
     * Resolves the completion target numeric value for [habit] based on its evaluation type.
     */
    fun resolveCompletionTarget(habit: HabitEntity): Double = resolveSpecCompletionTarget(habit.toSpec())

    fun resolveTaskCompletionTarget(task: TaskEntity): Double = resolveSpecCompletionTarget(task.toSpec())

    private fun resolveSpecCompletionTarget(spec: EvaluationSpec): Double {
        return when (spec.evaluationType) {
            EvaluationType.YES_NO -> 1.0
            EvaluationType.NUMERIC_VALUE -> spec.targetNumericValue ?: 1.0
            EvaluationType.TIMER -> if (spec.timerCompletionGoal == TimerCompletionGoal.CUSTOM_GOAL) {
                spec.timerCustomGoalMinutes?.toDouble() ?: 1.0
            } else {
                spec.timerDurationMinutes?.toDouble() ?: spec.targetNumericValue ?: 25.0
            }
            EvaluationType.STOPWATCH -> when (spec.stopwatchGoalType ?: StopwatchGoalType.ANY_ACTIVITY) {
                StopwatchGoalType.ANY_ACTIVITY -> 1.0
                StopwatchGoalType.TIME_GOAL -> spec.stopwatchTargetValue ?: 60.0
                StopwatchGoalType.SESSION_GOAL -> spec.stopwatchTargetValue ?: 1.0
            }
            EvaluationType.CHECKLIST ->
                ChecklistJsonUtils.deserializeChecklist(spec.checklistItemsJson).size.coerceAtLeast(1).toDouble()
        }
    }

    /**
     * Calculates the progress percentage (0 to 100) for a habit given its logged value and status.
     */
    fun calculateProgress(habit: HabitEntity, valueLogged: Double?, status: LogStatus?): Int {
        return calculateSpecProgress(habit.toSpec(), valueLogged, status)
    }

    fun calculateHabitProgress(habit: HabitEntity, log: HabitLogEntity?): Int {
        val status = evaluateHabitLog(habit, log)
        val loggedVal = if (habit.evaluationType == EvaluationType.CHECKLIST) {
            ChecklistJsonUtils.evaluateHabitChecklist(habit.checklistItemsJson, log?.completedChecklistItemIdsJson)
                .doneCount.toDouble()
        } else {
            log?.valueLogged
        }
        return calculateSpecProgress(habit.toSpec(), loggedVal, status)
    }

    fun calculateTaskProgress(task: TaskEntity): Int {
        val status = evaluateTaskStatus(task)
        val loggedVal = if (task.evaluationType == EvaluationType.CHECKLIST) {
            ChecklistJsonUtils.evaluateTaskChecklist(task.checklistItemsJson).doneCount.toDouble()
        } else {
            task.loggedValue
        }
        return calculateSpecProgress(task.toSpec(), loggedVal, status)
    }

    private fun calculateSpecProgress(spec: EvaluationSpec, valueLogged: Double?, status: LogStatus?): Int {
        if (status == LogStatus.COMPLETED) return 100
        if (status == LogStatus.FAILED || status == LogStatus.SKIPPED || valueLogged == null || valueLogged <= 0.0) return 0

        val target = resolveSpecCompletionTarget(spec)
        return ((valueLogged / target) * 100).toInt().coerceIn(0, 99)
    }

    /**
     * Formats the counter badge string displayed on habit cards (e.g., "15m / 30m", "2/5 km", "0/3 sessions").
     */
    fun formatCounterBadge(habit: HabitEntity, valueLogged: Double?, status: LogStatus?): String? {
        return formatSpecCounterBadge(habit.toSpec(), valueLogged, status)
    }

    fun formatHabitCounterBadge(habit: HabitEntity, log: HabitLogEntity?): String? {
        val status = evaluateHabitLog(habit, log)
        val loggedVal = if (habit.evaluationType == EvaluationType.CHECKLIST) {
            ChecklistJsonUtils.evaluateHabitChecklist(habit.checklistItemsJson, log?.completedChecklistItemIdsJson)
                .doneCount.toDouble()
        } else {
            log?.valueLogged
        }
        return formatSpecCounterBadge(habit.toSpec(), loggedVal, status)
    }

    fun formatTaskCounterBadge(task: TaskEntity): String? {
        if (task.evaluationType == EvaluationType.YES_NO) return null
        val status = evaluateTaskStatus(task)
        val loggedVal = if (task.evaluationType == EvaluationType.CHECKLIST) {
            ChecklistJsonUtils.evaluateTaskChecklist(task.checklistItemsJson).doneCount.toDouble()
        } else {
            task.loggedValue
        }
        return formatSpecCounterBadge(task.toSpec(), loggedVal, status)
    }

    private fun formatSpecCounterBadge(spec: EvaluationSpec, valueLogged: Double?, status: LogStatus?): String? {
        val logged = valueLogged ?: 0.0

        return when (spec.evaluationType) {
            EvaluationType.YES_NO -> if (status == LogStatus.COMPLETED) "1/1" else "0/1"
            EvaluationType.NUMERIC_VALUE -> {
                val target = spec.targetNumericValue ?: 1.0
                val unit = spec.targetUnit?.let { " $it" } ?: ""
                "${logged.toInt()}/${target.toInt()}$unit"
            }
            EvaluationType.TIMER -> {
                val targetMins = if (spec.timerCompletionGoal == TimerCompletionGoal.CUSTOM_GOAL) {
                    (spec.timerCustomGoalMinutes ?: 1)
                } else {
                    (spec.timerDurationMinutes ?: spec.targetNumericValue?.toInt() ?: 25)
                }
                if (status == LogStatus.COMPLETED) "${targetMins}m" else "${logged.toInt()}m / ${targetMins}m"
            }
            EvaluationType.STOPWATCH -> {
                when (spec.stopwatchGoalType ?: StopwatchGoalType.ANY_ACTIVITY) {
                    StopwatchGoalType.ANY_ACTIVITY -> {
                        val secs = logged.toLong()
                        val m = secs / 60
                        val s = secs % 60
                        if (m > 0) "${m}m ${s}s" else "${s}s"
                    }
                    StopwatchGoalType.TIME_GOAL -> {
                        val targetSecs = (spec.stopwatchTargetValue ?: 60.0).toLong()
                        val loggedSecs = logged.toLong()
                        "${loggedSecs / 60}m / ${targetSecs / 60}m"
                    }
                    StopwatchGoalType.SESSION_GOAL -> {
                        val targetSessions = (spec.stopwatchTargetValue ?: 1.0).toInt()
                        "${logged.toInt()}/$targetSessions sessions"
                    }
                }
            }
            EvaluationType.CHECKLIST -> {
                val total = ChecklistJsonUtils.deserializeChecklist(spec.checklistItemsJson).size
                "${logged.toInt()}/$total"
            }
        }
    }
}
