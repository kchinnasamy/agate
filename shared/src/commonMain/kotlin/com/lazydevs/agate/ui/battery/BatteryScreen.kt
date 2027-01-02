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
import kotlin.time.Duration.Companion.minutes
import com.lazydevs.agate.ui.components.TextDivider
import kotlin.time.Instant
import kotlin.time.Clock
import kotlinx.datetime.TimeZone
import com.lazydevs.agate.ui.charts.ShareBar
import com.lazydevs.agate.ui.charts.LevelChart
import com.lazydevs.agate.ui.charts.shortHour
import com.lazydevs.agate.ui.charts.AxisMark
import com.lazydevs.agate.battery.spanFraction
import com.lazydevs.agate.battery.levelPoints
import com.lazydevs.agate.battery.hourMarks
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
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
fun BatteryScreen(summary: BatterySummary, onBack: () -> Unit, now: Instant = Clock.System.now()) {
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
                if (summary.hours.isNotEmpty()) item { DayCard(summary, now) }
                if (summary.usage.isNotEmpty()) {
                    item { SectionHeader(stringResource(Res.string.battery_usage_title)) }
                    item {
                        Card(Modifier.fillMaxWidth()) {
                            Column {
                                val longest = summary.usage.maxOf { it.time }
                                summary.usage.forEachIndexed { index, usage ->
                                    if (index > 0) TextDivider()
                                    ShareRow(partLabel(usage.part), durationLabel(usage.time), (usage.time / longest).toFloat())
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
                                val hungriest = summary.watchfaces.maxOf { it.pctPerHour }.coerceAtLeast(0.01)
                                summary.watchfaces.forEachIndexed { index, face ->
                                    if (index > 0) TextDivider()
                                    ShareRow(
                                        face.name,
                                        stringResource(Res.string.battery_per_hour, decimal(face.pctPerHour, 1)),
                                        (face.pctPerHour / hungriest).toFloat(),
                                        supporting = stringResource(Res.string.battery_face_hours, face.hours),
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

/**
 * The charge level across the last day, one reading an hour, with charging shaded. Tapping a
 * reading shows its hour, charge and what that hour used.
 */
@Composable
private fun DayCard(summary: BatterySummary, now: Instant) {
    var selected by rememberSaveable(summary.hours.size) { mutableStateOf<Int?>(null) }
    val hours = summary.hours.sortedBy { it.time }
    val zone = TimeZone.currentSystemDefault()
    val points = remember(hours, now) { levelPoints(hours, now) }
    val marks = remember(now) { hourMarks(now, zone).map { AxisMark(spanFraction(it, now), shortHour(formatTime(it.toEpochMilliseconds()))) } }
    val first = hours.firstNotNullOfOrNull { it.chargePct }
    val last = hours.lastOrNull { it.chargePct != null }?.chargePct
    val description = if (first != null && last != null) {
        stringResource(Res.string.battery_chart_description, decimal(first, 0), decimal(last, 0), decimal(summary.dayUsedPct, 1))
    } else {
        stringResource(Res.string.battery_day_used, decimal(summary.dayUsedPct, 1))
    }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(Res.string.battery_day_used, decimal(summary.dayUsedPct, 1)), style = MaterialTheme.typography.titleMedium)
            LevelChart(
                points = points,
                marks = marks,
                description = description,
                levelLabel = { "${decimal(it.toDouble(), 0)}%" },
                selected = selected,
                onSelect = { selected = if (selected == it) null else it },
            )
            val picked = selected?.let { hours.getOrNull(it) }
            Text(
                if (picked == null) {
                    stringResource(Res.string.battery_chart_tap)
                } else {
                    listOfNotNull(
                        formatTime(picked.time.toEpochMilliseconds()),
                        picked.chargePct?.let { stringResource(Res.string.battery_charge, decimal(it, 0)) },
                        if (picked.charging) stringResource(Res.string.battery_chart_charging) else stringResource(Res.string.battery_chart_used, decimal(picked.usedPct, 1)),
                    ).joinToString(" · ")
                },
                style = MaterialTheme.typography.bodyMedium,
                color = if (picked == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            )
            summary.connection?.let { c ->
                // Within a minute of the whole time counts as the whole time: the watch's timers are rounded.
                val always = c.bluetoothOn - c.connected < 1.minutes
                Text(
                    listOf(
                        if (always) stringResource(Res.string.battery_connected_always)
                        else stringResource(Res.string.battery_connected, durationLabel(c.connected), durationLabel(c.bluetoothOn)),
                        if (c.drops == 0) stringResource(Res.string.battery_no_drops) else pluralStringResource(Res.plurals.battery_drops, c.drops, c.drops),
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            if (hours.any { it.charging }) {
                Text(stringResource(Res.string.battery_charging_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** A name and a value over a bar showing its share of the largest in the list. */
@Composable
private fun ShareRow(name: String, value: String, fraction: Float, supporting: String? = null) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.bodyLarge)
                supporting?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            Text(value, style = MaterialTheme.typography.bodyMedium)
        }
        ShareBar(fraction)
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
    time.inWholeHours >= 1 && time.inWholeMinutes % 60 == 0L -> stringResource(Res.string.battery_hours, time.inWholeHours)
    time.inWholeHours >= 1 -> stringResource(Res.string.battery_hours_minutes, time.inWholeHours, time.inWholeMinutes % 60)
    time.inWholeMinutes >= 1 -> stringResource(Res.string.battery_minutes, time.inWholeMinutes)
    else -> stringResource(Res.string.battery_seconds, time.inWholeSeconds)
}
