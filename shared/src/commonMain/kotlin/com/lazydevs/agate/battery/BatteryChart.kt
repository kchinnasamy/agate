package com.lazydevs.agate.battery

import com.lazydevs.agate.ui.charts.LevelPoint
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/** The last [span] of hourly records as chart points: charge level, shaded while charging. */
fun levelPoints(hours: List<BatterySummary.Hour>, now: Instant, span: Duration = 24.hours): List<LevelPoint> {
    val start = now - span
    return hours.sortedBy { it.time }.map {
        LevelPoint(x = ((it.time - start) / span).toFloat(), level = it.chargePct?.toFloat(), shaded = it.charging)
    }
}

/** Whole local hours that are a multiple of [every] within the [span] before [now], for the time axis. */
fun hourMarks(now: Instant, zone: TimeZone, every: Int = 6, span: Duration = 24.hours): List<Instant> {
    val start = now - span
    val first = start.toLocalDateTime(zone).let { LocalDateTime(it.year, it.month, it.day, it.hour, 0) }.toInstant(zone)
    return generateSequence(first) { it + 1.hours }
        .takeWhile { it <= now }
        .filter { it >= start && it.toLocalDateTime(zone).hour % every == 0 }
        .toList()
}

/** Where [time] falls across the [span] before [now], 0 to 1. */
fun spanFraction(time: Instant, now: Instant, span: Duration = 24.hours): Float = ((time - (now - span)) / span).toFloat()
