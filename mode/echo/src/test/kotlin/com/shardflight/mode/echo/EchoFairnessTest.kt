package com.shardflight.mode.echo

import com.shardflight.engine.RunState
import com.shardflight.engine.World
import com.shardflight.mode.echo.rules.EchoGame
import java.util.stream.Collectors
import kotlin.math.abs
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertTrue

class EchoFairnessTest {
    private val goal = 120

    /** An imperfect player: aims for the next gap, reacts up to [maxDelay] seconds late and taps at most five times a second. */
    private fun play(seed: Long, maxDelay: Float, onStep: (EchoGame) -> Unit = {}): EchoGame {
        val game = EchoGame(seed)
        val hands = Random(seed)
        game.tap()
        var tapAt = -1f
        var steps = 0
        while (game.state == RunState.Playing && game.score < goal && steps < 120 * 400) {
            val gate = game.obstacles.firstOrNull { it.x + it.width + game.radius > game.x }
            val target = gate?.centerY ?: (World.HEIGHT * 0.45f)
            if (tapAt < 0f && game.vy > 0f && game.y > target + 12f) tapAt = game.time + hands.nextFloat() * maxDelay
            if (tapAt >= 0f && game.time >= tapAt && game.time - game.lastTap > 0.2f) {
                game.tap()
                tapAt = -1f
            }
            game.step(World.STEP)
            onStep(game)
            steps++
        }
        return game
    }

    private fun scores(name: String, maxDelay: Float): List<Int> {
        val games = (1L..300L).toList().parallelStream().map { play(it, maxDelay) }.collect(Collectors.toList())
        val scores = games.map { it.score }.sorted()
        println("$name: worst ${scores.first()}, median ${scores[scores.size / 2]}, best ${scores.last()}, at goal ${scores.count { it >= goal }}")
        return scores
    }

    /** Out of the obstacles reached from [from] points on: how many of each kind were reached, and crashed into. */
    private fun crashRates(name: String, from: Int, maxDelay: Float): Pair<Float, Float> {
        val games = (1L..3000L).toList().parallelStream().map { seed ->
            var movingSeen = 0
            var fixedSeen = 0
            var last: Any? = null
            val game = play(seed, maxDelay) { g ->
                val gate = g.obstacles.firstOrNull { it.x + it.width + g.radius > g.x }
                if (g.score >= from && gate != null && gate !== last && gate.x < g.x + 100f) {
                    last = gate
                    if (gate.moves) movingSeen++ else fixedSeen++
                }
            }
            game to (movingSeen to fixedSeen)
        }.collect(Collectors.toList())
        val movingSeen = games.sumOf { it.second.first }
        val fixedSeen = games.sumOf { it.second.second }
        val ends = games.map { it.first }.filter { it.state == RunState.Lost && it.score >= from && true }
            .mapNotNull { g -> g.obstacles.firstOrNull { it.x + it.width + g.radius > g.x } }
        val moving = ends.count { it.moves } / movingSeen.toFloat()
        val fixed = ends.count { !it.moves } / fixedSeen.toFloat()
        println("$name: moving $movingSeen reached, crash rate $moving; fixed $fixedSeen reached, crash rate $fixed")
        return moving to fixed
    }

    @Test
    fun runsStillGetAsFarAsBefore() {
        val steady = scores("steady", 0.03f)
        val sloppy = scores("sloppy", 0.09f)
        assertTrue(steady[steady.size / 2] >= 40, "steady median ${steady[steady.size / 2]}")
        assertTrue(sloppy[sloppy.size / 2] >= 25, "sloppy median ${sloppy[sloppy.size / 2]}")
    }

    @Test
    fun movingGapsCanBePassed() {
        for (delay in listOf(0.03f, 0.09f)) {
            val (moving, fixed) = crashRates("delay $delay", 45, delay)
            assertTrue(moving < 0.25f, "moving $moving, fixed $fixed")
        }
    }

    @Test
    fun gapsStartMovingLaterAndNeverJump() {
        var moving = 0
        for (seed in 1L..100L) {
            val centers = HashMap<Any, Float>()
            val seen = HashSet<Any>()
            play(seed, 0.03f) { g ->
                for (o in g.obstacles) {
                    if (o.x < World.WIDTH) centers.put(o, o.centerY)?.let { assertTrue(abs(it - o.centerY) < 1.2f, "gap jumped") }
                    if (o.moves && seen.add(o)) {
                        moving++
                        assertTrue(g.score >= 45, "moved at ${g.score}")
                    }
                }
                g.obstacles.zipWithNext { a, b -> assertTrue(!(a.moves && b.moves), "two moving in a row") }
            }
        }
        assertTrue(moving > 100, "only $moving moving gaps")
    }
}
