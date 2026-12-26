package com.personalvault.ui.screens.money.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personalvault.ui.screens.money.NetWorthUiState
import com.personalvault.ui.theme.CrispWhite
import com.personalvault.ui.theme.SlateGray

@Composable
fun NetWorthCard(
    state: NetWorthUiState,
    onNavigateToDebts: () -> Unit,
    modifier: Modifier = Modifier
) {
    OverviewCardContainer(modifier = modifier) {
        OverviewUppercaseHeader(
            title = "NET WORTH",
            trailingContentDescription = "View debts and loans",
            onTrailingClick = onNavigateToDebts
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = state.netWorthFormatted,
            color = CrispWhite,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            NetWorthMetricColumn(
                label = "You own",
                value = state.assetsFormatted,
                modifier = Modifier.weight(1f)
            )
            NetWorthMetricColumn(
                label = "You owe",
                value = state.liabilitiesFormatted,
                modifier = Modifier.weight(1f)
            )
            NetWorthMetricColumn(
                label = "Accounts",
                value = state.accountCount.toString(),
                modifier = Modifier.weight(0.8f)
            )
        }

        val excludedNote = state.excludedAccountsNote
        if (!excludedNote.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = excludedNote,
                color = SlateGray,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
        }
    }
}

@Composable
private fun NetWorthMetricColumn(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            color = SlateGray,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            color = CrispWhite,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

