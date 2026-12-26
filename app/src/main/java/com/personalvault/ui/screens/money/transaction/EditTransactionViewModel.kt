package com.personalvault.ui.screens.money.transaction

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.personalvault.data.local.entity.AccountEntity
import com.personalvault.data.local.entity.CategoryEntity
import com.personalvault.data.local.entity.TagEntity
import com.personalvault.data.local.entity.TransactionEntity
import com.personalvault.data.local.model.RecurrenceIntervalUnit
import com.personalvault.data.local.model.TransactionStatus
import com.personalvault.data.local.model.TransactionType
import com.personalvault.data.repository.MoneyRepository
import com.personalvault.data.repository.OfflineMoneyRepository
import com.personalvault.domain.engine.CalculatorExpressionEvaluator
import com.personalvault.domain.engine.MathEvaluationResult
import com.personalvault.domain.engine.RecurringExpenseCalculator
import com.personalvault.ui.screens.money.MoneyFormatter
import com.personalvault.util.FeedbackManager
import com.personalvault.util.RecurringExpenseScheduler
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
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class QuickDateChoice {
    TODAY,
    YESTERDAY,
    CUSTOM
}

enum class CalculatorKey(val label: String) {
    ONE("1"), TWO("2"), THREE("3"), DIVIDE("÷"),
    FOUR("4"), FIVE("5"), SIX("6"), MULTIPLY("×"),
    SEVEN("7"), EIGHT("8"), NINE("9"), MINUS("-"),
    DOT("."), ZERO("0"), BACKSPACE("⌫"), PLUS("+")
}

data class EditTransactionUiState(
    val transactionType: TransactionType = TransactionType.EXPENSE,
    val expression: String = "0",
    val hasOperatorInExpression: Boolean = false,
    val evaluatedAmount: Double = 0.0,
    val heroAmountText: String = "₹0",
    val evaluatedPreviewText: String? = null,
    val expressionError: String? = null,
    val accounts: List<AccountEntity> = emptyList(),
    val selectedAccountId: Long? = null,
    val selectedToAccountId: Long? = null,
    val topCategories: List<CategoryEntity> = emptyList(),
    val allCategories: List<CategoryEntity> = emptyList(),
    val selectedCategoryId: Long? = null,
    val timestampMillis: Long = System.currentTimeMillis(),
    val dateChoice: QuickDateChoice = QuickDateChoice.TODAY,
    val todayChipLabel: String = "Today",
    val customDateChipLabel: String = "Pick",
    val name: String = "",
    val availableTags: List<TagEntity> = emptyList(),
    val selectedTagIds: List<Long> = emptyList(),
    val selectedTagsSummary: String = "None",
    val receiptUri: String? = null,
    val isPending: Boolean = false,
    val isRecurring: Boolean = false,
    val recurrenceIntervalValue: Int = 1,
    val recurrenceIntervalUnit: RecurrenceIntervalUnit = RecurrenceIntervalUnit.MONTHS,
    val recurrenceIntervalLabel: String = "1 month",
    val nextRecurrencePreviewText: String? = null,
    val use24HourTime: Boolean = false,
    val note: String = "",
    val isMoreDrawerExpanded: Boolean = false,
    val drawerSummaryText: String = "Off · Off · —",
    val isSaving: Boolean = false,
    val isCategorySheetOpen: Boolean = false,
    val isTagsSheetOpen: Boolean = false,
    val isRecurrencePickerOpen: Boolean = false
)

private data class TransactionFormDraft(
    val editingTransactionId: Long? = null,
    val originalTimestampMillis: Long? = null,
    val originalIsRecurring: Boolean = false,
    val originalRecurrenceAnchorTimestamp: Long? = null,
    val parentRecurringTransactionId: Long? = null,
    val transactionType: TransactionType,
    val expression: String = "0",
    val selectedAccountId: Long? = null,
    val selectedToAccountId: Long? = null,
    val selectedCategoryId: Long? = null,
    val timestampMillis: Long = System.currentTimeMillis(),
    val dateChoice: QuickDateChoice = QuickDateChoice.TODAY,
    val name: String = "",
    val selectedTagIds: List<Long> = emptyList(),
    val receiptUri: String? = null,
    val isPending: Boolean = false,
    val isRecurring: Boolean = false,
    val recurrenceIntervalValue: Int = 1,
    val recurrenceIntervalUnit: RecurrenceIntervalUnit = RecurrenceIntervalUnit.MONTHS,
    val isExcludedFromBudget: Boolean = false,
    val note: String = "",
    val isMoreDrawerExpanded: Boolean = false,
    val isSaving: Boolean = false,
    val isCategorySheetOpen: Boolean = false,
    val isTagsSheetOpen: Boolean = false,
    val isRecurrencePickerOpen: Boolean = false
)

