package com.shardflight.story

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import com.shardflight.designsystem.BirdStyle
import com.shardflight.designsystem.Birds
import com.shardflight.designsystem.birdWidthFor
import com.shardflight.designsystem.drawBird
import com.shardflight.engine.compose.StarField
import com.shardflight.engine.compose.glow
import com.shardflight.engine.compose.roundBox
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/* Every story scene, on a 360 x 760 grid. The story card covers what is below y = 400. */

private val Stars = StarField(70, 11).stars

private fun DrawScope.bird(style: BirdStyle, x: Float, y: Float, k: Float, t: Float, flap: Boolean = true, degrees: Float = 0f) = drawBird(
    Offset(x, y), birdWidthFor(14f * k), style,
    wing = if (flap) 0.1f + 0.75f * sin(t * 8f + x) else 0.75f,
    rotationDegrees = degrees,
    time = t,
)

private fun DrawScope.night(top: Color, bottom: Color, t: Float, starAlpha: Float = 1f) {
    drawRect(Brush.verticalGradient(listOf(top, bottom), startY = 0f, endY = 600f), Offset(0f, -100f), Size(360f, 1000f))
    Stars.forEachIndexed { i, (x, y, d) ->
        drawCircle(Color.White, d * 0.8f + 0.2f, Offset(x, y), alpha = (0.35f + 0.5f * abs(sin(t + i))) * starAlpha)
    }
}

/** The Lantern breaks and its four shards fly off. */
internal fun DrawScope.lanternScene(hero: BirdStyle, t: Float) {
    night(Color(0xFF070620), Color(0xFF3A2F78), t)
    whirlwind(214f, 136f, 0.95f, t)
    listOf(Offset(52f, 172f), Offset(104f, 92f), Offset(252f, 232f), Offset(326f, 176f)).forEachIndexed { i, p ->
        trace(Light.Gold, 1.5f, 180f, 270f, p.x, p.y, alpha = 0.35f, dash = dotted(2f, 8f))
        shard(p.x, p.y + sin(t * 1.6f + i) * 5f, 15f)
    }
    isle(180f, 372f, 2f, Light.Gold, IsleKind.Village, lit = true, t = t)
    bird(hero, 122f, 330f, 0.95f, t, flap = false)
    bird(if (hero == Birds.Bubbles) Birds.Pip else Birds.Bubbles, 232f, 334f, 0.85f, t, flap = false)
}

/** The Sky Keeper hands over the map and Pip sets off towards the four dark worlds. */
internal fun DrawScope.dawnScene(hero: BirdStyle, t: Float) {
    night(Color(0xFF141238), Color(0xFFC4714F), t, starAlpha = 0.5f)
    glow(300f, 420f, 260f, Color(0x80FFB45A))
    val far = listOf(Offset(196f, 208f), Offset(300f, 172f), Offset(206f, 124f), Offset(118f, 74f))
    trace(Light.Gold, 2f, 246f, 256f, far[0].x, far[0].y, far[1].x, far[1].y, far[2].x, far[2].y, far[3].x, far[3].y, alpha = 0.7f, dash = dotted(2f, 8f))
    listOf(IsleKind.Forest, IsleKind.Ocean, IsleKind.Candy, IsleKind.Galaxy).forEachIndexed { i, kind ->
        isle(far[i].x, far[i].y, 0.42f - i * 0.05f, Light.Gold, kind, lit = false)
    }
    isle(96f, 372f, 1.7f, Light.Gold, IsleKind.Bare, lit = true)
    lantern(48f, 262f, 1.2f, t, cracked = true)
    bird(Birds.Keeper, 116f, 312f, 2.4f, t, flap = false)
    placed(150f, 330f, degrees = -8f) {
        roundBox(0f, 0f, 58f, 40f, 4f, Color(0xFF3B2F52))
        trace(Color(0xFFFFE7A0), 1.8f, 0f, 0f, 58f, 0f, 58f, 40f, 0f, 40f, 0f, 0f)
        trace(Light.Gold, 2f, 8f, 31f, 18f, 18f, 30f, 24f, 42f, 11f, dash = dotted(2f, 5f))
        trace(Light.Red, 2.4f, 44f, 6f, 51f, 13f)
        trace(Light.Red, 2.4f, 51f, 6f, 44f, 13f)
    }
    bird(hero, 276f, 280f + sin(t * 2.2f) * 5f, 2f, t, degrees = -12f)
}

