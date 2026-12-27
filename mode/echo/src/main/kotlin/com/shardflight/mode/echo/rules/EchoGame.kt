package com.shardflight.mode.echo.rules

import com.shardflight.engine.EndlessGame
import com.shardflight.engine.Obstacle
import kotlin.math.abs

/** Echo Moth: the cave is dark, and every flap sends a ring of light that shows the rock for a moment. */
class EchoGame(seed: Long) : EndlessGame(seed) {
    override val radius = 11f
    override val modeId = ID

    /** Start times of light rings still spreading. */
    val rings = ArrayList<Float>()

    /** How long rock stays visible after a ring reaches it. Shorter at higher stages. */
    val fadeTime: Float get() = 1.2f - 0.5f * difficulty

    override fun nextGap(): Float = maxOf(122f, nextFloat(155f, 178f) * (1f - 0.22f * difficulty))

    /** From 45 points some gaps swing slowly. Later and gentler than other modes, because the rock is dark between flaps. */
    override fun newObstacle(x: Float, centerY: Float, gap: Float): Obstacle = maybeMoving(
        x, centerY, gap,
        chance = if (difficulty < MOVING_FROM) 0f else 1.2f * difficulty - 0.6f,
        reach = 25f * difficulty,
        swing = 1.5f * difficulty,
    )

    override fun onFlap() {
        super.onFlap()
        rings += time
    }

    override fun updateMode(scaledDt: Float, realDt: Float) {
        rings.removeAll { time - it > RING_LIFE }
        for (start in rings) {
            val reach = (time - start) * RING_SPEED
            for (o in obstacles) {
                if (o.mark < start && o.x - x <= reach && o.x + o.width > x - reach) o.mark = time
            }
        }
    }

    override fun onHit(o: Obstacle): Boolean {
        finish(false, "Lost in the dark")
        return true
    }

    /** 0 to 1: how visible an obstacle is right now. */
    fun visibility(o: Obstacle): Float {
        val near = (1f - (abs(o.x + o.width / 2f - x) - 40f) / 60f).coerceIn(0f, 1f) * 0.4f
        val lit = (1f - (time - o.mark) / fadeTime).coerceIn(0f, 1f)
        return maxOf(0.05f, near, lit)
    }

    override fun logValues(next: Obstacle?): List<Pair<String, Any>> =
        if (next == null) emptyList() else listOf("light" to visibility(next))

    fun ringRadius(start: Float): Float = (time - start) * RING_SPEED
    fun ringAlpha(start: Float): Float = (1f - (time - start) / RING_LIFE).coerceIn(0f, 1f)

    companion object {
        const val ID = "echo"

        /** Difficulty where gaps start to move: 45 points. */
        const val MOVING_FROM = 0.75f
        const val RING_SPEED = 620f
        const val RING_LIFE = 1.2f
    }
}
