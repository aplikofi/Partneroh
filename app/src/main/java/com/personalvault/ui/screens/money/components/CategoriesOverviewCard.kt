package com.personalvault.ui.screens.money.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personalvault.ui.components.form.CategoryIconCatalog
import com.personalvault.ui.screens.money.CategoriesOverviewUiState
import com.personalvault.ui.screens.money.CategoryBreakdownTab
import com.personalvault.ui.screens.money.CategorySpendRowUiModel
import com.personalvault.ui.screens.money.MoneyIcons
import com.personalvault.ui.theme.BorderOutline
import com.personalvault.ui.theme.CrispWhite
import com.personalvault.ui.theme.DeepObsidian
import com.personalvault.ui.theme.ElevatedSteel
import com.personalvault.ui.theme.ProgressRail
import com.personalvault.ui.theme.SlateGray

@Composable
fun CategoriesOverviewCard(
    state: CategoriesOverviewUiState,
    onSelectTab: (CategoryBreakdownTab) -> Unit,
    onOptionsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OverviewCardContainer(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "Categories",
                    color = CrispWhite,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = state.monthLabel,
                    color = SlateGray,
                    fontSize = 13.sp
                )
            }

            IconButton(
                onClick = onOptionsClick,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = MoneyIcons.MoreHoriz,
                    contentDescription = "Category options",
                    tint = SlateGray,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Segmented Toggle Chip: Expenses vs Income
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(DeepObsidian)
                .border(1.dp, BorderOutline, RoundedCornerShape(12.dp))
                .padding(3.dp)
        ) {
            SegmentedToggleItem(
                label = "Expenses",
                isSelected = state.selectedTab == CategoryBreakdownTab.EXPENSES,
                onClick = { onSelectTab(CategoryBreakdownTab.EXPENSES) },
                modifier = Modifier.weight(1f)
            )
            SegmentedToggleItem(
                label = "Income",
                isSelected = state.selectedTab == CategoryBreakdownTab.INCOME,
                onClick = { onSelectTab(CategoryBreakdownTab.INCOME) },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (state.rows.isEmpty()) {
            Text(
                text = "No transactions for this period",
                color = SlateGray,
                fontSize = 14.sp
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                state.rows.forEach { row ->
                    CategoryBreakdownRow(row = row)
                }
            }
        }
    }
}

@Composable
private fun SegmentedToggleItem(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (isSelected) ElevatedSteel else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (isSelected) CrispWhite else SlateGray,
            fontSize = 14.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun CategoryBreakdownRow(row: CategorySpendRowUiModel) {
    val categoryColor = Color(row.colorHex)
    val iconVector = CategoryIconCatalog.resolveIcon(row.iconName)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(categoryColor.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = iconVector,
                contentDescription = row.name,
                tint = categoryColor,
                modifier = Modifier.size(18.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = row.name,
                    color = CrispWhite,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${row.percentage}% · ${row.amountFormatted}",
                    color = CrispWhite,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
            ) {
                val radius = CornerRadius(size.height / 2f, size.height / 2f)
                drawRoundRect(
                    color = ProgressRail,
                    topLeft = Offset.Zero,
                    size = size,
                    cornerRadius = radius
                )
                val fillW = (size.width * row.fraction.coerceIn(0f, 1f)).coerceAtLeast(size.height)
                drawRoundRect(
                    color = categoryColor,
                    topLeft = Offset.Zero,
                    size = Size(fillW, size.height),
                    cornerRadius = radius
                )
            }
        }
    }
}

