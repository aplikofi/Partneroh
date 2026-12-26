package com.personalvault.domain.engine

import com.personalvault.data.local.entity.HabitEntity
import com.personalvault.data.local.entity.TaskEntity
import com.personalvault.data.local.model.OrderBy
import com.personalvault.data.local.model.PriorityLevel
import com.personalvault.data.local.model.SortBy
import com.personalvault.data.local.model.SortPreferences
import com.personalvault.data.local.model.SortingMethod
import com.personalvault.ui.screens.habits.HabitWithHistoryUiModel
import com.personalvault.ui.screens.today.TodayItemUiModel

object TaskHabitSorter {

    private fun priorityRank(priority: PriorityLevel): Int {
        return when (priority) {
            PriorityLevel.URGENT -> 3
            PriorityLevel.HIGH -> 2
            PriorityLevel.DEFAULT -> 1
            PriorityLevel.LOW -> 0
        }
    }

    /**
     * Sorts TodayItemUiModel items for TodayScreen based on user SortPreferences.
     */
    fun sortTodayItems(
        items: List<TodayItemUiModel>,
        preferences: SortPreferences
    ): List<TodayItemUiModel> {
        return when (preferences.sortingMethod) {
            SortingMethod.MANUAL -> {
                items.sortedBy { item ->
                    item.rawHabit?.manualOrderIndex ?: item.rawTask?.manualOrderIndex ?: 0
                }
            }

            SortingMethod.GROUPED -> {
                val habits = items.filter { it.isHabit && it.rawHabit?.isPeriodicTask == false }
                val periodic = items.filter { it.isHabit && it.rawHabit?.isPeriodicTask == true }
                val tasks = items.filter { !it.isHabit }

                val sortedHabits = sortTodayItemsList(habits, preferences.sortBy, preferences.orderBy)
                val sortedPeriodic = sortTodayItemsList(periodic, preferences.sortBy, preferences.orderBy)
                val sortedTasks = sortTodayItemsList(tasks, preferences.sortBy, preferences.orderBy)

                sortedHabits + sortedPeriodic + sortedTasks
            }

            SortingMethod.GLOBAL -> {
                sortTodayItemsList(items, preferences.sortBy, preferences.orderBy)
            }
        }
    }

    private fun sortTodayItemsList(
        items: List<TodayItemUiModel>,
        sortBy: SortBy,
        orderBy: OrderBy
    ): List<TodayItemUiModel> {
        val comparator = when (sortBy) {
            SortBy.NAME -> Comparator<TodayItemUiModel> { a, b ->
                a.title.compareTo(b.title, ignoreCase = true)
            }

            SortBy.TIME -> Comparator<TodayItemUiModel> { a, b ->
                val timeA = getTodayItemTimeRank(a)
                val timeB = getTodayItemTimeRank(b)
                timeA.compareTo(timeB)
            }

            SortBy.CATEGORY -> Comparator<TodayItemUiModel> { a, b ->
                a.category.compareTo(b.category, ignoreCase = true)
            }

            SortBy.PROGRESS -> Comparator<TodayItemUiModel> { a, b ->
                a.progressPercentage.compareTo(b.progressPercentage)
            }

            SortBy.PRIORITY -> Comparator<TodayItemUiModel> { a, b ->
                val prioA = priorityRank(a.rawHabit?.priority ?: a.rawTask?.priority ?: PriorityLevel.DEFAULT)
                val prioB = priorityRank(b.rawHabit?.priority ?: b.rawTask?.priority ?: PriorityLevel.DEFAULT)
                prioA.compareTo(prioB)
            }
        }

        val sorted = items.sortedWith(comparator)
        return if (orderBy == OrderBy.DESCENDING) sorted.reversed() else sorted
    }

    private fun getTodayItemTimeRank(item: TodayItemUiModel): Long {
        item.rawHabit?.let { h ->
            if (h.reminderEnabled && h.reminderHour != null && h.reminderMinute != null) {
                return (h.reminderHour * 60 + h.reminderMinute).toLong()
            }
            return h.createdAt
        }
        item.rawTask?.let { t ->
            if (t.reminderEnabled && t.reminderHour != null && t.reminderMinute != null) {
                return (t.reminderHour * 60 + t.reminderMinute).toLong()
            }
            return t.dueDate ?: t.startDate
        }
        return 0L
    }

