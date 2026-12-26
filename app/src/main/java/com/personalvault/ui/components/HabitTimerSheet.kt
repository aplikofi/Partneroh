package com.personalvault.ui.components

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personalvault.PersonalVaultApp
import com.personalvault.data.local.entity.HabitEntity
import com.personalvault.data.local.entity.TaskEntity
import com.personalvault.data.local.model.TimerCompletionGoal
import com.personalvault.domain.habit.HabitSession
import com.personalvault.domain.habit.HabitSessionMode
import com.personalvault.domain.habit.HabitSessionStatus
import com.personalvault.domain.habit.SessionOwnerType
import com.personalvault.service.habit.HabitSessionService
import com.personalvault.ui.components.form.FormIcons
import com.personalvault.ui.theme.CrispWhite
import com.personalvault.ui.theme.DeepObsidian
import com.personalvault.ui.theme.ElevatedSteel
import com.personalvault.ui.theme.FocusEmerald
import com.personalvault.ui.theme.SlateGraphite
import com.personalvault.ui.theme.SlateGray
import com.personalvault.ui.theme.TacticalAmber
import com.personalvault.ui.util.DateUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

data class ActivityTimerTarget(
    val ownerType: SessionOwnerType,
    val ownerId: Long,
    val title: String,
    val timerDurationMinutes: Int?,
    val timerCompletionGoal: TimerCompletionGoal?,
    val timerCustomGoalMinutes: Int?,
    val targetNumericValue: Double?
)

fun HabitEntity.toTimerTarget(): ActivityTimerTarget = ActivityTimerTarget(
    ownerType = SessionOwnerType.HABIT,
    ownerId = id,
    title = name,
    timerDurationMinutes = timerDurationMinutes,
    timerCompletionGoal = timerCompletionGoal,
    timerCustomGoalMinutes = timerCustomGoalMinutes,
    targetNumericValue = targetNumericValue
)

