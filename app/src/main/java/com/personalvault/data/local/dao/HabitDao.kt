package com.personalvault.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.personalvault.data.local.entity.HabitEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabit(habit: HabitEntity): Long

    @Update
    suspend fun updateHabit(habit: HabitEntity)

    @Delete
    suspend fun deleteHabit(habit: HabitEntity)

    @Query("SELECT * FROM habits WHERE isPeriodicTask = :isPeriodic AND isArchived = :isArchived ORDER BY priority DESC, createdAt DESC")
    fun getHabitsFlow(isPeriodic: Boolean, isArchived: Boolean = false): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits WHERE isPeriodicTask = 0 ORDER BY priority DESC, createdAt DESC")
    fun getAllHabitsFlow(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits ORDER BY priority DESC, createdAt DESC")
    fun getAllHabitsIncludingPeriodicFlow(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits WHERE id = :id LIMIT 1")
    fun getHabitById(id: Long): Flow<HabitEntity?>

    @Query("SELECT * FROM habits WHERE id = :id LIMIT 1")
    suspend fun getHabitByIdDirect(id: Long): HabitEntity?

    @Query("SELECT * FROM habits WHERE reminderEnabled = 1 AND isArchived = 0")
    suspend fun getHabitsWithReminders(): List<HabitEntity>

    @Query("UPDATE habits SET isArchived = :archived WHERE id = :habitId")
    suspend fun setHabitArchived(habitId: Long, archived: Boolean)

    @Query("UPDATE habits SET description = :description WHERE id = :habitId")
    suspend fun updateDescription(habitId: Long, description: String?)

    @Query("SELECT COUNT(*) FROM habits WHERE category = :categoryName")
    suspend fun getHabitCountForCategory(categoryName: String): Int

    @Query("SELECT COUNT(*) FROM habits WHERE category = :categoryName")
    fun getHabitCountForCategoryFlow(categoryName: String): Flow<Int>

    @Query("UPDATE habits SET category = :newCategory WHERE category = :oldCategory")
    suspend fun reassignHabitsCategory(oldCategory: String, newCategory: String)
}
