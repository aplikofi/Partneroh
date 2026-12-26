package com.personalvault.ui.screens.money

import com.personalvault.data.local.entity.OverviewCardConfigEntity
import com.personalvault.data.local.entity.OverviewCardKey
import com.personalvault.data.local.model.AccountType
import com.personalvault.data.local.model.TransactionType
import com.personalvault.domain.engine.BalanceDataPoint
import com.personalvault.domain.engine.MonthlyCashFlowBar
import com.personalvault.ui.screens.money.components.PeriodFilter

data class TotalBalanceUiState(
    val selectedPeriod: PeriodFilter = PeriodFilter.THIS_MONTH,
    val periodOffset: Int = 0,
    val periodLabel: String = "",
    val canNavigateBack: Boolean = true,
    val canNavigateForward: Boolean = false,
    val currencyCode: String = "INR",
    val displayBalance: Double = 0.0,
    val displayBalanceFormatted: String = MoneyFormatter.formatCurrency(0.0),
    val periodDelta: Double = 0.0,
    val periodDeltaFormatted: String? = null,
    val periodDeltaDateLabel: String = "",
    val stepPoints: List<BalanceDataPoint> = emptyList(),
    val chartMinBalance: Double = 0.0,
    val chartMaxBalance: Double = 0.0,
    val openingBalanceFormatted: String = MoneyFormatter.formatCurrency(0.0),
    val openingDateLabel: String = "",
    val lowestBalanceFormatted: String = MoneyFormatter.formatCurrency(0.0),
    val lowestDateLabel: String = "",
    val highestBalanceFormatted: String = MoneyFormatter.formatCurrency(0.0),
    val highestDateLabel: String = "",
    val scheduledNoticeText: String? = null,
    val isPeriodSheetOpen: Boolean = false
)

enum class PaceComparisonSentiment {
    BETTER,
    WORSE,
    NEUTRAL
}

data class MonthPaceUiState(
    val daysElapsed: Int = 1,
    val totalDaysInMonth: Int = 30,
    val comparisonBadgeText: String = "",
    val sentiment: PaceComparisonSentiment = PaceComparisonSentiment.NEUTRAL,
    val dayProgressFraction: Float = 0f,
    val spendProgressFraction: Float = 0f,
    val isOverPace: Boolean = false,
    val spentFormatted: String = MoneyFormatter.formatCurrency(0.0),
    val priorSameDaySubtitle: String = "",
    val earnedFormatted: String = MoneyFormatter.formatCurrency(0.0),
    val perDayFormatted: String = MoneyFormatter.formatCurrency(0.0),
    val usualDailySubtitle: String = "",
    val projectedSummaryText: String = ""
)

data class AccountRowUiModel(
    val id: Long,
    val name: String,
    val type: AccountType,
    val iconKey: String,
    val colorArgb: Int,
    val isFavorite: Boolean,
    val isIncludedInTotal: Boolean,
    val subtitle: String,
    val balanceFormatted: String,
    val isNegativeBalance: Boolean,
    val sparklinePoints: List<BalanceDataPoint>,
    val sparklineMin: Double,
    val sparklineMax: Double
)

data class AccountsOverviewUiState(
    val includedCount: Int = 0,
    val excludedCount: Int = 0,
    val subtitle: String = "0 in your total",
    val accounts: List<AccountRowUiModel> = emptyList()
)

data class CashFlowUiState(
    val bars: List<MonthlyCashFlowBar> = emptyList(),
    val selectedBarIndex: Int = 0,
    val selectedMonthFullLabel: String = "",
    val netFormatted: String = MoneyFormatter.formatCurrency(0.0),
    val isNetNegative: Boolean = false,
    val comparisonDeltaFormatted: String? = null,
    val isComparisonPositive: Boolean = true,
    val totalInFormatted: String = MoneyFormatter.formatCurrency(0.0),
    val totalOutFormatted: String = MoneyFormatter.formatCurrency(0.0),
    val inRailFraction: Float = 0f,
    val outRailFraction: Float = 0f
)

enum class CategoryBreakdownTab {
    EXPENSES,
    INCOME
}

data class CategorySpendRowUiModel(
    val categoryId: Long,
    val name: String,
    val iconName: String,
    val colorHex: Long,
    val amountFormatted: String,
    val percentage: Int,
    val fraction: Float
)

data class CategoriesOverviewUiState(
    val monthLabel: String = "",
    val selectedTab: CategoryBreakdownTab = CategoryBreakdownTab.EXPENSES,
    val rows: List<CategorySpendRowUiModel> = emptyList()
)

data class BudgetItemUiModel(
    val id: Long,
    val name: String,
    val spentFormatted: String,
    val limitFormatted: String,
    val progressFraction: Float,
    val isOverBudget: Boolean
)

data class BudgetsOverviewUiState(
    val items: List<BudgetItemUiModel> = emptyList()
)

data class TransactionPreviewItem(
    val id: Long,
    val title: String,
    val accountName: String,
    val dateLabel: String,
    val amountFormatted: String,
    val type: TransactionType
)

data class ScheduledUiState(
    val items: List<TransactionPreviewItem> = emptyList()
)

data class PendingUiState(
    val items: List<TransactionPreviewItem> = emptyList()
)

data class SavingsGoalItemUiModel(
    val id: Long,
    val name: String,
    val savedFormatted: String,
    val targetFormatted: String,
    val progressFraction: Float
)

data class SavingsGoalsUiState(
    val items: List<SavingsGoalItemUiModel> = emptyList()
)

data class NetWorthUiState(
    val netWorthFormatted: String = MoneyFormatter.formatCurrency(0.0),
    val assetsFormatted: String = MoneyFormatter.formatCurrency(0.0),
    val liabilitiesFormatted: String = MoneyFormatter.formatCurrency(0.0),
    val accountCount: Int = 0,
    val excludedAccountsNote: String? = null
)

data class MoneyOverviewUiState(
    val cardConfigs: List<OverviewCardConfigEntity> = OverviewCardKey.defaultConfigs(),
    val totalBalance: TotalBalanceUiState = TotalBalanceUiState(),
    val monthPace: MonthPaceUiState = MonthPaceUiState(),
    val accountsOverview: AccountsOverviewUiState = AccountsOverviewUiState(),
    val cashFlow: CashFlowUiState = CashFlowUiState(),
    val categories: CategoriesOverviewUiState = CategoriesOverviewUiState(),
    val budgets: BudgetsOverviewUiState = BudgetsOverviewUiState(),
    val scheduled: ScheduledUiState = ScheduledUiState(),
    val pending: PendingUiState = PendingUiState(),
    val savingsGoals: SavingsGoalsUiState = SavingsGoalsUiState(),
    val netWorth: NetWorthUiState = NetWorthUiState()
)

