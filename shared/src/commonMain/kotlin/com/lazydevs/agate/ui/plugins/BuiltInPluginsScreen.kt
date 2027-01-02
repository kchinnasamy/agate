package com.lazydevs.agate.ui.plugins

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Card
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lazydevs.agate.plugins.BuiltInPlugin
import com.lazydevs.agate.res.*
import com.lazydevs.agate.ui.components.AgateTopBar
import com.lazydevs.agate.ui.components.Hint
import com.lazydevs.agate.ui.components.InsetDivider
import com.lazydevs.agate.ui.components.ScreenPadding
import com.lazydevs.agate.ui.components.SwitchRow
import org.jetbrains.compose.resources.stringResource

/** The phone-side plugins that come with Agate, each with a switch. */
@Composable
fun BuiltInPluginsScreen(plugins: List<BuiltInPlugin>?, onEnabledChange: (id: String, enabled: Boolean) -> Unit, onBack: () -> Unit) {
    Scaffold(topBar = { AgateTopBar(stringResource(Res.string.builtin_plugins_title), onBack) }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = ScreenPadding, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (plugins == null) return@LazyColumn
            item { Hint(stringResource(Res.string.builtin_plugins_intro), Modifier.padding(horizontal = 0.dp)) }
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column {
                        plugins.forEachIndexed { index, plugin ->
                            if (index > 0) InsetDivider()
                            SwitchRow(
                                headline = plugin.name,
                                supporting = plugin.description.ifBlank { null },
                                checked = plugin.enabled,
                                onCheckedChange = { onEnabledChange(plugin.id, it) },
                            )
                        }
                    }
                }
            }
        }
    }
}
