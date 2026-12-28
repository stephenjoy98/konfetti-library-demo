package io.github.stephenjoy98.confettilab.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.stephenjoy98.common.haptics.slidRange
import io.github.stephenjoy98.common.haptics.slid
import io.github.stephenjoy98.common.haptics.rememberNotches
import io.github.stephenjoy98.common.ui.fieldColor
import io.github.stephenjoy98.common.ui.AppTextField
import io.github.stephenjoy98.common.haptics.Haptic
import io.github.stephenjoy98.common.haptics.rememberHaptic
import io.github.stephenjoy98.common.haptics.switched
import io.github.stephenjoy98.common.settings.tileShape
import io.github.stephenjoy98.common.settings.tileSubtitleColor
import io.github.stephenjoy98.common.theme.LocalExpressive
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * A group of controls: a title, then its parts as tiles (outer corners round, inner ones tight, 2 dp gaps), the
 * same look as Settings. Each part is one [tile] call.
 */
class TileScope {
    val tiles = mutableListOf<@Composable () -> Unit>()
    fun tile(content: @Composable () -> Unit) { tiles += content }
}

@Composable
fun ControlGroup(title: String, content: TileScope.() -> Unit) {
    val scope = TileScope().apply(content)
    val outer = if (LocalExpressive.current) 24.dp else 16.dp
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Text(
            title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 4.dp, top = 20.dp, bottom = 8.dp),
        )
        scope.tiles.forEachIndexed { i, tile ->
            Box(
                Modifier.fillMaxWidth().padding(bottom = 2.dp).clip(tileShape(i, scope.tiles.size, outer))
                    .background(MaterialTheme.colorScheme.surfaceContainer).padding(horizontal = 16.dp, vertical = 12.dp),
            ) { tile() }
        }
    }
}

/** A slider with its name on the left and the value on the right; buzzes once when let go. */
@Composable
fun LabeledSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    format: (Float) -> String,
    onChange: (Float) -> Unit,
    steps: Int = 0,
) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Text(format(value), style = MaterialTheme.typography.labelLarge, color = tileSubtitleColor())
        }
        Slider(
            value = value.coerceIn(range), valueRange = range, steps = steps,
            onValueChange = slid(value, range, if (steps > 0) steps + 1 else 20, onChange),
            modifier = Modifier.semantics { contentDescription = label },
        )
    }
}

/** A two-thumb slider for a low and high value (speed, size). */
@Composable
fun LabeledRange(
    label: String,
    low: Float,
    high: Float,
    range: ClosedFloatingPointRange<Float>,
    format: (Float) -> String,
    onChange: (Float, Float) -> Unit,
) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Text("${format(low)} – ${format(high)}", style = MaterialTheme.typography.labelLarge, color = tileSubtitleColor())
        }
        RangeSlider(
            value = low.coerceIn(range)..high.coerceIn(range),
            onValueChange = slidRange(low.coerceIn(range)..high.coerceIn(range), range) { onChange(it.start, it.endInclusive) },
            valueRange = range,
            modifier = Modifier.semantics { contentDescription = label },
        )
    }
}

/** A switch row: title, optional grey line, switch. */
@Composable
fun SwitchLine(label: String, checked: Boolean, onChange: (Boolean) -> Unit, subtitle: String? = null) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = tileSubtitleColor())
        }
        Switch(checked = checked, onCheckedChange = switched(onChange))
    }
}

/** A Material dropdown (exposed dropdown menu) of named options. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> Dropdown(label: String, options: List<T>, selected: T?, name: (T) -> String, onPick: (T) -> Unit, modifier: Modifier = Modifier, placeholder: String = "") {
    var open by remember { mutableStateOf(false) }
    val haptic = rememberHaptic()
    ExposedDropdownMenuBox(expanded = open, onExpandedChange = { open = it; if (it) haptic(Haptic.TAP) }, modifier = modifier) {
        AppTextField(
            value = selected?.let(name) ?: placeholder,
            onValueChange = {},
            readOnly = true,
            label = label, container = fieldColor(onCard = true),
            end = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = open) },
            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(name(option)) },
                    onClick = { haptic(Haptic.SELECT); open = false; onPick(option) },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            }
        }
    }
}

/**
 * A round dial for an angle in degrees, Konfetti's way round: 0 points right, 90 down, 180 left, 270 up. Drag
 * anywhere on it to turn it; tap to jump. [arc] draws the spread as a wedge around the pointer, so the direction
 * dial shows how wide the confetti fans out.
 */
