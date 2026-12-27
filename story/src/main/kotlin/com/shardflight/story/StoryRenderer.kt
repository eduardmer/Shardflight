package com.shardflight.story

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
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
import com.shardflight.designsystem.birdWidthFor
import com.shardflight.designsystem.drawBird
import com.shardflight.engine.Obstacle
import com.shardflight.engine.RunState
import com.shardflight.engine.World
import com.shardflight.engine.compose.StarField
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
import kotlin.math.sin

private const val W = World.WIDTH
private const val H = World.HEIGHT
private const val FLOOR = World.FLOOR

private val Dots = StarField(60, 11)
private val BranchWood = Color(0xFFA8754C)
private val BranchEdge = Color(0xFF7D5233)
private val Coral = Color(0xFFFF9E8A)
private val CoralLight = Color(0xFFFFB7A6)
private val CandyRed = Color(0xFFFF6F91)
private val Crystal = Color(0xFF5A4FAE)
private val CrystalLight = Color(0xFF8A7BD6)
private val PlanetColors = listOf(Sf.Sun, Sf.Aqua, Sf.Pink)

/** Colours that tie the level screen to its world: progress bar, path ring. */
internal val WorldAccent = listOf(Sf.Leaf, Sf.Aqua, Sf.Pink, Sf.Lavender)

/** Draws a story level of any world in world units. */
internal fun DrawScope.drawStoryLevel(g: StoryGame, hero: BirdStyle) {
    val world = g.spec.worldIndex
    when (world) {
        1 -> oceanBackground(g)
        2 -> candyBackground(g)
        3 -> galaxyBackground(g)
        else -> forestBackground(g)
    }
    for (z in g.zones) if (z.x < W + 40f && z.x + z.width > -40f) zone(g, z)
    for (o in g.obstacles) {
        if (o.x > W + 80f || o.x < -80f) continue
        when (world) {
            1 -> coral(o)
            2 -> candyCane(o)
            3 -> crystal(o)
            else -> branch(o)
        }
    }
    for (h in g.hazards) if (abs(h.x - g.x) < 420f) hazard(g, h)
    pickups(g)
    ground(g, world)
    for (p in g.particles) {
        val a = (p.life / p.maxLife).coerceIn(0f, 1f)
        val c = if (p.kind == StoryGame.KIND_SHIELD) Color(0xFFBFE9FF) else Sf.Sun
        drawRect(c, Offset(p.x - 2f, p.y - 2f), Size(4f, 4f), alpha = a)
    }
    heroBird(g, hero)
}

/* Backgrounds */

private fun DrawScope.skyGradient(top: Color, bottom: Color, stop: Float = 1f) {
    drawRect(top, Offset(0f, -H), Size(W, H))
    drawRect(Brush.verticalGradient(0f to top, stop to bottom, startY = 0f, endY = H), Offset.Zero, Size(W, H))
}

private fun DrawScope.forestBackground(g: StoryGame) {
    skyGradient(Sf.Sky, Sf.Cloud, 0.8f)
    glow(296f, 110f, 90f, Color(0xBFFFE28C))
    drawCircle(Color(0xFFFFE08A), 28f, Offset(296f, 110f))
    hills(Color(0xFFD3EFCB), 10f, 150f, FLOOR + 70f, g.worldTime)
    hills(Color(0xFFBFE6B6), 28f, 110f, FLOOR + 40f, g.worldTime)
    Dots.stars.take(24).forEachIndexed { i, (sx, sy, d) ->
        val x = ((sx - g.worldTime * (14f + (i % 5) * 6f)) % W + W) % W
        drawCircle(Color.White, d + 0.6f, Offset(x, sy * 0.8f + sin(g.worldTime * 1.5f + i) * 8f), alpha = 0.75f)
    }
    clouds(g, 0.9f)
}

private fun DrawScope.oceanBackground(g: StoryGame) {
    skyGradient(Color(0xFF5FC9D6), Color(0xFFD6F6F2))
    for (i in 0 until 3) {
        val x = ((i * 160f - g.worldTime * 6f) % 480f + 480f) % 480f - 60f
        val ray = Path().apply { moveTo(x, 0f); lineTo(x + 40f, 0f); lineTo(x - 60f, H); lineTo(x - 100f, H); close() }
        drawPath(ray, Color.White, alpha = 0.1f)
    }
    Dots.stars.take(26).forEachIndexed { i, (sx, sy, d) ->
        val y = ((sy - g.worldTime * (20f + (i % 4) * 8f)) % FLOOR + FLOOR) % FLOOR
        drawCircle(Color.White, d * 2.2f + 1f, Offset(sx, y), alpha = 0.6f, style = Stroke(1.5f))
    }
}

