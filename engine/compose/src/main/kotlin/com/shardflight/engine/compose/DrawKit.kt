package com.shardflight.engine.compose

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.shardflight.engine.World
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Small drawing helpers shared by the game renderers. */
fun DrawScope.glow(cx: Float, cy: Float, radius: Float, color: Color) {
    if (radius <= 0.5f) return
    drawCircle(
        brush = Brush.radialGradient(listOf(color, color.copy(alpha = 0f)), center = Offset(cx, cy), radius = radius),
        radius = radius,
        center = Offset(cx, cy),
    )
}

fun DrawScope.oval(cx: Float, cy: Float, rx: Float, ry: Float, color: Color, alpha: Float = 1f) {
    drawOval(color, Offset(cx - rx, cy - ry), Size(rx * 2f, ry * 2f), alpha = alpha)
}

fun DrawScope.roundBox(x: Float, y: Float, w: Float, h: Float, r: Float, color: Color, alpha: Float = 1f) {
    drawRoundRect(color, Offset(x, y), Size(w, h), CornerRadius(r, r), alpha = alpha)
}

fun DrawScope.starShape(cx: Float, cy: Float, r: Float, color: Color, alpha: Float = 1f) {
    val p = Path()
    for (i in 0 until 10) {
        val a = -PI / 2 + i * PI / 5
        val rr = if (i % 2 == 1) r * 0.45f else r
        val px = cx + cos(a).toFloat() * rr
        val py = cy + sin(a).toFloat() * rr
        if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
    }
    p.close()
    drawPath(p, color, alpha = alpha)
}

/** Paints a full-height background, including the extra space on tall screens. */
fun DrawScope.fillWorld(color: Color) {
    drawRect(color, Offset(0f, -World.HEIGHT), Size(World.WIDTH, World.HEIGHT * 3f))
}

/** Quadratic curve written as a cubic, from the current point (x0, y0). */
fun Path.quadFrom(x0: Float, y0: Float, cx: Float, cy: Float, x: Float, y: Float) {
    cubicTo(
        x0 + 2f / 3f * (cx - x0), y0 + 2f / 3f * (cy - y0),
        x + 2f / 3f * (cx - x), y + 2f / 3f * (cy - y),
        x, y,
    )
}

/** Fixed pseudo-random star field in world units. */
class StarField(count: Int, seed: Int, height: Float = World.FLOOR) {
    val stars: List<Triple<Float, Float, Float>> = run {
        val r = kotlin.random.Random(seed)
        List(count) { Triple(r.nextFloat() * World.WIDTH, r.nextFloat() * height, r.nextFloat() * 1.4f + 0.3f) }
    }
}
