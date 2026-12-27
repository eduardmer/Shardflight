package com.shardflight.mode.ember.rules

import com.shardflight.engine.EndlessGame
import com.shardflight.engine.GameEvent
import com.shardflight.engine.Obstacle
import com.shardflight.engine.Particle
import com.shardflight.engine.Pickup
import com.shardflight.engine.World
import kotlin.math.sqrt

/** Ember Drift: each flap burns the spark smaller. Small sparks float well and fit narrow cracks, but can burn out. */
class EmberGame(seed: Long) : EndlessGame(seed) {
    override val modeId = ID
    override val gravity = 1250f
    override val baseSpeed = 145f
    override val baseSpacing = 230f

    /** Spark size, which is also its hitbox. */
    var size: Float = 14f
        private set

    override val radius: Float get() = size

    override fun nextGap(): Float =
        if (random.nextFloat() < 0.4f + 0.3f * difficulty) {
            maxOf(66f, nextFloat(74f, 90f) * (1f - 0.12f * difficulty))
        } else {
            maxOf(130f, nextFloat(155f, 180f) * (1f - 0.15f * difficulty))
        }

    override fun onSpawned(o: Obstacle) {
        if (random.nextFloat() < 0.75f - 0.3f * difficulty) {
            pickups += Pickup(o.x + o.width + spacing / 2f - 29f, nextFloat(120f, World.FLOOR - 120f))
        }
    }

    override fun onFlap() {
        size -= 0.75f
        vy = maxOf(-560f, -330f * sqrt(14f / maxOf(size, 4f)))
        repeat(8) {
            particles += Particle(x, y + size * 0.6f, nextFloat(-60f, 60f), nextFloat(40f, 160f), 0.5f, KIND_FLAP)
        }
    }

    override fun updateMode(scaledDt: Float, realDt: Float) {
        size -= (0.18f + 0.27f * difficulty) * scaledDt
        for (p in pickups) {
            if (p.taken) continue
            val dx = p.x - x
            val dy = p.y - y
            val reach = size + 9f
            if (dx * dx + dy * dy < reach * reach) {
                p.taken = true
                size = minOf(MAX_SIZE, size + 4f)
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
        const val MIN_SIZE = 4.2f
        const val MAX_SIZE = 26f
        const val KIND_FLAP = 1
        const val KIND_TRAIL = 2
    }
}
