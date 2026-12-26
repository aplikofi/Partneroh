package com.personalvault.ui.screens.money.account

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.personalvault.PersonalVaultApp
import com.personalvault.data.local.model.TransactionType
import com.personalvault.ui.components.AppModule
import com.personalvault.ui.components.ModuleSwitcherPill
import com.personalvault.ui.navigation.AppIcons
import com.personalvault.ui.navigation.Screen
import com.personalvault.ui.screens.money.MoneyOverviewViewModel
import com.personalvault.ui.screens.money.components.AccountsOverviewCard
import com.personalvault.ui.screens.money.components.MoneyBottomBar
import com.personalvault.ui.screens.money.components.MoneyTab
import com.personalvault.ui.screens.money.components.OverviewCardContainer
import com.personalvault.ui.screens.money.components.QuickActionsBottomSheet
import com.personalvault.ui.theme.BorderOutline
import com.personalvault.ui.theme.CrispWhite
import com.personalvault.ui.theme.DeepObsidian
import com.personalvault.ui.theme.FocusEmerald
import com.personalvault.ui.theme.OnPrimaryMint
import com.personalvault.ui.theme.SlateGraphite
import com.personalvault.ui.theme.SlateGray

@Composable
fun AccountsListScreen(
    onOpenDrawer: () -> Unit,
    onNavigateToOverview: () -> Unit,
    onNavigateToTransactions: () -> Unit,
    onNavigateToBudgets: () -> Unit,
    onNavigateToAccountDetail: (Long) -> Unit,
    onAddAccount: () -> Unit,
    onNavigateToHabits: () -> Unit = {},
    onNavigateToModule: (String) -> Unit = {},
    onNavigateToEditTransaction: (TransactionType) -> Unit = {},
    onNavigateToEditBudget: () -> Unit = {},
    onNavigateToNewDebt: () -> Unit = {},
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
    var showQuickActionsSheet by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DeepObsidian)
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onOpenDrawer) {
                    Icon(
                        imageVector = Icons.Default.Menu,
                        contentDescription = "Open navigation drawer",
                        tint = CrispWhite
                    )
                }

                Text(
                    text = "Accounts",
                    color = CrispWhite,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )

                IconButton(onClick = onAddAccount) {
                    Icon(
                        imageVector = AppIcons.CenterPlus,
                        contentDescription = "Add account",
                        tint = FocusEmerald,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        },
        bottomBar = {
            MoneyBottomBar(
                activeTab = MoneyTab.ACCOUNTS,
                onOverviewClick = onNavigateToOverview,
                onTransactionsClick = onNavigateToTransactions,
                onAccountsClick = { /* Already on Accounts */ },
                onBudgetsClick = onNavigateToBudgets,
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
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(DeepObsidian),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 80.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "accounts_summary") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(SlateGraphite)
                        .border(1.dp, BorderOutline, RoundedCornerShape(16.dp))
                        .padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "TOTAL BALANCE",
                            color = SlateGray,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.8.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = uiState.totalBalance.displayBalanceFormatted,
                            color = CrispWhite,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "NET WORTH",
                            color = SlateGray,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.8.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = uiState.netWorth.netWorthFormatted,
                            color = FocusEmerald,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (uiState.accountsOverview.accounts.isEmpty()) {
                item(key = "empty_accounts") {
                    OverviewCardContainer {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "No accounts yet. Add your bank, cash, or credit accounts to start tracking balances.",
                                color = SlateGray,
                                fontSize = 14.sp,
                                textAlign = TextAlign.Center,
                                lineHeight = 20.sp
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = onAddAccount,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = FocusEmerald,
                                    contentColor = OnPrimaryMint
                                )
                            ) {
                                Text("Add account", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                item(key = "accounts_list_card") {
                    AccountsOverviewCard(
                        state = uiState.accountsOverview,
                        onNavigateToAccounts = onAddAccount,
                        onAccountClick = onNavigateToAccountDetail
                    )
                }

                item(key = "add_account_cta") {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = onAddAccount,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SlateGraphite,
                                contentColor = FocusEmerald
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, BorderOutline, RoundedCornerShape(14.dp))
                        ) {
                            Text(
                                text = "+ Add account",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        }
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
                onNavigateToEditBudget()
            },
            onCreateSavingsGoal = {
                showQuickActionsSheet = false
                Toast.makeText(context, "Savings goals coming soon", Toast.LENGTH_SHORT).show()
            },
            onAddAccount = {
                showQuickActionsSheet = false
                onAddAccount()
            }
        )
    }
}

