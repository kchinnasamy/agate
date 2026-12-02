package com.lazydevs.gravel.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lazydevs.gravel.R
import com.lazydevs.gravel.calendar.CalendarRow
import com.lazydevs.gravel.ui.theme.GravelTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    state: CalendarState,
    onBack: () -> Unit,
    onRemindersChange: (Boolean) -> Unit,
    onCalendarEnabledChange: (id: Int, enabled: Boolean) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.calendar_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            item {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.calendar_reminders), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    Spacer(Modifier.width(12.dp))
                    Switch(checked = state.reminders, onCheckedChange = onRemindersChange)
                }
            }
            item { HorizontalDivider(Modifier.padding(vertical = 8.dp)) }
            item {
                Text(
                    stringResource(R.string.calendar_section_sync),
                    Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            when {
                state.loading -> item {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalArrangement = Arrangement.Center,
                    ) { CircularProgressIndicator() }
                }
                state.accounts.isEmpty() -> item {
                    Text(
                        stringResource(R.string.calendar_empty),
                        Modifier.padding(16.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                else -> state.accounts.forEach { account ->
                    item(key = "account:${account.name}") {
                        Text(
                            account.name,
                            Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    items(account.calendars.size, key = { account.calendars[it].id }) { index ->
                        val row = account.calendars[index]
                        CalendarRowItem(row) { onCalendarEnabledChange(row.id, it) }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarRowItem(row: CalendarRow, onEnabledChange: (Boolean) -> Unit) {
    val swatchShape = RoundedCornerShape(6.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onEnabledChange(!row.enabled) }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(
            Modifier
                .size(20.dp)
                .background(Color(row.color), swatchShape)
                .border(Dp.Hairline, MaterialTheme.colorScheme.outline, swatchShape),
        )
        Text(row.name, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Switch(checked = row.enabled, onCheckedChange = onEnabledChange)
    }
}

@Preview(showBackground = true)
@Composable
private fun CalendarScreenPreview() = GravelTheme {
    CalendarScreen(
        state = CalendarState(
            loading = false,
            accounts = listOf(
                CalendarAccount(
                    "someone@example.com",
                    listOf(
                        CalendarRow(1, "Personal", "someone@example.com", 0xFF4285F4.toInt(), enabled = true),
                        CalendarRow(2, "Birthdays", "someone@example.com", 0xFF0B8043.toInt(), enabled = false),
                    ),
                ),
            ),
        ),
        onBack = {}, onRemindersChange = {}, onCalendarEnabledChange = { _, _ -> },
    )
}
