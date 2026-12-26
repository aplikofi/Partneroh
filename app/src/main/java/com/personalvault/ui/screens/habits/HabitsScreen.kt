package com.personalvault.ui.screens.habits

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.personalvault.PersonalVaultApp
import com.personalvault.data.local.model.EvaluationType
import com.personalvault.data.local.model.FrequencyType
import com.personalvault.ui.components.CategoryIcons
import com.personalvault.ui.components.ChecklistBottomSheet
import com.personalvault.ui.components.TuneSlidersIcon
import com.personalvault.ui.components.form.FormIcons
import com.personalvault.ui.components.form.getCategoryInfo
import com.personalvault.ui.screens.tasks.components.TasksEmptyState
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

enum class HabitsViewMode {
    STREAK_COLUMNS,
    COMPACT_GRID
}

val StreakColumnsIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "StreakColumns",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.White)) {
            moveTo(4f, 4f)
            lineTo(6.5f, 4f)
            lineTo(6.5f, 20f)
            lineTo(4f, 20f)
            close()
            moveTo(9f, 4f)
            lineTo(11.5f, 4f)
            lineTo(11.5f, 20f)
            lineTo(9f, 20f)
            close()
            moveTo(14f, 4f)
            lineTo(16.5f, 4f)
            lineTo(16.5f, 20f)
            lineTo(14f, 20f)
            close()
            moveTo(19f, 4f)
            lineTo(21.5f, 4f)
            lineTo(21.5f, 20f)
            lineTo(19f, 20f)
            close()
        }
    }.build()
}

val CompactGridIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "CompactGrid",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.White)) {
            moveTo(4f, 4f)
            horizontalLineTo(9f)
            verticalLineTo(9f)
            horizontalLineTo(4f)
            close()
            moveTo(11f, 4f)
            horizontalLineTo(16f)
            verticalLineTo(9f)
            horizontalLineTo(11f)
            close()
            moveTo(18f, 4f)
            horizontalLineTo(20f)
            verticalLineTo(9f)
            horizontalLineTo(18f)
            close()
            moveTo(4f, 11f)
            horizontalLineTo(9f)
            verticalLineTo(16f)
            horizontalLineTo(4f)
            close()
            moveTo(11f, 11f)
            horizontalLineTo(16f)
            verticalLineTo(16f)
            horizontalLineTo(11f)
            close()
            moveTo(18f, 11f)
            horizontalLineTo(20f)
            verticalLineTo(16f)
            horizontalLineTo(18f)
            close()
            moveTo(4f, 18f)
            horizontalLineTo(9f)
            verticalLineTo(20f)
            horizontalLineTo(4f)
            close()
            moveTo(11f, 18f)
            horizontalLineTo(16f)
            verticalLineTo(20f)
            horizontalLineTo(11f)
            close()
            moveTo(18f, 18f)
            horizontalLineTo(20f)
            verticalLineTo(20f)
            horizontalLineTo(18f)
            close()
        }
    }.build()
}

val HeaderMenuIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "HeaderMenu",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.White)) {
            moveTo(3f, 18f)
            horizontalLineTo(21f)
            verticalLineTo(16f)
            horizontalLineTo(3f)
            verticalLineTo(18f)
            close()
            moveTo(3f, 13f)
            horizontalLineTo(21f)
            verticalLineTo(11f)
            horizontalLineTo(3f)
            verticalLineTo(13f)
            close()
            moveTo(3f, 6f)
            verticalLineTo(8f)
            horizontalLineTo(21f)
            verticalLineTo(6f)
            horizontalLineTo(3f)
            close()
        }
    }.build()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitsScreen(
    onMenuClick: () -> Unit = {},
    onNavigateToSortingSettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val container = remember {
        (context.applicationContext as PersonalVaultApp).container
    }

    val viewModel: HabitsViewModel = viewModel(
        factory = HabitsViewModel.provideFactory(
            habitRepository = container.habitRepository,
            sortPreferencesRepository = container.sortPreferencesRepository
        )
    )

    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val habitsWithHistory by viewModel.habitsWithHistory.collectAsStateWithLifecycle()
    val last7Days by viewModel.last7Days.collectAsStateWithLifecycle()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshDateIfNeeded()
    }

    var viewMode by remember { mutableStateOf(HabitsViewMode.STREAK_COLUMNS) }
    var checklistTarget by remember { mutableStateOf<Pair<Long, Long>?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DeepObsidian)
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // TOP HEADER matching Active Archive.jpeg
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Segmented Pill Container
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(SlateGraphite)
                        .padding(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Active Habits Pill
                    val isActive = selectedTab == HabitsTab.ACTIVE
                    val activeBg by animateColorAsState(
                        targetValue = if (isActive) ElevatedSteel else Color.Transparent,
                        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                        label = "activeTabBg"
                    )
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(activeBg)
                            .clickable { viewModel.onSelectTab(HabitsTab.ACTIVE) }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Active habits",
                            color = if (isActive) CrispWhite else SlateGray,
                            fontSize = 14.sp,
                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium
                        )
                    }

                    // Archived Habits Pill
                    val isArchived = selectedTab == HabitsTab.ARCHIVED
                    val archivedBg by animateColorAsState(
                        targetValue = if (isArchived) ElevatedSteel else Color.Transparent,
                        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                        label = "archivedTabBg"
                    )
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(archivedBg)
                            .clickable { viewModel.onSelectTab(HabitsTab.ARCHIVED) }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Archived habits",
                            color = if (isArchived) CrispWhite else SlateGray,
                            fontSize = 14.sp,
                            fontWeight = if (isArchived) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }

                // Right action icons
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Sorting settings icon
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(ElevatedSteel.copy(alpha = 0.5f))
                            .clickable(onClick = onNavigateToSortingSettings),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = TuneSlidersIcon,
                            contentDescription = "Sorting Settings",
                            tint = SlateGray,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    // Header menu icon
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(ElevatedSteel.copy(alpha = 0.5f))
                            .clickable(onClick = onMenuClick),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = HeaderMenuIcon,
                            contentDescription = "Menu",
                            tint = SlateGray,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // WEEKDAY COLUMN HEADERS (shown in Streak Columns view mode) matching Active Archive.jpeg
            if (viewMode == HabitsViewMode.STREAK_COLUMNS) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    last7Days.forEach { date ->
                        Text(
                            text = DateUtils.formatWeekdayShort(date).take(3).lowercase().replaceFirstChar { it.uppercase() },
                            color = SlateGray,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.width(36.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // HABITS LIST
            if (habitsWithHistory.isEmpty()) {
                TasksEmptyState(isPeriodic = false)
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, top = 6.dp, end = 16.dp, bottom = 80.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(
                        items = habitsWithHistory,
                        key = { it.habit.id }
                    ) { model ->
                        HabitCardWithHistory(
                            model = model,
                            viewMode = viewMode,
                            onToggleDate = { timestamp, completed ->
                                if (model.habit.evaluationType == EvaluationType.CHECKLIST) {
                                    checklistTarget = model.habit.id to timestamp
                                } else {
                                    viewModel.toggleCompletionForDate(model.habit.id, timestamp, completed)
                                }
                            },
                            onArchive = { archive ->
                                viewModel.archiveHabit(model.habit.id, archive)
                            },
                            onDelete = {
                                viewModel.deleteHabit(model.habit)
                            }
                        )
                    }
                }
            }
        }

        // FLOATING VIEW MODE TOGGLE PILL matching Active Archive.jpeg
        Row(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = 16.dp, end = 16.dp)
                .clip(CircleShape)
                .background(SlateGraphite.copy(alpha = 0.95f))
                .border(1.dp, ElevatedSteel, CircleShape)
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            // Streak Columns Segment (||||)
            val isColumns = viewMode == HabitsViewMode.STREAK_COLUMNS
            val columnsBg by animateColorAsState(
                targetValue = if (isColumns) FocusEmerald else Color.Transparent,
                label = "columnsBg"
            )
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(columnsBg)
                    .clickable { viewMode = HabitsViewMode.STREAK_COLUMNS },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = StreakColumnsIcon,
                    contentDescription = "Streak Columns",
                    tint = if (isColumns) DeepObsidian else SlateGray,
                    modifier = Modifier.size(18.dp)
                )
            }

            // Compact Heat-Map Grid Segment (⊞)
            val isGrid = viewMode == HabitsViewMode.COMPACT_GRID
            val gridBg by animateColorAsState(
                targetValue = if (isGrid) FocusEmerald else Color.Transparent,
                label = "gridBg"
            )
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(gridBg)
                    .clickable { viewMode = HabitsViewMode.COMPACT_GRID },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = CompactGridIcon,
                    contentDescription = "Compact Grid",
                    tint = if (isGrid) DeepObsidian else SlateGray,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }

    checklistTarget?.let { (habitId, dateTs) ->
        val model = habitsWithHistory.firstOrNull { it.habit.id == habitId }
        if (model != null) {
            val items = remember(model.habit.checklistItemsJson) {
                ChecklistJsonUtils.deserializeChecklist(model.habit.checklistItemsJson)
            }
            val dayItem = model.compactGridHistory.firstOrNull { it.timestamp == dateTs }
                ?: model.dayHistory.firstOrNull { it.timestamp == dateTs }
            val completedIds = dayItem?.completedChecklistIds ?: emptySet()

            ChecklistBottomSheet(
                title = "${model.habit.name} • ${DateUtils.formatDate(dateTs)}",
                items = items,
                completedItemIds = completedIds,
                onToggleItem = { itemId, isDone ->
                    FeedbackManager.triggerTapHaptic(context)
                    viewModel.toggleChecklistItemForDate(habitId, dateTs, itemId, isDone)
                },
                onDismissRequest = { checklistTarget = null }
            )
        }
    }
}

