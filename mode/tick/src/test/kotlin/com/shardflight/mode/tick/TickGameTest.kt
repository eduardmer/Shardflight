package com.shardflight.mode.tick

import com.shardflight.engine.FixedStepLoop
import com.shardflight.engine.RunState
import com.shardflight.engine.World
import com.shardflight.mode.tick.rules.TickGame
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TickGameTest {
    @Test
    fun runEndsWithoutTaps() {
        val game = TickGame(3L)
        game.tap()
        val loop = FixedStepLoop(game)
        repeat(60 * 20) { loop.advance(1f / 60f) }
        assertEquals(RunState.Lost, game.state)
    }

    @Test
    fun obstaclesKeepComing() {
        val game = TickGame(5L)
        game.tap()
        var steps = 0
        while (game.state == RunState.Playing && steps < 120 * 6) {
            if (game.y > World.HEIGHT * 0.5f && game.vy > 0f) game.tap()
            game.step(World.STEP)
            steps++
        }
        assertTrue(game.obstacles.isNotEmpty())
    }

    @Test
    fun gatesNeverJumpWhenTheStageChanges() {
        var stageChanges = 0
        for (seed in 1L..2000L) {
            val game = TickGame(seed)
            game.tap()
            var steps = 0
            while (game.state == RunState.Playing && steps < 120 * 200) {
                val gate = game.obstacles.firstOrNull { it.x + it.width + game.radius > game.x }
                val target = gate?.centerY ?: (World.HEIGHT * 0.45f)
                if (game.vy > 0f && game.y > target + 20f) game.tap()
                val centers = game.obstacles.filter { it.x < World.WIDTH }.associateWith { it.centerY }
                val stage = game.stageName
                game.step(World.STEP)
                for ((o, before) in centers) {
                    assertTrue(abs(o.centerY - before) < 5f, "gate jumped from $before to ${o.centerY} at score ${game.score}, seed $seed")
                }
                if (game.stageName != stage) stageChanges++
                steps++
            }
        }
        println("Stage changes checked: $stageChanges")
        assertTrue(stageChanges >= 20, "only $stageChanges stage changes")
    }

    @Test
    fun earlyGatesSwingGently() {
        val warmUp = ArrayList<Float>()
        val breezy = ArrayList<Float>()
        for (seed in 1L..2000L) {
            val game = TickGame(seed)
            game.tap()
            val seen = HashSet<Any>()
            var steps = 0
            while (game.state == RunState.Playing && game.score < 25 && steps < 120 * 200) {
                val gate = game.obstacles.firstOrNull { it.x + it.width + game.radius > game.x }
                val target = gate?.centerY ?: (World.HEIGHT * 0.45f)
                if (game.vy > 0f && game.y > target + 20f) game.tap()
                // A gate is created before a point is scored in the same step, so it belongs to the score before the step.
                val score = game.score
                game.step(World.STEP)
                for (o in game.obstacles) if (seen.add(o)) (if (score < 10) warmUp else breezy) += o.amplitude
                steps++
            }
        }
        println("Swings: ${warmUp.size} in Warm-up up to ${warmUp.max()}, ${breezy.size} in Breezy up to ${breezy.max()}")
        assertTrue(breezy.size > 20, "only ${breezy.size} gates in Breezy")
        assertTrue(warmUp.all { it in 30f..55f }, "Warm-up swing out of range")
        assertTrue(breezy.all { it in 45f..82.5f }, "Breezy swing out of range")
    }

    @Test
    fun timeNeverNearlyStops() {
        val game = TickGame(1L)
        game.tap()
        while (game.state == RunState.Playing) {
            game.step(World.STEP)
            assertTrue(game.currentTimeScale >= 0.35f, "slowed to ${game.currentTimeScale}")
        }
    }
}
