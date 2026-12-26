package com.personalvault.data.preferences

import android.content.Context
import android.content.SharedPreferences
import com.personalvault.data.local.model.StopwatchGoalType
import com.personalvault.domain.habit.HabitSession
import com.personalvault.domain.habit.HabitSessionMode
import com.personalvault.domain.habit.HabitSessionStatus
import com.personalvault.domain.habit.SessionOwnerType
import org.json.JSONArray
import org.json.JSONObject

/**
 * Synchronous disk persistence for active Habit & Task timer/stopwatch sessions.
 * Uses [SharedPreferences] JSON storage so running anchors survive process termination,
 * Doze sleep, and device reboots.
 */
class HabitSessionStore(context: Context) {

    private val prefs: SharedPreferences = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    @Synchronized
    fun loadSessions(): Map<String, HabitSession> {
        val raw = prefs.getString(KEY_SESSIONS_JSON, null) ?: return emptyMap()
        return deserializeSessions(raw)
    }

    @Synchronized
    fun saveSessions(sessions: Map<String, HabitSession>) {
        val json = serializeSessions(sessions.values.toList())
        // Use commit() so state is guaranteed durable before process termination or alarm arming
        prefs.edit().putString(KEY_SESSIONS_JSON, json).commit()
    }

    companion object {
        private const val PREFS_NAME = "personal_vault_habit_sessions"
        private const val KEY_SESSIONS_JSON = "active_sessions_json"

        internal fun serializeSessions(sessions: List<HabitSession>): String {
            val array = JSONArray()
            for (s in sessions) {
                array.put(
                    JSONObject().apply {
                        put("sessionKey", s.sessionKey)
                        put("ownerType", s.ownerType.name)
                        put("ownerId", s.ownerId)
                        put("title", s.title)
                        put("mode", s.mode.name)
                        put("status", s.status.name)
                        if (s.stopwatchGoalType != null) {
                            put("stopwatchGoalType", s.stopwatchGoalType.name)
                        }
                        put("totalDurationSeconds", s.totalDurationSeconds)
                        put("accumulatedSessionSeconds", s.accumulatedSessionSeconds)
                        put("baselineLoggedValue", s.baselineLoggedValue)
                        put("sessionCount", s.sessionCount)
                        put("targetDateMillis", s.targetDateMillis)
                        put("startElapsedRealtimeMs", s.startElapsedRealtimeMs)
                        put("targetEndElapsedRealtimeMs", s.targetEndElapsedRealtimeMs)
                        put("startWallClockMs", s.startWallClockMs)
                        put("targetEndWallClockMs", s.targetEndWallClockMs)
                        put("bootCount", s.bootCount)
                        put("isCredited", s.isCredited)
                    }
                )
            }
            return array.toString()
        }

        internal fun deserializeSessions(raw: String): Map<String, HabitSession> {
            val map = linkedMapOf<String, HabitSession>()
            if (raw.isBlank()) return map
            try {
                val array = JSONArray(raw)
                for (i in 0 until array.length()) {
                    val o = array.optJSONObject(i) ?: continue
                    val ownerType = runCatching {
                        SessionOwnerType.valueOf(o.optString("ownerType", SessionOwnerType.HABIT.name))
                    }.getOrDefault(SessionOwnerType.HABIT)
                    val ownerId = o.optLong("ownerId", 0L)
                    if (ownerId <= 0L) continue
                    val sessionKey = o.optString("sessionKey", "").ifBlank {
                        HabitSession.keyFor(ownerType, ownerId)
                    }
                    val mode = runCatching {
                        HabitSessionMode.valueOf(o.optString("mode", HabitSessionMode.TIMER.name))
                    }.getOrDefault(HabitSessionMode.TIMER)
                    val status = runCatching {
                        HabitSessionStatus.valueOf(o.optString("status", HabitSessionStatus.IDLE.name))
                    }.getOrDefault(HabitSessionStatus.IDLE)
                    val swGoal = o.optString("stopwatchGoalType", "").takeIf { it.isNotBlank() && it != "null" }?.let {
                        runCatching { StopwatchGoalType.valueOf(it) }.getOrNull()
                    }
                    map[sessionKey] = HabitSession(
                        sessionKey = sessionKey,
                        ownerType = ownerType,
                        ownerId = ownerId,
                        title = o.optString("title", "Focus"),
                        mode = mode,
                        status = status,
                        stopwatchGoalType = swGoal,
                        totalDurationSeconds = o.optInt("totalDurationSeconds", 0),
                        accumulatedSessionSeconds = o.optLong("accumulatedSessionSeconds", 0L),
                        baselineLoggedValue = o.optDouble("baselineLoggedValue", 0.0),
                        sessionCount = o.optInt("sessionCount", 1),
                        targetDateMillis = o.optLong("targetDateMillis", 0L),
                        startElapsedRealtimeMs = o.optLong("startElapsedRealtimeMs", 0L),
                        targetEndElapsedRealtimeMs = o.optLong("targetEndElapsedRealtimeMs", 0L),
                        startWallClockMs = o.optLong("startWallClockMs", 0L),
                        targetEndWallClockMs = o.optLong("targetEndWallClockMs", 0L),
                        bootCount = o.optInt("bootCount", -1),
                        isCredited = o.optBoolean("isCredited", false)
                    )
                }
            } catch (_: Exception) {
                // Ignore corrupt persisted blob safely
            }
            return map
        }
    }
}
