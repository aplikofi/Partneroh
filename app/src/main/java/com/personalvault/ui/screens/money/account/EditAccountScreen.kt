package com.personalvault.ui.screens.money.account

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.toArgb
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
import com.personalvault.data.local.model.AccountSubtype
import com.personalvault.ui.components.color.AdvancedHsvColorPicker
import com.personalvault.ui.components.form.CategoryIconCatalog
import com.personalvault.ui.components.form.FormDatePickerDialog
import com.personalvault.ui.screens.money.MoneyIcons
import com.personalvault.ui.theme.BorderOutline
import com.personalvault.ui.theme.CrispWhite
import com.personalvault.ui.theme.DeepObsidian
import com.personalvault.ui.theme.ElevatedSteel
import com.personalvault.ui.theme.ExpenseRed
import com.personalvault.ui.theme.FocusEmerald
import com.personalvault.ui.theme.OnPrimaryMint
import com.personalvault.ui.theme.ProgressRail
import com.personalvault.ui.theme.SlateGraphite
import com.personalvault.ui.theme.SlateGray
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ACCOUNT_SWATCH_COLORS = listOf(
    Color(0xFF32D7C0),
    Color(0xFF3B82F6),
    Color(0xFFEF4444),
    Color(0xFFF59E0B),
    Color(0xFF2ECC71),
    Color(0xFF8B5CF6),
    Color(0xFFEC4899),
    Color(0xFF06B6D4)
)

