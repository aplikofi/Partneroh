package com.personalvault.util

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import com.personalvault.MainActivity
import com.personalvault.data.local.entity.TaskEntity
import com.personalvault.receiver.ReminderReceiver
import com.personalvault.ui.util.DateUtils
import java.util.Calendar

object ReminderScheduler {

    private const val LEGACY_CHANNEL_ID_ALARM = "personal_vault_alarms"
    const val CHANNEL_ID_ALARM = "personal_vault_alarms_v2"
    const val CHANNEL_ID_NOTIFICATION = "personal_vault_notifications"

    private const val HABIT_REQUEST_BASE = 30_000_000
    private const val TASK_REQUEST_BASE = 40_000_000
    private const val REQUEST_STRIDE = 100
    private const val ID_MODULO = 90_000
    private const val MIN_FUTURE_LEAD_MS = 5_000L
    private const val STALE_REMINDER_AGE_MS = 15_000L
    private const val STALE_ALARM_REMINDER_AGE_MS = 120_000L

    const val OFFSET_TRIGGER = 0
    const val OFFSET_DONE = 1
    const val OFFSET_SNOOZE = 2
    const val OFFSET_CANCEL_TODAY = 3
    const val OFFSET_TOMORROW_BASE = 4
    const val OFFSET_CLOCK_SHOW = 5
    const val OFFSET_FULL_SCREEN = 6
    const val OFFSET_SWIPE_DISMISS = 7
    private const val TASK_TIME_SLOT_OFFSET = 10
    private const val MAX_TASK_TIME_SLOTS = 20

    fun getActionRequestCode(id: Long, isHabit: Boolean, typeOffset: Int): Int {
        val base = if (isHabit) HABIT_REQUEST_BASE else TASK_REQUEST_BASE
        val safeId = ((id % ID_MODULO).toInt() + ID_MODULO) % ID_MODULO
        return base + safeId * REQUEST_STRIDE + typeOffset
    }

    fun getRequestCode(id: Long, isHabit: Boolean): Int {
        return getActionRequestCode(id, isHabit, OFFSET_TRIGGER)
    }

    fun getNotificationId(id: Long, isHabit: Boolean): Int {
        return getActionRequestCode(id, isHabit, OFFSET_TRIGGER)
    }

    fun createNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val app = context.applicationContext as? com.personalvault.PersonalVaultApp
            app?.container?.notificationSoundHelper?.getActiveChannelId()

            // Remove legacy alarm channel so older installs do not play cached default alarm audio
            if (notificationManager.getNotificationChannel(LEGACY_CHANNEL_ID_ALARM) != null) {
                notificationManager.deleteNotificationChannel(LEGACY_CHANNEL_ID_ALARM)
            }

            // High-priority silent Alarm channel (audio & vibration handled solely by AlarmAudioPlayer)
            if (notificationManager.getNotificationChannel(CHANNEL_ID_ALARM) == null) {
                val alarmChannel = NotificationChannel(
                    CHANNEL_ID_ALARM,
                    "Habit & Task Alarms",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "High-priority alarms that bypass Doze and silent mode"
                    setSound(null, null)
                    enableVibration(false)
                    setBypassDnd(true)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                }
                notificationManager.createNotificationChannel(alarmChannel)
            }

