package com.personalvault.ui.navigation

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.personalvault.data.local.model.TransactionType
import com.personalvault.ui.alarm.AlarmsScreen
import com.personalvault.ui.screens.DiaryScreen
import com.personalvault.ui.screens.TimerScreen
import com.personalvault.ui.screens.categories.CategoriesScreen
import com.personalvault.ui.screens.categories.NewCategoryScreen
import com.personalvault.ui.screens.forms.NewHabitScreen
import com.personalvault.ui.screens.forms.NewTaskScreen
import com.personalvault.ui.screens.habits.HabitsScreen
import com.personalvault.ui.screens.money.CustomizeOverviewScreen
import com.personalvault.ui.screens.money.MoneyOverviewScreen
import com.personalvault.ui.screens.money.account.AccountDetailScreen
import com.personalvault.ui.screens.money.account.AccountsListScreen
import com.personalvault.ui.screens.money.account.EditAccountScreen
import com.personalvault.ui.screens.money.budget.BudgetsScreen
import com.personalvault.ui.screens.money.budget.EditBudgetScreen
import com.personalvault.ui.screens.money.debt.DebtsLoansScreen
import com.personalvault.ui.screens.money.debt.EditDebtScreen
import com.personalvault.ui.screens.money.transaction.EditTransactionScreen
import com.personalvault.ui.screens.money.transactions.TransactionsHubScreen
import com.personalvault.ui.screens.money.transactions.TransactionsHubTab
import com.personalvault.ui.screens.settings.SettingsScreen
import com.personalvault.ui.screens.settings.SortingSettingsScreen
import com.personalvault.ui.screens.statistics.StatisticsScreen
import com.personalvault.ui.screens.tasks.TasksScreen
import com.personalvault.ui.screens.today.TodayScreen

