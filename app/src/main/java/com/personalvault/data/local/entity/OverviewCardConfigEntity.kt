package com.personalvault.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class OverviewCardKey(
    val title: String,
    val description: String
) {
    TOTAL_BALANCE(
        title = "Total Balance",
        description = "Everything in your total, and where it is heading."
    ),
    MONTH_PACE(
        title = "This month so far",
        description = "How this month is going so far."
    ),
    ACCOUNTS(
        title = "Accounts",
        description = "Each account, and how it moved this month."
    ),
    CASH_FLOW(
        title = "Cash flow",
        description = "Money in, money out, and what is left."
    ),
    CATEGORIES(
        title = "Categories",
        description = "Where the money went."
    ),
    BUDGETS(
        title = "Budgets",
        description = "How each budget is doing this cycle."
    ),
    SCHEDULED(
        title = "Scheduled",
        description = "What is due in the next 30 days."
    ),
    PENDING(
        title = "Pending",
        description = "Entries not counted in any balance yet."
    ),
    SAVINGS_GOALS(
        title = "Savings goals",
        description = "How close each goal is."
    ),
    NET_WORTH(
        title = "Net worth",
        description = "What you own minus what you owe, across all your accounts."
    );

    companion object {
        fun fromKey(key: String): OverviewCardKey? = entries.firstOrNull { it.name == key }

        fun defaultConfigs(): List<OverviewCardConfigEntity> {
            return entries.mapIndexed { index, cardKey ->
                OverviewCardConfigEntity(
                    cardKey = cardKey.name,
                    isVisible = true,
                    sortOrder = index
                )
            }
        }
    }
}

@Entity(tableName = "overview_card_configs")
data class OverviewCardConfigEntity(
    @PrimaryKey
    val cardKey: String,
    val isVisible: Boolean = true,
    val sortOrder: Int
)

