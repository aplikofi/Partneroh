package com.personalvault.ui.screens.money.components

import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personalvault.domain.engine.BalanceDataPoint
import com.personalvault.ui.screens.money.AccountRowUiModel
import com.personalvault.ui.screens.money.AccountsOverviewUiState
import com.personalvault.ui.screens.money.MoneyIcons
import com.personalvault.ui.theme.CrispWhite
import com.personalvault.ui.theme.ElevatedSteel
import com.personalvault.ui.theme.ExpenseRed
import com.personalvault.ui.theme.SlateGray
import com.personalvault.ui.theme.TacticalAmber
import kotlin.math.abs

@Composable
fun AccountsOverviewCard(
    state: AccountsOverviewUiState,
    onNavigateToAccounts: () -> Unit,
    onAccountClick: (Long) -> Unit = {},
    modifier: Modifier = Modifier
) {
    OverviewCardContainer(modifier = modifier) {
        OverviewUppercaseHeader(
            title = "ACCOUNTS",
            subtitle = state.subtitle,
            trailingContentDescription = "View all accounts",
            onTrailingClick = onNavigateToAccounts
        )

        Spacer(modifier = Modifier.height(14.dp))

        if (state.accounts.isEmpty()) {
            Text(
                text = "No accounts yet. Tap Accounts below to add one.",
                color = SlateGray,
                fontSize = 14.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                state.accounts.forEach { account ->
                    AccountSummaryRow(
                        account = account,
                        onClick = { onAccountClick(account.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun AccountSummaryRow(
    account: AccountRowUiModel,
    onClick: () -> Unit
) {
    val accentColor = Color(account.colorArgb)
    val iconVector = MoneyIcons.resolveAccountIcon(account.iconKey, account.type)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(accentColor.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = iconVector,
                contentDescription = account.name,
                tint = accentColor,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = account.name,
                    color = CrispWhite,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (account.isFavorite) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = MoneyIcons.StarFilled,
                        contentDescription = "Default account",
                        tint = TacticalAmber,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = account.subtitle,
                color = SlateGray,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!account.isIncludedInTotal) {
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(ElevatedSteel)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "Not in Total Balance",
                        color = SlateGray,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        AccountMicroSparkline(
            points = account.sparklinePoints,
            minBalance = account.sparklineMin,
            maxBalance = account.sparklineMax,
            modifier = Modifier
                .width(52.dp)
                .height(24.dp)
        )

        Spacer(modifier = Modifier.width(10.dp))

        Text(
            text = account.balanceFormatted,
            color = if (account.isNegativeBalance) ExpenseRed else CrispWhite,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
private fun AccountMicroSparkline(
    points: List<BalanceDataPoint>,
    minBalance: Double,
    maxBalance: Double,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val strokeWidthPx = 1.5.dp.toPx()
        val lineColor = SlateGray.copy(alpha = 0.75f)
        val verticalPad = 2.dp.toPx()
        val usableHeight = (size.height - verticalPad * 2f).coerceAtLeast(1f)
        val range = maxBalance - minBalance

        if (points.size < 2 || abs(range) < 1e-6) {
            val midY = size.height / 2f
            drawLine(
                color = lineColor.copy(alpha = 0.45f),
                start = Offset(0f, midY),
                end = Offset(size.width, midY),
                strokeWidth = strokeWidthPx,
                cap = StrokeCap.Round
            )
            return@Canvas
        }

        val lastIdx = points.lastIndex
        val coords = points.mapIndexed { index, point ->
            val x = (index.toFloat() / lastIdx.toFloat()) * size.width
            val yRatio = ((point.balance - minBalance) / range).toFloat().coerceIn(0f, 1f)
            val y = verticalPad + usableHeight * (1f - yRatio)
            Offset(x, y)
        }

        val path = Path().apply {
            moveTo(coords.first().x, coords.first().y)
            for (i in 0 until coords.lastIndex) {
                val nextX = coords[i + 1].x
                val currY = coords[i].y
                val nextY = coords[i + 1].y
                lineTo(nextX, currY)
                lineTo(nextX, nextY)
            }
        }

        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(
                width = strokeWidthPx,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

