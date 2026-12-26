package com.personalvault

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.personalvault.ui.components.AppDrawerContent
import com.personalvault.ui.components.CreateItemBottomSheet
import com.personalvault.ui.components.form.CategoryVectors
import com.personalvault.ui.navigation.AppIcons
import com.personalvault.ui.navigation.AppNavHost
import com.personalvault.ui.navigation.Screen
import com.personalvault.ui.navigation.bottomNavItems
import com.personalvault.ui.navigation.leftNavItems
import com.personalvault.ui.navigation.rightNavItems
import com.personalvault.ui.security.BiometricLockManager
import com.personalvault.ui.theme.BorderOutline
import com.personalvault.ui.theme.CrispWhite
import com.personalvault.ui.theme.DeepObsidian
import com.personalvault.ui.theme.ElevatedSteel
import com.personalvault.ui.theme.ExpenseRed
import com.personalvault.ui.theme.FocusEmerald
import com.personalvault.ui.theme.OnPrimaryMint
import com.personalvault.ui.theme.PersonalVaultTheme
import com.personalvault.ui.theme.SlateGraphite
import com.personalvault.ui.theme.SlateGray
import com.personalvault.util.FeedbackManager
import com.personalvault.util.ReminderScheduler
import kotlinx.coroutines.launch

class MainSessionViewModel : androidx.lifecycle.ViewModel() {
    var isSessionUnlocked by mutableStateOf(false)
    var wasBackgrounded by mutableStateOf(false)
}

class MainActivity : ComponentActivity() {

    private val sessionVm: MainSessionViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val appContainer = (applicationContext as PersonalVaultApp).container
        if (!appContainer.preferencesRepository.preferences.value.isBiometricLockEnabled) {
            sessionVm.isSessionUnlocked = true
        }

        val darkStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        enableEdgeToEdge(
            statusBarStyle = darkStyle,
            navigationBarStyle = darkStyle
        )
        setContent {
            val prefs by appContainer.preferencesRepository.preferences.collectAsStateWithLifecycle()

            LaunchedEffect(prefs.isDarkMode) {
                if (prefs.isDarkMode) {
                    val style = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                } else {
                    val lightScrim = android.graphics.Color.parseColor("#F5F7FA")
                    val style = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, lightScrim)
                    enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                }
            }

            LaunchedEffect(prefs.isBiometricLockEnabled) {
                if (!prefs.isBiometricLockEnabled) {
                    sessionVm.isSessionUnlocked = true
                }
            }

