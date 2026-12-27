package com.shardflight.story

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shardflight.designsystem.BigButton
import com.shardflight.designsystem.BirdStyle
import com.shardflight.designsystem.Birds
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
    Box(Modifier.fillMaxSize().background(Light.Night)) {
        SceneArt(slide.scene, hero, Modifier.fillMaxSize())
        Text(
            "Skip",
            modifier = Modifier
                .align(Alignment.TopEnd)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(16.dp)
                .background(Light.Card, RoundedCornerShape(22.dp))
                .clickable(role = Role.Button, onClick = onDone)
                .padding(horizontal = 18.dp, vertical = 12.dp),
            fontWeight = FontWeight.Bold,
            color = Color.White,
        )
        StoryCard(
            Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(12.dp),
        ) {
            Text(slide.title, fontSize = 25.sp, fontWeight = FontWeight.Bold, color = Light.Gold, textAlign = TextAlign.Center)
            slide.keeper?.let {
                Column(Modifier.fillMaxWidth().background(Color(0x1AFFFFFF), RoundedCornerShape(16.dp)).padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Text("Sky Keeper", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Birds.Keeper.body)
                    Text(it, fontSize = 14.sp, color = Color.White)
                }
            }
            Text(slide.text, textAlign = TextAlign.Center, color = Color.White, fontSize = 15.sp)
            if (slides.size > 1) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    slides.indices.forEach { i ->
                        Box(
                            Modifier
                                .height(8.dp)
                                .width(if (i == index) 20.dp else 8.dp)
                                .background(if (i == index) Light.Gold else Color(0xFF6C688F), RoundedCornerShape(4.dp)),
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

/**
 * Draws a story scene laid out on a 360 x 760 grid, cropped to fill the space. The story card covers
 * the lower part, so everything that matters stays above y = 400.
 */
@Composable
internal fun SceneArt(kind: SceneKind, hero: BirdStyle, modifier: Modifier = Modifier) {
    val clock = rememberInfiniteTransition(label = "scene").animateFloat(
        initialValue = 0f,
        targetValue = 600f,
        animationSpec = infiniteRepeatable(tween(600_000, easing = LinearEasing)),
        label = "seconds",
    )
    Canvas(modifier.clipToBounds()) {
        val t = clock.value
        val s = max(size.width / 360f, size.height / 760f)
        withTransform({
            translate((size.width - 360f * s) / 2f, 0f)
            scale(s, s, Offset.Zero)
        }) {
            when (kind) {
                SceneKind.Lantern -> lanternScene(hero, t)
                SceneKind.Dawn -> dawnScene(hero, t)
                SceneKind.Forest -> forestScene(hero, t)
                SceneKind.Ocean -> oceanScene(hero, t)
                SceneKind.Candy -> candyScene(hero, t)
                SceneKind.Galaxy -> galaxyScene(hero, t)
                SceneKind.ForestDone -> worldDoneScene(0, hero, t)
                SceneKind.OceanDone -> worldDoneScene(1, hero, t)
                SceneKind.CandyDone -> worldDoneScene(2, hero, t)
                SceneKind.GalaxyDone -> homeScene(hero, t)
            }
        }
    }
}
