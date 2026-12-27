package com.shardflight.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class EngineTest {

    private class PlainGame : EndlessGame(1L) {
        override val radius = 12f
        override val modeId = "plain"
        override fun nextGap() = 170f
    }

    @Test
    fun stagesRiseWithScore() {
        assertEquals("Warm-up", EndlessStages.nameFor(0))
        assertEquals("Breezy", EndlessStages.nameFor(10))
        assertEquals("Sky Expert", EndlessStages.nameFor(200))
        assertEquals(1f, EndlessStages.level(70))
    }

    @Test
    fun collisionIsCircleAgainstWalls() {
        val o = Obstacle(x = 100f, width = 50f, baseY = 300f, gap = 150f)
        assertFalse(circleHitsObstacle(125f, 300f, 12f, o))
        assertTrue(circleHitsObstacle(125f, 230f, 12f, o))
        assertTrue(circleHitsObstacle(125f, 370f, 12f, o))
        assertFalse(circleHitsObstacle(40f, 100f, 12f, o))
    }

    @Test
    fun runEndsOnTheGroundWithoutTaps() {
        val g = PlainGame()
        val loop = FixedStepLoop(g)
        g.tap()
        repeat(600) { loop.advance(1f / 60f) }
        assertEquals(RunState.Lost, g.state)
    }

    @Test
    fun simpleBotCanReachLaterStages() {
        val g = PlainGame()
        g.tap()
        var steps = 0
        while (g.state == RunState.Playing && steps < 120 * 240) {
            val next = g.obstacles.firstOrNull { it.x + it.width > g.x - 14f }
            val target = (next?.centerY ?: (World.HEIGHT / 2f)) + 8f
            if (g.y > target && g.vy > -60f) g.tap()
            g.step(World.STEP)
            steps++
        }
        assertTrue(g.score >= 45, "bot reached ${g.score}")
    }
}