            // Notification channel
            val notificationChannel = NotificationChannel(
                CHANNEL_ID_NOTIFICATION,
                "Habit & Task Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Standard habit and task notification reminders"
                enableVibration(true)
                setSound(
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
            }

            notificationManager.createNotificationChannel(notificationChannel)
        }
    }

    fun scheduleReminder(
        context: Context,
        id: Long,
        isHabit: Boolean,
        title: String,
        hour: Int,
        minute: Int,
        reminderType: String,
        sound: Boolean,
        vibration: Boolean,
        unactionedCount: Int = 0,
        specificTriggerMillis: Long? = null,
        requestCodeOverride: Int? = null
    ) {
        createNotificationChannels(context)

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        val targetMillis = if (specificTriggerMillis != null) {
            specificTriggerMillis
        } else {
            val now = Calendar.getInstance()
            val target = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= now.timeInMillis + MIN_FUTURE_LEAD_MS) {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
            }
            target.timeInMillis
        }

        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_TRIGGER_REMINDER
            putExtra(ReminderReceiver.EXTRA_ITEM_ID, id)
            putExtra(ReminderReceiver.EXTRA_IS_HABIT, isHabit)
            putExtra(ReminderReceiver.EXTRA_TITLE, title)
            putExtra(ReminderReceiver.EXTRA_HOUR, hour)
            putExtra(ReminderReceiver.EXTRA_MINUTE, minute)
            putExtra(ReminderReceiver.EXTRA_REMINDER_TYPE, reminderType)
            putExtra(ReminderReceiver.EXTRA_SOUND, sound)
            putExtra(ReminderReceiver.EXTRA_VIBRATION, vibration)
            putExtra(ReminderReceiver.EXTRA_UNACTIONED_COUNT, unactionedCount)
        }

        if (requestCodeOverride == null && specificTriggerMillis == null) {
            cancelPendingIntentByRequestCode(
                context = context,
                requestCode = getActionRequestCode(id, isHabit, OFFSET_TOMORROW_BASE)
            )
        }

        val requestCode = requestCodeOverride ?: getRequestCode(id, isHabit)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

        val scheduleInexactFallback = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    targetMillis,
                    pendingIntent
                )
            } else {
                alarmManager.set(
                    AlarmManager.RTC_WAKEUP,
                    targetMillis,
                    pendingIntent
                )
            }
        }

        try {
            if (!canExact) {
                scheduleInexactFallback()
            } else if (reminderType.equals("Alarm", ignoreCase = true)) {
                val showIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                val showPendingIntent = PendingIntent.getActivity(
                    context,
                    getActionRequestCode(id, isHabit, OFFSET_CLOCK_SHOW),
                    showIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                alarmManager.setAlarmClock(
                    AlarmManager.AlarmClockInfo(targetMillis, showPendingIntent),
                    pendingIntent
                )
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    targetMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    targetMillis,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            scheduleInexactFallback()
        }
    }

    private fun cancelPendingIntentByRequestCode(context: Context, requestCode: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_TRIGGER_REMINDER
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    /**
     * Cancels only a pending primary/snooze trigger for [id] without affecting tomorrow's scheduled
     * base reminder or multi-time task slots, and without silencing future days.
     */
    fun cancelPendingSnoozeTrigger(context: Context, id: Long, isHabit: Boolean) {
        if (id <= 0L) return
        cancelPendingIntentByRequestCode(context, getRequestCode(id, isHabit))
    }

    fun cancelTodayRepeats(context: Context, id: Long, isHabit: Boolean) {
        val requestCodesToCancel = buildList {
            add(getRequestCode(id, isHabit))
            if (!isHabit) {
                for (slot in 0 until MAX_TASK_TIME_SLOTS) {
                    add(getActionRequestCode(id, isHabit = false, typeOffset = TASK_TIME_SLOT_OFFSET + slot))
                }
            }
        }
        requestCodesToCancel.forEach { requestCode ->
            cancelPendingIntentByRequestCode(context, requestCode)
        }

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.cancel(getNotificationId(id, isHabit))
    }

    fun cancelReminder(context: Context, id: Long, isHabit: Boolean) {
        cancelTodayRepeats(context, id, isHabit)
        val tomorrowRequestCode = getActionRequestCode(id, isHabit, OFFSET_TOMORROW_BASE)
        cancelPendingIntentByRequestCode(context, tomorrowRequestCode)
    }

    fun cancelForToday(context: Context, id: Long, isHabit: Boolean) {
        markCancelledForToday(context, id, isHabit)
        cancelTodayRepeats(context, id, isHabit)
    }

    fun snoozeReminder(
        context: Context,
        id: Long,
        isHabit: Boolean,
        title: String,
        hour: Int,
        minute: Int,
        reminderType: String,
        sound: Boolean,
        vibration: Boolean,
        delayMinutes: Int = 5
    ) {
        val snoozeTrigger = System.currentTimeMillis() + delayMinutes * 60 * 1000L
        scheduleReminder(
            context = context,
            id = id,
            isHabit = isHabit,
            title = title,
            hour = hour,
            minute = minute,
            reminderType = reminderType,
            sound = sound,
            vibration = vibration,
            unactionedCount = 0,
            specificTriggerMillis = snoozeTrigger
        )
    }

    fun scheduleSmartBackoff(
        context: Context,
        id: Long,
        isHabit: Boolean,
        title: String,
        hour: Int,
        minute: Int,
        reminderType: String,
        sound: Boolean,
        vibration: Boolean,
        currentUnactionedCount: Int
    ) {
        val nextCount = currentUnactionedCount + 1
        val backoffMinutes = when (nextCount) {
            1, 2 -> 15
            3, 4 -> 30
            else -> 60
        }
        val nextTrigger = System.currentTimeMillis() + backoffMinutes * 60 * 1000L

        // Check if next trigger is before 23:00 local time today
        val cutoff = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        if (nextTrigger <= cutoff) {
            scheduleReminder(
                context = context,
                id = id,
                isHabit = isHabit,
                title = title,
                hour = hour,
                minute = minute,
                reminderType = reminderType,
                sound = sound,
                vibration = vibration,
                unactionedCount = nextCount,
                specificTriggerMillis = nextTrigger
            )
        }
    }

    fun scheduleTomorrowBaseReminder(
        context: Context,
        id: Long,
        title: String,
        hour: Int,
        minute: Int,
        reminderType: String,
        sound: Boolean,
        vibration: Boolean
    ) {
        val tomorrowTarget = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        scheduleReminder(
            context = context,
            id = id,
            isHabit = true,
            title = title,
            hour = hour,
            minute = minute,
            reminderType = reminderType,
            sound = sound,
            vibration = vibration,
            unactionedCount = 0,
            specificTriggerMillis = tomorrowTarget,
            requestCodeOverride = getActionRequestCode(id, true, OFFSET_TOMORROW_BASE)
        )
    }

    fun isCancelledForToday(context: Context, id: Long, isHabit: Boolean): Boolean {
        val prefs = context.getSharedPreferences("reminders_silenced", Context.MODE_PRIVATE)
        val key = "${if (isHabit) "habit" else "task"}_$id"
        val silencedDate = prefs.getLong(key, 0L)
        val todayStart = DateUtils.getTodayStartOfDayMillis()
        return silencedDate == todayStart
    }

    fun markCancelledForToday(context: Context, id: Long, isHabit: Boolean) {
        val prefs = context.getSharedPreferences("reminders_silenced", Context.MODE_PRIVATE)
        val key = "${if (isHabit) "habit" else "task"}_$id"
        prefs.edit().putLong(key, DateUtils.getTodayStartOfDayMillis()).apply()
    }

    fun clearCancelledForToday(context: Context, id: Long, isHabit: Boolean) {
        val prefs = context.getSharedPreferences("reminders_silenced", Context.MODE_PRIVATE)
        val key = "${if (isHabit) "habit" else "task"}_$id"
        prefs.edit().remove(key).apply()
    }

    fun isReminderNotificationId(notificationId: Int): Boolean {
        val habitEnd = HABIT_REQUEST_BASE + ID_MODULO * REQUEST_STRIDE
        val taskEnd = TASK_REQUEST_BASE + ID_MODULO * REQUEST_STRIDE
        return notificationId in HABIT_REQUEST_BASE until habitEnd ||
            notificationId in TASK_REQUEST_BASE until taskEnd
    }

    internal fun shouldCancelStaleReminderNotification(
        notificationId: Int,
        isOngoing: Boolean,
        isAlarmCategory: Boolean,
        postTimeMillis: Long,
        nowMillis: Long
    ): Boolean {
        if (!isReminderNotificationId(notificationId)) return false
        if (isOngoing) return false
        val ageMillis = nowMillis - postTimeMillis
        val minAgeMillis = if (isAlarmCategory) STALE_ALARM_REMINDER_AGE_MS else STALE_REMINDER_AGE_MS
        return ageMillis >= minAgeMillis
    }

    /**
     * Dismisses older unactioned habit/task reminder notifications before a new notification
     * arrives so ignored notifications do not resurface in the Android notification bundle.
     */
    fun cancelStaleReminderNotifications(
        context: Context,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return
        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val active = runCatching { notificationManager.activeNotifications }.getOrNull() ?: return
        active.forEach { sbn ->
            val notification = sbn.notification
            val isOngoing = (notification.flags and Notification.FLAG_ONGOING_EVENT) != 0
            val isAlarmCategory = notification.category == NotificationCompat.CATEGORY_ALARM
            if (shouldCancelStaleReminderNotification(
                    notificationId = sbn.id,
                    isOngoing = isOngoing,
                    isAlarmCategory = isAlarmCategory,
                    postTimeMillis = sbn.postTime,
                    nowMillis = nowMillis
                )
            ) {
                notificationManager.cancel(sbn.id)
            }
        }
    }

    /**
     * Schedules reminders for a task, supporting multiple reminder times in reminderTimesJson
     */
    fun scheduleTaskReminders(context: Context, task: TaskEntity) {
        if (!task.reminderEnabled) return

        val timesList = parseReminderTimesJson(task.reminderTimesJson)
        if (timesList.isNotEmpty()) {
            timesList.take(MAX_TASK_TIME_SLOTS).forEachIndexed { index, timeStr ->
                val parsed = parseTime12h(timeStr)
                if (parsed != null) {
                    val (h, m) = parsed
                    scheduleReminder(
                        context = context,
                        id = task.id,
                        isHabit = false,
                        title = task.name,
                        hour = h,
                        minute = m,
                        reminderType = task.reminderType,
                        sound = task.reminderSound,
                        vibration = task.reminderVibration,
                        requestCodeOverride = getActionRequestCode(
                            id = task.id,
                            isHabit = false,
                            typeOffset = TASK_TIME_SLOT_OFFSET + index
                        )
                    )
                }
            }
        } else if (task.reminderHour != null && task.reminderMinute != null) {
            scheduleReminder(
                context = context,
                id = task.id,
                isHabit = false,
                title = task.name,
                hour = task.reminderHour,
                minute = task.reminderMinute,
                reminderType = task.reminderType,
                sound = task.reminderSound,
                vibration = task.reminderVibration
            )
        }
    }

    fun parseReminderTimesJson(json: String?): List<String> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val trimmed = json.trim()
            if (trimmed.startsWith("[") && trimmed.endsWith("]")) {
                trimmed.substring(1, trimmed.length - 1)
                    .split(",")
                    .map { it.trim().replace("\"", "") }
                    .filter { it.isNotBlank() }
            } else {
                listOf(trimmed)
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun parseTime12h(timeStr: String): Pair<Int, Int>? {
        return try {
            val parts = timeStr.trim().split(" ")
            val timePart = parts[0]
            val period = if (parts.size > 1) parts[1].uppercase() else "AM"
            val hmM = timePart.split(":")
            var hour = hmM[0].toInt()
            val minute = hmM[1].toInt()
            if (period == "PM" && hour < 12) hour += 12
            if (period == "AM" && hour == 12) hour = 0
            Pair(hour, minute)
        } catch (_: Exception) {
            null
        }
    }
}

