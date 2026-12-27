package com.shardflight.story

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import com.shardflight.designsystem.BirdStyle
import com.shardflight.designsystem.Birds
import com.shardflight.designsystem.Sf
import com.shardflight.engine.compose.glow
import com.shardflight.engine.compose.quadFrom
import com.shardflight.engine.compose.roundBox
import kotlin.math.cos
import kotlin.math.sin

/* Story scenes for Bubble Ocean, Candy Kingdom and Star Galaxy, and the world endings. 360 x 400 grid. */

private val Peppermint = Color(0xFFFF6F91)

/** The rounded island ground most scenes stand on. */
private fun DrawScope.sceneGround(side: Color, top: Color, sideAlpha: Float = 1f) {
    val p = Path().apply {
        moveTo(10f, 330f)
        quadFrom(10f, 330f, 180f, 284f, 350f, 330f)
        quadFrom(350f, 330f, 320f, 400f, 180f, 418f)
        quadFrom(180f, 418f, 40f, 390f, 10f, 330f)
        close()
    }
    drawPath(p, side, alpha = sideAlpha)
    drawOval(top, Offset(10f, 300f), Size(340f, 60f))
}

internal fun DrawScope.bubble(x: Float, y: Float, r: Float) {
    drawCircle(Color.White, r, Offset(x, y), alpha = 0.18f)
    drawCircle(Color.White, r, Offset(x, y), alpha = 0.9f, style = Stroke(3f))
    drawArc(
        Color.White, 200f, 60f, false, Offset(x - r * 0.65f, y - r * 0.65f), Size(r * 1.3f, r * 1.3f),
        style = Stroke(3f, cap = StrokeCap.Round),
    )
}

internal fun DrawScope.coralTree(x: Float, y: Float, k: Float, color: Color) {
    withTransform({ translate(x, y); scale(k, k, Offset.Zero) }) {
        val stroke = Stroke(9f, cap = StrokeCap.Round)
        val p = Path().apply {
            moveTo(0f, 0f); lineTo(0f, -46f)
            moveTo(0f, -24f); lineTo(-18f, -42f); lineTo(-18f, -56f)
            moveTo(0f, -30f); lineTo(16f, -50f); lineTo(22f, -62f)
        }
        drawPath(p, color, style = stroke)
    }
}

internal fun DrawScope.lolly(x: Float, y: Float, k: Float, color: Color) {
    withTransform({ translate(x, y); scale(k, k, Offset.Zero) }) {
        roundBox(-3f, 0f, 6f, 46f, 3f, Color.White)
        drawCircle(color, 20f, Offset.Zero)
        drawCircle(Color.White, 12f, Offset.Zero, style = Stroke(4f))
        drawCircle(Color.White, 5f, Offset.Zero, style = Stroke(3f))
    }
}

private fun DrawScope.candyBar(x: Float, y: Float, w: Float, h: Float) {
    val shape = Path().apply { addRoundRect(RoundRect(x, y, x + w, y + h, CornerRadius(minOf(w, h) / 2f))) }
    clipPath(shape) {
        drawRect(Color.White, Offset(x, y), Size(w, h))
        var k = -((h + w) / 16f).toInt() - 2
        while (k * 16f < w + h + 32f) {
            val s = x + k * 16f
            val band = Path().apply { moveTo(s, y); lineTo(s + 8f, y); lineTo(s + 8f - h, y + h); lineTo(s - h, y + h); close() }
            drawPath(band, Peppermint)
            k++
        }
    }
}

internal fun DrawScope.planet(x: Float, y: Float, r: Float, color: Color, ring: Boolean) {
    drawCircle(color, r, Offset(x, y))
    if (ring) drawOval(Color.White, Offset(x - r * 1.7f, y - r * 0.45f), Size(r * 3.4f, r * 0.9f), alpha = 0.8f, style = Stroke(3f))
    drawCircle(Color.White, r * 0.22f, Offset(x - r * 0.35f, y - r * 0.3f), alpha = 0.35f)
}

private fun DrawScope.tinyStar(x: Float, y: Float, k: Float) {
    val p = Path()
    for (i in 0 until 10) {
        val a = -Math.PI / 2 + i * Math.PI / 5
        val r = (if (i % 2 == 1) 2.2f else 5f) * k
        val px = x + cos(a).toFloat() * r
        val py = y + sin(a).toFloat() * r
        if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
    }
    p.close()
    drawPath(p, Color.White)
}

