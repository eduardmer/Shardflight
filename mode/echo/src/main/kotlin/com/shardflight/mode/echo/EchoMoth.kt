package com.shardflight.mode.echo

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import com.shardflight.engine.RunResult
import com.shardflight.engine.RunState
import com.shardflight.engine.World
import com.shardflight.engine.compose.EndlessGameScreen
import com.shardflight.engine.compose.GameFeedback
import com.shardflight.engine.compose.StarField
import com.shardflight.engine.compose.fillWorld
import com.shardflight.engine.compose.glow
import com.shardflight.engine.compose.oval
import com.shardflight.mode.echo.rules.EchoGame

object EchoMoth {
    const val ID = EchoGame.ID
    const val TITLE = "Echo Moth"
    const val TAGLINE = "Each tap lifts you and lights the dark cave."
}

private val CaveDark = Color(0xFF06050E)
private val CaveFloor = Color(0xFF120F22)
private val Rock = Color(0xFF788CDC)
private val RockEdge = Color(0xFFBED2FF)
private val Ring = Color(0xFFAAC8FF)
private val Wing = Color(0xFFE9DCC0)
private val Body = Color(0xFFFFF6DF)
private val Dust = StarField(70, 11)

/**
 * Echo Moth as a self-contained composable. Pass a new [runId] to start a fresh run.
 * The host app shows results and keeps scores through [onRunEnded].
 */
@Composable
fun EchoMothGame(
    runId: Int,
    paused: Boolean,
    feedback: GameFeedback,
    onRunEnded: (RunResult) -> Unit,
    modifier: Modifier = Modifier,
) {
    val game = remember(runId) { EchoGame(System.nanoTime() + runId) }
    EchoMothGame(game, paused, feedback, onRunEnded, modifier)
}

/** The same screen for a run you created yourself, for example with a fixed seed or for store screenshots. */
@Composable
fun EchoMothGame(
    game: EchoGame,
    paused: Boolean,
    feedback: GameFeedback,
    onRunEnded: (RunResult) -> Unit,
    modifier: Modifier = Modifier,
) {
    EndlessGameScreen(
        game = game,
        title = EchoMoth.TITLE,
        tagline = EchoMoth.TAGLINE,
        paused = paused,
        feedback = feedback,
        letterbox = CaveDark,
        onRunEnded = onRunEnded,
        modifier = modifier,
    ) { drawEcho(it) }
}

/** Small picture of the mode for menus. */
@Composable
fun EchoMothBadge(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val s = size.minDimension / 80f
        withTransform({ scale(s, s, pivot = Offset.Zero) }) {
            drawCircle(Ring.copy(alpha = 0.7f), 20f, Offset(36f, 40f), style = Stroke(2f))
            drawCircle(Ring.copy(alpha = 0.5f), 32f, Offset(36f, 40f), style = Stroke(2f))
            drawMoth(36f, 40f, 0f, 0.3f)
        }
    }
}

private fun DrawScope.drawEcho(g: EchoGame) {
    fillWorld(CaveDark)
    for ((sx, sy, d) in Dust.stars) {
        val x = ((sx - g.worldTime * 8f) % World.WIDTH + World.WIDTH) % World.WIDTH
        drawRect(Color(0xFF9FB4FF), Offset(x, sy), Size(d, d), alpha = 0.25f)
    }
    glow(g.x, g.y, 90f, Color(0x38FFD68C))
    for (start in g.rings) {
        drawCircle(Ring, g.ringRadius(start), Offset(g.x, g.y), alpha = g.ringAlpha(start) * 0.7f, style = Stroke(3f))
    }
    for (o in g.obstacles) {
        val a = g.visibility(o)
        rock(o.x, 0f, o.width, o.top, hanging = true, a)
        rock(o.x, o.bottom, o.width, World.FLOOR - o.bottom, hanging = false, a)
    }
    drawRect(CaveFloor, Offset(0f, World.FLOOR), Size(World.WIDTH, World.HEIGHT))
    val sinceTap = g.time - g.lastTap
    val wing = if (g.state == RunState.Ready) kotlin.math.sin(g.time * 10f) * 0.4f
    else (1f - (sinceTap / 0.22f).coerceIn(0f, 1f)) * -0.9f + 0.3f
    drawMoth(g.x, g.y, (g.vy / 900f).coerceIn(-0.4f, 0.5f), wing)
}

private fun DrawScope.rock(x: Float, y: Float, w: Float, h: Float, hanging: Boolean, alpha: Float) {
    if (h <= 0f) return
    val p = Path()
    if (hanging) {
        p.moveTo(x, y - 400f); p.lineTo(x + w, y - 400f); p.lineTo(x + w, y + h - 10f)
        p.lineTo(x + w * 0.7f, y + h); p.lineTo(x + w * 0.45f, y + h - 6f); p.lineTo(x + w * 0.2f, y + h + 2f); p.lineTo(x, y + h - 8f)
    } else {
        p.moveTo(x, y + h); p.lineTo(x, y + 8f); p.lineTo(x + w * 0.25f, y); p.lineTo(x + w * 0.5f, y + 6f)
        p.lineTo(x + w * 0.8f, y - 2f); p.lineTo(x + w, y + 9f); p.lineTo(x + w, y + h)
    }
    p.close()
    drawPath(p, Rock, alpha = alpha * 0.55f)
    drawPath(p, RockEdge, alpha = alpha, style = Stroke(2f))
}

private fun DrawScope.drawMoth(x: Float, y: Float, tilt: Float, wing: Float) {
    glow(x, y, 26f, Color(0x8CFFE6AA))
    withTransform({
        translate(x, y)
        rotate(Math.toDegrees(tilt.toDouble()).toFloat(), Offset.Zero)
    }) {
        for (side in listOf(-1f, 1f)) {
            rotate(Math.toDegrees((wing * side).toDouble()).toFloat(), Offset.Zero) {
                rotate(-17f * side, Offset(-2f, -9f * side)) { oval(-2f, -9f * side, 13f, 8f, Wing) }
            }
        }
        oval(0f, 0f, 9f, 5f, Body)
        val antenna = Path().apply {
            moveTo(7f, -2f); cubicTo(11.7f, -7.3f, 15f, -9.3f, 17f, -8f)
            moveTo(7f, 2f); cubicTo(11.7f, 7.3f, 15f, 9.3f, 17f, 8f)
        }
        drawPath(antenna, Wing, style = Stroke(1.5f, cap = StrokeCap.Round))
        drawCircle(Color(0xFF1B1630), 1.4f, Offset(6f, -1.5f))
    }
}
