package com.personalvault.service.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.personalvault.PersonalVaultApp
import com.personalvault.R
import com.personalvault.data.alarm.receiver.AlarmTriggerReceiver
import com.personalvault.data.alarm.scheduler.AlarmScheduler
import com.personalvault.domain.alarm.model.Alarm
import com.personalvault.domain.alarm.model.isRecurring
import com.personalvault.ui.alarm.AlarmActivity
import com.personalvault.util.AlarmAudioPlayer
import com.personalvault.util.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Foreground service responsible for continuous alarm audio/vibration playback, the 12-second
 * interaction mute window, lockscreen full-screen notification (strictly without snooze or dismiss
 * notification actions), and post-challenge rescheduling or Wake-Up Check arming.
 */
class AlarmRingingService : Service() {

    inner class AlarmBinder : Binder() {
        fun getService(): AlarmRingingService = this@AlarmRingingService
    }

    private val binder = AlarmBinder()
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _muteRemainingSeconds = MutableStateFlow(0)
    val muteRemainingSeconds: StateFlow<Int> = _muteRemainingSeconds.asStateFlow()

    private val _activeAlarm = MutableStateFlow<Alarm?>(null)
    val activeAlarm: StateFlow<Alarm?> = _activeAlarm.asStateFlow()

    private var loadAndRingJob: Job? = null
    private var muteCountdownJob: Job? = null
    private var vibrator: Vibrator? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var isRingingActive = false
    private var activeTriggerNonce: Long = 0L

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val alarmId = intent?.getLongExtra(AlarmTriggerReceiver.EXTRA_ALARM_ID, -1L) ?: -1L
        val isEscalation = intent?.getBooleanExtra(AlarmTriggerReceiver.EXTRA_IS_ESCALATION, false) ?: false
        val triggerNonce = intent?.getLongExtra(
            AlarmTriggerReceiver.EXTRA_TRIGGER_NONCE,
            System.currentTimeMillis()
        ) ?: System.currentTimeMillis()
        activeTriggerNonce = triggerNonce

        ensureNotificationChannel()
        ReminderScheduler.cancelStaleReminderNotifications(this)
        startForegroundNotification(
            alarmId = alarmId,
            alarm = _activeAlarm.value?.takeIf { it.id == alarmId },
            isEscalation = isEscalation,
            triggerNonce = triggerNonce
        )

        if (alarmId <= 0L) {
            stopRingingAndSelf()
            return START_NOT_STICKY
        }

