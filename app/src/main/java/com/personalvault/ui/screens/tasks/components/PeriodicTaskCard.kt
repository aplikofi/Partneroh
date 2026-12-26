package com.personalvault.ui.screens.tasks.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personalvault.data.local.model.EvaluationType
import com.personalvault.data.local.model.FrequencyType
import com.personalvault.data.local.model.LogStatus
import com.personalvault.ui.components.CategoryIcons
import com.personalvault.ui.components.form.FormIcons
import com.personalvault.ui.screens.tasks.PeriodicTaskUiModel
import com.personalvault.ui.theme.CrispWhite
import com.personalvault.ui.theme.DeepObsidian
import com.personalvault.ui.theme.ElevatedSteel
import com.personalvault.ui.theme.FocusEmerald
import com.personalvault.ui.theme.SlateGraphite
import com.personalvault.ui.theme.SlateGray
import com.personalvault.ui.theme.TacticalAmber
import com.personalvault.ui.util.ChecklistJsonUtils

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PeriodicTaskCard(
    model: PeriodicTaskUiModel,
    liveSessionBadge: String? = null,
    isSessionRunning: Boolean = false,
    onAction: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val habit = model.habit
    var showMenu by remember { mutableStateOf(false) }

    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart || value == SwipeToDismissBoxValue.StartToEnd) {
                onDelete()
                true
            } else {
                false
            }
        }
    )

    val checklistItems = remember(habit.checklistItemsJson) {
        ChecklistJsonUtils.deserializeChecklist(habit.checklistItemsJson)
    }

    val frequencyLabel = when (habit.frequency) {
        FrequencyType.HOURLY -> "Hourly"
        FrequencyType.DAILY -> "Daily"
        FrequencyType.WEEKLY -> "Weekly"
        FrequencyType.MONTHLY -> "Monthly"
        FrequencyType.REPEAT_N_DAYS -> "Every ${habit.frequencyNValue ?: 2}d"
        FrequencyType.DAYS_PER_PERIOD -> "${habit.periodDaysCount ?: 1}d / ${habit.periodUnit?.name?.lowercase() ?: "week"}"
        FrequencyType.SPECIFIC_DAYS_OF_YEAR -> "Annual"
        FrequencyType.SPECIFIC_DAYS -> habit.frequencyDaysMask?.replace(",", " ") ?: "Specific"
    }

    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier.clip(RoundedCornerShape(14.dp)),
        backgroundContent = {
            val color by animateColorAsState(
                targetValue = if (dismissState.targetValue != SwipeToDismissBoxValue.Settled) {
                    Color(0xFFEF4444)
                } else {
                    ElevatedSteel
                },
                label = "swipeBgColorPeriodic"
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(color)
                    .padding(horizontal = 20.dp),
                contentAlignment = if (dismissState.dismissDirection == SwipeToDismissBoxValue.StartToEnd) {
                    Alignment.CenterStart
                } else {
                    Alignment.CenterEnd
                }
            ) {
                Icon(
                    imageVector = FormIcons.Delete,
                    contentDescription = "Delete periodic task",
                    tint = CrispWhite,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(SlateGraphite)
                .border(1.dp, ElevatedSteel, RoundedCornerShape(14.dp))
                .clickable(onClick = onAction)
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Completion Circle
                val circleBg by animateColorAsState(
                    targetValue = when {
                        model.isCompleted -> FocusEmerald
                        else -> ElevatedSteel
                    },
                    label = "periodicCircleBg"
                )
                val circleBorder = when {
                    model.isCompleted -> FocusEmerald
                    model.isPartial -> TacticalAmber
                    model.status == LogStatus.FAILED -> Color(0xFFEF4444)
                    else -> SlateGray.copy(alpha = 0.5f)
                }
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(circleBg)
                        .border(if (model.isCompleted || model.isPartial) 2.dp else 1.5.dp, circleBorder, CircleShape)
                        .clickable(onClick = onAction),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        model.isCompleted -> {
                            Icon(
                                imageVector = FormIcons.Check,
                                contentDescription = "Completed",
                                tint = DeepObsidian,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        model.isPartial -> {
                            Text(
                                text = "••",
                                color = TacticalAmber,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Text(
                    text = habit.name,
                    color = if (model.isCompleted) SlateGray else CrispWhite,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    textDecoration = if (model.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(FocusEmerald.copy(alpha = 0.16f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = frequencyLabel,
                        color = FocusEmerald,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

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
                            text = { Text("Edit", color = CrispWhite) },
                            onClick = {
                                showMenu = false
                                onEdit()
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

            if (!habit.description.isNullOrBlank()) {
                Text(
                    text = habit.description,
                    color = SlateGray,
                    fontSize = 13.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Metadata row
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(ElevatedSteel)
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = habit.category,
                        color = SlateGray,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                val evalLabel = when (habit.evaluationType) {
                    EvaluationType.CHECKLIST -> "Checklist (${model.counterBadge ?: "0/${checklistItems.size}"})"
                    EvaluationType.TIMER -> "Timer (${model.counterBadge ?: "${habit.timerDurationMinutes ?: 25}m"})"
                    EvaluationType.STOPWATCH -> "Stopwatch (${model.counterBadge ?: "0s"})"
                    EvaluationType.NUMERIC_VALUE -> "Counter (${model.counterBadge ?: "0"})"
                    EvaluationType.YES_NO -> "Yes/No"
                }
                val evalColor = when {
                    model.isCompleted -> FocusEmerald
                    model.isPartial -> TacticalAmber
                    else -> TacticalAmber
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(evalColor.copy(alpha = 0.16f))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = evalLabel,
                        color = evalColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (model.isCarriedOver) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(TacticalAmber.copy(alpha = 0.16f))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = model.carriedOverFromLabel ?: "Carried over",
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
                            .padding(horizontal = 8.dp, vertical = 2.dp)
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

            // Sub-checklist preview showing checked state for today
            if (habit.evaluationType == EvaluationType.CHECKLIST && checklistItems.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(ElevatedSteel.copy(alpha = 0.5f))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    checklistItems.take(3).forEach { item ->
                        val isDone = item.id in model.completedChecklistIds
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (isDone) FocusEmerald else SlateGray)
                            )
                            Text(
                                text = item.text,
                                color = if (isDone) SlateGray else CrispWhite.copy(alpha = 0.9f),
                                fontSize = 12.sp,
                                textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (checklistItems.size > 3) {
                        Text(
                            text = "+ ${checklistItems.size - 3} more items",
                            color = SlateGray,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(start = 14.dp)
                        )
                    }
                }
            }
        }
    }
}
