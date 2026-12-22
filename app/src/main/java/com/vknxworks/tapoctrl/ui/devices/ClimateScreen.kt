package com.vknxworks.tapoctrl.ui.devices

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vknxworks.tapoctrl.R
import com.vknxworks.tapoctrl.container
import com.vknxworks.tapoctrl.tapo.ClimateHistory
import com.vknxworks.tapoctrl.tapo.ClimatePoint
import com.vknxworks.tapoctrl.tapo.TapoException
import com.vknxworks.tapoctrl.ui.components.ScreenTopBar
import com.vknxworks.tapoctrl.ui.components.StatRow
import com.vknxworks.tapoctrl.ui.components.StatTile
import com.vknxworks.tapoctrl.ui.components.WarningCard
import com.vknxworks.tapoctrl.ui.theme.CtrlColors
import com.vknxworks.tapoctrl.ui.theme.CtrlType
import com.vknxworks.tapoctrl.ui.theme.Gutter
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** A hub temperature sensor's last 24 hours, from the sensor's own record. Read-only. */
@Composable
fun ClimateScreen(id: String, childId: String) {
    val context = LocalContext.current
    val c = context.container
    val states by c.devices.states.collectAsStateWithLifecycle()
    val child = states[id]?.children?.firstOrNull { it.deviceId == childId }
    var history by remember { mutableStateOf<ClimateHistory?>(null) }
    var error by remember { mutableStateOf<TapoException?>(null) }
    var loading by remember { mutableStateOf(false) }
    var attempt by remember { mutableIntStateOf(0) }

    // Reads only: get_temp_humidity_records, asked through the hub on the read-only path.
    LaunchedEffect(id, childId, attempt) {
        loading = true
        error = null
        try {
            history = c.devices.climateHistory(id, childId)
        } catch (e: TapoException) {
            error = e
        }
        loading = false
    }

    Column(Modifier.fillMaxSize()) {
        ScreenTopBar(child?.nickname?.takeIf { it.isNotBlank() } ?: stringResource(R.string.climate_history))
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 24.dp)) {
            val h = history
            val e = error
            when {
                loading && h == null -> Box(Modifier.fillMaxWidth().height(240.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = CtrlColors.Accent) }
                e != null -> {
                    WarningCard(errorMessage(context, e), Icons.Outlined.ErrorOutline, Modifier.padding(horizontal = Gutter, vertical = 8.dp))
                    Text(
                        stringResource(R.string.energy_retry),
                        style = CtrlType.LabelStrong,
                        color = CtrlColors.AccentText,
                        modifier = Modifier.clickable { attempt++ }.padding(horizontal = Gutter + 4.dp, vertical = 14.dp),
                    )
                }
                h != null && !h.hasData -> Text(
                    stringResource(R.string.climate_no_data),
                    style = MaterialTheme.typography.bodyMedium,
                    color = CtrlColors.Muted,
                    modifier = Modifier.padding(horizontal = Gutter + 4.dp, vertical = 16.dp),
                )
                h != null -> ClimateContent(h)
            }
            Text(
                stringResource(R.string.climate_footer),
                style = MaterialTheme.typography.bodySmall,
                color = CtrlColors.Muted,
                modifier = Modifier.padding(horizontal = Gutter + 4.dp, vertical = 8.dp),
            )
        }
    }
}

private fun tempText(v: Double, fahrenheit: Boolean): String =
    String.format(Locale.getDefault(), if (fahrenheit) "%.1f °F" else "%.1f °C", v)

private fun clock(epochSec: Long): String =
    DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(Locale.getDefault())
        .format(Instant.ofEpochSecond(epochSec).atZone(ZoneId.systemDefault()))

@Composable
private fun ClimateContent(h: ClimateHistory) {
    // One selection for both graphs: tapping a moment shows what both were then.
    var selected by remember(h) { mutableStateOf<Int?>(null) }
    val sel = selected?.let { h.points.getOrNull(it) }
    // The tiles bring their own side margin (StatRow); the titles and graphs get the same one below.
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        ClimateChart(
            title = stringResource(R.string.climate_temperature),
            h = h,
            selected = selected,
            value = { it.temperature },
            text = { tempText(it, h.fahrenheit) },
            minSpan = 2.0,
            onTap = { selected = if (selected == it) null else it },
            sel = sel,
        )
        Spacer(Modifier.size(22.dp))
        ClimateChart(
            title = stringResource(R.string.climate_humidity),
            h = h,
            selected = selected,
            value = { it.humidity.toDouble() },
            text = { String.format(Locale.getDefault(), "%.0f %%", it) },
            minSpan = 10.0,
            onTap = { selected = if (selected == it) null else it },
            sel = sel,
        )
    }
}

