package com.shardflight.engine

import kotlin.math.sin

/** Score thresholds where an endless run gets harder. */
object EndlessStages {
    val stages: List<Pair<Int, String>> = listOf(
        0 to "Warm-up",
        10 to "Breezy",
        25 to "Flutter",
        45 to "Swift",
        70 to "Sky Expert",
    )

    fun indexFor(score: Int): Int = stages.indexOfLast { score >= it.first }.coerceAtLeast(0)

    fun nameFor(score: Int): String = stages[indexFor(score)].second

    /** Difficulty from 0 (warm-up) to 1 (sky expert). */
    fun level(score: Int): Float = indexFor(score) / (stages.size - 1).toFloat()
}

/**
 * Endless runs: obstacles are generated forever and get faster, tighter and closer as the score climbs.
 * Every generated gap stays within reach of the previous one.
 */
abstract class EndlessGame(seed: Long) : FlightGame(seed) {
    open val baseSpacing: Float = 220f
    open val maxJump: Float = 150f

    /** Where new obstacles appear, just off the right edge. */
    protected open val spawnX: Float = World.WIDTH + 40f

    /** Largest height change between one gap and the next. */
    protected open val jump: Float get() = maxJump + 110f * difficulty

    val difficulty: Float get() = EndlessStages.level(score)
    val stageName: String get() = EndlessStages.nameFor(score)

    protected val spacing: Float get() = baseSpacing * (1f - 0.15f * difficulty)

    override fun speedScale(): Float = 1f + 0.35f * difficulty

    /** What kind of obstacle this is, for play logs. */
    open fun logKind(o: Obstacle): String = if (o.moves) "moving" else "fixed"

    /** Extra numbers for play logs, such as fire or light. [next] is the obstacle ahead. */
    open fun logValues(next: Obstacle?): List<Pair<String, Any>> = emptyList()

    /** Gap size for the next obstacle. */
    protected abstract fun nextGap(): Float

    protected open fun onSpawned(o: Obstacle) {}

    protected open fun newObstacle(x: Float, centerY: Float, gap: Float): Obstacle =
        Obstacle(x = x, width = 58f, baseY = centerY, gap = gap)

    /**
     * An obstacle that has a [chance] to swing gently up and down by [reach].
     * Two in a row never move, and the height change around a moving one is smaller, so it can always be passed.
     */
    protected fun maybeMoving(x: Float, centerY: Float, gap: Float, chance: Float, reach: Float, swing: Float): Obstacle {
        val last = obstacles.lastOrNull()
        val moves = chance > 0f && last?.moves != true && random.nextFloat() < chance
        val amplitude = if (moves) reach else 0f
        val swingRoom = maxOf(amplitude, last?.amplitude ?: 0f)
        val limit = jump - swingRoom
        val y = if (last == null || swingRoom == 0f) centerY else centerY.coerceIn(last.baseY - limit, last.baseY + limit)
        return Obstacle(
            x = x, width = 58f, baseY = y, gap = gap, moves = moves, amplitude = amplitude,
            phase = if (moves) nextFloat(0f, 6.28f) else 0f, swing = swing,
        )
    }

    override fun centerOf(o: Obstacle): Float =
        if (o.moves) o.baseY + o.amplitude * sin(worldTime * o.swing + o.phase) else o.baseY

    override fun spawnIfNeeded() {
        val last = obstacles.lastOrNull()
        if (last != null && last.x > spawnX - spacing) return
        val gap = nextGap()
        val previous = last?.baseY ?: (World.HEIGHT * 0.45f)
        val center = (previous + nextFloat(-jump, jump)).coerceIn(170f, World.FLOOR - 160f)
        val o = newObstacle(spawnX, center, gap)
        obstacles += o
        onSpawned(o)
    }

    override fun onPassed(o: Obstacle) {
        val before = EndlessStages.indexFor(score - 1)
        val now = EndlessStages.indexFor(score)
        if (now > before) emit(GameEvent.StageUp(EndlessStages.stages[now].second))
    }
}
