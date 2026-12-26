package com.personalvault.ui.screens.money.budget

import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.personalvault.PersonalVaultApp
import com.personalvault.data.local.model.TransactionType
import com.personalvault.domain.engine.BudgetStatus
import com.personalvault.ui.components.AppModule
import com.personalvault.ui.components.ModuleSwitcherPill
import com.personalvault.ui.components.form.CategoryIconCatalog
import com.personalvault.ui.navigation.Screen
import com.personalvault.ui.screens.money.MoneyIcons
import com.personalvault.ui.screens.money.components.MoneyBottomBar
import com.personalvault.ui.screens.money.components.MoneyTab
import com.personalvault.ui.screens.money.components.QuickActionsBottomSheet
import com.personalvault.ui.theme.BorderOutline
import com.personalvault.ui.theme.CrispWhite
import com.personalvault.ui.theme.DeepObsidian
import com.personalvault.ui.theme.ElevatedSteel
import com.personalvault.ui.theme.ElevatedSurface
import com.personalvault.ui.theme.ExpenseRed
import com.personalvault.ui.theme.FocusEmerald
import com.personalvault.ui.theme.OnPrimaryMint
import com.personalvault.ui.theme.ProgressRail
import com.personalvault.ui.theme.SlateGraphite
import com.personalvault.ui.theme.SlateGray
import com.personalvault.ui.theme.WarningAmber

@Composable
fun BudgetsScreen(
    onNavigateToHabits: () -> Unit = {},
    onNavigateToModule: (String) -> Unit = {},
    onNavigateToOverview: () -> Unit = {},
    onNavigateToTransactions: () -> Unit = {},
    onNavigateToAccounts: () -> Unit = {},
    onNavigateToEditBudget: (budgetId: Long?, suggestedCategoryId: Long?) -> Unit = { _, _ -> },
    onNavigateToAddTransaction: (TransactionType) -> Unit = {},
    onNavigateToAddAccount: () -> Unit = {},
    onNavigateToNewDebt: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val container = remember {
        (context.applicationContext as PersonalVaultApp).container
    }
    val viewModel: BudgetsViewModel = viewModel(
        factory = BudgetsViewModel.provideFactory(
            moneyRepository = container.moneyRepository,
            preferencesRepository = container.preferencesRepository
        )
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showQuickActionsSheet by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = DeepObsidian,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            MoneyBottomBar(
                activeTab = MoneyTab.BUDGETS,
                onOverviewClick = onNavigateToOverview,
                onTransactionsClick = onNavigateToTransactions,
                onAccountsClick = onNavigateToAccounts,
                onBudgetsClick = { /* Already on Budgets */ },
                onFabClick = { showQuickActionsSheet = true },
                fabContentDescription = "Quick actions"
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DeepObsidian)
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                // Segmented Status Tabs (Active | Upcoming | Ended) + "+" Quick Add
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(SlateGraphite)
                            .border(1.dp, BorderOutline, RoundedCornerShape(14.dp))
                            .padding(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(
                            BudgetStatus.ACTIVE to "Active",
                            BudgetStatus.UPCOMING to "Upcoming",
                            BudgetStatus.ENDED to "Ended"
                        ).forEach { (status, label) ->
                            val isSelected = uiState.selectedTab == status
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSelected) ElevatedSurface else Color.Transparent)
                                    .clickable { viewModel.onSelectTab(status) }
                                    .padding(vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    color = if (isSelected) CrispWhite else SlateGray,
                                    fontSize = 14.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(SlateGraphite)
                            .border(1.dp, BorderOutline, CircleShape)
                            .clickable { onNavigateToEditBudget(null, null) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Add budget",
                            tint = CrispWhite,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 4.dp,
                        bottom = 96.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    val suggestion = uiState.smartSuggestion
                    val suggestionAmt = uiState.smartSuggestionFormatted
                    if (suggestion != null && suggestionAmt != null && uiState.selectedTab == BudgetStatus.ACTIVE) {
                        item(key = "smart_budget_suggestion") {
                            SmartBudgetSuggestionCard(
                                categoryName = suggestion.categoryName,
                                iconName = suggestion.iconName,
                                colorHex = suggestion.colorHex,
                                averageFormatted = suggestionAmt,
                                onClick = { onNavigateToEditBudget(null, suggestion.categoryId) }
                            )
                        }
                    }

                    if (uiState.displayedBudgets.isEmpty()) {
                        item(key = "empty_budgets_state") {
                            EmptyBudgetsState(
                                selectedTab = uiState.selectedTab,
                                onAddBudget = { onNavigateToEditBudget(null, null) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 64.dp, bottom = 32.dp)
                            )
                        }
                    } else {
                        items(
                            items = uiState.displayedBudgets,
                            key = { it.id }
                        ) { card ->
                            BudgetProgressCard(
                                card = card,
                                onEdit = { onNavigateToEditBudget(card.id, null) },
                                onDelete = { viewModel.onRequestDelete(card) }
                            )
                        }
                    }
                }
            }

            ModuleSwitcherPill(
                activeModule = AppModule.MONEY,
                onNavigateToScreen = { route ->
                    if (route == Screen.Today.route || route == Screen.Habits.route) {
                        onNavigateToHabits()
                    } else {
                        onNavigateToModule(route)
                    }
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 12.dp)
            )
        }
    }

    val pendingDelete = uiState.pendingDeleteBudget
    if (pendingDelete != null) {
        AlertDialog(
            onDismissRequest = viewModel::onDismissDelete,
            containerColor = SlateGraphite,
            title = {
                Text(
                    text = "Delete budget?",
                    color = CrispWhite,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Remove \"${pendingDelete.name}\" budget? Your underlying transactions will not be deleted.",
                    color = SlateGray,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = viewModel::onConfirmDelete,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ExpenseRed,
                        contentColor = CrispWhite
                    )
                ) {
                    Text("Delete", fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::onDismissDelete) {
                    Text("Cancel", color = SlateGray)
                }
            }
        )
    }

    if (showQuickActionsSheet) {
        QuickActionsBottomSheet(
            onDismiss = { showQuickActionsSheet = false },
            onAddExpense = {
                showQuickActionsSheet = false
                onNavigateToAddTransaction(TransactionType.EXPENSE)
            },
            onAddIncome = {
                showQuickActionsSheet = false
                onNavigateToAddTransaction(TransactionType.INCOME)
            },
            onTransferFunds = {
                showQuickActionsSheet = false
                onNavigateToAddTransaction(TransactionType.TRANSFER)
            },
            onDebtOrLoan = {
                showQuickActionsSheet = false
                onNavigateToNewDebt()
            },
            onCreateBudget = {
                showQuickActionsSheet = false
                onNavigateToEditBudget(null, null)
            },
            onCreateSavingsGoal = {
                showQuickActionsSheet = false
                Toast.makeText(context, "Savings goals coming soon", Toast.LENGTH_SHORT).show()
            },
            onAddAccount = {
                showQuickActionsSheet = false
                onNavigateToAddAccount()
            }
        )
    }
}

