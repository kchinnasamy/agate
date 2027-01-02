package com.lazydevs.agate.ui.charts

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

/**
 * One bar; [label] sits under it (blank for none), [highlight] draws it in the accent colour, and
 * a [missing] one (a day still to come) keeps its slot but draws nothing.
 */
data class BarValue(val label: String, val value: Float, val highlight: Boolean = false, val missing: Boolean = false)

/** One reading of a level over time; [x] is 0 to 1 across the chart, a null [level] breaks the line. */
data class LevelPoint(val x: Float, val level: Float?, val shaded: Boolean = false)

/** A mark on a chart's horizontal axis: [x] is 0 to 1 across. */
data class AxisMark(val x: Float, val label: String)

/**
 * Bars from zero, scaled to a round top value that is labelled on the left. [reference] draws a
 * dashed line (an average or goal). Tapping a bar calls [onSelect] with its index.
 */
@Composable
fun BarChart(
    bars: List<BarValue>,
    description: String,
    valueLabel: (Float) -> String,
    modifier: Modifier = Modifier,
    reference: Float? = null,
    selected: Int? = null,
    onSelect: ((Int) -> Unit)? = null,
    height: Dp = 140.dp,
) {
    val colors = chartColors()
    val text = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = colors.label)
    val top = niceMax(maxOf(bars.maxOfOrNull { it.value } ?: 0f, reference ?: 0f))
    Canvas(
        modifier.fillMaxWidth().height(height)
            .semantics { contentDescription = description }
            .then(if (onSelect != null && bars.isNotEmpty()) Modifier.pointerInput(bars.size) {
                detectTapGestures { tap ->
                    val i = nearestIndex(tap.x - AXIS_WIDTH.toPx(), bars.size, size.width - AXIS_WIDTH.toPx())
                    if (!bars[i].missing) onSelect(i)
                }
            } else Modifier),
    ) {
        val axis = AXIS_WIDTH.toPx()
        val labelsHeight = text.measure("0", labelStyle).size.height + 4.dp.toPx()
        val plotHeight = size.height - labelsHeight
        val plotWidth = size.width - axis
        gridLine(0f, axis, colors.grid)
        gridLine(plotHeight / 2, axis, colors.grid)
        gridLine(plotHeight, axis, colors.grid)
        drawLabel(text, valueLabel(top), Offset(0f, 0f), labelStyle)
        drawLabel(text, valueLabel(top / 2), Offset(0f, plotHeight / 2 - labelsHeight / 2), labelStyle)
        if (bars.isEmpty()) return@Canvas
        val slot = plotWidth / bars.size
        val gap = (slot * 0.25f).coerceAtMost(8.dp.toPx())
        bars.forEachIndexed { i, bar ->
            val left = axis + i * slot + gap / 2
            if (bar.label.isNotBlank()) {
                val layout = text.measure(bar.label, labelStyle)
                drawText(layout, topLeft = Offset(left + (slot - gap) / 2 - layout.size.width / 2, plotHeight + 4.dp.toPx()))
            }
            if (bar.missing) return@forEachIndexed
            val h = (bar.value / top).coerceIn(0f, 1f) * plotHeight
            val color = when {
                selected == i -> colors.selected
                bar.highlight -> colors.accent
                else -> colors.bar
            }
            drawRoundRect(color, Offset(left, plotHeight - h.coerceAtLeast(2.dp.toPx())), Size(slot - gap, h.coerceAtLeast(2.dp.toPx())), CornerRadius(3.dp.toPx()))
        }
        reference?.takeIf { it > 0f }?.let {
            val y = plotHeight - (it / top).coerceIn(0f, 1f) * plotHeight
            drawLine(colors.reference, Offset(axis, y), Offset(size.width, y), strokeWidth = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx())))
        }
    }
}

/**
 * A level from 0 to [max] across time, as a line: stretches marked [LevelPoint.shaded] get a
 * band behind them (charging, say), [marks] label the time axis, and tapping picks the nearest
 * reading.
 */
