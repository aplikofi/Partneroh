package com.personalvault.ui.navigation

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import com.personalvault.data.local.model.TransactionType

sealed class Screen(val route: String, val title: String) {
    data object Today : Screen("today", "Today")
    data object Habits : Screen("habits", "Habits")
    data object Tasks : Screen("tasks", "Tasks")
    data object Statistics : Screen("statistics", "Statistics")
    data object TasksHabits : Screen("tasks_habits", "Today") // backward compatibility route
    data object Money : Screen("money", "Money")
    data object Alarms : Screen("alarms", "Alarms")
    data object Timer : Screen("timer", "Egg Timer")
    data object Pomodoro : Screen("timer", "Egg Timer")
    data object Diary : Screen("diary", "Diary")

    // Creation form routes
    data object NewTask : Screen("new_task", "New Task")
    data object NewHabit : Screen("new_habit", "New Habit")
    data object NewPeriodicTask : Screen("new_periodic_task", "New Periodic Task")

    // Settings routes
    data object Settings : Screen("settings?openBackups={openBackups}", "Settings") {
        fun createRoute(openBackups: Boolean = false): String =
            if (openBackups) "settings?openBackups=true" else "settings"
    }
    data object SortingSettings : Screen("sorting_settings", "Sorting Settings")
    data object Categories : Screen("categories", "Categories")
    data object NewCategory : Screen("new_category", "New Category")
    data object CustomizeOverview : Screen("customize_overview", "Customize overview")

    companion object {
        fun moneyRouteForDefault(defaultScreen: String): String {
            return when (defaultScreen) {
                "Transactions" -> Transactions.createRoute()
                "Accounts" -> Accounts.route
                "Budgets" -> Budgets.route
                else -> Money.route
            }
        }

        fun habitsRouteForDefault(defaultScreen: String): String {
            return if (defaultScreen == "Habits") Habits.route else Today.route
        }
    }

    // Money routes
    data object Budgets : Screen("money_budgets", "Budgets")
    data object EditBudget : Screen(
        "edit_budget?budgetId={budgetId}&suggestedCategoryId={suggestedCategoryId}",
        "Edit budget"
    ) {
        fun createRoute(
            budgetId: Long? = null,
            suggestedCategoryId: Long? = null
        ): String {
            val params = buildList {
                if (budgetId != null) add("budgetId=$budgetId")
                if (suggestedCategoryId != null) add("suggestedCategoryId=$suggestedCategoryId")
            }.joinToString("&")
            return if (params.isNotEmpty()) "edit_budget?$params" else "edit_budget"
        }
    }
    data object Debts : Screen("money_debts", "Debts & Loans")
    data object EditDebt : Screen("edit_debt?debtId={debtId}", "Edit debt") {
        fun createRoute(debtId: Long? = null): String {
            return if (debtId != null) "edit_debt?debtId=$debtId" else "edit_debt"
        }
    }
    data object Transactions : Screen(
        "money_transactions?tab={tab}&monthOffset={monthOffset}",
        "Transactions"
    ) {
        fun createRoute(
            tab: String = "TRANSACTIONS",
            monthOffset: Int = 0
        ): String = "money_transactions?tab=$tab&monthOffset=$monthOffset"
    }
    data object Accounts : Screen("money_accounts", "Accounts")
    data object AccountDetail : Screen("account_detail/{accountId}", "Account") {
        fun createRoute(accountId: Long): String = "account_detail/$accountId"
    }
    data object EditAccount : Screen("edit_account?accountId={accountId}", "Edit account") {
        fun createRoute(accountId: Long? = null): String {
            return if (accountId != null) "edit_account?accountId=$accountId" else "edit_account"
        }
    }
    data object EditTransaction : Screen(
        "edit_transaction?type={type}&accountId={accountId}&transactionId={transactionId}",
        "Edit transaction"
    ) {
        fun createRoute(
            initialType: TransactionType = TransactionType.EXPENSE,
            initialAccountId: Long? = null,
            transactionId: Long? = null
        ): String {
            val params = buildList {
                add("type=${initialType.name}")
                if (initialAccountId != null) add("accountId=$initialAccountId")
                if (transactionId != null) add("transactionId=$transactionId")
            }.joinToString("&")
            return "edit_transaction?$params"
        }
    }
}

data class BottomNavItem(
    val screen: Screen,
    val icon: ImageVector
)

