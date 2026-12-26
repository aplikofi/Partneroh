package com.personalvault.ui.screens.settings

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personalvault.PersonalVaultApp
import com.personalvault.data.local.model.OrderBy
import com.personalvault.data.local.model.SortBy
import com.personalvault.data.local.model.SortPreferences
import com.personalvault.data.local.model.SortingMethod
import com.personalvault.ui.components.form.FormIcons
import com.personalvault.ui.theme.CrispWhite
import com.personalvault.ui.theme.DeepObsidian
import com.personalvault.ui.theme.ElevatedSteel
import com.personalvault.ui.theme.FocusEmerald
import com.personalvault.ui.theme.SlateGraphite
import com.personalvault.ui.theme.SlateGray
import kotlinx.coroutines.launch

private val LavenderCheck = Color(0xFF8B5CF6)

@Composable
fun SortingSettingsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val repository = remember {
        (context.applicationContext as PersonalVaultApp).container.sortPreferencesRepository
    }

    val savedPreferences by repository.sortPreferencesStream.collectAsStateWithLifecycle(
        initialValue = SortPreferences()
    )

    var selectedMethod by remember { mutableStateOf(savedPreferences.sortingMethod) }
    var selectedSortBy by remember { mutableStateOf(savedPreferences.sortBy) }
    var selectedOrderBy by remember { mutableStateOf(savedPreferences.orderBy) }

    LaunchedEffect(savedPreferences) {
        selectedMethod = savedPreferences.sortingMethod
        selectedSortBy = savedPreferences.sortBy
        selectedOrderBy = savedPreferences.orderBy
    }

    val hasChanges = selectedMethod != savedPreferences.sortingMethod ||
            selectedSortBy != savedPreferences.sortBy ||
            selectedOrderBy != savedPreferences.orderBy

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = DeepObsidian,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DeepObsidian)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(ElevatedSteel)
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = FormIcons.ChevronLeft,
                        contentDescription = "Back",
                        tint = CrispWhite,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Text(
                    text = "Sorting Settings",
                    color = CrispWhite,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            // SECTION 1: SORTING METHOD matching Sorting settings.jpeg
            Text(
                text = "SORTING METHOD",
                color = SlateGray,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp,
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(SlateGraphite)
            ) {
                SortingMethodRow(
                    title = "Global Sorting",
                    subtitle = "Apply a single sorting rule to all activities, regardless of their type.",
                    isSelected = selectedMethod == SortingMethod.GLOBAL,
                    onClick = {
                        selectedMethod = SortingMethod.GLOBAL
                        coroutineScope.launch {
                            repository.updateSortingMethod(SortingMethod.GLOBAL)
                        }
                    }
                )

                HorizontalDivider(color = ElevatedSteel, thickness = 1.dp, modifier = Modifier.padding(horizontal = 16.dp))

                SortingMethodRow(
                    title = "Grouped Sorting",
                    subtitle = "Group activities by type (Habits, Recurring, Tasks) and apply custom sorting within each group.",
                    isSelected = selectedMethod == SortingMethod.GROUPED,
                    onClick = {
                        selectedMethod = SortingMethod.GROUPED
                        coroutineScope.launch {
                            repository.updateSortingMethod(SortingMethod.GROUPED)
                        }
                    }
                )

                HorizontalDivider(color = ElevatedSteel, thickness = 1.dp, modifier = Modifier.padding(horizontal = 16.dp))

                SortingMethodRow(
                    title = "Manual Sorting",
                    subtitle = "Manually arrange your activities by dragging and dropping them into your preferred order.",
                    isSelected = selectedMethod == SortingMethod.MANUAL,
                    onClick = {
                        selectedMethod = SortingMethod.MANUAL
                        coroutineScope.launch {
                            repository.updateSortingMethod(SortingMethod.MANUAL)
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // SECTION 2: SORT BY matching Sorting settings.jpeg
            Text(
                text = "SORT BY",
                color = SlateGray,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp,
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(SlateGraphite)
            ) {
                val sortOptions = listOf(
                    SortBy.NAME to "Name",
                    SortBy.TIME to "Time",
                    SortBy.CATEGORY to "Category",
                    SortBy.PROGRESS to "Progress",
                    SortBy.PRIORITY to "Priority"
                )

                sortOptions.forEachIndexed { index, (option, label) ->
                    SimpleOptionRow(
                        label = label,
                        isSelected = selectedSortBy == option,
                        onClick = {
                            selectedSortBy = option
                            coroutineScope.launch {
                                repository.updateSortBy(option)
                            }
                        }
                    )
                    if (index < sortOptions.size - 1) {
                        HorizontalDivider(color = ElevatedSteel, thickness = 1.dp, modifier = Modifier.padding(horizontal = 16.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // SECTION 3: ORDER BY matching Sorting settings.jpeg / sorting settings.jpeg
            Text(
                text = "ORDER BY",
                color = SlateGray,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp,
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(SlateGraphite)
            ) {
                SimpleOptionRow(
                    label = "Ascending",
                    isSelected = selectedOrderBy == OrderBy.ASCENDING,
                    onClick = {
                        selectedOrderBy = OrderBy.ASCENDING
                        coroutineScope.launch {
                            repository.updateOrderBy(OrderBy.ASCENDING)
                        }
                    }
                )

                HorizontalDivider(color = ElevatedSteel, thickness = 1.dp, modifier = Modifier.padding(horizontal = 16.dp))

                SimpleOptionRow(
                    label = "Descending",
                    isSelected = selectedOrderBy == OrderBy.DESCENDING,
                    onClick = {
                        selectedOrderBy = OrderBy.DESCENDING
                        coroutineScope.launch {
                            repository.updateOrderBy(OrderBy.DESCENDING)
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(36.dp))

            // BOTTOM ROW: "Nothing to apply yet" or "Apply" button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                if (hasChanges) {
                    Button(
                        onClick = {
                            coroutineScope.launch {
                                repository.updateSortPreferences(
                                    selectedMethod,
                                    selectedSortBy,
                                    selectedOrderBy
                                )
                                Toast.makeText(context, "Sorting preferences applied", Toast.LENGTH_SHORT).show()
                                onBack()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = FocusEmerald,
                            contentColor = DeepObsidian
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Text(
                            text = "Apply Changes",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    Text(
                        text = "Nothing to apply yet",
                        color = SlateGray,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun SortingMethodRow(
    title: String,
    subtitle: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = CrispWhite,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                color = SlateGray,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
        }

        if (isSelected) {
            Icon(
                imageVector = FormIcons.Check,
                contentDescription = "Selected",
                tint = LavenderCheck,
                modifier = Modifier
                    .size(20.dp)
                    .padding(start = 8.dp)
            )
        }
    }
}

@Composable
private fun SimpleOptionRow(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            color = CrispWhite,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold
        )

        if (isSelected) {
            Icon(
                imageVector = FormIcons.Check,
                contentDescription = "Selected",
                tint = LavenderCheck,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

