package com.personalvault.data.alarm.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import androidx.core.content.ContextCompat
import com.personalvault.PersonalVaultApp
import com.personalvault.domain.alarm.model.isRecurring
import com.personalvault.service.alarm.AlarmRingingService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * BroadcastReceiver invoked by [android.app.AlarmManager] when a scheduled alarm fires.
 * Immediately reschedules the next future weekday for recurring alarms (since Android exact alarms
 * are strictly one-shot), acquires a brief partial wake lock, and starts [AlarmRingingService].
 */
class AlarmTriggerReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val alarmId = intent?.getLongExtra(EXTRA_ALARM_ID, -1L) ?: -1L
        if (alarmId <= 0L) return

        val isEscalation = intent?.getBooleanExtra(EXTRA_IS_ESCALATION, false) ?: false

        val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val wakeLock = powerManager.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "PersonalVault:AlarmTriggerWakeLock"
        )
        wakeLock.acquire(WAKELOCK_TIMEOUT_MS)

        // Start foreground ringing service immediately so audio/full-screen UI begins without DB latency.
        try {
            val serviceIntent = Intent(context, AlarmRingingService::class.java).apply {
                action = AlarmRingingService.ACTION_START_ALARM
                putExtra(EXTRA_ALARM_ID, alarmId)
                putExtra(EXTRA_IS_ESCALATION, isEscalation)
                putExtra(EXTRA_TRIGGER_NONCE, System.currentTimeMillis())
            }
            ContextCompat.startForegroundService(context, serviceIntent)
        } catch (e: Exception) {
            if (wakeLock.isHeld) {
                wakeLock.release()
            }
            throw e
        }

        // Immediately reschedule the next occurrence for recurring alarms on fire so even if the
        // device reboots or the service is interrupted, subsequent weekdays are never dropped.
        val app = context.applicationContext as? PersonalVaultApp
        if (app == null) {
            if (wakeLock.isHeld) wakeLock.release()
            return
        }

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                if (!isEscalation) {
                    val alarm = app.container.alarmRepository.getAlarmById(alarmId)
                    if (alarm != null && alarm.isEnabled && alarm.isRecurring) {
                        app.container.alarmScheduler.scheduleNextOccurrenceAfterTrigger(alarm)
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                try {
                    if (wakeLock.isHeld) wakeLock.release()
                } catch (_: Exception) {
                }
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_TRIGGER_ALARM = "com.personalvault.alarm.ACTION_TRIGGER_ALARM"
        const val EXTRA_ALARM_ID = "extra_alarm_id"
        const val EXTRA_IS_ESCALATION = "extra_is_escalation"
        const val EXTRA_TRIGGER_NONCE = "extra_trigger_nonce"
        private const val WAKELOCK_TIMEOUT_MS = 10_000L
    }
}
