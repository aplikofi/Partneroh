package com.personalvault.ui.screens.today

import android.os.SystemClock
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.personalvault.PersonalVaultApp
import com.personalvault.data.local.entity.HabitEntity
import com.personalvault.data.local.model.EvaluationType
import com.personalvault.data.local.model.LogStatus
import com.personalvault.domain.habit.HabitSession
import com.personalvault.domain.habit.HabitSessionMode
import com.personalvault.domain.habit.SessionOwnerType
import com.personalvault.ui.components.ActivityStopwatchSheet
import com.personalvault.ui.components.ActivityTimerSheet
import com.personalvault.ui.components.AppModule
import com.personalvault.ui.components.CategoryIcons
import com.personalvault.ui.components.ChecklistBottomSheet
import com.personalvault.ui.components.HabitCounterSheet
import com.personalvault.ui.components.ModuleSwitcherPill
import com.personalvault.ui.components.StreakCelebrationSheet
import com.personalvault.ui.components.TaskCounterSheet
import com.personalvault.ui.components.TuneSlidersIcon
import com.personalvault.ui.components.calendar.SelectDateSheet
import com.personalvault.ui.components.form.CategoryIconCatalog
import com.personalvault.ui.components.form.CategoryItem
import com.personalvault.ui.components.form.DEFAULT_CATEGORIES
import com.personalvault.ui.components.form.FormIcons
import com.personalvault.ui.components.form.getCategoryInfo
import com.personalvault.ui.components.toStopwatchTarget
import com.personalvault.ui.components.toTimerTarget
import com.personalvault.ui.navigation.Screen
import com.personalvault.ui.screens.tasks.components.TasksEmptyState
import com.personalvault.ui.screens.today.components.HabitActionSheet
import com.personalvault.ui.theme.CrispWhite
import com.personalvault.ui.theme.DeepObsidian
import com.personalvault.ui.theme.ElevatedSteel
import com.personalvault.ui.theme.FocusEmerald
import com.personalvault.ui.theme.SlateGraphite
import com.personalvault.ui.theme.SlateGray
import com.personalvault.ui.theme.TacticalAmber
import com.personalvault.ui.util.ChecklistJsonUtils
import com.personalvault.ui.util.DateUtils
import com.personalvault.util.FeedbackManager
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.util.Locale

