package com.shardflight.designsystem

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

/** Colours of one bird in the flock: [body] is the light it gives off, [belly] its bright chest, [accent] its shaded feathers. */
data class BirdStyle(val id: String, val name: String, val body: Color, val belly: Color, val accent: Color, val unlockHint: String)

object Birds {
    val Pip = BirdStyle("pip", "Pip", Color(0xFFFF8E7F), Color(0xFFFFF0D2), Color(0xFFB8433F), "Ready from the start")
    val Bubbles = BirdStyle("bubbles", "Bubbles", Color(0xFF7CC6F2), Color(0xFFF2FBFF), Color(0xFF2468A8), "Joins after Bubble Ocean")
    val Cherry = BirdStyle("cherry", "Cherry", Color(0xFFFF9CC4), Color(0xFFFFF2F8), Color(0xFFB52A5E), "Joins after Candy Kingdom")
    val Midnight = BirdStyle("midnight", "Midnight", Color(0xFFA99BEA), Color(0xFFF3EEFF), Color(0xFF3A3488), "Joins after Star Galaxy")
    val Keeper = BirdStyle("keeper", "Sky Keeper", Color(0xFFE8D6B0), Color(0xFFFFFAF0), Color(0xFF8C7044), "")
    val Chick = BirdStyle("chick", "Forest chick", Color(0xFFFFD08A), Color(0xFFFFFBE8), Color(0xFFB87A3C), "")

    val flock = listOf(Pip, Bubbles, Cherry, Midnight)

    fun byId(id: String): BirdStyle = flock.firstOrNull { it.id == id } ?: Pip
}

/** Parses SVG path data once, so drawing code can keep the result. */
fun svgPath(data: String): Path = PathParser().parsePathString(data).toPath()

/** One bird's silhouette, facing right, with the middle of its body at 0, 0 and a body radius of about 14. */
private class BirdShape(tail: String, body: String, wing: String, beak: String, val eyeX: Float, val eyeY: Float, val eyeR: Float) {
    val tail = svgPath(tail)
    val body = svgPath(body)
    val wing = svgPath(wing)
    val beak = svgPath(beak)
}

