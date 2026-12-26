package com.personalvault.domain.habit

import com.personalvault.data.local.model.StopwatchGoalType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class HabitSessionModelsTest {

    @Test
    fun stopwatch_runningAcrossSleepAndAppClose_computesExactElapsedFromMonotonicClock() {
        val startElapsed = 100_000L
        val startWall = 1_700_000_000_000L
        val session = HabitSession(
            sessionKey = HabitSession.keyFor(SessionOwnerType.HABIT, 7L),
            ownerType = SessionOwnerType.HABIT,
            ownerId = 7L,
            title = "Deep Work",
            mode = HabitSessionMode.STOPWATCH,
            status = HabitSessionStatus.RUNNING,
            stopwatchGoalType = StopwatchGoalType.TIME_GOAL,
            accumulatedSessionSeconds = 120L, // 2 mins from prior run before pause
            baselineLoggedValue = 60.0, // 1 min already logged earlier today
            startElapsedRealtimeMs = startElapsed,
            startWallClockMs = startWall,
            bootCount = 4
        )

        // Simulate 45 minutes in deep sleep / closed app (2,700,000 ms later)
        val nowElapsed = startElapsed + 2_700_000L
        val nowWall = startWall + 2_700_000L

        assertEquals(2820L, session.computeSessionElapsedSeconds(nowElapsed, nowWall, currentBootCount = 4))
        assertEquals(2880L, session.computeTotalDisplaySeconds(nowElapsed, nowWall, currentBootCount = 4))
    }

    @Test
    fun timer_runningAcrossSleep_countsDownAccuratelyAndClampsAtZero() {
        val startElapsed = 50_000L
        val startWall = 1_700_000_000_000L
        val durationSecs = 25 * 60
        val session = HabitSession(
            sessionKey = HabitSession.keyFor(SessionOwnerType.HABIT, 10L),
            ownerType = SessionOwnerType.HABIT,
            ownerId = 10L,
            title = "Meditation",
            mode = HabitSessionMode.TIMER,
            status = HabitSessionStatus.RUNNING,
            totalDurationSeconds = durationSecs,
            accumulatedSessionSeconds = 0L,
            baselineLoggedValue = 5.0,
            startElapsedRealtimeMs = startElapsed,
            targetEndElapsedRealtimeMs = startElapsed + durationSecs * 1000L,
            startWallClockMs = startWall,
            targetEndWallClockMs = startWall + durationSecs * 1000L,
            bootCount = 2
        )

        // 10 minutes later
        val after10mElapsed = startElapsed + 600_000L
        val after10mWall = startWall + 600_000L
        assertEquals(900, session.computeRemainingSeconds(after10mElapsed, after10mWall, currentBootCount = 2))
        assertEquals(600L, session.computeSessionElapsedSeconds(after10mElapsed, after10mWall, currentBootCount = 2))
        // Display seconds includes 5.0 baseline mins (300s) + 600s = 900s
        assertEquals(900L, session.computeTotalDisplaySeconds(after10mElapsed, after10mWall, currentBootCount = 2))

        // Past expiration (30 minutes later)
        val after30mElapsed = startElapsed + 1_800_000L
        val after30mWall = startWall + 1_800_000L
        assertEquals(0, session.computeRemainingSeconds(after30mElapsed, after30mWall, currentBootCount = 2))
        assertEquals(1500L, session.computeSessionElapsedSeconds(after30mElapsed, after30mWall, currentBootCount = 2))
    }

    @Test
    fun stopwatchAndTimer_pausedState_freezesCountersUntilResumed() {
        val pausedTimer = HabitSession(
            sessionKey = HabitSession.keyFor(SessionOwnerType.TASK, 3L),
            ownerType = SessionOwnerType.TASK,
            ownerId = 3L,
            title = "Write Report",
            mode = HabitSessionMode.TIMER,
            status = HabitSessionStatus.PAUSED,
            totalDurationSeconds = 1200,
            accumulatedSessionSeconds = 300L,
            bootCount = 1
        )
        assertEquals(300L, pausedTimer.computeSessionElapsedSeconds(999_999L, 1_700_999_999_000L, 1))
        assertEquals(900, pausedTimer.computeRemainingSeconds(999_999L, 1_700_999_999_000L, 1))
    }

    @Test
    fun session_rebootDetectedViaBootCount_fallsBackToWallClockDelta() {
        val startWall = 1_700_000_000_000L
        val session = HabitSession(
            sessionKey = HabitSession.keyFor(SessionOwnerType.HABIT, 9L),
            ownerType = SessionOwnerType.HABIT,
            ownerId = 9L,
            title = "Reading",
            mode = HabitSessionMode.TIMER,
            status = HabitSessionStatus.RUNNING,
            totalDurationSeconds = 1800,
            startElapsedRealtimeMs = 800_000L,
            targetEndElapsedRealtimeMs = 800_000L + 1_800_000L,
            startWallClockMs = startWall,
            targetEndWallClockMs = startWall + 1_800_000L,
            bootCount = 5
        )

        // Device rebooted: bootCount incremented to 6 and elapsedRealtime reset to 20_000L
        val postBootWall = startWall + 600_000L
        assertEquals(1200, session.computeRemainingSeconds(nowElapsedMs = 20_000L, nowWallMs = postBootWall, currentBootCount = 6))
        assertEquals(600L, session.computeSessionElapsedSeconds(nowElapsedMs = 20_000L, nowWallMs = postBootWall, currentBootCount = 6))
    }

    @Test
    fun sessionKey_separatesHabitsAndTasksWithSameId() {
        assertNotEquals(
            HabitSession.keyFor(SessionOwnerType.HABIT, 1L),
            HabitSession.keyFor(SessionOwnerType.TASK, 1L)
        )
    }
}
