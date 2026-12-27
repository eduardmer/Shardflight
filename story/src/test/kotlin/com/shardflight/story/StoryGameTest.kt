package com.shardflight.story

import com.shardflight.engine.RunState
import com.shardflight.engine.World
import com.shardflight.story.rules.LevelCatalog
import com.shardflight.story.rules.StoryGame
import com.shardflight.story.rules.ZoneKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class StoryGameTest {

    private fun target(g: StoryGame): Float {
        val next = g.obstacles.firstOrNull { it.x + it.width > g.x - 14f }
        return next?.centerY ?: (World.HEIGHT / 2f)
    }

    /** Flap when Pip drifts past the next gap's centre, in whichever way gravity pulls. */
    private fun wantsTap(g: StoryGame): Boolean {
        val t = target(g) + 10f * g.gravitySign
        return if (g.gravitySign > 0f) g.y > t && g.vy > -60f else g.y < t && g.vy < 60f
    }

    /** Plays [steps] ahead on a copy and scores how it went: higher is better. */
    private fun rollout(g: StoryGame, tapFirst: Boolean, steps: Int): Float {
        val s = g.copy()
        if (tapFirst) s.tap()
        for (i in 0 until steps) {
            if (i % 6 == 5 && wantsTap(s)) s.tap()
            val hitsBefore = s.hits
            s.step(World.STEP)
            if (s.state != RunState.Playing) return if (s.state == RunState.Won) 1e6f else i.toFloat()
            if (s.hits > hitsBefore) return i * 0.5f
        }
        return steps.toFloat()
    }

    /** A bot that looks a little ahead before each flap. Every level must be beatable by it. */
    private fun play(game: StoryGame): StoryGame {
        game.tap()
        var k = 0
        while (game.state == RunState.Playing && k < 120 * 200) {
            if (k % 6 == 0) {
                val tap = rollout(game, true, 150)
                val wait = rollout(game, false, 150)
                if (tap > wait || (tap == wait && wantsTap(game))) game.tap()
            }
            game.step(World.STEP)
            k++
        }
        return game
    }

    @Test
    fun everyStoryLevelCanBeFinished() {
        for (spec in LevelCatalog.allLevels) {
            val game = play(StoryGame(spec))
            assertEquals(RunState.Won, game.state, "level ${spec.number} ${spec.name}: ${game.endMessage}")
            assertTrue(game.starsEarned() >= 1)
        }
    }

    @Test
    fun thereAreFortyLevelsNumberedInOrder() {
        assertEquals((1..40).toList(), LevelCatalog.allLevels.map { it.number })
        LevelCatalog.worlds.forEachIndexed { i, w -> assertTrue(w.levels.all { it.worldIndex == i }) }
    }

    @Test
    fun levelsAreTheSameEveryTime() {
        for (spec in listOf(LevelCatalog.sunnyForest.levels[2], LevelCatalog.starGalaxy.levels[9])) {
            val a = StoryGame(spec)
            val b = StoryGame(spec)
            assertEquals(a.obstacles.map { it.baseY }, b.obstacles.map { it.baseY })
            assertEquals(a.hazards.map { it.y }, b.hazards.map { it.y })
        }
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
    fun gravityGateFlipsGravity() {
        val game = StoryGame(LevelCatalog.starGalaxy.levels[3])
        val gate = game.zones.first { it.kind == ZoneKind.Gravity }
        assertTrue(gate.width > 0f)
        val copy = game.copy()
        copy.tap()
        while (copy.state == RunState.Playing && !gate.covers(copy.x)) {
            if (copy.vy > 0f && copy.y > target(copy)) copy.tap()
            copy.step(World.STEP)
            gate.x = copy.zones.first { it.kind == ZoneKind.Gravity }.x
        }
        repeat(3) { copy.step(World.STEP) }
        assertEquals(-1f, copy.gravitySign)
    }

    @Test
    fun copyPlaysTheSameAsTheOriginal() {
        val a = StoryGame(LevelCatalog.bubbleOcean.levels[8])
        a.tap()
        repeat(500) { if (it % 40 == 0) a.tap(); a.step(World.STEP) }
        val b = a.copy()
        repeat(300) { a.step(World.STEP); b.step(World.STEP) }
        assertEquals(a.y, b.y)
        assertEquals(a.state, b.state)
    }

    @Test
    fun worldsOpenInOrderUnlessEverythingIsUnlocked() {
        val worlds = LevelCatalog.worlds.indices
        val forestDone = mapOf(10 to 1)
        assertEquals(listOf(0), worlds.filter { isWorldUnlocked(it, emptyMap(), unlockAll = false) })
        assertEquals(listOf(0, 1), worlds.filter { isWorldUnlocked(it, forestDone, unlockAll = false) })
        assertEquals(worlds.toList(), worlds.filter { isWorldUnlocked(it, emptyMap(), unlockAll = true) })
    }
}
