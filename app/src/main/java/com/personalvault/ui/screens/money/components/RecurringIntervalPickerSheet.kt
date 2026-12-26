package com.personalvault.ui.screens.money.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personalvault.data.local.model.RecurrenceIntervalUnit
import com.personalvault.domain.engine.RecurringExpenseCalculator
import com.personalvault.ui.screens.money.MoneyFormatter
import com.personalvault.ui.theme.BorderOutline
import com.personalvault.ui.theme.CrispWhite
import com.personalvault.ui.theme.ElevatedSurface
import com.personalvault.ui.theme.FocusEmerald
import com.personalvault.ui.theme.OnPrimaryMint
import com.personalvault.ui.theme.ProgressRail
import com.personalvault.ui.theme.SlateGraphite
import com.personalvault.ui.theme.SlateGray
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

private val PREVIEW_DATE_FORMATTER = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecurringIntervalPickerSheet(
    initialValue: Int,
    initialUnit: RecurrenceIntervalUnit,
    entryTimestampMillis: Long,
    use24HourTime: Boolean,
    onConfirm: (value: Int, unit: RecurrenceIntervalUnit) -> Unit,
    onDismissRequest: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedUnit by remember { mutableStateOf(initialUnit) }
    var selectedPeriod by remember {
        mutableIntStateOf(RecurringExpenseCalculator.clampIntervalValue(initialValue, initialUnit))
    }

    val clampedPeriod = RecurringExpenseCalculator.clampIntervalValue(selectedPeriod, selectedUnit)
    if (clampedPeriod != selectedPeriod) {
        selectedPeriod = clampedPeriod
    }

    val periodValues = remember(selectedUnit) {
        (1..selectedUnit.maxPeriod).toList()
    }
    val unitValues = remember { RecurrenceIntervalUnit.entries }

    val zoneId = remember { ZoneId.systemDefault() }
    val nextTriggerText = remember(selectedPeriod, selectedUnit, entryTimestampMillis, use24HourTime) {
        val (_, nextMillis) = RecurringExpenseCalculator.findNextFutureTrigger(
            anchorMillis = entryTimestampMillis,
            intervalValue = selectedPeriod,
            intervalUnit = selectedUnit,
            afterMillis = System.currentTimeMillis(),
            zoneId = zoneId
        )
        val zdt = Instant.ofEpochMilli(nextMillis).atZone(zoneId)
        val dateText = zdt.toLocalDate().format(PREVIEW_DATE_FORMATTER)
        val timeText = MoneyFormatter.formatTime(zdt.toLocalTime(), use24HourTime)
        "$dateText · $timeText"
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = SlateGraphite,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Repeat schedule",
                        color = CrispWhite,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Max limits: 31 days · 12 months · 10 years",
                        color = SlateGray,
                        fontSize = 12.sp
                    )
                }
                IconButton(onClick = onDismissRequest) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = SlateGray
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(ProgressRail)
                    .border(1.dp, BorderOutline, RoundedCornerShape(16.dp))
                    .padding(horizontal = 12.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                WheelColumn(
                    header = "Time period",
                    items = periodValues.map { it.toString() },
                    selectedIndex = (selectedPeriod - 1).coerceIn(0, periodValues.lastIndex),
                    onSelectedIndexChange = { idx ->
                        selectedPeriod = periodValues[idx]
                    },
                    modifier = Modifier.weight(1f)
                )

                WheelColumn(
                    header = "Unit",
                    items = unitValues.map { it.pluralLabel },
                    selectedIndex = unitValues.indexOf(selectedUnit).coerceAtLeast(0),
                    onSelectedIndexChange = { idx ->
                        val nextUnit = unitValues[idx]
                        selectedUnit = nextUnit
                        selectedPeriod = RecurringExpenseCalculator.clampIntervalValue(
                            selectedPeriod,
                            nextUnit
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ElevatedSurface)
                    .border(1.dp, BorderOutline, RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Repeats every ${RecurringExpenseCalculator.formatIntervalLabel(selectedPeriod, selectedUnit)}",
                    color = FocusEmerald,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Next auto-entry: $nextTriggerText (5h pre-entry offset)",
                    color = SlateGray,
                    fontSize = 12.sp
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onDismissRequest,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel", color = SlateGray, fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = { onConfirm(selectedPeriod, selectedUnit) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FocusEmerald,
                        contentColor = OnPrimaryMint
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1.4f)
                ) {
                    Text(
                        text = "Apply",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WheelColumn(
    header: String,
    items: List<String>,
    selectedIndex: Int,
    onSelectedIndexChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    itemHeight: Dp = 44.dp
) {
    val safeSelectedIndex = selectedIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0))
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = safeSelectedIndex)
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)
    val coroutineScope = rememberCoroutineScope()
    val currentSelected by rememberUpdatedState(safeSelectedIndex)
    val currentCallback by rememberUpdatedState(onSelectedIndexChange)

    // Keep internal scroll aligned when the list bounds shrink (e.g. switching 25 days -> 12 months).
    LaunchedEffect(items.size) {
        if (!listState.isScrollInProgress && listState.firstVisibleItemIndex != currentSelected) {
            listState.scrollToItem(currentSelected)
        }
    }

    LaunchedEffect(listState, items.size) {
        snapshotFlow {
            val layoutInfo = listState.layoutInfo
            val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
            layoutInfo.visibleItemsInfo.minByOrNull { item ->
                abs((item.offset + item.size / 2) - viewportCenter)
            }?.index
        }
            .distinctUntilChanged()
            .collect { centeredIdx ->
                if (centeredIdx != null && centeredIdx in items.indices && centeredIdx != currentSelected) {
                    currentCallback(centeredIdx)
                }
            }
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = header,
            color = SlateGray,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.6.sp
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(itemHeight * 5)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .height(itemHeight)
                    .clip(RoundedCornerShape(12.dp))
                    .background(FocusEmerald.copy(alpha = 0.14f))
                    .border(1.dp, FocusEmerald.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
            )

            LazyColumn(
                state = listState,
                flingBehavior = flingBehavior,
                contentPadding = PaddingValues(vertical = itemHeight * 2),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxSize()
            ) {
                itemsIndexed(items) { index, label ->
                    val distance = abs(index - safeSelectedIndex)
                    val isSelected = distance == 0
                    val rowAlpha = when (distance) {
                        0 -> 1f
                        1 -> 0.72f
                        else -> 0.4f
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(itemHeight)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                coroutineScope.launch {
                                    listState.animateScrollToItem(index)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (isSelected) CrispWhite else SlateGray,
                            fontSize = if (isSelected) 19.sp else 16.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.alpha(rowAlpha)
                        )
                    }
                }
            }
        }
    }
}
