package com.personalvault.ui.screens.money.debt

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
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
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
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
import com.personalvault.ui.components.form.FormDatePickerDialog
import com.personalvault.ui.screens.money.MoneyFormatter
import com.personalvault.ui.screens.money.MoneyIcons
import com.personalvault.ui.screens.money.components.AmountCalculatorKeypad
import com.personalvault.ui.theme.BorderOutline
import com.personalvault.ui.theme.CrispWhite
import com.personalvault.ui.theme.DeepObsidian
import com.personalvault.ui.theme.ElevatedSteel
import com.personalvault.ui.theme.ElevatedSurface
import com.personalvault.ui.theme.ExpenseRed
import com.personalvault.ui.theme.FocusEmerald
import com.personalvault.ui.theme.OnPrimaryMint
import com.personalvault.ui.theme.SlateGraphite
import com.personalvault.ui.theme.SlateGray

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditDebtScreen(
    debtId: Long? = null,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val container = remember {
        (context.applicationContext as PersonalVaultApp).container
    }
    val viewModel: EditDebtViewModel = viewModel(
        key = "edit_debt_${debtId ?: "new"}",
        factory = EditDebtViewModel.provideFactory(
            debtId = debtId,
            moneyRepository = container.moneyRepository,
            preferencesRepository = container.preferencesRepository
        )
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var showDatePicker by remember { mutableStateOf(false) }
    var showDueDatePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = DeepObsidian,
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
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Back",
                        tint = CrispWhite,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Text(
                    text = if (uiState.isEditMode) "Edit debt" else "New debt",
                    color = CrispWhite,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
                if (uiState.isEditMode) {
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete debt",
                            tint = ExpenseRed,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(48.dp))
                }
            }
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DeepObsidian)
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                if (uiState.isKeypadVisible) {
                    AmountCalculatorKeypad(
                        onKeyPress = viewModel::onKeypadPress
                    )
                }

                // Sticky Primary Mint CTA
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Button(
                        onClick = { viewModel.saveDebt(onSuccess = onBack) },
                        enabled = uiState.canSave,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = FocusEmerald,
                            contentColor = OnPrimaryMint,
                            disabledContainerColor = FocusEmerald.copy(alpha = 0.45f),
                            disabledContentColor = OnPrimaryMint.copy(alpha = 0.7f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Text(
                            text = "Save",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(6.dp))

            // I lent | I borrowed segmented pill
            DebtDirectionSegmentedControl(
                selected = uiState.direction,
                onSelect = viewModel::onSelectDirection
            )

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "AMOUNT",
                color = SlateGray,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            Surface(
                color = SlateGraphite,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, BorderOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = uiState.currencySymbol,
                            color = CrispWhite,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            val showPlaceholder = uiState.amountExpression == "0"
                            BasicTextField(
                                value = if (showPlaceholder) "" else uiState.amountExpression,
                                onValueChange = viewModel::onAmountExpressionChange,
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                textStyle = TextStyle(
                                    color = CrispWhite,
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                cursorBrush = SolidColor(FocusEmerald),
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (showPlaceholder) {
                                Text(
                                    text = "0",
                                    color = SlateGray,
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        IconButton(
                            onClick = viewModel::onToggleKeypad,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = MoneyIcons.Calculate,
                                contentDescription = "Toggle calculator",
                                tint = if (uiState.isKeypadVisible) FocusEmerald else SlateGray,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    uiState.amountPreviewText?.let { preview ->
                        Text(
                            text = preview,
                            color = FocusEmerald,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Dynamic person label ("Lent to" / "Borrowed from")
            Text(
                text = if (uiState.direction == DebtDirection.LENT) "Lent to" else "Borrowed from",
                color = SlateGray,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )

            Spacer(modifier = Modifier.height(8.dp))

            Surface(
                color = SlateGraphite,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, BorderOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 15.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    BasicTextField(
                        value = uiState.personName,
                        onValueChange = viewModel::onPersonNameChange,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words
                        ),
                        textStyle = TextStyle(
                            color = CrispWhite,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        cursorBrush = SolidColor(FocusEmerald),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (uiState.personName.isEmpty()) {
                        Text(
                            text = "Name",
                            color = SlateGray,
                            fontSize = 15.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "DETAILS",
                color = SlateGray,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            Surface(
                color = SlateGraphite,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, BorderOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    DebtDetailRow(
                        label = if (uiState.direction == DebtDirection.LENT) "From account" else "Into account",
                        valueText = uiState.selectedAccount?.name ?: "None",
                        isValuePlaceholder = uiState.selectedAccount == null,
                        onClick = viewModel::onOpenAccountSheet
                    )

                    HorizontalDivider(thickness = 1.dp, color = BorderOutline)

                    DebtDetailRow(
                        label = "Date",
                        valueText = uiState.dateTimeLabel,
                        isValuePlaceholder = false,
                        onClick = { showDatePicker = true }
                    )

                    HorizontalDivider(thickness = 1.dp, color = BorderOutline)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showDueDatePicker = true }
                            .padding(horizontal = 16.dp, vertical = 15.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Due date",
                            color = CrispWhite,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        if (uiState.dueDateLabel != null) {
                            Text(
                                text = uiState.dueDateLabel!!,
                                color = CrispWhite,
                                fontSize = 14.sp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Clear",
                                color = FocusEmerald,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { viewModel.onDueDateSelected(null) }
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        } else {
                            Text(
                                text = "None",
                                color = SlateGray,
                                fontSize = 14.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = SlateGray,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "Note",
                color = SlateGray,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )

            Spacer(modifier = Modifier.height(8.dp))

            Surface(
                color = SlateGraphite,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, BorderOutline),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 92.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    BasicTextField(
                        value = uiState.note,
                        onValueChange = viewModel::onNoteChange,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences
                        ),
                        textStyle = TextStyle(
                            color = CrispWhite,
                            fontSize = 15.sp
                        ),
                        cursorBrush = SolidColor(FocusEmerald),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (uiState.note.isEmpty()) {
                        Text(
                            text = "Add a note",
                            color = SlateGray,
                            fontSize = 15.sp
                        )
                    }
                }
            }

            uiState.errorMessage?.let { error ->
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = error,
                    color = ExpenseRed,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    if (uiState.isAccountSheetOpen) {
        AccountPickerBottomSheet(
            accounts = uiState.accounts,
            selectedAccountId = uiState.selectedAccount?.id,
            onSelect = viewModel::onSelectAccount,
            onDismiss = viewModel::onDismissAccountSheet
        )
    }

    if (showDatePicker) {
        FormDatePickerDialog(
            initialDateMillis = uiState.dateTimeMillis,
            onDateSelected = { millis ->
                viewModel.onDateSelected(millis)
                showDatePicker = false
            },
            onDismissRequest = { showDatePicker = false }
        )
    }

    if (showDueDatePicker) {
        FormDatePickerDialog(
            initialDateMillis = uiState.dueDateMillis ?: System.currentTimeMillis(),
            onDateSelected = { millis ->
                viewModel.onDueDateSelected(millis)
                showDueDatePicker = false
            },
            onDismissRequest = { showDueDatePicker = false }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = SlateGraphite,
            title = {
                Text("Delete debt?", color = CrispWhite, fontWeight = FontWeight.SemiBold)
            },
            text = {
                Text(
                    text = "Remove this debt entry? Linked account transactions will remain intact.",
                    color = SlateGray,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        viewModel.deleteDebt(onSuccess = onBack)
                    }
                ) {
                    Text("Delete", color = ExpenseRed, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel", color = SlateGray)
                }
            }
        )
    }
}

@Composable
private fun DebtDirectionSegmentedControl(
    selected: DebtDirection,
    onSelect: (DebtDirection) -> Unit
) {
    Surface(
        color = Color(0xFF14151B),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, BorderOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp)
        ) {
            DebtDirectionTab(
                label = "I lent",
                selected = selected == DebtDirection.LENT,
                onClick = { onSelect(DebtDirection.LENT) },
                modifier = Modifier.weight(1f)
            )
            DebtDirectionTab(
                label = "I borrowed",
                selected = selected == DebtDirection.BORROWED,
                onClick = { onSelect(DebtDirection.BORROWED) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun DebtDirectionTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (selected) ElevatedSurface else Color.Transparent,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            color = if (selected) CrispWhite else SlateGray,
            fontSize = 15.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 10.dp)
        )
    }
}

@Composable
private fun DebtDetailRow(
    label: String,
    valueText: String,
    isValuePlaceholder: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = CrispWhite,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = valueText,
            color = if (isValuePlaceholder) SlateGray else Color(0xFFB5B9C8),
            fontSize = 14.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.width(6.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = SlateGray,
            modifier = Modifier.size(19.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccountPickerBottomSheet(
    accounts: List<AccountEntity>,
    selectedAccountId: Long?,
    onSelect: (Long?) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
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
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = "Select account",
                color = CrispWhite,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Choose an account to automatically record the cash movement, or select None.",
                color = SlateGray,
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(14.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.heightIn(max = 360.dp)
            ) {
                item {
                    val isNoneSelected = selectedAccountId == null
                    Surface(
                        color = if (isNoneSelected) ElevatedSteel else Color(0xFF1D1F28),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, if (isNoneSelected) FocusEmerald else BorderOutline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelect(null) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "None",
                                    color = CrispWhite,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Track debt only without modifying an account balance",
                                    color = SlateGray,
                                    fontSize = 12.sp
                                )
                            }
                            if (isNoneSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Selected",
                                    tint = FocusEmerald,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                items(accounts, key = { it.id }) { account ->
                    val isSelected = selectedAccountId == account.id
                    Surface(
                        color = if (isSelected) ElevatedSteel else Color(0xFF1D1F28),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, if (isSelected) FocusEmerald else BorderOutline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelect(account.id) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = MoneyIcons.resolveAccountIcon(account.iconKey, account.type),
                                contentDescription = null,
                                tint = FocusEmerald,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = account.name,
                                    color = CrispWhite,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${account.type.name.lowercase().replaceFirstChar { it.uppercase() }} · ${MoneyFormatter.symbolFor(account.currency)}",
                                    color = SlateGray,
                                    fontSize = 12.sp
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Selected",
                                    tint = FocusEmerald,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