private object BirdArt {
    val shapes = mapOf(
        "pip" to BirdShape(
            "M-15 1L-33 -7L-28 0L-34 6L-14 7Z",
            "M15 -5C14 -14 3 -17 -5 -11C-11 -6 -16 -2 -21 2C-15 10 -6 13 2 12C11 10 16 4 15 -5Z",
            "M5 -2C1 -11 -9 -21 -23 -24C-22 -17 -20 -14 -17 -10C-15 -3 -8 4 0 4Z",
            "M14.5 -7L22 -3.5L14.5 -1Z", 8.5f, -6.5f, 2.1f,
        ),
        "bubbles" to BirdShape(
            "M-12 0C-20 -12 -30 -13 -32 -9C-28 -5 -28 5 -32 10C-28 13 -19 10 -12 4Z",
            "M15 -1C15 -11 8 -16 -1 -16C-11 -16 -17 -8 -17 0C-17 9 -10 15 0 15C10 15 15 8 15 -1Z",
            "M4 -1C0 -10 -9 -17 -20 -16C-23 -9 -18 0 -10 3C-5 5 1 4 4 -1Z",
            "M14 -5L20 -2.5Q21 0 14.5 2Z", 7.5f, -5f, 2.4f,
        ),
        "cherry" to BirdShape(
            "M-13 3L-37 -3L-26 5L-36 15L-11 9Z",
            "M14 -8C12 -15 3 -15 -1 -9C-4 -4 -11 0 -19 5C-13 11 -4 12 3 9C10 5 15 0 14 -8Z",
            "M4 -2C4 -14 -3 -26 -15 -32C-17 -20 -15 -5 -3 4Z",
            "M13.5 -9.5L31 -7.5L13.5 -5.5Z", 8f, -8.5f, 1.9f,
        ),
        "midnight" to BirdShape(
            "M-12 6L-27 7L-25 12L-28 17L-9 13Z",
            "M15 -6C15 -10 14 -14 12 -20C8 -17 4 -16 0 -16C-3 -18 -6 -19 -9 -21C-10 -14 -13 -9 -16 0C-17 9 -9 15 0 15C10 14 16 6 15 -6Z",
            "M3 -1C-1 -12 -14 -20 -29 -18C-29 -13 -27 -11 -25 -8C-25 -5 -22 -2 -20 0C-14 6 -4 7 3 -1Z",
            "M13 -4L18 0L12.5 2Z", 7f, -6f, 3.4f,
        ),
        "keeper" to BirdShape(
            "M-13 4L-30 2L-27 8L-31 13L-9 11Z",
            "M15 -9C15 -17 6 -21 -1 -17C-8 -13 -15 -7 -19 3C-14 12 -5 15 3 13C12 10 16 1 15 -9Z",
            "M3 -2C-3 -11 -16 -17 -30 -13C-27 -8 -26 -6 -24 -3C-18 5 -6 8 2 4Z",
            "M14.5 -11Q24 -9 22 -1Q18 -4 14 -4Z", 8f, -9f, 2f,
        ),
        "chick" to BirdShape(
            "M-9 2L-18 -2L-16 6Z",
            "M11 -2C11 -9 5 -12 -1 -12C-8 -12 -12 -6 -12 0C-12 7 -6 11 0 11C7 11 11 6 11 -2Z",
            "M1 0C-2 -6 -8 -9 -14 -8C-14 -2 -9 4 -2 4Z",
            "M10 -5L16 -2.5L10.5 0Z", 5f, -4f, 1.8f,
        ),
    )
    val pipCrest = svgPath("M4 -15C1 -22 -3 -24 -8 -24C-6 -19 -4 -16 -1 -13Z")
    val pipScarf = svgPath("M11 4C6 9 -2 11 -10 8L-11 12C-2 16 9 13 14 7Z")
    val cherryCrest = svgPath("M3 -13C0 -20 -5 -21 -10 -19C-7 -16 -5 -13 -2 -10Z")
    val keeperLines = svgPath("M5 -14Q12 -15 16 -12M-2 9Q3 14 7 9")
    val wingStar = svgPath("M0 -2L0.6 -0.7L2 -0.6L0.9 0.4L1.2 1.8L0 1L-1.2 1.8L-0.9 0.4L-2 -0.6L-0.6 -0.7Z")
    val wingStars = listOf(Offset(-12f, -9f), Offset(-19f, -11f), Offset(-7f, -3f), Offset(-16f, -4f))
}

private val EyeInk = Color(0xFF231433)
private val Scarf = Color(0xFF45B8B1)

/** Width in units of the grid the silhouettes are drawn on. */
private const val BIRD_GRID = 56f

/**
 * Draws a bird with the middle of its body at [center], [width] wide from tail to beak.
 * [wing] is 1 with the wing raised and -1 with it down. [time] moves Pip's scarf and Bubbles' bubbles.
 * [light] is the strength of the glow around the bird; use 0 on bright backgrounds.
 */
