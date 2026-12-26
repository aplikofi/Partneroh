package com.personalvault.domain.engine

import com.personalvault.data.local.entity.HabitEntity
import com.personalvault.data.local.entity.HabitLogEntity
import com.personalvault.data.local.entity.TaskEntity
import com.personalvault.data.local.model.ChecklistItem
import com.personalvault.data.local.model.EvaluationType
import com.personalvault.data.local.model.FrequencyType
import com.personalvault.data.local.model.LogStatus
import com.personalvault.ui.util.ChecklistJsonUtils
import com.personalvault.ui.util.DateUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class HabitChecklistAndCarryOverTest {

    private fun checklistItemsJson(): String = ChecklistJsonUtils.serializeChecklist(
        listOf(
            ChecklistItem(id = "a", text = "Step 1", isDone = false),
            ChecklistItem(id = "b", text = "Step 2", isDone = false),
            ChecklistItem(id = "c", text = "Step 3", isDone = false)
        )
    )

    @Test
    fun checklistHabit_onlyCompletesWhenAllChecklistItemsDone() {
        val habit = HabitEntity(
            id = 1L,
            name = "Morning Routine",
            startDate = DateUtils.normalizeToStartOfDay(LocalDate.of(2026, 12, 1)),
            evaluationType = EvaluationType.CHECKLIST,
            checklistItemsJson = checklistItemsJson()
        )

        // Legacy log without completedChecklistItemIdsJson cannot bypass checklist
        val legacyLog = HabitLogEntity(
            id = 1L,
            habitId = 1L,
            dateTimestamp = habit.startDate,
            status = LogStatus.COMPLETED,
            valueLogged = 3.0,
            completedChecklistItemIdsJson = null
        )
        assertNull(HabitEvaluationEngine.evaluateHabitLog(habit, legacyLog))

        // 0 checked -> null (pending)
        val zeroLog = legacyLog.copy(
            status = LogStatus.PARTIAL,
            valueLogged = 0.0,
            completedChecklistItemIdsJson = ChecklistJsonUtils.serializeCompletedIds(emptySet())
        )
        assertNull(HabitEvaluationEngine.evaluateHabitLog(habit, zeroLog))

        // 2 of 3 checked -> PARTIAL
        val partialLog = legacyLog.copy(
            status = LogStatus.PARTIAL,
            valueLogged = 2.0,
            completedChecklistItemIdsJson = ChecklistJsonUtils.serializeCompletedIds(setOf("a", "b"))
        )
        assertEquals(LogStatus.PARTIAL, HabitEvaluationEngine.evaluateHabitLog(habit, partialLog))
        assertEquals(66, HabitEvaluationEngine.calculateHabitProgress(habit, partialLog))
        assertEquals("2/3", HabitEvaluationEngine.formatHabitCounterBadge(habit, partialLog))

        // All 3 of 3 checked -> COMPLETED
        val completeLog = legacyLog.copy(
            status = LogStatus.COMPLETED,
            valueLogged = 3.0,
            completedChecklistItemIdsJson = ChecklistJsonUtils.serializeCompletedIds(setOf("a", "b", "c"))
        )
        assertEquals(LogStatus.COMPLETED, HabitEvaluationEngine.evaluateHabitLog(habit, completeLog))
        assertEquals(100, HabitEvaluationEngine.calculateHabitProgress(habit, completeLog))
        assertEquals("3/3", HabitEvaluationEngine.formatHabitCounterBadge(habit, completeLog))
    }

    @Test
    fun checklistHabit_addingNewItemDemotesCompletedLogToPartial() {
        val updatedItemsJson = ChecklistJsonUtils.serializeChecklist(
            listOf(
                ChecklistItem(id = "a", text = "Step 1", isDone = false),
                ChecklistItem(id = "b", text = "Step 2", isDone = false),
                ChecklistItem(id = "c", text = "Step 3", isDone = false),
                ChecklistItem(id = "d", text = "Step 4", isDone = false)
            )
        )
        val habit = HabitEntity(
            id = 1L,
            name = "Morning Routine",
            startDate = DateUtils.normalizeToStartOfDay(LocalDate.of(2026, 12, 1)),
            evaluationType = EvaluationType.CHECKLIST,
            checklistItemsJson = updatedItemsJson
        )
        val previouslyCompletedLog = HabitLogEntity(
            id = 1L,
            habitId = 1L,
            dateTimestamp = habit.startDate,
            status = LogStatus.COMPLETED,
            valueLogged = 3.0,
            completedChecklistItemIdsJson = ChecklistJsonUtils.serializeCompletedIds(setOf("a", "b", "c"))
        )

        assertEquals(LogStatus.PARTIAL, HabitEvaluationEngine.evaluateHabitLog(habit, previouslyCompletedLog))
        assertEquals("3/4", HabitEvaluationEngine.formatHabitCounterBadge(habit, previouslyCompletedLog))
    }

    @Test
    fun checklistTask_completesOnlyWhenAllItemsAreDone() {
        val task = TaskEntity(
            id = 5L,
            name = "Pack Bag",
            startDate = DateUtils.normalizeToStartOfDay(LocalDate.of(2026, 12, 6)),
            evaluationType = EvaluationType.CHECKLIST,
            isCompleted = false,
            checklistItemsJson = ChecklistJsonUtils.serializeChecklist(
                listOf(
                    ChecklistItem("1", "Laptop", isDone = true),
                    ChecklistItem("2", "Charger", isDone = false)
                )
            )
        )

        assertEquals(LogStatus.PARTIAL, HabitEvaluationEngine.evaluateTaskStatus(task))
        assertEquals(50, HabitEvaluationEngine.calculateTaskProgress(task))
        assertEquals("1/2", HabitEvaluationEngine.formatTaskCounterBadge(task))

        val (allDoneJson, progress) = ChecklistJsonUtils.toggleTaskChecklistItem(
            itemsJson = task.checklistItemsJson,
            itemId = "2",
            isDone = true
        )
        assertTrue(progress.isAllDone)
        val doneTask = task.copy(checklistItemsJson = allDoneJson, isCompleted = progress.isAllDone, loggedValue = 2.0)
        assertEquals(LogStatus.COMPLETED, HabitEvaluationEngine.evaluateTaskStatus(doneTask))
        assertEquals(100, HabitEvaluationEngine.calculateTaskProgress(doneTask))
    }

    @Test
    fun normalTask_carriesOverWhenUncompletedAndStopsAfterCompletionDate() {
        val dec5 = LocalDate.of(2026, 12, 5)
        val dec6 = LocalDate.of(2026, 12, 6)
        val dec7 = LocalDate.of(2026, 12, 7)

        val uncompletedTask = TaskEntity(
            id = 10L,
            name = "Pay Electricity Bill",
            startDate = DateUtils.normalizeToStartOfDay(dec5),
            isCompleted = false
        )

        val dec5Vis = HabitScheduleEvaluator.resolveTaskVisibilityForDate(uncompletedTask, selectedDate = dec5, today = dec6)
        assertTrue(dec5Vis.isVisible)
        assertFalse(dec5Vis.isCarriedOver)

        // Carried over to Today (Dec 6)
        val dec6Vis = HabitScheduleEvaluator.resolveTaskVisibilityForDate(uncompletedTask, selectedDate = dec6, today = dec6)
        assertTrue(dec6Vis.isVisible)
        assertTrue(dec6Vis.isCarriedOver)

        // Future preview Dec 7 does not show uncompleted past task before Dec 7 arrives
        val dec7Vis = HabitScheduleEvaluator.resolveTaskVisibilityForDate(uncompletedTask, selectedDate = dec7, today = dec6)
        assertFalse(dec7Vis.isVisible)

        // Once completed on Dec 6, stays visible on Dec 6 and does not carry to Dec 7 when Dec 7 is today
        val completedOnDec6 = uncompletedTask.copy(
            isCompleted = true,
            completedDateTimestamp = DateUtils.normalizeToStartOfDay(dec6)
        )
        assertTrue(HabitScheduleEvaluator.resolveTaskVisibilityForDate(completedOnDec6, selectedDate = dec6, today = dec7).isVisible)
        assertFalse(HabitScheduleEvaluator.resolveTaskVisibilityForDate(completedOnDec6, selectedDate = dec7, today = dec7).isVisible)
    }

    @Test
    fun periodicTask_carriesOverUncompletedOccurrenceWithPartialProgress() {
        // 2026-12-01 is Tuesday; scheduled only on TUE
        val dec1 = LocalDate.of(2026, 12, 1)
        val dec2 = LocalDate.of(2026, 12, 2) // Wednesday (unscheduled day)
        val dec3 = LocalDate.of(2026, 12, 3) // Thursday (unscheduled day)

        val periodicChecklist = HabitEntity(
            id = 20L,
            isPeriodicTask = true,
            name = "Clean Kitchen",
            startDate = DateUtils.normalizeToStartOfDay(dec1),
            frequency = FrequencyType.SPECIFIC_DAYS,
            frequencyDaysMask = "TUE",
            evaluationType = EvaluationType.CHECKLIST,
            checklistItemsJson = checklistItemsJson()
        )

        // Partial log on Dec 1 (1/3 checked)
        val partialDec1 = HabitLogEntity(
            id = 1L,
            habitId = 20L,
            dateTimestamp = DateUtils.normalizeToStartOfDay(dec1),
            status = LogStatus.PARTIAL,
            valueLogged = 1.0,
            completedChecklistItemIdsJson = ChecklistJsonUtils.serializeCompletedIds(setOf("a"))
        )

        // On Dec 2 (today), task carries over from Dec 1 AND preserves Dec 1's partial log
        val dec2Res = HabitScheduleEvaluator.resolvePeriodicTaskForDate(
            habit = periodicChecklist,
            selectedDate = dec2,
            today = dec2,
            logsForHabit = listOf(partialDec1)
        )
        assertTrue(dec2Res.isVisible)
        assertTrue(dec2Res.isCarriedOver)
        assertEquals(dec1, dec2Res.designatedDate)
        assertEquals(partialDec1.completedChecklistItemIdsJson, dec2Res.effectiveLog?.completedChecklistItemIdsJson)

        // Once completed on Dec 2, Dec 3 stops carrying it over
        val completedDec2 = HabitLogEntity(
            id = 2L,
            habitId = 20L,
            dateTimestamp = DateUtils.normalizeToStartOfDay(dec2),
            status = LogStatus.COMPLETED,
            valueLogged = 3.0,
            completedChecklistItemIdsJson = ChecklistJsonUtils.serializeCompletedIds(setOf("a", "b", "c"))
        )
        val dec3Res = HabitScheduleEvaluator.resolvePeriodicTaskForDate(
            habit = periodicChecklist,
            selectedDate = dec3,
            today = dec3,
            logsForHabit = listOf(partialDec1, completedDec2)
        )
        assertFalse(dec3Res.isVisible)
    }

    @Test
    fun checklistJsonUtils_roundTripsSpecialCharactersAndWhitespace() {
        val items = listOf(
            ChecklistItem(id = "id-1", text = "Read \"Clean Code\" \\ Chapter 1\nNotes", isDone = true),
            ChecklistItem(id = "id-2", text = "Emoji ✓ & tabs\tready", isDone = false)
        )
        val serialized = ChecklistJsonUtils.serializeChecklist(items)
        val deserialized = ChecklistJsonUtils.deserializeChecklist(serialized)
        assertEquals(items, deserialized)

        val altKeyOrderJson = """[ { "isDone" : true , "text" : "Reordered" , "id" : "x9" } ]"""
        assertEquals(
            listOf(ChecklistItem(id = "x9", text = "Reordered", isDone = true)),
            ChecklistJsonUtils.deserializeChecklist(altKeyOrderJson)
        )

        val ids = linkedSetOf("id-1", "id-2")
        assertEquals(ids, ChecklistJsonUtils.deserializeCompletedIds(ChecklistJsonUtils.serializeCompletedIds(ids)))
    }

    @Test
    fun emptyChecklist_neverEvaluatesAsCompleted() {
        val emptyChecklistHabit = HabitEntity(
            id = 30L,
            name = "Empty Checklist",
            startDate = DateUtils.normalizeToStartOfDay(LocalDate.of(2026, 12, 6)),
            evaluationType = EvaluationType.CHECKLIST,
            checklistItemsJson = "[]"
        )
        assertNull(HabitEvaluationEngine.evaluateHabitStatus(emptyChecklistHabit, 1.0))
        assertNull(
            HabitEvaluationEngine.evaluateHabitLog(
                emptyChecklistHabit,
                HabitLogEntity(
                    id = 1L,
                    habitId = 30L,
                    dateTimestamp = emptyChecklistHabit.startDate,
                    status = LogStatus.COMPLETED,
                    valueLogged = 1.0,
                    completedChecklistItemIdsJson = "[]"
                )
            )
        )

        val emptyChecklistTask = TaskEntity(
            id = 31L,
            name = "Empty Task",
            startDate = DateUtils.normalizeToStartOfDay(LocalDate.of(2026, 12, 6)),
            evaluationType = EvaluationType.CHECKLIST,
            checklistItemsJson = "[]",
            isCompleted = true
        )
        assertNull(HabitEvaluationEngine.evaluateTaskStatus(emptyChecklistTask))
    }

    @Test
    fun taskEntity_supportsTimerStopwatchAndNumericEvaluations() {
        val todayTs = DateUtils.normalizeToStartOfDay(LocalDate.of(2026, 12, 6))
        val timerTask = TaskEntity(
            id = 40L,
            name = "Study Session",
            startDate = todayTs,
            evaluationType = EvaluationType.TIMER,
            timerDurationMinutes = 20,
            loggedValue = 10.0
        )
        assertEquals(LogStatus.PARTIAL, HabitEvaluationEngine.evaluateTaskStatus(timerTask))
        assertEquals(50, HabitEvaluationEngine.calculateTaskProgress(timerTask))
        assertEquals("10m / 20m", HabitEvaluationEngine.formatTaskCounterBadge(timerTask))

        val completedTimerTask = timerTask.copy(loggedValue = 20.0, isCompleted = true)
        assertEquals(LogStatus.COMPLETED, HabitEvaluationEngine.evaluateTaskStatus(completedTimerTask))
        assertEquals(100, HabitEvaluationEngine.calculateTaskProgress(completedTimerTask))
    }
}
