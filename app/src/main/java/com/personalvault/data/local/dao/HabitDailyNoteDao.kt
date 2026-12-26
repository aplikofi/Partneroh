package com.personalvault.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.personalvault.data.local.entity.HabitDailyNoteEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitDailyNoteDao {

    @Query("SELECT * FROM habit_daily_notes WHERE habitId = :habitId AND dateMillis = :dateMillis LIMIT 1")
    fun getNoteForDateStream(habitId: Long, dateMillis: Long): Flow<HabitDailyNoteEntity?>

    @Query("SELECT * FROM habit_daily_notes WHERE habitId = :habitId AND dateMillis = :dateMillis LIMIT 1")
    suspend fun getNoteForDate(habitId: Long, dateMillis: Long): HabitDailyNoteEntity?

    @Query("SELECT * FROM habit_daily_notes WHERE habitId = :habitId ORDER BY dateMillis DESC")
    fun getAllNotesForHabitStream(habitId: Long): Flow<List<HabitDailyNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateNote(note: HabitDailyNoteEntity): Long

    @Query("DELETE FROM habit_daily_notes WHERE habitId = :habitId AND dateMillis = :dateMillis")
    suspend fun deleteNoteForDate(habitId: Long, dateMillis: Long)

    @Query("DELETE FROM habit_daily_notes WHERE habitId = :habitId")
    suspend fun deleteAllNotesForHabit(habitId: Long)
}

