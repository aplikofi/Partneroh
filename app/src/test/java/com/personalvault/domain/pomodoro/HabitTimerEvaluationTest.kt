package com.personalvault.domain.pomodoro

import com.personalvault.data.local.entity.HabitEntity
import com.personalvault.data.local.model.EvaluationType
import com.personalvault.data.local.model.LogStatus
import com.personalvault.domain.engine.HabitEvaluationEngine
import org.junit.Assert.assertEquals
import org.junit.Test

class HabitTimerEvaluationTest {

    @Test
    fun evaluateHabitStatus_timerHabit_reachesTarget() {
        val habit = HabitEntity(
            id = 1L,
            name = "Deep Study",
            category = "Study",
            startDate = 1000L,
            evaluationType = EvaluationType.TIMER,
            timerDurationMinutes = 25
        )

        // Halfway logged (12.5 minutes) -> PARTIAL
        val statusPartial = HabitEvaluationEngine.evaluateHabitStatus(habit, 12.5)
        assertEquals(LogStatus.PARTIAL, statusPartial)

        // Completed 25 minutes -> COMPLETED
        val statusComplete = HabitEvaluationEngine.evaluateHabitStatus(habit, 25.0)
        assertEquals(LogStatus.COMPLETED, statusComplete)

        // Exceeded 30 minutes -> COMPLETED
        val statusExceeded = HabitEvaluationEngine.evaluateHabitStatus(habit, 30.0)
        assertEquals(LogStatus.COMPLETED, statusExceeded)
    }

    @Test
    fun evaluateHabitStatus_yesNoHabit_withCreditedTimer() {
        val habit = HabitEntity(
            id = 2L,
            name = "Morning Meditation",
            category = "Mindfulness",
            startDate = 1000L,
            evaluationType = EvaluationType.YES_NO
        )

        // Any completion credit (1.0) -> COMPLETED
        val status = HabitEvaluationEngine.evaluateHabitStatus(habit, 1.0)
        assertEquals(LogStatus.COMPLETED, status)
    }
}
