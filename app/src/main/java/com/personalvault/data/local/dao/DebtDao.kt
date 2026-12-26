package com.personalvault.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.personalvault.data.local.entity.DebtLoanEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DebtDao {

    @Query("SELECT * FROM debts_loans ORDER BY isSettled ASC, createdAt DESC, id DESC")
    fun getAllDebtsFlow(): Flow<List<DebtLoanEntity>>

    @Query("SELECT * FROM debts_loans WHERE id = :id")
    fun getDebtByIdFlow(id: Long): Flow<DebtLoanEntity?>

    @Query("SELECT * FROM debts_loans WHERE id = :id")
    suspend fun getDebtById(id: Long): DebtLoanEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDebt(debt: DebtLoanEntity): Long

    @Update
    suspend fun updateDebt(debt: DebtLoanEntity)

    @Delete
    suspend fun deleteDebt(debt: DebtLoanEntity)

    @Query("DELETE FROM debts_loans WHERE id = :debtId")
    suspend fun deleteDebtById(debtId: Long)
}