private val openedDateFormatter = DateTimeFormatter.ofPattern("MMM dd, yyyy", Locale.ENGLISH)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditAccountScreen(
    accountId: Long? = null,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val container = remember {
        (context.applicationContext as PersonalVaultApp).container
    }
    val viewModel: EditAccountViewModel = viewModel(
        key = "edit_account_${accountId ?: "new"}",
        factory = EditAccountViewModel.provideFactory(
            accountId = accountId,
            moneyRepository = container.moneyRepository,
            preferencesRepository = container.preferencesRepository
        )
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var showTypeSheet by remember { mutableStateOf(false) }
    var showCurrencySheet by remember { mutableStateOf(false) }
    var showColorSheet by remember { mutableStateOf(false) }
    var showIconSheet by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }

    val selectedColor = Color(uiState.colorArgb)
    val selectedCurrencyOption = remember(uiState.currency) {
        SUPPORTED_CURRENCIES.firstOrNull { it.code.equals(uiState.currency, ignoreCase = true) }
            ?: CurrencyOption(uiState.currency, uiState.currency, "🌐", uiState.currency)
    }
    val openedDateText = remember(uiState.openedAtMillis) {
        Instant.ofEpochMilli(uiState.openedAtMillis)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
            .format(openedDateFormatter)
    }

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

                Text(
                    text = if (uiState.isEditMode) "Edit account" else "New account",
                    color = CrispWhite,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.size(48.dp))
            }
        },
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DeepObsidian)
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Button(
                    onClick = { viewModel.saveAccount(onSaved = onBack) },
                    enabled = uiState.name.isNotBlank() && !uiState.isSaving,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 15.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FocusEmerald,
                        contentColor = OnPrimaryMint,
                        disabledContainerColor = ElevatedSteel,
                        disabledContentColor = SlateGray
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (uiState.isEditMode) "Update" else "Save",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Live Account Header Preview Card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(SlateGraphite)
                    .border(1.dp, BorderOutline, RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(selectedColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = MoneyIcons.resolveAccountIcon(uiState.iconKey, uiState.subtype.accountType),
                        contentDescription = null,
                        tint = selectedColor,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = uiState.name.ifBlank { "Account name" },
                        color = if (uiState.name.isBlank()) SlateGray else CrispWhite,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    val includedSummary = if (uiState.isIncludedInTotal) "in Total Balance" else "not in Total Balance"
                    Text(
                        text = "${uiState.subtype.label} · ${uiState.currency} · $includedSummary",
                        color = SlateGray,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // 1. Account name
            FormFieldLabel(text = "Account name")
            OutlinedTextField(
                value = uiState.name,
                onValueChange = viewModel::onNameChange,
                placeholder = { Text("e.g. Bank account, Cash", color = SlateGray) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = editAccountTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            // 2. Account type + Currency grouped card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(SlateGraphite)
                    .border(1.dp, BorderOutline, RoundedCornerShape(16.dp))
            ) {
                AccountFormSelectorRow(
                    label = "Account type",
                    valueText = uiState.subtype.label,
                    onClick = { showTypeSheet = true }
                )
                HorizontalDivider(thickness = 1.dp, color = BorderOutline)
                AccountFormSelectorRow(
                    label = "Currency",
                    valueText = "${selectedCurrencyOption.flagEmoji}  ${selectedCurrencyOption.code}",
                    onClick = { showCurrencySheet = true }
                )
            }

            // 3. Color & Icon card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(SlateGraphite)
                    .border(1.dp, BorderOutline, RoundedCornerShape(16.dp))
                    .padding(vertical = 14.dp)
            ) {
                Text(
                    text = "Color",
                    color = CrispWhite,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ACCOUNT_SWATCH_COLORS.forEach { swatch ->
                        val isSelected = swatch.toArgb() == uiState.colorArgb
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(swatch)
                                .then(
                                    if (isSelected) {
                                        Modifier.border(2.5.dp, CrispWhite, CircleShape)
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable { viewModel.onColorChange(swatch.toArgb()) },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Selected color",
                                    tint = DeepObsidian,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    // Custom HSV Color Picker trigger
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(ElevatedSteel)
                            .border(1.dp, BorderOutline, RoundedCornerShape(50))
                            .clickable { showColorSheet = true }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Custom",
                            color = CrispWhite,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(thickness = 1.dp, color = BorderOutline)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showIconSheet = true }
                        .padding(start = 16.dp, end = 16.dp, top = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Icon",
                        color = CrispWhite,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(selectedColor.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = MoneyIcons.resolveAccountIcon(uiState.iconKey, uiState.subtype.accountType),
                                contentDescription = null,
                                tint = selectedColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Choose icon",
                            tint = SlateGray,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // 4. Initial balance & Opening date
            FormFieldLabel(text = "Initial balance")
            OutlinedTextField(
                value = uiState.initialBalanceInput,
                onValueChange = viewModel::onInitialBalanceChange,
                placeholder = { Text("0", color = SlateGray) },
                prefix = {
                    Text(
                        text = "${selectedCurrencyOption.symbol} ",
                        color = SlateGray,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                trailingIcon = {
                    IconButton(onClick = viewModel::evaluateBalanceExpression) {
                        Icon(
                            imageVector = MoneyIcons.Calculate,
                            contentDescription = "Evaluate expression",
                            tint = FocusEmerald,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                },
                singleLine = true,
                isError = uiState.balanceError != null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                shape = RoundedCornerShape(14.dp),
                colors = editAccountTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            if (uiState.balanceError != null) {
                Text(
                    text = uiState.balanceError!!,
                    color = ExpenseRed,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(SlateGraphite)
                    .border(1.dp, BorderOutline, RoundedCornerShape(16.dp))
            ) {
                AccountFormSelectorRow(
                    label = "Opening date",
                    valueText = openedDateText,
                    onClick = { showDatePicker = true }
                )
            }

            // 5. Toggles: In Total Balance & Default account
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(SlateGraphite)
                    .border(1.dp, BorderOutline, RoundedCornerShape(16.dp))
            ) {
                AccountSwitchRow(
                    title = "In Total Balance",
                    caption = "Include this account in your Overview Total Balance and charts.",
                    checked = uiState.isIncludedInTotal,
                    onCheckedChange = viewModel::onIncludedInTotalChange
                )
                HorizontalDivider(thickness = 1.dp, color = BorderOutline)
                AccountSwitchRow(
                    title = "Default account",
                    caption = "Pre-select this account when adding new expenses or income.",
                    checked = uiState.isDefault,
                    onCheckedChange = viewModel::onDefaultChange
                )
            }

            // 6. Note field
            FormFieldLabel(text = "Note")
            OutlinedTextField(
                value = uiState.note,
                onValueChange = viewModel::onNoteChange,
                placeholder = { Text("Optional details about this account", color = SlateGray) },
                minLines = 3,
                maxLines = 5,
                shape = RoundedCornerShape(14.dp),
                colors = editAccountTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showTypeSheet) {
        AccountTypePickerSheet(
            selectedSubtype = uiState.subtype,
            onSelect = { subtype ->
                viewModel.onSubtypeSelect(subtype)
                showTypeSheet = false
            },
            onDismiss = { showTypeSheet = false }
        )
    }

    if (showCurrencySheet) {
        CurrencyPickerSheet(
            selectedCurrencyCode = uiState.currency,
            onSelect = { code ->
                viewModel.onCurrencySelect(code)
                showCurrencySheet = false
            },
            onDismiss = { showCurrencySheet = false }
        )
    }

    if (showColorSheet) {
        ModalBottomSheet(
            onDismissRequest = { showColorSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = SlateGraphite,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            dragHandle = null
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Custom Color",
                        color = CrispWhite,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(
                        onClick = { showColorSheet = false },
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(ElevatedSteel)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Done",
                            tint = SlateGray,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                AdvancedHsvColorPicker(
                    initialColor = selectedColor,
                    onColorChanged = { color -> viewModel.onColorChange(color.toArgb()) }
                )
            }
        }
    }

    if (showIconSheet) {
        AccountIconPickerSheet(
            selectedIconKey = uiState.iconKey,
            accentColor = selectedColor,
            onSelectIcon = { iconKey ->
                viewModel.onIconSelect(iconKey)
                showIconSheet = false
            },
            onDismiss = { showIconSheet = false }
        )
    }

    if (showDatePicker) {
        FormDatePickerDialog(
            initialDateMillis = uiState.openedAtMillis,
            onDateSelected = viewModel::onOpeningDateSelect,
            onDismissRequest = { showDatePicker = false }
        )
    }
}

@Composable
private fun FormFieldLabel(text: String) {
    Text(
        text = text,
        color = SlateGray,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 2.dp)
    )
}

@Composable
private fun editAccountTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = CrispWhite,
    unfocusedTextColor = CrispWhite,
    focusedContainerColor = ElevatedSteel,
    unfocusedContainerColor = ElevatedSteel,
    focusedBorderColor = FocusEmerald,
    unfocusedBorderColor = BorderOutline,
    cursorColor = FocusEmerald
)

@Composable
private fun AccountFormSelectorRow(
    label: String,
    valueText: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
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
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = valueText,
                color = SlateGray,
                fontSize = 14.sp
            )
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = SlateGray,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun AccountSwitchRow(
    title: String,
    caption: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = CrispWhite,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccountTypePickerSheet(
    selectedSubtype: AccountSubtype,
    onSelect: (AccountSubtype) -> Unit,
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
                    .padding(start = 24.dp, end = 20.dp, top = 20.dp, bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Account Type",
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
                        contentDescription = "Close",
                        tint = SlateGray,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState())
                    .clip(RoundedCornerShape(16.dp))
                    .background(ProgressRail)
                    .border(1.dp, BorderOutline, RoundedCornerShape(16.dp))
            ) {
                val items = AccountSubtype.entries
                items.forEachIndexed { index, option ->
                    val isSelected = option == selectedSubtype
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(option) }
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = option.label,
                            color = CrispWhite,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected",
                                tint = FocusEmerald,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    if (index < items.lastIndex) {
                        HorizontalDivider(thickness = 1.dp, color = BorderOutline)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CurrencyPickerSheet(
    selectedCurrencyCode: String,
    onSelect: (String) -> Unit,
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
                    .padding(start = 24.dp, end = 20.dp, top = 20.dp, bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Currency",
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
                        contentDescription = "Close",
                        tint = SlateGray,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState())
                    .clip(RoundedCornerShape(16.dp))
                    .background(ProgressRail)
                    .border(1.dp, BorderOutline, RoundedCornerShape(16.dp))
            ) {
                SUPPORTED_CURRENCIES.forEachIndexed { index, option ->
                    val isSelected = option.code.equals(selectedCurrencyCode, ignoreCase = true)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(option.code) }
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = option.flagEmoji, fontSize = 20.sp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "${option.code} · ${option.symbol}",
                                    color = CrispWhite,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = option.name,
                                    color = SlateGray,
                                    fontSize = 12.sp
                                )
                            }
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected",
                                tint = FocusEmerald,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    if (index < SUPPORTED_CURRENCIES.lastIndex) {
                        HorizontalDivider(thickness = 1.dp, color = BorderOutline)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccountIconPickerSheet(
    selectedIconKey: String,
    accentColor: Color,
    onSelectIcon: (String) -> Unit,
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
                .padding(bottom = 20.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 20.dp, top = 20.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Choose Icon",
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
                        contentDescription = "Close",
                        tint = SlateGray,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(CategoryIconCatalog.GROUPS.size) { groupIndex ->
                    val group = CategoryIconCatalog.GROUPS[groupIndex]
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = group.title,
                            color = SlateGray,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.8.sp
                        )
                        val chunked = group.icons.chunked(5)
                        chunked.forEach { rowIcons ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowIcons.forEach { iconItem ->
                                    val isSelected = iconItem.name.equals(selectedIconKey, ignoreCase = true)
                                    Box(
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(if (isSelected) accentColor.copy(alpha = 0.22f) else ProgressRail)
                                            .border(
                                                width = if (isSelected) 1.5.dp else 1.dp,
                                                color = if (isSelected) accentColor else BorderOutline,
                                                shape = RoundedCornerShape(14.dp)
                                            )
                                            .clickable { onSelectIcon(iconItem.name) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = iconItem.vector,
                                            contentDescription = iconItem.name,
                                            tint = if (isSelected) accentColor else CrispWhite,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

