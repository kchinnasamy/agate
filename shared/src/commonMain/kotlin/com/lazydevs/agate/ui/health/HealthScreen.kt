package com.lazydevs.agate.ui.health

import kotlinx.datetime.todayIn
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.LocalDate
import com.lazydevs.agate.util.decimal
import com.lazydevs.agate.ui.charts.stackColors
import com.lazydevs.agate.ui.charts.shortHour
import com.lazydevs.agate.ui.charts.TimelineSegment
import com.lazydevs.agate.ui.charts.TimelineBar
import com.lazydevs.agate.ui.charts.StatTile
import com.lazydevs.agate.ui.charts.StackedBar
import com.lazydevs.agate.ui.charts.StackPart
import com.lazydevs.agate.ui.charts.LevelPoint
import com.lazydevs.agate.ui.charts.LevelChart
import com.lazydevs.agate.ui.charts.BarValue
import com.lazydevs.agate.ui.charts.BarChart
import com.lazydevs.agate.ui.charts.AxisMark
import com.lazydevs.agate.util.narrowWeekday
import com.lazydevs.agate.util.DateLayout
import com.lazydevs.agate.util.formatDate
import com.lazydevs.agate.util.formatGrouped
import com.lazydevs.agate.util.formatDateTime
import com.lazydevs.agate.util.formatTime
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.ui.text.style.TextAlign
import com.lazydevs.agate.health.HealthRange
import com.lazydevs.agate.health.RangeReport
import com.lazydevs.agate.res.*
import com.lazydevs.agate.health.DayActivity
import com.lazydevs.agate.health.GenderOption
import com.lazydevs.agate.health.HealthProfile
import com.lazydevs.agate.health.HealthUnits
import com.lazydevs.agate.health.HeartRateInterval
import com.lazydevs.agate.ui.components.ChoiceDialog
import com.lazydevs.agate.ui.components.ChoiceItem
import com.lazydevs.agate.ui.components.AgateTopBar
import com.lazydevs.agate.ui.components.Hint
import com.lazydevs.agate.ui.components.InsetDivider
import com.lazydevs.agate.ui.components.ScreenPadding
import com.lazydevs.agate.ui.components.SectionHeader
import com.lazydevs.agate.ui.components.SettingRow
import com.lazydevs.agate.ui.components.SwitchRow

private enum class ProfileField { Height, Weight, Age, Gender, Units, HeartRate }

