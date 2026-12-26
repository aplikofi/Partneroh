package com.personalvault.receiver

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.personalvault.MainActivity
import com.personalvault.PersonalVaultApp
import com.personalvault.R
import com.personalvault.data.local.model.TransactionStatus
import com.personalvault.util.BillReminderScheduler
import com.personalvault.util.FeedbackManager
import com.personalvault.util.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class BillReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ACTION_BILL_REMINDER) return
        val pendingResult = goAsync()
        val app = context.applicationContext as PersonalVaultApp

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = app.container.preferencesRepository.preferences.value
                if (!prefs.billRemindersEnabled) return@launch

                val zone = ZoneId.systemDefault()
                val today = LocalDate.now(zone)
                val endOfTomorrowEpoch = today.plusDays(2).atStartOfDay(zone).toInstant().toEpochMilli() - 1L

                val transactions = app.container.moneyRepository.getAllTransactionsStream().first()
                val pendingOrScheduled = transactions.count { tx ->
                    (tx.status == TransactionStatus.PENDING || tx.status == TransactionStatus.SCHEDULED) &&
                        tx.timestamp <= endOfTomorrowEpoch
                }

                val debts = app.container.moneyRepository.getAllDebtsStream().first()
                val dueDebts = debts.count { debt ->
                    !debt.isSettled &&
                        (debt.principalAmount - debt.repaidAmount) > 0.005 &&
                        debt.dueDate != null &&
                        Instant.ofEpochMilli(debt.dueDate).atZone(zone).toLocalDate() <= today.plusDays(1)
                }

                val totalItems = pendingOrScheduled + dueDebts
                val message = when {
                    totalItems > 0 -> {
                        val parts = buildList {
                            if (pendingOrScheduled > 0) add("$pendingOrScheduled pending bill${if (pendingOrScheduled > 1) "s" else ""}")
                            if (dueDebts > 0) add("$dueDebts due debt${if (dueDebts > 1) "s" else ""}")
                        }
                        "You have ${parts.joinToString(" and ")} due soon."
                    }
                    else -> "Review your upcoming bills and scheduled expenses in Personal Vault."
                }

                val hasNotifPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                    PackageManager.PERMISSION_GRANTED

                if (hasNotifPermission) {
                    ReminderScheduler.cancelStaleReminderNotifications(context)
                    FeedbackManager.ensureMoneyChannels(context)
                    val openIntent = Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    }
                    val openPendingIntent = PendingIntent.getActivity(
                        context,
                        NOTIFICATION_ID,
                        openIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    val notification = NotificationCompat.Builder(context, FeedbackManager.CHANNEL_ID_BILL_REMINDERS)
                        .setSmallIcon(R.mipmap.ic_launcher)
                        .setContentTitle("Bill & Debt Reminder")
                        .setContentText(message)
                        .setPriority(NotificationCompat.PRIORITY_HIGH)
                        .setAutoCancel(true)
                        .setContentIntent(openPendingIntent)
                        .build()

                    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    nm.notify(NOTIFICATION_ID, notification)
                }

                // Schedule next day's reminder with 60s lead so slightly early dispatch never double-fires today
                BillReminderScheduler.scheduleDaily(
                    context = context,
                    hour = prefs.billReminderHour,
                    minute = prefs.billReminderMinute,
                    minimumLeadMillis = 60_000L
                )
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_BILL_REMINDER = "com.personalvault.ACTION_BILL_REMINDER"
        private const val NOTIFICATION_ID = BillReminderScheduler.NOTIFICATION_ID
    }
}

