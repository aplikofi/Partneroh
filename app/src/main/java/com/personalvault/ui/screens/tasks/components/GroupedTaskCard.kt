package com.personalvault.ui.screens.tasks.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personalvault.data.local.entity.TaskEntity
import com.personalvault.data.local.model.EvaluationType
import com.personalvault.data.local.model.LogStatus
import com.personalvault.domain.engine.HabitEvaluationEngine
import com.personalvault.ui.components.CategoryIcons
import com.personalvault.ui.components.form.FormIcons
import com.personalvault.ui.components.form.getCategoryInfo
import com.personalvault.ui.theme.CrispWhite
import com.personalvault.ui.theme.ElevatedSteel
import com.personalvault.ui.theme.FocusEmerald
import com.personalvault.ui.theme.SlateGraphite
import com.personalvault.ui.theme.SlateGray
import com.personalvault.ui.theme.TacticalAmber
import com.personalvault.util.ReminderScheduler
import java.util.Locale

@Composable
fun GroupedTasksSection(
    dateHeader: String,
    tasks: List<TaskEntity>,
    sessionBadges: Map<Long, Pair<String, Boolean>> = emptyMap(),
    onAction: (TaskEntity) -> Unit,
    onDelete: (TaskEntity) -> Unit,
    onEdit: (TaskEntity) -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp)
    ) {
        Text(
            text = dateHeader,
            color = SlateGray,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(SlateGraphite)
        ) {
            tasks.forEachIndexed { index, task ->
                val sessionInfo = sessionBadges[task.id]
                GroupedTaskRow(
                    task = task,
                    liveSessionBadge = sessionInfo?.first,
                    isSessionRunning = sessionInfo?.second == true,
                    onAction = { onAction(task) },
                    onDelete = { onDelete(task) },
                    onEdit = { onEdit(task) }
                )
                if (index < tasks.size - 1) {
                    HorizontalDivider(
                        color = ElevatedSteel,
                        thickness = 1.dp,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GroupedTaskRow(
    task: TaskEntity,
    liveSessionBadge: String? = null,
    isSessionRunning: Boolean = false,
    onAction: () -> Unit,
    onDelete: () -> Unit,
    onEdit: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }

    val catInfo = getCategoryInfo(task.category)
    val evalStatus = HabitEvaluationEngine.evaluateTaskStatus(task)
    val isCompleted = evalStatus == LogStatus.COMPLETED
    val isPartial = evalStatus == LogStatus.PARTIAL
    val counterBadge = HabitEvaluationEngine.formatTaskCounterBadge(task)

    val reminderDisplay = remember(task.reminderTimesJson, task.reminderHour, task.reminderMinute) {
        val jsonList = ReminderScheduler.parseReminderTimesJson(task.reminderTimesJson)
        if (jsonList.isNotEmpty()) {
            jsonList.joinToString(", ")
        } else if (task.reminderEnabled && task.reminderHour != null && task.reminderMinute != null) {
            val period = if (task.reminderHour >= 12) "PM" else "AM"
            val h12 = when (val h = task.reminderHour % 12) {
                0 -> 12
                else -> h
            }
            String.format(Locale.getDefault(), "%02d:%02d %s", h12, task.reminderMinute, period)
        } else {
            null
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onAction)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(catInfo.containerColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = catInfo.icon,
                contentDescription = task.category,
                tint = catInfo.iconColor,
                modifier = Modifier.size(22.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = task.name,
                color = if (isCompleted) SlateGray else CrispWhite,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                textDecoration = if (isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (reminderDisplay != null || counterBadge != null || liveSessionBadge != null) {
                Spacer(modifier = Modifier.height(6.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (counterBadge != null) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    if (isCompleted) FocusEmerald.copy(alpha = 0.16f)
                                    else if (isPartial) TacticalAmber.copy(alpha = 0.16f)
                                    else ElevatedSteel
                                )
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = counterBadge,
                                color = when {
                                    isCompleted -> FocusEmerald
                                    isPartial -> TacticalAmber
                                    else -> SlateGray
                                },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (liveSessionBadge != null) {
                        val badgeColor = if (isSessionRunning) FocusEmerald else TacticalAmber
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(badgeColor.copy(alpha = 0.18f))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = liveSessionBadge,
                                color = badgeColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (reminderDisplay != null) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(ElevatedSteel)
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = FormIcons.Bell,
                                contentDescription = "Reminders",
                                tint = SlateGray,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = reminderDisplay,
                                color = SlateGray,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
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
                val primaryLabel = when (task.evaluationType) {
                    EvaluationType.CHECKLIST -> "Open Checklist"
                    EvaluationType.YES_NO -> if (isCompleted) "Mark Incomplete" else "Mark Complete"
                    else -> "Open Tracker"
                }
                DropdownMenuItem(
                    text = {
                        Text(
                            text = primaryLabel,
                            color = if (task.evaluationType == EvaluationType.YES_NO && isCompleted) {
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
}
