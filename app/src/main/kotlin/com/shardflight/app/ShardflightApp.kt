package com.shardflight.app

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.shardflight.designsystem.Birds
import com.shardflight.engine.compose.rememberDeviceFeedback
import com.shardflight.story.StoryFlow
import com.shardflight.story.StoryProgress
import kotlinx.coroutines.launch

private enum class Screen { Home, EndlessPick, EndlessPlay, Story, Flock, Settings }

@Composable
fun ShardflightApp(data: AppData) {
    var screen by rememberSaveable { mutableStateOf(Screen.Home) }
    var mode by rememberSaveable { mutableStateOf(EndlessMode.Echo) }
    val coins by data.coins.collectAsState(initial = 0)
    val sound by data.sound.collectAsState(initial = true)
    val vibration by data.vibration.collectAsState(initial = true)
    val birdIndex by data.bird.collectAsState(initial = 0)
    val story = remember(data) { StoryProgress(data.store) }
    val friends by story.friends.collectAsState(initial = setOf(Birds.Pip.id))
    val lanternLit by story.lanternLit.collectAsState(initial = false)
    val bird = Birds.flock.getOrElse(birdIndex) { Birds.Pip }.takeIf { it.id in friends } ?: Birds.Pip
    val feedback = rememberDeviceFeedback(sound, vibration)
    val scope = rememberCoroutineScope()

    BackHandler(enabled = screen != Screen.Home) {
        screen = if (screen == Screen.EndlessPlay) Screen.EndlessPick else Screen.Home
    }

    when (screen) {
        Screen.Home -> HomeScreen(
            coins = coins,
            bird = bird,
            lanternLit = lanternLit,
            onStory = { screen = Screen.Story },
            onEndless = { screen = Screen.EndlessPick },
            onFlock = { screen = Screen.Flock },
            onSettings = { screen = Screen.Settings },
        )
        Screen.EndlessPick -> EndlessPickScreen(
            data = data,
            onBack = { screen = Screen.Home },
            onPick = {
                mode = it
                screen = Screen.EndlessPlay
            },
        )
        Screen.EndlessPlay -> EndlessPlayScreen(
            mode = mode,
            data = data,
            feedback = feedback,
            onExit = { screen = Screen.EndlessPick },
        )
        Screen.Story -> StoryFlow(
            store = data.store,
            hero = bird,
            feedback = feedback,
            onCoinsEarned = { amount -> scope.launch { data.addCoins(amount) } },
            onExit = { screen = Screen.Home },
        )
        Screen.Flock -> FlockScreen(
            selected = Birds.flock.indexOf(bird),
            friends = friends,
            onSelect = { scope.launch { data.setBird(it) } },
            onBack = { screen = Screen.Home },
        )
        Screen.Settings -> SettingsScreen(
            sound = sound,
            vibration = vibration,
            onSound = { scope.launch { data.setSound(it) } },
            onVibration = { scope.launch { data.setVibration(it) } },
            onReset = { scope.launch { data.resetProgress() } },
            onBack = { screen = Screen.Home },
        )
    }
}