    /**
     * Sorts HabitWithHistoryUiModel items for HabitsScreen.
     */
    fun sortHabitsWithHistory(
        items: List<HabitWithHistoryUiModel>,
        preferences: SortPreferences
    ): List<HabitWithHistoryUiModel> {
        if (preferences.sortingMethod == SortingMethod.MANUAL) {
            return items.sortedBy { it.habit.manualOrderIndex }
        }

        val comparator = when (preferences.sortBy) {
            SortBy.NAME -> Comparator<HabitWithHistoryUiModel> { a, b ->
                a.habit.name.compareTo(b.habit.name, ignoreCase = true)
            }

            SortBy.TIME -> Comparator<HabitWithHistoryUiModel> { a, b ->
                val timeA = if (a.habit.reminderEnabled && a.habit.reminderHour != null) {
                    (a.habit.reminderHour * 60 + (a.habit.reminderMinute ?: 0)).toLong()
                } else a.habit.createdAt
                val timeB = if (b.habit.reminderEnabled && b.habit.reminderHour != null) {
                    (b.habit.reminderHour * 60 + (b.habit.reminderMinute ?: 0)).toLong()
                } else b.habit.createdAt
                timeA.compareTo(timeB)
            }

            SortBy.CATEGORY -> Comparator<HabitWithHistoryUiModel> { a, b ->
                a.habit.category.compareTo(b.habit.category, ignoreCase = true)
            }

            SortBy.PROGRESS -> Comparator<HabitWithHistoryUiModel> { a, b ->
                a.completionPercentage.compareTo(b.completionPercentage)
            }

            SortBy.PRIORITY -> Comparator<HabitWithHistoryUiModel> { a, b ->
                priorityRank(a.habit.priority).compareTo(priorityRank(b.habit.priority))
            }
        }

        val sorted = items.sortedWith(comparator)
        return if (preferences.orderBy == OrderBy.DESCENDING) sorted.reversed() else sorted
    }

    /**
     * Sorts TaskEntity items for TasksScreen.
     */
    fun sortTasks(
        tasks: List<TaskEntity>,
        preferences: SortPreferences
    ): List<TaskEntity> {
        if (preferences.sortingMethod == SortingMethod.MANUAL) {
            return tasks.sortedBy { it.manualOrderIndex }
        }

        val comparator = when (preferences.sortBy) {
            SortBy.NAME -> Comparator<TaskEntity> { a, b ->
                a.name.compareTo(b.name, ignoreCase = true)
            }

            SortBy.TIME -> Comparator<TaskEntity> { a, b ->
                val timeA = getTaskTimeRank(a)
                val timeB = getTaskTimeRank(b)
                timeA.compareTo(timeB)
            }

            SortBy.CATEGORY -> Comparator<TaskEntity> { a, b ->
                a.category.compareTo(b.category, ignoreCase = true)
            }

            SortBy.PROGRESS -> Comparator<TaskEntity> { a, b ->
                val progA = if (a.isCompleted) 100 else 0
                val progB = if (b.isCompleted) 100 else 0
                progA.compareTo(progB)
            }

            SortBy.PRIORITY -> Comparator<TaskEntity> { a, b ->
                priorityRank(a.priority).compareTo(priorityRank(b.priority))
            }
        }

        val sorted = tasks.sortedWith(comparator)
        return if (preferences.orderBy == OrderBy.DESCENDING) sorted.reversed() else sorted
    }

    private fun getTaskTimeRank(task: TaskEntity): Long {
        if (task.reminderEnabled && task.reminderHour != null && task.reminderMinute != null) {
            return (task.reminderHour * 60 + task.reminderMinute).toLong()
        }
        return task.dueDate ?: task.startDate
    }

    /**
     * Sorts Periodic Habits (HabitEntity with isPeriodicTask = true) for TasksScreen.
     */
    fun sortPeriodicHabits(
        habits: List<HabitEntity>,
        preferences: SortPreferences
    ): List<HabitEntity> {
        if (preferences.sortingMethod == SortingMethod.MANUAL) {
            return habits.sortedBy { it.manualOrderIndex }
        }

        val comparator = when (preferences.sortBy) {
            SortBy.NAME -> Comparator<HabitEntity> { a, b ->
                a.name.compareTo(b.name, ignoreCase = true)
            }

            SortBy.TIME -> Comparator<HabitEntity> { a, b ->
                val timeA = if (a.reminderEnabled && a.reminderHour != null) {
                    (a.reminderHour * 60 + (a.reminderMinute ?: 0)).toLong()
                } else a.createdAt
                val timeB = if (b.reminderEnabled && b.reminderHour != null) {
                    (b.reminderHour * 60 + (b.reminderMinute ?: 0)).toLong()
                } else b.createdAt
                timeA.compareTo(timeB)
            }

            SortBy.CATEGORY -> Comparator<HabitEntity> { a, b ->
                a.category.compareTo(b.category, ignoreCase = true)
            }

            SortBy.PROGRESS -> Comparator<HabitEntity> { a, b ->
                a.id.compareTo(b.id)
            }

            SortBy.PRIORITY -> Comparator<HabitEntity> { a, b ->
                priorityRank(a.priority).compareTo(priorityRank(b.priority))
            }
        }

        val sorted = habits.sortedWith(comparator)
        return if (preferences.orderBy == OrderBy.DESCENDING) sorted.reversed() else sorted
    }
}

