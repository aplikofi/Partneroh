package com.personalvault.service.habit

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
import com.personalvault.domain.habit.HabitSession
import com.personalvault.domain.habit.HabitSessionMode
import com.personalvault.domain.habit.HabitSessionStatus
import com.personalvault.ui.habit.HabitTimerAlarmActivity
import com.personalvault.util.AlarmAudioPlayer
import com.personalvault.util.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Foreground service hosting live Habit & Task timers/stopwatches and full-screen alarm ringing.
 *
 * Uses Android SystemUI's native notification chronometer (`setUsesChronometer(true)`) while
 * sessions are running so the OS renders live countdown/count-up ticks without 1-second wakeups,
 * and switches to full alarm audio/vibration + [HabitTimerAlarmActivity] when a timer expires.
 */
class HabitSessionService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var wakeLock: PowerManager.WakeLock? = null

    private val sessionManager: HabitSessionManager?
        get() = (applicationContext as? PersonalVaultApp)?.container?.habitSessionManager

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannels()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureNotificationChannels()
        val mgr = sessionManager
        if (mgr == null) {
            stopSelfCleanly()
            return START_NOT_STICKY
        }

        when (intent?.action) {
            ACTION_TIMER_EXPIRED -> {
                val key = intent.getStringExtra(EXTRA_SESSION_KEY)
                // Ensure foreground immediately to honor startForegroundService contract
                startOngoingOrAlarmForeground(mgr)
                if (!key.isNullOrBlank()) {
                    serviceScope.launch(Dispatchers.IO + NonCancellable) {
                        val ringing = mgr.markTimerExpiredAndCredit(key)
                        if (ringing != null) {
                            launchAlarmOnMain(ringing)
                        } else {
                            refreshOrStop(mgr)
                        }
                    }
                } else {
                    refreshOrStop(mgr)
                }
            }

            ACTION_PAUSE -> {
                val key = intent.getStringExtra(EXTRA_SESSION_KEY)
                if (!key.isNullOrBlank()) mgr.pause(key)
                refreshOrStop(mgr)
            }

            ACTION_RESUME -> {
                val key = intent.getStringExtra(EXTRA_SESSION_KEY)
                if (!key.isNullOrBlank()) mgr.resume(key)
                refreshOrStop(mgr)
            }

            ACTION_SAVE_STOP -> {
                val key = intent.getStringExtra(EXTRA_SESSION_KEY)
                startOngoingOrAlarmForeground(mgr)
                if (!key.isNullOrBlank()) {
                    serviceScope.launch(Dispatchers.IO + NonCancellable) {
                        mgr.saveAndStop(key)
                        refreshOrStop(mgr)
                    }
                } else {
                    refreshOrStop(mgr)
                }
            }

            ACTION_DISMISS_RINGING -> {
                val key = intent.getStringExtra(EXTRA_SESSION_KEY)
                stopAlarmAudioAndClearNotification(key)
                if (!key.isNullOrBlank()) {
                    mgr.dismissRinging(key)
                }
                refreshOrStop(mgr)
            }

            ACTION_EXTEND_TIMER -> {
                val key = intent.getStringExtra(EXTRA_SESSION_KEY)
                val addSecs = intent.getIntExtra(EXTRA_ADD_SECONDS, 5 * 60)
                stopAlarmAudioAndClearNotification(key)
                if (!key.isNullOrBlank()) {
                    mgr.addTimerSeconds(key, addSecs)
                }
                refreshOrStop(mgr)
            }

            ACTION_STOP_AUDIO_ONLY -> {
                val key = intent.getStringExtra(EXTRA_SESSION_KEY)
                stopAlarmAudioAndClearNotification(key)
                refreshOrStop(mgr)
            }

            ACTION_STOP_IF_IDLE -> {
                refreshOrStop(mgr)
            }

            else -> {
                // ACTION_SYNC or null intent after START_STICKY restart
                refreshOrStop(mgr)
            }
        }

        return START_STICKY
    }

    private fun launchAlarmOnMain(ringing: HabitSession) {
        serviceScope.launch(Dispatchers.Main.immediate) {
            acquireWakeLock()

            AlarmAudioPlayer.startAlarm(
                context = this@HabitSessionService,
                soundEnabled = true,
                vibrationEnabled = true,
                ringtoneUriOverride = null,
                autoStopTimeoutMillis = null
            )

            ReminderScheduler.cancelStaleReminderNotifications(this@HabitSessionService)

            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val alarmNotif = buildAlarmNotification(ringing)
            nm.notify(alarmNotificationIdFor(ringing.sessionKey), alarmNotif)

            startOngoingOrAlarmForeground(sessionManager!!)

            val alertIntent = Intent(this@HabitSessionService, HabitTimerAlarmActivity::class.java).apply {
                putExtra(EXTRA_SESSION_KEY, ringing.sessionKey)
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
    }

    private fun refreshOrStop(mgr: HabitSessionManager) {
        val sessions = mgr.sessions.value.values.filter { it.isActiveOrRinging }
        if (sessions.isEmpty()) {
            stopSelfCleanly()
            return
        }
        val anyRinging = sessions.any { it.isRinging }
        if (!anyRinging) {
            releaseWakeLock()
        }
        startOngoingOrAlarmForeground(mgr)
    }

    private fun startOngoingOrAlarmForeground(mgr: HabitSessionManager) {
        val sessions = mgr.sessions.value.values.filter { it.isActiveOrRinging }
        val ringing = sessions.firstOrNull { it.isRinging }
        val primary = sessions.firstOrNull { it.isRunning } ?: sessions.firstOrNull()

        val notification = when {
            ringing != null -> buildAlarmNotification(ringing)
            primary != null -> buildOngoingNotification(primary, sessions.size, mgr.currentBootCount())
            else -> buildPlaceholderOngoingNotification()
        }

        val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            if (ringing != null) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            } else {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        } else {
            0
        }

        ServiceCompat.startForeground(this, NOTIFICATION_ID_ONGOING, notification, serviceType)
    }

    private fun buildOngoingNotification(
        primary: HabitSession,
        activeCount: Int,
        bootCount: Int
    ): Notification {
        val nowElapsed = SystemClock.elapsedRealtime()
        val nowWall = System.currentTimeMillis()

        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val saveStopIntent = Intent(this, HabitSessionService::class.java).apply {
            action = ACTION_SAVE_STOP
            putExtra(EXTRA_SESSION_KEY, primary.sessionKey)
        }
        val saveStopPendingIntent = PendingIntent.getService(
            this,
            requestCodeOffset(primary.sessionKey, 1),
            saveStopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val toggleAction = if (primary.isRunning) {
            val pauseIntent = Intent(this, HabitSessionService::class.java).apply {
                action = ACTION_PAUSE
                putExtra(EXTRA_SESSION_KEY, primary.sessionKey)
            }
            val pausePendingIntent = PendingIntent.getService(
                this,
                requestCodeOffset(primary.sessionKey, 2),
                pauseIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            NotificationCompat.Action.Builder(
                android.R.drawable.ic_media_pause,
                "Pause",
                pausePendingIntent
            ).build()
        } else {
            val resumeIntent = Intent(this, HabitSessionService::class.java).apply {
                action = ACTION_RESUME
                putExtra(EXTRA_SESSION_KEY, primary.sessionKey)
            }
            val resumePendingIntent = PendingIntent.getService(
                this,
                requestCodeOffset(primary.sessionKey, 3),
                resumeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            NotificationCompat.Action.Builder(
                android.R.drawable.ic_media_play,
                "Resume",
                resumePendingIntent
            ).build()
        }

        val saveAction = NotificationCompat.Action.Builder(
            android.R.drawable.ic_menu_save,
            "Save & Stop",
            saveStopPendingIntent
        ).build()

        val modeLabel = if (primary.mode == HabitSessionMode.TIMER) "Timer" else "Stopwatch"
        val extraCountSuffix = if (activeCount > 1) " (+${activeCount - 1} active)" else ""

        val builder = NotificationCompat.Builder(this, CHANNEL_ID_ONGOING)
            .setSmallIcon(R.drawable.ic_timer_notification)
            .setContentTitle("${primary.title} • $modeLabel$extraCountSuffix")
            .setContentIntent(contentPendingIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(toggleAction)
            .addAction(saveAction)
            .setPriority(NotificationCompat.PRIORITY_LOW)

        if (primary.isRunning) {
            val baseWhen = primary.computeChronometerBaseWallClockMs(nowElapsed, nowWall, bootCount)
            builder
                .setContentText(if (primary.mode == HabitSessionMode.TIMER) "Countdown running" else "Stopwatch running")
                .setShowWhen(true)
                .setWhen(baseWhen)
                .setUsesChronometer(true)
                .setChronometerCountDown(primary.mode == HabitSessionMode.TIMER)
        } else {
            val formattedPaused = if (primary.mode == HabitSessionMode.TIMER) {
                val rem = primary.computeRemainingSeconds(nowElapsed, nowWall, bootCount)
                String.format(Locale.getDefault(), "Paused • %02d:%02d remaining", rem / 60, rem % 60)
            } else {
                val total = primary.computeTotalDisplaySeconds(nowElapsed, nowWall, bootCount)
                String.format(
                    Locale.getDefault(),
                    "Paused • %02d:%02d:%02d",
                    total / 3600,
                    (total % 3600) / 60,
                    total % 60
                )
            }
            builder
                .setContentText(formattedPaused)
                .setShowWhen(false)
                .setUsesChronometer(false)
        }

        return builder.build()
    }

    private fun buildPlaceholderOngoingNotification(): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID_ONGOING)
            .setSmallIcon(R.drawable.ic_timer_notification)
            .setContentTitle("Personal Vault Timer")
            .setContentText("Syncing active session...")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun buildAlarmNotification(session: HabitSession): Notification {
        val alertIntent = Intent(this, HabitTimerAlarmActivity::class.java).apply {
            putExtra(EXTRA_SESSION_KEY, session.sessionKey)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            this,
            requestCodeOffset(session.sessionKey, 10),
            alertIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissIntent = Intent(this, HabitSessionService::class.java).apply {
            action = ACTION_DISMISS_RINGING
            putExtra(EXTRA_SESSION_KEY, session.sessionKey)
        }
        val dismissPendingIntent = PendingIntent.getService(
            this,
            requestCodeOffset(session.sessionKey, 11),
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val addFiveIntent = Intent(this, HabitSessionService::class.java).apply {
            action = ACTION_EXTEND_TIMER
            putExtra(EXTRA_SESSION_KEY, session.sessionKey)
            putExtra(EXTRA_ADD_SECONDS, 5 * 60)
        }
        val addFivePendingIntent = PendingIntent.getService(
            this,
            requestCodeOffset(session.sessionKey, 12),
            addFiveIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID_ALARM)
            .setSmallIcon(R.drawable.ic_timer_notification)
            .setContentTitle("${session.title} Complete!")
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

    private fun stopAlarmAudioAndClearNotification(sessionKey: String?) {
        AlarmAudioPlayer.stopAlarm()
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        if (!sessionKey.isNullOrBlank()) {
            nm?.cancel(alarmNotificationIdFor(sessionKey))
        }
    }

    private fun stopSelfCleanly() {
        releaseWakeLock()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager
        wakeLock = powerManager?.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "PersonalVault:HabitTimerWakeLock"
        )?.apply {
            setReferenceCounted(false)
            acquire(30 * 60 * 1000L)
        }
    }

    private fun releaseWakeLock() {
        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        } catch (_: Exception) {
        } finally {
            wakeLock = null
        }
    }

    private fun ensureNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            if (nm.getNotificationChannel(CHANNEL_ID_ONGOING) == null) {
                val ongoingChannel = NotificationChannel(
                    CHANNEL_ID_ONGOING,
                    "Habit Timers & Stopwatches",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Displays live habit timer countdowns and stopwatches"
                    setShowBadge(false)
                    setSound(null, null)
                    enableVibration(false)
                }
                nm.createNotificationChannel(ongoingChannel)
            }

            if (nm.getNotificationChannel(CHANNEL_ID_ALARM) == null) {
                val alarmChannel = NotificationChannel(
                    CHANNEL_ID_ALARM,
                    "Habit Timer Alarms",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Full-screen alarm alerts when a habit timer finishes"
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
        releaseWakeLock()
        serviceScope.cancel()
    }

    companion object {
        const val CHANNEL_ID_ONGOING = "habit_session_ongoing"
        const val CHANNEL_ID_ALARM = "habit_timer_alarm_v1"
        const val NOTIFICATION_ID_ONGOING = 5001
        private const val NOTIFICATION_ID_ALARM_BASE = 5100

        const val ACTION_SYNC = "com.personalvault.service.habit.SYNC"
        const val ACTION_TIMER_EXPIRED = "com.personalvault.service.habit.TIMER_EXPIRED"
        const val ACTION_PAUSE = "com.personalvault.service.habit.PAUSE"
        const val ACTION_RESUME = "com.personalvault.service.habit.RESUME"
        const val ACTION_SAVE_STOP = "com.personalvault.service.habit.SAVE_STOP"
        const val ACTION_DISMISS_RINGING = "com.personalvault.service.habit.DISMISS_RINGING"
        const val ACTION_EXTEND_TIMER = "com.personalvault.service.habit.EXTEND_TIMER"
        const val ACTION_STOP_AUDIO_ONLY = "com.personalvault.service.habit.STOP_AUDIO_ONLY"
        const val ACTION_STOP_IF_IDLE = "com.personalvault.service.habit.STOP_IF_IDLE"

        const val EXTRA_SESSION_KEY = "extra_session_key"
        const val EXTRA_ADD_SECONDS = "extra_add_seconds"

        fun alarmNotificationIdFor(sessionKey: String): Int {
            val hash = ((sessionKey.hashCode() % 500) + 500) % 500
            return NOTIFICATION_ID_ALARM_BASE + hash
        }

        private fun requestCodeOffset(sessionKey: String, offset: Int): Int {
            val hash = ((sessionKey.hashCode() % 4000) + 4000) % 4000
            return 5_200_000 + hash * 20 + offset
        }

        fun dismissRinging(context: Context, sessionKey: String) {
            val intent = Intent(context, HabitSessionService::class.java).apply {
                action = ACTION_DISMISS_RINGING
                putExtra(EXTRA_SESSION_KEY, sessionKey)
            }
            runCatching { context.startService(intent) }
        }

        fun extendTimer(context: Context, sessionKey: String, seconds: Int = 5 * 60) {
            val intent = Intent(context, HabitSessionService::class.java).apply {
                action = ACTION_EXTEND_TIMER
                putExtra(EXTRA_SESSION_KEY, sessionKey)
                putExtra(EXTRA_ADD_SECONDS, seconds)
            }
            runCatching { context.startService(intent) }
        }

        fun stopAlarmAudioAndNotification(context: Context, sessionKey: String) {
            AlarmAudioPlayer.stopAlarm()
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            nm?.cancel(alarmNotificationIdFor(sessionKey))
        }
    }
}
