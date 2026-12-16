package io.github.stephenjoy98.confettilab.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import io.github.stephenjoy98.confettilab.data.Confetti
import io.github.stephenjoy98.confettilab.data.Origin
import kotlinx.coroutines.delay
import nl.dionsegijn.konfetti.compose.KonfettiView
import nl.dionsegijn.konfetti.core.Party

/** One press of Fire: the confettis it started and how long they last. */
class Round(val id: Long, val parties: List<Party>, val lifetimeMs: Long)

/**
 * The rounds on the preview. Firing adds a round on top of those still falling (confetti.js style): nothing is
 * restarted or cut short, and each round clears itself once its last piece is gone.
 */
class Rounds {
    val list = mutableStateListOf<Round>()
    private var next = 0L

    fun fire(confettis: List<Confetti>) {
        if (confettis.isEmpty()) return
        // Keep the preview light: at most a dozen rounds at once, the oldest go first.
        while (list.size >= 12) list.removeAt(0)
        list += Round(next++, confettis.map { it.toParty() }, confettis.maxOf { it.lifetimeMs })
    }

    fun clear() = list.clear()
    fun remove(round: Round) = list.remove(round)
}

/** The confetti, every round layered, plus a marker where the [selected] confetti starts. */
@Composable
fun ConfettiPreview(rounds: Rounds, selected: Confetti?, markerColor: Color, modifier: Modifier = Modifier) {
    Box(modifier) {
        if (selected != null) OriginMarker(selected, markerColor)
        rounds.list.forEach { round ->
            key(round.id) {
                KonfettiView(modifier = Modifier.fillMaxSize(), parties = round.parties)
                LaunchedEffect(round.id) {
                    delay(round.lifetimeMs)
                    rounds.remove(round)
                }
            }
        }
    }
}

/** A dot (or a dashed line) where the confetti starts, with a short arrow for its direction. */
@Composable
private fun OriginMarker(c: Confetti, color: Color) {
    Canvas(Modifier.fillMaxSize()) {
        val start = Offset(c.x * size.width, c.y * size.height)
        val dash = PathEffect.dashPathEffect(floatArrayOf(10.dp.toPx(), 8.dp.toPx()))
        val dot = 6.dp.toPx()
        if (c.origin == Origin.LINE) {
            val end = Offset(c.x2 * size.width, c.y2 * size.height)
            drawLine(color, start, end, strokeWidth = 3.dp.toPx(), pathEffect = dash, cap = StrokeCap.Round)
            drawCircle(color, dot, end)
        }
        drawCircle(color, dot, start)
        val rad = Math.toRadians(c.angle.toDouble())
        val len = 28.dp.toPx()
        val tip = Offset(start.x + (len * kotlin.math.cos(rad)).toFloat(), start.y + (len * kotlin.math.sin(rad)).toFloat())
        drawLine(color, start, tip, strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
    }
}

/** A remembered [Rounds]. */
@Composable
fun rememberRounds(): Rounds = remember { Rounds() }
