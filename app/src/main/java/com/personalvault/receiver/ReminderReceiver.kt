package com.personalvault.receiver

import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.personalvault.MainActivity
import com.personalvault.PersonalVaultApp
import com.personalvault.R
import com.personalvault.data.local.model.FrequencyType
import com.personalvault.data.local.model.LogStatus
import com.personalvault.data.local.model.PeriodUnit
import com.personalvault.domain.engine.HabitScheduleEvaluator
import com.personalvault.service.alarm.ReminderAlarmService
import com.personalvault.ui.screens.alarm.AlarmActivity
import com.personalvault.ui.util.DateUtils
import com.personalvault.util.AlarmAudioPlayer
import com.personalvault.util.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_TRIGGER_REMINDER = "com.personalvault.ACTION_TRIGGER_REMINDER"
        const val ACTION_DONE = "com.personalvault.ACTION_DONE"
        const val ACTION_SNOOZE = "com.personalvault.ACTION_SNOOZE"
        const val ACTION_CANCEL_TODAY = "com.personalvault.ACTION_CANCEL_TODAY"
        const val ACTION_DISMISS = "com.personalvault.ACTION_DISMISS"
        const val ACTION_DISMISS_15M = "com.personalvault.ACTION_DISMISS_15M"

        const val EXTRA_ITEM_ID = "extra_item_id"
        const val EXTRA_IS_HABIT = "extra_is_habit"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_HOUR = "extra_hour"
        const val EXTRA_MINUTE = "extra_minute"
        const val EXTRA_REMINDER_TYPE = "extra_reminder_type"
        const val EXTRA_SOUND = "extra_sound"
        const val EXTRA_VIBRATION = "extra_vibration"
        const val EXTRA_UNACTIONED_COUNT = "extra_unactioned_count"

        private const val ALARM_AUTO_STOP_TIMEOUT_MS = 60_000L

        fun buildFullScreenAlarmIntent(
            context: Context,
            itemId: Long,
            isHabit: Boolean,
            title: String,
            categoryName: String,
            iconName: String?,
            colorHex: Long,
            hour: Int,
            minute: Int,
            sound: Boolean,
            vibration: Boolean,
            reminderType: String,
            startedByReceiver: Boolean = false
        ): Intent {
            return Intent(context, AlarmActivity::class.java).apply {
                putExtra(AlarmActivity.EXTRA_ID, itemId)
                putExtra(AlarmActivity.EXTRA_IS_HABIT, isHabit)
                putExtra(AlarmActivity.EXTRA_TITLE, title)
                putExtra(AlarmActivity.EXTRA_CATEGORY, categoryName)
                if (iconName != null) {
                    putExtra(AlarmActivity.EXTRA_ICON_NAME, iconName)
                }
                if (colorHex != -1L) {
                    putExtra(AlarmActivity.EXTRA_COLOR_HEX, colorHex)
                }
                putExtra(AlarmActivity.EXTRA_HOUR, hour)
                putExtra(AlarmActivity.EXTRA_MINUTE, minute)
                putExtra(AlarmActivity.EXTRA_SOUND, sound)
                putExtra(AlarmActivity.EXTRA_VIBRATION, vibration)
                putExtra(AlarmActivity.EXTRA_REMINDER_TYPE, reminderType)
                putExtra(AlarmActivity.EXTRA_STARTED_BY_RECEIVER, startedByReceiver)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION
            }
        }

        fun buildReminderNotification(
            context: Context,
            channelId: String,
            itemId: Long,
            isHabit: Boolean,
            title: String,
            hour: Int,
            minute: Int,
            reminderType: String,
            sound: Boolean,
            vibration: Boolean,
            shouldPlaySound: Boolean,
            categoryName: String,
            iconName: String?,
            colorHex: Long,
            startedByReceiver: Boolean = false
        ): Notification {
            val isAlarm = reminderType.equals("Alarm", ignoreCase = true)

            val doneIntent = Intent(context, ReminderReceiver::class.java).apply {
                setAction(ACTION_DONE)
                putExtra(EXTRA_ITEM_ID, itemId)
                putExtra(EXTRA_IS_HABIT, isHabit)
            }
            val donePendingIntent = PendingIntent.getBroadcast(
                context,
                ReminderScheduler.getActionRequestCode(itemId, isHabit, ReminderScheduler.OFFSET_DONE),
                doneIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val snoozeIntent = Intent(context, ReminderReceiver::class.java).apply {
                setAction(ACTION_SNOOZE)
                putExtra(EXTRA_ITEM_ID, itemId)
                putExtra(EXTRA_IS_HABIT, isHabit)
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_HOUR, hour)
                putExtra(EXTRA_MINUTE, minute)
                putExtra(EXTRA_REMINDER_TYPE, reminderType)
                putExtra(EXTRA_SOUND, sound)
                putExtra(EXTRA_VIBRATION, vibration)
            }
            val snoozePendingIntent = PendingIntent.getBroadcast(
                context,
                ReminderScheduler.getActionRequestCode(itemId, isHabit, ReminderScheduler.OFFSET_SNOOZE),
                snoozeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val cancelTodayIntent = Intent(context, ReminderReceiver::class.java).apply {
                setAction(ACTION_CANCEL_TODAY)
                putExtra(EXTRA_ITEM_ID, itemId)
                putExtra(EXTRA_IS_HABIT, isHabit)
            }
            val cancelTodayPendingIntent = PendingIntent.getBroadcast(
                context,
                ReminderScheduler.getActionRequestCode(itemId, isHabit, ReminderScheduler.OFFSET_CANCEL_TODAY),
                cancelTodayIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val dismissIntent = Intent(context, ReminderReceiver::class.java).apply {
                setAction(ACTION_DISMISS)
                putExtra(EXTRA_ITEM_ID, itemId)
                putExtra(EXTRA_IS_HABIT, isHabit)
            }
            val dismissPendingIntent = PendingIntent.getBroadcast(
                context,
                ReminderScheduler.getActionRequestCode(itemId, isHabit, ReminderScheduler.OFFSET_SWIPE_DISMISS),
                dismissIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openAppPendingIntent = PendingIntent.getActivity(
                context,
                ReminderScheduler.getActionRequestCode(itemId, isHabit, ReminderScheduler.OFFSET_TRIGGER),
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val fullScreenIntent = buildFullScreenAlarmIntent(
                context = context,
                itemId = itemId,
                isHabit = isHabit,
                title = title,
                categoryName = categoryName,
                iconName = iconName,
                colorHex = colorHex,
                hour = hour,
                minute = minute,
                sound = sound,
                vibration = vibration,
                reminderType = reminderType,
                startedByReceiver = startedByReceiver
            )
            val fullScreenPendingIntent = PendingIntent.getActivity(
                context,
                ReminderScheduler.getActionRequestCode(itemId, isHabit, ReminderScheduler.OFFSET_FULL_SCREEN),
                fullScreenIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notificationBuilder = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(title)
                .setContentText(if (isHabit) "Daily Habit Reminder" else "Scheduled Task Reminder")
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setAutoCancel(true)
                .setDeleteIntent(dismissPendingIntent)
                .addAction(0, "Done ✓", donePendingIntent)
                .addAction(0, "Snooze 5m", snoozePendingIntent)
                .addAction(0, "Cancel for Today", cancelTodayPendingIntent)

            if (!isAlarm && !shouldPlaySound) {
                notificationBuilder.setSilent(true)
            }

            if (isAlarm) {
                notificationBuilder
                    .setPriority(NotificationCompat.PRIORITY_MAX)
                    .setCategory(NotificationCompat.CATEGORY_ALARM)
                    .setContentIntent(fullScreenPendingIntent)
                    .setFullScreenIntent(fullScreenPendingIntent, true)
            } else {
                notificationBuilder
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setCategory(NotificationCompat.CATEGORY_REMINDER)
                    .setContentIntent(openAppPendingIntent)
            }

            return notificationBuilder.build()
        }
    }

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent == null) return

        val pendingResult = goAsync()
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val wakeLock = powerManager.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "PersonalVault:ReminderReceiverWakeLock"
        )
        wakeLock.acquire(3500L) // 3.5s timeout burst

        val app = context.applicationContext as PersonalVaultApp
        val database = app.container.database
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val intentAction = intent.action
        val itemId = intent.getLongExtra(EXTRA_ITEM_ID, -1L)
        val isHabit = intent.getBooleanExtra(EXTRA_IS_HABIT, true)
        val title = intent.getStringExtra(EXTRA_TITLE) ?: "Reminder"
        val hour = intent.getIntExtra(EXTRA_HOUR, 0)
        val minute = intent.getIntExtra(EXTRA_MINUTE, 0)
        val reminderType = intent.getStringExtra(EXTRA_REMINDER_TYPE) ?: "Notification"
        val sound = intent.getBooleanExtra(EXTRA_SOUND, true)
        val vibration = intent.getBooleanExtra(EXTRA_VIBRATION, true)
        val unactionedCount = intent.getIntExtra(EXTRA_UNACTIONED_COUNT, 0)

        val notificationId = ReminderScheduler.getNotificationId(itemId, isHabit)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (intentAction) {
                    ACTION_DONE -> {
                        ReminderAlarmService.stop(context)
                        AlarmAudioPlayer.stopAlarm()
                        notificationManager.cancel(notificationId)
                        ReminderScheduler.cancelForToday(context, itemId, isHabit)

                        if (isHabit) {
                            app.container.habitRepository.markHabitCompletedForToday(itemId)
                            val habit = app.container.habitRepository.getHabitById(itemId)
                            if (habit != null && habit.reminderHour != null && habit.reminderMinute != null) {
                                ReminderScheduler.scheduleTomorrowBaseReminder(
                                    context = context,
                                    id = habit.id,
                                    title = habit.name,
                                    hour = habit.reminderHour,
                                    minute = habit.reminderMinute,
                                    reminderType = habit.reminderType,
                                    sound = habit.reminderSound,
                                    vibration = habit.reminderVibration
                                )
                            }
                        } else {
                            database.taskDao().setTaskCompleted(itemId, true)
                        }
                    }

                    ACTION_SNOOZE -> {
                        ReminderAlarmService.stop(context)
                        AlarmAudioPlayer.stopAlarm()
                        notificationManager.cancel(notificationId)
                        ReminderScheduler.snoozeReminder(
                            context = context,
                            id = itemId,
                            isHabit = isHabit,
                            title = title,
                            hour = hour,
                            minute = minute,
                            reminderType = reminderType,
                            sound = sound,
                            vibration = vibration
                        )
                    }

                    ACTION_CANCEL_TODAY -> {
                        ReminderAlarmService.stop(context)
                        AlarmAudioPlayer.stopAlarm()
                        notificationManager.cancel(notificationId)
                        ReminderScheduler.cancelForToday(context, itemId, isHabit)
                        if (isHabit) {
                            val habit = database.habitDao().getHabitByIdDirect(itemId)
                            if (habit != null && habit.reminderHour != null && habit.reminderMinute != null) {
                                ReminderScheduler.scheduleTomorrowBaseReminder(
                                    context = context,
                                    id = habit.id,
                                    title = habit.name,
                                    hour = habit.reminderHour,
                                    minute = habit.reminderMinute,
                                    reminderType = habit.reminderType,
                                    sound = habit.reminderSound,
                                    vibration = habit.reminderVibration
                                )
                            }
                        }
                    }

                    ACTION_DISMISS, ACTION_DISMISS_15M -> {
                        ReminderAlarmService.stop(context)
                        AlarmAudioPlayer.stopAlarm()
                        ReminderScheduler.cancelPendingSnoozeTrigger(context, itemId, isHabit)
                    }

                    ACTION_TRIGGER_REMINDER -> {
                        // Check if cancelled for today
                        if (ReminderScheduler.isCancelledForToday(context, itemId, isHabit)) {
                            return@launch
                        }

                        // Check Room habit/task validity and completion status
                        val todayTimestamp = DateUtils.getTodayStartOfDayMillis()
                        val loadedHabit = if (isHabit) {
                            val habit = database.habitDao().getHabitByIdDirect(itemId)
                            if (habit == null || habit.isArchived || !habit.reminderEnabled) {
                                ReminderScheduler.cancelReminder(context, itemId, isHabit = true)
                                return@launch
                            }
                            val habitLogs = database.habitLogDao().getLogsForHabitList(itemId)
                            val completedCountInPeriod = when (habit.frequency) {
                                FrequencyType.DAYS_PER_PERIOD -> {
                                    val unit = habit.periodUnit ?: PeriodUnit.WEEK
                                    val (start, end) = HabitScheduleEvaluator.getPeriodBounds(todayTimestamp, unit)
                                    habitLogs.count { it.dateTimestamp in start..end && it.status == LogStatus.COMPLETED }
                                }
                                FrequencyType.WEEKLY -> {
                                    val (start, end) = HabitScheduleEvaluator.getPeriodBounds(todayTimestamp, PeriodUnit.WEEK)
                                    habitLogs.count { it.dateTimestamp in start..end && it.status == LogStatus.COMPLETED }
                                }
                                FrequencyType.MONTHLY -> {
                                    val (start, end) = HabitScheduleEvaluator.getPeriodBounds(todayTimestamp, PeriodUnit.MONTH)
                                    habitLogs.count { it.dateTimestamp in start..end && it.status == LogStatus.COMPLETED }
                                }
                                else -> 0
                            }
                            val isScheduledToday = HabitScheduleEvaluator.isHabitScheduledForDate(
                                habit = habit,
                                dateMillis = todayTimestamp,
                                completedCountInPeriod = completedCountInPeriod
                            )
                            val log = habitLogs.firstOrNull { it.dateTimestamp == todayTimestamp }
                            if (!isScheduledToday ||
                                log?.status == LogStatus.COMPLETED ||
                                log?.status == LogStatus.FAILED ||
                                log?.status == LogStatus.SKIPPED
                            ) {
                                if (unactionedCount == 0) {
                                    val todayDate = DateUtils.toLocalDate(todayTimestamp)
                                    val hasEnded = habit.endDate?.let { todayDate.isAfter(DateUtils.toLocalDate(it)) } ?: false
                                    if (!hasEnded) {
                                        ReminderScheduler.scheduleTomorrowBaseReminder(
                                            context = context,
                                            id = itemId,
                                            title = habit.name,
                                            hour = habit.reminderHour ?: hour,
                                            minute = habit.reminderMinute ?: minute,
                                            reminderType = habit.reminderType,
                                            sound = habit.reminderSound,
                                            vibration = habit.reminderVibration
                                        )
                                    }
                                }
                                return@launch
                            }
                            habit
                        } else {
                            val task = database.taskDao().getTaskByIdDirect(itemId)
                            if (task == null || task.isCompleted) {
                                return@launch
                            }
                            null
                        }

                        // Call & Ringer checks
                        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                        val inCall = audioManager.mode == AudioManager.MODE_IN_CALL ||
                                audioManager.mode == AudioManager.MODE_IN_COMMUNICATION
                        val ringerMode = audioManager.ringerMode
                        val isSilentOrVibrate = ringerMode == AudioManager.RINGER_MODE_SILENT ||
                                ringerMode == AudioManager.RINGER_MODE_VIBRATE
                        val isAlarm = reminderType.equals("Alarm", ignoreCase = true)

                        val shouldPlaySound = sound && !inCall && (isAlarm || !isSilentOrVibrate)
                        val keyguardManager = context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
                        val isLockedOrScreenOff = keyguardManager.isKeyguardLocked || !powerManager.isInteractive

                        // Clear stale unactioned reminder notifications so old ones do not resurface
                        ReminderScheduler.cancelStaleReminderNotifications(context)

                        // POST NOTIFICATION WITH ACTIONS
                        ReminderScheduler.createNotificationChannels(context)
                        val channelId = if (isAlarm) {
                            ReminderScheduler.CHANNEL_ID_ALARM
                        } else {
                            app.container.notificationSoundHelper.getActiveChannelId()
                        }

                        val categoryName = if (isHabit) {
                            loadedHabit?.category ?: "Other"
                        } else {
                            database.taskDao().getTaskByIdDirect(itemId)?.category ?: "Other"
                        }
                        val categoryEntity = database.categoryDao().getCategoryByName(categoryName)
                        val iconName = categoryEntity?.iconName
                        val colorHex = categoryEntity?.colorHex ?: -1L

                        if (isAlarm) {
                            val startedViaService = runCatching {
                                ReminderAlarmService.start(
                                    context = context,
                                    itemId = itemId,
                                    isHabit = isHabit,
                                    title = title,
                                    hour = hour,
                                    minute = minute,
                                    reminderType = reminderType,
                                    sound = sound,
                                    vibration = vibration,
                                    shouldPlaySound = shouldPlaySound,
                                    categoryName = categoryName,
                                    iconName = iconName,
                                    colorHex = colorHex
                                )
                            }.isSuccess

                            if (!startedViaService) {
                                AlarmAudioPlayer.startAlarm(
                                    context = context,
                                    soundEnabled = shouldPlaySound,
                                    vibrationEnabled = vibration,
                                    autoStopTimeoutMillis = ALARM_AUTO_STOP_TIMEOUT_MS
                                )
                                val notification = buildReminderNotification(
                                    context = context,
                                    channelId = channelId,
                                    itemId = itemId,
                                    isHabit = isHabit,
                                    title = title,
                                    hour = hour,
                                    minute = minute,
                                    reminderType = reminderType,
                                    sound = sound,
                                    vibration = vibration,
                                    shouldPlaySound = shouldPlaySound,
                                    categoryName = categoryName,
                                    iconName = iconName,
                                    colorHex = colorHex,
                                    startedByReceiver = true
                                )
                                notificationManager.notify(notificationId, notification)
                            }

                            // If alarm and screen is locked/off, attempt direct activity launch alongside fullScreenIntent
                            if (isLockedOrScreenOff) {
                                val fullScreenIntent = buildFullScreenAlarmIntent(
                                    context = context,
                                    itemId = itemId,
                                    isHabit = isHabit,
                                    title = title,
                                    categoryName = categoryName,
                                    iconName = iconName,
                                    colorHex = colorHex,
                                    hour = hour,
                                    minute = minute,
                                    sound = sound,
                                    vibration = vibration,
                                    reminderType = reminderType,
                                    startedByReceiver = true
                                )
                                try {
                                    context.startActivity(fullScreenIntent)
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                }
                            }
                        } else {
                            val notification = buildReminderNotification(
                                context = context,
                                channelId = channelId,
                                itemId = itemId,
                                isHabit = isHabit,
                                title = title,
                                hour = hour,
                                minute = minute,
                                reminderType = reminderType,
                                sound = sound,
                                vibration = vibration,
                                shouldPlaySound = shouldPlaySound,
                                categoryName = categoryName,
                                iconName = iconName,
                                colorHex = colorHex,
                                startedByReceiver = false
                            )
                            notificationManager.notify(notificationId, notification)
                        }

                        // If primary habit trigger, also schedule base reminder for tomorrow
                        if (isHabit && unactionedCount == 0) {
                            ReminderScheduler.scheduleTomorrowBaseReminder(
                                context = context,
                                id = itemId,
                                title = title,
                                hour = hour,
                                minute = minute,
                                reminderType = reminderType,
                                sound = sound,
                                vibration = vibration
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                try {
                    if (wakeLock.isHeld) {
                        wakeLock.release()
                    }
                } catch (e: Exception) {}
                pendingResult.finish()
            }
        }
    }
}
