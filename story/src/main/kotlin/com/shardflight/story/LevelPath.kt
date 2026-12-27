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
import com.shardflight.story.rules.LevelCatalog
import com.shardflight.story.rules.LevelSpec
import com.shardflight.story.rules.WorldSpec
import kotlin.math.sin

private val PathHeight = 1180.dp
private val trees = listOf(7f to 1020.dp, 93f to 900.dp, 6f to 700.dp, 94f to 560.dp, 8f to 380.dp, 92f to 250.dp, 10f to 90.dp)

private fun nodeTop(n: Int): Dp = (1100 - (n - 1) * 108).dp
private fun nodeLeft(n: Int): Float = 50f + 26f * sin(n * 1.3f)

@Composable
internal fun LevelPathScreen(
    stars: Map<Int, Int>,
    hero: BirdStyle,
    onBack: () -> Unit,
    onPlay: (LevelSpec) -> Unit,
) {
    val levels = LevelCatalog.sunnyForest.levels
    val current = levels.firstOrNull { isUnlocked(it.number, stars) && (stars[it.number] ?: 0) == 0 }?.number
        ?: levels.last().number
    var selected by remember { mutableStateOf<LevelSpec?>(null) }
    val scroll = rememberScrollState()
    val density = LocalDensity.current
    var scrolled by remember { mutableStateOf(false) }
    LaunchedEffect(scroll.maxValue) {
        if (!scrolled && scroll.maxValue > 0) {
            val target = with(density) { nodeTop(current).toPx() } - scroll.viewportSize * 0.6f
            scroll.scrollTo(target.toInt().coerceIn(0, scroll.maxValue))
            scrolled = true
        }
    }
    val total = stars.values.sum()

    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFFBFE9B6), Color(0xFFEFFAE8))))) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            TopBar("Sunny Forest", onBack) {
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
                        drawPath(p, Color.White, alpha = 0.75f, style = Stroke(22.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                        drawPath(p, Sf.Wood, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, pathEffect = dotted(2f, 10.dp.toPx())))
                    }
                    trees.forEachIndexed { i, (left, top) ->
                        TreeArt(Modifier.offset(x = w * (left / 100f) - 40.dp, y = top - 48.dp).size(80.dp, 96.dp), small = i % 2 == 1)
                    }
                    levels.forEach { level ->
                        val n = level.number
                        LevelNode(
                            level = level,
                            earned = stars[n] ?: 0,
                            unlocked = isUnlocked(n, stars),
                            isCurrent = n == current,
                            boss = n == levels.size,
                            hero = hero,
                            modifier = Modifier.offset(x = w * (nodeLeft(n) / 100f) - 60.dp, y = nodeTop(n) - 36.dp),
                            onClick = { selected = level },
                        )
                    }
                }
            }
        }
        selected?.let { level ->
            LevelIntro(level, stars[level.number] ?: 0, onPlay = { selected = null; onPlay(level) }, onClose = { selected = null })
        }
    }
}

/** Shown for a world without levels. Only debug builds can get here, because release builds keep those worlds locked. */
@Composable
internal fun EmptyWorldScreen(world: WorldSpec, onBack: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Sf.Sky, Sf.Cloud)))
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        TopBar(world.name, onBack)
        Column(
            Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            IslandArt(world, locked = false, Modifier.size(220.dp, 154.dp))
            Text("No levels yet", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Sf.Ink)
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
    val ring = when {
        !unlocked -> Color(0xFFD5DCD2)
        isCurrent -> Sf.Gold
        else -> Sf.Leaf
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
                    .border(4.dp, ring, CircleShape),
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
private fun LevelIntro(level: LevelSpec, earned: Int, onPlay: () -> Unit, onClose: () -> Unit) {
    Overlay {
        Panel {
            Text("Sunny Forest · Level ${level.number}", color = Sf.InkSoft, fontWeight = FontWeight.ExtraBold)
            Text(level.name, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Sf.Ink)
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

@Composable
private fun TreeArt(modifier: Modifier, small: Boolean) {
    Canvas(modifier) {
        val s = size.width / 80f * (if (small) 0.8f else 1f)
        tree(size.width / 2f, size.height * 0.4f, s * 0.9f)
    }
}
