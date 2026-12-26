package com.personalvault.ui.components.form

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personalvault.data.local.model.ChecklistItem
import com.personalvault.data.local.model.EvaluationType
import com.personalvault.data.local.model.GoalType
import com.personalvault.data.local.model.StopwatchGoalType
import com.personalvault.data.local.model.TimerCompletionGoal
import com.personalvault.ui.theme.CrispWhite
import com.personalvault.ui.theme.ElevatedSteel
import com.personalvault.ui.theme.FocusEmerald
import com.personalvault.ui.theme.SlateGraphite
import com.personalvault.ui.theme.SlateGray
import com.personalvault.ui.util.ChecklistJsonUtils
import java.util.UUID

data class EvaluationSpecResult(
    val evaluationType: EvaluationType,
    val targetNumericValue: Double?,
    val targetUnit: String?,
    val goalType: GoalType?,
    val timerDurationMinutes: Int?,
    val timerCompletionGoal: TimerCompletionGoal?,
    val timerCustomGoalMinutes: Int?,
    val stopwatchGoalType: StopwatchGoalType?,
    val stopwatchTargetValue: Double?,
    val checklistItemsJson: String?
)

@Stable
class EvaluationFormState {
    var evaluationType by mutableStateOf(EvaluationType.YES_NO)
    var targetNumericValueText by mutableStateOf("")
    var targetUnit by mutableStateOf("")
    var goalType by mutableStateOf(GoalType.AT_LEAST)
    var timerDurationText by mutableStateOf("25")
    var timerUnit by mutableStateOf("minutes")
    var timerCompletionGoal by mutableStateOf(TimerCompletionGoal.FULL_DURATION)
    var timerCustomGoalMinutesText by mutableStateOf("")
    var stopwatchGoalType by mutableStateOf(StopwatchGoalType.ANY_ACTIVITY)
    var stopwatchTargetText by mutableStateOf("")
    val checklistItems = mutableStateListOf<ChecklistItem>()

    fun populateFrom(
        evalType: EvaluationType,
        targetNumericValue: Double?,
        targetUnitValue: String?,
        goalTypeValue: GoalType?,
        timerDurationMinutes: Int?,
        timerCompletionGoalValue: TimerCompletionGoal?,
        timerCustomGoalMinutes: Int?,
        stopwatchGoalTypeValue: StopwatchGoalType?,
        stopwatchTargetValue: Double?,
        checklistJson: String?
    ) {
        evaluationType = evalType
        targetNumericValueText = targetNumericValue?.let {
            if (it % 1.0 == 0.0) it.toInt().toString() else it.toString()
        } ?: ""
        targetUnit = targetUnitValue ?: ""
        goalType = goalTypeValue ?: GoalType.AT_LEAST
        timerDurationText = (timerDurationMinutes ?: 25).toString()
        timerUnit = "minutes"
        timerCompletionGoal = timerCompletionGoalValue ?: TimerCompletionGoal.FULL_DURATION
        timerCustomGoalMinutesText = timerCustomGoalMinutes?.toString() ?: ""
        stopwatchGoalType = stopwatchGoalTypeValue ?: StopwatchGoalType.ANY_ACTIVITY
        stopwatchTargetText = stopwatchTargetValue?.let { raw ->
            if (stopwatchGoalTypeValue == StopwatchGoalType.TIME_GOAL) {
                (raw / 60.0).toInt().coerceAtLeast(1).toString()
            } else {
                raw.toInt().toString()
            }
        } ?: ""
        checklistItems.clear()
        checklistJson?.let {
            checklistItems.addAll(ChecklistJsonUtils.deserializeChecklist(it))
        }
    }

