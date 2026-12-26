package com.personalvault.ui.alarm

import android.app.KeyguardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personalvault.PersonalVaultApp
import com.personalvault.data.alarm.receiver.AlarmTriggerReceiver
import com.personalvault.domain.alarm.model.Alarm
import com.personalvault.service.alarm.AlarmRingingService
import com.personalvault.ui.theme.DeepObsidian
import com.personalvault.ui.theme.PersonalVaultTheme
import com.personalvault.util.AlarmAudioPlayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Full-screen lockscreen dismissal host activity bound to [AlarmRingingService].
 * Blocks hardware volume/mute buttons and back navigation until the user solves every configured
 * challenge round.
 */
class AlarmActivity : ComponentActivity() {

    private val dismissalViewModel: AlarmDismissalViewModel by viewModels()

    private var boundService by mutableStateOf<AlarmRingingService?>(null)
    private var isServiceBound = false
    private var intentAlarmId by mutableLongStateOf(-1L)
    private var intentIsEscalation by mutableStateOf(false)
    private var intentTriggerNonce by mutableLongStateOf(0L)

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as? AlarmRingingService.AlarmBinder
            boundService = binder?.getService()
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            boundService = null
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val darkBarStyle = SystemBarStyle.dark(DeepObsidian.toArgb())
        enableEdgeToEdge(
            statusBarStyle = darkBarStyle,
            navigationBarStyle = darkBarStyle
        )

        readIntentExtras(intent)

        val app = applicationContext as PersonalVaultApp

        setContent {
            BackHandler(enabled = true) {}

            val service = boundService
            val uiState by dismissalViewModel.uiState.collectAsStateWithLifecycle()

            var serviceActiveAlarm by remember { mutableStateOf<Alarm?>(null) }
            var muteRemainingSeconds by remember { mutableIntStateOf(0) }
            var fallbackAlarm by remember { mutableStateOf<Alarm?>(null) }

            LaunchedEffect(service) {
                if (service == null) {
                    serviceActiveAlarm = null
                    muteRemainingSeconds = 0
                } else {
                    service.activeAlarm.collect { alarm ->
                        serviceActiveAlarm = alarm
                    }
                }
            }

            LaunchedEffect(service) {
                if (service != null) {
                    service.muteRemainingSeconds.collect { remaining ->
                        muteRemainingSeconds = remaining
                    }
                }
            }

            LaunchedEffect(intentAlarmId, serviceActiveAlarm) {
                if (serviceActiveAlarm == null && intentAlarmId > 0L) {
                    fallbackAlarm = withContext(Dispatchers.IO) {
                        app.container.alarmRepository.getAlarmById(intentAlarmId)
                    }
                }
            }

            val resolvedAlarm = serviceActiveAlarm ?: fallbackAlarm
            LaunchedEffect(resolvedAlarm, intentIsEscalation, intentTriggerNonce) {
                if (resolvedAlarm != null) {
                    dismissalViewModel.bindAlarm(
                        alarm = resolvedAlarm,
                        isEscalation = intentIsEscalation,
                        triggerNonce = intentTriggerNonce
                    )
                }
            }

            val notifyInteraction: () -> Unit = {
                boundService?.notifyUserInteraction()
            }

            val completeChallengeAndFinish: suspend (Long) -> Unit = { solvedAlarmId ->
                val activeService = boundService
                if (activeService != null) {
                    activeService.onChallengeCompleted(solvedAlarmId)
                } else {
                    AlarmAudioPlayer.stopAlarm()
                    AlarmRingingService.finalizeAlarmDismissal(
                        app = app,
                        alarmId = solvedAlarmId,
                        fallbackAlarm = resolvedAlarm
                    )
                    stopService(Intent(this@AlarmActivity, AlarmRingingService::class.java))
                }
                clearWakeScreenFlags()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val keyguardManager =
                        getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
                    keyguardManager?.requestDismissKeyguard(this@AlarmActivity, null)
                }
                finishAndRemoveTask()
            }

            PersonalVaultTheme(darkTheme = true) {
                AlarmDismissalScreen(
                    uiState = uiState,
                    muteRemainingSeconds = muteRemainingSeconds,
                    onMathDigit = { digit ->
                        dismissalViewModel.onMathDigit(digit, notifyInteraction)
                    },
                    onMathBackspace = {
                        dismissalViewModel.onMathBackspace(notifyInteraction)
                    },
                    onMathClear = {
                        dismissalViewModel.onMathClear(notifyInteraction)
                    },
                    onMathSubmit = {
                        dismissalViewModel.onMathSubmit(
                            onInteraction = notifyInteraction,
                            onAllRoundsSolved = completeChallengeAndFinish
                        )
                    },
                    onMemoryTileTap = { index ->
                        dismissalViewModel.onMemoryTileTap(
                            index = index,
                            onInteraction = notifyInteraction,
                            onAllRoundsSolved = completeChallengeAndFinish
                        )
                    },
                    onReplayPattern = {
                        dismissalViewModel.onReplayPattern(notifyInteraction)
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        readIntentExtras(intent)
    }

    override fun onStart() {
        super.onStart()
        val bindIntent = Intent(this, AlarmRingingService::class.java)
        isServiceBound = bindService(bindIntent, serviceConnection, Context.BIND_AUTO_CREATE)
    }

    override fun onStop() {
        if (isServiceBound) {
            unbindService(serviceConnection)
            isServiceBound = false
        }
        boundService = null
        super.onStop()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        return when (keyCode) {
            KeyEvent.KEYCODE_VOLUME_DOWN,
            KeyEvent.KEYCODE_VOLUME_UP,
            KeyEvent.KEYCODE_MUTE,
            KeyEvent.KEYCODE_VOLUME_MUTE -> true
            else -> super.onKeyDown(keyCode, event)
        }
    }

    override fun onDestroy() {
        clearWakeScreenFlags()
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
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
    }

    private fun readIntentExtras(targetIntent: Intent?) {
        intentAlarmId = targetIntent?.getLongExtra(AlarmTriggerReceiver.EXTRA_ALARM_ID, -1L) ?: -1L
        intentIsEscalation =
            targetIntent?.getBooleanExtra(AlarmTriggerReceiver.EXTRA_IS_ESCALATION, false) ?: false
        intentTriggerNonce = targetIntent?.getLongExtra(
            AlarmTriggerReceiver.EXTRA_TRIGGER_NONCE,
            System.currentTimeMillis()
        ) ?: System.currentTimeMillis()
    }
}
