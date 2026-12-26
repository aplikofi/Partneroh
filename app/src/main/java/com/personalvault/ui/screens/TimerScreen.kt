package com.personalvault.ui.screens

import android.app.Activity
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.personalvault.PersonalVaultApp
import com.personalvault.domain.pomodoro.model.PomodoroSessionState
import com.personalvault.domain.pomodoro.model.PomodoroTimer
import com.personalvault.ui.components.AppModule
import com.personalvault.ui.components.MechanicalEggTimer
import com.personalvault.ui.components.ModuleSwitcherPill
import com.personalvault.ui.pomodoro.PomodoroEditorDialog
import com.personalvault.ui.pomodoro.PomodoroViewModel
import java.util.Locale
import kotlin.math.roundToInt

private val ObsidianBg = Color(0xFF0D0E12)
private val CardBg = Color(0xFF16171D)
private val MintAccent = Color(0xFF32D7C0)
private val SteelBg = Color(0xFF22252F)
private val TextWhite = Color(0xFFF5F5F7)
private val TextMuted = Color(0xFF8E92A8)
private val HabitBadgeBg = Color(0xFF122822)

@Composable
fun TimerScreen(
    modifier: Modifier = Modifier,
    onOpenDrawer: () -> Unit = {},
    onNavigateToModule: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val container = remember(context) {
        (context.applicationContext as PersonalVaultApp).container
    }
    val viewModel: PomodoroViewModel = viewModel(
        factory = PomodoroViewModel.provideFactory(
            pomodoroRepository = container.pomodoroRepository,
            habitRepository = container.habitRepository
        )
    )

    val sessionState by viewModel.sessionState.collectAsStateWithLifecycle()
    val savedTimers by viewModel.savedTimers.collectAsStateWithLifecycle()
    val availableHabits by viewModel.availableHabits.collectAsStateWithLifecycle()
    val isEditorOpen by viewModel.isEditorOpen.collectAsStateWithLifecycle()
    val editingTimer by viewModel.editingTimer.collectAsStateWithLifecycle()

    val activity = context as? Activity
    DisposableEffect(sessionState.isRunning) {
        if (sessionState.isRunning) {
            activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    var adHocMinutes by remember { mutableIntStateOf(25) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = ObsidianBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            if (sessionState.isIdle) {
                FloatingActionButton(
                    onClick = viewModel::openCreateEditor,
                    containerColor = MintAccent,
                    contentColor = ObsidianBg,
                    shape = CircleShape,
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(bottom = 56.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "New Pomodoro Timer"
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Header Row with Hamburger Menu
                item(key = "header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onOpenDrawer,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(CardBg)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Menu,
                                contentDescription = "Open Drawer",
                                tint = TextWhite
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Egg Timer",
                                color = TextWhite,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Mechanical focus & pomodoro sessions",
                                color = TextMuted,
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                // Hero Timer Area: Active Session or Idle Mechanical Egg
                item(key = "hero_area") {
                    if (!sessionState.isIdle) {
                        ActiveTimerCard(
                            sessionState = sessionState,
                            onPause = { viewModel.pauseTimer(context) },
                            onResume = { viewModel.resumeTimer(context) },
                            onEnd = { viewModel.endTimer(context) },
                            onAddSeconds = { viewModel.addTime(context, it) }
                        )
                    } else {
                        IdleTimerDialCard(
                            selectedMinutes = adHocMinutes,
                            onMinutesChange = { adHocMinutes = it },
                            onStart = {
                                viewModel.startAdHoc(context, "Focus Block", adHocMinutes)
                            }
                        )
                    }
                }

                // Quick Presets
                if (sessionState.isIdle) {
                    item(key = "quick_presets") {
                        Column {
                            Text(
                                text = "Quick Presets",
                                color = TextWhite,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(savedTimers) { timer ->
                                    QuickPresetChip(
                                        timer = timer,
                                        onStart = { viewModel.startTimer(context, timer) }
                                    )
                                }
                            }
                        }
                    }
                }

                // Saved Named Pomodoro Timers List
                item(key = "saved_timers_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Named Timers",
                            color = TextWhite,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${savedTimers.size} available",
                            color = TextMuted,
                            fontSize = 13.sp
                        )
                    }
                }

                items(
                    items = savedTimers,
                    key = { it.id }
                ) { timer ->
                    val linkedHabit = availableHabits.firstOrNull { it.id == timer.linkedHabitId }
                    SavedTimerCard(
                        timer = timer,
                        linkedHabitName = linkedHabit?.name,
                        isCurrentActive = sessionState.activeTimer?.id == timer.id && !sessionState.isIdle,
                        onStart = { viewModel.startTimer(context, timer) },
                        onEdit = { viewModel.openEditEditor(timer) },
                        onDelete = { viewModel.deleteTimer(timer.id) }
                    )
                }
            }

            // Small 4-Icon Module Switcher Tray positioned above bottom
            ModuleSwitcherPill(
                activeModule = AppModule.POMODORO,
                onNavigateToScreen = onNavigateToModule,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(bottom = 16.dp, end = 16.dp)
            )
        }
    }

    if (isEditorOpen) {
        PomodoroEditorDialog(
            initialTimer = editingTimer,
            availableHabits = availableHabits,
            onDismiss = viewModel::closeEditor,
            onSave = viewModel::saveTimer
        )
    }
}

@Composable
private fun ActiveTimerCard(
    sessionState: PomodoroSessionState,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onEnd: () -> Unit,
    onAddSeconds: (Int) -> Unit
) {
    val timerName = sessionState.activeTimer?.name ?: "Focus Session"
    val minutes = sessionState.remainingSeconds / 60
    val secs = sessionState.remainingSeconds % 60
    val timeFormatted = String.format(Locale.getDefault(), "%02d:%02d", minutes, secs)
    val remainingFractionalMinutes = sessionState.remainingSeconds / 60f

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = CardBg,
        border = androidx.compose.foundation.BorderStroke(1.dp, MintAccent.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = timerName,
                color = TextWhite,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (sessionState.isRinging) "TIME'S UP!" else if (sessionState.isPaused) "PAUSED" else "UNWINDING",
                color = if (sessionState.isRinging) MintAccent else TextMuted,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.sp
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Photorealistic Mechanical Matte-Black Egg Timer
            MechanicalEggTimer(
                currentMinutes = remainingFractionalMinutes,
                isRunning = sessionState.isRunning,
                isRinging = sessionState.isRinging,
                isInteractive = false,
                labelTitle = sessionState.activeTimer?.name?.take(8) ?: "TIMER",
                maxMinutes = (sessionState.totalDurationSeconds / 60).coerceAtLeast(60),
                modifier = Modifier.size(190.dp, 220.dp)
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Tabular Digital Readout Outside Egg
            Text(
                text = timeFormatted,
                color = MintAccent,
                fontSize = 38.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 2.sp
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Quick Extension chips
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TimeAddChip(label = "+1m") { onAddSeconds(60) }
                TimeAddChip(label = "+5m") { onAddSeconds(5 * 60) }
                TimeAddChip(label = "+10m") { onAddSeconds(10 * 60) }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (sessionState.isRunning) {
                    Button(
                        onClick = onPause,
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SteelBg,
                            contentColor = TextWhite
                        )
                    ) {
                        Text("Pause", fontWeight = FontWeight.Bold)
                    }
                } else if (sessionState.isPaused) {
                    Button(
                        onClick = onResume,
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MintAccent,
                            contentColor = ObsidianBg
                        )
                    ) {
                        Text("Resume", fontWeight = FontWeight.Bold)
                    }
                }

                OutlinedButton(
                    onClick = onEnd,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color.Transparent,
                        contentColor = Color(0xFFFF5252)
                    ),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFF5252).copy(alpha = 0.5f))
                ) {
                    Text("End Session", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun IdleTimerDialCard(
    selectedMinutes: Int,
    onMinutesChange: (Int) -> Unit,
    onStart: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = CardBg
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Mechanical Wind Dial",
                color = TextWhite,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Twist egg horizontally to set time",
                color = TextMuted,
                fontSize = 12.sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Photorealistic Interactive Mechanical Egg Timer
            MechanicalEggTimer(
                currentMinutes = selectedMinutes.toFloat(),
                isRunning = false,
                isRinging = false,
                isInteractive = true,
                labelTitle = "TIMER",
                maxMinutes = 120,
                onMinutesChanged = { onMinutesChange(it.roundToInt().coerceIn(1, 120)) },
                modifier = Modifier.size(190.dp, 220.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Digital Readout Outside Egg
            Text(
                text = "${selectedMinutes}:00",
                color = TextWhite,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Minute Selector Steppers & Fine-Tuning
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // -1m fine tuning
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(SteelBg)
                        .clickable { onMinutesChange((selectedMinutes - 1).coerceAtLeast(1)) }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Text(text = "-1m", color = TextWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                listOf(15, 25, 45, 60).forEach { mins ->
                    val isSelected = selectedMinutes == mins
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) MintAccent else SteelBg)
                            .clickable { onMinutesChange(mins) }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "${mins}m",
                            color = if (isSelected) ObsidianBg else TextWhite,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // +1m fine tuning
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(SteelBg)
                        .clickable { onMinutesChange((selectedMinutes + 1).coerceAtMost(120)) }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Text(text = "+1m", color = TextWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Button(
                onClick = onStart,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MintAccent,
                    contentColor = ObsidianBg
                )
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Start Focus ($selectedMinutes min)",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun QuickPresetChip(
    timer: PomodoroTimer,
    onStart: () -> Unit
) {
    val minutes = timer.durationSeconds / 60
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(CardBg)
            .border(1.dp, SteelBg, RoundedCornerShape(12.dp))
            .clickable(onClick = onStart)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = null,
                tint = MintAccent,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Column {
                Text(
                    text = timer.name,
                    color = TextWhite,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${minutes} min",
                    color = TextMuted,
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
private fun SavedTimerCard(
    timer: PomodoroTimer,
    linkedHabitName: String?,
    isCurrentActive: Boolean,
    onStart: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val minutes = timer.durationSeconds / 60
    val secs = timer.durationSeconds % 60
    val durationFormatted = String.format(Locale.getDefault(), "%02d:%02d", minutes, secs)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = CardBg,
        border = if (isCurrentActive) androidx.compose.foundation.BorderStroke(1.dp, MintAccent) else null
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = timer.name,
                    color = TextWhite,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(SteelBg)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = durationFormatted,
                            color = MintAccent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (linkedHabitName != null) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(HabitBadgeBg)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "Habit: $linkedHabitName",
                                color = MintAccent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onStart) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Start",
                        tint = MintAccent
                    )
                }
                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit",
                        tint = TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete",
                        tint = TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TimeAddChip(
    label: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(SteelBg)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            color = MintAccent,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
