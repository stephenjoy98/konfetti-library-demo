package io.github.stephenjoy98.confettilab.data

/**
 * Designs to start from (the editor's Presets dropdown). Each is a set of confettis that play together; pick one,
 * then change anything.
 */
object Presets {
    val all: List<Design> = listOf(
        Design(
            "Explosion",
            listOf(Confetti("Explosion", x = 0.5f, y = 0.3f, spread = 360, speed = 0f, maxSpeed = 30f, amount = 100, durationMs = 100)),
        ),
        Design(
            "Corner bursts",
            listOf(
                Confetti("Left corner", x = 0f, y = 0.15f, angle = 315, spread = 45, speed = 30f, maxSpeed = 50f, amount = 80, durationMs = 150),
                Confetti("Right corner", x = 1f, y = 0.15f, angle = 225, spread = 45, speed = 30f, maxSpeed = 50f, amount = 80, durationMs = 150),
                Confetti(
                    "Shower", origin = Origin.LINE, x = 0f, y = 0f, x2 = 1f, y2 = 0f, angle = 90, spread = 90, speed = 0f, maxSpeed = 15f,
                    mode = EmitMode.STREAM, amount = 120, durationMs = 1200, timeToLiveMs = 3000,
                ),
            ),
        ),
        Design(
            "Parade",
            listOf(
                Confetti("Left", x = 0f, y = 0.5f, angle = 330, spread = 45, speed = 10f, maxSpeed = 30f, mode = EmitMode.STREAM, amount = 30, durationMs = 5000),
                Confetti("Right", x = 1f, y = 0.5f, angle = 210, spread = 45, speed = 10f, maxSpeed = 30f, mode = EmitMode.STREAM, amount = 30, durationMs = 5000),
            ),
        ),
        Design(
            "Rain",
            listOf(
                Confetti(
                    "Rain", origin = Origin.LINE, x = 0f, y = 0f, x2 = 1f, y2 = 0f, angle = 90, spread = 0, speed = 15f, maxSpeed = 30f,
                    damping = 0.9f, mode = EmitMode.STREAM, amount = 100, durationMs = 5000, timeToLiveMs = 3000,
                    shapes = setOf(PieceShape.RECTANGLE), stripRatio = 0.2f, colors = Palettes.OCEAN,
                ),
            ),
        ),
        Design(
            "Fountain",
            listOf(
                Confetti("Fountain", x = 0.5f, y = 1f, angle = 270, spread = 30, speed = 40f, maxSpeed = 60f, damping = 0.92f,
                    mode = EmitMode.STREAM, amount = 80, durationMs = 2000, timeToLiveMs = 3000, colors = Palettes.RAINBOW),
            ),
        ),
        Design(
            "Fireworks",
            listOf(
                Confetti("Left shell", x = 0.25f, y = 0.3f, spread = 360, speed = 20f, maxSpeed = 30f, amount = 60, durationMs = 50,
                    shapes = setOf(PieceShape.CIRCLE), sizeMin = 4, sizeMax = 8, colors = Palettes.GOLD),
                Confetti("Middle shell", x = 0.5f, y = 0.2f, spread = 360, speed = 20f, maxSpeed = 35f, amount = 80, durationMs = 50,
                    delayMs = 400, shapes = setOf(PieceShape.CIRCLE), sizeMin = 4, sizeMax = 8, colors = Palettes.RAINBOW),
                Confetti("Right shell", x = 0.75f, y = 0.3f, spread = 360, speed = 20f, maxSpeed = 30f, amount = 60, durationMs = 50,
                    delayMs = 800, shapes = setOf(PieceShape.CIRCLE), sizeMin = 4, sizeMax = 8, colors = Palettes.PASTEL),
            ),
        ),
        Design(
            "Snow",
            listOf(
                Confetti(
                    "Snow", origin = Origin.LINE, x = 0f, y = 0f, x2 = 1f, y2 = 0f, angle = 90, spread = 40, speed = 0f, maxSpeed = 4f,
                    damping = 0.98f, mode = EmitMode.STREAM, amount = 40, durationMs = 6000, timeToLiveMs = 6000,
                    shapes = setOf(PieceShape.CIRCLE), sizeMin = 4, sizeMax = 10, mass = 2f, colors = Palettes.MONO, spin = false,
                ),
            ),
        ),
        // The look of confettijs.org: thin strips bursting all round from wherever you tap.
        Design(
            "Sprinkles",
            listOf(
                Confetti(
                    "Sprinkles", x = 0.5f, y = 0.5f, spread = 360, speed = 5f, maxSpeed = 35f, damping = 0.88f, amount = 150,
                    durationMs = 100, timeToLiveMs = 4000, shapes = setOf(PieceShape.RECTANGLE), stripRatio = 0.25f,
                    sizeMin = 6, sizeMax = 12, colors = Palettes.RAINBOW,
                ),
            ),
        ),
    )
}
