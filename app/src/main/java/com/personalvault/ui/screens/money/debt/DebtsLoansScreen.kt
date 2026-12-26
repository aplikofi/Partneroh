package com.personalvault.ui.screens.money.debt

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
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
import com.personalvault.data.local.model.DebtDirection
import com.personalvault.ui.screens.money.MoneyFormatter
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
import com.personalvault.ui.theme.WarningAmber
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebtsLoansScreen(
    onBack: () -> Unit,
    onAddDebt: () -> Unit,
    onEditDebt: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val container = remember {
        (context.applicationContext as PersonalVaultApp).container
    }
    val viewModel: DebtsLoansViewModel = viewModel(
        factory = DebtsLoansViewModel.provideFactory(container.moneyRepository)
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DeepObsidian)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top Navigation Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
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
            Text(
                text = "Debts & Loans",
                color = CrispWhite,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onAddDebt) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add a debt",
                    tint = CrispWhite,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        if (uiState.allItems.isEmpty()) {
            DebtsEmptyState(
                onAddDebt = onAddDebt,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    DebtsSummaryCard(uiState = uiState)
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DebtFilterTab.entries.forEach { tab ->
                            val selected = uiState.selectedFilter == tab
                            Surface(
                                color = if (selected) ElevatedSurface else ElevatedSteel,
                                shape = RoundedCornerShape(12.dp),
                                border = if (selected) BorderStroke(1.dp, FocusEmerald.copy(alpha = 0.6f)) else null,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { viewModel.onSelectFilter(tab) }
                            ) {
                                Text(
                                    text = tab.label,
                                    color = if (selected) CrispWhite else SlateGray,
                                    fontSize = 13.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }

                if (uiState.displayedItems.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 36.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No ${uiState.selectedFilter.label.lowercase()} entries",
                                color = SlateGray,
                                fontSize = 14.sp
                            )
                        }
                    }
                } else {
                    items(
                        items = uiState.displayedItems,
                        key = { it.id }
                    ) { item ->
                        DebtCard(
                            item = item,
                            onClick = { onEditDebt(item.id) },
                            onRecordPayment = { viewModel.onOpenRepaymentSheet(item.id) },
                            onMarkSettled = { viewModel.onMarkSettled(item.id) },
                            onDelete = { viewModel.onRequestDelete(item) }
                        )
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }

    val repaymentTarget = uiState.repaymentTarget
    if (repaymentTarget != null) {
        RecordRepaymentBottomSheet(
            debt = repaymentTarget,
            currencyCode = uiState.primaryCurrency,
            accounts = uiState.accounts,
            onDismiss = viewModel::onDismissRepaymentSheet,
            onConfirm = { amount, accountId ->
                viewModel.onConfirmRepayment(
                    debtId = repaymentTarget.id,
                    amount = amount,
                    accountId = accountId
                )
            }
        )
    }

    val deleteTarget = uiState.pendingDeleteTarget
    if (deleteTarget != null) {
        AlertDialog(
            onDismissRequest = viewModel::onDismissDelete,
            containerColor = SlateGraphite,
            title = {
                Text(
                    text = "Delete debt?",
                    color = CrispWhite,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Text(
                    text = "Remove ${deleteTarget.personName} (${deleteTarget.principalFormatted}) from Debts & Loans? Linked transactions will remain untouched.",
                    color = SlateGray,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                TextButton(onClick = viewModel::onConfirmDelete) {
                    Text("Delete", color = ExpenseRed, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::onDismissDelete) {
                    Text("Cancel", color = SlateGray)
                }
            }
        )
    }
}

@Composable
private fun DebtsEmptyState(
    onAddDebt: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.padding(horizontal = 32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF1E2029)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(SlateGray),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$",
                        color = Color(0xFF1E2029),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "No debts yet",
                color = CrispWhite,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Track money you lend to people or borrow from them.",
                color = SlateGray,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(22.dp))

            Button(
                onClick = onAddDebt,
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = FocusEmerald,
                    contentColor = OnPrimaryMint
                ),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "Add a debt",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun DebtsSummaryCard(
    uiState: DebtsLoansUiState
) {
    Surface(
        color = SlateGraphite,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, BorderOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "OWED TO YOU",
                        color = SlateGray,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.6.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = uiState.totalLentFormatted,
                        color = IncomeGreen,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = "YOU OWE",
                        color = SlateGray,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.6.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = uiState.totalBorrowedFormatted,
                        color = ExpenseRed,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(thickness = 1.dp, color = BorderOutline)
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Net debt impact",
                    color = SlateGray,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = uiState.netDebtPositionFormatted,
                    color = if (uiState.isNetPositive) FocusEmerald else ExpenseRed,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun DebtCard(
    item: DebtItemUiModel,
    onClick: () -> Unit,
    onRecordPayment: () -> Unit,
    onMarkSettled: () -> Unit,
    onDelete: () -> Unit
) {
    val isLent = item.direction == DebtDirection.LENT
    val accentColor = when {
        item.isSettled -> SlateGray
        isLent -> IncomeGreen
        else -> ExpenseRed
    }

    Surface(
        color = SlateGraphite,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, BorderOutline),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = accentColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = if (isLent) "Lent" else "Borrowed",
                        color = accentColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                if (item.isSettled) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        color = FocusEmerald.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "Settled",
                            color = FocusEmerald,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                } else if (item.isOverdue) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        color = WarningAmber.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "Overdue",
                            color = WarningAmber,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete debt",
                        tint = SlateGray,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.personName,
                        color = CrispWhite,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    val metaParts = buildList {
                        add(item.createdDateLabel)
                        item.accountName?.let { add(it) }
                        item.dueDateLabel?.let { add(it) }
                    }
                    Text(
                        text = metaParts.joinToString(" · "),
                        color = if (item.isOverdue) WarningAmber else SlateGray,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = if (item.isSettled) item.principalFormatted else item.remainingFormatted,
                        color = if (item.isSettled) SlateGray else CrispWhite,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (item.isSettled) {
                            "Paid in full"
                        } else {
                            "${item.repaidFormatted} of ${item.principalFormatted}"
                        },
                        color = SlateGray,
                        fontSize = 11.sp
                    )
                }
            }

            if (item.note != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = item.note,
                    color = SlateGray,
                    fontSize = 13.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
            ) {
                val radius = size.height / 2f
                drawRoundRect(
                    color = ProgressRail,
                    cornerRadius = CornerRadius(radius, radius)
                )
                val fillWidth = size.width * item.progressFraction.coerceIn(0f, 1f)
                if (fillWidth > 0f) {
                    drawRoundRect(
                        color = if (item.isSettled) FocusEmerald else accentColor,
                        size = Size(fillWidth, size.height),
                        cornerRadius = CornerRadius(radius, radius)
                    )
                }
            }

            if (!item.isSettled) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = FocusEmerald.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onRecordPayment)
                    ) {
                        Text(
                            text = "Record payment",
                            color = FocusEmerald,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }

                    Surface(
                        color = ElevatedSteel,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onMarkSettled)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = CrispWhite,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Mark settled",
                                color = CrispWhite,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecordRepaymentBottomSheet(
    debt: DebtItemUiModel,
    currencyCode: String,
    accounts: List<AccountEntity>,
    onDismiss: () -> Unit,
    onConfirm: (Double, Long?) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val initialText = remember(debt.id) {
        if (debt.remainingAmount == debt.remainingAmount.toLong().toDouble()) {
            debt.remainingAmount.toLong().toString()
        } else {
            String.format(Locale.US, "%.2f", debt.remainingAmount)
        }
    }
    var amountText by remember(debt.id) { mutableStateOf(initialText) }
    var selectedAccountId by remember(debt.id) { mutableStateOf(debt.accountId) }
    val parsedAmount = amountText.toDoubleOrNull() ?: 0.0
    val currencySymbol = MoneyFormatter.symbolFor(currencyCode)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SlateGraphite,
        contentColor = CrispWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = if (debt.direction == DebtDirection.LENT) {
                    "Repayment from ${debt.personName}"
                } else {
                    "Pay back ${debt.personName}"
                },
                color = CrispWhite,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Remaining balance: ${debt.remainingFormatted}",
                color = SlateGray,
                fontSize = 13.sp
            )

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = amountText,
                onValueChange = { raw ->
                    if (raw.isEmpty() || raw.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                        amountText = raw
                    }
                },
                label = { Text("Payment amount ($currencySymbol)", color = SlateGray) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                trailingIcon = {
                    Text(
                        text = "Full",
                        color = FocusEmerald,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { amountText = initialText }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = FocusEmerald,
                    unfocusedBorderColor = BorderOutline,
                    focusedTextColor = CrispWhite,
                    unfocusedTextColor = CrispWhite,
                    cursorColor = FocusEmerald
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = if (debt.direction == DebtDirection.LENT) {
                    "Deposit into account (optional)"
                } else {
                    "Pay from account (optional)"
                },
                color = SlateGray,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(modifier = Modifier.height(8.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    val isNone = selectedAccountId == null
                    Surface(
                        color = if (isNone) FocusEmerald.copy(alpha = 0.16f) else ElevatedSteel,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (isNone) FocusEmerald else BorderOutline),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selectedAccountId = null }
                    ) {
                        Text(
                            text = "None",
                            color = if (isNone) FocusEmerald else CrispWhite,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
                items(accounts, key = { it.id }) { account ->
                    val isSelected = selectedAccountId == account.id
                    Surface(
                        color = if (isSelected) FocusEmerald.copy(alpha = 0.16f) else ElevatedSteel,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (isSelected) FocusEmerald else BorderOutline),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selectedAccountId = account.id }
                    ) {
                        Text(
                            text = account.name,
                            color = if (isSelected) FocusEmerald else CrispWhite,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = { onConfirm(parsedAmount, selectedAccountId) },
                enabled = parsedAmount > 0.0,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = FocusEmerald,
                    contentColor = OnPrimaryMint,
                    disabledContainerColor = ElevatedSteel,
                    disabledContentColor = SlateGray
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(
                    text = "Confirm payment",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

