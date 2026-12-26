package com.personalvault.domain.engine

import com.personalvault.data.local.model.RecurrenceIntervalUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime

class RecurringExpenseCalculatorTest {

    private val utc: ZoneId = ZoneId.of("UTC")

    @Test
    fun clampIntervalValue_enforcesMaxLimitsForDaysMonthsYears() {
        assertEquals(1, RecurringExpenseCalculator.clampIntervalValue(0, RecurrenceIntervalUnit.DAYS))
        assertEquals(31, RecurringExpenseCalculator.clampIntervalValue(45, RecurrenceIntervalUnit.DAYS))
        assertEquals(31, RecurrenceIntervalUnit.DAYS.maxPeriod)

        assertEquals(12, RecurringExpenseCalculator.clampIntervalValue(20, RecurrenceIntervalUnit.MONTHS))
        assertEquals(12, RecurrenceIntervalUnit.MONTHS.maxPeriod)

        assertEquals(10, RecurringExpenseCalculator.clampIntervalValue(15, RecurrenceIntervalUnit.YEARS))
        assertEquals(10, RecurrenceIntervalUnit.YEARS.maxPeriod)
    }

    @Test
    fun formatIntervalLabel_formatsPluralAndSingularUnits() {
        assertEquals("2 days", RecurringExpenseCalculator.formatIntervalLabel(2, RecurrenceIntervalUnit.DAYS))
        assertEquals("1 day", RecurringExpenseCalculator.formatIntervalLabel(1, RecurrenceIntervalUnit.DAYS))
        assertEquals("1 month", RecurringExpenseCalculator.formatIntervalLabel(1, RecurrenceIntervalUnit.MONTHS))
        assertEquals("12 months", RecurringExpenseCalculator.formatIntervalLabel(12, RecurrenceIntervalUnit.MONTHS))
        assertEquals("3 years", RecurringExpenseCalculator.formatIntervalLabel(3, RecurrenceIntervalUnit.YEARS))
    }

    @Test
    fun computeOccurrenceTriggerMillis_appliesConsistent5HourOffsetAcrossCycles() {
        // Original entry: 2026-12-20 16:30 UTC
        val anchorMillis = ZonedDateTime.of(2026, 12, 20, 16, 30, 0, 0, utc)
            .toInstant().toEpochMilli()

        val trigger1 = RecurringExpenseCalculator.computeOccurrenceTriggerMillis(
            anchorMillis = anchorMillis,
            occurrenceIndex = 1,
            intervalValue = 1,
            intervalUnit = RecurrenceIntervalUnit.MONTHS,
            zoneId = utc
        )
        val trigger2 = RecurringExpenseCalculator.computeOccurrenceTriggerMillis(
            anchorMillis = anchorMillis,
            occurrenceIndex = 2,
            intervalValue = 1,
            intervalUnit = RecurrenceIntervalUnit.MONTHS,
            zoneId = utc
        )
        val trigger3 = RecurringExpenseCalculator.computeOccurrenceTriggerMillis(
            anchorMillis = anchorMillis,
            occurrenceIndex = 3,
            intervalValue = 1,
            intervalUnit = RecurrenceIntervalUnit.MONTHS,
            zoneId = utc
        )

        assertEquals(
            LocalDateTime.of(2027, 1, 20, 11, 30),
            Instant.ofEpochMilli(trigger1).atZone(utc).toLocalDateTime()
        )
        assertEquals(
            LocalDateTime.of(2027, 2, 20, 11, 30),
            Instant.ofEpochMilli(trigger2).atZone(utc).toLocalDateTime()
        )
        assertEquals(
            LocalDateTime.of(2027, 3, 20, 11, 30),
            Instant.ofEpochMilli(trigger3).atZone(utc).toLocalDateTime()
        )
    }