private fun DrawScope.bigShard(x: Float, y: Float, half: Float, glowRadius: Float) {
    glow(x, y, glowRadius, Art.Lamp)
    val p = Path().apply { moveTo(x, y - half); lineTo(x + half * 0.64f, y); lineTo(x, y + half); lineTo(x - half * 0.64f, y); close() }
    drawPath(p, Art.Shard)
    drawPath(p, Art.ShardEdge, style = Stroke(half / 12f))
    val shine = Path().apply { moveTo(x, y - half); lineTo(x + half * 0.24f, y); lineTo(x, y + half * 0.36f); close() }
    drawPath(shine, Color(0xFFFFF6CF), alpha = 0.8f)
}

internal fun DrawScope.oceanScene(hero: BirdStyle) {
    sky(Color(0xFF5FC9D6), Color(0xFFD6F6F2))
    for ((x0, w) in listOf(60f to 40f, 210f to 30f)) {
        val ray = Path().apply { moveTo(x0, 0f); lineTo(x0 + w, 0f); lineTo(x0 + w - 2f * w - 40f, 400f); lineTo(x0 - 80f, 400f); close() }
        drawPath(ray, Color.White, alpha = 0.12f)
    }
    bubble(40f, 90f, 8f)
    bubble(320f, 60f, 10f)
    bubble(300f, 180f, 6f)
    sceneGround(Color(0xFF4BB3AE), Color(0xFFF3DFB0))
    coralTree(60f, 320f, 1f, Color(0xFFFF9E8A))
    coralTree(300f, 322f, 0.85f, Sf.Pink)
    birdAt(196f, 176f, 70f, Birds.Bubbles)
    bubble(231f, 212f, 54f)
    birdAt(60f, 200f, 80f, hero)
}

internal fun DrawScope.candyScene(hero: BirdStyle) {
    sky(Color(0xFFFFC4DC), Color(0xFFFFF0D9))
    drawCircle(Color.White, 22f, Offset(70f, 70f), alpha = 0.95f)
    drawCircle(Color.White, 28f, Offset(96f, 62f), alpha = 0.95f)
    drawCircle(Color.White, 20f, Offset(124f, 72f), alpha = 0.95f)
    sceneGround(Color(0xFFE58BB0), Color(0xFF9BE0C9))
    lolly(40f, 262f, 1f, Sf.Lavender)
    lolly(320f, 266f, 0.9f, Sf.Sun)
    candyBar(200f, 190f, 14f, 130f)
    candyBar(250f, 190f, 14f, 130f)
    candyBar(186f, 232f, 92f, 12f)
    birdAt(204f, 256f, 56f, Birds.Cherry)
    birdAt(66f, 226f, 84f, hero)
}

internal fun DrawScope.galaxyScene(hero: BirdStyle) {
    sky(Color(0xFF1D1B4A), Color(0xFF6A56B8))
    starsField(60, 3)
    drawCircle(Sf.Pink, 70f, Offset(270f, 100f), alpha = 0.18f)
    drawCircle(Sf.Aqua, 60f, Offset(80f, 160f), alpha = 0.15f)
    planet(300f, 80f, 22f, Sf.Sun, ring = true)
    planet(50f, 70f, 12f, Sf.Aqua, ring = false)
    sceneGround(Color(0xFF6E62B8), Sf.Lavender)
    bigShard(250f, 150f, 22f, 38f)
    birdAt(170f, 226f, 90f, Birds.Midnight)
    tinyStar(205f, 262f, 1f)
    tinyStar(224f, 248f, 0.7f)
    birdAt(60f, 236f, 80f, hero)
}

private val DoneColors = listOf(
    Triple(Color(0xFFBFE9B6), Color(0xFFEFFAE8), Sf.Leaf),
    Triple(Color(0xFF8FDDE3), Color(0xFFE3F8F5), Sf.Aqua),
    Triple(Color(0xFFFFD1E3), Color(0xFFFFF0D9), Sf.Pink),
    Triple(Color(0xFF2B2766), Color(0xFF6A56B8), Sf.Lavender),
)
private val DoneFriends = listOf(Birds.Chick, Birds.Bubbles, Birds.Cherry, Birds.Midnight)

/** A world's ending: its Star Shard shines and the rescued friend stands with Pip. */
internal fun DrawScope.worldDoneScene(world: Int, hero: BirdStyle) {
    val (top, bottom, ground) = DoneColors[world]
    sky(top, bottom)
    if (world == 3) starsField(50, 9)
    for (i in 0 until 8) {
        val a = i * 0.785f
        drawLine(Art.Lamp, Offset(180f, 150f), Offset(180f + cos(a) * 220f, 150f + sin(a) * 220f), strokeWidth = 10f, alpha = 0.25f)
    }
    bigShard(180f, 150f, 50f, 80f)
    sceneGround(Sf.Bark, ground, sideAlpha = 0.9f)
    birdAt(90f, 236f, 86f, hero)
    birdAt(196f, 250f, 70f, DoneFriends[world])
}
