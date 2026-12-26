package com.personalvault.ui.screens.money.transactions

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.personalvault.data.local.entity.AccountEntity
import com.personalvault.data.local.entity.CategoryEntity
import com.personalvault.data.local.entity.TransactionEntity
import com.personalvault.data.local.model.TransactionStatus
import com.personalvault.data.local.model.TransactionType
import com.personalvault.data.repository.MoneyRepository
import com.personalvault.domain.engine.StatisticsCalculationEngine
import com.personalvault.ui.screens.money.MoneyFormatter
import com.personalvault.ui.screens.money.components.PeriodFilter
import com.personalvault.ui.screens.money.components.resolvePeriodBounds
import com.personalvault.util.RecurringExpenseScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

enum class TransactionsHubTab(val label: String) {
    TRANSACTIONS("Transactions"),
    STATISTICS("Statistics")
}

enum class LedgerTypeChip(val label: String) {
    EXPENSES("Expenses"),
    INCOME("Income"),
    TRANSFERS("Transfers"),
    RECEIPTS("Receipts")
}

enum class ChangesDirectionFilter {
    ALL,
    SPENT_LESS,
    SPENT_MORE
}

data class StatisticsUiState(
    val primaryCurrency: String = "INR",
    val periodLabel: String = "",
    val hasAnySettledActivity: Boolean = false,
    val netSummary: StatisticsCalculationEngine.NetSavingsSummary =
        StatisticsCalculationEngine.NetSavingsSummary(
            netAmount = 0.0,
            totalIncome = 0.0,
            totalExpense = 0.0,
            incomeCount = 0,
            expenseCount = 0,
            savingsRatePercent = 0,
            vsPriorPercent = null,
            vsPriorLabel = null,
            sparklineValues = emptyList(),
            largestExpenseCategoryName = null,
            largestExpenseCategorySharePercent = 0
        ),
    val cashFlow: StatisticsCalculationEngine.CashFlowAnalytics =
        StatisticsCalculationEngine.CashFlowAnalytics(
            buckets = emptyList(),
            axisLabels = emptyList(),
            dailyAverageSpend = 0.0,
            highestSpendAmount = 0.0,
            highestSpendDate = null,
            highestSpendSharePercent = 0,
            incomeDaysCount = 0
        ),
    val incomeToSpending: StatisticsCalculationEngine.IncomeToSpendingFlow =
        StatisticsCalculationEngine.IncomeToSpendingFlow(
            totalIncome = 0.0,
            totalExpense = 0.0,
            savedAmount = 0.0,
            deficitAmount = 0.0,
            incomeSources = emptyList(),
            expenseDestinations = emptyList()
        ),
    val whereItWentMode: TransactionType = TransactionType.EXPENSE,
    val categoryBreakdown: StatisticsCalculationEngine.CategoryBreakdownResult =
        StatisticsCalculationEngine.CategoryBreakdownResult(
            mode = TransactionType.EXPENSE,
            totalAmount = 0.0,
            categoryCount = 0,
            slices = emptyList()
        ),
    val spendingRhythm: StatisticsCalculationEngine.SpendingRhythmResult =
        StatisticsCalculationEngine.SpendingRhythmResult(
            monthYearLabel = "",
            cells = emptyList(),
            noSpendDays = 0,
            maxDailySpend = 0.0
        ),
    val timePatterns: StatisticsCalculationEngine.TimeSpendingPatternsResult =
        StatisticsCalculationEngine.TimeSpendingPatternsResult(
            weekdayAverages = emptyList(),
            peakWeekday = null,
            timeOfDaySlices = emptyList(),
            peakTimeBucket = null
        ),
    val periodChanges: StatisticsCalculationEngine.PeriodChangesResult =
        StatisticsCalculationEngine.PeriodChangesResult(
            hasComparison = false,
            priorLabel = "",
            totalCurrentSpend = 0.0,
            totalPriorSpend = 0.0,
            totalDeltaAmount = 0.0,
            totalDeltaPercent = null,
            deltas = emptyList(),
            newCategoryNames = emptyList(),
            topMoverName = null
        ),
    val changesDirectionFilter: ChangesDirectionFilter = ChangesDirectionFilter.ALL,
    val expensePatterns: StatisticsCalculationEngine.ExpensePatternsResult =
        StatisticsCalculationEngine.ExpensePatternsResult(
            expenseCount = 0,
            averageEntry = 0.0,
            smallExpenseThreshold = 500.0,
            smallExpenseCount = 0,
            smallExpenseTotal = 0.0,
            smallExpensePercentOfSpend = 0,
            mostFrequent = null,
            largestExpenses = emptyList()
        ),
    val accountFlows: StatisticsCalculationEngine.AccountFlowsResult =
        StatisticsCalculationEngine.AccountFlowsResult(
            accounts = emptyList(),
            transferCount = 0,
            totalTransferred = 0.0
        ),
    val isReportSheetOpen: Boolean = false
)

data class DailyActivitySlot(
    val fraction: Float,
    val isToday: Boolean,
    val hasActivity: Boolean
)

data class DailySparklineUiState(
    val slots: List<DailyActivitySlot> = emptyList(),
    val startLabel: String = "",
    val midLabel: String = "",
    val endLabel: String = ""
)

