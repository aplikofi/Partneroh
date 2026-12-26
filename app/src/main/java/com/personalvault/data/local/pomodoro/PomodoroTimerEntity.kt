package com.personalvault.data.local.pomodoro

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.personalvault.domain.pomodoro.model.PomodoroTimer

/**
 * Room entity storing a Pomodoro timer preset in the `pomodoro_timers` table.
 */
@Entity(tableName = "pomodoro_timers")
data class PomodoroTimerEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val durationSeconds: Int,
    val soundUri: String? = null,
    val vibrate: Boolean = true,
    val linkedHabitId: Long? = null,
    val sortOrder: Int = 0
)

/**
 * Maps this [PomodoroTimerEntity] to its pure-Kotlin [PomodoroTimer] domain model.
 */
fun PomodoroTimerEntity.toDomain(): PomodoroTimer = PomodoroTimer(
    id = id,
    name = name,
    durationSeconds = durationSeconds,
    soundUri = soundUri,
    vibrate = vibrate,
    linkedHabitId = linkedHabitId,
    sortOrder = sortOrder
)

/**
 * Maps this [PomodoroTimer] domain model to a Room [PomodoroTimerEntity].
 */
fun PomodoroTimer.toEntity(): PomodoroTimerEntity = PomodoroTimerEntity(
    id = id,
    name = name,
    durationSeconds = durationSeconds,
    soundUri = soundUri,
    vibrate = vibrate,
    linkedHabitId = linkedHabitId,
    sortOrder = sortOrder
)

