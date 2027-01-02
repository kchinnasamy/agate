package com.lazydevs.agate.screenshots

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.lazydevs.agate.battery.BatterySummary
import com.lazydevs.agate.core.heartbeat.Heartbeat
import com.lazydevs.agate.ui.battery.BatteryScreen
import com.lazydevs.agate.ui.theme.AgateTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** Renders the Battery screen with a sample day to app/build/screenshots, for looking at, not comparing. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// A plain Application: the screen needs no app graph, and the JVM has no native libraries.
@Config(sdk = [36], qualifiers = "w411dp-h1400dp-xxhdpi", application = android.app.Application::class)
class BatteryScreenshotTest {

    @get:Rule val compose = createComposeRule()

    private val now = Instant.parse("2027-01-01T22:04:00Z")

    /** A day off the charger but for two morning hours: about 2% an hour, less overnight. */
    private fun sampleDay(): List<Heartbeat> {
        var charge = 96.0
        return (23 downTo 0).map { hoursAgo ->
            val charging = hoursAgo in 14..15
            val used = when {
                charging -> 0.0
                hoursAgo in 16..23 -> 0.9
                else -> 2.4
            }
            charge = if (charging) (charge + 14).coerceAtMost(100.0) else charge - used
            Heartbeat(
                time = now - hoursAgo.hours,
                buildId = "",
                numbers = mapOf(
                    "battery_soc_pct" to charge,
                    "battery_soc_pct_drop" to used,
                    "battery_charge_time_ms" to if (charging) 60.minutes.inWholeMilliseconds.toDouble() else 0.0,
                    "battery_tte_s" to 64_000.0,
                    "battery_temp_c" to 29.5,
                    "watchface_time_ms" to 58.minutes.inWholeMilliseconds.toDouble(),
                    "backlight_on_time_ms" to 40_000.0,
                    "vibrator_on_time_ms" to 2_000.0,
                    "display_flush_time_ms" to 11_000.0,
                    "connectivity_expected_time_ms" to 60.minutes.inWholeMilliseconds.toDouble(),
                    "connectivity_connected_time_ms" to 60.minutes.inWholeMilliseconds.toDouble(),
                ),
                strings = mapOf("watchface_name" to if (hoursAgo % 3 == 0) "Readout" else "TicToc", "watchface_uuid" to if (hoursAgo % 3 == 0) "a" else "b"),
            )
        }
    }

    private fun render(name: String) {
        compose.setContent { AgateTheme { BatteryScreen(BatterySummary.of(sampleDay(), now), onBack = {}, now = now) } }
        val out = File("build/screenshots").apply { mkdirs() }.resolve("$name.png")
        out.outputStream().use { compose.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("screenshot: ${out.absolutePath}")
    }

    @Test
    fun light() = render("battery-light")

    @Test
    @Config(qualifiers = "+night")
    fun dark() = render("battery-dark")
}
