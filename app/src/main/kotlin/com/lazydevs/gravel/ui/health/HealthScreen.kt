package com.lazydevs.gravel.ui.health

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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.ui.text.style.TextAlign
import com.lazydevs.gravel.health.HealthRange
import com.lazydevs.gravel.health.RangeReport
import java.time.format.DateTimeFormatter
import com.lazydevs.gravel.R
import com.lazydevs.gravel.health.DayActivity
import com.lazydevs.gravel.health.GenderOption
import com.lazydevs.gravel.health.HealthProfile
import com.lazydevs.gravel.health.HealthUnits
import com.lazydevs.gravel.health.HeartRateInterval
import com.lazydevs.gravel.ui.components.ChoiceDialog
import com.lazydevs.gravel.ui.components.ChoiceItem
import com.lazydevs.gravel.ui.components.GravelTopBar
import com.lazydevs.gravel.ui.components.Hint
import com.lazydevs.gravel.ui.components.InsetDivider
import com.lazydevs.gravel.ui.components.ScreenPadding
import com.lazydevs.gravel.ui.components.SectionHeader
import com.lazydevs.gravel.ui.components.SettingRow
import com.lazydevs.gravel.ui.components.SwitchRow
import java.text.DateFormat
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Date
import java.util.Locale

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
) {
    var dialog by remember { mutableStateOf<ProfileField?>(null) }
    state.profile?.let { profile ->
        dialog?.let { field -> ProfileDialog(field, profile, onEdit, onDismiss = { dialog = null }) }
    }
    Scaffold(
        topBar = {
            GravelTopBar(stringResource(R.string.health_title), onBack) {
                if (state.connected) {
                    IconButton(onClick = onSync, enabled = !state.syncing) {
                        if (state.syncing) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                        else Icon(Icons.Outlined.Sync, contentDescription = stringResource(R.string.action_sync))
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
                            Text(stringResource(R.string.health_no_data_title), style = MaterialTheme.typography.titleMedium)
                            Text(stringResource(R.string.health_no_data), style = MaterialTheme.typography.bodyMedium)
                            if (state.connected) {
                                FilledTonalButton(onClick = onSync, enabled = !state.syncing) { Text(stringResource(R.string.action_sync)) }
                            } else {
                                Text(stringResource(R.string.health_connect_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                    item { Hint(stringResource(R.string.health_no_data_range), Modifier.padding(horizontal = 0.dp)) }
                } else {
                    item { ActivityCard(report, profile.imperial) }
                    item { SleepCard(report) }
                    item { HeartCard(report) }
                }
                summary.lastDataEpochSec?.let { ts ->
                    item { Hint(stringResource(R.string.health_data_until, dateTimeOf(ts)), Modifier.padding(horizontal = 0.dp)) }
                }
            }

            item { SectionHeader(stringResource(R.string.health_profile)) }
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column {
                        SwitchRow(
                            headline = stringResource(R.string.health_tracking),
                            supporting = stringResource(R.string.health_tracking_hint),
                            checked = profile.trackingEnabled,
                            onCheckedChange = { on -> onEdit { it.copy(trackingEnabled = on) } },
                        )
                        InsetDivider()
                        SettingRow(stringResource(R.string.health_height), supporting = HealthUnits.formatHeight(profile.heightMm, profile.imperial), onClick = { dialog = ProfileField.Height })
                        SettingRow(stringResource(R.string.health_weight), supporting = HealthUnits.formatWeight(profile.weightDag, profile.imperial), onClick = { dialog = ProfileField.Weight })
                        SettingRow(stringResource(R.string.health_age), supporting = profile.ageYears.toString(), onClick = { dialog = ProfileField.Age })
                        SettingRow(stringResource(R.string.health_gender), supporting = stringResource(profile.gender.label), onClick = { dialog = ProfileField.Gender })
                        SettingRow(
                            stringResource(R.string.health_units),
                            supporting = stringResource(if (profile.imperial) R.string.health_units_imperial else R.string.health_units_metric),
                            onClick = { dialog = ProfileField.Units },
                        )
                        InsetDivider()
                        SettingRow(stringResource(R.string.health_hr_interval), supporting = stringResource(profile.heartRateInterval.label), onClick = { dialog = ProfileField.HeartRate })
                        InsetDivider()
                        SwitchRow(
                            headline = stringResource(R.string.health_activity_insights),
                            supporting = stringResource(R.string.health_activity_insights_hint),
                            checked = profile.activityInsights,
                            onCheckedChange = { on -> onEdit { it.copy(activityInsights = on) } },
                        )
                        SwitchRow(
                            headline = stringResource(R.string.health_sleep_insights),
                            supporting = stringResource(R.string.health_sleep_insights_hint),
                            checked = profile.sleepInsights,
                            onCheckedChange = { on -> onEdit { it.copy(sleepInsights = on) } },
                        )
                    }
                }
            }
            item { Hint(stringResource(R.string.health_profile_hint), Modifier.padding(horizontal = 0.dp)) }
        }
    }
}

@Composable
private fun Stat(label: String, value: String) {
    Column {
        Text(value, style = MaterialTheme.typography.titleMedium)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Seven bars, oldest on the left; today is highlighted. */
@Composable
private fun ProfileDialog(field: ProfileField, profile: HealthProfile, onEdit: ((HealthProfile) -> HealthProfile) -> Unit, onDismiss: () -> Unit) {
    when (field) {
        ProfileField.Height -> NumberDialog(
            title = stringResource(R.string.health_height_prompt, if (profile.imperial) "in" else "cm"),
            initial = HealthUnits.heightInput(profile.heightMm, profile.imperial),
            onConfirm = { v -> onEdit { it.copy(heightMm = HealthUnits.heightMm(v, it.imperial)) } },
            onDismiss = onDismiss,
        )
        ProfileField.Weight -> NumberDialog(
            title = stringResource(R.string.health_weight_prompt, if (profile.imperial) "lb" else "kg"),
            initial = HealthUnits.weightInput(profile.weightDag, profile.imperial),
            onConfirm = { v -> onEdit { it.copy(weightDag = HealthUnits.weightDag(v, it.imperial)) } },
            onDismiss = onDismiss,
        )
        ProfileField.Age -> NumberDialog(
            title = stringResource(R.string.health_age_prompt),
            initial = profile.ageYears.toString(),
            onConfirm = { v -> onEdit { it.copy(ageYears = v.toInt()) } },
            onDismiss = onDismiss,
        )
        ProfileField.Gender -> ChoiceDialog(
            title = stringResource(R.string.health_gender),
            items = GenderOption.entries.map { ChoiceItem(it, stringResource(it.label)) },
            selected = profile.gender,
            onSelect = { g -> onEdit { it.copy(gender = g) } },
            onDismiss = onDismiss,
        )
        ProfileField.Units -> ChoiceDialog(
            title = stringResource(R.string.health_units),
            items = listOf(ChoiceItem(false, stringResource(R.string.health_units_metric)), ChoiceItem(true, stringResource(R.string.health_units_imperial))),
            selected = profile.imperial,
            onSelect = { imperial -> onEdit { it.copy(imperial = imperial) } },
            onDismiss = onDismiss,
        )
        ProfileField.HeartRate -> ChoiceDialog(
            title = stringResource(R.string.health_hr_interval),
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
            TextButton(onClick = { value?.let(onConfirm); onDismiss() }, enabled = value != null) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

private val GenderOption.label
    get() = when (this) {
        GenderOption.Female -> R.string.health_gender_female
        GenderOption.Male -> R.string.health_gender_male
        GenderOption.Other -> R.string.health_gender_other
    }

private val HeartRateInterval.label
    get() = when (this) {
        HeartRateInterval.FiveMinutes -> R.string.health_hr_5
        HeartRateInterval.TenMinutes -> R.string.health_hr_10
        HeartRateInterval.ThirtyMinutes -> R.string.health_hr_30
        HeartRateInterval.Hourly -> R.string.health_hr_60
        HeartRateInterval.Off -> R.string.health_hr_off
    }

private fun timeOf(epochSec: Long): String = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(epochSec * 1000))
private fun dateTimeOf(epochSec: Long): String = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(epochSec * 1000))
private fun weekdayInitial(isoDay: String): String =
    runCatching { LocalDate.parse(isoDay).dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()) }.getOrDefault("")

@Composable
private fun RangeSelector(range: HealthRange, onRange: (HealthRange) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        HealthRange.entries.forEachIndexed { i, r ->
            SegmentedButton(
                selected = range == r, onClick = { onRange(r) },
                shape = SegmentedButtonDefaults.itemShape(i, HealthRange.entries.size),
            ) { Text(stringResource(when (r) { HealthRange.Day -> R.string.health_range_day; HealthRange.Week -> R.string.health_range_week; HealthRange.Month -> R.string.health_range_month })) }
        }
    }
}

@Composable
private fun PeriodNavigator(state: HealthUiState, onPrevious: () -> Unit, onNext: () -> Unit) {
    val label = state.report?.let { periodLabel(it) } ?: ""
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onPrevious) { Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = stringResource(R.string.health_previous)) }
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        IconButton(onClick = onNext, enabled = state.offset > 0) { Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = stringResource(R.string.health_next)) }
    }
}

