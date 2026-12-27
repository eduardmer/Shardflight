package com.shardflight.story

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import com.shardflight.designsystem.BirdStyle
import com.shardflight.designsystem.Birds
import com.shardflight.designsystem.birdWidthFor
import com.shardflight.designsystem.drawBird
import com.shardflight.designsystem.svgPath
import com.shardflight.engine.RunState
import com.shardflight.engine.World
import com.shardflight.engine.compose.glow
import com.shardflight.engine.compose.roundBox
import com.shardflight.engine.compose.starShape
import com.shardflight.story.rules.Hazard
import com.shardflight.story.rules.HazardKind
import com.shardflight.story.rules.StoryGame
import com.shardflight.story.rules.Zone
import com.shardflight.story.rules.ZoneKind
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private const val W = World.WIDTH
private const val H = World.HEIGHT
private const val FLOOR = World.FLOOR

/** How far zones reach above the world, so they fill tall screens. */
private const val ABOVE = 240f

/** Draws a story level of any world in world units. */
internal fun DrawScope.drawStoryLevel(g: StoryGame, hero: BirdStyle) {
    val world = g.spec.worldIndex
    worldSky(world, g.worldTime, dawn(g))
    if (g.spec.sprinkles) sprinkles(g.worldTime, 60, 40f, 0.6f)
    for (z in g.zones) if (z.kind != ZoneKind.Pad && z.x < W + 60f && z.x + z.width > -60f) zone(g, z)
    for (o in g.obstacles) {
        if (o.x > W + 60f || o.x < -120f) continue
        worldWall(world, o.x, o.top, o.bottom, o.moves)
    }
    for (h in g.hazards) if (abs(h.x - g.x) < 420f) hazard(g, h)
    pickups(g)
    finish(g)
    drawRect(Looks[world].ground, Offset(0f, FLOOR), Size(W, H))
    drawRect(Looks[world].line, Offset(0f, FLOOR), Size(W, 3f))
    for (z in g.zones) if (z.kind == ZoneKind.Pad && z.x < W + 60f && z.x + z.width > -60f) pad(g, z)
    for (p in g.particles) {
        val a = (p.life / p.maxLife).coerceIn(0f, 1f)
        drawCircle(if (p.kind == StoryGame.KIND_SHIELD) Light.Pale else Light.Gold, 2.6f * a, Offset(p.x, p.y), alpha = a)
    }
    heroBird(g, hero)
}

/** 0 at the start of the level, 1 when Pip reaches the shard. Smooth, unlike the wall count. */
private fun dawn(g: StoryGame): Float {
    val total = World.WIDTH + 90f + (g.spec.obstacles - 1) * StoryGame.SPACING + 240f - g.x
    return (1f - (g.finishX - g.x) / total).coerceIn(0f, 1f)
}

/* Zones */

private fun DrawScope.zone(g: StoryGame, z: Zone) {
    val t = g.worldTime
    val span = FLOOR + ABOVE
    val at = Offset(z.x, -ABOVE)
    val size = Size(z.width, span)
    when (z.kind) {
        ZoneKind.Current -> {
            val up = z.push < 0f
            val dir = if (up) -1f else 1f
            val clear = Light.Pale.copy(alpha = 0f)
            drawRect(
                Brush.horizontalGradient(listOf(clear, Light.Pale.copy(alpha = 0.15f), clear), startX = z.x, endX = z.x + z.width),
                at, size,
            )
            for (k in 0 until 14) {
                val y = wrap(k * 67f + dir * t * 150f, span) - ABOVE
                val x = z.x + 14f + k * 29 % 64
                trace(Light.Pale, 2f, x, y, x, y - dir * 24f, alpha = 0.55f)
                drawCircle(Color.White, 2.2f, Offset(x, y), alpha = 0.9f)
            }
            for (y in listOf(0.3f, 0.62f)) chevron(z.x + z.width / 2f, FLOOR * y, up, Color.White)
        }
        ZoneKind.Gravity -> {
            val edge = Color(0xFFE6D0FF)
            drawRect(Color(0xFFBE78FF), at, size, alpha = 0.13f)
            for (x in listOf(z.x, z.x + z.width)) {
                glow(x, FLOOR * 0.35f, 60f, Color(0x40C79BFF))
                glow(x, FLOOR * 0.75f, 60f, Color(0x40C79BFF))
                drawLine(edge, Offset(x, -ABOVE), Offset(x, FLOOR), strokeWidth = 2f)
            }
            for (k in 0 until 24) {
                val x = z.x + (k * 47f) % z.width
                val y = wrap(k * 53f - t * 70f, span) - ABOVE
                drawLine(edge, Offset(x, y), Offset(x, y + 9f), strokeWidth = 2f, alpha = 0.5f)
            }
            for (k in 0 until 4) {
                chevron(z.x + z.width / 2f, 112f + k * 150f, true, Color(0xFFEBD2FF))
                chevron(z.x + z.width / 2f, 128f + k * 150f, true, Color(0xFFEBD2FF))
            }
        }
        ZoneKind.LowGravity -> {
            drawRect(Light.Pale, at, size, alpha = 0.05f)
            for (k in 0 until 40) {
                val y = wrap(k * 97f + sin(t + k) * 20f, span) - ABOVE
                drawCircle(Light.Pale, 2f + k % 3, Offset(z.x + (k * 53f) % z.width, y), alpha = 0.55f, style = Stroke(1.2f))
            }
        }
        ZoneKind.Pad -> Unit
    }
}

