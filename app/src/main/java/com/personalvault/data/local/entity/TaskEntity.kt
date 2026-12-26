package com.personalvault.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.personalvault.data.local.model.EvaluationType
import com.personalvault.data.local.model.GoalType
import com.personalvault.data.local.model.PriorityLevel
import com.personalvault.data.local.model.StopwatchGoalType
import com.personalvault.data.local.model.TimerCompletionGoal

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val category: String = "Other",
    val startDate: Long,
    val dueDate: Long? = null,
    val priority: PriorityLevel = PriorityLevel.DEFAULT,
    val isCompleted: Boolean = false,
    val evaluationType: EvaluationType = EvaluationType.YES_NO,
    val targetNumericValue: Double? = null,
    val targetUnit: String? = null,
    val goalType: GoalType? = null,
    val timerDurationMinutes: Int? = null,
    val timerCompletionGoal: TimerCompletionGoal? = null,
    val timerCustomGoalMinutes: Int? = null,
    val stopwatchGoalType: StopwatchGoalType? = null,
    val stopwatchTargetValue: Double? = null,
    val checklistItemsJson: String? = null,
    val loggedValue: Double = 0.0,
    val completedDateTimestamp: Long? = null,
    val description: String? = null,
    val notesEnabled: Boolean = false,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int? = null,
    val reminderMinute: Int? = null,
    val reminderType: String = "Notification",
    val reminderSound: Boolean = true,
    val reminderVibration: Boolean = true,
    val reminderTimesJson: String? = null,
    val manualOrderIndex: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

