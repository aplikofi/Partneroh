package com.personalvault.data.repository

import androidx.room.withTransaction
import com.personalvault.data.local.AppDatabase
import com.personalvault.data.local.dao.AccountDao
import com.personalvault.data.local.dao.BudgetDao
import com.personalvault.data.local.dao.CategoryDao
import com.personalvault.data.local.dao.DebtDao
import com.personalvault.data.local.dao.OverviewCardConfigDao
import com.personalvault.data.local.dao.TagDao
import com.personalvault.data.local.dao.TransactionDao
import com.personalvault.data.local.entity.AccountEntity
import com.personalvault.data.local.entity.BudgetEntity
import com.personalvault.data.local.entity.CategoryEntity
import com.personalvault.data.local.entity.DebtLoanEntity
import com.personalvault.data.local.entity.OverviewCardConfigEntity
import com.personalvault.data.local.entity.OverviewCardKey
import com.personalvault.data.local.entity.TagEntity
import com.personalvault.data.local.entity.TransactionEntity
import com.personalvault.data.local.model.AccountType
import com.personalvault.data.local.model.DebtDirection
import com.personalvault.data.local.model.TransactionStatus
import com.personalvault.data.local.model.TransactionType
import com.personalvault.domain.engine.BalanceDataPoint
import com.personalvault.domain.engine.DateRange
import com.personalvault.domain.engine.MoneyCalculationEngine
import com.personalvault.domain.engine.MonthlyCashFlowBar
import com.personalvault.domain.engine.MonthlyPaceSummary
import com.personalvault.domain.engine.NetWorthSummary
import com.personalvault.domain.engine.RecurringExpenseCalculator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

data class RecurringInsufficientBalanceAlert(
    val ruleTransactionId: Long,
    val createdPendingTransactionId: Long,
    val accountId: Long,
    val accountName: String,
    val currency: String,
    val expenseName: String,
    val requiredAmount: Double,
    val availableBalance: Double
)

data class RecurringProcessingResult(
    val settledTransactions: List<TransactionEntity> = emptyList(),
    val pendingTransactions: List<TransactionEntity> = emptyList(),
    val insufficientBalanceAlerts: List<RecurringInsufficientBalanceAlert> = emptyList()
)

interface MoneyRepository {
    // Accounts
    fun getAllAccountsStream(): Flow<List<AccountEntity>>
    fun getIncludedAccountsStream(): Flow<List<AccountEntity>>
    fun getFavoriteAccountsStream(): Flow<List<AccountEntity>>
    fun getAccountByIdStream(id: Long): Flow<AccountEntity?>
    suspend fun getAccountById(id: Long): AccountEntity?
    suspend fun insertAccount(account: AccountEntity): Long
    suspend fun updateAccount(account: AccountEntity)
    suspend fun deleteAccount(account: AccountEntity)
    suspend fun deleteAccountById(accountId: Long)
    suspend fun reassignAndDeleteAccount(accountId: Long, targetAccountId: Long)
    suspend fun setDefaultAccount(accountId: Long)
    suspend fun clearDefaultAccount(accountId: Long)
    fun getTransactionCountForAccountStream(accountId: Long): Flow<Int>

    // Transactions
    fun getAllTransactionsStream(): Flow<List<TransactionEntity>>
    fun getTransactionsBetweenStream(startEpoch: Long, endEpoch: Long): Flow<List<TransactionEntity>>
    fun getTransactionsForAccountStream(accountId: Long): Flow<List<TransactionEntity>>
    fun getTransactionsForAccountBetweenStream(
        accountId: Long,
        startEpoch: Long,
        endEpoch: Long
    ): Flow<List<TransactionEntity>>
    fun getTransactionsByTypeBetweenStream(
        type: TransactionType,
        startEpoch: Long,
        endEpoch: Long
    ): Flow<List<TransactionEntity>>
    fun getTransactionsByStatusStream(status: TransactionStatus): Flow<List<TransactionEntity>>
    fun getTransactionByIdStream(id: Long): Flow<TransactionEntity?>
    suspend fun getTransactionById(id: Long): TransactionEntity?
    suspend fun insertTransaction(transaction: TransactionEntity): Long
    suspend fun updateTransaction(transaction: TransactionEntity)
    suspend fun deleteTransaction(transaction: TransactionEntity)
    suspend fun deleteTransactionById(transactionId: Long)

