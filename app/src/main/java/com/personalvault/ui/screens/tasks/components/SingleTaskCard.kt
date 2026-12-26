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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.personalvault.data.local.model.LogStatus
import com.personalvault.data.local.model.PriorityLevel
import com.personalvault.domain.engine.HabitEvaluationEngine
import com.personalvault.ui.components.form.FormIcons
import com.personalvault.ui.theme.CrispWhite
import com.personalvault.ui.theme.DeepObsidian
import com.personalvault.ui.theme.ElevatedSteel
import com.personalvault.ui.theme.FocusEmerald
import com.personalvault.ui.theme.SlateGraphite
import com.personalvault.ui.theme.SlateGray
import com.personalvault.ui.theme.TacticalAmber
import com.personalvault.ui.util.DateUtils

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SingleTaskCard(
    task: TaskEntity,
    liveSessionBadge: String? = null,
    isSessionRunning: Boolean = false,
    onAction: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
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

    val evalStatus = HabitEvaluationEngine.evaluateTaskStatus(task)
    val isCompleted = evalStatus == LogStatus.COMPLETED
    val isPartial = evalStatus == LogStatus.PARTIAL
    val counterBadge = HabitEvaluationEngine.formatTaskCounterBadge(task)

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
                label = "swipeBgColor"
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
                    contentDescription = "Delete task",
                    tint = CrispWhite,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(SlateGraphite)
                .border(1.dp, ElevatedSteel, RoundedCornerShape(14.dp))
                .clickable(onClick = onAction)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            val checkBg by animateColorAsState(
                targetValue = when {
                    isCompleted -> FocusEmerald
                    isPartial -> TacticalAmber.copy(alpha = 0.2f)
                    else -> Color.Transparent
                },
                label = "checkboxBg"
            )
            val checkBorder = when {
                isCompleted -> FocusEmerald
                isPartial -> TacticalAmber
                else -> SlateGray.copy(alpha = 0.5f)
            }

            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(checkBg)
                    .border(1.5.dp, checkBorder, RoundedCornerShape(7.dp))
                    .clickable(onClick = onAction),
                contentAlignment = Alignment.Center
            ) {
                when {
                    isCompleted -> {
                        Icon(
                            imageVector = FormIcons.Check,
                            contentDescription = "Completed",
                            tint = DeepObsidian,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    isPartial -> {
                        Text(
                            text = "••",
                            color = TacticalAmber,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.name,
                    color = if (isCompleted) SlateGray else CrispWhite,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    textDecoration = if (isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (!task.description.isNullOrBlank()) {
                    Text(
                        text = task.description,
                        color = SlateGray,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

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
                            text = task.category,
                            color = SlateGray,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    if (counterBadge != null) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    if (isCompleted) FocusEmerald.copy(alpha = 0.16f)
                                    else if (isPartial) TacticalAmber.copy(alpha = 0.16f)
                                    else ElevatedSteel
                                )
                                .padding(horizontal = 8.dp, vertical = 2.dp)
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

                    if (task.priority == PriorityLevel.HIGH || task.priority == PriorityLevel.URGENT) {
                        val flagColor = if (task.priority == PriorityLevel.URGENT) Color(0xFFEF4444) else TacticalAmber
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(flagColor.copy(alpha = 0.18f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = FormIcons.Flag,
                                contentDescription = null,
                                tint = flagColor,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = task.priority.name.lowercase().replaceFirstChar { it.uppercase() },
                                color = flagColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    task.dueDate?.let { dueMillis ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = FormIcons.Calendar,
                                contentDescription = null,
                                tint = SlateGray,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = DateUtils.formatDate(dueMillis),
                                color = SlateGray,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
