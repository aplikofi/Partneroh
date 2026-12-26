package com.personalvault.domain.alarm

import com.personalvault.data.alarm.scheduler.AlarmScheduler
import com.personalvault.domain.alarm.model.Alarm
import com.personalvault.domain.alarm.model.calculateNextTriggerMillis
import com.personalvault.domain.alarm.model.computeNextTriggerMillis
import com.personalvault.domain.alarm.model.isDayEnabled
import com.personalvault.domain.alarm.model.isRecurring
import com.personalvault.domain.alarm.model.selectedDays
import com.personalvault.util.BillReminderScheduler
import com.personalvault.util.RecurringExpenseScheduler
import com.personalvault.util.ReminderScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

class AlarmScheduleTest {

    private val utc = ZoneId.of("UTC")

    @Test
    fun oneTimeAlarm_sameDayFuture_schedulesToday() {
        val alarm = Alarm(hour = 7, minute = 30, daysOfWeekMask = 0)
        assertFalse(alarm.isRecurring)

        val now = ZonedDateTime.of(2026, 11, 12, 6, 45, 30, 0, utc)
        val expected = ZonedDateTime.of(2026, 11, 12, 7, 30, 0, 0, utc)

        val actualMillis = alarm.calculateNextTriggerMillis(
            nowMillis = now.toInstant().toEpochMilli(),
            zoneId = utc
        )

        assertEquals(expected.toInstant().toEpochMilli(), actualMillis)
    }

    @Test
    fun oneTimeAlarm_pastTimeToday_rollsOverToTomorrow() {
        val alarm = Alarm(hour = 7, minute = 30, daysOfWeekMask = 0)

        val now = ZonedDateTime.of(2026, 11, 12, 8, 0, 0, 0, utc)
        val expected = ZonedDateTime.of(2026, 11, 13, 7, 30, 0, 0, utc)

        val actualMillis = alarm.calculateNextTriggerMillis(
            nowMillis = now.toInstant().toEpochMilli(),
            zoneId = utc
        )

        assertEquals(expected.toInstant().toEpochMilli(), actualMillis)
    }

    @Test
    fun oneTimeAlarm_exactCurrentMinute_rollsOverToTomorrow() {
        val alarm = Alarm(hour = 7, minute = 30, daysOfWeekMask = 0)

        val now = ZonedDateTime.of(2026, 11, 12, 7, 30, 0, 0, utc)
        val expected = ZonedDateTime.of(2026, 11, 13, 7, 30, 0, 0, utc)

        val actualMillis = alarm.calculateNextTriggerMillis(
            nowMillis = now.toInstant().toEpochMilli(),
            zoneId = utc
        )

        assertEquals(expected.toInstant().toEpochMilli(), actualMillis)
    }

    @Test
    fun recurringAlarm_midWeek_selectsNextEnabledDay() {
        // Monday (bit 0), Wednesday (bit 2), Friday (bit 4)
        val mask = Alarm.dayBit(DayOfWeek.MONDAY) or
            Alarm.dayBit(DayOfWeek.WEDNESDAY) or
            Alarm.dayBit(DayOfWeek.FRIDAY)
        val alarm = Alarm(hour = 6, minute = 15, daysOfWeekMask = mask)

        assertTrue(alarm.isRecurring)
        assertTrue(alarm.isDayEnabled(DayOfWeek.MONDAY))
        assertFalse(alarm.isDayEnabled(DayOfWeek.TUESDAY))
        assertTrue(alarm.isDayEnabled(DayOfWeek.WEDNESDAY))
        assertFalse(alarm.isDayEnabled(DayOfWeek.THURSDAY))
        assertTrue(alarm.isDayEnabled(DayOfWeek.FRIDAY))

        // Thursday 2026-11-12 10:00 -> next enabled day is Friday 2026-11-13 06:15
        val thursdayMorning = ZonedDateTime.of(2026, 11, 12, 10, 0, 0, 0, utc)
        val expectedFriday = ZonedDateTime.of(2026, 11, 13, 6, 15, 0, 0, utc)

        assertEquals(
            expectedFriday.toInstant().toEpochMilli(),
            alarm.calculateNextTriggerMillis(thursdayMorning.toInstant().toEpochMilli(), utc)
        )

        // Friday 2026-11-13 06:00 (before 06:15) -> triggers same day Friday 06:15
        val fridayEarly = ZonedDateTime.of(2026, 11, 13, 6, 0, 0, 0, utc)
        assertEquals(
            expectedFriday.toInstant().toEpochMilli(),
            alarm.calculateNextTriggerMillis(fridayEarly.toInstant().toEpochMilli(), utc)
        )
    }

