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
                item { TodayCard(summary.today, profile.imperial) }
                item { WeekCard(summary.week) }
                summary.sleep?.let { sleep ->
                    item {
                        Card(Modifier.fillMaxWidth()) {
                            SettingRow(
                                headline = stringResource(R.string.health_sleep),
                                supporting = stringResource(R.string.health_sleep_total, HealthUnits.formatDuration(sleep.totalSeconds)) +
                                    " · " + stringResource(R.string.health_sleep_deep, HealthUnits.formatDuration(sleep.deepSeconds)) +
                                    "\n" + timeOf(sleep.startEpochSec) + " – " + timeOf(sleep.endEpochSec),
                                icon = Icons.Outlined.Bedtime,
                            )
                        }
                    }
                }
                summary.heartRate?.let { hr ->
                    item {
                        Card(Modifier.fillMaxWidth()) {
                            SettingRow(
                                headline = stringResource(R.string.health_heart),
                                supporting = stringResource(R.string.health_heart_bpm, hr.bpm) + " · " + timeOf(hr.atEpochSec) +
                                    (hr.restingBpm?.let { "\n" + stringResource(R.string.health_heart_resting, it) } ?: ""),
                                icon = Icons.Outlined.Favorite,
                            )
                        }
                    }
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
private fun TodayCard(today: DayActivity?, imperial: Boolean) {
    val steps = today?.steps ?: 0
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.DirectionsWalk, contentDescription = null, Modifier.size(40.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(NumberFormat.getIntegerInstance().format(steps), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.SemiBold)
                    Text(stringResource(R.string.health_steps_today), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Stat(stringResource(R.string.health_distance), HealthUnits.formatDistance(today?.distanceCm ?: 0, imperial))
                Stat(stringResource(R.string.health_active), HealthUnits.formatDuration((today?.activeMinutes ?: 0) * 60))
                Stat(stringResource(R.string.health_calories), "${today?.kcal ?: 0} kcal")
            }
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
private fun WeekCard(week: List<DayActivity>) {
    val max = (week.maxOfOrNull { it.steps } ?: 0L).coerceAtLeast(1L)
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(stringResource(R.string.health_week), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth().height(110.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                week.forEachIndexed { index, day ->
                    val isToday = index == week.lastIndex
                    val fraction = day.steps.toFloat() / max
                    Column(Modifier.weight(1f).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            if (day.steps >= 1000) "${day.steps / 1000}k" else day.steps.toString(),
                            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(2.dp))
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height((70 * fraction).dp.coerceAtLeast(3.dp))
                                .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                .background(if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer),
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(weekdayInitial(day.day), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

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
