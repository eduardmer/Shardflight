package com.shardflight.story

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import com.shardflight.designsystem.svgPath
import com.shardflight.engine.compose.glow
import com.shardflight.engine.compose.roundBox
import kotlin.math.cos
import kotlin.math.sin

/**
 * The light and material of one story world. Every world is dark with one light source, like the endless modes:
 * [top] and [bottom] are its sky at the start of a level, [dawnTop] and [dawnBottom] near the shard,
 * [body] and [rim] its walls, and [lip] the lit edge at a gap.
 */
internal class WorldLook(
    val top: Color,
    val bottom: Color,
    val dawnTop: Color,
    val dawnBottom: Color,
    val body: Color,
    val rim: Color,
    val lip: Color,
    val line: Color,
    val ground: Color,
)

internal val Looks = listOf(
    WorldLook(
        top = Color(0xFF06120F), bottom = Color(0xFF12302A), dawnTop = Color(0xFF1A3D45), dawnBottom = Color(0xFFA8703F),
        body = Color(0xFF33241D), rim = Color(0xFF8D6D4E), lip = Color(0xFFC4EE7C), line = Color(0xFFC4EE7C), ground = Color(0xFF0A1612),
    ),
    WorldLook(
        top = Color(0xFF031019), bottom = Color(0xFF07344A), dawnTop = Color(0xFF0A4458), dawnBottom = Color(0xFF2F9C9C),
        body = Color(0xFF33203F), rim = Color(0xFFA4648F), lip = Color(0xFF8FF2E6), line = Color(0xFF5FD8D0), ground = Color(0xFF04151F),
    ),
    WorldLook(
        top = Color(0xFF1A0819), bottom = Color(0xFF45133A), dawnTop = Color(0xFF4A1C50), dawnBottom = Color(0xFFC4677F),
        body = Color(0xFF5C1A42), rim = Color(0xFFE079A8), lip = Color(0xFFFFE6F0), line = Color(0xFFFF9CC4), ground = Color(0xFF1C0818),
    ),
    WorldLook(
        top = Color(0xFF06061A), bottom = Color(0xFF1E1850), dawnTop = Color(0xFF1F1A58), dawnBottom = Color(0xFF7C5FB8),
        body = Color(0xFF2A2468), rim = Color(0xFF8F80DC), lip = Color(0xFFD9CCFF), line = Color(0xFFBBA9F2), ground = Color(0xFF0B0A24),
    ),
)

/** Colours that mean the same thing in every world. */
internal object Light {
    /** Good: Sky Stars, rings, shards and marshmallows. */
    val Gold = Color(0xFFFFD76A)
    /** Dangerous. */
    val Red = Color(0xFFFF6B5E)
    /** A wall that moves. */
    val Moving = Color(0xFFFF9340)
    /** Air and water that push, and the shield. */
    val Pale = Color(0xFFCFE6FF)
    val HotCentre = Color(0xFFFFFBE0)
    /** The dark card the endless modes use for their ready card. */
    val Card = Color(0xE01E1A3A)
    val CardText = Color(0xFFDCD8F2)
    val Dim = Color(0xFFC3BFE0)
    val Night = Color(0xFF06061A)
}

/* Small drawing helpers */

internal fun dotted(on: Float, off: Float): PathEffect = PathEffect.dashPathEffect(floatArrayOf(on, off))

/** A path through points given as x, y, x, y and so on. */
internal fun pathOf(vararg xy: Float, close: Boolean = false): Path = Path().apply {
    moveTo(xy[0], xy[1])
    for (i in 2 until xy.size step 2) lineTo(xy[i], xy[i + 1])
    if (close) close()
}

internal fun DrawScope.shape(color: Color, vararg xy: Float, alpha: Float = 1f) = drawPath(pathOf(*xy, close = true), color, alpha)

internal fun DrawScope.trace(color: Color, width: Float, vararg xy: Float, alpha: Float = 1f, dash: PathEffect? = null) =
    drawPath(pathOf(*xy), color, alpha, round(width, dash))

internal fun round(width: Float, dash: PathEffect? = null) = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = dash)

internal fun DrawScope.placed(x: Float, y: Float, k: Float = 1f, degrees: Float = 0f, block: DrawScope.() -> Unit) = withTransform({
    translate(x, y)
    rotate(degrees, Offset.Zero)
    scale(k, k, Offset.Zero)
}, block)

/* Shared pieces */

