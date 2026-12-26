package com.personalvault.domain.pomodoro.model

/**
 * Status of the Pomodoro countdown session.
 */
enum class PomodoroStatus {
    IDLE,
    RUNNING,
    PAUSED,
    RINGING
}

/**
 * State representing the active Pomodoro session in the foreground service and UI.
 *
 * @property status Current session state (IDLE, RUNNING, PAUSED, RINGING).
 * @property activeTimer The active timer preset being counted down, or null for an ad-hoc timer.
 * @property totalDurationSeconds Total duration of the timer countdown in seconds.
 * @property remainingSeconds Remaining seconds in the countdown.
 */
data class PomodoroSessionState(
    val status: PomodoroStatus = PomodoroStatus.IDLE,
    val activeTimer: PomodoroTimer? = null,
    val totalDurationSeconds: Int = 0,
    val remainingSeconds: Int = 0
) {
    val isRunning: Boolean get() = status == PomodoroStatus.RUNNING
    val isPaused: Boolean get() = status == PomodoroStatus.PAUSED
    val isRinging: Boolean get() = status == PomodoroStatus.RINGING
    val isIdle: Boolean get() = status == PomodoroStatus.IDLE

    val progress: Float
        get() = if (totalDurationSeconds > 0) {
            1f - (remainingSeconds.toFloat() / totalDurationSeconds.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
}

