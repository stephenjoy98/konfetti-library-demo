package io.github.stephenjoy98.confettilab.data

import nl.dionsegijn.konfetti.core.Party
import nl.dionsegijn.konfetti.core.Position
import nl.dionsegijn.konfetti.core.Rotation
import nl.dionsegijn.konfetti.core.emitter.Emitter
import nl.dionsegijn.konfetti.core.models.Shape
import nl.dionsegijn.konfetti.core.models.Size
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToInt
import java.util.concurrent.TimeUnit

/** Where a confetti starts: one point, or anywhere along a line between two points. */
enum class Origin(val label: String) { POINT("Point"), LINE("Line") }

/** How a confetti emits: everything at once ([amount] pieces in all) or a stream ([amount] pieces a second). */
enum class EmitMode(val label: String) { BURST("Burst"), STREAM("Stream") }

/** The piece shapes Konfetti draws. */
enum class PieceShape(val label: String) { SQUARE("Squares"), CIRCLE("Circles"), RECTANGLE("Strips") }

/**
 * One confetti: everything a Konfetti [Party] takes, as plain numbers the editor's controls can change. A design
 * holds several, and they all play together (like confetti.js's instances), so a design can mix, say, two corner
 * bursts with a gentle shower. Positions are fractions of the screen (0 to 1); angles follow Konfetti: 0 is right,
 * 90 down, 180 left, 270 up.
 */
