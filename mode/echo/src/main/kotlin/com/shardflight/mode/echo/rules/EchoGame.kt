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
    val fadeTime: Float get() = 1.4f - 0.6f * difficulty

    override fun nextGap(): Float = maxOf(122f, nextFloat(155f, 178f) * (1f - 0.22f * difficulty))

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

    fun ringRadius(start: Float): Float = (time - start) * RING_SPEED
    fun ringAlpha(start: Float): Float = (1f - (time - start) / RING_LIFE).coerceIn(0f, 1f)

    companion object {
        const val ID = "echo"
        const val RING_SPEED = 620f
        const val RING_LIFE = 1.2f
    }
}
