package com.lazydevs.gravel.ui.weather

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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lazydevs.gravel.R
import com.lazydevs.gravel.ui.components.GravelTopBar
import com.lazydevs.gravel.ui.components.Hint
import com.lazydevs.gravel.ui.components.SwitchRow
import com.lazydevs.gravel.weather.WeatherError
import com.lazydevs.gravel.weather.WeatherState
import java.text.DateFormat
import java.util.Date

@Composable
fun WeatherScreen(
    state: WeatherState,
    onBack: () -> Unit,
    onEnabledChange: (Boolean) -> Unit,
    onRefresh: () -> Unit,
    backgroundGranted: Boolean = true,
    onAllowBackground: () -> Unit = {},
) {
    Scaffold(topBar = { GravelTopBar(stringResource(R.string.weather_title), onBack) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                            Text(stringResource(R.string.weather_never), style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            state.lastUpdated?.let { stringResource(R.string.weather_last_updated, DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(it))) }
                                ?: stringResource(R.string.weather_waiting),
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
                            WeatherError.NoPermission -> R.string.weather_error_permission
                            WeatherError.NoLocation -> R.string.weather_error_location
                            WeatherError.Network -> R.string.weather_error_network
                            WeatherError.Provider -> R.string.weather_error_provider
                        },
                    ),
                    color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium,
                )
            }
            if (!backgroundGranted) {
                Hint(stringResource(R.string.capability_weather_background_hint), Modifier.padding(horizontal = 0.dp))
                androidx.compose.material3.FilledTonalButton(onClick = onAllowBackground) { Text(stringResource(R.string.action_allow_background)) }
            }
            if (state.networkLocationOff) {
                Hint(stringResource(R.string.weather_network_location_off), Modifier.padding(horizontal = 0.dp))
            }
            Card(Modifier.fillMaxWidth()) {
                SwitchRow(
                    headline = stringResource(R.string.weather_send),
                    supporting = stringResource(R.string.weather_send_description),
                    checked = state.enabled,
                    onCheckedChange = onEnabledChange,
                )
            }
            FilledTonalButton(onClick = onRefresh, enabled = state.enabled && !state.refreshing) {
                Icon(Icons.Outlined.Refresh, contentDescription = null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.action_refresh))
            }
            Hint(stringResource(R.string.weather_attribution), Modifier.padding(horizontal = 0.dp))
        }
    }
}
