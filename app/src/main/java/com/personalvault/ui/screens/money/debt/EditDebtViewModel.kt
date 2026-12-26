package com.personalvault.ui.screens.money.debt

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.personalvault.data.local.entity.AccountEntity
import com.personalvault.data.local.entity.DebtLoanEntity
import com.personalvault.data.local.model.DebtDirection
import com.personalvault.data.repository.MoneyRepository
import com.personalvault.domain.engine.CalculatorExpressionEvaluator
import com.personalvault.domain.engine.MathEvaluationResult
import com.personalvault.ui.screens.money.MoneyFormatter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private data class EditDebtDraft(
    val initialized: Boolean = false,
    val direction: DebtDirection = DebtDirection.LENT,
    val amountExpression: String = "0",
    val personName: String = "",
    val selectedAccountId: Long? = null,
    val accountExplicitlyCleared: Boolean = false,
    val dateTimeMillis: Long = System.currentTimeMillis(),
    val dueDateMillis: Long? = null,
    val note: String = "",
    val repaidAmount: Double = 0.0,
    val isSettled: Boolean = false,
    val isKeypadVisible: Boolean = false,
    val isAccountSheetOpen: Boolean = false,
    val isSaving: Boolean = false,
    val errorMessage: String? = null
)

data class EditDebtUiState(
    val isEditMode: Boolean = false,
    val debtId: Long? = null,
    val direction: DebtDirection = DebtDirection.LENT,
    val amountExpression: String = "0",
    val amountPreviewText: String? = null,
    val currencySymbol: String = "₹",
    val primaryCurrency: String = "INR",
    val personName: String = "",
    val accounts: List<AccountEntity> = emptyList(),
    val selectedAccount: AccountEntity? = null,
    val dateTimeMillis: Long = System.currentTimeMillis(),
    val dateTimeLabel: String = "",
    val dueDateMillis: Long? = null,
    val dueDateLabel: String? = null,
    val note: String = "",
    val isKeypadVisible: Boolean = false,
    val isAccountSheetOpen: Boolean = false,
    val isSaving: Boolean = false,
    val errorMessage: String? = null
) {
    val canSave: Boolean
        get() {
            if (isSaving) return false
            if (personName.isBlank()) return false
            val normalized = amountExpression.replace('*', '×').replace('/', '÷').replace(" ", "")
            val evaluated = CalculatorExpressionEvaluator.evaluate(normalized)
            return evaluated is MathEvaluationResult.Success && evaluated.value > 0.0
        }
}

