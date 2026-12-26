package com.personalvault.data.alarm.scheduler

import com.personalvault.data.local.alarm.AlarmRepository
import com.personalvault.domain.alarm.model.Alarm
import kotlinx.coroutines.flow.Flow

/**
 * Coordinates Room persistence with [AlarmScheduler] so creating, updating, toggling, or
 * deleting an alarm automatically keeps [android.app.AlarmManager] in sync.
 */
class AlarmCoordinator(
    private val alarmRepository: AlarmRepository,
    private val alarmScheduler: AlarmScheduler
) {

    fun observeAllAlarms(): Flow<List<Alarm>> = alarmRepository.observeAllAlarms()

    suspend fun getAlarmById(id: Long): Alarm? = alarmRepository.getAlarmById(id)

    suspend fun saveAlarm(alarm: Alarm): Long {
        val savedId = alarmRepository.upsertAlarm(alarm)
        val persisted = alarm.copy(id = savedId)
        if (persisted.isEnabled) {
            alarmScheduler.scheduleAlarm(persisted)
        } else {
            alarmScheduler.cancelAlarm(savedId)
        }
        return savedId
    }

    suspend fun setAlarmEnabled(id: Long, enabled: Boolean) {
        alarmRepository.setAlarmEnabled(id, enabled)
        if (enabled) {
            alarmRepository.getAlarmById(id)?.let { alarmScheduler.scheduleAlarm(it) }
        } else {
            alarmScheduler.cancelAlarm(id)
        }
    }

    suspend fun deleteAlarm(id: Long) {
        alarmScheduler.cancelAlarm(id)
        alarmRepository.deleteAlarmById(id)
    }
}

