package com.shardflight.story

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shardflight.designsystem.BigButton
import com.shardflight.designsystem.BirdImage
import com.shardflight.designsystem.BirdStyle
import com.shardflight.designsystem.Overlay
import com.shardflight.designsystem.Panel
import com.shardflight.designsystem.Pill
import com.shardflight.designsystem.Sf
import com.shardflight.designsystem.StarIcon
import com.shardflight.designsystem.TopBar
import com.shardflight.story.rules.WorldSpec
import com.shardflight.story.rules.LevelSpec
import kotlin.math.sin

private val PathHeight = 1180.dp
private val trees = listOf(7f to 1020.dp, 93f to 900.dp, 6f to 700.dp, 94f to 560.dp, 8f to 380.dp, 92f to 250.dp, 10f to 90.dp)

private fun nodeTop(n: Int): Dp = (1100 - (n - 1) * 108).dp
private fun nodeLeft(n: Int): Float = 50f + 26f * sin(n * 1.3f)

@Composable
internal fun LevelPathScreen(
    world: WorldSpec,
    stars: Map<Int, Int>,
    hero: BirdStyle,
    onBack: () -> Unit,
    onPlay: (LevelSpec) -> Unit,
) {
    val levels = world.levels
    val theme = PathThemes[world.index]
    val current = levels.firstOrNull { isUnlocked(it.number, stars) && (stars[it.number] ?: 0) == 0 }?.number
        ?: levels.last().number
    fun indexOf(number: Int) = levels.indexOfFirst { it.number == number } + 1
    var selected by remember { mutableStateOf<LevelSpec?>(null) }
    val scroll = rememberScrollState()
    val density = LocalDensity.current
    var scrolled by remember { mutableStateOf(false) }
    LaunchedEffect(scroll.maxValue) {
        if (!scrolled && scroll.maxValue > 0) {
            val target = with(density) { nodeTop(indexOf(current)).toPx() } - scroll.viewportSize * 0.6f
            scroll.scrollTo(target.toInt().coerceIn(0, scroll.maxValue))
            scrolled = true
        }
    }
    val total = levels.sumOf { stars[it.number] ?: 0 }

    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(theme.top, theme.bottom)))) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            TopBar(world.name, onBack, titleColor = theme.title) {
                Pill {
                    StarIcon(true, width = 16.dp)
                    Text("$total/30", fontWeight = FontWeight.Bold, color = Sf.Ink, fontSize = 14.sp)
                }
            }
            Box(Modifier.fillMaxWidth().weight(1f).verticalScroll(scroll)) {
                BoxWithConstraints(Modifier.fillMaxWidth().height(PathHeight)) {
                    val w = maxWidth
                    Canvas(Modifier.fillMaxSize()) {
                        val p = Path()
                        for (n in 1..levels.size) {
                            val x = size.width * nodeLeft(n) / 100f
                            val y = nodeTop(n).toPx()
                            if (n == 1) p.moveTo(x, y) else p.lineTo(x, y)
                        }
                        drawPath(p, Color.White, alpha = theme.trailAlpha, style = Stroke(22.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                        drawPath(p, theme.dots, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, pathEffect = dotted(2f, 10.dp.toPx())))
                    }
                    trees.forEachIndexed { i, (left, top) ->
                        DecorArt(world.index, i, Modifier.offset(x = w * (left / 100f) - 40.dp, y = top - 48.dp).size(80.dp, 96.dp))
                    }
                    levels.forEachIndexed { index, level ->
                        val n = index + 1
                        LevelNode(
                            level = level,
                            earned = stars[level.number] ?: 0,
                            unlocked = isUnlocked(level.number, stars),
                            isCurrent = level.number == current,
                            boss = n == levels.size,
                            ring = theme.ring,
                            hero = hero,
                            modifier = Modifier.offset(x = w * (nodeLeft(n) / 100f) - 60.dp, y = nodeTop(n) - 36.dp),
                            onClick = { selected = level },
                        )
                    }
                }
            }
        }
        selected?.let { level ->
            LevelIntro(world.name, level, stars[level.number] ?: 0, onPlay = { selected = null; onPlay(level) }, onClose = { selected = null })
        }
    }
}

