package com.personalvault.ui.screens.money.account

import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.personalvault.data.local.entity.AccountEntity
import com.personalvault.data.local.model.AccountSubtype
import com.personalvault.data.repository.MoneyRepository
import com.personalvault.domain.engine.CalculatorExpressionEvaluator
import com.personalvault.domain.engine.MathEvaluationResult
import com.personalvault.ui.theme.FocusEmerald
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

data class CurrencyOption(
    val code: String,
    val name: String,
    val flagEmoji: String,
    val symbol: String
)

val SUPPORTED_CURRENCIES = listOf(
    CurrencyOption("INR", "Indian Rupee", "🇮🇳", "₹"),
    CurrencyOption("USD", "US Dollar", "🇺🇸", "$"),
    CurrencyOption("EUR", "Euro", "🇪🇺", "€"),
    CurrencyOption("GBP", "British Pound", "🇬🇧", "£"),
    CurrencyOption("JPY", "Japanese Yen", "🇯🇵", "¥"),
    CurrencyOption("AUD", "Australian Dollar", "🇦🇺", "A$"),
    CurrencyOption("CAD", "Canadian Dollar", "🇨🇦", "C$"),
    CurrencyOption("SGD", "Singapore Dollar", "🇸🇬", "S$"),
    CurrencyOption("AED", "UAE Dirham", "🇦🇪", "د.إ")
)

data class EditAccountUiState(
    val isEditMode: Boolean = false,
    val isLoaded: Boolean = false,
    val isSaving: Boolean = false,
    val name: String = "",
    val subtype: AccountSubtype = AccountSubtype.SAVINGS_ACCOUNT,
    val currency: String = "INR",
    val colorArgb: Int = FocusEmerald.toArgb(),
    val iconKey: String = "BankBuilding",
    val initialBalanceInput: String = "0",
    val balanceError: String? = null,
    val openedAtMillis: Long = System.currentTimeMillis(),
    val isIncludedInTotal: Boolean = true,
    val isDefault: Boolean = false,
    val note: String = "",
    val existingDisplayOrder: Int = 0
)

