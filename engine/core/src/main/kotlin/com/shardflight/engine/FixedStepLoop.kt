package com.shardflight.engine

/** Turns variable frame times into fixed simulation steps so physics is the same on every device. */
class FixedStepLoop(private val game: FlightGame, private val step: Float = World.STEP) {
    private var accumulator = 0f

    fun advance(frameSeconds: Float) {
        accumulator += frameSeconds.coerceIn(0f, 0.05f)
        var steps = 0
        while (accumulator >= step && steps < 8) {
            game.step(step)
            accumulator -= step
            steps++
        }
        if (steps == 8) accumulator = 0f
    }
}
