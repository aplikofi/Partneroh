package com.personalvault.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.personalvault.ui.navigation.AppIcons
import com.personalvault.ui.navigation.Screen
import com.personalvault.ui.theme.BorderOutline
import com.personalvault.ui.theme.ElevatedSteel
import com.personalvault.ui.theme.FocusEmerald
import com.personalvault.ui.theme.OnPrimaryMint
import com.personalvault.ui.theme.SlateGray

enum class AppModule {
    HABITS,
    MONEY,
    ALARMS,
    POMODORO
}

/**
 * Floating 4-module switcher tray positioned above the bottom bar,
 * allowing instant switching between Habits, Money, Alarms, and Pomodoro.
 */
@Composable
fun ModuleSwitcherPill(
    activeModule: AppModule = AppModule.HABITS,
    onNavigateToScreen: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(ElevatedSteel.copy(alpha = 0.96f))
            .border(1.dp, BorderOutline, CircleShape)
            .padding(horizontal = 6.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        val isHabitsActive = activeModule == AppModule.HABITS
        val isMoneyActive = activeModule == AppModule.MONEY
        val isAlarmsActive = activeModule == AppModule.ALARMS
        val isPomodoroActive = activeModule == AppModule.POMODORO

        // 1. Habits module
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(if (isHabitsActive) FocusEmerald else Color.Transparent)
                .clickable {
                    if (!isHabitsActive) {
                        onNavigateToScreen(Screen.Today.route)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = AppIcons.Habits,
                contentDescription = "Habits",
                tint = if (isHabitsActive) OnPrimaryMint else SlateGray,
                modifier = Modifier.size(if (isHabitsActive) 18.dp else 20.dp)
            )
        }

        // 2. Money module (Indian Rupee ₹ icon)
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(if (isMoneyActive) FocusEmerald else Color.Transparent)
                .clickable {
                    if (!isMoneyActive) {
                        onNavigateToScreen(Screen.Money.route)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = AppIcons.Money,
                contentDescription = "Money",
                tint = if (isMoneyActive) OnPrimaryMint else SlateGray,
                modifier = Modifier.size(20.dp)
            )
        }

        // 3. Alarms module
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(if (isAlarmsActive) FocusEmerald else Color.Transparent)
                .clickable {
                    if (!isAlarmsActive) {
                        onNavigateToScreen(Screen.Alarms.route)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = AppIcons.Alarm,
                contentDescription = "Alarms",
                tint = if (isAlarmsActive) OnPrimaryMint else SlateGray,
                modifier = Modifier.size(20.dp)
            )
        }

        // 4. Pomodoro module
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(if (isPomodoroActive) FocusEmerald else Color.Transparent)
                .clickable {
                    if (!isPomodoroActive) {
                        onNavigateToScreen(Screen.Pomodoro.route)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = AppIcons.Timer,
                contentDescription = "Pomodoro",
                tint = if (isPomodoroActive) OnPrimaryMint else SlateGray,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
