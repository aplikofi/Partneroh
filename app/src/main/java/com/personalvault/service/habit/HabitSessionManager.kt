package com.personalvault.service.habit

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.personalvault.data.local.model.StopwatchGoalType
import com.personalvault.data.preferences.HabitSessionStore
import com.personalvault.data.repository.HabitRepository
import com.personalvault.data.repository.TaskRepository
import com.personalvault.domain.habit.HabitSession
import com.personalvault.domain.habit.HabitSessionMode
import com.personalvault.domain.habit.HabitSessionStatus
import com.personalvault.domain.habit.SessionOwnerType
import com.personalvault.receiver.HabitTimerReceiver
import com.personalvault.ui.util.DateUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Central coordinator for persistent background Habit & Task timer and stopwatch sessions.
 *
 * All timing anchors are persisted synchronously via [HabitSessionStore], exact countdown alarms
 * are delegated to Android's [AlarmManager], and live background notifications run inside
 * [HabitSessionService].
 */
class HabitSessionManager(
    context: Context,
    private val sessionStore: HabitSessionStore,
    private val habitRepository: HabitRepository,
    private val taskRepository: TaskRepository
) {
    private val appContext = context.applicationContext
    private val stateLock = Any()
    private val creditMutex = Mutex()

    private val _sessions = MutableStateFlow<Map<String, HabitSession>>(
        sessionStore.loadSessions()
    )
    val sessions: StateFlow<Map<String, HabitSession>> = _sessions.asStateFlow()

    fun getSession(ownerType: SessionOwnerType, ownerId: Long): HabitSession? =
        _sessions.value[HabitSession.keyFor(ownerType, ownerId)]

    fun currentBootCount(): Int = readSystemBootCount(appContext)

    fun startTimer(
        ownerType: SessionOwnerType,
        ownerId: Long,
        title: String,
        durationSeconds: Int,
        baselineLoggedMinutes: Double,
        targetDateMillis: Long
    ): HabitSession {
        val safeDuration = durationSeconds.coerceAtLeast(1)
        val nowElapsed = SystemClock.elapsedRealtime()
        val nowWall = System.currentTimeMillis()
        val boot = currentBootCount()
        val key = HabitSession.keyFor(ownerType, ownerId)

        val session = HabitSession(
            sessionKey = key,
            ownerType = ownerType,
            ownerId = ownerId,
            title = title,
            mode = HabitSessionMode.TIMER,
            status = HabitSessionStatus.RUNNING,
            totalDurationSeconds = safeDuration,
            accumulatedSessionSeconds = 0L,
            baselineLoggedValue = baselineLoggedMinutes.coerceAtLeast(0.0),
            sessionCount = 1,
            targetDateMillis = targetDateMillis,
            startElapsedRealtimeMs = nowElapsed,
            targetEndElapsedRealtimeMs = nowElapsed + safeDuration * 1000L,
            startWallClockMs = nowWall,
            targetEndWallClockMs = nowWall + safeDuration * 1000L,
            bootCount = boot,
            isCredited = false
        )

        synchronized(stateLock) {
            val next = _sessions.value.toMutableMap().apply { put(key, session) }
            persistAndEmitLocked(next)
        }

        scheduleTimerAlarm(key, session.targetEndElapsedRealtimeMs)
        syncForegroundService()
        return session
    }

    fun startStopwatch(
        ownerType: SessionOwnerType,
        ownerId: Long,
        title: String,
        stopwatchGoalType: StopwatchGoalType?,
        baselineLoggedValue: Double,
        initialSessionCount: Int,
        targetDateMillis: Long
    ): HabitSession {
        val nowElapsed = SystemClock.elapsedRealtime()
        val nowWall = System.currentTimeMillis()
        val boot = currentBootCount()
        val key = HabitSession.keyFor(ownerType, ownerId)

        val session = synchronized(stateLock) {
            val existing = _sessions.value[key]
            val updated = if (existing != null && existing.mode == HabitSessionMode.STOPWATCH && existing.isPaused) {
                existing.copy(
                    title = title,
                    status = HabitSessionStatus.RUNNING,
                    startElapsedRealtimeMs = nowElapsed,
                    startWallClockMs = nowWall,
                    bootCount = boot
                )
            } else {
                HabitSession(
                    sessionKey = key,
                    ownerType = ownerType,
                    ownerId = ownerId,
                    title = title,
                    mode = HabitSessionMode.STOPWATCH,
                    status = HabitSessionStatus.RUNNING,
                    stopwatchGoalType = stopwatchGoalType,
                    totalDurationSeconds = 0,
                    accumulatedSessionSeconds = 0L,
                    baselineLoggedValue = if (stopwatchGoalType == StopwatchGoalType.SESSION_GOAL) {
                        0.0
                    } else {
                        baselineLoggedValue.coerceAtLeast(0.0)
                    },
                    sessionCount = initialSessionCount.coerceAtLeast(1),
                    targetDateMillis = targetDateMillis,
                    startElapsedRealtimeMs = nowElapsed,
                    targetEndElapsedRealtimeMs = 0L,
                    startWallClockMs = nowWall,
                    targetEndWallClockMs = 0L,
                    bootCount = boot,
                    isCredited = false
                )
            }
            val next = _sessions.value.toMutableMap().apply { put(key, updated) }
            persistAndEmitLocked(next)
            updated
        }

        syncForegroundService()
        return session
    }

    fun pause(sessionKey: String) {
        val nowElapsed = SystemClock.elapsedRealtime()
        val nowWall = System.currentTimeMillis()
        val boot = currentBootCount()

        var changed = false
        synchronized(stateLock) {
            val existing = _sessions.value[sessionKey] ?: return
            if (existing.status != HabitSessionStatus.RUNNING) return

            val elapsed = existing.computeSessionElapsedSeconds(nowElapsed, nowWall, boot)
            val paused = existing.copy(
                status = HabitSessionStatus.PAUSED,
                accumulatedSessionSeconds = elapsed,
                startElapsedRealtimeMs = 0L,
                targetEndElapsedRealtimeMs = 0L,
                startWallClockMs = 0L,
                targetEndWallClockMs = 0L,
                bootCount = boot
            )
            val next = _sessions.value.toMutableMap().apply { put(sessionKey, paused) }
            persistAndEmitLocked(next)
            changed = true
        }

        if (changed) {
            cancelTimerAlarm(sessionKey)
            syncForegroundService()
        }
    }

    fun resume(sessionKey: String) {
        val nowElapsed = SystemClock.elapsedRealtime()
        val nowWall = System.currentTimeMillis()
        val boot = currentBootCount()

        var resumedTimerTargetElapsed: Long? = null
        synchronized(stateLock) {
            val existing = _sessions.value[sessionKey] ?: return
            if (existing.status != HabitSessionStatus.PAUSED) return

            val updated = if (existing.mode == HabitSessionMode.TIMER) {
                val remainingSecs = (existing.totalDurationSeconds.toLong() - existing.accumulatedSessionSeconds)
                    .coerceAtLeast(0L)
                if (remainingSecs <= 0L) return
                val targetElapsed = nowElapsed + remainingSecs * 1000L
                val targetWall = nowWall + remainingSecs * 1000L
                resumedTimerTargetElapsed = targetElapsed
                existing.copy(
                    status = HabitSessionStatus.RUNNING,
                    startElapsedRealtimeMs = nowElapsed,
                    targetEndElapsedRealtimeMs = targetElapsed,
                    startWallClockMs = nowWall,
                    targetEndWallClockMs = targetWall,
                    bootCount = boot
                )
            } else {
                existing.copy(
                    status = HabitSessionStatus.RUNNING,
                    startElapsedRealtimeMs = nowElapsed,
                    startWallClockMs = nowWall,
                    bootCount = boot
                )
            }
            val next = _sessions.value.toMutableMap().apply { put(sessionKey, updated) }
            persistAndEmitLocked(next)
        }

        resumedTimerTargetElapsed?.let { scheduleTimerAlarm(sessionKey, it) }
        syncForegroundService()
    }

    fun addTimerSeconds(sessionKey: String, extraSeconds: Int) {
        if (extraSeconds <= 0) return
        val nowElapsed = SystemClock.elapsedRealtime()
        val nowWall = System.currentTimeMillis()
        val boot = currentBootCount()

        var alarmToSchedule: Long? = null
        var dismissedRinging = false
        synchronized(stateLock) {
            val existing = _sessions.value[sessionKey] ?: return
            if (existing.mode != HabitSessionMode.TIMER) return

            val updated = when (existing.status) {
                HabitSessionStatus.RUNNING -> {
                    val currentElapsed = existing.computeSessionElapsedSeconds(nowElapsed, nowWall, boot)
                    val remaining = existing.computeRemainingSeconds(nowElapsed, nowWall, boot)
                    val newRemaining = remaining + extraSeconds
                    val newTargetElapsed = nowElapsed + newRemaining * 1000L
                    val newTargetWall = nowWall + newRemaining * 1000L
                    alarmToSchedule = newTargetElapsed
                    existing.copy(
                        totalDurationSeconds = existing.totalDurationSeconds + extraSeconds,
                        accumulatedSessionSeconds = currentElapsed,
                        startElapsedRealtimeMs = nowElapsed,
                        targetEndElapsedRealtimeMs = newTargetElapsed,
                        startWallClockMs = nowWall,
                        targetEndWallClockMs = newTargetWall,
                        bootCount = boot
                    )
                }
                HabitSessionStatus.PAUSED -> {
                    existing.copy(
                        totalDurationSeconds = existing.totalDurationSeconds + extraSeconds
                    )
                }
                HabitSessionStatus.RINGING,
                HabitSessionStatus.COMPLETED -> {
                    dismissedRinging = true
                    val targetElapsed = nowElapsed + extraSeconds * 1000L
                    val targetWall = nowWall + extraSeconds * 1000L
                    alarmToSchedule = targetElapsed
                    existing.copy(
                        status = HabitSessionStatus.RUNNING,
                        totalDurationSeconds = extraSeconds,
                        accumulatedSessionSeconds = 0L,
                        startElapsedRealtimeMs = nowElapsed,
                        targetEndElapsedRealtimeMs = targetElapsed,
                        startWallClockMs = nowWall,
                        targetEndWallClockMs = targetWall,
                        bootCount = boot,
                        isCredited = false
                    )
                }
                HabitSessionStatus.IDLE -> return
            }

            val next = _sessions.value.toMutableMap().apply { put(sessionKey, updated) }
            persistAndEmitLocked(next)
        }

        if (dismissedRinging) {
            HabitSessionService.stopAlarmAudioAndNotification(appContext, sessionKey)
        }
        alarmToSchedule?.let { scheduleTimerAlarm(sessionKey, it) }
        syncForegroundService()
    }

    fun incrementLap(
        ownerType: SessionOwnerType,
        ownerId: Long,
        title: String,
        stopwatchGoalType: StopwatchGoalType?,
        currentBaselineCount: Int,
        targetDateMillis: Long
    ) {
        val key = HabitSession.keyFor(ownerType, ownerId)
        synchronized(stateLock) {
            val existing = _sessions.value[key]
            val updated = if (existing != null) {
                existing.copy(sessionCount = existing.sessionCount + 1)
            } else {
                HabitSession(
                    sessionKey = key,
                    ownerType = ownerType,
                    ownerId = ownerId,
                    title = title,
                    mode = HabitSessionMode.STOPWATCH,
                    status = HabitSessionStatus.PAUSED,
                    stopwatchGoalType = stopwatchGoalType,
                    sessionCount = (currentBaselineCount + 1).coerceAtLeast(1),
                    targetDateMillis = targetDateMillis,
                    bootCount = currentBootCount()
                )
            }
            val next = _sessions.value.toMutableMap().apply { put(key, updated) }
            persistAndEmitLocked(next)
        }
        syncForegroundService()
    }

    fun reset(sessionKey: String) {
        cancelTimerAlarm(sessionKey)
        synchronized(stateLock) {
            if (!_sessions.value.containsKey(sessionKey)) return
            val next = _sessions.value.toMutableMap().apply { remove(sessionKey) }
            persistAndEmitLocked(next)
        }
        HabitSessionService.stopAlarmAudioAndNotification(appContext, sessionKey)
        syncForegroundService()
    }

    /**
     * Saves the active session's current elapsed time / lap count to Room and removes the session.
     * Returns the saved numeric value (minutes for TIMER, seconds or sessionCount for STOPWATCH).
     */
    suspend fun saveAndStop(sessionKey: String): Double? {
        val nowElapsed = SystemClock.elapsedRealtime()
        val nowWall = System.currentTimeMillis()
        val boot = currentBootCount()

        val snapshot = synchronized(stateLock) {
            val existing = _sessions.value[sessionKey] ?: return null
            cancelTimerAlarm(sessionKey)
            val next = _sessions.value.toMutableMap().apply { remove(sessionKey) }
            persistAndEmitLocked(next)
            existing
        }

        HabitSessionService.stopAlarmAudioAndNotification(appContext, sessionKey)
        syncForegroundService()

        val sessionElapsedSecs = snapshot.computeSessionElapsedSeconds(nowElapsed, nowWall, boot)
        val dateTimestamp = snapshot.targetDateMillis.takeIf { it > 0L }
            ?: DateUtils.getTodayStartOfDayMillis()

        val savedValue = when (snapshot.mode) {
            HabitSessionMode.TIMER -> {
                if (!snapshot.isCredited && sessionElapsedSecs > 0L) {
                    creditDurationInternal(
                        ownerType = snapshot.ownerType,
                        ownerId = snapshot.ownerId,
                        durationSeconds = sessionElapsedSecs.toInt(),
                        dateTimestamp = dateTimestamp
                    )
                }
                snapshot.baselineLoggedValue + (sessionElapsedSecs / 60.0)
            }
            HabitSessionMode.STOPWATCH -> {
                if (snapshot.stopwatchGoalType == StopwatchGoalType.SESSION_GOAL) {
                    val finalCount = snapshot.sessionCount.toDouble()
                    saveAbsoluteValueInternal(
                        ownerType = snapshot.ownerType,
                        ownerId = snapshot.ownerId,
                        value = finalCount,
                        dateTimestamp = dateTimestamp
                    )
                    finalCount
                } else {
                    val totalSecs = snapshot.baselineLoggedValue + sessionElapsedSecs.toDouble()
                    saveAbsoluteValueInternal(
                        ownerType = snapshot.ownerType,
                        ownerId = snapshot.ownerId,
                        value = totalSecs,
                        dateTimestamp = dateTimestamp
                    )
                    totalSecs
                }
            }
        }
        return savedValue
    }

    /**
     * Called when a countdown [HabitSessionMode.TIMER] reaches 00:00 (either from [HabitTimerReceiver]
     * or background reconciliation). Credits the session to Room atomically and transitions to RINGING.
     */
    suspend fun markTimerExpiredAndCredit(sessionKey: String): HabitSession? = creditMutex.withLock {
        val current = synchronized(stateLock) { _sessions.value[sessionKey] } ?: return@withLock null
        if (current.mode != HabitSessionMode.TIMER) return@withLock null
        if (current.status == HabitSessionStatus.IDLE) return@withLock null

        val durationSeconds = current.totalDurationSeconds.coerceAtLeast(1)
        val dateTimestamp = current.targetDateMillis.takeIf { it > 0L }
            ?: DateUtils.getTodayStartOfDayMillis()

        if (!current.isCredited) {
            creditDurationInternal(
                ownerType = current.ownerType,
                ownerId = current.ownerId,
                durationSeconds = durationSeconds,
                dateTimestamp = dateTimestamp
            )
        }

        val ringing = current.copy(
            status = HabitSessionStatus.RINGING,
            accumulatedSessionSeconds = durationSeconds.toLong(),
            startElapsedRealtimeMs = 0L,
            targetEndElapsedRealtimeMs = 0L,
            startWallClockMs = 0L,
            targetEndWallClockMs = 0L,
            isCredited = true
        )

        synchronized(stateLock) {
            // Re-read in case user reset/saved concurrently while DB write ran
            val latest = _sessions.value[sessionKey]
            if (latest != null && latest.status != HabitSessionStatus.IDLE) {
                val next = _sessions.value.toMutableMap().apply { put(sessionKey, ringing) }
                persistAndEmitLocked(next)
            }
        }
        cancelTimerAlarm(sessionKey)
        ringing
    }

    fun dismissRinging(sessionKey: String) {
        cancelTimerAlarm(sessionKey)
        synchronized(stateLock) {
            val existing = _sessions.value[sessionKey] ?: return
            if (existing.status == HabitSessionStatus.RINGING || existing.status == HabitSessionStatus.COMPLETED) {
                val next = _sessions.value.toMutableMap().apply { remove(sessionKey) }
                persistAndEmitLocked(next)
            }
        }
        syncForegroundService()
    }

    /**
     * Reconciles persisted sessions after app launch or device reboot:
     * - Any RUNNING TIMER whose expiration already passed is credited immediately and triggers alarm.
     * - Any RUNNING TIMER still in the future gets its [AlarmManager] trigger re-armed.
     * - Starts/updates [HabitSessionService] if active sessions exist (safely guarded against Android 14
     *   background FGS restrictions on boot).
     */
    suspend fun reconcileAfterBootOrStartup(fromBootReceiver: Boolean = false) {
        val nowElapsed = SystemClock.elapsedRealtime()
        val nowWall = System.currentTimeMillis()
        val boot = currentBootCount()

        val snapshot = synchronized(stateLock) { _sessions.value.values.toList() }
        if (snapshot.isEmpty()) return

        var hasActiveToMonitor = false
        for (session in snapshot) {
            if (session.mode == HabitSessionMode.TIMER && session.status == HabitSessionStatus.RUNNING) {
                val remaining = session.computeRemainingSeconds(nowElapsed, nowWall, boot)
                if (remaining <= 0) {
                    val credited = markTimerExpiredAndCredit(session.sessionKey)
                    if (credited != null) {
                        runCatching {
                            val intent = Intent(appContext, HabitSessionService::class.java).apply {
                                action = HabitSessionService.ACTION_TIMER_EXPIRED
                                putExtra(HabitSessionService.EXTRA_SESSION_KEY, credited.sessionKey)
                            }
                            ContextCompat.startForegroundService(appContext, intent)
                        }
                    }
                } else {
                    val newTargetElapsed = nowElapsed + remaining * 1000L
                    val newTargetWall = nowWall + remaining * 1000L
                    synchronized(stateLock) {
                        val latest = _sessions.value[session.sessionKey]
                        if (latest != null && latest.isRunning) {
                            val reanchored = latest.copy(
                                startElapsedRealtimeMs = nowElapsed,
                                targetEndElapsedRealtimeMs = newTargetElapsed,
                                startWallClockMs = nowWall,
                                targetEndWallClockMs = newTargetWall,
                                bootCount = boot
                            )
                            val next = _sessions.value.toMutableMap().apply {
                                put(session.sessionKey, reanchored)
                            }
                            persistAndEmitLocked(next)
                        }
                    }
                    scheduleTimerAlarm(session.sessionKey, newTargetElapsed)
                    hasActiveToMonitor = true
                }
            } else if (session.isActiveOrRinging) {
                hasActiveToMonitor = true
            }
        }

        if (hasActiveToMonitor && !fromBootReceiver) {
            syncForegroundService()
        } else if (hasActiveToMonitor && fromBootReceiver) {
            // Re-sync anchors in case device rebooted while a stopwatch was running; FGS will
            // resume cleanly when allowed or when user opens the app.
            runCatching { syncForegroundService() }
        }
    }

    fun syncForegroundService() {
        val activeSessions = synchronized(stateLock) {
            _sessions.value.values.any { it.isActiveOrRinging }
        }
        if (activeSessions) {
            val intent = Intent(appContext, HabitSessionService::class.java).apply {
                action = HabitSessionService.ACTION_SYNC
            }
            runCatching {
                ContextCompat.startForegroundService(appContext, intent)
            }
        } else {
            val intent = Intent(appContext, HabitSessionService::class.java).apply {
                action = HabitSessionService.ACTION_STOP_IF_IDLE
            }
            runCatching {
                appContext.startService(intent)
            }
        }
    }

    private suspend fun creditDurationInternal(
        ownerType: SessionOwnerType,
        ownerId: Long,
        durationSeconds: Int,
        dateTimestamp: Long
    ) {
        when (ownerType) {
            SessionOwnerType.HABIT -> {
                habitRepository.creditTimerDurationToHabit(
                    habitId = ownerId,
                    durationSeconds = durationSeconds,
                    dateTimestamp = dateTimestamp
                )
            }
            SessionOwnerType.TASK -> {
                taskRepository.creditTimerDurationToTask(
                    taskId = ownerId,
                    durationSeconds = durationSeconds,
                    completedDateTimestamp = dateTimestamp
                )
            }
        }
    }

    private suspend fun saveAbsoluteValueInternal(
        ownerType: SessionOwnerType,
        ownerId: Long,
        value: Double,
        dateTimestamp: Long
    ) {
        when (ownerType) {
            SessionOwnerType.HABIT -> {
                habitRepository.saveLoggedHabitValue(
                    habitId = ownerId,
                    value = value,
                    dateTimestamp = dateTimestamp
                )
            }
            SessionOwnerType.TASK -> {
                taskRepository.saveLoggedTaskValue(
                    taskId = ownerId,
                    value = value,
                    completedDateTimestamp = dateTimestamp
                )
            }
        }
    }

    private fun scheduleTimerAlarm(sessionKey: String, triggerElapsedMillis: Long) {
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = buildTimerExpiredPendingIntent(sessionKey, PendingIntent.FLAG_UPDATE_CURRENT)
            ?: return

        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
        val scheduleInexact = {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.ELAPSED_REALTIME_WAKEUP,
                triggerElapsedMillis,
                pendingIntent
            )
        }
        try {
            if (!canExact) {
                scheduleInexact()
            } else {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.ELAPSED_REALTIME_WAKEUP,
                    triggerElapsedMillis,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            scheduleInexact()
        }
    }

    private fun cancelTimerAlarm(sessionKey: String) {
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = buildTimerExpiredPendingIntent(sessionKey, PendingIntent.FLAG_NO_CREATE)
            ?: return
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    private fun buildTimerExpiredPendingIntent(sessionKey: String, flags: Int): PendingIntent? {
        val intent = Intent(appContext, HabitTimerReceiver::class.java).apply {
            action = HabitTimerReceiver.ACTION_HABIT_TIMER_EXPIRED
            putExtra(HabitTimerReceiver.EXTRA_SESSION_KEY, sessionKey)
        }
        return PendingIntent.getBroadcast(
            appContext,
            alarmRequestCodeFor(sessionKey),
            intent,
            flags or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun persistAndEmitLocked(next: Map<String, HabitSession>) {
        sessionStore.saveSessions(next)
        _sessions.value = next
    }

    companion object {
        private const val REQUEST_CODE_BASE = 50_000_000
        private const val REQUEST_CODE_MODULO = 90_000

        fun alarmRequestCodeFor(sessionKey: String): Int {
            val hash = ((sessionKey.hashCode() % REQUEST_CODE_MODULO) + REQUEST_CODE_MODULO) % REQUEST_CODE_MODULO
            return REQUEST_CODE_BASE + hash
        }

        fun readSystemBootCount(context: Context): Int {
            return runCatching {
                Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, -1)
            }.getOrDefault(-1)
        }
    }
}