@Composable
fun LevelChart(
    points: List<LevelPoint>,
    marks: List<AxisMark>,
    description: String,
    levelLabel: (Float) -> String,
    modifier: Modifier = Modifier,
    max: Float = 100f,
    /** The bottom of the scale; heart rate reads better from 40 than from 0. */
    min: Float = 0f,
    selected: Int? = null,
    onSelect: ((Int) -> Unit)? = null,
    height: Dp = 160.dp,
) {
    val colors = chartColors()
    val text = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = colors.label)
    Canvas(
        modifier.fillMaxWidth().height(height)
            .semantics { contentDescription = description }
            .then(if (onSelect != null && points.isNotEmpty()) Modifier.pointerInput(points) {
                detectTapGestures { tap ->
                    val fraction = (tap.x - AXIS_WIDTH.toPx()) / (size.width - AXIS_WIDTH.toPx())
                    nearestPoint(points, fraction)?.let(onSelect)
                }
            } else Modifier),
    ) {
        val axis = AXIS_WIDTH.toPx()
        val labelsHeight = text.measure("0", labelStyle).size.height + 4.dp.toPx()
        val plotHeight = size.height - labelsHeight
        val plotWidth = size.width - axis
        fun xOf(p: LevelPoint) = axis + p.x.coerceIn(0f, 1f) * plotWidth
        fun yOf(level: Float) = plotHeight - ((level - min) / (max - min)).coerceIn(0f, 1f) * plotHeight

        // Shaded stretches span from each shaded reading to the next one.
        points.zipWithNext().forEach { (a, b) ->
            if (a.shaded) drawRect(colors.band, Offset(xOf(a), 0f), Size((xOf(b) - xOf(a)).coerceAtLeast(1f), plotHeight))
        }
        listOf(0f, 0.5f, 1f).forEach { f ->
            gridLine(plotHeight - f * plotHeight, axis, colors.grid)
            drawLabel(text, levelLabel(min + f * (max - min)), Offset(0f, (plotHeight - f * plotHeight - labelsHeight / 2).coerceIn(0f, plotHeight - labelsHeight)), labelStyle)
        }
        val line = Path()
        var drawing = false
        points.forEach { p ->
            val level = p.level
            if (level == null) {
                drawing = false
            } else if (!drawing) {
                line.moveTo(xOf(p), yOf(level))
                drawing = true
            } else {
                line.lineTo(xOf(p), yOf(level))
            }
        }
        drawPath(line, colors.accent, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        var lastRight = Float.NEGATIVE_INFINITY
        marks.forEach { mark ->
            val layout = text.measure(mark.label, labelStyle)
            val x = axis + mark.x.coerceIn(0f, 1f) * plotWidth
            val left = (x - layout.size.width / 2).coerceIn(axis, size.width - layout.size.width)
            drawLine(colors.grid, Offset(x, plotHeight), Offset(x, plotHeight + 3.dp.toPx()), strokeWidth = 1.dp.toPx())
            // A label that would run into the last one is left out; its tick stays.
            if (left < lastRight + 6.dp.toPx()) return@forEach
            drawText(layout, topLeft = Offset(left, plotHeight + 4.dp.toPx()))
            lastRight = left + layout.size.width
        }
        selected?.let { points.getOrNull(it) }?.let { p ->
            drawLine(colors.selected, Offset(xOf(p), 0f), Offset(xOf(p), plotHeight), strokeWidth = 1.dp.toPx())
            p.level?.let { drawCircle(colors.selected, radius = 4.5.dp.toPx(), center = Offset(xOf(p), yOf(it))) }
        }
    }
}

/** A stretch on a [TimelineBar]: [start] and [end] are 0 to 1 across, [strong] draws it darker. */
data class TimelineSegment(val start: Float, val end: Float, val strong: Boolean = false)

/**
 * One band across time: segments on a faint track, with [marks] under it (for a night's sleep,
 * light stretches with deep ones darker, and the bed and wake times at the ends).
 */
@Composable
fun TimelineBar(segments: List<TimelineSegment>, marks: List<AxisMark>, description: String, modifier: Modifier = Modifier, height: Dp = 56.dp) {
    val colors = chartColors()
    val text = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = colors.label)
    Canvas(modifier.fillMaxWidth().height(height).semantics { contentDescription = description }) {
        val labelsHeight = text.measure("0", labelStyle).size.height + 4.dp.toPx()
        val band = size.height - labelsHeight
        drawRoundRect(colors.track, Offset.Zero, Size(size.width, band), CornerRadius(6.dp.toPx()))
        segments.sortedBy { it.strong }.forEach { segment ->
            val left = segment.start.coerceIn(0f, 1f) * size.width
            val right = segment.end.coerceIn(0f, 1f) * size.width
            val inset = if (segment.strong) 0f else band * 0.18f
            drawRect(if (segment.strong) colors.accent else colors.bar, Offset(left, inset), Size((right - left).coerceAtLeast(1f), band - 2 * inset))
        }
        marks.forEach { mark ->
            val layout = text.measure(mark.label, labelStyle)
            val x = mark.x.coerceIn(0f, 1f) * size.width
            drawText(layout, topLeft = Offset((x - layout.size.width / 2).coerceIn(0f, size.width - layout.size.width), band + 4.dp.toPx()))
        }
    }
}

