package com.shardflight.mode.ember.rules

import com.shardflight.engine.EndlessGame
import com.shardflight.engine.GameEvent
import com.shardflight.engine.Obstacle
import com.shardflight.engine.Particle
import com.shardflight.engine.Pickup
import com.shardflight.engine.World

/** Ember Drift: each flap burns the spark smaller. Small sparks fit narrow cracks more easily, but can burn out. */
class EmberGame(seed: Long) : EndlessGame(seed) {
    override val modeId = ID
    override val gravity = 1250f
    override val baseSpeed = 145f
    override val baseSpacing = 230f

    /** Spark size, which is also its hitbox. */
    var size: Float = 14f
        private set

    override val radius: Float get() = size

    /** Far enough off screen that the ember in front of a new obstacle is also still hidden. */
    override val spawnX = World.WIDTH + 140f

    /** Stays climbable in the time between two obstacles, even at top speed. */
    override val jump: Float get() = 95f + 20f * difficulty

    /** Narrow cracks still leave room for a full-size spark to flap once inside. */
    override fun nextGap(): Float {
        nextIsCrack = random.nextFloat() < 0.2f + 0.35f * difficulty
        return if (nextIsCrack) {
            nextFloat(126f, 140f) * (1f - 0.26f * difficulty)
        } else {
            nextFloat(168f, 190f) * (1f - 0.24f * difficulty)
        }
    }

    private var nextIsCrack = false

    override fun logKind(o: Obstacle): String = if (isCrack(o)) "crack" else super.logKind(o)

    override fun logValues(next: Obstacle?): List<Pair<String, Any>> = listOf("fire" to fire)

    /** Narrow cracks are drawn with a glow. */
    fun isCrack(o: Obstacle): Boolean = o.mark == CRACK_MARK

    /** From 25 points some normal gaps swing up and down. Narrow cracks stay still: they have no room to spare. */
    override fun newObstacle(x: Float, centerY: Float, gap: Float): Obstacle = maybeMoving(
        x, centerY, gap,
        chance = if (nextIsCrack || difficulty < MOVING_FROM) 0f else 1.2f * difficulty - 0.2f,
        reach = 15f + 20f * difficulty,
        swing = 1.5f + 1.5f * difficulty,
    )

    private var previous: Obstacle? = null

    /** Puts one ember between every two obstacles, on the way from one gap to the next. */
    override fun onSpawned(o: Obstacle) {
        if (nextIsCrack) o.mark = CRACK_MARK
        val from = previous
        previous = o
        if (from == null) return
        val detour = 18f + 24f * difficulty
        val offset = MAX_EMBER_OFFSET - o.amplitude
        pickups += Pickup(
            x = (from.x + from.width + o.x) / 2f,
            y = ((from.baseY + o.baseY) / 2f + nextFloat(-detour, detour))
                .coerceIn(o.baseY - offset, o.baseY + offset),
        )
    }

    override fun onFlap() {
        size -= FLAP_COST
        vy = FLAP_VELOCITY
        repeat(8) {
            particles += Particle(x, y + size * 0.6f, nextFloat(-60f, 60f), nextFloat(40f, 160f), 0.5f, KIND_FLAP)
        }
    }

    override fun updateMode(scaledDt: Float, realDt: Float) {
        size -= (0.2f + 0.9f * difficulty) * scaledDt
        for (p in pickups) {
            if (p.taken) continue
            val dx = p.x - x
            val dy = p.y - y
            val reach = maxOf(
                maxOf(size + PICKUP_REACH, MIN_PICKUP_REACH) - PICKUP_REACH_LOSS * difficulty,
                size + EMBER_RADIUS,
            )
            if (dx * dx + dy * dy < reach * reach) {
                p.taken = true
                size = minOf(MAX_SIZE, size + 5.0f - 0.8f * difficulty)
                emit(GameEvent.Pickup)
            }
        }
        if (random.nextFloat() < 0.7f) {
            particles += Particle(x + nextFloat(-size * 0.4f, size * 0.4f), y, nextFloat(-110f, -70f), nextFloat(-60f, -20f), 0.6f, KIND_TRAIL)
        }
        if (size < MIN_SIZE) finish(false, "Your spark burned out")
    }

    override fun onHit(o: Obstacle): Boolean {
        finish(false, "You hit the rock")
        return true
    }

    /** 0 to 1 for the fire gauge. */
    val fire: Float get() = ((size - MIN_SIZE) / (MAX_SIZE - MIN_SIZE)).coerceIn(0f, 1f)

    companion object {
        const val ID = "ember"

        /** Difficulty where gaps start to move: 25 points. */
        const val MOVING_FROM = 0.5f
        const val MIN_SIZE = 4.2f
        const val MAX_SIZE = 18f

        private const val CRACK_MARK = 1f
        const val FLAP_COST = 0.7f

        /** The same at every size, so a small spark never jumps higher than expected. */
        const val FLAP_VELOCITY = -330f
        const val PICKUP_REACH = 7f

        /** Keeps embers easy to touch for a tiny spark, so it can always recover. */
        const val MIN_PICKUP_REACH = 23f

        /** Catching an ember takes more precise flying at higher stages. */
        const val PICKUP_REACH_LOSS = 6f

        /** Size of the ember's bright core. Touching it always counts as a catch. */
        const val EMBER_RADIUS = 4f

        /** An ember is never higher or lower than this from the gap behind it. */
        const val MAX_EMBER_OFFSET = 50f
        const val KIND_FLAP = 1
        const val KIND_TRAIL = 2
    }
}
