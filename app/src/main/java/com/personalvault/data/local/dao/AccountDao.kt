package com.personalvault.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.personalvault.data.local.entity.AccountEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccount(account: AccountEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccounts(accounts: List<AccountEntity>)

    @Update
    suspend fun updateAccount(account: AccountEntity)

    @Delete
    suspend fun deleteAccount(account: AccountEntity)

    @Query("DELETE FROM accounts WHERE id = :accountId")
    suspend fun deleteAccountById(accountId: Long)

    @Query("SELECT * FROM accounts ORDER BY displayOrder ASC, id ASC")
    fun getAllAccountsFlow(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts ORDER BY displayOrder ASC, id ASC")
    suspend fun getAllAccountsList(): List<AccountEntity>

    @Query("SELECT * FROM accounts WHERE isIncludedInTotal = 1 ORDER BY displayOrder ASC, id ASC")
    fun getIncludedAccountsFlow(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts WHERE isFavorite = 1 ORDER BY displayOrder ASC, id ASC")
    fun getFavoriteAccountsFlow(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts WHERE id = :id LIMIT 1")
    fun getAccountByIdFlow(id: Long): Flow<AccountEntity?>

    @Query("SELECT * FROM accounts WHERE id = :id LIMIT 1")
    suspend fun getAccountByIdDirect(id: Long): AccountEntity?

    @Query("SELECT COUNT(*) FROM accounts")
    suspend fun getAccountsCount(): Int

    @Query("SELECT COUNT(*) FROM transactions WHERE accountId = :accountId OR toAccountId = :accountId")
    fun getTransactionCountForAccountFlow(accountId: Long): Flow<Int>

    @Query("UPDATE accounts SET isFavorite = 0")
    suspend fun clearAllFavorites()

    @Query("UPDATE accounts SET isFavorite = :isFavorite WHERE id = :accountId")
    suspend fun setFavorite(accountId: Long, isFavorite: Boolean)

    @Transaction
    suspend fun setDefaultAccount(accountId: Long) {
        clearAllFavorites()
        setFavorite(accountId, true)
    }

    @Query("UPDATE transactions SET accountId = :targetAccountId WHERE accountId = :oldAccountId")
    suspend fun reassignSourceTransactions(oldAccountId: Long, targetAccountId: Long)

    @Query("UPDATE transactions SET toAccountId = :targetAccountId WHERE toAccountId = :oldAccountId")
    suspend fun reassignDestinationTransactions(oldAccountId: Long, targetAccountId: Long)

    @Query("DELETE FROM transactions WHERE type = 'TRANSFER' AND accountId = :targetAccountId AND toAccountId = :targetAccountId")
    suspend fun deleteSelfTransfersForAccount(targetAccountId: Long)

    @Transaction
    suspend fun reassignAndDeleteAccount(accountId: Long, targetAccountId: Long) {
        reassignSourceTransactions(accountId, targetAccountId)
        reassignDestinationTransactions(accountId, targetAccountId)
        deleteSelfTransfersForAccount(targetAccountId)
        deleteAccountById(accountId)
    }

    /**
     * Reactive single-account settled balance:
     * initialBalance + settled incomes - settled expenses - outgoing transfers + incoming transfers.
     */
    @Query(
        """
        SELECT COALESCE(
            (SELECT initialBalance FROM accounts WHERE id = :accountId), 0.0
        ) + COALESCE(
            (SELECT SUM(
                CASE
                    WHEN type = 'INCOME' AND accountId = :accountId THEN amount
                    WHEN type = 'EXPENSE' AND accountId = :accountId THEN -amount
                    WHEN type = 'TRANSFER' AND accountId = :accountId AND (toAccountId IS NULL OR toAccountId != :accountId) THEN -amount
                    WHEN type = 'TRANSFER' AND toAccountId = :accountId AND accountId != :accountId THEN amount
                    ELSE 0.0
                END
            ) FROM transactions WHERE status = 'SETTLED' AND (accountId = :accountId OR toAccountId = :accountId)),
            0.0
        )
        """
    )
    fun getAccountBalanceFlow(accountId: Long): Flow<Double>

    @Query(
        """
        SELECT COALESCE(
            (SELECT initialBalance FROM accounts WHERE id = :accountId), 0.0
        ) + COALESCE(
            (SELECT SUM(
                CASE
                    WHEN type = 'INCOME' AND accountId = :accountId THEN amount
                    WHEN type = 'EXPENSE' AND accountId = :accountId THEN -amount
                    WHEN type = 'TRANSFER' AND accountId = :accountId AND (toAccountId IS NULL OR toAccountId != :accountId) THEN -amount
                    WHEN type = 'TRANSFER' AND toAccountId = :accountId AND accountId != :accountId THEN amount
                    ELSE 0.0
                END
            ) FROM transactions WHERE status = 'SETTLED' AND (accountId = :accountId OR toAccountId = :accountId)),
            0.0
        )
        """
    )
    suspend fun getAccountBalanceDirect(accountId: Long): Double

    /**
     * Reactive active total balance across all accounts with isIncludedInTotal = 1.
     */
    @Query(
        """
        SELECT COALESCE(
            (SELECT SUM(initialBalance) FROM accounts WHERE isIncludedInTotal = 1), 0.0
        ) + COALESCE(
            (SELECT SUM(
                CASE
                    WHEN t.type = 'INCOME' AND a.isIncludedInTotal = 1 THEN t.amount
                    WHEN t.type = 'EXPENSE' AND a.isIncludedInTotal = 1 THEN -t.amount
                    WHEN t.type = 'TRANSFER' THEN
                        (CASE WHEN a.isIncludedInTotal = 1 THEN -t.amount ELSE 0.0 END) +
                        (CASE WHEN dest.isIncludedInTotal = 1 THEN t.amount ELSE 0.0 END)
                    ELSE 0.0
                END
            )
            FROM transactions t
            LEFT JOIN accounts a ON t.accountId = a.id
            LEFT JOIN accounts dest ON t.toAccountId = dest.id
            WHERE t.status = 'SETTLED'),
            0.0
        )
        """
    )
    fun getTotalActiveBalanceFlow(): Flow<Double>

    @Query(
        """
        SELECT COALESCE(
            (SELECT SUM(initialBalance) FROM accounts WHERE isIncludedInTotal = 1), 0.0
        ) + COALESCE(
            (SELECT SUM(
                CASE
                    WHEN t.type = 'INCOME' AND a.isIncludedInTotal = 1 THEN t.amount
                    WHEN t.type = 'EXPENSE' AND a.isIncludedInTotal = 1 THEN -t.amount
                    WHEN t.type = 'TRANSFER' THEN
                        (CASE WHEN a.isIncludedInTotal = 1 THEN -t.amount ELSE 0.0 END) +
                        (CASE WHEN dest.isIncludedInTotal = 1 THEN t.amount ELSE 0.0 END)
                    ELSE 0.0
                END
            )
            FROM transactions t
            LEFT JOIN accounts a ON t.accountId = a.id
            LEFT JOIN accounts dest ON t.toAccountId = dest.id
            WHERE t.status = 'SETTLED'),
            0.0
        )
        """
    )
    suspend fun getTotalActiveBalanceDirect(): Double
}

