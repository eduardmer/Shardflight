package com.shardflight.story

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.shardflight.designsystem.BigButton
import com.shardflight.designsystem.BirdImage
import com.shardflight.designsystem.BirdStyle
import com.shardflight.designsystem.Birds
import com.shardflight.designsystem.Overlay
import com.shardflight.designsystem.Panel
import com.shardflight.designsystem.PauseButton
import com.shardflight.designsystem.Sf
import com.shardflight.designsystem.StarIcon
import com.shardflight.engine.RunState
import com.shardflight.engine.compose.GameCanvas
import com.shardflight.engine.compose.GameFeedback
import com.shardflight.engine.compose.LocalPlayLog
import com.shardflight.engine.compose.ReadyCard
import com.shardflight.engine.compose.StageBanner
import com.shardflight.engine.compose.rememberGameFrames
import com.shardflight.story.rules.Challenge
import com.shardflight.story.rules.LevelSpec
import com.shardflight.story.rules.StoryGame
import com.shardflight.story.rules.StoryRecorder

/** One story level with its HUD, pause menu and results. [initial] starts from a run you prepared, for example for store screenshots. */
@Composable
fun StoryPlayScreen(
    spec: LevelSpec,
    hero: BirdStyle,
    feedback: GameFeedback,
    hasNext: Boolean,
    nextLabel: String = "Next level",
    onWin: (stars: Int, collected: Int) -> Unit,
    onNext: () -> Unit,
    onExit: () -> Unit,
    initial: StoryGame? = null,
) {
    var runId by remember(spec) { mutableIntStateOf(0) }
    val look = Looks[spec.worldIndex]
    val game = remember(spec, runId) { if (runId == 0 && initial != null) initial else StoryGame(spec) }
    var paused by remember(game) { mutableStateOf(false) }
    var showResult by remember(game) { mutableStateOf(false) }
    val playLog = LocalPlayLog.current
    val recorder = remember(game) { playLog?.let { StoryRecorder(game, System.currentTimeMillis()) } }
    val frames = rememberGameFrames(game, paused || showResult, feedback) { seconds ->
        if (recorder != null && !recorder.finished) {
            recorder.frame(seconds)
            if (recorder.finished) playLog?.save(recorder.name, recorder.log())
        }
    }
    DisposableEffect(game) {
        onDispose { if (recorder != null && recorder.leave()) playLog?.save(recorder.name, recorder.log()) }
    }
    val state by remember(game) { derivedStateOf { frames.value; game.state } }
    val collected by remember(game) { derivedStateOf { frames.value; game.collected } }
    val progress by remember(game) { derivedStateOf { frames.value; (game.progress * 50).toInt() / 50f } }
    val rings by remember(game) { derivedStateOf { frames.value; game.ringsPassed } }
    val pads by remember(game) { derivedStateOf { frames.value; game.padsUsed } }
    val rescued by remember(game) { derivedStateOf { frames.value; game.rescued } }
    val flipped by remember(game) { derivedStateOf { frames.value; game.gravitySign < 0f && game.state == RunState.Playing } }
    val ended by remember(game) {
        derivedStateOf {
            frames.value
            val wait = if (game.state == RunState.Won) 0.5f else 0.65f
            (game.state == RunState.Won || game.state == RunState.Lost) && game.time - game.endedAt > wait
        }
    }
    val win by rememberUpdatedState(onWin)
    LaunchedEffect(ended) {
        if (ended && !showResult) {
            showResult = true
            if (game.state == RunState.Won) win(game.starsEarned(), game.collected)
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        if (game.state == RunState.Playing) paused = true
    }
    BackHandler {
        if (paused || showResult || game.state == RunState.Ready) onExit() else paused = true
    }

    Box(Modifier.fillMaxSize()) {
        GameCanvas(game, frames, look.top, onTap = { game.tap(); recorder?.tap() }) { drawStoryLevel(it, hero) }
        Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            if (state != RunState.Ready) {
                Column(Modifier.align(Alignment.TopCenter).padding(top = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$collected", style = HudText, fontSize = 46.sp, fontWeight = FontWeight.Bold)
                    val left = spec.starTarget - collected
                    Text(
                        when {
                            left > 1 -> "$left more Sky Stars"
                            left == 1 -> "1 more Sky Star"
                            else -> "Star goal reached"
                        },
                        style = HudText,
                        color = if (left > 0) Color.White else Light.Gold,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Column(Modifier.align(Alignment.TopStart).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.size(96.dp, 14.dp).background(Color(0x6B000000), RoundedCornerShape(7.dp)).padding(3.dp)) {
                        Box(Modifier.fillMaxHeight().fillMaxWidth(progress.coerceIn(0.06f, 1f)).background(look.lip, RoundedCornerShape(5.dp)))
                    }
                    when (spec.challenge) {
                        Challenge.Rings -> HudCount("$rings/${game.rings.size}") {
                            Box(Modifier.size(14.dp).border(2.dp, Light.Gold, CircleShape))
                        }
                        Challenge.Pads -> HudCount("$pads/${game.padsTotal}") {
                            Box(Modifier.size(16.dp, 9.dp).background(Color(0xFFFFF3DD), RoundedCornerShape(4.dp)))
                        }
                        Challenge.Rescue -> HudCount(if (rescued) "Rescued" else "Find the chick") {
                            BirdImage(Birds.Chick, 24.dp, Modifier.alpha(if (rescued) 1f else 0.5f))
                        }
                        else -> Unit
                    }
                }
            }
            if (!showResult && state != RunState.Won && state != RunState.Lost) {
                PauseButton({ paused = true }, Modifier.align(Alignment.TopEnd).padding(14.dp))
            }
            if (flipped) StageBanner("Gravity flipped", Modifier.align(Alignment.TopCenter).padding(top = 130.dp))
            if (state == RunState.Ready) {
                val tip = spec.note.ifEmpty { "Collect ${spec.starTarget} Sky Stars. Your shield saves you once." }
                ReadyCard(spec.name, "Tap to flap", tip, Modifier.align(Alignment.Center))
            }
        }
        if (paused && !showResult) {
            Overlay {
                Panel {
                    Text("Paused", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Sf.Ink)
                    BigButton("Resume", { paused = false })
                    BigButton("Restart", { runId++ }, color = Sf.Cream, contentColor = Sf.Ink)
                    BigButton("Leave", onExit, color = Sf.Cream, contentColor = Sf.Ink)
                }
            }
        }
        if (showResult) {
            val won = game.state == RunState.Won
            val stars = game.starsEarned()
            Overlay {
                Panel {
                    if (won) BirdImage(hero, 100.dp, Modifier.offset(y = (-6).dp))
                    Text(if (won) "Level complete" else "Oh no!", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Sf.Ink)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { repeat(3) { StarIcon(it < stars, width = 40.dp) } }
                    Text("${game.collected} of ${game.totalStars} Sky Stars, you needed ${spec.starTarget}", color = Sf.Ink, fontWeight = FontWeight.Bold)
                    Text("Third star: ${spec.challengeText}", color = Sf.InkSoft, fontSize = 14.sp, textAlign = TextAlign.Center)
                    when (spec.challenge) {
                        Challenge.Rings -> Text("Rings: ${game.ringsPassed} of ${game.rings.size}", color = Sf.InkSoft, fontSize = 14.sp)
                        Challenge.Pads -> Text("Bounces: ${game.padsUsed} of ${game.padsTotal}", color = Sf.InkSoft, fontSize = 14.sp)
                        Challenge.Rescue -> Text(if (game.rescued) "You rescued the chick!" else "The chick is still hiding", color = Sf.InkSoft, fontSize = 14.sp)
                        else -> Unit
                    }
                    Text(if (won) "+${game.collected * 5} coins" else game.endMessage, color = Sf.InkSoft, fontSize = 14.sp)
                    if (won && hasNext) BigButton(nextLabel, onNext)
                    BigButton("Play again", { runId++ }, color = if (won && hasNext) Sf.Cream else Sf.Sun, contentColor = if (won && hasNext) Sf.Ink else Sf.SunInk)
                    BigButton("Level path", onExit, color = Sf.Cream, contentColor = Sf.Ink)
                }
            }
        }
    }
}

/** White text that stays readable when a wall passes behind it. */
private val HudText = TextStyle(color = Color.White, shadow = Shadow(Color(0xBF080519), blurRadius = 16f))

/** Progress on the level's own challenge, under the progress bar. */
@Composable
private fun HudCount(text: String, icon: @Composable () -> Unit) {
    Row(
        Modifier.background(Color(0x6B000000), RoundedCornerShape(14.dp)).padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        icon()
        Text(text, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.White)
    }
}