    // Balances & Periodic Aggregates
    fun getAccountBalanceStream(accountId: Long): Flow<Double>
    fun getAccountBalancesStream(): Flow<Map<Long, Double>>
    fun getTotalBalanceStream(): Flow<Double>
    fun getNetWorthStream(): Flow<NetWorthSummary>
    fun getTotalIncomeBetweenStream(startEpoch: Long, endEpoch: Long): Flow<Double>
    fun getTotalExpenseBetweenStream(startEpoch: Long, endEpoch: Long): Flow<Double>
    fun getBudgetedExpenseBetweenStream(startEpoch: Long, endEpoch: Long): Flow<Double>
    fun getStepLinePointsStream(period: DateRange, accountId: Long? = null): Flow<List<BalanceDataPoint>>
    fun getCashFlowStream(monthsBack: Int = 6): Flow<List<MonthlyCashFlowBar>>
    fun getMonthlyPaceStream(yearMonth: YearMonth = YearMonth.now()): Flow<MonthlyPaceSummary>

    // Overview Card Configs & Categories
    fun getOverviewCardConfigsStream(): Flow<List<OverviewCardConfigEntity>>
    suspend fun ensureOverviewCardConfigsSeeded()
    suspend fun setOverviewCardVisible(cardKey: String, isVisible: Boolean)
    suspend fun saveOverviewCardConfigs(configs: List<OverviewCardConfigEntity>)
    suspend fun restoreDefaultOverviewCardConfigs()
    fun getCategoriesStream(): Flow<List<CategoryEntity>>
    suspend fun seedDefaultMoneyCategoriesIfEmpty()
    suspend fun createCategory(name: String, iconName: String, colorHex: Long): Long

    // Tags & Transaction Tagging
    fun getAllTagsStream(): Flow<List<TagEntity>>
    suspend fun createOrGetTag(name: String, colorArgb: Int): TagEntity
    suspend fun deleteTag(tag: TagEntity)
    suspend fun saveTransactionWithTags(transaction: TransactionEntity, tagIds: List<Long>): Long

    // Budgets
    fun getAllBudgetsStream(): Flow<List<BudgetEntity>>
    fun getBudgetByIdStream(id: Long): Flow<BudgetEntity?>
    suspend fun getBudgetById(id: Long): BudgetEntity?
    suspend fun insertBudget(budget: BudgetEntity): Long
    suspend fun updateBudget(budget: BudgetEntity)
    suspend fun deleteBudget(budget: BudgetEntity)
    suspend fun deleteBudgetById(budgetId: Long)

    // Debts & Loans
    fun getAllDebtsStream(): Flow<List<DebtLoanEntity>>
    fun getDebtByIdStream(id: Long): Flow<DebtLoanEntity?>
    suspend fun getDebtById(id: Long): DebtLoanEntity?
    suspend fun insertDebt(debt: DebtLoanEntity): Long
    suspend fun updateDebt(debt: DebtLoanEntity)
    suspend fun deleteDebt(debt: DebtLoanEntity)
    suspend fun deleteDebtById(debtId: Long)
    suspend fun saveDebtWithOptionalTransaction(debt: DebtLoanEntity, createAccountTransaction: Boolean): Long
    suspend fun recordDebtRepayment(debtId: Long, paymentAmount: Double, accountId: Long?)

    // Recurring expenses
    suspend fun getActiveRecurringExpenses(): List<TransactionEntity>
    suspend fun getRecurringTransactionIdsForAccount(accountId: Long): List<Long>
    suspend fun processDueRecurringExpenses(
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): RecurringProcessingResult
}

