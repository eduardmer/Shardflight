package com.shardflight.story

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.shardflight.engine.World
import com.shardflight.engine.compose.StarField
import kotlin.math.min

private val Stars = StarField(80, 21, 1f).stars

/** The story's night sky, for screens outside story mode. */
@Composable
fun NightBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        drawRect(Brush.verticalGradient(0f to Light.Night, 0.55f to Color(0xFF241B55), 1f to Color(0xFF4A2A5C)))
        Stars.forEachIndexed { i, (x, y, r) ->
            drawCircle(
                Color.White, r * 0.7f * density, Offset(x / World.WIDTH * size.width, y * size.height),
                alpha = (0.35f + i % 4 * 0.12f) * (1f - y * 0.6f),
            )
        }
    }
}

/** Sky Village at the bottom of its space. Its Lantern is mended once [lanternLit]. */
@Composable
fun SkyVillage(lanternLit: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        // The island is about 140 wide and reaches 66 below its rim; the rest is room for a bird above it.
        val k = min(size.width / 230f, size.height / 290f)
        isle(size.width / 2f, size.height - 70f * k, k, Light.Gold, IsleKind.Village, lit = true, cracked = !lanternLit)
    }
}
