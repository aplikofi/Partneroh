package com.personalvault.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.personalvault.data.local.entity.OverviewCardConfigEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface OverviewCardConfigDao {

    @Query("SELECT * FROM overview_card_configs ORDER BY sortOrder ASC")
    fun getAllConfigsFlow(): Flow<List<OverviewCardConfigEntity>>

    @Query("SELECT * FROM overview_card_configs ORDER BY sortOrder ASC")
    suspend fun getAllConfigsDirect(): List<OverviewCardConfigEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(configs: List<OverviewCardConfigEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(configs: List<OverviewCardConfigEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(config: OverviewCardConfigEntity)

    @Query("SELECT COUNT(*) FROM overview_card_configs")
    suspend fun getCount(): Int

    @Query("UPDATE overview_card_configs SET isVisible = :isVisible WHERE cardKey = :cardKey")
    suspend fun updateVisibility(cardKey: String, isVisible: Boolean)

    @Query("DELETE FROM overview_card_configs")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceAll(configs: List<OverviewCardConfigEntity>) {
        deleteAll()
        insertAll(configs)
    }
}