class EditDebtViewModel(
    private val debtId: Long?,
    private val moneyRepository: MoneyRepository,
    private val preferencesRepository: com.personalvault.data.preferences.AppPreferencesRepository
) : ViewModel() {

    private val zoneId: ZoneId = ZoneId.systemDefault()
    private val dueDateFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)
    private val _draft = MutableStateFlow(EditDebtDraft())

    init {
        viewModelScope.launch {
            val accounts = moneyRepository.getAllAccountsStream().first()
            if (debtId != null) {
                val existing = moneyRepository.getDebtById(debtId)
                if (existing != null) {
                    val formattedAmount = BigDecimal.valueOf(existing.principalAmount)
                        .stripTrailingZeros()
                        .toPlainString()
                    _draft.update {
                        it.copy(
                            initialized = true,
                            direction = existing.direction,
                            amountExpression = formattedAmount,
                            personName = existing.personName,
                            selectedAccountId = existing.accountId,
                            accountExplicitlyCleared = existing.accountId == null,
                            dateTimeMillis = existing.createdAt,
                            dueDateMillis = existing.dueDate,
                            note = existing.note.orEmpty(),
                            repaidAmount = existing.repaidAmount,
                            isSettled = existing.isSettled
                        )
                    }
                    return@launch
                }
            }

            _draft.update {
                it.copy(
                    initialized = true,
                    selectedAccountId = accounts.firstOrNull()?.id
                )
            }
        }
    }

    val uiState: StateFlow<EditDebtUiState> = combine(
        moneyRepository.getAllAccountsStream(),
        _draft,
        preferencesRepository.preferences
    ) { accounts, draft, prefs ->
        val primaryCurrency = accounts.firstOrNull { it.isIncludedInTotal }?.currency
            ?: accounts.firstOrNull()?.currency
            ?: prefs.currencyCode
        val currencySymbol = MoneyFormatter.symbolFor(primaryCurrency)

        val effectiveAccountId = when {
            draft.accountExplicitlyCleared -> null
            draft.selectedAccountId != null -> draft.selectedAccountId
            else -> accounts.firstOrNull()?.id
        }
        val selectedAccount = effectiveAccountId?.let { id -> accounts.firstOrNull { it.id == id } }

        val normalizedExpr = draft.amountExpression
            .replace('*', '×')
            .replace('/', '÷')
            .replace(" ", "")
        val hasOperator = normalizedExpr.any { it in setOf('+', '-', '×', '÷') }
        val previewText = if (hasOperator) {
            when (val res = CalculatorExpressionEvaluator.evaluate(normalizedExpr)) {
                is MathEvaluationResult.Success -> "= ${MoneyFormatter.formatCurrency(res.value, primaryCurrency)}"
                is MathEvaluationResult.DivisionByZero -> "Cannot divide by 0"
                is MathEvaluationResult.InvalidExpression -> null
            }
        } else {
            null
        }

        val dateTimeLabel = MoneyFormatter.formatDateTime(draft.dateTimeMillis, prefs.use24HourTime)

        val dueDateLabel = draft.dueDateMillis?.let { millis ->
            Instant.ofEpochMilli(millis)
                .atZone(zoneId)
                .toLocalDate()
                .format(dueDateFormatter)
        }

        EditDebtUiState(
            isEditMode = debtId != null,
            debtId = debtId,
            direction = draft.direction,
            amountExpression = draft.amountExpression,
            amountPreviewText = previewText,
            currencySymbol = currencySymbol,
            primaryCurrency = primaryCurrency,
            personName = draft.personName,
            accounts = accounts,
            selectedAccount = selectedAccount,
            dateTimeMillis = draft.dateTimeMillis,
            dateTimeLabel = dateTimeLabel,
            dueDateMillis = draft.dueDateMillis,
            dueDateLabel = dueDateLabel,
            note = draft.note,
            isKeypadVisible = draft.isKeypadVisible,
            isAccountSheetOpen = draft.isAccountSheetOpen,
            isSaving = draft.isSaving,
            errorMessage = draft.errorMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = EditDebtUiState(isEditMode = debtId != null, debtId = debtId)
    )

    fun onSelectDirection(direction: DebtDirection) {
        _draft.update { it.copy(direction = direction, errorMessage = null) }
    }

    fun onAmountExpressionChange(value: String) {
        val cleaned = value.filter { it.isDigit() || it in setOf('.', '+', '-', '×', '*', '÷', '/', ' ') }
        _draft.update {
            it.copy(
                amountExpression = cleaned.ifEmpty { "0" },
                errorMessage = null
            )
        }
    }

    fun onToggleKeypad() {
        _draft.update { it.copy(isKeypadVisible = !it.isKeypadVisible) }
    }

    fun onKeypadPress(key: String) {
        _draft.update { draft ->
            val current = draft.amountExpression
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
            draft.copy(amountExpression = next, errorMessage = null)
        }
    }

    fun onPersonNameChange(name: String) {
        _draft.update { it.copy(personName = name, errorMessage = null) }
    }

    fun onOpenAccountSheet() {
        _draft.update { it.copy(isAccountSheetOpen = true, isKeypadVisible = false) }
    }

    fun onDismissAccountSheet() {
        _draft.update { it.copy(isAccountSheetOpen = false) }
    }

    fun onSelectAccount(accountId: Long?) {
        _draft.update {
            it.copy(
                selectedAccountId = accountId,
                accountExplicitlyCleared = accountId == null,
                isAccountSheetOpen = false
            )
        }
    }

    fun onDateSelected(dateMillis: Long) {
        val existingTime = Instant.ofEpochMilli(_draft.value.dateTimeMillis)
            .atZone(zoneId)
            .toLocalTime()
        val pickedDate = Instant.ofEpochMilli(dateMillis)
            .atZone(zoneId)
            .toLocalDate()
        val combinedMillis = LocalDateTime.of(pickedDate, existingTime)
            .atZone(zoneId)
            .toInstant()
            .toEpochMilli()
        _draft.update { it.copy(dateTimeMillis = combinedMillis) }
    }

    fun onDueDateSelected(dateMillis: Long?) {
        _draft.update { it.copy(dueDateMillis = dateMillis) }
    }

    fun onNoteChange(note: String) {
        _draft.update { it.copy(note = note) }
    }

    fun saveDebt(onSuccess: () -> Unit) {
        val state = uiState.value
        val draft = _draft.value
        if (draft.isSaving) return
        val trimmedName = draft.personName.trim()
        if (trimmedName.isEmpty()) {
            _draft.update { it.copy(errorMessage = "Please enter a person or lender name") }
            return
        }

        val normalizedExpr = draft.amountExpression
            .replace('*', '×')
            .replace('/', '÷')
            .replace(" ", "")
        val evaluated = CalculatorExpressionEvaluator.evaluate(normalizedExpr)
        val principalAmount = when (evaluated) {
            is MathEvaluationResult.Success -> evaluated.value
            else -> 0.0
        }
        if (principalAmount <= 0.0) {
            _draft.update { it.copy(errorMessage = "Enter a valid amount greater than 0") }
            return
        }

        _draft.update { it.copy(isSaving = true, errorMessage = null) }
        viewModelScope.launch {
            val clampedRepaid = draft.repaidAmount.coerceAtMost(principalAmount)
            val entity = DebtLoanEntity(
                id = debtId ?: 0L,
                direction = draft.direction,
                personName = trimmedName,
                principalAmount = principalAmount,
                repaidAmount = clampedRepaid,
                accountId = state.selectedAccount?.id,
                createdAt = draft.dateTimeMillis,
                dueDate = draft.dueDateMillis,
                note = draft.note.trim().takeIf { it.isNotEmpty() },
                isSettled = clampedRepaid >= (principalAmount - 0.005)
            )

            if (debtId != null) {
                moneyRepository.updateDebt(entity)
            } else {
                moneyRepository.saveDebtWithOptionalTransaction(
                    debt = entity,
                    createAccountTransaction = state.selectedAccount != null
                )
            }
            _draft.update { it.copy(isSaving = false) }
            onSuccess()
        }
    }

    fun deleteDebt(onSuccess: () -> Unit) {
        val targetId = debtId ?: return
        if (_draft.value.isSaving) return
        _draft.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            moneyRepository.deleteDebtById(targetId)
            _draft.update { it.copy(isSaving = false) }
            onSuccess()
        }
    }

    companion object {
        fun provideFactory(
            debtId: Long?,
            moneyRepository: MoneyRepository,
            preferencesRepository: com.personalvault.data.preferences.AppPreferencesRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return EditDebtViewModel(
                    debtId = debtId,
                    moneyRepository = moneyRepository,
                    preferencesRepository = preferencesRepository
                ) as T
            }
        }
    }
}

