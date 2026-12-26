package com.personalvault.ui.screens.money.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personalvault.ui.screens.money.MoneyIcons
import com.personalvault.ui.screens.money.PendingUiState
import com.personalvault.ui.theme.SlateGray

@Composable
fun PendingCard(
    state: PendingUiState,
    onViewPendingClick: () -> Unit = {},
    onTransactionClick: (Long) -> Unit = {},
    modifier: Modifier = Modifier
) {
    OverviewCardContainer(modifier = modifier) {
        OverviewUppercaseHeader(
            title = "PENDING",
            trailingIcon = MoneyIcons.FilterLines,
            trailingContentDescription = "Filter pending transactions",
            onTrailingClick = onViewPendingClick
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (state.items.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No pending transactions",
                    color = SlateGray,
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                state.items.forEach { item ->
                    TransactionPreviewRow(
                        item = item,
                        onClick = { onTransactionClick(item.id) }
                    )
                }
            }
        }
    }
}