@Composable
private fun periodLabel(r: RangeReport): String {
    val start = LocalDate.parse(r.startDay)
    val end = LocalDate.parse(r.endDay)
    return when (r.range) {
        HealthRange.Day -> when (r.offset) {
            0 -> stringResource(R.string.health_today)
            1 -> stringResource(R.string.health_yesterday)
            else -> start.format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault()))
        }
        HealthRange.Week -> start.format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())) + " – " + end.format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()))
        HealthRange.Month -> start.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()))
    }
}

@Composable
private fun ActivityCard(r: RangeReport, imperial: Boolean) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(Modifier.padding(20.dp)) {
            Text(stringResource(R.string.health_activity), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
            Text(String.format(Locale.getDefault(), "%,d", r.steps), style = MaterialTheme.typography.displaySmall)
            val under = when {
                r.range == HealthRange.Day -> stringResource(R.string.health_steps)
                else -> stringResource(R.string.health_steps_average, String.format(Locale.getDefault(), "%,d", r.averageSteps))
            }
            Text(under, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
            r.typicalStepsPerDay?.let {
                Text(stringResource(R.string.health_typical_steps, String.format(Locale.getDefault(), "%,d", it)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
            }
            if (r.range != HealthRange.Day) {
                Spacer(Modifier.height(12.dp))
                DayBars(r.days.map { it.day to it.steps.toFloat() }, highlightLast = r.offset == 0, monthly = r.range == HealthRange.Month)
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Stat(stringResource(R.string.health_distance), HealthUnits.formatDistance(r.distanceCm, imperial))
                Stat(stringResource(R.string.health_active), HealthUnits.formatDuration(r.activeMinutes * 60))
                Stat(stringResource(R.string.health_calories), String.format(Locale.getDefault(), "%,d", r.kcal))
            }
        }
    }
}

@Composable
private fun SleepCard(r: RangeReport) {
    if (r.nightsWithSleep == 0) return
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Bedtime, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(if (r.range == HealthRange.Day) R.string.health_sleep else R.string.health_sleep_average), style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(8.dp))
            val total = if (r.range == HealthRange.Day) r.sleep.first().totalSeconds else r.averageSleepSeconds
            val deep = if (r.range == HealthRange.Day) r.sleep.first().deepSeconds else r.averageDeepSeconds
            Text(HealthUnits.formatDuration(total), style = MaterialTheme.typography.headlineMedium)
            Text(
                stringResource(R.string.health_sleep_deep, HealthUnits.formatDuration(deep)) + " · " + stringResource(R.string.health_sleep_light, HealthUnits.formatDuration((total - deep).coerceAtLeast(0))),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val bed = if (r.range == HealthRange.Day) timeOf(r.sleep.first().startEpochSec) else r.averageBedtimeSec?.let { clockOf(it) }
            val wake = if (r.range == HealthRange.Day) timeOf(r.sleep.first().endEpochSec) else r.averageWakeSec?.let { clockOf(it) }
            if (bed != null && wake != null) {
                Text(stringResource(R.string.health_bed_wake, bed, wake), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            r.typicalSleepSeconds?.let {
                Text(stringResource(R.string.health_typical_sleep, HealthUnits.formatDuration(it)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (r.range != HealthRange.Day) {
                Spacer(Modifier.height(12.dp))
                val byDay = r.sleep.associateBy { it.day }
                DayBars(r.days.map { it.day to (byDay[it.day]?.totalSeconds?.toFloat() ?: 0f) }, highlightLast = r.offset == 0, monthly = r.range == HealthRange.Month, label = { v -> if (v <= 0f) "" else String.format(Locale.ROOT, "%.1f", v / 3600f) })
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
                Text(stringResource(R.string.health_heart), style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                r.latest?.let { Stat(stringResource(R.string.health_latest), stringResource(R.string.health_heart_bpm, it.bpm)) }
                r.averageBpm?.let { Stat(stringResource(R.string.health_average), stringResource(R.string.health_heart_bpm, it)) }
                r.restingBpm?.let { Stat(stringResource(R.string.health_resting), stringResource(R.string.health_heart_bpm, it)) }
            }
            val zones = listOf(0 to R.string.health_zone_rest, 1 to R.string.health_zone_light, 2 to R.string.health_zone_cardio, 3 to R.string.health_zone_high)
            if (r.zoneMinutes.values.any { it > 0 }) {
                Spacer(Modifier.height(12.dp))
                Text(stringResource(R.string.health_zones), style = MaterialTheme.typography.labelLarge)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    zones.forEach { (z, label) -> Stat(stringResource(label), HealthUnits.formatDuration((r.zoneMinutes[z] ?: 0L) * 60)) }
                }
            }
        }
    }
}

/** One bar per day; weekday initials for a week, every fifth day of the month otherwise. */
@Composable
private fun DayBars(values: List<Pair<String, Float>>, highlightLast: Boolean, monthly: Boolean, label: (Float) -> String = { v -> if (v >= 1000f) "${(v / 1000).toInt()}k" else if (v <= 0f) "" else v.toInt().toString() }) {
    val max = (values.maxOfOrNull { it.second } ?: 0f).coerceAtLeast(1f)
    Row(Modifier.fillMaxWidth().height(if (monthly) 90.dp else 110.dp), horizontalArrangement = Arrangement.spacedBy(if (monthly) 2.dp else 8.dp), verticalAlignment = Alignment.Bottom) {
        values.forEachIndexed { index, (day, v) ->
            val isLast = highlightLast && index == values.lastIndex
            Column(Modifier.weight(1f).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                if (!monthly) Text(label(v), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(2.dp))
                Box(
                    Modifier.fillMaxWidth().height((70 * v / max).dp.coerceAtLeast(3.dp))
                        .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                        .background(if (isLast) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer),
                )
                Spacer(Modifier.height(4.dp))
                val dom = day.substringAfterLast('-').toIntOrNull() ?: 0
                Text(
                    if (monthly) (if (dom == 1 || dom % 5 == 0) dom.toString() else "") else weekdayInitial(day),
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun clockOf(secondsOfDay: Int): String {
    val s = ((secondsOfDay % 86400) + 86400) % 86400
    return DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(java.time.LocalDate.now().atStartOfDay(java.time.ZoneId.systemDefault()).toEpochSecond() * 1000 + s * 1000L))
}
