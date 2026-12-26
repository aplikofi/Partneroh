package com.personalvault.ui.pomodoro

import android.content.Context
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personalvault.PersonalVaultApp
import com.personalvault.service.pomodoro.PomodoroService
import com.personalvault.ui.components.MechanicalEggTimer
import com.personalvault.ui.security.BiometricLockManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

private val ObsidianBg = Color(0xFF0D0E12)
private val CardBg = Color(0xFF16171D)
private val MintAccent = Color(0xFF32D7C0)
private val SteelBg = Color(0xFF22252F)
private val TextWhite = Color(0xFFF5F5F7)
private val TextMuted = Color(0xFF8E92A8)
private val HabitCardBg = Color(0xFF122822)

class PomodoroAlarmActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Wake screen and display directly over lockscreen without prompting biometric lock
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

        setContent {
            val sessionState by PomodoroService.sessionState.collectAsStateWithLifecycle()
            var habitName by remember { mutableStateOf<String?>(null) }

            val linkedHabitId = sessionState.activeTimer?.linkedHabitId
            LaunchedEffect(linkedHabitId) {
                if (linkedHabitId != null && linkedHabitId > 0) {
                    val habit = withContext(Dispatchers.IO) {
                        val app = applicationContext as? PersonalVaultApp
                        app?.container?.habitRepository?.getHabitById(linkedHabitId)
                    }
                    habitName = habit?.name
                }
            }

            BackHandler {
                dismissAndFinish()
            }

            PomodoroAlarmScreen(
                timerName = sessionState.activeTimer?.name ?: "Focus Session",
                totalDurationSeconds = sessionState.totalDurationSeconds,
                linkedHabitName = habitName,
                onStop = {
                    dismissAndFinish()
                },
                onRestartOrAdd5 = {
                    BiometricLockManager.suppressNextRelock()
                    PomodoroService.addTime(this, 5 * 60)
                    finish()
                }
            )
        }
    }

    private fun dismissAndFinish() {
        BiometricLockManager.suppressNextRelock()
        PomodoroService.dismissRinging(this)
        finish()
    }
}

@Composable
fun PomodoroAlarmScreen(
    timerName: String,
    totalDurationSeconds: Int,
    linkedHabitName: String?,
    onStop: () -> Unit,
    onRestartOrAdd5: () -> Unit,
    modifier: Modifier = Modifier
) {
    val totalMinutes = totalDurationSeconds / 60
    val totalSecs = totalDurationSeconds % 60
    val durationFormatted = String.format(Locale.getDefault(), "%02d:%02d", totalMinutes, totalSecs)

    val infiniteTransition = rememberInfiniteTransition(label = "EggPulse")
    val scale by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "EggScale"
    )
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "EggGlow"
    )

    Surface(
        modifier = modifier.fillMaxSize(),
        color = ObsidianBg
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Section: Tag and Completed Title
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
                        text = "POMODORO FINISHED",
                        color = MintAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "$timerName Complete!",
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

            // Center Section: Photorealistic Mechanical Egg at 00:00 with digital readout outside
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(vertical = 8.dp)
            ) {
                MechanicalEggTimer(
                    currentMinutes = 0f,
                    isRunning = false,
                    isRinging = true,
                    isInteractive = false,
                    labelTitle = timerName.take(8),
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

            // Bottom Section: Linked Habit badge & Actions
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (linkedHabitName != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(HabitCardBg)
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
                                text = "Credited $durationFormatted to $linkedHabitName",
                                color = MintAccent,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }

                // Primary Action: Prominent Mint "Stop / Done" button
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

                // Secondary Action: "+5 Min / Restart"
                OutlinedButton(
                    onClick = onRestartOrAdd5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = SteelBg,
                        contentColor = TextWhite
                    ),
                    border = null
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

