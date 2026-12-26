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
import com.personalvault.data.repository.MoneyRepository
import com.personalvault.domain.engine.BudgetStatus
import com.personalvault.domain.engine.MoneyCalculationEngine
import com.personalvault.domain.engine.SmartBudgetSuggestion
import com.personalvault.ui.screens.money.MoneyFormatter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

data class BudgetCardUiModel(
    val id: Long,
    val name: String,
    val subtitle: String,
    val iconName: String,
    val iconColorHex: Long,
    val isAllExpenses: Boolean,
    val status: BudgetStatus,
    val spentFormatted: String,
    val limitFormatted: String,
    val remainingLabel: String,
    val percentageUsed: Int,
    val progressFraction: Float,
    val isOverBudget: Boolean,
    val rolloverBadgeText: String?
)

data class BudgetsUiState(
    val selectedTab: BudgetStatus = BudgetStatus.ACTIVE,
    val primaryCurrency: String = "INR",
    val smartSuggestion: SmartBudgetSuggestion? = null,
    val smartSuggestionFormatted: String? = null,
    val activeBudgets: List<BudgetCardUiModel> = emptyList(),
    val upcomingBudgets: List<BudgetCardUiModel> = emptyList(),
    val endedBudgets: List<BudgetCardUiModel> = emptyList(),
    val pendingDeleteBudget: BudgetCardUiModel? = null
) {
    val displayedBudgets: List<BudgetCardUiModel>
        get() = when (selectedTab) {
            BudgetStatus.ACTIVE -> activeBudgets
            BudgetStatus.UPCOMING -> upcomingBudgets
            BudgetStatus.ENDED -> endedBudgets
        }
}

private data class BudgetsControlsState(
    val selectedTab: BudgetStatus = BudgetStatus.ACTIVE,
    val pendingDeleteBudget: BudgetCardUiModel? = null
)

