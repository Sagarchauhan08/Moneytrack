package com.moneytrack.ui.components

import android.app.DatePickerDialog
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.moneytrack.core.util.DateUtils
import java.time.LocalDate

/**
 * Reusable glass dropdown selector kept compatible with any screen or helper referencing it.
 */
@Composable
fun <T> SelectorDropdown(
    label: String,
    options: List<T>,
    selectedOption: T?,
    optionLabel: (T) -> String,
    onOptionSelected: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxWidth()) {
        GlassField(
            label = label,
            value = selectedOption?.let(optionLabel) ?: "",
            onValueChange = {},
            onClick = { expanded = true }
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(optionLabel(option)) },
                    onClick = {
                        onOptionSelected(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

/**
 * Reusable glass date selector field kept compatible with any screen referencing it.
 */
@Composable
fun DateSelectorField(
    label: String,
    selectedMillis: Long,
    onDateSelected: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    GlassField(
        label = label,
        value = DateUtils.formatDate(selectedMillis),
        onValueChange = {},
        trailingIcon = Icons.Rounded.CalendarToday,
        onClick = {
            val d = DateUtils.toLocalDate(selectedMillis)
            DatePickerDialog(
                context,
                { _, y, m, day ->
                    onDateSelected(DateUtils.toEpochMillis(LocalDate.of(y, m + 1, day)))
                },
                d.year,
                d.monthValue - 1,
                d.dayOfMonth
            ).show()
        },
        modifier = modifier.fillMaxWidth()
    )
}
