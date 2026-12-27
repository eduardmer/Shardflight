package com.shardflight.engine

import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

/**
 * Shared one-tap flying simulation: gravity, flapping, scrolling obstacles and fair collision.
 * Modes extend it and change only what makes them different.
 */
abstract class FlightGame(seed: Long) {
    protected val random = Random(seed)

    var state: RunState = RunState.Ready
        protected set

    /** Real seconds since the game was created. */
    var time: Float = 0f
        private set

    /** Seconds of world time; slower than [time] when a mode bends time. */
    var worldTime: Float = 0f
        private set

    val x: Float = 100f
    var y: Float = World.HEIGHT * 0.45f
        protected set
    var vy: Float = 0f
        protected set
    var lastTap: Float = -99f
        private set
    var score: Int = 0
        protected set
    var endedAt: Float = -1f
        private set
    var endMessage: String = ""
        private set

    val obstacles = ArrayList<Obstacle>()
    val pickups = ArrayList<Pickup>()
    val particles = ArrayList<Particle>()

    private val events = ArrayDeque<GameEvent>()

    open val gravity: Float = 1300f
    open val flapVelocity: Float = -380f
    open val baseSpeed: Float = 150f
    abstract val radius: Float
    abstract val modeId: String

    /** Multiplier for world time. 1 means normal speed. */
    open fun timeScale(): Float = 1f

    /** Multiplier for scroll speed, used by difficulty stages. */
    open fun speedScale(): Float = 1f

    fun tap() {
        if (state == RunState.Won || state == RunState.Lost) return
        if (state == RunState.Ready) state = RunState.Playing
        lastTap = time
        onFlap()
        emit(GameEvent.Flap)
    }

    protected open fun onFlap() {
        vy = flapVelocity
    }

    /** Advances the simulation by one fixed step. */
    fun step(dt: Float) {
        time += dt
        updateParticles(dt)
        when (state) {
            RunState.Ready -> {
                y = World.HEIGHT * 0.45f + sin(time * 3f) * 8f
                return
            }
            RunState.Won, RunState.Lost -> return
            RunState.Playing -> Unit
        }
        val d = dt * timeScale()
        worldTime += d
        vy += gravity * d
        y += vy * d
        val scroll = baseSpeed * speedScale() * d
        for (o in obstacles) o.x -= scroll
        for (p in pickups) p.x -= scroll
        onScroll(scroll)
        for (o in obstacles) o.centerY = centerOf(o)
        removeOffscreen()
        spawnIfNeeded()
        if (y < radius) {
            y = radius
            vy = 0f
        }
        updateMode(d, dt)
        if (state != RunState.Playing) return
        for (o in obstacles) {
            if (circleHitsObstacle(x, y, radius, o) && onHit(o)) return
            if (!o.passed && o.x + o.width < x) {
                o.passed = true
                score++
                onPassed(o)
            }
        }
        if (state == RunState.Playing && y + radius > World.FLOOR) onGround()
    }

    /** Gap centre of an obstacle at the current world time. */
    protected open fun centerOf(o: Obstacle): Float = o.baseY

    protected open fun onScroll(distance: Float) {}
    protected open fun spawnIfNeeded() {}
    protected open fun updateMode(scaledDt: Float, realDt: Float) {}
    protected open fun onPassed(o: Obstacle) {}

    /** Called when the player touches an obstacle. Return true if the run ended. */
    protected open fun onHit(o: Obstacle): Boolean {
        finish(false, "You crashed")
        return true
    }

    protected open fun onGround() {
        finish(false, "You hit the ground")
    }

    protected open fun removeOffscreen() {
        obstacles.removeAll { it.x + it.width < -40f }
        pickups.removeAll { it.x < -30f || it.taken }
    }

    protected fun finish(won: Boolean, message: String) {
        if (state != RunState.Playing) return
        state = if (won) RunState.Won else RunState.Lost
        endedAt = time
        endMessage = message
        emit(if (won) GameEvent.Won else GameEvent.Lost)
    }

    protected fun emit(event: GameEvent) {
        events.addLast(event)
    }

    /** Hands queued events (sounds, vibration) to the caller and clears them. */
    fun drainEvents(handler: (GameEvent) -> Unit) {
        while (events.isNotEmpty()) handler(events.removeFirst())
    }

    protected fun burst(px: Float, py: Float, count: Int, speed: Float, life: Float, kind: Int) {
        repeat(count) {
            particles += Particle(
                px, py,
                random.nextFloat() * 2f * speed - speed,
                random.nextFloat() * 2f * speed - speed,
                life, kind,
            )
        }
    }

    private fun updateParticles(dt: Float) {
        val it = particles.iterator()
        while (it.hasNext()) {
            val p = it.next()
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.life -= dt
            if (p.life <= 0f) it.remove()
        }
    }

    protected fun nextFloat(from: Float, until: Float): Float = from + random.nextFloat() * (until - from)

    /**
     * Copies the moving state of [other], a run of the same level built from the same seed.
     * Lets story levels make exact copies for test bots that look ahead.
     */
    protected fun copyRunFrom(other: FlightGame) {
        state = other.state
        time = other.time
        worldTime = other.worldTime
        y = other.y
        vy = other.vy
        lastTap = other.lastTap
        score = other.score
        endedAt = other.endedAt
        endMessage = other.endMessage
        obstacles.forEachIndexed { i, o ->
            val src = other.obstacles[i]
            o.x = src.x
            o.centerY = src.centerY
            o.passed = src.passed
            o.mark = src.mark
        }
        pickups.forEachIndexed { i, p ->
            p.x = other.pickups[i].x
            p.taken = other.pickups[i].taken
        }
    }

    open fun result(): RunResult = RunResult(
        modeId = modeId,
        score = score,
        won = state == RunState.Won,
        pickups = 0,
        totalPickups = 0,
        hits = 0,
        message = endMessage,
    )

    /** Seconds since the last tap, used for wing animation. */
    fun sinceTap(): Float = abs(time - lastTap)
}
