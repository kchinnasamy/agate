package com.lazydevs.gravel.ui.weather

import com.lazydevs.gravel.util.decimal
import com.lazydevs.gravel.util.formatTime
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.outlined.AddLocationAlt
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import org.jetbrains.compose.resources.pluralStringResource
import com.lazydevs.gravel.ui.components.ChoiceDialog
import com.lazydevs.gravel.ui.components.ChoiceItem
import com.lazydevs.gravel.ui.components.InsetDivider
import com.lazydevs.gravel.ui.components.SectionHeader
import com.lazydevs.gravel.ui.components.SettingRow
import com.lazydevs.gravel.weather.WEATHER_REFRESH_CHOICES
import com.lazydevs.gravel.weather.WeatherPlace
import androidx.compose.material.icons.outlined.Healing
import com.lazydevs.gravel.res.*
import com.lazydevs.gravel.ui.components.GravelTopBar
import com.lazydevs.gravel.ui.components.Hint
import com.lazydevs.gravel.ui.components.SwitchRow
import com.lazydevs.gravel.weather.WeatherError
import com.lazydevs.gravel.weather.WeatherState

@Composable
fun WeatherScreen(
    state: WeatherState,
    onBack: () -> Unit,
    onEnabledChange: (Boolean) -> Unit,
    onRefresh: () -> Unit,
    backgroundGranted: Boolean = true,
    onAllowBackground: () -> Unit = {},
    search: PlaceSearch = PlaceSearch(),
    onUseCurrentLocation: (Boolean) -> Unit = {},
    onRefreshMinutes: (Int) -> Unit = {},
    onRemovePlace: (String) -> Unit = {},
    onSearchPlaces: (String) -> Unit = {},
    onAddPlace: (WeatherPlace) -> Unit = {},
    onClearSearch: () -> Unit = {},
    onAnswerBrokenApps: (Boolean) -> Unit = {},
) {
    var adding by rememberSaveable { mutableStateOf(false) }
    var intervalDialog by rememberSaveable { mutableStateOf(false) }
    if (adding) {
        AddPlaceDialog(search, onSearchPlaces, onAdd = { onAddPlace(it); adding = false }) { onClearSearch(); adding = false }
    }
    if (intervalDialog) {
        ChoiceDialog(
            stringResource(Res.string.weather_refresh_interval),
            WEATHER_REFRESH_CHOICES.map { ChoiceItem(it, intervalLabel(it)) },
            state.refreshMinutes, onRefreshMinutes,
        ) { intervalDialog = false }
    }
    Scaffold(topBar = { GravelTopBar(stringResource(Res.string.weather_title), onBack) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.WbSunny, contentDescription = null, Modifier.size(40.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        if (state.currentTemp != null) {
                            Text("${state.currentTemp}°${if (state.fahrenheit) "F" else "C"}", style = MaterialTheme.typography.headlineMedium)
                            Text(
                                listOfNotNull(state.description, state.locationName).joinToString(" · "),
                                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            Text(stringResource(Res.string.weather_never), style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            state.lastUpdated?.let { stringResource(Res.string.weather_last_updated, formatTime(it)) }
                                ?: stringResource(Res.string.weather_waiting),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (state.refreshing) CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                }
            }
            state.error?.let {
                Text(
                    stringResource(
                        when (it) {
                            WeatherError.NoPermission -> Res.string.weather_error_permission
                            WeatherError.NoLocation -> Res.string.weather_error_location
                            WeatherError.Network -> Res.string.weather_error_network
                            WeatherError.Provider -> Res.string.weather_error_provider
                        },
                    ),
                    color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium,
                )
            }
            if (!backgroundGranted) {
                Hint(stringResource(Res.string.capability_weather_background_hint), Modifier.padding(horizontal = 0.dp))
                androidx.compose.material3.FilledTonalButton(onClick = onAllowBackground) { Text(stringResource(Res.string.action_allow_background)) }
            }
            if (state.networkLocationOff) {
                Hint(stringResource(Res.string.weather_network_location_off), Modifier.padding(horizontal = 0.dp))
            }
            Card(Modifier.fillMaxWidth()) {
                SwitchRow(
                    headline = stringResource(Res.string.weather_send),
                    supporting = stringResource(Res.string.weather_send_description),
                    checked = state.enabled,
                    onCheckedChange = onEnabledChange,
                )
            }
            SectionHeader(stringResource(Res.string.weather_locations), Modifier.padding(start = 0.dp))
            Card(Modifier.fillMaxWidth()) {
                Column {
                    SwitchRow(
                        headline = stringResource(Res.string.weather_current_location),
                        supporting = stringResource(Res.string.weather_current_location_hint),
                        icon = Icons.Outlined.MyLocation,
                        checked = state.useCurrentLocation, onCheckedChange = onUseCurrentLocation,
                    )
                    state.places.forEach { place ->
                        InsetDivider()
                        SettingRow(
                            headline = place.name,
                            supporting = "${decimal(place.latitude, 3)}, ${decimal(place.longitude, 3)}",
                            icon = Icons.Outlined.Place,
                            trailing = {
                                IconButton(onClick = { onRemovePlace(place.id) }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = stringResource(Res.string.action_remove))
                                }
                            },
                        )
                    }
                    InsetDivider()
                    SettingRow(
                        headline = stringResource(Res.string.weather_add_place),
                        supporting = stringResource(Res.string.weather_add_place_hint),
                        icon = Icons.Outlined.AddLocationAlt,
                        onClick = { adding = true },
                    )
                    InsetDivider()
                    SettingRow(
                        headline = stringResource(Res.string.weather_refresh_interval),
                        supporting = intervalLabel(state.refreshMinutes),
                        icon = Icons.Outlined.Schedule,
                        onClick = { intervalDialog = true },
                    )
                }
            }
            Card(Modifier.fillMaxWidth()) {
                SwitchRow(
                    headline = stringResource(Res.string.weather_answer_broken),
                    supporting = stringResource(Res.string.weather_answer_broken_hint),
                    icon = Icons.Outlined.Healing,
                    checked = state.answerBrokenApps, onCheckedChange = onAnswerBrokenApps,
                )
            }
            FilledTonalButton(onClick = onRefresh, enabled = state.enabled && !state.refreshing) {
                Icon(Icons.Outlined.Refresh, contentDescription = null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(Res.string.action_refresh))
            }
            Hint(stringResource(Res.string.weather_attribution), Modifier.padding(horizontal = 0.dp))
        }
    }
}

@Composable
private fun intervalLabel(minutes: Int): String = when {
    minutes >= 60 && minutes % 60 == 0 -> pluralStringResource(Res.plurals.weather_every_hours, minutes / 60, minutes / 60)
    else -> stringResource(Res.string.weather_every_minutes, minutes)
}

/** Search the geocoder, or type "lat, lon"; tapping a hit saves it. */
@Composable
private fun AddPlaceDialog(search: PlaceSearch, onSearch: (String) -> Unit, onAdd: (WeatherPlace) -> Unit, onDismiss: () -> Unit) {
    var query by rememberSaveable { mutableStateOf(search.query) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.weather_add_place)) },
        text = {
            Column {
                OutlinedTextField(
                    value = query, onValueChange = { query = it },
                    label = { Text(stringResource(Res.string.weather_search_hint)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearch(query) }),
                    trailingIcon = {
                        IconButton(onClick = { onSearch(query) }) { Icon(Icons.Outlined.Search, contentDescription = stringResource(Res.string.action_search)) }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                if (search.searching) LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 8.dp))
                search.coordinates?.let { c ->
                    SettingRow(headline = stringResource(Res.string.weather_add_coordinates, c.name), icon = Icons.Outlined.Place, onClick = { onAdd(c) })
                }
                search.results.forEach { place ->
                    SettingRow(headline = place.name, icon = Icons.Outlined.Place, onClick = { onAdd(place) })
                }
                if (search.searched && search.results.isEmpty() && search.coordinates == null && !search.searching) {
                    Text(stringResource(Res.string.weather_no_results), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } },
    )
}
