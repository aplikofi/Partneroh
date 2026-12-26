package com.personalvault.ui.screens.money.account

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.personalvault.PersonalVaultApp
import com.personalvault.data.local.entity.AccountEntity
import com.personalvault.ui.components.CategoryIcons
import com.personalvault.ui.components.TuneSlidersIcon
import com.personalvault.ui.components.form.CategoryIconCatalog
import com.personalvault.ui.components.form.FormIcons
import com.personalvault.ui.navigation.AppIcons
import com.personalvault.ui.screens.money.MoneyIcons
import com.personalvault.ui.screens.money.components.BalanceStepChart
import com.personalvault.ui.screens.money.components.OverviewCardContainer
import com.personalvault.ui.screens.money.components.PeriodBottomSheet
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountDetailScreen(
    accountId: Long,
    onBack: () -> Unit,
    onNavigateToEditAccount: (Long) -> Unit,
    onAddExpenseHere: (Long) -> Unit = {},
    onTransferFromAccount: (Long) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val container = remember {
        (context.applicationContext as PersonalVaultApp).container
    }
    val viewModel: AccountDetailViewModel = viewModel(
        key = "account_detail_$accountId",
        factory = AccountDetailViewModel.provideFactory(
            accountId = accountId,
            moneyRepository = container.moneyRepository,
            preferencesRepository = container.preferencesRepository
        )
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = DeepObsidian,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            AccountDetailTopBar(
                title = uiState.account?.name ?: "Account",
                subtitle = uiState.headerSubtitle,
                onBack = onBack,
                onTuneClick = viewModel::onOpenPeriodSheet,
                onMoreClick = viewModel::onOpenActionsSheet
            )
        }
    ) { innerPadding ->
        if (uiState.accountNotFound) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Account not found",
                    color = SlateGray,
                    fontSize = 15.sp
                )
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(DeepObsidian)
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Balance & Step Chart Card
            item(key = "balance_card") {
                AccountBalanceCard(state = uiState)
            }

            // 2. Quick Action Row
            item(key = "quick_actions") {
                AccountQuickActionRow(
                    onExpenseHere = { onAddExpenseHere(accountId) },
                    onTransfer = { onTransferFromAccount(accountId) },
                    onReconcile = viewModel::onOpenReconcileDialog
                )
            }

            // 3. In & Out Last Six Months Card
            item(key = "six_month_in_out") {
                AccountInAndOutCard(
                    bars = uiState.sixMonthBars,
                    netThisMonthText = uiState.netThisMonthFormatted
                )
            }

            // 4. Details Card
            item(key = "details_card") {
                AccountDetailsCard(state = uiState)
            }

            // 5. Transaction Ledger Feed
            if (uiState.dayGroups.isEmpty()) {
                item(key = "empty_ledger") {
                    OverviewCardContainer {
                        Text(
                            text = "No transactions yet for this account",
                            color = SlateGray,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp)
                        )
                    }
                }
            } else {
                items(
                    items = uiState.dayGroups,
                    key = { it.date.toEpochDay() }
                ) { dayGroup ->
                    AccountLedgerDayCard(
                        group = dayGroup,
                        onDeleteTransaction = { txId ->
                            viewModel.onDeleteTransaction(txId, context)
                        }
                    )
                }
            }
        }
    }

    val currentAccount = uiState.account
    if (uiState.isActionsSheetOpen && currentAccount != null) {
        AccountActionsBottomSheet(
            account = currentAccount,
            balanceFormatted = uiState.currentBalanceFormatted,
            onDismiss = viewModel::onDismissActionsSheet,
            onEdit = {
                viewModel.onDismissActionsSheet()
                onNavigateToEditAccount(currentAccount.id)
            },
            onToggleDefault = viewModel::onToggleDefaultAccount,
            onDelete = viewModel::onOpenDeleteDialog
        )
    }

    if (uiState.isPeriodSheetOpen) {
        PeriodBottomSheet(
            selectedPeriod = uiState.selectedPeriod,
            onSelectPeriod = viewModel::onSelectPeriod,
            onDismissRequest = viewModel::onDismissPeriodSheet
        )
    }

    if (uiState.isDeleteDialogOpen && currentAccount != null) {
        AccountDeleteConfirmDialog(
            account = currentAccount,
            transactionCount = uiState.totalTransactionCount,
            fallbackAccount = uiState.fallbackReassignAccount,
            onDismiss = viewModel::onDismissDeleteDialog,
            onConfirmDeleteOnly = {
                viewModel.onConfirmDelete(reassignToFallback = false, context = context, onDeleted = onBack)
            },
            onConfirmReassignAndDelete = {
                viewModel.onConfirmDelete(reassignToFallback = true, context = context, onDeleted = onBack)
            }
        )
    }

    if (uiState.isReconcileDialogOpen && currentAccount != null) {
        ReconcileBalanceDialog(
            currentBalance = uiState.currentBalance,
            currencyCode = currentAccount.currency,
            onDismiss = viewModel::onDismissReconcileDialog,
            onConfirm = viewModel::onReconcileBalance
        )
    }
}