fun TaskEntity.toTimerTarget(): ActivityTimerTarget = ActivityTimerTarget(
    ownerType = SessionOwnerType.TASK,
    ownerId = id,
    title = name,
    timerDurationMinutes = timerDurationMinutes,
    timerCompletionGoal = timerCompletionGoal,
    timerCustomGoalMinutes = timerCustomGoalMinutes,
    targetNumericValue = targetNumericValue
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitTimerSheet(
    habit: HabitEntity,
    currentLoggedMinutes: Double = 0.0,
    targetDateMillis: Long = DateUtils.getTodayStartOfDayMillis(),
    onSessionSaved: (Double) -> Unit,
    onDismissRequest: () -> Unit,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
) {
    ActivityTimerSheet(
        target = habit.toTimerTarget(),
        currentLoggedMinutes = currentLoggedMinutes,
        targetDateMillis = targetDateMillis,
        onSessionSaved = onSessionSaved,
        onDismissRequest = onDismissRequest,
        sheetState = sheetState
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivityTimerSheet(
    target: ActivityTimerTarget,
    currentLoggedMinutes: Double = 0.0,
    targetDateMillis: Long = DateUtils.getTodayStartOfDayMillis(),
    onSessionSaved: (Double) -> Unit,
    onDismissRequest: () -> Unit,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val sessionManager = remember(context) {
        (context.applicationContext as PersonalVaultApp).container.habitSessionManager
    }

    val sessions by sessionManager.sessions.collectAsStateWithLifecycle()
    val sessionKey = remember(target.ownerType, target.ownerId) {
        HabitSession.keyFor(target.ownerType, target.ownerId)
    }
    val activeSession = sessions[sessionKey]?.takeIf {
        it.mode == HabitSessionMode.TIMER && it.status != HabitSessionStatus.IDLE
    }

    val completionGoalMinutes = if (target.timerCompletionGoal == TimerCompletionGoal.CUSTOM_GOAL) {
        target.timerCustomGoalMinutes ?: 1
    } else {
        target.timerDurationMinutes ?: target.targetNumericValue?.toInt() ?: 25
    }
    val defaultCountdownSeconds = (target.timerDurationMinutes ?: target.targetNumericValue?.toInt() ?: 25)
        .coerceAtLeast(1) * 60

    var draftDurationSeconds by rememberSaveable(sessionKey) {
        mutableIntStateOf(defaultCountdownSeconds)
    }

    var nowElapsedMs by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    var nowWallMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(activeSession?.status, activeSession?.startElapsedRealtimeMs, activeSession?.totalDurationSeconds) {
        nowElapsedMs = SystemClock.elapsedRealtime()
        nowWallMs = System.currentTimeMillis()
        while (activeSession?.isRunning == true) {
            delay(250L)
            nowElapsedMs = SystemClock.elapsedRealtime()
            nowWallMs = System.currentTimeMillis()
        }
    }

    val bootCount = remember(context) { sessionManager.currentBootCount() }
    val isRunning = activeSession?.isRunning == true
    val isPaused = activeSession?.isPaused == true
    val isRinging = activeSession?.isRinging == true || activeSession?.isCompleted == true

    val remainingSeconds = activeSession?.computeRemainingSeconds(nowElapsedMs, nowWallMs, bootCount)
        ?: draftDurationSeconds
    val sessionElapsedSeconds = activeSession?.computeSessionElapsedSeconds(nowElapsedMs, nowWallMs, bootCount)
        ?: 0L

    val displayMinutes = remainingSeconds / 60
    val displaySeconds = remainingSeconds % 60
    val timeFormatted = String.format(Locale.getDefault(), "%02d:%02d", displayMinutes, displaySeconds)

    val loggedMinutesTotal = if (activeSession?.isCredited == true) {
        currentLoggedMinutes
    } else {
        currentLoggedMinutes + (sessionElapsedSeconds / 60.0)
    }.coerceAtLeast(0.0)

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = SlateGraphite,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(top = 20.dp, bottom = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header Row: Name + Close
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = target.title,
                        color = CrispWhite,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Goal: $completionGoalMinutes minutes",
                        color = SlateGray,
                        fontSize = 13.sp
                    )
                }

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(ElevatedSteel)
                        .clickable(onClick = onDismissRequest),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = FormIcons.Close,
                        contentDescription = "Close",
                        tint = CrispWhite,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            MechanicalEggTimer(
                currentMinutes = remainingSeconds / 60f,
                isRunning = isRunning,
                isRinging = isRinging || remainingSeconds == 0,
                isInteractive = activeSession == null,
                labelTitle = target.title.take(8),
                maxMinutes = 120,
                onMinutesChanged = { mins ->
                    if (activeSession == null) {
                        draftDurationSeconds = (mins * 60).toInt().coerceAtLeast(60)
                    }
                },
                modifier = Modifier.size(190.dp, 220.dp)
            )

            Spacer(modifier = Modifier.height(14.dp))

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = timeFormatted,
                    color = CrispWhite,
                    fontSize = 38.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = when {
                        isRinging || remainingSeconds == 0 -> "COMPLETED!"
                        isRunning -> "FOCUSING IN BACKGROUND"
                        isPaused -> "PAUSED"
                        else -> "READY"
                    },
                    color = when {
                        isRinging || remainingSeconds == 0 -> FocusEmerald
                        isRunning -> TacticalAmber
                        else -> SlateGray
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Quick add buttons
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(ElevatedSteel)
                        .clickable {
                            if (activeSession != null) {
                                sessionManager.addTimerSeconds(sessionKey, 60)
                            } else {
                                draftDurationSeconds += 60
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text("+1 min", color = SlateGray, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(ElevatedSteel)
                        .clickable {
                            if (activeSession != null) {
                                sessionManager.addTimerSeconds(sessionKey, 300)
                            } else {
                                draftDurationSeconds += 300
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text("+5 min", color = SlateGray, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            if (isRinging) {
                Button(
                    onClick = {
                        HabitSessionService.dismissRinging(context, sessionKey)
                        onDismissRequest()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(26.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FocusEmerald,
                        contentColor = DeepObsidian
                    )
                ) {
                    Text(
                        text = "Stop Alarm / Done",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = {
                            sessionManager.reset(sessionKey)
                            draftDurationSeconds = defaultCountdownSeconds
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElevatedSteel,
                            contentColor = SlateGray
                        ),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Reset", fontWeight = FontWeight.SemiBold)
                    }

                    Button(
                        onClick = {
                            when {
                                activeSession == null -> {
                                    sessionManager.startTimer(
                                        ownerType = target.ownerType,
                                        ownerId = target.ownerId,
                                        title = target.title,
                                        durationSeconds = draftDurationSeconds,
                                        baselineLoggedMinutes = currentLoggedMinutes,
                                        targetDateMillis = targetDateMillis
                                    )
                                }
                                isRunning -> sessionManager.pause(sessionKey)
                                isPaused -> sessionManager.resume(sessionKey)
                            }
                        },
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isRunning) TacticalAmber else FocusEmerald,
                            contentColor = DeepObsidian
                        ),
                        modifier = Modifier
                            .width(140.dp)
                            .height(48.dp)
                    ) {
                        Text(
                            text = when {
                                isRunning -> "Pause"
                                isPaused -> "Resume"
                                else -> "Start"
                            },
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = {
                        coroutineScope.launch {
                            val savedMins = if (activeSession != null) {
                                sessionManager.saveAndStop(sessionKey) ?: loggedMinutesTotal
                            } else {
                                currentLoggedMinutes
                            }
                            onSessionSaved(savedMins)
                            onDismissRequest()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(26.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FocusEmerald,
                        contentColor = DeepObsidian
                    )
                ) {
                    Text(
                        text = "Save Session (${String.format(Locale.getDefault(), "%.1f", loggedMinutesTotal)}m)",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