@Composable
fun AngleDial(label: String, degrees: Int, onChange: (Int) -> Unit, arc: Int? = null, size: Dp = 132.dp, snap: Int = 5) {
    val haptic = rememberHaptic()
    val latest by rememberUpdatedState(onChange)
    val track = MaterialTheme.colorScheme.outlineVariant
    val accent = MaterialTheme.colorScheme.primary
    val wedge = MaterialTheme.colorScheme.primaryContainer
    // A tick every 15 degrees.
    val felt = rememberNotches(24, round = true)
    fun angleAt(o: Offset, w: Float, h: Float): Int {
        val a = Math.toDegrees(atan2((o.y - h / 2).toDouble(), (o.x - w / 2).toDouble()))
        val deg = ((a + 360) % 360)
        return ((deg / snap).roundToInt() * snap) % 360
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(size)
                .semantics { contentDescription = label; stateDescription = "$degrees degrees" }
                .pointerInput(Unit) {
                    detectTapGestures { latest(angleAt(it, this.size.width.toFloat(), this.size.height.toFloat())); haptic(Haptic.SELECT) }
                }
                .pointerInput(Unit) {
                    detectDragGestures(onDragStart = { felt.reset() }, onDragEnd = { haptic(Haptic.DROP) }) { change, _ ->
                        val deg = angleAt(change.position, this.size.width.toFloat(), this.size.height.toFloat())
                        felt.at(deg / 360f)
                        latest(deg)
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.size(size)) {
                val stroke = 10.dp.toPx()
                val r = this.size.minDimension / 2 - stroke
                val c = Offset(this.size.width / 2, this.size.height / 2)
                drawCircle(track, r, c, style = Stroke(stroke))
                if (arc != null && arc > 0) {
                    val sweep = arc.coerceAtMost(360).toFloat()
                    drawArc(
                        wedge, degrees - sweep / 2, sweep, useCenter = true,
                        topLeft = Offset(c.x - r, c.y - r), size = Size(r * 2, r * 2),
                    )
                }
                val rad = Math.toRadians(degrees.toDouble())
                val tip = Offset(c.x + (r * cos(rad)).toFloat(), c.y + (r * sin(rad)).toFloat())
                drawLine(accent, c, tip, strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round)
                drawCircle(accent, 9.dp.toPx(), tip)
                drawCircle(accent, 4.dp.toPx(), c)
            }
        }
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 6.dp))
        Text("$degrees° · ${direction(degrees)}", style = MaterialTheme.typography.labelLarge, color = tileSubtitleColor())
    }
}

/**
 * A round dial for an amount (the spread, 0 to 360 degrees): the filled arc grows clockwise from the top as you
 * drag around.
 */
@Composable
fun AmountDial(label: String, value: Int, max: Int, onChange: (Int) -> Unit, unit: String = "°", size: Dp = 132.dp, snap: Int = 5) {
    val haptic = rememberHaptic()
    val latest by rememberUpdatedState(onChange)
    val current by rememberUpdatedState(value)
    val felt = rememberNotches(24)
    val track = MaterialTheme.colorScheme.outlineVariant
    val accent = MaterialTheme.colorScheme.primary
    fun valueAt(o: Offset, w: Float, h: Float): Int {
        // 0 at the top, going clockwise.
        val a = Math.toDegrees(atan2((o.y - h / 2).toDouble(), (o.x - w / 2).toDouble())) + 90
        val frac = ((a + 360) % 360) / 360.0
        val v = (frac * max / snap).roundToInt() * snap
        return v.coerceIn(0, max)
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(size)
                .semantics { contentDescription = label; stateDescription = "$value$unit" }
                .pointerInput(max) {
                    detectTapGestures { latest(valueAt(it, this.size.width.toFloat(), this.size.height.toFloat())); haptic(Haptic.SELECT) }
                }
                .pointerInput(max) {
                    detectDragGestures(onDragStart = { felt.reset() }, onDragEnd = { haptic(Haptic.DROP) }) { change, _ ->
                        val v = valueAt(change.position, this.size.width.toFloat(), this.size.height.toFloat())
                        // Dragging past the top doesn't wrap from full to empty (or back) in one jump.
                        if (kotlin.math.abs(v - current) < max / 2) { felt.at(v / max.toFloat()); latest(v) }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.size(size)) {
                val stroke = 10.dp.toPx()
                val r = this.size.minDimension / 2 - stroke
                val tl = Offset(this.size.width / 2 - r, this.size.height / 2 - r)
                drawCircle(track, r, Offset(this.size.width / 2, this.size.height / 2), style = Stroke(stroke))
                drawArc(accent, -90f, 360f * value / max, useCenter = false, topLeft = tl, size = Size(r * 2, r * 2), style = Stroke(stroke, cap = StrokeCap.Round))
            }
            Text("$value$unit", style = MaterialTheme.typography.titleLarge)
        }
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 6.dp))
    }
}

/** "up", "down-left"… for an angle in Konfetti's convention. */
fun direction(deg: Int): String = when (((deg % 360) + 360 + 22) % 360 / 45) {
    0 -> "right"
    1 -> "down-right"
    2 -> "down"
    3 -> "down-left"
    4 -> "left"
    5 -> "up-left"
    6 -> "up"
    else -> "up-right"
}

/** Two dials side by side. */
@Composable
fun DialRow(content: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Top) { content() }
}