            PersonalVaultTheme(darkTheme = prefs.isDarkMode) {
                Box(modifier = Modifier.fillMaxSize()) {
                    MainAppShell()

                    if (prefs.isBiometricLockEnabled && !sessionVm.isSessionUnlocked) {
                        BiometricLockShield(
                            onRequestUnlock = { onAuthError ->
                                BiometricLockManager.authenticate(
                                    activity = this@MainActivity,
                                    title = "Unlock Personal Vault",
                                    subtitle = "Verify your fingerprint or device passcode",
                                    onSuccess = { sessionVm.isSessionUnlocked = true },
                                    onError = onAuthError
                                )
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        val prefs = (applicationContext as PersonalVaultApp)
            .container.preferencesRepository.preferences.value
        val suppressed = BiometricLockManager.consumeSuppressNextRelock()
        if (sessionVm.wasBackgrounded && prefs.isBiometricLockEnabled && !suppressed) {
            sessionVm.isSessionUnlocked = false
        }
        sessionVm.wasBackgrounded = false
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            sessionVm.wasBackgrounded = true
        }
    }
}

@Composable
private fun BiometricLockShield(
    onRequestUnlock: ((String) -> Unit) -> Unit
) {
    var errorText by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        onRequestUnlock { err -> errorText = err }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepObsidian)
            .statusBarsPadding()
            .navigationBarsPadding()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .padding(horizontal = 32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                color = SlateGraphite,
                shape = CircleShape,
                border = BorderStroke(1.dp, BorderOutline),
                modifier = Modifier.size(84.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    androidx.compose.foundation.Canvas(modifier = Modifier.size(34.dp)) {
                        val w = size.width
                        val h = size.height
                        val strokePx = 2.6.dp.toPx()
                        drawArc(
                            color = FocusEmerald,
                            startAngle = 180f,
                            sweepAngle = 180f,
                            useCenter = false,
                            topLeft = androidx.compose.ui.geometry.Offset(w * 0.28f, h * 0.12f),
                            size = androidx.compose.ui.geometry.Size(w * 0.44f, h * 0.42f),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = strokePx)
                        )
                        drawRoundRect(
                            color = FocusEmerald,
                            topLeft = androidx.compose.ui.geometry.Offset(w * 0.18f, h * 0.40f),
                            size = androidx.compose.ui.geometry.Size(w * 0.64f, h * 0.48f),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(5.dp.toPx(), 5.dp.toPx())
                        )
                        drawCircle(
                            color = SlateGraphite,
                            radius = 2.8.dp.toPx(),
                            center = androidx.compose.ui.geometry.Offset(w * 0.5f, h * 0.64f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = "Personal Vault Locked",
                color = CrispWhite,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Use your fingerprint or device passcode to unlock your habits, tasks, and finances.",
                color = SlateGray,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                textAlign = TextAlign.Center
            )

            if (errorText != null) {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = errorText!!,
                    color = ExpenseRed,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            Button(
                onClick = {
                    errorText = null
                    onRequestUnlock { err -> errorText = err }
                },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = FocusEmerald,
                    contentColor = OnPrimaryMint
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(
                    text = "Unlock with Fingerprint",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

private fun routeBase(route: String?): String? =
    route?.substringBefore('?')?.substringBefore('/')

private val FORM_SCREEN_BASE_ROUTES: Set<String> = setOfNotNull(
    routeBase(Screen.NewTask.route),
    routeBase(Screen.NewHabit.route),
    routeBase(Screen.NewPeriodicTask.route),
    routeBase(Screen.SortingSettings.route),
    routeBase(Screen.Settings.route),
    routeBase(Screen.Categories.route),
    routeBase(Screen.NewCategory.route),
    routeBase(Screen.CustomizeOverview.route),
    routeBase(Screen.AccountDetail.route),
    routeBase(Screen.EditAccount.route),
    routeBase(Screen.EditTransaction.route),
    routeBase(Screen.EditBudget.route),
    routeBase(Screen.Debts.route),
    routeBase(Screen.EditDebt.route)
)

private val MONEY_SCREEN_BASE_ROUTES: Set<String> = setOfNotNull(
    routeBase(Screen.Money.route),
    routeBase(Screen.Accounts.route),
    routeBase(Screen.Transactions.route),
    routeBase(Screen.Budgets.route),
    routeBase(Screen.Debts.route),
    routeBase(Screen.AccountDetail.route),
    routeBase(Screen.EditAccount.route),
    routeBase(Screen.EditTransaction.route),
    routeBase(Screen.EditBudget.route),
    routeBase(Screen.EditDebt.route)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppShell() {
    val context = LocalContext.current
    val container = remember {
        (context.applicationContext as PersonalVaultApp).container
    }
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val currentBaseRoute = routeBase(currentRoute)

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()
    var showCreateBottomSheet by remember { mutableStateOf(false) }

    // Request notification permissions and initialize channels on Android 13+
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    LaunchedEffect(Unit) {
        ReminderScheduler.createNotificationChannels(context)
        container.notificationSoundHelper.getActiveChannelId()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    // Hide bottom navigation on creation form screens & full-screen settings/categories
    val isFormScreen = currentBaseRoute in FORM_SCREEN_BASE_ROUTES

    // Money, Alarms and Timer modules manage their own scaffolds/chrome without the Habits bottom bar
    val isMoneyScreen = currentBaseRoute in MONEY_SCREEN_BASE_ROUTES

    val isAlarmScreen = currentRoute == Screen.Alarms.route
    val isTimerScreen = currentRoute == Screen.Timer.route

    val showBottomBar = !isFormScreen && !isMoneyScreen && !isAlarmScreen && !isTimerScreen

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = !isFormScreen && !isTimerScreen,
        scrimColor = DeepObsidian.copy(alpha = 0.75f),
        drawerContent = {
            AppDrawerContent(
                currentRoute = currentBaseRoute,
                onNavigateToModule = { route ->
                    coroutineScope.launch { drawerState.close() }
                    if (currentRoute != route) {
                        navController.navigate(route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                },
                onCloseDrawer = {
                    coroutineScope.launch { drawerState.close() }
                }
            )
        }
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = if (!showBottomBar) WindowInsets(0, 0, 0, 0) else ScaffoldDefaults.contentWindowInsets,
            bottomBar = {
                if (showBottomBar) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(SlateGraphite)
                            .navigationBarsPadding()
                    ) {
                        androidx.compose.material3.HorizontalDivider(
                            thickness = 1.dp,
                            color = BorderOutline
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(68.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                        // Left 2 items (Today, Habits)
                        leftNavItems.forEach { item ->
                            val isSelected = when (item.screen) {
                                Screen.Habits -> currentBaseRoute in setOf(
                                    Screen.Habits.route,
                                    Screen.TasksHabits.route
                                )
                                Screen.Today -> currentBaseRoute == Screen.Today.route
                                else -> currentBaseRoute == routeBase(item.screen.route)
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        if (currentRoute != item.screen.route) {
                                            val prefsNow = container.preferencesRepository.preferences.value
                                            val targetRoute = when (item.screen) {
                                                Screen.Today -> Screen.habitsRouteForDefault(prefsNow.habitsDefaultScreen)
                                                else -> item.screen.route
                                            }
                                            navController.navigate(targetRoute) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                RowNavigationItemView(item = item, isSelected = isSelected)
                            }
                        }

                        // Center (+) Action Trigger
                        Box(
                            modifier = Modifier
                                .weight(0.9f),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(CircleShape)
                                    .background(FocusEmerald)
                                    .clickable { showCreateBottomSheet = true },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = AppIcons.CenterPlus,
                                    contentDescription = "Create New Item",
                                    tint = DeepObsidian,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }

                        // Right 2 items (Tasks, Statistics)
                        rightNavItems.forEach { item ->
                            val isSelected = currentBaseRoute == routeBase(item.screen.route)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        if (currentRoute != item.screen.route) {
                                            navController.navigate(item.screen.route) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                RowNavigationItemView(item = item, isSelected = isSelected)
                            }
                        }
                        }
                    }
                }
            }
        ) { innerPadding ->
            AppNavHost(
                navController = navController,
                onOpenDrawer = {
                    coroutineScope.launch { drawerState.open() }
                },
                modifier = Modifier.padding(innerPadding)
            )
        }
    }

    if (showCreateBottomSheet) {
        CreateItemBottomSheet(
            onDismissRequest = { showCreateBottomSheet = false },
            onNavigateToNewTask = {
                navController.navigate(Screen.NewTask.route)
            },
            onNavigateToNewPeriodicTask = {
                navController.navigate(Screen.NewPeriodicTask.route)
            },
            onNavigateToNewHabit = {
                navController.navigate(Screen.NewHabit.route)
            }
        )
    }
}

@Composable
private fun RowNavigationItemView(
    item: com.personalvault.ui.navigation.BottomNavItem,
    isSelected: Boolean
) {
    androidx.compose.foundation.layout.Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(if (isSelected) FocusEmerald.copy(alpha = 0.18f) else androidx.compose.ui.graphics.Color.Transparent)
                .padding(horizontal = 14.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = item.screen.title,
                tint = if (isSelected) FocusEmerald else SlateGray,
                modifier = Modifier.size(22.dp)
            )
        }
        Text(
            text = item.screen.title,
            color = if (isSelected) FocusEmerald else SlateGray,
            fontSize = 11.sp,
            fontWeight = if (isSelected) androidx.compose.ui.text.font.FontWeight.SemiBold else androidx.compose.ui.text.font.FontWeight.Normal,
            maxLines = 1
        )
    }
}
