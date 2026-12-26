package com.personalvault.ui.screens.statistics.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personalvault.ui.screens.statistics.HabitProgressItem
import com.personalvault.ui.theme.CrispWhite
import com.personalvault.ui.theme.ElevatedSteel
import com.personalvault.ui.theme.FocusEmerald
import com.personalvault.ui.theme.SlateGraphite
import com.personalvault.ui.theme.SlateGray
import com.personalvault.ui.theme.TacticalAmber

@Composable
fun SummaryMetricsCard(
    successRate: Int,
    completedCount: Int,
    skippedCount: Int,
    failedCount: Int,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SlateGraphite)
            .border(1.dp, ElevatedSteel, RoundedCornerShape(16.dp))
            .padding(18.dp)
    ) {
        Text(
            text = "Summary",
            color = CrispWhite,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        // 2x2 Grid matching Summary 1.jpeg
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // SUCCESS RATE
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "SUCCESS RATE",
                    color = SlateGray,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "$successRate%",
                    color = FocusEmerald,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // COMPLETED
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "COMPLETED",
                    color = SlateGray,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "$completedCount",
                    color = FocusEmerald,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // SKIPPED
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "SKIPPED",
                    color = SlateGray,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "$skippedCount",
                    color = TacticalAmber,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // FAILED
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "FAILED",
                    color = SlateGray,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "$failedCount",
                    color = Color(0xFFEF4444),
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun HabitProgressSummaryCard(
    habits: List<HabitProgressItem>,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SlateGraphite)
            .border(1.dp, ElevatedSteel, RoundedCornerShape(16.dp))
            .padding(18.dp)
    ) {
        Text(
            text = "Habit Progress Summary",
            color = CrispWhite,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "Completion Scores for All Your Habits",
            color = SlateGray,
            fontSize = 13.sp,
            modifier = Modifier.padding(top = 2.dp, bottom = 16.dp)
        )

        if (habits.isEmpty()) {
            Text(
                text = "No active habits to show",
                color = SlateGray,
                fontSize = 14.sp,
                modifier = Modifier.padding(vertical = 12.dp)
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                habits.forEach { habit ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Habit Name (Left)
                        Text(
                            text = habit.habitName,
                            color = CrispWhite,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1.2f)
                        )

                        // Progress Bar (Middle)
                        LinearProgressIndicator(
                            progress = { habit.percentage / 100f },
                            modifier = Modifier
                                .weight(2f)
                                .height(14.dp)
                                .clip(CircleShape),
                            color = FocusEmerald,
                            trackColor = ElevatedSteel,
                            strokeCap = StrokeCap.Round
                        )

                        // Percentage Text (Right)
                        Text(
                            text = "${habit.percentage}%",
                            color = CrispWhite,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .weight(0.7f)
                                .padding(start = 12.dp)
                        )
                    }
                }
            }
        }
    }
}

