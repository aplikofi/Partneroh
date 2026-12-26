package com.personalvault.ui.habit

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personalvault.PersonalVaultApp
import com.personalvault.domain.habit.SessionOwnerType
import com.personalvault.service.habit.HabitSessionService
import com.personalvault.ui.components.MechanicalEggTimer
import com.personalvault.ui.security.BiometricLockManager
import java.util.Locale

private val ObsidianBg = Color(0xFF0D0E12)
private val CardBg = Color(0xFF16171D)
private val MintAccent = Color(0xFF32D7C0)
private val SteelBg = Color(0xFF22252F)
private val TextWhite = Color(0xFFF5F5F7)
private val TextMuted = Color(0xFF8E92A8)
private val CreditedCardBg = Color(0xFF122822)

/**
 * Full-screen lockscreen alarm activity launched when a Habit or Task countdown timer finishes,
 * mirroring Pomodoro's alarm dismissal experience.
 */
class HabitTimerAlarmActivity : ComponentActivity() {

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

        val initialKey = intent?.getStringExtra(HabitSessionService.EXTRA_SESSION_KEY)
        val sessionManager = (applicationContext as PersonalVaultApp).container.habitSessionManager

        setContent {
            val sessions by sessionManager.sessions.collectAsStateWithLifecycle()
            val ringingSession = (initialKey?.let { sessions[it] }?.takeIf { it.isRinging })
                ?: sessions.values.firstOrNull { it.isRinging }

            val activeKey = ringingSession?.sessionKey ?: initialKey ?: ""

            BackHandler {
                dismissAndFinish(activeKey)
            }

            HabitTimerAlarmScreen(
                title = ringingSession?.title ?: "Timer",
                totalDurationSeconds = ringingSession?.totalDurationSeconds ?: 0,
                ownerLabel = if (ringingSession?.ownerType == SessionOwnerType.TASK) "Task" else "Habit",
                isCredited = ringingSession?.isCredited == true,
                onStop = {
                    dismissAndFinish(activeKey)
                },
                onAdd5Minutes = {
                    BiometricLockManager.suppressNextRelock()
                    if (activeKey.isNotBlank()) {
                        HabitSessionService.extendTimer(this, activeKey, 5 * 60)
                    }
                    finish()
                }
            )
        }
    }

    private fun dismissAndFinish(sessionKey: String) {
        BiometricLockManager.suppressNextRelock()
        if (sessionKey.isNotBlank()) {
            HabitSessionService.dismissRinging(this, sessionKey)
        } else {
            HabitSessionService.stopAlarmAudioAndNotification(this, "")
        }
        finish()
    }
}

@Composable
private fun HabitTimerAlarmScreen(
    title: String,
    totalDurationSeconds: Int,
    ownerLabel: String,
    isCredited: Boolean,
    onStop: () -> Unit,
    onAdd5Minutes: () -> Unit
) {
    val totalMinutes = totalDurationSeconds / 60
    val totalSecs = totalDurationSeconds % 60
    val durationFormatted = String.format(Locale.getDefault(), "%02d:%02d", totalMinutes, totalSecs)

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = ObsidianBg
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(CardBg)
                        .border(1.dp, MintAccent.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "${ownerLabel.uppercase(Locale.getDefault())} TIMER FINISHED",
                        color = MintAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "$title Complete!",
                    color = TextWhite,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(SteelBg)
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "Completed: $durationFormatted",
                        color = TextMuted,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(vertical = 8.dp)
            ) {
                MechanicalEggTimer(
                    currentMinutes = 0f,
                    isRunning = false,
                    isRinging = true,
                    isInteractive = false,
                    labelTitle = title.take(8),
                    modifier = Modifier.size(200.dp, 230.dp)
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "00:00",
                    color = MintAccent,
                    fontSize = 44.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 2.sp
                )
                Text(
                    text = "TIME'S UP",
                    color = TextMuted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 2.sp
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (isCredited && totalDurationSeconds > 0) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(CreditedCardBg)
                            .border(1.dp, MintAccent.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(MintAccent),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "✓",
                                    color = ObsidianBg,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Logged $durationFormatted to $title",
                                color = MintAccent,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }

                Button(
                    onClick = onStop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MintAccent,
                        contentColor = ObsidianBg
                    )
                ) {
                    Text(
                        text = "Stop / Done",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = onAdd5Minutes,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = SteelBg,
                        contentColor = TextWhite
                    ),
                    border = BorderStroke(0.dp, Color.Transparent)
                ) {
                    Text(
                        text = "+5 Min / Restart",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
