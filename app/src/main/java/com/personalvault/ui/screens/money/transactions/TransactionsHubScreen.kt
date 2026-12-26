package com.personalvault.ui.screens.money.transactions

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
import com.personalvault.data.local.entity.AccountEntity
import com.personalvault.data.local.entity.CategoryEntity
import com.personalvault.data.local.model.TransactionType
import com.personalvault.ui.components.AppModule
import com.personalvault.ui.components.CategoryIcons
import com.personalvault.ui.components.ModuleSwitcherPill
import com.personalvault.ui.components.TuneSlidersIcon
import com.personalvault.ui.components.form.CategoryIconCatalog
import com.personalvault.ui.navigation.Screen
import com.personalvault.ui.screens.money.MoneyIcons
import com.personalvault.ui.screens.money.components.MoneyBottomBar
import com.personalvault.ui.screens.money.components.MoneyTab
import com.personalvault.ui.screens.money.components.OverviewCardContainer
import com.personalvault.ui.screens.money.components.PeriodFilter
import com.personalvault.ui.screens.money.components.QuickActionsBottomSheet
import com.personalvault.ui.screens.money.statistics.StatisticsFeedContent
import com.personalvault.ui.theme.BorderOutline
import com.personalvault.ui.theme.CrispWhite
import com.personalvault.ui.theme.DeepObsidian
import com.personalvault.ui.theme.ElevatedSteel
import com.personalvault.ui.theme.ElevatedSurface
import com.personalvault.ui.theme.ExpenseRed
import com.personalvault.ui.theme.FocusEmerald
import com.personalvault.ui.theme.IncomeGreen
import com.personalvault.ui.theme.OnPrimaryMint
import com.personalvault.ui.theme.ProgressRail
import com.personalvault.ui.theme.SlateGraphite
import com.personalvault.ui.theme.SlateGray