/** A cut Star Shard, [half] tall from its middle to a tip. */
internal fun DrawScope.shard(x: Float, y: Float, half: Float) {
    glow(x, y, half * 2.6f, Light.Gold.copy(alpha = 0.45f))
    val w = half * 0.6f
    shape(Light.Gold, x, y - half, x + w, y, x, y + half, x - w, y)
    shape(Color(0xFFFFF6CF), x, y - half, x + w, y, x, y + half * 0.2f)
    shape(Color(0xFFD99A35), x - w, y, x, y + half * 0.2f, x, y + half)
}

/** Slowly turning beams behind a shard, fading out along their [length]. */
internal fun DrawScope.beams(x: Float, y: Float, length: Float, turn: Float, alpha: Float) {
    val light = Brush.radialGradient(
        listOf(Light.Gold.copy(alpha = alpha), Light.Gold.copy(alpha = 0f)), center = Offset(x, y), radius = length,
    )
    for (i in 0 until 8) {
        val a = i * 0.7854f + turn
        drawPath(
            pathOf(
                x, y,
                x + cos(a - 0.06f) * length, y + sin(a - 0.06f) * length,
                x + cos(a + 0.06f) * length, y + sin(a + 0.06f) * length,
                close = true,
            ),
            light,
        )
    }
}

private object LanternArt {
    val case = svgPath("M-18 -20L18 -20L22 0L16 22L-16 22L-22 0Z")
    val crack = svgPath("M-7 -19L1 -9L-5 -1L4 10")
}

/** The Sky Lantern on its post. While [cracked] only a small spark is left in it. */
internal fun DrawScope.lantern(x: Float, y: Float, k: Float, t: Float, cracked: Boolean) = placed(x, y, k) {
    val edge = Color(0xFFFFE7A0)
    glow(0f, 0f, if (cracked) 54f else 130f, Light.Gold.copy(alpha = (if (cracked) 0.38f else 0.6f) + 0.08f * sin(t * 5f)))
    trace(Color(0xFF8A81B8), 5f, 0f, 24f, 0f, 62f)
    drawPath(LanternArt.case, if (cracked) Color(0xFF2A2450) else Color(0xFFF2B95A))
    drawPath(LanternArt.case, edge, style = round(2.6f))
    trace(edge, 3.5f, -11f, -28f, 11f, -28f)
    if (cracked) {
        drawPath(LanternArt.crack, edge, style = round(2f))
        drawCircle(Color(0xFFFFF3C0), 4f + sin(t * 6f) * 0.6f, Offset(2f, 4f))
    } else {
        shape(Color(0xFFFFF6CF), 0f, -14f, 9f, 1f, 0f, 16f, -9f, 1f)
    }
}

private object IsleArt {
    val rock = svgPath("M-70 0L-46 -9L-12 -13L30 -11L70 0L56 20L38 30L26 52L4 66L-14 48L-34 38L-52 18Z")
    val facets = svgPath("M-34 38L-20 12L4 66M38 30L18 12L4 66M-20 12L18 12")
    val rim = svgPath("M-70 0L-46 -9L-12 -13L30 -11L70 0")
}

internal enum class IsleKind { Forest, Ocean, Candy, Galaxy, Village, Bare }

