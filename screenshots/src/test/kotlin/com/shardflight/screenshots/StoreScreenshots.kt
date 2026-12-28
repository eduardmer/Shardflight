package com.shardflight.screenshots

import androidx.activity.OnBackPressedDispatcher
import androidx.activity.OnBackPressedDispatcherOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import com.shardflight.designsystem.Birds
import com.shardflight.designsystem.PauseButton
import com.shardflight.designsystem.ShardflightTheme
import com.shardflight.engine.EndlessGame
import com.shardflight.engine.RunState
import com.shardflight.engine.World
import com.shardflight.engine.compose.GameFeedback
import com.shardflight.mode.echo.EchoMothGame
import com.shardflight.mode.echo.rules.EchoGame
import com.shardflight.mode.ember.EmberDriftGame
import com.shardflight.mode.ember.rules.EmberGame
import com.shardflight.mode.tick.TickwingGame
import com.shardflight.mode.tick.rules.TickGame
import com.shardflight.story.SkyMapScreen
import com.shardflight.story.StoryPlayScreen
import com.shardflight.story.rules.LevelCatalog
import com.shardflight.story.rules.StoryGame
import kotlin.math.abs
import org.junit.Rule
import org.junit.Test

/** Phone screenshots: 1080 x 1920 at phone density. */
class PhoneScreenshots : StoreScreenshots("phone", dpi = 440)

/** 7-inch tablet screenshots: 1080 x 1920 laid out as a 600 dp wide tablet. */
class Tablet7Screenshots : StoreScreenshots("tablet7", dpi = 288)

/** 10-inch tablet screenshots: 1080 x 1920 laid out as an 800 dp wide tablet. */
class Tablet10Screenshots : StoreScreenshots("tablet10", dpi = 216)

/**
 * Play Store screenshots, drawn by the real game screens at 1080 x 1920 (9:16).
 * Each game is played by a small bot first, so the picture shows a run in progress.
 */
abstract class StoreScreenshots(private val prefix: String, dpi: Int) {
    @get:Rule
    val paparazzi = Paparazzi(
        // Paparazzi shrinks images over 1000 px, so each screen is drawn as four 540 x 960 quarters
        // of a 1080 x 1920 layout and joined afterwards (see tools/join_screenshots.py).
        deviceConfig = DeviceConfig.PIXEL_5.copy(
            screenWidth = QUARTER_W,
            screenHeight = QUARTER_H,
            xdpi = dpi,
            ydpi = dpi,
            density = Density.create(dpi),
            softButtons = false,
        ),
        theme = "android:Theme.Material.Light.NoActionBar",
        maxPercentDifference = 100.0,
    )

    private val quiet = GameFeedback { }

    @Test
    fun storyMap() = shot("1_story_map") {
        val stars = (1..10).associateWith { 3 } + (11..14).associateWith { if (it % 2 == 0) 2 else 3 }
        SkyMapScreen(stars = stars, hero = Birds.Pip, onBack = {}, onVillage = {}, onWorld = {})
    }

    @Test
    fun storyLevel() {
        val spec = LevelCatalog.bubbleOcean.levels[8]
        val game = playStory(StoryGame(spec)) { g ->
            g.progress > 0.3f && g.hazards.any { it.x > g.x + 70f && it.x < World.WIDTH - 30f } &&
                g.pickups.any { !it.taken && it.x > g.x + 20f && it.x < World.WIDTH - 20f }
        }
        shot("2_story_bubble_ocean") {
            StoryPlayScreen(
                spec = spec, hero = Birds.Pip, feedback = quiet, hasNext = true,
                onWin = { _, _ -> }, onNext = {}, onExit = {}, initial = remember { game.copy() },
            )
        }
    }

    @Test
    fun echoMoth() {
        val game = playEndless(seeds = 1L..300L, make = ::EchoGame, minScore = 14) { g -> g.time - g.lastTap in 0.12f..0.2f }
        shot("3_endless_echo_moth") { endless { EchoMothGame(game, paused = true, feedback = quiet, onRunEnded = {}) } }
    }

    @Test
    fun emberDrift() {
        val game = playEndless(seeds = 1L..300L, make = ::EmberGame, minScore = 12, ember = true) { g ->
            g.pickups.any { !it.taken && it.x > g.x + 40f && it.x < World.WIDTH - 30f }
        }
        shot("4_endless_ember_drift") { endless { EmberDriftGame(game, paused = true, feedback = quiet, onRunEnded = {}) } }
    }

