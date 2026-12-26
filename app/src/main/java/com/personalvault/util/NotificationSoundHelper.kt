package com.personalvault.util

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import com.personalvault.data.preferences.AppPreferencesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class NotificationSoundHelper(
    private val context: Context,
    private val preferencesRepository: AppPreferencesRepository
) {
    private val appContext = context.applicationContext
    private var previewPlayer: MediaPlayer? = null
    private val _isPreviewPlaying = MutableStateFlow(false)
    val isPreviewPlaying: StateFlow<Boolean> = _isPreviewPlaying.asStateFlow()

    fun resolveNotificationUri(): Uri {
        val saved = preferencesRepository.preferences.value.notificationSoundUri
        return if (!saved.isNullOrBlank()) {
            runCatching { Uri.parse(saved) }.getOrNull()
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        } else {
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        }
    }

    fun resolveNotificationTitle(uriString: String? = preferencesRepository.preferences.value.notificationSoundUri): String {
        val uri = if (!uriString.isNullOrBlank()) {
            runCatching { Uri.parse(uriString) }.getOrNull()
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        } else {
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        }
        return runCatching {
            RingtoneManager.getRingtone(appContext, uri)?.getTitle(appContext)
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: "Default notification"
    }

    fun getActiveChannelId(): String {
        val uri = resolveNotificationUri()
        val channelId = "app_alerts_v_${uri.hashCode()}"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val existing = notificationManager.getNotificationChannel(channelId)
            if (existing == null) {
                // Delete stale versioned channels because Android locks channel sounds once created
                notificationManager.notificationChannels?.forEach { ch ->
                    if (ch.id.startsWith("app_alerts_v_") && ch.id != channelId) {
                        notificationManager.deleteNotificationChannel(ch.id)
                    }
                }

                val audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()

                val channel = NotificationChannel(
                    channelId,
                    "Habit & Task Reminders",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Standard habit, task and timer notification reminders"
                    enableVibration(true)
                    setSound(uri, audioAttributes)
                }
                notificationManager.createNotificationChannel(channel)
            }
        }
        return channelId
    }

    fun togglePreview() {
        if (_isPreviewPlaying.value) {
            stopPreview()
        } else {
            playPreview()
        }
    }

    fun playPreview() {
        stopPreview()
        var player: MediaPlayer? = null
        try {
            val uri = resolveNotificationUri()
            player = MediaPlayer()
            previewPlayer = player
            player.setDataSource(appContext, uri)
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            player.setOnCompletionListener {
                stopPreview()
            }
            player.prepare()
            player.start()
            _isPreviewPlaying.value = true
        } catch (e: Exception) {
            e.printStackTrace()
            stopPreview()
            runCatching { player?.release() }
        }
    }

    fun stopPreview() {
        val current = previewPlayer
        previewPlayer = null
        _isPreviewPlaying.value = false
        if (current != null) {
            runCatching { current.stop() }
            runCatching { current.release() }
        }
    }
}

