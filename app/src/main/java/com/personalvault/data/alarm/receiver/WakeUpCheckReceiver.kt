package com.personalvault.data.alarm.receiver

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.personalvault.PersonalVaultApp
import com.personalvault.R
import com.personalvault.data.alarm.scheduler.AlarmScheduler
import com.personalvault.domain.alarm.model.isRecurring
import com.personalvault.service.alarm.AlarmRingingService
import com.personalvault.util.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Handles the two-stage post-dismissal Wake-Up Check lifecycle:
 * - [ACTION_TRIGGER_CHECK] (Stage A): posts heads-up notification with "I'm awake!" and arms Stage B.
 * - [ACTION_CONFIRM_AWAKE]: cancels Stage B escalation and marks any linked habit complete for today.
 * - [ACTION_ESCALATE_ALARM] (Stage B timeout): dismisses check notification and re-rings full puzzle alarm.
 */
class WakeUpCheckReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val alarmId = intent.getLongExtra(EXTRA_ALARM_ID, -1L)
        if (alarmId <= 0L) return

        val app = context.applicationContext as? PersonalVaultApp ?: return
        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        when (action) {
            ACTION_WAKE_UP_CHECK, LEGACY_ACTION_TRIGGER_CHECK -> {
                val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
                val wakeLock = powerManager.newWakeLock(
                    PowerManager.PARTIAL_WAKE_LOCK,
                    "PersonalVault:WakeUpCheckNotifyWakeLock"
                )
                wakeLock.acquire(WAKELOCK_TIMEOUT_MS)

                try {
                    val timeoutSeconds = intent.getIntExtra(EXTRA_TIMEOUT_SECONDS, DEFAULT_TIMEOUT_SECONDS)
                        .coerceAtLeast(1)

                    ensureChannel(context, notificationManager)
                    ReminderScheduler.cancelStaleReminderNotifications(context)

                    val confirmIntent = Intent(context, WakeUpCheckReceiver::class.java).apply {
                        this.action = ACTION_CONFIRM_AWAKE
                        putExtra(EXTRA_ALARM_ID, alarmId)
                    }
                    val confirmPendingIntent = PendingIntent.getBroadcast(
                        context,
                        AlarmScheduler.requestCodeFor(alarmId, AlarmScheduler.OFFSET_CONFIRM_AWAKE),
                        confirmIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )

                    val notification = NotificationCompat.Builder(context, CHANNEL_ID_WAKEUP_CHECK)
                        .setSmallIcon(R.drawable.ic_launcher_foreground)
                        .setContentTitle("Wake up check — Are you really awake?")
                        .setContentText(
                            "Tap \"I'm awake!\" within $timeoutSeconds seconds or your alarm will ring again."
                        )
                        .setPriority(NotificationCompat.PRIORITY_MAX)
                        .setCategory(NotificationCompat.CATEGORY_ALARM)
                        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                        .setOngoing(true)
                        .setAutoCancel(false)
                        .setContentIntent(confirmPendingIntent)
                        .addAction(0, "I'm awake!", confirmPendingIntent)
                        .build()

                    notificationManager.notify(notificationId(alarmId), notification)
                    app.container.alarmScheduler.scheduleWakeUpEscalation(alarmId, timeoutSeconds)
                } finally {
                    try {
                        if (wakeLock.isHeld) wakeLock.release()
                    } catch (_: Exception) {
                    }
                }
            }

            ACTION_CONFIRM_AWAKE -> {
                app.container.alarmScheduler.cancelWakeUpEscalation(alarmId)
                notificationManager.cancel(notificationId(alarmId))

                val pendingResult = goAsync()
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    try {
                        val alarm = app.container.alarmRepository.getAlarmById(alarmId)
                        if (alarm != null) {
                            val linkedHabitId = alarm.linkedHabitId
                            if (linkedHabitId != null) {
                                app.container.habitRepository.markHabitCompletedForToday(linkedHabitId)
                            }
                            if (alarm.isRecurring) {
                                if (alarm.isEnabled) {
                                    // Safety net: verify next recurring day remains scheduled in AlarmManager.
                                    app.container.alarmScheduler.scheduleAlarm(alarm)
                                }
                            } else {
                                // One-time alarm finally passed Wake-Up Check: disable it in Room.
                                app.container.alarmRepository.setAlarmEnabled(alarmId, false)
                                app.container.alarmScheduler.cancelPrimaryTrigger(alarmId)
                            }
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    } finally {
                        pendingResult.finish()
                    }
                }
            }

            ACTION_WAKE_UP_ESCALATE, LEGACY_ACTION_ESCALATE_ALARM -> {
                notificationManager.cancel(notificationId(alarmId))

                val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
                val wakeLock = powerManager.newWakeLock(
                    PowerManager.PARTIAL_WAKE_LOCK,
                    "PersonalVault:WakeUpEscalationWakeLock"
                )
                wakeLock.acquire(WAKELOCK_TIMEOUT_MS)

                try {
                    val serviceIntent = Intent(context, AlarmRingingService::class.java).apply {
                        this.action = AlarmRingingService.ACTION_START_ALARM
                        putExtra(AlarmTriggerReceiver.EXTRA_ALARM_ID, alarmId)
                        putExtra(AlarmTriggerReceiver.EXTRA_IS_ESCALATION, true)
                        putExtra(AlarmTriggerReceiver.EXTRA_TRIGGER_NONCE, System.currentTimeMillis())
                    }
                    ContextCompat.startForegroundService(context, serviceIntent)
                } finally {
                    try {
                        if (wakeLock.isHeld) wakeLock.release()
                    } catch (_: Exception) {
                    }
                }
            }
        }
    }

    private fun ensureChannel(context: Context, notificationManager: NotificationManager) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val existing = notificationManager.getNotificationChannel(CHANNEL_ID_WAKEUP_CHECK)
            if (existing != null) return

            val channel = NotificationChannel(
                CHANNEL_ID_WAKEUP_CHECK,
                "Wake-Up Verification Checks",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Post-dismissal wake-up confirmation alerts"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 400, 200, 400)
                setBypassDnd(true)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun notificationId(alarmId: Long): Int =
        AlarmScheduler.wakeUpNotificationId(alarmId)

    companion object {
        const val CHANNEL_ID_WAKEUP_CHECK = "wakeup_check_channel"
        const val ACTION_WAKE_UP_CHECK = "com.personalvault.alarm.ACTION_WAKE_UP_CHECK"
        const val ACTION_CONFIRM_AWAKE = "com.personalvault.alarm.ACTION_CONFIRM_AWAKE"
        const val ACTION_WAKE_UP_ESCALATE = "com.personalvault.alarm.ACTION_WAKE_UP_ESCALATE"

        // Backward-compatibility aliases for any checks pending across app upgrade
        private const val LEGACY_ACTION_TRIGGER_CHECK = "com.personalvault.alarm.ACTION_TRIGGER_CHECK"
        private const val LEGACY_ACTION_ESCALATE_ALARM = "com.personalvault.alarm.ACTION_ESCALATE_ALARM"

        const val EXTRA_ALARM_ID = AlarmTriggerReceiver.EXTRA_ALARM_ID
        const val EXTRA_TIMEOUT_SECONDS = "extra_timeout_seconds"

        private const val DEFAULT_TIMEOUT_SECONDS = 60
        private const val WAKELOCK_TIMEOUT_MS = 10_000L
    }
}
