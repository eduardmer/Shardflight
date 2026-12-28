package com.shardflight.story

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shardflight.designsystem.BirdImage
import com.shardflight.designsystem.BirdStyle
import com.shardflight.designsystem.StarIcon
import com.shardflight.designsystem.TopBar
import com.shardflight.engine.World
import com.shardflight.engine.compose.StarField
import com.shardflight.story.rules.LevelCatalog

private val MapHeight = 1150.dp

private data class Spot(val leftPercent: Float, val top: Dp)

private val worldSpots = listOf(Spot(28f, 740.dp), Spot(70f, 520.dp), Spot(29f, 300.dp), Spot(70f, 70.dp))
private val villageSpot = Spot(50f, 945.dp)

/** The sky map with Sky Village and the four world islands. */
@Composable
fun SkyMapScreen(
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
    Column(Modifier.fillMaxSize().background(Light.Night).windowInsetsPadding(WindowInsets.safeDrawing)) {
        TopBar("Sky map", onBack, titleColor = Color.White) {
            CountPill("$shards/4") { repeat(4) { ShardIcon(filled = it < shards) } }
        }
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
        // On screens taller than the map, the night sky continues above it so the village stays at the bottom.
        val extra = (maxHeight - MapHeight).coerceAtLeast(0.dp)
        Box(Modifier.fillMaxWidth().verticalScroll(scroll)) {
            BoxWithConstraints(Modifier.fillMaxWidth().padding(top = extra).height(MapHeight)) {
                val w = maxWidth
                Canvas(Modifier.fillMaxSize()) { nightSky(current) }
                MapSpot(w, villageSpot, enabled = true, onClick = onVillage, title = "Sky Village", subtitle = "Watch the story again") {
                    IslandArt(IsleKind.Village, Light.Gold, lit = true, IsleSize, cracked = shards < worlds.size)
                }
                worlds.forEachIndexed { i, world ->
                    val locked = !isWorldUnlocked(i, stars)
                    val earned = world.levels.sumOf { stars[it.number] ?: 0 }
                    MapSpot(
                        w, worldSpots[i], enabled = !locked, onClick = { onWorld(i) },
                        title = world.name,
                        subtitle = if (locked) "Finish ${worlds[i - 1].name}" else "$earned of 30",
                        locked = locked,
                        starred = true,
                        hero = if (i == current) hero else null,
                    ) {
                        IslandArt(isleKinds[i], Looks[i].lip, lit = !locked, IsleSize, shardWon = (stars[world.levels.last().number] ?: 0) > 0)
                    }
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
    starred: Boolean = false,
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
            if (hero != null) BirdImage(hero, 72.dp, Modifier.offset(y = (-34).dp), bob = true, glow = true)
        }
        Text(title, style = MapText, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = if (locked) Light.CardText else Color.White)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            when {
                locked -> Icon(Icons.Filled.Lock, contentDescription = null, tint = Light.Dim, modifier = Modifier.size(13.dp))
                starred -> StarIcon(true, width = 14.dp)
            }
            Text(subtitle, style = MapText, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = if (starred && !locked) Light.Gold else Light.Dim)
        }
    }
}

/** Map labels sit on the route line, so they carry a dark halo. */
private val MapText = TextStyle(shadow = Shadow(Color(0xFF0B0A24), blurRadius = 18f))

/** Dark capsule in the corner of a story screen that counts shards or stars. */
@Composable
internal fun CountPill(text: String, icon: @Composable () -> Unit) {
    Row(
        Modifier.background(Color(0x33FFFFFF), RoundedCornerShape(20.dp)).padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        icon()
        Text(text, fontWeight = FontWeight.Bold, color = Light.Gold, fontSize = 14.sp)
    }
}

@Composable
internal fun ShardIcon(filled: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier.size(12.dp, 15.dp)) {
        val p = Path().apply {
            moveTo(size.width / 2f, 0f); lineTo(size.width, size.height / 2f)
            lineTo(size.width / 2f, size.height); lineTo(0f, size.height / 2f); close()
        }
        if (filled) drawPath(p, Light.Gold)
        drawPath(p, if (filled) Color(0xFFFFF6CF) else Light.Dim, style = Stroke(1.5.dp.toPx()))
    }
}

private val isleKinds = listOf(IsleKind.Forest, IsleKind.Ocean, IsleKind.Candy, IsleKind.Galaxy)
private val IsleSize = Modifier.size(156.dp, 142.dp)

/** An island, with its Star Shard above it once the world is finished. */
@Composable
private fun IslandArt(kind: IsleKind, color: Color, lit: Boolean, modifier: Modifier, cracked: Boolean = true, shardWon: Boolean = false) {
    Canvas(modifier) {
        val s = size.width / 156f
        withTransform({ scale(s, s, Offset.Zero) }) {
            isle(78f, 76f, 1f, color, kind, lit, cracked = cracked)
            if (shardWon) shard(78f, -10f, 14f)
        }
    }
}

private val MapStars = StarField(120, 5, 1f).stars

/** Night at the top, the last light near the village, and the route: gold as far as the hero has come. */
private fun DrawScope.nightSky(current: Int) {
    drawRect(
        Brush.verticalGradient(
            0f to Light.Night, 0.35f to Color(0xFF241B55), 0.62f to Color(0xFF4A2A5C),
            0.82f to Color(0xFF1D4250), 1f to Color(0xFF12302A),
        ),
    )
    MapStars.forEachIndexed { i, (sx, sy, d) ->
        drawCircle(
            Color.White, d * 0.7f * density, Offset(sx / World.WIDTH * size.width, sy * size.height),
            alpha = (0.35f + i % 4 * 0.12f) * (1f - sy * 0.75f),
        )
    }
    val points = (listOf(villageSpot) + worldSpots).map { Offset(size.width * it.leftPercent / 100f, (it.top + 80.dp).toPx()) }
    fun route(from: Int, to: Int) = Path().apply {
        moveTo(points[from].x, points[from].y)
        for (i in from + 1..to) lineTo(points[i].x, points[i].y)
    }
    if (current + 1 < points.lastIndex) {
        drawPath(route(current + 1, points.lastIndex), Light.Pale, 0.5f, round(2.dp.toPx(), dotted(2.dp.toPx(), 9.dp.toPx())))
    }
    drawPath(route(0, current + 1), Light.Gold, style = round(3.dp.toPx()))
}