@Composable
private fun SmartBudgetSuggestionCard(
    categoryName: String,
    iconName: String,
    colorHex: Long,
    averageFormatted: String,
    onClick: () -> Unit
) {
    val catColor = Color(colorHex)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SlateGraphite)
            .border(1.dp, BorderOutline, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(catColor.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = CategoryIconCatalog.resolveIcon(iconName),
                contentDescription = categoryName,
                tint = catColor,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Set a budget for $categoryName",
                color = CrispWhite,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "Your biggest unbudgeted category · $averageFormatted a month, three-month average",
                color = SlateGray,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = "Create suggested budget",
            tint = SlateGray,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun BudgetProgressCard(
    card: BudgetCardUiModel,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val barColor = when {
        card.isOverBudget || card.progressFraction > 1f -> ExpenseRed
        card.progressFraction >= 0.8f -> WarningAmber
        else -> FocusEmerald
    }
    val iconColor = Color(card.iconColorHex)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SlateGraphite)
            .border(1.dp, BorderOutline, RoundedCornerShape(16.dp))
            .clickable(onClick = onEdit)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(iconColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (card.isAllExpenses) {
                        MoneyIcons.AccountsWallet
                    } else {
                        CategoryIconCatalog.resolveIcon(card.iconName)
                    },
                    contentDescription = card.name,
                    tint = iconColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = card.name,
                    color = CrispWhite,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = card.subtitle,
                    color = SlateGray,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete budget",
                    tint = SlateGray,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${card.spentFormatted} of ${card.limitFormatted}",
                color = CrispWhite,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "${card.remainingLabel} · ${card.percentageUsed}%",
                color = if (card.isOverBudget) ExpenseRed else SlateGray,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
        ) {
            val radius = CornerRadius(size.height / 2f, size.height / 2f)
            drawRoundRect(
                color = ProgressRail,
                topLeft = Offset.Zero,
                size = size,
                cornerRadius = radius
            )
            val fillWidth = (size.width * card.progressFraction.coerceIn(0f, 1f))
            if (fillWidth > 0f) {
                drawRoundRect(
                    color = barColor,
                    topLeft = Offset.Zero,
                    size = Size(fillWidth.coerceAtLeast(size.height), size.height),
                    cornerRadius = radius
                )
            }
        }

        val rolloverText = card.rolloverBadgeText
        if (!rolloverText.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(ElevatedSteel)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = rolloverText,
                    color = SlateGray,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun EmptyBudgetsState(
    selectedTab: BudgetStatus,
    onAddBudget: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(ElevatedSteel),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = CategoryIconCatalog.CoinPiggy,
                contentDescription = null,
                tint = SlateGray,
                modifier = Modifier.size(30.dp)
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        val emptyMessage = when (selectedTab) {
            BudgetStatus.ACTIVE -> "No budgets found. Create one to get started."
            BudgetStatus.UPCOMING -> "No upcoming budgets scheduled."
            BudgetStatus.ENDED -> "No ended budgets yet."
        }
        Text(
            text = emptyMessage,
            color = CrispWhite,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            lineHeight = 23.sp,
            modifier = Modifier.padding(horizontal = 24.dp)
        )

        Spacer(modifier = Modifier.height(18.dp))

        Button(
            onClick = onAddBudget,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = FocusEmerald,
                contentColor = OnPrimaryMint
            ),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 13.dp)
        ) {
            Text(
                text = "Add budget",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

