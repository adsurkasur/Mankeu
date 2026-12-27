package com.mankeu.presentation.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mankeu.R
import com.mankeu.presentation.LocalMankeuSemanticColors
import com.mankeu.presentation.LocalMotion
import com.mankeu.presentation.MankeuType
import com.mankeu.presentation.appLocale
import com.mankeu.presentation.toRupiah
import java.text.NumberFormat
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

private const val SLOTS = 6
private val AxisWidth = 60.dp

/**
 * Profit per month as slim bars, half a year at a time (DEC-060). Every month keeps its own place, so a month
 * without records reads as empty instead of the one recorded month filling the screen. Loss hangs below the
 * zero line, so the sign never depends on colour alone. Tapping a month selects it for the page below.
 */
@Composable
fun MonthBars(values: Map<YearMonth, Long>, selected: YearMonth, onSelect: (YearMonth) -> Unit, modifier: Modifier = Modifier) {
    val latest = maxOf(values.keys.maxOrNull() ?: selected, selected)
    val end = latest.minusMonths(ChronoUnit.MONTHS.between(selected, latest) / SLOTS * SLOTS)
    val window = List(SLOTS) { end.minusMonths((SLOTS - 1 - it).toLong()) }
    val top = niceCeil(window.maxOf { values[it] ?: 0 })
    val bottom = niceCeil(-window.minOf { values[it] ?: 0 })
    val span = (top + bottom).coerceAtLeast(1).toFloat()
    val zero = if (top + bottom == 0L) 1f else top / span
    val semantic = LocalMankeuSemanticColors.current
    val grid = MaterialTheme.colorScheme.outlineVariant
    val quiet = MaterialTheme.colorScheme.onSurfaceVariant
    val locale = appLocale()
    val full = DateTimeFormatter.ofPattern("MMMM yyyy", locale)
    val short = DateTimeFormatter.ofPattern("MMM", locale)
    val motion = LocalMotion.current

    Column(modifier.fillMaxWidth()) {
        val hasOlder = values.keys.any { it < window.first() }
        val hasNewer = end < latest
        if (hasOlder || hasNewer) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onSelect(window.first().minusMonths(1)) }, enabled = hasOlder) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = stringResource(R.string.report_older_months))
                }
                Text(
                    "${window.first().format(DateTimeFormatter.ofPattern("MMM yyyy", locale))} – ${end.format(DateTimeFormatter.ofPattern("MMM yyyy", locale))}",
                    style = MankeuType.Caption, color = quiet, textAlign = TextAlign.Center, modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { onSelect(end.plusMonths(1)) }, enabled = hasNewer) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = stringResource(R.string.report_newer_months))
                }
            }
        }
        Row(Modifier.fillMaxWidth().height(132.dp)) {
            Row(
                Modifier.weight(1f).fillMaxHeight().selectableGroup().drawBehind {
                    listOf(0f, zero, 1f).distinct().forEach { y ->
                        drawLine(grid, Offset(0f, size.height * y), Offset(size.width, size.height * y), (if (y == zero) 1.5.dp else 0.5.dp).toPx())
                    }
                },
            ) {
                window.forEach { month ->
                    val value = values[month]
                    val share by animateFloatAsState((value ?: 0L) / span, tween(maxOf(motion.mediumMillis, 1)), label = "bar")
                    val color = if ((value ?: 0) < 0) semantic.danger else semantic.success
                    val description = "${month.format(full)}: " + when {
                        value == null -> stringResource(R.string.report_no_records)
                        value < 0 -> stringResource(R.string.report_loss_value, (-value).toRupiah())
                        else -> stringResource(R.string.report_profit_value, value.toRupiah())
                    }
                    Canvas(
                        Modifier.weight(1f).fillMaxHeight()
                            .selectable(selected = month == selected, enabled = value != null, role = Role.Tab) { onSelect(month) }
                            .semantics { contentDescription = description },
                    ) {
                        if (value == null) return@Canvas
                        val width = 18.dp.toPx()
                        // A tiny amount still shows a sliver: recorded is not the same as empty.
                        val height = (size.height * kotlin.math.abs(share)).coerceAtLeast(3.dp.toPx())
                        val base = size.height * zero
                        drawRoundRect(
                            color.copy(alpha = if (month == selected) 1f else 0.38f),
                            Offset((size.width - width) / 2, if (value < 0) base else base - height),
                            Size(width, height), CornerRadius(5.dp.toPx()),
                        )
                    }
                }
            }
            Box(Modifier.width(AxisWidth).fillMaxHeight().clearAndSetSemantics {}) {
                @Composable fun mark(value: Long, y: Float) = Text(
                    compactRupiah(value), style = MaterialTheme.typography.labelSmall, color = quiet, maxLines = 1,
                    modifier = Modifier.align(BiasAlignment(1f, 2 * y - 1)),
                )
                mark(0, zero)
                // Skipped when it would sit on top of the zero label.
                if (zero > 0.2f && top > 0) mark(top, 0f)
                if (zero < 0.8f) mark(-bottom, 1f)
            }
        }
        Row(Modifier.fillMaxWidth().clearAndSetSemantics {}) {
            window.forEach { month ->
                Text(
                    month.format(short), style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center, maxLines = 1,
                    fontWeight = if (month == selected) FontWeight.Bold else FontWeight.Normal,
                    color = if (month == selected) MaterialTheme.colorScheme.onSurface else quiet,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.width(AxisWidth))
        }
    }
}

/** The next round number an axis can end on (1, 1,5, 2, 3, 4, 5, 6, 8 × a power of ten); 0 for nothing. */
internal fun niceCeil(value: Long): Long {
    if (value <= 0) return 0
    var unit = 1L
    while (value > unit * 10) unit *= 10
    return listOf(10, 15, 20, 30, 40, 50, 60, 80, 100).map { unit * it / 10 }.first { it >= value }
}

/** "Rp1,5 jt", "Rp600 rb": an axis label, never a figure to reconcile against. */
internal fun compactRupiah(value: Long): String {
    val size = kotlin.math.abs(value)
    val (unit, suffix) = when {
        size >= 1_000_000_000 -> 1_000_000_000L to " M"
        size >= 1_000_000 -> 1_000_000L to " jt"
        size >= 1_000 -> 1_000L to " rb"
        else -> 1L to ""
    }
    return (if (value < 0) "-Rp" else "Rp") + NumberFormat.getInstance(java.util.Locale.forLanguageTag("id-ID")).apply { maximumFractionDigits = 1 }.format(size.toDouble() / unit) + suffix
}

