package com.shardflight.mode.tick.rules

import com.shardflight.engine.EndlessGame
import com.shardflight.engine.EndlessStages
import com.shardflight.engine.Obstacle
import com.shardflight.engine.RunState
import com.shardflight.engine.World

/** Tickwing: time only runs right after a flap. Between taps the world slows down and gates keep sliding. */
class TickGame(seed: Long) : EndlessGame(seed) {
    override val radius = 12f
    override val modeId = ID
    override val baseSpeed = 160f
    override val baseSpacing = 210f

    /** Current world speed, 1 right after a tap and slower after that. */
    var currentTimeScale: Float = 1f
        private set

    override fun timeScale(): Float {
        val since = time - lastTap
        currentTimeScale = when {
            state != RunState.Playing -> 1f
            since < 0.3f -> 1f
            else -> maxOf(0.35f + 0.1f * difficulty, 1f - (since - 0.3f) * 3.2f)
        }
        return currentTimeScale
    }

    override fun logValues(next: Obstacle?): List<Pair<String, Any>> = listOf("timeScale" to currentTimeScale)

    override fun nextGap(): Float = maxOf(118f, nextFloat(150f, 165f) * (1f - 0.22f * difficulty))

    /** Gates swing gently at first: about half size in Warm-up, three quarters in Breezy, then full size and growing. */
    private val swingSize: Float
        get() = when (EndlessStages.indexFor(score)) {
            0 -> 0.5f
            1 -> 0.75f
            else -> 1f + 0.3f * difficulty
        }

    override fun newObstacle(x: Float, centerY: Float, gap: Float): Obstacle = Obstacle(
        x = x,
        width = 58f,
        baseY = centerY,
        gap = gap,
        moves = true,
        amplitude = nextFloat(60f, 110f) * swingSize,
        phase = nextFloat(0f, 6.28f),
        swing = 2.4f + 1.2f * difficulty,
    )

    /** Uses the gate's own swing speed, so gates already on screen never jump when a new stage starts. */
    override fun centerOf(o: Obstacle): Float =
        super.centerOf(o).coerceIn(o.gap / 2f + 30f, World.FLOOR - o.gap / 2f - 20f)

    override fun onHit(o: Obstacle): Boolean {
        finish(false, "A gate caught you")
        return true
    }

    companion object {
        const val ID = "tick"
    }
}
