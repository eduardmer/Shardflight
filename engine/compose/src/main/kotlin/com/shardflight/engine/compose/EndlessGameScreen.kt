package com.shardflight.engine.compose

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shardflight.engine.EndlessGame
import com.shardflight.engine.GameEvent
import com.shardflight.engine.RunRecorder
import com.shardflight.engine.RunResult
import com.shardflight.engine.RunState
import kotlinx.coroutines.delay

/**
 * The shared screen for every endless mode: the game, the score, stage banners and the ready card.
 * It calls [onRunEnded] once, shortly after the run ends, so the host can show its own results.
 */
@Composable
fun <G : EndlessGame> EndlessGameScreen(
    game: G,
    title: String,
    tagline: String,
    paused: Boolean,
    feedback: GameFeedback,
    letterbox: Color,
    onRunEnded: (RunResult) -> Unit,
    modifier: Modifier = Modifier,
    hud: @Composable BoxScope.(G, State<Long>) -> Unit = { _, _ -> },
    render: DrawScope.(G) -> Unit,
) {
    var banner by remember(game) { mutableStateOf<String?>(null) }
    val outer by rememberUpdatedState(feedback)
    val wrapped = remember(game) {
        GameFeedback { event ->
            if (event is GameEvent.StageUp) banner = event.name
            outer.onEvent(event)
        }
    }
    val playLog = LocalPlayLog.current
    val recorder = remember(game) { playLog?.let { RunRecorder(game, System.currentTimeMillis()) } }
    val frames = rememberGameFrames(game, paused, wrapped) { seconds ->
        if (recorder != null && !recorder.finished) {
            recorder.frame(seconds)
            if (recorder.finished) playLog?.save(recorder.name, recorder.log())
        }
    }
    DisposableEffect(game) {
        onDispose { if (recorder != null && recorder.leave()) playLog?.save(recorder.name, recorder.log()) }
    }
    val score by remember(game) { derivedStateOf { frames.value; game.score } }
    val state by remember(game) { derivedStateOf { frames.value; game.state } }
    val stage by remember(game) { derivedStateOf { frames.value; game.stageName } }
    val ended by remember(game) {
        derivedStateOf { frames.value; game.state == RunState.Lost && game.time - game.endedAt > 0.6f }
    }
    val report by rememberUpdatedState(onRunEnded)
    LaunchedEffect(ended) { if (ended) report(game.result()) }
    LaunchedEffect(banner) {
        if (banner != null) {
            delay(1600)
            banner = null
        }
    }

    Box(modifier.fillMaxSize()) {
        GameCanvas(game, frames, letterbox, onTap = { game.tap(); recorder?.tap() }, render = render)
        Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            if (state != RunState.Ready) {
                Column(Modifier.align(Alignment.TopCenter).padding(top = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    BasicText("$score", style = TextStyle(color = Color.White, fontSize = 46.sp, fontWeight = FontWeight.Bold))
                    BasicText(stage, style = TextStyle(color = Color(0xB3FFFFFF), fontSize = 13.sp, fontWeight = FontWeight.Bold))
                }
            }
            banner?.let { StageBanner(it, Modifier.align(Alignment.TopCenter).padding(top = 130.dp)) }
            if (state == RunState.Ready) ReadyCard(title, "Tap to start", tagline, Modifier.align(Alignment.Center))
            hud(game, frames)
        }
    }
}
