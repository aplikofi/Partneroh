package com.personalvault.ui.screens.money.transaction

import android.app.TimePickerDialog
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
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
import com.personalvault.ui.components.form.CategoryIconCatalog
import com.personalvault.ui.components.form.FormDatePickerDialog
import com.personalvault.ui.components.form.FormIcons
import com.personalvault.ui.navigation.AppIcons
import com.personalvault.ui.screens.money.MoneyIcons
import com.personalvault.ui.screens.money.components.RecurringIntervalPickerSheet
import com.personalvault.ui.screens.money.components.TagsBottomSheet
import com.personalvault.ui.security.BiometricLockManager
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
import java.time.Instant
import java.time.ZoneId

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun EditTransactionScreen(
    initialType: TransactionType = TransactionType.EXPENSE,
    initialAccountId: Long? = null,
    transactionId: Long? = null,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val container = remember {
        (context.applicationContext as PersonalVaultApp).container
    }
    val viewModel: EditTransactionViewModel = viewModel(
        key = "edit_tx_${initialType.name}_${initialAccountId}_${transactionId}",
        factory = EditTransactionViewModel.provideFactory(
            initialType = initialType,
            initialAccountId = initialAccountId,
            transactionId = transactionId,
            moneyRepository = container.moneyRepository,
            preferencesRepository = container.preferencesRepository
        )
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var showAccountDropdown by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showNameDialog by remember { mutableStateOf(false) }
    var showCreateCategoryDialog by remember { mutableStateOf(false) }
    val isImeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0

    val receiptPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            viewModel.onReceiptUriChanged(uri.toString())
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = DeepObsidian,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            EditTransactionTopBar(
                selectedType = uiState.transactionType,
                onBack = onBack,
                onSelectType = viewModel::onSelectType,
                onSplitClick = {
                    Toast.makeText(context, "Split transaction coming soon", Toast.LENGTH_SHORT).show()
                }
            )
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DeepObsidian)
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                AnimatedVisibility(visible = !isImeVisible) {
                    Column {
                        CalculatorKeypadGrid(
                            onKeyPress = viewModel::onKeypadPress
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }

                // Save CTA supporting tap (Save / Transfer amount) & long-press (add another)
                val isTransferMode = uiState.transactionType == TransactionType.TRANSFER
                val hasValidTransferAccounts = !isTransferMode ||
                    (uiState.selectedAccountId != null &&
                        uiState.selectedToAccountId != null &&
                        uiState.selectedToAccountId != uiState.selectedAccountId)
                val saveEnabled = !uiState.isSaving && hasValidTransferAccounts
                val primaryCtaText = if (isTransferMode) "Transfer funds" else "Save"
                val helperCtaText = if (isTransferMode) {
                    "Press and hold to transfer funds and add another"
                } else {
                    "Press and hold to save and add another"
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (saveEnabled) FocusEmerald else ElevatedSteel)
                        .combinedClickable(
                            enabled = saveEnabled,
                            onClick = {
                                viewModel.saveTransaction(
                                    saveAndAddAnother = false,
                                    context = context
                                ) { saved, msg ->
                                    if (msg != null) {
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }
                                    if (!saved && msg == EditTransactionViewModel.ERROR_MISSING_NAME) {
                                        showNameDialog = true
                                    }
                                    if (saved) onBack()
                                }
                            },
                            onLongClick = {
                                viewModel.saveTransaction(
                                    saveAndAddAnother = true,
                                    context = context
                                ) { saved, msg ->
                                    if (msg != null) {
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }
                                    if (!saved && msg == EditTransactionViewModel.ERROR_MISSING_NAME) {
                                        showNameDialog = true
                                    }
                                }
                            }
                        )
                        .padding(vertical = 15.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = primaryCtaText,
                        color = if (saveEnabled) OnPrimaryMint else SlateGray,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = helperCtaText,
                    color = SlateGray,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Hero Amount Card
            HeroAmountCard(
                uiState = uiState,
                dropdownExpanded = showAccountDropdown,
                onOpenDropdown = { showAccountDropdown = true },
                onDismissDropdown = { showAccountDropdown = false },
                onSelectAccount = {
                    viewModel.onSelectAccount(it)
                    showAccountDropdown = false
                }
            )

            // 2. Category Grid Card (for Expense / Income)
            if (uiState.transactionType != TransactionType.TRANSFER) {
                CategoryQuickGridCard(
                    topCategories = uiState.topCategories,
                    selectedCategoryId = uiState.selectedCategoryId,
                    onSelectCategory = viewModel::onSelectCategory,
                    onOpenMoreCategories = viewModel::onOpenCategorySheet
                )
            }

            // 3. Account Selection Chips Row (Single row for Expense/Income; FROM / Swap / TO card for Transfer)
            if (uiState.accounts.isNotEmpty()) {
                if (uiState.transactionType == TransactionType.TRANSFER) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(SlateGraphite)
                            .border(1.dp, BorderOutline, RoundedCornerShape(16.dp))
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "FROM",
                            color = SlateGray,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.8.sp
                        )
                        AccountChipSelectorRow(
                            accounts = uiState.accounts,
                            selectedAccountId = uiState.selectedAccountId,
                            onSelectAccount = viewModel::onSelectAccount
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            HorizontalDivider(color = BorderOutline, thickness = 1.dp)
                            val canSwap = uiState.selectedAccountId != null &&
                                uiState.selectedToAccountId != null &&
                                uiState.selectedAccountId != uiState.selectedToAccountId
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(ElevatedSurface)
                                    .border(1.dp, BorderOutline, CircleShape)
                                    .clickable(enabled = canSwap, onClick = viewModel::onSwapTransferAccounts),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "⇅",
                                    color = if (canSwap) CrispWhite else SlateGray,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Text(
                            text = "TO",
                            color = SlateGray,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.8.sp
                        )
                        val destinationAccounts = uiState.accounts.filter { it.id != uiState.selectedAccountId }
                        if (destinationAccounts.isEmpty()) {
                            Text(
                                text = "Add another account to transfer funds.",
                                color = ExpenseRed,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        } else {
                            AccountChipSelectorRow(
                                accounts = destinationAccounts,
                                selectedAccountId = uiState.selectedToAccountId,
                                onSelectAccount = viewModel::onSelectToAccount
                            )
                        }
                    }
                } else {
                    AccountChipSelectorRow(
                        accounts = uiState.accounts,
                        selectedAccountId = uiState.selectedAccountId,
                        onSelectAccount = viewModel::onSelectAccount
                    )
                }
            }

            // 4. Quick Date Bar (Today [Time] | Yesterday | Pick)
            QuickDateSelectorRow(
                dateChoice = uiState.dateChoice,
                todayLabel = uiState.todayChipLabel,
                pickLabel = uiState.customDateChipLabel,
                onSelectToday = viewModel::onSelectToday,
                onSelectYesterday = viewModel::onSelectYesterday,
                onPickDate = { showDatePicker = true }
            )

            // 5. Detail Fields & Expandable Drawer ("Note · Pending" in Transfer mode matching transfer.jpg)
            if (uiState.transactionType == TransactionType.TRANSFER) {
                TransferNotePendingCard(
                    uiState = uiState,
                    onEditName = { showNameDialog = true },
                    onToggleMoreDrawer = viewModel::onToggleMoreDrawer,
                    onPendingChanged = viewModel::onPendingChanged,
                    onRecurringChanged = viewModel::onRecurringChanged,
                    onNoteChanged = viewModel::onNoteChanged
                )
            } else {
                TransactionDetailsCard(
                    uiState = uiState,
                    onEditName = { showNameDialog = true },
                    onOpenTags = viewModel::onOpenTagsSheet,
                    onAttachReceipt = {
                        BiometricLockManager.suppressNextRelock()
                        receiptPickerLauncher.launch(arrayOf("image/*"))
                    },
                    onClearReceipt = { viewModel.onReceiptUriChanged(null) },
                    onToggleMoreDrawer = viewModel::onToggleMoreDrawer,
                    onPendingChanged = viewModel::onPendingChanged,
                    onRecurringChanged = viewModel::onRecurringChanged,
                    onOpenRecurrencePicker = viewModel::onOpenRecurrencePicker,
                    onNoteChanged = viewModel::onNoteChanged
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (uiState.isTagsSheetOpen) {
        TagsBottomSheet(
            availableTags = uiState.availableTags,
            selectedTagIds = uiState.selectedTagIds,
            onToggleTag = viewModel::onToggleTag,
            onCreateTag = viewModel::onCreateAndSelectTag,
            onDismissRequest = viewModel::onDismissTagsSheet
        )
    }

    if (uiState.isCategorySheetOpen) {
        AllCategoriesPickerSheet(
            categories = uiState.allCategories,
            selectedCategoryId = uiState.selectedCategoryId,
            onSelectCategory = viewModel::onSelectCategory,
            onAddCategory = {
                viewModel.onDismissCategorySheet()
                showCreateCategoryDialog = true
            },
            onDismiss = viewModel::onDismissCategorySheet
        )
    }

    if (showCreateCategoryDialog) {
        CreateCategoryQuickDialog(
            onDismiss = { showCreateCategoryDialog = false },
            onConfirm = { name, iconName, colorHex ->
                viewModel.onCreateAndSelectCategory(name, iconName, colorHex)
                showCreateCategoryDialog = false
            }
        )
    }

    if (showDatePicker) {
        val currentZdt = Instant.ofEpochMilli(uiState.timestampMillis).atZone(ZoneId.systemDefault())
        FormDatePickerDialog(
            initialDateMillis = uiState.timestampMillis,
            onDateSelected = { pickedDateMillis ->
                viewModel.onCustomDateSelected(pickedDateMillis)
                TimePickerDialog(
                    context,
                    { _, hourOfDay, minute ->
                        viewModel.onCustomTimeSelected(hourOfDay, minute)
                    },
                    currentZdt.hour,
                    currentZdt.minute,
                    false
                ).show()
            },
            onDismissRequest = { showDatePicker = false }
        )
    }

    if (showNameDialog) {
        TransactionNameDialog(
            initialName = uiState.name,
            onDismiss = { showNameDialog = false },
            onConfirm = { newName ->
                viewModel.onNameChange(newName)
                showNameDialog = false
            }
        )
    }

    if (uiState.isRecurrencePickerOpen) {
        RecurringIntervalPickerSheet(
            initialValue = uiState.recurrenceIntervalValue,
            initialUnit = uiState.recurrenceIntervalUnit,
            entryTimestampMillis = uiState.timestampMillis,
            use24HourTime = uiState.use24HourTime,
            onConfirm = viewModel::onRecurrenceIntervalSelected,
            onDismissRequest = viewModel::onDismissRecurrencePicker
        )
    }
}

@Composable
private fun EditTransactionTopBar(
    selectedType: TransactionType,
    onBack: () -> Unit,
    onSelectType: (TransactionType) -> Unit,
    onSplitClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(DeepObsidian)
            .statusBarsPadding()
            .padding(horizontal = 6.dp, vertical = 8.dp),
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

        // Segmented Pill Tab: Expense | Income | Transfer
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(SlateGraphite)
                .border(1.dp, BorderOutline, RoundedCornerShape(14.dp))
                .padding(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(
                TransactionType.EXPENSE to "Expense",
                TransactionType.INCOME to "Income",
                TransactionType.TRANSFER to "Transfer"
            ).forEach { (type, label) ->
                val isSelected = selectedType == type
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (isSelected) ElevatedSurface else Color.Transparent)
                        .clickable { onSelectType(type) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = if (isSelected) CrispWhite else SlateGray,
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }

        IconButton(onClick = onSplitClick) {
            Icon(
                imageVector = MoneyIcons.SplitTransaction,
                contentDescription = "Split transaction",
                tint = CrispWhite,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun HeroAmountCard(
    uiState: EditTransactionUiState,
    dropdownExpanded: Boolean,
    onOpenDropdown: () -> Unit,
    onDismissDropdown: () -> Unit,
    onSelectAccount: (Long) -> Unit
) {
    val selectedAccount = uiState.accounts.firstOrNull { it.id == uiState.selectedAccountId }
    val destAccount = uiState.accounts.firstOrNull { it.id == uiState.selectedToAccountId }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(SlateGraphite)
            .border(1.dp, BorderOutline, RoundedCornerShape(18.dp))
            .padding(vertical = 18.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box {
            val chipText = when {
                selectedAccount == null -> "No accounts available ⌵"
                uiState.transactionType == TransactionType.TRANSFER && destAccount != null ->
                    "${selectedAccount.name} → ${destAccount.name} ⌵"
                else -> "${selectedAccount.name} · ${selectedAccount.currency} ⌵"
            }

            Text(
                text = chipText,
                color = SlateGray,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(enabled = uiState.accounts.isNotEmpty(), onClick = onOpenDropdown)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )

            DropdownMenu(
                expanded = dropdownExpanded,
                onDismissRequest = onDismissDropdown,
                modifier = Modifier.background(ElevatedSurface)
            ) {
                uiState.accounts.forEach { account ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "${account.name} · ${account.currency}",
                                color = if (account.id == uiState.selectedAccountId) FocusEmerald else CrispWhite
                            )
                        },
                        onClick = { onSelectAccount(account.id) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        val isZero = uiState.expression == "0"
        Text(
            text = uiState.heroAmountText,
            color = if (isZero) SlateGray else CrispWhite,
            fontSize = 38.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        if (uiState.evaluatedPreviewText != null) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = uiState.evaluatedPreviewText,
                color = if (uiState.expressionError != null) ExpenseRed else FocusEmerald,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryQuickGridCard(
    topCategories: List<CategoryEntity>,
    selectedCategoryId: Long?,
    onSelectCategory: (Long) -> Unit,
    onOpenMoreCategories: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SlateGraphite)
            .border(1.dp, BorderOutline, RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "CATEGORY",
                color = SlateGray,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "All categories",
                tint = SlateGray,
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onOpenMoreCategories)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            topCategories.take(5).forEach { category ->
                val isSelected = category.id == selectedCategoryId
                val catColor = Color(category.colorHex)
                val catIcon = CategoryIconCatalog.resolveIcon(category.iconName)
                Column(
                    modifier = Modifier
                        .width(58.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectCategory(category.id) }
                        .padding(vertical = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(catColor.copy(alpha = if (isSelected) 0.30f else 0.16f))
                            .then(
                                if (isSelected) {
                                    Modifier.border(2.dp, catColor, RoundedCornerShape(14.dp))
                                } else {
                                    Modifier
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = catIcon,
                            contentDescription = category.name,
                            tint = catColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        text = category.name,
                        color = if (isSelected) CrispWhite else SlateGray,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 13.sp
                    )
                }
            }

            // "... More" tile
            Column(
                modifier = Modifier
                    .width(58.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenMoreCategories)
                    .padding(vertical = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(ElevatedSteel),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = MoneyIcons.MoreHoriz,
                        contentDescription = "More categories",
                        tint = SlateGray,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = "More",
                    color = SlateGray,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "Your most used, this month first · tap a tile to select",
            color = SlateGray,
            fontSize = 12.sp,
            lineHeight = 16.sp
        )
    }
}

@Composable
private fun AccountChipSelectorRow(
    accounts: List<AccountEntity>,
    selectedAccountId: Long?,
    onSelectAccount: (Long) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        accounts.forEach { account ->
            val isSelected = account.id == selectedAccountId
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (isSelected) CrispWhite else SlateGraphite)
                    .border(
                        width = 1.dp,
                        color = if (isSelected) CrispWhite else BorderOutline,
                        shape = RoundedCornerShape(50)
                    )
                    .clickable { onSelectAccount(account.id) }
                    .padding(horizontal = 14.dp, vertical = 9.dp),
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
                    color = if (isSelected) DeepObsidian else CrispWhite,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun QuickDateSelectorRow(
    dateChoice: QuickDateChoice,
    todayLabel: String,
    pickLabel: String,
    onSelectToday: () -> Unit,
    onSelectYesterday: () -> Unit,
    onPickDate: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        DatePillChip(
            label = todayLabel,
            isSelected = dateChoice == QuickDateChoice.TODAY,
            icon = null,
            onClick = onSelectToday
        )
        DatePillChip(
            label = "Yesterday",
            isSelected = dateChoice == QuickDateChoice.YESTERDAY,
            icon = null,
            onClick = onSelectYesterday
        )
        DatePillChip(
            label = pickLabel,
            isSelected = dateChoice == QuickDateChoice.CUSTOM,
            icon = FormIcons.Calendar,
            onClick = onPickDate
        )
    }
}

@Composable
private fun DatePillChip(
    label: String,
    isSelected: Boolean,
    icon: ImageVector?,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (isSelected) CrispWhite else SlateGraphite)
            .border(
                width = 1.dp,
                color = if (isSelected) CrispWhite else BorderOutline,
                shape = RoundedCornerShape(50)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isSelected) DeepObsidian else SlateGray,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = label,
            color = if (isSelected) DeepObsidian else CrispWhite,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun TransferNotePendingCard(
    uiState: EditTransactionUiState,
    onEditName: () -> Unit,
    onToggleMoreDrawer: () -> Unit,
    onPendingChanged: (Boolean) -> Unit,
    onRecurringChanged: (Boolean) -> Unit,
    onNoteChanged: (String) -> Unit
) {
    val noteSummary = uiState.note.trim().takeIf { it.isNotEmpty() } ?: "—"
    val statusSummary = if (uiState.isPending) "Pending" else "Off"
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SlateGraphite)
            .border(1.dp, BorderOutline, RoundedCornerShape(16.dp))
    ) {
        DetailActionRow(
            leading = {
                Icon(
                    imageVector = FormIcons.Note,
                    contentDescription = null,
                    tint = SlateGray,
                    modifier = Modifier.size(19.dp)
                )
            },
            label = "Name",
            valueText = uiState.name.trim().ifEmpty { "Required" },
            valueColor = if (uiState.name.isBlank()) ExpenseRed else SlateGray,
            onClick = onEditName
        )

        HorizontalDivider(thickness = 1.dp, color = BorderOutline)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleMoreDrawer)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = FormIcons.Note,
                contentDescription = null,
                tint = SlateGray,
                modifier = Modifier.size(19.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "Note · Pending",
                color = CrispWhite,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "$noteSummary · $statusSummary",
                color = SlateGray,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = if (uiState.isMoreDrawerExpanded) {
                    Icons.Default.KeyboardArrowUp
                } else {
                    Icons.AutoMirrored.Filled.KeyboardArrowRight
                },
                contentDescription = "Expand options",
                tint = SlateGray,
                modifier = Modifier.size(20.dp)
            )
        }

        AnimatedVisibility(visible = uiState.isMoreDrawerExpanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = uiState.note,
                    onValueChange = onNoteChanged,
                    placeholder = { Text("Add a note", color = SlateGray) },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = CrispWhite,
                        unfocusedTextColor = CrispWhite,
                        focusedContainerColor = ElevatedSteel,
                        unfocusedContainerColor = ElevatedSteel,
                        focusedBorderColor = FocusEmerald,
                        unfocusedBorderColor = BorderOutline,
                        cursorColor = FocusEmerald
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(ProgressRail)
                        .border(1.dp, BorderOutline, RoundedCornerShape(14.dp))
                ) {
                    DrawerToggleRow(
                        title = "Pending transfer",
                        caption = "Exclude from settled account balances until marked complete.",
                        checked = uiState.isPending,
                        onCheckedChange = onPendingChanged
                    )
                    HorizontalDivider(thickness = 1.dp, color = BorderOutline)
                    DrawerToggleRow(
                        title = "Recurring Transfer",
                        caption = "Repeat this transfer automatically on schedule.",
                        checked = uiState.isRecurring,
                        onCheckedChange = onRecurringChanged
                    )
                }
            }
        }
    }
}

@Composable
private fun TransactionDetailsCard(
    uiState: EditTransactionUiState,
    onEditName: () -> Unit,
    onOpenTags: () -> Unit,
    onAttachReceipt: () -> Unit,
    onClearReceipt: () -> Unit,
    onToggleMoreDrawer: () -> Unit,
    onPendingChanged: (Boolean) -> Unit,
    onRecurringChanged: (Boolean) -> Unit,
    onOpenRecurrencePicker: () -> Unit,
    onNoteChanged: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SlateGraphite)
            .border(1.dp, BorderOutline, RoundedCornerShape(16.dp))
    ) {
        DetailActionRow(
            leading = {
                Icon(
                    imageVector = FormIcons.Note,
                    contentDescription = null,
                    tint = SlateGray,
                    modifier = Modifier.size(19.dp)
                )
            },
            label = "Name",
            valueText = uiState.name.trim().ifEmpty { "Required" },
            valueColor = if (uiState.name.isBlank()) ExpenseRed else SlateGray,
            onClick = onEditName
        )

        HorizontalDivider(thickness = 1.dp, color = BorderOutline)

        DetailActionRow(
            leading = {
                Text(
                    text = "#",
                    color = SlateGray,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(19.dp),
                    textAlign = TextAlign.Center
                )
            },
            label = "Tags",
            valueText = uiState.selectedTagsSummary,
            onClick = onOpenTags
        )

        HorizontalDivider(thickness = 1.dp, color = BorderOutline)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onAttachReceipt)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = MoneyIcons.CameraOutline,
                contentDescription = null,
                tint = SlateGray,
                modifier = Modifier.size(19.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = "Receipt",
                color = CrispWhite,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            if (uiState.receiptUri != null) {
                Text(
                    text = "Clear",
                    color = FocusEmerald,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onClearReceipt)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            } else {
                Text(
                    text = "None",
                    color = SlateGray,
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = SlateGray,
                modifier = Modifier.size(20.dp)
            )
        }

        HorizontalDivider(thickness = 1.dp, color = BorderOutline)

        // Expandable Drawer Header ("Pending · Repeat · Note")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleMoreDrawer)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = AppIcons.Timer,
                contentDescription = null,
                tint = SlateGray,
                modifier = Modifier.size(19.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = "Pending · Repeat · Note",
                color = CrispWhite,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = uiState.drawerSummaryText,
                color = SlateGray,
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = if (uiState.isMoreDrawerExpanded) {
                    Icons.Default.KeyboardArrowUp
                } else {
                    Icons.Default.KeyboardArrowDown
                },
                contentDescription = "Expand options",
                tint = SlateGray,
                modifier = Modifier.size(20.dp)
            )
        }

        // Expandable Drawer Content
        AnimatedVisibility(visible = uiState.isMoreDrawerExpanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(ProgressRail)
                        .border(1.dp, BorderOutline, RoundedCornerShape(14.dp))
                ) {
                    DrawerToggleRow(
                        title = "Pending transaction",
                        caption = "This transaction will be excluded from totals until it's marked complete.",
                        checked = uiState.isPending,
                        onCheckedChange = onPendingChanged
                    )
                    HorizontalDivider(thickness = 1.dp, color = BorderOutline)
                    val recurringLabel = when (uiState.transactionType) {
                        TransactionType.EXPENSE -> "Recurring Expense"
                        TransactionType.INCOME -> "Recurring Income"
                        TransactionType.TRANSFER -> "Recurring Transfer"
                    }
                    DrawerToggleRow(
                        title = recurringLabel,
                        caption = "This entry will be automatically added on your chosen schedule until you stop it.",
                        checked = uiState.isRecurring,
                        onCheckedChange = onRecurringChanged
                    )
                    AnimatedVisibility(
                        visible = uiState.isRecurring && uiState.transactionType == TransactionType.EXPENSE
                    ) {
                        Column {
                            HorizontalDivider(thickness = 1.dp, color = BorderOutline)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = onOpenRecurrencePicker)
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Repeat every",
                                        color = CrispWhite,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    uiState.nextRecurrencePreviewText?.let { preview ->
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "Next auto-entry: $preview",
                                            color = SlateGray,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                                Text(
                                    text = uiState.recurrenceIntervalLabel,
                                    color = FocusEmerald,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(end = 4.dp)
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Choose repeat interval",
                                    tint = FocusEmerald,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Note",
                        color = SlateGray,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    OutlinedTextField(
                        value = uiState.note,
                        onValueChange = onNoteChanged,
                        placeholder = { Text("Add a note", color = SlateGray) },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = CrispWhite,
                            unfocusedTextColor = CrispWhite,
                            focusedContainerColor = ElevatedSteel,
                            unfocusedContainerColor = ElevatedSteel,
                            focusedBorderColor = FocusEmerald,
                            unfocusedBorderColor = BorderOutline,
                            cursorColor = FocusEmerald
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailActionRow(
    leading: @Composable () -> Unit,
    label: String,
    valueText: String,
    valueColor: Color = SlateGray,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        leading()
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = label,
            color = CrispWhite,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = valueText,
            color = valueColor,
            fontSize = 14.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(end = 6.dp)
        )
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = SlateGray,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun DrawerToggleRow(
    title: String,
    caption: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = CrispWhite,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = caption,
                color = SlateGray,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = OnPrimaryMint,
                checkedTrackColor = FocusEmerald,
                checkedBorderColor = FocusEmerald,
                uncheckedThumbColor = SlateGray,
                uncheckedTrackColor = ElevatedSteel,
                uncheckedBorderColor = BorderOutline
            )
        )
    }
}

@Composable
private fun CalculatorKeypadGrid(
    onKeyPress: (CalculatorKey) -> Unit
) {
    val rows = listOf(
        listOf(CalculatorKey.ONE, CalculatorKey.TWO, CalculatorKey.THREE, CalculatorKey.DIVIDE),
        listOf(CalculatorKey.FOUR, CalculatorKey.FIVE, CalculatorKey.SIX, CalculatorKey.MULTIPLY),
        listOf(CalculatorKey.SEVEN, CalculatorKey.EIGHT, CalculatorKey.NINE, CalculatorKey.MINUS),
        listOf(CalculatorKey.DOT, CalculatorKey.ZERO, CalculatorKey.BACKSPACE, CalculatorKey.PLUS)
    )

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        rows.forEach { rowKeys ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                rowKeys.forEach { key ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(SlateGraphite)
                            .border(1.dp, BorderOutline, RoundedCornerShape(12.dp))
                            .clickable { onKeyPress(key) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (key == CalculatorKey.BACKSPACE) {
                            Icon(
                                imageVector = MoneyIcons.BackspaceKey,
                                contentDescription = "Backspace",
                                tint = CrispWhite,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Text(
                                text = key.label,
                                color = CrispWhite,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.SemiBold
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
private fun AllCategoriesPickerSheet(
    categories: List<CategoryEntity>,
    selectedCategoryId: Long?,
    onSelectCategory: (Long) -> Unit,
    onAddCategory: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 20.dp, top = 20.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Categories",
                    color = CrispWhite,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(FocusEmerald.copy(alpha = 0.16f))
                            .border(1.dp, FocusEmerald.copy(alpha = 0.45f), RoundedCornerShape(50))
                            .clickable(onClick = onAddCategory)
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Add category",
                            tint = FocusEmerald,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Add",
                            color = FocusEmerald,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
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
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    items = categories,
                    key = { it.id }
                ) { category ->
                    val isSelected = category.id == selectedCategoryId
                    val color = Color(category.colorHex)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isSelected) ElevatedSurface else ProgressRail)
                            .border(
                                width = 1.dp,
                                color = if (isSelected) FocusEmerald else BorderOutline,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { onSelectCategory(category.id) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(color.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = CategoryIconCatalog.resolveIcon(category.iconName),
                                contentDescription = category.name,
                                tint = color,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = category.name,
                            color = CrispWhite,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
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

@Composable
private fun TransactionNameDialog(
    initialName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var nameInput by remember(initialName) { mutableStateOf(initialName) }
    var showEmptyError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SlateGraphite,
        title = {
            Text(
                text = "Transaction name",
                color = CrispWhite,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = {
                        nameInput = it
                        if (it.isNotBlank()) showEmptyError = false
                    },
                    placeholder = { Text("e.g. Grocery, Rent, Transfer", color = SlateGray) },
                    singleLine = true,
                    isError = showEmptyError,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = CrispWhite,
                        unfocusedTextColor = CrispWhite,
                        focusedContainerColor = ElevatedSteel,
                        unfocusedContainerColor = ElevatedSteel,
                        focusedBorderColor = FocusEmerald,
                        unfocusedBorderColor = BorderOutline,
                        errorBorderColor = ExpenseRed,
                        cursorColor = FocusEmerald
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                if (showEmptyError) {
                    Text(
                        text = "Name is required for every transaction.",
                        color = ExpenseRed,
                        fontSize = 12.sp
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = nameInput.trim()
                    if (trimmed.isEmpty()) {
                        showEmptyError = true
                    } else {
                        onConfirm(trimmed)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = FocusEmerald,
                    contentColor = OnPrimaryMint
                )
            ) {
                Text("Done", fontWeight = FontWeight.SemiBold)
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
private fun CreateCategoryQuickDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, iconName: String, colorHex: Long) -> Unit
) {
    val swatchColors = remember {
        listOf(
            0xFF32D7C0L,
            0xFFF59E0BL,
            0xFF2ECC71L,
            0xFF38BDF8L,
            0xFFA855F7L,
            0xFFFF5A5FL,
            0xFFEC4899L,
            0xFF6366F1L
        )
    }
    val iconChoices = remember {
        listOf(
            "ReceiptCheck",
            "ShoppingCart",
            "CarAuto",
            "CoffeeCup",
            "CreditCard",
            "WalletMoney",
            "BankBuilding",
            "Health",
            "Study",
            "GamepadController",
            "SparklesStar",
            "Other"
        )
    }
    var nameInput by remember { mutableStateOf("") }
    var selectedColorHex by remember { mutableStateOf(swatchColors.first()) }
    var selectedIconName by remember { mutableStateOf(iconChoices.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SlateGraphite,
        title = {
            Text(
                text = "New category",
                color = CrispWhite,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    placeholder = { Text("e.g. Subscriptions, Bonus", color = SlateGray) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = CrispWhite,
                        unfocusedTextColor = CrispWhite,
                        focusedContainerColor = ElevatedSteel,
                        unfocusedContainerColor = ElevatedSteel,
                        focusedBorderColor = FocusEmerald,
                        unfocusedBorderColor = BorderOutline,
                        cursorColor = FocusEmerald
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    swatchColors.forEach { hex ->
                        val isSelected = hex == selectedColorHex
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .then(
                                    if (isSelected) {
                                        Modifier.border(2.dp, CrispWhite, CircleShape)
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable { selectedColorHex = hex }
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    iconChoices.forEach { iconName ->
                        val isSelected = iconName == selectedIconName
                        val activeColor = Color(selectedColorHex)
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) activeColor.copy(alpha = 0.24f) else ElevatedSteel)
                                .border(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) activeColor else BorderOutline,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { selectedIconName = iconName },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = CategoryIconCatalog.resolveIcon(iconName),
                                contentDescription = iconName,
                                tint = if (isSelected) activeColor else SlateGray,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = nameInput.trim()
                    if (trimmed.isNotEmpty()) {
                        onConfirm(trimmed, selectedIconName, selectedColorHex)
                    }
                },
                enabled = nameInput.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = FocusEmerald,
                    contentColor = OnPrimaryMint,
                    disabledContainerColor = ElevatedSteel,
                    disabledContentColor = SlateGray
                )
            ) {
                Text("Create", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = SlateGray)
            }
        }
    )
}