class EditTransactionViewModel(
    initialType: TransactionType,
    private val initialAccountId: Long?,
    private val transactionId: Long?,
    private val moneyRepository: MoneyRepository,
    private val preferencesRepository: com.personalvault.data.preferences.AppPreferencesRepository
) : ViewModel() {

    private val zoneId: ZoneId = ZoneId.systemDefault()
    private val customDateFormatter = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
    private val previewDateFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)

    private val _draft = MutableStateFlow(
        TransactionFormDraft(
            editingTransactionId = transactionId,
            transactionType = initialType,
            selectedAccountId = initialAccountId
        )
    )

    @Volatile
    private var latestCategories: List<CategoryEntity> = emptyList()

    val uiState: StateFlow<EditTransactionUiState> = combine(
        moneyRepository.getAllAccountsStream(),
        moneyRepository.getCategoriesStream(),
        moneyRepository.getAllTransactionsStream(),
        moneyRepository.getAllTagsStream(),
        combine(_draft, preferencesRepository.preferences) { draft, prefs -> draft to prefs }
    ) { accounts, categories, transactions, tags, (draft, _) ->
        latestCategories = categories
        buildUiState(
            accounts = accounts,
            categories = categories,
            transactions = transactions,
            tags = tags,
            draft = draft
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = EditTransactionUiState(transactionType = initialType)
    )

    init {
        viewModelScope.launch {
            moneyRepository.seedDefaultMoneyCategoriesIfEmpty()
        }
        if (transactionId != null) {
            viewModelScope.launch {
                val existing = moneyRepository.getTransactionById(transactionId)
                if (existing != null) {
                    val amountStr = if (existing.amount == kotlin.math.round(existing.amount)) {
                        existing.amount.toLong().toString()
                    } else {
                        String.format(Locale.ENGLISH, "%.2f", existing.amount)
                    }
                    val txDate = Instant.ofEpochMilli(existing.timestamp).atZone(zoneId).toLocalDate()
                    val today = LocalDate.now(zoneId)
                    val choice = when (txDate) {
                        today -> QuickDateChoice.TODAY
                        today.minusDays(1) -> QuickDateChoice.YESTERDAY
                        else -> QuickDateChoice.CUSTOM
                    }
                    val loadedUnit = existing.recurrenceIntervalUnit ?: RecurrenceIntervalUnit.MONTHS
                    val loadedValue = RecurringExpenseCalculator.clampIntervalValue(
                        value = existing.recurrenceIntervalValue ?: 1,
                        unit = loadedUnit
                    )
                    _draft.update {
                        it.copy(
                            editingTransactionId = existing.id,
                            originalTimestampMillis = existing.timestamp,
                            originalIsRecurring = existing.isRecurring,
                            originalRecurrenceAnchorTimestamp = existing.recurrenceAnchorTimestamp,
                            parentRecurringTransactionId = existing.parentRecurringTransactionId,
                            transactionType = existing.type,
                            expression = amountStr,
                            selectedAccountId = existing.accountId,
                            selectedToAccountId = existing.toAccountId,
                            selectedCategoryId = existing.categoryId,
                            timestampMillis = existing.timestamp,
                            dateChoice = choice,
                            name = existing.name.orEmpty(),
                            selectedTagIds = existing.tagIds,
                            receiptUri = existing.receiptUri,
                            isPending = existing.status == TransactionStatus.PENDING,
                            isRecurring = existing.isRecurring,
                            recurrenceIntervalValue = loadedValue,
                            recurrenceIntervalUnit = loadedUnit,
                            isExcludedFromBudget = existing.isExcludedFromBudget,
                            note = existing.note.orEmpty()
                        )
                    }
                }
            }
        }
    }

    fun onSelectType(type: TransactionType) {
        _draft.update { draft ->
            val currentAccounts = uiState.value.accounts
            val resolvedTo = if (type == TransactionType.TRANSFER) {
                val src = draft.selectedAccountId ?: currentAccounts.firstOrNull()?.id
                draft.selectedToAccountId?.takeIf { it != src }
                    ?: currentAccounts.firstOrNull { it.id != src }?.id
            } else {
                draft.selectedToAccountId
            }
            val updatedCategoryId = if (type == TransactionType.TRANSFER) {
                null
            } else {
                val selectedCategory = latestCategories.firstOrNull { it.id == draft.selectedCategoryId }
                if (selectedCategory != null && !isCategoryCompatible(selectedCategory.name, type)) {
                    null
                } else {
                    draft.selectedCategoryId
                }
            }
            draft.copy(
                transactionType = type,
                selectedToAccountId = resolvedTo,
                selectedCategoryId = updatedCategoryId
            )
        }
    }

    fun onSelectAccount(accountId: Long) {
        _draft.update { draft ->
            val updatedTo = if (draft.selectedToAccountId == accountId) {
                uiState.value.accounts.firstOrNull { it.id != accountId }?.id
            } else {
                draft.selectedToAccountId
            }
            draft.copy(
                selectedAccountId = accountId,
                selectedToAccountId = updatedTo
            )
        }
    }

    fun onSelectToAccount(toAccountId: Long) {
        _draft.update { draft ->
            if (toAccountId == (draft.selectedAccountId ?: uiState.value.selectedAccountId)) {
                draft
            } else {
                draft.copy(selectedToAccountId = toAccountId)
            }
        }
    }

    fun onSwapTransferAccounts() {
        _draft.update { draft ->
            val currentFrom = draft.selectedAccountId ?: uiState.value.selectedAccountId
            val currentTo = draft.selectedToAccountId ?: uiState.value.selectedToAccountId
            if (currentFrom == null || currentTo == null || currentFrom == currentTo) {
                draft
            } else {
                draft.copy(
                    selectedAccountId = currentTo,
                    selectedToAccountId = currentFrom
                )
            }
        }
    }

    fun onSelectCategory(categoryId: Long) {
        _draft.update {
            it.copy(
                selectedCategoryId = if (it.selectedCategoryId == categoryId) null else categoryId,
                isCategorySheetOpen = false
            )
        }
    }

    fun onOpenCategorySheet() {
        _draft.update { it.copy(isCategorySheetOpen = true) }
    }

    fun onDismissCategorySheet() {
        _draft.update { it.copy(isCategorySheetOpen = false) }
    }

    fun onCreateAndSelectCategory(
        name: String,
        iconName: String,
        colorHex: Long
    ) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val createdId = moneyRepository.createCategory(
                name = trimmed,
                iconName = iconName,
                colorHex = colorHex
            )
            if (createdId > 0L) {
                _draft.update {
                    it.copy(
                        selectedCategoryId = createdId,
                        isCategorySheetOpen = false
                    )
                }
            }
        }
    }

    fun onSelectToday() {
        val currentTime = Instant.ofEpochMilli(_draft.value.timestampMillis).atZone(zoneId).toLocalTime()
        val newMillis = LocalDate.now(zoneId).atTime(currentTime).atZone(zoneId).toInstant().toEpochMilli()
        _draft.update { it.copy(dateChoice = QuickDateChoice.TODAY, timestampMillis = newMillis) }
    }

    fun onSelectYesterday() {
        val currentTime = Instant.ofEpochMilli(_draft.value.timestampMillis).atZone(zoneId).toLocalTime()
        val newMillis = LocalDate.now(zoneId).minusDays(1).atTime(currentTime).atZone(zoneId).toInstant().toEpochMilli()
        _draft.update { it.copy(dateChoice = QuickDateChoice.YESTERDAY, timestampMillis = newMillis) }
    }

    fun onCustomDateSelected(dateEpochMillis: Long) {
        val pickedDate = Instant.ofEpochMilli(dateEpochMillis).atZone(ZoneId.of("UTC")).toLocalDate()
        val currentTime = Instant.ofEpochMilli(_draft.value.timestampMillis).atZone(zoneId).toLocalTime()
        val combinedMillis = pickedDate.atTime(currentTime).atZone(zoneId).toInstant().toEpochMilli()
        val today = LocalDate.now(zoneId)
        val choice = when (pickedDate) {
            today -> QuickDateChoice.TODAY
            today.minusDays(1) -> QuickDateChoice.YESTERDAY
            else -> QuickDateChoice.CUSTOM
        }
        _draft.update { it.copy(dateChoice = choice, timestampMillis = combinedMillis) }
    }

    fun onCustomTimeSelected(hour: Int, minute: Int) {
        val currentDate = Instant.ofEpochMilli(_draft.value.timestampMillis).atZone(zoneId).toLocalDate()
        val combinedMillis = currentDate.atTime(LocalTime.of(hour, minute)).atZone(zoneId).toInstant().toEpochMilli()
        _draft.update { it.copy(timestampMillis = combinedMillis) }
    }

    fun onNameChange(value: String) {
        _draft.update { it.copy(name = value) }
    }

    fun onOpenTagsSheet() {
        _draft.update { it.copy(isTagsSheetOpen = true) }
    }

    fun onDismissTagsSheet() {
        _draft.update { it.copy(isTagsSheetOpen = false) }
    }

    fun onToggleTag(tagId: Long) {
        _draft.update { draft ->
            val next = if (tagId in draft.selectedTagIds) {
                draft.selectedTagIds - tagId
            } else {
                draft.selectedTagIds + tagId
            }
            draft.copy(selectedTagIds = next)
        }
    }

    fun onCreateAndSelectTag(name: String, colorArgb: Int) {
        viewModelScope.launch {
            val tag = moneyRepository.createOrGetTag(name, colorArgb)
            if (tag.id > 0L) {
                _draft.update { draft ->
                    val next = (draft.selectedTagIds + tag.id).distinct()
                    draft.copy(selectedTagIds = next)
                }
            }
        }
    }

    fun onReceiptUriChanged(uri: String?) {
        _draft.update { it.copy(receiptUri = uri) }
    }

    fun onToggleMoreDrawer() {
        _draft.update { it.copy(isMoreDrawerExpanded = !it.isMoreDrawerExpanded) }
    }

    fun onPendingChanged(pending: Boolean) {
        _draft.update { it.copy(isPending = pending) }
    }

    fun onRecurringChanged(recurring: Boolean) {
        _draft.update { it.copy(isRecurring = recurring) }
    }

    fun onOpenRecurrencePicker() {
        _draft.update { it.copy(isRecurrencePickerOpen = true) }
    }

    fun onDismissRecurrencePicker() {
        _draft.update { it.copy(isRecurrencePickerOpen = false) }
    }

    fun onRecurrenceIntervalSelected(value: Int, unit: RecurrenceIntervalUnit) {
        val safeValue = RecurringExpenseCalculator.clampIntervalValue(value, unit)
        _draft.update {
            it.copy(
                isRecurring = true,
                recurrenceIntervalValue = safeValue,
                recurrenceIntervalUnit = unit,
                isRecurrencePickerOpen = false
            )
        }
    }

    fun onNoteChanged(note: String) {
        _draft.update { it.copy(note = note) }
    }

    fun onKeypadPress(key: CalculatorKey) {
        _draft.update { draft ->
            val current = draft.expression
            val next = when (key) {
                CalculatorKey.BACKSPACE -> {
                    if (current.length <= 1) "0" else current.dropLast(1)
                }
                CalculatorKey.DOT -> {
                    val lastSegment = current.split('+', '-', '×', '÷').lastOrNull().orEmpty()
                    when {
                        lastSegment.contains('.') -> current
                        current.lastOrNull() in setOf('+', '-', '×', '÷') -> "${current}0."
                        else -> "$current."
                    }
                }
                CalculatorKey.PLUS,
                CalculatorKey.MINUS,
                CalculatorKey.MULTIPLY,
                CalculatorKey.DIVIDE -> {
                    val opChar = key.label.first()
                    val lastChar = current.lastOrNull()
                    if (lastChar in setOf('+', '-', '×', '÷')) {
                        current.dropLast(1) + opChar
                    } else {
                        current + opChar
                    }
                }
                else -> {
                    val lastSegment = current.split('+', '-', '×', '÷').lastOrNull().orEmpty()
                    if (current == "0") {
                        key.label
                    } else if (lastSegment == "0" && key != CalculatorKey.ZERO) {
                        current.dropLast(1) + key.label
                    } else if (lastSegment == "0" && key == CalculatorKey.ZERO) {
                        current
                    } else {
                        current + key.label
                    }
                }
            }
            draft.copy(expression = next)
        }
    }

    fun saveTransaction(
        saveAndAddAnother: Boolean,
        context: android.content.Context? = null,
        onResult: (saved: Boolean, message: String?) -> Unit
    ) {
        val state = uiState.value
        val draft = _draft.value
        if (draft.isSaving) return

        val accountId = state.selectedAccountId
        if (accountId == null) {
            onResult(false, "Please create an account first")
            return
        }

        val validation = validateTransactionInputs(
            transactionType = draft.transactionType,
            expression = draft.expression,
            name = draft.name,
            accountId = accountId,
            toAccountId = state.selectedToAccountId
        )
        if (!validation.isValid) {
            onResult(false, validation.errorMessage)
            return
        }
        val amount = validation.evaluatedAmount
        val toAccountId = validation.resolvedToAccountId
        val trimmedName = draft.name.trim()

        _draft.update { it.copy(isSaving = true) }

        viewModelScope.launch {
            val isRecurringExpense = draft.transactionType == TransactionType.EXPENSE && draft.isRecurring
            val safeIntervalValue = if (isRecurringExpense) {
                RecurringExpenseCalculator.clampIntervalValue(
                    draft.recurrenceIntervalValue,
                    draft.recurrenceIntervalUnit
                )
            } else {
                null
            }
            val safeIntervalUnit = if (isRecurringExpense) draft.recurrenceIntervalUnit else null
            val anchorTimestamp = if (isRecurringExpense) {
                resolveAnchorTimestamp(draft)
            } else {
                null
            }
            val nextTriggerAt = if (isRecurringExpense && anchorTimestamp != null && safeIntervalValue != null && safeIntervalUnit != null) {
                RecurringExpenseCalculator.findNextFutureTrigger(
                    anchorMillis = anchorTimestamp,
                    intervalValue = safeIntervalValue,
                    intervalUnit = safeIntervalUnit,
                    afterMillis = System.currentTimeMillis(),
                    zoneId = zoneId
                ).second
            } else {
                null
            }

            val entity = TransactionEntity(
                id = draft.editingTransactionId ?: 0L,
                accountId = accountId,
                toAccountId = toAccountId,
                categoryId = if (draft.transactionType == TransactionType.TRANSFER) null else draft.selectedCategoryId,
                amount = amount,
                type = draft.transactionType,
                timestamp = draft.timestampMillis,
                note = draft.note.trim().takeIf { it.isNotEmpty() },
                status = if (draft.isPending) TransactionStatus.PENDING else TransactionStatus.SETTLED,
                isExcludedFromBudget = draft.isExcludedFromBudget,
                name = trimmedName,
                receiptUri = draft.receiptUri,
                isRecurring = draft.isRecurring,
                tagIds = draft.selectedTagIds,
                recurrenceIntervalValue = safeIntervalValue,
                recurrenceIntervalUnit = safeIntervalUnit,
                recurrenceAnchorTimestamp = anchorTimestamp,
                nextRecurrenceTriggerAt = nextTriggerAt,
                parentRecurringTransactionId = draft.parentRecurringTransactionId
            )
            val savedId = moneyRepository.saveTransactionWithTags(entity, draft.selectedTagIds)

            if (context != null) {
                if (isRecurringExpense && nextTriggerAt != null) {
                    RecurringExpenseScheduler.scheduleTrigger(context, savedId, nextTriggerAt)
                } else {
                    RecurringExpenseScheduler.cancelTrigger(context, savedId)
                }
            }

            if (context != null &&
                entity.type == TransactionType.EXPENSE &&
                entity.status == TransactionStatus.SETTLED &&
                !entity.isExcludedFromBudget &&
                preferencesRepository.preferences.value.budgetAlertsEnabled
            ) {
                val allBudgets = moneyRepository.getAllBudgetsStream().first()
                val allTransactions = moneyRepository.getAllTransactionsStream().first()
                FeedbackManager.notifyTriggeredBudgetAlerts(
                    context = context,
                    expenses = listOf(entity),
                    budgets = allBudgets,
                    allTransactions = allTransactions,
                    zoneId = zoneId
                )
            }

            if (saveAndAddAnother) {
                _draft.update {
                    it.copy(
                        editingTransactionId = null,
                        originalTimestampMillis = null,
                        originalIsRecurring = false,
                        originalRecurrenceAnchorTimestamp = null,
                        parentRecurringTransactionId = null,
                        expression = "0",
                        name = "",
                        selectedTagIds = emptyList(),
                        receiptUri = null,
                        isPending = false,
                        isRecurring = false,
                        recurrenceIntervalValue = 1,
                        recurrenceIntervalUnit = RecurrenceIntervalUnit.MONTHS,
                        isExcludedFromBudget = false,
                        note = "",
                        isRecurrencePickerOpen = false,
                        isSaving = false
                    )
                }
                onResult(true, "Saved! Ready for next entry")
            } else {
                _draft.update { it.copy(isSaving = false) }
                onResult(true, null)
            }
        }
    }

    private fun buildUiState(
        accounts: List<AccountEntity>,
        categories: List<CategoryEntity>,
        transactions: List<TransactionEntity>,
        tags: List<TagEntity>,
        draft: TransactionFormDraft
    ): EditTransactionUiState {
        val defaultAccount = accounts.firstOrNull { it.isFavorite } ?: accounts.firstOrNull()
        val resolvedAccountId = draft.selectedAccountId?.takeIf { id -> accounts.any { it.id == id } }
            ?: defaultAccount?.id
        val selectedAccount = accounts.firstOrNull { it.id == resolvedAccountId }
        val currency = selectedAccount?.currency ?: "INR"

        val resolvedToAccountId = if (draft.transactionType == TransactionType.TRANSFER) {
            draft.selectedToAccountId?.takeIf { id -> id != resolvedAccountId && accounts.any { it.id == id } }
                ?: accounts.firstOrNull { it.id != resolvedAccountId }?.id
        } else {
            draft.selectedToAccountId
        }

        val rankedCategories = rankCategoriesByUsage(
            categories = categories,
            transactions = transactions,
            targetType = draft.transactionType
        )
        val topCategoriesBase = rankedCategories.take(5)
        val selectedCat = draft.selectedCategoryId?.let { selId ->
            rankedCategories.firstOrNull { it.id == selId }
        }
        val topCategories = if (selectedCat != null && topCategoriesBase.none { it.id == selectedCat.id }) {
            topCategoriesBase.dropLast(1) + selectedCat
        } else {
            topCategoriesBase
        }

        val evalResult = CalculatorExpressionEvaluator.evaluate(draft.expression)
        val evaluated = (evalResult as? MathEvaluationResult.Success)?.value ?: 0.0
        val expressionError = when (evalResult) {
            MathEvaluationResult.DivisionByZero -> "Error (÷ 0)"
            MathEvaluationResult.InvalidExpression -> "Invalid expression"
            is MathEvaluationResult.Success -> null
        }
        val hasOperator = draft.expression.drop(1).any { it in setOf('+', '-', '×', '÷') }
        val currencySymbol = resolveSymbol(currency)
        val heroText = if (hasOperator) {
            "$currencySymbol${draft.expression}"
        } else {
            val simpleNumeric = draft.expression.toDoubleOrNull()
            if (draft.expression.endsWith(".") || (draft.expression.contains(".") && draft.expression.endsWith("0"))) {
                "$currencySymbol${draft.expression}"
            } else if (simpleNumeric != null) {
                MoneyFormatter.formatCurrency(simpleNumeric, currency)
            } else {
                "$currencySymbol${draft.expression}"
            }
        }

        val previewText = when {
            expressionError != null -> expressionError
            hasOperator -> "= ${MoneyFormatter.formatCurrency(evaluated, currency)}"
            else -> null
        }

        val dateTime = Instant.ofEpochMilli(draft.timestampMillis).atZone(zoneId)
        val use24HourTime = preferencesRepository.preferences.value.use24HourTime
        val todayChip = "Today ${MoneyFormatter.formatTime(dateTime.toLocalTime(), use24HourTime)}"
        val pickChip = if (draft.dateChoice == QuickDateChoice.CUSTOM) {
            dateTime.toLocalDate().format(customDateFormatter)
        } else {
            "Pick"
        }

        val selectedTags = tags.filter { it.id in draft.selectedTagIds }
        val tagsSummary = if (selectedTags.isEmpty()) {
            "None"
        } else {
            selectedTags.joinToString(", ") { "#${it.name}" }
        }

        val safeIntervalValue = RecurringExpenseCalculator.clampIntervalValue(
            draft.recurrenceIntervalValue,
            draft.recurrenceIntervalUnit
        )
        val intervalLabel = RecurringExpenseCalculator.formatIntervalLabel(
            safeIntervalValue,
            draft.recurrenceIntervalUnit
        )
        val isRecurringExpense = draft.transactionType == TransactionType.EXPENSE && draft.isRecurring
        val nextPreviewText = if (isRecurringExpense) {
            val previewAnchor = resolveAnchorTimestamp(draft)
            val (_, nextTriggerMillis) = RecurringExpenseCalculator.findNextFutureTrigger(
                anchorMillis = previewAnchor,
                intervalValue = safeIntervalValue,
                intervalUnit = draft.recurrenceIntervalUnit,
                afterMillis = System.currentTimeMillis(),
                zoneId = zoneId
            )
            val previewZdt = Instant.ofEpochMilli(nextTriggerMillis).atZone(zoneId)
            val previewDate = previewZdt.toLocalDate().format(previewDateFormatter)
            val previewTime = MoneyFormatter.formatTime(previewZdt.toLocalTime(), use24HourTime)
            "$previewDate · $previewTime"
        } else {
            null
        }

        val pendingWord = if (draft.isPending) "On" else "Off"
        val repeatWord = when {
            isRecurringExpense -> intervalLabel
            draft.isRecurring -> "On"
            else -> "Off"
        }
        val noteWord = if (draft.note.isNotBlank()) "Note" else "—"
        val drawerSummary = "$pendingWord · $repeatWord · $noteWord"

        return EditTransactionUiState(
            transactionType = draft.transactionType,
            expression = draft.expression,
            hasOperatorInExpression = hasOperator,
            evaluatedAmount = evaluated,
            heroAmountText = heroText,
            evaluatedPreviewText = previewText,
            expressionError = expressionError,
            accounts = accounts,
            selectedAccountId = resolvedAccountId,
            selectedToAccountId = resolvedToAccountId,
            topCategories = topCategories,
            allCategories = rankedCategories,
            selectedCategoryId = draft.selectedCategoryId,
            timestampMillis = draft.timestampMillis,
            dateChoice = draft.dateChoice,
            todayChipLabel = todayChip,
            customDateChipLabel = pickChip,
            name = draft.name,
            availableTags = tags,
            selectedTagIds = draft.selectedTagIds,
            selectedTagsSummary = tagsSummary,
            receiptUri = draft.receiptUri,
            isPending = draft.isPending,
            isRecurring = draft.isRecurring,
            recurrenceIntervalValue = safeIntervalValue,
            recurrenceIntervalUnit = draft.recurrenceIntervalUnit,
            recurrenceIntervalLabel = intervalLabel,
            nextRecurrencePreviewText = nextPreviewText,
            use24HourTime = use24HourTime,
            note = draft.note,
            isMoreDrawerExpanded = draft.isMoreDrawerExpanded,
            drawerSummaryText = drawerSummary,
            isSaving = draft.isSaving,
            isCategorySheetOpen = draft.isCategorySheetOpen,
            isTagsSheetOpen = draft.isTagsSheetOpen,
            isRecurrencePickerOpen = draft.isRecurrencePickerOpen
        )
    }

    private fun rankCategoriesByUsage(
        categories: List<CategoryEntity>,
        transactions: List<TransactionEntity>,
        targetType: TransactionType
    ): List<CategoryEntity> {
        if (categories.isEmpty()) return emptyList()
        val currentMonth = YearMonth.now(zoneId)
        val monthStart = currentMonth.atDay(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val monthCounts = mutableMapOf<Long, Int>()

        for (tx in transactions) {
            if (tx.type != targetType) continue
            val catId = tx.categoryId ?: continue
            if (tx.timestamp >= monthStart) {
                monthCounts[catId] = (monthCounts[catId] ?: 0) + 1
            }
        }

        val matchingCategories = categories.filter { category ->
            isCategoryCompatible(category.name, targetType)
        }

        return matchingCategories.sortedWith(
            compareByDescending<CategoryEntity> { monthCounts[it.id] ?: 0 }
                .thenBy { it.orderIndex }
                .thenBy { it.id }
        )
    }

    private fun resolveAnchorTimestamp(draft: TransactionFormDraft): Long {
        val editingId = draft.editingTransactionId
        val originalAnchor = draft.originalRecurrenceAnchorTimestamp
        return if (editingId != null &&
            draft.originalIsRecurring &&
            draft.originalTimestampMillis == draft.timestampMillis &&
            originalAnchor != null
        ) {
            originalAnchor
        } else {
            draft.timestampMillis
        }
    }

    private fun resolveSymbol(currency: String): String {
        return MoneyFormatter.symbolFor(currency)
    }

    companion object {
        const val ERROR_MISSING_NAME = "Please enter a name"

        private val INCOME_ONLY_CATEGORY_NAMES = setOf("salary", "freelance", "allowance", "gifts")
        private val EXPENSE_ONLY_CATEGORY_NAMES = setOf(
            "bills", "groceries", "transport", "fun", "dining", "shopping", "health", "education"
        )

        data class TransactionInputValidation(
            val isValid: Boolean,
            val evaluatedAmount: Double = 0.0,
            val resolvedToAccountId: Long? = null,
            val errorMessage: String? = null
        )

        fun validateTransactionInputs(
            transactionType: TransactionType,
            expression: String,
            name: String,
            accountId: Long?,
            toAccountId: Long?
        ): TransactionInputValidation {
            if (accountId == null) {
                return TransactionInputValidation(false, errorMessage = "Please create an account first")
            }

            val amount = when (val eval = CalculatorExpressionEvaluator.evaluate(expression)) {
                is MathEvaluationResult.Success -> eval.value
                MathEvaluationResult.DivisionByZero -> {
                    return TransactionInputValidation(false, errorMessage = "Cannot divide by zero")
                }
                MathEvaluationResult.InvalidExpression -> {
                    return TransactionInputValidation(false, errorMessage = "Invalid amount expression")
                }
            }
            if (!amount.isFinite() || amount <= 0.0) {
                return TransactionInputValidation(false, errorMessage = "Enter an amount greater than 0")
            }

            val resolvedToAccountId = if (transactionType == TransactionType.TRANSFER) {
                toAccountId?.takeIf { it != accountId }
            } else {
                null
            }
            if (transactionType == TransactionType.TRANSFER && resolvedToAccountId == null) {
                return TransactionInputValidation(false, errorMessage = "Select a different destination account")
            }

            if (name.trim().isEmpty()) {
                return TransactionInputValidation(false, errorMessage = ERROR_MISSING_NAME)
            }

            return TransactionInputValidation(
                isValid = true,
                evaluatedAmount = amount,
                resolvedToAccountId = resolvedToAccountId
            )
        }

        private fun isCategoryCompatible(categoryName: String, targetType: TransactionType): Boolean {
            val lower = categoryName.trim().lowercase()
            return when (targetType) {
                TransactionType.EXPENSE -> lower !in INCOME_ONLY_CATEGORY_NAMES
                TransactionType.INCOME -> lower !in EXPENSE_ONLY_CATEGORY_NAMES
                TransactionType.TRANSFER -> true
            }
        }

        fun provideFactory(
            initialType: TransactionType,
            initialAccountId: Long?,
            transactionId: Long?,
            moneyRepository: MoneyRepository,
            preferencesRepository: com.personalvault.data.preferences.AppPreferencesRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return EditTransactionViewModel(
                    initialType = initialType,
                    initialAccountId = initialAccountId,
                    transactionId = transactionId,
                    moneyRepository = moneyRepository,
                    preferencesRepository = preferencesRepository
                ) as T
            }
        }
    }
}

