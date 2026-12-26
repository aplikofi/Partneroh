package com.personalvault.ui.screens.settings

import android.Manifest
import android.app.Activity
import android.app.TimePickerDialog
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.personalvault.PersonalVaultApp
import com.personalvault.data.preferences.AppPreferencesRepository
import com.personalvault.data.preferences.AppPreferencesState
import com.personalvault.data.preferences.QuickActionOption
import com.personalvault.data.preferences.SUPPORTED_CURRENCIES
import com.personalvault.ui.security.BiometricLockManager
import com.personalvault.ui.theme.ExpenseRed
import com.personalvault.ui.theme.FocusEmerald
import com.personalvault.ui.theme.OnPrimaryMint
import com.personalvault.ui.theme.WarningAmber
import com.personalvault.ui.util.DateUtils
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private enum class DestructiveActionType {
    CLEAR_MONEY,
    CLEAR_HABITS,
    RESET_ALL
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    initialOpenBackups: Boolean = false,
    onBack: () -> Unit,
    onNavigateToCategories: () -> Unit,
    onNavigateToHabitsSorting: () -> Unit,
    onNavigateToCustomizeOverview: () -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val container = remember(context) {
        (context.applicationContext as PersonalVaultApp).container
    }
    val viewModel: SettingsViewModel = viewModel(
        factory = SettingsViewModel.provideFactory(
            preferencesRepository = container.preferencesRepository,
            dataManager = container.dataManager,
            notificationSoundHelper = container.notificationSoundHelper
        )
    )

    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val isPreviewPlaying by viewModel.isPreviewPlaying.collectAsStateWithLifecycle()

    val notificationSoundTitle = remember(prefs.notificationSoundUri) {
        container.notificationSoundHelper.resolveNotificationTitle(prefs.notificationSoundUri)
    }

    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose {
            viewModel.stopNotificationSoundPreview()
        }
    }

    var showLanguageSheet by remember { mutableStateOf(false) }
    var showFirstDaySheet by remember { mutableStateOf(false) }
    var showHabitsDefaultSheet by remember { mutableStateOf(false) }
    var showMoneyDefaultSheet by remember { mutableStateOf(false) }
    var showCurrencySheet by remember { mutableStateOf(false) }
    var showExchangeRatesSheet by remember { mutableStateOf(false) }
    var showBillRemindersSheet by remember { mutableStateOf(false) }
    var showBackupsSheet by remember(initialOpenBackups) { mutableStateOf(initialOpenBackups) }
    var showManageDataSheet by remember { mutableStateOf(false) }
    var showQuickActionsSheet by remember { mutableStateOf(false) }

    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }
    var pendingDestructiveAction by remember { mutableStateOf<DestructiveActionType?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            Toast.makeText(
                context,
                "Notification permission is needed to display alerts",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val ringtoneLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            @Suppress("DEPRECATION")
            val uri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            } else {
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            val title = if (uri != null) {
                runCatching {
                    RingtoneManager.getRingtone(context, uri)?.getTitle(context)
                }.getOrNull()?.takeIf { it.isNotBlank() } ?: "Custom tone"
            } else {
                "Silent"
            }
            viewModel.onAlarmSoundPicked(uri?.toString(), title)
        }
    }

    val notificationRingtoneLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            @Suppress("DEPRECATION")
            val uri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            } else {
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            viewModel.onNotificationSoundPicked(uri?.toString(), context)
        }
    }

    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportFullBackup(context, uri)
        }
    }

    val openBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pendingRestoreUri = uri
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is SettingsEvent.ShowMessage -> {
                    Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
                }
                is SettingsEvent.ShareCsvFile -> {
                    BiometricLockManager.suppressNextRelock()
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/csv"
                        putExtra(Intent.EXTRA_STREAM, event.uri)
                        putExtra(Intent.EXTRA_SUBJECT, event.fileName)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    val chooser = Intent.createChooser(shareIntent, "Export CSV Transactions")
                    runCatching { context.startActivity(chooser) }
                        .onFailure {
                            Toast.makeText(context, "Saved CSV: ${event.fileName}", Toast.LENGTH_SHORT).show()
                        }
                }
            }
        }
    }

    val bgColor = MaterialTheme.colorScheme.background
    val cardColor = MaterialTheme.colorScheme.surface
    val titleColor = MaterialTheme.colorScheme.onBackground
    val subtitleColor = MaterialTheme.colorScheme.onSurfaceVariant

    val activeCurrency = SUPPORTED_CURRENCIES.firstOrNull { it.code == prefs.currencyCode }
        ?: SUPPORTED_CURRENCIES.first()
    val firstDayLabel = if (prefs.firstDayOfWeek == DayOfWeek.MONDAY) "Monday" else "Sunday"
    val billReminderLabel = if (prefs.billRemindersEnabled) {
        DateUtils.formatTime(
            hour = prefs.billReminderHour,
            minute = prefs.billReminderMinute,
            use24HourTime = prefs.use24HourTime
        )
    } else {
        "Off"
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = bgColor,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(bgColor)
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Back",
                        tint = titleColor,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Settings",
                        color = titleColor,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.width(48.dp))
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(top = 6.dp, bottom = 36.dp)
            ) {
                // APPEARANCE
                item {
                    SettingsSectionHeader("APPEARANCE")
                    SettingsGroupCard(cardColor = cardColor) {
                        SettingsSwitchRow(
                            icon = SettingsIcons.HalfMoon,
                            title = "Dark mode",
                            checked = prefs.isDarkMode,
                            onCheckedChange = viewModel::setDarkMode
                        )
                    }
                }

                // GENERAL
                item {
                    SettingsSectionHeader("GENERAL")
                    SettingsGroupCard(cardColor = cardColor) {
                        SettingsSwitchRow(
                            icon = Icons.Filled.Lock,
                            title = "Passcode & biometric lock",
                            subtitle = "Require fingerprint or device lock when opening app",
                            checked = prefs.isBiometricLockEnabled,
                            onCheckedChange = { target ->
                                viewModel.onToggleBiometricLock(activity, target)
                            }
                        )
                        SettingsRowDivider()
                        SettingsNavRow(
                            icon = SettingsIcons.Globe,
                            title = "Language",
                            valueText = "English",
                            onClick = { showLanguageSheet = true }
                        )
                        SettingsRowDivider()
                        SettingsNavRow(
                            icon = SettingsIcons.Calendar,
                            title = "First day of week",
                            valueText = firstDayLabel,
                            onClick = { showFirstDaySheet = true }
                        )
                        SettingsRowDivider()
                        SettingsSwitchRow(
                            icon = SettingsIcons.CalendarClock,
                            title = "24-Hour Time",
                            checked = prefs.use24HourTime,
                            onCheckedChange = viewModel::setUse24HourTime
                        )
                        SettingsRowDivider()
                        SettingsSwitchRow(
                            icon = SettingsIcons.BellRing,
                            title = "Achievement Popups",
                            subtitle = "Show a popup when an achievement is unlocked.",
                            checked = prefs.achievementPopupsEnabled,
                            onCheckedChange = viewModel::setAchievementPopupsEnabled
                        )
                    }
                }

                // SOUNDS & HAPTICS
                item {
                    SettingsSectionHeader("SOUNDS & HAPTICS")
                    SettingsGroupCard(cardColor = cardColor) {
                        SettingsSwitchRow(
                            icon = SettingsIcons.Vibrate,
                            title = "Vibration on Tap",
                            checked = prefs.vibrationOnTap,
                            onCheckedChange = { viewModel.setVibrationOnTap(it, context) }
                        )
                        SettingsRowDivider()
                        SettingsSwitchRow(
                            icon = Icons.Filled.Notifications,
                            title = "Completion sound",
                            subtitle = "Play a sound when you complete any activity.",
                            checked = prefs.completionSoundEnabled,
                            onCheckedChange = { viewModel.setCompletionSoundEnabled(it, context) }
                        )
                        SettingsRowDivider()
                        SettingsSwitchRow(
                            icon = SettingsIcons.VolumeUp,
                            title = "Goal & Achievement Sound",
                            subtitle = "Play a sound when a goal is achieved or an achievement is unlocked.",
                            checked = prefs.goalAchievementSoundEnabled,
                            onCheckedChange = { viewModel.setGoalAchievementSoundEnabled(it, context) }
                        )
                        SettingsRowDivider()
                        SettingsNotificationSoundRow(
                            icon = Icons.Filled.Notifications,
                            title = "Notification Sound",
                            subtitle = "Sound for habit, task reminders and timer alerts.",
                            valueText = notificationSoundTitle,
                            isPreviewPlaying = isPreviewPlaying,
                            onPreviewClick = {
                                viewModel.toggleNotificationSoundPreview()
                            },
                            onClick = {
                                BiometricLockManager.suppressNextRelock()
                                val existingUri = prefs.notificationSoundUri?.let { Uri.parse(it) }
                                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                                val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_NOTIFICATION)
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Select Notification Sound")
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, existingUri)
                                }
                                notificationRingtoneLauncher.launch(intent)
                            }
                        )
                        SettingsRowDivider()
                        SettingsNavRow(
                            icon = SettingsIcons.AlarmClock,
                            title = "Alarm Sound",
                            subtitle = "Sound for full-screen wake-up alarms.",
                            valueText = prefs.alarmSoundTitle,
                            onClick = {
                                BiometricLockManager.suppressNextRelock()
                                val existingUri = prefs.alarmSoundUri?.let { Uri.parse(it) }
                                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                                val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Select Alarm Sound")
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, true)
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, existingUri)
                                }
                                ringtoneLauncher.launch(intent)
                            }
                        )
                    }
                }

                // HABITS & TASKS
                item {
                    SettingsSectionHeader("HABITS & TASKS")
                    SettingsGroupCard(cardColor = cardColor) {
                        SettingsSwitchRow(
                            icon = SettingsIcons.EyeOff,
                            title = "Hide Completed Activities",
                            subtitle = "When enabled, your lists show only incomplete items by default.",
                            checked = prefs.hideCompletedActivities,
                            onCheckedChange = viewModel::setHideCompletedActivities
                        )
                        SettingsRowDivider()
                        SettingsNavRow(
                            icon = SettingsIcons.Grid,
                            title = "Categories",
                            onClick = onNavigateToCategories
                        )
                        SettingsRowDivider()
                        SettingsNavRow(
                            icon = SettingsIcons.ListBullets,
                            title = "Reorder Habits",
                            onClick = onNavigateToHabitsSorting
                        )
                        SettingsRowDivider()
                        SettingsNavRow(
                            icon = Icons.Filled.Home,
                            title = "Default Screen",
                            subtitle = "Choose which screen opens first.",
                            valueText = prefs.habitsDefaultScreen,
                            onClick = { showHabitsDefaultSheet = true }
                        )
                    }
                }

                // EXPENSES
                item {
                    SettingsSectionHeader("EXPENSES")
                    SettingsGroupCard(cardColor = cardColor) {
                        SettingsNavRow(
                            icon = SettingsIcons.Grid,
                            title = "Categories",
                            onClick = onNavigateToCategories
                        )
                        SettingsRowDivider()
                        SettingsNavRow(
                            icon = SettingsIcons.CurrencySwap,
                            title = "Currency Symbol",
                            valueText = "${activeCurrency.symbol} (${activeCurrency.code})",
                            onClick = { showCurrencySheet = true }
                        )
                        SettingsRowDivider()
                        SettingsNavRow(
                            icon = SettingsIcons.TrendLine,
                            title = "Exchange Rates",
                            subtitle = "Manage currency conversion rates",
                            onClick = { showExchangeRatesSheet = true }
                        )
                        SettingsRowDivider()
                        SettingsSwitchRow(
                            icon = SettingsIcons.PieChart,
                            title = "Budget alerts",
                            subtitle = "At 80% and when a budget goes over",
                            checked = prefs.budgetAlertsEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                                    != PackageManager.PERMISSION_GRANTED
                                ) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                                viewModel.setBudgetAlertsEnabled(enabled, context)
                            }
                        )
                        SettingsRowDivider()
                        SettingsNavRow(
                            icon = Icons.Filled.Notifications,
                            title = "Bill reminders",
                            valueText = billReminderLabel,
                            onClick = { showBillRemindersSheet = true }
                        )
                        SettingsRowDivider()
                        SettingsNavRow(
                            icon = SettingsIcons.CloudDownload,
                            title = "Export CSV",
                            onClick = { viewModel.exportCsv(context) }
                        )
                        SettingsRowDivider()
                        SettingsNavRow(
                            icon = Icons.Filled.Home,
                            title = "Default Screen",
                            subtitle = "Choose which screen opens first.",
                            valueText = prefs.moneyDefaultScreen,
                            onClick = { showMoneyDefaultSheet = true }
                        )
                    }
                }

                // DATA & BACKUP
                item {
                    SettingsSectionHeader("DATA & BACKUP")
                    SettingsGroupCard(cardColor = cardColor) {
                        SettingsNavRow(
                            icon = SettingsIcons.CloudUpload,
                            title = "Backups",
                            onClick = { showBackupsSheet = true }
                        )
                        SettingsRowDivider()
                        SettingsNavRow(
                            icon = SettingsIcons.Trash,
                            title = "Manage Data",
                            onClick = { showManageDataSheet = true }
                        )
                        SettingsRowDivider()
                        SettingsNavRow(
                            icon = SettingsIcons.GridPlus,
                            title = "Customize Quick Actions",
                            onClick = { showQuickActionsSheet = true }
                        )
                    }
                }

                // NOTIFICATIONS
                item {
                    SettingsSectionHeader("NOTIFICATIONS")
                    SettingsGroupCard(cardColor = cardColor) {
                        SettingsNavRow(
                            icon = Icons.Filled.Notifications,
                            title = "Notification Settings",
                            subtitle = "Troubleshoot notification issues",
                            onClick = { viewModel.openAppNotificationSettings(context) }
                        )
                    }
                }

                // ABOUT (Strictly offline-safe: omits Play Store & third-party promotional cards)
                item {
                    SettingsSectionHeader("ABOUT")
                    SettingsGroupCard(cardColor = cardColor) {
                        SettingsNavRow(
                            icon = SettingsIcons.FeedbackChat,
                            title = "Suggestions",
                            onClick = {
                                BiometricLockManager.suppressNextRelock()
                                val mailIntent = Intent(Intent.ACTION_SENDTO).apply {
                                    data = Uri.parse("mailto:")
                                    putExtra(Intent.EXTRA_SUBJECT, "Personal Vault Feedback")
                                }
                                val shareFallback = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "Personal Vault Feedback")
                                    putExtra(Intent.EXTRA_TEXT, "Feedback for Personal Vault:")
                                }
                                runCatching {
                                    context.startActivity(mailIntent)
                                }.recoverCatching {
                                    context.startActivity(Intent.createChooser(shareFallback, "Send Feedback"))
                                }.onFailure {
                                    Toast.makeText(
                                        context,
                                        "No messaging app available on this device",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        )
                        SettingsRowDivider()
                        SettingsNavRow(
                            icon = Icons.Filled.Share,
                            title = "Share this app",
                            onClick = {
                                BiometricLockManager.suppressNextRelock()
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "Personal Vault — private offline tracker for Habits, Tasks, Budgets & Net Worth."
                                    )
                                }
                                runCatching {
                                    context.startActivity(Intent.createChooser(intent, "Share Personal Vault"))
                                }.onFailure {
                                    Toast.makeText(context, "Unable to open share sheet", Toast.LENGTH_SHORT).show()
                                }
                            }
                        )
                    }
                }
            }

            if (isBusy) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.45f)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(cardColor)
                            .padding(horizontal = 24.dp, vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(color = FocusEmerald)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Processing vault data...",
                            color = titleColor,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }

    // --- Modal Pickers & Sub-flows ---

    if (showLanguageSheet) {
        SingleOptionPickerSheet(
            title = "Language",
            options = listOf("English" to "English (Default · Offline ready)"),
            selectedValue = "English",
            onSelect = { showLanguageSheet = false },
            onDismiss = { showLanguageSheet = false }
        )
    }

    if (showFirstDaySheet) {
        SingleOptionPickerSheet(
            title = "First day of week",
            options = listOf(
                DayOfWeek.SUNDAY.name to "Sunday",
                DayOfWeek.MONDAY.name to "Monday"
            ),
            selectedValue = prefs.firstDayOfWeek.name,
            onSelect = { picked ->
                viewModel.setFirstDayOfWeek(
                    if (picked == DayOfWeek.MONDAY.name) DayOfWeek.MONDAY else DayOfWeek.SUNDAY
                )
                showFirstDaySheet = false
            },
            onDismiss = { showFirstDaySheet = false }
        )
    }

    if (showHabitsDefaultSheet) {
        SingleOptionPickerSheet(
            title = "Habits & Tasks Default Screen",
            options = listOf(
                "Today" to "Today — Unified daily habits & tasks schedule",
                "Habits" to "Habits — Weekly & overall habit consistency view"
            ),
            selectedValue = prefs.habitsDefaultScreen,
            onSelect = { picked ->
                viewModel.setHabitsDefaultScreen(picked)
                showHabitsDefaultSheet = false
            },
            onDismiss = { showHabitsDefaultSheet = false }
        )
    }

    if (showMoneyDefaultSheet) {
        SingleOptionPickerSheet(
            title = "Expenses Default Screen",
            options = listOf(
                "Overview" to "Overview — Balance chart, cash flow & budgets",
                "Transactions" to "Transactions — Full ledger & statistics hub",
                "Accounts" to "Accounts — Accounts, balances & debts",
                "Budgets" to "Budgets — Active category spending limits"
            ),
            selectedValue = prefs.moneyDefaultScreen,
            onSelect = { picked ->
                viewModel.setMoneyDefaultScreen(picked)
                showMoneyDefaultSheet = false
            },
            onDismiss = { showMoneyDefaultSheet = false }
        )
    }

    if (showCurrencySheet) {
        ModalBottomSheet(
            onDismissRequest = { showCurrencySheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = cardColor,
            contentColor = titleColor
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "Currency Symbol",
                    color = titleColor,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Used as the default currency for new accounts and empty summaries",
                    color = subtitleColor,
                    fontSize = 13.sp
                )
                Spacer(modifier = Modifier.height(14.dp))

                SUPPORTED_CURRENCIES.forEach { option ->
                    val isSelected = option.code == prefs.currencyCode
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.surfaceVariant else bgColor
                            )
                            .border(
                                width = 1.dp,
                                color = if (isSelected) FocusEmerald else MaterialTheme.colorScheme.outline,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable {
                                viewModel.setCurrencyCode(option.code)
                                showCurrencySheet = false
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = option.symbol,
                            color = FocusEmerald,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.width(30.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = option.code,
                                color = titleColor,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = option.name,
                                color = subtitleColor,
                                fontSize = 12.sp
                            )
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = FocusEmerald,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (showExchangeRatesSheet) {
        ExchangeRatesSheet(
            currentRates = prefs.parsedExchangeRates,
            onSave = { updatedMap ->
                viewModel.saveExchangeRates(updatedMap)
                showExchangeRatesSheet = false
            },
            onDismiss = { showExchangeRatesSheet = false }
        )
    }

    if (showBillRemindersSheet) {
        BillRemindersSheet(
            prefs = prefs,
            onApply = { enabled, hour, minute ->
                if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED
                ) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                viewModel.updateBillReminders(enabled, hour, minute, context)
                showBillRemindersSheet = false
            },
            onDismiss = { showBillRemindersSheet = false }
        )
    }

    if (showBackupsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showBackupsSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = cardColor,
            contentColor = titleColor
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Text(
                    text = "Backups",
                    color = titleColor,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Export or restore a complete offline JSON snapshot of all Habits, Tasks, Accounts, Transactions, Budgets, Debts, and Settings.",
                    color = subtitleColor,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
                Spacer(modifier = Modifier.height(18.dp))

                Button(
                    onClick = {
                        showBackupsSheet = false
                        BiometricLockManager.suppressNextRelock()
                        val dateStamp = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
                        createBackupLauncher.launch("personal_vault_backup_$dateStamp.json")
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FocusEmerald,
                        contentColor = OnPrimaryMint
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = "Export Full Backup (.json)",
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(vertical = 6.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = {
                        showBackupsSheet = false
                        BiometricLockManager.suppressNextRelock()
                        openBackupLauncher.launch(arrayOf("application/json", "*/*"))
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = "Restore from Backup (.json)",
                        color = titleColor,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(vertical = 6.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showManageDataSheet) {
        ModalBottomSheet(
            onDismissRequest = { showManageDataSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = cardColor,
            contentColor = titleColor
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Text(
                    text = "Manage Data",
                    color = titleColor,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Permanently delete subsets of your offline vault. Export a backup first if needed.",
                    color = subtitleColor,
                    fontSize = 13.sp
                )
                Spacer(modifier = Modifier.height(16.dp))

                DangerActionCard(
                    title = "Clear Money Data",
                    subtitle = "Deletes all accounts, transactions, budgets, debts & tags.",
                    accentColor = WarningAmber,
                    onClick = {
                        showManageDataSheet = false
                        pendingDestructiveAction = DestructiveActionType.CLEAR_MONEY
                    }
                )
                Spacer(modifier = Modifier.height(10.dp))

                DangerActionCard(
                    title = "Clear Habits & Tasks Data",
                    subtitle = "Deletes all habits, logs, daily notes, tasks & cancels reminders.",
                    accentColor = WarningAmber,
                    onClick = {
                        showManageDataSheet = false
                        pendingDestructiveAction = DestructiveActionType.CLEAR_HABITS
                    }
                )
                Spacer(modifier = Modifier.height(10.dp))

                DangerActionCard(
                    title = "Reset Everything",
                    subtitle = "Wipes the entire Room database, resets settings, and cancels all alarms.",
                    accentColor = ExpenseRed,
                    onClick = {
                        showManageDataSheet = false
                        pendingDestructiveAction = DestructiveActionType.RESET_ALL
                    }
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showQuickActionsSheet) {
        QuickActionsConfigSheet(
            enabledIds = prefs.enabledQuickActions,
            onToggle = viewModel::toggleQuickAction,
            onOpenOverviewCustomize = {
                showQuickActionsSheet = false
                onNavigateToCustomizeOverview()
            },
            onDismiss = { showQuickActionsSheet = false }
        )
    }

    pendingRestoreUri?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingRestoreUri = null },
            containerColor = cardColor,
            title = {
                Text("Restore Backup?", color = titleColor, fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    text = "This will replace all existing habits, tasks, accounts, transactions, budgets, debts, and preferences with the selected backup file.",
                    color = subtitleColor,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val target = uri
                        pendingRestoreUri = null
                        viewModel.restoreFullBackup(context, target)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FocusEmerald,
                        contentColor = OnPrimaryMint
                    )
                ) {
                    Text("Restore", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestoreUri = null }) {
                    Text("Cancel", color = subtitleColor)
                }
            }
        )
    }

    pendingDestructiveAction?.let { action ->
        val (title, body, confirmLabel) = when (action) {
            DestructiveActionType.CLEAR_MONEY -> Triple(
                "Clear All Money Data?",
                "All accounts, transactions, budgets, debts, and tags will be permanently erased. Your Habits & Tasks will stay untouched.",
                "Clear Money"
            )
            DestructiveActionType.CLEAR_HABITS -> Triple(
                "Clear Habits & Tasks?",
                "All habits, streaks, completion logs, tasks, and scheduled reminders will be permanently erased. Your Money records will stay untouched.",
                "Clear Habits"
            )
            DestructiveActionType.RESET_ALL -> Triple(
                "Reset Personal Vault?",
                "This permanently erases ALL database records, resets every preference to defaults, and cancels all reminders. This cannot be undone.",
                "Reset Everything"
            )
        }
        AlertDialog(
            onDismissRequest = { pendingDestructiveAction = null },
            containerColor = cardColor,
            title = {
                Text(title, color = titleColor, fontWeight = FontWeight.Bold)
            },
            text = {
                Text(body, color = subtitleColor, fontSize = 14.sp)
            },
            confirmButton = {
                Button(
                    onClick = {
                        val target = action
                        pendingDestructiveAction = null
                        when (target) {
                            DestructiveActionType.CLEAR_MONEY -> viewModel.clearMoneyData(context)
                            DestructiveActionType.CLEAR_HABITS -> viewModel.clearHabitsData(context)
                            DestructiveActionType.RESET_ALL -> viewModel.resetEverything(context)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ExpenseRed,
                        contentColor = Color.White
                    )
                ) {
                    Text(confirmLabel, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDestructiveAction = null }) {
                    Text("Cancel", color = subtitleColor)
                }
            }
        )
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.8.sp,
        modifier = Modifier.padding(start = 4.dp, top = 20.dp, bottom = 10.dp)
    )
}

@Composable
private fun SettingsGroupCard(
    cardColor: Color,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(cardColor),
        content = content
    )
}

@Composable
private fun SettingsRowDivider() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
        thickness = 1.dp,
        modifier = Modifier.padding(horizontal = 16.dp)
    )
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val bg = MaterialTheme.colorScheme.background
    val titleColor = MaterialTheme.colorScheme.onBackground
    val subtitleColor = MaterialTheme.colorScheme.onSurfaceVariant
    val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = subtitleColor,
            modifier = Modifier.size(21.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = titleColor,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = subtitleColor,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = bg,
                checkedTrackColor = FocusEmerald,
                checkedBorderColor = FocusEmerald,
                uncheckedThumbColor = subtitleColor,
                uncheckedTrackColor = surfaceVariant,
                uncheckedBorderColor = subtitleColor.copy(alpha = 0.55f)
            )
        )
    }
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    valueText: String? = null,
    onClick: () -> Unit
) {
    val titleColor = MaterialTheme.colorScheme.onBackground
    val subtitleColor = MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = subtitleColor,
            modifier = Modifier.size(21.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = titleColor,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = subtitleColor,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
            }
        }
        if (!valueText.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = valueText,
                color = subtitleColor,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = subtitleColor,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun SettingsNotificationSoundRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    valueText: String? = null,
    isPreviewPlaying: Boolean,
    onPreviewClick: () -> Unit,
    onClick: () -> Unit
) {
    val titleColor = MaterialTheme.colorScheme.onBackground
    val subtitleColor = MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = subtitleColor,
            modifier = Modifier.size(21.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = titleColor,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = subtitleColor,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
            }
            if (!valueText.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = valueText,
                    color = FocusEmerald,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        // Small Mint Preview Button
        androidx.compose.material3.Surface(
            shape = RoundedCornerShape(12.dp),
            color = FocusEmerald.copy(alpha = 0.16f),
            border = androidx.compose.foundation.BorderStroke(1.dp, FocusEmerald.copy(alpha = 0.35f)),
            modifier = Modifier.clickable(onClick = onPreviewClick)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = if (isPreviewPlaying) SettingsIcons.Stop else SettingsIcons.Play,
                    contentDescription = if (isPreviewPlaying) "Stop" else "Preview",
                    tint = FocusEmerald,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = if (isPreviewPlaying) "Stop" else "Preview",
                    color = FocusEmerald,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.width(6.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = subtitleColor,
            modifier = Modifier.size(20.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SingleOptionPickerSheet(
    title: String,
    options: List<Pair<String, String>>,
    selectedValue: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val bgColor = MaterialTheme.colorScheme.background
    val cardColor = MaterialTheme.colorScheme.surface
    val titleColor = MaterialTheme.colorScheme.onBackground

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = cardColor,
        contentColor = titleColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Text(
                text = title,
                color = titleColor,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(14.dp))

            options.forEach { (value, label) ->
                val isSelected = value == selectedValue
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.surfaceVariant else bgColor
                        )
                        .border(
                            width = 1.dp,
                            color = if (isSelected) FocusEmerald else MaterialTheme.colorScheme.outline,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable { onSelect(value) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = label,
                        color = titleColor,
                        fontSize = 14.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        modifier = Modifier.weight(1f)
                    )
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = FocusEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExchangeRatesSheet(
    currentRates: Map<String, Double>,
    onSave: (Map<String, Double>) -> Unit,
    onDismiss: () -> Unit
) {
    val cardColor = MaterialTheme.colorScheme.surface
    val titleColor = MaterialTheme.colorScheme.onBackground
    val subtitleColor = MaterialTheme.colorScheme.onSurfaceVariant

    val rateInputs = remember(currentRates) {
        mutableStateMapOf<String, String>().apply {
            SUPPORTED_CURRENCIES.forEach { c ->
                put(c.code, (currentRates[c.code] ?: 1.0).toString())
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = cardColor,
        contentColor = titleColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Text(
                text = "Exchange Rates",
                color = titleColor,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Offline conversion value of 1 unit relative to INR (1 INR = 1.0)",
                color = subtitleColor,
                fontSize = 12.sp
            )
            Spacer(modifier = Modifier.height(14.dp))

            SUPPORTED_CURRENCIES.forEach { c ->
                val textValue = rateInputs[c.code].orEmpty()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${c.symbol} ${c.code}",
                        color = titleColor,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.width(84.dp)
                    )
                    OutlinedTextField(
                        value = textValue,
                        onValueChange = { input ->
                            val filtered = input.filter { it.isDigit() || it == '.' }
                            rateInputs[c.code] = filtered
                        },
                        singleLine = true,
                        enabled = c.code != "INR",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = FocusEmerald,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            focusedTextColor = titleColor,
                            unfocusedTextColor = titleColor
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val defaults = AppPreferencesRepository.parseExchangeRates(
                            AppPreferencesState.DEFAULT_EXCHANGE_RATES_JSON
                        )
                        defaults.forEach { (k, v) -> rateInputs[k] = v.toString() }
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Reset Defaults", color = subtitleColor)
                }
                Button(
                    onClick = {
                        val result = linkedMapOf<String, Double>()
                        SUPPORTED_CURRENCIES.forEach { c ->
                            val parsed = rateInputs[c.code]?.toDoubleOrNull()
                            val fallback = currentRates[c.code] ?: 1.0
                            result[c.code] = if (c.code == "INR") 1.0 else if (parsed != null && parsed > 0.0) parsed else fallback
                        }
                        onSave(result)
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FocusEmerald,
                        contentColor = OnPrimaryMint
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Save Rates", fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BillRemindersSheet(
    prefs: AppPreferencesState,
    onApply: (enabled: Boolean, hour: Int, minute: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val bgColor = MaterialTheme.colorScheme.background
    val cardColor = MaterialTheme.colorScheme.surface
    val titleColor = MaterialTheme.colorScheme.onBackground
    val subtitleColor = MaterialTheme.colorScheme.onSurfaceVariant

    var enabled by remember(prefs.billRemindersEnabled) { mutableStateOf(prefs.billRemindersEnabled) }
    var hour by remember(prefs.billReminderHour) { mutableIntStateOf(prefs.billReminderHour) }
    var minute by remember(prefs.billReminderMinute) { mutableIntStateOf(prefs.billReminderMinute) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = cardColor,
        contentColor = titleColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Text(
                text = "Bill & Debt Reminders",
                color = titleColor,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Receive a daily local notification summarizing pending scheduled bills and upcoming or overdue debts.",
                color = subtitleColor,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(bgColor)
                    .clickable { enabled = !enabled }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Enable daily bill reminder",
                    color = titleColor,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = enabled,
                    onCheckedChange = { enabled = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = bgColor,
                        checkedTrackColor = FocusEmerald
                    )
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(bgColor)
                    .clickable {
                        TimePickerDialog(
                            context,
                            { _, pickedHour, pickedMin ->
                                hour = pickedHour
                                minute = pickedMin
                            },
                            hour,
                            minute,
                            prefs.use24HourTime
                        ).show()
                    }
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Reminder time",
                    color = titleColor,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = DateUtils.formatTime(hour, minute, prefs.use24HourTime),
                    color = FocusEmerald,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = { onApply(enabled, hour, minute) },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = FocusEmerald,
                    contentColor = OnPrimaryMint
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    text = "Save Reminder Settings",
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(vertical = 6.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuickActionsConfigSheet(
    enabledIds: Set<String>,
    onToggle: (actionId: String, enabled: Boolean) -> Unit,
    onOpenOverviewCustomize: () -> Unit,
    onDismiss: () -> Unit
) {
    val bgColor = MaterialTheme.colorScheme.background
    val cardColor = MaterialTheme.colorScheme.surface
    val titleColor = MaterialTheme.colorScheme.onBackground
    val subtitleColor = MaterialTheme.colorScheme.onSurfaceVariant

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = cardColor,
        contentColor = titleColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Text(
                text = "Customize Quick Actions",
                color = titleColor,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Choose which shortcuts appear in the + Quick Actions sheet.",
                color = subtitleColor,
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(14.dp))

            QuickActionOption.entries.forEach { option ->
                val isChecked = option.id in enabledIds
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(bgColor)
                        .clickable { onToggle(option.id, !isChecked) }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = isChecked,
                        onCheckedChange = { onToggle(option.id, it) },
                        colors = CheckboxDefaults.colors(
                            checkedColor = FocusEmerald,
                            checkmarkColor = OnPrimaryMint,
                            uncheckedColor = subtitleColor
                        )
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = option.label,
                        color = titleColor,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
            }

            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onOpenOverviewCustomize,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = "Customize Overview Dashboard Cards",
                    color = FocusEmerald,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun DangerActionCard(
    title: String,
    subtitle: String,
    accentColor: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.background)
            .border(1.dp, accentColor.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(accentColor)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = accentColor,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private object SettingsIcons {
    val HalfMoon: ImageVector by lazy {
        ImageVector.Builder("HalfMoon", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(12f, 2f)
                curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
                curveTo(2f, 17.52f, 6.48f, 22f, 12f, 22f)
                curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f)
                curveTo(22f, 6.48f, 17.52f, 2f, 12f, 2f)
                close()
                moveTo(12f, 4f)
                lineTo(12f, 20f)
                curveTo(7.58f, 20f, 4f, 16.42f, 4f, 12f)
                curveTo(4f, 7.58f, 7.58f, 4f, 12f, 4f)
                close()
            }
        }.build()
    }

    val Globe: ImageVector by lazy {
        ImageVector.Builder("Globe", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.White), pathFillType = PathFillType.EvenOdd) {
                moveTo(12f, 2f)
                curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
                curveTo(2f, 17.52f, 6.48f, 22f, 12f, 22f)
                curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f)
                curveTo(22f, 6.48f, 17.52f, 2f, 12f, 2f)
                close()
                moveTo(4f, 12f)
                curveTo(4f, 7.59f, 7.59f, 4f, 12f, 4f)
                curveTo(16.41f, 4f, 20f, 7.59f, 20f, 12f)
                curveTo(20f, 16.41f, 16.41f, 20f, 12f, 20f)
                curveTo(7.59f, 20f, 4f, 16.41f, 4f, 12f)
                close()
            }
            path(fill = SolidColor(Color.White)) {
                moveTo(3.5f, 11.2f)
                horizontalLineTo(20.5f)
                verticalLineTo(12.8f)
                horizontalLineTo(3.5f)
                close()
                moveTo(11.2f, 3.5f)
                horizontalLineTo(12.8f)
                verticalLineTo(20.5f)
                horizontalLineTo(11.2f)
                close()
            }
        }.build()
    }

    val Calendar: ImageVector by lazy {
        ImageVector.Builder("Calendar", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(19f, 4f)
                horizontalLineTo(18f)
                verticalLineTo(2f)
                horizontalLineTo(16f)
                verticalLineTo(4f)
                horizontalLineTo(8f)
                verticalLineTo(2f)
                horizontalLineTo(6f)
                verticalLineTo(4f)
                horizontalLineTo(5f)
                curveTo(3.89f, 4f, 3f, 4.9f, 3f, 6f)
                verticalLineTo(20f)
                curveTo(3f, 21.1f, 3.89f, 22f, 5f, 22f)
                horizontalLineTo(19f)
                curveTo(20.1f, 22f, 21f, 21.1f, 21f, 20f)
                verticalLineTo(6f)
                curveTo(21f, 4.9f, 20.1f, 4f, 19f, 4f)
                close()
                moveTo(19f, 20f)
                horizontalLineTo(5f)
                verticalLineTo(9f)
                horizontalLineTo(19f)
                verticalLineTo(20f)
                close()
            }
        }.build()
    }

    val CalendarClock: ImageVector by lazy {
        ImageVector.Builder("CalendarClock", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(12f, 2f)
                curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
                curveTo(2f, 17.52f, 6.48f, 22f, 12f, 22f)
                curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f)
                curveTo(22f, 6.48f, 17.52f, 2f, 12f, 2f)
                close()
                moveTo(12f, 20f)
                curveTo(7.59f, 20f, 4f, 16.41f, 4f, 12f)
                curveTo(4f, 7.59f, 7.59f, 4f, 12f, 4f)
                curveTo(16.41f, 4f, 20f, 7.59f, 20f, 12f)
                curveTo(20f, 16.41f, 16.41f, 20f, 12f, 20f)
                close()
                moveTo(12.5f, 7f)
                horizontalLineTo(11f)
                verticalLineTo(13f)
                lineTo(16.2f, 16.1f)
                lineTo(17f, 14.9f)
                lineTo(12.5f, 12.2f)
                verticalLineTo(7f)
                close()
            }
        }.build()
    }

    val BellRing: ImageVector by lazy {
        ImageVector.Builder("BellRing", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(12f, 22f)
                curveTo(13.1f, 22f, 14f, 21.1f, 14f, 20f)
                horizontalLineTo(10f)
                curveTo(10f, 21.1f, 10.9f, 22f, 12f, 22f)
                close()
                moveTo(18f, 16f)
                verticalLineTo(11f)
                curveTo(18f, 7.93f, 16.37f, 5.36f, 13.5f, 4.68f)
                verticalLineTo(4f)
                curveTo(13.5f, 3.17f, 12.83f, 2.5f, 12f, 2.5f)
                curveTo(11.17f, 2.5f, 10.5f, 3.17f, 10.5f, 4f)
                verticalLineTo(4.68f)
                curveTo(7.64f, 5.36f, 6f, 7.92f, 6f, 11f)
                verticalLineTo(16f)
                lineTo(4f, 18f)
                verticalLineTo(19f)
                horizontalLineTo(20f)
                verticalLineTo(18f)
                lineTo(18f, 16f)
                close()
            }
        }.build()
    }

    val Vibrate: ImageVector by lazy {
        ImageVector.Builder("Vibrate", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(0f, 15f)
                horizontalLineTo(2f)
                verticalLineTo(9f)
                horizontalLineTo(0f)
                verticalLineTo(15f)
                close()
                moveTo(3f, 17f)
                horizontalLineTo(5f)
                verticalLineTo(7f)
                horizontalLineTo(3f)
                verticalLineTo(17f)
                close()
                moveTo(22f, 9f)
                verticalLineTo(15f)
                horizontalLineTo(24f)
                verticalLineTo(9f)
                horizontalLineTo(22f)
                close()
                moveTo(19f, 17f)
                horizontalLineTo(21f)
                verticalLineTo(7f)
                horizontalLineTo(19f)
                verticalLineTo(17f)
                close()
                moveTo(16.5f, 3f)
                horizontalLineTo(7.5f)
                curveTo(6.67f, 3f, 6f, 3.67f, 6f, 4.5f)
                verticalLineTo(19.5f)
                curveTo(6f, 20.33f, 6.67f, 21f, 7.5f, 21f)
                horizontalLineTo(16.5f)
                curveTo(17.33f, 21f, 18f, 20.33f, 18f, 19.5f)
                verticalLineTo(4.5f)
                curveTo(18f, 3.67f, 17.33f, 3f, 16.5f, 3f)
                close()
                moveTo(16f, 19f)
                horizontalLineTo(8f)
                verticalLineTo(5f)
                horizontalLineTo(16f)
                verticalLineTo(19f)
                close()
            }
        }.build()
    }

    val Play: ImageVector by lazy {
        ImageVector.Builder("Play", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(8f, 5f)
                verticalLineTo(19f)
                lineTo(19f, 12f)
                close()
            }
        }.build()
    }

    val Stop: ImageVector by lazy {
        ImageVector.Builder("Stop", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(6f, 6f)
                horizontalLineTo(18f)
                verticalLineTo(18f)
                horizontalLineTo(6f)
                close()
            }
        }.build()
    }

    val VolumeUp: ImageVector by lazy {
        ImageVector.Builder("VolumeUp", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(3f, 9f)
                verticalLineTo(15f)
                horizontalLineTo(7f)
                lineTo(12f, 20f)
                verticalLineTo(4f)
                lineTo(7f, 9f)
                horizontalLineTo(3f)
                close()
                moveTo(16.5f, 12f)
                curveTo(16.5f, 10.23f, 15.48f, 8.71f, 14f, 7.97f)
                verticalLineTo(16.02f)
                curveTo(15.48f, 15.29f, 16.5f, 13.77f, 16.5f, 12f)
                close()
            }
        }.build()
    }

    val AlarmClock: ImageVector by lazy {
        ImageVector.Builder("AlarmClock", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(12f, 4f)
                curveTo(7.03f, 4f, 3f, 8.03f, 3f, 13f)
                curveTo(3f, 17.97f, 7.03f, 22f, 12f, 22f)
                curveTo(16.97f, 22f, 21f, 17.97f, 21f, 13f)
                curveTo(21f, 8.03f, 16.97f, 4f, 12f, 4f)
                close()
                moveTo(12f, 20f)
                curveTo(8.13f, 20f, 5f, 16.87f, 5f, 13f)
                curveTo(5f, 9.13f, 8.13f, 6f, 12f, 6f)
                curveTo(15.87f, 6f, 19f, 9.13f, 19f, 13f)
                curveTo(19f, 16.87f, 15.87f, 20f, 12f, 20f)
                close()
                moveTo(12.5f, 8f)
                horizontalLineTo(11f)
                verticalLineTo(14f)
                lineTo(15.75f, 16.85f)
                lineTo(16.5f, 15.62f)
                lineTo(12.5f, 13.25f)
                verticalLineTo(8f)
                close()
            }
        }.build()
    }

    val EyeOff: ImageVector by lazy {
        ImageVector.Builder("EyeOff", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(12f, 6f)
                curveTo(15.79f, 6f, 19.17f, 8.13f, 20.82f, 11.5f)
                curveTo(20.23f, 12.7f, 19.4f, 13.73f, 18.4f, 14.54f)
                lineTo(19.81f, 15.95f)
                curveTo(21.18f, 14.8f, 22.27f, 13.28f, 22.99f, 11.5f)
                curveTo(21.27f, 7.11f, 17f, 4f, 12f, 4f)
                curveTo(10.6f, 4f, 9.26f, 4.25f, 8.01f, 4.7f)
                lineTo(9.66f, 6.35f)
                curveTo(10.42f, 6.12f, 11.2f, 6f, 12f, 6f)
                close()
                moveTo(2.71f, 3.16f)
                lineTo(1.3f, 4.57f)
                lineTo(4.06f, 7.33f)
                curveTo(2.74f, 8.48f, 1.69f, 9.9f, 1f, 11.5f)
                curveTo(2.73f, 15.89f, 7f, 19f, 12f, 19f)
                curveTo(13.52f, 19f, 14.97f, 18.71f, 16.3f, 18.18f)
                lineTo(19.43f, 21.31f)
                lineTo(20.84f, 19.9f)
                lineTo(2.71f, 3.16f)
                close()
            }
        }.build()
    }

    val Grid: ImageVector by lazy {
        ImageVector.Builder("Grid", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(4f, 4f); horizontalLineTo(10f); verticalLineTo(10f); horizontalLineTo(4f); close()
                moveTo(14f, 4f); horizontalLineTo(20f); verticalLineTo(10f); horizontalLineTo(14f); close()
                moveTo(4f, 14f); horizontalLineTo(10f); verticalLineTo(20f); horizontalLineTo(4f); close()
                moveTo(14f, 14f); horizontalLineTo(20f); verticalLineTo(20f); horizontalLineTo(14f); close()
            }
        }.build()
    }

    val GridPlus: ImageVector by lazy {
        ImageVector.Builder("GridPlus", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(4f, 4f); horizontalLineTo(10f); verticalLineTo(10f); horizontalLineTo(4f); close()
                moveTo(14f, 4f); horizontalLineTo(20f); verticalLineTo(10f); horizontalLineTo(14f); close()
                moveTo(4f, 14f); horizontalLineTo(10f); verticalLineTo(20f); horizontalLineTo(4f); close()
                moveTo(16f, 13f); horizontalLineTo(18f); verticalLineTo(16f); horizontalLineTo(21f)
                verticalLineTo(18f); horizontalLineTo(18f); verticalLineTo(21f); horizontalLineTo(16f)
                verticalLineTo(18f); horizontalLineTo(13f); verticalLineTo(16f); horizontalLineTo(16f)
                close()
            }
        }.build()
    }

    val ListBullets: ImageVector by lazy {
        ImageVector.Builder("ListBullets", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(4f, 10.5f); curveTo(3.17f, 10.5f, 2.5f, 11.17f, 2.5f, 12f)
                curveTo(2.5f, 12.83f, 3.17f, 13.5f, 4f, 13.5f)
                curveTo(4.83f, 13.5f, 5.5f, 12.83f, 5.5f, 12f)
                curveTo(5.5f, 11.17f, 4.83f, 10.5f, 4f, 10.5f); close()
                moveTo(4f, 4.5f); curveTo(3.17f, 4.5f, 2.5f, 5.17f, 2.5f, 6f)
                curveTo(2.5f, 6.83f, 3.17f, 7.5f, 4f, 7.5f)
                curveTo(4.83f, 7.5f, 5.5f, 6.83f, 5.5f, 6f)
                curveTo(5.5f, 5.17f, 4.83f, 4.5f, 4f, 4.5f); close()
                moveTo(4f, 16.5f); curveTo(3.17f, 16.5f, 2.5f, 17.18f, 2.5f, 18f)
                curveTo(2.5f, 18.82f, 3.18f, 19.5f, 4f, 19.5f)
                curveTo(4.82f, 19.5f, 5.5f, 18.82f, 5.5f, 18f)
                curveTo(5.5f, 17.18f, 4.83f, 16.5f, 4f, 16.5f); close()
                moveTo(7f, 19f); horizontalLineTo(21f); verticalLineTo(17f); horizontalLineTo(7f); close()
                moveTo(7f, 13f); horizontalLineTo(21f); verticalLineTo(11f); horizontalLineTo(7f); close()
                moveTo(7f, 5f); verticalLineTo(7f); horizontalLineTo(21f); verticalLineTo(5f); close()
            }
        }.build()
    }

    val CurrencySwap: ImageVector by lazy {
        ImageVector.Builder("CurrencySwap", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(12f, 2f)
                curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
                curveTo(2f, 17.52f, 6.48f, 22f, 12f, 22f)
                curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f)
                curveTo(22f, 6.48f, 17.52f, 2f, 12f, 2f)
                close()
                moveTo(12f, 20f)
                curveTo(7.59f, 20f, 4f, 16.41f, 4f, 12f)
                curveTo(4f, 7.59f, 7.59f, 4f, 12f, 4f)
                curveTo(16.41f, 4f, 20f, 7.59f, 20f, 12f)
                curveTo(20f, 16.41f, 16.41f, 20f, 12f, 20f)
                close()
                moveTo(12.8f, 16.5f)
                horizontalLineTo(11.2f)
                verticalLineTo(15.5f)
                curveTo(10.1f, 15.3f, 9.2f, 14.5f, 9.1f, 13.3f)
                horizontalLineTo(10.6f)
                curveTo(10.7f, 13.9f, 11.2f, 14.3f, 12f, 14.3f)
                curveTo(12.8f, 14.3f, 13.3f, 13.9f, 13.3f, 13.3f)
                curveTo(13.3f, 12.7f, 12.9f, 12.4f, 11.8f, 12.1f)
                curveTo(10.4f, 11.8f, 9.3f, 11.3f, 9.3f, 9.9f)
                curveTo(9.3f, 8.8f, 10.1f, 8f, 11.2f, 7.8f)
                verticalLineTo(6.8f)
                horizontalLineTo(12.8f)
                verticalLineTo(7.8f)
                curveTo(13.8f, 8f, 14.5f, 8.7f, 14.6f, 9.8f)
                horizontalLineTo(13.1f)
                curveTo(13f, 9.2f, 12.6f, 8.9f, 12f, 8.9f)
                curveTo(11.3f, 8.9f, 10.8f, 9.2f, 10.8f, 9.8f)
                curveTo(10.8f, 10.4f, 11.2f, 10.6f, 12.3f, 10.9f)
                curveTo(13.7f, 11.2f, 14.8f, 11.8f, 14.8f, 13.2f)
                curveTo(14.8f, 14.4f, 13.9f, 15.2f, 12.8f, 15.5f)
                close()
            }
        }.build()
    }

    val TrendLine: ImageVector by lazy {
        ImageVector.Builder("TrendLine", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(3.5f, 18.49f)
                lineTo(9.5f, 12.48f)
                lineTo(13.5f, 16.48f)
                lineTo(22f, 6.92f)
                lineTo(20.59f, 5.51f)
                lineTo(13.5f, 13.48f)
                lineTo(9.5f, 9.48f)
                lineTo(2f, 16.99f)
                close()
            }
        }.build()
    }

    val PieChart: ImageVector by lazy {
        ImageVector.Builder("PieChart", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(11f, 2f)
                verticalLineTo(22f)
                curveTo(5.93f, 21.5f, 2f, 17.21f, 2f, 12f)
                curveTo(2f, 6.79f, 5.93f, 2.5f, 11f, 2f)
                close()
                moveTo(13.03f, 2f)
                verticalLineTo(10.99f)
                horizontalLineTo(22f)
                curveTo(21.53f, 6.25f, 17.76f, 2.47f, 13.03f, 2f)
                close()
                moveTo(13.03f, 13.01f)
                verticalLineTo(22f)
                curveTo(17.77f, 21.53f, 21.53f, 17.75f, 22f, 13.01f)
                horizontalLineTo(13.03f)
                close()
            }
        }.build()
    }

    val CloudDownload: ImageVector by lazy {
        ImageVector.Builder("CloudDownload", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(19.35f, 10.04f)
                curveTo(18.67f, 6.59f, 15.64f, 4f, 12f, 4f)
                curveTo(9.11f, 4f, 6.6f, 5.64f, 5.35f, 8.04f)
                curveTo(2.34f, 8.36f, 0f, 10.91f, 0f, 14f)
                curveTo(0f, 17.31f, 2.69f, 20f, 6f, 20f)
                horizontalLineTo(19f)
                curveTo(21.76f, 20f, 24f, 17.76f, 24f, 15f)
                curveTo(24f, 12.36f, 21.95f, 10.22f, 19.35f, 10.04f)
                close()
                moveTo(17f, 13f)
                lineTo(12f, 18f)
                lineTo(7f, 13f)
                horizontalLineTo(10f)
                verticalLineTo(9f)
                horizontalLineTo(14f)
                verticalLineTo(13f)
                horizontalLineTo(17f)
                close()
            }
        }.build()
    }

    val CloudUpload: ImageVector by lazy {
        ImageVector.Builder("CloudUpload", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(19.35f, 10.04f)
                curveTo(18.67f, 6.59f, 15.64f, 4f, 12f, 4f)
                curveTo(9.11f, 4f, 6.6f, 5.64f, 5.35f, 8.04f)
                curveTo(2.34f, 8.36f, 0f, 10.91f, 0f, 14f)
                curveTo(0f, 17.31f, 2.69f, 20f, 6f, 20f)
                horizontalLineTo(19f)
                curveTo(21.76f, 20f, 24f, 17.76f, 24f, 15f)
                curveTo(24f, 12.36f, 21.95f, 10.22f, 19.35f, 10.04f)
                close()
                moveTo(14f, 13f)
                verticalLineTo(17f)
                horizontalLineTo(10f)
                verticalLineTo(13f)
                horizontalLineTo(7f)
                lineTo(12f, 8f)
                lineTo(17f, 13f)
                horizontalLineTo(14f)
                close()
            }
        }.build()
    }

    val Trash: ImageVector by lazy {
        ImageVector.Builder("Trash", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(6f, 19f)
                curveTo(6f, 20.1f, 6.9f, 21f, 8f, 21f)
                horizontalLineTo(16f)
                curveTo(17.1f, 21f, 18f, 20.1f, 18f, 19f)
                verticalLineTo(7f)
                horizontalLineTo(6f)
                verticalLineTo(19f)
                close()
                moveTo(19f, 4f)
                horizontalLineTo(15.5f)
                lineTo(14.5f, 3f)
                horizontalLineTo(9.5f)
                lineTo(8.5f, 4f)
                horizontalLineTo(5f)
                verticalLineTo(6f)
                horizontalLineTo(19f)
                verticalLineTo(4f)
                close()
            }
        }.build()
    }

    val FeedbackChat: ImageVector by lazy {
        ImageVector.Builder("FeedbackChat", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(20f, 2f)
                horizontalLineTo(4f)
                curveTo(2.9f, 2f, 2f, 2.9f, 2f, 4f)
                verticalLineTo(22f)
                lineTo(6f, 18f)
                horizontalLineTo(20f)
                curveTo(21.1f, 18f, 22f, 17.1f, 22f, 16f)
                verticalLineTo(4f)
                curveTo(22f, 2.9f, 21.1f, 2f, 20f, 2f)
                close()
                moveTo(18f, 14f)
                horizontalLineTo(6f)
                verticalLineTo(12f)
                horizontalLineTo(18f)
                verticalLineTo(14f)
                close()
                moveTo(18f, 11f)
                horizontalLineTo(6f)
                verticalLineTo(9f)
                horizontalLineTo(18f)
                verticalLineTo(11f)
                close()
                moveTo(18f, 8f)
                horizontalLineTo(6f)
                verticalLineTo(6f)
                horizontalLineTo(18f)
                verticalLineTo(8f)
                close()
            }
        }.build()
    }
}
