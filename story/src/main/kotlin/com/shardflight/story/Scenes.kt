package com.shardflight.story

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shardflight.designsystem.BigButton
import com.shardflight.designsystem.BirdStyle
import com.shardflight.designsystem.Birds
import com.shardflight.designsystem.Sf
import com.shardflight.designsystem.drawBird
import com.shardflight.engine.compose.quadFrom
import com.shardflight.engine.compose.roundBox
import com.shardflight.engine.compose.starShape
import kotlin.math.max

internal enum class SceneKind { Lantern, Dawn, Forest, Ocean, Candy, Galaxy, ForestDone, OceanDone, CandyDone, GalaxyDone }

internal data class Slide(val scene: SceneKind, val title: String, val text: String, val keeper: String? = null, val action: String = "Next")

internal object Slides {
    val intro = listOf(
        Slide(
            SceneKind.Lantern, "The Sky Lantern",
            "High above the clouds sits Sky Village. Its Sky Lantern keeps the floating islands together, until the Whirlwind sweeps by and breaks it into four Star Shards.",
        ),
        Slide(
            SceneKind.Dawn, "Pip sets off",
            "A tiny spark still glows in the Lantern. With the Sky Keeper's map, Pip flies off to bring back the shards and the birds the storm blew away.",
            action = "To the sky map",
        ),
    )
    private val intros = listOf(
        Slide(
            SceneKind.Forest, "Sunny Forest",
            "The forest's little birds need help finding their way home.",
            keeper = "The Whirlwind tangled these branches. Fly gently, little one, and gather every Sky Star you see.",
            action = "Show the levels",
        ),
        Slide(
            SceneKind.Ocean, "Bubble Ocean",
            "Streams of sky-water drift between the islands. Currents lift you, and jellyfish float by slowly.",
            keeper = "Follow the bubbles, Pip. Bubbles is stuck inside a giant one, out past the coral.",
            action = "Show the levels",
        ),
        Slide(
            SceneKind.Candy, "Candy Kingdom",
            "Mint wheels spin, taffy gates slide, and marshmallows bounce you back up.",
            keeper = "The storm knocked the candy bridges out of place. Cherry is waiting behind the candy gate.",
            action = "Show the levels",
        ),
        Slide(
            SceneKind.Galaxy, "Star Galaxy",
            "Planets circle, meteors swing along their paths, and some gates turn up into down.",
            keeper = "The last shard floats among the tiny planets. Midnight knows these stars. Trust the gravity gates.",
            action = "Show the levels",
        ),
    )

    private val endings = listOf(
        Slide(SceneKind.ForestDone, "First shard found", "Flowers bloom, the first Star Shard lights the old oak, and the forest chick flies home."),
        Slide(SceneKind.OceanDone, "Second shard found", "Bubbles rise into the sky, the giant bubble pops, and Bubbles joins your flock."),
        Slide(SceneKind.CandyDone, "Third shard found", "The candy lights sparkle again, and Cherry joins your flock."),
        Slide(
            SceneKind.GalaxyDone, "The Sky Lantern shines",
            "Stars form a path home and Midnight joins you. The four shards light the Sky Lantern, and the whole flock circles Sky Village.",
        ),
    )

    fun worldIntro(world: Int): List<Slide> = listOf(intros[world])

    /** The ending of a world; [nextWorld] names the button, or null after the last world. */
    fun worldDone(world: Int, nextWorld: String?): List<Slide> =
        listOf(endings[world].copy(action = if (nextWorld != null) "On to $nextWorld" else "Back to the sky map"))
}