class BudgetsViewModel(
    private val moneyRepository: MoneyRepository,
    private val preferencesRepository: com.personalvault.data.preferences.AppPreferencesRepository
) : ViewModel() {

    private val zoneId: ZoneId = ZoneId.systemDefault()
    private val shortDateFormatter = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)

    private val _controls = MutableStateFlow(BudgetsControlsState())

    val uiState: StateFlow<BudgetsUiState> = combine(
        moneyRepository.getAllBudgetsStream(),
        moneyRepository.getAllTransactionsStream(),
        moneyRepository.getCategoriesStream(),
        moneyRepository.getAllAccountsStream(),
        combine(_controls, preferencesRepository.preferences) { controls, prefs -> controls to prefs }
    ) { budgets, transactions, categories, accounts, (controls, prefs) ->
        buildUiState(
            budgets = budgets,
            transactions = transactions,
            categories = categories,
            accounts = accounts,
            controls = controls,
            fallbackCurrency = prefs.currencyCode
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = BudgetsUiState()
    )

    fun onSelectTab(tab: BudgetStatus) {
        _controls.update { it.copy(selectedTab = tab) }
    }

    fun onRequestDelete(card: BudgetCardUiModel) {
        _controls.update { it.copy(pendingDeleteBudget = card) }
    }

    fun onDismissDelete() {
        _controls.update { it.copy(pendingDeleteBudget = null) }
    }

    fun onConfirmDelete() {
        val target = _controls.value.pendingDeleteBudget ?: return
        _controls.update { it.copy(pendingDeleteBudget = null) }
        viewModelScope.launch {
            moneyRepository.deleteBudgetById(target.id)
        }
    }

    private fun buildUiState(
        budgets: List<BudgetEntity>,
        transactions: List<TransactionEntity>,
        categories: List<CategoryEntity>,
        accounts: List<AccountEntity>,
        controls: BudgetsControlsState,
        fallbackCurrency: String
    ): BudgetsUiState {
        val today = LocalDate.now(zoneId)
        val currency = accounts.firstOrNull { it.isIncludedInTotal }?.currency
            ?: accounts.firstOrNull()?.currency
            ?: fallbackCurrency
        val categoryMap = categories.associateBy { it.id }

        val suggestion = MoneyCalculationEngine.findBiggestUnbudgetedCategorySuggestion(
            budgets = budgets,
            categories = categories,
            transactions = transactions,
            referenceDate = today,
            zoneId = zoneId
        )

        val cards = budgets.map { budget ->
            val progress = MoneyCalculationEngine.calculateBudgetProgress(
                budget = budget,
                transactions = transactions,
                referenceDate = today,
                zoneId = zoneId
            )

            val firstCat = budget.categoryIds.firstOrNull()?.let { categoryMap[it] }
            val iconName = when (budget.scope) {
                BudgetScope.ALL_EXPENSES -> "Wallet"
                BudgetScope.ONE_CATEGORY -> firstCat?.iconName ?: "Other"
                BudgetScope.SEVERAL_CATEGORIES -> firstCat?.iconName ?: "Other"
            }
            val iconColorHex = when (budget.scope) {
                BudgetScope.ALL_EXPENSES -> 0xFF32D7C0L
                else -> firstCat?.colorHex ?: 0xFF32D7C0L
            }

            val cadenceLabel = when (budget.cadence) {
                BudgetCadence.WEEKLY -> "Weekly"
                BudgetCadence.MONTHLY -> "Monthly"
                BudgetCadence.YEARLY -> "Yearly"
            }
            val cycleStr = "${progress.cycleStartDate.format(shortDateFormatter)} – ${progress.cycleEndDate.format(shortDateFormatter)}"
            val scopeNote = when (budget.scope) {
                BudgetScope.ONE_CATEGORY -> firstCat?.name ?: "1 category"
                BudgetScope.SEVERAL_CATEGORIES -> "${budget.categoryIds.size} categories"
                BudgetScope.ALL_EXPENSES -> "All expenses"
            }
            val subtitle = "$cadenceLabel · $cycleStr · $scopeNote"

            val remainingFormatted = if (progress.remainingAmount >= 0.0) {
                "${MoneyFormatter.formatCurrency(progress.remainingAmount, currency)} left"
            } else {
                "${MoneyFormatter.formatCurrency(abs(progress.remainingAmount), currency)} over"
            }

            val rolloverBadge = if (budget.rolloverEnabled) {
                when {
                    progress.rolloverCarryOver > 0.5 ->
                        "Rollover · +${MoneyFormatter.formatCurrency(progress.rolloverCarryOver, currency)} carried in"
                    progress.rolloverCarryOver < -0.5 ->
                        "Rollover · −${MoneyFormatter.formatCurrency(abs(progress.rolloverCarryOver), currency)} overspent prior"
                    else -> "Rollover enabled"
                }
            } else {
                null
            }

            BudgetCardUiModel(
                id = budget.id,
                name = budget.name,
                subtitle = subtitle,
                iconName = iconName,
                iconColorHex = iconColorHex,
                isAllExpenses = budget.scope == BudgetScope.ALL_EXPENSES,
                status = progress.status,
                spentFormatted = MoneyFormatter.formatCurrency(progress.spentAmount, currency),
                limitFormatted = MoneyFormatter.formatCurrency(progress.effectiveLimit, currency),
                remainingLabel = remainingFormatted,
                percentageUsed = progress.percentageUsed,
                progressFraction = progress.progressFraction,
                isOverBudget = progress.isOverBudget,
                rolloverBadgeText = rolloverBadge
            )
        }

        return BudgetsUiState(
            selectedTab = controls.selectedTab,
            primaryCurrency = currency,
            smartSuggestion = suggestion,
            smartSuggestionFormatted = suggestion?.let {
                MoneyFormatter.formatCurrency(it.monthlyAverage, currency)
            },
            activeBudgets = cards.filter { it.status == BudgetStatus.ACTIVE },
            upcomingBudgets = cards.filter { it.status == BudgetStatus.UPCOMING },
            endedBudgets = cards.filter { it.status == BudgetStatus.ENDED },
            pendingDeleteBudget = controls.pendingDeleteBudget
        )
    }

    companion object {
        fun provideFactory(
            moneyRepository: MoneyRepository,
            preferencesRepository: com.personalvault.data.preferences.AppPreferencesRepository
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return BudgetsViewModel(moneyRepository, preferencesRepository) as T
                }
            }
    }
}

