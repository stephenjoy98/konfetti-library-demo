package io.github.stephenjoy98.confettilab.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.stephenjoy98.common.haptics.Haptic
import io.github.stephenjoy98.common.haptics.tapped
import io.github.stephenjoy98.confettilab.data.Confetti
import kotlin.math.roundToInt

/** Asks for a name, then saves the design under it (a saved design with that name is replaced). */
@Composable
fun SaveDialog(name: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var text by remember { mutableStateOf(name) }
    WideAlertDialog(
        onDismiss = onDismiss,
        title = "Save design",
        text = {
            OutlinedTextField(
                value = text, onValueChange = { text = it }, label = { Text("Name") }, singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirm = { TextButton(enabled = text.isNotBlank(), onClick = { onSave(text.trim()) }) { Text("Save") } },
        dismiss = { TextButton(onClick = tapped(onClick = onDismiss)) { Text("Cancel") } },
    )
}

/**
 * Picks a colour: a dial for the hue, sliders for how vivid and how bright, and the hex code (typed or shown).
 */
@Composable
fun ColorDialog(start: Int, canRemove: Boolean, onDismiss: () -> Unit, onRemove: () -> Unit, onPick: (Int) -> Unit) {
    val hsv = remember { FloatArray(3).also { android.graphics.Color.colorToHSV(start, it) } }
    var hue by remember { mutableFloatStateOf(hsv[0]) }
    var sat by remember { mutableFloatStateOf(hsv[1]) }
    var value by remember { mutableFloatStateOf(hsv[2]) }
    val color = android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, value))
    var hex by remember { mutableStateOf("#%06X".format(start and 0xFFFFFF)) }
    fun syncHex(c: Int) { hex = "#%06X".format(c and 0xFFFFFF) }
    WideAlertDialog(
        onDismiss = onDismiss,
        title = "Colour",
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    AngleDial("Hue", hue.roundToInt() % 360, {
                        hue = it.toFloat()
                        syncHex(android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, value)))
                    }, size = 120.dp, snap = 1)
                    Box(
                        Modifier.weight(1f).height(96.dp).background(Color(color), RoundedCornerShape(20.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp)),
                    )
                }
                LabeledSlider("Vivid", sat, 0f..1f, { "${(it * 100).roundToInt()}%" }, {
                    sat = it; syncHex(android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, value)))
                })
                LabeledSlider("Bright", value, 0f..1f, { "${(it * 100).roundToInt()}%" }, {
                    value = it; syncHex(android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, value)))
                })
                OutlinedTextField(
                    value = hex,
                    onValueChange = { typed ->
                        hex = typed
                        Confetti.parseColor(typed)?.let { c ->
                            val h = FloatArray(3).also { android.graphics.Color.colorToHSV(c, it) }
                            hue = h[0]; sat = h[1]; value = h[2]
                        }
                    },
                    label = { Text("Hex") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirm = { TextButton(onClick = tapped(Haptic.CONFIRM) { onPick(color) }) { Text("Done") } },
        dismiss = {
            Row {
                if (canRemove) TextButton(onClick = tapped(Haptic.REJECT, onRemove)) { Text("Remove") }
                TextButton(onClick = tapped(onClick = onDismiss)) { Text("Cancel") }
            }
        },
    )
}
