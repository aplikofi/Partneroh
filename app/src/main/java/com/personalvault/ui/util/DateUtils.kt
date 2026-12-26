package com.personalvault.ui.util

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object DateUtils {

    private val displayFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.getDefault())
    private val statsRangeFormatter = DateTimeFormatter.ofPattern("MMM dd, yyyy", Locale.ENGLISH)
    private val chartAxisFormatter = DateTimeFormatter.ofPattern("dd MMM", Locale.ENGLISH)
    private val weekdayShortFormatter = DateTimeFormatter.ofPattern("EEE", Locale.getDefault())
    private val dayOfMonthFormatter = DateTimeFormatter.ofPattern("d", Locale.getDefault())
    private val groupDateFormatter = DateTimeFormatter.ofPattern("dd-MMM-yyyy", Locale.ENGLISH)
    private val time12Formatter = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)
    private val time24Formatter = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH)

    fun formatTime(hour: Int, minute: Int, use24HourTime: Boolean): String {
        val t = LocalTime.of(hour.coerceIn(0, 23), minute.coerceIn(0, 59))
        return t.format(if (use24HourTime) time24Formatter else time12Formatter)
    }

    fun formatDate(timestampMillis: Long): String {
        return try {
            Instant.ofEpochMilli(timestampMillis)
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
                .format(displayFormatter)
        } catch (_: Exception) {
            "Today"
        }
    }

    fun formatStatsDate(date: LocalDate): String {
        return date.format(statsRangeFormatter)
    }

    fun formatChartAxisDate(date: LocalDate): String {
        return date.format(chartAxisFormatter)
    }

    fun getTodayStartOfDayMillis(): Long {
        return normalizeToStartOfDay(LocalDate.now())
    }

    fun normalizeToStartOfDay(date: LocalDate): Long {
        return date.atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
    }

    fun toLocalDate(timestampMillis: Long): LocalDate {
        return Instant.ofEpochMilli(timestampMillis)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
    }

    fun formatWeekdayShort(date: LocalDate): String {
        return date.format(weekdayShortFormatter).uppercase()
    }

    fun formatDayOfMonth(date: LocalDate): String {
        return date.format(dayOfMonthFormatter)
    }

    fun formatTaskGroupDate(timestampMillis: Long): String {
        return try {
            Instant.ofEpochMilli(timestampMillis)
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
                .format(groupDateFormatter)
                .uppercase()
        } catch (_: Exception) {
            "TODAY"
        }
    }

    /**
     * Generates a 29-day rolling window (-14 days to +14 days) centered around today.
     */
    fun getDateStripDays(centerDate: LocalDate = LocalDate.now()): List<LocalDate> {
        val days = mutableListOf<LocalDate>()
        for (i in -14..14) {
            days.add(centerDate.plusDays(i.toLong()))
        }
        return days
    }

    /**
     * Generates the last 7 days ending with the given date (default today).
     */
    fun getLast7Days(endDate: LocalDate = LocalDate.now()): List<LocalDate> {
        return getLastNDays(7, endDate)
    }

    /**
     * Generates the last N days ending with the given date (default today).
     */
    fun getLastNDays(count: Int, endDate: LocalDate = LocalDate.now()): List<LocalDate> {
        val days = mutableListOf<LocalDate>()
        for (i in (count - 1) downTo 0) {
            days.add(endDate.minusDays(i.toLong()))
        }
        return days
    }
}
