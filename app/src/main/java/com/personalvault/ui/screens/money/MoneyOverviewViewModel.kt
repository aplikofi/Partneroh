package com.personalvault.ui.screens.money

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.personalvault.data.local.entity.AccountEntity
import com.personalvault.data.local.entity.BudgetEntity
import com.personalvault.data.local.entity.CategoryEntity
import com.personalvault.data.local.entity.DebtLoanEntity
import com.personalvault.data.local.entity.OverviewCardConfigEntity
import com.personalvault.data.local.entity.TransactionEntity
import com.personalvault.data.local.model.AccountSubtype
import com.personalvault.data.local.model.TransactionStatus
import com.personalvault.data.local.model.TransactionType
import com.personalvault.data.repository.MoneyRepository
import com.personalvault.domain.engine.BalanceDataPoint
import com.personalvault.domain.engine.BudgetStatus
import com.personalvault.domain.engine.DateRange
import com.personalvault.domain.engine.MoneyCalculationEngine
import com.personalvault.ui.screens.money.components.PeriodFilter
import com.personalvault.ui.screens.money.components.ResolvedPeriodBounds
import com.personalvault.ui.screens.money.components.resolvePeriodBounds
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private data class OverviewControlsState(
    val selectedPeriod: PeriodFilter,
    val periodOffset: Int,
    val isPeriodSheetOpen: Boolean,
    val selectedCashFlowIndex: Int?,
    val selectedCategoryTab: CategoryBreakdownTab
)

