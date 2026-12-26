package com.personalvault.ui.screens.money.budget

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.personalvault.data.local.entity.AccountEntity
import com.personalvault.data.local.entity.BudgetEntity
import com.personalvault.data.local.entity.CategoryEntity
import com.personalvault.data.local.entity.TransactionEntity
import com.personalvault.data.local.model.BudgetCadence
import com.personalvault.data.local.model.BudgetScope
import com.personalvault.data.local.model.TransactionStatus
import com.personalvault.data.local.model.TransactionType
import com.personalvault.data.repository.MoneyRepository
import com.personalvault.domain.engine.CalculatorExpressionEvaluator
import com.personalvault.domain.engine.MathEvaluationResult
import com.personalvault.domain.engine.MoneyCalculationEngine
import com.personalvault.ui.screens.money.MoneyFormatter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class EditBudgetUiState(
    val isEditMode: Boolean = false,
    val budgetId: Long? = null,
    val scope: BudgetScope = BudgetScope.ONE_CATEGORY,
    val categories: List<CategoryEntity> = emptyList(),
    val selectedCategoryIds: Set<Long> = emptySet(),
    val budgetName: String = "",
    val limitExpression: String = "0",
    val limitPreviewText: String? = null,
    val cadence: BudgetCadence = BudgetCadence.MONTHLY,
    val startDateMillis: Long = System.currentTimeMillis(),
    val endDateMillis: Long? = null,
    val rolloverEnabled: Boolean = false,
    val note: String = "",
    val primaryCurrency: String = "INR",
    val historicalAverageHint: String? = null,
    val isKeypadVisible: Boolean = false,
    val isCategorySheetOpen: Boolean = false,
    val isPeriodSheetOpen: Boolean = false,
    val isSaving: Boolean = false
) {
    val coverSummaryText: String
        get() = when (scope) {
            BudgetScope.ALL_EXPENSES -> "All expenses"
            BudgetScope.ONE_CATEGORY -> {
                val id = selectedCategoryIds.firstOrNull()
                categories.firstOrNull { it.id == id }?.name ?: "Select category"
            }
            BudgetScope.SEVERAL_CATEGORIES -> {
                val selected = categories.filter { it.id in selectedCategoryIds }
                when {
                    selected.isEmpty() -> "Select categories"
                    selected.size <= 2 -> selected.joinToString(", ") { it.name }
                    else -> "${selected.size} categories selected"
                }
            }
        }

    val selectedPrimaryCategory: CategoryEntity?
        get() {
            val id = selectedCategoryIds.firstOrNull() ?: return null
            return categories.firstOrNull { it.id == id }
        }
}

private data class EditBudgetDraft(
    val initialized: Boolean = false,
    val scope: BudgetScope = BudgetScope.ONE_CATEGORY,
    val selectedCategoryIds: Set<Long> = emptySet(),
    val customName: String = "",
    val nameManuallyEdited: Boolean = false,
    val limitExpression: String = "0",
    val cadence: BudgetCadence = BudgetCadence.MONTHLY,
    val startDateMillis: Long = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli(),
    val endDateMillis: Long? = null,
    val rolloverEnabled: Boolean = false,
    val note: String = "",
    val isKeypadVisible: Boolean = false,
    val isCategorySheetOpen: Boolean = false,
    val isPeriodSheetOpen: Boolean = false,
    val isSaving: Boolean = false
)