private data class ChecklistTarget(
    val isHabit: Boolean,
    val id: Long
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodayScreen(
    onMenuClick: () -> Unit = {},
    onNavigateToScreen: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val container = remember {
        (context.applicationContext as PersonalVaultApp).container
    }

    val viewModel: TodayViewModel = viewModel(
        factory = TodayViewModel.provideFactory(
            taskRepository = container.taskRepository,
            habitRepository = container.habitRepository,
            sortPreferencesRepository = container.sortPreferencesRepository,
            preferencesRepository = container.preferencesRepository,
            categoryRepository = container.categoryRepository
        )
    )

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshDateIfNeeded()
    }

    val appPrefs by container.preferencesRepository.preferences.collectAsStateWithLifecycle()
    val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()
    val selectedFilter by viewModel.selectedFilter.collectAsStateWithLifecycle()
    val items by viewModel.todayItems.collectAsStateWithLifecycle()
    val dbCategories by viewModel.categories.collectAsStateWithLifecycle()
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

    val displayCategories = remember(dbCategories) {
        if (dbCategories.isNotEmpty()) {
            dbCategories
                .distinctBy { it.name.trim().lowercase() }
                .map { entity ->
                    CategoryItem(
                        name = entity.name,
                        icon = CategoryIconCatalog.resolveIcon(entity.iconName),
                        iconColor = Color(entity.colorHex),
                        containerColor = Color(entity.colorHex).copy(alpha = 0.22f)
                    )
                }
        } else {
            DEFAULT_CATEGORIES
        }
    }
    val categoryLookup = remember(displayCategories) {
        displayCategories.associateBy { it.name.trim().lowercase() }
    }

    var showDatePicker by remember { mutableStateOf(false) }
    var habitForActionSheet by remember { mutableStateOf<HabitEntity?>(null) }
    var counterItemToEdit by remember { mutableStateOf<TodayItemUiModel?>(null) }
    var timerItemToRun by remember { mutableStateOf<TodayItemUiModel?>(null) }
    var stopwatchItemToRun by remember { mutableStateOf<TodayItemUiModel?>(null) }
    var checklistTarget by remember { mutableStateOf<ChecklistTarget?>(null) }
    var celebrationState by remember { mutableStateOf<Pair<String, Int>?>(null) }

    val completedCount = items.count { it.isCompleted }
    val progressPercentage = if (items.isEmpty()) 0 else (completedCount * 100 / items.size)
    val selectedDateMillis = remember(selectedDate) { DateUtils.normalizeToStartOfDay(selectedDate) }

    val handleCelebration: (String, Int) -> Unit = { name, streak ->
        FeedbackManager.playAchievementSound(context)
        if (appPrefs.achievementPopupsEnabled) {
            celebrationState = Pair(name, streak)
        }
    }

    val openItemAction: (TodayItemUiModel) -> Unit = { item ->
        FeedbackManager.triggerTapHaptic(context)
        when (item.evaluationType) {
            EvaluationType.NUMERIC_VALUE -> counterItemToEdit = item
            EvaluationType.TIMER -> timerItemToRun = item
            EvaluationType.STOPWATCH -> stopwatchItemToRun = item
            EvaluationType.CHECKLIST -> checklistTarget = ChecklistTarget(item.isHabit, item.id)
            EvaluationType.YES_NO -> viewModel.toggleItemCompletion(item, context, handleCelebration)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DeepObsidian)
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // TOP BAR
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(ElevatedSteel)
                            .clickable(onClick = onMenuClick),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = CategoryIcons.Hamburger,
                            contentDescription = "Menu",
                            tint = CrispWhite,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Text(
                        text = "Today",
                        color = CrispWhite,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(ElevatedSteel)
                            .clickable { onNavigateToScreen(Screen.SortingSettings.route) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = TuneSlidersIcon,
                            contentDescription = "Sorting Settings",
                            tint = CrispWhite,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(ElevatedSteel)
                            .clickable { showDatePicker = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = FormIcons.Calendar,
                            contentDescription = "Pick Date",
                            tint = CrispWhite,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // HORIZONTAL DATE STRIP
            val dateStripDays = remember { DateUtils.getDateStripDays() }
            val stripScrollState = rememberLazyListState()

            LaunchedEffect(Unit) {
                stripScrollState.scrollToItem(index = (dateStripDays.size / 2) - 3)
            }

            LazyRow(
                state = stripScrollState,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(dateStripDays) { date ->
                    val isSelected = date == selectedDate
                    val isToday = date == LocalDate.now()

                    Box(
                        modifier = Modifier
                            .width(48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                when {
                                    isSelected -> FocusEmerald
                                    isToday -> ElevatedSteel
                                    else -> Color.Transparent
                                }
                            )
                            .border(
                                width = 1.dp,
                                color = if (isToday && !isSelected) FocusEmerald.copy(alpha = 0.5f) else Color.Transparent,
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable { viewModel.onSelectDate(date) }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = DateUtils.formatWeekdayShort(date),
                                color = if (isSelected) DeepObsidian else SlateGray,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = DateUtils.formatDayOfMonth(date),
                                color = if (isSelected) DeepObsidian else CrispWhite,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // FILTER CHIPS ROW
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(key = TodayViewModel.FILTER_COMPLETED) {
                    TodayFilterChip(
                        label = "Completed $completedCount",
                        isSelected = selectedFilter == TodayViewModel.FILTER_COMPLETED,
                        onClick = { viewModel.onSelectFilter(TodayViewModel.FILTER_COMPLETED) }
                    )
                }

                items(
                    items = displayCategories,
                    key = { it.name.trim().lowercase() }
                ) { category ->
                    val isSelected = selectedFilter != null &&
                        selectedFilter != TodayViewModel.FILTER_COMPLETED &&
                        selectedFilter.equals(category.name, ignoreCase = true)
                    TodayFilterChip(
                        label = category.name,
                        isSelected = isSelected,
                        onClick = { viewModel.onSelectFilter(category.name) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // PROGRESS CARD
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "PROGRESS",
                        color = SlateGray,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = "$progressPercentage%",
                        color = CrispWhite,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                LinearProgressIndicator(
                    progress = { progressPercentage / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape),
                    color = FocusEmerald,
                    trackColor = ElevatedSteel,
                    strokeCap = StrokeCap.Round
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // ITEMS LIST
            if (items.isEmpty()) {
                TasksEmptyState(isPeriodic = false)
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 80.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(
                        items = items,
                        key = { "${if (it.isHabit) "habit" else "task"}_${it.id}" }
                    ) { item ->
                        val categoryInfo = categoryLookup[item.category.trim().lowercase()]
                            ?: getCategoryInfo(item.category)
                        val sessionKey = HabitSession.keyFor(
                            if (item.isHabit) SessionOwnerType.HABIT else SessionOwnerType.TASK,
                            item.id
                        )
                        val session = activeSessions[sessionKey]?.takeIf { it.isActiveOrRinging }
                        val liveBadge = session?.let {
                            formatLiveSessionBadge(it, liveNowElapsedMs, liveNowWallMs, bootCount)
                        }

                        DailyItemCard(
                            item = item,
                            categoryInfo = categoryInfo,
                            liveSessionBadge = liveBadge,
                            isSessionRunning = session?.isRunning == true,
                            onAction = { openItemAction(item) },
                            onOpenHabitActionSheet = { habit ->
                                habitForActionSheet = habit
                            },
                            onEditTask = { taskId ->
                                onNavigateToScreen("new_task?taskId=$taskId")
                            },
                            onDelete = { viewModel.deleteItem(item) }
                        )
                    }
                }
            }
        }

        ModuleSwitcherPill(
            activeModule = AppModule.HABITS,
            onNavigateToScreen = onNavigateToScreen,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = 16.dp, end = 16.dp)
        )

        if (showDatePicker) {
            SelectDateSheet(
                initialDate = selectedDate,
                onDateSelected = { date ->
                    viewModel.onSelectDate(date)
                    showDatePicker = false
                },
                onDismissRequest = { showDatePicker = false }
            )
        }

        habitForActionSheet?.let { habit ->
            HabitActionSheet(
                habit = habit,
                selectedDate = selectedDate,
                onNavigateToEdit = { habitId ->
                    val route = if (habit.isPeriodicTask) {
                        "new_periodic_task?habitId=$habitId"
                    } else {
                        "new_habit?habitId=$habitId"
                    }
                    onNavigateToScreen(route)
                },
                onNavigateToStats = { habitId ->
                    onNavigateToScreen("statistics?habitId=$habitId")
                },
                onDateSelected = { date ->
                    viewModel.onSelectDate(date)
                },
                onDismissRequest = { habitForActionSheet = null }
            )
        }

        counterItemToEdit?.let { item ->
            if (item.isHabit && item.rawHabit != null) {
                HabitCounterSheet(
                    habit = item.rawHabit,
                    currentValue = item.currentLoggedValue,
                    onSaveValue = { newVal ->
                        viewModel.logNumericValue(item.rawHabit, newVal, context, handleCelebration)
                        counterItemToEdit = null
                    },
                    onDismissRequest = { counterItemToEdit = null }
                )
            } else if (!item.isHabit && item.rawTask != null) {
                TaskCounterSheet(
                    task = item.rawTask,
                    onSaveValue = { newVal ->
                        viewModel.logTaskValue(item.rawTask, newVal, context, handleCelebration)
                        counterItemToEdit = null
                    },
                    onDismissRequest = { counterItemToEdit = null }
                )
            }
        }

        timerItemToRun?.let { item ->
            val target = when {
                item.isHabit && item.rawHabit != null -> item.rawHabit.toTimerTarget()
                !item.isHabit && item.rawTask != null -> item.rawTask.toTimerTarget()
                else -> null
            }
            if (target != null) {
                ActivityTimerSheet(
                    target = target,
                    currentLoggedMinutes = item.currentLoggedValue,
                    targetDateMillis = selectedDateMillis,
                    onSessionSaved = { savedMins ->
                        viewModel.onSessionSaved(item, savedMins, context, handleCelebration)
                        timerItemToRun = null
                    },
                    onDismissRequest = { timerItemToRun = null }
                )
            }
        }

        stopwatchItemToRun?.let { item ->
            val target = when {
                item.isHabit && item.rawHabit != null -> item.rawHabit.toStopwatchTarget()
                !item.isHabit && item.rawTask != null -> item.rawTask.toStopwatchTarget()
                else -> null
            }
            if (target != null) {
                ActivityStopwatchSheet(
                    target = target,
                    currentLoggedValue = item.currentLoggedValue,
                    targetDateMillis = selectedDateMillis,
                    onSessionSaved = { savedVal ->
                        viewModel.onSessionSaved(item, savedVal, context, handleCelebration)
                        stopwatchItemToRun = null
                    },
                    onSaveDirectValue = { directVal ->
                        if (item.isHabit && item.rawHabit != null) {
                            viewModel.logNumericValue(item.rawHabit, directVal, context, handleCelebration)
                        } else if (!item.isHabit && item.rawTask != null) {
                            viewModel.logTaskValue(item.rawTask, directVal, context, handleCelebration)
                        }
                    },
                    onDismissRequest = { stopwatchItemToRun = null }
                )
            }
        }

        checklistTarget?.let { target ->
            val liveItem = items.firstOrNull { it.isHabit == target.isHabit && it.id == target.id }
            if (liveItem != null) {
                val checklistJson = if (liveItem.isHabit) {
                    liveItem.rawHabit?.checklistItemsJson
                } else {
                    liveItem.rawTask?.checklistItemsJson
                }
                val checklistItems = remember(checklistJson) {
                    ChecklistJsonUtils.deserializeChecklist(checklistJson)
                }
                ChecklistBottomSheet(
                    title = liveItem.title,
                    items = checklistItems,
                    completedItemIds = liveItem.completedChecklistIds,
                    onToggleItem = { itemId, isDone ->
                        FeedbackManager.triggerTapHaptic(context)
                        viewModel.toggleChecklistItem(
                            item = liveItem,
                            checklistItemId = itemId,
                            isDone = isDone,
                            context = context,
                            onCelebration = handleCelebration
                        )
                    },
                    onDismissRequest = { checklistTarget = null }
                )
            }
        }

        celebrationState?.let { (habitName, streak) ->
            StreakCelebrationSheet(
                habitName = habitName,
                streakCount = streak,
                onDismissRequest = { celebrationState = null }
            )
        }
    }
}

internal fun formatLiveSessionBadge(
    session: HabitSession,
    nowElapsedMs: Long,
    nowWallMs: Long,
    bootCount: Int
): String {
    if (session.isRinging) return "TIME'S UP!"
    val prefix = if (session.isRunning) "Running" else "Paused"
    return if (session.mode == HabitSessionMode.TIMER) {
        val rem = session.computeRemainingSeconds(nowElapsedMs, nowWallMs, bootCount)
        String.format(Locale.getDefault(), "%s • %02d:%02d", prefix, rem / 60, rem % 60)
    } else {
        val elapsed = session.computeTotalDisplaySeconds(nowElapsedMs, nowWallMs, bootCount)
        val h = elapsed / 3600
        val m = (elapsed % 3600) / 60
        val s = elapsed % 60
        if (h > 0) {
            String.format(Locale.getDefault(), "%s • %d:%02d:%02d", prefix, h, m, s)
        } else {
            String.format(Locale.getDefault(), "%s • %02d:%02d", prefix, m, s)
        }
    }
}

@Composable
private fun TodayFilterChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (isSelected) ElevatedSteel else SlateGraphite)
            .border(1.dp, if (isSelected) FocusEmerald else Color.Transparent, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (isSelected) FocusEmerald else SlateGray,
            fontSize = 13.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DailyItemCard(
    item: TodayItemUiModel,
    categoryInfo: CategoryItem,
    liveSessionBadge: String?,
    isSessionRunning: Boolean,
    onAction: () -> Unit,
    onOpenHabitActionSheet: (HabitEntity) -> Unit = {},
    onEditTask: (Long) -> Unit = {},
    onDelete: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }

    val icon = categoryInfo.icon
    val iconBg = categoryInfo.containerColor
    val iconTint = categoryInfo.iconColor

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SlateGraphite)
            .border(1.dp, ElevatedSteel, RoundedCornerShape(16.dp))
            .clickable(onClick = onAction)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Leading category icon box
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(24.dp)
            )
        }

        // Center Details
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                color = CrispWhite,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(4.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(ElevatedSteel)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = when {
                            item.isHabit && item.isPeriodicTask -> "Periodic"
                            item.isHabit -> "Habit"
                            else -> "Task"
                        },
                        color = SlateGray,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                item.counterBadge?.let { counter ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(ElevatedSteel)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = counter,
                            color = SlateGray,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                if (item.progressPercentage > 0) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(FocusEmerald.copy(alpha = 0.16f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "${item.progressPercentage}%",
                            color = FocusEmerald,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (item.isCarriedOver) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(TacticalAmber.copy(alpha = 0.16f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = item.carriedOverFromLabel ?: "Carried over",
                            color = TacticalAmber,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                if (liveSessionBadge != null) {
                    val badgeColor = if (isSessionRunning) FocusEmerald else TacticalAmber
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(badgeColor.copy(alpha = 0.18f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = liveSessionBadge,
                            color = badgeColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Trailing Interactive 4-State Completion Target Circle
        val circleBg by animateColorAsState(
            targetValue = when (item.status) {
                ItemDisplayStatus.COMPLETED -> FocusEmerald
                ItemDisplayStatus.PARTIAL -> ElevatedSteel
                ItemDisplayStatus.FAILED -> ElevatedSteel
                ItemDisplayStatus.PENDING -> ElevatedSteel
            },
            label = "circleBg"
        )
        val circleBorderColor = when (item.status) {
            ItemDisplayStatus.COMPLETED -> FocusEmerald
            ItemDisplayStatus.PARTIAL -> TacticalAmber
            ItemDisplayStatus.FAILED -> Color(0xFFEF4444)
            ItemDisplayStatus.PENDING -> SlateGray.copy(alpha = 0.5f)
        }
        val circleBorderWidth = when (item.status) {
            ItemDisplayStatus.PENDING -> 1.5.dp
            else -> 2.dp
        }

        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(circleBg)
                .border(circleBorderWidth, circleBorderColor, CircleShape)
                .clickable(onClick = onAction),
            contentAlignment = Alignment.Center
        ) {
            when (item.status) {
                ItemDisplayStatus.COMPLETED -> {
                    Icon(
                        imageVector = FormIcons.Check,
                        contentDescription = "Completed",
                        tint = DeepObsidian,
                        modifier = Modifier.size(18.dp)
                    )
                }
                ItemDisplayStatus.PARTIAL -> {
                    Text(
                        text = "•••",
                        color = TacticalAmber,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-1).sp
                    )
                }
                ItemDisplayStatus.FAILED -> {
                    Text(
                        text = "✕",
                        color = Color(0xFFEF4444),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                ItemDisplayStatus.PENDING -> {}
            }
        }

        // 3-dot overflow menu or habit action sheet trigger
        Box {
            Icon(
                imageVector = CategoryIcons.MoreVert,
                contentDescription = "Options",
                tint = SlateGray,
                modifier = Modifier
                    .size(20.dp)
                    .clickable {
                        if (item.isHabit && item.rawHabit != null) {
                            onOpenHabitActionSheet(item.rawHabit)
                        } else {
                            showMenu = true
                        }
                    }
            )

            if (!item.isHabit) {
                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false },
                    modifier = Modifier.background(SlateGraphite)
                ) {
                    val primaryActionLabel = when (item.evaluationType) {
                        EvaluationType.CHECKLIST -> "Open Checklist"
                        EvaluationType.YES_NO -> if (item.isCompleted) "Mark Incomplete" else "Mark Completed"
                        else -> "Open Tracker"
                    }
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = primaryActionLabel,
                                color = if (item.evaluationType == EvaluationType.YES_NO && item.isCompleted) {
                                    SlateGray
                                } else {
                                    FocusEmerald
                                }
                            )
                        },
                        onClick = {
                            showMenu = false
                            onAction()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Edit", color = CrispWhite) },
                        onClick = {
                            showMenu = false
                            onEditTask(item.id)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Delete", color = Color(0xFFEF4444)) },
                        onClick = {
                            showMenu = false
                            onDelete()
                        }
                    )
                }
            }
        }
    }
}