private fun DrawScope.candyBackground(g: StoryGame) {
    skyGradient(Color(0xFFFFC4DC), Color(0xFFFFF0D9))
    hills(Color(0xFFD8C8F6), 10f, 150f, FLOOR + 70f, g.worldTime)
    hills(Color(0xFFA9E8D4), 28f, 110f, FLOOR + 40f, g.worldTime)
    clouds(g, 0.95f)
    if (g.spec.sprinkles) {
        val colors = listOf(CandyRed, Sf.Aqua, Sf.Sun, Sf.Lavender)
        Dots.stars.forEachIndexed { i, (sx, sy, _) ->
            val y = (sy + g.worldTime * (40f + (i % 5) * 10f)) % FLOOR
            withTransform({ rotate(i * 57f, Offset(sx, y)) }) {
                drawRect(colors[i % 4], Offset(sx - 4f, y - 1.5f), Size(8f, 3f))
            }
        }
    }
}

private fun DrawScope.galaxyBackground(g: StoryGame) {
    skyGradient(Color(0xFF1D1B4A), Color(0xFF4B3A8F))
    glow(260f, 200f, 130f, Color(0x40F6A9C8))
    glow(80f, 420f, 120f, Color(0x3378D8D2))
    Dots.stars.forEachIndexed { i, (sx, sy, d) ->
        val x = ((sx - g.worldTime * 6f) % W + W) % W
        val a = 0.4f + 0.4f * abs(sin(g.time * 1.5f + i))
        drawRect(Color.White, Offset(x, sy), Size(d + 0.5f, d + 0.5f), alpha = a)
    }
}

private fun DrawScope.hills(color: Color, speed: Float, radius: Float, baseY: Float, t: Float) {
    for (i in 0 until 4) {
        val x = ((i * 200f - t * speed) % 800f + 800f) % 800f - 120f
        drawArc(color, 180f, 180f, true, Offset(x - radius, baseY - radius), Size(radius * 2f, radius * 2f))
    }
}

private fun DrawScope.clouds(g: StoryGame, alpha: Float) {
    for (i in 0 until 4) {
        val x = ((i * 130f - g.worldTime * 25f) % 520f + 520f) % 520f - 80f
        cloud(x, 90f + i * 70f, 1f, alpha)
    }
}

/* Walls */

private inline fun DrawScope.eachPiece(o: Obstacle, block: DrawScope.(y: Float, h: Float, top: Boolean) -> Unit) {
    block(-400f, o.top + 400f, true)
    block(o.bottom, FLOOR - o.bottom + 20f, false)
}

private fun DrawScope.branch(o: Obstacle) {
    eachPiece(o) { y, h, _ ->
        roundBox(o.x, y, o.width, h, 18f, BranchWood)
        drawRoundRect(BranchEdge, Offset(o.x, y), Size(o.width, h), CornerRadius(18f, 18f), style = Stroke(3f))
    }
    for (k in 1..2) {
        val lx = o.x + k * o.width / 3f
        drawLine(BranchEdge.copy(alpha = 0.4f), Offset(lx, o.top - 200f), Offset(lx, o.top - 14f), strokeWidth = 2f)
        drawLine(BranchEdge.copy(alpha = 0.4f), Offset(lx, o.bottom + 14f), Offset(lx, FLOOR), strokeWidth = 2f)
    }
    for ((yy, s) in listOf(o.top to -1f, o.bottom to 1f)) {
        drawCircle(Sf.LeafDark, 13f, Offset(o.x + 8f, yy + s * 6f))
        drawCircle(Sf.LeafDark, 13f, Offset(o.x + o.width - 8f, yy + s * 6f))
        drawCircle(Sf.Leaf, 15f, Offset(o.x + o.width / 2f, yy + s * 4f))
        drawCircle(if (o.moves) Sf.Lavender else Sf.Pink, 4f, Offset(o.x + o.width / 2f + 4f, yy + s * 2f))
    }
}

