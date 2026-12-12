package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandBlueDark
import com.example.ui.theme.BrandBlueSoft
import com.example.ui.theme.InputBorder
import com.example.ui.theme.InputFill
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.SimpleDate

/**
 * Clickable calendar date field replacing manual date typing.
 * Opens a visual Calendar dialog where every day click updates and shows the selected date live.
 */
@Composable
fun CalendarDateField(
    label: String,
    valueIso: String,
    onDateSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Choose date from calendar",
    defaultCalendarDate: SimpleDate = SimpleDate.today(),
    enabled: Boolean = true
) {
    var showCalendar by remember { mutableStateOf(false) }
    val parsed = SimpleDate.parseIso(valueIso)
    val displayValue = parsed?.toDisplay() ?: placeholder

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = InputFill,
        border = BorderStroke(1.dp, if (showCalendar) BrandBlue else InputBorder),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = enabled) { showCalendar = true }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = label,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = displayValue,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (parsed != null) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (parsed != null) TextPrimary else TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Surface(
                color = BrandBlueSoft,
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = "Open $label calendar",
                    tint = BrandBlue,
                    modifier = Modifier
                        .padding(7.dp)
                        .size(20.dp)
                )
            }
        }
    }

    if (showCalendar) {
        CalendarDatePickerDialog(
            title = label,
            initialDateIso = valueIso,
            fallbackDate = defaultCalendarDate,
            onLiveDateSelected = onDateSelected,
            onDismiss = { showCalendar = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarDatePickerDialog(
    title: String,
    initialDateIso: String,
    fallbackDate: SimpleDate = SimpleDate.today(),
    onLiveDateSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val initialBeforeOpen = remember { initialDateIso }
    val seedDate = remember { SimpleDate.parseIso(initialDateIso) ?: fallbackDate }
    val initialMillis = remember { SimpleDate.parseIso(initialDateIso)?.toUtcMillis() }
    val displayedMonthMillis = remember { initialMillis ?: seedDate.toUtcMillis() }

    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialMillis,
        initialDisplayedMonthMillis = displayedMonthMillis,
        yearRange = 1970..2035
    )

    // Update date immediately on every single calendar click and display what was clicked
    LaunchedEffect(datePickerState.selectedDateMillis) {
        val millis = datePickerState.selectedDateMillis
        if (millis != null) {
            val clickedDate = SimpleDate.fromUtcMillis(millis)
            onLiveDateSelected(clickedDate.toIso())
        }
    }

    val currentPicked = datePickerState.selectedDateMillis?.let { SimpleDate.fromUtcMillis(it) }

    DatePickerDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        colors = DatePickerDefaults.colors(containerColor = Color.White),
        confirmButton = {
            Button(
                onClick = {
                    val finalDate = currentPicked ?: seedDate
                    onLiveDateSelected(finalDate.toIso())
                    onDismiss()
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
            ) {
                Text("Done")
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    onLiveDateSelected(initialBeforeOpen)
                    onDismiss()
                }
            ) {
                Text("Cancel", color = TextSecondary)
            }
        }
    ) {
        DatePicker(
            state = datePickerState,
            showModeToggle = false,
            title = {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary,
                    modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp)
                )
            },
            headline = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 24.dp, end = 24.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = currentPicked?.toDisplay() ?: "Tap a day",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = BrandBlueDark
                    )
                    if (currentPicked != null) {
                        Surface(
                            color = BrandBlueSoft,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = currentPicked.toIso(),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BrandBlue,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            },
            colors = DatePickerDefaults.colors(
                containerColor = Color.White,
                titleContentColor = TextSecondary,
                headlineContentColor = BrandBlueDark,
                weekdayContentColor = TextSecondary,
                selectedDayContainerColor = BrandBlue,
                selectedDayContentColor = Color.White,
                todayContentColor = BrandBlue,
                todayDateBorderColor = BrandBlue,
                selectedYearContainerColor = BrandBlue,
                selectedYearContentColor = Color.White,
                currentYearContentColor = BrandBlue
            )
        )
    }
}