private fun DrawScope.pad(g: StoryGame, z: Zone) {
    val y = FLOOR - StoryGame.PAD_HEIGHT
    glow(z.x + z.width / 2f, y, 62f, Light.Gold.copy(alpha = if (z.used) 0.16f else 0.38f))
    roundBox(z.x, y, z.width, StoryGame.PAD_HEIGHT, 8f, Color(0xFF8A5570))
    roundBox(z.x, y, z.width, 8f, 4f, Color(0xFFFFF3DD))
    if (!z.used) {
        for (d in listOf(0.32f, 0.5f, 0.68f)) {
            chevron(z.x + z.width * d, y - 13f - abs(sin(g.time * 3f + d * 2f)) * 5f, true, Light.Gold)
        }
    }
}

private fun DrawScope.chevron(cx: Float, cy: Float, up: Boolean, color: Color) {
    val s = if (up) -1f else 1f
    trace(color, 3.5f, cx - 9f, cy - 5f * s, cx, cy + 5f * s, cx + 9f, cy - 5f * s)
}

/* Dangers. All of them glow coral red. */

private object HazardArt {
    val bell = svgPath("M-16 5C-17 -9 -9 -16 0 -16C9 -16 17 -9 16 5C11 1 8 1 5 5C2 1 -2 1 -5 5C-8 1 -11 1 -16 5Z")
    val rock = svgPath("M-11 -3L-4 -12L6 -10L12 -1L8 9L-3 12L-11 6Z")
    val cracks = svgPath("M-4 -5L1 -1L-2 5M4 -4L7 1")
}

private fun degrees(radians: Float) = radians * 180f / PI.toFloat()

private fun DrawScope.hazard(g: StoryGame, h: Hazard) {
    val at = Offset(h.px, h.py)
    when (h.kind) {
        HazardKind.Jelly -> {
            glow(h.px, h.py, 44f, Light.Red.copy(alpha = 0.5f))
            trace(Light.Red, 1.5f, h.x, h.y - h.reach - 8f, h.x, h.y + h.reach + 8f, alpha = 0.4f, dash = dotted(2f, 7f))
            for (k in -2..2) {
                val odd = k % 2 != 0
                val points = FloatArray(12) { n ->
                    val q = n / 2
                    if (n % 2 == 0) h.px + k * 5f + sin(g.time * 4f + q * 0.8f + k) * q * 0.7f else h.py + 4f + q * (if (odd) 4.5f else 6f)
                }
                trace(if (odd) Color(0xFFFFB0A0) else Light.Red, 1.6f, *points, alpha = 0.85f)
            }
            placed(h.px, h.py, h.radius / 16f) {
                drawPath(HazardArt.bell, Color(0xFF7C2338))
                drawPath(HazardArt.bell, Light.Red, style = round(2.2f))
                drawOval(Color(0xFFFFD9C9), Offset(-6f, -10f), Size(12f, 10f), alpha = 0.95f)
            }
        }
        HazardKind.Spinner -> {
            val a = Offset(h.px - h.hx, h.py - h.hy)
            val b = Offset(h.px + h.hx, h.py + h.hy)
            glow(a.x, a.y, 28f, Light.Red.copy(alpha = 0.5f))
            glow(b.x, b.y, 28f, Light.Red.copy(alpha = 0.5f))
            trace(Color(0xFF5A1428), 11f, a.x, a.y, b.x, b.y)
            trace(Light.Red, 2.5f, a.x, a.y, b.x, b.y)
            val turn = degrees(g.worldTime * h.speed) * 2f
            for (c in listOf(a, b)) {
                drawCircle(Color(0xFF7C1F34), 10f, c)
                for (k in 0 until 6) drawArc(Color(0xFFFFD9D2), k * 60f + turn, 30f, true, Offset(c.x - 8f, c.y - 8f), Size(16f, 16f))
                drawCircle(Light.Red, 10f, c, style = Stroke(2.4f))
            }
            drawCircle(Color(0xFFFFE6F0), 5f, at)
        }
        HazardKind.Planet -> {
            drawCircle(Light.Red, h.reach, Offset(h.x, h.y), alpha = 0.45f, style = Stroke(1.5f, pathEffect = dotted(2f, 7f)))
            planet(h.px, h.py, h.radius)
        }
        HazardKind.Meteor -> {
            val cx = cos(h.angle)
            val cy = sin(h.angle)
            val dx = cx * h.reach / 2f
            val dy = cy * h.reach / 2f
            trace(Light.Red, 1.5f, h.x - dx, h.y - dy, h.x + dx, h.y + dy, alpha = 0.5f, dash = dotted(2f, 7f))
            val way = cos(g.worldTime * h.speed + h.phase)
            for (k in 6 downTo 1) {
                // The tail shortens as the meteor slows down to turn.
                val back = k * 6f * way
                drawCircle(
                    if (k > 3) Light.Red else Color(0xFFFFB23E), h.radius * (1f - k * 0.13f),
                    Offset(h.px - cx * back, h.py - cy * back), alpha = 0.34f - 0.035f * k,
                )
            }
            glow(h.px, h.py, 36f, Light.Red.copy(alpha = 0.55f))
            placed(h.px, h.py, h.radius / 12f, degrees(way)) {
                drawPath(HazardArt.rock, Color(0xFF43202C))
                drawPath(HazardArt.rock, Light.Red, style = round(2.2f))
                drawPath(HazardArt.cracks, Color(0xFFFFB23E), style = round(1.8f))
            }
        }
    }
}

