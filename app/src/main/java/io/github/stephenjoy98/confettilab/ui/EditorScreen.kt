package io.github.stephenjoy98.confettilab.ui

import io.github.stephenjoy98.common.ui.fieldColor
import io.github.stephenjoy98.common.ui.AppTextField
import io.github.stephenjoy98.common.ui.LocalDockInset
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.stephenjoy98.common.haptics.Haptic
import io.github.stephenjoy98.common.theme.effectsSpring
import io.github.stephenjoy98.common.haptics.Haptics
import io.github.stephenjoy98.common.haptics.rememberHaptic
import io.github.stephenjoy98.common.haptics.tapped
import io.github.stephenjoy98.common.ui.ConnectedButtonGroup
import io.github.stephenjoy98.confettilab.R
import io.github.stephenjoy98.confettilab.data.Confetti
import io.github.stephenjoy98.confettilab.data.Design
import io.github.stephenjoy98.confettilab.data.Designs
import io.github.stephenjoy98.confettilab.data.EmitMode
import io.github.stephenjoy98.confettilab.data.Origin
import io.github.stephenjoy98.confettilab.data.Palettes
import io.github.stephenjoy98.confettilab.data.PieceShape
import io.github.stephenjoy98.confettilab.data.Presets
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import io.github.stephenjoy98.common.ui.MaterialIcon
import io.github.stephenjoy98.common.ui.TipIconButton

/** Where a confetti starts, for the Start dropdown (Custom keeps whatever the sliders say). */
private enum class StartSpot(val label: String, val apply: (Confetti) -> Confetti) {
    TOP("Top centre", { it.copy(origin = Origin.POINT, x = 0.5f, y = 0f) }),
    CENTRE("Centre", { it.copy(origin = Origin.POINT, x = 0.5f, y = 0.4f) }),
    BOTTOM("Bottom centre", { it.copy(origin = Origin.POINT, x = 0.5f, y = 1f) }),
    LEFT("Left edge", { it.copy(origin = Origin.POINT, x = 0f, y = 0.4f) }),
    RIGHT("Right edge", { it.copy(origin = Origin.POINT, x = 1f, y = 0.4f) }),
    TOP_LEFT("Top-left corner", { it.copy(origin = Origin.POINT, x = 0f, y = 0f) }),
    TOP_RIGHT("Top-right corner", { it.copy(origin = Origin.POINT, x = 1f, y = 0f) }),
    TOP_EDGE("All along the top", { it.copy(origin = Origin.LINE, x = 0f, y = 0f, x2 = 1f, y2 = 0f) }),
    BOTTOM_EDGE("All along the bottom", { it.copy(origin = Origin.LINE, x = 0f, y = 1f, x2 = 1f, y2 = 1f) }),
}

/**
 * The editor (home page): the preview at the top, where every confetti of the design plays together and each Fire
 * adds a round on top of the last, and below it every setting of the chosen confetti as dropdowns, sliders and
 * dials. Changes are saved as you go; with Live on, the preview fires a moment after you stop changing something.
 */
