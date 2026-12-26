package com.personalvault.ui.screens.money.components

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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personalvault.ui.navigation.AppIcons
import com.personalvault.ui.screens.money.MoneyIcons
import com.personalvault.ui.theme.BorderOutline
import com.personalvault.ui.theme.FocusEmerald
import com.personalvault.ui.theme.OnPrimaryMint
import com.personalvault.ui.theme.SlateGraphite
import com.personalvault.ui.theme.SlateGray

enum class MoneyTab {
    OVERVIEW,
    TRANSACTIONS,
    ACCOUNTS,
    BUDGETS
}

@Composable
fun MoneyBottomBar(
    activeTab: MoneyTab,
    onOverviewClick: () -> Unit,
    onTransactionsClick: () -> Unit,
    onAccountsClick: () -> Unit,
    onBudgetsClick: () -> Unit,
    onFabClick: () -> Unit,
    fabContentDescription: String = "Add"
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(SlateGraphite)
            .navigationBarsPadding()
    ) {
        HorizontalDivider(
            thickness = 1.dp,
            color = BorderOutline
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MoneyBottomNavItem(
                label = "Overview",
                icon = MoneyIcons.OverviewGrid,
                isSelected = activeTab == MoneyTab.OVERVIEW,
                onClick = onOverviewClick,
                modifier = Modifier.weight(1f)
            )

            MoneyBottomNavItem(
                label = "Transactions",
                icon = MoneyIcons.TransactionsList,
                isSelected = activeTab == MoneyTab.TRANSACTIONS,
                onClick = onTransactionsClick,
                modifier = Modifier.weight(1f)
            )

            Box(
                modifier = Modifier.weight(0.9f),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(FocusEmerald)
                        .clickable(onClick = onFabClick),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AppIcons.CenterPlus,
                        contentDescription = fabContentDescription,
                        tint = OnPrimaryMint,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            MoneyBottomNavItem(
                label = "Accounts",
                icon = MoneyIcons.AccountsWallet,
                isSelected = activeTab == MoneyTab.ACCOUNTS,
                onClick = onAccountsClick,
                modifier = Modifier.weight(1f)
            )

            MoneyBottomNavItem(
                label = "Budgets",
                icon = MoneyIcons.BudgetsBars,
                isSelected = activeTab == MoneyTab.BUDGETS,
                onClick = onBudgetsClick,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun MoneyBottomNavItem(
    label: String,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val contentTint = if (isSelected) FocusEmerald else SlateGray

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = contentTint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            color = contentTint,
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

