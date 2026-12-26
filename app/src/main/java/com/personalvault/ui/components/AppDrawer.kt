package com.personalvault.ui.components

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personalvault.ui.components.form.CategoryVectors
import com.personalvault.ui.components.form.ChevronRightIcon
import com.personalvault.ui.components.form.FormIcons
import com.personalvault.ui.navigation.AppIcons
import com.personalvault.ui.navigation.Screen
import com.personalvault.ui.theme.CrispWhite
import com.personalvault.ui.theme.DeepObsidian
import com.personalvault.ui.theme.ElevatedSteel
import com.personalvault.ui.theme.FocusEmerald
import com.personalvault.ui.theme.SlateGraphite
import com.personalvault.ui.theme.SlateGray
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

val MoodSmileIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "MoodSmile",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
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
            moveTo(8.5f, 9.5f)
            curveTo(9.33f, 9.5f, 10f, 8.83f, 10f, 8f)
            curveTo(10f, 7.17f, 9.33f, 6.5f, 8.5f, 6.5f)
            curveTo(7.67f, 6.5f, 7f, 7.17f, 7f, 8f)
            curveTo(7f, 8.83f, 7.67f, 9.5f, 8.5f, 9.5f)
            close()
            moveTo(15.5f, 9.5f)
            curveTo(16.33f, 9.5f, 17f, 8.83f, 17f, 8f)
            curveTo(17f, 7.17f, 16.33f, 6.5f, 15.5f, 6.5f)
            curveTo(14.67f, 6.5f, 14f, 7.17f, 14f, 8f)
            curveTo(14f, 8.83f, 14.67f, 9.5f, 15.5f, 9.5f)
            close()
            moveTo(12f, 17.5f)
            curveTo(14.33f, 17.5f, 16.31f, 16.04f, 17.11f, 14f)
            horizontalLineTo(6.89f)
            curveTo(7.69f, 16.04f, 9.67f, 17.5f, 12f, 17.5f)
            close()
        }
    }.build()
}

val TuneSlidersIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "TuneSliders",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.White)) {
            moveTo(3f, 17f)
            verticalLineTo(19f)
            horizontalLineTo(9f)
            verticalLineTo(17f)
            horizontalLineTo(3f)
            close()
            moveTo(3f, 5f)
            verticalLineTo(7f)
            horizontalLineTo(13f)
            verticalLineTo(5f)
            horizontalLineTo(3f)
            close()
            moveTo(13f, 21f)
            verticalLineTo(19f)
            horizontalLineTo(21f)
            verticalLineTo(17f)
            horizontalLineTo(13f)
            verticalLineTo(15f)
            horizontalLineTo(11f)
            verticalLineTo(21f)
            horizontalLineTo(13f)
            close()
            moveTo(7f, 9f)
            verticalLineTo(11f)
            horizontalLineTo(3f)
            verticalLineTo(13f)
            horizontalLineTo(7f)
            verticalLineTo(15f)
            horizontalLineTo(9f)
            verticalLineTo(9f)
            horizontalLineTo(7f)
            close()
            moveTo(21f, 13f)
            verticalLineTo(11f)
            horizontalLineTo(11f)
            verticalLineTo(13f)
            horizontalLineTo(21f)
            close()
            moveTo(17f, 9f)
            horizontalLineTo(19f)
            verticalLineTo(7f)
            horizontalLineTo(21f)
            verticalLineTo(5f)
            horizontalLineTo(19f)
            verticalLineTo(3f)
            horizontalLineTo(17f)
            verticalLineTo(9f)
            close()
        }
    }.build()
}

val CloudUploadIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "CloudUpload",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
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

val CheckCircleIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "CheckCircle",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.White)) {
            moveTo(12f, 2f)
            curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
            curveTo(2f, 17.52f, 6.48f, 22f, 12f, 22f)
            curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f)
            curveTo(22f, 6.48f, 17.52f, 2f, 12f, 2f)
            close()
            moveTo(10f, 16.2f)
            lineTo(5.5f, 11.7f)
            lineTo(6.91f, 10.29f)
            lineTo(10f, 13.38f)
            lineTo(17.09f, 6.29f)
            lineTo(18.5f, 7.7f)
            lineTo(10f, 16.2f)
            close()
        }
    }.build()
}

val DollarCircleIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "DollarCircle",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.White)) {
            moveTo(12f, 2f)
            curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
            curveTo(2f, 17.52f, 6.48f, 22f, 12f, 22f)
            curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f)
            curveTo(22f, 6.48f, 17.52f, 2f, 12f, 2f)
            close()
            moveTo(12.88f, 16.5f)
            horizontalLineTo(11.12f)
            verticalLineTo(15.42f)
            curveTo(9.91f, 15.21f, 9f, 14.34f, 8.92f, 13.06f)
            horizontalLineTo(10.51f)
            curveTo(10.59f, 13.73f, 11.19f, 14.15f, 12f, 14.15f)
            curveTo(12.87f, 14.15f, 13.43f, 13.73f, 13.43f, 13.12f)
            curveTo(13.43f, 12.44f, 12.98f, 12.16f, 11.83f, 11.88f)
            curveTo(10.37f, 11.52f, 9.17f, 10.96f, 9.17f, 9.48f)
            curveTo(9.17f, 8.28f, 10.05f, 7.42f, 11.12f, 7.2f)
            verticalLineTo(6.5f)
            horizontalLineTo(12.88f)
            verticalLineTo(7.22f)
            curveTo(13.91f, 7.46f, 14.73f, 8.22f, 14.82f, 9.38f)
            horizontalLineTo(13.25f)
            curveTo(13.17f, 8.78f, 12.67f, 8.44f, 12f, 8.44f)
            curveTo(11.23f, 8.44f, 10.74f, 8.81f, 10.74f, 9.4f)
            curveTo(10.74f, 9.99f, 11.12f, 10.27f, 12.28f, 10.56f)
            curveTo(13.82f, 10.94f, 15f, 11.51f, 15f, 13.04f)
            curveTo(15f, 14.31f, 14.07f, 15.19f, 12.88f, 15.42f)
            verticalLineTo(16.5f)
            close()
        }
    }.build()
}

