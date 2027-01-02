package com.lazydevs.agate.screenshots

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.lazydevs.agate.health.DayActivity
import com.lazydevs.agate.health.DaySleep
import com.lazydevs.agate.health.HealthProfile
import com.lazydevs.agate.health.HealthRange
import com.lazydevs.agate.health.HealthSummary
import com.lazydevs.agate.health.HeartPoint
import com.lazydevs.agate.health.HeartRateSummary
import com.lazydevs.agate.health.RangeReport
import com.lazydevs.agate.health.SleepStretch
import com.lazydevs.agate.ui.health.HealthScreen
import com.lazydevs.agate.ui.health.HealthUiState
import com.lazydevs.agate.ui.theme.AgateTheme
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.math.sin
import kotlin.time.Clock

/** Renders the Health screen's Day and Week views with sample data to app/build/screenshots. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h2000dp-xxhdpi", application = android.app.Application::class)
class HealthScreenshotTest {

    @get:Rule val compose = createComposeRule()

    private val zone = TimeZone.currentSystemDefault()
    private val today = Clock.System.todayIn(zone)
    private val weekStart = today.minus(today.dayOfWeek.isoDayNumber - 1, DateTimeUnit.DAY)
    private val weekSteps = listOf(8_200L, 11_400L, 6_100L, 9_800L, 12_900L, 4_300L, 7_700L)

    private fun night(day: kotlinx.datetime.LocalDate): Pair<DaySleep, List<SleepStretch>> {
        val bed = day.atStartOfDayIn(zone).epochSeconds - 50 * 60
        val wake = bed + 7 * 3600 + 20 * 60
        val stretches = listOf(
            SleepStretch(bed, wake, deep = false),
            SleepStretch(bed + 50 * 60, bed + 110 * 60, deep = true),
            SleepStretch(bed + 180 * 60, bed + 230 * 60, deep = true),
            SleepStretch(bed + 330 * 60, bed + 350 * 60, deep = true),
        )
        return DaySleep(day.toString(), wake - bed, 130 * 60L, bed, wake) to stretches
    }

    private fun dayReport(): RangeReport {
        val (sleep, stretches) = night(today)
        val hourly = List(24) { h -> if (h in 7..21) (200 + 600 * (1 + sin(h / 2.0))).toLong() else if (h in 0..5) 0L else 90L }
        return RangeReport(
            range = HealthRange.Day, offset = 0, startDay = today.toString(), endDay = today.toString(),
            days = listOf(DayActivity(today.toString(), steps = hourly.sum(), distanceCm = 640_000, activeMinutes = 74, kcal = 2_210)),
            typicalStepsPerDay = 8_900,
            sleep = listOf(sleep), typicalSleepSeconds = 7 * 3600L,
            averageBpm = 71, restingBpm = 58,
            zoneMinutes = mapOf(0 to 1_120L, 1 to 190L, 2 to 42L, 3 to 9L),
            latest = HeartRateSummary(76, 0, 58),
            hourlySteps = hourly,
            heartRate = List(96) { i -> HeartPoint(i * 15, (62 + 18 * (1 + sin(i / 7.0)) + if (i in 70..74) 40 else 0).toInt()) },
            sleepStretches = stretches,
        )
    }

    private fun weekReport(): RangeReport {
        val days = (0..6).map { weekStart.plus(it, DateTimeUnit.DAY) }
        return RangeReport(
            range = HealthRange.Week, offset = 0, startDay = days.first().toString(), endDay = days.last().toString(),
            days = days.mapIndexed { i, d -> DayActivity(d.toString(), steps = if (d <= today) weekSteps[i] else 0, distanceCm = 500_000, activeMinutes = 60, kcal = 2_100) },
            typicalStepsPerDay = 8_900,
            sleep = days.filter { it <= today }.map { night(it).first },
            typicalSleepSeconds = 7 * 3600L,
            averageBedtimeSec = 23 * 3600 + 10 * 60, averageWakeSec = 6 * 3600 + 30 * 60,
            averageBpm = 70, restingBpm = 57,
            zoneMinutes = mapOf(0 to 7_900L, 1 to 1_300L, 2 to 260L, 3 to 55L),
        )
    }

    private fun render(name: String, report: RangeReport) {
        val state = HealthUiState(
            profile = HealthProfile(), summary = HealthSummary(lastDataEpochSec = 1), connected = true,
            range = report.range, offset = report.offset, report = report,
        )
        compose.setContent { AgateTheme { HealthScreen(state, onBack = {}, onSync = {}, onEdit = {}) } }
        val out = File("build/screenshots").apply { mkdirs() }.resolve("$name.png")
        out.outputStream().use { compose.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun day() = render("health-day", dayReport())

    @Test fun week() = render("health-week", weekReport())

    @Test
    @Config(qualifiers = "+night")
    fun weekDark() = render("health-week-dark", weekReport())
}
