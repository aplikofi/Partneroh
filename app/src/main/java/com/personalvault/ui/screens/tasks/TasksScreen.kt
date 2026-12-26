package com.personalvault.ui.screens.tasks

import android.os.SystemClock
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.personalvault.PersonalVaultApp
import com.personalvault.data.local.entity.TaskEntity
import com.personalvault.data.local.model.EvaluationType
import com.personalvault.domain.habit.HabitSession
import com.personalvault.domain.habit.SessionOwnerType
import com.personalvault.ui.components.ActivityStopwatchSheet
import com.personalvault.ui.components.ActivityTimerSheet
import com.personalvault.ui.components.ChecklistBottomSheet
import com.personalvault.ui.components.HabitCounterSheet
import com.personalvault.ui.components.TaskCounterSheet
import com.personalvault.ui.components.toStopwatchTarget
import com.personalvault.ui.components.toTimerTarget
import com.personalvault.ui.screens.tasks.components.GroupedTasksSection
import com.personalvault.ui.screens.tasks.components.PeriodicTaskCard
import com.personalvault.ui.screens.tasks.components.SingleTaskCard
import com.personalvault.ui.screens.tasks.components.TasksEmptyState
import com.personalvault.ui.screens.tasks.components.TasksHeader
import com.personalvault.ui.screens.today.formatLiveSessionBadge
import com.personalvault.ui.util.ChecklistJsonUtils
import com.personalvault.ui.util.DateUtils
import com.personalvault.util.FeedbackManager
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasksScreen(
    onNavigateToSortingSettings: () -> Unit = {},
    onNavigateToEditTask: (Long) -> Unit = {},
    onNavigateToEditPeriodicTask: (Long) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val container = remember {
        (context.applicationContext as PersonalVaultApp).container
    }

    val viewModel: TasksViewModel = viewModel(
        factory = TasksViewModel.provideFactory(
            taskRepository = container.taskRepository,
            habitRepository = container.habitRepository,
            sortPreferencesRepository = container.sortPreferencesRepository,
            preferencesRepository = container.preferencesRepository
        )
    )

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshDateIfNeeded()
    }

    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val viewMode by viewModel.viewMode.collectAsStateWithLifecycle()
    val singleTasks by viewModel.singleTasks.collectAsStateWithLifecycle()
    val groupedSingleTasks by viewModel.groupedSingleTasks.collectAsStateWithLifecycle()
    val periodicTasks by viewModel.periodicTasks.collectAsStateWithLifecycle()
    val activeSessions by container.habitSessionManager.sessions.collectAsStateWithLifecycle()
    val bootCount = remember(context) { container.habitSessionManager.currentBootCount() }

    val anySessionRunning = activeSessions.values.any { it.isRunning }
    var liveNowElapsedMs by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    var liveNowWallMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(anySessionRunning) {
        liveNowElapsedMs = SystemClock.elapsedRealtime()
        liveNowWallMs = System.currentTimeMillis()
        while (anySessionRunning) {
            delay(1000L)
            liveNowElapsedMs = SystemClock.elapsedRealtime()
            liveNowWallMs = System.currentTimeMillis()
        }
    }

    val taskSessionBadges = remember(singleTasks, activeSessions, liveNowElapsedMs, liveNowWallMs) {
        buildMap {
            for (task in singleTasks) {
                val key = HabitSession.keyFor(SessionOwnerType.TASK, task.id)
                val session = activeSessions[key]?.takeIf { it.isActiveOrRinging } ?: continue
                put(
                    task.id,
                    formatLiveSessionBadge(session, liveNowElapsedMs, liveNowWallMs, bootCount) to session.isRunning
                )
            }
        }
    }

    var checklistTaskId by remember { mutableStateOf<Long?>(null) }
    var counterTask by remember { mutableStateOf<TaskEntity?>(null) }
    var timerTask by remember { mutableStateOf<TaskEntity?>(null) }
    var stopwatchTask by remember { mutableStateOf<TaskEntity?>(null) }

    var checklistPeriodicHabitId by remember { mutableStateOf<Long?>(null) }
    var counterPeriodic by remember { mutableStateOf<PeriodicTaskUiModel?>(null) }
    var timerPeriodic by remember { mutableStateOf<PeriodicTaskUiModel?>(null) }
    var stopwatchPeriodic by remember { mutableStateOf<PeriodicTaskUiModel?>(null) }

    val handleSingleTaskAction: (TaskEntity) -> Unit = { task ->
        FeedbackManager.triggerTapHaptic(context)
        when (task.evaluationType) {
            EvaluationType.YES_NO -> viewModel.toggleTaskCompletion(task, context)
            EvaluationType.CHECKLIST -> checklistTaskId = task.id
            EvaluationType.NUMERIC_VALUE -> counterTask = task
            EvaluationType.TIMER -> timerTask = task
            EvaluationType.STOPWATCH -> stopwatchTask = task
        }
    }

    val handlePeriodicAction: (PeriodicTaskUiModel) -> Unit = { model ->
        FeedbackManager.triggerTapHaptic(context)
        when (model.habit.evaluationType) {
            EvaluationType.YES_NO -> viewModel.togglePeriodicYesNo(model, context)
            EvaluationType.CHECKLIST -> checklistPeriodicHabitId = model.habit.id
            EvaluationType.NUMERIC_VALUE -> counterPeriodic = model
            EvaluationType.TIMER -> timerPeriodic = model
            EvaluationType.STOPWATCH -> stopwatchPeriodic = model
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        TasksHeader(
            selectedTab = selectedTab,
            viewMode = viewMode,
            onTabSelected = { viewModel.onSelectTab(it) },
            onToggleViewMode = { viewModel.onToggleViewMode() },
            onOpenFilter = onNavigateToSortingSettings
        )

        Box(modifier = Modifier.weight(1f)) {
            when (selectedTab) {
                TasksTab.SINGLE -> {
                    if (singleTasks.isEmpty()) {
                        TasksEmptyState(isPeriodic = false)
                    } else {
                        when (viewMode) {
                            ViewMode.LIST -> {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                                ) {
                                    items(
                                        items = groupedSingleTasks,
                                        key = { it.dateMillis }
                                    ) { group ->
                                        GroupedTasksSection(
                                            dateHeader = group.dateHeader,
                                            tasks = group.tasks,
                                            sessionBadges = taskSessionBadges,
                                            onAction = handleSingleTaskAction,
                                            onDelete = { task -> viewModel.deleteTask(task, context) },
                                            onEdit = { task -> onNavigateToEditTask(task.id) }
                                        )
                                    }
                                }
                            }
                            ViewMode.GRID -> {
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(2),
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    items(
                                        items = singleTasks,
                                        key = { it.id }
                                    ) { task ->
                                        val sessionInfo = taskSessionBadges[task.id]
                                        SingleTaskCard(
                                            task = task,
                                            liveSessionBadge = sessionInfo?.first,
                                            isSessionRunning = sessionInfo?.second == true,
                                            onAction = { handleSingleTaskAction(task) },
                                            onDelete = { viewModel.deleteTask(task, context) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                TasksTab.PERIODIC -> {
                    if (periodicTasks.isEmpty()) {
                        TasksEmptyState(isPeriodic = true)
                    } else {
                        val renderPeriodicItem: @androidx.compose.runtime.Composable (PeriodicTaskUiModel) -> Unit = { model ->
                            val sessionKey = HabitSession.keyFor(SessionOwnerType.HABIT, model.habit.id)
                            val session = activeSessions[sessionKey]?.takeIf { it.isActiveOrRinging }
                            val liveBadge = session?.let {
                                formatLiveSessionBadge(it, liveNowElapsedMs, liveNowWallMs, bootCount)
                            }
                            PeriodicTaskCard(
                                model = model,
                                liveSessionBadge = liveBadge,
                                isSessionRunning = session?.isRunning == true,
                                onAction = { handlePeriodicAction(model) },
                                onEdit = { onNavigateToEditPeriodicTask(model.habit.id) },
                                onDelete = { viewModel.deletePeriodicTask(model.habit, context) }
                            )
                        }
                        when (viewMode) {
                            ViewMode.LIST -> {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    items(
                                        items = periodicTasks,
                                        key = { it.habit.id }
                                    ) { model ->
                                        renderPeriodicItem(model)
                                    }
                                }
                            }
                            ViewMode.GRID -> {
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(2),
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    items(
                                        items = periodicTasks,
                                        key = { it.habit.id }
                                    ) { model ->
                                        renderPeriodicItem(model)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Single Task Sheets
    checklistTaskId?.let { taskId ->
        val liveTask = singleTasks.firstOrNull { it.id == taskId }
        if (liveTask != null) {
            val items = remember(liveTask.checklistItemsJson) {
                ChecklistJsonUtils.deserializeChecklist(liveTask.checklistItemsJson)
            }
            val doneIds = remember(items) {
                items.filter { it.isDone }.map { it.id }.toSet()
            }
            ChecklistBottomSheet(
                title = liveTask.name,
                items = items,
                completedItemIds = doneIds,
                onToggleItem = { itemId, isDone ->
                    FeedbackManager.triggerTapHaptic(context)
                    viewModel.toggleTaskChecklistItem(liveTask, itemId, isDone, context)
                },
                onDismissRequest = { checklistTaskId = null }
            )
        }
    }

    counterTask?.let { task ->
        TaskCounterSheet(
            task = task,
            onSaveValue = { newVal ->
                viewModel.saveTaskLoggedValue(task, newVal, context)
                counterTask = null
            },
            onDismissRequest = { counterTask = null }
        )
    }

    timerTask?.let { task ->
        ActivityTimerSheet(
            target = task.toTimerTarget(),
            currentLoggedMinutes = task.loggedValue,
            targetDateMillis = DateUtils.getTodayStartOfDayMillis(),
            onSessionSaved = { timerTask = null },
            onDismissRequest = { timerTask = null }
        )
    }

    stopwatchTask?.let { task ->
        ActivityStopwatchSheet(
            target = task.toStopwatchTarget(),
            currentLoggedValue = task.loggedValue,
            targetDateMillis = DateUtils.getTodayStartOfDayMillis(),
            onSessionSaved = { stopwatchTask = null },
            onSaveDirectValue = { directVal ->
                viewModel.saveTaskLoggedValue(task, directVal, context)
            },
            onDismissRequest = { stopwatchTask = null }
        )
    }

    // Periodic Task Sheets
    checklistPeriodicHabitId?.let { habitId ->
        val liveModel = periodicTasks.firstOrNull { it.habit.id == habitId }
        if (liveModel != null) {
            val items = remember(liveModel.habit.checklistItemsJson) {
                ChecklistJsonUtils.deserializeChecklist(liveModel.habit.checklistItemsJson)
            }
            ChecklistBottomSheet(
                title = liveModel.habit.name,
                items = items,
                completedItemIds = liveModel.completedChecklistIds,
                onToggleItem = { itemId, isDone ->
                    FeedbackManager.triggerTapHaptic(context)
                    viewModel.togglePeriodicChecklistItem(liveModel, itemId, isDone, context)
                },
                onDismissRequest = { checklistPeriodicHabitId = null }
            )
        }
    }

    counterPeriodic?.let { model ->
        HabitCounterSheet(
            habit = model.habit,
            currentValue = model.currentLoggedValue,
            onSaveValue = { newVal ->
                viewModel.savePeriodicLoggedValue(model.habit, newVal, context)
                counterPeriodic = null
            },
            onDismissRequest = { counterPeriodic = null }
        )
    }

    timerPeriodic?.let { model ->
        ActivityTimerSheet(
            target = model.habit.toTimerTarget(),
            currentLoggedMinutes = model.currentLoggedValue,
            targetDateMillis = DateUtils.getTodayStartOfDayMillis(),
            onSessionSaved = { timerPeriodic = null },
            onDismissRequest = { timerPeriodic = null }
        )
    }

    stopwatchPeriodic?.let { model ->
        ActivityStopwatchSheet(
            target = model.habit.toStopwatchTarget(),
            currentLoggedValue = model.currentLoggedValue,
            targetDateMillis = DateUtils.getTodayStartOfDayMillis(),
            onSessionSaved = { stopwatchPeriodic = null },
            onSaveDirectValue = { directVal ->
                viewModel.savePeriodicLoggedValue(model.habit, directVal, context)
            },
            onDismissRequest = { stopwatchPeriodic = null }
        )
    }
}
