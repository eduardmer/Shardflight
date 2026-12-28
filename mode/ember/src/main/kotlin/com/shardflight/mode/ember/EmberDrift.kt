package com.shardflight.mode.ember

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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.dp
import com.shardflight.engine.RunResult
import com.shardflight.engine.RunState
import com.shardflight.engine.World
import com.shardflight.engine.compose.EndlessGameScreen
import com.shardflight.engine.compose.GameFeedback
import com.shardflight.engine.compose.glow
import com.shardflight.mode.ember.rules.EmberGame

object EmberDrift {
    const val ID = EmberGame.ID
    const val TITLE = "Ember Drift"
    const val TAGLINE = "Each tap burns your spark smaller. Grab embers to grow."
}

private val SkyTop = Color(0xFF1C0710)
private val SkyBottom = Color(0xFF3A0F08)
private val Basalt = Color(0xFF2B1D1B)
private val Lava = Color(0xFFFF6A1F)
private val Fire = Color(0xFFFFB547)

/** Ember Drift as a self-contained composable. Pass a new [runId] to start a fresh run. */
@Composable
fun EmberDriftGame(
    runId: Int,
    paused: Boolean,
    feedback: GameFeedback,
    onRunEnded: (RunResult) -> Unit,
    modifier: Modifier = Modifier,
) {
    val game = remember(runId) { EmberGame(System.nanoTime() + runId) }
    EmberDriftGame(game, paused, feedback, onRunEnded, modifier)
}

/** The same screen for a run you created yourself, for example with a fixed seed or for store screenshots. */
@Composable
fun EmberDriftGame(
    game: EmberGame,
    paused: Boolean,
    feedback: GameFeedback,
    onRunEnded: (RunResult) -> Unit,
    modifier: Modifier = Modifier,
) {
    EndlessGameScreen(
        game = game,
        title = EmberDrift.TITLE,
        tagline = EmberDrift.TAGLINE,
        paused = paused,
        feedback = feedback,
        letterbox = SkyTop,
        onRunEnded = onRunEnded,
        modifier = modifier,
        hud = { g, frames ->
            val fire by remember(g) { derivedStateOf { frames.value; (g.fire * 20).toInt() / 20f } }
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
                    Box(Modifier.fillMaxHeight().fillMaxWidth(fire).background(Fire, RoundedCornerShape(5.dp)))
                }
            }
        },
    ) { drawEmber(it) }
}

/** Small picture of the mode for menus. */
@Composable
fun EmberDriftBadge(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val s = size.minDimension / 80f
        withTransform({ scale(s, s, pivot = Offset.Zero) }) { spark(40f, 40f, 12f) }
    }
}

private fun DrawScope.drawEmber(g: EmberGame) {
    drawRect(
        Brush.verticalGradient(listOf(SkyTop, SkyBottom), startY = 0f, endY = World.HEIGHT),
        Offset(0f, -World.HEIGHT), Size(World.WIDTH, World.HEIGHT * 3f),
    )
    for (o in g.obstacles) {
        drawRect(Basalt, Offset(o.x, -400f), Size(o.width, o.top + 400f))
        drawRect(Basalt, Offset(o.x, o.bottom), Size(o.width, World.FLOOR - o.bottom))
        drawRect(Lava, Offset(o.x, o.top - 5f), Size(o.width, 5f))
        drawRect(Lava, Offset(o.x, o.bottom), Size(o.width, 5f))
        if (g.isCrack(o)) glow(o.x + o.width / 2f, o.centerY, o.gap * 0.6f, Color(0x30FFAA55))
    }
    for (p in g.pickups) {
        if (p.taken) continue
        glow(p.x, p.y, 18f, Color(0xE6FFDC6E))
        drawCircle(Color(0xFFFFF2B0), EmberGame.EMBER_RADIUS, Offset(p.x, p.y))
    }
    drawRect(Color(0xFF1A0A07), Offset(0f, World.FLOOR), Size(World.WIDTH, World.HEIGHT))
    drawRect(Color(0xFFFF5A1A), Offset(0f, World.FLOOR), Size(World.WIDTH, 3f))
    for (p in g.particles) {
        val a = (p.life / p.maxLife).coerceIn(0f, 1f)
        val c = if (p.kind == EmberGame.KIND_FLAP) Color(0xFFFFCF5A) else if (p.x.toInt() % 2 == 0) Color(0xFFFF8A2B) else Color(0xFFFFD36B)
        drawRect(c, Offset(p.x - 1.5f, p.y - 1.5f), Size(3f, 3f), alpha = a)
    }
    if (!(g.state == RunState.Lost && g.size < EmberGame.MIN_SIZE)) spark(g.x, g.y, g.size)
}

private fun DrawScope.spark(x: Float, y: Float, r: Float) {
    glow(x, y, r * 2.4f, Color(0x8CFFAA3C))
    drawCircle(
        Brush.radialGradient(listOf(Color(0xFFFFFBE0), Color(0xE6FF9628)), center = Offset(x, y), radius = r),
        r, Offset(x, y),
    )
    val eye = maxOf(1.2f, r * 0.11f)
    drawCircle(Color(0xFF3A1006), eye, Offset(x + r * 0.3f, y - r * 0.15f))
    drawCircle(Color(0xFF3A1006), eye, Offset(x + r * 0.62f, y - r * 0.15f))
}
