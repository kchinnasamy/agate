package com.lazydevs.agate.plugins

import io.rebble.libpebblecommon.connection.LibPebble
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlin.uuid.Uuid

/** A phone-side plugin built into libpebble3 or Agate, such as Music or Weather. */
data class BuiltInPlugin(val id: String, val name: String, val description: String, val enabled: Boolean)

/** Built-in plugins and their switches; a turned-off one is hidden from every app, as if missing. */
interface BuiltInPlugins {
    val plugins: Flow<List<BuiltInPlugin>>
    fun setEnabled(id: String, enabled: Boolean)
}

class LibPebbleBuiltInPlugins(private val lib: LibPebble) : BuiltInPlugins {
    override val plugins: Flow<List<BuiltInPlugin>> =
        combine(lib.nativePlugins(), lib.disabledBuiltInPlugins) { plugins, disabled ->
            plugins.map { BuiltInPlugin(it.pluginUuid.toString(), it.name, it.description, it.pluginUuid !in disabled) }
                // Turned-off ones last, as the user is more likely looking for one that's running.
                .sortedWith(compareBy<BuiltInPlugin> { !it.enabled }.thenBy { it.name.lowercase() })
        }

    override fun setEnabled(id: String, enabled: Boolean) = lib.setBuiltInPluginEnabled(Uuid.parse(id), enabled)
}