@Composable
internal fun SceneScreen(slides: List<Slide>, hero: BirdStyle, onDone: () -> Unit) {
    var index by remember(slides) { mutableIntStateOf(0) }
    val slide = slides[index]
    Column(Modifier.fillMaxSize().background(Sf.Cream)) {
        Box(Modifier.fillMaxWidth().weight(1f)) {
            SceneArt(slide.scene, hero, Modifier.fillMaxSize())
            Text(
                "Skip",
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(16.dp)
                    .background(Color(0x99FFFFFF), RoundedCornerShape(20.dp))
                    .clickable(role = Role.Button, onClick = onDone)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                fontWeight = FontWeight.ExtraBold,
                color = Sf.Ink,
            )
        }
        Column(
            Modifier
                .fillMaxWidth()
                .offset(y = (-26).dp)
                .background(Sf.Cream, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 20.dp)
                .heightIn(min = 220.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(slide.title, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Sf.Ink)
            slide.keeper?.let {
                Column(
                    Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(18.dp)).padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Text("Sky Keeper", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFFB08A4A))
                    Text(it, fontSize = 14.sp, color = Sf.Ink)
                }
            }
            Text(slide.text, textAlign = TextAlign.Center, color = Sf.Ink, fontSize = 16.sp)
            if (slides.size > 1) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    slides.indices.forEach { i ->
                        Box(
                            Modifier
                                .height(8.dp)
                                .width(if (i == index) 20.dp else 8.dp)
                                .background(if (i == index) Sf.Ink else Color(0xFFD9C9A8), RoundedCornerShape(4.dp)),
                        )
                    }
                }
            }
            BigButton(
                if (index < slides.lastIndex) "Next" else slide.action,
                onClick = { if (index < slides.lastIndex) index++ else onDone() },
            )
        }
    }
}

/** Draws a story scene laid out on a 360 x 400 grid, cropped to fill the space. */
@Composable
internal fun SceneArt(kind: SceneKind, hero: BirdStyle, modifier: Modifier = Modifier) {
    Canvas(modifier.clipToBounds()) {
        val s = max(size.width / 360f, size.height / 400f)
        val ox = (size.width - 360f * s) / 2f
        val oy = (size.height - 400f * s) / 2f
        withTransform({
            translate(ox, oy)
            scale(s, s, Offset.Zero)
        }) {
            when (kind) {
                SceneKind.Lantern -> lanternScene(hero)
                SceneKind.Dawn -> dawnScene(hero)
                SceneKind.Forest -> forestScene(hero)
                SceneKind.Ocean -> oceanScene(hero)
                SceneKind.Candy -> candyScene(hero)
                SceneKind.Galaxy -> galaxyScene(hero)
                SceneKind.ForestDone -> worldDoneScene(0, hero)
                SceneKind.OceanDone -> worldDoneScene(1, hero)
                SceneKind.CandyDone -> worldDoneScene(2, hero)
                SceneKind.GalaxyDone -> worldDoneScene(3, hero)
            }
        }
    }
}

/** Places a bird the way the original mock did: [x], [y] is the top-left of a [w]-wide box. */
internal fun DrawScope.birdAt(x: Float, y: Float, w: Float, style: BirdStyle, shadow: Boolean = true) {
    drawBird(Offset(x + w / 2f, y + w * 58f / 120f), w, style, shadow = shadow)
}

internal fun DrawScope.sky(top: Color, bottom: Color, stopAt: Float = 1f) {
    drawRect(
        Brush.verticalGradient(0f to top, stopAt to bottom, startY = -200f, endY = 400f),
        Offset(0f, -400f), Size(360f, 1200f),
    )
}

internal fun DrawScope.starsField(count: Int, seed: Int) {
    val r = kotlin.random.Random(seed)
    repeat(count) { i ->
        drawCircle(Color.White, (i % 3) * 0.6f + 0.8f, Offset(r.nextFloat() * 360f, r.nextFloat() * 220f), alpha = 0.4f + (i % 4) * 0.15f)
    }
}

