package com.personalvault.domain.habit

import com.personalvault.data.local.model.StopwatchGoalType

enum class SessionOwnerType {
    HABIT,
    TASK
}

enum class HabitSessionMode {
    TIMER,
    STOPWATCH
}

enum class HabitSessionStatus {
    IDLE,
    RUNNING,
    PAUSED,
    RINGING,
    COMPLETED
}

/**
 * Immutable persisted snapshot of an active or ringing habit/task timer or stopwatch session.
 *
 * Timing is anchored to kernel monotonic time ([startElapsedRealtimeMs] /
 * [targetEndElapsedRealtimeMs]) so deep sleep and backgrounding never lose ticks, with wall-clock
 * ([startWallClockMs] / [targetEndWallClockMs]) and [bootCount] fallbacks across device reboots.
 */
data class HabitSession(
    val sessionKey: String,
    val ownerType: SessionOwnerType,
    val ownerId: Long,
    val title: String,
    val mode: HabitSessionMode,
    val status: HabitSessionStatus = HabitSessionStatus.IDLE,
    val stopwatchGoalType: StopwatchGoalType? = null,
    val totalDurationSeconds: Int = 0,
    val accumulatedSessionSeconds: Long = 0L,
    val baselineLoggedValue: Double = 0.0,
    val sessionCount: Int = 1,
    val targetDateMillis: Long = 0L,
    val startElapsedRealtimeMs: Long = 0L,
    val targetEndElapsedRealtimeMs: Long = 0L,
    val startWallClockMs: Long = 0L,
    val targetEndWallClockMs: Long = 0L,
    val bootCount: Int = -1,
    val isCredited: Boolean = false
) {
    val isRunning: Boolean get() = status == HabitSessionStatus.RUNNING
    val isPaused: Boolean get() = status == HabitSessionStatus.PAUSED
    val isRinging: Boolean get() = status == HabitSessionStatus.RINGING
    val isCompleted: Boolean get() = status == HabitSessionStatus.COMPLETED
    val isActiveOrRinging: Boolean
        get() = status == HabitSessionStatus.RUNNING ||
            status == HabitSessionStatus.PAUSED ||
            status == HabitSessionStatus.RINGING

    /**
     * Computes live session seconds elapsed so far during this session (excluding [baselineLoggedValue]).
     */
    fun computeSessionElapsedSeconds(
        nowElapsedMs: Long,
        nowWallMs: Long,
        currentBootCount: Int
    ): Long {
        return when (status) {
            HabitSessionStatus.IDLE -> 0L
            HabitSessionStatus.PAUSED -> accumulatedSessionSeconds.coerceAtLeast(0L)
            HabitSessionStatus.RINGING,
            HabitSessionStatus.COMPLETED -> {
                if (mode == HabitSessionMode.TIMER && totalDurationSeconds > 0) {
                    maxOf(accumulatedSessionSeconds, totalDurationSeconds.toLong())
                } else {
                    accumulatedSessionSeconds.coerceAtLeast(0L)
                }
            }
            HabitSessionStatus.RUNNING -> {
                val deltaMs = computeElapsedDeltaMs(nowElapsedMs, nowWallMs, currentBootCount)
                val computed = accumulatedSessionSeconds + (deltaMs / 1000L)
                if (mode == HabitSessionMode.TIMER && totalDurationSeconds > 0) {
                    computed.coerceIn(0L, totalDurationSeconds.toLong())
                } else {
                    computed.coerceAtLeast(0L)
                }
            }
        }
    }

    /**
     * Computes live remaining countdown seconds for [HabitSessionMode.TIMER].
     */
    fun computeRemainingSeconds(
        nowElapsedMs: Long,
        nowWallMs: Long,
        currentBootCount: Int
    ): Int {
        if (mode != HabitSessionMode.TIMER) return 0
        return when (status) {
            HabitSessionStatus.IDLE -> totalDurationSeconds.coerceAtLeast(0)
            HabitSessionStatus.RINGING,
            HabitSessionStatus.COMPLETED -> 0
            HabitSessionStatus.PAUSED -> (totalDurationSeconds.toLong() - accumulatedSessionSeconds)
                .coerceAtLeast(0L)
                .toInt()
            HabitSessionStatus.RUNNING -> {
                val sameBoot = currentBootCount >= 0 && bootCount >= 0 &&
                    currentBootCount == bootCount && targetEndElapsedRealtimeMs > 0L
                val remainingMs = if (sameBoot || (bootCount < 0 && targetEndElapsedRealtimeMs > 0L && nowElapsedMs >= startElapsedRealtimeMs)) {
                    targetEndElapsedRealtimeMs - nowElapsedMs
                } else if (targetEndWallClockMs > 0L) {
                    targetEndWallClockMs - nowWallMs
                } else {
                    (totalDurationSeconds.toLong() - accumulatedSessionSeconds) * 1000L
                }
                if (remainingMs <= 0L) 0 else ((remainingMs + 999L) / 1000L).toInt()
            }
        }
    }

    /**
     * Computes total display seconds including [baselineLoggedValue] for UI rendering.
     */
    fun computeTotalDisplaySeconds(
        nowElapsedMs: Long,
        nowWallMs: Long,
        currentBootCount: Int
    ): Long {
        val sessionSecs = computeSessionElapsedSeconds(nowElapsedMs, nowWallMs, currentBootCount)
        return when (mode) {
            HabitSessionMode.TIMER -> (baselineLoggedValue * 60.0).toLong().coerceAtLeast(0L) + sessionSecs
            HabitSessionMode.STOPWATCH -> {
                if (stopwatchGoalType == StopwatchGoalType.SESSION_GOAL) {
                    sessionSecs
                } else {
                    baselineLoggedValue.toLong().coerceAtLeast(0L) + sessionSecs
                }
            }
        }
    }

    /**
     * Wall-clock timestamp for Android Notification `setWhen(...)` so SystemUI's native
     * chronometer counts accurately while running without waking our app every second.
     */
    fun computeChronometerBaseWallClockMs(
        nowElapsedMs: Long,
        nowWallMs: Long,
        currentBootCount: Int
    ): Long {
        return when (mode) {
            HabitSessionMode.TIMER -> {
                val remainingMs = computeRemainingSeconds(nowElapsedMs, nowWallMs, currentBootCount) * 1000L
                nowWallMs + remainingMs
            }
            HabitSessionMode.STOPWATCH -> {
                val displayMs = computeTotalDisplaySeconds(nowElapsedMs, nowWallMs, currentBootCount) * 1000L
                nowWallMs - displayMs
            }
        }
    }

    private fun computeElapsedDeltaMs(
        nowElapsedMs: Long,
        nowWallMs: Long,
        currentBootCount: Int
    ): Long {
        val sameBoot = currentBootCount >= 0 && bootCount >= 0 &&
            currentBootCount == bootCount &&
            startElapsedRealtimeMs > 0L &&
            nowElapsedMs >= startElapsedRealtimeMs
        val monotonicFallback = bootCount < 0 &&
            startElapsedRealtimeMs > 0L &&
            nowElapsedMs >= startElapsedRealtimeMs
        return if (sameBoot || monotonicFallback) {
            (nowElapsedMs - startElapsedRealtimeMs).coerceAtLeast(0L)
        } else if (startWallClockMs > 0L) {
            (nowWallMs - startWallClockMs).coerceAtLeast(0L)
        } else {
            0L
        }
    }

    companion object {
        fun keyFor(ownerType: SessionOwnerType, ownerId: Long): String =
            "${ownerType.name}_$ownerId"
    }
}