@Composable
fun AppDrawerContent(
    currentRoute: String?,
    onNavigateToModule: (String) -> Unit,
    onCloseDrawer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    // Live runtime device date - ZERO hardcoding
    val today = remember { LocalDate.now() }
    val liveWeekdayName = remember(today) {
        today.format(DateTimeFormatter.ofPattern("EEEE", Locale.getDefault()))
    }
    val liveFormattedDate = remember(today) {
        today.format(DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.getDefault()))
    }

    val isHabitsTasksActive = currentRoute in listOf(
        Screen.Today.route,
        Screen.Habits.route,
        Screen.Tasks.route,
        Screen.Statistics.route,
        Screen.TasksHabits.route,
        Screen.NewTask.route,
        Screen.NewHabit.route,
        Screen.NewPeriodicTask.route
    )

    ModalDrawerSheet(
        modifier = modifier
            .width(310.dp)
            .fillMaxHeight(),
        drawerContainerColor = DeepObsidian,
        drawerShape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                // 1. TOP HEADER with dynamic system clock date matching Hamburger.jpeg
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, bottom = 24.dp)
                ) {
                    Text(
                        text = liveWeekdayName,
                        color = CrispWhite,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = liveFormattedDate,
                        color = SlateGray,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Normal
                    )
                }

                // 2. SECTION HEADER ROW: "TRACKERS" + Sliders icon matching Hamburger.jpeg
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "TRACKERS",
                        color = SlateGray,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )

                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .clickable {
                                onNavigateToModule(Screen.Settings.createRoute(openBackups = false))
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = TuneSlidersIcon,
                            contentDescription = "Settings",
                            tint = SlateGray,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                val prefsRepo = remember(context) {
                    (context.applicationContext as com.personalvault.PersonalVaultApp)
                        .container
                        .preferencesRepository
                }

                // 3. TRACKERS GROUPED CARD (Pruned strictly to built modules: Habits & Tasks, Expenses)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(SlateGraphite)
                ) {
                    // Row 1: Habits & Tasks
                    TrackerRow(
                        title = "Habits & Tasks",
                        icon = CheckCircleIcon,
                        isSelected = isHabitsTasksActive,
                        onClick = {
                            val defaultHabits = Screen.habitsRouteForDefault(
                                prefsRepo.preferences.value.habitsDefaultScreen
                            )
                            onNavigateToModule(defaultHabits)
                        }
                    )

                    HorizontalDivider(color = ElevatedSteel, thickness = 1.dp, modifier = Modifier.padding(horizontal = 14.dp))

                    // Row 2: Expenses (Money Overview & suite)
                    TrackerRow(
                        title = "Money",
                        icon = AppIcons.Money,
                        isSelected = currentRoute in listOf(
                            Screen.Money.route,
                            Screen.Accounts.route,
                            Screen.Budgets.route,
                            Screen.Debts.route
                        ) || currentRoute?.startsWith("money_transactions") == true,
                        onClick = {
                            val defaultMoney = Screen.moneyRouteForDefault(
                                prefsRepo.preferences.value.moneyDefaultScreen
                            )
                            onNavigateToModule(defaultMoney)
                        }
                    )

                    HorizontalDivider(color = ElevatedSteel, thickness = 1.dp, modifier = Modifier.padding(horizontal = 14.dp))

                    // Row 3: Alarms (Puzzle Alarms & Wake-Up Checks)
                    TrackerRow(
                        title = "Alarms",
                        icon = AppIcons.Alarm,
                        isSelected = currentRoute == Screen.Alarms.route,
                        onClick = {
                            onNavigateToModule(Screen.Alarms.route)
                        }
                    )

                    HorizontalDivider(color = ElevatedSteel, thickness = 1.dp, modifier = Modifier.padding(horizontal = 14.dp))

                    // Row 4: Egg Timer
                    TrackerRow(
                        title = "Egg Timer",
                        icon = AppIcons.Timer,
                        isSelected = currentRoute == Screen.Timer.route,
                        onClick = {
                            onNavigateToModule(Screen.Timer.route)
                        }
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // 4. SECONDARY GROUPED CARD (Categories, Settings, Backups)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(SlateGraphite)
                ) {
                    // Categories
                    SecondaryActionRow(
                        title = "Categories",
                        icon = CategoryVectors.Other,
                        onClick = {
                            onNavigateToModule(Screen.Categories.route)
                        }
                    )

                    HorizontalDivider(color = ElevatedSteel, thickness = 1.dp, modifier = Modifier.padding(horizontal = 14.dp))

                    // Settings
                    SecondaryActionRow(
                        title = "Settings",
                        icon = CategoryVectors.Gear,
                        onClick = {
                            onNavigateToModule(Screen.Settings.createRoute(openBackups = false))
                        }
                    )

                    HorizontalDivider(color = ElevatedSteel, thickness = 1.dp, modifier = Modifier.padding(horizontal = 14.dp))

                    // Backups
                    SecondaryActionRow(
                        title = "Backups",
                        icon = CloudUploadIcon,
                        onClick = {
                            onNavigateToModule(Screen.Settings.createRoute(openBackups = true))
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun TrackerRow(
    title: String,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val badgeBg = if (isSelected) FocusEmerald.copy(alpha = 0.2f) else ElevatedSteel
    val iconTint = if (isSelected) FocusEmerald else SlateGray

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }

            Text(
                text = title,
                color = CrispWhite,
                fontSize = 16.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
            )
        }

        if (isSelected) {
            Icon(
                imageVector = FormIcons.Check,
                contentDescription = "Selected",
                tint = FocusEmerald,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun SecondaryActionRow(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = SlateGray,
                modifier = Modifier.size(20.dp)
            )

            Text(
                text = title,
                color = CrispWhite,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Icon(
            imageVector = ChevronRightIcon,
            contentDescription = null,
            tint = SlateGray,
            modifier = Modifier.size(18.dp)
        )
    }
}
