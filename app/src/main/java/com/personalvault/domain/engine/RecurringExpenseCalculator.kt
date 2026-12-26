package com.personalvault.domain.engine

import com.personalvault.data.local.model.RecurrenceIntervalUnit
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

/**
 * Pure date-time schedule calculator for recurring expenses.
 * Applies a consistent pre-entry lead offset relative to the original entry's local wall-clock time.
 */
object RecurringExpenseCalculator {

    const val RECURRING_LEAD_HOURS: Long = 5L
    private const val MIDNIGHT_TO_EVENING_SHIFT_HOURS: Long = 4L
    private const val MAX_OCCURRENCE_SEARCH_INDEX: Int = 500_000

    /**
     * Clamps [value] to the valid inclusive wheel range for [unit] (`1..31`, `1..12`, `1..10`).
     */
    fun clampIntervalValue(value: Int, unit: RecurrenceIntervalUnit): Int {
        return value.coerceIn(1, unit.maxPeriod)
    }

    /**
     * Formats an interval using singular/plural units, e.g. `"2 days"` or `"1 month"`.
     */
    fun formatIntervalLabel(value: Int, unit: RecurrenceIntervalUnit): String {
        return unit.formatValue(value)
    }

    /**
     * Computes the exact trigger epoch millis for occurrence [occurrenceIndex] (`1`-based)
     * starting from [anchorMillis]. Every occurrence is shifted earlier by [leadHours], and any
     * trigger landing in the midnight hour (`00:00..00:59`) is moved back to the previous evening.
     */
    fun computeOccurrenceTriggerMillis(
        anchorMillis: Long,
        occurrenceIndex: Int,
        intervalValue: Int,
        intervalUnit: RecurrenceIntervalUnit,
        leadHours: Long = RECURRING_LEAD_HOURS,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long {
        val safeIndex = occurrenceIndex.coerceAtLeast(1)
        val safeInterval = clampIntervalValue(intervalValue, intervalUnit)
        val anchorZdt = ZonedDateTime.ofInstant(Instant.ofEpochMilli(anchorMillis), zoneId)
        val targetLocal = computeTargetLocalDateTime(
            anchorLocal = anchorZdt.toLocalDateTime(),
            occurrenceIndex = safeIndex,
            intervalValue = safeInterval,
            intervalUnit = intervalUnit
        )
        val shiftedLocal = applyLeadOffsetWithEveningFallback(targetLocal, leadHours)
        return shiftedLocal.atZone(zoneId).toInstant().toEpochMilli()
    }

    /**
     * Finds the smallest `occurrenceIndex >= 1` whose trigger timestamp is strictly greater than [afterMillis].
     */
    fun findNextFutureTrigger(
        anchorMillis: Long,
        intervalValue: Int,
        intervalUnit: RecurrenceIntervalUnit,
        afterMillis: Long,
        leadHours: Long = RECURRING_LEAD_HOURS,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Pair<Int, Long> {
        val firstTrigger = computeOccurrenceTriggerMillis(
            anchorMillis = anchorMillis,
            occurrenceIndex = 1,
            intervalValue = intervalValue,
            intervalUnit = intervalUnit,
            leadHours = leadHours,
            zoneId = zoneId
        )
        if (firstTrigger > afterMillis) {
            return 1 to firstTrigger
        }

        // Exponentially locate an upper bound because trigger timestamps grow monotonically with index.
        var low = 1
        var high = 2
        while (high < MAX_OCCURRENCE_SEARCH_INDEX) {
            val trigger = computeOccurrenceTriggerMillis(
                anchorMillis = anchorMillis,
                occurrenceIndex = high,
                intervalValue = intervalValue,
                intervalUnit = intervalUnit,
                leadHours = leadHours,
                zoneId = zoneId
            )
            if (trigger > afterMillis) break
            low = high
            high = (high * 2).coerceAtMost(MAX_OCCURRENCE_SEARCH_INDEX)
            if (low == high) break
        }

        var answerIndex = high
        var answerMillis = computeOccurrenceTriggerMillis(
            anchorMillis = anchorMillis,
            occurrenceIndex = high,
            intervalValue = intervalValue,
            intervalUnit = intervalUnit,
            leadHours = leadHours,
            zoneId = zoneId
        )
        while (low <= high) {
            val mid = low + (high - low) / 2
            val midMillis = computeOccurrenceTriggerMillis(
                anchorMillis = anchorMillis,
                occurrenceIndex = mid,
                intervalValue = intervalValue,
                intervalUnit = intervalUnit,
                leadHours = leadHours,
                zoneId = zoneId
            )
            if (midMillis > afterMillis) {
                answerIndex = mid
                answerMillis = midMillis
                high = mid - 1
            } else {
                low = mid + 1
            }
        }
        return answerIndex to answerMillis
    }

    /**
     * Collects due trigger timestamps in `[firstDueTriggerMillis, nowMillis]` plus the next future trigger.
     */
    fun collectDueTriggersAndNext(
        anchorMillis: Long,
        intervalValue: Int,
        intervalUnit: RecurrenceIntervalUnit,
        firstDueTriggerMillis: Long,
        nowMillis: Long,
        maxBatchCount: Int = 64,
        leadHours: Long = RECURRING_LEAD_HOURS,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Pair<List<Long>, Long> {
        if (firstDueTriggerMillis > nowMillis) {
            return emptyList<Long>() to firstDueTriggerMillis
        }

        val (startIndex, _) = findNextFutureTrigger(
            anchorMillis = anchorMillis,
            intervalValue = intervalValue,
            intervalUnit = intervalUnit,
            afterMillis = firstDueTriggerMillis - 1L,
            leadHours = leadHours,
            zoneId = zoneId
        )

        val dueTriggers = ArrayList<Long>()
        var currentIndex = startIndex
        while (dueTriggers.size < maxBatchCount) {
            val trigger = computeOccurrenceTriggerMillis(
                anchorMillis = anchorMillis,
                occurrenceIndex = currentIndex,
                intervalValue = intervalValue,
                intervalUnit = intervalUnit,
                leadHours = leadHours,
                zoneId = zoneId
            )
            if (trigger > nowMillis) {
                return dueTriggers to trigger
            }
            dueTriggers.add(trigger)
            currentIndex++
        }

        val (_, nextFutureTrigger) = findNextFutureTrigger(
            anchorMillis = anchorMillis,
            intervalValue = intervalValue,
            intervalUnit = intervalUnit,
            afterMillis = nowMillis,
            leadHours = leadHours,
            zoneId = zoneId
        )
        return dueTriggers to nextFutureTrigger
    }

    private fun computeTargetLocalDateTime(
        anchorLocal: LocalDateTime,
        occurrenceIndex: Int,
        intervalValue: Int,
        intervalUnit: RecurrenceIntervalUnit
    ): LocalDateTime {
        val totalUnits = occurrenceIndex.toLong() * intervalValue.toLong()
        return when (intervalUnit) {
            RecurrenceIntervalUnit.DAYS -> anchorLocal.plusDays(totalUnits)
            RecurrenceIntervalUnit.MONTHS -> anchorLocal.plusMonths(totalUnits)
            RecurrenceIntervalUnit.YEARS -> anchorLocal.plusYears(totalUnits)
        }
    }

    private fun applyLeadOffsetWithEveningFallback(
        targetLocal: LocalDateTime,
        leadHours: Long
    ): LocalDateTime {
        val shifted = targetLocal.minusHours(leadHours)
        // Crossings past midnight (01:00..04:59) naturally move to 20:00..23:59 of the prior evening;
        // if subtracting leadHours lands in the 00:xx midnight hour (e.g. 5:00 AM -> 00:00), move to 20:xx prior evening.
        return if (shifted.hour == 0) {
            shifted.minus(MIDNIGHT_TO_EVENING_SHIFT_HOURS, ChronoUnit.HOURS)
        } else {
            shifted
        }
    }
}
