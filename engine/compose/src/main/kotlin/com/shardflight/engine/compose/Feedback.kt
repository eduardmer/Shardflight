package com.shardflight.engine.compose

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.shardflight.engine.GameEvent

/** Receives game events so the host app decides how they sound and feel. */
fun interface GameFeedback {
    fun onEvent(event: GameEvent)
}

val NoFeedback = GameFeedback { }

/** Simple built-in feedback: short tones and a vibration on hits. Placeholder until real sound effects exist. */
@Composable
fun rememberDeviceFeedback(sound: Boolean, vibration: Boolean): GameFeedback {
    val haptics = LocalHapticFeedback.current
    val tone = remember { runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 35) }.getOrNull() }
    DisposableEffect(tone) { onDispose { tone?.release() } }
    val soundOn by rememberUpdatedState(sound)
    val vibrationOn by rememberUpdatedState(vibration)
    return remember(tone, haptics) {
        GameFeedback { event ->
            if (soundOn && tone != null) {
                when (event) {
                    GameEvent.Flap -> tone.startTone(ToneGenerator.TONE_PROP_BEEP, 25)
                    GameEvent.Pickup -> tone.startTone(ToneGenerator.TONE_PROP_ACK, 80)
                    GameEvent.Shield -> tone.startTone(ToneGenerator.TONE_PROP_PROMPT, 120)
                    is GameEvent.StageUp -> tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 150)
                    GameEvent.Won -> tone.startTone(ToneGenerator.TONE_CDMA_CONFIRM, 300)
                    GameEvent.Lost -> tone.startTone(ToneGenerator.TONE_PROP_NACK, 250)
                }
            }
            if (vibrationOn && (event == GameEvent.Lost || event == GameEvent.Shield)) {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        }
    }
}