fun DrawScope.drawBird(
    center: Offset,
    width: Float,
    style: BirdStyle,
    wing: Float = 0.8f,
    rotationDegrees: Float = 0f,
    locked: Boolean = false,
    alpha: Float = 1f,
    time: Float = 0f,
    light: Float = 1f,
) {
    val shape = BirdArt.shapes.getValue(style.id)
    val k = width / BIRD_GRID
    val body = if (locked) Sf.Locked else style.body
    val core = if (locked) Color(0xFFE9EDF3) else style.belly
    val deep = if (locked) Color(0xFFAEB7C6) else style.accent
    val lift = if (wing in -0.12f..0.12f) (if (wing < 0f) -0.12f else 0.12f) else wing
    if (light > 0f && !locked) {
        val r = 46f * k
        drawCircle(
            Brush.radialGradient(listOf(body.copy(alpha = 0.5f * light * alpha), body.copy(alpha = 0f)), center, r),
            r, center,
        )
    }
    withTransform({
        translate(center.x, center.y)
        rotate(rotationDegrees, Offset.Zero)
        scale(k, k, Offset.Zero)
    }) {
        withTransform({
            translate(3f, -3f)
            scale(0.86f, lift * 0.9f, Offset.Zero)
        }) { drawPath(shape.wing, deep, alpha) }
        if (style.id == "pip") {
            val s = sin(time * 7f) * 3f
            val ribbon = Path().apply {
                moveTo(-1f, 8f)
                cubicTo(-12f, 11f + s, -22f, 6f - s, -34f, 13f + s)
                lineTo(-32f, 17f + s)
                cubicTo(-22f, 11f - s, -12f, 17f + s, 0f, 12f)
                close()
            }
            drawPath(ribbon, if (locked) deep else Scarf, alpha)
        }
        drawPath(shape.tail, deep, alpha)
        drawPath(shape.tail, body, 0.7f * alpha, Stroke(1f, join = StrokeJoin.Round))
        drawPath(
            shape.body,
            Brush.radialGradient(
                0f to core, 0.36f to lerp(core, body, 0.5f), 0.72f to body, 1f to deep,
                center = Offset(3f, 3f), radius = 22f,
            ),
            alpha,
        )
        when (style.id) {
            "pip" -> {
                drawPath(BirdArt.pipCrest, if (locked) deep else Color(0xFFFFB547), alpha)
                drawPath(BirdArt.pipScarf, if (locked) deep else Scarf, alpha)
            }
            "cherry" -> drawPath(BirdArt.cherryCrest, deep, alpha)
            "keeper" -> drawPath(BirdArt.keeperLines, deep, alpha, Stroke(1.6f, cap = StrokeCap.Round))
            "midnight" -> if (!locked) drawCircle(Color(0xFFEFE9FF), 5.6f, Offset(shape.eyeX, shape.eyeY), alpha)
            "bubbles" -> if (!locked && light > 0f) {
                for (i in 0 until 3) {
                    val u = (time * 0.7f + i / 3f) % 1f
                    drawCircle(
                        Color(0xFFD9F4FF), 1.4f + u * 2.2f, Offset(-22f - u * 18f, -6f + i * 6f - u * 8f),
                        (1f - u) * alpha, Stroke(1.1f),
                    )
                }
            }
        }
        val beak = when {
            locked -> deep
            style.id == "midnight" || style.id == "keeper" -> Color(0xFFE9B860)
            else -> Color(0xFFFFC27A)
        }
        drawPath(shape.beak, beak, alpha)
        if (!locked) {
            drawCircle(EyeInk, shape.eyeR, Offset(shape.eyeX, shape.eyeY), alpha)
            drawCircle(Color.White, shape.eyeR * 0.34f, Offset(shape.eyeX + shape.eyeR * 0.35f, shape.eyeY - shape.eyeR * 0.4f), alpha)
        }
        withTransform({
            translate(-1f, -1f)
            scale(1f, lift, Offset.Zero)
        }) {
            drawPath(shape.wing, lerp(body, deep, 0.28f), alpha)
            drawPath(shape.wing, core, 0.75f * alpha, Stroke(1.1f, join = StrokeJoin.Round))
            if (style.id == "midnight" && !locked) {
                for (p in BirdArt.wingStars) {
                    withTransform({ translate(p.x, p.y) }) { drawPath(BirdArt.wingStar, Color(0xFFFFE9A8), alpha) }
                }
            }
        }
    }
}

/** A bird as a composable, optionally bobbing up and down with beating wings. Set [glow] on dark backgrounds. */
@Composable
fun BirdImage(style: BirdStyle, width: Dp, modifier: Modifier = Modifier, locked: Boolean = false, bob: Boolean = false, glow: Boolean = false) {
    val clock = if (bob) {
        rememberInfiniteTransition(label = "bob").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "lift",
        )
    } else {
        null
    }
    Canvas(
        modifier
            .size(width, width * (112f / 120f))
            .graphicsLayer { translationY = -(clock?.value ?: 0f) * 10.dp.toPx() },
    ) {
        val t = clock?.value ?: 0f
        drawBird(
            center = Offset(size.width * 0.54f, size.height * 0.6f),
            width = size.width * 0.8f,
            style = style,
            wing = if (bob) 0.35f + 0.5f * sin(t * PI.toFloat() * 2f) else 0.8f,
            locked = locked,
            time = t,
            light = if (glow) 1f else 0f,
        )
    }
}

/** Width of a bird whose body radius in world units is [bodyRadius]. */
fun birdWidthFor(bodyRadius: Float): Float = bodyRadius * BIRD_GRID / 14f
