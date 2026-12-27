package com.shardflight.engine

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

    val difficulty: Float get() = EndlessStages.level(score)
    val stageName: String get() = EndlessStages.nameFor(score)

    protected val spacing: Float get() = baseSpacing * (1f - 0.15f * difficulty)

    override fun speedScale(): Float = 1f + 0.35f * difficulty

    /** Gap size for the next obstacle. */
    protected abstract fun nextGap(): Float

    protected open fun onSpawned(o: Obstacle) {}

    protected open fun newObstacle(x: Float, centerY: Float, gap: Float): Obstacle =
        Obstacle(x = x, width = 58f, baseY = centerY, gap = gap)

    override fun spawnIfNeeded() {
        val last = obstacles.lastOrNull()
        if (last != null && last.x > World.WIDTH + 40f - spacing) return
        val gap = nextGap()
        val jump = maxJump + 110f * difficulty
        val previous = last?.baseY ?: (World.HEIGHT * 0.45f)
        val center = (previous + nextFloat(-jump, jump)).coerceIn(170f, World.FLOOR - 160f)
        val o = newObstacle(World.WIDTH + 40f, center, gap)
        obstacles += o
        onSpawned(o)
    }

    override fun onPassed(o: Obstacle) {
        val before = EndlessStages.indexFor(score - 1)
        val now = EndlessStages.indexFor(score)
        if (now > before) emit(GameEvent.StageUp(EndlessStages.stages[now].second))
    }
}
