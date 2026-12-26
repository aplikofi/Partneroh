package com.personalvault.domain.pomodoro

import com.personalvault.data.local.pomodoro.PomodoroTimerEntity
import com.personalvault.data.local.pomodoro.toDomain
import com.personalvault.data.local.pomodoro.toEntity
import com.personalvault.domain.pomodoro.model.PomodoroSessionState
import com.personalvault.domain.pomodoro.model.PomodoroStatus
import com.personalvault.domain.pomodoro.model.PomodoroTimer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PomodoroTimerMappingTest {

    @Test
    fun pomodoroTimer_toEntity_and_toDomain_roundTrip() {
        val original = PomodoroTimer(
            id = 42L,
            name = "Deep Study Block",
            durationSeconds = 1800,
            soundUri = "content://media/internal/audio/media/12",
            vibrate = true,
            linkedHabitId = 7L,
            sortOrder = 3
        )

        val entity = original.toEntity()
        assertEquals(42L, entity.id)
        assertEquals("Deep Study Block", entity.name)
        assertEquals(1800, entity.durationSeconds)
        assertEquals("content://media/internal/audio/media/12", entity.soundUri)
        assertTrue(entity.vibrate)
        assertEquals(7L, entity.linkedHabitId)
        assertEquals(3, entity.sortOrder)

        val mappedBack = entity.toDomain()
        assertEquals(original, mappedBack)
    }

    @Test
    fun pomodoroSessionState_computesProgressCorrectly() {
        val state = PomodoroSessionState(
            status = PomodoroStatus.RUNNING,
            totalDurationSeconds = 1000,
            remainingSeconds = 250
        )

        assertTrue(state.isRunning)
        assertFalse(state.isPaused)
        assertFalse(state.isRinging)
        assertFalse(state.isIdle)

        // Progress should be (1000 - 250) / 1000 = 0.75
        assertEquals(0.75f, state.progress, 0.001f)
    }

    @Test
    fun pomodoroSessionState_idleAndRingingStates() {
        val idleState = PomodoroSessionState()
        assertTrue(idleState.isIdle)
        assertEquals(0f, idleState.progress, 0.001f)

        val ringingState = PomodoroSessionState(
            status = PomodoroStatus.RINGING,
            totalDurationSeconds = 1500,
            remainingSeconds = 0
        )
        assertTrue(ringingState.isRinging)
        assertFalse(ringingState.isRunning)
        assertEquals(1.0f, ringingState.progress, 0.001f)
    }
}