data class LedgerTransactionRowUiModel(
    val id: Long,
    val type: TransactionType,
    val accountId: Long,
    val title: String,
    val subtitle: String,
    val iconName: String,
    val iconColorHex: Long,
    val isTransferIcon: Boolean,
    val amountFormatted: String,
    val isPendingOrScheduled: Boolean
)

data class LedgerDateGroupUiModel(
    val date: LocalDate,
    val dateHeaderLabel: String,
    val summaryRightLabel: String,
    val transactions: List<LedgerTransactionRowUiModel>
)

data class TransactionsHubUiState(
    val activeTab: TransactionsHubTab = TransactionsHubTab.TRANSACTIONS,
    val selectedPeriod: PeriodFilter = PeriodFilter.THIS_MONTH,
    val periodOffset: Int = 0,
    val periodLabel: String = "",
    val canNavigateBack: Boolean = true,
    val canNavigateForward: Boolean = false,
    val isSearchActive: Boolean = false,
    val searchQuery: String = "",
    val selectedTypeChips: Set<LedgerTypeChip> = emptySet(),
    val selectedAccountIds: Set<Long> = emptySet(),
    val selectedCategoryIds: Set<Long> = emptySet(),
    val hasActiveSheetFilters: Boolean = false,
    val isFilterSheetOpen: Boolean = false,
    val accounts: List<AccountEntity> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val summaryStripText: String = "In ₹0 · Out ₹0 · 0 entries",
    val sparkline: DailySparklineUiState = DailySparklineUiState(),
    val dateGroups: List<LedgerDateGroupUiModel> = emptyList(),
    val hasAnyFilterActive: Boolean = false,
    val selectedDateFilter: LocalDate? = null,
    val includeUncategorizedFilter: Boolean = false,
    val pendingDeleteTransaction: LedgerTransactionRowUiModel? = null,
    val statistics: StatisticsUiState = StatisticsUiState()
)

private data class HubControlsState(
    val activeTab: TransactionsHubTab,
    val selectedPeriod: PeriodFilter,
    val periodOffset: Int,
    val isSearchActive: Boolean = false,
    val searchQuery: String = "",
    val selectedTypeChips: Set<LedgerTypeChip> = emptySet(),
    val selectedAccountIds: Set<Long> = emptySet(),
    val selectedCategoryIds: Set<Long> = emptySet(),
    val selectedDateFilter: LocalDate? = null,
    val includeUncategorizedFilter: Boolean = false,
    val isFilterSheetOpen: Boolean = false,
    val pendingDeleteTransaction: LedgerTransactionRowUiModel? = null,
    val whereItWentMode: TransactionType = TransactionType.EXPENSE,
    val changesDirectionFilter: ChangesDirectionFilter = ChangesDirectionFilter.ALL,
    val isReportSheetOpen: Boolean = false
)