@Composable
fun EditorScreen(open: (Page) -> Unit) {
    val design by Designs.current.collectAsStateWithLifecycle()
    var selected by rememberSaveable { mutableIntStateOf(0) }
    val index = selected.coerceIn(0, design.confettis.lastIndex)
    val confetti = design.confettis[index]
    val rounds = rememberRounds()
    var live by rememberSaveable { mutableStateOf(true) }
    var tappedPreview by rememberSaveable { mutableStateOf(false) }
    var exporting by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var editingColor by remember { mutableStateOf<Int?>(null) }
    val haptic = rememberHaptic()

    fun update(d: Design) = Designs.setCurrent(d)
    fun change(c: Confetti) = update(design.copy(confettis = design.confettis.toMutableList().also { it[index] = c }))

    // Live: fire once you've stopped changing things for a moment (not on every step of a slider).
    LaunchedEffect(design, live) {
        if (!live) return@LaunchedEffect
        delay(450)
        rounds.fire(design.confettis)
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(start = 20.dp, end = 4.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Confetti Lab", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
            TipIconButton(R.drawable.ic_inventory_2, "Saved designs", tapped { open(Page.Saved) })
            TipIconButton(R.drawable.ic_ios_share, "Export", tapped { exporting = true })
        }

        // The stage: a fixed preview above the scrolling controls.
        Box(
            Modifier.fillMaxWidth().height(300.dp).padding(horizontal = 16.dp, vertical = 8.dp)
                .clip(RoundedCornerShape(28.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow)
                .semantics { contentDescription = "Preview" },
        ) {
            ConfettiPreview(
                rounds, confetti, MaterialTheme.colorScheme.outline, Modifier.fillMaxSize(),
                onTap = { x, y -> haptic(Haptic.BURST); tappedPreview = true; rounds.fireAt(design.confettis, x, y) },
            )
            // A hint until the first tap, centred so it doesn't sit on a start marker in a corner.
            androidx.compose.animation.AnimatedVisibility(
                !tappedPreview, Modifier.align(Alignment.TopCenter).padding(top = 14.dp),
                enter = fadeIn(effectsSpring()), exit = fadeOut(effectsSpring()),
            ) {
                Text(
                    "Tap anywhere to fire from there",
                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TipIconButton(
                R.drawable.ic_fullscreen, "Full screen", tapped { open(Page.Stage) },
                Modifier.align(Alignment.TopEnd).padding(4.dp),
            )
            Row(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(onClick = { haptic(Haptic.BURST); rounds.fire(design.confettis) }) {
                    MaterialIcon(R.drawable.ic_celebration, null, Modifier.size(18.dp))
                    Text("Fire all", Modifier.padding(start = 8.dp))
                }
                FilledTonalButton(onClick = tapped { rounds.fire(listOf(confetti)) }) { Text("Just this one") }
                Spacer(Modifier.weight(1f))
                FilterChip(
                    selected = live, onClick = { haptic(if (live) Haptic.OFF else Haptic.ON); live = !live },
                    label = { Text("Live") },
                )
            }
        }

        LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
            item {
                ControlGroup("Design") {
                    tile {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Dropdown(
                                "Start from a preset", Presets.all, null, { "${it.name} · ${it.confettis.size} confetti" + if (it.confettis.size == 1) "" else "s" },
                                onPick = { selected = 0; update(it) }, placeholder = "Choose…",
                            )
                            AppTextField(
                                value = design.name, onValueChange = { update(design.copy(name = it)) },
                                label = "Name", container = fieldColor(onCard = true),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilledTonalButton(onClick = tapped { saving = true }) {
                                    MaterialIcon(R.drawable.ic_inventory_2, null, Modifier.size(18.dp))
                                    Text("Save", Modifier.padding(start = 8.dp))
                                }
                                FilledTonalButton(onClick = tapped { exporting = true }) {
                                    MaterialIcon(R.drawable.ic_ios_share, null, Modifier.size(18.dp))
                                    Text("Export", Modifier.padding(start = 8.dp))
                                }
                            }
                        }
                    }
                }
            }
            item {
                ControlGroup("Confettis in this design") {
                    tile {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                "They all play together. Pick one to change it.",
                                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                design.confettis.forEachIndexed { i, c ->
                                    FilterChip(
                                        selected = i == index, onClick = { haptic(Haptic.SELECT); selected = i },
                                        label = { Text(c.name) },
                                        leadingIcon = { Box(Modifier.size(12.dp).clip(CircleShape).background(Color(c.colors.firstOrNull() ?: 0xFFFFFFFF.toInt()))) },
                                    )
                                }
                            }
                            // Add sits with the other actions so it's on screen however many chips there are.
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(onClick = tapped {
                                    update(design.copy(confettis = design.confettis + Confetti(name = "Confetti ${design.confettis.size + 1}")))
                                    selected = design.confettis.size
                                }) {
                                    MaterialIcon(R.drawable.ic_add, null, Modifier.size(18.dp))
                                    Text("Add", Modifier.padding(start = 6.dp))
                                }
                                TextButton(onClick = tapped {
                                    update(design.copy(confettis = design.confettis.toMutableList().also { it.add(index + 1, confetti.copy(name = confetti.name + " copy")) }))
                                    selected = index + 1
                                }) { Text("Duplicate") }
                                TextButton(
                                    enabled = design.confettis.size > 1,
                                    onClick = {
                                        haptic(Haptic.REJECT)
                                        update(design.copy(confettis = design.confettis.filterIndexed { i, _ -> i != index }))
                                        selected = (index - 1).coerceAtLeast(0)
                                    },
                                ) { Text("Remove") }
                            }
                        }
                    }
                    tile {
                        AppTextField(
                            value = confetti.name, onValueChange = { change(confetti.copy(name = it)) },
                            label = "This confetti's name", container = fieldColor(onCard = true),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
            item { StartGroup(confetti, ::change) }
            item { DirectionGroup(confetti, ::change) }
            item { AmountGroup(confetti, ::change) }
            item { LookGroup(confetti, ::change) }
            item { ColourGroup(confetti, ::change, onEdit = { editingColor = it }) }
            item { SpinGroup(confetti, ::change) }
            item { Spacer(Modifier.height(32.dp + LocalDockInset.current)) } // clear of the dock (app-common)
        }
    }

    if (exporting) ExportSheet(design) { exporting = false }
    if (saving) SaveDialog(design.name, onDismiss = { saving = false }) { name ->
        val named = design.copy(name = name)
        update(named)
        Designs.save(named)
        Haptics.play(Haptic.CONFIRM)
        saving = false
    }
    editingColor?.let { i ->
        ColorDialog(
            start = confetti.colors.getOrNull(i) ?: 0xFFFFFFFF.toInt(),
            canRemove = confetti.colors.size > 1 && i < confetti.colors.size,
            onDismiss = { editingColor = null },
            onRemove = { change(confetti.copy(colors = confetti.colors.filterIndexed { j, _ -> j != i })); editingColor = null },
        ) { color ->
            val colors = confetti.colors.toMutableList()
            if (i < colors.size) colors[i] = color else colors += color
            change(confetti.copy(colors = colors))
            editingColor = null
        }
    }
}

private fun pct(v: Float) = "${(v * 100).roundToInt()}%"
private fun ms(v: Float) = if (v >= 1000) "%.1f s".format(v / 1000) else "${v.roundToInt()} ms"

@Composable
private fun StartGroup(c: Confetti, change: (Confetti) -> Unit) {
    ControlGroup("Where it starts") {
        tile {
            Dropdown("Start", StartSpot.entries, null, { it.label }, onPick = { change(it.apply(c)) }, placeholder = "Custom (set below)")
        }
        tile {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ConnectedButtonGroup(
                    labels = Origin.entries.map { it.label }, selected = Origin.entries.indexOf(c.origin),
                    onSelect = { change(c.copy(origin = Origin.entries[it])) }, modifier = Modifier.fillMaxWidth(),
                )
                LabeledSlider(if (c.origin == Origin.LINE) "From, across" else "Across", c.x, 0f..1f, ::pct, { change(c.copy(x = it)) })
                LabeledSlider(if (c.origin == Origin.LINE) "From, down" else "Down", c.y, 0f..1f, ::pct, { change(c.copy(y = it)) })
                if (c.origin == Origin.LINE) {
                    LabeledSlider("To, across", c.x2, 0f..1f, ::pct, { change(c.copy(x2 = it)) })
                    LabeledSlider("To, down", c.y2, 0f..1f, ::pct, { change(c.copy(y2 = it)) })
                }
            }
        }
    }
}

@Composable
private fun DirectionGroup(c: Confetti, change: (Confetti) -> Unit) {
    ControlGroup("Direction and speed") {
        tile {
            DialRow {
                AngleDial("Direction", c.angle, { change(c.copy(angle = it)) }, arc = c.spread)
                AmountDial("Spread", c.spread, 360, { change(c.copy(spread = it)) })
            }
        }
        tile {
            Column {
                LabeledRange("Speed", minOf(c.speed, c.maxSpeed), maxOf(c.speed, c.maxSpeed), 0f..100f, { "${it.roundToInt()}" }) { lo, hi ->
                    change(c.copy(speed = lo, maxSpeed = hi))
                }
                LabeledSlider("Slowing down", c.damping, 0.8f..1f, { "%.2f".format(it) }, { change(c.copy(damping = it)) })
                Text(
                    "Lower slows the pieces sooner; 1 keeps them flying.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun AmountGroup(c: Confetti, change: (Confetti) -> Unit) {
    ControlGroup("How many and how long") {
        tile {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ConnectedButtonGroup(
                    labels = EmitMode.entries.map { it.label }, selected = EmitMode.entries.indexOf(c.mode),
                    onSelect = { change(c.copy(mode = EmitMode.entries[it])) }, modifier = Modifier.fillMaxWidth(),
                )
                LabeledSlider(
                    if (c.mode == EmitMode.BURST) "Pieces" else "Pieces a second", c.amount.toFloat(), 1f..500f,
                    { "${it.roundToInt()}" }, { change(c.copy(amount = it.roundToInt())) },
                )
                LabeledSlider("Emitting for", c.durationMs.toFloat(), 0f..6000f, ::ms, { change(c.copy(durationMs = (it / 50).roundToInt() * 50)) })
                LabeledSlider("Wait before starting", c.delayMs.toFloat(), 0f..3000f, ::ms, { change(c.copy(delayMs = (it / 50).roundToInt() * 50)) })
            }
        }
        tile {
            Column {
                LabeledSlider("Each piece lasts", c.timeToLiveMs.toFloat(), 300f..8000f, ::ms, { change(c.copy(timeToLiveMs = (it / 100).roundToInt() * 100)) })
                SwitchLine("Fade out", c.fadeOut, { change(c.copy(fadeOut = it)) }, "Pieces fade instead of vanishing")
            }
        }
    }
}

@Composable
private fun LookGroup(c: Confetti, change: (Confetti) -> Unit) {
    val haptic = rememberHaptic()
    ControlGroup("Pieces") {
        tile {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Shapes", style = MaterialTheme.typography.bodyLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PieceShape.entries.forEach { s ->
                        val on = s in c.shapes
                        FilterChip(
                            selected = on,
                            onClick = {
                                haptic(if (on) Haptic.OFF else Haptic.ON)
                                // At least one shape stays picked.
                                val next = if (on) c.shapes - s else c.shapes + s
                                if (next.isNotEmpty()) change(c.copy(shapes = next))
                            },
                            label = { Text(s.label) },
                            leadingIcon = if (on) ({ MaterialIcon(R.drawable.ic_check, null, Modifier.size(18.dp)) }) else null,
                        )
                    }
                }
                if (PieceShape.RECTANGLE in c.shapes) {
                    LabeledSlider("Strip height", c.stripRatio, 0.1f..1f, ::pct, { change(c.copy(stripRatio = it)) })
                }
            }
        }
        tile {
            Column {
                LabeledRange("Size", c.sizeMin.toFloat(), c.sizeMax.toFloat(), 2f..40f, { "${it.roundToInt()} dp" }) { lo, hi ->
                    change(c.copy(sizeMin = lo.roundToInt(), sizeMax = hi.roundToInt()))
                }
                LabeledSlider("Weight", c.mass, 1f..10f, { "%.1f".format(it) }, { change(c.copy(mass = it)) })
                Text(
                    "Heavier pieces fall faster.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ColourGroup(c: Confetti, change: (Confetti) -> Unit, onEdit: (Int) -> Unit) {
    val haptic = rememberHaptic()
    ControlGroup("Colours") {
        tile {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Dropdown(
                    "Palette", Palettes.all, Palettes.all.firstOrNull { it.second == c.colors },
                    { it.first }, onPick = { change(c.copy(colors = it.second)) }, placeholder = "Your own",
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    c.colors.forEachIndexed { i, color ->
                        Box(
                            Modifier.size(40.dp).clip(CircleShape).background(Color(color))
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                                .clickable { haptic(Haptic.TAP); onEdit(i) }
                                .semantics { contentDescription = "Colour ${i + 1}, #%06X".format(color and 0xFFFFFF) },
                        )
                    }
                    if (c.colors.size < 12) {
                        Box(
                            Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer)
                                .clickable { haptic(Haptic.TAP); onEdit(c.colors.size) }
                                .semantics { contentDescription = "Add a colour" },
                            contentAlignment = Alignment.Center,
                        ) { MaterialIcon(R.drawable.ic_add, null) }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpinGroup(c: Confetti, change: (Confetti) -> Unit) {
    ControlGroup("Spin") {
        tile { SwitchLine("Spin", c.spin, { change(c.copy(spin = it)) }, "Pieces turn as they fall") }
        if (c.spin) tile {
            Column {
                LabeledSlider("Speed", c.spinSpeed, 0f..5f, { "%.1f".format(it) }, { change(c.copy(spinSpeed = it)) })
                LabeledSlider("Variety", c.spinVariance, 0f..1f, ::pct, { change(c.copy(spinVariance = it)) })
                LabeledSlider("Flat turn", c.spin2D, 0f..3f, { "%.1f×".format(it) }, { change(c.copy(spin2D = it)) })
                LabeledSlider("Flip", c.spin3D, 0f..3f, { "%.1f×".format(it) }, { change(c.copy(spin3D = it)) })
            }
        }
    }
}
