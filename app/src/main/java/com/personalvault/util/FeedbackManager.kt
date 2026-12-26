package com.personalvault.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.personalvault.MainActivity
import com.personalvault.PersonalVaultApp
import com.personalvault.R
import com.personalvault.data.local.entity.BudgetEntity
import com.personalvault.data.local.entity.TransactionEntity
import com.personalvault.data.local.model.BudgetScope
import com.personalvault.data.local.model.TransactionStatus
import com.personalvault.data.local.model.TransactionType
import com.personalvault.domain.engine.BudgetStatus
import com.personalvault.domain.engine.MoneyCalculationEngine
import com.personalvault.ui.screens.money.MoneyFormatter
import java.time.Instant
import java.time.ZoneId

object FeedbackManager {

    const val CHANNEL_ID_BUDGET_ALERTS = "personal_vault_budget_alerts"
    const val CHANNEL_ID_BILL_REMINDERS = "personal_vault_bill_reminders"
    const val CHANNEL_ID_RECURRING_ALERTS = "personal_vault_recurring_alerts"

    fun triggerTapHaptic(context: Context) {
        val prefs = (context.applicationContext as? PersonalVaultApp)
            ?.container?.preferencesRepository?.preferences?.value
        if (prefs != null && !prefs.vibrationOnTap) return

        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(
                        VibrationEffect.createOneShot(18L, VibrationEffect.DEFAULT_AMPLITUDE)
                    )
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(18L)
                }
            }
        }
    }

    fun playCompletionSound(context: Context) {
        val prefs = (context.applicationContext as? PersonalVaultApp)
            ?.container?.preferencesRepository?.preferences?.value
        if (prefs != null && !prefs.completionSoundEnabled) return

        playTone(ToneGenerator.TONE_PROP_ACK, 130, 70)
    }

    fun playAchievementSound(context: Context) {
        val prefs = (context.applicationContext as? PersonalVaultApp)
            ?.container?.preferencesRepository?.preferences?.value
        if (prefs != null && !prefs.goalAchievementSoundEnabled) return

        playTone(ToneGenerator.TONE_PROP_BEEP2, 240, 85)
    }

    private fun playTone(toneType: Int, durationMs: Int, volume: Int) {
        Thread {
            var generator: ToneGenerator? = null
            try {
                generator = ToneGenerator(AudioManager.STREAM_NOTIFICATION, volume)
                generator.startTone(toneType, durationMs)
                Thread.sleep(durationMs.toLong() + 40L)
            } catch (_: Throwable) {
            } finally {
                runCatching { generator?.release() }
            }
        }.start()
    }

    fun ensureMoneyChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val budgetChannel = NotificationChannel(
            CHANNEL_ID_BUDGET_ALERTS,
            "Budget Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alerts when a budget reaches 80% or goes over its limit"
        }
        val billChannel = NotificationChannel(
            CHANNEL_ID_BILL_REMINDERS,
            "Bill & Debt Reminders",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Daily reminders for upcoming bills and due debts"
        }
        val recurringChannel = NotificationChannel(
            CHANNEL_ID_RECURRING_ALERTS,
            "Recurring Expense Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alerts when a recurring expense is recorded as pending due to insufficient account balance"
        }

        nm.createNotificationChannel(budgetChannel)
        nm.createNotificationChannel(billChannel)
        nm.createNotificationChannel(recurringChannel)
    }

    fun postBudgetAlertNotification(
        context: Context,
        budgetId: Long,
        budgetName: String,
        percentageUsed: Int,
        isOverBudget: Boolean
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        ReminderScheduler.cancelStaleReminderNotifications(context)
        ensureMoneyChannels(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            300_000 + budgetId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (isOverBudget) {
            "Budget exceeded: $budgetName"
        } else {
            "Budget alert: $budgetName at $percentageUsed%"
        }
        val body = if (isOverBudget) {
            "You have spent $percentageUsed% of your $budgetName budget limit."
        } else {
            "You have reached $percentageUsed% of your $budgetName budget limit."
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID_BUDGET_ALERTS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        nm.notify(300_000 + (budgetId % 50_000).toInt(), notification)
    }

    /**
     * Checks whether any settled, budgeted expense in [expenses] crosses 80%+ of an active budget
     * and posts budget alert notifications without repeating notifications for the same budget.
     */
    fun notifyTriggeredBudgetAlerts(
        context: Context,
        expenses: List<TransactionEntity>,
        budgets: List<BudgetEntity>,
        allTransactions: List<TransactionEntity>,
        zoneId: ZoneId = ZoneId.systemDefault()
    ) {
        if (expenses.isEmpty() || budgets.isEmpty()) return
        val notifiedBudgetIds = HashSet<Long>()
        for (entity in expenses) {
            if (entity.type != TransactionType.EXPENSE ||
                entity.status != TransactionStatus.SETTLED ||
                entity.isExcludedFromBudget
            ) {
                continue
            }
            val txDate = Instant.ofEpochMilli(entity.timestamp).atZone(zoneId).toLocalDate()
            for (budget in budgets) {
                if (!notifiedBudgetIds.add(budget.id)) continue
                val matchesTxCategory = budget.scope == BudgetScope.ALL_EXPENSES ||
                    (entity.categoryId != null && entity.categoryId in budget.categoryIds)
                if (!matchesTxCategory) {
                    notifiedBudgetIds.remove(budget.id)
                    continue
                }
                val progress = MoneyCalculationEngine.calculateBudgetProgress(
                    budget = budget,
                    transactions = allTransactions,
                    referenceDate = txDate,
                    zoneId = zoneId
                )
                if (progress.status == BudgetStatus.ACTIVE && progress.percentageUsed >= 80) {
                    postBudgetAlertNotification(
                        context = context,
                        budgetId = budget.id,
                        budgetName = budget.name,
                        percentageUsed = progress.percentageUsed,
                        isOverBudget = progress.isOverBudget
                    )
                } else {
                    notifiedBudgetIds.remove(budget.id)
                }
            }
        }
    }

    /**
     * Notifies the user when a scheduled recurring expense cannot settle because the account lacks funds.
     */
    fun postRecurringInsufficientBalanceNotification(
        context: Context,
        ruleTransactionId: Long,
        expenseName: String,
        requiredAmount: Double,
        availableBalance: Double,
        accountName: String,
        currencyCode: String
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        ReminderScheduler.cancelStaleReminderNotifications(context)
        ensureMoneyChannels(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val notificationId = 400_000 + (ruleTransactionId.coerceAtLeast(0L) % 50_000).toInt()
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val neededFormatted = MoneyFormatter.formatCurrency(requiredAmount, currencyCode)
        val availableFormatted = MoneyFormatter.formatCurrency(availableBalance, currencyCode)
        val title = "Insufficient balance for $expenseName"
        val body = "Need $neededFormatted in $accountName (available $availableFormatted). Recorded as Pending."

        val notification = NotificationCompat.Builder(context, CHANNEL_ID_RECURRING_ALERTS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        nm.notify(notificationId, notification)
    }
}

