package com.shardflight.story

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import com.shardflight.designsystem.svgPath
import com.shardflight.engine.World
import com.shardflight.engine.compose.StarField
import com.shardflight.engine.compose.glow
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sin

/* Skies and walls of the four worlds, shared by levels, story scenes and the level path. */

private const val W = World.WIDTH
private const val H = World.HEIGHT
private const val FLOOR = World.FLOOR

private val Dots = StarField(70, 11).stars

internal fun wrap(v: Float, size: Float): Float = ((v % size) + size) % size

private fun mix(a: Float, b: Float, t: Float) = a + (b - a) * t

/**
 * Paints a world's sky, [h] tall, reaching past its top and bottom for tall screens.
 * [t] is world time in seconds and [dawn] goes from 0 at the start of a level to 1 at the shard.
 */
internal fun DrawScope.worldSky(world: Int, t: Float, dawn: Float, h: Float = H) {
    val look = Looks[world]
    val top = lerp(look.top, look.dawnTop, dawn)
    val bottom = lerp(look.bottom, look.dawnBottom, dawn * 0.85f)
    drawRect(Brush.verticalGradient(listOf(top, bottom), startY = 0f, endY = h), Offset(0f, -h), Size(W, h * 3f))
    when (world) {
        1 -> oceanSky(t, dawn, h)
        2 -> candySky(t, dawn, h)
        3 -> galaxySky(t, dawn, h)
        else -> forestSky(t, dawn, h)
    }
}

private fun DrawScope.forestSky(t: Float, k: Float, h: Float) {
    val sunY = mix(h * 0.8f, h * 0.5f, k)
    glow(262f, sunY, 230f, Color(0xFFFFB45A).copy(alpha = 0.2f + 0.3f * k))
    drawCircle(lerp(Color(0xFFD9843F), Color(0xFFFFE2A0), k), 38f, Offset(262f, sunY), alpha = 0.55f + 0.4f * k)
    trunks(7, 8f, 13f, lerp(Color(0xFF0E2620), Color(0xFF4F4A38), k), t, h)
    trunks(5, 20f, 24f, lerp(Color(0xFF091B17), Color(0xFF2C332B), k), t, h)
    for (i in 0 until 26) {
        val (sx, sy, d) = Dots[i]
        val a = 0.25f + 0.75f * max(0f, sin(t * 1.4f + i * 1.7f))
        val x = wrap(sx - t * (14f + i % 5 * 6f), W)
        val y = sy * h / H + sin(t + i) * 9f
        if (i % 3 == 0) glow(x, y, 10f, Color(0xFFDFF58C).copy(alpha = 0.5f * a))
        drawCircle(Color(0xFFEAFFB0), d + 0.3f, Offset(x, y), alpha = a)
    }
}

private fun DrawScope.trunks(n: Int, speed: Float, width: Float, color: Color, t: Float, h: Float) {
    for (i in 0 until n) {
        val x = wrap(i * (440f / n) + i % 3 * 17f - t * speed, 440f) - 40f
        drawRect(color, Offset(x, -h), Size(width, h * 3f), alpha = 0.92f)
        val y = h * 0.94f * (0.2f + i % 3 * 0.16f)
        trace(color, width * 0.4f, x + width / 2f, y, x + width / 2f + (if (i % 2 == 1) -34f else 36f), y - h * 0.056f, alpha = 0.92f)
    }
}

private fun DrawScope.oceanSky(t: Float, k: Float, h: Float) {
    val ground = h * 0.94f
    for (i in 0 until 4) {
        val x = wrap(i * 130f - t * 5f, 520f) - 60f
        val ray = pathOf(x + 25f, -h * 0.25f, x + 69f, -h * 0.25f, x - 50f, h * 0.8f, x - 130f, h * 0.8f, close = true)
        val c = Color(0xFF9FF5EE)
        drawPath(ray, Brush.verticalGradient(listOf(c.copy(alpha = 0.1f + 0.12f * k), c.copy(alpha = 0f)), startY = 0f, endY = h * 0.8f))
    }
    val kelp = lerp(Color(0xFF0A3A48), Color(0xFF1B6F78), k)
    for (i in 0 until 9) {
        val x = wrap(i * 52f - t * 14f, 470f) - 50f
        val len = 120f + i % 4 * 62f
        val p = Path().apply {
            moveTo(x, ground)
            for (j in 1..8) lineTo(x + sin(t * 0.9f + j * 0.7f + i) * j * 1.5f, ground - j * len / 8f)
        }
        drawPath(p, kelp, style = round(7f - i % 3))
    }
    for (i in 0 until 40) {
        val (sx, sy, d) = Dots[i]
        val y = wrap(sy - t * (8f + i % 4 * 5f), ground)
        val x = wrap(sx - t * 10f, W)
        if (i % 6 == 0) {
            drawCircle(Color(0xFFA8FFF4), d * 2f + 2f, Offset(x, y), alpha = 0.45f, style = Stroke(1.2f))
        } else {
            drawCircle(Color(0xFFA8FFF4), d, Offset(x, y), alpha = 0.25f + 0.35f * abs(sin(t + i)))
        }
    }
}

