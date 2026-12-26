package com.personalvault.domain.alarm

import com.personalvault.data.alarm.scheduler.AlarmScheduler
import com.personalvault.service.alarm.AlarmRingingService
import com.personalvault.service.pomodoro.PomodoroService
import com.personalvault.util.AlarmAudioPlayer
import com.personalvault.util.BillReminderScheduler
import com.personalvault.util.ReminderScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderAndSoundFixTest {

    @Test
    fun resolveCandidateUriStrings_prioritizesCustomAppAlarmSoundOverDeviceDefault() {
        val customUri = "content://media/external/audio/media/99"
        val defaultAlarm = "content://settings/system/alarm_alert"
        val defaultNotif = "content://settings/system/notification_sound"

        val candidates = AlarmAudioPlayer.resolveCandidateUriStrings(
            ringtoneUriOverride = null,
            settingsUriString = customUri,
            settingsTitle = "Morning Chime",
            defaultAlarmUriString = defaultAlarm,
            defaultNotificationUriString = defaultNotif
        )

        assertEquals(listOf(customUri, defaultAlarm, defaultNotif), candidates)
    }

    @Test
    fun resolveCandidateUriStrings_perAlarmOverrideTakesPrecedenceOverSettings() {
        val overrideUri = "content://media/external/audio/media/55"
        val customUri = "content://media/external/audio/media/99"
        val defaultAlarm = "content://settings/system/alarm_alert"

        val candidates = AlarmAudioPlayer.resolveCandidateUriStrings(
            ringtoneUriOverride = overrideUri,
            settingsUriString = customUri,
            settingsTitle = "Morning Chime",
            defaultAlarmUriString = defaultAlarm,
            defaultNotificationUriString = null
        )

        assertEquals(listOf(overrideUri, customUri, defaultAlarm), candidates)
    }

    @Test
    fun resolveCandidateUriStrings_respectsExplicitSilentSettingWhenNoOverride() {
        val candidates = AlarmAudioPlayer.resolveCandidateUriStrings(
            ringtoneUriOverride = null,
            settingsUriString = null,
            settingsTitle = "Silent",
            defaultAlarmUriString = "content://settings/system/alarm_alert",
            defaultNotificationUriString = "content://settings/system/notification_sound"
        )

        assertTrue(candidates.isEmpty())
    }

    @Test
    fun alarmChannels_migratedToVersionedSilentChannelIds() {
        assertNotEquals("personal_vault_alarms", ReminderScheduler.CHANNEL_ID_ALARM)
        assertNotEquals("pomodoro_timer_alarm", PomodoroService.CHANNEL_ID_ALARM)
        assertNotEquals("alarm_ringing_channel", AlarmRingingService.CHANNEL_ID_ALARM_RINGING)
    }

    @Test
    fun isReminderNotificationId_matchesOnlyHabitAndTaskReminders() {
        assertTrue(ReminderScheduler.isReminderNotificationId(ReminderScheduler.getNotificationId(1L, isHabit = true)))
        assertTrue(ReminderScheduler.isReminderNotificationId(ReminderScheduler.getNotificationId(42L, isHabit = false)))

        assertFalse(ReminderScheduler.isReminderNotificationId(AlarmScheduler.wakeUpNotificationId(1L)))
        assertFalse(ReminderScheduler.isReminderNotificationId(BillReminderScheduler.NOTIFICATION_ID))
        assertFalse(ReminderScheduler.isReminderNotificationId(PomodoroService.NOTIFICATION_ID_ONGOING))
        assertFalse(ReminderScheduler.isReminderNotificationId(PomodoroService.NOTIFICATION_ID_ALARM))
        assertFalse(ReminderScheduler.isReminderNotificationId(300_001))
    }

    @Test
    fun shouldCancelStaleReminderNotification_clearsOnlyOlderNonOngoingReminders() {
        val habitNotifId = ReminderScheduler.getNotificationId(10L, isHabit = true)
        val taskNotifId = ReminderScheduler.getNotificationId(20L, isHabit = false)
        val now = 1_000_000L

        // Same-minute simultaneous habit reminder (2s old) should remain visible
        assertFalse(
            ReminderScheduler.shouldCancelStaleReminderNotification(
                notificationId = habitNotifId,
                isOngoing = false,
                isAlarmCategory = false,
                postTimeMillis = now - 2_000L,
                nowMillis = now
            )
        )

        // Older unactioned habit reminder (15s+ old) should be cleared before posting new notification
        assertTrue(
            ReminderScheduler.shouldCancelStaleReminderNotification(
                notificationId = habitNotifId,
                isOngoing = false,
                isAlarmCategory = false,
                postTimeMillis = now - 15_000L,
                nowMillis = now
            )
        )

        // Older unactioned task reminder (60s old) should also be cleared
        assertTrue(
            ReminderScheduler.shouldCancelStaleReminderNotification(
                notificationId = taskNotifId,
                isOngoing = false,
                isAlarmCategory = false,
                postTimeMillis = now - 60_000L,
                nowMillis = now
            )
        )

        // Actively ringing ongoing alarm reminder must never be cancelled
        assertFalse(
            ReminderScheduler.shouldCancelStaleReminderNotification(
                notificationId = habitNotifId,
                isOngoing = true,
                isAlarmCategory = true,
                postTimeMillis = now - 300_000L,
                nowMillis = now
            )
        )

        // Non-ongoing alarm category reminder protected while ringing (< 120s), cleared once stale
        assertFalse(
            ReminderScheduler.shouldCancelStaleReminderNotification(
                notificationId = habitNotifId,
                isOngoing = false,
                isAlarmCategory = true,
                postTimeMillis = now - 45_000L,
                nowMillis = now
            )
        )
        assertTrue(
            ReminderScheduler.shouldCancelStaleReminderNotification(
                notificationId = habitNotifId,
                isOngoing = false,
                isAlarmCategory = true,
                postTimeMillis = now - 120_000L,
                nowMillis = now
            )
        )

        // Non-reminder notifications (e.g. Pomodoro alarm) are never cancelled
        assertFalse(
            ReminderScheduler.shouldCancelStaleReminderNotification(
                notificationId = PomodoroService.NOTIFICATION_ID_ALARM,
                isOngoing = false,
                isAlarmCategory = true,
                postTimeMillis = now - 500_000L,
                nowMillis = now
            )
        )
    }
}