/** A floating island on a 140 wide grid, lit along its top edge in [color]. Unlit islands are grey-violet. */
internal fun DrawScope.isle(x: Float, y: Float, k: Float, color: Color, kind: IsleKind, lit: Boolean, t: Float = 0f, cracked: Boolean = true) {
    if (lit) glow(x, y - 10f * k, 122f * k, color.copy(alpha = 0.32f))
    val rim = if (lit) color else Color(0xFF6B6796)
    fun tone(c: Color) = if (lit) c else Color(0xFF4A4674)
    placed(x, y, k) {
        val stone = if (lit) lerp(color, Color(0xFF1E1A3A), 0.55f) else Color(0xFF36325C)
        drawPath(IsleArt.rock, Brush.verticalGradient(listOf(stone, Color(0xFF17142F)), startY = -10f, endY = 64f))
        drawPath(IsleArt.facets, rim, 0.3f, round(1.2f))
        drawPath(IsleArt.rock, rim, 0.6f, round(1.4f))
        drawPath(IsleArt.rim, rim, style = round(4f))
        when (kind) {
            IsleKind.Forest -> {
                for ((a, h) in listOf(-34f to 40f, -8f to 66f, 18f to 48f, 42f to 30f)) {
                    shape(tone(Color(0xFF4A3427)), a - 5f, -8f, a - 4f, -h, a + 4f, -h - 3f, a + 6f, -8f)
                    trace(tone(Color(0xFFC4EE7C)), 3.5f, a - 4f, -h, a + 4f, -h - 3f)
                    trace(tone(Color(0xFF4A3427)), 3.5f, a, -h * 0.6f, a + 13f, -h * 0.8f)
                }
            }
            IsleKind.Ocean -> {
                for ((a, h) in listOf(-30f to 30f, 4f to 52f, 34f to 34f)) {
                    val coral = tone(Color(0xFFA4648F))
                    trace(coral, 7f, a, -8f, a, -h)
                    trace(coral, 5f, a, -h * 0.5f, a - 11f, -h * 0.8f, a - 11f, -h * 0.95f)
                    trace(coral, 5f, a, -h * 0.6f, a + 10f, -h * 0.88f)
                    drawCircle(tone(Color(0xFF8FF2E6)), 3f, Offset(a, -h))
                    drawCircle(tone(Color(0xFF8FF2E6)), 2.4f, Offset(a + 10f, -h * 0.88f))
                }
                drawCircle(tone(Light.Pale), 6f, Offset(-14f, -56f), style = Stroke(1.6f))
                drawCircle(tone(Light.Pale), 4f, Offset(20f, -62f), style = Stroke(1.4f))
            }
            IsleKind.Candy -> {
                for ((a, h, r) in listOf(Triple(-32f, 34f, 10f), Triple(2f, 54f, 15f), Triple(36f, 32f, 9f))) {
                    trace(tone(Color(0xFFFFE6F0)), 3f, a, -8f, a, -h)
                    drawCircle(tone(Color(0xFF7A2050)), r, Offset(a, -h))
                    drawCircle(tone(Color(0xFFFF9CC4)), r, Offset(a, -h), style = Stroke(2.4f))
                    drawCircle(tone(Color(0xFFFFE6F0)), r * 0.45f, Offset(a, -h), style = Stroke(2f))
                }
            }
            IsleKind.Galaxy -> {
                for ((a, h, w) in listOf(Triple(-34f, 30f, 8f), Triple(-10f, 58f, 11f), Triple(16f, 40f, 9f), Triple(40f, 24f, 7f))) {
                    val edge = floatArrayOf(a - w, -8f, a - w * 0.7f, -h + 8f, a, -h, a + w * 0.8f, -h + 12f, a + w, -8f)
                    shape(tone(Color(0xFF3F3590)), *edge)
                    trace(tone(Color(0xFFBBA9F2)), 1.8f, *edge)
                    trace(tone(Color(0xFFBBA9F2)), 1f, a, -h, a + 1f, -8f, alpha = 0.6f)
                }
            }
            IsleKind.Village -> {
                for ((a, roof) in listOf(-46f to Color(0xFFFF9CC4), 30f to Color(0xFF78D8D2))) {
                    drawRect(Color(0xFF2E2852), Offset(a, -30f), Size(24f, 24f))
                    shape(lerp(roof, Color(0xFF1E1A3A), 0.35f), a - 4f, -28f, a + 12f, -44f, a + 28f, -28f)
                    trace(roof, 1.8f, a - 4f, -28f, a + 12f, -44f, a + 28f, -28f)
                    roundBox(a + 8f, -23f, 8f, 9f, 2f, Light.Gold)
                }
                lantern(0f, -52f, 0.75f, t, cracked)
            }
            IsleKind.Bare -> Unit
        }
    }
}

/** The Whirlwind: spinning arcs of pale light with two eyes. */
internal fun DrawScope.whirlwind(x: Float, y: Float, k: Float, t: Float) = placed(x, y, k) {
    glow(0f, 0f, 110f, Color(0x4DB9A4FF))
    for (i in 0 until 4) {
        val r = 20f + i * 13f
        drawArc(
            Color(0xFFD9CCFF), Math.toDegrees((t * 0.7f + i * 1.1f).toDouble()).toFloat(), 235f - i * 23f, false,
            Offset(-r, -r), Size(r * 2f, r * 2f), alpha = 0.75f - i * 0.13f, style = round(9f - i * 1.6f),
        )
    }
    drawOval(Color.White, Offset(-8.6f, -5.6f), Size(5.2f, 7.2f))
    drawOval(Color.White, Offset(4.4f, -5.6f), Size(5.2f, 7.2f))
}
