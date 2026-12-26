package com.personalvault.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.personalvault.data.local.entity.HabitLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitLogDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateLog(log: HabitLogEntity)

    @Query("DELETE FROM habit_logs WHERE habitId = :habitId AND dateTimestamp = :dateTimestamp")
    suspend fun deleteLogForDate(habitId: Long, dateTimestamp: Long)

    @Query("SELECT * FROM habit_logs WHERE dateTimestamp = :dateTimestamp")
    fun getLogsForDate(dateTimestamp: Long): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs WHERE dateTimestamp BETWEEN :startDate AND :endDate ORDER BY dateTimestamp ASC")
    fun getLogsForDateRange(startDate: Long, endDate: Long): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs WHERE dateTimestamp BETWEEN :startMillis AND :endMillis ORDER BY dateTimestamp ASC")
    fun getLogsBetween(startMillis: Long, endMillis: Long): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs WHERE habitId = :habitId AND dateTimestamp BETWEEN :startMillis AND :endMillis ORDER BY dateTimestamp ASC")
    fun getLogsForHabitBetween(habitId: Long, startMillis: Long, endMillis: Long): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs WHERE habitId = :habitId ORDER BY dateTimestamp DESC")
    fun getLogsForHabit(habitId: Long): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs WHERE habitId = :habitId ORDER BY dateTimestamp DESC")
    suspend fun getLogsForHabitList(habitId: Long): List<HabitLogEntity>

    @Query("SELECT * FROM habit_logs WHERE habitId = :habitId AND dateTimestamp = :dateTimestamp LIMIT 1")
    suspend fun getLogForHabitAndDate(habitId: Long, dateTimestamp: Long): HabitLogEntity?

    @Query("SELECT * FROM habit_logs")
    fun getAllLogs(): Flow<List<HabitLogEntity>>
}
