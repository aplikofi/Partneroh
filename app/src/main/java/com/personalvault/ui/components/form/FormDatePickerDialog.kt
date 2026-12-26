package com.personalvault.ui.components.form

import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.personalvault.ui.theme.CrispWhite
import com.personalvault.ui.theme.DeepObsidian
import com.personalvault.ui.theme.ElevatedSteel
import com.personalvault.ui.theme.FocusEmerald
import com.personalvault.ui.theme.SlateGraphite
import com.personalvault.ui.theme.SlateGray
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormDatePickerDialog(
    initialDateMillis: Long,
    onDateSelected: (Long) -> Unit,
    onDismissRequest: () -> Unit
) {
    val localZone = remember { ZoneId.systemDefault() }
    val initialUtcMillis = remember(initialDateMillis, localZone) {
        Instant.ofEpochMilli(initialDateMillis)
            .atZone(localZone)
            .toLocalDate()
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()
    }
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialUtcMillis
    )

    DatePickerDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = {
            TextButton(
                onClick = {
                    datePickerState.selectedDateMillis?.let { utcMillis ->
                        val pickedLocalDate = Instant.ofEpochMilli(utcMillis)
                            .atZone(ZoneOffset.UTC)
                            .toLocalDate()
                        val localMidnightMillis = pickedLocalDate
                            .atStartOfDay(localZone)
                            .toInstant()
                            .toEpochMilli()
                        onDateSelected(localMidnightMillis)
                    }
                    onDismissRequest()
                }
            ) {
                Text(text = "OK", color = FocusEmerald)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(text = "Cancel", color = SlateGray)
            }
        },
        colors = DatePickerDefaults.colors(
            containerColor = SlateGraphite
        )
    ) {
        DatePicker(
            state = datePickerState,
            colors = DatePickerDefaults.colors(
                containerColor = SlateGraphite,
                titleContentColor = CrispWhite,
                headlineContentColor = CrispWhite,
                weekdayContentColor = SlateGray,
                subheadContentColor = CrispWhite,
                yearContentColor = CrispWhite,
                currentYearContentColor = FocusEmerald,
                selectedYearContentColor = DeepObsidian,
                selectedYearContainerColor = FocusEmerald,
                dayContentColor = CrispWhite,
                selectedDayContentColor = DeepObsidian,
                selectedDayContainerColor = FocusEmerald,
                todayContentColor = FocusEmerald,
                todayDateBorderColor = FocusEmerald
            )
        )
    }
}