    @Test
    fun recurringAlarm_weekWrapAround_rollsIntoNextWeek() {
        // Monday (bit 0) and Wednesday (bit 2)
        val mask = Alarm.dayBit(DayOfWeek.MONDAY) or Alarm.dayBit(DayOfWeek.WEDNESDAY)
        val alarm = Alarm(hour = 9, minute = 0, daysOfWeekMask = mask)

        // Friday 2026-11-13 -> next enabled day is Monday 2026-11-16
        val friday = ZonedDateTime.of(2026, 11, 13, 12, 0, 0, 0, utc)
        val expectedMonday = ZonedDateTime.of(2026, 11, 16, 9, 0, 0, 0, utc)

        assertEquals(
            expectedMonday.toInstant().toEpochMilli(),
            alarm.calculateNextTriggerMillis(friday.toInstant().toEpochMilli(), utc)
        )
    }

    @Test
    fun recurringAlarm_singleDayPastTime_wrapsSevenDaysAhead() {
        // Sunday only (bit 6)
        val mask = Alarm.dayBit(DayOfWeek.SUNDAY)
        val alarm = Alarm(hour = 8, minute = 0, daysOfWeekMask = mask)

        // Sunday 2026-11-15 08:05 -> next Sunday 2026-11-22 08:00
        val sundayAfter = ZonedDateTime.of(2026, 11, 15, 8, 5, 0, 0, utc)
        val expectedNextSunday = ZonedDateTime.of(2026, 11, 22, 8, 0, 0, 0, utc)

        assertEquals(
            expectedNextSunday.toInstant().toEpochMilli(),
            alarm.calculateNextTriggerMillis(sundayAfter.toInstant().toEpochMilli(), utc)
        )
    }

    @Test
    fun oneTimeAlarm_respectsNonUtcZoneAndYearRollover() {
        val nyZone = ZoneId.of("America/New_York")
        val alarm = Alarm(hour = 7, minute = 0, daysOfWeekMask = 0)

        // 2026-12-31 23:30 EST -> rolls over to 2027-01-01 07:00 EST
        val newYearsEve = ZonedDateTime.of(2026, 12, 31, 23, 30, 0, 0, nyZone)
        val expectedNewYearsDay = ZonedDateTime.of(2027, 1, 1, 7, 0, 0, 0, nyZone)

        assertEquals(
            expectedNewYearsDay.toInstant().toEpochMilli(),
            alarm.calculateNextTriggerMillis(newYearsEve.toInstant().toEpochMilli(), nyZone)
        )
    }

    @Test
    fun computeNextTriggerMillis_fridayToMondayWrapAround_skipsWeekend() {
        val weekdays = setOf(
            DayOfWeek.MONDAY,
            DayOfWeek.TUESDAY,
            DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY,
            DayOfWeek.FRIDAY
        )

        // Friday 2026-11-13 07:00:00 just fired -> next trigger must be Monday 2026-11-16 07:00:00
        val fridayExact = ZonedDateTime.of(2026, 11, 13, 7, 0, 0, 0, utc)
        val expectedMonday = ZonedDateTime.of(2026, 11, 16, 7, 0, 0, 0, utc)

        val actual = computeNextTriggerMillis(
            hour = 7,
            minute = 0,
            repeatDays = weekdays,
            nowMillis = fridayExact.toInstant().toEpochMilli(),
            zoneId = utc
        )
        assertEquals(expectedMonday.toInstant().toEpochMilli(), actual)
    }

