package com.personalvault.ui.screens.money.budget

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.personalvault.PersonalVaultApp
import com.personalvault.data.local.entity.CategoryEntity
import com.personalvault.data.local.model.BudgetCadence
import com.personalvault.data.local.model.BudgetScope
import com.personalvault.ui.components.form.CategoryIconCatalog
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
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditBudgetScreen(
    budgetId: Long? = null,
    suggestedCategoryId: Long? = null,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val container = remember {
        (context.applicationContext as PersonalVaultApp).container
    }
    val viewModel: EditBudgetViewModel = viewModel(
        key = "edit_budget_${budgetId ?: "new"}_${suggestedCategoryId ?: "none"}",
        factory = EditBudgetViewModel.provideFactory(
            moneyRepository = container.moneyRepository,
            budgetId = budgetId,
            suggestedCategoryId = suggestedCategoryId
        )
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var showStartDatePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }

    val zoneId = remember { ZoneId.systemDefault() }
    val dateFormatter = remember { DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH) }
    val currencySymbol = remember(uiState.primaryCurrency) {
        MoneyFormatter.symbolFor(uiState.primaryCurrency)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = DeepObsidian,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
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
                    text = if (uiState.isEditMode) "Edit budget" else "New budget",
                    color = CrispWhite,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                if (uiState.isEditMode) {
                    IconButton(
                        onClick = {
                            viewModel.deleteBudget(onComplete = onBack)
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete budget",
                            tint = ExpenseRed,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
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
                    onClick = {
                        viewModel.saveBudget { saved, msg ->
                            if (msg != null) {
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            }
                            if (saved) onBack()
                        }
                    },
                    enabled = !uiState.isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FocusEmerald,
                        contentColor = OnPrimaryMint
                    )
                ) {
                    Text(
                        text = "Save",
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
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // 1. WHAT IT COVERS
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "WHAT IT COVERS",
                    color = SlateGray,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(SlateGraphite)
                        .border(1.dp, BorderOutline, RoundedCornerShape(14.dp))
                        .padding(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(
                        BudgetScope.ONE_CATEGORY to "One category",
                        BudgetScope.SEVERAL_CATEGORIES to "Several",
                        BudgetScope.ALL_EXPENSES to "All expenses"
                    ).forEach { (scope, label) ->
                        val selected = uiState.scope == scope
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) ElevatedSurface else Color.Transparent)
                                .clickable { viewModel.onSelectScope(scope) }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (selected) CrispWhite else SlateGray,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }

                if (uiState.scope != BudgetScope.ALL_EXPENSES) {
                    val primaryCat = uiState.selectedPrimaryCategory
                    val catColor = primaryCat?.let { Color(it.colorHex) } ?: FocusEmerald
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(SlateGraphite)
                            .border(1.dp, BorderOutline, RoundedCornerShape(16.dp))
                            .clickable(onClick = viewModel::onOpenCategorySheet)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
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
                                imageVector = CategoryIconCatalog.resolveIcon(primaryCat?.iconName),
                                contentDescription = null,
                                tint = catColor,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = uiState.coverSummaryText,
                            color = CrispWhite,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Choose categories",
                            tint = SlateGray,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // 2. LIMIT (+ optional custom name & 3-month historical average subtitle)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "LIMIT",
                    color = SlateGray,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(SlateGraphite)
                        .border(1.dp, BorderOutline, RoundedCornerShape(16.dp))
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = currencySymbol,
                        color = CrispWhite,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        BasicTextField(
                            value = if (uiState.limitExpression == "0") "" else uiState.limitExpression,
                            onValueChange = viewModel::onLimitExpressionChange,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            textStyle = TextStyle(
                                color = CrispWhite,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            cursorBrush = SolidColor(FocusEmerald),
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (uiState.limitExpression == "0") {
                            Text(
                                text = "0",
                                color = SlateGray,
                                fontSize = 26.sp,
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
                            contentDescription = "Toggle calculator keypad",
                            tint = if (uiState.isKeypadVisible) FocusEmerald else SlateGray,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                uiState.limitPreviewText?.let { preview ->
                    Text(
                        text = preview,
                        color = FocusEmerald,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                AnimatedVisibility(visible = uiState.isKeypadVisible) {
                    AmountCalculatorKeypad(
                        onKeyPress = viewModel::onKeypadPress,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                uiState.historicalAverageHint?.let { hint ->
                    Text(
                        text = hint,
                        color = SlateGray,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                }
            }

            // 3. PERIOD CARD (Period / Starts / Ends)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "PERIOD",
                    color = SlateGray,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(SlateGraphite)
                        .border(1.dp, BorderOutline, RoundedCornerShape(16.dp))
                ) {
                    val cadenceLabel = when (uiState.cadence) {
                        BudgetCadence.WEEKLY -> "Every 1 Week"
                        BudgetCadence.MONTHLY -> "Every 1 Month"
                        BudgetCadence.YEARLY -> "Every 1 Year"
                    }
                    BudgetPeriodRow(
                        label = "Period",
                        valueText = cadenceLabel,
                        onClick = viewModel::onOpenPeriodSheet
                    )
                    HorizontalDivider(color = BorderOutline)

                    val startDateText = Instant.ofEpochMilli(uiState.startDateMillis)
                        .atZone(zoneId)
                        .toLocalDate()
                        .format(dateFormatter)
                    BudgetPeriodRow(
                        label = "Starts",
                        valueText = startDateText,
                        onClick = { showStartDatePicker = true }
                    )
                    HorizontalDivider(color = BorderOutline)

                    val endDateText = uiState.endDateMillis?.let {
                        Instant.ofEpochMilli(it).atZone(zoneId).toLocalDate().format(dateFormatter)
                    } ?: "Never"
                    BudgetPeriodRow(
                        label = "Ends",
                        valueText = endDateText,
                        onClick = { showEndDatePicker = true }
                    )
                }
            }

            // 4. ROLLOVER TOGGLE CARD
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(SlateGraphite)
                    .border(1.dp, BorderOutline, RoundedCornerShape(16.dp))
                    .clickable { viewModel.onRolloverChanged(!uiState.rolloverEnabled) }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Rollover",
                        color = CrispWhite,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "What you don't spend adds to the next period; overspending comes off it.",
                        color = SlateGray,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = uiState.rolloverEnabled,
                    onCheckedChange = viewModel::onRolloverChanged,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = OnPrimaryMint,
                        checkedTrackColor = FocusEmerald,
                        uncheckedThumbColor = SlateGray,
                        uncheckedTrackColor = ElevatedSteel,
                        uncheckedBorderColor = BorderOutline
                    )
                )
            }

            // 5. NOTE FIELD
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Note",
                    color = SlateGray,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
                OutlinedTextField(
                    value = uiState.note,
                    onValueChange = viewModel::onNoteChanged,
                    placeholder = { Text("Add a note", color = SlateGray) },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = CrispWhite,
                        unfocusedTextColor = CrispWhite,
                        focusedContainerColor = SlateGraphite,
                        unfocusedContainerColor = SlateGraphite,
                        focusedBorderColor = FocusEmerald,
                        unfocusedBorderColor = BorderOutline,
                        cursorColor = FocusEmerald
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showStartDatePicker) {
        FormDatePickerDialog(
            initialDateMillis = uiState.startDateMillis,
            onDateSelected = {
                viewModel.onStartDateSelected(it)
                showStartDatePicker = false
            },
            onDismissRequest = { showStartDatePicker = false }
        )
    }

    if (showEndDatePicker) {
        FormDatePickerDialog(
            initialDateMillis = uiState.endDateMillis ?: uiState.startDateMillis,
            onDateSelected = {
                viewModel.onEndDateSelected(it)
                showEndDatePicker = false
            },
            onDismissRequest = {
                viewModel.onEndDateSelected(null)
                showEndDatePicker = false
            }
        )
    }

    if (uiState.isPeriodSheetOpen) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = viewModel::onDismissPeriodSheet,
            sheetState = sheetState,
            containerColor = SlateGraphite,
            contentColor = CrispWhite,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Budget period",
                    color = CrispWhite,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                listOf(
                    BudgetCadence.WEEKLY to "Every 1 Week",
                    BudgetCadence.MONTHLY to "Every 1 Month",
                    BudgetCadence.YEARLY to "Every 1 Year"
                ).forEach { (cadence, label) ->
                    val selected = uiState.cadence == cadence
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) ElevatedSteel else Color.Transparent)
                            .clickable { viewModel.onSelectCadence(cadence) }
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = label,
                            color = CrispWhite,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (selected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = FocusEmerald,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (uiState.isCategorySheetOpen) {
        BudgetCategoryPickerBottomSheet(
            categories = uiState.categories,
            selectedIds = uiState.selectedCategoryIds,
            isMultiSelect = uiState.scope == BudgetScope.SEVERAL_CATEGORIES,
            onToggleCategory = viewModel::onToggleCategory,
            onDismiss = viewModel::onDismissCategorySheet
        )
    }
}

@Composable
private fun BudgetPeriodRow(
    label: String,
    valueText: String,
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
            color = SlateGray,
            fontSize = 14.sp
        )
        Spacer(modifier = Modifier.width(6.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = SlateGray,
            modifier = Modifier.size(18.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BudgetCategoryPickerBottomSheet(
    categories: List<CategoryEntity>,
    selectedIds: Set<Long>,
    isMultiSelect: Boolean,
    onToggleCategory: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SlateGraphite,
        contentColor = CrispWhite,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isMultiSelect) "Select categories" else "Select category",
                    color = CrispWhite,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                if (isMultiSelect) {
                    Text(
                        text = "Done",
                        color = FocusEmerald,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onDismiss)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            LazyColumn(
                modifier = Modifier.height(340.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(categories, key = { it.id }) { cat ->
                    val selected = cat.id in selectedIds
                    val catColor = Color(cat.colorHex)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) ElevatedSteel else Color.Transparent)
                            .clickable { onToggleCategory(cat.id) }
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(catColor.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = CategoryIconCatalog.resolveIcon(cat.iconName),
                                contentDescription = cat.name,
                                tint = catColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = cat.name,
                            color = CrispWhite,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        if (selected) {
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

