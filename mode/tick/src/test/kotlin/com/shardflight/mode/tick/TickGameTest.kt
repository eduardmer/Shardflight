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
}