/** One part of a [StackedBar]. */
data class StackPart(val label: String, val value: Float, val color: Color)

/** Parts side by side in one bar, in proportion, with a legend of each part's label and value under it. */
@Composable
fun StackedBar(parts: List<StackPart>, valueLabel: (Float) -> String, description: String, modifier: Modifier = Modifier) {
    val total = parts.sumOf { it.value.toDouble() }.toFloat()
    Column(modifier.semantics { contentDescription = description }) {
        Canvas(Modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(7.dp))) {
            var x = 0f
            parts.forEach { part ->
                val w = if (total > 0f) part.value / total * size.width else 0f
                drawRect(part.color, Offset(x, 0f), Size(w, size.height))
                x += w
            }
        }
        androidx.compose.foundation.layout.FlowRow(
            Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(16.dp),
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp),
        ) {
            parts.forEach { part ->
                androidx.compose.foundation.layout.Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Box(Modifier.size(10.dp).clip(RoundedCornerShape(2.dp)).background(part.color))
                    Text("  ${part.label} ${valueLabel(part.value)}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

/** Colours for up to four parts of a [StackedBar], lightest first. */
@Composable
fun stackColors(): List<Color> {
    val scheme = MaterialTheme.colorScheme
    return listOf(scheme.primary.copy(alpha = 0.25f), scheme.primary.copy(alpha = 0.5f), scheme.primary.copy(alpha = 0.8f), scheme.tertiary)
}

/** A number with its label under it. */
@Composable
fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(value, style = MaterialTheme.typography.titleMedium)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** A thin bar filled to [fraction], for one item's share of the largest. */
@Composable
fun ShareBar(fraction: Float, modifier: Modifier = Modifier) {
    Box(
        modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)),
    ) {
        Box(
            Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).fillMaxHeight()
                .clip(RoundedCornerShape(3.dp)).background(MaterialTheme.colorScheme.primary),
        )
    }
}

/** A clock time without ":00" for whole hours, short enough for an axis: "6 AM", "18". */
fun shortHour(clockTime: String): String = clockTime.replace(":00", "")

/** The smallest of 1, 2 or 5 times a power of ten at or above [value]; 1 for nothing to show. */
fun niceMax(value: Float): Float {
    if (value <= 0f) return 1f
    val magnitude = 10.0.pow(floor(log10(value.toDouble())))
    val step = listOf(1.0, 2.0, 5.0, 10.0).first { it * magnitude >= value.toDouble() - 1e-9 }
    return (step * magnitude).toFloat()
}

/** Which of [count] equal slots across [width] holds [x]. */
fun nearestIndex(x: Float, count: Int, width: Float): Int =
    if (count <= 0 || width <= 0f) 0 else (x / width * count).toInt().coerceIn(0, count - 1)

/** The reading with a level closest to [fraction] across; null when none has one. */
fun nearestPoint(points: List<LevelPoint>, fraction: Float): Int? =
    points.withIndex().filter { it.value.level != null }.minByOrNull { kotlin.math.abs(it.value.x - fraction) }?.index

private val AXIS_WIDTH = 36.dp

private class ChartColors(val bar: Color, val accent: Color, val selected: Color, val grid: Color, val label: Color, val reference: Color, val band: Color, val track: Color)

@Composable
private fun chartColors(): ChartColors {
    val scheme = MaterialTheme.colorScheme
    return ChartColors(
        bar = scheme.primary.copy(alpha = 0.45f),
        accent = scheme.primary,
        selected = scheme.tertiary,
        grid = scheme.outlineVariant,
        label = scheme.onSurfaceVariant,
        reference = scheme.secondary,
        band = scheme.tertiary.copy(alpha = 0.22f),
        track = scheme.onSurface.copy(alpha = 0.08f),
    )
}

private fun DrawScope.gridLine(y: Float, left: Float, color: Color) =
    drawLine(color, Offset(left, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())

private fun DrawScope.drawLabel(text: TextMeasurer, label: String, at: Offset, style: TextStyle) =
    drawText(text.measure(label, style), topLeft = at)