private fun DrawScope.coral(o: Obstacle) {
    val body = if (o.moves) Sf.Pink else Coral
    val light = if (o.moves) Color(0xFFF9C3DA) else CoralLight
    eachPiece(o) { y, h, top ->
        roundBox(o.x, y, o.width, h, 24f, body)
        val end = if (top) y + h else y
        val s = if (top) -1f else 1f
        for (k in 0 until 4) drawCircle(light, 9f, Offset(o.x + 8f + k * 15f, end + s * 6f))
        for (k in 0 until 5) {
            drawCircle(Color.Black, 5f, Offset(o.x + 14f + (k % 2) * 28f, end + s * (40f + k * 34f)), alpha = 0.08f)
        }
    }
}

private fun DrawScope.candyCane(o: Obstacle) {
    val stripe = if (o.moves) Sf.Aqua else CandyRed
    eachPiece(o) { y, h, _ ->
        val shape = Path().apply {
            addRoundRect(RoundRect(o.x + 4f, y, o.x + o.width - 4f, y + h, CornerRadius(16f, 16f)))
        }
        clipPath(shape) {
            drawRect(Color.White, Offset(o.x, y), Size(o.width, h))
            var k = -4
            while (k < h / 24f + 4) {
                val yy = y + k * 24f
                val band = Path().apply {
                    moveTo(o.x, yy); lineTo(o.x + o.width, yy - 30f); lineTo(o.x + o.width, yy - 18f); lineTo(o.x, yy + 12f); close()
                }
                drawPath(band, stripe)
                k++
            }
        }
        drawPath(shape, Color.Black, alpha = 0.08f, style = Stroke(2f))
    }
}

private fun DrawScope.crystal(o: Obstacle) {
    val brush = Brush.horizontalGradient(listOf(Crystal, CrystalLight), startX = o.x, endX = o.x + o.width)
    val edge = if (o.moves) Sf.Aqua else Sf.Lavender
    eachPiece(o) { y, h, top ->
        val p = Path().apply {
            if (top) {
                moveTo(o.x, y); lineTo(o.x + o.width, y); lineTo(o.x + o.width, y + h - 14f)
                lineTo(o.x + o.width / 2f, y + h); lineTo(o.x, y + h - 14f)
            } else {
                moveTo(o.x, y + h); lineTo(o.x, y + 14f); lineTo(o.x + o.width / 2f, y)
                lineTo(o.x + o.width, y + 14f); lineTo(o.x + o.width, y + h)
            }
            close()
        }
        drawPath(p, brush)
        drawPath(p, edge, style = Stroke(2f))
        drawLine(Color.White.copy(alpha = 0.15f), Offset(o.x + o.width * 0.3f, y), Offset(o.x + o.width * 0.3f, y + h), strokeWidth = 2f)
    }
}

/* Zones and hazards */

private fun DrawScope.zone(g: StoryGame, z: Zone) {
    when (z.kind) {
        ZoneKind.Current -> {
            val up = z.push < 0f
            drawRect(if (up) Color.White else Color(0xFF1E5078), Offset(z.x, 0f), Size(z.width, FLOOR), alpha = if (up) 0.18f else 0.14f)
            for (k in 0 until 9) {
                val dir = if (up) -1f else 1f
                val yy = ((k * 80f + dir * g.worldTime * 120f) % FLOOR + FLOOR) % FLOOR
                drawCircle(Color.White, 4f + k % 3, Offset(z.x + 15f + (k * 23) % 60, yy), alpha = 0.75f, style = Stroke(2f))
            }
            chevron(z.x + z.width / 2f, 44f, up, Color.White.copy(alpha = 0.85f))
        }
        ZoneKind.Gravity -> {
            drawRect(Color(0xFFBE78FF), Offset(z.x, 0f), Size(z.width, FLOOR), alpha = 0.16f)
            val dash = dotted(8f, 8f)
            drawLine(Color(0xCCDCB4FF), Offset(z.x, 0f), Offset(z.x, FLOOR), strokeWidth = 3f, pathEffect = dash)
            drawLine(Color(0xCCDCB4FF), Offset(z.x + z.width, 0f), Offset(z.x + z.width, FLOOR), strokeWidth = 3f, pathEffect = dash)
            for (k in 0 until 4) {
                val cy = 120f + k * 150f
                chevron(z.x + z.width / 2f, cy - 8f, true, Color(0xE6EBD2FF))
                chevron(z.x + z.width / 2f, cy + 8f, false, Color(0xE6EBD2FF))
            }
        }
        ZoneKind.LowGravity -> {
            drawRect(Sf.Aqua, Offset(z.x, 0f), Size(z.width, FLOOR), alpha = 0.12f)
            for (k in 0 until 14) {
                val yy = ((k * 97f + sin(g.worldTime + k) * 20f) % FLOOR + FLOOR) % FLOOR
                drawCircle(Color(0xFFC8FFFA), 2f, Offset(z.x + (k * 53f) % z.width, yy), alpha = 0.7f)
            }
        }
        ZoneKind.Pad -> {
            val y = FLOOR - StoryGame.PAD_HEIGHT
            roundBox(z.x, y, z.width, 22f, 11f, if (z.used) Color(0xFFFFE3EF) else Color.White)
            roundBox(z.x, y, z.width, 7f, 4f, Sf.Pink)
            drawCircle(CandyRed, 3f, Offset(z.x + z.width * 0.3f, y + 13f))
            drawCircle(CandyRed, 3f, Offset(z.x + z.width * 0.7f, y + 13f))
        }
    }
}