@Composable
private fun HabitCardWithHistory(
    model: HabitWithHistoryUiModel,
    viewMode: HabitsViewMode,
    onToggleDate: (Long, Boolean) -> Unit,
    onArchive: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }

    val catInfo = getCategoryInfo(model.habit.category)
    val icon = catInfo.icon
    val iconBg = catInfo.containerColor
    val iconTint = catInfo.iconColor

    val frequencyLabel = when (model.habit.frequency) {
        FrequencyType.HOURLY -> "Hourly"
        FrequencyType.DAILY -> "Daily"
        FrequencyType.WEEKLY -> "Weekly"
        FrequencyType.MONTHLY -> "Monthly"
        FrequencyType.REPEAT_N_DAYS -> "Every ${model.habit.frequencyNValue ?: 2}d"
        FrequencyType.DAYS_PER_PERIOD -> "${model.habit.periodDaysCount ?: 1}d / ${model.habit.periodUnit?.name?.lowercase() ?: "week"}"
        FrequencyType.SPECIFIC_DAYS_OF_YEAR -> "Annual"
        FrequencyType.SPECIFIC_DAYS -> "Custom"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SlateGraphite)
            .border(1.dp, ElevatedSteel, RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        // Card Header Row matching Active Archive.jpeg
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                // Category icon box
                Box(
                    modifier = Modifier
                        .size(44.dp)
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

                Column {
                    Text(
                        text = model.habit.name,
                        color = CrispWhite,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(ElevatedSteel)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = frequencyLabel,
                            color = SlateGray,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // 3-dot overflow options menu
            Box {
                Icon(
                    imageVector = CategoryIcons.MoreVert,
                    contentDescription = "Options",
                    tint = SlateGray,
                    modifier = Modifier
                        .size(20.dp)
                        .clickable { showMenu = true }
                )

                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false },
                    modifier = Modifier.background(SlateGraphite)
                ) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = if (model.habit.isArchived) "Unarchive Habit" else "Archive Habit",
                                color = CrispWhite
                            )
                        },
                        onClick = {
                            showMenu = false
                            onArchive(!model.habit.isArchived)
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

        Spacer(modifier = Modifier.height(14.dp))

        if (viewMode == HabitsViewMode.STREAK_COLUMNS) {
            // 7-DAY STREAK HISTORY CIRCLES matching Active Archive.jpeg
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                model.dayHistory.forEach { day ->
                    val circleBorderColor = when {
                        day.isCompleted -> FocusEmerald
                        day.isPartial -> TacticalAmber
                        day.isToday -> CrispWhite
                        else -> TacticalAmber.copy(alpha = 0.45f)
                    }

                    val circleBgColor = when {
                        day.isCompleted -> FocusEmerald
                        day.isPartial -> TacticalAmber.copy(alpha = 0.22f)
                        else -> Color.Transparent
                    }

                    val textColor = when {
                        day.isCompleted -> DeepObsidian
                        else -> CrispWhite
                    }

                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(circleBgColor)
                            .border(
                                width = if (day.isToday) 2.dp else 1.5.dp,
                                color = circleBorderColor,
                                shape = CircleShape
                            )
                            .clickable {
                                onToggleDate(day.timestamp, day.isCompleted)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (day.isCompleted) {
                            Icon(
                                imageVector = FormIcons.Check,
                                contentDescription = "Done",
                                tint = DeepObsidian,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Text(
                                text = day.dayNumber,
                                color = textColor,
                                fontSize = 13.sp,
                                fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }
        } else {
            // COMPACT 28-DAY (4 WEEKS) HEAT-MAP GRID VIEW
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // 4 rows of 7 days
                model.compactGridHistory.chunked(7).forEach { weekChunk ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        weekChunk.forEach { day ->
                            val squareBg = when {
                                day.isCompleted -> FocusEmerald
                                day.isPartial -> TacticalAmber.copy(alpha = 0.3f)
                                else -> ElevatedSteel
                            }
                            val squareBorder = if (day.isToday) CrispWhite else Color.Transparent

                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(squareBg)
                                    .border(if (day.isToday) 1.5.dp else 0.dp, squareBorder, RoundedCornerShape(6.dp))
                                    .clickable {
                                        onToggleDate(day.timestamp, day.isCompleted)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (day.isCompleted) {
                                    Icon(
                                        imageVector = FormIcons.Check,
                                        contentDescription = "Done",
                                        tint = DeepObsidian,
                                        modifier = Modifier.size(14.dp)
                                    )
                                } else {
                                    Text(
                                        text = day.dayNumber,
                                        color = if (day.isToday) CrispWhite else SlateGray,
                                        fontSize = 11.sp,
                                        fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Slim bottom progress line indicator
        LinearProgressIndicator(
            progress = { model.completionPercentage / 100f },
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .clip(CircleShape),
            color = if (model.completionPercentage > 0) FocusEmerald else ElevatedSteel,
            trackColor = ElevatedSteel.copy(alpha = 0.5f),
            strokeCap = StrokeCap.Round
        )
    }
}
