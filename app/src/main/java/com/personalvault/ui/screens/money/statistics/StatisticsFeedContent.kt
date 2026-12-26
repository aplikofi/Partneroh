package com.personalvault.ui.screens.money.statistics

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personalvault.data.local.model.TransactionType
import com.personalvault.ui.screens.money.MoneyIcons
import com.personalvault.ui.screens.money.components.OverviewCardContainer
import com.personalvault.ui.screens.money.transactions.ChangesDirectionFilter
import com.personalvault.ui.screens.money.transactions.StatisticsUiState
import com.personalvault.ui.theme.CrispWhite
import com.personalvault.ui.theme.ElevatedSteel
import com.personalvault.ui.theme.FocusEmerald
import com.personalvault.ui.theme.OnPrimaryMint
import com.personalvault.ui.theme.SlateGray
import java.time.LocalDate

@Composable
fun StatisticsFeedContent(
    state: StatisticsUiState,
    hasAnyFilterActive: Boolean,
    onToggleWhereItWentMode: (TransactionType) -> Unit,
    onDrillDownCategory: (Long?, TransactionType) -> Unit,
    onDrillDownDate: (LocalDate) -> Unit,
    onToggleChangesDirection: (ChangesDirectionFilter) -> Unit,
    onOpenReportSheet: () -> Unit,
    onDismissReportSheet: () -> Unit,
    onEditExpense: (accountId: Long, transactionId: Long) -> Unit,
    onAccountClick: (Long) -> Unit,
    onAddTransaction: () -> Unit,
    onClearFilters: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!state.hasAnySettledActivity) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            OverviewCardContainer {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(ElevatedSteel),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = MoneyIcons.BudgetsBars,
                            contentDescription = "No statistics",
                            tint = SlateGray,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = if (hasAnyFilterActive) {
                            "No matching statistics"
                        } else {
                            "No settled activity in ${state.periodLabel}"
                        },
                        color = CrispWhite,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (hasAnyFilterActive) {
                            "Try clearing active search or filters to see your full period breakdown."
                        } else {
                            "Settled expenses, income, and transfers will power your analytics cards here."
                        },
                        color = SlateGray,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = if (hasAnyFilterActive) onClearFilters else onAddTransaction,
                        shape = RoundedCornerShape(100.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = FocusEmerald,
                            contentColor = OnPrimaryMint
                        )
                    ) {
                        Text(
                            text = if (hasAnyFilterActive) "Clear filters" else "+ Add transaction",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 6.dp,
            bottom = 96.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Net & Savings Rate Card
        item(key = "stats_net_savings") {
            NetSavingsCard(
                summary = state.netSummary,
                currency = state.primaryCurrency
            )
        }

        // 2. Interactive Period Report Banner Card
        item(key = "stats_report_banner") {
            PeriodReportBannerCard(
                periodLabel = state.periodLabel,
                onClick = onOpenReportSheet
            )
        }

        // 3. Cash Flow Card (Running Net + Spending Bars)
        item(key = "stats_cash_flow") {
            StatisticsCashFlowCard(
                cashFlow = state.cashFlow,
                currency = state.primaryCurrency
            )
        }

        // 4. Income to Spending Sankey Flow Card
        item(key = "stats_income_to_spending") {
            IncomeToSpendingCard(
                flow = state.incomeToSpending,
                currency = state.primaryCurrency
            )
        }

        // 5. Where It Went Donut Ring + Interactive Category Rows
        item(key = "stats_where_it_went") {
            WhereItWentCard(
                breakdown = state.categoryBreakdown,
                activeMode = state.whereItWentMode,
                currency = state.primaryCurrency,
                onSelectMode = onToggleWhereItWentMode,
                onCategoryClick = { catId ->
                    onDrillDownCategory(catId, state.whereItWentMode)
                }
            )
        }

        // 6. Spending Rhythm Sun-Sat Heatmap Calendar
        item(key = "stats_spending_rhythm") {
            SpendingRhythmCard(
                rhythm = state.spendingRhythm,
                onDayClick = onDrillDownDate
            )
        }

        // 7. When You Spend (Weekday Averages & Time of Day)
        item(key = "stats_when_you_spend") {
            WhenYouSpendCard(
                patterns = state.timePatterns,
                currency = state.primaryCurrency
            )
        }

        // 8. What Changed (Period vs Prior Period Deltas)
        item(key = "stats_what_changed") {
            WhatChangedCard(
                changes = state.periodChanges,
                directionFilter = state.changesDirectionFilter,
                currency = state.primaryCurrency,
                onToggleDirection = onToggleChangesDirection
            )
        }

        // 9. Expense Patterns (Average, Small Tickets, Most Frequent, Largest 3)
        item(key = "stats_expense_patterns") {
            ExpensePatternsCard(
                patterns = state.expensePatterns,
                currency = state.primaryCurrency,
                onEditExpense = onEditExpense
            )
        }

        // 10. Flow by Account + Transfer Exclusion Summary
        item(key = "stats_flow_by_account") {
            FlowByAccountCard(
                accountFlows = state.accountFlows,
                currency = state.primaryCurrency,
                onAccountClick = onAccountClick
            )
        }
    }

    if (state.isReportSheetOpen) {
        PeriodReportBottomSheet(
            state = state,
            onDismiss = onDismissReportSheet
        )
    }
}