private fun DrawScope.chevron(cx: Float, cy: Float, up: Boolean, color: Color) {
    val s = if (up) -1f else 1f
    val p = Path().apply { moveTo(cx - 9f, cy - 5f * s); lineTo(cx, cy + 5f * s); lineTo(cx + 9f, cy - 5f * s) }
    drawPath(p, color, style = Stroke(3.5f, cap = StrokeCap.Round))
}

private fun DrawScope.hazard(g: StoryGame, h: Hazard) {
    when (h.kind) {
        HazardKind.Jelly -> {
            drawLine(Color(0x59C878DC), Offset(h.x, h.y - h.reach), Offset(h.x, h.y + h.reach), strokeWidth = 2f, pathEffect = dotted(4f, 8f))
            for (k in -1..1) {
                val t = Path().apply {
                    moveTo(h.px + k * 7f, h.py + 4f)
                    for (q in 1..4) lineTo(h.px + k * 7f + sin(g.time * 6f + q + k) * 3f, h.py + 4f + q * 6f)
                }
                drawPath(t, Color(0xFFE58BD8), style = Stroke(2.5f, cap = StrokeCap.Round))
            }
            drawArc(Color(0xEBF7A8E0), 180f, 180f, true, Offset(h.px - h.radius, h.py + 4f - h.radius), Size(h.radius * 2f, h.radius * 2f))
            drawCircle(Color.White, 2.5f, Offset(h.px - 5f, h.py - 2f))
            drawCircle(Color.White, 2.5f, Offset(h.px + 5f, h.py - 2f))
        }
        HazardKind.Spinner -> {
            val a = Offset(h.px - h.hx, h.py - h.hy)
            val b = Offset(h.px + h.hx, h.py + h.hy)
            drawLine(Color.White, a, b, strokeWidth = 10f, cap = StrokeCap.Round)
            drawLine(CandyRed, a, b, strokeWidth = 4f, pathEffect = dotted(6f, 6f))
            for ((c, r) in listOf(a to 10f, b to 10f, Offset(h.px, h.py) to 12f)) {
                drawCircle(Color.White, r, c)
                val turn = g.worldTime * h.speed * 180f / PI.toFloat()
                for (k in 0 until 4) {
                    drawArc(CandyRed, k * 90f + turn, 45f, true, Offset(c.x - r, c.y - r), Size(r * 2f, r * 2f))
                }
            }
        }
        HazardKind.Planet -> {
            drawCircle(Color.White, h.reach, Offset(h.x, h.y), alpha = 0.25f, style = Stroke(2f, pathEffect = dotted(4f, 8f)))
            val color = PlanetColors[(abs(h.y.toInt())) % 3]
            drawCircle(color, h.radius, Offset(h.px, h.py))
            drawOval(Color.White, Offset(h.px - h.radius * 1.6f, h.py - h.radius * 0.45f), Size(h.radius * 3.2f, h.radius * 0.9f), alpha = 0.8f, style = Stroke(2f))
        }
        HazardKind.Meteor -> {
            val dx = kotlin.math.cos(h.angle) * h.reach / 2f
            val dy = sin(h.angle) * h.reach / 2f
            drawLine(Color(0x73FFB478), Offset(h.x - dx, h.y - dy), Offset(h.x + dx, h.y + dy), strokeWidth = 3f, pathEffect = dotted(3f, 7f))
            glow(h.px, h.py, 24f, Color(0x99FFAA5A))
            drawCircle(Color(0xFFC9A27A), h.radius, Offset(h.px, h.py))
            drawCircle(Color(0xFFA88360), 3f, Offset(h.px - 3f, h.py - 2f))
            drawCircle(Color(0xFFA88360), 2f, Offset(h.px + 4f, h.py + 3f))
        }
    }
}

