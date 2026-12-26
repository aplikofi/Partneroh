package com.personalvault.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.personalvault.PersonalVaultApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

object AlarmAudioPlayer {

    private val playerLock = Any()
    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var timeoutJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.Main)

    fun startAlarm(
        context: Context,
        soundEnabled: Boolean = true,
        vibrationEnabled: Boolean = true,
        ringtoneUriOverride: String? = null,
        autoStopTimeoutMillis: Long? = 60_000L
    ) {
        synchronized(playerLock) {
            stopAlarmLocked()

            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val inCall = audioManager.mode == AudioManager.MODE_IN_CALL ||
                audioManager.mode == AudioManager.MODE_IN_COMMUNICATION

            if (soundEnabled && !inCall) {
                val prefs = (context.applicationContext as? PersonalVaultApp)
                    ?.container?.preferencesRepository?.preferences?.value
                val defaultAlarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                val defaultNotificationUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                val candidateUris = resolveCandidateUriStrings(
                    ringtoneUriOverride = ringtoneUriOverride,
                    settingsUriString = prefs?.alarmSoundUri,
                    settingsTitle = prefs?.alarmSoundTitle,
                    defaultAlarmUriString = defaultAlarmUri?.toString(),
                    defaultNotificationUriString = defaultNotificationUri?.toString()
                ).mapNotNull { uriStr ->
                    runCatching { Uri.parse(uriStr) }.getOrNull()
                }

                var startedPlayer: MediaPlayer? = null
                for (uri in candidateUris) {
                    var candidatePlayer: MediaPlayer? = null
                    try {
                        candidatePlayer = MediaPlayer().apply {
                            setAudioAttributes(
                                AudioAttributes.Builder()
                                    .setUsage(AudioAttributes.USAGE_ALARM)
                                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                    .build()
                            )
                            isLooping = true
                            setDataSource(context.applicationContext, uri)
                            prepare()
                            setVolume(1f, 1f)
                            start()
                        }
                        startedPlayer = candidatePlayer
                        break
                    } catch (e: Exception) {
                        e.printStackTrace()
                        try {
                            candidatePlayer?.release()
                        } catch (_: Exception) {
                        }
                    }
                }
                mediaPlayer = startedPlayer
            }

            if (vibrationEnabled && audioManager.ringerMode != AudioManager.RINGER_MODE_SILENT) {
                try {
                    val instance = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                        vm.defaultVibrator
                    } else {
                        @Suppress("DEPRECATION")
                        context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                    }
                    vibrator = instance

                    val pattern = longArrayOf(0, 600, 400, 600, 400, 1000)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        instance.vibrate(
                            VibrationEffect.createWaveform(pattern, 0) // Loop from index 0
                        )
                    } else {
                        @Suppress("DEPRECATION")
                        instance.vibrate(pattern, 0)
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }

            // Optional safety timeout (60 seconds by default; null plays continuously until stopped)
            if (autoStopTimeoutMillis != null && autoStopTimeoutMillis > 0L) {
                timeoutJob = scope.launch {
                    delay(autoStopTimeoutMillis)
                    stopAlarm()
                }
            }
        }
    }

    fun isPlaying(): Boolean = synchronized(playerLock) {
        try {
            mediaPlayer?.isPlaying == true
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Resolves ordered playback URI candidates while respecting an explicit `"Silent"` alarm sound
     * selection in app preferences when no per-alarm override URI is provided.
     */
    internal fun resolveCandidateUriStrings(
        ringtoneUriOverride: String?,
        settingsUriString: String?,
        settingsTitle: String?,
        defaultAlarmUriString: String?,
        defaultNotificationUriString: String?
    ): List<String> {
        val override = ringtoneUriOverride?.takeIf { it.isNotBlank() }
        val settings = settingsUriString?.takeIf { it.isNotBlank() }
        if (override == null && settings == null && settingsTitle == "Silent") {
            return emptyList()
        }
        return listOfNotNull(
            override,
            settings,
            defaultAlarmUriString?.takeIf { it.isNotBlank() },
            defaultNotificationUriString?.takeIf { it.isNotBlank() }
        ).distinct()
    }

    fun setMuted(muted: Boolean) {
        synchronized(playerLock) {
            val volume = if (muted) 0f else 1f
            try {
                mediaPlayer?.setVolume(volume, volume)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun stopAlarm() {
        synchronized(playerLock) {
            stopAlarmLocked()
        }
    }

    private fun stopAlarmLocked() {
        timeoutJob?.cancel()
        timeoutJob = null

        try {
            mediaPlayer?.let {
                try {
                    if (it.isPlaying) {
                        it.stop()
                    }
                } catch (_: IllegalStateException) {
                }
                it.release()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            mediaPlayer = null
        }

        try {
            vibrator?.cancel()
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            vibrator = null
        }
    }
}
