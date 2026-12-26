package com.personalvault.data.local.pomodoro

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/**
 * Room DAO for querying and mutating [PomodoroTimerEntity] rows.
 */
@Dao
interface PomodoroDao {

    @Query("SELECT * FROM pomodoro_timers ORDER BY sortOrder ASC, id ASC")
    fun observeAllTimers(): Flow<List<PomodoroTimerEntity>>

    @Query("SELECT * FROM pomodoro_timers ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllTimers(): List<PomodoroTimerEntity>

    @Query("SELECT * FROM pomodoro_timers WHERE id = :id LIMIT 1")
    suspend fun getTimerById(id: Long): PomodoroTimerEntity?

    @Upsert
    suspend fun upsertTimer(timer: PomodoroTimerEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(timers: List<PomodoroTimerEntity>)

    @Query("SELECT COUNT(*) FROM pomodoro_timers")
    suspend fun getTimerCount(): Int

    @Query("DELETE FROM pomodoro_timers WHERE id = :id")
    suspend fun deleteTimerById(id: Long)
}