@Composable
private fun AccountDetailTopBar(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    onTuneClick: () -> Unit,
    onMoreClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(DeepObsidian)
            .statusBarsPadding()
            .padding(horizontal = 6.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = "Back",
                tint = CrispWhite,
                modifier = Modifier.size(26.dp)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                color = CrispWhite,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle.isNotEmpty()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = SlateGray,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        IconButton(onClick = onTuneClick) {
            Icon(
                imageVector = TuneSlidersIcon,
                contentDescription = "Change period",
                tint = CrispWhite,
                modifier = Modifier.size(21.dp)
            )
        }

        IconButton(onClick = onMoreClick) {
            Icon(
                imageVector = MoneyIcons.MoreHoriz,
                contentDescription = "Account actions",
                tint = CrispWhite,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun AccountBalanceCard(state: AccountDetailUiState) {
    OverviewCardContainer {
        Text(
            text = "BALANCE",
            color = SlateGray,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = state.currentBalanceFormatted,
            color = CrispWhite,
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(14.dp))

        BalanceStepChart(
            dataPoints = state.stepPoints,
            periodMin = state.chartMinBalance,
            periodMax = state.chartMaxBalance,
            lineColor = FocusEmerald
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = state.periodStartLabel, color = SlateGray, fontSize = 12.sp)
            Text(text = state.periodEndLabel, color = SlateGray, fontSize = 12.sp)
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BalanceMetricCell(label = "In", value = state.periodInFormatted, modifier = Modifier.weight(1f))
            BalanceMetricCell(label = "Out", value = state.periodOutFormatted, modifier = Modifier.weight(1f))
            BalanceMetricCell(label = "Moved out", value = state.periodMovedOutFormatted, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun BalanceMetricCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(text = label, color = SlateGray, fontSize = 12.sp)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            color = CrispWhite,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AccountQuickActionRow(
    onExpenseHere: () -> Unit,
    onTransfer: () -> Unit,
    onReconcile: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AccountQuickActionTile(
            icon = AppIcons.CenterPlus,
            label = "Expense here",
            onClick = onExpenseHere,
            modifier = Modifier.weight(1f)
        )
        AccountQuickActionTile(
            icon = MoneyIcons.SwapHoriz,
            label = "Transfer",
            onClick = onTransfer,
            modifier = Modifier.weight(1f)
        )
        AccountQuickActionTile(
            icon = MoneyIcons.RefreshSync,
            label = "Reconcile",
            onClick = onReconcile,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun AccountQuickActionTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(SlateGraphite)
            .border(1.dp, BorderOutline, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = CrispWhite,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            color = CrispWhite,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AccountInAndOutCard(
    bars: List<AccountSixMonthBar>,
    netThisMonthText: String
) {
    OverviewCardContainer {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "IN AND OUT · LAST SIX\nMONTHS",
                color = SlateGray,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp,
                lineHeight = 15.sp,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = netThisMonthText,
                color = SlateGray,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp)
        ) {
            if (bars.isEmpty()) return@Canvas

            val maxVal = bars.maxOfOrNull { maxOf(it.totalIn, it.totalOut) }?.takeIf { it > 0.0 } ?: 1.0
            val colWidth = size.width / bars.size.toFloat()
            val barWidth = (colWidth * 0.28f).coerceAtLeast(6.dp.toPx())
            val pairGap = 4.dp.toPx()
            val corner = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            val minTickHeight = 2.dp.toPx()

            bars.forEachIndexed { index, bar ->
                val centerX = index * colWidth + colWidth / 2f
                val inLeft = centerX - pairGap / 2f - barWidth
                val outLeft = centerX + pairGap / 2f

                val inRatio = (bar.totalIn / maxVal).toFloat().coerceIn(0f, 1f)
                val outRatio = (bar.totalOut / maxVal).toFloat().coerceIn(0f, 1f)

                val inH = if (bar.totalIn > 0.0) (inRatio * size.height).coerceAtLeast(6.dp.toPx()) else minTickHeight
                val outH = if (bar.totalOut > 0.0) (outRatio * size.height).coerceAtLeast(6.dp.toPx()) else minTickHeight

                val inColor = if (bar.totalIn > 0.0) IncomeGreen.copy(alpha = 0.72f) else IncomeGreen.copy(alpha = 0.5f)
                val outColor = if (bar.totalOut > 0.0) SlateGray.copy(alpha = 0.45f) else CrispWhite.copy(alpha = 0.65f)

                drawRoundRect(
                    color = inColor,
                    topLeft = Offset(inLeft, size.height - inH),
                    size = Size(barWidth, inH),
                    cornerRadius = corner
                )
                drawRoundRect(
                    color = outColor,
                    topLeft = Offset(outLeft, size.height - outH),
                    size = Size(barWidth, outH),
                    cornerRadius = corner
                )
            }
        }

        if (bars.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                bars.forEachIndexed { index, bar ->
                    val isLast = index == bars.lastIndex
                    Text(
                        text = bar.monthLabel,
                        color = if (isLast) CrispWhite else SlateGray,
                        fontSize = 12.sp,
                        fontWeight = if (isLast) FontWeight.Bold else FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Green is in, grey is out; transfers to your other accounts are out here, as the ledger shows them",
            color = SlateGray,
            fontSize = 12.sp,
            lineHeight = 17.sp
        )
    }
}

@Composable
private fun AccountDetailsCard(state: AccountDetailUiState) {
    val account = state.account ?: return

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "DETAILS",
            color = SlateGray,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(SlateGraphite)
                .border(1.dp, BorderOutline, RoundedCornerShape(16.dp))
        ) {
            DetailsRow(label = "Opening balance") {
                Text(
                    text = state.openingBalanceFormatted,
                    color = CrispWhite,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            HorizontalDivider(thickness = 1.dp, color = BorderOutline)

            DetailsRow(label = "Opened") {
                Text(
                    text = state.openedDateFormatted,
                    color = SlateGray,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            HorizontalDivider(thickness = 1.dp, color = BorderOutline)

            DetailsRow(label = "In Total Balance") {
                val badgeBg = if (account.isIncludedInTotal) IncomeGreen.copy(alpha = 0.16f) else ElevatedSteel
                val badgeText = if (account.isIncludedInTotal) IncomeGreen else SlateGray
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(badgeBg)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (account.isIncludedInTotal) "Yes" else "No",
                        color = badgeText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (!account.note.isNullOrBlank()) {
                HorizontalDivider(thickness = 1.dp, color = BorderOutline)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Text(text = "Note", color = SlateGray, fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = account.note, color = CrispWhite, fontSize = 14.sp)
                }
            }
        }
    }
}

@Composable
private fun DetailsRow(
    label: String,
    trailing: @Composable () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            color = CrispWhite,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold
        )
        trailing()
    }
}

@Composable
private fun AccountLedgerDayCard(
    group: AccountLedgerDayGroupUiModel,
    onDeleteTransaction: (Long) -> Unit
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
            Text(
                text = group.summaryRightLabel,
                color = SlateGray,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }

        HorizontalDivider(thickness = 1.dp, color = BorderOutline)

        group.transactions.forEachIndexed { index, row ->
            AccountLedgerTransactionRow(
                row = row,
                onDelete = { onDeleteTransaction(row.id) }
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
private fun AccountLedgerTransactionRow(
    row: AccountLedgerRowUiModel,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val catColor = Color(row.iconColorHex)
    val catIcon = CategoryIconCatalog.resolveIcon(row.iconName)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(catColor.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = catIcon,
                contentDescription = null,
                tint = catColor,
                modifier = Modifier.size(18.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = row.title,
                color = CrispWhite,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = row.subtitle,
                color = SlateGray,
                fontSize = 12.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Text(
            text = row.amountFormatted,
            color = if (row.isPositive) IncomeGreen else CrispWhite,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )

        Box {
            IconButton(
                onClick = { menuExpanded = true },
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = CategoryIcons.MoreVert,
                    contentDescription = "Transaction options",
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountActionsBottomSheet(
    account: AccountEntity,
    balanceFormatted: String,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onToggleDefault: () -> Unit,
    onDelete: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val accent = Color(account.colorArgb)
    val iconVector = MoneyIcons.resolveAccountIcon(account.iconKey, account.type)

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
                .padding(bottom = 24.dp)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = iconVector,
                        contentDescription = account.name,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Text(
                    text = account.name,
                    color = CrispWhite,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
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
                        contentDescription = "Close",
                        tint = SlateGray,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Action container
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(ProgressRail)
                    .border(1.dp, BorderOutline, RoundedCornerShape(16.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Balance",
                        color = CrispWhite,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = balanceFormatted,
                        color = CrispWhite,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                HorizontalDivider(thickness = 1.dp, color = BorderOutline)

                // Edit
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onEdit)
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = MoneyIcons.EditSquare,
                        contentDescription = null,
                        tint = SlateGray,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Text(
                        text = "Edit",
                        color = CrispWhite,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = SlateGray,
                        modifier = Modifier.size(20.dp)
                    )
                }

                HorizontalDivider(thickness = 1.dp, color = BorderOutline)

                // Make Default / Remove Default
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onToggleDefault)
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = MoneyIcons.StarFilled,
                        contentDescription = null,
                        tint = if (account.isFavorite) FocusEmerald else SlateGray,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Text(
                        text = if (account.isFavorite) "Remove Default" else "Make Default",
                        color = CrispWhite,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                HorizontalDivider(thickness = 1.dp, color = BorderOutline)

                // Delete
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onDelete)
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = FormIcons.Delete,
                        contentDescription = null,
                        tint = ExpenseRed,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Text(
                        text = "Delete",
                        color = ExpenseRed,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun AccountDeleteConfirmDialog(
    account: AccountEntity,
    transactionCount: Int,
    fallbackAccount: AccountEntity?,
    onDismiss: () -> Unit,
    onConfirmDeleteOnly: () -> Unit,
    onConfirmReassignAndDelete: () -> Unit
) {
    val message = if (transactionCount > 0) {
        "\"${account.name}\" has $transactionCount transaction${if (transactionCount == 1) "" else "s"}. " +
            if (fallbackAccount != null) {
                "You can move them to \"${fallbackAccount.name}\" before deleting, or delete all of them permanently."
            } else {
                "Deleting this account will also permanently delete its transactions."
            }
    } else {
        "Delete \"${account.name}\"? This action cannot be undone."
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SlateGraphite,
        title = {
            Text(
                text = "Delete account?",
                color = CrispWhite,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(text = message, color = SlateGray, fontSize = 14.sp, lineHeight = 20.sp)
                if (transactionCount > 0 && fallbackAccount != null) {
                    Button(
                        onClick = onConfirmReassignAndDelete,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = FocusEmerald,
                            contentColor = OnPrimaryMint
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Move to ${fallbackAccount.name} & Delete",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmDeleteOnly,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ExpenseRed,
                    contentColor = CrispWhite
                )
            ) {
                Text(if (transactionCount > 0) "Delete All" else "Delete")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = SlateGray)
            }
        }
    )
}

@Composable
private fun ReconcileBalanceDialog(
    currentBalance: Double,
    currencyCode: String,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit
) {
    var inputText by remember(currentBalance) {
        mutableStateOf(
            if (currentBalance == kotlin.math.round(currentBalance)) {
                currentBalance.toLong().toString()
            } else {
                String.format(java.util.Locale.ENGLISH, "%.2f", currentBalance)
            }
        )
    }
    val parsedValue = inputText.toDoubleOrNull()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SlateGraphite,
        title = {
            Text(
                text = "Reconcile balance",
                color = CrispWhite,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Enter the actual balance ($currencyCode) to record an adjustment entry.",
                    color = SlateGray,
                    fontSize = 13.sp
                )
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = CrispWhite,
                        unfocusedTextColor = CrispWhite,
                        focusedContainerColor = ElevatedSteel,
                        unfocusedContainerColor = ElevatedSteel,
                        focusedBorderColor = FocusEmerald,
                        unfocusedBorderColor = BorderOutline,
                        cursorColor = FocusEmerald
                    )
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { parsedValue?.takeIf { it.isFinite() }?.let(onConfirm) },
                enabled = parsedValue != null && parsedValue.isFinite(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = FocusEmerald,
                    contentColor = OnPrimaryMint
                )
            ) {
                Text("Apply", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = SlateGray)
            }
        }
    )
}

