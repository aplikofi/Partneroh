package com.personalvault.domain.pomodoro

import com.personalvault.data.local.pomodoro.OfflinePomodoroRepository
import com.personalvault.data.local.pomodoro.PomodoroDao
import com.personalvault.data.local.pomodoro.PomodoroTimerEntity
import com.personalvault.domain.pomodoro.model.PomodoroTimer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class PomodoroRepositoryTest {

    private class FakePomodoroDao : PomodoroDao {
        private val timers = mutableListOf<PomodoroTimerEntity>()
        private val flow = MutableStateFlow<List<PomodoroTimerEntity>>(emptyList())

        private fun updateFlow() {
            flow.value = timers.toList()
        }

        override fun observeAllTimers(): Flow<List<PomodoroTimerEntity>> = flow

        override suspend fun getAllTimers(): List<PomodoroTimerEntity> = timers.toList()

        override suspend fun getTimerById(id: Long): PomodoroTimerEntity? = timers.firstOrNull { it.id == id }

        override suspend fun upsertTimer(timer: PomodoroTimerEntity): Long {
            val existingIndex = timers.indexOfFirst { it.id == timer.id }
            val idToUse = if (timer.id == 0L) (timers.size + 1).toLong() else timer.id
            val entityToSave = timer.copy(id = idToUse)
            if (existingIndex >= 0) {
                timers[existingIndex] = entityToSave
            } else {
                timers.add(entityToSave)
            }
            updateFlow()
            return idToUse
        }

        override suspend fun insertAll(timers: List<PomodoroTimerEntity>) {
            this.timers.addAll(timers)
            updateFlow()
        }

        override suspend fun getTimerCount(): Int = timers.size

        override suspend fun deleteTimerById(id: Long) {
            timers.removeAll { it.id == id }
            updateFlow()
        }
    }

    private lateinit var fakeDao: FakePomodoroDao
    private lateinit var repository: OfflinePomodoroRepository

    @Before
    fun setUp() {
        fakeDao = FakePomodoroDao()
        repository = OfflinePomodoroRepository(fakeDao)
    }

    @Test
    fun ensureDefaultTimers_seedsThreeTimersWhenEmpty() = runBlocking {
        assertEquals(0, fakeDao.getTimerCount())

        repository.ensureDefaultTimers()

        assertEquals(3, fakeDao.getTimerCount())
        val seeded = repository.getAllTimers()
        assertEquals("Focus • 25m", seeded[0].name)
        assertEquals(25 * 60, seeded[0].durationSeconds)
        assertEquals("Short Break • 5m", seeded[1].name)
        assertEquals(5 * 60, seeded[1].durationSeconds)
        assertEquals("Deep Work • 50m", seeded[2].name)
        assertEquals(50 * 60, seeded[2].durationSeconds)
    }

    @Test
    fun observeAllTimers_triggersSeedingIfEmpty() = runBlocking {
        val timers = repository.observeAllTimers().first()
        assertEquals(3, timers.size)
        assertEquals("Focus • 25m", timers[0].name)
    }

    @Test
    fun upsert_and_deleteTimer() = runBlocking {
        repository.ensureDefaultTimers()
        val customTimer = PomodoroTimer(
            name = "Sprint 15m",
            durationSeconds = 15 * 60,
            vibrate = true
        )
        val insertedId = repository.upsertTimer(customTimer)
        val loaded = repository.getTimerById(insertedId)
        assertNotNull(loaded)
        assertEquals("Sprint 15m", loaded?.name)

        repository.deleteTimer(insertedId)
        assertNull(repository.getTimerById(insertedId))
    }
}