    /**
     * Validates inputs and builds normalized persistence fields.
     * Returns `null` (with an error message via [onValidationError]) if invalid.
     */
    fun buildSpecOrError(onValidationError: (String) -> Unit): EvaluationSpecResult? {
        val cleanedChecklist = checklistItems
            .map { it.copy(text = it.text.trim()) }
            .filter { it.text.isNotEmpty() }

        if (evaluationType == EvaluationType.CHECKLIST && cleanedChecklist.isEmpty()) {
            onValidationError("Please add at least one checklist item")
            return null
        }

        val targetNum = when (evaluationType) {
            EvaluationType.NUMERIC_VALUE -> targetNumericValueText.toDoubleOrNull()
            EvaluationType.TIMER -> {
                val dur = timerDurationText.toDoubleOrNull() ?: 25.0
                if (timerUnit == "hours") dur * 60 else dur
            }
            EvaluationType.STOPWATCH -> when (stopwatchGoalType) {
                StopwatchGoalType.ANY_ACTIVITY -> 1.0
                StopwatchGoalType.TIME_GOAL -> {
                    val mins = (stopwatchTargetText.toDoubleOrNull() ?: 20.0).coerceAtLeast(1.0)
                    mins * 60.0
                }
                StopwatchGoalType.SESSION_GOAL -> (stopwatchTargetText.toDoubleOrNull() ?: 1.0).coerceAtLeast(1.0)
            }
            else -> null
        }

        val timerDurationMins = if (evaluationType == EvaluationType.TIMER) {
            val d = timerDurationText.toIntOrNull() ?: 25
            if (timerUnit == "hours") d * 60 else d
        } else null

        val timerCustomGoalMins = if (
            evaluationType == EvaluationType.TIMER &&
            timerCompletionGoal == TimerCompletionGoal.CUSTOM_GOAL
        ) {
            timerCustomGoalMinutesText.toIntOrNull()
        } else null

        val stopwatchTargetVal = if (evaluationType == EvaluationType.STOPWATCH) {
            when (stopwatchGoalType) {
                StopwatchGoalType.ANY_ACTIVITY -> null
                StopwatchGoalType.TIME_GOAL -> {
                    val mins = (stopwatchTargetText.toDoubleOrNull() ?: 20.0).coerceAtLeast(1.0)
                    mins * 60.0
                }
                StopwatchGoalType.SESSION_GOAL -> (stopwatchTargetText.toDoubleOrNull() ?: 1.0).coerceAtLeast(1.0)
            }
        } else null

        val checklistJson = if (
            evaluationType == EvaluationType.CHECKLIST ||
            (evaluationType == EvaluationType.TIMER && cleanedChecklist.isNotEmpty())
        ) {
            ChecklistJsonUtils.serializeChecklist(cleanedChecklist)
        } else null

        return EvaluationSpecResult(
            evaluationType = evaluationType,
            targetNumericValue = targetNum,
            targetUnit = targetUnit.ifBlank { null },
            goalType = if (evaluationType == EvaluationType.NUMERIC_VALUE) goalType else null,
            timerDurationMinutes = timerDurationMins,
            timerCompletionGoal = if (evaluationType == EvaluationType.TIMER) timerCompletionGoal else null,
            timerCustomGoalMinutes = timerCustomGoalMins,
            stopwatchGoalType = if (evaluationType == EvaluationType.STOPWATCH) stopwatchGoalType else null,
            stopwatchTargetValue = stopwatchTargetVal,
            checklistItemsJson = checklistJson
        )
    }
}

