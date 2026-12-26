package com.personalvault.ui.alarm

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.personalvault.PersonalVaultApp
import com.personalvault.domain.alarm.model.Alarm
import com.personalvault.domain.alarm.model.ChallengeDifficulty
import com.personalvault.domain.alarm.model.ChallengeType
import com.personalvault.domain.alarm.model.isDayEnabled
import com.personalvault.domain.alarm.model.isRecurring
import com.personalvault.ui.components.AppModule
import com.personalvault.ui.components.CategoryIcons
import com.personalvault.ui.components.ModuleSwitcherPill
import com.personalvault.ui.components.form.FormIcons
import com.personalvault.ui.navigation.AppIcons
import com.personalvault.ui.security.BiometricLockManager
import com.personalvault.ui.util.DateUtils
import kotlinx.coroutines.launch
import java.time.DayOfWeek

private val ObsidianBg = Color(0xFF0D0E12)
private val CardSurface = Color(0xFF16171D)
private val ElevatedPill = Color(0xFF22252F)
private val MintAccent = Color(0xFF32D7C0)
private val OnMint = Color(0xFF003831)
private val CoralRed = Color(0xFFFF5A5F)
private val MutedText = Color(0xFF8E92A2)

private val DAY_LETTERS = listOf(
    DayOfWeek.MONDAY to "M",
    DayOfWeek.TUESDAY to "T",
    DayOfWeek.WEDNESDAY to "W",
    DayOfWeek.THURSDAY to "T",
    DayOfWeek.FRIDAY to "F",
    DayOfWeek.SATURDAY to "S",
    DayOfWeek.SUNDAY to "S"
)

private data class MissingAlarmPermission(
    val title: String,
    val description: String,
    val onEnable: () -> Unit
)

private data class AlarmPermissionStatus(
    val canScheduleExactAlarms: Boolean,
    val canUseFullScreenIntent: Boolean,
    val hasNotificationPermission: Boolean
)

private fun readPermissionStatus(context: Context): AlarmPermissionStatus {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    val exactOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        alarmManager.canScheduleExactAlarms()
    } else {
        true
    }
    val fullScreenOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        notificationManager.canUseFullScreenIntent()
    } else {
        true
    }
    val notificationOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    } else {
        true
    }

    return AlarmPermissionStatus(
        canScheduleExactAlarms = exactOk,
        canUseFullScreenIntent = fullScreenOk,
        hasNotificationPermission = notificationOk
    )
}

