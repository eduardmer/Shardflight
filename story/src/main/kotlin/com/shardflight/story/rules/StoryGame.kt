package com.shardflight.story.rules

import com.shardflight.engine.FlightGame
import com.shardflight.engine.GameEvent
import com.shardflight.engine.Obstacle
import com.shardflight.engine.Pickup
import com.shardflight.engine.RunResult
import com.shardflight.engine.RunState
import com.shardflight.engine.World
import kotlin.math.sin

/** A hand-built story level with Sky Stars, a one-hit shield and a finish shard. */
class StoryGame(val spec: LevelSpec) : FlightGame(spec.seed) {
    override val radius = 14f
    override val modeId = "story"

    var shield: Int = 1
        private set
    var hits: Int = 0
        private set
    var collected: Int = 0
        private set
    val totalStars: Int
    var finishX: Float
        private set
    private var invulnerableUntil = -1f

    init {
        var center = World.HEIGHT * 0.45f
        for (i in 0 until spec.obstacles) {
            center = when (spec.pattern) {
                Pattern.Alternate -> if (i % 2 == 1) World.FLOOR - 250f else 240f
                Pattern.Wander -> (center + (random.nextFloat() - 0.5f) * 220f).coerceIn(200f, World.FLOOR - 210f)
            }
            val t = if (spec.obstacles > 1) i / (spec.obstacles - 1f) else 0f
            val moves = spec.movingEvery > 0 && i % spec.movingEvery == spec.movingEvery - 1
            obstacles += Obstacle(
                x = World.WIDTH + 90f + i * SPACING,
                width = 62f,
                baseY = center,
                gap = spec.gapStart + (spec.gapEnd - spec.gapStart) * t,
                moves = moves,
                amplitude = if (moves) spec.moveAmplitude else 0f,
                phase = random.nextFloat() * 6.28f,
            )
        }
        pickups += Pickup(World.WIDTH + 10f, obstacles.first().baseY * 0.5f + World.HEIGHT * 0.45f * 0.5f)
        for (i in 0 until obstacles.size - 1) {
            val a = obstacles[i]
            val b = obstacles[i + 1]
            pickups += Pickup((a.x + b.x) / 2f + a.width / 2f, (a.baseY + b.baseY) / 2f)
        }
        totalStars = pickups.size
        finishX = obstacles.last().x + 240f
    }

    /** 0 to 1 progress through the level. */
    val progress: Float get() = if (spec.obstacles == 0) 0f else score / spec.obstacles.toFloat()

    val invulnerable: Boolean get() = time < invulnerableUntil

    override fun centerOf(o: Obstacle): Float =
        if (!o.moves) o.baseY
        else (o.baseY + o.amplitude * sin(worldTime * 1.6f + o.phase)).coerceIn(o.gap / 2f + 30f, World.FLOOR - o.gap / 2f - 20f)

    override fun removeOffscreen() {
        // Story levels are short; everything stays so progress can be shown.
    }

    override fun onScroll(distance: Float) {
        finishX -= distance
    }

    override fun updateMode(scaledDt: Float, realDt: Float) {
        if (spec.wind != 0f) vy += spec.wind * sin(worldTime * 0.7f) * scaledDt
        for (p in pickups) {
            if (p.taken) continue
            val dx = p.x - x
            val dy = p.y - y
            if (dx * dx + dy * dy < PICKUP_REACH * PICKUP_REACH) {
                p.taken = true
                collected++
                burst(p.x, p.y, 8, 90f, 0.5f, KIND_STAR)
                emit(GameEvent.Pickup)
            }
        }
        if (finishX < x) finish(true, "Level complete")
    }

    override fun onHit(o: Obstacle): Boolean = takeHit("Bonk! You hit a branch")

    override fun onGround() {
        if (shield > 0 || invulnerable) {
            if (!invulnerable) takeHit("")
            y = World.FLOOR - radius
            vy = -420f
        } else {
            finish(false, "You hit the ground")
        }
    }

    private fun takeHit(message: String): Boolean {
        if (invulnerable) return false
        if (shield > 0) {
            shield = 0
            hits++
            invulnerableUntil = time + 1.3f
            vy = -300f
            burst(x, y, 14, 160f, 0.6f, KIND_SHIELD)
            emit(GameEvent.Shield)
            return false
        }
        finish(false, message)
        return true
    }

    /** Stars earned: 1 for finishing, 1 for the star target, 1 for the level's challenge. */
    fun starsEarned(): Int {
        if (state != RunState.Won) return 0
        var stars = 1
        if (collected >= spec.starTarget) stars++
        val challengeMet = when (spec.challenge) {
            Challenge.NoHit -> hits == 0
            Challenge.AllStars -> collected == totalStars
        }
        if (challengeMet) stars++
        return stars
    }

    override fun result(): RunResult = RunResult(
        modeId = modeId,
        score = starsEarned(),
        won = state == RunState.Won,
        pickups = collected,
        totalPickups = totalStars,
        hits = hits,
        message = endMessage,
    )

    companion object {
        const val SPACING = 225f
        const val PICKUP_REACH = 26f
        const val KIND_STAR = 1
        const val KIND_SHIELD = 2
    }
}
