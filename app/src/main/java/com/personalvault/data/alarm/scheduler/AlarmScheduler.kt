package com.personalvault.data.alarm.scheduler

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.personalvault.MainActivity
import com.personalvault.data.alarm.receiver.AlarmTriggerReceiver
import com.personalvault.data.alarm.receiver.WakeUpCheckReceiver
import com.personalvault.data.local.alarm.AlarmRepository
import com.personalvault.domain.alarm.model.Alarm
import com.personalvault.domain.alarm.model.calculateNextTriggerMillis
import java.time.ZoneId

/**
 * Centralized scheduler for offline alarms and post-dismissal Wake-Up Check escalations.
 */
class AlarmScheduler(
    private val context: Context,
    private val alarmRepository: AlarmRepository
) {

    private val appContext = context.applicationContext
    private val alarmManager: AlarmManager
        get() = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    /**
     * Schedules the next occurrence of [alarm] using [AlarmManager.setAlarmClock] (with
     * [AlarmManager.setExactAndAllowWhileIdle] fallback) so it wakes the device reliably through Doze.
     */
    fun scheduleAlarm(
        alarm: Alarm,
        minimumLeadMillis: Long = Alarm.DEFAULT_MIN_TRIGGER_LEAD_MS
    ) {
        if (!alarm.isEnabled || alarm.id <= 0L) return

        val triggerMillis = alarm.calculateNextTriggerMillis(
            nowMillis = System.currentTimeMillis(),
            zoneId = ZoneId.systemDefault(),
            minimumLeadMillis = minimumLeadMillis
        )

        val showIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val showPendingIntent = PendingIntent.getActivity(
            appContext,
            requestCodeFor(alarm.id, OFFSET_ALARM_CLOCK_SHOW),
            showIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val triggerPendingIntent = buildAlarmTriggerPendingIntent(
            alarmId = alarm.id,
            flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        ) ?: return

        try {
            alarmManager.setAlarmClock(
                AlarmManager.AlarmClockInfo(triggerMillis, showPendingIntent),
                triggerPendingIntent
            )
        } catch (_: SecurityException) {
            scheduleExactWithFallback(triggerMillis, triggerPendingIntent)
        } catch (_: Exception) {
            scheduleExactWithFallback(triggerMillis, triggerPendingIntent)
        }
    }

    /**
     * Immediately schedules the next future weekday for a recurring [alarm] that has just fired,
     * using [Alarm.POST_TRIGGER_MIN_LEAD_MS] so early [AlarmManager] dispatch by a few seconds
     * never re-triggers the same occurrence.
     */
    fun scheduleNextOccurrenceAfterTrigger(alarm: Alarm) {
        scheduleAlarm(alarm = alarm, minimumLeadMillis = Alarm.POST_TRIGGER_MIN_LEAD_MS)
    }

    /**
     * Cancels only the primary alarm trigger for [alarmId].
     */
    fun cancelPrimaryTrigger(alarmId: Long) {
        if (alarmId <= 0L) return
        val noCreateFlags = PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        cancelPendingIntent(buildAlarmTriggerPendingIntent(alarmId, noCreateFlags))
    }

    /**
     * Cancels the primary alarm trigger as well as any pending Stage A Wake-Up Check and Stage B
     * escalation alarms for [alarmId].
     */
    fun cancelAlarm(alarmId: Long) {
        if (alarmId <= 0L) return

        val noCreateFlags = PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        cancelPrimaryTrigger(alarmId)
        cancelPendingIntent(buildWakeUpCheckPendingIntent(alarmId, timeoutSeconds = 0, flags = noCreateFlags))
        cancelWakeUpEscalation(alarmId)

        val notificationManager =
            appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.cancel(wakeUpNotificationId(alarmId))
    }

    /**
     * Queries all enabled alarms from Room and schedules their next upcoming trigger.
     */
    suspend fun rescheduleAllEnabled() {
        val enabledAlarms = alarmRepository.getEnabledAlarms()
        enabledAlarms.forEach { alarm ->
            scheduleAlarm(alarm)
        }
    }

    /**
     * Schedules Stage A of the post-dismissal Wake-Up Check (`delayMinutes` after dismissal).
     */
    fun scheduleWakeUpCheck(alarmId: Long, delayMinutes: Int, timeoutSeconds: Int) {
        if (alarmId <= 0L || delayMinutes <= 0) return

        val triggerAtMillis = System.currentTimeMillis() + delayMinutes * 60_000L
        val pendingIntent = buildWakeUpCheckPendingIntent(
            alarmId = alarmId,
            timeoutSeconds = timeoutSeconds,
            flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        ) ?: return

        scheduleExactWithFallback(triggerAtMillis, pendingIntent)
    }

    /**
     * Schedules Stage B escalation (`timeoutSeconds` after Stage A notification appears).
     */
    fun scheduleWakeUpEscalation(alarmId: Long, timeoutSeconds: Int) {
        if (alarmId <= 0L || timeoutSeconds <= 0) return

        val triggerAtMillis = System.currentTimeMillis() + timeoutSeconds * 1_000L
        val pendingIntent = buildWakeUpEscalationPendingIntent(
            alarmId = alarmId,
            flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        ) ?: return

        scheduleExactWithFallback(triggerAtMillis, pendingIntent)
    }

    /**
     * Cancels the Stage B escalation trigger for [alarmId] once the user confirms they are awake.
     */
    fun cancelWakeUpEscalation(alarmId: Long) {
        if (alarmId <= 0L) return
        val pendingIntent = buildWakeUpEscalationPendingIntent(
            alarmId = alarmId,
            flags = PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        cancelPendingIntent(pendingIntent)
    }

    private fun scheduleExactWithFallback(triggerAtMillis: Long, pendingIntent: PendingIntent) {
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

        try {
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    private fun cancelPendingIntent(pendingIntent: PendingIntent?) {
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    private fun buildAlarmTriggerPendingIntent(alarmId: Long, flags: Int): PendingIntent? {
        val intent = Intent(appContext, AlarmTriggerReceiver::class.java).apply {
            action = AlarmTriggerReceiver.ACTION_TRIGGER_ALARM
            putExtra(AlarmTriggerReceiver.EXTRA_ALARM_ID, alarmId)
            putExtra(AlarmTriggerReceiver.EXTRA_IS_ESCALATION, false)
        }
        val requestCode = requestCodeFor(alarmId, OFFSET_PRIMARY_TRIGGER)
        return PendingIntent.getBroadcast(appContext, requestCode, intent, flags)
    }

    private fun buildWakeUpCheckPendingIntent(
        alarmId: Long,
        timeoutSeconds: Int,
        flags: Int
    ): PendingIntent? {
        val intent = Intent(appContext, WakeUpCheckReceiver::class.java).apply {
            action = WakeUpCheckReceiver.ACTION_WAKE_UP_CHECK
            putExtra(WakeUpCheckReceiver.EXTRA_ALARM_ID, alarmId)
            putExtra(WakeUpCheckReceiver.EXTRA_TIMEOUT_SECONDS, timeoutSeconds)
        }
        val requestCode = requestCodeFor(alarmId, OFFSET_WAKE_UP_CHECK)
        return PendingIntent.getBroadcast(appContext, requestCode, intent, flags)
    }

    private fun buildWakeUpEscalationPendingIntent(alarmId: Long, flags: Int): PendingIntent? {
        val intent = Intent(appContext, WakeUpCheckReceiver::class.java).apply {
            action = WakeUpCheckReceiver.ACTION_WAKE_UP_ESCALATE
            putExtra(WakeUpCheckReceiver.EXTRA_ALARM_ID, alarmId)
        }
        val requestCode = requestCodeFor(alarmId, OFFSET_WAKE_UP_ESCALATE)
        return PendingIntent.getBroadcast(appContext, requestCode, intent, flags)
    }

    companion object {
        private const val ALARM_REQUEST_BASE = 10_000_000
        private const val ALARM_REQUEST_STRIDE = 100
        private const val ALARM_ID_MODULO = 90_000

        const val OFFSET_PRIMARY_TRIGGER = 1
        const val OFFSET_ALARM_CLOCK_SHOW = 2
        const val OFFSET_FULL_SCREEN_ACTIVITY = 3
        const val OFFSET_WAKE_UP_CHECK = 4
        const val OFFSET_WAKE_UP_ESCALATE = 5
        const val OFFSET_CONFIRM_AWAKE = 6

        private const val WAKE_UP_NOTIFICATION_ID_BASE = 20_000_000

        fun requestCodeFor(alarmId: Long, typeOffset: Int): Int {
            val safeId = ((alarmId % ALARM_ID_MODULO).toInt() + ALARM_ID_MODULO) % ALARM_ID_MODULO
            return ALARM_REQUEST_BASE + safeId * ALARM_REQUEST_STRIDE + typeOffset
        }

        fun wakeUpNotificationId(alarmId: Long): Int {
            val safeId = ((alarmId % ALARM_ID_MODULO).toInt() + ALARM_ID_MODULO) % ALARM_ID_MODULO
            return WAKE_UP_NOTIFICATION_ID_BASE + safeId
        }
    }
}