private val Gumdrop = svgPath("M-0.7 0C-0.7 -1.5 0.7 -1.5 0.7 0Z")
private val MoonSwirl = svgPath("M-4 0a6 6 0 1 1 10 5a13 13 0 1 1 5 -19")
private val SprinkleColors = listOf(Color(0xFFFF9CC4), Color(0xFFFFE6F0), Color(0xFFC7A6FF), Color(0xFFFFD76A))

private fun DrawScope.candySky(t: Float, k: Float, h: Float) {
    val ground = h * 0.94f
    glow(84f, h * 0.22f, 150f, Color(0xFFFFC9DD).copy(alpha = 0.22f + 0.15f * k))
    drawCircle(Color(0xFFFFDBE6), 36f, Offset(84f, h * 0.22f), alpha = 0.9f)
    placed(84f, h * 0.22f) { drawPath(MoonSwirl, Color(0xFFE79AB9), style = round(3f)) }
    gumdrops(120f, 8f, ground + 50f, lerp(Color(0xFF35102F), Color(0xFF8A3C5E), k), t)
    gumdrops(74f, 20f, ground + 20f, lerp(Color(0xFF280B25), Color(0xFF5C2347), k), t)
    sprinkles(t, 30, 10f, 0.45f, h)
}

private fun DrawScope.gumdrops(r: Float, speed: Float, baseY: Float, color: Color, t: Float) {
    for (i in 0 until 5) {
        val x = wrap(i * 150f + r - t * speed, 750f) - 150f
        placed(x, baseY, r) { drawPath(Gumdrop, color) }
        trace(Color(0xFFFF9CC4), 2.5f, x - r * 0.36f, baseY - r * 0.8f, x - r * 0.12f, baseY - r * 1.02f, alpha = 0.22f)
    }
}

/** Falling sprinkles: a few in every candy sky, a storm of them in Sprinkle Storm. */
internal fun DrawScope.sprinkles(t: Float, count: Int, speed: Float, alpha: Float, h: Float = H) {
    for (i in 0 until count) {
        val (sx, sy, _) = Dots[i]
        val y = wrap(sy + t * (speed + i % 5 * speed / 2f), h * 0.94f)
        placed(wrap(sx - t * 8f, W), y, degrees = i * 57f + t * 17f) {
            trace(SprinkleColors[i % 4], 2f, -3f, 0f, 3f, 0f, alpha = alpha)
        }
    }
}

private fun DrawScope.galaxySky(t: Float, k: Float, h: Float) {
    glow(290f, h * 0.7f, 260f, Color(0xFF7A5FD0).copy(alpha = 0.2f + 0.25f * k))
    val c = Offset(300f, h * 0.72f)
    val edge = Color(0xFF8F80DC)
    drawCircle(lerp(Color(0xFF15123E), Color(0xFF40348C), k), 104f, c)
    drawCircle(edge, 104f, c, alpha = 0.5f, style = Stroke(2f))
    placed(c.x, c.y, degrees = -14f) {
        drawArc(Color(0xFFBBA9F2), 3f, 174f, false, Offset(-168f, -30f), Size(336f, 60f), alpha = 0.45f, style = round(5f))
    }
    Dots.forEachIndexed { i, (sx, sy, d) ->
        drawCircle(Color.White, d * 0.75f + 0.2f, Offset(wrap(sx - t * 6f, W), sy * h / H), alpha = 0.35f + 0.5f * abs(sin(t * 1.2f + i)))
    }
}

/* Walls */

/**
 * A pair of walls at [x] with a gap from [gapTop] to [gapBottom]. The lit edge follows the gap, and never
 * reaches past it, so what you see is what you can hit. Walls that move have an orange edge and arrows.
 */
internal fun DrawScope.worldWall(world: Int, x: Float, gapTop: Float, gapBottom: Float, moves: Boolean, floor: Float = FLOOR) {
    wallPiece(world, x, -400f, gapTop, hanging = true, moves)
    wallPiece(world, x, floor, gapBottom, hanging = false, moves)
}

/** Points of the lit edge as x from the wall's left side and depth into the wall. */
private val Edges = listOf(
    floatArrayOf(0f, 7f, 13f, 1f, 27f, 5f, 43f, 0f, 62f, 8f),
    floatArrayOf(0f, 10f, 6f, 3f, 15f, 0f, 24f, 3f, 31f, 7f, 38f, 3f, 47f, 0f, 56f, 3f, 62f, 10f),
    floatArrayOf(0f, 6f, 3f, 1.5f, 7f, 0f, 55f, 0f, 59f, 1.5f, 62f, 6f),
    floatArrayOf(0f, 14f, 20f, 0f, 42f, 3f, 62f, 12f),
)
private const val WALL = 62f

