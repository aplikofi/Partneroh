package com.personalvault.util

import android.content.Context
import com.personalvault.PersonalVaultApp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.ZoneId

/**
 * Serialized coordinator for executing due recurring expenses, emitting insufficient-balance or
 * budget notifications, and keeping AlarmManager registrations up to date.
 */
object RecurringExpenseProcessor {

    private val mutex = Mutex()

    suspend fun processDueAndReschedule(
        context: Context,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ) = mutex.withLock {
        val app = context.applicationContext as? PersonalVaultApp ?: return@withLock
        val moneyRepository = app.container.moneyRepository
        val prefs = app.container.preferencesRepository.preferences.value

        val result = moneyRepository.processDueRecurringExpenses(
            nowMillis = nowMillis,
            zoneId = zoneId
        )

        result.insufficientBalanceAlerts.forEach { alert ->
            FeedbackManager.postRecurringInsufficientBalanceNotification(
                context = app,
                ruleTransactionId = alert.ruleTransactionId,
                expenseName = alert.expenseName,
                requiredAmount = alert.requiredAmount,
                availableBalance = alert.availableBalance,
                accountName = alert.accountName,
                currencyCode = alert.currency
            )
        }

        if (prefs.budgetAlertsEnabled && result.settledTransactions.isNotEmpty()) {
            val budgets = moneyRepository.getAllBudgetsStream().first()
            val allTransactions = moneyRepository.getAllTransactionsStream().first()
            FeedbackManager.notifyTriggeredBudgetAlerts(
                context = app,
                expenses = result.settledTransactions,
                budgets = budgets,
                allTransactions = allTransactions,
                zoneId = zoneId
            )
        }

        val activeRules = moneyRepository.getActiveRecurringExpenses()
        RecurringExpenseScheduler.rescheduleAll(app, activeRules)
    }
}
