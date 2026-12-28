package com.shardflight.mode.tick

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.shardflight.engine.RunResult
import com.shardflight.engine.RunState
import com.shardflight.engine.World
import com.shardflight.engine.compose.EndlessGameScreen
import com.shardflight.engine.compose.GameFeedback
import com.shardflight.engine.compose.fillWorld
import com.shardflight.engine.compose.oval
import com.shardflight.mode.tick.rules.TickGame
import kotlin.math.cos
import kotlin.math.sin

object Tickwing {
    const val ID = TickGame.ID
    const val TITLE = "Tickwing"
    const val TAGLINE = "Time only moves while you flap."
}

private val Slow = Color(0xFF2B2A26)
private val Fast = Color(0xFF16303A)
private val Brass = Color(0xFFB98A3A)
private val BrassLight = Color(0xFFE0B45C)
private val Rivet = Color(0xFF6D4F1E)
private val Shell = Color(0xFF2F7A72)

/** Tickwing as a self-contained composable. Pass a new [runId] to start a fresh run. */
@Composable
fun TickwingGame(
    runId: Int,
    paused: Boolean,
    feedback: GameFeedback,
    onRunEnded: (RunResult) -> Unit,
    modifier: Modifier = Modifier,
) {
    val game = remember(runId) { TickGame(System.nanoTime() + runId) }
    TickwingGame(game, paused, feedback, onRunEnded, modifier)
}

/** The same screen for a run you created yourself, for example with a fixed seed or for store screenshots. */
@Composable
fun TickwingGame(
    game: TickGame,
    paused: Boolean,
    feedback: GameFeedback,
    onRunEnded: (RunResult) -> Unit,
    modifier: Modifier = Modifier,
) {
    EndlessGameScreen(
        game = game,
        title = Tickwing.TITLE,
        tagline = Tickwing.TAGLINE,
        paused = paused,
        feedback = feedback,
        letterbox = Slow,
        onRunEnded = onRunEnded,
        modifier = modifier,
        hud = { g, frames ->
            val speed by remember(g) { derivedStateOf { frames.value; (g.currentTimeScale * 10).toInt() / 10f } }
            val playing by remember(g) { derivedStateOf { frames.value; g.state != RunState.Ready } }
            if (playing) {
                Box(
                    Modifier
                        .align(Alignment.TopStart)
                        .padding(16.dp)
                        .size(96.dp, 14.dp)
                        .background(Color(0x59000000), RoundedCornerShape(7.dp))
                        .padding(3.dp),
                ) {
                    Box(Modifier.fillMaxHeight().fillMaxWidth(speed.coerceIn(0.05f, 1f)).background(BrassLight, RoundedCornerShape(5.dp)))
                }
            }
        },
    ) { drawTick(it) }
}

/** Small picture of the mode for menus. */
@Composable
fun TickwingBadge(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val s = size.minDimension / 80f
        withTransform({ scale(s, s, pivot = Offset.Zero) }) { beetle(40f, 44f, 0f, 0.6f) }
    }
}

private fun DrawScope.drawTick(g: TickGame) {
    fillWorld(lerp(Slow, Fast, g.currentTimeScale))
    for (i in 0 until 4) {
        val cx = ((i * 150f - g.worldTime * 20f) % 600f + 600f) % 600f - 60f
        val cy = 170f + i * 130f
        drawCircle(Color(0x12FFE6B4), 60f, Offset(cx, cy), style = Stroke(2f))
        for (j in 0 until 8) {
            val a = j / 8f * 6.283f + g.worldTime * 0.5f * (if (i % 2 == 1) 1f else -1f)
            drawLine(
                Color(0x12FFE6B4),
                Offset(cx + cos(a) * 60f, cy + sin(a) * 60f),
                Offset(cx + cos(a) * 72f, cy + sin(a) * 72f),
                strokeWidth = 2f,
            )
        }
    }
    for (o in g.obstacles) {
        drawRect(Brass, Offset(o.x, -400f), Size(o.width, o.top + 400f))
        drawRect(Brass, Offset(o.x, o.bottom), Size(o.width, World.FLOOR - o.bottom))
        drawRect(BrassLight, Offset(o.x, o.top - 10f), Size(o.width, 10f))
        drawRect(BrassLight, Offset(o.x, o.bottom), Size(o.width, 10f))
        for (k in 0 until 4) {
            drawCircle(Rivet, 2f, Offset(o.x + 8f + k * 14f, o.top - 5f))
            drawCircle(Rivet, 2f, Offset(o.x + 8f + k * 14f, o.bottom + 5f))
        }
    }
    drawRect(Color(0xFF2A2620), Offset(0f, World.FLOOR), Size(World.WIDTH, World.HEIGHT))
    drawRect(BrassLight, Offset(0f, World.FLOOR), Size(World.WIDTH, 3f))
    beetle(g.x, g.y, (g.vy / 1000f).coerceIn(-0.35f, 0.45f), g.worldTime)
}

private fun DrawScope.beetle(x: Float, y: Float, tilt: Float, clock: Float) {
    withTransform({
        translate(x, y)
        rotate(Math.toDegrees(tilt.toDouble()).toFloat(), Offset.Zero)
    }) {
        for (i in -1..1) {
            drawLine(Color(0xFF1D1B18), Offset(i * 5f, 8f), Offset(i * 7f, 15f + sin(clock * 20f + i) * 2f), strokeWidth = 2f)
        }
        oval(0f, 0f, 14f, 11f, Shell)
        drawLine(Color(0xFFBFE7DD), Offset(-12f, -1f), Offset(10f, -1f), strokeWidth = 1.5f)
        drawCircle(Color(0xFF1F4F4A), 6f, Offset(13f, 1f))
        drawCircle(Color.White, 2f, Offset(15f, -1f))
        rotate(Math.toDegrees((clock * 7f).toDouble()).toFloat(), Offset(-4f, -12f)) {
            drawRect(BrassLight, Offset(-5.5f, -19f), Size(3f, 7f))
            oval(-8f, -20f, 4f, 2.5f, BrassLight)
            oval(0f, -20f, 4f, 2.5f, BrassLight)
        }
    }
}
