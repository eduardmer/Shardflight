package com.shardflight.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RunRecorderTest {
    private class PlainGame : EndlessGame(1L) {
        override val radius = 12f
        override val modeId = "plain"
        override fun nextGap() = 300f
    }

    private fun play(recorded: Boolean): Pair<EndlessGame, List<String>> {
        val game = PlainGame()
        val recorder = RunRecorder(game, 5L)
        game.tap()
        if (recorded) recorder.tap()
        repeat(120 * 60) {
            val gate = game.obstacles.firstOrNull { it.x + it.width + game.radius > game.x }
            if (game.time < 20f && game.vy > 0f && game.y > (gate?.centerY ?: 324f) + 12f) {
                game.tap()
                if (recorded) recorder.tap()
            }
            game.step(World.STEP)
            if (recorded) recorder.frame(World.STEP)
        }
        return game to recorder.log()
    }

    @Test
    fun writesTapsGatesAndTheEnd() {
        val (game, log) = play(recorded = true)
        fun count(event: String) = log.count { it.startsWith("{\"e\":\"$event\",") }
        assertTrue(game.score > 3)
        assertTrue(log.first().contains("\"mode\":\"plain\"") && log.first().contains("\"at\":5"))
        assertEquals(1, count("start"))
        assertEquals(1, count("end"))
        assertTrue(log.last().contains("\"score\":${game.score}") && log.last().contains("\"why\":\"${game.endMessage}\""))
        assertTrue(count("tap") > 10 && count("pos") > 100)
        assertTrue(count("passed") in game.score - 1..game.score)
    }

    @Test
    fun recordingDoesNotChangeTheRun() {
        val (a, _) = play(recorded = true)
        val (b, _) = play(recorded = false)
        assertEquals(b.score to b.endedAt, a.score to a.endedAt)
    }

    @Test
    fun leavingBeforeTheFirstTapSavesNothing() {
        assertFalse(RunRecorder(PlainGame(), 5L).leave())
    }
}
