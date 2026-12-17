package io.github.stephenjoy98.confettilab.data

import nl.dionsegijn.konfetti.core.PartySystem
import nl.dionsegijn.konfetti.core.models.CoreRectImpl
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/**
 * Runs confetti through Konfetti's own particle system, frame by frame, as the preview does. Catches settings that
 * make Konfetti misbehave (a burst shorter than its piece count used to make pieces forever).
 */
class PlayTest {
    private val preview = CoreRectImpl(0f, 0f, 1080f, 787f)

    // Konfetti drops pieces that leave the area, so counting needs an area nothing can leave.
    private val huge = CoreRectImpl(0f, 0f, 1e9f, 1e9f)

    /** Plays [c] until it has finished emitting; returns the most pieces seen at once. Fails past [limit]. */
    private fun play(c: Confetti, limit: Int = 20_000, rect: CoreRectImpl = preview): Int {
        val system = PartySystem(c.toParty(), 0L, 2.625f)
        var most = 0
        var t = 0L
        while (t < c.delayMs + c.emitMs + 100) {
            system.render(0.016f, rect)
            most = maxOf(most, system.getActiveParticleAmount())
            assertTrue("${c.name}: $most pieces after $t ms", most <= limit)
            t += 16
        }
        return most
    }

    @Test
    fun everyPresetPlays() {
        for (design in Presets.all) for (c in design.confettis) play(c)
    }

    @Test
    fun burstsMakeAboutTheirPieceCountAtAnyDuration() {
        // Long-lived pieces so none expire while counting.
        for (amount in listOf(1, 7, 60, 80, 100, 333, 500)) for (ms in listOf(0, 1, 50, 100, 150, 999, 6000)) {
            val c = Confetti("b$amount/$ms", amount = amount, durationMs = ms, timeToLiveMs = 60_000, mode = EmitMode.BURST)
            val made = play(c, rect = huge)
            // Konfetti checks the time after each frame, so it may add up to one frame's worth (16 ms) of pieces.
            val oneFrame = amount * 16.0 / c.emitMs
            assertTrue("$amount pieces in $ms ms made $made", abs(made - amount) <= maxOf(2.0, amount / 20.0, oneFrame + 1))
        }
    }

    @Test
    fun streamsAtTheirLimitsPlay() {
        for (amount in listOf(1, 500)) for (ms in listOf(0, 6000)) {
            play(Confetti("s", mode = EmitMode.STREAM, amount = amount, durationMs = ms, timeToLiveMs = 300))
        }
    }
}