    @Test
    fun computeOccurrenceTriggerMillis_movesMidnightResultsToPreviousEvening() {
        // Case 1: 05:00 - 5h would land on 00:00 midnight -> moved to 20:00 previous evening
        val anchor5am = ZonedDateTime.of(2026, 12, 20, 5, 0, 0, 0, utc)
            .toInstant().toEpochMilli()
        val triggerFrom5am = RecurringExpenseCalculator.computeOccurrenceTriggerMillis(
            anchorMillis = anchor5am,
            occurrenceIndex = 1,
            intervalValue = 1,
            intervalUnit = RecurrenceIntervalUnit.MONTHS,
            zoneId = utc
        )
        assertEquals(
            LocalDateTime.of(2027, 1, 19, 20, 0),
            Instant.ofEpochMilli(triggerFrom5am).atZone(utc).toLocalDateTime()
        )

        // Case 2: 02:00 - 5h crosses midnight directly into 21:00 previous evening
        val anchor2am = ZonedDateTime.of(2026, 12, 20, 2, 0, 0, 0, utc)
            .toInstant().toEpochMilli()
        val triggerFrom2am = RecurringExpenseCalculator.computeOccurrenceTriggerMillis(
            anchorMillis = anchor2am,
            occurrenceIndex = 1,
            intervalValue = 2,
            intervalUnit = RecurrenceIntervalUnit.DAYS,
            zoneId = utc
        )
        assertEquals(
            LocalDateTime.of(2026, 12, 21, 21, 0),
            Instant.ofEpochMilli(triggerFrom2am).atZone(utc).toLocalDateTime()
        )
    }

    @Test
    fun computeOccurrenceTriggerMillis_handlesMonthEndAndLeapYear() {
        val anchorJan31 = ZonedDateTime.of(2028, 1, 31, 15, 0, 0, 0, utc)
            .toInstant().toEpochMilli()

        val feb2028Trigger = RecurringExpenseCalculator.computeOccurrenceTriggerMillis(
            anchorMillis = anchorJan31,
            occurrenceIndex = 1,
            intervalValue = 1,
            intervalUnit = RecurrenceIntervalUnit.MONTHS,
            zoneId = utc
        )
        // 2028 is a leap year -> Feb 29 at 10:00 AM
        assertEquals(
            LocalDateTime.of(2028, 2, 29, 10, 0),
            Instant.ofEpochMilli(feb2028Trigger).atZone(utc).toLocalDateTime()
        )

        val nextYearFebTrigger = RecurringExpenseCalculator.computeOccurrenceTriggerMillis(
            anchorMillis = anchorJan31,
            occurrenceIndex = 1,
            intervalValue = 1,
            intervalUnit = RecurrenceIntervalUnit.YEARS,
            zoneId = utc
        )
        assertEquals(
            LocalDateTime.of(2029, 1, 31, 10, 0),
            Instant.ofEpochMilli(nextYearFebTrigger).atZone(utc).toLocalDateTime()
        )
    }

    @Test
    fun findNextFutureTrigger_skipsElapsedPastTriggers() {
        val anchor = ZonedDateTime.of(2026, 1, 1, 14, 0, 0, 0, utc).toInstant().toEpochMilli()
        val after = ZonedDateTime.of(2026, 3, 2, 0, 0, 0, 0, utc).toInstant().toEpochMilli()

        val (index, triggerMillis) = RecurringExpenseCalculator.findNextFutureTrigger(
            anchorMillis = anchor,
            intervalValue = 1,
            intervalUnit = RecurrenceIntervalUnit.MONTHS,
            afterMillis = after,
            zoneId = utc
        )

        // Jan 1 -> k=1 Feb 1, k=2 Mar 1 (09:00 > Mar 2? No, Mar 1 < Mar 2), so k=3 Apr 1 09:00
        assertEquals(3, index)
        assertEquals(
            LocalDateTime.of(2026, 4, 1, 9, 0),
            Instant.ofEpochMilli(triggerMillis).atZone(utc).toLocalDateTime()
        )
        assertTrue(triggerMillis > after)
    }
}
