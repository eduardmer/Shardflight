package com.shardflight.mode.ember

import com.shardflight.engine.RunState
import com.shardflight.engine.World
import com.shardflight.mode.ember.rules.EmberGame
import java.util.stream.Collectors
import kotlin.math.abs
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class EmberFairnessTest {
    private val goal = 120

    /**
     * An imperfect player: aims for the next ember or gap, reacts up to [maxDelay] seconds late
     * and never taps faster than about five times a second.
     */
    private fun play(seed: Long, maxDelay: Float): EmberGame = EmberGame(seed).also { play(it, seed, maxDelay) {} }

    private fun play(game: EmberGame, seed: Long, maxDelay: Float, onStep: () -> Unit) {
        val hands = Random(seed)
        game.tap()
        var tapAt = -1f
        var steps = 0
        while (game.state == RunState.Playing && game.score < goal && steps < 120 * 400) {
            val gate = game.obstacles.firstOrNull { it.x + it.width + game.radius > game.x }
            val ember = game.pickups.firstOrNull { !it.taken && it.x > game.x - 8f }
            val target = when {
                ember != null && (gate == null || ember.x < gate.x) -> ember.y
                gate != null -> gate.centerY
                else -> World.HEIGHT * 0.45f
            }
            if (tapAt < 0f && game.vy > 0f && game.y > target + 12f) tapAt = game.time + hands.nextFloat() * maxDelay
            if (tapAt >= 0f && game.time >= tapAt && game.time - game.lastTap > 0.2f) {
                game.tap()
                tapAt = -1f
            }
            game.step(World.STEP)
            onStep()
            steps++
        }
    }

    private fun report(name: String, games: List<EmberGame>): List<Int> {
        val scores = games.map { it.score }.sorted()
        val ends = games.groupingBy { it.endMessage.ifEmpty { "still flying" } }.eachCount()
        println("$name: worst ${scores.first()}, median ${scores[scores.size / 2]}, best ${scores.last()}, $ends")
        return scores
    }

    /** Narrow cracks are left out. Out of the obstacles reached from [from] points on: how many of each kind were reached, and crashed into. */
    private fun crashRates(name: String, from: Int, maxDelay: Float): Pair<Float, Float> {
        val games = (1L..3000L).toList().parallelStream().map { seed ->
            var movingSeen = 0
            var fixedSeen = 0
            var last: Any? = null
            val game = EmberGame(seed).also { g ->
                play(g, seed, maxDelay) {
                val gate = g.obstacles.firstOrNull { it.x + it.width + g.radius > g.x }
                if (g.score >= from && gate != null && gate !== last && gate.x < g.x + 100f) {
                    last = gate
                    if (gate.moves) movingSeen++ else if (!g.isCrack(gate)) fixedSeen++
                }
                }
            }
            game to (movingSeen to fixedSeen)
        }.collect(Collectors.toList())
        val movingSeen = games.sumOf { it.second.first }
        val fixedSeen = games.sumOf { it.second.second }
        val ends = games.map { it.first }.filter { it.state == RunState.Lost && it.score >= from && it.endMessage == "You hit the rock" }
            .mapNotNull { g -> g.obstacles.firstOrNull { it.x + it.width + g.radius > g.x } }
        val moving = ends.count { it.moves } / movingSeen.toFloat()
        val fixed = ends.count { !it.moves && it.mark < 0f } / fixedSeen.toFloat()
        println("$name: moving $movingSeen reached, crash rate $moving; fixed $fixedSeen reached, crash rate $fixed")
        return moving to fixed
    }

    @Test
    fun steadyPlayersCanReachTheLastStage() {
        val scores = report("steady", (1L..300L).map { play(it, 0.03f) })
        assertTrue(scores.first() > 10, "worst ${scores.first()}")
        assertTrue(scores[scores.size / 2] >= 70, "median ${scores[scores.size / 2]}")
    }

    @Test
    fun slowerPlayersStillGetWellPastWarmUp() {
        val scores = report("sloppy", (1L..300L).map { play(it, 0.09f) })
        assertTrue(scores[scores.size / 2] >= 25, "median ${scores[scores.size / 2]}")
    }

    @Test
    fun everyGapHasAnEmberOnTheWay() {
        var checked = 0
        for (seed in 1L..100L) {
            val game = EmberGame(seed)
            val seen = HashSet<Any>()
            play(game, seed, 0.03f) {
                game.obstacles.zipWithNext { from, to ->
                    if (from.x < game.x || !seen.add(to)) return@zipWithNext
                    val ember = game.pickups.single { it.x > from.x + from.width && it.x < to.x }
                    assertTrue(abs(ember.y - to.baseY) <= EmberGame.MAX_EMBER_OFFSET + 0.01f, "ember too far from the next gap")
                    assertTrue(ember.x > World.WIDTH, "ember appeared on screen")
                    checked++
                }
            }
        }
        assertTrue(checked > 1000)
    }

    @Test
    fun smallSparksJumpNoHigherThanBigOnes() {
        val game = EmberGame(1L)
        game.tap()
        val first = game.vy
        repeat(12) { game.tap() }
        assertEquals(first, game.vy)
    }

    @Test
    fun movingGapsCanBePassed() {
        for (delay in listOf(0.03f, 0.09f)) {
            val (moving, fixed) = crashRates("delay $delay", 25, delay)
            assertTrue(moving < 0.06f, "moving $moving, fixed $fixed")
        }
    }

    @Test
    fun gapsStartMovingLaterAndNeverJump() {
        var moving = 0
        for (seed in 1L..100L) {
            val centers = HashMap<Any, Float>()
            val seen = HashSet<Any>()
            val g = EmberGame(seed)
            play(g, seed, 0.03f) {
                for (o in g.obstacles) {
                    if (o.x < World.WIDTH) centers.put(o, o.centerY)?.let { assertTrue(abs(it - o.centerY) < 1.2f, "gap jumped") }
                    if (o.moves && seen.add(o)) {
                        moving++
                        assertTrue(g.score >= 25, "moved at ${g.score}")
                        assertTrue(!g.isCrack(o), "a narrow crack moved")
                    }
                }
                g.obstacles.zipWithNext { a, b -> assertTrue(!(a.moves && b.moves), "two moving in a row") }
            }
        }
        assertTrue(moving > 100, "only $moving moving gaps")
    }
}
