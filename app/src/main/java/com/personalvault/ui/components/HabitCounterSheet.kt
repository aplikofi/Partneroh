package com.personalvault.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personalvault.data.local.entity.HabitEntity
import com.personalvault.data.local.entity.TaskEntity
import com.personalvault.data.local.model.GoalType
import com.personalvault.ui.theme.CrispWhite
import com.personalvault.ui.theme.DeepObsidian
import com.personalvault.ui.theme.ElevatedSteel
import com.personalvault.ui.theme.FocusEmerald
import com.personalvault.ui.theme.SlateGraphite
import com.personalvault.ui.theme.SlateGray

private val CloseIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "Close",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.White)) {
            moveTo(19f, 6.41f)
            lineTo(17.59f, 5f)
            lineTo(12f, 10.59f)
            lineTo(6.41f, 5f)
            lineTo(5f, 6.41f)
            lineTo(10.59f, 12f)
            lineTo(5f, 17.59f)
            lineTo(6.41f, 19f)
            lineTo(12f, 13.41f)
            lineTo(17.59f, 19f)
            lineTo(19f, 17.59f)
            lineTo(13.41f, 12f)
            close()
        }
    }.build()
}

private val MinusIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "Minus",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.White)) {
            moveTo(19f, 13f)
            horizontalLineTo(5f)
            verticalLineTo(11f)
            horizontalLineTo(19f)
            verticalLineTo(13f)
            close()
        }
    }.build()
}

private val PlusIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "Plus",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.White)) {
            moveTo(19f, 13f)
            horizontalLineTo(13f)
            verticalLineTo(19f)
            horizontalLineTo(11f)
            verticalLineTo(13f)
            horizontalLineTo(5f)
            verticalLineTo(11f)
            horizontalLineTo(11f)
            verticalLineTo(5f)
            horizontalLineTo(13f)
            verticalLineTo(11f)
            horizontalLineTo(19f)
            verticalLineTo(13f)
            close()
        }
    }.build()
}

/**
 * Dynamic Counter Bottom Sheet matching `_design_ref/Habit Counter.jpeg` 1:1
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitCounterSheet(
    habit: HabitEntity,
    currentValue: Double,
    onSaveValue: (Double) -> Unit,
    onDismissRequest: () -> Unit,
    sheetState: SheetState = rememberModalBottomSheetState()
) {
    ActivityCounterSheet(
        title = habit.name,
        targetNumericValue = habit.targetNumericValue,
        targetUnit = habit.targetUnit,
        goalType = habit.goalType,
        currentValue = currentValue,
        onSaveValue = onSaveValue,
        onDismissRequest = onDismissRequest,
        sheetState = sheetState
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskCounterSheet(
    task: TaskEntity,
    onSaveValue: (Double) -> Unit,
    onDismissRequest: () -> Unit,
    sheetState: SheetState = rememberModalBottomSheetState()
) {
    ActivityCounterSheet(
        title = task.name,
        targetNumericValue = task.targetNumericValue,
        targetUnit = task.targetUnit,
        goalType = task.goalType,
        currentValue = task.loggedValue,
        onSaveValue = onSaveValue,
        onDismissRequest = onDismissRequest,
        sheetState = sheetState
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ActivityCounterSheet(
    title: String,
    targetNumericValue: Double?,
    targetUnit: String?,
    goalType: GoalType?,
    currentValue: Double,
    onSaveValue: (Double) -> Unit,
    onDismissRequest: () -> Unit,
    sheetState: SheetState = rememberModalBottomSheetState()
) {
    var count by remember(currentValue) { mutableDoubleStateOf(currentValue) }

    val targetGoal = targetNumericValue ?: 1.0
    val targetUnitText = targetUnit?.let { " $it" } ?: ""
    val goalPrefix = when (goalType ?: GoalType.AT_LEAST) {
        GoalType.AT_LEAST -> "At least"
        GoalType.AT_MOST -> "At most"
        GoalType.EXACTLY -> "Exactly"
    }
    val goalSubtitle = "Goal: $goalPrefix ${targetGoal.toInt()}$targetUnitText"

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = SlateGraphite,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .size(width = 36.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(ElevatedSteel)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 36.dp)
        ) {
            // Header Row matching Habit Counter.jpeg
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 28.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = title,
                        color = CrispWhite,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = goalSubtitle,
                        color = SlateGray,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Normal
                    )
                }

                // Close button (✕)
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(ElevatedSteel)
                        .clickable(onClick = onDismissRequest),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = CloseIcon,
                        contentDescription = "Close",
                        tint = CrispWhite,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Interactive Counter Row matching Habit Counter.jpeg
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Minus button (-)
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(FocusEmerald)
                        .clickable {
                            if (count > 0.0) {
                                count = (count - 1.0).coerceAtLeast(0.0)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = MinusIcon,
                        contentDescription = "Decrease",
                        tint = DeepObsidian,
                        modifier = Modifier.size(24.dp)
                    )
                }

                // Value Display in Center
                Text(
                    text = if (count % 1.0 == 0.0) count.toInt().toString() else "%.1f".format(count),
                    color = CrispWhite,
                    fontSize = 44.sp,
                    fontWeight = FontWeight.Bold
                )

                // Plus button (+)
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(FocusEmerald)
                        .clickable {
                            count += 1.0
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = PlusIcon,
                        contentDescription = "Increase",
                        tint = DeepObsidian,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Save Full-Width Pill Button matching Habit Counter.jpeg
            Button(
                onClick = {
                    onSaveValue(count)
                    onDismissRequest()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = FocusEmerald,
                    contentColor = DeepObsidian
                ),
                shape = CircleShape
            ) {
                Text(
                    text = "Save",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