@Composable
fun TransactionsHubScreen(
    initialTab: TransactionsHubTab = TransactionsHubTab.TRANSACTIONS,
    initialMonthOffset: Int = 0,
    onNavigateToHabits: () -> Unit = {},
    onNavigateToModule: (String) -> Unit = {},
    onNavigateToOverview: () -> Unit = {},
    onNavigateToAccounts: () -> Unit = {},
    onNavigateToBudgets: () -> Unit = {},
    onNavigateToAddTransaction: (TransactionType) -> Unit = {},
    onNavigateToEditTransaction: (TransactionType, Long, Long) -> Unit = { _, _, _ -> },
    onNavigateToAddAccount: () -> Unit = {},
    onNavigateToAccountDetail: (Long) -> Unit = {},
    onNavigateToEditBudget: () -> Unit = {},
    onNavigateToNewDebt: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val container = remember {
        (context.applicationContext as PersonalVaultApp).container
    }
    val viewModel: TransactionsHubViewModel = viewModel(
        key = "transactions_hub_${initialTab.name}_$initialMonthOffset",
        factory = TransactionsHubViewModel.provideFactory(
            moneyRepository = container.moneyRepository,
            preferencesRepository = container.preferencesRepository,
            initialTab = initialTab,
            initialMonthOffset = initialMonthOffset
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
                activeTab = MoneyTab.TRANSACTIONS,
                onOverviewClick = onNavigateToOverview,
                onTransactionsClick = { /* Already on Transactions */ },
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
                .background(DeepObsidian)
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                // 1. Shared Top Hub Bar (Transactions | Statistics, Search, Filter)
                TransactionsHubTopBar(
                    activeTab = uiState.activeTab,
                    isSearchActive = uiState.isSearchActive,
                    hasActiveFilters = uiState.hasActiveSheetFilters,
                    onSelectTab = viewModel::onSelectTab,
                    onToggleSearch = viewModel::onToggleSearch,
                    onOpenFilters = viewModel::onOpenFilterSheet
                )

                // Inline Expandable Search Bar
                AnimatedVisibility(visible = uiState.isSearchActive) {
                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = viewModel::onSearchQueryChange,
                        placeholder = {
                            Text(
                                text = "Search notes, payees, categories, accounts",
                                color = SlateGray,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        trailingIcon = {
                            if (uiState.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.onSearchQueryChange("") }) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Clear search",
                                        tint = SlateGray,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = CrispWhite,
                            unfocusedTextColor = CrispWhite,
                            focusedContainerColor = SlateGraphite,
                            unfocusedContainerColor = SlateGraphite,
                            focusedBorderColor = FocusEmerald,
                            unfocusedBorderColor = BorderOutline,
                            cursorColor = FocusEmerald
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 10.dp)
                    )
                }

                // 2. Period Granularity Bar (Day | Week | Month | Year | All time)
                PeriodGranularityBar(
                    selectedPeriod = uiState.selectedPeriod,
                    onSelectPeriod = viewModel::onSelectPeriod,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                // 3. Period Navigator Row (< October 2026 >)
                PeriodNavigatorHeader(
                    periodLabel = uiState.periodLabel,
                    canNavigateBack = uiState.canNavigateBack,
                    canNavigateForward = uiState.canNavigateForward,
                    onPrevious = viewModel::onPreviousPeriod,
                    onNext = viewModel::onNextPeriod,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                // 4. Content Slot (Transactions Ledger vs Statistics Placeholder)
                when (uiState.activeTab) {
                    TransactionsHubTab.TRANSACTIONS -> {
                        TransactionsLedgerContent(
                            uiState = uiState,
                            onToggleTypeChip = viewModel::onToggleTypeChip,
                            onClearDateFilter = viewModel::onClearDateFilter,
                            onClearFilters = viewModel::onClearAllFilters,
                            onAddTransaction = { onNavigateToAddTransaction(TransactionType.EXPENSE) },
                            onEditTransaction = { row ->
                                onNavigateToEditTransaction(row.type, row.accountId, row.id)
                            },
                            onDeleteTransaction = viewModel::onRequestDeleteTransaction,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    TransactionsHubTab.STATISTICS -> {
                        StatisticsFeedContent(
                            state = uiState.statistics,
                            hasAnyFilterActive = uiState.hasAnyFilterActive,
                            onToggleWhereItWentMode = viewModel::onToggleWhereItWentMode,
                            onDrillDownCategory = viewModel::onDrillDownCategory,
                            onDrillDownDate = viewModel::onDrillDownDate,
                            onToggleChangesDirection = viewModel::onToggleChangesDirection,
                            onOpenReportSheet = viewModel::onOpenReportSheet,
                            onDismissReportSheet = viewModel::onDismissReportSheet,
                            onEditExpense = { accountId, txId ->
                                onNavigateToEditTransaction(TransactionType.EXPENSE, accountId, txId)
                            },
                            onAccountClick = onNavigateToAccountDetail,
                            onAddTransaction = { onNavigateToAddTransaction(TransactionType.EXPENSE) },
                            onClearFilters = viewModel::onClearAllFilters,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        )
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

    if (uiState.isFilterSheetOpen) {
        TransactionsFilterBottomSheet(
            accounts = uiState.accounts,
            categories = uiState.categories,
            selectedAccountIds = uiState.selectedAccountIds,
            selectedCategoryIds = uiState.selectedCategoryIds,
            onToggleAccount = viewModel::onToggleAccountFilter,
            onToggleCategory = viewModel::onToggleCategoryFilter,
            onClearAll = viewModel::onClearAllFilters,
            onDismiss = viewModel::onDismissFilterSheet
        )
    }

    val pendingDelete = uiState.pendingDeleteTransaction
    if (pendingDelete != null) {
        AlertDialog(
            onDismissRequest = viewModel::onDismissDeleteDialog,
            containerColor = SlateGraphite,
            title = {
                Text(
                    text = "Delete transaction?",
                    color = CrispWhite,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Remove \"${pendingDelete.title}\" (${pendingDelete.amountFormatted}) from your ledger? Your account balance will update automatically.",
                    color = SlateGray,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.onConfirmDeleteTransaction(context) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ExpenseRed,
                        contentColor = CrispWhite
                    )
                ) {
                    Text("Delete", fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::onDismissDeleteDialog) {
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
                onNavigateToEditBudget()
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
private fun TransactionsHubTopBar(
    activeTab: TransactionsHubTab,
    isSearchActive: Boolean,
    hasActiveFilters: Boolean,
    onSelectTab: (TransactionsHubTab) -> Unit,
    onToggleSearch: () -> Unit,
    onOpenFilters: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Segmented pill toggle: Transactions | Statistics
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(SlateGraphite)
                .border(1.dp, BorderOutline, RoundedCornerShape(14.dp))
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TransactionsHubTab.entries.forEach { tab ->
                val isSelected = activeTab == tab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) ElevatedSteel else Color.Transparent)
                        .clickable { onSelectTab(tab) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab.label,
                        color = if (isSelected) CrispWhite else SlateGray,
                        fontSize = 14.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        IconButton(
            onClick = onToggleSearch,
            modifier = Modifier.size(40.dp)
        ) {
            Icon(
                imageVector = MoneyIcons.SearchMagnifier,
                contentDescription = "Search transactions",
                tint = if (isSearchActive) FocusEmerald else CrispWhite,
                modifier = Modifier.size(21.dp)
            )
        }

        Box {
            IconButton(
                onClick = onOpenFilters,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = TuneSlidersIcon,
                    contentDescription = "Filter transactions",
                    tint = if (hasActiveFilters) FocusEmerald else CrispWhite,
                    modifier = Modifier.size(21.dp)
                )
            }
            if (hasActiveFilters) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 6.dp, end = 6.dp)
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(FocusEmerald)
                )
            }
        }
    }
}

@Composable
private fun PeriodGranularityBar(
    selectedPeriod: PeriodFilter,
    onSelectPeriod: (PeriodFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    val options = listOf(
        PeriodFilter.TODAY to "Day",
        PeriodFilter.THIS_WEEK to "Week",
        PeriodFilter.THIS_MONTH to "Month",
        PeriodFilter.THIS_YEAR to "Year",
        PeriodFilter.ALL_TIME to "All time"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(SlateGraphite)
            .border(1.dp, BorderOutline, RoundedCornerShape(14.dp))
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEach { (period, shortLabel) ->
            val isSelected = selectedPeriod == period
            Box(
                modifier = Modifier
                    .weight(if (period == PeriodFilter.ALL_TIME) 1.15f else 1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isSelected) ElevatedSteel else Color.Transparent)
                    .clickable { onSelectPeriod(period) }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = shortLabel,
                    color = if (isSelected) CrispWhite else SlateGray,
                    fontSize = 13.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun PeriodNavigatorHeader(
    periodLabel: String,
    canNavigateBack: Boolean,
    canNavigateForward: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(SlateGraphite)
                .border(1.dp, BorderOutline, CircleShape)
                .alpha(if (canNavigateBack) 1f else 0.35f)
                .clickable(enabled = canNavigateBack, onClick = onPrevious),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = "Previous period",
                tint = CrispWhite,
                modifier = Modifier.size(20.dp)
            )
        }

        Text(
            text = periodLabel,
            color = CrispWhite,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp)
        )

        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(SlateGraphite)
                .border(1.dp, BorderOutline, CircleShape)
                .alpha(if (canNavigateForward) 1f else 0.35f)
                .clickable(enabled = canNavigateForward, onClick = onNext),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Next period",
                tint = CrispWhite,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun TransactionsLedgerContent(
    uiState: TransactionsHubUiState,
    onToggleTypeChip: (LedgerTypeChip) -> Unit,
    onClearDateFilter: () -> Unit,
    onClearFilters: () -> Unit,
    onAddTransaction: () -> Unit,
    onEditTransaction: (LedgerTransactionRowUiModel) -> Unit,
    onDeleteTransaction: (LedgerTransactionRowUiModel) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Summary strip + Daily activity bar chart + Horizontal type filter chips
        item(key = "ledger_header_controls") {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = uiState.summaryStripText,
                    color = SlateGray,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                DailyActivitySparklineChart(
                    sparkline = uiState.sparkline,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(14.dp))

                TypeFilterChipsRow(
                    selectedChips = uiState.selectedTypeChips,
                    onToggleChip = onToggleTypeChip
                )

                val selectedDate = uiState.selectedDateFilter
                if (selectedDate != null || uiState.includeUncategorizedFilter) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (selectedDate != null) {
                            val dateFmt = java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy", java.util.Locale.ENGLISH)
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(100.dp))
                                    .background(FocusEmerald.copy(alpha = 0.16f))
                                    .border(1.dp, FocusEmerald.copy(alpha = 0.5f), RoundedCornerShape(100.dp))
                                    .clickable(onClick = onClearDateFilter)
                                    .padding(horizontal = 12.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = "${selectedDate.format(dateFmt)} ✕",
                                    color = FocusEmerald,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        if (uiState.includeUncategorizedFilter) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(100.dp))
                                    .background(FocusEmerald.copy(alpha = 0.16f))
                                    .border(1.dp, FocusEmerald.copy(alpha = 0.5f), RoundedCornerShape(100.dp))
                                    .clickable(onClick = onClearFilters)
                                    .padding(horizontal = 12.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = "Uncategorized ✕",
                                    color = FocusEmerald,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }

        if (uiState.dateGroups.isEmpty()) {
            item(key = "empty_transactions_state") {
                EmptyTransactionsState(
                    hasActiveFilters = uiState.hasAnyFilterActive,
                    onClearFilters = onClearFilters,
                    onAddTransaction = onAddTransaction,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 56.dp, bottom = 32.dp)
                )
            }
        } else {
            items(
                items = uiState.dateGroups,
                key = { it.date.toEpochDay() }
            ) { group ->
                LedgerDateGroupCard(
                    group = group,
                    onEditTransaction = onEditTransaction,
                    onDeleteTransaction = onDeleteTransaction
                )
            }
        }
    }
}

@Composable
private fun DailyActivitySparklineChart(
    sparkline: DailySparklineUiState,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
        ) {
            val slots = sparkline.slots
            if (slots.isEmpty()) return@Canvas

            val count = slots.size
            val gap = if (count > 20) 3.dp.toPx() else 6.dp.toPx()
            val totalGap = gap * (count - 1).coerceAtLeast(0)
            val barWidth = ((size.width - totalGap) / count.toFloat()).coerceAtLeast(2.dp.toPx())
            val baselineH = 2.5.dp.toPx()
            val maxBarH = (size.height - 2.dp.toPx()).coerceAtLeast(8.dp.toPx())
            val radius = CornerRadius(barWidth / 2f, barWidth / 2f)

            slots.forEachIndexed { idx, slot ->
                val x = idx * (barWidth + gap)
                val barH = if (slot.hasActivity) {
                    (slot.fraction * maxBarH).coerceAtLeast(5.dp.toPx())
                } else {
                    baselineH
                }
                val barColor = when {
                    slot.hasActivity -> SlateGray.copy(alpha = 0.72f)
                    slot.isToday -> FocusEmerald.copy(alpha = 0.85f)
                    else -> BorderOutline
                }
                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(x = x, y = size.height - barH),
                    size = Size(width = barWidth, height = barH),
                    cornerRadius = radius
                )
            }
        }

        if (sparkline.startLabel.isNotEmpty() || sparkline.midLabel.isNotEmpty() || sparkline.endLabel.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = sparkline.startLabel,
                    color = SlateGray,
                    fontSize = 11.sp
                )
                if (sparkline.midLabel.isNotEmpty()) {
                    Text(
                        text = sparkline.midLabel,
                        color = SlateGray,
                        fontSize = 11.sp
                    )
                }
                if (sparkline.endLabel.isNotEmpty()) {
                    Text(
                        text = sparkline.endLabel,
                        color = SlateGray,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun TypeFilterChipsRow(
    selectedChips: Set<LedgerTypeChip>,
    onToggleChip: (LedgerTypeChip) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        LedgerTypeChip.entries.forEach { chip ->
            val isSelected = chip in selectedChips
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (isSelected) FocusEmerald.copy(alpha = 0.18f) else ElevatedSteel)
                    .border(
                        width = 1.dp,
                        color = if (isSelected) FocusEmerald else BorderOutline,
                        shape = CircleShape
                    )
                    .clickable { onToggleChip(chip) }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = chip.label,
                    color = if (isSelected) FocusEmerald else CrispWhite,
                    fontSize = 13.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun LedgerDateGroupCard(
    group: LedgerDateGroupUiModel,
    onEditTransaction: (LedgerTransactionRowUiModel) -> Unit,
    onDeleteTransaction: (LedgerTransactionRowUiModel) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SlateGraphite)
            .border(1.dp, BorderOutline, RoundedCornerShape(16.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = group.dateHeaderLabel,
                color = CrispWhite,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = group.summaryRightLabel,
                color = SlateGray,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        HorizontalDivider(thickness = 1.dp, color = BorderOutline)

        group.transactions.forEachIndexed { index, row ->
            LedgerTransactionRow(
                row = row,
                onEdit = { onEditTransaction(row) },
                onDelete = { onDeleteTransaction(row) }
            )
            if (index < group.transactions.lastIndex) {
                HorizontalDivider(
                    thickness = 1.dp,
                    color = BorderOutline,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }
    }
}

@Composable
private fun LedgerTransactionRow(
    row: LedgerTransactionRowUiModel,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val badgeColor = Color(row.iconColorHex)
    val iconVector = if (row.isTransferIcon) {
        MoneyIcons.SwapHoriz
    } else {
        CategoryIconCatalog.resolveIcon(row.iconName)
    }
    val amountColor = when (row.type) {
        TransactionType.INCOME -> IncomeGreen
        TransactionType.EXPENSE -> CrispWhite
        TransactionType.TRANSFER -> SlateGray
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(badgeColor.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = iconVector,
                contentDescription = null,
                tint = badgeColor,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = row.title,
                color = if (row.isPendingOrScheduled) CrispWhite.copy(alpha = 0.8f) else CrispWhite,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = row.subtitle,
                color = SlateGray,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Text(
            text = row.amountFormatted,
            color = if (row.isPendingOrScheduled) amountColor.copy(alpha = 0.75f) else amountColor,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )

        Spacer(modifier = Modifier.width(4.dp))

        Box {
            IconButton(
                onClick = { menuExpanded = true },
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = CategoryIcons.MoreVert,
                    contentDescription = "Transaction actions",
                    tint = SlateGray,
                    modifier = Modifier.size(18.dp)
                )
            }

            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                modifier = Modifier.background(ElevatedSurface)
            ) {
                DropdownMenuItem(
                    text = { Text("Edit", color = CrispWhite) },
                    onClick = {
                        menuExpanded = false
                        onEdit()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Delete", color = ExpenseRed) },
                    onClick = {
                        menuExpanded = false
                        onDelete()
                    }
                )
            }
        }
    }
}

@Composable
private fun EmptyTransactionsState(
    hasActiveFilters: Boolean,
    onClearFilters: () -> Unit,
    onAddTransaction: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(ElevatedSteel),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = CategoryIconCatalog.ReceiptCheck,
                contentDescription = null,
                tint = SlateGray,
                modifier = Modifier.size(30.dp)
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = if (hasActiveFilters) {
                "No transactions match your filters"
            } else {
                "No transactions for this period"
            },
            color = CrispWhite,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(18.dp))

        if (hasActiveFilters) {
            Button(
                onClick = onClearFilters,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElevatedSteel,
                    contentColor = CrispWhite
                ),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 13.dp)
            ) {
                Text(
                    text = "Clear filters",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        Button(
            onClick = onAddTransaction,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = FocusEmerald,
                contentColor = OnPrimaryMint
            ),
            contentPadding = PaddingValues(horizontal = 28.dp, vertical = 14.dp)
        ) {
            Text(
                text = "Add transaction",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun TransactionsFilterBottomSheet(
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    selectedAccountIds: Set<Long>,
    selectedCategoryIds: Set<Long>,
    onToggleAccount: (Long) -> Unit,
    onToggleCategory: (Long) -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val hasSelection = selectedAccountIds.isNotEmpty() || selectedCategoryIds.isNotEmpty()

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
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Filter transactions",
                    color = CrispWhite,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )
                if (hasSelection) {
                    TextButton(onClick = onClearAll) {
                        Text("Clear all", color = FocusEmerald, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            if (accounts.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "ACCOUNTS",
                    color = SlateGray,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp
                )
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    accounts.forEach { account ->
                        val selected = account.id in selectedAccountIds
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (selected) FocusEmerald.copy(alpha = 0.18f) else ProgressRail)
                                .border(
                                    width = 1.dp,
                                    color = if (selected) FocusEmerald else BorderOutline,
                                    shape = CircleShape
                                )
                                .clickable { onToggleAccount(account.id) }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(Color(account.colorArgb))
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = account.name,
                                color = if (selected) FocusEmerald else CrispWhite,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            if (categories.isNotEmpty()) {
                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = "CATEGORIES",
                    color = SlateGray,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp
                )
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { category ->
                        val selected = category.id in selectedCategoryIds
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (selected) FocusEmerald.copy(alpha = 0.18f) else ProgressRail)
                                .border(
                                    width = 1.dp,
                                    color = if (selected) FocusEmerald else BorderOutline,
                                    shape = CircleShape
                                )
                                .clickable { onToggleCategory(category.id) }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = CategoryIconCatalog.resolveIcon(category.iconName),
                                contentDescription = null,
                                tint = Color(category.colorHex),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = category.name,
                                color = if (selected) FocusEmerald else CrispWhite,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = FocusEmerald,
                    contentColor = OnPrimaryMint
                ),
                contentPadding = PaddingValues(vertical = 14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Done",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

