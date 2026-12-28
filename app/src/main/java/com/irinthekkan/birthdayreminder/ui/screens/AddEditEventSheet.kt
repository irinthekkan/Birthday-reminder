package com.irinthekkan.birthdayreminder.ui.screens

import android.app.TimePickerDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.irinthekkan.birthdayreminder.data.model.EventType
import com.irinthekkan.birthdayreminder.data.model.SpecialEvent
import com.irinthekkan.birthdayreminder.domain.DateCalculator
import java.time.LocalDate
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale

private val REMINDER_OPTIONS = listOf(
    0 to "On the day",
    1 to "1 day before",
    3 to "3 days before",
    7 to "1 week before"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditEventSheet(
    existingEvent: SpecialEvent?,
    defaultReminderHour: Int,
    defaultReminderMinute: Int,
    onDismiss: () -> Unit,
    onSave: (SpecialEvent, Boolean) -> Unit,
    onDelete: (SpecialEvent) -> Unit
) {
    val context = LocalContext.current
    val currentYear = remember { LocalDate.now().year }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var eventType by remember(existingEvent) {
        mutableStateOf(existingEvent?.eventType ?: EventType.BIRTHDAY)
    }
    var name by remember(existingEvent) {
        mutableStateOf(existingEvent?.name ?: "")
    }
    var selectedMonth by remember(existingEvent) {
        mutableIntStateOf(existingEvent?.month ?: LocalDate.now().monthValue)
    }
    var selectedDay by remember(existingEvent) {
        mutableIntStateOf(existingEvent?.day ?: LocalDate.now().dayOfMonth)
    }
    var yearText by remember(existingEvent) {
        mutableStateOf(existingEvent?.year?.toString() ?: "")
    }
    var showCount by remember(existingEvent) {
        mutableStateOf(existingEvent?.showCount ?: true)
    }
    var manualCountText by remember(existingEvent) {
        mutableStateOf(existingEvent?.manualCount?.toString() ?: "")
    }
    var reminderDays by remember(existingEvent) {
        mutableStateOf(existingEvent?.reminderDaysBefore?.toSet() ?: setOf(0, 1))
    }
    var reminderHour by remember(existingEvent) {
        mutableIntStateOf(existingEvent?.reminderHour ?: defaultReminderHour)
    }
    var reminderMinute by remember(existingEvent) {
        mutableIntStateOf(existingEvent?.reminderMinute ?: defaultReminderMinute)
    }
    var notes by remember(existingEvent) {
        mutableStateOf(existingEvent?.notes ?: "")
    }

    var monthExpanded by remember { mutableStateOf(false) }
    var dayExpanded by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val maxDays = DateCalculator.maxDaysInMonth(selectedMonth)
    if (selectedDay > maxDays) {
        selectedDay = maxDays
    }

    val parsedYear = yearText.trim().toIntOrNull()
    val parsedManualCount = manualCountText.trim().toIntOrNull()
    val previewCountLabel = remember(eventType, selectedDay, selectedMonth, parsedYear, showCount, parsedManualCount) {
        val temp = SpecialEvent(
            type = eventType.name,
            name = name,
            day = selectedDay,
            month = selectedMonth,
            year = parsedYear,
            showCount = showCount,
            manualCount = parsedManualCount
        )
        val next = DateCalculator.nextOccurrence(temp)
        DateCalculator.formatCountLabel(temp, next.year)
    }

    fun validateAndSubmit(openCalendarAfterSave: Boolean) {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) {
            errorMessage = "Please enter a name or title."
            return
        }
        if (!DateCalculator.isValidDayMonth(selectedDay, selectedMonth)) {
            errorMessage = "Please choose a valid day and month."
            return
        }
        val cleanYear = yearText.trim()
        val yearValue = if (cleanYear.isEmpty()) {
            null
        } else {
            val y = cleanYear.toIntOrNull()
            if (y == null || y !in 1900..currentYear) {
                errorMessage = "Year must be between 1900 and $currentYear (or leave blank)."
                return
            }
            y
        }
        val cleanManual = manualCountText.trim()
        val manualValue = if (yearValue != null || cleanManual.isEmpty()) {
            null
        } else {
            val c = cleanManual.toIntOrNull()
            if (c == null || c <= 0 || c > 200) {
                errorMessage = "Optional count must be between 1 and 200."
                return
            }
            c
        }

        val event = SpecialEvent(
            id = existingEvent?.id ?: 0L,
            type = eventType.name,
            name = trimmedName,
            day = selectedDay,
            month = selectedMonth,
            year = yearValue,
            showCount = showCount,
            manualCount = manualValue,
            reminderDaysBeforeCsv = SpecialEvent.formatReminderDays(reminderDays),
            reminderHour = reminderHour,
            reminderMinute = reminderMinute,
            notes = notes.trim(),
            createdAt = existingEvent?.createdAt ?: System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        onSave(event, openCalendarAfterSave)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (existingEvent == null) "Add Special Date" else "Edit Special Date",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                if (existingEvent != null) {
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete event",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            // Event type selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Type", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EventType.entries.forEach { type ->
                        FilterChip(
                            selected = eventType == type,
                            onClick = { eventType = type },
                            label = { Text(type.displayName) }
                        )
                    }
                }
            }

            // Mandatory Name
            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    errorMessage = null
                },
                label = { Text("Name / Title *") },
                placeholder = {
                    Text(
                        when (eventType) {
                            EventType.BIRTHDAY -> "e.g., Alex"
                            EventType.ANNIVERSARY -> "e.g., Parents Wedding Anniversary"
                            EventType.SPECIAL_DATE -> "e.g., First Home Day"
                        }
                    )
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            // Mandatory Month & Day pickers
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ExposedDropdownMenuBox(
                    expanded = monthExpanded,
                    onExpandedChange = { monthExpanded = !monthExpanded },
                    modifier = Modifier.weight(1.3f)
                ) {
                    val monthName = Month.of(selectedMonth)
                        .getDisplayName(TextStyle.FULL, Locale.getDefault())
                    OutlinedTextField(
                        value = monthName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Month *") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = monthExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    ExposedDropdownMenu(
                        expanded = monthExpanded,
                        onDismissRequest = { monthExpanded = false }
                    ) {
                        for (m in 1..12) {
                            val label = Month.of(m).getDisplayName(TextStyle.FULL, Locale.getDefault())
                            DropdownMenuItem(
                                text = { Text(label) },
                                onClick = {
                                    selectedMonth = m
                                    monthExpanded = false
                                }
                            )
                        }
                    }
                }

                ExposedDropdownMenuBox(
                    expanded = dayExpanded,
                    onExpandedChange = { dayExpanded = !dayExpanded },
                    modifier = Modifier.weight(0.9f)
                ) {
                    OutlinedTextField(
                        value = selectedDay.toString(),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Day *") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dayExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    ExposedDropdownMenu(
                        expanded = dayExpanded,
                        onDismissRequest = { dayExpanded = false }
                    ) {
                        for (d in 1..maxDays) {
                            DropdownMenuItem(
                                text = { Text(d.toString()) },
                                onClick = {
                                    selectedDay = d
                                    dayExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            if (selectedMonth == 2 && selectedDay == 29) {
                Text(
                    text = "In non-leap years, Feb 29 dates appear and remind on Feb 28.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Optional Year
            OutlinedTextField(
                value = yearText,
                onValueChange = { input ->
                    if (input.length <= 4 && input.all { it.isDigit() }) {
                        yearText = input
                        errorMessage = null
                    }
                },
                label = { Text("Year (optional)") },
                placeholder = { Text("e.g., 1995") },
                supportingText = {
                    val hint = when {
                        previewCountLabel != null && parsedYear != null -> "Next occurrence: $previewCountLabel"
                        else -> "Optional — used to auto-calculate age or anniversary number."
                    }
                    Text(hint)
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            // Optional Age / Anniversary count setting
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when (eventType) {
                            EventType.BIRTHDAY -> "Show age"
                            EventType.ANNIVERSARY -> "Show anniversary number"
                            EventType.SPECIAL_DATE -> "Show year count"
                        },
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = "Optional badge on cards and notifications",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = showCount,
                    onCheckedChange = { showCount = it }
                )
            }

            if (showCount && parsedYear == null) {
                OutlinedTextField(
                    value = manualCountText,
                    onValueChange = { input ->
                        if (input.length <= 3 && input.all { it.isDigit() }) {
                            manualCountText = input
                            errorMessage = null
                        }
                    },
                    label = {
                        Text(
                            when (eventType) {
                                EventType.BIRTHDAY -> "Age (optional, if year omitted)"
                                EventType.ANNIVERSARY -> "Anniversary # (optional)"
                                EventType.SPECIAL_DATE -> "Year # (optional)"
                            }
                        )
                    },
                    placeholder = { Text("e.g., 30 or 5") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            // Reminder offsets
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Remind me", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    REMINDER_OPTIONS.forEach { (days, label) ->
                        FilterChip(
                            selected = days in reminderDays,
                            onClick = {
                                reminderDays = if (days in reminderDays) {
                                    reminderDays - days
                                } else {
                                    reminderDays + days
                                }
                            },
                            label = { Text(label) }
                        )
                    }
                }
            }

            // Reminder time
            OutlinedButton(
                onClick = {
                    TimePickerDialog(
                        context,
                        { _, hour, minute ->
                            reminderHour = hour
                            reminderMinute = minute
                        },
                        reminderHour,
                        reminderMinute,
                        false
                    ).show()
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Outlined.AccessTime, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Notification time: %02d:%02d".format(reminderHour, reminderMinute))
            }

            // Notes
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes (optional)") },
                placeholder = { Text("Gift ideas, celebration plan...") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            if (errorMessage != null) {
                Text(
                    text = errorMessage!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            // Action buttons
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { validateAndSubmit(openCalendarAfterSave = false) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(if (existingEvent == null) "Save Date" else "Save Changes")
                }

                OutlinedButton(
                    onClick = { validateAndSubmit(openCalendarAfterSave = true) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Outlined.CalendarMonth, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Save & Add to Calendar App")
                }

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Cancel")
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showDeleteConfirm && existingEvent != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete ${existingEvent.name}?") },
            text = { Text("This removes the date and cancels its scheduled reminders.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(existingEvent)
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