class EditAccountViewModel(
    private val accountId: Long?,
    private val moneyRepository: MoneyRepository,
    preferencesRepository: com.personalvault.data.preferences.AppPreferencesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        EditAccountUiState(
            isEditMode = accountId != null,
            isLoaded = accountId == null,
            currency = preferencesRepository.preferences.value.currencyCode
        )
    )
    val uiState: StateFlow<EditAccountUiState> = _uiState.asStateFlow()

    init {
        if (accountId != null) {
            viewModelScope.launch {
                val account = moneyRepository.getAccountById(accountId)
                if (account != null) {
                    val subtype = AccountSubtype.fromLabelOrType(account.subtypeLabel, account.type)
                    val formattedBalance = if (account.initialBalance == kotlin.math.round(account.initialBalance)) {
                        account.initialBalance.toLong().toString()
                    } else {
                        String.format(Locale.ENGLISH, "%.2f", account.initialBalance)
                    }
                    _uiState.value = EditAccountUiState(
                        isEditMode = true,
                        isLoaded = true,
                        name = account.name,
                        subtype = subtype,
                        currency = account.currency,
                        colorArgb = account.colorArgb,
                        iconKey = account.iconKey,
                        initialBalanceInput = formattedBalance,
                        openedAtMillis = if (account.openedAt > 0L) account.openedAt else System.currentTimeMillis(),
                        isIncludedInTotal = account.isIncludedInTotal,
                        isDefault = account.isFavorite,
                        note = account.note.orEmpty(),
                        existingDisplayOrder = account.displayOrder
                    )
                } else {
                    _uiState.update { it.copy(isLoaded = true) }
                }
            }
        }
    }

    fun onNameChange(value: String) {
        _uiState.update { it.copy(name = value) }
    }

    fun onSubtypeSelect(subtype: AccountSubtype) {
        _uiState.update { state ->
            state.copy(
                subtype = subtype,
                iconKey = if (state.isEditMode) state.iconKey else subtype.defaultIconKey
            )
        }
    }

    fun onCurrencySelect(currencyCode: String) {
        _uiState.update { it.copy(currency = currencyCode) }
    }

    fun onColorChange(colorArgb: Int) {
        _uiState.update { it.copy(colorArgb = colorArgb) }
    }

    fun onIconSelect(iconKey: String) {
        _uiState.update { it.copy(iconKey = iconKey) }
    }

    fun onInitialBalanceChange(value: String) {
        _uiState.update { it.copy(initialBalanceInput = value, balanceError = null) }
    }

    fun evaluateBalanceExpression() {
        val raw = _uiState.value.initialBalanceInput.trim()
        when (val result = CalculatorExpressionEvaluator.evaluate(raw)) {
            is MathEvaluationResult.Success -> {
                val evaluated = result.value
                val formatted = if (evaluated == kotlin.math.round(evaluated)) {
                    evaluated.toLong().toString()
                } else {
                    String.format(Locale.ENGLISH, "%.2f", evaluated)
                }
                _uiState.update { it.copy(initialBalanceInput = formatted, balanceError = null) }
            }
            MathEvaluationResult.DivisionByZero -> {
                _uiState.update { it.copy(balanceError = "Cannot divide by zero") }
            }
            MathEvaluationResult.InvalidExpression -> {
                _uiState.update { it.copy(balanceError = "Enter a valid number or expression") }
            }
        }
    }

    fun onOpeningDateSelect(epochMillis: Long) {
        _uiState.update { it.copy(openedAtMillis = epochMillis) }
    }

    fun onIncludedInTotalChange(included: Boolean) {
        _uiState.update { it.copy(isIncludedInTotal = included) }
    }

    fun onDefaultChange(isDefault: Boolean) {
        _uiState.update { it.copy(isDefault = isDefault) }
    }

    fun onNoteChange(note: String) {
        _uiState.update { it.copy(note = note) }
    }

    fun saveAccount(onSaved: () -> Unit) {
        val state = _uiState.value
        val trimmedName = state.name.trim()
        if (trimmedName.isEmpty() || state.isSaving) return

        val parsedBalance = when (val result = CalculatorExpressionEvaluator.evaluate(state.initialBalanceInput.trim())) {
            is MathEvaluationResult.Success -> result.value
            MathEvaluationResult.DivisionByZero -> {
                _uiState.update { it.copy(balanceError = "Cannot divide by zero") }
                return
            }
            MathEvaluationResult.InvalidExpression -> {
                _uiState.update { it.copy(balanceError = "Enter a valid number or expression") }
                return
            }
        }

        _uiState.update { it.copy(isSaving = true, balanceError = null) }

        viewModelScope.launch {
            val allAccounts = moneyRepository.getAllAccountsStream().first()
            val displayOrder = if (state.isEditMode) {
                state.existingDisplayOrder
            } else {
                (allAccounts.maxOfOrNull { it.displayOrder } ?: -1) + 1
            }

            val entity = AccountEntity(
                id = accountId ?: 0L,
                name = trimmedName,
                type = state.subtype.accountType,
                currency = state.currency,
                initialBalance = parsedBalance,
                isIncludedInTotal = state.isIncludedInTotal,
                isFavorite = state.isDefault,
                iconKey = state.iconKey,
                colorArgb = state.colorArgb,
                displayOrder = displayOrder,
                openedAt = state.openedAtMillis,
                note = state.note.trim().takeIf { it.isNotEmpty() },
                subtypeLabel = state.subtype.label
            )

            val savedId = if (accountId != null) {
                moneyRepository.updateAccount(entity)
                accountId
            } else {
                moneyRepository.insertAccount(entity)
            }

            if (state.isDefault) {
                moneyRepository.setDefaultAccount(savedId)
            }

            _uiState.update { it.copy(isSaving = false) }
            onSaved()
        }
    }

    companion object {
        fun provideFactory(
            accountId: Long?,
            moneyRepository: MoneyRepository,
            preferencesRepository: com.personalvault.data.preferences.AppPreferencesRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return EditAccountViewModel(accountId, moneyRepository, preferencesRepository) as T
            }
        }
    }
}
