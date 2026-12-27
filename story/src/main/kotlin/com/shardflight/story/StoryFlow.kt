package com.shardflight.story

import android.app.Activity
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.shardflight.designsystem.BirdStyle
import com.shardflight.engine.compose.GameFeedback
import com.shardflight.progress.KeyValueStore
import com.shardflight.story.rules.LevelCatalog
import kotlinx.coroutines.launch

private sealed interface StoryScreen {
    data class Scenes(val slides: List<Slide>, val then: StoryScreen, val marks: String? = null) : StoryScreen
    data object Map : StoryScreen
    data class Levels(val world: Int) : StoryScreen
    data class Play(val level: Int) : StoryScreen
}

/**
 * The whole story mode as one composable: story scenes, sky map, level path and levels.
 * Progress is saved in [store] under keys that start with "story.", so another app can host it as is.
 */
@Composable
fun StoryFlow(
    store: KeyValueStore,
    hero: BirdStyle,
    feedback: GameFeedback,
    onCoinsEarned: (Int) -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val progress = remember(store) { StoryProgress(store) }
    val seenIntro by progress.seenIntro.collectAsState<Boolean, Boolean?>(initial = null)
    val seenWorlds by progress.seenWorlds.collectAsState(initial = emptySet())
    val stars by progress.stars.collectAsState(initial = emptyMap())
    val scope = rememberCoroutineScope()
    LightStatusIcons()
    var screen by remember { mutableStateOf<StoryScreen?>(null) }

    LaunchedEffect(seenIntro) {
        val seen = seenIntro ?: return@LaunchedEffect
        if (screen == null) {
            screen = if (seen) StoryScreen.Map else StoryScreen.Scenes(Slides.intro, StoryScreen.Map, marks = "intro")
        }
    }

    BackHandler(enabled = screen != null) {
        screen = when (val s = screen) {
            is StoryScreen.Scenes -> s.then
            is StoryScreen.Levels -> StoryScreen.Map
            is StoryScreen.Play -> StoryScreen.Levels(LevelCatalog.level(s.level)?.worldIndex ?: 0)
            else -> {
                onExit()
                s
            }
        }
    }

    Box(modifier.fillMaxSize().background(Light.Night)) {
        when (val s = screen) {
            null -> Unit
            is StoryScreen.Scenes -> SceneScreen(s.slides, hero) {
                when (val m = s.marks) {
                    null -> Unit
                    "intro" -> scope.launch { progress.markIntroSeen() }
                    else -> scope.launch { progress.markWorldSeen(m) }
                }
                screen = s.then
            }
            StoryScreen.Map -> SkyMapScreen(
                stars = stars,
                hero = hero,
                onBack = onExit,
                onVillage = { screen = StoryScreen.Scenes(Slides.intro, StoryScreen.Map) },
                onWorld = { world -> screen = openWorld(world, seenWorlds) },
            )
            is StoryScreen.Levels -> LevelPathScreen(
                world = LevelCatalog.worlds[s.world],
                stars = stars,
                hero = hero,
                onBack = { screen = StoryScreen.Map },
                onPlay = { screen = StoryScreen.Play(it.number) },
            )
            is StoryScreen.Play -> {
                val spec = LevelCatalog.level(s.level)
                if (spec == null) {
                    screen = StoryScreen.Map
                } else {
                    val world = spec.worldIndex
                    val lastOfWorld = spec.number == LevelCatalog.worlds[world].levels.last().number
                    val nextWorld = LevelCatalog.worlds.getOrNull(world + 1)
                    StoryPlayScreen(
                        spec = spec,
                        hero = hero,
                        feedback = feedback,
                        hasNext = true,
                        nextLabel = if (lastOfWorld) "See the ending" else "Next level",
                        onWin = { earned, collected ->
                            scope.launch { progress.recordStars(spec.number, earned) }
                            onCoinsEarned(collected * 5)
                        },
                        onNext = {
                            screen = if (lastOfWorld) {
                                val after = if (nextWorld != null) openWorld(nextWorld.index, seenWorlds) else StoryScreen.Map
                                StoryScreen.Scenes(Slides.worldDone(world, nextWorld?.name), after)
                            } else {
                                StoryScreen.Play(spec.number + 1)
                            }
                        },
                        onExit = { screen = StoryScreen.Levels(world) },
                    )
                }
            }
        }
    }
}

/** The world's level path, after its opening scene the first time. */
private fun openWorld(world: Int, seen: Set<String>): StoryScreen {
    val spec = LevelCatalog.worlds[world]
    val levels = StoryScreen.Levels(world)
    return if (spec.id in seen) levels else StoryScreen.Scenes(Slides.worldIntro(world), levels, marks = spec.id)
}

/** Turns the clock and battery icons white for as long as a dark screen is open. */
@Composable
fun LightStatusIcons() {
    val view = LocalView.current
    DisposableEffect(view) {
        val window = generateSequence(view.context) { (it as? ContextWrapper)?.baseContext }
            .filterIsInstance<Activity>().firstOrNull()?.window
        val bars = window?.let { WindowCompat.getInsetsController(it, view) }
        val before = bars?.isAppearanceLightStatusBars
        bars?.isAppearanceLightStatusBars = false
        onDispose { if (before != null) bars.isAppearanceLightStatusBars = before }
    }
}
