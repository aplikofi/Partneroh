package com.personalvault.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.personalvault.data.local.entity.TransactionEntity
import com.personalvault.data.local.model.TransactionStatus
import com.personalvault.data.local.model.TransactionType
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: TransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactions(transactions: List<TransactionEntity>)

    @Update
    suspend fun updateTransaction(transaction: TransactionEntity)

    @Delete
    suspend fun deleteTransaction(transaction: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id = :transactionId")
    suspend fun deleteTransactionById(transactionId: Long)

    @Query("SELECT * FROM transactions ORDER BY timestamp DESC, id DESC")
    fun getAllTransactionsFlow(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY timestamp DESC, id DESC")
    suspend fun getAllTransactionsList(): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    fun getTransactionByIdFlow(id: Long): Flow<TransactionEntity?>

    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    suspend fun getTransactionByIdDirect(id: Long): TransactionEntity?

    @Query("SELECT * FROM transactions WHERE timestamp BETWEEN :startEpoch AND :endEpoch ORDER BY timestamp DESC, id DESC")
    fun getTransactionsBetween(startEpoch: Long, endEpoch: Long): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE timestamp BETWEEN :startEpoch AND :endEpoch ORDER BY timestamp ASC, id ASC")
    suspend fun getTransactionsBetweenList(startEpoch: Long, endEpoch: Long): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE accountId = :accountId OR toAccountId = :accountId ORDER BY timestamp DESC, id DESC")
    fun getTransactionsForAccount(accountId: Long): Flow<List<TransactionEntity>>

    @Query(
        """
        SELECT * FROM transactions
        WHERE (accountId = :accountId OR toAccountId = :accountId)
          AND timestamp BETWEEN :startEpoch AND :endEpoch
        ORDER BY timestamp DESC, id DESC
        """
    )
    fun getTransactionsForAccountBetween(
        accountId: Long,
        startEpoch: Long,
        endEpoch: Long
    ): Flow<List<TransactionEntity>>

    @Query(
        """
        SELECT * FROM transactions
        WHERE type = :type AND timestamp BETWEEN :startEpoch AND :endEpoch
        ORDER BY timestamp DESC, id DESC
        """
    )
    fun getTransactionsByTypeBetween(
        type: TransactionType,
        startEpoch: Long,
        endEpoch: Long
    ): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE status = :status ORDER BY timestamp DESC, id DESC")
    fun getTransactionsByStatus(status: TransactionStatus): Flow<List<TransactionEntity>>

    @Query(
        """
        SELECT COALESCE(SUM(t.amount), 0.0) FROM transactions t
        INNER JOIN accounts a ON t.accountId = a.id
        WHERE t.type = 'INCOME' AND t.status = 'SETTLED'
          AND a.isIncludedInTotal = 1
          AND t.timestamp BETWEEN :startEpoch AND :endEpoch
        """
    )
    fun getTotalIncomeBetween(startEpoch: Long, endEpoch: Long): Flow<Double>

    @Query(
        """
        SELECT COALESCE(SUM(t.amount), 0.0) FROM transactions t
        INNER JOIN accounts a ON t.accountId = a.id
        WHERE t.type = 'EXPENSE' AND t.status = 'SETTLED'
          AND a.isIncludedInTotal = 1
          AND t.timestamp BETWEEN :startEpoch AND :endEpoch
        """
    )
    fun getTotalExpenseBetween(startEpoch: Long, endEpoch: Long): Flow<Double>

    @Query(
        """
        SELECT COALESCE(SUM(t.amount), 0.0) FROM transactions t
        INNER JOIN accounts a ON t.accountId = a.id
        WHERE t.type = 'EXPENSE' AND t.status = 'SETTLED' AND t.isExcludedFromBudget = 0
          AND a.isIncludedInTotal = 1
          AND t.timestamp BETWEEN :startEpoch AND :endEpoch
        """
    )
    fun getBudgetedExpenseBetween(startEpoch: Long, endEpoch: Long): Flow<Double>

    @Query(
        """
        SELECT * FROM transactions
        WHERE isRecurring = 1
          AND type = 'EXPENSE'
          AND nextRecurrenceTriggerAt IS NOT NULL
          AND nextRecurrenceTriggerAt <= :nowMillis
        ORDER BY nextRecurrenceTriggerAt ASC, id ASC
        """
    )
    suspend fun getDueRecurringExpenses(nowMillis: Long): List<TransactionEntity>

    @Query(
        """
        SELECT * FROM transactions
        WHERE isRecurring = 1
          AND type = 'EXPENSE'
          AND nextRecurrenceTriggerAt IS NOT NULL
        ORDER BY nextRecurrenceTriggerAt ASC, id ASC
        """
    )
    suspend fun getActiveRecurringExpenses(): List<TransactionEntity>

    @Query(
        """
        SELECT id FROM transactions
        WHERE accountId = :accountId
          AND isRecurring = 1
          AND type = 'EXPENSE'
          AND nextRecurrenceTriggerAt IS NOT NULL
        """
    )
    suspend fun getRecurringTransactionIdsForAccount(accountId: Long): List<Long>
}

