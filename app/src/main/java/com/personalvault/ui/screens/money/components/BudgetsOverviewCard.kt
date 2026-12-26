package com.personalvault.ui.screens.money.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personalvault.ui.screens.money.BudgetItemUiModel
import com.personalvault.ui.screens.money.BudgetsOverviewUiState
import com.personalvault.ui.theme.CrispWhite
import com.personalvault.ui.theme.ExpenseRed
import com.personalvault.ui.theme.FocusEmerald
import com.personalvault.ui.theme.ProgressRail
import com.personalvault.ui.theme.SlateGray
import com.personalvault.ui.theme.WarningAmber

@Composable
fun BudgetsOverviewCard(
    state: BudgetsOverviewUiState,
    onNavigateToBudgets: () -> Unit,
    onAddBudgetClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OverviewCardContainer(modifier = modifier) {
        OverviewUppercaseHeader(
            title = "BUDGETS",
            trailingContentDescription = "View budgets",
            onTrailingClick = onNavigateToBudgets
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (state.items.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "No budgets found. Create one to get started.",
                    color = SlateGray,
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 22.sp
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Add budget",
                    color = FocusEmerald,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onAddBudgetClick)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                state.items.forEach { budget ->
                    BudgetProgressRow(budget = budget)
                }
            }
        }
    }
}

@Composable
private fun BudgetProgressRow(budget: BudgetItemUiModel) {
    val barColor = when {
        budget.isOverBudget || budget.progressFraction > 1f -> ExpenseRed
        budget.progressFraction >= 0.8f -> WarningAmber
        else -> FocusEmerald
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = budget.name,
                color = CrispWhite,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "${budget.spentFormatted} / ${budget.limitFormatted}",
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
            val fillW = (size.width * budget.progressFraction.coerceIn(0f, 1f)).coerceAtLeast(0f)
            if (fillW > 0f) {
                drawRoundRect(
                    color = barColor,
                    topLeft = Offset.Zero,
                    size = Size(fillW.coerceAtLeast(size.height), size.height),
                    cornerRadius = radius
                )
            }
        }
    }
}

