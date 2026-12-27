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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Colours of one bird in the flock. */
data class BirdStyle(val id: String, val name: String, val body: Color, val belly: Color, val accent: Color, val unlockHint: String)

object Birds {
    val Pip = BirdStyle("pip", "Pip", Color(0xFFFF8E7F), Color(0xFFFFE9D6), Color(0xFF45B8B1), "Ready from the start")
    val Bubbles = BirdStyle("bubbles", "Bubbles", Color(0xFF7CC6F2), Color(0xFFE6F6FF), Color(0xFF2F7FC1), "Joins after Bubble Ocean")
    val Cherry = BirdStyle("cherry", "Cherry", Color(0xFFF6A9C8), Color(0xFFFFF0F6), Color(0xFFE2557F), "Joins after Candy Kingdom")
    val Midnight = BirdStyle("midnight", "Midnight", Color(0xFFA99BEA), Color(0xFFEEE9FF), Color(0xFF34356F), "Joins after Star Galaxy")
    val Keeper = BirdStyle("keeper", "Sky Keeper", Color(0xFFEFE3CC), Color(0xFFFFF8EC), Color(0xFFB9A27A), "")
    val Chick = BirdStyle("chick", "Forest chick", Color(0xFFFFD9C2), Color(0xFFFFF3EA), Color(0xFF9BD99A), "")

    val flock = listOf(Pip, Bubbles, Cherry, Midnight)

    fun byId(id: String): BirdStyle = flock.firstOrNull { it.id == id } ?: Pip
}

/**
 * Draws a bird centred on [center] (the middle of its body), [width] wide.
 * Artwork is laid out on a 120 x 112 grid.
 */
fun DrawScope.drawBird(
    center: Offset,
    width: Float,
    style: BirdStyle,
    wingDegrees: Float = 0f,
    rotationDegrees: Float = 0f,
    locked: Boolean = false,
    shadow: Boolean = true,
    alpha: Float = 1f,
) {
    val s = width / 120f
    val body = if (locked) Sf.Locked else style.body
    val belly = if (locked) Color(0xFFE3E8EF) else style.belly
    val accent = if (locked) Color(0xFFBFC7D4) else style.accent
    val leaf = if (locked) Sf.Locked else Sf.LeafDark
    withTransform({
        translate(center.x, center.y)
        rotate(rotationDegrees, Offset.Zero)
        scale(s, s, Offset.Zero)
        translate(-60f, -58f)
    }) {
        if (shadow) drawOval(Color.Black, Offset(30f, 98f), Size(60f, 12f), alpha = 0.12f * alpha)
        val sprout = Path().apply {
            moveTo(60f, 24f)
            cubicTo(54f, 12f, 62f, 4f, 72f, 6f)
            cubicTo(71f, 15f, 67f, 20f, 60f, 24f)
            close()
        }
        drawPath(sprout, leaf, alpha = alpha)
        drawCircle(body, 36f, Offset(60f, 58f), alpha = alpha)
        drawOval(belly, Offset(42f, 52f), Size(44f, 36f), alpha = alpha)
        rotate(-25f + wingDegrees, Offset(34f, 64f)) {
            drawOval(body, Offset(19f, 54f), Size(30f, 20f), alpha = alpha)
            drawOval(Color.Black, Offset(19f, 54f), Size(30f, 20f), alpha = 0.12f * alpha, style = Stroke(2f))
        }
        val scarf = Path().apply {
            moveTo(30f, 82f)
            quad(30f, 82f, 60f, 95f, 90f, 82f)
            lineTo(91f, 89f)
            quad(91f, 89f, 60f, 103f, 29f, 89f)
            close()
        }
        drawPath(scarf, accent, alpha = alpha)
        if (!locked) {
            drawCircle(Color.White, 8f, Offset(72f, 50f), alpha = alpha)
            drawCircle(Color(0xFF2D2433), 4.5f, Offset(74.5f, 51f), alpha = alpha)
            drawCircle(Color.White, 1.5f, Offset(76f, 49f), alpha = alpha)
            val beak = Path().apply {
                moveTo(93f, 56f)
                quad(93f, 56f, 104f, 60f, 93f, 65f)
                quad(93f, 65f, 89f, 60.5f, 93f, 56f)
                close()
            }
            drawPath(beak, Color(0xFFF2B38A), alpha = alpha)
            drawCircle(Color(0xFFFF6F7D), 4f, Offset(62f, 62f), alpha = 0.35f * alpha)
        }
    }
}

private fun Path.quad(x0: Float, y0: Float, cx: Float, cy: Float, x: Float, y: Float) {
    cubicTo(
        x0 + 2f / 3f * (cx - x0), y0 + 2f / 3f * (cy - y0),
        x + 2f / 3f * (cx - x), y + 2f / 3f * (cy - y),
        x, y,
    )
}

/** A bird as a composable, optionally bobbing up and down. */
@Composable
fun BirdImage(style: BirdStyle, width: Dp, modifier: Modifier = Modifier, locked: Boolean = false, bob: Boolean = false, shadow: Boolean = true) {
    val lift = if (bob) {
        rememberInfiniteTransition(label = "bob").animateFloat(
            initialValue = 0f,
            targetValue = -10f,
            animationSpec = infiniteRepeatable(tween(1200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "lift",
        )
    } else {
        null
    }
    Canvas(
        modifier
            .size(width, width * (112f / 120f))
            .graphicsLayer { translationY = (lift?.value ?: 0f).dp.toPx() },
    ) {
        drawBird(Offset(size.width / 2f, size.height * 58f / 112f), size.width, style, locked = locked, shadow = shadow)
    }
}

/** Compact width of a bird whose body radius in world units is [bodyRadius]. */
fun birdWidthFor(bodyRadius: Float): Float = bodyRadius * 120f / 36f

