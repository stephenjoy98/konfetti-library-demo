package io.github.stephenjoy98.confettilab.data

import java.util.Locale

/**
 * A design as text to take elsewhere: Kotlin code for an app using Konfetti (paste it, then hand the list to
 * `KonfettiView(parties = …)`), or JSON that Confetti Lab imports again.
 */
object Export {
    fun json(design: Design): String = design.toJson().toString(2)

    fun kotlin(design: Design): String = buildString {
        appendLine("// ${design.name}: made with Confetti Lab. Needs nl.dionsegijn:konfetti-compose (or konfetti-xml) 2.0.5.")
        appendLine("import nl.dionsegijn.konfetti.core.Party")
        appendLine("import nl.dionsegijn.konfetti.core.Position")
        appendLine("import nl.dionsegijn.konfetti.core.Rotation")
        appendLine("import nl.dionsegijn.konfetti.core.emitter.Emitter")
        appendLine("import nl.dionsegijn.konfetti.core.models.Shape")
        appendLine("import nl.dionsegijn.konfetti.core.models.Size")
        appendLine("import java.util.concurrent.TimeUnit")
        appendLine()
        appendLine("/** Every confetti plays together: KonfettiView(parties = ${functionName(design)}()). */")
        appendLine("fun ${functionName(design)}(): List<Party> = listOf(")
        design.confettis.forEach { appendLine(party(it).prependIndent("    ") + ",") }
        appendLine(")")
    }

    private fun party(c: Confetti): String = buildString {
        val lo = minOf(c.sizeMin, c.sizeMax)
        val hi = maxOf(c.sizeMin, c.sizeMax)
        val sizes = listOf(lo, (lo + hi) / 2, hi).distinct().joinToString { "Size($it, ${f(c.mass)})" }
        val shapes = c.shapes.ifEmpty { setOf(PieceShape.SQUARE) }.joinToString {
            when (it) {
                PieceShape.SQUARE -> "Shape.Square"
                PieceShape.CIRCLE -> "Shape.Circle"
                PieceShape.RECTANGLE -> "Shape.Rectangle(${f(c.stripRatio)})"
            }
        }
        val colors = c.colors.joinToString { "0x%08X".format(it) }
        val start = "Position.Relative(${d(c.x)}, ${d(c.y)})"
        val position = if (c.origin == Origin.LINE) "$start.between(Position.Relative(${d(c.x2)}, ${d(c.y2)}))" else start
        val emitter = "Emitter(duration = ${c.emitMs}, TimeUnit.MILLISECONDS)" + when {
            c.mode == EmitMode.STREAM -> ".perSecond(${c.amount.coerceAtLeast(1)})"
            c.burstRate == null -> ".max(${c.amount.coerceAtLeast(1)})"
            // max(n) would divide in whole milliseconds and make too many (or endless) pieces: see Confetti.burstRate.
            else -> ".perSecond(${c.burstRate})"
        }
        appendLine("// ${c.name}")
        appendLine("Party(")
        appendLine("    angle = ${c.angle},")
        appendLine("    spread = ${c.spread},")
        appendLine("    speed = ${f(minOf(c.speed, c.maxSpeed))},")
        appendLine("    maxSpeed = ${f(maxOf(c.speed, c.maxSpeed))},")
        appendLine("    damping = ${f(c.damping)},")
        appendLine("    size = listOf($sizes),")
        appendLine("    colors = listOf($colors),")
        appendLine("    shapes = listOf($shapes),")
        appendLine("    timeToLive = ${c.timeToLiveMs}L,")
        appendLine("    fadeOutEnabled = ${c.fadeOut},")
        appendLine("    position = $position,")
        appendLine("    delay = ${c.delayMs},")
        appendLine("    rotation = Rotation(${c.spin}, ${f(c.spinSpeed)}, ${f(c.spinVariance)}, ${f(c.spin2D)}, ${f(c.spin3D)}),")
        appendLine("    emitter = $emitter,")
        append(")")
    }

    /** "Corner bursts" to `cornerBurstsConfetti`. */
    fun functionName(design: Design): String {
        val words = design.name.split(Regex("[^A-Za-z0-9]+")).filter { it.isNotEmpty() }
        val camel = words.mapIndexed { i, w -> if (i == 0) w.lowercase(Locale.ROOT) else w.lowercase(Locale.ROOT).replaceFirstChar { it.titlecase(Locale.ROOT) } }
            .joinToString("")
        val base = if (camel.isEmpty() || camel[0].isDigit()) "my$camel" else camel
        return if (base.endsWith("confetti", ignoreCase = true)) base else base + "Confetti"
    }

    /** A file name for the design, e.g. "corner-bursts". */
    fun fileName(design: Design): String =
        design.name.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]+"), "-").trim('-').ifEmpty { "confetti" }

    private fun f(v: Float): String = String.format(Locale.ROOT, "%.2ff", v).replace(".00f", "f")
    private fun d(v: Float): String = String.format(Locale.ROOT, "%.2f", v)
}