@Composable
fun rememberEvaluationFormState(): EvaluationFormState = remember { EvaluationFormState() }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EvaluationTypeSection(
    state: EvaluationFormState,
    activityLabel: String = "activity"
) {
    var showGoalTypePicker by remember { mutableStateOf(false) }

    val availableEvaluationTypes = remember(activityLabel) {
        listOf(
            EvaluationType.YES_NO to ("YES OR NO" to "If you simply want to keep track of whether you achieve the $activityLabel or not?"),
            EvaluationType.NUMERIC_VALUE to ("NUMERIC VALUE" to "Do you want to set a target or limit as a value for the $activityLabel?"),
            EvaluationType.CHECKLIST to ("CHECKLIST" to "Completed only when every item in the checklist is checked off."),
            EvaluationType.TIMER to ("TIMER" to "Track duration with a countdown timer and alarm when finished."),
            EvaluationType.STOPWATCH to ("STOPWATCH" to "Track time across sessions with or without a target goal.")
        )
    }

    FormSectionCard(title = "Evaluation type") {
        availableEvaluationTypes.forEach { (evalType, textPair) ->
            val (title, description) = textPair
            val isSelected = state.evaluationType == evalType
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isSelected) ElevatedSteel else Color.Transparent)
                    .clickable { state.evaluationType = evalType }
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = title,
                        color = if (isSelected) FocusEmerald else CrispWhite,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (isSelected) {
                        Icon(
                            imageVector = FormIcons.Check,
                            contentDescription = "Selected",
                            tint = FocusEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Text(
                    text = description,
                    color = SlateGray,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
        }

        // NUMERIC_VALUE inputs
        AnimatedVisibility(visible = state.evaluationType == EvaluationType.NUMERIC_VALUE) {
            Column(modifier = Modifier.padding(top = 10.dp)) {
                val goalTypeLabel = when (state.goalType) {
                    GoalType.AT_LEAST -> "At least"
                    GoalType.AT_MOST -> "At most"
                    GoalType.EXACTLY -> "Exactly"
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ElevatedSteel)
                        .clickable { showGoalTypePicker = true }
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Goal type",
                        color = CrispWhite,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = goalTypeLabel,
                            color = CrispWhite,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Icon(
                            imageVector = FormIcons.ChevronRight,
                            contentDescription = null,
                            tint = SlateGray,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Goal",
                    color = SlateGray,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                FormTextField(
                    value = state.targetNumericValueText,
                    onValueChange = { state.targetNumericValueText = it },
                    placeholder = "Enter goal",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Unit",
                    color = SlateGray,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                FormTextField(
                    value = state.targetUnit,
                    onValueChange = { state.targetUnit = it },
                    placeholder = "e.g., km, pages"
                )
            }
        }

        // TIMER inputs
        AnimatedVisibility(visible = state.evaluationType == EvaluationType.TIMER) {
            Column(modifier = Modifier.padding(top = 10.dp)) {
                Text(
                    text = "Time duration",
                    color = SlateGray,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FormTextField(
                        value = state.timerDurationText,
                        onValueChange = { state.timerDurationText = it.filter { c -> c.isDigit() } },
                        placeholder = "Enter duration",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(ElevatedSteel)
                            .clickable {
                                state.timerUnit = if (state.timerUnit == "minutes") "hours" else "minutes"
                            }
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${state.timerUnit} ▾",
                            color = CrispWhite,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Completion goal",
                    color = SlateGray,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(bottom = 6.dp)
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(ElevatedSteel)
                ) {
                    val isFullDuration = state.timerCompletionGoal == TimerCompletionGoal.FULL_DURATION
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { state.timerCompletionGoal = TimerCompletionGoal.FULL_DURATION }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Full duration",
                            color = CrispWhite,
                            fontSize = 15.sp,
                            fontWeight = if (isFullDuration) FontWeight.SemiBold else FontWeight.Normal
                        )
                        if (isFullDuration) {
                            Icon(
                                imageVector = FormIcons.Check,
                                contentDescription = "Selected",
                                tint = FocusEmerald,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    HorizontalDivider(
                        color = SlateGraphite,
                        thickness = 1.dp,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )

                    val isCustomGoal = state.timerCompletionGoal == TimerCompletionGoal.CUSTOM_GOAL
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { state.timerCompletionGoal = TimerCompletionGoal.CUSTOM_GOAL }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Custom goal",
                            color = CrispWhite,
                            fontSize = 15.sp,
                            fontWeight = if (isCustomGoal) FontWeight.SemiBold else FontWeight.Normal
                        )
                        if (isCustomGoal) {
                            Icon(
                                imageVector = FormIcons.Check,
                                contentDescription = "Selected",
                                tint = FocusEmerald,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                if (state.timerCompletionGoal == TimerCompletionGoal.CUSTOM_GOAL) {
                    Spacer(modifier = Modifier.height(8.dp))
                    FormTextField(
                        value = state.timerCustomGoalMinutesText,
                        onValueChange = { state.timerCustomGoalMinutesText = it.filter { c -> c.isDigit() } },
                        label = "Custom goal duration (minutes)",
                        placeholder = "e.g., 15",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                ChecklistItemsEditor(
                    items = state.checklistItems,
                    title = "Checklist",
                    optionalBadge = true
                )
            }
        }

        // STOPWATCH inputs
        AnimatedVisibility(visible = state.evaluationType == EvaluationType.STOPWATCH) {
            Column(modifier = Modifier.padding(top = 10.dp)) {
                Text(
                    text = "Completion goal",
                    color = SlateGray,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(bottom = 6.dp)
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(ElevatedSteel)
                ) {
                    val isAny = state.stopwatchGoalType == StopwatchGoalType.ANY_ACTIVITY
                    StopwatchGoalOptionRow(
                        title = "Any activity",
                        subtitle = "Any time logged counts as complete",
                        isSelected = isAny,
                        onClick = { state.stopwatchGoalType = StopwatchGoalType.ANY_ACTIVITY }
                    )

                    HorizontalDivider(
                        color = SlateGraphite,
                        thickness = 1.dp,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )

                    val isTime = state.stopwatchGoalType == StopwatchGoalType.TIME_GOAL
                    StopwatchGoalOptionRow(
                        title = "Time goal",
                        subtitle = "Complete when you reach target duration",
                        isSelected = isTime,
                        onClick = { state.stopwatchGoalType = StopwatchGoalType.TIME_GOAL }
                    )

                    HorizontalDivider(
                        color = SlateGraphite,
                        thickness = 1.dp,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )

                    val isSession = state.stopwatchGoalType == StopwatchGoalType.SESSION_GOAL
                    StopwatchGoalOptionRow(
                        title = "Session goal",
                        subtitle = "Complete when you finish target number of sessions",
                        isSelected = isSession,
                        onClick = { state.stopwatchGoalType = StopwatchGoalType.SESSION_GOAL }
                    )
                }

                if (state.stopwatchGoalType == StopwatchGoalType.TIME_GOAL) {
                    Spacer(modifier = Modifier.height(10.dp))
                    FormTextField(
                        value = state.stopwatchTargetText,
                        onValueChange = { state.stopwatchTargetText = it.filter { c -> c.isDigit() } },
                        label = "Target duration (minutes)",
                        placeholder = "e.g., 20",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                } else if (state.stopwatchGoalType == StopwatchGoalType.SESSION_GOAL) {
                    Spacer(modifier = Modifier.height(10.dp))
                    FormTextField(
                        value = state.stopwatchTargetText,
                        onValueChange = { state.stopwatchTargetText = it.filter { c -> c.isDigit() } },
                        label = "Target sessions",
                        placeholder = "e.g., 3",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
            }
        }

        // CHECKLIST inputs
        AnimatedVisibility(visible = state.evaluationType == EvaluationType.CHECKLIST) {
            Column(modifier = Modifier.padding(top = 10.dp)) {
                ChecklistItemsEditor(
                    items = state.checklistItems,
                    title = "Checklist Sub-items",
                    optionalBadge = false
                )
            }
        }
    }

    if (showGoalTypePicker) {
        GoalTypePickerSheet(
            selectedGoalType = state.goalType,
            onGoalTypeSelected = { state.goalType = it },
            onDismissRequest = { showGoalTypePicker = false }
        )
    }
}

@Composable
private fun StopwatchGoalOptionRow(
    title: String,
    subtitle: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = CrispWhite,
                fontSize = 15.sp,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
            )
            Text(
                text = subtitle,
                color = SlateGray,
                fontSize = 12.sp
            )
        }
        if (isSelected) {
            Icon(
                imageVector = FormIcons.Check,
                contentDescription = "Selected",
                tint = FocusEmerald,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun ChecklistItemsEditor(
    items: MutableList<ChecklistItem>,
    title: String,
    optionalBadge: Boolean
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(bottom = 8.dp)
    ) {
        Text(
            text = title,
            color = CrispWhite,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )
        if (optionalBadge) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(ElevatedSteel)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text("OPTIONAL", color = SlateGray, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
    }

    items.forEachIndexed { index, item ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = FormIcons.DragHandle,
                contentDescription = null,
                tint = SlateGray,
                modifier = Modifier.size(20.dp)
            )
            FormTextField(
                value = item.text,
                onValueChange = { newTxt ->
                    items[index] = item.copy(text = newTxt)
                },
                placeholder = "Item ${index + 1}",
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = { items.removeAt(index) },
                modifier = Modifier.size(24.dp)
            ) {
                Icon(
                    imageVector = FormIcons.Delete,
                    contentDescription = "Delete item",
                    tint = Color(0xFFF87171),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable {
                items.add(
                    ChecklistItem(
                        id = UUID.randomUUID().toString(),
                        text = "",
                        isDone = false
                    )
                )
            }
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = FormIcons.Plus,
            contentDescription = "Add item",
            tint = FocusEmerald,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "Add item",
            color = FocusEmerald,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
