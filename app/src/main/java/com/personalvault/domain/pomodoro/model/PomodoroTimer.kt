package com.personalvault.domain.pomodoro.model

/**
 * Domain model representing a configured Pomodoro countdown timer.
 *
 * @property id Unique database ID (0 for new unpersisted timer).
 * @property name Human-readable name (e.g., "Deep Work", "Study Sprint", "Quick Break").
 * @property durationSeconds Countdown duration in seconds (e.g., 1500 for 25:00).
 * @property soundUri Custom sound URI or null to use the default Settings notification/alarm sound.
 * @property vibrate Whether to vibrate when timer completes.
 * @property linkedHabitId Optional Habit ID to credit progress to upon completion.
 * @property sortOrder Display sorting order.
 */
data class PomodoroTimer(
    val id: Long = 0L,
    val name: String,
    val durationSeconds: Int,
    val soundUri: String? = null,
    val vibrate: Boolean = true,
    val linkedHabitId: Long? = null,
    val sortOrder: Int = 0
)