data class Confetti(
    val name: String = "Confetti",
    val origin: Origin = Origin.POINT,
    val x: Float = 0.5f,
    val y: Float = 0.3f,
    val x2: Float = 1f,
    val y2: Float = 0f,
    val angle: Int = 270,
    val spread: Int = 360,
    val speed: Float = 0f,
    val maxSpeed: Float = 30f,
    val damping: Float = 0.9f,
    val mode: EmitMode = EmitMode.BURST,
    val amount: Int = 100,
    val durationMs: Int = 100,
    val delayMs: Int = 0,
    val timeToLiveMs: Int = 2000,
    val fadeOut: Boolean = true,
    val shapes: Set<PieceShape> = setOf(PieceShape.SQUARE, PieceShape.CIRCLE),
    val stripRatio: Float = 0.4f,
    val sizeMin: Int = 8,
    val sizeMax: Int = 16,
    val mass: Float = 5f,
    val colors: List<Int> = Palettes.KONFETTI,
    val spin: Boolean = true,
    val spinSpeed: Float = 1f,
    val spinVariance: Float = 0.5f,
    val spin2D: Float = 1f,
    val spin3D: Float = 1.5f,
) {
    /** How long this confetti is on screen at most, so a round can be cleared once it's over. */
    val lifetimeMs: Long get() = delayMs.toLong() + durationMs + timeToLiveMs + 500

    /** The sizes Konfetti picks from: smallest, middle and largest. */
    private fun sizes(): List<Size> {
        val lo = minOf(sizeMin, sizeMax)
        val hi = maxOf(sizeMin, sizeMax)
        return listOf(lo, (lo + hi) / 2, hi).distinct().map { Size(it, mass) }
    }

    private fun pieceShapes(): List<Shape> = shapes.ifEmpty { setOf(PieceShape.SQUARE) }.map {
        when (it) {
            PieceShape.SQUARE -> Shape.Square
            PieceShape.CIRCLE -> Shape.Circle
            PieceShape.RECTANGLE -> Shape.Rectangle(stripRatio)
        }
    }

    /**
     * This confetti started from ([px], [py]) instead (relative 0–1), as confetti.js does with a click: a point moves
     * there, a line keeps its length and direction with its middle there.
     */
    fun movedTo(px: Float, py: Float): Confetti =
        if (origin == Origin.LINE) {
            val dx = px - (x + x2) / 2; val dy = py - (y + y2) / 2
            copy(x = x + dx, y = y + dy, x2 = x2 + dx, y2 = y2 + dy)
        } else copy(x = px, y = py)

    private val pieces: Int get() = amount.coerceAtLeast(1)
    private val askedMs: Long get() = durationMs.toLong().coerceAtLeast(1)

    /**
     * Konfetti's `max(n)` works out the gap between pieces as `duration / n` in whole milliseconds: a burst shorter
     * than its piece count gets a gap of 0 and Konfetti makes pieces forever (the app runs out of memory), and an
     * uneven pair makes too many. So a fast burst (20 or more pieces a second) is given as the same number of pieces
     * per second, and a slow one keeps `max(n)` with its time rounded up to a whole number of milliseconds per
     * piece (under 2% longer). Null means use `max(amount)` over [emitMs].
     */
    val burstRate: Int?
        get() = if (mode == EmitMode.STREAM || askedMs % pieces == 0L || pieces * 1000.0 / askedMs < 20) null
        else (pieces * 1000.0 / askedMs).roundToInt()

    /** How long the emitter runs, in milliseconds: as asked, or rounded up for a slow burst (see [burstRate]). */
    val emitMs: Long
        get() = if (mode == EmitMode.STREAM || burstRate != null) askedMs
        else (askedMs + pieces - 1) / pieces * pieces

    /** This confetti as the Konfetti [Party] the preview plays. */
    fun toParty(): Party {
        val start = Position.Relative(x.toDouble(), y.toDouble())
        val emitter = Emitter(emitMs, TimeUnit.MILLISECONDS)
        return Party(
            angle = angle,
            spread = spread,
            speed = minOf(speed, maxSpeed),
            maxSpeed = maxOf(speed, maxSpeed),
            damping = damping,
            size = sizes(),
            colors = colors.ifEmpty { Palettes.KONFETTI },
            shapes = pieceShapes(),
            timeToLive = timeToLiveMs.toLong(),
            fadeOutEnabled = fadeOut,
            position = if (origin == Origin.LINE) start.between(Position.Relative(x2.toDouble(), y2.toDouble())) else start,
            delay = delayMs,
            rotation = Rotation(spin, spinSpeed, spinVariance, spin2D, spin3D),
            emitter = when {
                mode == EmitMode.STREAM -> emitter.perSecond(pieces)
                burstRate == null -> emitter.max(pieces)
                else -> emitter.perSecond(burstRate!!)
            },
        )
    }

    fun toJson(): JSONObject = JSONObject().apply {
        put("name", name); put("origin", origin.name)
        put("x", x.toDouble()); put("y", y.toDouble()); put("x2", x2.toDouble()); put("y2", y2.toDouble())
        put("angle", angle); put("spread", spread)
        put("speed", speed.toDouble()); put("maxSpeed", maxSpeed.toDouble()); put("damping", damping.toDouble())
        put("mode", mode.name); put("amount", amount); put("durationMs", durationMs); put("delayMs", delayMs)
        put("timeToLiveMs", timeToLiveMs); put("fadeOut", fadeOut)
        put("shapes", JSONArray(shapes.map { it.name })); put("stripRatio", stripRatio.toDouble())
        put("sizeMin", sizeMin); put("sizeMax", sizeMax); put("mass", mass.toDouble())
        put("colors", JSONArray(colors.map { "#%06X".format(it and 0xFFFFFF) }))
        put("spin", spin); put("spinSpeed", spinSpeed.toDouble()); put("spinVariance", spinVariance.toDouble())
        put("spin2D", spin2D.toDouble()); put("spin3D", spin3D.toDouble())
    }

    companion object {
        /** Reads [toJson]'s output; anything missing or unreadable keeps its default. */
        fun fromJson(o: JSONObject): Confetti {
            val d = Confetti()
            fun f(key: String, def: Float) = o.optDouble(key, def.toDouble()).toFloat()
            return Confetti(
                name = o.optString("name", d.name),
                origin = enumOr(o.optString("origin"), d.origin),
                x = f("x", d.x), y = f("y", d.y), x2 = f("x2", d.x2), y2 = f("y2", d.y2),
                angle = o.optInt("angle", d.angle), spread = o.optInt("spread", d.spread),
                speed = f("speed", d.speed), maxSpeed = f("maxSpeed", d.maxSpeed), damping = f("damping", d.damping),
                mode = enumOr(o.optString("mode"), d.mode), amount = o.optInt("amount", d.amount),
                durationMs = o.optInt("durationMs", d.durationMs), delayMs = o.optInt("delayMs", d.delayMs),
                timeToLiveMs = o.optInt("timeToLiveMs", d.timeToLiveMs), fadeOut = o.optBoolean("fadeOut", d.fadeOut),
                shapes = o.optJSONArray("shapes")?.let { a ->
                    (0 until a.length()).mapNotNull { i -> PieceShape.entries.firstOrNull { it.name == a.optString(i) } }.toSet()
                } ?: d.shapes,
                stripRatio = f("stripRatio", d.stripRatio),
                sizeMin = o.optInt("sizeMin", d.sizeMin), sizeMax = o.optInt("sizeMax", d.sizeMax), mass = f("mass", d.mass),
                colors = o.optJSONArray("colors")?.let { a ->
                    (0 until a.length()).mapNotNull { i -> parseColor(a.optString(i)) }
                }?.ifEmpty { null } ?: d.colors,
                spin = o.optBoolean("spin", d.spin), spinSpeed = f("spinSpeed", d.spinSpeed),
                spinVariance = f("spinVariance", d.spinVariance), spin2D = f("spin2D", d.spin2D), spin3D = f("spin3D", d.spin3D),
            )
        }

        private inline fun <reified E : Enum<E>> enumOr(name: String?, fallback: E): E =
            enumValues<E>().firstOrNull { it.name == name } ?: fallback

        /** "#RRGGBB" to an opaque colour int, or null. */
        fun parseColor(s: String): Int? =
            s.removePrefix("#").takeIf { it.length == 6 }?.toLongOrNull(16)?.let { (0xFF000000 or it).toInt() }
    }
}

