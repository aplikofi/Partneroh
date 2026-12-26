package com.personalvault.ui.screens.money.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personalvault.PersonalVaultApp
import com.personalvault.data.preferences.QuickActionOption
import com.personalvault.ui.components.DollarCircleIcon
import com.personalvault.ui.components.form.CategoryIconCatalog
import com.personalvault.ui.screens.money.MoneyIcons
import com.personalvault.ui.theme.BorderOutline
import com.personalvault.ui.theme.CrispWhite
import com.personalvault.ui.theme.ElevatedSteel
import com.personalvault.ui.theme.ProgressRail
import com.personalvault.ui.theme.SlateGraphite
import com.personalvault.ui.theme.SlateGray

private data class QuickActionSpec(
    val id: String,
    val icon: ImageVector,
    val title: String,
    val subtitle: String?,
    val action: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickActionsBottomSheet(
    onDismiss: () -> Unit,
    onAddExpense: () -> Unit,
    onAddIncome: () -> Unit,
    onTransferFunds: () -> Unit,
    onDebtOrLoan: () -> Unit,
    onCreateBudget: () -> Unit,
    onCreateSavingsGoal: () -> Unit,
    onAddAccount: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val prefsRepo = (context.applicationContext as? PersonalVaultApp)?.container?.preferencesRepository
    val enabledIds = if (prefsRepo != null) {
        val prefs by prefsRepo.preferences.collectAsStateWithLifecycle()
        prefs.enabledQuickActions
    } else {
        QuickActionOption.defaultIds
    }

    val primaryItems = listOf(
        QuickActionSpec(
            id = QuickActionOption.ADD_EXPENSE.id,
            icon = CategoryIconCatalog.ReceiptCheck,
            title = "Add expense",
            subtitle = "Track your spending like food, shopping, or bills.",
            action = onAddExpense
        ),
        QuickActionSpec(
            id = QuickActionOption.ADD_INCOME.id,
            icon = DollarCircleIcon,
            title = "Add income",
            subtitle = "Log salary, bonuses, or money received.",
            action = onAddIncome
        ),
        QuickActionSpec(
            id = QuickActionOption.TRANSFER_FUNDS.id,
            icon = MoneyIcons.SwapHoriz,
            title = "Transfer funds",
            subtitle = "Move money between your accounts.",
            action = onTransferFunds
        ),
        QuickActionSpec(
            id = QuickActionOption.DEBT_OR_LOAN.id,
            icon = DollarCircleIcon,
            title = "Debt or loan",
            subtitle = "Record money you lend or borrow.",
            action = onDebtOrLoan
        )
    ).filter { it.id in enabledIds }

    val secondaryItems = listOf(
        QuickActionSpec(
            id = QuickActionOption.CREATE_BUDGET.id,
            icon = MoneyIcons.BudgetsBars,
            title = "Create budget",
            subtitle = null,
            action = onCreateBudget
        ),
        QuickActionSpec(
            id = QuickActionOption.CREATE_SAVINGS_GOAL.id,
            icon = CategoryIconCatalog.CoinPiggy,
            title = "Create savings goal",
            subtitle = null,
            action = onCreateSavingsGoal
        ),
        QuickActionSpec(
            id = QuickActionOption.ADD_ACCOUNT.id,
            icon = MoneyIcons.BankBuilding,
            title = "Add account",
            subtitle = null,
            action = onAddAccount
        )
    ).filter { it.id in enabledIds }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SlateGraphite,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 20.dp)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Quick actions",
                    color = CrispWhite,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(ElevatedSteel)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close quick actions",
                        tint = SlateGray,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (primaryItems.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(ProgressRail)
                        .border(1.dp, BorderOutline, RoundedCornerShape(16.dp))
                ) {
                    primaryItems.forEachIndexed { idx, spec ->
                        QuickActionRow(
                            icon = spec.icon,
                            title = spec.title,
                            subtitle = spec.subtitle,
                            onClick = {
                                onDismiss()
                                spec.action()
                            }
                        )
                        if (idx < primaryItems.lastIndex) {
                            HorizontalDivider(thickness = 1.dp, color = BorderOutline)
                        }
                    }
                }
            }

            if (secondaryItems.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(ProgressRail)
                        .border(1.dp, BorderOutline, RoundedCornerShape(16.dp))
                ) {
                    secondaryItems.forEachIndexed { idx, spec ->
                        QuickActionRow(
                            icon = spec.icon,
                            title = spec.title,
                            subtitle = spec.subtitle,
                            onClick = {
                                onDismiss()
                                spec.action()
                            }
                        )
                        if (idx < secondaryItems.lastIndex) {
                            HorizontalDivider(thickness = 1.dp, color = BorderOutline)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun QuickActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(ElevatedSteel),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = CrispWhite,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = CrispWhite,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = SlateGray,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            }
        }
    }
}