private fun DrawScope.wallPiece(world: Int, x: Float, far: Float, end: Float, hanging: Boolean, moves: Boolean) {
    val h = abs(end - far)
    if (h < 1f || (hanging && end < far) || (!hanging && end > far)) return
    val look = Looks[world]
    val lip = if (moves) Light.Moving else look.lip
    glow(x + WALL / 2f, end, 54f, lip.copy(alpha = 0.24f))
    // Drawn with depth pointing down, so hanging walls are flipped.
    placed(x, end) {
        val s = if (hanging) -1f else 1f
        val e = Edges[world]
        val edge = Path()
        val outline = Path().apply { moveTo(0f, s * h) }
        for (i in e.indices step 2) {
            outline.lineTo(e[i], s * e[i + 1])
            if (i == 0) edge.moveTo(e[0], s * e[1]) else edge.lineTo(e[i], s * e[i + 1])
        }
        outline.lineTo(WALL, s * h)
        val fill = Path().apply { addPath(outline); close() }
        drawPath(
            fill,
            Brush.horizontalGradient(
                0f to lerp(look.body, Color.White, 0.13f), 0.45f to look.body, 1f to lerp(look.body, Color.Black, 0.3f),
                startX = 0f, endX = WALL,
            ),
        )
        clipPath(fill) {
            when (world) {
                1 -> coralGrain(look, lip, s, h)
                2 -> candyStripes(s, h)
                3 -> crystalFacets(look, s, h)
                else -> barkGrain(look, s, h)
            }
            drawPath(edge, lip, style = round(if (world == 2) 18f else if (world == 3) 6f else 11f))
            if (world == 2 && !hanging) {
                for ((a, d) in listOf(10f to 20f, 24f to 14f, 40f to 24f, 53f to 15f)) trace(lip, 8f, a, 4f, a, d)
            }
        }
        drawPath(outline, look.rim, 0.95f, round(2f))
        drawPath(edge, lip, style = round(2.5f))
        if (moves) {
            for (d in listOf(-1f, 1f)) {
                val cy = s * 44f + d * 7f
                trace(Light.Moving, 3f, 24f, cy - d * 3f, 31f, cy + d * 4f, 38f, cy - d * 3f)
            }
        }
    }
}

private fun DrawScope.barkGrain(look: WorldLook, s: Float, h: Float) {
    for ((a, b) in listOf(12f to 3f, 25f to -4f, 38f to 4f, 51f to -3f)) {
        var d = 22f
        while (d < h) {
            trace(look.rim, 1.6f, a, s * d, a + b, s * (d + 26f), a, s * (d + 58f), alpha = 0.42f)
            d += 70f
        }
    }
    trace(look.rim, 1.8f, 20f, s * 86f, 27f, s * 78f, 35f, s * 86f, 28f, s * 95f, 20f, s * 86f, alpha = 0.7f)
}

private fun DrawScope.coralGrain(look: WorldLook, lip: Color, s: Float, h: Float) {
    var j = 0
    while (32f + j * 26f < h) {
        for (i in 0 until 3) {
            val c = Offset(13f + i * 18f + j % 2 * 7f, s * (32f + j * 26f))
            drawCircle(look.rim, 4.5f, c, alpha = 0.55f, style = Stroke(1.6f))
            if ((i + j * 2) % 5 == 0) drawCircle(lip, 2f, c, alpha = 0.85f)
        }
        j++
    }
}

private fun DrawScope.candyStripes(s: Float, h: Float) {
    var d = -38f
    while (d < h + 40f) {
        val p = s * d
        shape(Color(0xFFA33A6C), 0f, p, WALL, p - 32f, WALL, p - 15f, 0f, p + 17f, alpha = 0.62f)
        d += 38f
    }
}

private fun DrawScope.crystalFacets(look: WorldLook, s: Float, h: Float) {
    shape(Color(0xFF5146A8), 20f, 0f, 42f, s * 3f, 36f, s * h, 24f, s * h, alpha = 0.75f)
    trace(look.rim, 1.5f, 20f, 0f, 24f, s * h, alpha = 0.7f)
    trace(look.rim, 1.5f, 42f, s * 3f, 36f, s * h, alpha = 0.7f)
    var d = 70f
    while (d < h) {
        trace(look.rim, 1.2f, 0f, s * d, 23f, s * (d - 22f), 37f, s * (d - 8f), WALL, s * (d - 26f), alpha = 0.4f)
        d += 95f
    }
}
