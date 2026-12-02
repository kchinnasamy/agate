package com.lazydevs.gravel.health

import java.util.Locale
import kotlin.math.roundToInt

/** Metric/imperial conversions for the profile editor and the summary cards. Pure, so unit-tested. */
object HealthUnits {
    private const val CM_PER_INCH = 2.54
    private const val DAG_PER_LB = 45.359237
    private const val CM_PER_MILE = 160_934.4

    fun formatHeight(heightMm: Int, imperial: Boolean): String = if (imperial) {
        val totalInches = (heightMm / 10.0 / CM_PER_INCH).roundToInt()
        "${totalInches / 12}′ ${totalInches % 12}″"
    } else {
        "${heightMm / 10} cm"
    }

    fun formatWeight(weightDag: Int, imperial: Boolean): String = if (imperial) {
        "${(weightDag / DAG_PER_LB).roundToInt()} lb"
    } else {
        String.format(Locale.getDefault(), "%.1f kg", weightDag / 100.0)
    }

    fun formatDistance(distanceCm: Long, imperial: Boolean): String = if (imperial) {
        String.format(Locale.getDefault(), "%.2f mi", distanceCm / CM_PER_MILE)
    } else {
        String.format(Locale.getDefault(), "%.2f km", distanceCm / 100_000.0)
    }

    /** Height typed by the user: centimetres, or total inches when imperial. */
    fun heightMm(value: Double, imperial: Boolean): Int =
        if (imperial) (value * CM_PER_INCH * 10).roundToInt() else (value * 10).roundToInt()

    fun heightInput(heightMm: Int, imperial: Boolean): String =
        if (imperial) (heightMm / 10.0 / CM_PER_INCH).roundToInt().toString() else (heightMm / 10).toString()

    /** Weight typed by the user: kilograms, or pounds when imperial. */
    fun weightDag(value: Double, imperial: Boolean): Int =
        if (imperial) (value * DAG_PER_LB).roundToInt() else (value * 100).roundToInt()

    fun weightInput(weightDag: Int, imperial: Boolean): String =
        if (imperial) (weightDag / DAG_PER_LB).roundToInt().toString()
        else String.format(Locale.ROOT, "%.1f", weightDag / 100.0).removeSuffix(".0")

    fun formatDuration(seconds: Long): String {
        val h = seconds / 3600
        val m = (seconds % 3600) / 60
        return if (h > 0) "${h} h ${m} min" else "${m} min"
    }
}