// Clean, lightweight vector icons without bulky external dependencies
object AppIcons {
    val Today: ImageVector by lazy {
        ImageVector.Builder(
            name = "Today",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(19f, 3f)
                horizontalLineTo(18f)
                verticalLineTo(1f)
                horizontalLineTo(16f)
                verticalLineTo(3f)
                horizontalLineTo(8f)
                verticalLineTo(1f)
                horizontalLineTo(6f)
                verticalLineTo(3f)
                horizontalLineTo(5f)
                curveTo(3.89f, 3f, 3.01f, 3.9f, 3.01f, 5f)
                lineTo(3f, 19f)
                curveTo(3f, 20.1f, 3.89f, 21f, 5f, 21f)
                horizontalLineTo(19f)
                curveTo(20.1f, 21f, 21f, 20.1f, 21f, 19f)
                verticalLineTo(5f)
                curveTo(21f, 3.9f, 20.1f, 3f, 19f, 3f)
                close()
                moveTo(19f, 19f)
                horizontalLineTo(5f)
                verticalLineTo(8f)
                horizontalLineTo(19f)
                verticalLineTo(19f)
                close()
            }
        }.build()
    }

    val Habits: ImageVector by lazy {
        ImageVector.Builder(
            name = "Habits",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(3f, 13f)
                horizontalLineTo(5f)
                verticalLineTo(11f)
                horizontalLineTo(3f)
                verticalLineTo(13f)
                close()
                moveTo(3f, 17f)
                horizontalLineTo(5f)
                verticalLineTo(15f)
                horizontalLineTo(3f)
                verticalLineTo(17f)
                close()
                moveTo(3f, 9f)
                horizontalLineTo(5f)
                verticalLineTo(7f)
                horizontalLineTo(3f)
                verticalLineTo(9f)
                close()
                moveTo(7f, 13f)
                horizontalLineTo(21f)
                verticalLineTo(11f)
                horizontalLineTo(7f)
                verticalLineTo(13f)
                close()
                moveTo(7f, 17f)
                horizontalLineTo(21f)
                verticalLineTo(15f)
                horizontalLineTo(7f)
                verticalLineTo(17f)
                close()
                moveTo(7f, 7f)
                verticalLineTo(9f)
                horizontalLineTo(21f)
                verticalLineTo(7f)
                horizontalLineTo(7f)
                close()
            }
        }.build()
    }

    val Tasks: ImageVector by lazy {
        ImageVector.Builder(
            name = "Tasks",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(19f, 3f)
                horizontalLineTo(5f)
                curveTo(3.9f, 3f, 3f, 3.9f, 3f, 5f)
                verticalLineTo(19f)
                curveTo(3f, 20.1f, 3.9f, 21f, 5f, 21f)
                horizontalLineTo(19f)
                curveTo(20.1f, 21f, 21f, 20.1f, 21f, 19f)
                verticalLineTo(5f)
                curveTo(21f, 3.9f, 20.1f, 3f, 19f, 3f)
                close()
                moveTo(10f, 17f)
                lineTo(5f, 12f)
                lineTo(6.41f, 10.59f)
                lineTo(10f, 14.17f)
                lineTo(17.59f, 6.58f)
                lineTo(19f, 8f)
                lineTo(10f, 17f)
                close()
            }
        }.build()
    }

    val TasksHabits: ImageVector = Tasks

    val Money: ImageVector by lazy {
        ImageVector.Builder(
            name = "Money",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(13.66f, 7f)
                curveTo(13.1f, 5.82f, 11.9f, 5f, 10.5f, 5f)
                horizontalLineTo(6f)
                verticalLineTo(3f)
                horizontalLineTo(18f)
                verticalLineTo(5f)
                horizontalLineTo(14.74f)
                curveTo(15.22f, 5.58f, 15.58f, 6.26f, 15.79f, 7f)
                horizontalLineTo(18f)
                verticalLineTo(9f)
                horizontalLineTo(16f)
                curveTo(15.73f, 11.8f, 13.37f, 14f, 10.5f, 14f)
                horizontalLineTo(9.77f)
                lineTo(16.5f, 21f)
                horizontalLineTo(13.73f)
                lineTo(7f, 14f)
                verticalLineTo(12f)
                horizontalLineTo(10.5f)
                curveTo(12.26f, 12f, 13.72f, 10.7f, 13.96f, 9f)
                horizontalLineTo(6f)
                verticalLineTo(7f)
                horizontalLineTo(13.66f)
                close()
            }
        }.build()
    }

    val Alarm: ImageVector by lazy {
        ImageVector.Builder(
            name = "Alarm",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(22f, 5.72f)
                lineTo(17.4f, 1.86f)
                lineTo(16.11f, 3.39f)
                lineTo(20.71f, 7.25f)
                lineTo(22f, 5.72f)
                close()
                moveTo(7.88f, 3.39f)
                lineTo(6.6f, 1.86f)
                lineTo(2f, 5.71f)
                lineTo(3.29f, 7.24f)
                lineTo(7.88f, 3.39f)
                close()
                moveTo(12.5f, 8f)
                horizontalLineTo(11f)
                verticalLineTo(14f)
                lineTo(15.75f, 16.85f)
                lineTo(16.5f, 15.62f)
                lineTo(12.5f, 13.25f)
                verticalLineTo(8f)
                close()
                moveTo(12f, 4f)
                curveTo(7.03f, 4f, 3f, 8.03f, 3f, 13f)
                curveTo(3f, 17.97f, 7.02f, 22f, 12f, 22f)
                curveTo(16.97f, 22f, 21f, 17.97f, 21f, 13f)
                curveTo(21f, 8.03f, 16.97f, 4f, 12f, 4f)
                close()
                moveTo(12f, 20f)
                curveTo(8.13f, 20f, 5f, 16.87f, 5f, 13f)
                curveTo(5f, 9.13f, 8.13f, 6f, 12f, 6f)
                curveTo(15.87f, 6f, 19f, 9.13f, 19f, 13f)
                curveTo(19f, 16.87f, 15.87f, 20f, 12f, 20f)
                close()
            }
        }.build()
    }

    val Timer: ImageVector by lazy {
        ImageVector.Builder(
            name = "Timer",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(15f, 1f)
                horizontalLineTo(9f)
                verticalLineTo(3f)
                horizontalLineTo(15f)
                verticalLineTo(1f)
                close()
                moveTo(11f, 14f)
                horizontalLineTo(13f)
                verticalLineTo(8f)
                horizontalLineTo(11f)
                verticalLineTo(14f)
                close()
                moveTo(19.03f, 7.39f)
                lineTo(20.45f, 5.97f)
                curveTo(20.02f, 5.46f, 19.55f, 4.98f, 19.04f, 4.56f)
                lineTo(17.62f, 5.98f)
                curveTo(16.07f, 4.74f, 14.12f, 4f, 12f, 4f)
                curveTo(7.03f, 4f, 3f, 8.03f, 3f, 13f)
                curveTo(3f, 17.97f, 7.02f, 22f, 12f, 22f)
                curveTo(16.97f, 22f, 21f, 17.97f, 21f, 13f)
                curveTo(21f, 10.88f, 20.26f, 8.93f, 19.03f, 7.39f)
                close()
                moveTo(12f, 20f)
                curveTo(8.13f, 20f, 5f, 16.87f, 5f, 13f)
                curveTo(5f, 9.13f, 8.13f, 6f, 12f, 6f)
                curveTo(15.87f, 6f, 19f, 9.13f, 19f, 13f)
                curveTo(19f, 16.87f, 15.87f, 20f, 12f, 20f)
                close()
            }
        }.build()
    }

    val Diary: ImageVector by lazy {
        ImageVector.Builder(
            name = "Diary",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(18f, 2f)
                horizontalLineTo(6f)
                curveTo(4.9f, 2f, 4f, 2.9f, 4f, 4f)
                verticalLineTo(20f)
                curveTo(4f, 21.1f, 4.9f, 22f, 6f, 22f)
                horizontalLineTo(18f)
                curveTo(19.1f, 22f, 20f, 21.1f, 20f, 20f)
                verticalLineTo(4f)
                curveTo(20f, 2.9f, 19.1f, 2f, 18f, 2f)
                close()
                moveTo(6f, 4f)
                horizontalLineTo(11f)
                verticalLineTo(9f)
                lineTo(8.5f, 7.5f)
                lineTo(6f, 9f)
                verticalLineTo(4f)
                close()
                moveTo(18f, 20f)
                horizontalLineTo(6f)
                verticalLineTo(19f)
                horizontalLineTo(18f)
                verticalLineTo(20f)
                close()
            }
        }.build()
    }

    val CenterPlus: ImageVector by lazy {
        ImageVector.Builder(
            name = "CenterPlus",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(19f, 13f)
                horizontalLineTo(13f)
                verticalLineTo(19f)
                horizontalLineTo(11f)
                verticalLineTo(13f)
                horizontalLineTo(5f)
                verticalLineTo(11f)
                horizontalLineTo(11f)
                verticalLineTo(5f)
                horizontalLineTo(13f)
                verticalLineTo(11f)
                horizontalLineTo(19f)
                verticalLineTo(13f)
                close()
            }
        }.build()
    }

    val Statistics: ImageVector by lazy {
        ImageVector.Builder(
            name = "Statistics",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(19f, 3f)
                horizontalLineTo(5f)
                curveTo(3.9f, 3f, 3f, 3.9f, 3f, 5f)
                verticalLineTo(19f)
                curveTo(3f, 20.1f, 3.9f, 21f, 5f, 21f)
                horizontalLineTo(19f)
                curveTo(20.1f, 21f, 21f, 20.1f, 21f, 19f)
                verticalLineTo(5f)
                curveTo(21f, 3.9f, 20.1f, 3f, 19f, 3f)
                close()
                moveTo(9f, 17f)
                horizontalLineTo(7f)
                verticalLineTo(10f)
                horizontalLineTo(9f)
                verticalLineTo(17f)
                close()
                moveTo(13f, 17f)
                horizontalLineTo(11f)
                verticalLineTo(7f)
                horizontalLineTo(13f)
                verticalLineTo(17f)
                close()
                moveTo(17f, 17f)
                horizontalLineTo(15f)
                verticalLineTo(13f)
                horizontalLineTo(17f)
                verticalLineTo(17f)
                close()
            }
        }.build()
    }
}

val leftNavItems = listOf(
    BottomNavItem(Screen.Today, AppIcons.Today),
    BottomNavItem(Screen.Habits, AppIcons.Habits)
)

val rightNavItems = listOf(
    BottomNavItem(Screen.Tasks, AppIcons.Tasks),
    BottomNavItem(Screen.Statistics, AppIcons.Statistics)
)

val bottomNavItems = leftNavItems + rightNavItems
