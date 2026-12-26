package com.personalvault.service.alarm

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import com.personalvault.receiver.ReminderReceiver
import com.personalvault.util.AlarmAudioPlayer
import com.personalvault.util.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Foreground media-playback service that hosts habit/task alarm reminder playback via
 * [AlarmAudioPlayer] on a silent notification channel so the system notification sound never
 * duplicates the user's configured in-app alarm sound.
 */
class ReminderAlarmService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var autoStopJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action != ACTION_START) {
            stopPlaybackAndSelf()
            return START_NOT_STICKY
        }

        val itemId = intent.getLongExtra(ReminderReceiver.EXTRA_ITEM_ID, -1L)
        if (itemId <= 0L) {
            stopPlaybackAndSelf()
            return START_NOT_STICKY
        }

        val isHabit = intent.getBooleanExtra(ReminderReceiver.EXTRA_IS_HABIT, true)
        val title = intent.getStringExtra(ReminderReceiver.EXTRA_TITLE) ?: "Reminder"
        val hour = intent.getIntExtra(ReminderReceiver.EXTRA_HOUR, 0)
        val minute = intent.getIntExtra(ReminderReceiver.EXTRA_MINUTE, 0)
        val reminderType = intent.getStringExtra(ReminderReceiver.EXTRA_REMINDER_TYPE) ?: "Alarm"
        val sound = intent.getBooleanExtra(ReminderReceiver.EXTRA_SOUND, true)
        val vibration = intent.getBooleanExtra(ReminderReceiver.EXTRA_VIBRATION, true)
        val shouldPlaySound = intent.getBooleanExtra(EXTRA_SHOULD_PLAY_SOUND, true)
        val categoryName = intent.getStringExtra(EXTRA_CATEGORY_NAME) ?: "Other"
        val iconName = intent.getStringExtra(EXTRA_ICON_NAME)
        val colorHex = intent.getLongExtra(EXTRA_COLOR_HEX, -1L)

        ReminderScheduler.createNotificationChannels(this)

        val notificationId = ReminderScheduler.getNotificationId(itemId, isHabit)
        val notification = ReminderReceiver.buildReminderNotification(
            context = this,
            channelId = ReminderScheduler.CHANNEL_ID_ALARM,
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

        val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        } else {
            0
        }
        ServiceCompat.startForeground(this, notificationId, notification, serviceType)

        AlarmAudioPlayer.startAlarm(
            context = this,
            soundEnabled = shouldPlaySound,
            vibrationEnabled = vibration,
            autoStopTimeoutMillis = AUTO_STOP_TIMEOUT_MS
        )

        autoStopJob?.cancel()
        autoStopJob = serviceScope.launch {
            delay(AUTO_STOP_TIMEOUT_MS)
            AlarmAudioPlayer.stopAlarm()
            ServiceCompat.stopForeground(
                this@ReminderAlarmService,
                ServiceCompat.STOP_FOREGROUND_DETACH
            )
            stopSelf()
        }

        return START_NOT_STICKY
    }

    private fun stopPlaybackAndSelf() {
        autoStopJob?.cancel()
        autoStopJob = null
        AlarmAudioPlayer.stopAlarm()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        autoStopJob?.cancel()
        autoStopJob = null
        AlarmAudioPlayer.stopAlarm()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.personalvault.reminder.ACTION_START_ALARM"
        const val EXTRA_SHOULD_PLAY_SOUND = "extra_should_play_sound"
        const val EXTRA_CATEGORY_NAME = "extra_category_name"
        const val EXTRA_ICON_NAME = "extra_icon_name"
        const val EXTRA_COLOR_HEX = "extra_color_hex"

        private const val AUTO_STOP_TIMEOUT_MS = 60_000L

        fun start(
            context: Context,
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
            colorHex: Long
        ) {
            val intent = Intent(context, ReminderAlarmService::class.java).apply {
                action = ACTION_START
                putExtra(ReminderReceiver.EXTRA_ITEM_ID, itemId)
                putExtra(ReminderReceiver.EXTRA_IS_HABIT, isHabit)
                putExtra(ReminderReceiver.EXTRA_TITLE, title)
                putExtra(ReminderReceiver.EXTRA_HOUR, hour)
                putExtra(ReminderReceiver.EXTRA_MINUTE, minute)
                putExtra(ReminderReceiver.EXTRA_REMINDER_TYPE, reminderType)
                putExtra(ReminderReceiver.EXTRA_SOUND, sound)
                putExtra(ReminderReceiver.EXTRA_VIBRATION, vibration)
                putExtra(EXTRA_SHOULD_PLAY_SOUND, shouldPlaySound)
                putExtra(EXTRA_CATEGORY_NAME, categoryName)
                if (iconName != null) {
                    putExtra(EXTRA_ICON_NAME, iconName)
                }
                putExtra(EXTRA_COLOR_HEX, colorHex)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            runCatching {
                context.stopService(Intent(context, ReminderAlarmService::class.java))
            }
        }
    }
}
