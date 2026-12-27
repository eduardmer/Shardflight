package com.shardflight.mode.ember

import com.shardflight.engine.FixedStepLoop
import com.shardflight.engine.RunState
import com.shardflight.engine.World
import com.shardflight.mode.ember.rules.EmberGame
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class EmberGameTest {
    @Test
    fun runEndsWithoutTaps() {
        val game = EmberGame(3L)
        game.tap()
        val loop = FixedStepLoop(game)
        repeat(60 * 20) { loop.advance(1f / 60f) }
        assertEquals(RunState.Lost, game.state)
    }

    @Test
    fun obstaclesKeepComing() {
        val game = EmberGame(5L)
        game.tap()
        var steps = 0
        while (game.state == RunState.Playing && steps < 120 * 6) {
            if (game.y > World.HEIGHT * 0.5f && game.vy > 0f) game.tap()
            game.step(World.STEP)
            steps++
        }
        assertTrue(game.obstacles.isNotEmpty())
    }
}
