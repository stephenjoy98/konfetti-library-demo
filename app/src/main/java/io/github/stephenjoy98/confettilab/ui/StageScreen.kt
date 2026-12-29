package io.github.stephenjoy98.confettilab.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.stephenjoy98.common.haptics.Haptic
import io.github.stephenjoy98.common.haptics.rememberHaptic
import io.github.stephenjoy98.common.haptics.tapped
import io.github.stephenjoy98.confettilab.R
import io.github.stephenjoy98.confettilab.data.Designs
import io.github.stephenjoy98.common.ui.MaterialIcon
import io.github.stephenjoy98.common.ui.TipIconButton

/**
 * The design full screen, like confettijs.org: tap anywhere and the confetti bursts from there, on top of whatever
 * is still falling. Fire all plays the design from its own starting spots.
 */
@Composable
fun StageScreen(onBack: () -> Unit) {
    val design by Designs.current.collectAsStateWithLifecycle()
    val rounds = rememberRounds()
    val haptic = rememberHaptic()

    LaunchedEffect(Unit) { rounds.fire(design.confettis) }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        Column(
            Modifier.align(Alignment.Center).padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(design.name.ifBlank { "Your design" }, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
            Text(
                "Tap anywhere. Every tap adds more confetti on top.",
                style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        // Drawn over the text so the confetti falls in front of it, and catches every tap outside the buttons.
        ConfettiPreview(
            rounds, null, MaterialTheme.colorScheme.outline, Modifier.fillMaxSize(),
            onTap = { x, y -> haptic(Haptic.BURST); rounds.fireAt(design.confettis, x, y) },
        )
        TipIconButton(
            R.drawable.ic_fullscreen_exit, "Leave full screen", tapped { onBack() },
            Modifier.align(Alignment.TopStart).statusBarsPadding().padding(8.dp),
        )
        Row(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        ) {
            Button(onClick = { haptic(Haptic.BURST); rounds.fire(design.confettis) }) {
                MaterialIcon(R.drawable.ic_celebration, null, Modifier.size(18.dp))
                Text("Fire all", Modifier.padding(start = 8.dp))
            }
            FilledTonalButton(onClick = tapped { rounds.clear() }) { Text("Clear") }
        }
    }
}