@Composable
private fun LevelNode(
    level: LevelSpec,
    earned: Int,
    unlocked: Boolean,
    isCurrent: Boolean,
    boss: Boolean,
    ring: Color,
    hero: BirdStyle,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val circle = if (boss) 84.dp else 64.dp
    val fill = when {
        !unlocked -> Color(0xFFEEF1EC)
        isCurrent -> Sf.Sun
        else -> Color.White
    }
    val edge = when {
        !unlocked -> Color(0xFFD5DCD2)
        isCurrent -> Sf.Gold
        else -> ring
    }
    Column(
        modifier
            .width(120.dp)
            .clickable(enabled = unlocked, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "Level ${level.number}, ${level.name}" },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .size(circle)
                    .shadow(4.dp, CircleShape)
                    .background(fill, CircleShape)
                    .border(4.dp, edge, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (unlocked) {
                    Text("${level.number}", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Sf.Ink)
                } else {
                    Icon(Icons.Filled.Lock, contentDescription = null, tint = Color(0xFF9AA4B1))
                }
            }
            if (isCurrent) BirdImage(hero, 52.dp, Modifier.align(Alignment.TopCenter).offset(y = (-50).dp), bob = true)
        }
        Text(
            level.name,
            modifier = Modifier
                .padding(top = 6.dp)
                .background(Color(0xDDFFFFFF), RoundedCornerShape(10.dp))
                .padding(horizontal = 8.dp, vertical = 1.dp),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = Sf.Ink,
        )
        if (unlocked) {
            Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                repeat(3) { StarIcon(it < earned, width = 14.dp) }
            }
        }
    }
}

@Composable
private fun LevelIntro(worldName: String, level: LevelSpec, earned: Int, onPlay: () -> Unit, onClose: () -> Unit) {
    Overlay {
        Panel {
            Text("$worldName · Level ${level.number}", color = Sf.InkSoft, fontWeight = FontWeight.ExtraBold)
            Text(level.name, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Sf.Ink)
            if (level.note.isNotEmpty()) Text(level.note, color = Sf.InkSoft, fontSize = 14.sp, textAlign = TextAlign.Center)
            val goals = listOf("Finish the level", "Collect ${level.starTarget} Sky Stars", level.challengeText)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                goals.forEachIndexed { i, goal ->
                    Row(
                        Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(14.dp)).padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        StarIcon(i < earned)
                        Text(goal, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Sf.Ink)
                    }
                }
            }
            BigButton("Play", onPlay)
            BigButton("Not now", onClose, color = Sf.Cream, contentColor = Sf.Ink)
        }
    }
}

private data class PathTheme(
    val top: Color,
    val bottom: Color,
    val ring: Color,
    val dots: Color,
    val title: Color,
    val trailAlpha: Float,
)

private val PathThemes = listOf(
    PathTheme(Color(0xFFBFE9B6), Color(0xFFEFFAE8), Sf.Leaf, Sf.Wood, Sf.Ink, 0.75f),
    PathTheme(Color(0xFF8FDDE3), Color(0xFFE3F8F5), Sf.Aqua, Sf.Wood, Sf.Ink, 0.75f),
    PathTheme(Color(0xFFFFD6E6), Color(0xFFFFF1DC), Sf.Pink, Sf.Wood, Sf.Ink, 0.75f),
    PathTheme(Color(0xFF2B2766), Color(0xFF5A4AA6), Sf.Lavender, Sf.Sun, Color.White, 0.25f),
)

/** Scenery beside the level path: trees, coral, lollipops or planets. */
@Composable
private fun DecorArt(world: Int, i: Int, modifier: Modifier) {
    Canvas(modifier) {
        val k = size.width / 80f * (if (i % 2 == 1) 0.8f else 1f)
        val cx = size.width / 2f
        when (world) {
            1 -> {
                coralTree(cx, size.height * 0.92f, k * 1.2f, if (i % 2 == 1) Sf.Pink else Color(0xFFFF9E8A))
                bubble(cx + 22f * k, size.height * 0.18f, 6f * k)
            }
            2 -> lolly(cx, size.height * 0.3f, k * 1.2f, listOf(Sf.Lavender, Sf.Sun, Sf.Aqua)[i % 3])
            3 -> planet(cx, size.height * 0.45f, 16f * k, listOf(Sf.Sun, Sf.Aqua, Sf.Pink)[i % 3], ring = i % 2 == 0)
            else -> tree(cx, size.height * 0.4f, k * 0.9f)
        }
    }
}