    @Test
    fun tickwing() {
        val game = playEndless(seeds = 1L..300L, make = ::TickGame, minScore = 12) { g -> g.time - g.lastTap < 0.15f }
        shot("5_endless_tickwing") { endless { TickwingGame(game, paused = true, feedback = quiet, onRunEnded = {}) } }
    }

    /** The endless screen as the app shows it: the game with the pause button on top. */
    @Composable
    private fun endless(game: @Composable () -> Unit) {
        Box(Modifier.fillMaxSize()) {
            game()
            PauseButton({}, Modifier.align(Alignment.TopEnd).windowInsetsPadding(WindowInsets.safeDrawing).padding(14.dp))
        }
    }

    private fun shot(name: String, content: @Composable () -> Unit) {
        for (quarter in 0 until 4) {
            paparazzi.snapshot("${prefix}_${name}_q$quarter") {
                val lifecycle = LocalLifecycleOwner.current.lifecycle
                val back = remember {
                    object : OnBackPressedDispatcherOwner {
                        override val onBackPressedDispatcher = OnBackPressedDispatcher()
                        override val lifecycle: Lifecycle get() = lifecycle
                    }
                }
                val density = LocalDensity.current
                val (w, h) = with(density) { QUARTER_W.toDp() to QUARTER_H.toDp() }
                CompositionLocalProvider(LocalOnBackPressedDispatcherOwner provides back) {
                    ShardflightTheme {
                        Box(Modifier.fillMaxSize().clipToBounds()) {
                            Box(
                                Modifier
                                    .wrapContentSize(Alignment.TopStart, unbounded = true)
                                    .offset(x = -w * (quarter % 2), y = -h * (quarter / 2))
                                    .requiredSize(w * 2, h * 2),
                            ) { content() }
                        }
                    }
                }
            }
        }
    }

    /** Plays endless runs with a simple bot until one passes [minScore], then stops at a moment that [looksGood]. */
    private fun <G : EndlessGame> playEndless(
        seeds: LongRange,
        make: (Long) -> G,
        minScore: Int,
        ember: Boolean = false,
        looksGood: (G) -> Boolean,
    ): G {
        for (seed in seeds) {
            val g = make(seed)
            g.tap()
            var steps = 0
            while (g.state == RunState.Playing && steps < 120 * 300) {
                val gate = g.obstacles.firstOrNull { it.x + it.width + g.radius > g.x }
                val pickup = if (ember) g.pickups.firstOrNull { !it.taken && it.x > g.x - 8f } else null
                val target = when {
                    pickup != null && (gate == null || pickup.x < gate.x) -> pickup.y
                    gate != null -> gate.centerY
                    else -> World.HEIGHT * 0.45f
                }
                if (g.vy > 0f && g.y > target + 12f && g.time - g.lastTap > 0.18f) g.tap()
                g.step(World.STEP)
                steps++
                if (g.score >= minScore && g.state == RunState.Playing && clearOfWalls(g) && looksGood(g)) {
                    g.drainEvents { }
                    return g
                }
            }
        }
        error("No run reached $minScore points")
    }

    private fun clearOfWalls(g: EndlessGame): Boolean {
        val near = g.obstacles.firstOrNull { it.x + it.width > g.x - 20f } ?: return true
        val inside = g.x > near.x - 30f && g.x < near.x + near.width + 30f
        return !inside || abs(g.y - near.centerY) < near.gap / 2f - g.radius - 12f
    }

    private fun wantsTap(g: StoryGame): Boolean {
        val next = g.obstacles.firstOrNull { it.x + it.width > g.x - 14f }
        val t = (next?.centerY ?: (World.HEIGHT / 2f)) + 10f * g.gravitySign
        return if (g.gravitySign > 0f) g.y > t && g.vy > -60f else g.y < t && g.vy < 60f
    }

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

    /** Plays a story level with the look-ahead bot from the story tests until [looksGood]. */
    private fun playStory(game: StoryGame, looksGood: (StoryGame) -> Boolean): StoryGame {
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
            if (game.hits == 0 && game.time - game.lastTap > 0.1f && looksGood(game)) {
                game.drainEvents { }
                return game
            }
        }
        error("The story bot never reached a good moment")
    }

    protected companion object {
        const val QUARTER_W = 540
        const val QUARTER_H = 960
    }
}
