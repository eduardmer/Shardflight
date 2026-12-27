# Shardflight

An original one-tap flying game for Android, built with Kotlin and Jetpack Compose.

- **Story:** Pip sets out to bring back the four Star Shards of the Sky Lantern. Sunny Forest has 10 levels with Sky Stars, a one-hit shield and three-star results. The other three worlds are on the map and come later.
- **Endless:** three flying styles, each harder in stages at 10, 25, 45 and 70 points.
  - **Echo Moth:** the cave is dark, and each tap lifts you and lights the rock for a moment.
  - **Ember Drift:** each tap burns your spark smaller. Small sparks fit narrow cracks but can burn out.
  - **Tickwing:** time only moves while you flap.

## Modules

| Module | What it holds |
| --- | --- |
| `:engine:core` | Plain Kotlin game engine: fixed-step loop, physics, collision, endless stages. No Android code. |
| `:engine:compose` | `GameCanvas`, the frame loop, shared endless screen, sound and vibration hooks. |
| `:mode:echo`, `:mode:ember`, `:mode:tick` | One endless mode each: rules, drawing and a single entry composable. |
| `:story` | Story scenes, sky map, level path, the 10 Sunny Forest levels and `StoryFlow`. |
| `:core:designsystem` | Theme, buttons, panels and the bird artwork. |
| `:core:progress` | `KeyValueStore` with a DataStore version. Each feature saves under its own key prefix. |
| `:app` | Home, navigation, My flock, Settings, coins and the code that connects everything. |

A mode or the story never depends on `:app`. They get sound, vibration and saving through parameters and report back through callbacks.

## Reusing a mode in another app

Add the module as a dependency (published package or composite build) and call its composable:

```kotlin
EchoMothGame(
    runId = runId,
    paused = paused,
    feedback = rememberDeviceFeedback(sound = true, vibration = true),
    onRunEnded = { result -> scores.save("echo", result.score) },
)
```

The story works the same way with `StoryFlow(store, hero, feedback, onCoinsEarned, onExit)`.

## Building

```
./gradlew :engine:core:test testDebugUnitTest
./gradlew :app:assembleDebug
```

CI builds a debug APK on every push to `main`; download it from the workflow run's artifacts.