/** Tangled branches, with a lost chick on top of them. */
internal fun DrawScope.forestScene(hero: BirdStyle, t: Float) {
    worldSky(0, t * 0.4f, 0.35f, 760f)
    worldWall(0, -14f, -60f, 200f, moves = false, floor = 800f)
    worldWall(0, 304f, 96f, 262f, moves = false, floor = 800f)
    val look = Looks[0]
    for (b in listOf(floatArrayOf(36f, 366f, 306f, 252f), floatArrayOf(60f, 236f, 290f, 372f), floatArrayOf(150f, 394f, 340f, 296f))) {
        trace(look.rim, 16f, *b)
        trace(look.body, 12f, *b)
        trace(look.lip, 2.5f, b[0], b[1] - 7f, b[2], b[3] - 7f, alpha = 0.8f)
    }
    bird(Birds.Chick, 246f, 254f, 1.4f, t, flap = false)
    bird(hero, 124f, 152f + sin(t * 2.2f) * 5f, 2.2f, t, degrees = 4f)
}

/** Bubbles is stuck inside a giant bubble, out past the coral. */
internal fun DrawScope.oceanScene(hero: BirdStyle, t: Float) {
    val bob = sin(t * 2.2f) * 5f
    worldSky(1, t * 0.4f, 0.35f, 760f)
    worldWall(1, -20f, -60f, 296f, moves = false, floor = 800f)
    worldWall(1, 312f, -60f, 236f, moves = false, floor = 800f)
    for (i in 0 until 7) {
        drawCircle(Color(0xFFD4FFFA), 3f + i % 3 * 2f, Offset(120f + i * 13f, wrap(420f - i * 61f - t * 24f, 460f)), alpha = 0.6f, style = Stroke(1.6f))
    }
    bird(Birds.Bubbles, 232f, 186f + bob, 1.9f, t, flap = false)
    giantBubble(230f, 182f + bob, 74f)
    bird(hero, 104f, 318f - bob, 2f, t, degrees = -14f)
}

private fun DrawScope.giantBubble(x: Float, y: Float, r: Float) {
    glow(x, y, r * 1.8f, Color(0x4D8FF2E6))
    drawCircle(Color(0xFF8FF2E6), r, Offset(x, y), alpha = 0.1f)
    drawCircle(Color(0xFFD4FFFA), r, Offset(x, y), alpha = 0.9f, style = Stroke(2.5f))
    val q = r * 0.8f
    drawArc(Color.White, 205f, 52f, false, Offset(x - q, y - q), Size(q * 2f, q * 2f), style = round(5f))
}

/** Cherry waits behind the candy gate. */
internal fun DrawScope.candyScene(hero: BirdStyle, t: Float) {
    val bob = sin(t * 2.2f) * 5f
    worldSky(2, t * 0.4f, 0.35f, 760f)
    for (x in listOf(186f, 300f)) {
        placed(x, 0f, 0.66f) { worldWall(2, 0f, -500f, 190f, moves = false, floor = 1300f) }
    }
    bird(Birds.Cherry, 268f, 254f + bob, 1.8f, t, flap = false)
    for (y in listOf(176f, 330f)) {
        trace(Looks[2].rim, 17f, 194f, y, 336f, y)
        trace(Color(0xFF7A2050), 12f, 194f, y, 336f, y)
        for (i in 0 until 6) drawCircle(Looks[2].lip, 4.5f, Offset(202f + i * 25f, y), alpha = 0.8f)
    }
    bird(hero, 98f, 262f - bob, 2.2f, t)
}