@Composable
fun AppNavHost(
    navController: NavHostController,
    onOpenDrawer: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val preferencesRepository = androidx.compose.runtime.remember {
        (context.applicationContext as com.personalvault.PersonalVaultApp).container.preferencesRepository
    }
    val initialStartDestination = androidx.compose.runtime.remember {
        Screen.habitsRouteForDefault(preferencesRepository.preferences.value.habitsDefaultScreen)
    }
    val navigateToModule: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }
    val navigateFromToday: (String) -> Unit = { route ->
        val resolvedRoute = when (route) {
            Screen.Money.route -> Screen.moneyRouteForDefault(
                preferencesRepository.preferences.value.moneyDefaultScreen
            )
            Screen.Today.route -> Screen.habitsRouteForDefault(
                preferencesRepository.preferences.value.habitsDefaultScreen
            )
            else -> route
        }
        if (route in listOf(Screen.Money.route, Screen.Today.route, Screen.Habits.route, Screen.Alarms.route, Screen.Timer.route, Screen.Pomodoro.route)) {
            navigateToModule(resolvedRoute)
        } else {
            navController.navigate(resolvedRoute)
        }
    }

    NavHost(
        navController = navController,
        startDestination = initialStartDestination,
        modifier = modifier
    ) {
        // Main Tabs
        composable(Screen.Today.route) {
            TodayScreen(
                onMenuClick = onOpenDrawer,
                onNavigateToScreen = navigateFromToday
            )
        }
        composable(Screen.Habits.route) {
            HabitsScreen(
                onMenuClick = onOpenDrawer,
                onNavigateToSortingSettings = { navController.navigate(Screen.SortingSettings.route) }
            )
        }
        composable(Screen.Tasks.route) {
            TasksScreen(
                onNavigateToSortingSettings = { navController.navigate(Screen.SortingSettings.route) },
                onNavigateToEditTask = { taskId -> navController.navigate("new_task?taskId=$taskId") },
                onNavigateToEditPeriodicTask = { habitId -> navController.navigate("new_periodic_task?habitId=$habitId") }
            )
        }
        composable(
            route = "statistics?habitId={habitId}",
            arguments = listOf(navArgument("habitId") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            })
        ) { backStackEntry ->
            val habitId = backStackEntry.arguments?.getString("habitId")?.toLongOrNull()
            StatisticsScreen(
                targetHabitId = habitId
            )
        }
        composable(Screen.Statistics.route) {
            StatisticsScreen()
        }
        composable(Screen.Alarms.route) {
            AlarmsScreen(
                onMenuClick = onOpenDrawer,
                onNavigateToModule = navigateToModule
            )
        }
        composable(Screen.TasksHabits.route) {
            TodayScreen(
                onMenuClick = onOpenDrawer,
                onNavigateToScreen = navigateFromToday
            )
        }
        composable(Screen.Money.route) {
            MoneyOverviewScreen(
                onOpenDrawer = onOpenDrawer,
                onNavigateToHabits = { navigateToModule(Screen.Today.route) },
                onNavigateToModule = navigateToModule,
                onNavigateToCustomizeOverview = {
                    navController.navigate(Screen.CustomizeOverview.route)
                },
                onNavigateToTransactions = {
                    navigateToModule(Screen.Transactions.createRoute())
                },
                onNavigateToAccounts = {
                    navigateToModule(Screen.Accounts.route)
                },
                onNavigateToAccountDetail = { accountId ->
                    navController.navigate(Screen.AccountDetail.createRoute(accountId))
                },
                onNavigateToBudgets = {
                    navigateToModule(Screen.Budgets.route)
                },
                onNavigateToEditBudget = { budgetId, suggestedCatId ->
                    navController.navigate(
                        Screen.EditBudget.createRoute(
                            budgetId = budgetId,
                            suggestedCategoryId = suggestedCatId
                        )
                    )
                },
                onNavigateToDebts = {
                    navController.navigate(Screen.Debts.route)
                },
                onNavigateToNewDebt = {
                    navController.navigate(Screen.EditDebt.createRoute())
                },
                onNavigateToEditTransaction = { txType ->
                    navController.navigate(Screen.EditTransaction.createRoute(initialType = txType))
                },
                onNavigateToAddAccount = {
                    navController.navigate(Screen.EditAccount.createRoute())
                }
            )
        }
        composable(
            route = Screen.Transactions.route,
            arguments = listOf(
                navArgument("tab") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = TransactionsHubTab.TRANSACTIONS.name
                },
                navArgument("monthOffset") {
                    type = NavType.IntType
                    defaultValue = 0
                }
            )
        ) { backStackEntry ->
            val tabArg = backStackEntry.arguments?.getString("tab")
            val initialTab = TransactionsHubTab.entries.find { it.name == tabArg }
                ?: TransactionsHubTab.TRANSACTIONS
            val monthOffset = backStackEntry.arguments?.getInt("monthOffset") ?: 0
            TransactionsHubScreen(
                initialTab = initialTab,
                initialMonthOffset = monthOffset,
                onNavigateToHabits = { navigateToModule(Screen.Today.route) },
                onNavigateToModule = navigateToModule,
                onNavigateToOverview = { navigateToModule(Screen.Money.route) },
                onNavigateToAccounts = { navigateToModule(Screen.Accounts.route) },
                onNavigateToBudgets = { navigateToModule(Screen.Budgets.route) },
                onNavigateToAddTransaction = { txType ->
                    navController.navigate(Screen.EditTransaction.createRoute(initialType = txType))
                },
                onNavigateToEditTransaction = { txType, accountId, txId ->
                    navController.navigate(
                        Screen.EditTransaction.createRoute(
                            initialType = txType,
                            initialAccountId = accountId,
                            transactionId = txId
                        )
                    )
                },
                onNavigateToAddAccount = {
                    navController.navigate(Screen.EditAccount.createRoute())
                },
                onNavigateToAccountDetail = { accountId ->
                    navController.navigate(Screen.AccountDetail.createRoute(accountId))
                },
                onNavigateToEditBudget = {
                    navController.navigate(Screen.EditBudget.createRoute())
                },
                onNavigateToNewDebt = {
                    navController.navigate(Screen.EditDebt.createRoute())
                }
            )
        }
        composable(Screen.Accounts.route) {
            AccountsListScreen(
                onOpenDrawer = onOpenDrawer,
                onNavigateToOverview = { navigateToModule(Screen.Money.route) },
                onNavigateToTransactions = {
                    navigateToModule(Screen.Transactions.createRoute())
                },
                onNavigateToBudgets = {
                    navigateToModule(Screen.Budgets.route)
                },
                onNavigateToAccountDetail = { accountId ->
                    navController.navigate(Screen.AccountDetail.createRoute(accountId))
                },
                onAddAccount = {
                    navController.navigate(Screen.EditAccount.createRoute())
                },
                onNavigateToHabits = { navigateToModule(Screen.Today.route) },
                onNavigateToModule = navigateToModule,
                onNavigateToEditTransaction = { txType ->
                    navController.navigate(Screen.EditTransaction.createRoute(initialType = txType))
                },
                onNavigateToEditBudget = {
                    navController.navigate(Screen.EditBudget.createRoute())
                },
                onNavigateToNewDebt = {
                    navController.navigate(Screen.EditDebt.createRoute())
                }
            )
        }
        composable(Screen.Budgets.route) {
            BudgetsScreen(
                onNavigateToHabits = { navigateToModule(Screen.Today.route) },
                onNavigateToModule = navigateToModule,
                onNavigateToOverview = { navigateToModule(Screen.Money.route) },
                onNavigateToTransactions = { navigateToModule(Screen.Transactions.createRoute()) },
                onNavigateToAccounts = { navigateToModule(Screen.Accounts.route) },
                onNavigateToEditBudget = { budgetId, suggestedCatId ->
                    navController.navigate(
                        Screen.EditBudget.createRoute(
                            budgetId = budgetId,
                            suggestedCategoryId = suggestedCatId
                        )
                    )
                },
                onNavigateToAddTransaction = { txType ->
                    navController.navigate(Screen.EditTransaction.createRoute(initialType = txType))
                },
                onNavigateToAddAccount = {
                    navController.navigate(Screen.EditAccount.createRoute())
                },
                onNavigateToNewDebt = {
                    navController.navigate(Screen.EditDebt.createRoute())
                }
            )
        }
        composable(
            route = Screen.EditBudget.route,
            arguments = listOf(
                navArgument("budgetId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
                navArgument("suggestedCategoryId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            val budgetId = backStackEntry.arguments?.getString("budgetId")?.toLongOrNull()
            val suggestedCatId = backStackEntry.arguments?.getString("suggestedCategoryId")?.toLongOrNull()
            EditBudgetScreen(
                budgetId = budgetId,
                suggestedCategoryId = suggestedCatId,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Screen.Debts.route) {
            DebtsLoansScreen(
                onBack = { navController.popBackStack() },
                onAddDebt = {
                    navController.navigate(Screen.EditDebt.createRoute())
                },
                onEditDebt = { debtId ->
                    navController.navigate(Screen.EditDebt.createRoute(debtId = debtId))
                }
            )
        }
        composable(
            route = Screen.EditDebt.route,
            arguments = listOf(
                navArgument("debtId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            val debtId = backStackEntry.arguments?.getString("debtId")?.toLongOrNull()
            EditDebtScreen(
                debtId = debtId,
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            route = Screen.AccountDetail.route,
            arguments = listOf(navArgument("accountId") {
                type = NavType.LongType
            })
        ) { backStackEntry ->
            val accountId = backStackEntry.arguments?.getLong("accountId") ?: -1L
            AccountDetailScreen(
                accountId = accountId,
                onBack = { navController.popBackStack() },
                onNavigateToEditAccount = { editId ->
                    navController.navigate(Screen.EditAccount.createRoute(editId))
                },
                onAddExpenseHere = { targetAccountId ->
                    navController.navigate(
                        Screen.EditTransaction.createRoute(
                            initialType = TransactionType.EXPENSE,
                            initialAccountId = targetAccountId
                        )
                    )
                },
                onTransferFromAccount = { targetAccountId ->
                    navController.navigate(
                        Screen.EditTransaction.createRoute(
                            initialType = TransactionType.TRANSFER,
                            initialAccountId = targetAccountId
                        )
                    )
                }
            )
        }
        composable(
            route = Screen.EditAccount.route,
            arguments = listOf(navArgument("accountId") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            })
        ) { backStackEntry ->
            val accountId = backStackEntry.arguments?.getString("accountId")?.toLongOrNull()
            EditAccountScreen(
                accountId = accountId,
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            route = Screen.EditTransaction.route,
            arguments = listOf(
                navArgument("type") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = TransactionType.EXPENSE.name
                },
                navArgument("accountId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
                navArgument("transactionId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            val typeStr = backStackEntry.arguments?.getString("type")
            val initialType = TransactionType.entries.find { it.name == typeStr }
                ?: TransactionType.EXPENSE
            val initialAccountId = backStackEntry.arguments?.getString("accountId")?.toLongOrNull()
            val transactionId = backStackEntry.arguments?.getString("transactionId")?.toLongOrNull()
            EditTransactionScreen(
                initialType = initialType,
                initialAccountId = initialAccountId,
                transactionId = transactionId,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Screen.CustomizeOverview.route) {
            CustomizeOverviewScreen(
                onBack = { navController.popBackStack() }
            )
        }
        composable(Screen.Timer.route) {
            TimerScreen(
                onOpenDrawer = onOpenDrawer,
                onNavigateToModule = navigateToModule
            )
        }
        composable(Screen.Diary.route) {
            DiaryScreen()
        }

        // Creation Flow Screens
        composable(Screen.NewTask.route) {
            NewTaskScreen(
                onBack = { navController.popBackStack() },
                onNavigateToCategories = { navController.navigate(Screen.Categories.route) }
            )
        }
        composable(
            route = "new_task?taskId={taskId}",
            arguments = listOf(navArgument("taskId") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            })
        ) { backStackEntry ->
            val taskId = backStackEntry.arguments?.getString("taskId")?.toLongOrNull()
            NewTaskScreen(
                taskIdToEdit = taskId,
                onBack = { navController.popBackStack() },
                onNavigateToCategories = { navController.navigate(Screen.Categories.route) }
            )
        }
        composable(
            route = "new_habit?habitId={habitId}",
            arguments = listOf(navArgument("habitId") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            })
        ) { backStackEntry ->
            val habitId = backStackEntry.arguments?.getString("habitId")?.toLongOrNull()
            NewHabitScreen(
                isPeriodicTask = false,
                habitIdToEdit = habitId,
                onBack = { navController.popBackStack() },
                onNavigateToCategories = { navController.navigate(Screen.Categories.route) }
            )
        }
        composable(
            route = "new_periodic_task?habitId={habitId}",
            arguments = listOf(navArgument("habitId") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            })
        ) { backStackEntry ->
            val habitId = backStackEntry.arguments?.getString("habitId")?.toLongOrNull()
            NewHabitScreen(
                isPeriodicTask = true,
                habitIdToEdit = habitId,
                onBack = { navController.popBackStack() },
                onNavigateToCategories = { navController.navigate(Screen.Categories.route) }
            )
        }
        composable(Screen.NewHabit.route) {
            NewHabitScreen(
                isPeriodicTask = false,
                onBack = { navController.popBackStack() },
                onNavigateToCategories = { navController.navigate(Screen.Categories.route) }
            )
        }
        composable(Screen.NewPeriodicTask.route) {
            NewHabitScreen(
                isPeriodicTask = true,
                onBack = { navController.popBackStack() },
                onNavigateToCategories = { navController.navigate(Screen.Categories.route) }
            )
        }

        // Settings
        composable(
            route = Screen.Settings.route,
            arguments = listOf(
                navArgument("openBackups") {
                    type = NavType.BoolType
                    defaultValue = false
                }
            )
        ) { backStackEntry ->
            val openBackups = backStackEntry.arguments?.getBoolean("openBackups") ?: false
            SettingsScreen(
                initialOpenBackups = openBackups,
                onBack = { navController.popBackStack() },
                onNavigateToCategories = { navController.navigate(Screen.Categories.route) },
                onNavigateToHabitsSorting = { navController.navigate(Screen.SortingSettings.route) },
                onNavigateToCustomizeOverview = { navController.navigate(Screen.CustomizeOverview.route) }
            )
        }
        composable(Screen.SortingSettings.route) {
            SortingSettingsScreen(
                onBack = { navController.popBackStack() }
            )
        }

        // Category Management Screens matching Cat edit 1.jpeg & create cat 1.jpeg
        composable(Screen.Categories.route) {
            CategoriesScreen(
                onBack = { navController.popBackStack() },
                onNavigateToNewCategory = { navController.navigate(Screen.NewCategory.route) },
                onEditCategory = { categoryId ->
                    navController.navigate("new_category?categoryId=$categoryId")
                }
            )
        }
        composable(
            route = "new_category?categoryId={categoryId}",
            arguments = listOf(navArgument("categoryId") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            })
        ) { backStackEntry ->
            val categoryId = backStackEntry.arguments?.getString("categoryId")?.toLongOrNull()
            NewCategoryScreen(
                categoryIdToEdit = categoryId,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Screen.NewCategory.route) {
            NewCategoryScreen(
                categoryIdToEdit = null,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
