package com.lazydevs.agate.ui.battery

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.lazydevs.agate.battery.BatterySummary
import com.lazydevs.agate.res.*
import com.lazydevs.agate.ui.components.AgateTopBar
import com.lazydevs.agate.ui.components.Hint
import com.lazydevs.agate.ui.components.InsetDivider
import com.lazydevs.agate.ui.components.ScreenPadding
import com.lazydevs.agate.ui.components.SectionHeader
import com.lazydevs.agate.ui.components.SettingRow
import com.lazydevs.agate.util.decimal
import com.lazydevs.agate.util.formatTime
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration

/** The watch's battery from its own hourly records, worked out on the phone; nothing is uploaded. */
@Composable
fun BatteryScreen(summary: BatterySummary, onBack: () -> Unit) {
    Scaffold(topBar = { AgateTopBar(stringResource(Res.string.battery_title), onBack) }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = ScreenPadding, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val latest = summary.latest
            if (latest == null) {
                item {
                    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(stringResource(Res.string.battery_empty_title), style = MaterialTheme.typography.titleMedium)
                            Text(stringResource(Res.string.battery_empty), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            } else {
                item { NowCard(latest) }
                if (summary.hours.isNotEmpty()) item { DayCard(summary) }
                if (summary.usage.isNotEmpty()) {
                    item { SectionHeader(stringResource(Res.string.battery_usage_title)) }
                    item {
                        Card(Modifier.fillMaxWidth()) {
                            Column {
                                summary.usage.forEachIndexed { index, usage ->
                                    if (index > 0) InsetDivider()
                                    SettingRow(partLabel(usage.part), trailing = { Text(durationLabel(usage.time), style = MaterialTheme.typography.bodyMedium) })
                                }
                            }
                        }
                    }
                }
                item { SectionHeader(stringResource(Res.string.battery_faces_title)) }
                if (summary.watchfaces.isEmpty()) {
                    item { Hint(stringResource(Res.string.battery_faces_empty, BatterySummary.MIN_FACE_HOURS)) }
                } else {
                    item {
                        Card(Modifier.fillMaxWidth()) {
                            Column {
                                summary.watchfaces.forEachIndexed { index, face ->
                                    if (index > 0) InsetDivider()
                                    SettingRow(
                                        face.name,
                                        supporting = stringResource(Res.string.battery_face_hours, face.hours),
                                        trailing = { Text(stringResource(Res.string.battery_per_hour, decimal(face.pctPerHour, 1)), style = MaterialTheme.typography.bodyMedium) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
            item { Hint(stringResource(Res.string.battery_private)) }
        }
    }
}

@Composable
private fun NowCard(latest: BatterySummary.Latest) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            latest.chargePct?.let { Text(stringResource(Res.string.battery_charge, decimal(it, 0)), style = MaterialTheme.typography.headlineMedium) }
            latest.timeLeft?.let { Text(stringResource(Res.string.battery_time_left, durationLabel(it)), style = MaterialTheme.typography.bodyLarge) }
            latest.temperatureC?.let { Text(stringResource(Res.string.battery_temperature, decimal(it, 1)), style = MaterialTheme.typography.bodyMedium) }
            Text(
                stringResource(Res.string.battery_updated, formatTime(latest.time.toEpochMilliseconds())),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** One bar per hourly record: charge used, or a flat bar while charging. */
@Composable
private fun DayCard(summary: BatterySummary) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(Res.string.battery_day_used, decimal(summary.dayUsedPct, 1)), style = MaterialTheme.typography.titleMedium)
            val max = (summary.hours.maxOfOrNull { it.usedPct } ?: 0.0).coerceAtLeast(1.0)
            Row(Modifier.fillMaxWidth().height(90.dp), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.Bottom) {
                summary.hours.forEach { hour ->
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            Modifier.fillMaxWidth().height((70 * hour.usedPct / max).dp.coerceAtLeast(3.dp))
                                .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                                .background(if (hour.charging) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary),
                        )
                        Spacer(Modifier.height(2.dp))
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatTime(summary.hours.first().time.toEpochMilliseconds()), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(formatTime(summary.hours.last().time.toEpochMilliseconds()), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            summary.connection?.let { c ->
                Text(
                    listOf(
                        stringResource(Res.string.battery_connected, durationLabel(c.connected), durationLabel(c.bluetoothOn)),
                        pluralStringResource(Res.plurals.battery_drops, c.drops, c.drops),
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            if (summary.hours.any { it.charging }) {
                Text(stringResource(Res.string.battery_charging_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun partLabel(part: BatterySummary.Part): String = stringResource(
    when (part) {
        BatterySummary.Part.Backlight -> Res.string.battery_part_backlight
        BatterySummary.Part.Vibration -> Res.string.battery_part_vibration
        BatterySummary.Part.Speaker -> Res.string.battery_part_speaker
        BatterySummary.Part.HeartRate -> Res.string.battery_part_heart_rate
        BatterySummary.Part.Display -> Res.string.battery_part_display
        BatterySummary.Part.Calls -> Res.string.battery_part_calls
    },
)

@Composable
private fun durationLabel(time: Duration): String = when {
    time.inWholeHours >= 1 -> stringResource(Res.string.battery_hours_minutes, time.inWholeHours, time.inWholeMinutes % 60)
    time.inWholeMinutes >= 1 -> stringResource(Res.string.battery_minutes, time.inWholeMinutes)
    else -> stringResource(Res.string.battery_seconds, time.inWholeSeconds)
}
