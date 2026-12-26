package com.personalvault.ui.screens.alarm

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.lifecycleScope
import com.personalvault.PersonalVaultApp
import com.personalvault.service.alarm.ReminderAlarmService
import com.personalvault.ui.theme.FocusEmerald
import com.personalvault.ui.theme.PersonalVaultTheme
import com.personalvault.util.AlarmAudioPlayer
import com.personalvault.util.ReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class ReminderAlarmPayload(
    val id: Long,
    val isHabit: Boolean,
    val title: String,
    val category: String,
    val iconName: String?,
    val colorHex: Long,
    val hour: Int,
    val minute: Int,
    val sound: Boolean,
    val vibration: Boolean,
    val reminderType: String,
    val startedByReceiver: Boolean
)

class AlarmActivity : ComponentActivity() {

    private var currentPayload by mutableStateOf<ReminderAlarmPayload?>(null)

    companion object {
        const val EXTRA_ID = "EXTRA_ID"
        const val EXTRA_IS_HABIT = "EXTRA_IS_HABIT"
        const val EXTRA_TITLE = "EXTRA_TITLE"
        const val EXTRA_CATEGORY = "EXTRA_CATEGORY"
        const val EXTRA_ICON_NAME = "EXTRA_ICON_NAME"
        const val EXTRA_COLOR_HEX = "EXTRA_COLOR_HEX"
        const val EXTRA_HOUR = "EXTRA_HOUR"
        const val EXTRA_MINUTE = "EXTRA_MINUTE"
        const val EXTRA_SOUND = "EXTRA_SOUND"
        const val EXTRA_VIBRATION = "EXTRA_VIBRATION"
        const val EXTRA_REMINDER_TYPE = "EXTRA_REMINDER_TYPE"
        const val EXTRA_STARTED_BY_RECEIVER = "EXTRA_STARTED_BY_RECEIVER"
    }

    private fun parsePayload(sourceIntent: Intent?): ReminderAlarmPayload {
        return ReminderAlarmPayload(
            id = sourceIntent?.getLongExtra(EXTRA_ID, -1L) ?: -1L,
            isHabit = sourceIntent?.getBooleanExtra(EXTRA_IS_HABIT, true) ?: true,
            title = sourceIntent?.getStringExtra(EXTRA_TITLE) ?: "Reminder",
            category = sourceIntent?.getStringExtra(EXTRA_CATEGORY) ?: "Other",
            iconName = sourceIntent?.getStringExtra(EXTRA_ICON_NAME),
            colorHex = sourceIntent?.getLongExtra(EXTRA_COLOR_HEX, -1L) ?: -1L,
            hour = sourceIntent?.getIntExtra(EXTRA_HOUR, 0) ?: 0,
            minute = sourceIntent?.getIntExtra(EXTRA_MINUTE, 0) ?: 0,
            sound = sourceIntent?.getBooleanExtra(EXTRA_SOUND, true) ?: true,
            vibration = sourceIntent?.getBooleanExtra(EXTRA_VIBRATION, true) ?: true,
            reminderType = sourceIntent?.getStringExtra(EXTRA_REMINDER_TYPE) ?: "Alarm",
            startedByReceiver = sourceIntent?.getBooleanExtra(EXTRA_STARTED_BY_RECEIVER, false) ?: false
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val initialPayload = parsePayload(intent)
        if (!initialPayload.reminderType.equals("Alarm", ignoreCase = true)) {
            finishAndRemoveTask()
            return
        }
        currentPayload = initialPayload

        // Wake screen and show over keyguard/lockscreen
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                        WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                        WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        // Start looping ringtone and continuous vibration if not already started by ReminderReceiver
        if (!initialPayload.startedByReceiver) {
            AlarmAudioPlayer.startAlarm(
                this,
                soundEnabled = initialPayload.sound,
                vibrationEnabled = initialPayload.vibration
            )
        }

        val app = application as PersonalVaultApp
        val database = app.container.database
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        setContent {
            val payload = currentPayload ?: return@setContent
            val categoryColor = if (payload.colorHex != -1L) Color(payload.colorHex) else FocusEmerald
            val notificationId = ReminderScheduler.getNotificationId(payload.id, payload.isHabit)

            val stopPlaybackAndNotification: () -> Unit = {
                ReminderAlarmService.stop(this@AlarmActivity)
                AlarmAudioPlayer.stopAlarm()
                notificationManager.cancel(notificationId)
            }

            val snoozeAndFinish: () -> Unit = {
                stopPlaybackAndNotification()
                lifecycleScope.launch {
                    withContext(Dispatchers.IO) {
                        ReminderScheduler.snoozeReminder(
                            context = this@AlarmActivity,
                            id = payload.id,
                            isHabit = payload.isHabit,
                            title = payload.title,
                            hour = payload.hour,
                            minute = payload.minute,
                            reminderType = "Alarm",
                            sound = payload.sound,
                            vibration = payload.vibration
                        )
                    }
                    finishAndRemoveTask()
                }
            }

            BackHandler(onBack = snoozeAndFinish)

            PersonalVaultTheme {
                AlarmScreen(
                    title = payload.title,
                    categoryName = payload.category,
                    categoryIconName = payload.iconName,
                    categoryColor = categoryColor,
                    isHabit = payload.isHabit,
                    onMarkDone = {
                        stopPlaybackAndNotification()
                        lifecycleScope.launch {
                            withContext(Dispatchers.IO) {
                                ReminderScheduler.cancelForToday(this@AlarmActivity, payload.id, payload.isHabit)
                                if (payload.isHabit) {
                                    app.container.habitRepository.markHabitCompletedForToday(payload.id)
                                    val habit = app.container.habitRepository.getHabitById(payload.id)
                                    if (habit != null && habit.reminderHour != null && habit.reminderMinute != null) {
                                        ReminderScheduler.scheduleTomorrowBaseReminder(
                                            context = this@AlarmActivity,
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
                                    database.taskDao().setTaskCompleted(payload.id, true)
                                }
                            }
                            finishAndRemoveTask()
                        }
                    },
                    onSnooze = snoozeAndFinish,
                    onCancelForToday = {
                        stopPlaybackAndNotification()
                        lifecycleScope.launch {
                            withContext(Dispatchers.IO) {
                                ReminderScheduler.cancelForToday(this@AlarmActivity, payload.id, payload.isHabit)
                                if (payload.isHabit) {
                                    val habit = database.habitDao().getHabitByIdDirect(payload.id)
                                    if (habit != null && habit.reminderHour != null && habit.reminderMinute != null) {
                                        ReminderScheduler.scheduleTomorrowBaseReminder(
                                            context = this@AlarmActivity,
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
                            finishAndRemoveTask()
                        }
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val nextPayload = parsePayload(intent)
        if (!nextPayload.reminderType.equals("Alarm", ignoreCase = true)) return
        currentPayload = nextPayload
        if (!nextPayload.startedByReceiver) {
            AlarmAudioPlayer.startAlarm(
                this,
                soundEnabled = nextPayload.sound,
                vibrationEnabled = nextPayload.vibration
            )
        }
    }

    override fun onDestroy() {
        clearWakeScreenFlags()
        if (!isChangingConfigurations) {
            ReminderAlarmService.stop(this)
            AlarmAudioPlayer.stopAlarm()
        }
        super.onDestroy()
    }

    private fun clearWakeScreenFlags() {
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(false)
            setTurnScreenOn(false)
        } else {
            @Suppress("DEPRECATION")
            window.clearFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
            )
        }
    }
}
