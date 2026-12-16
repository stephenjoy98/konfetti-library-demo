package io.github.stephenjoy98.confettilab.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DesignTest {
    @Test fun everyPresetSurvivesJson() {
        Presets.all.forEach { design ->
            assertEquals(design, Design.parse(Export.json(design)))
        }
    }

    @Test fun missingFieldsKeepDefaults() {
        val d = Design.parse("""{"name":"Tiny","confettis":[{"angle":90}]}""")!!
        assertEquals("Tiny", d.name)
        assertEquals(90, d.confettis.single().angle)
        assertEquals(Confetti().spread, d.confettis.single().spread)
    }

    @Test fun notADesign() {
        assertNull(Design.parse("hello"))
    }

    @Test fun colorsRoundTripAsHex() {
        assertEquals(0xFFFF726D.toInt(), Confetti.parseColor("#FF726D"))
        assertNull(Confetti.parseColor("#12"))
    }

    @Test fun kotlinExportHasEveryConfetti() {
        val design = Presets.all.first { it.name == "Corner bursts" }
        val code = Export.kotlin(design)
        assertTrue(code.contains("fun cornerBurstsConfetti(): List<Party>"))
        assertEquals(design.confettis.size, Regex("""\n    Party\(""").findAll(code).count())
        assertTrue(code.contains(".between(Position.Relative(1.00, 0.00))"))
        assertTrue(code.contains("Emitter(duration = 1200, TimeUnit.MILLISECONDS).perSecond(120)"))
    }

    @Test fun names() {
        assertEquals("myConfetti", Export.functionName(Design("My confetti")))
        assertEquals("my2026Confetti", Export.functionName(Design("2026")))
        assertEquals("corner-bursts", Export.fileName(Design("Corner bursts!")))
    }

    @Test
    fun movedToPutsTheStartWhereYouTapped() {
        val point = Confetti("p", x = 0.1f, y = 0.2f).movedTo(0.7f, 0.4f)
        assertEquals(0.7f, point.x, 1e-6f); assertEquals(0.4f, point.y, 1e-6f)
        val line = Confetti("l", origin = Origin.LINE, x = 0f, y = 0f, x2 = 1f, y2 = 0f).movedTo(0.5f, 0.6f)
        assertEquals(0f, line.x, 1e-6f); assertEquals(1f, line.x2, 1e-6f)
        assertEquals(0.6f, line.y, 1e-6f); assertEquals(0.6f, line.y2, 1e-6f)
    }
}