@Composable
fun HealthScreen(
    state: HealthUiState,
    onBack: () -> Unit,
    onSync: () -> Unit,
    onEdit: ((HealthProfile) -> HealthProfile) -> Unit,
    onRange: (HealthRange) -> Unit = {},
    onPrevious: () -> Unit = {},
    onNext: () -> Unit = {},
    /** Opens one day from a week or month chart; [day] is an ISO date. */
    onOpenDay: (String) -> Unit = {},
) {
    var dialog by remember { mutableStateOf<ProfileField?>(null) }
    state.profile?.let { profile ->
        dialog?.let { field -> ProfileDialog(field, profile, onEdit, onDismiss = { dialog = null }) }
    }
    Scaffold(
        topBar = {
            AgateTopBar(stringResource(Res.string.health_title), onBack) {
                if (state.connected) {
                    IconButton(onClick = onSync, enabled = !state.syncing) {
                        if (state.syncing) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                        else Icon(Icons.Outlined.Sync, contentDescription = stringResource(Res.string.action_sync))
                    }
                }
            }
        },
    ) { padding ->
        val profile = state.profile
        if (profile == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Scaffold
        }
        val summary = state.summary
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = ScreenPadding, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (!summary.hasData) {
                item {
                    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(stringResource(Res.string.health_no_data_title), style = MaterialTheme.typography.titleMedium)
                            Text(stringResource(Res.string.health_no_data), style = MaterialTheme.typography.bodyMedium)
                            if (state.connected) {
                                FilledTonalButton(onClick = onSync, enabled = !state.syncing) { Text(stringResource(Res.string.action_sync)) }
                            } else {
                                Text(stringResource(Res.string.health_connect_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            } else {
                item { RangeSelector(state.range, onRange) }
                item { PeriodNavigator(state, onPrevious, onNext) }
                val report = state.report
                if (report == null) {
                    item { Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
                } else if (!report.hasData) {
                    item { Hint(stringResource(Res.string.health_no_data_range), Modifier.padding(horizontal = 0.dp)) }
                } else {
                    item { ActivityCard(report, profile.imperial, onOpenDay) }
                    item { SleepCard(report, onOpenDay) }
                    item { HeartCard(report) }
                }
                summary.lastDataEpochSec?.let { ts ->
                    item { Hint(stringResource(Res.string.health_data_until, dateTimeOf(ts)), Modifier.padding(horizontal = 0.dp)) }
                }
            }

            item { SectionHeader(stringResource(Res.string.health_profile)) }
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column {
                        SwitchRow(
                            headline = stringResource(Res.string.health_tracking),
                            supporting = stringResource(Res.string.health_tracking_hint),
                            checked = profile.trackingEnabled,
                            onCheckedChange = { on -> onEdit { it.copy(trackingEnabled = on) } },
                        )
                        InsetDivider()
                        SettingRow(stringResource(Res.string.health_height), supporting = HealthUnits.formatHeight(profile.heightMm, profile.imperial), onClick = { dialog = ProfileField.Height })
                        SettingRow(stringResource(Res.string.health_weight), supporting = HealthUnits.formatWeight(profile.weightDag, profile.imperial), onClick = { dialog = ProfileField.Weight })
                        SettingRow(stringResource(Res.string.health_age), supporting = profile.ageYears.toString(), onClick = { dialog = ProfileField.Age })
                        SettingRow(stringResource(Res.string.health_gender), supporting = stringResource(profile.gender.label), onClick = { dialog = ProfileField.Gender })
                        SettingRow(
                            stringResource(Res.string.health_units),
                            supporting = stringResource(if (profile.imperial) Res.string.health_units_imperial else Res.string.health_units_metric),
                            onClick = { dialog = ProfileField.Units },
                        )
                        InsetDivider()
                        SettingRow(stringResource(Res.string.health_hr_interval), supporting = stringResource(profile.heartRateInterval.label), onClick = { dialog = ProfileField.HeartRate })
                        InsetDivider()
                        SwitchRow(
                            headline = stringResource(Res.string.health_activity_insights),
                            supporting = stringResource(Res.string.health_activity_insights_hint),
                            checked = profile.activityInsights,
                            onCheckedChange = { on -> onEdit { it.copy(activityInsights = on) } },
                        )
                        SwitchRow(
                            headline = stringResource(Res.string.health_sleep_insights),
                            supporting = stringResource(Res.string.health_sleep_insights_hint),
                            checked = profile.sleepInsights,
                            onCheckedChange = { on -> onEdit { it.copy(sleepInsights = on) } },
                        )
                    }
                }
            }
            item { Hint(stringResource(Res.string.health_profile_hint), Modifier.padding(horizontal = 0.dp)) }
        }
    }
}

@Composable
private fun ProfileDialog(field: ProfileField, profile: HealthProfile, onEdit: ((HealthProfile) -> HealthProfile) -> Unit, onDismiss: () -> Unit) {
    when (field) {
        ProfileField.Height -> NumberDialog(
            title = stringResource(Res.string.health_height_prompt, if (profile.imperial) "in" else "cm"),
            initial = HealthUnits.heightInput(profile.heightMm, profile.imperial),
            onConfirm = { v -> onEdit { it.copy(heightMm = HealthUnits.heightMm(v, it.imperial)) } },
            onDismiss = onDismiss,
        )
        ProfileField.Weight -> NumberDialog(
            title = stringResource(Res.string.health_weight_prompt, if (profile.imperial) "lb" else "kg"),
            initial = HealthUnits.weightInput(profile.weightDag, profile.imperial),
            onConfirm = { v -> onEdit { it.copy(weightDag = HealthUnits.weightDag(v, it.imperial)) } },
            onDismiss = onDismiss,
        )
        ProfileField.Age -> NumberDialog(
            title = stringResource(Res.string.health_age_prompt),
            initial = profile.ageYears.toString(),
            onConfirm = { v -> onEdit { it.copy(ageYears = v.toInt()) } },
            onDismiss = onDismiss,
        )
        ProfileField.Gender -> ChoiceDialog(
            title = stringResource(Res.string.health_gender),
            items = GenderOption.entries.map { ChoiceItem(it, stringResource(it.label)) },
            selected = profile.gender,
            onSelect = { g -> onEdit { it.copy(gender = g) } },
            onDismiss = onDismiss,
        )
        ProfileField.Units -> ChoiceDialog(
            title = stringResource(Res.string.health_units),
            items = listOf(ChoiceItem(false, stringResource(Res.string.health_units_metric)), ChoiceItem(true, stringResource(Res.string.health_units_imperial))),
            selected = profile.imperial,
            onSelect = { imperial -> onEdit { it.copy(imperial = imperial) } },
            onDismiss = onDismiss,
        )
        ProfileField.HeartRate -> ChoiceDialog(
            title = stringResource(Res.string.health_hr_interval),
            items = HeartRateInterval.entries.map { ChoiceItem(it, stringResource(it.label)) },
            selected = profile.heartRateInterval,
            onSelect = { i -> onEdit { it.copy(heartRateInterval = i) } },
            onDismiss = onDismiss,
        )
    }
}

@Composable
private fun NumberDialog(title: String, initial: String, onConfirm: (Double) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf(initial) }
    val value = text.replace(',', '.').toDoubleOrNull()?.takeIf { it > 0 }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = text, onValueChange = { text = it }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                isError = text.isNotEmpty() && value == null,
            )
        },
        confirmButton = {
            TextButton(onClick = { value?.let(onConfirm); onDismiss() }, enabled = value != null) { Text(stringResource(Res.string.action_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } },
    )
}

