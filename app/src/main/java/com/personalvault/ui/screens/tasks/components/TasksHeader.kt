package com.personalvault.ui.screens.tasks.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.personalvault.ui.screens.tasks.TasksTab
import com.personalvault.ui.screens.tasks.ViewMode
import com.personalvault.ui.theme.CrispWhite
import com.personalvault.ui.theme.ElevatedSteel
import com.personalvault.ui.theme.FocusEmerald
import com.personalvault.ui.theme.SlateGraphite
import com.personalvault.ui.theme.SlateGray

private val GridViewIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "GridView",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.White)) {
            moveTo(3f, 3f)
            horizontalLineTo(11f)
            verticalLineTo(11f)
            horizontalLineTo(3f)
            close()
            moveTo(13f, 3f)
            horizontalLineTo(21f)
            verticalLineTo(11f)
            horizontalLineTo(13f)
            close()
            moveTo(3f, 13f)
            horizontalLineTo(11f)
            verticalLineTo(21f)
            horizontalLineTo(3f)
            close()
            moveTo(13f, 13f)
            horizontalLineTo(21f)
            verticalLineTo(21f)
            horizontalLineTo(13f)
            close()
        }
    }.build()
}

private val ListViewIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "ListView",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.White)) {
            moveTo(3f, 13f)
            horizontalLineTo(21f)
            verticalLineTo(11f)
            horizontalLineTo(3f)
            verticalLineTo(13f)
            close()
            moveTo(3f, 19f)
            horizontalLineTo(21f)
            verticalLineTo(17f)
            horizontalLineTo(3f)
            verticalLineTo(19f)
            close()
            moveTo(3f, 5f)
            verticalLineTo(7f)
            horizontalLineTo(21f)
            verticalLineTo(5f)
            horizontalLineTo(3f)
            close()
        }
    }.build()
}

private val FilterSlidersIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "FilterSliders",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.White)) {
            moveTo(3f, 17f)
            verticalLineTo(19f)
            horizontalLineTo(9f)
            verticalLineTo(17f)
            horizontalLineTo(3f)
            close()
            moveTo(3f, 5f)
            verticalLineTo(7f)
            horizontalLineTo(13f)
            verticalLineTo(5f)
            horizontalLineTo(3f)
            close()
            moveTo(13f, 21f)
            verticalLineTo(19f)
            horizontalLineTo(21f)
            verticalLineTo(17f)
            horizontalLineTo(13f)
            verticalLineTo(15f)
            horizontalLineTo(11f)
            verticalLineTo(21f)
            horizontalLineTo(13f)
            close()
            moveTo(7f, 9f)
            verticalLineTo(11f)
            horizontalLineTo(3f)
            verticalLineTo(13f)
            horizontalLineTo(7f)
            verticalLineTo(15f)
            horizontalLineTo(9f)
            verticalLineTo(9f)
            horizontalLineTo(7f)
            close()
            moveTo(21f, 13f)
            verticalLineTo(11f)
            horizontalLineTo(11f)
            verticalLineTo(13f)
            horizontalLineTo(21f)
            close()
            moveTo(17f, 9f)
            horizontalLineTo(19f)
            verticalLineTo(7f)
            horizontalLineTo(21f)
            verticalLineTo(5f)
            horizontalLineTo(19f)
            verticalLineTo(3f)
            horizontalLineTo(17f)
            verticalLineTo(9f)
            close()
        }
    }.build()
}

@Composable
fun TasksHeader(
    selectedTab: TasksTab,
    viewMode: ViewMode,
    onTabSelected: (TasksTab) -> Unit,
    onToggleViewMode: () -> Unit,
    onOpenFilter: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Segmented Pill Container matching tasks_main.jpg
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(SlateGraphite)
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Single Tasks Pill
            val isSingle = selectedTab == TasksTab.SINGLE
            val singleBg by animateColorAsState(
                targetValue = if (isSingle) ElevatedSteel else Color.Transparent,
                animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                label = "singleTabBg"
            )
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(singleBg)
                    .clickable { onTabSelected(TasksTab.SINGLE) }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Single tasks",
                    color = if (isSingle) CrispWhite else SlateGray,
                    fontSize = 14.sp,
                    fontWeight = if (isSingle) FontWeight.Bold else FontWeight.Medium
                )
            }

            // Periodic Tasks Pill
            val isPeriodic = selectedTab == TasksTab.PERIODIC
            val periodicBg by animateColorAsState(
                targetValue = if (isPeriodic) ElevatedSteel else Color.Transparent,
                animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                label = "periodicTabBg"
            )
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(periodicBg)
                    .clickable { onTabSelected(TasksTab.PERIODIC) }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Periodic tasks",
                    color = if (isPeriodic) CrispWhite else SlateGray,
                    fontSize = 14.sp,
                    fontWeight = if (isPeriodic) FontWeight.Bold else FontWeight.Medium
                )
            }
        }

        // Action Buttons: Layout Switcher & Filter Menu
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Layout Toggle (List <-> Grid)
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(ElevatedSteel)
                    .clickable(onClick = onToggleViewMode),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (viewMode == ViewMode.LIST) GridViewIcon else ListViewIcon,
                    contentDescription = "Toggle View Mode",
                    tint = CrispWhite,
                    modifier = Modifier.size(18.dp)
                )
            }

            // Filter/Sort Sheet Trigger
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(ElevatedSteel)
                    .clickable(onClick = onOpenFilter),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = FilterSlidersIcon,
                    contentDescription = "Sort and Filter",
                    tint = CrispWhite,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

