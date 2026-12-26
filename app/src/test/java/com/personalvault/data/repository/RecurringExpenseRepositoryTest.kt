package com.personalvault.data.repository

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
import com.personalvault.data.local.entity.TagEntity
import com.personalvault.data.local.entity.TransactionEntity
import com.personalvault.data.local.entity.TransactionTagCrossRef
import com.personalvault.data.local.model.AccountType
import com.personalvault.data.local.model.RecurrenceIntervalUnit
import com.personalvault.data.local.model.TransactionStatus
import com.personalvault.data.local.model.TransactionType
import com.personalvault.domain.engine.RecurringExpenseCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class RecurringExpenseRepositoryTest {

    private val utc: ZoneId = ZoneId.of("UTC")

    private lateinit var accountDao: FakeAccountDao
    private lateinit var transactionDao: FakeTransactionDao
    private lateinit var tagDao: FakeTagDao
    private lateinit var repository: OfflineMoneyRepository

    @Before
    fun setUp() {
        val state = FakeMoneyStore()
        accountDao = FakeAccountDao(state)
        transactionDao = FakeTransactionDao(state)
        tagDao = FakeTagDao(state)
        repository = OfflineMoneyRepository(
            accountDao = accountDao,
            transactionDao = transactionDao,
            overviewCardConfigDao = FakeOverviewCardConfigDao(),
            categoryDao = FakeCategoryDao(),
            tagDao = tagDao,
            budgetDao = FakeBudgetDao(),
            debtDao = FakeDebtDao(),
            database = null
        )
    }

    @Test
    fun processDueRecurringExpenses_sufficientFunds_insertsSettledWithOriginalNameAndDeductsBalance() = runBlocking {
        val bankId = accountDao.insertAccount(
            AccountEntity(name = "Main Bank", type = AccountType.BANK, initialBalance = 5000.0)
        )
        val anchorMillis = ZonedDateTime.of(2026, 12, 1, 16, 30, 0, 0, utc)
            .toInstant().toEpochMilli()
        val firstTriggerMillis = RecurringExpenseCalculator.computeOccurrenceTriggerMillis(
            anchorMillis = anchorMillis,
            occurrenceIndex = 1,
            intervalValue = 2,
            intervalUnit = RecurrenceIntervalUnit.DAYS,
            zoneId = utc
        )

        val ruleId = repository.saveTransactionWithTags(
            TransactionEntity(
                accountId = bankId,
                categoryId = 3L,
                amount = 500.0,
                type = TransactionType.EXPENSE,
                timestamp = anchorMillis,
                name = "Gym Membership",
                note = "Monthly debit",
                status = TransactionStatus.SETTLED,
                isRecurring = true,
                tagIds = listOf(10L, 11L),
                recurrenceIntervalValue = 2,
                recurrenceIntervalUnit = RecurrenceIntervalUnit.DAYS,
                recurrenceAnchorTimestamp = anchorMillis,
                nextRecurrenceTriggerAt = firstTriggerMillis
            ),
            tagIds = listOf(10L, 11L)
        )

        val result = repository.processDueRecurringExpenses(nowMillis = firstTriggerMillis + 1_000L, zoneId = utc)

        assertEquals(1, result.settledTransactions.size)
        assertEquals(0, result.pendingTransactions.size)
        assertEquals(0, result.insufficientBalanceAlerts.size)

        val child = result.settledTransactions.single()
        assertEquals("Gym Membership", child.name)
        assertEquals(TransactionStatus.SETTLED, child.status)
        assertEquals(false, child.isRecurring)
        assertEquals(ruleId, child.parentRecurringTransactionId)
        assertEquals(firstTriggerMillis, child.timestamp)
        assertEquals(listOf(10L, 11L), tagDao.getTagIdsForTransaction(child.id))

        // Original rule (500) + child settled (500) = 1000 deducted from 5000 = 4000
        assertEquals(4000.0, accountDao.getAccountBalanceDirect(bankId), 0.001)

        // Second execution at same time does nothing because nextRecurrenceTriggerAt advanced
        val expectedSecondTrigger = RecurringExpenseCalculator.computeOccurrenceTriggerMillis(
            anchorMillis = anchorMillis,
            occurrenceIndex = 2,
            intervalValue = 2,
            intervalUnit = RecurrenceIntervalUnit.DAYS,
            zoneId = utc
        )
        val updatedRule = transactionDao.getTransactionByIdDirect(ruleId)!!
        assertEquals(expectedSecondTrigger, updatedRule.nextRecurrenceTriggerAt)
        val secondRun = repository.processDueRecurringExpenses(nowMillis = firstTriggerMillis + 2_000L, zoneId = utc)
        assertTrue(secondRun.settledTransactions.isEmpty())
    }

    @Test
    fun processDueRecurringExpenses_insufficientFunds_recordsPendingAndEmitsAlert() = runBlocking {
        val bankId = accountDao.insertAccount(
            AccountEntity(name = "Checking", type = AccountType.BANK, initialBalance = 600.0)
        )
        val anchorMillis = ZonedDateTime.of(2026, 12, 1, 16, 30, 0, 0, utc)
            .toInstant().toEpochMilli()
        val firstTriggerMillis = RecurringExpenseCalculator.computeOccurrenceTriggerMillis(
            anchorMillis = anchorMillis,
            occurrenceIndex = 1,
            intervalValue = 1,
            intervalUnit = RecurrenceIntervalUnit.MONTHS,
            zoneId = utc
        )

        val ruleId = repository.saveTransactionWithTags(
            TransactionEntity(
                accountId = bankId,
                amount = 400.0,
                type = TransactionType.EXPENSE,
                timestamp = anchorMillis,
                name = "Internet Bill",
                status = TransactionStatus.SETTLED,
                isRecurring = true,
                recurrenceIntervalValue = 1,
                recurrenceIntervalUnit = RecurrenceIntervalUnit.MONTHS,
                recurrenceAnchorTimestamp = anchorMillis,
                nextRecurrenceTriggerAt = firstTriggerMillis
            ),
            tagIds = emptyList()
        )
        // Balance left after initial settled rule is 600 - 400 = 200 (< 400 required)

        val result = repository.processDueRecurringExpenses(nowMillis = firstTriggerMillis, zoneId = utc)

        assertEquals(0, result.settledTransactions.size)
        assertEquals(1, result.pendingTransactions.size)
        assertEquals(1, result.insufficientBalanceAlerts.size)

        val pendingChild = result.pendingTransactions.single()
        assertEquals("Internet Bill", pendingChild.name)
        assertEquals(TransactionStatus.PENDING, pendingChild.status)
        assertEquals(ruleId, pendingChild.parentRecurringTransactionId)

        val alert = result.insufficientBalanceAlerts.single()
        assertEquals("Checking", alert.accountName)
        assertEquals("Internet Bill", alert.expenseName)
        assertEquals(400.0, alert.requiredAmount, 0.001)
        assertEquals(200.0, alert.availableBalance, 0.001)

        // Settled balance remains untouched at 200.0
        assertEquals(200.0, accountDao.getAccountBalanceDirect(bankId), 0.001)
    }

    @Test
    fun processDueRecurringExpenses_creditCardAccount_skipsBalanceCheckAndSettles() = runBlocking {
        val creditId = accountDao.insertAccount(
            AccountEntity(name = "Visa Credit", type = AccountType.CREDIT, initialBalance = 0.0)
        )
        val anchorMillis = ZonedDateTime.of(2026, 12, 5, 18, 0, 0, 0, utc)
            .toInstant().toEpochMilli()
        val firstTriggerMillis = RecurringExpenseCalculator.computeOccurrenceTriggerMillis(
            anchorMillis = anchorMillis,
            occurrenceIndex = 1,
            intervalValue = 1,
            intervalUnit = RecurrenceIntervalUnit.MONTHS,
            zoneId = utc
        )

        repository.saveTransactionWithTags(
            TransactionEntity(
                accountId = creditId,
                amount = 999.0,
                type = TransactionType.EXPENSE,
                timestamp = anchorMillis,
                name = "Cloud Hosting",
                status = TransactionStatus.SETTLED,
                isRecurring = true,
                recurrenceIntervalValue = 1,
                recurrenceIntervalUnit = RecurrenceIntervalUnit.MONTHS,
                recurrenceAnchorTimestamp = anchorMillis,
                nextRecurrenceTriggerAt = firstTriggerMillis
            ),
            tagIds = emptyList()
        )

        val result = repository.processDueRecurringExpenses(nowMillis = firstTriggerMillis, zoneId = utc)

        assertEquals(1, result.settledTransactions.size)
        assertEquals(0, result.pendingTransactions.size)
        assertEquals(0, result.insufficientBalanceAlerts.size)
        assertEquals("Cloud Hosting", result.settledTransactions.single().name)
        assertEquals(-1998.0, accountDao.getAccountBalanceDirect(creditId), 0.001)
    }

    @Test
    fun processDueRecurringExpenses_disabledRule_neverRuns() = runBlocking {
        val bankId = accountDao.insertAccount(
            AccountEntity(name = "Savings", type = AccountType.BANK, initialBalance = 5000.0)
        )
        val anchorMillis = ZonedDateTime.of(2026, 12, 1, 12, 0, 0, 0, utc)
            .toInstant().toEpochMilli()
        val firstTriggerMillis = RecurringExpenseCalculator.computeOccurrenceTriggerMillis(
            anchorMillis = anchorMillis,
            occurrenceIndex = 1,
            intervalValue = 1,
            intervalUnit = RecurrenceIntervalUnit.DAYS,
            zoneId = utc
        )

        val ruleId = repository.saveTransactionWithTags(
            TransactionEntity(
                accountId = bankId,
                amount = 100.0,
                type = TransactionType.EXPENSE,
                timestamp = anchorMillis,
                name = "Coffee",
                status = TransactionStatus.SETTLED,
                isRecurring = false,
                recurrenceIntervalValue = null,
                recurrenceIntervalUnit = null,
                recurrenceAnchorTimestamp = null,
                nextRecurrenceTriggerAt = null
            ),
            tagIds = emptyList()
        )

        val result = repository.processDueRecurringExpenses(nowMillis = firstTriggerMillis + 10_000L, zoneId = utc)
        assertTrue(result.settledTransactions.isEmpty())
        assertTrue(result.pendingTransactions.isEmpty())
        assertNull(transactionDao.getTransactionByIdDirect(ruleId)?.nextRecurrenceTriggerAt)
    }

    @Test
    fun processDueRecurringExpenses_catchUpBatch_settlesWhileFundsLastThenRecordsPending() = runBlocking {
        val bankId = accountDao.insertAccount(
            AccountEntity(name = "Debit Card", type = AccountType.BANK, initialBalance = 700.0)
        )
        val anchorMillis = ZonedDateTime.of(2026, 12, 1, 16, 0, 0, 0, utc)
            .toInstant().toEpochMilli()
        val trigger1 = RecurringExpenseCalculator.computeOccurrenceTriggerMillis(
            anchorMillis = anchorMillis,
            occurrenceIndex = 1,
            intervalValue = 1,
            intervalUnit = RecurrenceIntervalUnit.DAYS,
            zoneId = utc
        )
        val trigger2 = RecurringExpenseCalculator.computeOccurrenceTriggerMillis(
            anchorMillis = anchorMillis,
            occurrenceIndex = 2,
            intervalValue = 1,
            intervalUnit = RecurrenceIntervalUnit.DAYS,
            zoneId = utc
        )

        repository.saveTransactionWithTags(
            TransactionEntity(
                accountId = bankId,
                amount = 300.0,
                type = TransactionType.EXPENSE,
                timestamp = anchorMillis,
                name = "Meal Plan",
                status = TransactionStatus.SETTLED,
                isRecurring = true,
                recurrenceIntervalValue = 1,
                recurrenceIntervalUnit = RecurrenceIntervalUnit.DAYS,
                recurrenceAnchorTimestamp = anchorMillis,
                nextRecurrenceTriggerAt = trigger1
            ),
            tagIds = emptyList()
        )
        // Initial 700 - 300 original rule = 400 available:
        // trigger1 needs 300 -> settles (100 left); trigger2 needs 300 -> recorded as PENDING + alert
        val result = repository.processDueRecurringExpenses(nowMillis = trigger2 + 1_000L, zoneId = utc)

        assertEquals(1, result.settledTransactions.size)
        assertEquals(1, result.pendingTransactions.size)
        assertEquals(1, result.insufficientBalanceAlerts.size)
        assertEquals(trigger1, result.settledTransactions.single().timestamp)
        assertEquals(trigger2, result.pendingTransactions.single().timestamp)
        assertEquals(100.0, accountDao.getAccountBalanceDirect(bankId), 0.001)
    }

    private class FakeMoneyStore {
        val accounts = MutableStateFlow<List<AccountEntity>>(emptyList())
        val transactions = MutableStateFlow<List<TransactionEntity>>(emptyList())
        val tagRefs = mutableListOf<TransactionTagCrossRef>()
        var nextAccountId = 1L
        var nextTxId = 1L
    }

    private class FakeAccountDao(private val store: FakeMoneyStore) : AccountDao {
        override suspend fun insertAccount(account: AccountEntity): Long {
            val id = if (account.id == 0L) store.nextAccountId++ else account.id
            val entity = account.copy(id = id)
            store.accounts.value = store.accounts.value.filterNot { it.id == id } + entity
            return id
        }

        override suspend fun insertAccounts(accounts: List<AccountEntity>) {
            accounts.forEach { insertAccount(it) }
        }

        override suspend fun updateAccount(account: AccountEntity) {
            insertAccount(account)
        }

        override suspend fun deleteAccount(account: AccountEntity) {
            deleteAccountById(account.id)
        }

        override suspend fun deleteAccountById(accountId: Long) {
            store.accounts.value = store.accounts.value.filterNot { it.id == accountId }
            store.transactions.value = store.transactions.value.filterNot { it.accountId == accountId }
        }

        override fun getAllAccountsFlow(): Flow<List<AccountEntity>> = store.accounts
        override suspend fun getAllAccountsList(): List<AccountEntity> = store.accounts.value
        override fun getIncludedAccountsFlow(): Flow<List<AccountEntity>> =
            store.accounts.map { list -> list.filter { it.isIncludedInTotal } }
        override fun getFavoriteAccountsFlow(): Flow<List<AccountEntity>> =
            store.accounts.map { list -> list.filter { it.isFavorite } }
        override fun getAccountByIdFlow(id: Long): Flow<AccountEntity?> =
            store.accounts.map { list -> list.firstOrNull { it.id == id } }
        override suspend fun getAccountByIdDirect(id: Long): AccountEntity? =
            store.accounts.value.firstOrNull { it.id == id }
        override suspend fun getAccountsCount(): Int = store.accounts.value.size
        override fun getTransactionCountForAccountFlow(accountId: Long): Flow<Int> =
            store.transactions.map { list -> list.count { it.accountId == accountId || it.toAccountId == accountId } }
        override suspend fun clearAllFavorites() {}
        override suspend fun setFavorite(accountId: Long, isFavorite: Boolean) {}
        override suspend fun reassignSourceTransactions(oldAccountId: Long, targetAccountId: Long) {}
        override suspend fun reassignDestinationTransactions(oldAccountId: Long, targetAccountId: Long) {}
        override suspend fun deleteSelfTransfersForAccount(targetAccountId: Long) {}
        override fun getAccountBalanceFlow(accountId: Long): Flow<Double> =
            store.transactions.map { computeAccountBalance(accountId) }
        override suspend fun getAccountBalanceDirect(accountId: Long): Double = computeAccountBalance(accountId)
        override fun getTotalActiveBalanceFlow(): Flow<Double> = store.accounts.map { 0.0 }
        override suspend fun getTotalActiveBalanceDirect(): Double = 0.0

        private fun computeAccountBalance(accountId: Long): Double {
            val account = store.accounts.value.firstOrNull { it.id == accountId } ?: return 0.0
            val delta = store.transactions.value
                .filter { it.status == TransactionStatus.SETTLED }
                .sumOf { tx ->
                    when {
                        tx.type == TransactionType.INCOME && tx.accountId == accountId -> tx.amount
                        tx.type == TransactionType.EXPENSE && tx.accountId == accountId -> -tx.amount
                        tx.type == TransactionType.TRANSFER && tx.accountId == accountId && tx.toAccountId != accountId -> -tx.amount
                        tx.type == TransactionType.TRANSFER && tx.toAccountId == accountId && tx.accountId != accountId -> tx.amount
                        else -> 0.0
                    }
                }
            return account.initialBalance + delta
        }
    }

    private class FakeTransactionDao(private val store: FakeMoneyStore) : TransactionDao {
        override suspend fun insertTransaction(transaction: TransactionEntity): Long {
            val id = if (transaction.id == 0L) store.nextTxId++ else transaction.id
            val entity = transaction.copy(id = id)
            store.transactions.value = store.transactions.value.filterNot { it.id == id } + entity
            return id
        }

        override suspend fun insertTransactions(transactions: List<TransactionEntity>) {
            transactions.forEach { insertTransaction(it) }
        }

        override suspend fun updateTransaction(transaction: TransactionEntity) {
            store.transactions.value = store.transactions.value.map { if (it.id == transaction.id) transaction else it }
        }

        override suspend fun deleteTransaction(transaction: TransactionEntity) = deleteTransactionById(transaction.id)
        override suspend fun deleteTransactionById(transactionId: Long) {
            store.transactions.value = store.transactions.value.filterNot { it.id == transactionId }
        }

        override fun getAllTransactionsFlow(): Flow<List<TransactionEntity>> = store.transactions
        override suspend fun getAllTransactionsList(): List<TransactionEntity> = store.transactions.value
        override fun getTransactionByIdFlow(id: Long): Flow<TransactionEntity?> =
            store.transactions.map { list -> list.firstOrNull { it.id == id } }
        override suspend fun getTransactionByIdDirect(id: Long): TransactionEntity? =
            store.transactions.value.firstOrNull { it.id == id }
        override fun getTransactionsBetween(startEpoch: Long, endEpoch: Long): Flow<List<TransactionEntity>> =
            store.transactions.map { list -> list.filter { it.timestamp in startEpoch..endEpoch } }
        override suspend fun getTransactionsBetweenList(startEpoch: Long, endEpoch: Long): List<TransactionEntity> =
            store.transactions.value.filter { it.timestamp in startEpoch..endEpoch }
        override fun getTransactionsForAccount(accountId: Long): Flow<List<TransactionEntity>> =
            store.transactions.map { list -> list.filter { it.accountId == accountId || it.toAccountId == accountId } }
        override fun getTransactionsForAccountBetween(accountId: Long, startEpoch: Long, endEpoch: Long): Flow<List<TransactionEntity>> =
            store.transactions.map { emptyList() }
        override fun getTransactionsByTypeBetween(type: TransactionType, startEpoch: Long, endEpoch: Long): Flow<List<TransactionEntity>> =
            store.transactions.map { emptyList() }
        override fun getTransactionsByStatus(status: TransactionStatus): Flow<List<TransactionEntity>> =
            store.transactions.map { list -> list.filter { it.status == status } }
        override fun getTotalIncomeBetween(startEpoch: Long, endEpoch: Long): Flow<Double> = store.transactions.map { 0.0 }
        override fun getTotalExpenseBetween(startEpoch: Long, endEpoch: Long): Flow<Double> = store.transactions.map { 0.0 }
        override fun getBudgetedExpenseBetween(startEpoch: Long, endEpoch: Long): Flow<Double> = store.transactions.map { 0.0 }

        override suspend fun getDueRecurringExpenses(nowMillis: Long): List<TransactionEntity> {
            return store.transactions.value
                .filter {
                    it.isRecurring &&
                        it.type == TransactionType.EXPENSE &&
                        it.nextRecurrenceTriggerAt != null &&
                        it.nextRecurrenceTriggerAt <= nowMillis
                }
                .sortedWith(compareBy({ it.nextRecurrenceTriggerAt }, { it.id }))
        }

        override suspend fun getActiveRecurringExpenses(): List<TransactionEntity> {
            return store.transactions.value.filter {
                it.isRecurring && it.type == TransactionType.EXPENSE && it.nextRecurrenceTriggerAt != null
            }
        }

        override suspend fun getRecurringTransactionIdsForAccount(accountId: Long): List<Long> {
            return store.transactions.value
                .filter { it.accountId == accountId && it.isRecurring && it.type == TransactionType.EXPENSE && it.nextRecurrenceTriggerAt != null }
                .map { it.id }
        }
    }

    private class FakeTagDao(private val store: FakeMoneyStore) : TagDao {
        override fun getAllTagsFlow(): Flow<List<TagEntity>> = MutableStateFlow(emptyList())
        override suspend fun getTagByName(name: String): TagEntity? = null
        override suspend fun insertTag(tag: TagEntity): Long = 1L
        override suspend fun deleteTag(tag: TagEntity) {}
        override suspend fun insertCrossRefs(crossRefs: List<TransactionTagCrossRef>) {
            store.tagRefs.addAll(crossRefs)
        }
        override suspend fun clearTagsForTransaction(transactionId: Long) {
            store.tagRefs.removeAll { it.transactionId == transactionId }
        }
        override suspend fun getTagIdsForTransaction(transactionId: Long): List<Long> =
            store.tagRefs.filter { it.transactionId == transactionId }.map { it.tagId }
    }

    private class FakeCategoryDao : CategoryDao {
        override fun getAllCategoriesFlow(): Flow<List<CategoryEntity>> = MutableStateFlow(emptyList())
        override suspend fun getAllCategoriesDirect(): List<CategoryEntity> = emptyList()
        override fun getCategoryById(id: Long): Flow<CategoryEntity?> = MutableStateFlow(null)
        override suspend fun getCategoryByIdDirect(id: Long): CategoryEntity? = null
        override suspend fun getCategoryByName(name: String): CategoryEntity? = null
        override suspend fun insertCategory(category: CategoryEntity): Long = 1L
        override suspend fun insertCategories(categories: List<CategoryEntity>) {}
        override suspend fun updateCategory(category: CategoryEntity) {}
        override suspend fun deleteCategory(category: CategoryEntity) {}
        override suspend fun getCategoriesCount(): Int = 1
    }

    private class FakeOverviewCardConfigDao : OverviewCardConfigDao {
        override fun getAllConfigsFlow(): Flow<List<OverviewCardConfigEntity>> = MutableStateFlow(emptyList())
        override suspend fun getAllConfigsDirect(): List<OverviewCardConfigEntity> = emptyList()
        override suspend fun insertAll(configs: List<OverviewCardConfigEntity>) {}
        override suspend fun insertIgnore(configs: List<OverviewCardConfigEntity>) {}
        override suspend fun upsert(config: OverviewCardConfigEntity) {}
        override suspend fun getCount(): Int = 1
        override suspend fun updateVisibility(cardKey: String, isVisible: Boolean) {}
        override suspend fun deleteAll() {}
    }

    private class FakeBudgetDao : BudgetDao {
        override fun getAllBudgetsFlow(): Flow<List<BudgetEntity>> = MutableStateFlow(emptyList())
        override fun getBudgetByIdFlow(id: Long): Flow<BudgetEntity?> = MutableStateFlow(null)
        override suspend fun getBudgetById(id: Long): BudgetEntity? = null
        override suspend fun insertBudget(budget: BudgetEntity): Long = 1L
        override suspend fun updateBudget(budget: BudgetEntity) {}
        override suspend fun deleteBudget(budget: BudgetEntity) {}
        override suspend fun deleteBudgetById(budgetId: Long) {}
    }

    private class FakeDebtDao : DebtDao {
        override fun getAllDebtsFlow(): Flow<List<DebtLoanEntity>> = MutableStateFlow(emptyList())
        override fun getDebtByIdFlow(id: Long): Flow<DebtLoanEntity?> = MutableStateFlow(null)
        override suspend fun getDebtById(id: Long): DebtLoanEntity? = null
        override suspend fun insertDebt(debt: DebtLoanEntity): Long = 1L
        override suspend fun updateDebt(debt: DebtLoanEntity) {}
        override suspend fun deleteDebt(debt: DebtLoanEntity) {}
        override suspend fun deleteDebtById(debtId: Long) {}
    }
}