/** The last shard floats among the planets, and Midnight knows the way. */
internal fun DrawScope.galaxyScene(hero: BirdStyle, t: Float) {
    val bob = sin(t * 2.2f) * 5f
    worldSky(3, t * 0.4f, 0.35f, 760f)
    worldWall(3, -16f, -60f, 356f, moves = false, floor = 800f)
    worldWall(3, 314f, -60f, 306f, moves = false, floor = 800f)
    drawCircle(Light.Red, 46f, Offset(104f, 130f), alpha = 0.45f, style = Stroke(1.5f, pathEffect = dotted(2f, 7f)))
    planet(104f + cos(t * 0.6f) * 46f, 130f + sin(t * 0.6f) * 46f, 15f)
    shard(250f, 136f + bob, 30f)
    bird(Birds.Midnight, 232f, 268f + bob, 2.3f, t, degrees = -3f)
    bird(hero, 112f, 254f - bob, 2f, t, degrees = -7f)
}

private val DoneFriends = listOf(Birds.Chick, Birds.Bubbles, Birds.Cherry)
private val DoneIsles = listOf(IsleKind.Forest, IsleKind.Ocean, IsleKind.Candy)

/** A world's ending: light is back, its Star Shard shines and the rescued friend flies with Pip. */
internal fun DrawScope.worldDoneScene(world: Int, hero: BirdStyle, t: Float) {
    val bob = sin(t * 2.2f) * 5f
    worldSky(world, t * 0.4f, 1f, 760f)
    beams(180f, 158f, 330f, t * 0.1f, alpha = 0.35f)
    shard(180f, 158f + bob * 0.6f, 50f)
    isle(180f, 384f, 1.35f, Looks[world].lip, DoneIsles[world], lit = true)
    if (world == 0) {
        // The forest blooms again.
        listOf(Offset(106f, 372f), Offset(150f, 362f), Offset(198f, 361f), Offset(254f, 374f)).forEachIndexed { i, p ->
            for (k in 0 until 5) drawCircle(Color(0xFFFF9CC4), 3.4f, Offset(p.x + cos(k * 1.257f + i) * 4f, p.y + sin(k * 1.257f + i) * 4f))
            drawCircle(Light.Gold, 2.4f, p)
        }
    }
    bird(hero, 96f, 268f + bob, 2.1f, t, degrees = -6f)
    bird(DoneFriends[world], 270f, 262f - bob, 1.9f, t, degrees = -6f)
}

/** The end of the story: the mended Lantern shines and the whole flock circles Sky Village. */
internal fun DrawScope.homeScene(hero: BirdStyle, t: Float) {
    night(Color(0xFF141040), Color(0xFF8A5F9E), t)
    beams(180f, 262f, 420f, t * 0.08f, alpha = 0.32f)
    val flock = listOf(hero) + Birds.flock.filter { it != hero }
    fun place(i: Int): Pair<Float, Float> {
        val a = t * 0.35f + i * 1.571f
        return cos(a) to sin(a)
    }
    // Birds at the back of the circle pass behind the island.
    fun fly(front: Boolean) = flock.forEachIndexed { i, b ->
        val (c, s) = place(i)
        if ((s > 0f) != front) return@forEachIndexed
        // They fly left to right in front of the village and right to left behind it.
        val x = 180f - c * 128f
        val y = 218f + s * 92f
        val k = 1.35f + s * 0.35f
        placedFacing(x, y, left = !front) { bird(b, 0f, 0f, k, t) }
    }
    fly(front = false)
    isle(180f, 372f, 1.9f, Light.Gold, IsleKind.Village, lit = true, t = t, cracked = false)
    fly(front = true)
}

private fun DrawScope.placedFacing(x: Float, y: Float, left: Boolean, block: DrawScope.() -> Unit) = withTransform({
    translate(x, y)
    scale(if (left) -1f else 1f, 1f, Offset.Zero)
}, block)