        acquireWakeLock()
        startAlarmForId(alarmId, isEscalation, triggerNonce)
        return START_REDELIVER_INTENT
    }

    /**
     * Resets the 12-second quiet interaction timer while the user solves the dismissal challenge.
     * Audio and vibration remain paused/muted until the timer counts down to `0` without further
     * interaction, at which point full-volume ringing and vibration automatically resume.
     */
    fun notifyUserInteraction() {
        if (!isRingingActive) return

        _muteRemainingSeconds.value = MUTE_DURATION_SECONDS
        AlarmAudioPlayer.setMuted(true)
        stopVibration()

        muteCountdownJob?.cancel()
        muteCountdownJob = serviceScope.launch {
            while (_muteRemainingSeconds.value > 0) {
                delay(1_000L)
                _muteRemainingSeconds.value = (_muteRemainingSeconds.value - 1).coerceAtLeast(0)
            }
            if (isRingingActive) {
                val currentAlarm = _activeAlarm.value
                if (!AlarmAudioPlayer.isPlaying()) {
                    AlarmAudioPlayer.startAlarm(
                        context = this@AlarmRingingService,
                        soundEnabled = true,
                        vibrationEnabled = false,
                        ringtoneUriOverride = currentAlarm?.ringtoneUri,
                        autoStopTimeoutMillis = null
                    )
                } else {
                    AlarmAudioPlayer.setMuted(false)
                }
                if (currentAlarm?.vibrate == true) {
                    startVibration()
                }
            }
        }
    }

    /**
     * Called when the user completes all dismissal challenge rounds for [alarmId].
     * Immediately silences playback, updates recurrence/enablement, arms Wake-Up Check or marks
     * any linked habit complete immediately, and stops this foreground service.
     */
    suspend fun onChallengeCompleted(alarmId: Long) {
        val cachedAlarm = _activeAlarm.value?.takeIf { it.id == alarmId }
        stopAudioAndVibrationImmediately()

        val app = applicationContext as? PersonalVaultApp
        if (app != null) {
            finalizeAlarmDismissal(
                app = app,
                alarmId = alarmId,
                fallbackAlarm = cachedAlarm
            )
        }

        stopRingingAndSelf()
    }

    private fun startAlarmForId(alarmId: Long, isEscalation: Boolean, triggerNonce: Long) {
        val app = applicationContext as? PersonalVaultApp ?: run {
            stopRingingAndSelf()
            return
        }

        // Cleanly stop any prior ringing alarm / mute timer before loading the new alarm so a
        // second alarm firing concurrently never leaks MediaPlayer or leaves stale vibration.
        stopAudioAndVibrationImmediately()

        loadAndRingJob = serviceScope.launch {
            val alarm = withContext(Dispatchers.IO) {
                app.container.alarmRepository.getAlarmById(alarmId)
            }

            if (alarm == null) {
                stopRingingAndSelf()
                return@launch
            }

            _activeAlarm.value = alarm
            isRingingActive = true

            // Update ongoing notification with loaded alarm details and full-screen intent
            val notificationManager =
                getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.notify(
                FOREGROUND_NOTIFICATION_ID,
                buildNotification(
                    alarmId = alarm.id,
                    alarm = alarm,
                    isEscalation = isEscalation,
                    triggerNonce = triggerNonce
                )
            )

            AlarmAudioPlayer.startAlarm(
                context = this@AlarmRingingService,
                soundEnabled = true,
                vibrationEnabled = false,
                ringtoneUriOverride = alarm.ringtoneUri,
                autoStopTimeoutMillis = null
            )

            if (alarm.vibrate) {
                startVibration()
            } else {
                stopVibration()
            }
        }
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager =
                getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (notificationManager.getNotificationChannel(LEGACY_CHANNEL_ID_ALARM_RINGING) != null) {
                notificationManager.deleteNotificationChannel(LEGACY_CHANNEL_ID_ALARM_RINGING)
            }
            if (notificationManager.getNotificationChannel(CHANNEL_ID_ALARM_RINGING) != null) return

            val channel = NotificationChannel(
                CHANNEL_ID_ALARM_RINGING,
                "Active Alarms",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Full-screen alarm ringing alerts"
                setSound(null, null)
                enableVibration(false)
                setBypassDnd(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun startForegroundNotification(
        alarmId: Long,
        alarm: Alarm?,
        isEscalation: Boolean,
        triggerNonce: Long
    ) {
        val notification = buildNotification(
            alarmId = alarmId,
            alarm = alarm,
            isEscalation = isEscalation,
            triggerNonce = triggerNonce
        )
        val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        } else {
            0
        }
        ServiceCompat.startForeground(this, FOREGROUND_NOTIFICATION_ID, notification, serviceType)
    }

    private fun buildNotification(
        alarmId: Long,
        alarm: Alarm?,
        isEscalation: Boolean,
        triggerNonce: Long
    ): Notification {
        val fullScreenIntent = Intent(this, AlarmActivity::class.java).apply {
            putExtra(AlarmTriggerReceiver.EXTRA_ALARM_ID, alarmId)
            putExtra(AlarmTriggerReceiver.EXTRA_IS_ESCALATION, isEscalation)
            putExtra(AlarmTriggerReceiver.EXTRA_TRIGGER_NONCE, triggerNonce)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            this,
            AlarmScheduler.requestCodeFor(
                alarmId.coerceAtLeast(1L),
                AlarmScheduler.OFFSET_FULL_SCREEN_ACTIVITY
            ),
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = when {
            isEscalation -> "Wake-Up Check Failed — Alarm"
            alarm != null && alarm.label.isNotBlank() -> alarm.label
            else -> "Alarm"
        }
        val contentText = if (alarm != null) {
            String.format(Locale.getDefault(), "%02d:%02d • Complete challenge to dismiss", alarm.hour, alarm.minute)
        } else {
            "Complete challenge to dismiss"
        }

        // Strict No-Snooze Policy: zero dismiss or snooze action buttons on the notification.
        return NotificationCompat.Builder(this, CHANNEL_ID_ALARM_RINGING)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(contentText)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(fullScreenPendingIntent)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .build()
    }

    private fun startVibration() {
        stopVibration()
        try {
            val instance = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                manager.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            vibrator = instance

            val pattern = longArrayOf(0, 600, 400, 600, 400, 1000)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                instance.vibrate(VibrationEffect.createWaveform(pattern, 0))
            } else {
                @Suppress("DEPRECATION")
                instance.vibrate(pattern, 0)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun stopVibration() {
        try {
            vibrator?.cancel()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun stopAudioAndVibrationImmediately() {
        isRingingActive = false
        loadAndRingJob?.cancel()
        muteCountdownJob?.cancel()
        _muteRemainingSeconds.value = 0
        AlarmAudioPlayer.stopAlarm()
        stopVibration()
    }

    private fun stopRingingAndSelf() {
        stopAudioAndVibrationImmediately()
        _activeAlarm.value = null
        releaseWakeLock()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun acquireWakeLock() {
        val current = wakeLock
        if (current != null && current.isHeld) return

        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = powerManager.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "PersonalVault:AlarmRingingServiceWakeLock"
        ).apply {
            acquire(MAX_WAKELOCK_MS)
        }
    }

    private fun releaseWakeLock() {
        try {
            wakeLock?.let {
                if (it.isHeld) it.release()
            }
        } catch (_: Exception) {
        } finally {
            wakeLock = null
        }
    }

    override fun onDestroy() {
        stopAudioAndVibrationImmediately()
        releaseWakeLock()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val LEGACY_CHANNEL_ID_ALARM_RINGING = "alarm_ringing_channel"
        const val CHANNEL_ID_ALARM_RINGING = "alarm_ringing_channel_v2"
        const val ACTION_START_ALARM = "com.personalvault.alarm.ACTION_START_ALARM"
        private const val FOREGROUND_NOTIFICATION_ID = 900_001
        private const val MUTE_DURATION_SECONDS = 12
        private const val MAX_WAKELOCK_MS = 30 * 60_000L

        /**
         * Persists post-challenge state for [alarmId]:
         * - Recurring alarms stay `isEnabled = true` and schedule their next weekday as a safety net.
         * - One-time alarms only disable immediately when Wake-Up Check is off; otherwise they stay
         *   enabled until the user taps "I'm awake!" in [com.personalvault.data.alarm.receiver.WakeUpCheckReceiver].
         * - Arms the Wake-Up Check when configured, or immediately completes any linked habit.
         */
        suspend fun finalizeAlarmDismissal(
            app: PersonalVaultApp,
            alarmId: Long,
            fallbackAlarm: Alarm? = null
        ) {
            withContext(Dispatchers.IO + NonCancellable) {
                val alarm = app.container.alarmRepository.getAlarmById(alarmId)
                    ?: fallbackAlarm?.takeIf { it.id == alarmId }
                    ?: return@withContext

                if (alarm.isRecurring) {
                    if (alarm.isEnabled) {
                        app.container.alarmScheduler.scheduleAlarm(alarm)
                    }
                } else if (alarm.wakeUpCheckDelayMinutes <= 0) {
                    app.container.alarmRepository.setAlarmEnabled(alarmId, false)
                    app.container.alarmScheduler.cancelPrimaryTrigger(alarmId)
                }

                if (alarm.wakeUpCheckDelayMinutes > 0) {
                    app.container.alarmScheduler.scheduleWakeUpCheck(
                        alarmId = alarm.id,
                        delayMinutes = alarm.wakeUpCheckDelayMinutes,
                        timeoutSeconds = alarm.wakeUpCheckTimeoutSeconds
                    )
                } else if (alarm.linkedHabitId != null) {
                    app.container.habitRepository.markHabitCompletedForToday(alarm.linkedHabitId)
                }
            }
        }
    }
}

