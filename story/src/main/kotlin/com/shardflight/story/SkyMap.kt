package com.shardflight.story

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shardflight.designsystem.BirdImage
import com.shardflight.designsystem.BirdStyle
import com.shardflight.designsystem.Pill
import com.shardflight.designsystem.Sf
import com.shardflight.designsystem.TopBar
import com.shardflight.engine.compose.glow
import com.shardflight.story.rules.LevelCatalog
import com.shardflight.story.rules.WorldSpec

private val MapHeight = 1150.dp

private data class Spot(val leftPercent: Float, val top: Dp)

private val worldSpots = listOf(Spot(26f, 790.dp), Spot(72f, 570.dp), Spot(28f, 345.dp), Spot(70f, 115.dp))
private val villageSpot = Spot(50f, 930.dp)

@Composable
internal fun SkyMapScreen(
    stars: Map<Int, Int>,
    hero: BirdStyle,
    onBack: () -> Unit,
    onVillage: () -> Unit,
    onWorld: (Int) -> Unit,
) {
    val worlds = LevelCatalog.worlds
    // Follows real progress, so the hero does not jump to the last world when a debug build opens them all.
    val current = worlds.indices.last { isWorldUnlocked(it, stars, unlockAll = false) }
    val shards = worlds.count { (stars[it.levels.last().number] ?: 0) > 0 }
    val scroll = rememberScrollState()
    val density = LocalDensity.current
    var scrolled by remember { mutableStateOf(false) }
    LaunchedEffect(scroll.maxValue) {
        if (!scrolled && scroll.maxValue > 0) {
            val target = with(density) { worldSpots[current].top.toPx() } - scroll.viewportSize * 0.45f
            scroll.scrollTo(target.toInt().coerceIn(0, scroll.maxValue))
            scrolled = true
        }
    }
    Column(Modifier.fillMaxSize().background(Sf.Night).windowInsetsPadding(WindowInsets.safeDrawing)) {
        TopBar("Sky map", onBack, titleColor = Color.White) {
            Pill {
                repeat(4) { ShardIcon(filled = it < shards) }
                Text("$shards/4", fontWeight = FontWeight.Bold, color = Sf.Ink, fontSize = 14.sp)
            }
        }
        Box(Modifier.fillMaxWidth().weight(1f).verticalScroll(scroll)) {
            BoxWithConstraints(
                Modifier
                    .fillMaxWidth()
                    .height(MapHeight)
                    .background(
                        Brush.verticalGradient(
                            0f to Sf.Night, 0.16f to Color(0xFF5D52B0), 0.4f to Color(0xFFD9A9D6),
                            0.66f to Sf.Sky, 1f to Sf.Cloud,
                        ),
                    ),
            ) {
                val w = maxWidth
                Canvas(Modifier.fillMaxSize()) {
                    val pts = (listOf(villageSpot.copy(top = 1010.dp)) + worldSpots.map { it.copy(top = it.top + 60.dp) })
                        .map { Offset(size.width * it.leftPercent / 100f, it.top.toPx()) }
                    val p = Path().apply {
                        moveTo(pts[0].x, pts[0].y)
                        pts.drop(1).forEach { lineTo(it.x, it.y) }
                    }
                    drawPath(p, Color.White, alpha = 0.9f, style = Stroke(4.dp.toPx(), cap = StrokeCap.Round, pathEffect = dotted(2f, 12.dp.toPx())))
                }
                MapSpot(w, villageSpot, enabled = true, onClick = onVillage, title = "Sky Village", subtitle = "Watch the story again") {
                    VillageArt(Modifier.size(150.dp, 130.dp))
                }
                worlds.forEachIndexed { i, world ->
                    val locked = !isWorldUnlocked(i, stars)
                    val earned = world.levels.sumOf { stars[it.number] ?: 0 }
                    MapSpot(
                        w, worldSpots[i], enabled = !locked, onClick = { onWorld(i) },
                        title = world.name,
                        subtitle = if (locked) "Finish ${worlds[i - 1].name}" else "★ $earned of 30",
                        locked = locked,
                        hero = if (i == current) hero else null,
                    ) {
                        IslandArt(world, locked, Modifier.size(150.dp, 105.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun MapSpot(
    width: Dp,
    spot: Spot,
    enabled: Boolean,
    onClick: () -> Unit,
    title: String,
    subtitle: String,
    locked: Boolean = false,
    hero: BirdStyle? = null,
    art: @Composable () -> Unit,
) {
    Column(
        Modifier
            .offset(x = width * (spot.leftPercent / 100f) - 85.dp, y = spot.top)
            .width(170.dp)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(contentAlignment = Alignment.TopCenter) {
            art()
            if (hero != null) BirdImage(hero, 60.dp, Modifier.offset(y = (-40).dp), bob = true)
        }
        Column(
            Modifier
                .shadow(2.dp, RoundedCornerShape(14.dp))
                .background(Color(0xF2FFFFFF), RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Sf.Ink)
            androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically) {
                if (locked) Icon(Icons.Filled.Lock, contentDescription = null, tint = Sf.InkSoft, modifier = Modifier.size(13.dp).padding(end = 2.dp))
                Text(subtitle, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Sf.InkSoft)
            }
        }
    }
}

@Composable
internal fun ShardIcon(filled: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier.size(12.dp, 15.dp)) {
        val p = Path().apply {
            moveTo(size.width / 2f, 0f); lineTo(size.width, size.height / 2f)
            lineTo(size.width / 2f, size.height); lineTo(0f, size.height / 2f); close()
        }
        if (filled) drawPath(p, Sf.Sun)
        drawPath(p, if (filled) Color(0xFFE6A94B) else Color(0xFFB9B4D6), style = Stroke(2.dp.toPx()))
    }
}

/** World island on a 160 x 112 grid. */
@Composable
internal fun IslandArt(world: WorldSpec, locked: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val s = size.width / 160f
        withTransform({ scale(s, s, Offset.Zero) }) {
            if (!locked) glow(80f, 50f, 80f, Color(0x55FFFFFF))
            val (top, side) = when (world.id) {
                "forest" -> Sf.Leaf to Sf.Wood
                "ocean" -> Sf.Aqua to Color(0xFF4BB3AE)
                "candy" -> Sf.Pink to Color(0xFFE58BB0)
                else -> Sf.Lavender to Color(0xFF6E62B8)
            }
            island(80f, 50f, 72f, mute(top, locked), mute(side, locked))
            decorate(world.id, locked)
        }
    }
}

private fun DrawScope.decorate(id: String, locked: Boolean) {
    when (id) {
        "forest" -> {
            tree(80f, 20f, 0.6f, locked)
            drawCircle(mute(Sf.Pink, locked), 4f, Offset(40f, 44f))
            drawCircle(mute(Sf.Sun, locked), 4f, Offset(118f, 46f))
        }
        "ocean" -> {
            drawCircle(mute(Color.White, locked), 9f, Offset(60f, 22f), style = Stroke(3f))
            drawCircle(mute(Color.White, locked), 6f, Offset(84f, 12f), style = Stroke(3f))
            drawCircle(mute(Color(0xFFFF9E8A), locked), 8f, Offset(108f, 36f))
        }
        "candy" -> {
            drawRect(mute(Color.White, locked), Offset(78f, 18f), androidx.compose.ui.geometry.Size(4f, 26f))
            drawCircle(mute(Color(0xFFFF7FA8), locked), 12f, Offset(80f, 18f))
            drawCircle(mute(Color.White, locked), 6f, Offset(80f, 18f))
            drawCircle(mute(Color(0xFF9BE0C9), locked), 7f, Offset(50f, 40f))
            drawCircle(mute(Sf.Lavender, locked), 7f, Offset(108f, 40f))
        }
        else -> {
            drawCircle(mute(Sf.Sun, locked), 13f, Offset(80f, 22f))
            drawOval(
                mute(Color.White, locked), Offset(56f, 16f), androidx.compose.ui.geometry.Size(48f, 12f),
                style = Stroke(3f),
            )
        }
    }
}

@Composable
private fun VillageArt(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val s = size.width / 160f
        withTransform({ scale(s, s, Offset.Zero) }) {
            island(80f, 96f, 72f, Sf.Leaf, Sf.Bark)
            house(18f, 68f, Sf.Pink)
            house(110f, 70f, Sf.Aqua)
            lantern(80f, 42f, 22f, cracked = true)
        }
    }
}
