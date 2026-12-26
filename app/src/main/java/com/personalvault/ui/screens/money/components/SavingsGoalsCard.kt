package com.personalvault.ui.screens.money.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personalvault.ui.screens.money.SavingsGoalItemUiModel
import com.personalvault.ui.screens.money.SavingsGoalsUiState
import com.personalvault.ui.theme.CrispWhite
import com.personalvault.ui.theme.FocusEmerald
import com.personalvault.ui.theme.ProgressRail
import com.personalvault.ui.theme.SlateGray

@Composable
fun SavingsGoalsCard(
    state: SavingsGoalsUiState,
    onNavigateToSavingsGoals: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    OverviewCardContainer(modifier = modifier) {
        OverviewUppercaseHeader(
            title = "SAVINGS GOALS",
            trailingContentDescription = "View savings goals",
            onTrailingClick = onNavigateToSavingsGoals
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (state.items.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No savings goals yet",
                    color = SlateGray,
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                state.items.forEach { goal ->
                    SavingsGoalRow(goal = goal)
                }
            }
        }
    }
}

@Composable
private fun SavingsGoalRow(goal: SavingsGoalItemUiModel) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = goal.name,
                color = CrispWhite,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "${goal.savedFormatted} / ${goal.targetFormatted}",
                color = SlateGray,
                fontSize = 13.sp
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
        ) {
            val radius = CornerRadius(size.height / 2f, size.height / 2f)
            drawRoundRect(
                color = ProgressRail,
                topLeft = Offset.Zero,
                size = size,
                cornerRadius = radius
            )
            val fillW = (size.width * goal.progressFraction.coerceIn(0f, 1f)).coerceAtLeast(0f)
            if (fillW > 0f) {
                drawRoundRect(
                    color = FocusEmerald,
                    topLeft = Offset.Zero,
                    size = Size(fillW.coerceAtLeast(size.height), size.height),
                    cornerRadius = radius
                )
            }
        }
    }
}

