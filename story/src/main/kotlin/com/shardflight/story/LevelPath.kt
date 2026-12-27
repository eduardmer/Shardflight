package com.shardflight.story

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.shape.GenericShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shardflight.designsystem.BigButton
import com.shardflight.designsystem.BirdImage
import com.shardflight.designsystem.BirdStyle
import com.shardflight.designsystem.Overlay
import com.shardflight.designsystem.Sf
import com.shardflight.designsystem.StarIcon
import com.shardflight.designsystem.TopBar
import com.shardflight.engine.World
import com.shardflight.engine.compose.glow
import com.shardflight.story.rules.LevelSpec
import com.shardflight.story.rules.WorldSpec
import kotlin.math.sin

private val PathHeight = 1180.dp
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
    val look = Looks[world.index]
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

    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            val k = size.width / World.WIDTH
            withTransform({ scale(k, k, Offset.Zero) }) { worldSky(world.index, 3f, 0.12f, size.height / k) }
            drawRect(look.top, alpha = 0.42f)
        }
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            TopBar(world.name, onBack, titleColor = Color.White) {
                CountPill("$total/30") { StarIcon(true, width = 16.dp) }
            }
            Box(Modifier.fillMaxWidth().weight(1f).verticalScroll(scroll)) {
                BoxWithConstraints(Modifier.fillMaxWidth().height(PathHeight)) {
                    val w = maxWidth
                    Canvas(Modifier.fillMaxSize()) {
                        val here = indexOf(current)
                        fun route(from: Int, to: Int) = Path().apply {
                            for (n in from..to) {
                                val x = size.width * nodeLeft(n) / 100f
                                val y = nodeTop(n).toPx()
                                if (n == from) moveTo(x, y) else lineTo(x, y)
                            }
                        }
                        if (here < levels.size) {
                            drawPath(route(here, levels.size), look.lip, 0.5f, round(2.dp.toPx(), dotted(2.dp.toPx(), 9.dp.toPx())))
                        }
                        if (here > 1) drawPath(route(1, here), Light.Gold, style = round(3.dp.toPx()))
                    }
                    levels.forEachIndexed { index, level ->
                        val n = index + 1
                        LevelNode(
                            level = level,
                            earned = stars[level.number] ?: 0,
                            unlocked = isUnlocked(level.number, stars),
                            isCurrent = level.number == current,
                            boss = n == levels.size,
                            light = look.lip,
                            hero = hero,
                            center = w * (nodeLeft(n) / 100f),
                            screen = w,
                            top = nodeTop(n),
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

private val Diamond = GenericShape { size, _ ->
    moveTo(size.width / 2f, 0f)
    lineTo(size.width, size.height / 2f)
    lineTo(size.width / 2f, size.height)
    lineTo(0f, size.height / 2f)
    close()
}

/** A level's light on the path with its name beside it, on whichever side has more room. */
@Composable
private fun LevelNode(
    level: LevelSpec,
    earned: Int,
    unlocked: Boolean,
    isCurrent: Boolean,
    boss: Boolean,
    light: Color,
    hero: BirdStyle,
    center: Dp,
    screen: Dp,
    top: Dp,
    onClick: () -> Unit,
) {
    val width = if (boss) 66.dp else if (isCurrent) 62.dp else 52.dp
    val height = if (boss) 78.dp else width
    val shape = if (boss) Diamond else CircleShape
    val onRight = center < screen / 2
    val rowWidth = (if (onRight) screen - center else center) + width / 2 - 8.dp
    val edge = when {
        isCurrent -> Color(0xFFFFF3C0)
        unlocked -> light
        else -> Color(0xFF8F8BB5)
    }
    val badge = @Composable {
        Box(contentAlignment = Alignment.Center) {
            if (unlocked) {
                Canvas(Modifier.size(width)) { glow(size.width / 2f, size.height / 2f, size.width, (if (isCurrent) Light.Gold else light).copy(alpha = 0.35f)) }
            }
            Box(
                Modifier.size(width, height).background(if (isCurrent) Light.Gold else Color(0xFF1E1A3A), shape).border(3.dp, edge, shape),
                contentAlignment = Alignment.Center,
            ) {
                if (unlocked) {
                    Text("${level.number}", fontSize = if (isCurrent) 24.sp else 20.sp, fontWeight = FontWeight.Bold, color = if (isCurrent) Sf.SunInk else Color.White)
                } else {
                    Icon(Icons.Filled.Lock, contentDescription = null, tint = Light.Dim)
                }
            }
            if (isCurrent) BirdImage(hero, 64.dp, Modifier.align(Alignment.TopCenter).offset(y = (-52).dp), bob = true, glow = true)
        }
    }
    val label = @Composable {
        Column(horizontalAlignment = if (onRight) Alignment.Start else Alignment.End) {
            Text(
                level.name,
                style = TextStyle(shadow = Shadow(Color(0xFF0B0A24), blurRadius = 14f)),
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (unlocked) Color.White else Light.CardText,
                textAlign = if (onRight) TextAlign.Start else TextAlign.End,
            )
            if (unlocked) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    repeat(3) { StarIcon(it < earned, width = 14.dp, empty = EmptyStar) }
                }
            }
        }
    }
    Row(
        Modifier
            .offset(x = if (onRight) center - width / 2 else 8.dp, y = top - height / 2)
            .width(rowWidth)
            .height(height)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = unlocked,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = "Level ${level.number}, ${level.name}" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp, if (onRight) Alignment.Start else Alignment.End),
    ) {
        if (onRight) {
            badge()
            label()
        } else {
            label()
            badge()
        }
    }
}

private val EmptyStar = Color(0xFF6C688F)

@Composable
private fun LevelIntro(worldName: String, level: LevelSpec, earned: Int, onPlay: () -> Unit, onClose: () -> Unit) {
    Overlay {
        StoryCard(color = Color(0xFF282349)) {
            Text(level.name, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Light.Gold, textAlign = TextAlign.Center)
            Text("$worldName, level ${level.number}", color = Color.White, fontWeight = FontWeight.SemiBold)
            if (level.note.isNotEmpty()) Text(level.note, color = Light.CardText, fontSize = 14.sp, textAlign = TextAlign.Center)
            val goals = listOf("Finish the level", "Collect ${level.starTarget} Sky Stars", level.challengeText)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                goals.forEachIndexed { i, goal ->
                    Row(
                        Modifier.fillMaxWidth().background(Color(0x1AFFFFFF), RoundedCornerShape(14.dp)).padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        StarIcon(i < earned, empty = EmptyStar)
                        Text(goal, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = Color.White)
                    }
                }
            }
            BigButton("Play", onPlay)
            BigButton("Not now", onClose, color = Color(0xFF454070), contentColor = Color.White)
        }
    }
}

/** The dark card with a gold title that the endless modes use, for story text and level goals. */
@Composable
internal fun StoryCard(modifier: Modifier = Modifier, color: Color = Light.Card, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth().background(color, RoundedCornerShape(24.dp)).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content,
    )
}
