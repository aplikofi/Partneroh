package com.personalvault.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.personalvault.data.local.entity.SortPreferencesEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SortPreferencesDao {

    @Query("SELECT * FROM sort_preferences WHERE id = 1 LIMIT 1")
    fun getPreferencesStream(): Flow<SortPreferencesEntity?>

    @Query("SELECT * FROM sort_preferences WHERE id = 1 LIMIT 1")
    suspend fun getPreferencesDirect(): SortPreferencesEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdatePreferences(entity: SortPreferencesEntity)
}