class TransactionsHubViewModel(
    private val moneyRepository: MoneyRepository,
    private val preferencesRepository: com.personalvault.data.preferences.AppPreferencesRepository,
    initialTab: TransactionsHubTab = TransactionsHubTab.TRANSACTIONS,
    initialMonthOffset: Int = 0
) : ViewModel() {

    private val zoneId: ZoneId = ZoneId.systemDefault()
    private val dayHeaderFormatter = DateTimeFormatter.ofPattern("EEE d MMM", Locale.ENGLISH)
    private val dayHeaderYearFormatter = DateTimeFormatter.ofPattern("EEE d MMM yyyy", Locale.ENGLISH)
    private val shortDateFormatter = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)

    private val _controls = MutableStateFlow(
        HubControlsState(
            activeTab = initialTab,
            selectedPeriod = PeriodFilter.THIS_MONTH,
            periodOffset = initialMonthOffset.coerceAtMost(0)
        )
    )

    val uiState: StateFlow<TransactionsHubUiState> = combine(
        moneyRepository.getAllAccountsStream(),
        moneyRepository.getAllTransactionsStream(),
        moneyRepository.getCategoriesStream(),
        combine(_controls, preferencesRepository.preferences) { controls, prefs -> controls to prefs }
    ) { accounts, transactions, categories, (controls, _) ->
        buildUiState(
            accounts = accounts,
            allTransactions = transactions,
            categories = categories,
            controls = controls
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = buildInitialState(initialTab, initialMonthOffset.coerceAtMost(0))
    )

    fun onSelectTab(tab: TransactionsHubTab) {
        _controls.update { it.copy(activeTab = tab) }
    }

    fun onSelectPeriod(period: PeriodFilter) {
        _controls.update {
            it.copy(
                selectedPeriod = period,
                periodOffset = 0,
                selectedDateFilter = null
            )
        }
    }

    fun onPreviousPeriod() {
        _controls.update { state ->
            if (state.selectedPeriod == PeriodFilter.ALL_TIME) state
            else state.copy(periodOffset = state.periodOffset - 1, selectedDateFilter = null)
        }
    }

    fun onNextPeriod() {
        _controls.update { state ->
            if (state.selectedPeriod == PeriodFilter.ALL_TIME || state.periodOffset >= 0) state
            else state.copy(periodOffset = state.periodOffset + 1, selectedDateFilter = null)
        }
    }

    fun onToggleSearch() {
        _controls.update { state ->
            val nextActive = !state.isSearchActive
            state.copy(
                isSearchActive = nextActive,
                searchQuery = if (nextActive) state.searchQuery else ""
            )
        }
    }

    fun onSearchQueryChange(query: String) {
        _controls.update { it.copy(searchQuery = query) }
    }

    fun onToggleTypeChip(chip: LedgerTypeChip) {
        _controls.update { state ->
            val next = if (chip in state.selectedTypeChips) {
                state.selectedTypeChips - chip
            } else {
                state.selectedTypeChips + chip
            }
            state.copy(selectedTypeChips = next)
        }
    }

    fun onOpenFilterSheet() {
        _controls.update { it.copy(isFilterSheetOpen = true) }
    }

    fun onDismissFilterSheet() {
        _controls.update { it.copy(isFilterSheetOpen = false) }
    }

    fun onToggleAccountFilter(accountId: Long) {
        _controls.update { state ->
            val next = if (accountId in state.selectedAccountIds) {
                state.selectedAccountIds - accountId
            } else {
                state.selectedAccountIds + accountId
            }
            state.copy(selectedAccountIds = next)
        }
    }

    fun onToggleCategoryFilter(categoryId: Long) {
        _controls.update { state ->
            val next = if (categoryId in state.selectedCategoryIds) {
                state.selectedCategoryIds - categoryId
            } else {
                state.selectedCategoryIds + categoryId
            }
            state.copy(
                selectedCategoryIds = next,
                includeUncategorizedFilter = false
            )
        }
    }

    fun onClearAllFilters() {
        _controls.update {
            it.copy(
                searchQuery = "",
                selectedTypeChips = emptySet(),
                selectedAccountIds = emptySet(),
                selectedCategoryIds = emptySet(),
                selectedDateFilter = null,
                includeUncategorizedFilter = false
            )
        }
    }

    fun onClearDateFilter() {
        _controls.update { it.copy(selectedDateFilter = null) }
    }

    fun onToggleWhereItWentMode(mode: TransactionType) {
        val targetMode = if (mode == TransactionType.INCOME) TransactionType.INCOME else TransactionType.EXPENSE
        _controls.update { it.copy(whereItWentMode = targetMode) }
    }

    fun onToggleChangesDirection(direction: ChangesDirectionFilter) {
        _controls.update { state ->
            val next = if (state.changesDirectionFilter == direction) {
                ChangesDirectionFilter.ALL
            } else {
                direction
            }
            state.copy(changesDirectionFilter = next)
        }
    }

    fun onOpenReportSheet() {
        _controls.update { it.copy(isReportSheetOpen = true) }
    }

    fun onDismissReportSheet() {
        _controls.update { it.copy(isReportSheetOpen = false) }
    }

    fun onDrillDownCategory(categoryId: Long?, mode: TransactionType) {
        _controls.update { state ->
            val chip = if (mode == TransactionType.INCOME) LedgerTypeChip.INCOME else LedgerTypeChip.EXPENSES
            if (categoryId == null) {
                state.copy(
                    activeTab = TransactionsHubTab.TRANSACTIONS,
                    selectedTypeChips = setOf(chip),
                    selectedCategoryIds = emptySet(),
                    includeUncategorizedFilter = true,
                    selectedDateFilter = null
                )
            } else {
                state.copy(
                    activeTab = TransactionsHubTab.TRANSACTIONS,
                    selectedTypeChips = setOf(chip),
                    selectedCategoryIds = setOf(categoryId),
                    includeUncategorizedFilter = false,
                    selectedDateFilter = null
                )
            }
        }
    }

    fun onDrillDownDate(date: LocalDate) {
        _controls.update { state ->
            state.copy(
                activeTab = TransactionsHubTab.TRANSACTIONS,
                selectedTypeChips = setOf(LedgerTypeChip.EXPENSES),
                selectedDateFilter = date,
                includeUncategorizedFilter = false
            )
        }
    }

    fun onRequestDeleteTransaction(row: LedgerTransactionRowUiModel) {
        _controls.update { it.copy(pendingDeleteTransaction = row) }
    }

    fun onDismissDeleteDialog() {
        _controls.update { it.copy(pendingDeleteTransaction = null) }
    }

    fun onConfirmDeleteTransaction(context: Context? = null) {
        val target = _controls.value.pendingDeleteTransaction ?: return
        _controls.update { it.copy(pendingDeleteTransaction = null) }
        viewModelScope.launch {
            moneyRepository.deleteTransactionById(target.id)
            if (context != null) {
                RecurringExpenseScheduler.cancelTrigger(context, target.id)
            }
        }
    }

    private fun buildInitialState(
        tab: TransactionsHubTab,
        offset: Int
    ): TransactionsHubUiState {
        val bounds = resolvePeriodBounds(
            period = PeriodFilter.THIS_MONTH,
            offset = offset,
            referenceDate = LocalDate.now(zoneId),
            zoneId = zoneId,
            firstDayOfWeek = preferencesRepository.preferences.value.firstDayOfWeek
        )
        return TransactionsHubUiState(
            activeTab = tab,
            periodOffset = offset,
            periodLabel = bounds.displayLabel,
            canNavigateBack = bounds.canNavigateBack,
            canNavigateForward = bounds.canNavigateForward
        )
    }

    private fun buildUiState(
        accounts: List<AccountEntity>,
        allTransactions: List<TransactionEntity>,
        categories: List<CategoryEntity>,
        controls: HubControlsState
    ): TransactionsHubUiState {
        val today = LocalDate.now(zoneId)
        val accountMap = accounts.associateBy { it.id }
        val categoryMap = categories.associateBy { it.id }

        val earliestEpoch = allTransactions
            .filter { it.status == TransactionStatus.SETTLED }
            .minOfOrNull { it.timestamp }

        val bounds = resolvePeriodBounds(
            period = controls.selectedPeriod,
            offset = controls.periodOffset,
            earliestTransactionEpoch = earliestEpoch,
            referenceDate = today,
            zoneId = zoneId,
            firstDayOfWeek = preferencesRepository.preferences.value.firstDayOfWeek
        )

        val scopedAccounts = when {
            controls.selectedAccountIds.isNotEmpty() -> accounts.filter { it.id in controls.selectedAccountIds }
            accounts.any { it.isIncludedInTotal } -> accounts.filter { it.isIncludedInTotal }
            else -> accounts
        }
        val scopedAccountIds = scopedAccounts.map { it.id }.toSet()

        val primaryCurrency = scopedAccounts.firstOrNull()?.currency
            ?: accounts.firstOrNull { it.isIncludedInTotal }?.currency
            ?: accounts.firstOrNull()?.currency
            ?: preferencesRepository.preferences.value.currencyCode

        val periodTransactions = allTransactions.filter {
            it.timestamp in bounds.fullRange.startEpoch..bounds.fullRange.endEpoch
        }

        val typeChipFilterTypes = buildSet {
            if (LedgerTypeChip.EXPENSES in controls.selectedTypeChips) add(TransactionType.EXPENSE)
            if (LedgerTypeChip.INCOME in controls.selectedTypeChips) add(TransactionType.INCOME)
            if (LedgerTypeChip.TRANSFERS in controls.selectedTypeChips) add(TransactionType.TRANSFER)
        }
        val requireReceipt = LedgerTypeChip.RECEIPTS in controls.selectedTypeChips
        val normalizedQuery = controls.searchQuery.trim().lowercase(Locale.ENGLISH)

        val filteredTransactions = periodTransactions.filter { tx ->
            if (scopedAccountIds.isNotEmpty()) {
                val matchesScope = tx.accountId in scopedAccountIds ||
                    (tx.toAccountId != null && tx.toAccountId in scopedAccountIds)
                if (!matchesScope) return@filter false
            }
            if (typeChipFilterTypes.isNotEmpty() && tx.type !in typeChipFilterTypes) {
                return@filter false
            }
            if (requireReceipt && tx.receiptUri.isNullOrBlank()) {
                return@filter false
            }
            if (controls.selectedAccountIds.isNotEmpty()) {
                val matchesAccount = tx.accountId in controls.selectedAccountIds ||
                    (tx.toAccountId != null && tx.toAccountId in controls.selectedAccountIds)
                if (!matchesAccount) return@filter false
            }
            if (controls.includeUncategorizedFilter) {
                if (tx.categoryId != null) return@filter false
            } else if (controls.selectedCategoryIds.isNotEmpty()) {
                if (tx.categoryId == null || tx.categoryId !in controls.selectedCategoryIds) {
                    return@filter false
                }
            }
            if (controls.selectedDateFilter != null) {
                val txDate = Instant.ofEpochMilli(tx.timestamp).atZone(zoneId).toLocalDate()
                if (txDate != controls.selectedDateFilter) return@filter false
            }
            if (normalizedQuery.isNotEmpty()) {
                val srcName = accountMap[tx.accountId]?.name.orEmpty()
                val dstName = tx.toAccountId?.let { accountMap[it]?.name }.orEmpty()
                val catName = tx.categoryId?.let { categoryMap[it]?.name }.orEmpty()
                val matchesText = tx.name.orEmpty().contains(normalizedQuery, ignoreCase = true) ||
                    tx.note.orEmpty().contains(normalizedQuery, ignoreCase = true) ||
                    srcName.contains(normalizedQuery, ignoreCase = true) ||
                    dstName.contains(normalizedQuery, ignoreCase = true) ||
                    catName.contains(normalizedQuery, ignoreCase = true)
                if (!matchesText) return@filter false
            }
            true
        }

        val statistics = buildStatisticsUiState(
            accounts = accounts,
            scopedAccounts = scopedAccounts,
            scopedAccountIds = scopedAccountIds,
            categories = categories,
            allTransactions = allTransactions,
            bounds = bounds,
            earliestEpoch = earliestEpoch,
            today = today,
            controls = controls,
            normalizedQuery = normalizedQuery,
            primaryCurrency = primaryCurrency,
            accountMap = accountMap,
            categoryMap = categoryMap
        )

        val settledFiltered = filteredTransactions.filter { it.status == TransactionStatus.SETTLED }
        var totalIn = 0.0
        var totalOut = 0.0
        for (tx in settledFiltered) {
            val amt = safeAmount(tx.amount)
            when (tx.type) {
                TransactionType.INCOME -> totalIn += amt
                TransactionType.EXPENSE -> totalOut += amt
                TransactionType.TRANSFER -> Unit
            }
        }
        val entryCount = settledFiltered.size
        val entryWord = if (entryCount == 1) "entry" else "entries"
        val summaryStripText = "In ${MoneyFormatter.formatCurrency(totalIn, primaryCurrency)} · " +
            "Out ${MoneyFormatter.formatCurrency(totalOut, primaryCurrency)} · $entryCount $entryWord"

        val sparkline = buildDailySparkline(
            period = controls.selectedPeriod,
            startDate = bounds.startDate,
            endDate = bounds.endDate,
            settledTransactions = settledFiltered,
            today = today
        )

        val runningByDate = computeRunningBalancesByDate(
            scopedAccounts = scopedAccounts,
            scopedAccountIds = scopedAccountIds,
            allTransactions = allTransactions
        )

        val dateGroups = buildDateGroups(
            period = controls.selectedPeriod,
            today = today,
            filteredTransactions = filteredTransactions,
            runningByDate = runningByDate,
            scopedAccountIds = scopedAccountIds,
            accountMap = accountMap,
            categoryMap = categoryMap,
            fallbackCurrency = primaryCurrency
        )

        val hasSheetFilters = controls.selectedAccountIds.isNotEmpty() ||
            controls.selectedCategoryIds.isNotEmpty() ||
            controls.includeUncategorizedFilter
        val hasAnyFilter = hasSheetFilters ||
            controls.selectedTypeChips.isNotEmpty() ||
            controls.selectedDateFilter != null ||
            normalizedQuery.isNotEmpty()

        return TransactionsHubUiState(
            activeTab = controls.activeTab,
            selectedPeriod = controls.selectedPeriod,
            periodOffset = controls.periodOffset,
            periodLabel = bounds.displayLabel,
            canNavigateBack = bounds.canNavigateBack,
            canNavigateForward = bounds.canNavigateForward,
            isSearchActive = controls.isSearchActive,
            searchQuery = controls.searchQuery,
            selectedTypeChips = controls.selectedTypeChips,
            selectedAccountIds = controls.selectedAccountIds,
            selectedCategoryIds = controls.selectedCategoryIds,
            hasActiveSheetFilters = hasSheetFilters,
            isFilterSheetOpen = controls.isFilterSheetOpen,
            accounts = accounts,
            categories = categories,
            summaryStripText = summaryStripText,
            sparkline = sparkline,
            dateGroups = dateGroups,
            hasAnyFilterActive = hasAnyFilter,
            selectedDateFilter = controls.selectedDateFilter,
            includeUncategorizedFilter = controls.includeUncategorizedFilter,
            pendingDeleteTransaction = controls.pendingDeleteTransaction,
            statistics = statistics
        )
    }

    private fun buildStatisticsUiState(
        accounts: List<AccountEntity>,
        scopedAccounts: List<AccountEntity>,
        scopedAccountIds: Set<Long>,
        categories: List<CategoryEntity>,
        allTransactions: List<TransactionEntity>,
        bounds: com.personalvault.ui.screens.money.components.ResolvedPeriodBounds,
        earliestEpoch: Long?,
        today: LocalDate,
        controls: HubControlsState,
        normalizedQuery: String,
        primaryCurrency: String,
        accountMap: Map<Long, AccountEntity>,
        categoryMap: Map<Long, CategoryEntity>
    ): StatisticsUiState {
        fun matchesStatsScope(tx: TransactionEntity): Boolean {
            if (tx.status != TransactionStatus.SETTLED) return false
            val matchesAcct = if (tx.type == TransactionType.TRANSFER) {
                tx.accountId in scopedAccountIds || (tx.toAccountId != null && tx.toAccountId in scopedAccountIds)
            } else {
                tx.accountId in scopedAccountIds
            }
            if (!matchesAcct) return false
            if (controls.includeUncategorizedFilter) {
                if (tx.categoryId != null) return false
            } else if (controls.selectedCategoryIds.isNotEmpty()) {
                if (tx.categoryId == null || tx.categoryId !in controls.selectedCategoryIds) {
                    return false
                }
            }
            if (normalizedQuery.isNotEmpty()) {
                val srcName = accountMap[tx.accountId]?.name.orEmpty()
                val dstName = tx.toAccountId?.let { accountMap[it]?.name }.orEmpty()
                val catName = tx.categoryId?.let { categoryMap[it]?.name }.orEmpty()
                val matchesText = tx.name.orEmpty().contains(normalizedQuery, ignoreCase = true) ||
                    tx.note.orEmpty().contains(normalizedQuery, ignoreCase = true) ||
                    srcName.contains(normalizedQuery, ignoreCase = true) ||
                    dstName.contains(normalizedQuery, ignoreCase = true) ||
                    catName.contains(normalizedQuery, ignoreCase = true)
                if (!matchesText) return false
            }
            return true
        }

        val scopedAllSettled = allTransactions.filter(::matchesStatsScope)
        val currentStatsTx = scopedAllSettled.filter {
            it.timestamp in bounds.fullRange.startEpoch..bounds.fullRange.endEpoch
        }

        val priorBounds = if (controls.selectedPeriod != PeriodFilter.ALL_TIME) {
            resolvePeriodBounds(
                period = controls.selectedPeriod,
                offset = controls.periodOffset - 1,
                earliestTransactionEpoch = earliestEpoch,
                referenceDate = today,
                zoneId = zoneId,
                firstDayOfWeek = preferencesRepository.preferences.value.firstDayOfWeek
            )
        } else {
            null
        }
        val priorStatsTx = priorBounds?.let { pb ->
            scopedAllSettled.filter {
                it.timestamp in pb.fullRange.startEpoch..pb.fullRange.endEpoch
            }
        }

        val (priorShortLabel, priorFullLabel) = when (controls.selectedPeriod) {
            PeriodFilter.TODAY -> "yesterday" to "yesterday"
            PeriodFilter.THIS_WEEK -> "prior week" to "prior week"
            PeriodFilter.THIS_MONTH -> {
                val prevMonth = bounds.startDate.minusMonths(1)
                prevMonth.format(DateTimeFormatter.ofPattern("MMM", Locale.ENGLISH)) to
                    prevMonth.format(DateTimeFormatter.ofPattern("MMMM", Locale.ENGLISH))
            }
            PeriodFilter.THIS_YEAR -> {
                val prevYear = bounds.startDate.minusYears(1).year.toString()
                prevYear to prevYear
            }
            PeriodFilter.ALL_TIME -> "" to ""
        }

        val netSummary = StatisticsCalculationEngine.calculateNetAndSavingsSummary(
            currentTransactions = currentStatsTx,
            priorTransactions = priorStatsTx,
            priorShortLabel = priorShortLabel.takeIf { it.isNotEmpty() },
            categories = categories,
            startDate = bounds.startDate,
            endDate = bounds.endDate,
            zoneId = zoneId
        )

        val cashFlow = StatisticsCalculationEngine.calculateCashFlowAnalytics(
            transactions = currentStatsTx,
            startDate = bounds.startDate,
            endDate = bounds.endDate,
            zoneId = zoneId
        )

        val incomeToSpending = StatisticsCalculationEngine.calculateIncomeToSpendingFlow(
            transactions = currentStatsTx,
            categories = categories
        )

        val categoryBreakdown = StatisticsCalculationEngine.calculateCategoryBreakdown(
            transactions = currentStatsTx,
            categories = categories,
            mode = controls.whereItWentMode
        )

        val rhythmSourceTx = if (controls.selectedPeriod == PeriodFilter.TODAY ||
            controls.selectedPeriod == PeriodFilter.THIS_WEEK
        ) {
            scopedAllSettled
        } else {
            currentStatsTx
        }
        val spendingRhythm = StatisticsCalculationEngine.calculateSpendingRhythm(
            transactions = rhythmSourceTx,
            startDate = bounds.startDate,
            endDate = bounds.endDate,
            zoneId = zoneId
        )

        val timePatterns = StatisticsCalculationEngine.calculateTimeSpendingPatterns(
            transactions = currentStatsTx,
            startDate = bounds.startDate,
            endDate = bounds.endDate,
            zoneId = zoneId
        )

        val periodChanges = StatisticsCalculationEngine.calculatePeriodChanges(
            currentTransactions = currentStatsTx,
            priorTransactions = priorStatsTx,
            priorLabel = priorFullLabel,
            categories = categories
        )

        val expensePatterns = StatisticsCalculationEngine.calculateExpensePatterns(
            transactions = currentStatsTx,
            accounts = accounts,
            categories = categories,
            zoneId = zoneId
        )

        val accountFlows = StatisticsCalculationEngine.calculateAccountFlows(
            transactions = currentStatsTx,
            accounts = scopedAccounts
        )

        return StatisticsUiState(
            primaryCurrency = primaryCurrency,
            periodLabel = bounds.displayLabel,
            hasAnySettledActivity = currentStatsTx.isNotEmpty(),
            netSummary = netSummary,
            cashFlow = cashFlow,
            incomeToSpending = incomeToSpending,
            whereItWentMode = controls.whereItWentMode,
            categoryBreakdown = categoryBreakdown,
            spendingRhythm = spendingRhythm,
            timePatterns = timePatterns,
            periodChanges = periodChanges,
            changesDirectionFilter = controls.changesDirectionFilter,
            expensePatterns = expensePatterns,
            accountFlows = accountFlows,
            isReportSheetOpen = controls.isReportSheetOpen
        )
    }

    private fun buildDailySparkline(
        period: PeriodFilter,
        startDate: LocalDate,
        endDate: LocalDate,
        settledTransactions: List<TransactionEntity>,
        today: LocalDate
    ): DailySparklineUiState {
        val totalDays = ChronoUnit.DAYS.between(startDate, endDate).toInt().coerceAtLeast(0) + 1
        val dailyVolumes = mutableMapOf<LocalDate, Double>()
        for (tx in settledTransactions) {
            val amt = safeAmount(tx.amount)
            if (amt <= 0.0) continue
            val txDate = Instant.ofEpochMilli(tx.timestamp).atZone(zoneId).toLocalDate()
            dailyVolumes[txDate] = (dailyVolumes[txDate] ?: 0.0) + amt
        }

        val maxSlots = 31
        val bucketCount = if (totalDays <= 35) totalDays else maxSlots
        val bucketVolumes = DoubleArray(bucketCount)
        val bucketHasToday = BooleanArray(bucketCount)

        if (totalDays <= 35) {
            for (i in 0 until totalDays) {
                val date = startDate.plusDays(i.toLong())
                bucketVolumes[i] = dailyVolumes[date] ?: 0.0
                bucketHasToday[i] = date == today
            }
        } else {
            for ((date, vol) in dailyVolumes) {
                val dayIndex = ChronoUnit.DAYS.between(startDate, date).toInt()
                if (dayIndex in 0 until totalDays) {
                    val bucket = ((dayIndex.toLong() * bucketCount) / totalDays)
                        .toInt()
                        .coerceIn(0, bucketCount - 1)
                    bucketVolumes[bucket] += vol
                }
            }
            val todayIdx = ChronoUnit.DAYS.between(startDate, today).toInt()
            if (todayIdx in 0 until totalDays) {
                val todayBucket = ((todayIdx.toLong() * bucketCount) / totalDays)
                    .toInt()
                    .coerceIn(0, bucketCount - 1)
                bucketHasToday[todayBucket] = true
            }
        }

        val maxVol = bucketVolumes.maxOrNull()?.takeIf { it > 0.0 } ?: 1.0
        val slots = (0 until bucketCount).map { idx ->
            val vol = bucketVolumes[idx]
            DailyActivitySlot(
                fraction = if (vol > 0.0) (vol / maxVol).toFloat().coerceIn(0.15f, 1f) else 0f,
                isToday = bucketHasToday[idx],
                hasActivity = vol > 0.0
            )
        }

        val (startLabel, midLabel, endLabel) = when (period) {
            PeriodFilter.TODAY -> Triple(startDate.format(shortDateFormatter), "", "")
            PeriodFilter.THIS_WEEK -> Triple(
                startDate.format(shortDateFormatter),
                startDate.plusDays(3).format(shortDateFormatter),
                endDate.format(shortDateFormatter)
            )
            PeriodFilter.THIS_MONTH -> {
                val lastDay = endDate.dayOfMonth
                val midDay = (1 + lastDay) / 2
                Triple("1", midDay.toString(), lastDay.toString())
            }
            PeriodFilter.THIS_YEAR -> Triple("Jan", "Jun", "Dec")
            PeriodFilter.ALL_TIME -> Triple(
                startDate.format(shortDateFormatter),
                startDate.plusDays((totalDays / 2).toLong()).format(shortDateFormatter),
                endDate.format(shortDateFormatter)
            )
        }

        return DailySparklineUiState(
            slots = slots,
            startLabel = startLabel,
            midLabel = midLabel,
            endLabel = endLabel
        )
    }

    private fun computeRunningBalancesByDate(
        scopedAccounts: List<AccountEntity>,
        scopedAccountIds: Set<Long>,
        allTransactions: List<TransactionEntity>
    ): Map<LocalDate, Double> {
        var running = BigDecimal.ZERO
        for (account in scopedAccounts) {
            if (account.initialBalance.isFinite()) {
                running = running.add(BigDecimal.valueOf(account.initialBalance))
            }
        }

        if (scopedAccountIds.isEmpty()) return emptyMap()

        val sortedSettled = allTransactions
            .filter { it.status == TransactionStatus.SETTLED }
            .sortedWith(compareBy<TransactionEntity> { it.timestamp }.thenBy { it.id })

        val result = HashMap<LocalDate, Double>()
        for (tx in sortedSettled) {
            val date = Instant.ofEpochMilli(tx.timestamp).atZone(zoneId).toLocalDate()
            val delta = signedDeltaForScope(tx, scopedAccountIds)
            running = running.add(delta)
            result[date] = running.toDouble()
        }
        return result
    }

    private fun buildDateGroups(
        period: PeriodFilter,
        today: LocalDate,
        filteredTransactions: List<TransactionEntity>,
        runningByDate: Map<LocalDate, Double>,
        scopedAccountIds: Set<Long>,
        accountMap: Map<Long, AccountEntity>,
        categoryMap: Map<Long, CategoryEntity>,
        fallbackCurrency: String
    ): List<LedgerDateGroupUiModel> {
        if (filteredTransactions.isEmpty()) return emptyList()

        // Sort distinct settled dates so any date with only pending txs can inherit prior settled running balance
        val knownRunningDates = runningByDate.keys.sorted()

        fun resolveRunningOnDate(target: LocalDate): Double {
            runningByDate[target]?.let { return it }
            val priorDate = knownRunningDates.lastOrNull { !it.isAfter(target) }
            return priorDate?.let { runningByDate[it] } ?: runningTotalFromAccounts(accountMap, scopedAccountIds)
        }

        val grouped = filteredTransactions.groupBy { tx ->
            Instant.ofEpochMilli(tx.timestamp).atZone(zoneId).toLocalDate()
        }

        return grouped.entries
            .sortedByDescending { it.key }
            .map { (date, dayTxs) ->
                var dayNet = BigDecimal.ZERO
                for (tx in dayTxs) {
                    if (tx.status != TransactionStatus.SETTLED) continue
                    dayNet = dayNet.add(signedDeltaForScope(tx, scopedAccountIds))
                }
                val runningEnd = resolveRunningOnDate(date)
                val netStr = MoneyFormatter.formatSignedDelta(dayNet.toDouble(), fallbackCurrency)
                val runningStr = MoneyFormatter.formatCurrency(runningEnd, fallbackCurrency)
                val summaryRight = "$netStr · running $runningStr"

                val rows = dayTxs
                    .sortedWith(compareByDescending<TransactionEntity> { it.timestamp }.thenByDescending { it.id })
                    .map { tx ->
                        val srcAccount = accountMap[tx.accountId]
                        val destAccount = tx.toAccountId?.let { accountMap[it] }
                        val txCurrency = srcAccount?.currency ?: fallbackCurrency
                        val category = tx.categoryId?.let { categoryMap[it] }
                        val timeStr = MoneyFormatter.formatTime(
                            Instant.ofEpochMilli(tx.timestamp).atZone(zoneId).toLocalTime(),
                            use24HourTime = preferencesRepository.preferences.value.use24HourTime
                        )

                        val transferLabel = if (tx.type == TransactionType.TRANSFER) {
                            "${srcAccount?.name ?: "Account"} → ${destAccount?.name ?: "Account"}"
                        } else {
                            null
                        }

                        val title = when {
                            !tx.name.isNullOrBlank() -> tx.name
                            !tx.note.isNullOrBlank() -> tx.note
                            transferLabel != null -> transferLabel
                            category != null -> category.name
                            tx.type == TransactionType.INCOME -> "Income"
                            else -> "Expense"
                        }

                        val categoryOrTransfer = when {
                            category != null -> category.name
                            tx.type == TransactionType.TRANSFER -> "Transfer"
                            else -> "Uncategorized"
                        }
                        val statusPrefix = if (tx.status != TransactionStatus.SETTLED) {
                            "${tx.status.name.lowercase(Locale.ENGLISH).replaceFirstChar { it.uppercase() }} · "
                        } else {
                            ""
                        }
                        val accountLabel = transferLabel ?: (srcAccount?.name ?: "Account")
                        val receiptSuffix = if (!tx.receiptUri.isNullOrBlank()) " · Receipt" else ""
                        val subtitle = "$statusPrefix$categoryOrTransfer · $timeStr · $accountLabel$receiptSuffix"

                        val amt = safeAmount(tx.amount)
                        val amountFormatted = when (tx.type) {
                            TransactionType.INCOME -> MoneyFormatter.formatSignedDelta(amt, txCurrency)
                            TransactionType.EXPENSE -> MoneyFormatter.formatSignedDelta(-amt, txCurrency)
                            TransactionType.TRANSFER -> MoneyFormatter.formatCurrency(amt, txCurrency)
                        }

                        LedgerTransactionRowUiModel(
                            id = tx.id,
                            type = tx.type,
                            accountId = tx.accountId,
                            title = title,
                            subtitle = subtitle,
                            iconName = category?.iconName ?: "Other",
                            iconColorHex = category?.colorHex ?: srcAccount?.colorArgb?.toLong() ?: 0xFF8E92A2L,
                            isTransferIcon = tx.type == TransactionType.TRANSFER,
                            amountFormatted = amountFormatted,
                            isPendingOrScheduled = tx.status != TransactionStatus.SETTLED
                        )
                    }

                val useYear = period == PeriodFilter.ALL_TIME && date.year != today.year
                LedgerDateGroupUiModel(
                    date = date,
                    dateHeaderLabel = date.format(if (useYear) dayHeaderYearFormatter else dayHeaderFormatter),
                    summaryRightLabel = summaryRight,
                    transactions = rows
                )
            }
    }

    private fun runningTotalFromAccounts(
        accountMap: Map<Long, AccountEntity>,
        scopedAccountIds: Set<Long>
    ): Double {
        var sum = 0.0
        for (id in scopedAccountIds) {
            val init = accountMap[id]?.initialBalance ?: 0.0
            if (init.isFinite()) sum += init
        }
        return sum
    }

    private fun signedDeltaForScope(
        tx: TransactionEntity,
        scopedAccountIds: Set<Long>
    ): BigDecimal {
        val raw = safeAmount(tx.amount)
        if (raw <= 0.0) return BigDecimal.ZERO
        val amt = BigDecimal.valueOf(raw)
        return when (tx.type) {
            TransactionType.INCOME -> if (tx.accountId in scopedAccountIds) amt else BigDecimal.ZERO
            TransactionType.EXPENSE -> if (tx.accountId in scopedAccountIds) amt.negate() else BigDecimal.ZERO
            TransactionType.TRANSFER -> {
                val fromIn = tx.accountId in scopedAccountIds
                val toIn = tx.toAccountId != null && tx.toAccountId in scopedAccountIds
                when {
                    fromIn && !toIn -> amt.negate()
                    !fromIn && toIn -> amt
                    else -> BigDecimal.ZERO
                }
            }
        }
    }

    private fun safeAmount(value: Double): Double {
        return if (value.isFinite() && value > 0.0) value else 0.0
    }

    companion object {
        fun provideFactory(
            moneyRepository: MoneyRepository,
            preferencesRepository: com.personalvault.data.preferences.AppPreferencesRepository,
            initialTab: TransactionsHubTab = TransactionsHubTab.TRANSACTIONS,
            initialMonthOffset: Int = 0
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return TransactionsHubViewModel(
                    moneyRepository = moneyRepository,
                    preferencesRepository = preferencesRepository,
                    initialTab = initialTab,
                    initialMonthOffset = initialMonthOffset
                ) as T
            }
        }
    }
}

