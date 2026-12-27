package com.shardflight.engine.compose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import com.shardflight.engine.FixedStepLoop
import com.shardflight.engine.FlightGame

/**
 * Runs [game] on the display's frame clock and returns a frame counter.
 * Read the counter only inside drawing or derivedStateOf so the screen does not recompose every frame.
 */
@Composable
fun rememberGameFrames(
    game: FlightGame,
    paused: Boolean,
    feedback: GameFeedback,
    onFrame: (seconds: Float) -> Unit = {},
): State<Long> {
    val frame = remember(game) { mutableLongStateOf(0L) }
    val isPaused by rememberUpdatedState(paused)
    val currentFeedback by rememberUpdatedState(feedback)
    val currentOnFrame by rememberUpdatedState(onFrame)
    LaunchedEffect(game) {
        val loop = FixedStepLoop(game)
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                val dt = if (last == 0L) 0f else (now - last) / 1_000_000_000f
                last = now
                if (!isPaused) {
                    loop.advance(dt)
                    currentOnFrame(dt)
                }
                game.drainEvents { currentFeedback.onEvent(it) }
                frame.longValue = now
            }
        }
    }
    return frame
}
