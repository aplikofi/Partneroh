package com.personalvault.service.pomodoro

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.personalvault.MainActivity
import com.personalvault.PersonalVaultApp
import com.personalvault.R
import com.personalvault.domain.pomodoro.model.PomodoroSessionState
import com.personalvault.domain.pomodoro.model.PomodoroStatus
import com.personalvault.domain.pomodoro.model.PomodoroTimer
import com.personalvault.ui.pomodoro.PomodoroAlarmActivity
import com.personalvault.util.AlarmAudioPlayer
import com.personalvault.util.ReminderScheduler
import kotlinx.coroutines.CancellationException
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
import java.util.Locale

/**
 * Foreground countdown and alert service for Pomodoro timers.
 * Controls countdown, ongoing status notification, habit completion crediting,
 * audio/vibration alarm, and full-screen alert launch.
 */
class PomodoroService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var countdownJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var targetEndTimeElapsedMillis: Long = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannels()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action

        when (action) {
            ACTION_START -> {
                val timerId = intent.getLongExtra(EXTRA_TIMER_ID, 0L)
                val name = intent.getStringExtra(EXTRA_TIMER_NAME) ?: "Pomodoro"
                val duration = intent.getIntExtra(EXTRA_DURATION_SECONDS, 25 * 60)
                val soundUri = intent.getStringExtra(EXTRA_SOUND_URI)
                val vibrate = intent.getBooleanExtra(EXTRA_VIBRATE, true)
                val linkedHabitId = if (intent.hasExtra(EXTRA_LINKED_HABIT_ID)) {
                    intent.getLongExtra(EXTRA_LINKED_HABIT_ID, -1L).takeIf { it > 0 }
                } else null

                val timer = PomodoroTimer(
                    id = timerId,
                    name = name,
                    durationSeconds = duration,
                    soundUri = soundUri,
                    vibrate = vibrate,
                    linkedHabitId = linkedHabitId
                )
                startCountdown(timer, duration)
            }

            ACTION_TIMER_EXPIRED -> handleTimerExpired()
            ACTION_PAUSE -> pauseCountdown()
            ACTION_RESUME -> resumeCountdown()
            ACTION_END -> endCountdown()
            ACTION_DISMISS_RINGING -> dismissRingingInternal()
            ACTION_ADD_TIME -> {
                val addSeconds = intent.getIntExtra(EXTRA_ADD_SECONDS, 5 * 60)
                addTimeInternal(addSeconds)
            }
        }

        return START_NOT_STICKY
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager
        wakeLock = powerManager?.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "PersonalVault:PomodoroWakeLock"
        )?.apply {
            setReferenceCounted(false)
            acquire(3 * 60 * 60 * 1000L) // Safety 3 hours max
        }
    }

    private fun releaseWakeLock() {
        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        } catch (_: Exception) {}
        wakeLock = null
    }

    private fun handleTimerExpired() {
        val current = _sessionState.value
        if (current.status == PomodoroStatus.RUNNING) {
            onTimerCompleted(current.copy(remainingSeconds = 0))
        }
    }

    private fun scheduleAlarm(triggerElapsedMillis: Long) {
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(this, PomodoroService::class.java).apply {
            action = ACTION_TIMER_EXPIRED
        }
        val pendingIntent = PendingIntent.getService(
            this,
            REQUEST_CODE_TIMER_EXPIRED,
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
                    AlarmManager.ELAPSED_REALTIME_WAKEUP,
                    triggerElapsedMillis,
                    pendingIntent
                )
            } else {
                alarmManager.set(
                    AlarmManager.ELAPSED_REALTIME_WAKEUP,
                    triggerElapsedMillis,
                    pendingIntent
                )
            }
        }
        try {
            if (!canExact) {
                scheduleInexactFallback()
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.ELAPSED_REALTIME_WAKEUP,
                    triggerElapsedMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setExact(
                    AlarmManager.ELAPSED_REALTIME_WAKEUP,
                    triggerElapsedMillis,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            scheduleInexactFallback()
        }
    }

    private fun cancelAlarm() {
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(this, PomodoroService::class.java).apply {
            action = ACTION_TIMER_EXPIRED
        }
        val pendingIntent = PendingIntent.getService(
            this,
            REQUEST_CODE_TIMER_EXPIRED,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    private fun startCountdown(timer: PomodoroTimer, durationSeconds: Int) {
        countdownJob?.cancel()
        cancelAlarm()
        AlarmAudioPlayer.stopAlarm()
        acquireWakeLock()

        targetEndTimeElapsedMillis = SystemClock.elapsedRealtime() + durationSeconds * 1000L
        scheduleAlarm(targetEndTimeElapsedMillis)

        val initialState = PomodoroSessionState(
            status = PomodoroStatus.RUNNING,
            activeTimer = timer,
            totalDurationSeconds = durationSeconds,
            remainingSeconds = durationSeconds
        )
        _sessionState.value = initialState

        startForegroundWithNotification(initialState)

        countdownJob = serviceScope.launch {
            while (true) {
                delay(1000L)
                val current = _sessionState.value
                if (current.status != PomodoroStatus.RUNNING) break

                val now = SystemClock.elapsedRealtime()
                val newRemaining = ((targetEndTimeElapsedMillis - now + 999) / 1000L).coerceAtLeast(0).toInt()
                val updatedState = current.copy(remainingSeconds = newRemaining)
                _sessionState.value = updatedState

                if (newRemaining <= 0) {
                    onTimerCompleted(updatedState)
                    break
                } else {
                    updateOngoingNotification(updatedState)
                }
            }
        }
    }

    private fun pauseCountdown() {
        countdownJob?.cancel()
        cancelAlarm()
        val current = _sessionState.value
        if (current.status == PomodoroStatus.RUNNING) {
            val now = SystemClock.elapsedRealtime()
            val remaining = ((targetEndTimeElapsedMillis - now + 999) / 1000L).coerceAtLeast(0).toInt()
            val paused = current.copy(status = PomodoroStatus.PAUSED, remainingSeconds = remaining)
            _sessionState.value = paused
            updateOngoingNotification(paused)
        }
    }

    private fun resumeCountdown() {
        val current = _sessionState.value
        if (current.status == PomodoroStatus.PAUSED && current.remainingSeconds > 0) {
            targetEndTimeElapsedMillis = SystemClock.elapsedRealtime() + current.remainingSeconds * 1000L
            scheduleAlarm(targetEndTimeElapsedMillis)

            val resumed = current.copy(status = PomodoroStatus.RUNNING)
            _sessionState.value = resumed
            updateOngoingNotification(resumed)

            countdownJob?.cancel()
            countdownJob = serviceScope.launch {
                while (true) {
                    delay(1000L)
                    val state = _sessionState.value
                    if (state.status != PomodoroStatus.RUNNING) break

                    val now = SystemClock.elapsedRealtime()
                    val newRemaining = ((targetEndTimeElapsedMillis - now + 999) / 1000L).coerceAtLeast(0).toInt()
                    val updatedState = state.copy(remainingSeconds = newRemaining)
                    _sessionState.value = updatedState

                    if (newRemaining <= 0) {
                        onTimerCompleted(updatedState)
                        break
                    } else {
                        updateOngoingNotification(updatedState)
                    }
                }
            }
        }
    }

    private fun endCountdown() {
        countdownJob?.cancel()
        cancelAlarm()
        AlarmAudioPlayer.stopAlarm()
        releaseWakeLock()
        _sessionState.value = PomodoroSessionState(status = PomodoroStatus.IDLE)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun dismissRingingInternal() {
        countdownJob?.cancel()
        cancelAlarm()
        AlarmAudioPlayer.stopAlarm()
        releaseWakeLock()
        _sessionState.value = PomodoroSessionState(status = PomodoroStatus.IDLE)
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel(NOTIFICATION_ID_ALARM)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun addTimeInternal(seconds: Int) {
        val current = _sessionState.value
        if (current.status == PomodoroStatus.RINGING) {
            cancelAlarm()
            AlarmAudioPlayer.stopAlarm()
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.cancel(NOTIFICATION_ID_ALARM)

            val baseTimer = current.activeTimer ?: PomodoroTimer(
                name = "Timer Extension",
                durationSeconds = seconds
            )
            startCountdown(baseTimer, seconds)
        } else if (current.status == PomodoroStatus.RUNNING) {
            targetEndTimeElapsedMillis += seconds * 1000L
            scheduleAlarm(targetEndTimeElapsedMillis)
            val now = SystemClock.elapsedRealtime()
            val remaining = ((targetEndTimeElapsedMillis - now + 999) / 1000L).coerceAtLeast(0).toInt()
            val updated = current.copy(
                totalDurationSeconds = current.totalDurationSeconds + seconds,
                remainingSeconds = remaining
            )
            _sessionState.value = updated
            updateOngoingNotification(updated)
        } else if (current.status == PomodoroStatus.PAUSED) {
            val updated = current.copy(
                totalDurationSeconds = current.totalDurationSeconds + seconds,
                remainingSeconds = current.remainingSeconds + seconds
            )
            _sessionState.value = updated
            updateOngoingNotification(updated)
        }
    }

    private fun onTimerCompleted(finishedState: PomodoroSessionState) {
        countdownJob?.cancel()
        cancelAlarm()
        acquireWakeLock()
        val ringingState = finishedState.copy(status = PomodoroStatus.RINGING, remainingSeconds = 0)
        _sessionState.value = ringingState

        // Credit linked habit duration if configured
        val timer = finishedState.activeTimer
        val linkedHabitId = timer?.linkedHabitId
        if (linkedHabitId != null && linkedHabitId > 0) {
            val app = applicationContext as? PersonalVaultApp
            serviceScope.launch(Dispatchers.IO + NonCancellable) {
                try {
                    app?.container?.habitRepository?.creditTimerDurationToHabit(
                        habitId = linkedHabitId,
                        durationSeconds = finishedState.totalDurationSeconds
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }

        // Start continuous audio/vibration alert
        AlarmAudioPlayer.startAlarm(
            context = this,
            soundEnabled = true,
            vibrationEnabled = timer?.vibrate ?: true,
            ringtoneUriOverride = timer?.soundUri,
            autoStopTimeoutMillis = null
        )

        // Clear stale unactioned reminder notifications before posting completion alert
        ReminderScheduler.cancelStaleReminderNotifications(this)

        // Show full screen alarm notification
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val alarmNotification = buildAlarmNotification(ringingState)
        nm.notify(NOTIFICATION_ID_ALARM, alarmNotification)

        // Launch full-screen activity directly
        val alertIntent = Intent(this, PomodoroAlarmActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        try {
            startActivity(alertIntent)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun startForegroundWithNotification(state: PomodoroSessionState) {
        val notification = buildOngoingNotification(state)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID_ONGOING,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(NOTIFICATION_ID_ONGOING, notification)
        }
    }

    private fun updateOngoingNotification(state: PomodoroSessionState) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID_ONGOING, buildOngoingNotification(state))
    }

    private fun buildOngoingNotification(state: PomodoroSessionState): Notification {
        val timerName = state.activeTimer?.name ?: "Pomodoro Timer"
        val minutes = state.remainingSeconds / 60
        val seconds = state.remainingSeconds % 60
        val timeFormatted = String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
        val statusText = if (state.isPaused) "Paused" else "Running"

        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val endIntent = Intent(this, PomodoroService::class.java).apply {
            action = ACTION_END
        }
        val endPendingIntent = PendingIntent.getService(
            this,
            1,
            endIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val toggleAction = if (state.isRunning) {
            val pauseIntent = Intent(this, PomodoroService::class.java).apply {
                action = ACTION_PAUSE
            }
            val pausePendingIntent = PendingIntent.getService(
                this,
                2,
                pauseIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            NotificationCompat.Action.Builder(
                android.R.drawable.ic_media_pause,
                "Pause",
                pausePendingIntent
            ).build()
        } else {
            val resumeIntent = Intent(this, PomodoroService::class.java).apply {
                action = ACTION_RESUME
            }
            val resumePendingIntent = PendingIntent.getService(
                this,
                3,
                resumeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            NotificationCompat.Action.Builder(
                android.R.drawable.ic_media_play,
                "Resume",
                resumePendingIntent
            ).build()
        }

        val endAction = NotificationCompat.Action.Builder(
            android.R.drawable.ic_menu_close_clear_cancel,
            "End",
            endPendingIntent
        ).build()

        return NotificationCompat.Builder(this, CHANNEL_ID_ONGOING)
            .setSmallIcon(R.drawable.ic_timer_notification)
            .setContentTitle("$timerName • $timeFormatted")
            .setContentText("$statusText ($timeFormatted remaining)")
            .setContentIntent(contentPendingIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .addAction(toggleAction)
            .addAction(endAction)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun buildAlarmNotification(state: PomodoroSessionState): Notification {
        val timerName = state.activeTimer?.name ?: "Pomodoro Timer"

        val alertIntent = Intent(this, PomodoroAlarmActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            this,
            10,
            alertIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissIntent = Intent(this, PomodoroService::class.java).apply {
            action = ACTION_DISMISS_RINGING
        }
        val dismissPendingIntent = PendingIntent.getService(
            this,
            11,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val addFiveIntent = Intent(this, PomodoroService::class.java).apply {
            action = ACTION_ADD_TIME
            putExtra(EXTRA_ADD_SECONDS, 5 * 60)
        }
        val addFivePendingIntent = PendingIntent.getService(
            this,
            12,
            addFiveIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID_ALARM)
            .setSmallIcon(R.drawable.ic_timer_notification)
            .setContentTitle("$timerName Complete!")
            .setContentText("00:00 • Tap to view or dismiss")
            .setContentIntent(fullScreenPendingIntent)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop / Done", dismissPendingIntent)
            .addAction(android.R.drawable.ic_input_add, "+5 Min", addFivePendingIntent)
            .build()
    }

    private fun ensureNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            if (nm.getNotificationChannel(CHANNEL_ID_ONGOING) == null) {
                val ongoingChannel = NotificationChannel(
                    CHANNEL_ID_ONGOING,
                    "Pomodoro Countdown",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Displays live Pomodoro countdown and controls"
                    setShowBadge(false)
                    setSound(null, null)
                    enableVibration(false)
                }
                nm.createNotificationChannel(ongoingChannel)
            }

            // Delete legacy channel if present so devices never retain a stale non-silent sound
            if (nm.getNotificationChannel(LEGACY_CHANNEL_ID_ALARM) != null) {
                nm.deleteNotificationChannel(LEGACY_CHANNEL_ID_ALARM)
            }

            if (nm.getNotificationChannel(CHANNEL_ID_ALARM) == null) {
                val alarmChannel = NotificationChannel(
                    CHANNEL_ID_ALARM,
                    "Pomodoro Timer Completion",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Full-screen completion alert when countdown reaches 00:00"
                    setShowBadge(true)
                    setSound(null, null) // Audio handled by AlarmAudioPlayer
                    enableVibration(false) // Vibration handled by AlarmAudioPlayer
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                    setBypassDnd(true)
                }
                nm.createNotificationChannel(alarmChannel)
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        countdownJob?.cancel()
        cancelAlarm()
        AlarmAudioPlayer.stopAlarm()
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        nm?.cancel(NOTIFICATION_ID_ALARM)
        _sessionState.value = PomodoroSessionState(status = PomodoroStatus.IDLE)
        serviceScope.cancel()
        releaseWakeLock()
    }

    companion object {
        const val CHANNEL_ID_ONGOING = "pomodoro_timer_ongoing"
        private const val LEGACY_CHANNEL_ID_ALARM = "pomodoro_timer_alarm"
        const val CHANNEL_ID_ALARM = "pomodoro_timer_alarm_v2"
        const val NOTIFICATION_ID_ONGOING = 2001
        const val NOTIFICATION_ID_ALARM = 2002

        const val ACTION_START = "com.personalvault.service.pomodoro.START"
        const val ACTION_TIMER_EXPIRED = "com.personalvault.service.pomodoro.TIMER_EXPIRED"
        const val ACTION_PAUSE = "com.personalvault.service.pomodoro.PAUSE"
        const val ACTION_RESUME = "com.personalvault.service.pomodoro.RESUME"
        const val ACTION_END = "com.personalvault.service.pomodoro.END"
        const val ACTION_DISMISS_RINGING = "com.personalvault.service.pomodoro.DISMISS_RINGING"
        const val ACTION_ADD_TIME = "com.personalvault.service.pomodoro.ADD_TIME"
        private const val REQUEST_CODE_TIMER_EXPIRED = 2005

        const val EXTRA_TIMER_ID = "timer_id"
        const val EXTRA_TIMER_NAME = "timer_name"
        const val EXTRA_DURATION_SECONDS = "duration_seconds"
        const val EXTRA_SOUND_URI = "sound_uri"
        const val EXTRA_VIBRATE = "vibrate"
        const val EXTRA_LINKED_HABIT_ID = "linked_habit_id"
        const val EXTRA_ADD_SECONDS = "add_seconds"

        private val _sessionState = MutableStateFlow(PomodoroSessionState())
        val sessionState: StateFlow<PomodoroSessionState> = _sessionState.asStateFlow()

        fun start(context: Context, timer: PomodoroTimer) {
            val intent = Intent(context, PomodoroService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_TIMER_ID, timer.id)
                putExtra(EXTRA_TIMER_NAME, timer.name)
                putExtra(EXTRA_DURATION_SECONDS, timer.durationSeconds)
                putExtra(EXTRA_SOUND_URI, timer.soundUri)
                putExtra(EXTRA_VIBRATE, timer.vibrate)
                if (timer.linkedHabitId != null) {
                    putExtra(EXTRA_LINKED_HABIT_ID, timer.linkedHabitId)
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun startAdHoc(
            context: Context,
            name: String,
            durationSeconds: Int,
            soundUri: String? = null,
            vibrate: Boolean = true,
            linkedHabitId: Long? = null
        ) {
            val timer = PomodoroTimer(
                name = name,
                durationSeconds = durationSeconds,
                soundUri = soundUri,
                vibrate = vibrate,
                linkedHabitId = linkedHabitId
            )
            start(context, timer)
        }

        fun pause(context: Context) {
            val intent = Intent(context, PomodoroService::class.java).apply {
                action = ACTION_PAUSE
            }
            context.startService(intent)
        }

        fun resume(context: Context) {
            val intent = Intent(context, PomodoroService::class.java).apply {
                action = ACTION_RESUME
            }
            context.startService(intent)
        }

        fun end(context: Context) {
            val intent = Intent(context, PomodoroService::class.java).apply {
                action = ACTION_END
            }
            context.startService(intent)
        }

        fun dismissRinging(context: Context) {
            val intent = Intent(context, PomodoroService::class.java).apply {
                action = ACTION_DISMISS_RINGING
            }
            context.startService(intent)
        }

        fun addTime(context: Context, seconds: Int) {
            val intent = Intent(context, PomodoroService::class.java).apply {
                action = ACTION_ADD_TIME
                putExtra(EXTRA_ADD_SECONDS, seconds)
            }
            context.startService(intent)
        }
    }
}