/** Lowest and highest (or the tapped moment), then a line over the 24 hours with gaps where nothing was measured. */
@Composable
private fun ClimateChart(
    title: String,
    h: ClimateHistory,
    selected: Int?,
    value: (ClimatePoint) -> Double,
    text: (Double) -> String,
    minSpan: Double,
    onTap: (Int) -> Unit,
    sel: ClimatePoint?,
) {
    val points = h.points
    val low = points.minBy(value)
    val high = points.maxBy(value)
    val line = CtrlColors.Accent
    val grid = CtrlColors.Divider
    val marker = CtrlColors.Text
    val end = points.last().atEpochSec
    val start = end - (ClimateHistory.MAX_POINTS - 1) * ClimateHistory.STEP_SEC
    // A flat day still gets a readable scale.
    val mid = (value(low) + value(high)) / 2
    val span = (value(high) - value(low)).coerceAtLeast(minSpan)
    val top = mid + span / 2
    val bottom = mid - span / 2
    val description = stringResource(R.string.climate_chart_desc, title, text(value(low)), text(value(high)))
    Column {
        Text(title, style = MaterialTheme.typography.titleMedium, color = CtrlColors.Text, modifier = Modifier.padding(start = Gutter + 4.dp, end = Gutter, bottom = 8.dp))
        if (sel != null) {
            StatRow(
                { m -> StatTile(stringResource(R.string.energy_selected), text(value(sel)), m, sub = clock(sel.atEpochSec)) },
                { m -> StatTile(stringResource(R.string.climate_now), text(value(points.last())), m, sub = clock(points.last().atEpochSec)) },
            )
        } else {
            StatRow(
                { m -> StatTile(stringResource(R.string.climate_lowest), text(value(low)), m, sub = clock(low.atEpochSec)) },
                { m -> StatTile(stringResource(R.string.climate_highest), text(value(high)), m, sub = clock(high.atEpochSec)) },
            )
        }
        Spacer(Modifier.size(12.dp))
        Text(text(top), style = CtrlType.Label, color = CtrlColors.Muted, modifier = Modifier.padding(horizontal = Gutter))
        Canvas(
            Modifier.fillMaxWidth().padding(horizontal = Gutter).height(160.dp).padding(top = 4.dp)
                .semantics { contentDescription = description }
                .pointerInput(h) {
                    detectTapGestures { o ->
                        val at = start + (o.x / size.width * (end - start)).toLong()
                        onTap(points.indices.minBy { kotlin.math.abs(points[it].atEpochSec - at) })
                    }
                },
        ) {
            fun x(p: ClimatePoint) = (p.atEpochSec - start).toFloat() / (end - start).toFloat() * size.width
            fun y(p: ClimatePoint) = ((top - value(p)) / (top - bottom)).toFloat() * size.height
            drawLine(grid, Offset(0f, 0f), Offset(size.width, 0f), 1.dp.toPx())
            drawLine(grid, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx())
            val path = Path()
            var previous: ClimatePoint? = null
            for (p in points) {
                val prev = previous
                if (prev == null || p.atEpochSec - prev.atEpochSec > ClimateHistory.STEP_SEC) {
                    // A measurement on its own (gaps on both sides) would be invisible as a line: draw it as a dot.
                    val next = points.getOrNull(points.indexOf(p) + 1)
                    if (next == null || next.atEpochSec - p.atEpochSec > ClimateHistory.STEP_SEC) drawCircle(line, 1.5.dp.toPx(), Offset(x(p), y(p)))
                    path.moveTo(x(p), y(p))
                } else {
                    path.lineTo(x(p), y(p))
                }
                previous = p
            }
            drawPath(path, line, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            selected?.let { points.getOrNull(it) }?.let { p ->
                drawLine(grid, Offset(x(p), 0f), Offset(x(p), size.height), 1.dp.toPx())
                drawCircle(marker, 4.dp.toPx(), Offset(x(p), y(p)))
            }
        }
        Text(text(bottom), style = CtrlType.Label, color = CtrlColors.Muted, modifier = Modifier.padding(horizontal = Gutter).padding(top = 4.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = Gutter).padding(top = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            for (i in 0..3) {
                // Eight hours apart, and the last quarter of an hour at the end.
                Text(clock(if (i == 3) end else start + i * 8 * 3600L), style = CtrlType.Label, color = CtrlColors.Muted, maxLines = 1, softWrap = false)
            }
        }
    }
}
