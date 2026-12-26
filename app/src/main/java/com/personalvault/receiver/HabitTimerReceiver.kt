package com.personalvault.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import androidx.core.content.ContextCompat
import com.personalvault.service.habit.HabitSessionService

/**
 * BroadcastReceiver triggered by [android.app.AlarmManager] when a habit or task countdown timer
 * reaches 00:00, even while the device is asleep in Doze or after the app process was closed.
 */
class HabitTimerReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ACTION_HABIT_TIMER_EXPIRED) return
        val sessionKey = intent.getStringExtra(EXTRA_SESSION_KEY) ?: return

        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val wakeLock = powerManager?.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "PersonalVault:HabitTimerReceiverWakeLock"
        )?.apply {
            acquire(WAKELOCK_TIMEOUT_MS)
        }

        try {
            val serviceIntent = Intent(context, HabitSessionService::class.java).apply {
                action = HabitSessionService.ACTION_TIMER_EXPIRED
                putExtra(HabitSessionService.EXTRA_SESSION_KEY, sessionKey)
            }
            ContextCompat.startForegroundService(context, serviceIntent)
        } finally {
            runCatching {
                if (wakeLock?.isHeld == true) {
                    wakeLock.release()
                }
            }
        }
    }

    companion object {
        const val ACTION_HABIT_TIMER_EXPIRED = "com.personalvault.habit.ACTION_TIMER_EXPIRED"
        const val EXTRA_SESSION_KEY = "extra_session_key"
        private const val WAKELOCK_TIMEOUT_MS = 10_000L
    }
}
