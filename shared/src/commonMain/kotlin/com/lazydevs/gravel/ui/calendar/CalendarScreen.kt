package com.lazydevs.gravel.ui.calendar

import com.lazydevs.gravel.calendar.CalendarRow
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lazydevs.gravel.res.*
import com.lazydevs.gravel.ui.components.GravelTopBar
import com.lazydevs.gravel.ui.components.Hint
import com.lazydevs.gravel.ui.components.SectionHeader
import com.lazydevs.gravel.ui.components.SwitchRow
import com.lazydevs.gravel.ui.theme.GravelTheme

@Composable
fun CalendarScreen(
    state: CalendarState,
    onBack: () -> Unit,
    onRemindersChange: (Boolean) -> Unit,
    onCalendarEnabledChange: (id: Int, enabled: Boolean) -> Unit,
    onPinsChange: (Boolean) -> Unit = {},
    onShowDeclinedChange: (Boolean) -> Unit = {},
    onPinColorsChange: (Boolean) -> Unit = {},
) {
    Scaffold(topBar = { GravelTopBar(stringResource(Res.string.calendar_title), onBack) }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(bottom = 24.dp)) {
            item {
                SwitchRow(
                    headline = stringResource(Res.string.calendar_pins),
                    supporting = stringResource(Res.string.calendar_pins_hint),
                    icon = Icons.Outlined.Event,
                    checked = state.options.pins,
                    onCheckedChange = onPinsChange,
                )
            }
            item {
                SwitchRow(
                    headline = stringResource(Res.string.calendar_reminders),
                    icon = Icons.Outlined.NotificationsActive,
                    checked = state.reminders,
                    enabled = state.options.pins,
                    onCheckedChange = onRemindersChange,
                )
            }
            item {
                SwitchRow(
                    headline = stringResource(Res.string.calendar_declined),
                    icon = Icons.Outlined.EventBusy,
                    checked = state.options.showDeclined,
                    enabled = state.options.pins,
                    onCheckedChange = onShowDeclinedChange,
                )
            }
            item {
                SwitchRow(
                    headline = stringResource(Res.string.calendar_colors),
                    supporting = stringResource(Res.string.calendar_colors_hint),
                    icon = Icons.Outlined.Palette,
                    checked = state.options.pinColors,
                    enabled = state.options.pins,
                    onCheckedChange = onPinColorsChange,
                )
            }
            when {
                state.loading -> item {
                    Row(Modifier.fillMaxWidth().padding(24.dp), horizontalArrangement = Arrangement.Center) { CircularProgressIndicator() }
                }
                state.accounts.isEmpty() -> item {
                    SectionHeader(stringResource(Res.string.calendar_section_sync))
                    Hint(stringResource(Res.string.calendar_empty))
                }
                else -> state.accounts.forEach { account ->
                    item(key = "account:${account.name}") { SectionHeader(account.name) }
                    items(account.calendars.size, key = { account.calendars[it].id }) { index ->
                        val row = account.calendars[index]
                        SwitchRow(
                            headline = row.name,
                            leading = { ColorDot(Color(row.color)) },
                            checked = row.enabled,
                            onCheckedChange = { onCalendarEnabledChange(row.id, it) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorDot(color: Color) {
    Box(
        Modifier
            .size(20.dp)
            .background(color, CircleShape)
            .border(Dp.Hairline, MaterialTheme.colorScheme.outline, CircleShape),
    )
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