class MoneyOverviewViewModel(
    moneyRepository: MoneyRepository,
    private val preferencesRepository: com.personalvault.data.preferences.AppPreferencesRepository
) : ViewModel() {

    private val zoneId: ZoneId = ZoneId.systemDefault()
    private val fullDateFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)
    private val metricDateFormatter = DateTimeFormatter.ofPattern("EEE d MMM", Locale.ENGLISH)
    private val shortDateFormatter = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
    private val shortMonthFormatter = DateTimeFormatter.ofPattern("MMM", Locale.ENGLISH)
    private val fullMonthFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)

    private val _selectedPeriod = MutableStateFlow(PeriodFilter.THIS_MONTH)
    private val _periodOffset = MutableStateFlow(0)
    private val _isPeriodSheetOpen = MutableStateFlow(false)
    private val _selectedCashFlowIndex = MutableStateFlow<Int?>(null)
    private val _selectedCategoryTab = MutableStateFlow(CategoryBreakdownTab.EXPENSES)

    private val controlsFlow = combine(
        _selectedPeriod,
        _periodOffset,
        _isPeriodSheetOpen,
        _selectedCashFlowIndex,
        _selectedCategoryTab
    ) { period, offset, sheetOpen, cashFlowIndex, categoryTab ->
        OverviewControlsState(
            selectedPeriod = period,
            periodOffset = offset,
            isPeriodSheetOpen = sheetOpen,
            selectedCashFlowIndex = cashFlowIndex,
            selectedCategoryTab = categoryTab
        )
    }

    val uiState: StateFlow<MoneyOverviewUiState> = combine(
        moneyRepository.getAllAccountsStream(),
        moneyRepository.getAllTransactionsStream(),
        moneyRepository.getCategoriesStream(),
        moneyRepository.getOverviewCardConfigsStream(),
        combine(
            moneyRepository.getAllBudgetsStream(),
            moneyRepository.getAllDebtsStream(),
            combine(controlsFlow, preferencesRepository.preferences) { controls, _ -> controls }
        ) { budgets, debts, controls ->
            Triple(budgets, debts, controls)
        }
    ) { accounts, transactions, categories, cardConfigs, extras ->
        val (budgets, debts, controls) = extras
        buildOverviewUiState(
            accounts = accounts,
            transactions = transactions,
            categories = categories,
            cardConfigs = cardConfigs,
            budgets = budgets,
            debts = debts,
            controls = controls
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = buildInitialOverviewState()
    )

    fun onOpenPeriodSheet() {
        _isPeriodSheetOpen.value = true
    }

    fun onDismissPeriodSheet() {
        _isPeriodSheetOpen.value = false
    }

    fun onSelectPeriod(period: PeriodFilter) {
        _selectedPeriod.value = period
        _periodOffset.value = 0
        _isPeriodSheetOpen.value = false
    }

    fun onPreviousPeriod() {
        if (_selectedPeriod.value == PeriodFilter.ALL_TIME) return
        _periodOffset.value = _periodOffset.value - 1
    }

    fun onNextPeriod() {
        if (_selectedPeriod.value == PeriodFilter.ALL_TIME) return
        if (_periodOffset.value < 0) {
            _periodOffset.value = _periodOffset.value + 1
        }
    }

    fun onSelectCashFlowMonth(index: Int) {
        _selectedCashFlowIndex.value = index
    }

    fun onSelectCategoryTab(tab: CategoryBreakdownTab) {
        _selectedCategoryTab.value = tab
    }

    private fun buildInitialOverviewState(): MoneyOverviewUiState {
        val today = LocalDate.now(zoneId)
        val currentMonth = YearMonth.from(today)
        val bounds = resolvePeriodBounds(
            period = PeriodFilter.THIS_MONTH,
            offset = 0,
            referenceDate = today,
            zoneId = zoneId,
            firstDayOfWeek = preferencesRepository.preferences.value.firstDayOfWeek
        )
        return MoneyOverviewUiState(
            totalBalance = TotalBalanceUiState(
                periodLabel = bounds.displayLabel,
                canNavigateBack = bounds.canNavigateBack,
                canNavigateForward = bounds.canNavigateForward,
                openingDateLabel = bounds.startDate.format(metricDateFormatter),
                lowestDateLabel = bounds.startDate.format(metricDateFormatter),
                highestDateLabel = bounds.startDate.format(metricDateFormatter)
            ),
            monthPace = MonthPaceUiState(
                daysElapsed = today.dayOfMonth,
                totalDaysInMonth = currentMonth.lengthOfMonth(),
                dayProgressFraction = (today.dayOfMonth.toFloat() / currentMonth.lengthOfMonth().toFloat())
            ),
            categories = CategoriesOverviewUiState(
                monthLabel = currentMonth.format(fullMonthFormatter)
            )
        )
    }

    private fun buildOverviewUiState(
        accounts: List<AccountEntity>,
        transactions: List<TransactionEntity>,
        categories: List<CategoryEntity>,
        cardConfigs: List<OverviewCardConfigEntity>,
        budgets: List<BudgetEntity>,
        debts: List<DebtLoanEntity>,
        controls: OverviewControlsState
    ): MoneyOverviewUiState {
        val today = LocalDate.now(zoneId)
        val currentMonth = YearMonth.from(today)
        val primaryCurrency = accounts.firstOrNull { it.isIncludedInTotal }?.currency
            ?: accounts.firstOrNull()?.currency
            ?: preferencesRepository.preferences.value.currencyCode

        val totalBalance = buildTotalBalanceState(
            accounts = accounts,
            transactions = transactions,
            selectedPeriod = controls.selectedPeriod,
            periodOffset = controls.periodOffset,
            isPeriodSheetOpen = controls.isPeriodSheetOpen,
            today = today,
            currencyCode = primaryCurrency
        )

        val includedAccountIds = accounts.filter { it.isIncludedInTotal }.map { it.id }.toSet()

        val monthPace = buildMonthPaceState(
            transactions = transactions,
            includedAccountIds = includedAccountIds,
            today = today,
            currentMonth = currentMonth,
            currencyCode = primaryCurrency
        )

        val accountsOverview = buildAccountsOverviewState(
            accounts = accounts,
            transactions = transactions,
            today = today,
            currentMonth = currentMonth
        )

        val cashFlow = buildCashFlowState(
            transactions = transactions,
            currentMonth = currentMonth,
            selectedIndexOverride = controls.selectedCashFlowIndex,
            currencyCode = primaryCurrency
        )

        val categoriesState = buildCategoriesState(
            transactions = transactions,
            categories = categories,
            currentMonth = currentMonth,
            selectedTab = controls.selectedCategoryTab,
            currencyCode = primaryCurrency
        )

        val scheduledState = buildScheduledState(
            accounts = accounts,
            transactions = transactions,
            today = today,
            currencyCode = primaryCurrency
        )

        val pendingState = buildPendingState(
            accounts = accounts,
            transactions = transactions,
            currencyCode = primaryCurrency
        )

        val netWorthState = buildNetWorthState(
            accounts = accounts,
            transactions = transactions,
            debts = debts,
            currencyCode = primaryCurrency
        )

        val budgetsOverview = buildBudgetsOverviewState(
            budgets = budgets,
            transactions = transactions,
            today = today,
            currencyCode = primaryCurrency
        )

        return MoneyOverviewUiState(
            cardConfigs = cardConfigs.sortedBy { it.sortOrder },
            totalBalance = totalBalance,
            monthPace = monthPace,
            accountsOverview = accountsOverview,
            cashFlow = cashFlow,
            categories = categoriesState,
            budgets = budgetsOverview,
            scheduled = scheduledState,
            pending = pendingState,
            savingsGoals = SavingsGoalsUiState(),
            netWorth = netWorthState
        )
    }

    private fun buildTotalBalanceState(
        accounts: List<AccountEntity>,
        transactions: List<TransactionEntity>,
        selectedPeriod: PeriodFilter,
        periodOffset: Int,
        isPeriodSheetOpen: Boolean,
        today: LocalDate,
        currencyCode: String
    ): TotalBalanceUiState {
        val includedAccounts = accounts.filter { it.isIncludedInTotal }
        val includedIds = includedAccounts.map { it.id }.toSet()

        val earliestSettledEpoch = transactions
            .filter { it.status == TransactionStatus.SETTLED }
            .minOfOrNull { it.timestamp }

        val bounds = resolvePeriodBounds(
            period = selectedPeriod,
            offset = periodOffset,
            earliestTransactionEpoch = earliestSettledEpoch,
            referenceDate = today,
            zoneId = zoneId,
            firstDayOfWeek = preferencesRepository.preferences.value.firstDayOfWeek
        )

        val priorTransactions = transactions.filter { it.timestamp < bounds.chartRange.startEpoch }
        val openingBalance = MoneyCalculationEngine.calculateTotalBalance(accounts, priorTransactions)

        val stepPoints = MoneyCalculationEngine.generateStepLinePoints(
            openingBalance = openingBalance,
            transactions = transactions,
            period = bounds.chartRange,
            includedAccountIds = includedIds,
            zoneId = zoneId
        )

        val closingBalance = stepPoints.lastOrNull()?.closingBalance ?: openingBalance
        val periodDelta = closingBalance - openingBalance
        val hasSignificantDelta = abs(periodDelta) >= 0.005

        val chartMin = stepPoints.firstOrNull()?.periodMin ?: openingBalance
        val chartMax = stepPoints.firstOrNull()?.periodMax ?: openingBalance

        val (lowestAmount, lowestDate) = resolveExtremePoint(
            openingBalance = openingBalance,
            startDate = bounds.startDate,
            stepPoints = stepPoints,
            findMax = false
        )
        val (highestAmount, highestDate) = resolveExtremePoint(
            openingBalance = openingBalance,
            startDate = bounds.startDate,
            stepPoints = stepPoints,
            findMax = true
        )

        val scheduledNotice = buildScheduledNotice(
            bounds = bounds,
            today = today,
            closingBalance = closingBalance,
            transactions = transactions,
            includedAccountIds = includedIds,
            currencyCode = currencyCode
        )

        return TotalBalanceUiState(
            selectedPeriod = selectedPeriod,
            periodOffset = periodOffset,
            periodLabel = bounds.displayLabel,
            canNavigateBack = bounds.canNavigateBack,
            canNavigateForward = bounds.canNavigateForward,
            currencyCode = currencyCode,
            displayBalance = closingBalance,
            displayBalanceFormatted = MoneyFormatter.formatCurrency(closingBalance, currencyCode),
            periodDelta = periodDelta,
            periodDeltaFormatted = if (hasSignificantDelta) {
                MoneyFormatter.formatSignedDelta(periodDelta, currencyCode)
            } else {
                null
            },
            periodDeltaDateLabel = bounds.chartEndDate.format(fullDateFormatter),
            stepPoints = stepPoints,
            chartMinBalance = chartMin,
            chartMaxBalance = chartMax,
            openingBalanceFormatted = MoneyFormatter.formatCurrency(openingBalance, currencyCode),
            openingDateLabel = bounds.startDate.format(metricDateFormatter),
            lowestBalanceFormatted = MoneyFormatter.formatCurrency(lowestAmount, currencyCode),
            lowestDateLabel = lowestDate.format(metricDateFormatter),
            highestBalanceFormatted = MoneyFormatter.formatCurrency(highestAmount, currencyCode),
            highestDateLabel = highestDate.format(metricDateFormatter),
            scheduledNoticeText = scheduledNotice,
            isPeriodSheetOpen = isPeriodSheetOpen
        )
    }

    private fun buildMonthPaceState(
        transactions: List<TransactionEntity>,
        includedAccountIds: Set<Long>,
        today: LocalDate,
        currentMonth: YearMonth,
        currencyCode: String
    ): MonthPaceUiState {
        val prevMonth = currentMonth.minusMonths(1)
        val prevShortName = prevMonth.format(shortMonthFormatter)
        val currStartEpoch = startOfDayEpoch(currentMonth.atDay(1))
        val todayEndEpoch = endOfDayEpoch(today)

        val prevStartEpoch = startOfDayEpoch(prevMonth.atDay(1))
        val prevSameDay = minOf(today.dayOfMonth, prevMonth.lengthOfMonth())
        val prevSameDayEndEpoch = endOfDayEpoch(prevMonth.atDay(prevSameDay))
        val prevMonthEndEpoch = endOfDayEpoch(prevMonth.atEndOfMonth())

        var currentSpent = 0.0
        var currentEarned = 0.0
        var prevSameDaySpent = 0.0
        var prevFullMonthSpent = 0.0

        for (tx in transactions) {
            if (tx.status != TransactionStatus.SETTLED) continue
            if (tx.accountId !in includedAccountIds) continue
            val amount = safeAmount(tx.amount)
            if (amount <= 0.0) continue

            if (tx.timestamp in currStartEpoch..todayEndEpoch) {
                when (tx.type) {
                    TransactionType.EXPENSE -> if (!tx.isExcludedFromBudget) currentSpent += amount
                    TransactionType.INCOME -> currentEarned += amount
                    TransactionType.TRANSFER -> Unit
                }
            }
            if (tx.type == TransactionType.EXPENSE && !tx.isExcludedFromBudget) {
                if (tx.timestamp in prevStartEpoch..prevSameDayEndEpoch) {
                    prevSameDaySpent += amount
                }
                if (tx.timestamp in prevStartEpoch..prevMonthEndEpoch) {
                    prevFullMonthSpent += amount
                }
            }
        }

        val daysElapsed = today.dayOfMonth
        val totalDaysInMonth = currentMonth.lengthOfMonth()
        val paceSummary = MoneyCalculationEngine.calculateMonthlyPace(
            currentSpent = currentSpent,
            previousPeriodSpent = prevSameDaySpent,
            daysElapsed = daysElapsed,
            totalDaysInMonth = totalDaysInMonth
        )

        val usualDaily = if (prevFullMonthSpent > 0.0) {
            prevFullMonthSpent / prevMonth.lengthOfMonth().toDouble()
        } else {
            0.0
        }

        val deltaPct = paceSummary.currentDeltaPercentage
        val (badgeText, sentiment) = when {
            prevSameDaySpent <= 0.0 && currentSpent <= 0.0 -> {
                "No spend yet in ${currentMonth.format(shortMonthFormatter)}" to PaceComparisonSentiment.NEUTRAL
            }
            prevSameDaySpent <= 0.0 -> {
                "No $prevShortName spend by this day" to PaceComparisonSentiment.NEUTRAL
            }
            deltaPct < -0.5 -> {
                "↓ ${abs(deltaPct).roundToInt()}% less than $prevShortName by this day" to PaceComparisonSentiment.BETTER
            }
            deltaPct > 0.5 -> {
                "↑ ${deltaPct.roundToInt()}% more than $prevShortName by this day" to PaceComparisonSentiment.WORSE
            }
            else -> {
                "On pace with $prevShortName by this day" to PaceComparisonSentiment.BETTER
            }
        }

        val dayFraction = (daysElapsed.toFloat() / totalDaysInMonth.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
        val baselineTotal = maxOf(prevFullMonthSpent, paceSummary.projectedTotal, currentSpent)
        val spendFraction = if (baselineTotal > 0.0) {
            (currentSpent / baselineTotal).toFloat().coerceIn(0f, 1f)
        } else {
            0f
        }

        val isOverSameDay = prevSameDaySpent > 0.0 && currentSpent > prevSameDaySpent
        val projectedNote = if (paceSummary.projectedTotal > 0.0) {
            "On track to end the month around ${MoneyFormatter.formatCurrency(paceSummary.projectedTotal, currencyCode)}"
        } else {
            ""
        }

        return MonthPaceUiState(
            daysElapsed = daysElapsed,
            totalDaysInMonth = totalDaysInMonth,
            comparisonBadgeText = badgeText,
            sentiment = sentiment,
            dayProgressFraction = dayFraction,
            spendProgressFraction = spendFraction,
            isOverPace = isOverSameDay,
            spentFormatted = MoneyFormatter.formatCurrency(currentSpent, currencyCode),
            priorSameDaySubtitle = "$prevShortName to the same day: ${MoneyFormatter.formatCurrency(prevSameDaySpent, currencyCode)}",
            earnedFormatted = MoneyFormatter.formatCurrency(currentEarned, currencyCode),
            perDayFormatted = MoneyFormatter.formatCurrency(paceSummary.dailyAverageSpend, currencyCode),
            usualDailySubtitle = "usual ${MoneyFormatter.formatCurrency(usualDaily, currencyCode)}",
            projectedSummaryText = projectedNote
        )
    }

    private fun buildAccountsOverviewState(
        accounts: List<AccountEntity>,
        transactions: List<TransactionEntity>,
        today: LocalDate,
        currentMonth: YearMonth
    ): AccountsOverviewUiState {
        val includedCount = accounts.count { it.isIncludedInTotal }
        val excludedCount = accounts.size - includedCount
        val subtitle = if (excludedCount > 0) {
            "$includedCount in your total · $excludedCount kept out"
        } else {
            "$includedCount in your total"
        }

        val balances = MoneyCalculationEngine.calculateAccountBalances(accounts, transactions)
        val monthStartEpoch = startOfDayEpoch(currentMonth.atDay(1))
        val todayEndEpoch = endOfDayEpoch(today)
        val monthRange = DateRange(monthStartEpoch, todayEndEpoch)
        val priorTransactions = transactions.filter { it.timestamp < monthStartEpoch }

        val rows = accounts.map { account ->
            val currentBalance = balances[account.id] ?: account.initialBalance
            val entryCount = transactions.count {
                it.status == TransactionStatus.SETTLED &&
                    (it.accountId == account.id || it.toAccountId == account.id)
            }
            val openingBalance = MoneyCalculationEngine.calculateAccountBalance(account, priorTransactions)
            val sparkPoints = MoneyCalculationEngine.generateStepLinePoints(
                openingBalance = openingBalance,
                transactions = transactions,
                period = monthRange,
                targetAccountId = account.id,
                zoneId = zoneId
            )

            val typeLabel = AccountSubtype.fromLabelOrType(account.subtypeLabel, account.type).label
            val baseSubtitle = "$typeLabel · ${account.currency}"
            val rowSubtitle = if (entryCount > 0) {
                val entryWord = if (entryCount == 1) "entry" else "entries"
                "$baseSubtitle · $entryCount $entryWord"
            } else {
                baseSubtitle
            }

            AccountRowUiModel(
                id = account.id,
                name = account.name,
                type = account.type,
                iconKey = account.iconKey,
                colorArgb = account.colorArgb,
                isFavorite = account.isFavorite,
                isIncludedInTotal = account.isIncludedInTotal,
                subtitle = rowSubtitle,
                balanceFormatted = MoneyFormatter.formatCurrency(currentBalance, account.currency),
                isNegativeBalance = currentBalance < -0.005,
                sparklinePoints = sparkPoints,
                sparklineMin = sparkPoints.firstOrNull()?.periodMin ?: openingBalance,
                sparklineMax = sparkPoints.firstOrNull()?.periodMax ?: openingBalance
            )
        }

        return AccountsOverviewUiState(
            includedCount = includedCount,
            excludedCount = excludedCount,
            subtitle = subtitle,
            accounts = rows
        )
    }

    private fun buildCashFlowState(
        transactions: List<TransactionEntity>,
        currentMonth: YearMonth,
        selectedIndexOverride: Int?,
        currencyCode: String
    ): CashFlowUiState {
        val bars = MoneyCalculationEngine.calculateCashFlow(
            transactions = transactions,
            monthsBack = 6,
            zoneId = zoneId,
            referenceMonth = currentMonth
        )
        if (bars.isEmpty()) return CashFlowUiState()

        val selectedIndex = (selectedIndexOverride ?: bars.lastIndex).coerceIn(0, bars.lastIndex)
        val activeBar = bars[selectedIndex]
        val previousBar = bars.getOrNull(selectedIndex - 1)

        val deltaVsPrev = previousBar?.let { activeBar.netDelta - it.netDelta }
        val comparisonText = if (previousBar != null && deltaVsPrev != null && abs(deltaVsPrev) >= 0.005) {
            "${MoneyFormatter.formatCurrency(abs(deltaVsPrev), currencyCode)} vs ${previousBar.monthLabel}"
        } else {
            null
        }

        val maxInOut = maxOf(activeBar.totalIn, activeBar.totalOut)
        val inFraction = if (maxInOut > 0.0) (activeBar.totalIn / maxInOut).toFloat().coerceIn(0f, 1f) else 0f
        val outFraction = if (maxInOut > 0.0) (activeBar.totalOut / maxInOut).toFloat().coerceIn(0f, 1f) else 0f

        return CashFlowUiState(
            bars = bars,
            selectedBarIndex = selectedIndex,
            selectedMonthFullLabel = activeBar.yearMonth.format(fullMonthFormatter),
            netFormatted = MoneyFormatter.formatCurrency(activeBar.netDelta, currencyCode),
            isNetNegative = activeBar.netDelta < -0.005,
            comparisonDeltaFormatted = comparisonText,
            isComparisonPositive = (deltaVsPrev ?: 0.0) >= 0.0,
            totalInFormatted = MoneyFormatter.formatCurrency(activeBar.totalIn, currencyCode),
            totalOutFormatted = MoneyFormatter.formatCurrency(activeBar.totalOut, currencyCode),
            inRailFraction = inFraction,
            outRailFraction = outFraction
        )
    }

    private fun buildCategoriesState(
        transactions: List<TransactionEntity>,
        categories: List<CategoryEntity>,
        currentMonth: YearMonth,
        selectedTab: CategoryBreakdownTab,
        currencyCode: String
    ): CategoriesOverviewUiState {
        val monthStart = startOfDayEpoch(currentMonth.atDay(1))
        val monthEnd = endOfDayEpoch(currentMonth.atEndOfMonth())
        val targetType = when (selectedTab) {
            CategoryBreakdownTab.EXPENSES -> TransactionType.EXPENSE
            CategoryBreakdownTab.INCOME -> TransactionType.INCOME
        }

        val categoryById = categories.associateBy { it.id }
        val totalsByCategory = mutableMapOf<Long, Double>()

        for (tx in transactions) {
            if (tx.status != TransactionStatus.SETTLED) continue
            if (tx.type != targetType) continue
            if (tx.timestamp !in monthStart..monthEnd) continue
            val amount = safeAmount(tx.amount)
            if (amount <= 0.0) continue

            val catKey = tx.categoryId ?: -1L
            totalsByCategory[catKey] = (totalsByCategory[catKey] ?: 0.0) + amount
        }

        val grandTotal = totalsByCategory.values.sum()
        val rows = if (grandTotal <= 0.0) {
            emptyList()
        } else {
            totalsByCategory.entries
                .sortedByDescending { it.value }
                .map { (catId, amount) ->
                    val category = categoryById[catId]
                    val fraction = (amount / grandTotal).toFloat().coerceIn(0f, 1f)
                    CategorySpendRowUiModel(
                        categoryId = catId,
                        name = category?.name ?: "Other",
                        iconName = category?.iconName ?: "Other",
                        colorHex = category?.colorHex ?: 0xFF32D7C0,
                        amountFormatted = MoneyFormatter.formatCurrency(amount, currencyCode),
                        percentage = (fraction * 100f).roundToInt(),
                        fraction = fraction
                    )
                }
        }

        return CategoriesOverviewUiState(
            monthLabel = currentMonth.format(fullMonthFormatter),
            selectedTab = selectedTab,
            rows = rows
        )
    }

    private fun buildScheduledState(
        accounts: List<AccountEntity>,
        transactions: List<TransactionEntity>,
        today: LocalDate,
        currencyCode: String
    ): ScheduledUiState {
        val accountMap = accounts.associateBy { it.id }
        val windowStart = startOfDayEpoch(today)
        val windowEnd = endOfDayEpoch(today.plusDays(30))

        val items = transactions
            .filter { it.status == TransactionStatus.SCHEDULED && it.timestamp in windowStart..windowEnd }
            .sortedBy { it.timestamp }
            .map { tx ->
                val account = accountMap[tx.accountId]
                val txCurrency = account?.currency ?: currencyCode
                val accountLabel = if (tx.type == TransactionType.TRANSFER) {
                    val destName = accountMap[tx.toAccountId]?.name ?: "Account"
                    "${account?.name ?: "Account"} → $destName"
                } else {
                    account?.name ?: "Account"
                }
                val dateLabel = Instant.ofEpochMilli(tx.timestamp)
                    .atZone(zoneId)
                    .toLocalDate()
                    .format(shortDateFormatter)
                TransactionPreviewItem(
                    id = tx.id,
                    title = tx.name?.takeIf { it.isNotBlank() }
                        ?: tx.note?.takeIf { it.isNotBlank() }
                        ?: defaultTitleForType(tx.type),
                    accountName = accountLabel,
                    dateLabel = dateLabel,
                    amountFormatted = formatSignedByType(tx.type, tx.amount, txCurrency),
                    type = tx.type
                )
            }

        return ScheduledUiState(items = items)
    }

    private fun buildPendingState(
        accounts: List<AccountEntity>,
        transactions: List<TransactionEntity>,
        currencyCode: String
    ): PendingUiState {
        val accountMap = accounts.associateBy { it.id }
        val items = transactions
            .filter { it.status == TransactionStatus.PENDING }
            .sortedByDescending { it.timestamp }
            .map { tx ->
                val account = accountMap[tx.accountId]
                val txCurrency = account?.currency ?: currencyCode
                val accountLabel = if (tx.type == TransactionType.TRANSFER) {
                    val destName = accountMap[tx.toAccountId]?.name ?: "Account"
                    "${account?.name ?: "Account"} → $destName"
                } else {
                    account?.name ?: "Account"
                }
                val dateLabel = Instant.ofEpochMilli(tx.timestamp)
                    .atZone(zoneId)
                    .toLocalDate()
                    .format(shortDateFormatter)
                TransactionPreviewItem(
                    id = tx.id,
                    title = tx.name?.takeIf { it.isNotBlank() }
                        ?: tx.note?.takeIf { it.isNotBlank() }
                        ?: defaultTitleForType(tx.type),
                    accountName = accountLabel,
                    dateLabel = dateLabel,
                    amountFormatted = formatSignedByType(tx.type, tx.amount, txCurrency),
                    type = tx.type
                )
            }

        return PendingUiState(items = items)
    }

    private fun buildBudgetsOverviewState(
        budgets: List<BudgetEntity>,
        transactions: List<TransactionEntity>,
        today: LocalDate,
        currencyCode: String
    ): BudgetsOverviewUiState {
        val activeItems = budgets
            .map { MoneyCalculationEngine.calculateBudgetProgress(it, transactions, today, zoneId) }
            .filter { it.status == BudgetStatus.ACTIVE }
            .take(4)
            .map { prog ->
                BudgetItemUiModel(
                    id = prog.budget.id,
                    name = prog.budget.name,
                    spentFormatted = MoneyFormatter.formatCurrency(prog.spentAmount, currencyCode),
                    limitFormatted = MoneyFormatter.formatCurrency(prog.effectiveLimit, currencyCode),
                    progressFraction = prog.progressFraction,
                    isOverBudget = prog.isOverBudget
                )
            }
        return BudgetsOverviewUiState(items = activeItems)
    }

    private fun buildNetWorthState(
        accounts: List<AccountEntity>,
        transactions: List<TransactionEntity>,
        debts: List<DebtLoanEntity>,
        currencyCode: String
    ): NetWorthUiState {
        val summary = MoneyCalculationEngine.calculateNetWorth(accounts, transactions, debts)
        val excludedNames = accounts.filter { !it.isIncludedInTotal }.map { it.name }
        val activeDebtCount = debts.count { !it.isSettled }
        val notes = buildList {
            if (excludedNames.isNotEmpty()) {
                add("Includes ${excludedNames.joinToString(", ")}, which Total Balance leaves out.")
            }
            if (activeDebtCount > 0) {
                val word = if (activeDebtCount == 1) "active debt/loan" else "active debts & loans"
                add("Includes $activeDebtCount $word.")
            }
        }
        val excludedNote = notes.joinToString(" ").takeIf { it.isNotEmpty() }

        return NetWorthUiState(
            netWorthFormatted = MoneyFormatter.formatCurrency(summary.netWorth, currencyCode),
            assetsFormatted = MoneyFormatter.formatCurrency(summary.totalAssets, currencyCode),
            liabilitiesFormatted = MoneyFormatter.formatCurrency(summary.totalLiabilities, currencyCode),
            accountCount = accounts.size,
            excludedAccountsNote = excludedNote
        )
    }

    private fun resolveExtremePoint(
        openingBalance: Double,
        startDate: LocalDate,
        stepPoints: List<BalanceDataPoint>,
        findMax: Boolean
    ): Pair<Double, LocalDate> {
        if (stepPoints.isEmpty()) return openingBalance to startDate

        var bestAmount = openingBalance
        var bestDate = startDate

        for (point in stepPoints) {
            val better = if (findMax) point.balance > bestAmount else point.balance < bestAmount
            if (better) {
                bestAmount = point.balance
                bestDate = point.date
            }
        }
        return bestAmount to bestDate
    }

    private fun buildScheduledNotice(
        bounds: ResolvedPeriodBounds,
        today: LocalDate,
        closingBalance: Double,
        transactions: List<TransactionEntity>,
        includedAccountIds: Set<Long>,
        currencyCode: String
    ): String? {
        if (!bounds.endDate.isAfter(today)) return null

        val futureScheduled = transactions.filter { tx ->
            tx.status == TransactionStatus.SCHEDULED &&
                tx.timestamp > bounds.chartRange.endEpoch &&
                tx.timestamp <= bounds.fullRange.endEpoch
        }

        var scheduledDelta = 0.0
        var affectingCount = 0
        for (tx in futureScheduled) {
            val safeAmt = safeAmount(tx.amount)
            if (safeAmt == 0.0) continue

            val delta = when (tx.type) {
                TransactionType.INCOME -> if (tx.accountId in includedAccountIds) safeAmt else 0.0
                TransactionType.EXPENSE -> if (tx.accountId in includedAccountIds) -safeAmt else 0.0
                TransactionType.TRANSFER -> {
                    val fromIncluded = tx.accountId in includedAccountIds
                    val toIncluded = tx.toAccountId != null && tx.toAccountId in includedAccountIds
                    when {
                        fromIncluded && !toIncluded -> -safeAmt
                        !fromIncluded && toIncluded -> safeAmt
                        else -> 0.0
                    }
                }
            }
            if (delta != 0.0) {
                scheduledDelta += delta
                affectingCount++
            }
        }

        val endLabel = bounds.endDate.format(shortDateFormatter)
        val expectedText = MoneyFormatter.formatCurrency(closingBalance + scheduledDelta, currencyCode)
        return if (affectingCount == 0) {
            "Nothing scheduled before $endLabel · Expected by $endLabel: $expectedText"
        } else {
            "$affectingCount scheduled before $endLabel · Expected by $endLabel: $expectedText"
        }
    }

    private fun startOfDayEpoch(date: LocalDate): Long {
        return date.atStartOfDay(zoneId).toInstant().toEpochMilli()
    }

    private fun endOfDayEpoch(date: LocalDate): Long {
        return date.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1L
    }

    private fun safeAmount(value: Double): Double {
        return if (value.isFinite() && value > 0.0) value else 0.0
    }

    private fun defaultTitleForType(type: TransactionType): String {
        return when (type) {
            TransactionType.EXPENSE -> "Expense"
            TransactionType.INCOME -> "Income"
            TransactionType.TRANSFER -> "Transfer"
        }
    }

    private fun formatSignedByType(type: TransactionType, amount: Double, currency: String): String {
        val safeAmt = safeAmount(amount)
        return when (type) {
            TransactionType.INCOME -> MoneyFormatter.formatSignedDelta(safeAmt, currency)
            TransactionType.EXPENSE -> MoneyFormatter.formatSignedDelta(-safeAmt, currency)
            TransactionType.TRANSFER -> MoneyFormatter.formatCurrency(safeAmt, currency)
        }
    }

    companion object {
        fun provideFactory(
            moneyRepository: MoneyRepository,
            preferencesRepository: com.personalvault.data.preferences.AppPreferencesRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return MoneyOverviewViewModel(moneyRepository, preferencesRepository) as T
            }
        }
    }
}