private val GenderOption.label
    get() = when (this) {
        GenderOption.Female -> Res.string.health_gender_female
        GenderOption.Male -> Res.string.health_gender_male
        GenderOption.Other -> Res.string.health_gender_other
    }

private val HeartRateInterval.label
    get() = when (this) {
        HeartRateInterval.FiveMinutes -> Res.string.health_hr_5
        HeartRateInterval.TenMinutes -> Res.string.health_hr_10
        HeartRateInterval.ThirtyMinutes -> Res.string.health_hr_30
        HeartRateInterval.Hourly -> Res.string.health_hr_60
        HeartRateInterval.Off -> Res.string.health_hr_off
    }

private fun timeOf(epochSec: Long): String = formatTime(epochSec * 1000)
private fun dateTimeOf(epochSec: Long): String = formatDateTime(epochSec * 1000)
private fun weekdayInitial(isoDay: String): String =
    runCatching { narrowWeekday(LocalDate.parse(isoDay)) }.getOrDefault("")

@Composable
private fun RangeSelector(range: HealthRange, onRange: (HealthRange) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        HealthRange.entries.forEachIndexed { i, r ->
            SegmentedButton(
                selected = range == r, onClick = { onRange(r) },
                shape = SegmentedButtonDefaults.itemShape(i, HealthRange.entries.size),
            ) { Text(stringResource(when (r) { HealthRange.Day -> Res.string.health_range_day; HealthRange.Week -> Res.string.health_range_week; HealthRange.Month -> Res.string.health_range_month })) }
        }
    }
}

@Composable
private fun PeriodNavigator(state: HealthUiState, onPrevious: () -> Unit, onNext: () -> Unit) {
    val label = state.report?.let { periodLabel(it) } ?: ""
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onPrevious) { Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = stringResource(Res.string.health_previous)) }
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        IconButton(onClick = onNext, enabled = state.offset > 0) { Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = stringResource(Res.string.health_next)) }
    }
}

@Composable
private fun periodLabel(r: RangeReport): String {
    val start = LocalDate.parse(r.startDay)
    val end = LocalDate.parse(r.endDay)
    return when (r.range) {
        HealthRange.Day -> when (r.offset) {
            0 -> stringResource(Res.string.health_today)
            1 -> stringResource(Res.string.health_yesterday)
            else -> formatDate(start, DateLayout.WeekdayDayMonth)
        }
        HealthRange.Week -> formatDate(start, DateLayout.DayMonth) + " – " + formatDate(end, DateLayout.DayMonth)
        HealthRange.Month -> formatDate(start, DateLayout.MonthYear)
    }
}