private fun DrawScope.lanternScene(hero: BirdStyle) {
    sky(Sf.Night, Color(0xFF8A7BD6))
    starsField(40, 7)
    whirlwind()
    for ((x, y, side) in listOf(Triple(70f, 120f, -1f), Triple(120f, 70f, -1f), Triple(226f, 104f, 1f), Triple(268f, 170f, 1f))) {
        drawLine(Art.Lamp, Offset(x, y), Offset(x - 14f * side, y + 30f), strokeWidth = 3f, pathEffect = dotted(3f, 6f), alpha = 0.7f)
        shard(x, y, 1f, side * 18f)
    }
    island(180f, 318f, 156f, Color(0xFF7CB874), Sf.Bark)
    house(56f, 284f, Sf.Pink)
    house(266f, 286f, Sf.Aqua)
    lantern(180f, 220f, 40f, cracked = true)
    birdAt(118f, 282f, 50f, hero)
    birdAt(218f, 292f, 40f, Birds.Bubbles)
}

private fun DrawScope.dawnScene(hero: BirdStyle) {
    sky(Color(0xFF9BD3EF), Color(0xFFFFD9A8), 0.7f)
    drawCircle(Color(0xFFFFE08A), 60f, Offset(290f, 250f), alpha = 0.8f)
    cloud(60f, 80f, 1f)
    cloud(250f, 120f, 0.8f)
    island(180f, 320f, 170f, Sf.Leaf, Sf.Bark)
    lantern(250f, 230f, 26f, cracked = true)
    birdAt(26f, 206f, 120f, Birds.Keeper)
    starShape(88f, 294f, 8f, Sf.Sun)
    birdAt(150f, 232f, 96f, hero)
    withTransform({
        translate(170f, 300f)
        rotate(-8f, Offset.Zero)
    }) {
        roundBox(0f, 0f, 60f, 40f, 4f, Sf.Cream)
        drawRoundRect(Sf.Wood, Offset.Zero, Size(60f, 40f), androidx.compose.ui.geometry.CornerRadius(4f, 4f), style = Stroke(3f))
        val trail = Path().apply {
            moveTo(8f, 30f)
            quadFrom(8f, 30f, 20f, 8f, 32f, 22f)
            quadFrom(32f, 22f, 44f, 36f, 54f, 8f)
        }
        drawPath(trail, Sf.Wood, style = Stroke(2f, pathEffect = dotted(3f, 3f)))
        drawLine(Color(0xFFE2557F), Offset(48f, 6f), Offset(54f, 12f), strokeWidth = 2.5f)
        drawLine(Color(0xFFE2557F), Offset(54f, 6f), Offset(48f, 12f), strokeWidth = 2.5f)
    }
}

private fun DrawScope.forestScene(hero: BirdStyle) {
    sky(Sf.Sky, Color(0xFFE4F7DC))
    drawCircle(Color(0xFFFFE08A), 30f, Offset(300f, 70f))
    val hill = Path().apply {
        moveTo(0f, 330f)
        quadFrom(0f, 330f, 90f, 270f, 180f, 310f)
        quadFrom(180f, 310f, 270f, 350f, 360f, 300f)
        lineTo(360f, 800f)
        lineTo(0f, 800f)
        close()
    }
    drawPath(hill, Color(0xFFB4E0AA))
    tree(60f, 250f, 1f)
    tree(140f, 220f, 1.3f)
    tree(250f, 236f, 1.15f)
    tree(320f, 270f, 0.9f)
    for ((a, b) in listOf(Offset(96f, 300f) to Offset(166f, 254f), Offset(110f, 250f) to Offset(170f, 300f), Offset(210f, 296f) to Offset(270f, 256f))) {
        drawLine(Art.Branch, a, b, strokeWidth = 10f, cap = StrokeCap.Round)
    }
    birdAt(232f, 178f, 44f, Birds.Chick)
    val arc = Path().apply { moveTo(70f, 140f); quadFrom(70f, 140f, 110f, 110f, 160f, 130f) }
    drawPath(arc, Color.White, alpha = 0.9f, style = Stroke(3f, pathEffect = dotted(4f, 8f)))
    birdAt(150f, 96f, 80f, hero, shadow = false)
}

