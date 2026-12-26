package com.personalvault.ui.screens.money

import android.widget.Toast
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.personalvault.PersonalVaultApp
import com.personalvault.data.local.entity.OverviewCardKey
import com.personalvault.data.local.model.TransactionType
import com.personalvault.ui.components.AppModule
import com.personalvault.ui.components.ModuleSwitcherPill
import com.personalvault.ui.components.TuneSlidersIcon
import com.personalvault.ui.navigation.AppIcons
import com.personalvault.ui.navigation.Screen
import com.personalvault.ui.screens.money.components.AccountsOverviewCard
import com.personalvault.ui.screens.money.components.BudgetsOverviewCard
import com.personalvault.ui.screens.money.components.CashFlowCard
import com.personalvault.ui.screens.money.components.CategoriesOverviewCard
import com.personalvault.ui.screens.money.components.MoneyBottomBar
import com.personalvault.ui.screens.money.components.MoneyTab
import com.personalvault.ui.screens.money.components.MonthPaceCard
import com.personalvault.ui.screens.money.components.NetWorthCard
import com.personalvault.ui.screens.money.components.PendingCard
import com.personalvault.ui.screens.money.components.PeriodBottomSheet
import com.personalvault.ui.screens.money.components.QuickActionsBottomSheet
import com.personalvault.ui.screens.money.components.SavingsGoalsCard
import com.personalvault.ui.theme.FocusEmerald
import com.personalvault.ui.theme.OnPrimaryMint
import com.personalvault.ui.screens.money.components.ScheduledCard
import com.personalvault.ui.screens.money.components.TotalBalanceCard
import com.personalvault.ui.theme.CrispWhite
import com.personalvault.ui.theme.DeepObsidian
import com.personalvault.ui.theme.SlateGray
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoneyOverviewScreen(
    onOpenDrawer: () -> Unit = {},
    onNavigateToHabits: () -> Unit = {},
    onNavigateToCustomizeOverview: () -> Unit = {},
    onNavigateToTransactions: () -> Unit = {},
    onNavigateToAccounts: () -> Unit = {},
    onNavigateToAccountDetail: (Long) -> Unit = {},
    onNavigateToBudgets: () -> Unit = {},
    onNavigateToEditBudget: (Long?, Long?) -> Unit = { _, _ -> },
    onNavigateToDebts: () -> Unit = {},
    onNavigateToNewDebt: () -> Unit = {},
    onNavigateToEditTransaction: (TransactionType) -> Unit = {},
    onNavigateToAddAccount: () -> Unit = {},
    onNavigateToModule: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val container = remember {
        (context.applicationContext as PersonalVaultApp).container
    }
    val viewModel: MoneyOverviewViewModel = viewModel(
        factory = MoneyOverviewViewModel.provideFactory(
            moneyRepository = container.moneyRepository,
            preferencesRepository = container.preferencesRepository
        )
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val visibleCards = remember(uiState.cardConfigs) {
        uiState.cardConfigs
            .filter { it.isVisible }
            .sortedBy { it.sortOrder }
    }
    var showQuickActionsSheet by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            MoneyOverviewTopBar(
                onMenuClick = onOpenDrawer,
                onCustomizeClick = onNavigateToCustomizeOverview
            )
        },
        bottomBar = {
            MoneyBottomBar(
                activeTab = MoneyTab.OVERVIEW,
                onOverviewClick = { /* Already on Overview */ },
                onTransactionsClick = onNavigateToTransactions,
                onAccountsClick = onNavigateToAccounts,
                onBudgetsClick = onNavigateToBudgets,
                onFabClick = { showQuickActionsSheet = true },
                fabContentDescription = "Quick actions"
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = 96.dp
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(
                    items = visibleCards,
                    key = { it.cardKey }
                ) { config ->
                    when (OverviewCardKey.fromKey(config.cardKey)) {
                        OverviewCardKey.TOTAL_BALANCE -> TotalBalanceCard(
                            state = uiState.totalBalance,
                            onPreviousPeriod = viewModel::onPreviousPeriod,
                            onNextPeriod = viewModel::onNextPeriod,
                            onOpenPeriodPicker = viewModel::onOpenPeriodSheet,
                            onOptionsClick = {
                                Toast.makeText(context, "Total Balance options coming soon", Toast.LENGTH_SHORT).show()
                            }
                        )

                        OverviewCardKey.MONTH_PACE -> MonthPaceCard(
                            state = uiState.monthPace
                        )

                        OverviewCardKey.ACCOUNTS -> AccountsOverviewCard(
                            state = uiState.accountsOverview,
                            onNavigateToAccounts = onNavigateToAccounts,
                            onAccountClick = onNavigateToAccountDetail
                        )

                        OverviewCardKey.CASH_FLOW -> CashFlowCard(
                            state = uiState.cashFlow,
                            onSelectMonthIndex = viewModel::onSelectCashFlowMonth,
                            onOptionsClick = {
                                Toast.makeText(context, "Cash Flow options coming soon", Toast.LENGTH_SHORT).show()
                            }
                        )

                        OverviewCardKey.CATEGORIES -> CategoriesOverviewCard(
                            state = uiState.categories,
                            onSelectTab = viewModel::onSelectCategoryTab,
                            onOptionsClick = {
                                Toast.makeText(context, "Category options coming soon", Toast.LENGTH_SHORT).show()
                            }
                        )

                        OverviewCardKey.BUDGETS -> BudgetsOverviewCard(
                            state = uiState.budgets,
                            onNavigateToBudgets = onNavigateToBudgets,
                            onAddBudgetClick = { onNavigateToEditBudget(null, null) }
                        )

                        OverviewCardKey.SCHEDULED -> ScheduledCard(
                            state = uiState.scheduled,
                            onTransactionClick = { onNavigateToTransactions() }
                        )

                        OverviewCardKey.PENDING -> PendingCard(
                            state = uiState.pending,
                            onViewPendingClick = onNavigateToTransactions,
                            onTransactionClick = { onNavigateToTransactions() }
                        )

                        OverviewCardKey.SAVINGS_GOALS -> SavingsGoalsCard(
                            state = uiState.savingsGoals,
                            onNavigateToSavingsGoals = {
                                Toast.makeText(context, "Savings goals coming soon", Toast.LENGTH_SHORT).show()
                            }
                        )

                        OverviewCardKey.NET_WORTH -> NetWorthCard(
                            state = uiState.netWorth,
                            onNavigateToDebts = onNavigateToDebts
                        )

                        null -> Unit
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
                    .padding(bottom = 16.dp, end = 16.dp)
            )
        }
    }

    if (uiState.totalBalance.isPeriodSheetOpen) {
        PeriodBottomSheet(
            selectedPeriod = uiState.totalBalance.selectedPeriod,
            onSelectPeriod = viewModel::onSelectPeriod,
            onDismissRequest = viewModel::onDismissPeriodSheet
        )
    }

    if (showQuickActionsSheet) {
        QuickActionsBottomSheet(
            onDismiss = { showQuickActionsSheet = false },
            onAddExpense = {
                showQuickActionsSheet = false
                onNavigateToEditTransaction(TransactionType.EXPENSE)
            },
            onAddIncome = {
                showQuickActionsSheet = false
                onNavigateToEditTransaction(TransactionType.INCOME)
            },
            onTransferFunds = {
                showQuickActionsSheet = false
                onNavigateToEditTransaction(TransactionType.TRANSFER)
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
private fun MoneyOverviewTopBar(
    onMenuClick: () -> Unit,
    onCustomizeClick: () -> Unit
) {
    val today = remember { LocalDate.now() }
    val liveDateLabel = remember(today) {
        today.format(DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.getDefault()))
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(DeepObsidian)
            .statusBarsPadding()
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onMenuClick) {
            Icon(
                imageVector = Icons.Default.Menu,
                contentDescription = "Open navigation drawer",
                tint = CrispWhite
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = liveDateLabel,
                color = SlateGray,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Overview",
                color = CrispWhite,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }

        IconButton(onClick = onCustomizeClick) {
            Icon(
                imageVector = TuneSlidersIcon,
                contentDescription = "Customize overview",
                tint = CrispWhite,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