/* Stars, rings, chick, finish */

private fun DrawScope.pickups(g: StoryGame) {
    for (p in g.pickups) {
        if (p.taken || p.x > W + 30f || p.x < -30f) continue
        glow(p.x, p.y, 22f, Color(0xB3FFD76A))
        starShape(p.x, p.y, 11f, Sf.Gold)
    }
    val ringColor = if (g.spec.worldIndex == 3) Sf.Sun else Color.White
    for (r in g.rings) {
        if (r.taken || r.x > W + 40f || r.x < -40f) continue
        drawCircle(ringColor, 30f, Offset(r.x, r.y), alpha = 0.85f, style = Stroke(5f))
    }
    g.chick?.let { c ->
        if (!c.taken && c.x < W + 40f && c.x > -40f) {
            glow(c.x, c.y, 30f, Color(0x80FFFFFF))
            drawBird(Offset(c.x, c.y), birdWidthFor(10f), Birds.Chick, wingDegrees = sin(g.time * 8f) * 23f, shadow = false)
        }
    }
    if (g.finishX < W + 60f) {
        val x = g.finishX
        val y = H * 0.42f
        glow(x, y, 90f, Color(0x99FFD76A))
        val p = Path().apply { moveTo(x, y - 34f); lineTo(x + 20f, y); lineTo(x, y + 34f); lineTo(x - 20f, y); close() }
        drawPath(p, Sf.Sun)
        val shine = Path().apply { moveTo(x, y - 20f); lineTo(x + 9f, y); lineTo(x, y + 6f); close() }
        drawPath(shine, Color(0xFFFFF8D6))
    }
}

private val Grounds = listOf(
    Sf.Leaf to Sf.LeafDark,
    Color(0xFFF3DFB0) to Color(0xFFE8CC93),
    Color(0xFF8A5A3A) to Sf.Pink,
    Color(0xFF3A3470) to Color(0xFF2B2660),
)

private fun DrawScope.ground(g: StoryGame, world: Int) {
    val (base, bumps) = Grounds[world]
    drawRect(base, Offset(0f, FLOOR), Size(W, H))
    val shift = (g.worldTime * g.spec.speed) % 22f
    var gx = -shift
    while (gx < W + 22f) {
        drawArc(bumps, 180f, 180f, true, Offset(gx - 12f, FLOOR - 10f), Size(24f, 24f))
        gx += 22f
    }
}

private fun DrawScope.heroBird(g: StoryGame, hero: BirdStyle) {
    val f = ((g.time - g.lastTap) / 0.22f).coerceIn(0f, 1f)
    val wing = if (g.state == RunState.Ready) sin(g.time * 9f) * 0.5f else (1f - f) * -1f + 0.35f
    val tilt = (g.vy * g.gravitySign / 1000f).coerceIn(-0.4f, 0.55f)
    val blink = g.invulnerable && ((g.time * 12f).toInt() % 2 == 1)
    withTransform({ if (g.gravitySign < 0f) scale(1f, -1f, Offset(g.x, g.y)) }) {
        drawBird(
            center = Offset(g.x, g.y),
            width = birdWidthFor(16f),
            style = hero,
            wingDegrees = (wing * 180f / PI).toFloat(),
            rotationDegrees = (tilt * 180f / PI).toFloat(),
            shadow = false,
            alpha = if (blink) 0.45f else 1f,
        )
    }
    if (g.shield > 0) {
        drawCircle(Color(0x40BEEBFF), 25f, Offset(g.x, g.y))
        drawCircle(Color(0xCC78C8FF), 25f, Offset(g.x, g.y), style = Stroke(3f))
    }
}
