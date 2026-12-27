package com.shardflight.story

import com.shardflight.engine.RunState
import com.shardflight.engine.World
import com.shardflight.story.rules.LevelCatalog
import com.shardflight.story.rules.StoryGame
import com.shardflight.story.rules.StoryRecorder
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class StoryRecorderTest {
    private fun play(recorder: (StoryGame) -> StoryRecorder?, lastTap: Float): Pair<StoryGame, StoryRecorder?> {
        val game = StoryGame(LevelCatalog.sunnyForest.levels[0])
        val r = recorder(game)
        game.tap()
        r?.tap()
        repeat(120 * 40) {
            val wall = game.obstacles.firstOrNull { it.x + it.width > game.x - game.radius }
            if (game.time < lastTap && game.vy > 0f && game.y > (wall?.centerY ?: 324f) + 12f) {
                game.tap()
                r?.tap()
            }
            game.step(World.STEP)
            r?.frame(World.STEP)
        }
        return game to r
    }

    private fun StoryRecorder.count(event: String) = log().count { it.startsWith("{\"e\":\"$event\",") }

    @Test
    fun writesAWonLevel() {
        val (game, r) = play({ StoryRecorder(it, 5L) }, lastTap = 99f)
        assertEquals(RunState.Won, game.state)
        assertEquals("5-story-01.jsonl", r!!.name)
        assertTrue(r.finished)
        assertEquals(1, r.count("start"))
        assertEquals(1, r.count("end"))
        assertEquals(8, r.count("passed"))
        assertEquals(game.collected, r.count("star"))
        assertEquals(game.totalStars, r.count("star") + r.count("missedStar"))
        assertTrue(r.log().last().contains("\"how\":\"won\"") && r.log().last().contains("\"stars\":${game.starsEarned()}"))
    }

    @Test
    fun writesWhatEndedTheRun() {
        val (game, r) = play({ StoryRecorder(it, 5L) }, lastTap = 3f)
        assertEquals(RunState.Lost, game.state)
        assertEquals(1, r!!.count("hit"))
        assertTrue(r.log().last().contains("\"how\":\"lost\",\"by\":\"${game.lastHitBy}\""))
        assertTrue(game.lastHitBy.isNotEmpty())
    }

    @Test
    fun recordingDoesNotChangeTheRun() {
        val (a, _) = play({ StoryRecorder(it, 5L) }, lastTap = 99f)
        val (b, _) = play({ null }, lastTap = 99f)
        assertEquals(b.y to b.endedAt, a.y to a.endedAt)
    }

    @Test
    fun leavingBeforeTheFirstTapSavesNothing() {
        assertFalse(StoryRecorder(StoryGame(LevelCatalog.sunnyForest.levels[0]), 5L).leave())
    }
}
