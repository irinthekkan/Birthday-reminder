package com.irinthekkan.birthdayreminder.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cake
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.irinthekkan.birthdayreminder.data.local.BackupState
import com.irinthekkan.birthdayreminder.data.model.EventType
import com.irinthekkan.birthdayreminder.data.model.SpecialEvent
import com.irinthekkan.birthdayreminder.domain.DateCalculator
import com.irinthekkan.birthdayreminder.ui.components.BackupBanner
import com.irinthekkan.birthdayreminder.ui.components.EventCard
import java.time.LocalDate

@Composable
fun UpcomingScreen(
    events: List<SpecialEvent>,
    backupState: BackupState,
    onEventClick: (SpecialEvent) -> Unit,
    onAddToCalendar: (SpecialEvent) -> Unit,
    onOpenBackupTab: () -> Unit,
    onDismissBackupBanner: () -> Unit,
    modifier: Modifier = Modifier
) {
    val today = remember { LocalDate.now() }
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf<EventType?>(null) }

    val filteredEvents = remember(events, searchQuery, selectedFilter, today) {
        val query = searchQuery.trim().lowercase()
        events.filter { event ->
            val matchesType = selectedFilter == null || event.eventType == selectedFilter
            val matchesQuery = query.isEmpty() ||
                event.name.lowercase().contains(query) ||
                event.notes.lowercase().contains(query)
            matchesType && matchesQuery
        }.sortedWith(
            compareBy<SpecialEvent> { DateCalculator.daysUntil(it, today) }
                .thenBy { it.name.lowercase() }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (backupState.shouldShowBanner()) {
            item(key = "upcoming_backup_banner") {
                BackupBanner(
                    remainingDays = backupState.remainingReminderDays(),
                    onBackupClick = onOpenBackupTab,
                    onDismiss = onDismissBackupBanner
                )
            }
        }

        item(key = "search_bar") {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search birthdays, anniversaries, notes...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )
        }

        item(key = "filter_chips") {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedFilter == null,
                        onClick = { selectedFilter = null },
                        label = { Text("All (${events.size})") }
                    )
                }
                items(EventType.entries) { type ->
                    val count = events.count { it.eventType == type }
                    FilterChip(
                        selected = selectedFilter == type,
                        onClick = {
                            selectedFilter = if (selectedFilter == type) null else type
                        },
                        label = { Text("${type.displayName} ($count)") }
                    )
                }
            }
        }

        if (filteredEvents.isEmpty()) {
            item(key = "upcoming_empty") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp, horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Cake,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = if (events.isEmpty()) {
                                "No saved dates yet.\nTap + to add a birthday, anniversary, or special date."
                            } else {
                                "No matching events found."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(
                items = filteredEvents,
                key = { "upcoming_${it.id}" }
            ) { event ->
                EventCard(
                    event = event,
                    referenceDate = today,
                    showCountdown = true,
                    onClick = { onEventClick(event) },
                    onAddToCalendar = { onAddToCalendar(event) }
                )
            }
        }
    }
}
