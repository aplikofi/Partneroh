package com.personalvault.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.personalvault.data.local.AppMetadataEntity
import com.personalvault.data.local.alarm.AlarmEntity
import com.personalvault.data.local.entity.AccountEntity
import com.personalvault.data.local.entity.BudgetEntity
import com.personalvault.data.local.entity.CategoryEntity
import com.personalvault.data.local.entity.DebtLoanEntity
import com.personalvault.data.local.entity.HabitDailyNoteEntity
import com.personalvault.data.local.entity.HabitEntity
import com.personalvault.data.local.entity.HabitLogEntity
import com.personalvault.data.local.entity.OverviewCardConfigEntity
import com.personalvault.data.local.entity.SortPreferencesEntity
import com.personalvault.data.local.entity.TagEntity
import com.personalvault.data.local.entity.TaskEntity
import com.personalvault.data.local.entity.TransactionEntity
import com.personalvault.data.local.entity.TransactionTagCrossRef
import com.personalvault.data.local.pomodoro.PomodoroTimerEntity

@Dao
interface VaultBackupDao {

    // --- Queries ---
    @Query("SELECT * FROM categories")
    suspend fun getAllCategories(): List<CategoryEntity>

    @Query("SELECT * FROM habits")
    suspend fun getAllHabits(): List<HabitEntity>

    @Query("SELECT * FROM habit_logs")
    suspend fun getAllHabitLogs(): List<HabitLogEntity>

    @Query("SELECT * FROM habit_daily_notes")
    suspend fun getAllHabitDailyNotes(): List<HabitDailyNoteEntity>

    @Query("SELECT * FROM tasks")
    suspend fun getAllTasks(): List<TaskEntity>

    @Query("SELECT * FROM sort_preferences")
    suspend fun getAllSortPreferences(): List<SortPreferencesEntity>

    @Query("SELECT * FROM accounts")
    suspend fun getAllAccounts(): List<AccountEntity>

    @Query("SELECT * FROM transactions")
    suspend fun getAllTransactions(): List<TransactionEntity>

    @Query("SELECT * FROM tags")
    suspend fun getAllTags(): List<TagEntity>

    @Query("SELECT * FROM transaction_tags")
    suspend fun getAllTransactionTagCrossRefs(): List<TransactionTagCrossRef>

    @Query("SELECT * FROM budgets")
    suspend fun getAllBudgets(): List<BudgetEntity>

    @Query("SELECT * FROM debts_loans")
    suspend fun getAllDebts(): List<DebtLoanEntity>

    @Query("SELECT * FROM overview_card_configs")
    suspend fun getAllOverviewCardConfigs(): List<OverviewCardConfigEntity>

    @Query("SELECT * FROM app_metadata")
    suspend fun getAllAppMetadata(): List<AppMetadataEntity>

    @Query("SELECT * FROM alarms")
    suspend fun getAllAlarms(): List<AlarmEntity>

    @Query("SELECT * FROM pomodoro_timers")
    suspend fun getAllPomodoroTimers(): List<PomodoroTimerEntity>

    // --- Inserts ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategories(items: List<CategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabits(items: List<HabitEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabitLogs(items: List<HabitLogEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabitDailyNotes(items: List<HabitDailyNoteEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTasks(items: List<TaskEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSortPreferences(items: List<SortPreferencesEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccounts(items: List<AccountEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactions(items: List<TransactionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTags(items: List<TagEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactionTagCrossRefs(items: List<TransactionTagCrossRef>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBudgets(items: List<BudgetEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDebts(items: List<DebtLoanEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOverviewCardConfigs(items: List<OverviewCardConfigEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAppMetadata(items: List<AppMetadataEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlarms(items: List<AlarmEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPomodoroTimers(items: List<PomodoroTimerEntity>)

    // --- Deletes ---
    @Query("DELETE FROM transaction_tags")
    suspend fun deleteAllTransactionTags()

    @Query("DELETE FROM transactions")
    suspend fun deleteAllTransactions()

    @Query("DELETE FROM budgets")
    suspend fun deleteAllBudgets()

    @Query("DELETE FROM debts_loans")
    suspend fun deleteAllDebts()

    @Query("DELETE FROM tags")
    suspend fun deleteAllTags()

    @Query("DELETE FROM accounts")
    suspend fun deleteAllAccounts()

    @Query("DELETE FROM overview_card_configs")
    suspend fun deleteAllOverviewCardConfigs()

    @Query("DELETE FROM habit_logs")
    suspend fun deleteAllHabitLogs()

    @Query("DELETE FROM habit_daily_notes")
    suspend fun deleteAllHabitDailyNotes()

    @Query("DELETE FROM habits")
    suspend fun deleteAllHabits()

    @Query("DELETE FROM tasks")
    suspend fun deleteAllTasks()

    @Query("DELETE FROM sort_preferences")
    suspend fun deleteAllSortPreferences()

    @Query("DELETE FROM categories")
    suspend fun deleteAllCategories()

    @Query("DELETE FROM app_metadata")
    suspend fun deleteAllAppMetadata()

    @Query("DELETE FROM alarms")
    suspend fun deleteAllAlarms()

    @Query("DELETE FROM pomodoro_timers")
    suspend fun deleteAllPomodoroTimers()
}