    @Test
    fun computeNextTriggerMillis_sameDayEarlyDispatchWithinLeadBuffer_advancesToNextSelectedDay() {
        val repeatDays = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)

        // AlarmManager dispatches 2 seconds early at Monday 06:59:58 for a 07:00 alarm
        val mondayEarlyDispatch = ZonedDateTime.of(2026, 11, 16, 6, 59, 58, 0, utc)
        val expectedWednesday = ZonedDateTime.of(2026, 11, 18, 7, 0, 0, 0, utc)

        val nextDefaultLead = computeNextTriggerMillis(
            hour = 7,
            minute = 0,
            repeatDays = repeatDays,
            nowMillis = mondayEarlyDispatch.toInstant().toEpochMilli(),
            zoneId = utc
        )
        assertEquals(expectedWednesday.toInstant().toEpochMilli(), nextDefaultLead)

        // Even if dispatched 30s early, POST_TRIGGER_MIN_LEAD_MS (60s) forces advance to Wednesday
        val mondayThirtySecEarly = ZonedDateTime.of(2026, 11, 16, 6, 59, 30, 0, utc)
        val nextPostTrigger = computeNextTriggerMillis(
            hour = 7,
            minute = 0,
            repeatDays = repeatDays,
            nowMillis = mondayThirtySecEarly.toInstant().toEpochMilli(),
            zoneId = utc,
            minimumLeadMillis = Alarm.POST_TRIGGER_MIN_LEAD_MS
        )
        assertEquals(expectedWednesday.toInstant().toEpochMilli(), nextPostTrigger)
    }

    @Test
    fun computeNextTriggerMillis_multiDayChain_firesEverySelectedDayAcrossTwoWeeks() {
        val repeatDays = setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY, DayOfWeek.SUNDAY)
        val mask = Alarm.maskFromDays(repeatDays)
        val alarm = Alarm(hour = 6, minute = 30, daysOfWeekMask = mask)

        // Start Sunday 2026-11-15 06:00 -> sequence of 6 triggers
        var cursorMillis = ZonedDateTime.of(2026, 11, 15, 6, 0, 0, 0, utc).toInstant().toEpochMilli()
        val expectedDates = listOf(
            ZonedDateTime.of(2026, 11, 15, 6, 30, 0, 0, utc), // Sun
            ZonedDateTime.of(2026, 11, 16, 6, 30, 0, 0, utc), // Mon
            ZonedDateTime.of(2026, 11, 19, 6, 30, 0, 0, utc), // Thu
            ZonedDateTime.of(2026, 11, 22, 6, 30, 0, 0, utc), // Sun
            ZonedDateTime.of(2026, 11, 23, 6, 30, 0, 0, utc), // Mon
            ZonedDateTime.of(2026, 11, 26, 6, 30, 0, 0, utc)  // Thu
        )

        expectedDates.forEach { expected ->
            val nextTrigger = alarm.calculateNextTriggerMillis(cursorMillis, utc)
            assertEquals(expected.toInstant().toEpochMilli(), nextTrigger)
            val firedDay = Instant.ofEpochMilli(nextTrigger).atZone(utc).dayOfWeek
            assertTrue(firedDay in repeatDays)
            // Simulate firing at exact trigger time and immediately rescheduling with post-trigger lead
            cursorMillis = nextTrigger
        }
    }

    @Test
    fun dayOfWeekBitMapping_roundTripsMondayThroughSundayWithoutShift() {
        assertEquals(1 shl 0, Alarm.dayBit(DayOfWeek.MONDAY))
        assertEquals(1 shl 1, Alarm.dayBit(DayOfWeek.TUESDAY))
        assertEquals(1 shl 2, Alarm.dayBit(DayOfWeek.WEDNESDAY))
        assertEquals(1 shl 3, Alarm.dayBit(DayOfWeek.THURSDAY))
        assertEquals(1 shl 4, Alarm.dayBit(DayOfWeek.FRIDAY))
        assertEquals(1 shl 5, Alarm.dayBit(DayOfWeek.SATURDAY))
        assertEquals(1 shl 6, Alarm.dayBit(DayOfWeek.SUNDAY))

        DayOfWeek.entries.forEach { targetDay ->
            val mask = Alarm.maskFromDays(setOf(targetDay))
            val alarm = Alarm(hour = 8, minute = 0, daysOfWeekMask = mask)
            assertEquals(setOf(targetDay), alarm.selectedDays)
            DayOfWeek.entries.forEach { otherDay ->
                assertEquals(otherDay == targetDay, alarm.isDayEnabled(otherDay))
            }
        }
    }

    @Test
    fun pendingIntentRequestCodes_haveZeroCollisionsAcrossAlarmsHabitsTasksAndBills() {
        val seenCodes = mutableSetOf<Int>()

        for (id in 1L..50L) {
            val alarmCodes = listOf(
                AlarmScheduler.requestCodeFor(id, AlarmScheduler.OFFSET_PRIMARY_TRIGGER),
                AlarmScheduler.requestCodeFor(id, AlarmScheduler.OFFSET_ALARM_CLOCK_SHOW),
                AlarmScheduler.requestCodeFor(id, AlarmScheduler.OFFSET_FULL_SCREEN_ACTIVITY),
                AlarmScheduler.requestCodeFor(id, AlarmScheduler.OFFSET_WAKE_UP_CHECK),
                AlarmScheduler.requestCodeFor(id, AlarmScheduler.OFFSET_WAKE_UP_ESCALATE),
                AlarmScheduler.requestCodeFor(id, AlarmScheduler.OFFSET_CONFIRM_AWAKE),
                AlarmScheduler.wakeUpNotificationId(id)
            )
            val habitCodes = listOf(
                ReminderScheduler.getActionRequestCode(id, isHabit = true, ReminderScheduler.OFFSET_TRIGGER),
                ReminderScheduler.getActionRequestCode(id, isHabit = true, ReminderScheduler.OFFSET_DONE),
                ReminderScheduler.getActionRequestCode(id, isHabit = true, ReminderScheduler.OFFSET_SNOOZE),
                ReminderScheduler.getActionRequestCode(id, isHabit = true, ReminderScheduler.OFFSET_CANCEL_TODAY),
                ReminderScheduler.getActionRequestCode(id, isHabit = true, ReminderScheduler.OFFSET_TOMORROW_BASE),
                ReminderScheduler.getActionRequestCode(id, isHabit = true, ReminderScheduler.OFFSET_CLOCK_SHOW),
                ReminderScheduler.getActionRequestCode(id, isHabit = true, ReminderScheduler.OFFSET_FULL_SCREEN)
            )
            val taskCodes = listOf(
                ReminderScheduler.getActionRequestCode(id, isHabit = false, ReminderScheduler.OFFSET_TRIGGER),
                ReminderScheduler.getActionRequestCode(id, isHabit = false, ReminderScheduler.OFFSET_DONE),
                ReminderScheduler.getActionRequestCode(id, isHabit = false, ReminderScheduler.OFFSET_SNOOZE),
                ReminderScheduler.getActionRequestCode(id, isHabit = false, ReminderScheduler.OFFSET_CANCEL_TODAY),
                ReminderScheduler.getActionRequestCode(id, isHabit = false, ReminderScheduler.OFFSET_TOMORROW_BASE),
                ReminderScheduler.getActionRequestCode(id, isHabit = false, ReminderScheduler.OFFSET_CLOCK_SHOW),
                ReminderScheduler.getActionRequestCode(id, isHabit = false, ReminderScheduler.OFFSET_FULL_SCREEN)
            )
            (alarmCodes + habitCodes + taskCodes).forEach { code ->
                assertTrue("Duplicate PendingIntent requestCode detected: $code", seenCodes.add(code))
            }
        }

        assertTrue(seenCodes.add(BillReminderScheduler.REQUEST_CODE))
        assertTrue(seenCodes.add(BillReminderScheduler.NOTIFICATION_ID))

        for (id in 1L..50L) {
            val recurringCode = RecurringExpenseScheduler.requestCodeFor(id)
            assertTrue("Duplicate RecurringExpenseScheduler requestCode detected: $recurringCode", seenCodes.add(recurringCode))
        }
    }
}

