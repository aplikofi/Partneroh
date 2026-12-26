package com.personalvault.domain.alarm

import com.personalvault.domain.alarm.model.Alarm
import com.personalvault.ui.alarm.AlarmsViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class AlarmCountdownTest {

    private val utc = ZoneId.of("UTC")

    @Test
    fun formatNextAlarmCountdown_returnsNullWhenNoAlarmsEnabled() {
        val now = ZonedDateTime.of(2026, 11, 12, 8, 0, 0, 0, utc).toInstant().toEpochMilli()
        val alarms = listOf(
            Alarm(id = 1L, hour = 9, minute = 0, isEnabled = false)
        )
        assertNull(AlarmsViewModel.formatNextAlarmCountdown(alarms, now, utc))
    }

    @Test
    fun formatNextAlarmCountdown_picksSoonestEnabledAlarm() {
        val now = ZonedDateTime.of(2026, 11, 12, 1, 18, 0, 0, utc).toInstant().toEpochMilli()
        val alarms = listOf(
            Alarm(id = 1L, hour = 10, minute = 0, isEnabled = true),
            Alarm(id = 2L, hour = 8, minute = 0, isEnabled = true),
            Alarm(id = 3L, hour = 2, minute = 0, isEnabled = false)
        )
        assertEquals(
            "Next alarm in 6h 42m",
            AlarmsViewModel.formatNextAlarmCountdown(alarms, now, utc)
        )
    }

    @Test
    fun formatNextAlarmCountdown_handlesSubMinuteAndMinutesOnly() {
        val nowSubMin = ZonedDateTime.of(2026, 11, 12, 6, 59, 30, 0, utc).toInstant().toEpochMilli()
        val alarm = Alarm(id = 1L, hour = 7, minute = 0, isEnabled = true)
        assertEquals(
            "Next alarm in less than 1m",
            AlarmsViewModel.formatNextAlarmCountdown(listOf(alarm), nowSubMin, utc)
        )

        val now15Min = ZonedDateTime.of(2026, 11, 12, 6, 45, 0, 0, utc).toInstant().toEpochMilli()
        assertEquals(
            "Next alarm in 15m",
            AlarmsViewModel.formatNextAlarmCountdown(listOf(alarm), now15Min, utc)
        )
    }
}

