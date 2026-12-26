package com.personalvault.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import com.personalvault.util.RecurringExpenseProcessor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class RecurringExpenseReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ACTION_PROCESS_RECURRING_EXPENSE) return

        val pendingResult = goAsync()
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val wakeLock = powerManager?.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            WAKELOCK_TAG
        )?.apply {
            setReferenceCounted(false)
            runCatching { acquire(20_000L) }
        }

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                RecurringExpenseProcessor.processDueAndReschedule(context)
            } catch (t: Throwable) {
                t.printStackTrace()
            } finally {
                if (wakeLock?.isHeld == true) {
                    runCatching { wakeLock.release() }
                }
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_PROCESS_RECURRING_EXPENSE =
            "com.personalvault.action.PROCESS_RECURRING_EXPENSE"
        private const val WAKELOCK_TAG = "PersonalVault:RecurringExpenseWakeLock"
    }
}