@Composable
fun AlarmsScreen(
    onMenuClick: () -> Unit = {},
    onNavigateToModule: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val container = remember(context) {
        (context.applicationContext as PersonalVaultApp).container
    }
    val viewModel: AlarmsViewModel = viewModel(
        factory = AlarmsViewModel.provideFactory(
            alarmCoordinator = container.alarmCoordinator,
            habitRepository = container.habitRepository
        )
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    var permissionStatus by remember(context) { mutableStateOf(readPermissionStatus(context)) }
    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        permissionStatus = readPermissionStatus(context)
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        permissionStatus = readPermissionStatus(context)
    }

    val missingPermissions = remember(permissionStatus, context) {
        buildList {
            if (!permissionStatus.canScheduleExactAlarms && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(
                    MissingAlarmPermission(
                        title = "Exact Alarms Required",
                        description = "Allow exact alarms so wake-up alarms fire on time through Doze mode.",
                        onEnable = {
                            BiometricLockManager.suppressNextRelock()
                            val intent = Intent(
                                Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                Uri.parse("package:${context.packageName}")
                            )
                            context.startActivity(intent)
                        }
                    )
                )
            }
            if (!permissionStatus.canUseFullScreenIntent &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE
            ) {
                add(
                    MissingAlarmPermission(
                        title = "Full-Screen Alarm Alert",
                        description = "Allow full-screen intents to show dismissal puzzles over the lockscreen.",
                        onEnable = {
                            BiometricLockManager.suppressNextRelock()
                            val intent = Intent(
                                Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                                Uri.parse("package:${context.packageName}")
                            )
                            context.startActivity(intent)
                        }
                    )
                )
            }
            if (!permissionStatus.hasNotificationPermission &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
            ) {
                add(
                    MissingAlarmPermission(
                        title = "Notifications Permission",
                        description = "Enable notifications for ringing alerts and Wake-Up Checks.",
                        onEnable = {
                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    )
                )
            }
        }
    }

    val habitNamesById = remember(uiState.availableHabits) {
        uiState.availableHabits.associate { it.id to it.name }
    }
    val use24Hour = remember(context) { DateFormat.is24HourFormat(context) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = ObsidianBg,
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = viewModel::onOpenCreateEditor,
                containerColor = MintAccent,
                contentColor = OnMint,
                shape = CircleShape,
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(bottom = 56.dp)
            ) {
                Icon(
                    imageVector = AppIcons.CenterPlus,
                    contentDescription = "New Alarm",
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
            ) {
            // Top Header & Next-Alarm Banner
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = 12.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(CardSurface)
                        .clickable(onClick = onMenuClick),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = CategoryIcons.Hamburger,
                        contentDescription = "Open Menu",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Text(
                    text = "Alarms",
                    color = Color.White,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
            }

            // Next-Alarm Pill
            Surface(
                color = ElevatedPill,
                shape = RoundedCornerShape(50),
                modifier = Modifier.padding(bottom = 14.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = FormIcons.Bell,
                        contentDescription = null,
                        tint = MintAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = uiState.nextAlarmCountdownText ?: "No active alarms",
                        color = if (uiState.nextAlarmCountdownText != null) MintAccent else MutedText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (missingPermissions.isNotEmpty()) {
                    item(key = "permissions_banner") {
                        PermissionPreflightBanner(missingPermissions = missingPermissions)
                    }
                }

                if (uiState.alarms.isEmpty()) {
                    item(key = "empty_state") {
                        EmptyAlarmsCard(onCreateClick = viewModel::onOpenCreateEditor)
                    }
                } else {
                    items(
                        items = uiState.alarms,
                        key = { it.id }
                    ) { alarm ->
                        AlarmCard(
                            alarm = alarm,
                            use24Hour = use24Hour,
                            linkedHabitTitle = alarm.linkedHabitId?.let { habitNamesById[it] },
                            onToggle = { enabled -> viewModel.onToggleAlarm(alarm.id, enabled) },
                            onClick = { viewModel.onOpenEditEditor(alarm) },
                            onDelete = {
                                viewModel.onDeleteAlarm(alarm)
                                coroutineScope.launch {
                                    val result = snackbarHostState.showSnackbar(
                                        message = "Alarm deleted",
                                        actionLabel = "Undo",
                                        duration = SnackbarDuration.Short
                                    )
                                    if (result == SnackbarResult.ActionPerformed) {
                                        viewModel.onRestoreAlarm(alarm)
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }

        ModuleSwitcherPill(
            activeModule = AppModule.ALARMS,
            onNavigateToScreen = onNavigateToModule,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(bottom = 16.dp, end = 16.dp)
        )
    }
}

    val editorState = uiState.editorState
    if (editorState != null) {
        AlarmEditorSheet(
            editorState = editorState,
            availableHabits = uiState.availableHabits,
            onDismiss = viewModel::onDismissEditor,
            onSave = viewModel::onSaveAlarm
        )
    }
}

@Composable
private fun PermissionPreflightBanner(
    missingPermissions: List<MissingAlarmPermission>
) {
    Surface(
        color = CardSurface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, CoralRed.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(CoralRed.copy(alpha = 0.18f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "ACTION NEEDED",
                        color = CoralRed,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp
                    )
                }
                Text(
                    text = "Alarm Reliability Permissions",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            missingPermissions.forEach { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ElevatedPill)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.title,
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = item.description,
                            color = MutedText,
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                    }
                    Button(
                        onClick = item.onEnable,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MintAccent,
                            contentColor = OnMint
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text(
                            text = "Enable",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AlarmCard(
    alarm: Alarm,
    use24Hour: Boolean,
    linkedHabitTitle: String?,
    onToggle: (Boolean) -> Unit,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val formattedTime = remember(alarm.hour, alarm.minute, use24Hour) {
        DateUtils.formatTime(alarm.hour, alarm.minute, use24Hour)
    }

    val challengeBadge = remember(alarm.challengeType, alarm.challengeDifficulty, alarm.challengeCount) {
        val typeLabel = when (alarm.challengeType) {
            ChallengeType.MATH -> "Math"
            ChallengeType.MEMORY_GRID -> "Memory Grid"
        }
        val diffLabel = when (alarm.challengeDifficulty) {
            ChallengeDifficulty.EASY -> "Easy"
            ChallengeDifficulty.MEDIUM -> "Medium"
            ChallengeDifficulty.HARD -> "Hard"
        }
        "$typeLabel • $diffLabel ×${alarm.challengeCount}"
    }

    Surface(
        color = CardSurface,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = formattedTime,
                        color = if (alarm.isEnabled) Color.White else MutedText,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                    if (alarm.label.isNotBlank()) {
                        Text(
                            text = alarm.label,
                            color = if (alarm.isEnabled) Color.White.copy(alpha = 0.85f) else MutedText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(
                        checked = alarm.isEnabled,
                        onCheckedChange = onToggle,
                        colors = mintSwitchColors()
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = FormIcons.Delete,
                            contentDescription = "Delete Alarm",
                            tint = CoralRed.copy(alpha = 0.85f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // 7-day indicator row or "One-time"
            if (!alarm.isRecurring) {
                Text(
                    text = "One-time",
                    color = MutedText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DAY_LETTERS.forEach { (day, letter) ->
                        val active = alarm.isDayEnabled(day)
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) MintAccent.copy(alpha = 0.2f) else ElevatedPill
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = letter,
                                color = if (active) MintAccent else MutedText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Metadata Badges
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetadataBadge(text = challengeBadge, accent = false)
                if (alarm.wakeUpCheckDelayMinutes > 0) {
                    MetadataBadge(text = "${alarm.wakeUpCheckDelayMinutes}m check", accent = true)
                }
                if (!linkedHabitTitle.isNullOrBlank()) {
                    MetadataBadge(text = linkedHabitTitle, accent = true)
                }
            }
        }
    }
}

@Composable
private fun MetadataBadge(
    text: String,
    accent: Boolean
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(ElevatedPill)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            text = text,
            color = if (accent) MintAccent else Color.White.copy(alpha = 0.88f),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun EmptyAlarmsCard(
    onCreateClick: () -> Unit
) {
    Surface(
        color = CardSurface,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(ElevatedPill),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = AppIcons.Alarm,
                    contentDescription = null,
                    tint = MintAccent,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = "No Puzzle Alarms Yet",
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Create an offline alarm with math or memory challenges and Wake-Up Check verification.",
                color = MutedText,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onCreateClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MintAccent,
                    contentColor = OnMint
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(text = "Create Alarm", fontWeight = FontWeight.Bold)
            }
        }
    }
}

