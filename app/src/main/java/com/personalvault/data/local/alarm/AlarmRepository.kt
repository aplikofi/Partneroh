package com.personalvault.data.local.alarm

import com.personalvault.domain.alarm.model.Alarm
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Offline-first repository exposing [Alarm] domain models backed by Room.
 */
interface AlarmRepository {
    fun observeAllAlarms(): Flow<List<Alarm>>
    suspend fun getEnabledAlarms(): List<Alarm>
    suspend fun getAlarmById(id: Long): Alarm?
    suspend fun upsertAlarm(alarm: Alarm): Long
    suspend fun setAlarmEnabled(id: Long, enabled: Boolean)
    suspend fun deleteAlarmById(id: Long)
}

/**
 * Room-backed implementation of [AlarmRepository] mapping between [AlarmEntity] and [Alarm].
 */
class OfflineAlarmRepository(
    private val alarmDao: AlarmDao
) : AlarmRepository {

    override fun observeAllAlarms(): Flow<List<Alarm>> =
        alarmDao.observeAllAlarms().map { entities ->
            entities.map { it.toDomain() }
        }

    override suspend fun getEnabledAlarms(): List<Alarm> =
        alarmDao.getEnabledAlarms().map { it.toDomain() }

    override suspend fun getAlarmById(id: Long): Alarm? =
        alarmDao.getAlarmById(id)?.toDomain()

    override suspend fun upsertAlarm(alarm: Alarm): Long {
        val insertedRowId = alarmDao.upsertAlarm(alarm.toEntity())
        return if (insertedRowId == -1L) alarm.id else insertedRowId
    }

    override suspend fun setAlarmEnabled(id: Long, enabled: Boolean) {
        alarmDao.setAlarmEnabled(id, enabled)
    }

    override suspend fun deleteAlarmById(id: Long) {
        alarmDao.deleteAlarmById(id)
    }
}