@Composable
private fun ActivityCard(r: RangeReport, imperial: Boolean, onOpenDay: (String) -> Unit) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(Modifier.padding(20.dp)) {
            Text(stringResource(Res.string.health_activity), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
            Text(formatGrouped(r.steps), style = MaterialTheme.typography.displaySmall)
            val under = when {
                r.range == HealthRange.Day -> stringResource(Res.string.health_steps)
                else -> stringResource(Res.string.health_steps_average, formatGrouped(r.averageSteps))
            }
            Text(under, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
            r.typicalStepsPerDay?.let {
                Text(stringResource(Res.string.health_typical_steps, formatGrouped(it)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
            }
            Spacer(Modifier.height(12.dp))
            if (r.range == HealthRange.Day) {
                if (r.hourlySteps.any { it > 0 }) {
                    BarChart(
                        bars = r.hourlySteps.mapIndexed { hour, steps -> BarValue(if (hour % 6 == 0) hourLabel(r.startDay, hour) else "", steps.toFloat()) },
                        description = stringResource(Res.string.health_chart_hourly_steps, formatGrouped(r.steps), r.hourlySteps.indexOfMax().let { hourLabel(r.startDay, it) }),
                        valueLabel = ::stepsLabel,
                        height = 120.dp,
                    )
                }
            } else {
                val today = todayIso()
                BarChart(
                    bars = r.days.map { BarValue(dayLabel(it.day, r.range), it.steps.toFloat(), highlight = it.day == today, missing = it.day > today) },
                    description = stringResource(Res.string.health_chart_daily_steps, formatGrouped(r.averageSteps)),
                    valueLabel = ::stepsLabel,
                    reference = r.averageSteps.toFloat().takeIf { it > 0f },
                    onSelect = { i -> r.days.getOrNull(i)?.day?.takeIf { it <= today }?.let(onOpenDay) },
                    height = if (r.range == HealthRange.Month) 120.dp else 140.dp,
                )
                Text(stringResource(Res.string.health_chart_tap_day), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                StatTile(stringResource(Res.string.health_distance), HealthUnits.formatDistance(r.distanceCm, imperial))
                StatTile(stringResource(Res.string.health_active), HealthUnits.formatDuration(r.activeMinutes * 60))
                StatTile(stringResource(Res.string.health_calories), formatGrouped(r.kcal))
            }
        }
    }
}

@Composable
private fun SleepCard(r: RangeReport, onOpenDay: (String) -> Unit) {
    if (r.nightsWithSleep == 0) return
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Bedtime, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(if (r.range == HealthRange.Day) Res.string.health_sleep else Res.string.health_sleep_average), style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(8.dp))
            val total = if (r.range == HealthRange.Day) r.sleep.first().totalSeconds else r.averageSleepSeconds
            val deep = if (r.range == HealthRange.Day) r.sleep.first().deepSeconds else r.averageDeepSeconds
            Text(HealthUnits.formatDuration(total), style = MaterialTheme.typography.headlineMedium)
            Text(
                stringResource(Res.string.health_sleep_deep, HealthUnits.formatDuration(deep)) + " · " + stringResource(Res.string.health_sleep_light, HealthUnits.formatDuration((total - deep).coerceAtLeast(0))),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val bed = if (r.range == HealthRange.Day) timeOf(r.sleep.first().startEpochSec) else r.averageBedtimeSec?.let { clockOf(it) }
            val wake = if (r.range == HealthRange.Day) timeOf(r.sleep.first().endEpochSec) else r.averageWakeSec?.let { clockOf(it) }
            if (r.range != HealthRange.Day && bed != null && wake != null) {
                Text(stringResource(Res.string.health_bed_wake, bed, wake), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            r.typicalSleepSeconds?.let {
                Text(stringResource(Res.string.health_typical_sleep, HealthUnits.formatDuration(it)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(12.dp))
            if (r.range == HealthRange.Day) {
                val stretches = r.sleepStretches.filterNot { it.nap }
                if (stretches.isNotEmpty() && bed != null && wake != null) {
                    val from = stretches.minOf { it.startEpochSec }
                    val to = stretches.maxOf { it.endEpochSec }.coerceAtLeast(from + 1)
                    TimelineBar(
                        segments = stretches.map {
                            TimelineSegment(((it.startEpochSec - from).toFloat() / (to - from)), ((it.endEpochSec - from).toFloat() / (to - from)), strong = it.deep)
                        },
                        marks = listOf(AxisMark(0f, timeOf(from)), AxisMark(1f, timeOf(to))),
                        description = stringResource(Res.string.health_chart_night, HealthUnits.formatDuration(total), timeOf(from), timeOf(to), HealthUnits.formatDuration(deep)),
                    )
                    Text(stringResource(Res.string.health_chart_night_legend), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                val byDay = r.sleep.associateBy { it.day }
                val today = todayIso()
                BarChart(
                    bars = r.days.map { BarValue(dayLabel(it.day, r.range), (byDay[it.day]?.totalSeconds ?: 0L) / 3600f, highlight = it.day == today, missing = it.day > today) },
                    description = stringResource(Res.string.health_chart_nightly, HealthUnits.formatDuration(r.averageSleepSeconds)),
                    valueLabel = { "${decimal(it.toDouble(), 0)} h" },
                    reference = (r.averageSleepSeconds / 3600f).takeIf { it > 0f },
                    onSelect = { i -> r.days.getOrNull(i)?.day?.takeIf { it <= today }?.let(onOpenDay) },
                    height = if (r.range == HealthRange.Month) 110.dp else 130.dp,
                )
            }
        }
    }
}

@Composable
private fun HeartCard(r: RangeReport) {
    if (r.averageBpm == null && r.latest == null && r.restingBpm == null) return
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Favorite, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(Res.string.health_heart), style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                r.latest?.let { StatTile(stringResource(Res.string.health_latest), stringResource(Res.string.health_heart_bpm, it.bpm)) }
                r.averageBpm?.let { StatTile(stringResource(Res.string.health_average), stringResource(Res.string.health_heart_bpm, it)) }
                r.restingBpm?.let { StatTile(stringResource(Res.string.health_resting), stringResource(Res.string.health_heart_bpm, it)) }
            }
            if (r.range == HealthRange.Day && r.heartRate.size > 1) {
                Spacer(Modifier.height(12.dp))
                val low = r.heartRate.minOf { it.bpm }
                val high = r.heartRate.maxOf { it.bpm }
                LevelChart(
                    points = r.heartRate.map { LevelPoint(it.minuteOfDay / 1440f, it.bpm.toFloat()) },
                    marks = listOf(0, 6, 12, 18).map { AxisMark(it / 24f, hourLabel(r.startDay, it)) },
                    description = stringResource(Res.string.health_chart_heart, low, high),
                    levelLabel = { "${it.toInt()}" },
                    // Twenty-beat steps around the day's range, so the line uses the chart's height.
                    min = ((low - 10) / 20 * 20).coerceAtLeast(0).toFloat(),
                    max = ((high + 29) / 20 * 20).toFloat(),
                    height = 130.dp,
                )
            }
            val zones = listOf(0 to Res.string.health_zone_rest, 1 to Res.string.health_zone_light, 2 to Res.string.health_zone_cardio, 3 to Res.string.health_zone_high)
            if (r.zoneMinutes.values.any { it > 0 }) {
                Spacer(Modifier.height(16.dp))
                Text(stringResource(Res.string.health_zones), style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(8.dp))
                val colors = stackColors()
                val parts = zones.mapIndexed { i, (z, label) -> StackPart(stringResource(label), (r.zoneMinutes[z] ?: 0L).toFloat(), colors[i]) }
                StackedBar(
                    parts = parts,
                    valueLabel = { HealthUnits.formatDuration(it.toLong() * 60) },
                    description = parts.joinToString(", ") { "${it.label} ${HealthUnits.formatDuration(it.value.toLong() * 60)}" },
                )
            }
        }
    }
}

/** 12k, 800: short enough for an axis. */
private fun stepsLabel(v: Float): String = if (v >= 1000f) "${decimal(v / 1000.0, if (v % 1000f == 0f) 0 else 1)}k" else v.toInt().toString()

/** The clock time of [hour] on [isoDay], in the phone's format. */
private fun hourLabel(isoDay: String, hour: Int): String {
    val zone = kotlinx.datetime.TimeZone.currentSystemDefault()
    return shortHour(formatTime(LocalDate.parse(isoDay).atStartOfDayIn(zone).toEpochMilliseconds() + hour * 3_600_000L))
}

/** Weekday initials for a week; every fifth day's number for a month. */
private fun dayLabel(isoDay: String, range: HealthRange): String {
    if (range == HealthRange.Week) return weekdayInitial(isoDay)
    val dom = isoDay.substringAfterLast('-').toIntOrNull() ?: 0
    return if (dom == 1 || dom % 5 == 0) dom.toString() else ""
}

private fun todayIso(): String = kotlin.time.Clock.System.todayIn(kotlinx.datetime.TimeZone.currentSystemDefault()).toString()

private fun List<Long>.indexOfMax(): Int = indices.maxByOrNull { this[it] } ?: 0

private fun clockOf(secondsOfDay: Int): String {
    val s = ((secondsOfDay % 86400) + 86400) % 86400
    val zone = kotlinx.datetime.TimeZone.currentSystemDefault()
    val midnight = kotlin.time.Clock.System.todayIn(zone).atStartOfDayIn(zone).toEpochMilliseconds()
    return formatTime(midnight + s * 1000L)
}
