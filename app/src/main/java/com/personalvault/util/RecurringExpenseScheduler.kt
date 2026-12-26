package com.personalvault.util

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.personalvault.data.local.entity.TransactionEntity
import com.personalvault.data.local.model.TransactionType
import com.personalvault.receiver.RecurringExpenseReceiver

/**
 * Schedules and cancels exact AlarmManager wakeups for recurring expense transactions.
 */
object RecurringExpenseScheduler {

    const val RECURRING_EXPENSE_REQUEST_BASE = 60_000_000
    private const val REQUEST_CODE_SPAN = 500_000L
    const val EXTRA_TRANSACTION_ID = "extra_recurring_transaction_id"

    fun requestCodeFor(transactionId: Long): Int {
        val safeOffset = (transactionId.coerceAtLeast(0L) % REQUEST_CODE_SPAN).toInt()
        return RECURRING_EXPENSE_REQUEST_BASE + safeOffset
    }

    fun scheduleTrigger(
        context: Context,
        transactionId: Long,
        triggerAtMillis: Long
    ) {
        if (transactionId <= 0L) return
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = buildPendingIntent(
            context = context,
            transactionId = transactionId,
            flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        ) ?: return

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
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
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } else {
                alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        }
    }

    fun cancelTrigger(context: Context, transactionId: Long) {
        if (transactionId <= 0L) return
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = buildPendingIntent(
            context = context,
            transactionId = transactionId,
            flags = PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    fun cancelAll(context: Context, transactionIds: Iterable<Long>) {
        transactionIds.forEach { cancelTrigger(context, it) }
    }

    fun rescheduleAll(context: Context, transactions: Iterable<TransactionEntity>) {
        transactions.forEach { tx ->
            val triggerAt = tx.nextRecurrenceTriggerAt
            if (tx.isRecurring && tx.type == TransactionType.EXPENSE && triggerAt != null) {
                scheduleTrigger(context, tx.id, triggerAt)
            }
        }
    }

    private fun buildPendingIntent(
        context: Context,
        transactionId: Long,
        flags: Int
    ): PendingIntent? {
        val intent = Intent(context, RecurringExpenseReceiver::class.java).apply {
            action = RecurringExpenseReceiver.ACTION_PROCESS_RECURRING_EXPENSE
            putExtra(EXTRA_TRANSACTION_ID, transactionId)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCodeFor(transactionId),
            intent,
            flags
        )
    }
}
