package com.personalvault.data.local.pomodoro

import com.personalvault.domain.pomodoro.model.PomodoroTimer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Repository interface for Pomodoro countdown timer presets.
 */
interface PomodoroRepository {
    fun observeAllTimers(): Flow<List<PomodoroTimer>>
    suspend fun getAllTimers(): List<PomodoroTimer>
    suspend fun getTimerById(id: Long): PomodoroTimer?
    suspend fun upsertTimer(timer: PomodoroTimer): Long
    suspend fun deleteTimer(id: Long)
    suspend fun ensureDefaultTimers()
}

/**
 * Room-backed implementation of [PomodoroRepository].
 */
class OfflinePomodoroRepository(
    private val pomodoroDao: PomodoroDao
) : PomodoroRepository {

    private val seedMutex = Mutex()

    override fun observeAllTimers(): Flow<List<PomodoroTimer>> =
        pomodoroDao.observeAllTimers()
            .onStart { ensureDefaultTimers() }
            .map { entities -> entities.map { it.toDomain() } }

    override suspend fun getAllTimers(): List<PomodoroTimer> {
        ensureDefaultTimers()
        return pomodoroDao.getAllTimers().map { it.toDomain() }
    }

    override suspend fun getTimerById(id: Long): PomodoroTimer? =
        pomodoroDao.getTimerById(id)?.toDomain()

    override suspend fun upsertTimer(timer: PomodoroTimer): Long {
        val insertedId = pomodoroDao.upsertTimer(timer.toEntity())
        return if (insertedId == -1L) timer.id else insertedId
    }

    override suspend fun deleteTimer(id: Long) {
        pomodoroDao.deleteTimerById(id)
    }

    override suspend fun ensureDefaultTimers() = seedMutex.withLock {
        if (pomodoroDao.getTimerCount() == 0) {
            pomodoroDao.insertAll(DEFAULT_TIMERS.map { it.toEntity() })
        }
    }

    companion object {
        val DEFAULT_TIMERS = listOf(
            PomodoroTimer(
                name = "Focus • 25m",
                durationSeconds = 25 * 60,
                vibrate = true,
                sortOrder = 0
            ),
            PomodoroTimer(
                name = "Short Break • 5m",
                durationSeconds = 5 * 60,
                vibrate = true,
                sortOrder = 1
            ),
            PomodoroTimer(
                name = "Deep Work • 50m",
                durationSeconds = 50 * 60,
                vibrate = true,
                sortOrder = 2
            )
        )
    }
}

