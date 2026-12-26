package com.personalvault.data.local.alarm

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.personalvault.domain.alarm.model.Alarm
import com.personalvault.domain.alarm.model.ChallengeDifficulty
import com.personalvault.domain.alarm.model.ChallengeType

/**
 * Room entity storing an alarm row in the `alarms` table.
 * Mapped 1-to-1 with [Alarm], persisting [challengeType] and [challengeDifficulty] as enum names.
 */
@Entity(tableName = "alarms")
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val hour: Int,
    val minute: Int,
    val daysOfWeekMask: Int = 0,
    val label: String = "",
    val isEnabled: Boolean = true,
    val ringtoneUri: String? = null,
    val vibrate: Boolean = true,
    val challengeType: String = ChallengeType.MATH.name,
    val challengeDifficulty: String = ChallengeDifficulty.MEDIUM.name,
    val challengeCount: Int = 2,
    val wakeUpCheckDelayMinutes: Int = 5,
    val wakeUpCheckTimeoutSeconds: Int = 60,
    val linkedHabitId: Long? = null
)

/**
 * Maps this [AlarmEntity] to its pure-Kotlin [Alarm] domain model.
 */
fun AlarmEntity.toDomain(): Alarm = Alarm(
    id = id,
    hour = hour,
    minute = minute,
    daysOfWeekMask = daysOfWeekMask,
    label = label,
    isEnabled = isEnabled,
    ringtoneUri = ringtoneUri,
    vibrate = vibrate,
    challengeType = runCatching { ChallengeType.valueOf(challengeType) }
        .getOrDefault(ChallengeType.MATH),
    challengeDifficulty = runCatching { ChallengeDifficulty.valueOf(challengeDifficulty) }
        .getOrDefault(ChallengeDifficulty.MEDIUM),
    challengeCount = challengeCount.coerceIn(1, 5),
    wakeUpCheckDelayMinutes = wakeUpCheckDelayMinutes.coerceAtLeast(0),
    wakeUpCheckTimeoutSeconds = wakeUpCheckTimeoutSeconds.coerceAtLeast(1),
    linkedHabitId = linkedHabitId
)

/**
 * Maps this [Alarm] domain model to a Room [AlarmEntity].
 */
fun Alarm.toEntity(): AlarmEntity = AlarmEntity(
    id = id,
    hour = hour,
    minute = minute,
    daysOfWeekMask = daysOfWeekMask,
    label = label,
    isEnabled = isEnabled,
    ringtoneUri = ringtoneUri,
    vibrate = vibrate,
    challengeType = challengeType.name,
    challengeDifficulty = challengeDifficulty.name,
    challengeCount = challengeCount,
    wakeUpCheckDelayMinutes = wakeUpCheckDelayMinutes,
    wakeUpCheckTimeoutSeconds = wakeUpCheckTimeoutSeconds,
    linkedHabitId = linkedHabitId
)

