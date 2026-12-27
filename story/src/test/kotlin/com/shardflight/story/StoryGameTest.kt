package com.shardflight.story

import com.shardflight.engine.RunState
import com.shardflight.engine.World
import com.shardflight.story.rules.LevelCatalog
import com.shardflight.story.rules.StoryGame
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class StoryGameTest {

    /** A simple bot that flaps when it falls below the next gap. Every level must be beatable by it. */
    private fun play(game: StoryGame): StoryGame {
        game.tap()
        var steps = 0
        while (game.state == RunState.Playing && steps < 120 * 120) {
            val next = game.obstacles.firstOrNull { it.x + it.width > game.x - 14f }
            val target = (next?.centerY ?: (World.HEIGHT / 2f)) + 10f
            if (game.y > target && game.vy > -60f) game.tap()
            game.step(World.STEP)
            steps++
        }
        return game
    }

    @Test
    fun everyForestLevelCanBeFinished() {
        for (spec in LevelCatalog.sunnyForest.levels) {
            val game = play(StoryGame(spec))
            assertEquals(RunState.Won, game.state, "level ${spec.number} ${spec.name}: ${game.endMessage}")
            assertTrue(game.starsEarned() >= 1)
        }
    }

    @Test
    fun levelsAreTheSameEveryTime() {
        val spec = LevelCatalog.sunnyForest.levels[2]
        val a = StoryGame(spec).obstacles.map { it.baseY }
        val b = StoryGame(spec).obstacles.map { it.baseY }
        assertEquals(a, b)
    }

    @Test
    fun shieldSavesOneHit() {
        val game = StoryGame(LevelCatalog.sunnyForest.levels[0])
        game.tap()
        repeat(120 * 2) { game.step(World.STEP) }
        assertEquals(1, game.hits)
        assertEquals(RunState.Playing, game.state)
    }

    @Test
    fun onlyTheFirstWorldIsOpenUnlessEverythingIsUnlocked() {
        val worlds = LevelCatalog.worlds.indices
        assertEquals(listOf(0), worlds.filter { isWorldUnlocked(it, unlockAll = false) })
        assertEquals(worlds.toList(), worlds.filter { isWorldUnlocked(it, unlockAll = true) })
    }
}