/** A named set of confettis that play together. */
data class Design(val name: String = "My confetti", val confettis: List<Confetti> = listOf(Confetti())) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("format", "confetti-lab/1")
        put("name", name)
        put("confettis", JSONArray(confettis.map { it.toJson() }))
    }

    companion object {
        fun fromJson(o: JSONObject): Design {
            val list = o.optJSONArray("confettis")
            return Design(
                name = o.optString("name", "Imported confetti"),
                confettis = list?.let { a -> (0 until a.length()).mapNotNull { a.optJSONObject(it)?.let(Confetti::fromJson) } }
                    ?.ifEmpty { null } ?: listOf(Confetti()),
            )
        }

        /** Reads a design from JSON text, or null if it isn't one. */
        fun parse(text: String): Design? = runCatching { fromJson(JSONObject(text.trim())) }.getOrNull()
    }
}

/** Ready-made colour sets for the palette dropdown. */
object Palettes {
    val KONFETTI = listOf(0xFFFCE18A, 0xFFFF726D, 0xFFF4306D, 0xFFB48DEF).map { it.toInt() }
    val RAINBOW = listOf(0xFFE53935, 0xFFFB8C00, 0xFFFDD835, 0xFF43A047, 0xFF1E88E5, 0xFF8E24AA).map { it.toInt() }
    val PASTEL = listOf(0xFFFFB3BA, 0xFFFFDFBA, 0xFFFFFFBA, 0xFFBAFFC9, 0xFFBAE1FF).map { it.toInt() }
    val GOLD = listOf(0xFFFFD700, 0xFFFFC107, 0xFFE6BE8A, 0xFFFFF4C2).map { it.toInt() }
    val OCEAN = listOf(0xFF006994, 0xFF00A6D6, 0xFF4DD0E1, 0xFFB2EBF2, 0xFFFFFFFF).map { it.toInt() }
    val FOREST = listOf(0xFF2E7D32, 0xFF66BB6A, 0xFFA5D6A7, 0xFF8D6E63).map { it.toInt() }
    val MONO = listOf(0xFFFFFFFF, 0xFFBDBDBD, 0xFF616161).map { it.toInt() }

    val all: List<Pair<String, List<Int>>> = listOf(
        "Konfetti" to KONFETTI, "Rainbow" to RAINBOW, "Pastel" to PASTEL, "Gold" to GOLD,
        "Ocean" to OCEAN, "Forest" to FOREST, "Black and white" to MONO,
    )
}
