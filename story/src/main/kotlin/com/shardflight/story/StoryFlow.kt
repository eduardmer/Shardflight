package com.shardflight.story

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.shardflight.designsystem.BirdStyle
import com.shardflight.designsystem.Sf
import com.shardflight.engine.compose.GameFeedback
import com.shardflight.progress.KeyValueStore
import com.shardflight.story.rules.LevelCatalog
import com.shardflight.story.rules.WorldSpec
import kotlinx.coroutines.launch

private sealed interface StoryScreen {
    data class Scenes(val slides: List<Slide>, val then: StoryScreen, val marks: String? = null) : StoryScreen
    data object Map : StoryScreen
    data object Levels : StoryScreen
    data class EmptyWorld(val world: WorldSpec) : StoryScreen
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
    val seenForest by progress.seenForest.collectAsState(initial = false)
    val stars by progress.stars.collectAsState(initial = emptyMap())
    val scope = rememberCoroutineScope()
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
            StoryScreen.Levels, is StoryScreen.EmptyWorld, is StoryScreen.Play -> StoryScreen.Map
            else -> {
                onExit()
                s
            }
        }
    }

    Box(modifier.fillMaxSize().background(Sf.Sky)) {
        when (val s = screen) {
            null -> Unit
            is StoryScreen.Scenes -> SceneScreen(s.slides, hero) {
                when (s.marks) {
                    "intro" -> scope.launch { progress.markIntroSeen() }
                    "forest" -> scope.launch { progress.markForestSeen() }
                }
                screen = s.then
            }
            StoryScreen.Map -> SkyMapScreen(
                forestStars = stars.values.sum(),
                hero = hero,
                onBack = onExit,
                onVillage = { screen = StoryScreen.Scenes(Slides.intro, StoryScreen.Map) },
                onWorld = { world ->
                    screen = when {
                        world.levels.isEmpty() -> StoryScreen.EmptyWorld(world)
                        seenForest -> StoryScreen.Levels
                        else -> StoryScreen.Scenes(Slides.forest, StoryScreen.Levels, marks = "forest")
                    }
                },
            )
            is StoryScreen.EmptyWorld -> EmptyWorldScreen(s.world, onBack = { screen = StoryScreen.Map })
            StoryScreen.Levels -> LevelPathScreen(
                stars = stars,
                hero = hero,
                onBack = { screen = StoryScreen.Map },
                onPlay = { screen = StoryScreen.Play(it.number) },
            )
            is StoryScreen.Play -> {
                val spec = LevelCatalog.level(s.level)
                if (spec == null) {
                    screen = StoryScreen.Levels
                } else {
                    val next = LevelCatalog.level(s.level + 1)
                    StoryPlayScreen(
                        spec = spec,
                        hero = hero,
                        feedback = feedback,
                        hasNext = next != null,
                        onWin = { earned, collected ->
                            scope.launch { progress.recordStars(spec.number, earned) }
                            onCoinsEarned(collected * 5)
                        },
                        onNext = { if (next != null) screen = StoryScreen.Play(next.number) },
                        onExit = { screen = StoryScreen.Levels },
                    )
                }
            }
        }
    }
}
