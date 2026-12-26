package com.personalvault.ui.screens.statistics

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.personalvault.PersonalVaultApp
import com.personalvault.ui.screens.statistics.components.HabitProgressOverTimeCard
import com.personalvault.ui.screens.statistics.components.HabitProgressSummaryCard
import com.personalvault.ui.screens.statistics.components.HabitStatusByDayCard
import com.personalvault.ui.screens.statistics.components.HabitStatusDistributionCard
import com.personalvault.ui.screens.statistics.components.StatsHeader
import com.personalvault.ui.screens.statistics.components.SummaryMetricsCard
import com.personalvault.ui.theme.CrispWhite
import com.personalvault.ui.theme.DeepObsidian

@Composable
fun StatisticsScreen(
    targetHabitId: Long? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val container = remember {
        (context.applicationContext as PersonalVaultApp).container
    }

    val viewModel: StatisticsViewModel = viewModel(
        factory = StatisticsViewModel.provideFactory(
            habitRepository = container.habitRepository,
            targetHabitId = targetHabitId
        )
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DeepObsidian)
    ) {
        // TOP HEADER: 4-Way Segmented Switcher & Date Range Navigator
        StatsHeader(
            selectedPeriod = uiState.period,
            dateRangeText = uiState.dateRangeText,
            onPeriodSelected = { viewModel.onSelectPeriod(it) },
            onPreviousPeriod = { viewModel.previousPeriod() },
            onNextPeriod = { viewModel.nextPeriod() }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Card 1: Summary Metrics (2x2 Grid)
            item {
                SummaryMetricsCard(
                    successRate = uiState.successRate,
                    completedCount = uiState.completedCount,
                    skippedCount = uiState.skippedCount,
                    failedCount = uiState.failedCount
                )
            }

            // Card 2: Habit Progress Summary
            item {
                HabitProgressSummaryCard(
                    habits = uiState.habitProgressList
                )
            }

            // Card 3: Donut Chart - Habit Status Distribution
            item {
                HabitStatusDistributionCard(
                    completedPercentage = uiState.completedPercentage,
                    failedPercentage = uiState.failedPercentage,
                    skippedPercentage = uiState.skippedPercentage
                )
            }

            // Card 4: Vertical Bar Chart - Habit Status by Day
            item {
                HabitStatusByDayCard(
                    dailyPoints = uiState.dailyPoints
                )
            }

            // Card 5: Interactive Line Chart - Habit Progress Over Time
            item {
                HabitProgressOverTimeCard(
                    dailyPoints = uiState.dailyPoints
                )
            }
        }
    }
}