class OfflineMoneyRepository(
    private val accountDao: AccountDao,
    private val transactionDao: TransactionDao,
    private val overviewCardConfigDao: OverviewCardConfigDao,
    private val categoryDao: CategoryDao,
    private val tagDao: TagDao,
    private val budgetDao: BudgetDao,
    private val debtDao: DebtDao,
    private val database: AppDatabase? = null
) : MoneyRepository {

    private suspend inline fun <T> runInTransaction(crossinline block: suspend () -> T): T {
        return if (database != null) {
            database.withTransaction { block() }
        } else {
            block()
        }
    }

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val overviewCardConfigMutex = Mutex()

    init {
        applicationScope.launch {
            ensureOverviewCardConfigsSeeded()
            seedDefaultMoneyCategoriesIfEmpty()
        }
    }

    override fun getAllAccountsStream(): Flow<List<AccountEntity>> {
        return accountDao.getAllAccountsFlow()
    }

    override fun getIncludedAccountsStream(): Flow<List<AccountEntity>> {
        return accountDao.getIncludedAccountsFlow()
    }

    override fun getFavoriteAccountsStream(): Flow<List<AccountEntity>> {
        return accountDao.getFavoriteAccountsFlow()
    }

    override fun getAccountByIdStream(id: Long): Flow<AccountEntity?> {
        return accountDao.getAccountByIdFlow(id)
    }

    override suspend fun getAccountById(id: Long): AccountEntity? {
        return accountDao.getAccountByIdDirect(id)
    }

    override suspend fun insertAccount(account: AccountEntity): Long {
        return accountDao.insertAccount(account)
    }

    override suspend fun updateAccount(account: AccountEntity) {
        accountDao.updateAccount(account)
    }

    override suspend fun deleteAccount(account: AccountEntity) {
        accountDao.deleteAccount(account)
    }

    override suspend fun deleteAccountById(accountId: Long) {
        accountDao.deleteAccountById(accountId)
    }

    override suspend fun reassignAndDeleteAccount(accountId: Long, targetAccountId: Long) {
        accountDao.reassignAndDeleteAccount(accountId, targetAccountId)
    }

    override suspend fun setDefaultAccount(accountId: Long) {
        accountDao.setDefaultAccount(accountId)
    }

    override suspend fun clearDefaultAccount(accountId: Long) {
        accountDao.setFavorite(accountId, false)
    }

    override fun getTransactionCountForAccountStream(accountId: Long): Flow<Int> {
        return accountDao.getTransactionCountForAccountFlow(accountId)
    }

    override fun getAllTransactionsStream(): Flow<List<TransactionEntity>> {
        return transactionDao.getAllTransactionsFlow()
    }

    override fun getTransactionsBetweenStream(startEpoch: Long, endEpoch: Long): Flow<List<TransactionEntity>> {
        return transactionDao.getTransactionsBetween(startEpoch, endEpoch)
    }

    override fun getTransactionsForAccountStream(accountId: Long): Flow<List<TransactionEntity>> {
        return transactionDao.getTransactionsForAccount(accountId)
    }

    override fun getTransactionsForAccountBetweenStream(
        accountId: Long,
        startEpoch: Long,
        endEpoch: Long
    ): Flow<List<TransactionEntity>> {
        return transactionDao.getTransactionsForAccountBetween(accountId, startEpoch, endEpoch)
    }

    override fun getTransactionsByTypeBetweenStream(
        type: TransactionType,
        startEpoch: Long,
        endEpoch: Long
    ): Flow<List<TransactionEntity>> {
        return transactionDao.getTransactionsByTypeBetween(type, startEpoch, endEpoch)
    }

    override fun getTransactionsByStatusStream(status: TransactionStatus): Flow<List<TransactionEntity>> {
        return transactionDao.getTransactionsByStatus(status)
    }

    override fun getTransactionByIdStream(id: Long): Flow<TransactionEntity?> {
        return transactionDao.getTransactionByIdFlow(id)
    }

    override suspend fun getTransactionById(id: Long): TransactionEntity? {
        return transactionDao.getTransactionByIdDirect(id)
    }

    override suspend fun insertTransaction(transaction: TransactionEntity): Long {
        return transactionDao.insertTransaction(transaction)
    }

    override suspend fun updateTransaction(transaction: TransactionEntity) {
        transactionDao.updateTransaction(transaction)
    }

    override suspend fun deleteTransaction(transaction: TransactionEntity) {
        transactionDao.deleteTransaction(transaction)
    }

    override suspend fun deleteTransactionById(transactionId: Long) {
        transactionDao.deleteTransactionById(transactionId)
    }

    override fun getAccountBalanceStream(accountId: Long): Flow<Double> {
        return accountDao.getAccountBalanceFlow(accountId)
    }

    override fun getAccountBalancesStream(): Flow<Map<Long, Double>> {
        return combine(
            accountDao.getAllAccountsFlow(),
            transactionDao.getAllTransactionsFlow()
        ) { accounts, transactions ->
            MoneyCalculationEngine.calculateAccountBalances(accounts, transactions)
        }
    }

    override fun getTotalBalanceStream(): Flow<Double> {
        return accountDao.getTotalActiveBalanceFlow()
    }

    override fun getNetWorthStream(): Flow<NetWorthSummary> {
        return combine(
            accountDao.getAllAccountsFlow(),
            transactionDao.getAllTransactionsFlow(),
            debtDao.getAllDebtsFlow()
        ) { accounts, transactions, debts ->
            MoneyCalculationEngine.calculateNetWorth(accounts, transactions, debts)
        }
    }

    override fun getTotalIncomeBetweenStream(startEpoch: Long, endEpoch: Long): Flow<Double> {
        return transactionDao.getTotalIncomeBetween(startEpoch, endEpoch)
    }

    override fun getTotalExpenseBetweenStream(startEpoch: Long, endEpoch: Long): Flow<Double> {
        return transactionDao.getTotalExpenseBetween(startEpoch, endEpoch)
    }

    override fun getBudgetedExpenseBetweenStream(startEpoch: Long, endEpoch: Long): Flow<Double> {
        return transactionDao.getBudgetedExpenseBetween(startEpoch, endEpoch)
    }

    override fun getStepLinePointsStream(
        period: DateRange,
        accountId: Long?
    ): Flow<List<BalanceDataPoint>> {
        return if (accountId != null) {
            combine(
                accountDao.getAccountByIdFlow(accountId),
                transactionDao.getTransactionsForAccount(accountId)
            ) { account, accountTransactions ->
                if (account == null) return@combine emptyList()
                val priorTransactions = accountTransactions.filter { it.timestamp < period.startEpoch }
                val openingBalance = MoneyCalculationEngine.calculateAccountBalance(account, priorTransactions)
                MoneyCalculationEngine.generateStepLinePoints(
                    openingBalance = openingBalance,
                    transactions = accountTransactions,
                    period = period,
                    targetAccountId = accountId
                )
            }
        } else {
            combine(
                accountDao.getIncludedAccountsFlow(),
                transactionDao.getAllTransactionsFlow()
            ) { includedAccounts, allTransactions ->
                val includedIds = includedAccounts.map { it.id }.toSet()
                val priorTransactions = allTransactions.filter { it.timestamp < period.startEpoch }
                val openingBalance = MoneyCalculationEngine.calculateTotalBalance(includedAccounts, priorTransactions)
                MoneyCalculationEngine.generateStepLinePoints(
                    openingBalance = openingBalance,
                    transactions = allTransactions,
                    period = period,
                    includedAccountIds = includedIds
                )
            }
        }
    }

    override fun getCashFlowStream(monthsBack: Int): Flow<List<MonthlyCashFlowBar>> {
        if (monthsBack <= 0) {
            return transactionDao.getAllTransactionsFlow().map { emptyList() }
        }
        val zoneId = ZoneId.systemDefault()
        val currentMonth = YearMonth.now(zoneId)
        val startMonth = currentMonth.minusMonths((monthsBack - 1).toLong())
        val startEpoch = monthStartEpoch(startMonth, zoneId)
        val endEpoch = monthEndEpoch(currentMonth, zoneId)

        return transactionDao.getTransactionsBetween(startEpoch, endEpoch)
            .map { transactions ->
                MoneyCalculationEngine.calculateCashFlow(
                    transactions = transactions,
                    monthsBack = monthsBack,
                    zoneId = zoneId,
                    referenceMonth = currentMonth
                )
            }
    }

    override fun getMonthlyPaceStream(yearMonth: YearMonth): Flow<MonthlyPaceSummary> {
        val zoneId = ZoneId.systemDefault()
        val previousMonth = yearMonth.minusMonths(1)
        val currentStart = monthStartEpoch(yearMonth, zoneId)
        val currentEnd = monthEndEpoch(yearMonth, zoneId)
        val prevStart = monthStartEpoch(previousMonth, zoneId)
        val prevEnd = monthEndEpoch(previousMonth, zoneId)

        return combine(
            transactionDao.getBudgetedExpenseBetween(currentStart, currentEnd),
            transactionDao.getBudgetedExpenseBetween(prevStart, prevEnd)
        ) { currentSpent, previousSpent ->
            val today = LocalDate.now(zoneId)
            val currentYearMonth = YearMonth.from(today)
            val daysElapsed = when {
                yearMonth.isBefore(currentYearMonth) -> yearMonth.lengthOfMonth()
                yearMonth.isAfter(currentYearMonth) -> 0
                else -> today.dayOfMonth
            }
            MoneyCalculationEngine.calculateMonthlyPace(
                currentSpent = currentSpent,
                previousPeriodSpent = previousSpent,
                daysElapsed = daysElapsed,
                totalDaysInMonth = yearMonth.lengthOfMonth()
            )
        }
    }

    override fun getOverviewCardConfigsStream(): Flow<List<OverviewCardConfigEntity>> {
        return overviewCardConfigDao.getAllConfigsFlow()
            .onStart { ensureOverviewCardConfigsSeeded() }
            .map { configs ->
                if (configs.isEmpty()) OverviewCardKey.defaultConfigs() else configs
            }
    }

    override suspend fun ensureOverviewCardConfigsSeeded() = overviewCardConfigMutex.withLock {
        ensureOverviewCardConfigsSeededLocked()
    }

    private suspend fun ensureOverviewCardConfigsSeededLocked() {
        val existing = overviewCardConfigDao.getAllConfigsDirect()
        if (existing.isEmpty()) {
            overviewCardConfigDao.insertIgnore(OverviewCardKey.defaultConfigs())
            return
        }
        val existingKeys = existing.map { it.cardKey }.toSet()
        var nextOrder = (existing.maxOfOrNull { it.sortOrder } ?: -1) + 1
        val missing = OverviewCardKey.entries
            .filter { it.name !in existingKeys }
            .map { key ->
                OverviewCardConfigEntity(
                    cardKey = key.name,
                    isVisible = true,
                    sortOrder = nextOrder++
                )
            }
        if (missing.isNotEmpty()) {
            overviewCardConfigDao.insertIgnore(missing)
        }
    }

    override suspend fun setOverviewCardVisible(cardKey: String, isVisible: Boolean) = overviewCardConfigMutex.withLock {
        ensureOverviewCardConfigsSeededLocked()
        overviewCardConfigDao.updateVisibility(cardKey, isVisible)
    }

    override suspend fun saveOverviewCardConfigs(configs: List<OverviewCardConfigEntity>) = overviewCardConfigMutex.withLock {
        val normalized = configs.mapIndexed { index, config ->
            config.copy(sortOrder = index)
        }
        overviewCardConfigDao.replaceAll(normalized)
    }

    override suspend fun restoreDefaultOverviewCardConfigs() = overviewCardConfigMutex.withLock {
        overviewCardConfigDao.replaceAll(OverviewCardKey.defaultConfigs())
    }

    override fun getCategoriesStream(): Flow<List<CategoryEntity>> {
        return categoryDao.getAllCategoriesFlow()
            .onStart { seedDefaultMoneyCategoriesIfEmpty() }
    }

    override suspend fun seedDefaultMoneyCategoriesIfEmpty() {
        sharedCategorySeedMutex.withLock {
            val existing = categoryDao.getAllCategoriesDirect()
            val existingNamesLower = existing.map { it.name.trim().lowercase() }.toMutableSet()
            var nextOrder = (existing.maxOfOrNull { it.orderIndex } ?: -1) + 1
            val toInsert = mutableListOf<CategoryEntity>()

            // Ensure all 8 default expense categories exist
            DEFAULT_MONEY_EXPENSE_CATEGORIES.forEach { cat ->
                val key = cat.name.trim().lowercase()
                if (key !in existingNamesLower) {
                    toInsert.add(cat.copy(orderIndex = nextOrder++))
                    existingNamesLower.add(key)
                }
            }

            // Ensure all 5 default income categories exist
            DEFAULT_MONEY_INCOME_CATEGORIES.forEach { cat ->
                val key = cat.name.trim().lowercase()
                if (key !in existingNamesLower) {
                    toInsert.add(cat.copy(orderIndex = nextOrder++))
                    existingNamesLower.add(key)
                }
            }

            if (toInsert.isNotEmpty()) {
                categoryDao.insertCategories(toInsert)
            }
        }
    }

    override suspend fun createCategory(name: String, iconName: String, colorHex: Long): Long =
        sharedCategorySeedMutex.withLock {
            val trimmed = name.trim()
            if (trimmed.isEmpty()) return@withLock -1L
            val existing = categoryDao.getAllCategoriesDirect()
                .firstOrNull { it.name.trim().equals(trimmed, ignoreCase = true) }
            if (existing != null) return@withLock existing.id
            val nextOrder = (categoryDao.getAllCategoriesDirect().maxOfOrNull { it.orderIndex } ?: -1) + 1
            categoryDao.insertCategory(
                CategoryEntity(
                    name = trimmed,
                    iconName = iconName,
                    colorHex = colorHex,
                    isDefault = false,
                    orderIndex = nextOrder
                )
            )
        }

    override fun getAllTagsStream(): Flow<List<TagEntity>> {
        return tagDao.getAllTagsFlow()
    }

    override suspend fun createOrGetTag(name: String, colorArgb: Int): TagEntity {
        val trimmed = name.trim()
        val existing = tagDao.getTagByName(trimmed)
        if (existing != null) return existing

        val insertedId = tagDao.insertTag(TagEntity(name = trimmed, colorArgb = colorArgb))
        return if (insertedId != -1L) {
            TagEntity(id = insertedId, name = trimmed, colorArgb = colorArgb)
        } else {
            tagDao.getTagByName(trimmed) ?: TagEntity(name = trimmed, colorArgb = colorArgb)
        }
    }

    override suspend fun deleteTag(tag: TagEntity) = runInTransaction {
        val affectedTransactions = transactionDao.getAllTransactionsList()
            .filter { tag.id in it.tagIds }
        affectedTransactions.forEach { tx ->
            transactionDao.updateTransaction(
                tx.copy(tagIds = tx.tagIds.filter { it != tag.id })
            )
        }
        tagDao.deleteTag(tag)
    }

    override suspend fun saveTransactionWithTags(transaction: TransactionEntity, tagIds: List<Long>): Long =
        runInTransaction {
            val uniqueTagIds = tagIds.distinct()
            val entityToSave = transaction.copy(tagIds = uniqueTagIds)
            val savedId = transactionDao.insertTransaction(entityToSave)
            tagDao.replaceTagsForTransaction(savedId, uniqueTagIds)
            savedId
        }

    override fun getAllBudgetsStream(): Flow<List<BudgetEntity>> {
        return budgetDao.getAllBudgetsFlow()
    }

    override fun getBudgetByIdStream(id: Long): Flow<BudgetEntity?> {
        return budgetDao.getBudgetByIdFlow(id)
    }

    override suspend fun getBudgetById(id: Long): BudgetEntity? {
        return budgetDao.getBudgetById(id)
    }

    override suspend fun insertBudget(budget: BudgetEntity): Long {
        return budgetDao.insertBudget(budget)
    }

    override suspend fun updateBudget(budget: BudgetEntity) {
        budgetDao.updateBudget(budget)
    }

    override suspend fun deleteBudget(budget: BudgetEntity) {
        budgetDao.deleteBudget(budget)
    }

    override suspend fun deleteBudgetById(budgetId: Long) {
        budgetDao.deleteBudgetById(budgetId)
    }

    override fun getAllDebtsStream(): Flow<List<DebtLoanEntity>> {
        return debtDao.getAllDebtsFlow()
    }

    override fun getDebtByIdStream(id: Long): Flow<DebtLoanEntity?> {
        return debtDao.getDebtByIdFlow(id)
    }

    override suspend fun getDebtById(id: Long): DebtLoanEntity? {
        return debtDao.getDebtById(id)
    }

    override suspend fun insertDebt(debt: DebtLoanEntity): Long {
        return debtDao.insertDebt(debt)
    }

    override suspend fun updateDebt(debt: DebtLoanEntity) {
        debtDao.updateDebt(debt)
    }

    override suspend fun deleteDebt(debt: DebtLoanEntity) {
        debtDao.deleteDebt(debt)
    }

    override suspend fun deleteDebtById(debtId: Long) {
        debtDao.deleteDebtById(debtId)
    }

    override suspend fun saveDebtWithOptionalTransaction(
        debt: DebtLoanEntity,
        createAccountTransaction: Boolean
    ): Long = runInTransaction {
        val isNew = debt.id == 0L
        val savedId = debtDao.insertDebt(debt)
        if (isNew && createAccountTransaction && debt.accountId != null && debt.principalAmount > 0.0) {
            val isLent = debt.direction == DebtDirection.LENT
            val txType = if (isLent) TransactionType.EXPENSE else TransactionType.INCOME
            val label = if (isLent) "Lent to ${debt.personName}" else "Borrowed from ${debt.personName}"
            transactionDao.insertTransaction(
                TransactionEntity(
                    accountId = debt.accountId,
                    amount = debt.principalAmount,
                    type = txType,
                    timestamp = debt.createdAt,
                    name = label,
                    note = debt.note,
                    status = TransactionStatus.SETTLED
                )
            )
        }
        savedId
    }

    override suspend fun recordDebtRepayment(
        debtId: Long,
        paymentAmount: Double,
        accountId: Long?
    ) = runInTransaction {
        val current = debtDao.getDebtById(debtId) ?: return@runInTransaction
        if (current.isSettled) return@runInTransaction
        val safePayment = if (paymentAmount.isFinite() && paymentAmount > 0.0) paymentAmount else 0.0
        if (safePayment <= 0.0) return@runInTransaction

        val newRepaid = (current.repaidAmount + safePayment).coerceAtMost(current.principalAmount)
        val appliedAmount = (newRepaid - current.repaidAmount).coerceAtLeast(0.0)
        if (appliedAmount <= 0.0) return@runInTransaction

        val settled = newRepaid >= (current.principalAmount - 0.005)
        debtDao.updateDebt(
            current.copy(
                repaidAmount = newRepaid,
                isSettled = settled
            )
        )

        if (accountId != null) {
            val isLent = current.direction == DebtDirection.LENT
            val txType = if (isLent) TransactionType.INCOME else TransactionType.EXPENSE
            val label = if (isLent) {
                "Repayment from ${current.personName}"
            } else {
                "Repayment to ${current.personName}"
            }
            transactionDao.insertTransaction(
                TransactionEntity(
                    accountId = accountId,
                    amount = appliedAmount,
                    type = txType,
                    timestamp = System.currentTimeMillis(),
                    name = label,
                    note = current.note,
                    status = TransactionStatus.SETTLED
                )
            )
        }
    }

    override suspend fun getActiveRecurringExpenses(): List<TransactionEntity> {
        return transactionDao.getActiveRecurringExpenses()
    }

    override suspend fun getRecurringTransactionIdsForAccount(accountId: Long): List<Long> {
        return transactionDao.getRecurringTransactionIdsForAccount(accountId)
    }

    override suspend fun processDueRecurringExpenses(
        nowMillis: Long,
        zoneId: ZoneId
    ): RecurringProcessingResult = runInTransaction {
        val dueRules = transactionDao.getDueRecurringExpenses(nowMillis)
        if (dueRules.isEmpty()) {
            return@runInTransaction RecurringProcessingResult()
        }

        val settledList = mutableListOf<TransactionEntity>()
        val pendingList = mutableListOf<TransactionEntity>()
        val alertsByRuleId = linkedMapOf<Long, RecurringInsufficientBalanceAlert>()

        for (rule in dueRules) {
            val intervalValue = rule.recurrenceIntervalValue
            val intervalUnit = rule.recurrenceIntervalUnit
            val anchorTimestamp = rule.recurrenceAnchorTimestamp
            val firstDueTrigger = rule.nextRecurrenceTriggerAt
            if (intervalValue == null ||
                intervalValue < 1 ||
                intervalUnit == null ||
                anchorTimestamp == null ||
                firstDueTrigger == null ||
                !rule.amount.isFinite() ||
                rule.amount <= 0.0
            ) {
                transactionDao.updateTransaction(rule.copy(nextRecurrenceTriggerAt = null))
                continue
            }

            val account = accountDao.getAccountByIdDirect(rule.accountId) ?: continue
            val (dueTriggers, nextFutureTrigger) = RecurringExpenseCalculator.collectDueTriggersAndNext(
                anchorMillis = anchorTimestamp,
                intervalValue = intervalValue,
                intervalUnit = intervalUnit,
                firstDueTriggerMillis = firstDueTrigger,
                nowMillis = nowMillis,
                zoneId = zoneId
            )

            val resolvedName = rule.name?.trim()?.takeIf { it.isNotEmpty() } ?: "Recurring Expense"
            val uniqueTags = rule.tagIds.distinct()
            val isCreditAccount = account.type == AccountType.CREDIT

            for (triggerMillis in dueTriggers) {
                val availableBalance = if (isCreditAccount) {
                    0.0
                } else {
                    accountDao.getAccountBalanceDirect(account.id)
                }
                val hasSufficientBalance = isCreditAccount || (availableBalance + 1e-6 >= rule.amount)
                val childStatus = if (hasSufficientBalance) {
                    TransactionStatus.SETTLED
                } else {
                    TransactionStatus.PENDING
                }

                val childEntity = TransactionEntity(
                    id = 0L,
                    accountId = rule.accountId,
                    toAccountId = null,
                    categoryId = rule.categoryId,
                    amount = rule.amount,
                    type = TransactionType.EXPENSE,
                    timestamp = triggerMillis,
                    note = rule.note,
                    status = childStatus,
                    isExcludedFromBudget = rule.isExcludedFromBudget,
                    name = resolvedName,
                    receiptUri = null,
                    isRecurring = false,
                    tagIds = uniqueTags,
                    recurrenceIntervalValue = null,
                    recurrenceIntervalUnit = null,
                    recurrenceAnchorTimestamp = null,
                    nextRecurrenceTriggerAt = null,
                    parentRecurringTransactionId = rule.id
                )
                val savedChildId = transactionDao.insertTransaction(childEntity)
                if (uniqueTags.isNotEmpty()) {
                    tagDao.replaceTagsForTransaction(savedChildId, uniqueTags)
                }
                val persistedChild = childEntity.copy(id = savedChildId)
                if (childStatus == TransactionStatus.SETTLED) {
                    settledList.add(persistedChild)
                } else {
                    pendingList.add(persistedChild)
                    alertsByRuleId[rule.id] = RecurringInsufficientBalanceAlert(
                        ruleTransactionId = rule.id,
                        createdPendingTransactionId = savedChildId,
                        accountId = account.id,
                        accountName = account.name,
                        currency = account.currency,
                        expenseName = resolvedName,
                        requiredAmount = rule.amount,
                        availableBalance = availableBalance
                    )
                }
            }

            transactionDao.updateTransaction(
                rule.copy(nextRecurrenceTriggerAt = nextFutureTrigger)
            )
        }

        RecurringProcessingResult(
            settledTransactions = settledList,
            pendingTransactions = pendingList,
            insufficientBalanceAlerts = alertsByRuleId.values.toList()
        )
    }

    private fun monthStartEpoch(yearMonth: YearMonth, zoneId: ZoneId): Long {
        return yearMonth.atDay(1)
            .atStartOfDay(zoneId)
            .toInstant()
            .toEpochMilli()
    }

    private fun monthEndEpoch(yearMonth: YearMonth, zoneId: ZoneId): Long {
        return yearMonth.plusMonths(1)
            .atDay(1)
            .atStartOfDay(zoneId)
            .toInstant()
            .toEpochMilli() - 1L
    }

    companion object {
        val MONEY_ONLY_EXPENSE_CATEGORY_NAMES: Set<String> = setOf(
            "Bills", "Groceries", "Transport", "Fun", "Dining", "Shopping", "Education"
        )

        val DEFAULT_MONEY_EXPENSE_CATEGORY_NAMES: Set<String> = setOf(
            "Bills", "Groceries", "Transport", "Fun", "Dining", "Shopping", "Health", "Education"
        )

        val DEFAULT_MONEY_INCOME_CATEGORY_NAMES: Set<String> = setOf(
            "Salary", "Freelance", "Allowance", "Gifts"
        )

        val DEFAULT_MONEY_EXPENSE_CATEGORIES: List<CategoryEntity> = listOf(
            CategoryEntity(name = "Bills", iconName = "ReceiptCheck", colorHex = 0xFFF59E0B, isDefault = true, orderIndex = 0),
            CategoryEntity(name = "Groceries", iconName = "ShoppingCart", colorHex = 0xFF2ECC71, isDefault = true, orderIndex = 1),
            CategoryEntity(name = "Transport", iconName = "CarAuto", colorHex = 0xFF38BDF8, isDefault = true, orderIndex = 2),
            CategoryEntity(name = "Fun", iconName = "GamepadController", colorHex = 0xFFA855F7, isDefault = true, orderIndex = 3),
            CategoryEntity(name = "Dining", iconName = "CoffeeCup", colorHex = 0xFFFF5A5F, isDefault = true, orderIndex = 4),
            CategoryEntity(name = "Shopping", iconName = "CreditCard", colorHex = 0xFFEC4899, isDefault = true, orderIndex = 5),
            CategoryEntity(name = "Health", iconName = "Health", colorHex = 0xFFF43F5E, isDefault = true, orderIndex = 6),
            CategoryEntity(name = "Education", iconName = "Study", colorHex = 0xFF6366F1, isDefault = true, orderIndex = 7)
        )

        val DEFAULT_MONEY_INCOME_CATEGORIES: List<CategoryEntity> = listOf(
            CategoryEntity(name = "Salary", iconName = "BankBuilding", colorHex = 0xFF32D7C0, isDefault = true, orderIndex = 8),
            CategoryEntity(name = "Freelance", iconName = "LaptopComputer", colorHex = 0xFF14B8A6, isDefault = true, orderIndex = 9),
            CategoryEntity(name = "Allowance", iconName = "WalletMoney", colorHex = 0xFF22C55E, isDefault = true, orderIndex = 10),
            CategoryEntity(name = "Gifts", iconName = "SparklesStar", colorHex = 0xFFF97316, isDefault = true, orderIndex = 11),
            CategoryEntity(name = "Other", iconName = "Other", colorHex = 0xFF8E92A2, isDefault = true, orderIndex = 12)
        )
    }
}

