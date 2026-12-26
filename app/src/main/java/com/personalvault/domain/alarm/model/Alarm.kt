package com.personalvault.domain.alarm.model

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * Pure-Kotlin domain model representing an offline-first alarm and its wake-up verification rules.
 *
 * @property id Unique alarm identifier (`0L` for unsaved alarms).
 * @property hour Hour of day in 24-hour format (`0..23`).
 * @property minute Minute of hour (`0..59`).
 * @property daysOfWeekMask 7-bit mask where Monday = `1 shl 0` .. Sunday = `1 shl 6`; `0` = one-time alarm.
 * @property label Optional user-defined label for the alarm.
 * @property isEnabled Whether the alarm is currently active and scheduled.
 * @property ringtoneUri Optional ringtone URI string; `null` uses the app default ringtone setting.
 * @property vibrate Whether vibration accompanies the alarm ringtone.
 * @property challengeType Type of puzzle required to dismiss the alarm.
 * @property challengeDifficulty Difficulty level for the dismissal puzzle.
 * @property challengeCount Number of challenge rounds required to dismiss (`1..5`).
 * @property wakeUpCheckDelayMinutes Minutes after dismissal before triggering a wake-up check (`0` = disabled).
 * @property wakeUpCheckTimeoutSeconds Seconds the user has to confirm the wake-up check before re-ringing.
 * @property linkedHabitId Optional ID of a habit linked to this alarm.
 */
data class Alarm(
    val id: Long = 0L,
    val hour: Int,
    val minute: Int,
    val daysOfWeekMask: Int = 0,
    val label: String = "",
    val isEnabled: Boolean = true,
    val ringtoneUri: String? = null,
    val vibrate: Boolean = true,
    val challengeType: ChallengeType = ChallengeType.MATH,
    val challengeDifficulty: ChallengeDifficulty = ChallengeDifficulty.MEDIUM,
    val challengeCount: Int = 2,
    val wakeUpCheckDelayMinutes: Int = 5,
    val wakeUpCheckTimeoutSeconds: Int = 60,
    val linkedHabitId: Long? = null
) {
    init {
        require(hour in 0..23) { "hour must be in 0..23, was $hour" }
        require(minute in 0..59) { "minute must be in 0..59, was $minute" }
        require(challengeCount in 1..5) { "challengeCount must be in 1..5, was $challengeCount" }
        require(wakeUpCheckDelayMinutes >= 0) {
            "wakeUpCheckDelayMinutes must be >= 0, was $wakeUpCheckDelayMinutes"
        }
        require(wakeUpCheckTimeoutSeconds > 0) {
            "wakeUpCheckTimeoutSeconds must be > 0, was $wakeUpCheckTimeoutSeconds"
        }
    }

    companion object {
        const val ALL_DAYS_MASK: Int = 0b1111111
        const val DEFAULT_MIN_TRIGGER_LEAD_MS: Long = 5_000L
        const val POST_TRIGGER_MIN_LEAD_MS: Long = 60_000L

        fun dayBit(dayOfWeek: DayOfWeek): Int = 1 shl (dayOfWeek.value - 1)

        fun maskFromDays(days: Set<DayOfWeek>): Int {
            var mask = 0
            for (day in days) {
                mask = mask or dayBit(day)
            }
            return mask and ALL_DAYS_MASK
        }
    }
}

/**
 * Returns `true` when the alarm repeats on at least one valid weekday in [Alarm.daysOfWeekMask].
 */
val Alarm.isRecurring: Boolean
    get() = (daysOfWeekMask and Alarm.ALL_DAYS_MASK) != 0

/**
 * Returns the set of enabled [DayOfWeek] values represented by [Alarm.daysOfWeekMask].
 */
val Alarm.selectedDays: Set<DayOfWeek>
    get() = DayOfWeek.entries.filterTo(linkedSetOf()) { isDayEnabled(it) }

/**
 * Returns `true` if [dayOfWeek] is enabled in [Alarm.daysOfWeekMask].
 */
fun Alarm.isDayEnabled(dayOfWeek: DayOfWeek): Boolean =
    (daysOfWeekMask and Alarm.dayBit(dayOfWeek)) != 0

/**
 * Computes the next future epoch timestamp in milliseconds for an alarm at [hour]:[minute]
 * repeating on [repeatDays], strictly in the future (at least [minimumLeadMillis] past [nowMillis])
 * in [zoneId].
 *
 * One-time alarms (`repeatDays.isEmpty()`) schedule today if today's candidate time is at least
 * [minimumLeadMillis] after [nowMillis], otherwise tomorrow. Recurring alarms check today first
 * (if still strictly ahead by [minimumLeadMillis]) and otherwise search `1..7` days ahead for
 * the earliest matching [DayOfWeek] in [repeatDays].
 */
fun computeNextTriggerMillis(
    hour: Int,
    minute: Int,
    repeatDays: Set<DayOfWeek>,
    nowMillis: Long,
    zoneId: ZoneId = ZoneId.systemDefault(),
    minimumLeadMillis: Long = Alarm.DEFAULT_MIN_TRIGGER_LEAD_MS
): Long {
    require(hour in 0..23) { "hour must be in 0..23, was $hour" }
    require(minute in 0..59) { "minute must be in 0..59, was $minute" }

    val safeLeadMillis = minimumLeadMillis.coerceAtLeast(0L)
    val minTriggerMillis = nowMillis + safeLeadMillis
    val nowZoned = ZonedDateTime.ofInstant(Instant.ofEpochMilli(nowMillis), zoneId)
    val today = nowZoned.toLocalDate()
    val alarmTime = LocalTime.of(hour, minute)

    fun isStrictlyFuture(candidateMillis: Long): Boolean =
        candidateMillis > nowMillis && candidateMillis >= minTriggerMillis

    if (repeatDays.isEmpty()) {
        val todayCandidateMillis = ZonedDateTime.of(today, alarmTime, zoneId)
            .toInstant()
            .toEpochMilli()
        return if (isStrictlyFuture(todayCandidateMillis)) {
            todayCandidateMillis
        } else {
            ZonedDateTime.of(today.plusDays(1), alarmTime, zoneId)
                .toInstant()
                .toEpochMilli()
        }
    }

    for (dayOffset in 0L..7L) {
        val candidateDate = today.plusDays(dayOffset)
        if (candidateDate.dayOfWeek in repeatDays) {
            val candidateMillis = ZonedDateTime.of(candidateDate, alarmTime, zoneId)
                .toInstant()
                .toEpochMilli()
            if (isStrictlyFuture(candidateMillis)) {
                return candidateMillis
            }
        }
    }

    return ZonedDateTime.of(today.plusDays(1), alarmTime, zoneId)
        .toInstant()
        .toEpochMilli()
}

/**
 * Computes the next future epoch timestamp in milliseconds for this alarm after [nowMillis]
 * in [zoneId], enforcing a minimum future lead buffer of [minimumLeadMillis].
 */
fun Alarm.calculateNextTriggerMillis(
    nowMillis: Long,
    zoneId: ZoneId,
    minimumLeadMillis: Long = Alarm.DEFAULT_MIN_TRIGGER_LEAD_MS
): Long = computeNextTriggerMillis(
    hour = hour,
    minute = minute,
    repeatDays = selectedDays,
    nowMillis = nowMillis,
    zoneId = zoneId,
    minimumLeadMillis = minimumLeadMillis
)

