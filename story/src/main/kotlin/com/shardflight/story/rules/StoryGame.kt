package com.shardflight.story.rules

import com.shardflight.engine.FlightGame
import com.shardflight.engine.GameEvent
import com.shardflight.engine.Obstacle
import com.shardflight.engine.Pickup
import com.shardflight.engine.RunResult
import com.shardflight.engine.RunState
import com.shardflight.engine.World
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

enum class ZoneKind { Gravity, LowGravity, Current, Pad }

/** A band of the level between [x] and [x] + [width] that changes how Pip flies. */
class Zone(val kind: ZoneKind, var x: Float, val width: Float, val push: Float = 0f) {
    /** For pads: Pip already bounced on it. */
    var used: Boolean = false

    fun covers(px: Float): Boolean = px >= x && px <= x + width
}

enum class HazardKind { Jelly, Spinner, Planet, Meteor }

/**
 * A moving danger between two walls. [x], [y] is its anchor; [px], [py] is where it is now.
 * [reach] is the drift for jellyfish, the bar length for spinners, the circle radius for planets
 * and the swing length for meteors.
 */
class Hazard(
    val kind: HazardKind,
    var x: Float,
    val y: Float,
    val reach: Float,
    val speed: Float,
    val phase: Float,
    val radius: Float,
    val angle: Float = 0f,
) {
    var px: Float = x
        internal set
    var py: Float = y
        internal set

    /** Spinner bar half-vector, so its ends are (px - hx, py - hy) and (px + hx, py + hy). */
    var hx: Float = 0f
        internal set
    var hy: Float = 0f
        internal set

    internal fun update(t: Float) {
        when (kind) {
            HazardKind.Jelly -> { px = x; py = y + reach * sin(t * speed + phase) }
            HazardKind.Planet -> {
                val a = phase + t * speed
                px = x + cos(a) * reach
                py = y + sin(a) * reach
            }
            HazardKind.Meteor -> {
                val s = sin(t * speed + phase) * reach / 2f
                px = x + cos(angle) * s
                py = y + sin(angle) * s
            }
            HazardKind.Spinner -> {
                val a = phase + t * speed
                px = x
                py = y
                hx = cos(a) * reach / 2f
                hy = sin(a) * reach / 2f
            }
        }
    }
}

/** A hand-built story level with Sky Stars, a one-hit shield, world hazards and a finish shard. */
class StoryGame(val spec: LevelSpec) : FlightGame(spec.seed) {
    override val radius = 14f
    override val modeId = "story"
    override val baseSpeed: Float = spec.speed
    override val gravity: Float get() = 1300f * gravitySign * (if (lowGravity) 0.45f else 1f)

    var shield: Int = 1
        private set
    var hits: Int = 0
        private set
    /** What the latest hit was, for the play log: a wall side, a [HazardKind] name or "Ground". */
    var lastHitBy: String = ""
        private set
    var collected: Int = 0
        private set
    val totalStars: Int
    var finishX: Float
        private set
    private var invulnerableUntil = -1f

    /** 1 normally, -1 inside a gravity gate where taps push Pip down. */
    var gravitySign: Float = 1f
        private set
    var lowGravity: Boolean = false
        private set

