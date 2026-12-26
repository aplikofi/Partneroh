package com.personalvault.ui.screens.money.account

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.personalvault.data.local.entity.AccountEntity
import com.personalvault.data.local.entity.CategoryEntity
import com.personalvault.data.local.entity.TransactionEntity
import com.personalvault.data.local.model.AccountSubtype
import com.personalvault.data.local.model.TransactionStatus
import com.personalvault.data.local.model.TransactionType
import com.personalvault.data.repository.MoneyRepository
import com.personalvault.domain.engine.BalanceDataPoint
import com.personalvault.domain.engine.MoneyCalculationEngine
import com.personalvault.ui.screens.money.MoneyFormatter
import com.personalvault.ui.screens.money.components.PeriodFilter
import com.personalvault.ui.screens.money.components.resolvePeriodBounds
import com.personalvault.util.RecurringExpenseScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

data class AccountSixMonthBar(
    val yearMonth: YearMonth,
    val monthLabel: String,
    val totalIn: Double,
    val totalOut: Double
)

data class AccountLedgerRowUiModel(
    val id: Long,
    val title: String,
    val subtitle: String,
    val iconName: String,
    val iconColorHex: Long,
    val amountFormatted: String,
    val isPositive: Boolean,
    val isPending: Boolean
)

data class AccountLedgerDayGroupUiModel(
    val date: LocalDate,
    val dateHeaderLabel: String,
    val summaryRightLabel: String,
    val transactions: List<AccountLedgerRowUiModel>
)

data class AccountDetailUiState(
    val isLoading: Boolean = true,
    val accountNotFound: Boolean = false,
    val account: AccountEntity? = null,
    val subtypeLabel: String = "",
    val headerSubtitle: String = "",
    val currentBalance: Double = 0.0,
    val currentBalanceFormatted: String = MoneyFormatter.formatCurrency(0.0),
    val selectedPeriod: PeriodFilter = PeriodFilter.THIS_MONTH,
    val stepPoints: List<BalanceDataPoint> = emptyList(),
    val chartMinBalance: Double = 0.0,
    val chartMaxBalance: Double = 0.0,
    val periodStartLabel: String = "",
    val periodEndLabel: String = "",
    val periodInFormatted: String = MoneyFormatter.formatCurrency(0.0),
    val periodOutFormatted: String = MoneyFormatter.formatCurrency(0.0),
    val periodMovedOutFormatted: String = MoneyFormatter.formatCurrency(0.0),
    val sixMonthBars: List<AccountSixMonthBar> = emptyList(),
    val netThisMonthFormatted: String = "net +₹0 this month",
    val openingBalanceFormatted: String = MoneyFormatter.formatCurrency(0.0),
    val openedDateFormatted: String = "",
    val dayGroups: List<AccountLedgerDayGroupUiModel> = emptyList(),
    val totalTransactionCount: Int = 0,
    val fallbackReassignAccount: AccountEntity? = null,
    val isActionsSheetOpen: Boolean = false,
    val isPeriodSheetOpen: Boolean = false,
    val isDeleteDialogOpen: Boolean = false,
    val isReconcileDialogOpen: Boolean = false
)

private data class AccountDetailControls(
    val selectedPeriod: PeriodFilter,
    val isActionsSheetOpen: Boolean,
    val isPeriodSheetOpen: Boolean,
    val isDeleteDialogOpen: Boolean,
    val isReconcileDialogOpen: Boolean
)

