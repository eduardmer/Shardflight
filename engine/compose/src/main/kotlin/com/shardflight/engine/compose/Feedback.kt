package com.shardflight.engine.compose

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Handler
import android.os.HandlerThread
import android.os.Process
import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import com.shardflight.engine.GameEvent

/** Receives game events so the host app decides how they sound and feel. */
fun interface GameFeedback {
    fun onEvent(event: GameEvent)
}

val NoFeedback = GameFeedback { }

/** Simple built-in feedback: short sound clips and a vibration on hits. Placeholder until real sound effects exist. */
@Composable
fun rememberDeviceFeedback(sound: Boolean, vibration: Boolean): GameFeedback {
    val haptics = LocalHapticFeedback.current
    val context = LocalContext.current.applicationContext
    val sounds = remember(context) { SoundPlayer(context) }
    DisposableEffect(sounds) { onDispose { sounds.release() } }
    val soundOn by rememberUpdatedState(sound)
    val vibrationOn by rememberUpdatedState(vibration)
    return remember(sounds, haptics) {
        GameFeedback { event ->
            if (soundOn) sounds.play(event)
            if (vibrationOn && (event == GameEvent.Lost || event == GameEvent.Shield)) {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        }
    }
}

/**
 * Plays preloaded clips. Audio calls can block their caller, so they all run on a separate thread
 * to keep taps from stalling the frame.
 */
private class SoundPlayer(context: Context) {
    private val thread = HandlerThread("game-sounds", Process.THREAD_PRIORITY_AUDIO).apply { start() }
    private val handler = Handler(thread.looper)
    private val pool = SoundPool.Builder()
        .setMaxStreams(4)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()

    // Loading is asynchronous. A clip that is not ready yet is skipped by the pool.
    private val flap = pool.load(context, R.raw.engine_flap, 1)
    private val pickup = pool.load(context, R.raw.engine_pickup, 1)
    private val shield = pool.load(context, R.raw.engine_shield, 1)
    private val stageUp = pool.load(context, R.raw.engine_stage_up, 1)
    private val won = pool.load(context, R.raw.engine_won, 1)
    private val lost = pool.load(context, R.raw.engine_lost, 1)

    fun play(event: GameEvent) {
        val clip = when (event) {
            GameEvent.Flap -> flap
            GameEvent.Pickup -> pickup
            GameEvent.Shield -> shield
            is GameEvent.StageUp -> stageUp
            GameEvent.Won -> won
            GameEvent.Lost -> lost
        }
        // Drop a flap that has not started yet, so fast tapping never builds up a backlog.
        handler.removeCallbacksAndMessages(FLAP)
        val token = if (event == GameEvent.Flap) FLAP else null
        handler.postAtTime({ pool.play(clip, VOLUME, VOLUME, 1, 0, 1f) }, token, SystemClock.uptimeMillis())
    }

    fun release() {
        handler.post { pool.release() }
        thread.quitSafely()
    }

    private companion object {
        const val VOLUME = 0.35f
        val FLAP = Any()
    }
}