    val zones = ArrayList<Zone>()
    val hazards = ArrayList<Hazard>()
    val rings = ArrayList<Pickup>()
    var ringsPassed: Int = 0
        private set
    var chick: Pickup? = null
        private set
    val rescued: Boolean get() = chick?.taken == true
    val padsTotal: Int
    var padsUsed: Int = 0
        private set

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
                width = WALL,
                baseY = center,
                gap = spec.gapStart + (spec.gapEnd - spec.gapStart) * t,
                moves = moves,
                amplitude = if (moves) spec.moveAmplitude else 0f,
                phase = random.nextFloat() * 6.28f,
            )
        }
        val n = obstacles.size
        fun band(kind: ZoneKind, from: Int, to: Int) {
            val x0 = obstacles[from.coerceIn(0, n - 1)].x - 60f
            val x1 = obstacles[to.coerceIn(0, n - 1)].x + WALL + 60f
            zones += Zone(kind, x0, x1 - x0)
        }
        spec.gravityGates.forEach { band(ZoneKind.Gravity, it, it + 1) }
        spec.lowGravity?.let { band(ZoneKind.LowGravity, it.first, it.last) }

        pickups += Pickup(World.WIDTH + 10f, obstacles.first().baseY * 0.5f + World.HEIGHT * 0.45f * 0.5f)
        val rescueAt = if (spec.rescue) (n * 0.6f).toInt() else -1
        var pads = 0
        fun hits(every: Int, i: Int) = every > 0 && i % every == every - 1
        for (i in 0 until n - 1) {
            val a = obstacles[i]
            val b = obstacles[i + 1]
            val cx = a.x + a.width + (SPACING - a.width) / 2f
            val my = (a.baseY + b.baseY) / 2f
            spec.currents?.let { c ->
                if (hits(c.every, i)) {
                    val dir = if (c.direction == CurrentDirection.Up) -1f else if (i % 2 == 1) 1f else -1f
                    zones += Zone(ZoneKind.Current, cx - 45f, 90f, dir * c.strength)
                }
            }
            if (hits(spec.padsEvery, i)) {
                zones += Zone(ZoneKind.Pad, cx - 40f, 80f)
                pads++
            }
            val side = if (i % 2 == 1) 1f else -1f
            val hazard = when {
                spec.jellies != null && hits(spec.jellies.every, i) -> spec.jellies.let {
                    Hazard(HazardKind.Jelly, cx, my, it.amplitude, it.speed, random.nextFloat() * 6.28f, it.radius)
                }
                spec.spinners != null && hits(spec.spinners.every, i) -> spec.spinners.let {
                    Hazard(HazardKind.Spinner, cx, my, it.length, it.speed * side, random.nextFloat() * 3f, 0f)
                }
                spec.orbits != null && hits(spec.orbits.every, i) -> spec.orbits.let {
                    Hazard(HazardKind.Planet, cx, my, it.radius, it.speed * side, random.nextFloat() * 6.28f, 13f)
                }
                spec.meteors != null && hits(spec.meteors.every, i) -> spec.meteors.let {
                    Hazard(HazardKind.Meteor, cx, my, it.length, it.speed, random.nextFloat() * 6.28f, 12f, side * 0.9f)
                }
                else -> null
            }
            var starY = my
            if (hazard != null) {
                hazards += hazard
                val clear = when (hazard.kind) {
                    HazardKind.Jelly -> hazard.reach + hazard.radius + 30f
                    HazardKind.Spinner -> hazard.reach / 2f + 30f
                    HazardKind.Meteor -> hazard.reach / 2f * sin(abs(hazard.angle)) + 40f
                    HazardKind.Planet -> 0f
                }
                starY = (if (my > World.HEIGHT * 0.45f) my - clear else my + clear).coerceIn(90f, World.FLOOR - 60f)
            }
            if (hazard == null) starY = (my + side * spec.starOffset).coerceIn(90f, World.FLOOR - 60f)
            if (i == rescueAt) {
                chick = Pickup(cx, (starY + if (starY > World.HEIGHT * 0.45f) -70f else 70f).coerceIn(90f, World.FLOOR - 60f))
            } else {
                pickups += Pickup(cx, starY)
            }
        }
        if (spec.rings) {
            obstacles.forEachIndexed { i, o -> if (i % 2 == 1) rings += Pickup(o.x + o.width / 2f, o.baseY) }
        }
        padsTotal = pads
        totalStars = pickups.size
        finishX = obstacles.last().x + 240f
        for (h in hazards) h.update(0f)
    }

    /** 0 to 1 progress through the level. */
    val progress: Float get() = if (spec.obstacles == 0) 0f else score / spec.obstacles.toFloat()

    val invulnerable: Boolean get() = time < invulnerableUntil

    private val hitMessage: String = when (spec.worldIndex) {
        1 -> "Splash! You bumped the coral"
        2 -> "Oops! Stuck to the candy"
        3 -> "Whoops! You hit a space rock"
        else -> "Bonk! You hit a branch"
    }

    override fun centerOf(o: Obstacle): Float =
        if (!o.moves) o.baseY
        else (o.baseY + o.amplitude * sin(worldTime * 1.6f + o.phase)).coerceIn(o.gap / 2f + 30f, World.FLOOR - o.gap / 2f - 20f)

    override fun removeOffscreen() {
        // Story levels are short; everything stays so progress can be shown.
    }

    override fun onFlap() {
        vy = (if (lowGravity) -270f else -380f) * gravitySign
    }

    override fun onScroll(distance: Float) {
        finishX -= distance
        for (z in zones) z.x -= distance
        for (h in hazards) h.x -= distance
        for (r in rings) r.x -= distance
        chick?.let { it.x -= distance }
    }

    override fun updateMode(scaledDt: Float, realDt: Float) {
        var push = 0f
        var inGate = false
        var inLow = false
        for (z in zones) {
            if (!z.covers(x)) continue
            when (z.kind) {
                ZoneKind.Gravity -> inGate = true
                ZoneKind.LowGravity -> inLow = true
                ZoneKind.Current -> push += z.push
                ZoneKind.Pad -> Unit
            }
        }
        gravitySign = if (inGate) -1f else 1f
        lowGravity = inLow
        if (spec.wind != 0f) push += spec.wind * sin(worldTime * 0.7f)
        vy = (vy + push * scaledDt).coerceIn(-700f, 700f)

        for (p in pickups) {
            if (p.taken) continue
            if (near(p, PICKUP_REACH)) {
                p.taken = true
                collected++
                burst(p.x, p.y, 8, 90f, 0.5f, KIND_STAR)
                emit(GameEvent.Pickup)
            }
        }
        for (r in rings) {
            if (!r.taken && near(r, RING_REACH)) {
                r.taken = true
                ringsPassed++
                burst(r.x, r.y, 8, 90f, 0.5f, KIND_STAR)
                emit(GameEvent.Pickup)
            }
        }
        chick?.let {
            if (!it.taken && near(it, 30f)) {
                it.taken = true
                burst(it.x, it.y, 10, 100f, 0.6f, KIND_STAR)
                emit(GameEvent.Pickup)
            }
        }
        if (finishX < x) {
            finish(true, "Level complete")
            return
        }
        for (h in hazards) {
            if (abs(h.x - x) > 200f) {
                h.update(worldTime)
                continue
            }
            h.update(worldTime)
            val hit = if (h.kind == HazardKind.Spinner) {
                segmentDistance(x, y, h.px - h.hx, h.py - h.hy, h.px + h.hx, h.py + h.hy) < radius + 4f
            } else {
                val dx = h.px - x
                val dy = h.py - y
                val rr = h.radius + radius - 3f
                dx * dx + dy * dy < rr * rr
            }
            if (hit && takeHit(hitMessage, h.kind.name)) return
        }
        if (y + radius > World.FLOOR - PAD_HEIGHT) {
            val pad = zones.firstOrNull { it.kind == ZoneKind.Pad && it.covers(x) }
            if (pad != null) {
                y = World.FLOOR - PAD_HEIGHT - radius
                vy = -560f
                if (!pad.used) {
                    pad.used = true
                    padsUsed++
                }
                emit(GameEvent.Flap)
            }
        }
    }

    private fun near(p: Pickup, reach: Float): Boolean {
        val dx = p.x - x
        val dy = p.y - y
        return dx * dx + dy * dy < reach * reach
    }

    override fun onHit(o: Obstacle): Boolean = takeHit(hitMessage, if (y < o.centerY) "WallTop" else "WallBottom")

    override fun onGround() {
        if (shield > 0 || invulnerable) {
            if (!invulnerable) takeHit("", GROUND)
            y = World.FLOOR - radius
            vy = -420f
        } else {
            lastHitBy = GROUND
            finish(false, "You hit the ground")
        }
    }

    private fun takeHit(message: String, by: String): Boolean {
        if (invulnerable) return false
        lastHitBy = by
        if (shield > 0) {
            shield = 0
            hits++
            invulnerableUntil = time + 1.3f
            vy = -300f * gravitySign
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
            Challenge.Rescue -> rescued
            Challenge.Rings -> ringsPassed == rings.size
            Challenge.Pads -> padsUsed == padsTotal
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

    /** An exact copy of this run, so a test bot can try a tap and see what happens. */
    fun copy(): StoryGame = StoryGame(spec).also { c ->
        c.copyRunFrom(this)
        c.shield = shield
        c.hits = hits
        c.lastHitBy = lastHitBy
        c.collected = collected
        c.finishX = finishX
        c.invulnerableUntil = invulnerableUntil
        c.gravitySign = gravitySign
        c.lowGravity = lowGravity
        c.ringsPassed = ringsPassed
        c.padsUsed = padsUsed
        zones.forEachIndexed { i, z -> c.zones[i].x = z.x; c.zones[i].used = z.used }
        hazards.forEachIndexed { i, h -> c.hazards[i].x = h.x; c.hazards[i].update(worldTime) }
        rings.forEachIndexed { i, r -> c.rings[i].x = r.x; c.rings[i].taken = r.taken }
        chick?.let { src -> c.chick?.let { it.x = src.x; it.taken = src.taken } }
        c.drainEvents { }
    }

    companion object {
        const val SPACING = 225f
        const val WALL = 62f
        const val PICKUP_REACH = 26f
        const val RING_REACH = 36f
        const val PAD_HEIGHT = 18f
        const val KIND_STAR = 1
        private const val GROUND = "Ground"
        const val KIND_SHIELD = 2
    }
}

private fun segmentDistance(px: Float, py: Float, x1: Float, y1: Float, x2: Float, y2: Float): Float {
    val dx = x2 - x1
    val dy = y2 - y1
    val len = dx * dx + dy * dy
    val t = if (len == 0f) 0f else (((px - x1) * dx + (py - y1) * dy) / len).coerceIn(0f, 1f)
    val qx = x1 + t * dx - px
    val qy = y1 + t * dy - py
    return sqrt(qx * qx + qy * qy)
}