/** A small red planet lit from its upper left, with a ring. */
internal fun DrawScope.planet(x: Float, y: Float, r: Float) {
    glow(x, y, r * 2.5f, Light.Red.copy(alpha = 0.45f))
    drawCircle(Light.Red, r, Offset(x, y))
    val disc = Path().apply {
        addOval(Rect(Offset(x, y), r))
    }
    clipPath(disc) {
        drawCircle(Color(0xFF7A2748), r, Offset(x + r * 0.22f, y + r * 0.2f))
        trace(Color(0xFFA8415A), 2.5f, x - r, y + r * 0.4f, x + r, y + r * 0.1f)
    }
    drawCircle(Light.Red, r, Offset(x, y), style = Stroke(1.8f))
    placed(x, y, degrees = -20f) {
        drawArc(Color(0xFFFFD0C2), -20f, 220f, false, Offset(-r * 1.6f, -r * 0.42f), Size(r * 3.2f, r * 0.84f), style = round(2f))
    }
}

/* Stars, rings, chick, finish */

private fun DrawScope.pickups(g: StoryGame) {
    for (p in g.pickups) {
        if (p.taken || p.x > W + 30f || p.x < -30f) continue
        glow(p.x, p.y, 26f, Light.Gold.copy(alpha = 0.55f))
        val r = 10.5f * (1f + sin(g.time * 3f + p.y) * 0.06f)
        starShape(p.x, p.y, r, Light.Gold)
        starShape(p.x, p.y, r * 0.52f, Light.HotCentre)
    }
    for (r in g.rings) {
        if (r.taken || r.x > W + 50f || r.x < -50f) continue
        glow(r.x, r.y, 48f, Light.Gold.copy(alpha = 0.25f))
        drawCircle(Light.Gold, 30f, Offset(r.x, r.y), style = Stroke(2.5f))
        for (i in 0 until 6) {
            val a = i * PI.toFloat() / 3f + g.time * 0.8f
            drawCircle(Color(0xFFFFF6CF), 3.2f, Offset(r.x + cos(a) * 30f, r.y + sin(a) * 30f))
        }
    }
    g.chick?.let { c ->
        if (!c.taken && c.x < W + 40f && c.x > -40f) {
            drawBird(Offset(c.x, c.y), birdWidthFor(14f), Birds.Chick, wing = sin(g.time * 8f) * 0.8f, time = g.time)
        }
    }
}

private fun DrawScope.finish(g: StoryGame) {
    if (g.finishX > W + 170f) return
    beams(g.finishX, H * 0.42f, 170f, g.time * 0.2f, alpha = 0.3f)
    shard(g.finishX, H * 0.42f, 36f)
}

private fun DrawScope.heroBird(g: StoryGame, hero: BirdStyle) {
    val f = ((g.time - g.lastTap) / 0.22f).coerceIn(0f, 1f)
    val wing = if (g.state == RunState.Ready) 0.05f + 0.8f * sin(g.time * 9f) else -0.75f + 1.6f * f
    val tilt = (g.vy * g.gravitySign / 1000f).coerceIn(-0.4f, 0.55f)
    val blink = g.invulnerable && ((g.time * 12f).toInt() % 2 == 1)
    withTransform({ if (g.gravitySign < 0f) scale(1f, -1f, Offset(g.x, g.y)) }) {
        drawBird(
            center = Offset(g.x, g.y),
            width = birdWidthFor(14f),
            style = hero,
            wing = wing,
            rotationDegrees = degrees(tilt),
            alpha = if (blink) 0.45f else 1f,
            time = g.time,
        )
    }
    if (g.shield > 0) {
        val r = 27f
        drawCircle(Light.Pale, r, Offset(g.x, g.y), alpha = 0.8f, style = Stroke(1.6f))
        drawArc(Color.White, -132f, 52f, false, Offset(g.x - r, g.y - r), Size(r * 2f, r * 2f), style = round(2.6f))
    }
}
