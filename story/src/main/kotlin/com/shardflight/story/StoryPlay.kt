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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontWeight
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
import com.shardflight.engine.compose.ReadyCard
import com.shardflight.engine.compose.rememberGameFrames
import com.shardflight.story.rules.Challenge
import com.shardflight.story.rules.LevelSpec
import com.shardflight.story.rules.StoryGame

@Composable
internal fun StoryPlayScreen(
    spec: LevelSpec,
    hero: BirdStyle,
    feedback: GameFeedback,
    hasNext: Boolean,
    nextLabel: String = "Next level",
    onWin: (stars: Int, collected: Int) -> Unit,
    onNext: () -> Unit,
    onExit: () -> Unit,
) {
    var runId by remember(spec) { mutableIntStateOf(0) }
    val game = remember(spec, runId) { StoryGame(spec) }
    var paused by remember(game) { mutableStateOf(false) }
    var showResult by remember(game) { mutableStateOf(false) }
    val frames = rememberGameFrames(game, paused || showResult, feedback)
    val state by remember(game) { derivedStateOf { frames.value; game.state } }
    val collected by remember(game) { derivedStateOf { frames.value; game.collected } }
    val shield by remember(game) { derivedStateOf { frames.value; game.shield } }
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
        GameCanvas(game, frames, Sf.Sky) { drawStoryLevel(it, hero) }
        Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            Column(
                Modifier.align(Alignment.TopCenter).padding(top = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    Modifier.width(220.dp).height(26.dp).background(Color(0xD9FFFFFF), RoundedCornerShape(13.dp)).padding(4.dp),
                ) {
                    Box(Modifier.fillMaxHeight().fillMaxWidth(progress.coerceIn(0.02f, 1f)).background(WorldAccent[spec.worldIndex], RoundedCornerShape(9.dp)))
                    Text("${spec.number}. ${spec.name}", Modifier.align(Alignment.Center), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Sf.Ink)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        Modifier.background(Color(0xD9FFFFFF), RoundedCornerShape(14.dp)).padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        StarIcon(true, width = 18.dp)
                        Text("$collected/${spec.starTarget}", fontWeight = FontWeight.ExtraBold, color = Sf.Ink)
                    }
                    when (spec.challenge) {
                        Challenge.Rings -> HudCount(ringIcon = true, text = "$rings/${game.rings.size}")
                        Challenge.Pads -> HudCount(ringIcon = false, text = "$pads/${game.padsTotal}")
                        Challenge.Rescue -> Box(
                            Modifier.background(Color(0xD9FFFFFF), RoundedCornerShape(14.dp)).padding(horizontal = 6.dp, vertical = 2.dp),
                        ) { BirdImage(Birds.Chick, 26.dp, Modifier.alpha(if (rescued) 1f else 0.35f), shadow = false) }
                        else -> Unit
                    }
                    Box(
                        Modifier
                            .size(28.dp)
                            .background(Color(0xD9FFFFFF), CircleShape)
                            .padding(5.dp)
                            .background(if (shield > 0) Color(0xFF58B6EA) else Color(0xFFC9CFD8), CircleShape)
                            .alpha(1f),
                    )
                }
            }
            if (!showResult && state != RunState.Won && state != RunState.Lost) {
                PauseButton({ paused = true }, Modifier.align(Alignment.TopEnd).padding(14.dp))
            }
            if (flipped) {
                Text(
                    "Gravity flipped!",
                    Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 104.dp)
                        .background(Color(0xCC3C1E6E), RoundedCornerShape(13.dp))
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.sp,
                )
            }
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
                    Text("Third star: ${spec.challengeText}", color = Sf.InkSoft, fontSize = 14.sp)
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

@Composable
private fun HudCount(ringIcon: Boolean, text: String) {
    Row(
        Modifier.background(Color(0xD9FFFFFF), RoundedCornerShape(14.dp)).padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (ringIcon) {
            Box(Modifier.size(14.dp).border(3.dp, Color(0xFFE6A94B), CircleShape))
        } else {
            Box(Modifier.size(16.dp, 10.dp).background(Sf.Pink, RoundedCornerShape(5.dp)))
        }
        Text(text, fontWeight = FontWeight.ExtraBold, color = Sf.Ink)
    }
}
