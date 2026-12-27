package com.shardflight.story

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.shardflight.designsystem.BirdStyle
import com.shardflight.designsystem.Sf
import com.shardflight.designsystem.birdWidthFor
import com.shardflight.designsystem.drawBird
import com.shardflight.engine.Obstacle
import com.shardflight.engine.RunState
import com.shardflight.engine.World
import com.shardflight.engine.compose.StarField
import com.shardflight.engine.compose.glow
import com.shardflight.engine.compose.roundBox
import com.shardflight.engine.compose.starShape
import com.shardflight.story.rules.StoryGame
import kotlin.math.PI
import kotlin.math.sin

private val Pollen = StarField(24, 5)
private val BranchWood = Color(0xFFA8754C)
private val BranchEdge = Color(0xFF7D5233)

internal fun DrawScope.drawForest(g: StoryGame, hero: BirdStyle) {
    drawRect(Sf.Sky, Offset(0f, -World.HEIGHT), Size(World.WIDTH, World.HEIGHT))
    drawRect(
        Brush.verticalGradient(0f to Sf.Sky, 0.8f to Sf.Cloud, startY = 0f, endY = World.HEIGHT),
        Offset.Zero, Size(World.WIDTH, World.HEIGHT),
    )
    glow(296f, 110f, 90f, Color(0xBFFFE28C))
    drawCircle(Color(0xFFFFE08A), 28f, Offset(296f, 110f))
    hills(Color(0xFFD3EFCB), 10f, 150f, World.FLOOR + 70f, g.worldTime)
    hills(Color(0xFFBFE6B6), 28f, 110f, World.FLOOR + 40f, g.worldTime)
    Pollen.stars.forEachIndexed { i, (sx, sy, d) ->
        val x = ((sx - g.worldTime * (14f + (i % 5) * 6f)) % World.WIDTH + World.WIDTH) % World.WIDTH
        drawCircle(Color.White, d + 0.6f, Offset(x, sy * 0.8f + sin(g.worldTime * 1.5f + i) * 8f), alpha = 0.75f)
    }
    for (i in 0 until 4) {
        val x = ((i * 130f - g.worldTime * 25f) % 520f + 520f) % 520f - 80f
        cloud(x, 90f + i * 70f, 1f)
    }
    for (o in g.obstacles) if (o.x < World.WIDTH + 80f && o.x > -80f) branch(o)
    if (g.finishX < World.WIDTH + 60f) finishShard(g.finishX, World.HEIGHT * 0.42f)
    for (p in g.pickups) {
        if (p.taken || p.x > World.WIDTH + 30f || p.x < -30f) continue
        glow(p.x, p.y, 22f, Color(0xB3FFD76A))
        starShape(p.x, p.y, 11f, Sf.Gold)
    }
    drawRect(Sf.Leaf, Offset(0f, World.FLOOR), Size(World.WIDTH, World.HEIGHT))
    val shift = (g.worldTime * 150f) % 22f
    var gx = -shift
    while (gx < World.WIDTH + 22f) {
        drawArc(Sf.LeafDark, 180f, 180f, true, Offset(gx - 12f, World.FLOOR - 10f), Size(24f, 24f))
        gx += 22f
    }
    for (p in g.particles) {
        val a = (p.life / p.maxLife).coerceIn(0f, 1f)
        val c = if (p.kind == StoryGame.KIND_SHIELD) Color(0xFFBFE9FF) else Sf.Sun
        drawRect(c, Offset(p.x - 2f, p.y - 2f), Size(4f, 4f), alpha = a)
    }
    heroBird(g, hero)
}

private fun DrawScope.hills(color: Color, speed: Float, radius: Float, baseY: Float, t: Float) {
    for (i in 0 until 4) {
        val x = ((i * 200f - t * speed) % 800f + 800f) % 800f - 120f
        drawArc(color, 180f, 180f, true, Offset(x - radius, baseY - radius), Size(radius * 2f, radius * 2f))
    }
}

private fun DrawScope.branch(o: Obstacle) {
    val top = o.top
    val bottom = o.bottom
    roundBox(o.x, -400f, o.width, top + 400f, 18f, BranchWood)
    roundBox(o.x, bottom, o.width, World.FLOOR - bottom + 20f, 18f, BranchWood)
    drawRoundRect(BranchEdge, Offset(o.x, -400f), Size(o.width, top + 400f), androidx.compose.ui.geometry.CornerRadius(18f, 18f), style = Stroke(3f))
    drawRoundRect(BranchEdge, Offset(o.x, bottom), Size(o.width, World.FLOOR - bottom + 20f), androidx.compose.ui.geometry.CornerRadius(18f, 18f), style = Stroke(3f))
    for (k in 1..2) {
        val lx = o.x + k * o.width / 3f
        drawLine(BranchEdge.copy(alpha = 0.4f), Offset(lx, top - 200f), Offset(lx, top - 14f), strokeWidth = 2f)
        drawLine(BranchEdge.copy(alpha = 0.4f), Offset(lx, bottom + 14f), Offset(lx, World.FLOOR), strokeWidth = 2f)
    }
    for ((yy, s) in listOf(top to -1f, bottom to 1f)) {
        drawCircle(Sf.LeafDark, 13f, Offset(o.x + 8f, yy + s * 6f))
        drawCircle(Sf.LeafDark, 13f, Offset(o.x + o.width - 8f, yy + s * 6f))
        drawCircle(Sf.Leaf, 15f, Offset(o.x + o.width / 2f, yy + s * 4f))
        drawCircle(if (o.moves) Sf.Lavender else Sf.Pink, 4f, Offset(o.x + o.width / 2f + 4f, yy + s * 2f))
    }
}

private fun DrawScope.finishShard(x: Float, y: Float) {
    glow(x, y, 90f, Color(0x99FFD76A))
    val p = Path().apply { moveTo(x, y - 34f); lineTo(x + 20f, y); lineTo(x, y + 34f); lineTo(x - 20f, y); close() }
    drawPath(p, Sf.Sun)
    val shine = Path().apply { moveTo(x, y - 20f); lineTo(x + 9f, y); lineTo(x, y + 6f); close() }
    drawPath(shine, Color(0xFFFFF8D6))
}

private fun DrawScope.heroBird(g: StoryGame, hero: BirdStyle) {
    val f = ((g.time - g.lastTap) / 0.22f).coerceIn(0f, 1f)
    val wing = if (g.state == RunState.Ready) sin(g.time * 9f) * 0.5f else (1f - f) * -1f + 0.35f
    val tilt = (g.vy / 1000f).coerceIn(-0.4f, 0.55f)
    val blink = g.invulnerable && ((g.time * 12f).toInt() % 2 == 1)
    drawBird(
        center = Offset(g.x, g.y),
        width = birdWidthFor(16f),
        style = hero,
        wingDegrees = (wing * 180f / PI).toFloat(),
        rotationDegrees = (tilt * 180f / PI).toFloat(),
        shadow = false,
        alpha = if (blink) 0.45f else 1f,
    )
    if (g.shield > 0) {
        drawCircle(Color(0x40BEEBFF), 25f, Offset(g.x, g.y))
        drawCircle(Color(0xCC78C8FF), 25f, Offset(g.x, g.y), style = Stroke(3f))
    }
}