class AccountDetailViewModel(
    private val accountId: Long,
    private val moneyRepository: MoneyRepository,
    private val preferencesRepository: com.personalvault.data.preferences.AppPreferencesRepository
) : ViewModel() {

    private val zoneId: ZoneId = ZoneId.systemDefault()
    private val shortDateFormatter = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
    private val openedDateFormatter = DateTimeFormatter.ofPattern("MMM dd, yyyy", Locale.ENGLISH)
    private val dayHeaderFormatter = DateTimeFormatter.ofPattern("EEE d MMM", Locale.ENGLISH)
    private val shortMonthFormatter = DateTimeFormatter.ofPattern("MMM", Locale.ENGLISH)

    private val _selectedPeriod = MutableStateFlow(PeriodFilter.THIS_MONTH)
    private val _isActionsSheetOpen = MutableStateFlow(false)
    private val _isPeriodSheetOpen = MutableStateFlow(false)
    private val _isDeleteDialogOpen = MutableStateFlow(false)
    private val _isReconcileDialogOpen = MutableStateFlow(false)

    private val controlsFlow = combine(
        _selectedPeriod,
        _isActionsSheetOpen,
        _isPeriodSheetOpen,
        _isDeleteDialogOpen,
        _isReconcileDialogOpen
    ) { period, actionsOpen, periodOpen, deleteOpen, reconcileOpen ->
        AccountDetailControls(
            selectedPeriod = period,
            isActionsSheetOpen = actionsOpen,
            isPeriodSheetOpen = periodOpen,
            isDeleteDialogOpen = deleteOpen,
            isReconcileDialogOpen = reconcileOpen
        )
    }

    val uiState: StateFlow<AccountDetailUiState> = combine(
        moneyRepository.getAccountByIdStream(accountId),
        moneyRepository.getAllAccountsStream(),
        moneyRepository.getAllTransactionsStream(),
        moneyRepository.getCategoriesStream(),
        controlsFlow
    ) { account, allAccounts, allTransactions, categories, controls ->
        if (account == null) {
            return@combine AccountDetailUiState(
                isLoading = false,
                accountNotFound = true
            )
        }
        buildAccountDetailState(
            account = account,
            allAccounts = allAccounts,
            allTransactions = allTransactions,
            categories = categories,
            controls = controls
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AccountDetailUiState()
    )

    fun onOpenActionsSheet() {
        _isActionsSheetOpen.value = true
    }

    fun onDismissActionsSheet() {
        _isActionsSheetOpen.value = false
    }

    fun onOpenPeriodSheet() {
        _isPeriodSheetOpen.value = true
    }

    fun onDismissPeriodSheet() {
        _isPeriodSheetOpen.value = false
    }

    fun onSelectPeriod(period: PeriodFilter) {
        _selectedPeriod.value = period
        _isPeriodSheetOpen.value = false
    }

    fun onOpenDeleteDialog() {
        _isActionsSheetOpen.value = false
        _isDeleteDialogOpen.value = true
    }

    fun onDismissDeleteDialog() {
        _isDeleteDialogOpen.value = false
    }

    fun onOpenReconcileDialog() {
        _isReconcileDialogOpen.value = true
    }

    fun onDismissReconcileDialog() {
        _isReconcileDialogOpen.value = false
    }

    fun onToggleDefaultAccount() {
        val account = uiState.value.account ?: return
        viewModelScope.launch {
            if (account.isFavorite) {
                moneyRepository.clearDefaultAccount(account.id)
            } else {
                moneyRepository.setDefaultAccount(account.id)
            }
            _isActionsSheetOpen.value = false
        }
    }

    fun onConfirmDelete(
        reassignToFallback: Boolean,
        context: Context? = null,
        onDeleted: () -> Unit
    ) {
        val state = uiState.value
        val account = state.account ?: return
        viewModelScope.launch {
            val fallback = state.fallbackReassignAccount
            if (reassignToFallback && fallback != null) {
                moneyRepository.reassignAndDeleteAccount(account.id, fallback.id)
            } else {
                if (context != null) {
                    val recurringIds = moneyRepository.getRecurringTransactionIdsForAccount(account.id)
                    RecurringExpenseScheduler.cancelAll(context, recurringIds)
                }
                moneyRepository.deleteAccount(account)
            }
            _isDeleteDialogOpen.value = false
            onDeleted()
        }
    }

    fun onDeleteTransaction(transactionId: Long, context: Context? = null) {
        viewModelScope.launch {
            moneyRepository.deleteTransactionById(transactionId)
            if (context != null) {
                RecurringExpenseScheduler.cancelTrigger(context, transactionId)
            }
        }
    }

    fun onReconcileBalance(actualBalance: Double) {
        val state = uiState.value
        val account = state.account ?: return
        val delta = actualBalance - state.currentBalance
        if (!delta.isFinite() || abs(delta) < 0.005) {
            _isReconcileDialogOpen.value = false
            return
        }
        viewModelScope.launch {
            val tx = TransactionEntity(
                accountId = account.id,
                amount = abs(delta),
                type = if (delta > 0.0) TransactionType.INCOME else TransactionType.EXPENSE,
                timestamp = System.currentTimeMillis(),
                name = "Balance reconciliation",
                note = "Balance reconciliation",
                status = TransactionStatus.SETTLED,
                isExcludedFromBudget = true
            )
            moneyRepository.insertTransaction(tx)
            _isReconcileDialogOpen.value = false
        }
    }

    private fun buildAccountDetailState(
        account: AccountEntity,
        allAccounts: List<AccountEntity>,
        allTransactions: List<TransactionEntity>,
        categories: List<CategoryEntity>,
        controls: AccountDetailControls
    ): AccountDetailUiState {
        val today = LocalDate.now(zoneId)
        val currentMonth = YearMonth.from(today)
        val currency = account.currency
        val subtype = AccountSubtype.fromLabelOrType(account.subtypeLabel, account.type)
        val headerSubtitle = buildString {
            append(subtype.label)
            append(" · ")
            append(currency)
            if (account.isFavorite) append(" · default")
        }

        val accountTxs = allTransactions.filter {
            it.accountId == account.id || it.toAccountId == account.id
        }
        val currentBalance = MoneyCalculationEngine.calculateAccountBalance(account, accountTxs)

        val earliestSettledEpoch = accountTxs
            .filter { it.status == TransactionStatus.SETTLED }
            .minOfOrNull { it.timestamp }

        val bounds = resolvePeriodBounds(
            period = controls.selectedPeriod,
            offset = 0,
            earliestTransactionEpoch = earliestSettledEpoch,
            referenceDate = today,
            zoneId = zoneId,
            firstDayOfWeek = preferencesRepository.preferences.value.firstDayOfWeek
        )

        val priorTxs = accountTxs.filter { it.timestamp < bounds.chartRange.startEpoch }
        val openingBalancePeriod = MoneyCalculationEngine.calculateAccountBalance(account, priorTxs)
        val stepPoints = MoneyCalculationEngine.generateStepLinePoints(
            openingBalance = openingBalancePeriod,
            transactions = accountTxs,
            period = bounds.chartRange,
            targetAccountId = account.id,
            zoneId = zoneId
        )

        var periodIn = 0.0
        var periodOut = 0.0
        var periodMovedOut = 0.0
        for (tx in accountTxs) {
            if (tx.status != TransactionStatus.SETTLED) continue
            if (tx.timestamp !in bounds.chartRange.startEpoch..bounds.chartRange.endEpoch) continue
            val amt = safeAmount(tx.amount)
            when (tx.type) {
                TransactionType.INCOME -> if (tx.accountId == account.id) periodIn += amt
                TransactionType.EXPENSE -> if (tx.accountId == account.id) periodOut += amt
                TransactionType.TRANSFER -> {
                    if (tx.accountId == account.id && tx.toAccountId != account.id) {
                        periodMovedOut += amt
                    } else if (tx.toAccountId == account.id && tx.accountId != account.id) {
                        periodIn += amt
                    }
                }
            }
        }

        val sixMonthBars = buildSixMonthBars(account.id, accountTxs, currentMonth)
        val currentBar = sixMonthBars.lastOrNull()
        val netThisMonth = (currentBar?.totalIn ?: 0.0) - (currentBar?.totalOut ?: 0.0)
        val netPrefix = if (netThisMonth >= 0.0) "+" else "-"
        val netThisMonthText = "net $netPrefix${MoneyFormatter.formatCurrency(abs(netThisMonth), currency)} this month"

        val openedEpoch = if (account.openedAt > 0L) account.openedAt else System.currentTimeMillis()
        val openedDateFormatted = Instant.ofEpochMilli(openedEpoch)
            .atZone(zoneId)
            .toLocalDate()
            .format(openedDateFormatter)

        val dayGroups = buildDayGroups(
            account = account,
            allAccounts = allAccounts,
            accountTxs = accountTxs,
            categories = categories
        )

        val fallbackAccount = allAccounts.firstOrNull { it.id != account.id }

        return AccountDetailUiState(
            isLoading = false,
            accountNotFound = false,
            account = account,
            subtypeLabel = subtype.label,
            headerSubtitle = headerSubtitle,
            currentBalance = currentBalance,
            currentBalanceFormatted = MoneyFormatter.formatCurrency(currentBalance, currency),
            selectedPeriod = controls.selectedPeriod,
            stepPoints = stepPoints,
            chartMinBalance = stepPoints.firstOrNull()?.periodMin ?: openingBalancePeriod,
            chartMaxBalance = stepPoints.firstOrNull()?.periodMax ?: openingBalancePeriod,
            periodStartLabel = bounds.startDate.format(shortDateFormatter),
            periodEndLabel = bounds.chartEndDate.format(shortDateFormatter),
            periodInFormatted = MoneyFormatter.formatCurrency(periodIn, currency),
            periodOutFormatted = MoneyFormatter.formatCurrency(periodOut, currency),
            periodMovedOutFormatted = MoneyFormatter.formatCurrency(periodMovedOut, currency),
            sixMonthBars = sixMonthBars,
            netThisMonthFormatted = netThisMonthText,
            openingBalanceFormatted = MoneyFormatter.formatCurrency(account.initialBalance, currency),
            openedDateFormatted = openedDateFormatted,
            dayGroups = dayGroups,
            totalTransactionCount = accountTxs.size,
            fallbackReassignAccount = fallbackAccount,
            isActionsSheetOpen = controls.isActionsSheetOpen,
            isPeriodSheetOpen = controls.isPeriodSheetOpen,
            isDeleteDialogOpen = controls.isDeleteDialogOpen,
            isReconcileDialogOpen = controls.isReconcileDialogOpen
        )
    }

    private fun buildSixMonthBars(
        accountId: Long,
        accountTxs: List<TransactionEntity>,
        currentMonth: YearMonth
    ): List<AccountSixMonthBar> {
        val startMonth = currentMonth.minusMonths(5)
        val buckets = LinkedHashMap<YearMonth, Pair<Double, Double>>(6)
        var cursor = startMonth
        while (!cursor.isAfter(currentMonth)) {
            buckets[cursor] = 0.0 to 0.0
            cursor = cursor.plusMonths(1)
        }

        for (tx in accountTxs) {
            if (tx.status != TransactionStatus.SETTLED) continue
            val ym = YearMonth.from(Instant.ofEpochMilli(tx.timestamp).atZone(zoneId).toLocalDate())
            val pair = buckets[ym] ?: continue
            val amt = safeAmount(tx.amount)
            when (tx.type) {
                TransactionType.INCOME -> if (tx.accountId == accountId) {
                    buckets[ym] = (pair.first + amt) to pair.second
                }
                TransactionType.EXPENSE -> if (tx.accountId == accountId) {
                    buckets[ym] = pair.first to (pair.second + amt)
                }
                TransactionType.TRANSFER -> {
                    if (tx.accountId == accountId && tx.toAccountId != accountId) {
                        buckets[ym] = pair.first to (pair.second + amt)
                    } else if (tx.toAccountId == accountId && tx.accountId != accountId) {
                        buckets[ym] = (pair.first + amt) to pair.second
                    }
                }
            }
        }

        return buckets.entries.map { (ym, totals) ->
            AccountSixMonthBar(
                yearMonth = ym,
                monthLabel = ym.format(shortMonthFormatter),
                totalIn = totals.first,
                totalOut = totals.second
            )
        }
    }

    private fun buildDayGroups(
        account: AccountEntity,
        allAccounts: List<AccountEntity>,
        accountTxs: List<TransactionEntity>,
        categories: List<CategoryEntity>
    ): List<AccountLedgerDayGroupUiModel> {
        if (accountTxs.isEmpty()) return emptyList()

        val accountMap = allAccounts.associateBy { it.id }
        val categoryMap = categories.associateBy { it.id }
        val currency = account.currency

        // Compute running balance per day chronologically ascending from initialBalance
        val sortedAsc = accountTxs.sortedWith(compareBy<TransactionEntity> { it.timestamp }.thenBy { it.id })
        val byDateAsc = sortedAsc.groupBy {
            Instant.ofEpochMilli(it.timestamp).atZone(zoneId).toLocalDate()
        }

        var runningBalance = account.initialBalance
        val dayEndBalances = mutableMapOf<LocalDate, Pair<Double, Double>>() // dayNet to balanceAfter

        for ((date, txsOnDay) in byDateAsc) {
            var dayNet = 0.0
            for (tx in txsOnDay) {
                if (tx.status != TransactionStatus.SETTLED) continue
                dayNet += signedDeltaForAccount(account.id, tx)
            }
            runningBalance += dayNet
            dayEndBalances[date] = dayNet to runningBalance
        }

        // Emit most recent day first, transactions within day most recent first
        return byDateAsc.entries
            .sortedByDescending { it.key }
            .map { (date, txsOnDay) ->
                val (dayNet, balanceAfter) = dayEndBalances[date] ?: (0.0 to runningBalance)
                val netStr = MoneyFormatter.formatSignedDelta(dayNet, currency)
                val afterStr = MoneyFormatter.formatCurrency(balanceAfter, currency)
                val rows = txsOnDay
                    .sortedWith(compareByDescending<TransactionEntity> { it.timestamp }.thenByDescending { it.id })
                    .map { tx ->
                        val signedDelta = signedDeltaForAccount(account.id, tx)
                        val category = tx.categoryId?.let { categoryMap[it] }
                        val timeStr = MoneyFormatter.formatTime(
                            Instant.ofEpochMilli(tx.timestamp).atZone(zoneId).toLocalTime(),
                            use24HourTime = preferencesRepository.preferences.value.use24HourTime
                        )

                        val transferDirectionLabel = if (tx.type == TransactionType.TRANSFER) {
                            if (tx.accountId == account.id) {
                                val dest = accountMap[tx.toAccountId]?.name ?: "Account"
                                "Transfer → $dest"
                            } else {
                                val src = accountMap[tx.accountId]?.name ?: "Account"
                                "Transfer ← $src"
                            }
                        } else {
                            null
                        }

                        val title = when {
                            !tx.name.isNullOrBlank() -> tx.name
                            !tx.note.isNullOrBlank() -> tx.note
                            transferDirectionLabel != null -> transferDirectionLabel
                            category != null -> category.name
                            tx.type == TransactionType.INCOME -> "Income"
                            else -> "Expense"
                        }

                        val categoryLabel = when {
                            category != null -> category.name
                            transferDirectionLabel != null -> transferDirectionLabel
                            else -> "Uncategorized"
                        }
                        val statusPrefix = if (tx.status != TransactionStatus.SETTLED) "${tx.status.name.lowercase().replaceFirstChar { it.uppercase() }} · " else ""
                        val subtitle = "$statusPrefix$categoryLabel · $timeStr · ${account.name}"

                        AccountLedgerRowUiModel(
                            id = tx.id,
                            title = title,
                            subtitle = subtitle,
                            iconName = category?.iconName ?: if (tx.type == TransactionType.TRANSFER) "WalletMoney" else "Other",
                            iconColorHex = category?.colorHex ?: 0xFF8E92A2,
                            amountFormatted = MoneyFormatter.formatSignedDelta(signedDelta, currency),
                            isPositive = signedDelta > 0.0,
                            isPending = tx.status != TransactionStatus.SETTLED
                        )
                    }

                AccountLedgerDayGroupUiModel(
                    date = date,
                    dateHeaderLabel = date.format(dayHeaderFormatter),
                    summaryRightLabel = "$netStr · $afterStr after",
                    transactions = rows
                )
            }
    }

    private fun signedDeltaForAccount(accountId: Long, tx: TransactionEntity): Double {
        val amt = safeAmount(tx.amount)
        return when (tx.type) {
            TransactionType.INCOME -> if (tx.accountId == accountId) amt else 0.0
            TransactionType.EXPENSE -> if (tx.accountId == accountId) -amt else 0.0
            TransactionType.TRANSFER -> when {
                tx.accountId == accountId && tx.toAccountId != accountId -> -amt
                tx.toAccountId == accountId && tx.accountId != accountId -> amt
                else -> 0.0
            }
        }
    }

    private fun safeAmount(value: Double): Double {
        return if (value.isFinite() && value > 0.0) value else 0.0
    }

    companion object {
        fun provideFactory(
            accountId: Long,
            moneyRepository: MoneyRepository,
            preferencesRepository: com.personalvault.data.preferences.AppPreferencesRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return AccountDetailViewModel(accountId, moneyRepository, preferencesRepository) as T
            }
        }
    }
}