class EditBudgetViewModel(
    private val moneyRepository: MoneyRepository,
    private val budgetId: Long?,
    private val suggestedCategoryId: Long?
) : ViewModel() {

    private val zoneId: ZoneId = ZoneId.systemDefault()
    private val _draft = MutableStateFlow(EditBudgetDraft())

    init {
        viewModelScope.launch {
            if (budgetId != null) {
                val existing = moneyRepository.getBudgetById(budgetId)
                if (existing != null) {
                    val formattedLimit = if (existing.limitAmount % 1.0 == 0.0) {
                        existing.limitAmount.toLong().toString()
                    } else {
                        existing.limitAmount.toString()
                    }
                    _draft.update {
                        it.copy(
                            initialized = true,
                            scope = existing.scope,
                            selectedCategoryIds = existing.categoryIds.toSet(),
                            customName = existing.name,
                            nameManuallyEdited = true,
                            limitExpression = formattedLimit,
                            cadence = existing.cadence,
                            startDateMillis = existing.startDate,
                            endDateMillis = existing.endDate,
                            rolloverEnabled = existing.rolloverEnabled,
                            note = existing.note.orEmpty()
                        )
                    }
                    return@launch
                }
            }

            val categories = moneyRepository.getCategoriesStream().first()
            val initialCatId = when {
                suggestedCategoryId != null && categories.any { it.id == suggestedCategoryId } -> suggestedCategoryId
                else -> categories.firstOrNull()?.id
            }
            val initialScope = if (initialCatId != null) BudgetScope.ONE_CATEGORY else BudgetScope.ALL_EXPENSES
            _draft.update {
                it.copy(
                    initialized = true,
                    scope = initialScope,
                    selectedCategoryIds = initialCatId?.let { id -> setOf(id) } ?: emptySet()
                )
            }
        }
    }

    val uiState: StateFlow<EditBudgetUiState> = combine(
        moneyRepository.getCategoriesStream(),
        moneyRepository.getAllTransactionsStream(),
        moneyRepository.getAllAccountsStream(),
        _draft
    ) { categories, transactions, accounts, draft ->
        buildUiState(
            categories = categories,
            transactions = transactions,
            accounts = accounts,
            draft = draft
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = EditBudgetUiState(
            isEditMode = budgetId != null,
            budgetId = budgetId
        )
    )

    fun onSelectScope(scope: BudgetScope) {
        _draft.update { draft ->
            val nextCatIds = when (scope) {
                BudgetScope.ALL_EXPENSES -> emptySet()
                BudgetScope.ONE_CATEGORY -> {
                    val first = draft.selectedCategoryIds.firstOrNull()
                        ?: uiState.value.categories.firstOrNull()?.id
                    first?.let { setOf(it) } ?: emptySet()
                }
                BudgetScope.SEVERAL_CATEGORIES -> {
                    if (draft.selectedCategoryIds.isNotEmpty()) {
                        draft.selectedCategoryIds
                    } else {
                        uiState.value.categories.firstOrNull()?.id?.let { setOf(it) } ?: emptySet()
                    }
                }
            }
            draft.copy(scope = scope, selectedCategoryIds = nextCatIds)
        }
    }

    fun onToggleCategory(categoryId: Long) {
        _draft.update { draft ->
            when (draft.scope) {
                BudgetScope.ONE_CATEGORY -> draft.copy(
                    selectedCategoryIds = setOf(categoryId),
                    isCategorySheetOpen = false
                )
                BudgetScope.SEVERAL_CATEGORIES -> {
                    val next = if (categoryId in draft.selectedCategoryIds) {
                        draft.selectedCategoryIds - categoryId
                    } else {
                        draft.selectedCategoryIds + categoryId
                    }
                    draft.copy(selectedCategoryIds = next)
                }
                BudgetScope.ALL_EXPENSES -> draft
            }
        }
    }

    fun onOpenCategorySheet() {
        _draft.update { it.copy(isCategorySheetOpen = true) }
    }

    fun onDismissCategorySheet() {
        _draft.update { it.copy(isCategorySheetOpen = false) }
    }

    fun onBudgetNameChange(value: String) {
        _draft.update {
            it.copy(
                customName = value,
                nameManuallyEdited = value.isNotBlank()
            )
        }
    }

    fun onLimitExpressionChange(value: String) {
        val cleaned = value.filter { it.isDigit() || it in setOf('.', '+', '-', '×', '*', '÷', '/', ' ') }
        _draft.update {
            it.copy(limitExpression = cleaned.ifEmpty { "0" })
        }
    }

    fun onToggleKeypad() {
        _draft.update { it.copy(isKeypadVisible = !it.isKeypadVisible) }
    }

    fun onKeypadPress(key: String) {
        _draft.update { draft ->
            val current = draft.limitExpression
            val next = when (key) {
                "BACKSPACE" -> {
                    if (current.length <= 1) "0" else current.dropLast(1)
                }
                "CLEAR" -> "0"
                "." -> {
                    val lastSegment = current.split('+', '-', '×', '÷').lastOrNull().orEmpty()
                    if ('.' in lastSegment) current else "$current."
                }
                "+", "-", "×", "÷" -> {
                    val last = current.lastOrNull()
                    if (last in setOf('+', '-', '×', '÷')) {
                        current.dropLast(1) + key
                    } else {
                        current + key
                    }
                }
                else -> {
                    if (current == "0") key else current + key
                }
            }
            draft.copy(limitExpression = next)
        }
    }

    fun onOpenPeriodSheet() {
        _draft.update { it.copy(isPeriodSheetOpen = true) }
    }

    fun onDismissPeriodSheet() {
        _draft.update { it.copy(isPeriodSheetOpen = false) }
    }

    fun onSelectCadence(cadence: BudgetCadence) {
        _draft.update { it.copy(cadence = cadence, isPeriodSheetOpen = false) }
    }

    fun onStartDateSelected(millis: Long) {
        _draft.update { it.copy(startDateMillis = millis) }
    }

    fun onEndDateSelected(millis: Long?) {
        _draft.update { it.copy(endDateMillis = millis) }
    }

    fun onRolloverChanged(enabled: Boolean) {
        _draft.update { it.copy(rolloverEnabled = enabled) }
    }

    fun onNoteChanged(note: String) {
        _draft.update { it.copy(note = note) }
    }

    fun saveBudget(onComplete: (Boolean, String?) -> Unit) {
        val state = uiState.value
        val draft = _draft.value

        val normalizedExpr = draft.limitExpression
            .replace('*', '×')
            .replace('/', '÷')
            .replace(" ", "")
        val evalResult = CalculatorExpressionEvaluator.evaluate(normalizedExpr)
        val limitAmount = when (evalResult) {
            is MathEvaluationResult.Success -> evalResult.value
            is MathEvaluationResult.DivisionByZero -> {
                onComplete(false, "Cannot divide by zero")
                return
            }
            is MathEvaluationResult.InvalidExpression -> {
                onComplete(false, "Enter a valid limit amount")
                return
            }
        }
        if (limitAmount <= 0.0) {
            onComplete(false, "Limit must be greater than zero")
            return
        }

        if (draft.scope != BudgetScope.ALL_EXPENSES && draft.selectedCategoryIds.isEmpty()) {
            onComplete(false, "Select at least one category")
            return
        }

        val resolvedName = draft.customName.trim().ifEmpty { state.coverSummaryText }

        _draft.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val entity = BudgetEntity(
                id = budgetId ?: 0L,
                name = resolvedName,
                scope = draft.scope,
                categoryIds = if (draft.scope == BudgetScope.ALL_EXPENSES) emptyList() else draft.selectedCategoryIds.toList(),
                limitAmount = limitAmount,
                cadence = draft.cadence,
                startDate = draft.startDateMillis,
                endDate = draft.endDateMillis,
                rolloverEnabled = draft.rolloverEnabled,
                note = draft.note.trim().takeIf { it.isNotEmpty() }
            )
            moneyRepository.insertBudget(entity)
            _draft.update { it.copy(isSaving = false) }
            onComplete(true, null)
        }
    }

    fun deleteBudget(onComplete: () -> Unit) {
        val id = budgetId ?: return
        viewModelScope.launch {
            moneyRepository.deleteBudgetById(id)
            onComplete()
        }
    }

    private fun buildUiState(
        categories: List<CategoryEntity>,
        transactions: List<TransactionEntity>,
        accounts: List<AccountEntity>,
        draft: EditBudgetDraft
    ): EditBudgetUiState {
        val today = LocalDate.now(zoneId)
        val currency = accounts.firstOrNull { it.isIncludedInTotal }?.currency
            ?: accounts.firstOrNull()?.currency
            ?: "INR"

        val normalizedExpr = draft.limitExpression
            .replace('*', '×')
            .replace('/', '÷')
            .replace(" ", "")
        val hasOperator = normalizedExpr.any { it in setOf('+', '-', '×', '÷') }
        val previewText = if (hasOperator) {
            when (val res = CalculatorExpressionEvaluator.evaluate(normalizedExpr)) {
                is MathEvaluationResult.Success -> "= ${MoneyFormatter.formatCurrency(res.value, currency)}"
                is MathEvaluationResult.DivisionByZero -> "Cannot divide by 0"
                is MathEvaluationResult.InvalidExpression -> null
            }
        } else {
            null
        }

        val avgHint = computeHistoricalHint(
            scope = draft.scope,
            selectedCategoryIds = draft.selectedCategoryIds,
            categories = categories,
            transactions = transactions,
            today = today,
            currency = currency
        )

        val autoName = if (!draft.nameManuallyEdited) {
            when (draft.scope) {
                BudgetScope.ALL_EXPENSES -> "All expenses"
                BudgetScope.ONE_CATEGORY -> categories.firstOrNull {
                    it.id == draft.selectedCategoryIds.firstOrNull()
                }?.name ?: "Budget"
                BudgetScope.SEVERAL_CATEGORIES -> {
                    val names = categories.filter { it.id in draft.selectedCategoryIds }.map { it.name }
                    when {
                        names.isEmpty() -> "Custom budget"
                        names.size <= 2 -> names.joinToString(" & ")
                        else -> "${names.first()} + ${names.size - 1} more"
                    }
                }
            }
        } else {
            draft.customName
        }

        return EditBudgetUiState(
            isEditMode = budgetId != null,
            budgetId = budgetId,
            scope = draft.scope,
            categories = categories,
            selectedCategoryIds = draft.selectedCategoryIds,
            budgetName = autoName,
            limitExpression = draft.limitExpression,
            limitPreviewText = previewText,
            cadence = draft.cadence,
            startDateMillis = draft.startDateMillis,
            endDateMillis = draft.endDateMillis,
            rolloverEnabled = draft.rolloverEnabled,
            note = draft.note,
            primaryCurrency = currency,
            historicalAverageHint = avgHint,
            isKeypadVisible = draft.isKeypadVisible,
            isCategorySheetOpen = draft.isCategorySheetOpen,
            isPeriodSheetOpen = draft.isPeriodSheetOpen,
            isSaving = draft.isSaving
        )
    }

    private fun computeHistoricalHint(
        scope: BudgetScope,
        selectedCategoryIds: Set<Long>,
        categories: List<CategoryEntity>,
        transactions: List<TransactionEntity>,
        today: LocalDate,
        currency: String
    ): String? {
        return when (scope) {
            BudgetScope.ALL_EXPENSES -> {
                val avg = MoneyCalculationEngine.calculateThreeMonthCategoryAverage(
                    categoryId = null,
                    transactions = transactions,
                    referenceDate = today,
                    zoneId = zoneId
                )
                "All expenses averaged ${MoneyFormatter.formatCurrency(avg, currency)} a month over the last three."
            }
            BudgetScope.ONE_CATEGORY -> {
                val catId = selectedCategoryIds.firstOrNull() ?: return null
                val catName = categories.firstOrNull { it.id == catId }?.name ?: "This category"
                val avg = MoneyCalculationEngine.calculateThreeMonthCategoryAverage(
                    categoryId = catId,
                    transactions = transactions,
                    referenceDate = today,
                    zoneId = zoneId
                )
                "$catName averaged ${MoneyFormatter.formatCurrency(avg, currency)} a month over the last three."
            }
            BudgetScope.SEVERAL_CATEGORIES -> {
                if (selectedCategoryIds.isEmpty()) return null
                var totalAvg = 0.0
                for (id in selectedCategoryIds) {
                    totalAvg += MoneyCalculationEngine.calculateThreeMonthCategoryAverage(
                        categoryId = id,
                        transactions = transactions,
                        referenceDate = today,
                        zoneId = zoneId
                    )
                }
                "Selected categories averaged ${MoneyFormatter.formatCurrency(totalAvg, currency)} a month over the last three."
            }
        }
    }

    companion object {
        fun provideFactory(
            moneyRepository: MoneyRepository,
            budgetId: Long?,
            suggestedCategoryId: Long?
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return EditBudgetViewModel(
                    moneyRepository = moneyRepository,
                    budgetId = budgetId,
                    suggestedCategoryId = suggestedCategoryId
                ) as T
            }
        }
    }
}

