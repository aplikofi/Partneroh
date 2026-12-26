 package com.personalvault.data.di

import android.content.Context
import com.personalvault.data.alarm.scheduler.AlarmCoordinator
import com.personalvault.data.alarm.scheduler.AlarmScheduler
import com.personalvault.data.backup.VaultDataManager
import com.personalvault.data.local.AppDatabase
import com.personalvault.data.local.alarm.AlarmRepository
import com.personalvault.data.local.alarm.OfflineAlarmRepository
import com.personalvault.data.local.pomodoro.OfflinePomodoroRepository
import com.personalvault.data.local.pomodoro.PomodoroRepository
import com.personalvault.data.preferences.AppPreferencesRepository
import com.personalvault.data.preferences.HabitSessionStore
import com.personalvault.data.repository.CategoryRepository
import com.personalvault.data.repository.HabitRepository
import com.personalvault.data.repository.MoneyRepository
import com.personalvault.data.repository.OfflineCategoryRepository
import com.personalvault.data.repository.OfflineHabitRepository
import com.personalvault.data.repository.OfflineMoneyRepository
import com.personalvault.data.repository.OfflineSortPreferencesRepository
import com.personalvault.data.repository.OfflineTaskRepository
import com.personalvault.data.repository.SortPreferencesRepository
import com.personalvault.data.repository.TaskRepository
import com.personalvault.service.habit.HabitSessionManager
import com.personalvault.util.NotificationSoundHelper

/**
 * Lightweight manual Dependency Injection container.
 * Eliminates reflection and annotation processor overhead of heavy DI frameworks.
 */
interface AppContainer {
    val database: AppDatabase
    val preferencesRepository: AppPreferencesRepository
    val notificationSoundHelper: NotificationSoundHelper
    val dataManager: VaultDataManager
    val taskRepository: TaskRepository
    val habitRepository: HabitRepository
    val sortPreferencesRepository: SortPreferencesRepository
    val categoryRepository: CategoryRepository
    val moneyRepository: MoneyRepository
    val alarmRepository: AlarmRepository
    val alarmScheduler: AlarmScheduler
    val alarmCoordinator: AlarmCoordinator
    val pomodoroRepository: PomodoroRepository
    val habitSessionStore: HabitSessionStore
    val habitSessionManager: HabitSessionManager
}

class DefaultAppContainer(private val context: Context) : AppContainer {

    override val database: AppDatabase by lazy {
        AppDatabase.getDatabase(context)
    }

    override val preferencesRepository: AppPreferencesRepository by lazy {
        AppPreferencesRepository(context)
    }

    override val notificationSoundHelper: NotificationSoundHelper by lazy {
        NotificationSoundHelper(context, preferencesRepository)
    }

    override val dataManager: VaultDataManager by lazy {
        VaultDataManager(database, preferencesRepository, alarmScheduler)
    }

    override val taskRepository: TaskRepository by lazy {
        OfflineTaskRepository(database.taskDao(), database = database)
    }

    override val habitRepository: HabitRepository by lazy {
        OfflineHabitRepository(
            habitDao = database.habitDao(),
            habitLogDao = database.habitLogDao(),
            habitDailyNoteDao = database.habitDailyNoteDao(),
            database = database
        )
    }

    override val sortPreferencesRepository: SortPreferencesRepository by lazy {
        OfflineSortPreferencesRepository(database.sortPreferencesDao())
    }

    override val categoryRepository: CategoryRepository by lazy {
        OfflineCategoryRepository(
            categoryDao = database.categoryDao(),
            habitDao = database.habitDao(),
            taskDao = database.taskDao(),
            database = database
        )
    }

    override val moneyRepository: MoneyRepository by lazy {
        OfflineMoneyRepository(
            accountDao = database.accountDao(),
            transactionDao = database.transactionDao(),
            overviewCardConfigDao = database.overviewCardConfigDao(),
            categoryDao = database.categoryDao(),
            tagDao = database.tagDao(),
            budgetDao = database.budgetDao(),
            debtDao = database.debtDao(),
            database = database
        )
    }

    override val alarmRepository: AlarmRepository by lazy {
        OfflineAlarmRepository(database.alarmDao())
    }

    override val alarmScheduler: AlarmScheduler by lazy {
        AlarmScheduler(context, alarmRepository)
    }

    override val alarmCoordinator: AlarmCoordinator by lazy {
        AlarmCoordinator(alarmRepository, alarmScheduler)
    }

    override val pomodoroRepository: PomodoroRepository by lazy {
        OfflinePomodoroRepository(database.pomodoroDao())
    }

    override val habitSessionStore: HabitSessionStore by lazy {
        HabitSessionStore(context)
    }

    override val habitSessionManager: HabitSessionManager by lazy {
        HabitSessionManager(
            context = context,
            sessionStore = habitSessionStore,
            habitRepository = habitRepository,
            taskRepository = taskRepository
        )
    }
}
