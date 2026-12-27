package com.shardflight.story

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import com.shardflight.designsystem.Sf
import com.shardflight.engine.compose.glow
import com.shardflight.engine.compose.quadFrom
import com.shardflight.engine.compose.roundBox

/** Shared illustration pieces for story scenes, the sky map and the level path. */
internal object Art {
    val Lamp = Color(0xFFFFE7A0)
    val Shard = Color(0xFFFFD76A)
    val ShardEdge = Color(0xFFFFF3C0)
    val Trunk = Color(0xFFA8754C)
    val TreeDark = Color(0xFF6FC06C)
    val TreeLight = Color(0xFF86CF84)
    val Branch = Color(0xFF8A5A3A)
}

internal fun mute(c: Color, locked: Boolean): Color = if (locked) lerp(c, Color(0xFFB9BFCC), 0.7f) else c

/** Floating island: a rounded rock with a flat top, centred at (cx, cy). */
internal fun DrawScope.island(cx: Float, cy: Float, rx: Float, top: Color, side: Color) {
    val k = rx / 156f
    val left = cx - rx
    val right = cx + rx
    val p = Path().apply {
        moveTo(left, cy)
        quadFrom(left, cy, cx, cy - 44f * k, right, cy)
        quadFrom(right, cy, right - 26f * k, cy + 66f * k, cx, cy + 86f * k)
        quadFrom(cx, cy + 86f * k, left + 26f * k, cy + 66f * k, left, cy)
        close()
    }
    drawPath(p, side)
    drawOval(top, Offset(cx - rx, cy - 28f * k), Size(rx * 2f, 56f * k))
}

internal fun DrawScope.house(x: Float, y: Float, roof: Color) {
    roundBox(x, y, 34f, 28f, 7f, Sf.Cream)
    val r = Path().apply { moveTo(x - 4f, y + 4f); lineTo(x + 17f, y - 14f); lineTo(x + 38f, y + 4f); close() }
    drawPath(r, roof)
    roundBox(x + 12f, y + 12f, 10f, 16f, 4f, Sf.Wood)
}

internal fun DrawScope.lantern(x: Float, y: Float, glowRadius: Float, cracked: Boolean) {
    if (glowRadius > 0f) glow(x, y, glowRadius, Art.Lamp.copy(alpha = 0.9f))
    roundBox(x - 4f, y + 18f, 8f, 80f, 3f, Sf.Ink)
    roundBox(x - 20f, y - 22f, 40f, 44f, 12f, Sf.Cream)
    drawRoundRect(
        Sf.Ink, Offset(x - 20f, y - 22f), Size(40f, 44f),
        androidx.compose.ui.geometry.CornerRadius(12f, 12f), style = Stroke(3f),
    )
    drawLine(Sf.Ink, Offset(x - 12f, y - 30f), Offset(x + 12f, y - 30f), strokeWidth = 4f, cap = StrokeCap.Round)
    if (cracked) {
        val c = Path().apply { moveTo(x - 6f, y - 18f); lineTo(x, y - 8f); lineTo(x - 5f, y - 1f); lineTo(x + 3f, y + 9f) }
        drawPath(c, Sf.Ink, style = Stroke(2f))
    }
    drawCircle(Sf.Sun, 5f, Offset(x, y))
}

internal fun DrawScope.shard(x: Float, y: Float, k: Float, degrees: Float, glowRadius: Float = 22f) {
    withTransform({
        translate(x, y)
        rotate(degrees, Offset.Zero)
        scale(k, k, Offset.Zero)
    }) {
        glow(0f, 0f, glowRadius, Art.Lamp)
        val p = Path().apply { moveTo(0f, -14f); lineTo(9f, 0f); lineTo(0f, 14f); lineTo(-9f, 0f); close() }
        drawPath(p, Art.Shard)
        drawPath(p, Art.ShardEdge, style = Stroke(2f))
    }
}

internal fun DrawScope.tree(x: Float, y: Float, k: Float, locked: Boolean = false) {
    withTransform({
        translate(x, y)
        scale(k, k, Offset.Zero)
    }) {
        roundBox(-6f, 0f, 12f, 70f, 5f, mute(Art.Trunk, locked))
        drawCircle(mute(Art.TreeDark, locked), 34f, Offset(0f, -6f))
        drawCircle(mute(Art.TreeLight, locked), 22f, Offset(-24f, 10f))
        drawCircle(mute(Art.TreeLight, locked), 22f, Offset(24f, 10f))
        drawCircle(mute(Sf.Pink, locked), 5f, Offset(6f, -20f))
    }
}

internal fun DrawScope.cloud(x: Float, y: Float, k: Float, alpha: Float = 0.9f) {
    drawCircle(Color.White, 20f * k, Offset(x, y), alpha = alpha)
    drawCircle(Color.White, 26f * k, Offset(x + 24f * k, y - 8f * k), alpha = alpha)
    drawCircle(Color.White, 18f * k, Offset(x + 52f * k, y + 2f * k), alpha = alpha)
}

internal fun DrawScope.whirlwind(alpha: Float = 0.9f) {
    val spiral = Path().apply {
        moveTo(276f, 62f)
        cubicTo(298f, 36f, 340f, 52f, 332f, 80f)
        cubicTo(326f, 104f, 288f, 106f, 286f, 86f)
        cubicTo(285f, 72f, 308f, 70f, 310f, 82f)
    }
    drawPath(spiral, Color(0xFFE9E2FF), alpha = alpha, style = Stroke(10f, cap = StrokeCap.Round))
    drawCircle(Color(0xFFF2EEFF), 30f, Offset(298f, 70f), alpha = 0.85f * alpha)
    drawCircle(Sf.Galaxy, 4f, Offset(288f, 66f))
    drawCircle(Sf.Galaxy, 4f, Offset(306f, 66f))
    val smile = Path().apply { moveTo(289f, 80f); quadFrom(289f, 80f, 297f, 86f, 305f, 80f) }
    drawPath(smile, Sf.Galaxy, style = Stroke(3f, cap = StrokeCap.Round))
    val arms = Path().apply {
        moveTo(250f, 100f); quadFrom(250f, 100f, 270f, 110f, 260f, 128f)
        moveTo(330f, 104f); quadFrom(330f, 104f, 324f, 122f, 338f, 132f)
    }
    drawPath(arms, Color(0xFFE9E2FF), alpha = 0.7f * alpha, style = Stroke(5f, cap = StrokeCap.Round))
}

internal fun dotted(on: Float, off: Float) = PathEffect.dashPathEffect(floatArrayOf(on, off))

internal fun DrawScope.rotated(degrees: Float, px: Float, py: Float, block: DrawScope.() -> Unit) =
    rotate(degrees, Offset(px, py), block)
