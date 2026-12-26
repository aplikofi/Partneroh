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
import androidx.compose.runtime.mutableStateOf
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
import com.personalvault.data.local.model.StopwatchGoalType
import com.personalvault.domain.habit.HabitSession
import com.personalvault.domain.habit.HabitSessionMode
import com.personalvault.domain.habit.HabitSessionStatus
import com.personalvault.domain.habit.SessionOwnerType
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

data class ActivityStopwatchTarget(
    val ownerType: SessionOwnerType,
    val ownerId: Long,
    val title: String,
    val stopwatchGoalType: StopwatchGoalType?,
    val stopwatchTargetValue: Double?
)

fun HabitEntity.toStopwatchTarget(): ActivityStopwatchTarget = ActivityStopwatchTarget(
    ownerType = SessionOwnerType.HABIT,
    ownerId = id,
    title = name,
    stopwatchGoalType = stopwatchGoalType,
    stopwatchTargetValue = stopwatchTargetValue
)

fun TaskEntity.toStopwatchTarget(): ActivityStopwatchTarget = ActivityStopwatchTarget(
    ownerType = SessionOwnerType.TASK,
    ownerId = id,
    title = name,
    stopwatchGoalType = stopwatchGoalType,
    stopwatchTargetValue = stopwatchTargetValue
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitStopwatchSheet(
    habit: HabitEntity,
    currentLoggedValue: Double = 0.0,
    targetDateMillis: Long = DateUtils.getTodayStartOfDayMillis(),
    onSessionSaved: (Double) -> Unit,
    onSaveDirectValue: (Double) -> Unit,
    onDismissRequest: () -> Unit,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
) {
    ActivityStopwatchSheet(
        target = habit.toStopwatchTarget(),
        currentLoggedValue = currentLoggedValue,
        targetDateMillis = targetDateMillis,
        onSessionSaved = onSessionSaved,
        onSaveDirectValue = onSaveDirectValue,
        onDismissRequest = onDismissRequest,
        sheetState = sheetState
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivityStopwatchSheet(
    target: ActivityStopwatchTarget,
    currentLoggedValue: Double = 0.0,
    targetDateMillis: Long = DateUtils.getTodayStartOfDayMillis(),
    onSessionSaved: (Double) -> Unit,
    onSaveDirectValue: (Double) -> Unit,
    onDismissRequest: () -> Unit,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val sessionManager = remember(context) {
        (context.applicationContext as PersonalVaultApp).container.habitSessionManager
    }

    val goalType = target.stopwatchGoalType ?: StopwatchGoalType.ANY_ACTIVITY
    val sessions by sessionManager.sessions.collectAsStateWithLifecycle()
    val sessionKey = remember(target.ownerType, target.ownerId) {
        HabitSession.keyFor(target.ownerType, target.ownerId)
    }
    val activeSession = sessions[sessionKey]?.takeIf {
        it.mode == HabitSessionMode.STOPWATCH && it.status != HabitSessionStatus.IDLE
    }

    var baselineCleared by rememberSaveable(sessionKey) { mutableStateOf(false) }
    var draftSessionCount by rememberSaveable(sessionKey) {
        mutableIntStateOf(
            if (goalType == StopwatchGoalType.SESSION_GOAL) currentLoggedValue.toInt().coerceAtLeast(1) else 1
        )
    }

    val effectiveBaseline = if (baselineCleared) 0.0 else currentLoggedValue

    var nowElapsedMs by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    var nowWallMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(activeSession?.status, activeSession?.startElapsedRealtimeMs) {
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

    val elapsedSeconds = activeSession?.computeTotalDisplaySeconds(nowElapsedMs, nowWallMs, bootCount)
        ?: if (goalType == StopwatchGoalType.SESSION_GOAL) 0L else effectiveBaseline.toLong().coerceAtLeast(0L)
    val sessionCount = activeSession?.sessionCount ?: draftSessionCount

    val hours = elapsedSeconds / 3600
    val minutes = (elapsedSeconds % 3600) / 60
    val seconds = elapsedSeconds % 60
    val timeFormatted = String.format(Locale.getDefault(), "%02d:%02d:%02d", hours, minutes, seconds)

    val subtitle = when (goalType) {
        StopwatchGoalType.ANY_ACTIVITY -> "Goal: Any activity"
        StopwatchGoalType.TIME_GOAL -> "Goal: ${(target.stopwatchTargetValue ?: 60.0).toInt() / 60} minutes"
        StopwatchGoalType.SESSION_GOAL -> "Goal: ${(target.stopwatchTargetValue ?: 1.0).toInt()} sessions"
    }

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
            // Header Row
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
                        text = subtitle,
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

            Spacer(modifier = Modifier.height(32.dp))

            // Digital Stopwatch Display
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(ElevatedSteel)
                    .padding(horizontal = 28.dp, vertical = 20.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = timeFormatted,
                        color = CrispWhite,
                        fontSize = 42.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = buildString {
                            append("Session $sessionCount")
                            if (isRunning) append(" • Running in background")
                            else if (isPaused) append(" • Paused")
                        },
                        color = if (isRunning) FocusEmerald else TacticalAmber,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Control Buttons
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = {
                        sessionManager.reset(sessionKey)
                        baselineCleared = true
                        draftSessionCount = 1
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
                                sessionManager.startStopwatch(
                                    ownerType = target.ownerType,
                                    ownerId = target.ownerId,
                                    title = target.title,
                                    stopwatchGoalType = goalType,
                                    baselineLoggedValue = effectiveBaseline,
                                    initialSessionCount = draftSessionCount,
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
                        .width(130.dp)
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

                Button(
                    onClick = {
                        if (activeSession != null) {
                            sessionManager.incrementLap(
                                ownerType = target.ownerType,
                                ownerId = target.ownerId,
                                title = target.title,
                                stopwatchGoalType = goalType,
                                currentBaselineCount = draftSessionCount,
                                targetDateMillis = targetDateMillis
                            )
                        } else {
                            draftSessionCount += 1
                        }
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElevatedSteel,
                        contentColor = CrispWhite
                    ),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("+1 Lap", fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            Button(
                onClick = {
                    coroutineScope.launch {
                        if (activeSession != null) {
                            val saved = sessionManager.saveAndStop(sessionKey) ?: 0.0
                            onSessionSaved(saved)
                        } else {
                            val directVal = if (goalType == StopwatchGoalType.SESSION_GOAL) {
                                sessionCount.toDouble()
                            } else {
                                effectiveBaseline
                            }
                            onSaveDirectValue(directVal)
                        }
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
                    text = if (goalType == StopwatchGoalType.SESSION_GOAL) {
                        "Save ($sessionCount sessions)"
                    } else {
                        "Save (${elapsedSeconds / 60}m ${elapsedSeconds % 60}s)"
                    },
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
