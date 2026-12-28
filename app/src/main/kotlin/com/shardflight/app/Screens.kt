package com.shardflight.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.shardflight.designsystem.BigButton
import com.shardflight.designsystem.BirdImage
import com.shardflight.designsystem.Birds
import com.shardflight.designsystem.BirdStyle
import com.shardflight.designsystem.CoinIcon
import com.shardflight.designsystem.Overlay
import com.shardflight.designsystem.Panel
import com.shardflight.designsystem.PauseButton
import com.shardflight.designsystem.RoundButton
import com.shardflight.designsystem.Sf
import com.shardflight.designsystem.ToggleRow
import com.shardflight.designsystem.TopBar
import com.shardflight.engine.RunResult
import com.shardflight.story.LightStatusIcons
import com.shardflight.story.NightBackdrop
import com.shardflight.story.SkyVillage
import com.shardflight.engine.compose.GameFeedback
import kotlinx.coroutines.launch

private val DarkCard = Color(0x26FFFFFF)
private val SoftText = Color(0xFFDCD8F2)
private val DuskButton = Color(0xFF454070)

@Composable
fun HomeScreen(
    coins: Int,
    bird: BirdStyle,
    lanternLit: Boolean,
    onStory: () -> Unit,
    onEndless: () -> Unit,
    onFlock: () -> Unit,
    onSettings: () -> Unit,
) {
    LightStatusIcons()
    Box(Modifier.fillMaxSize()) {
        NightBackdrop(Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier.background(DarkCard, RoundedCornerShape(20.dp)).padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    CoinIcon()
                    Text("$coins", fontWeight = FontWeight.ExtraBold, color = Sf.Sun)
                }
                Spacer(Modifier.weight(1f))
                RoundButton(onSettings, "Settings") { Icon(Icons.Filled.Settings, contentDescription = null, tint = Sf.Ink) }
            }
            Text(
                "Shardflight",
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                textAlign = TextAlign.Center,
                style = TextStyle(
                    color = Color.White,
                    fontSize = 46.sp,
                    fontWeight = FontWeight.Bold,
                    shadow = Shadow(Color(0xFFE6A94B), offset = androidx.compose.ui.geometry.Offset(0f, 6f), blurRadius = 2f),
                ),
            )
            Text(
                "A little adventure above the clouds",
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                textAlign = TextAlign.Center,
                color = SoftText,
                fontWeight = FontWeight.SemiBold,
            )
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                SkyVillage(lanternLit, Modifier.fillMaxSize())
                BirdImage(bird, 150.dp, Modifier.align(Alignment.TopCenter).padding(top = 12.dp), bob = true, glow = true)
            }
            Column(Modifier.padding(horizontal = 26.dp, vertical = 22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                BigButton("Story", onStory)
                BigButton("Endless", onEndless, color = Sf.Aqua, contentColor = Sf.AquaInk)
                BigButton("My flock", onFlock, color = DuskButton, contentColor = Color.White)
            }
        }
    }
}

@Composable
fun EndlessPickScreen(data: AppData, onBack: () -> Unit, onPick: (EndlessMode) -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF2C2A63), Color(0xFF151432))))
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        TopBar("Endless", onBack, titleColor = Color.White)
        Text(
            "Pick a flying style and go as far as you can.",
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            textAlign = TextAlign.Center,
            color = Color(0xFFD9DBFF),
            fontSize = 14.sp,
        )
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            EndlessMode.entries.forEach { mode ->
                val best by data.best(mode.id).collectAsState(initial = 0)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 104.dp)
                        .shadow(5.dp, RoundedCornerShape(24.dp))
                        .clip(RoundedCornerShape(24.dp))
                        .background(mode.card)
                        .clickable(role = Role.Button) { onPick(mode) }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    EndlessModeBadge(mode, Modifier.size(80.dp).clip(RoundedCornerShape(18.dp)).background(Color(0x33000000)))
                    Column(Modifier.weight(1f)) {
                        Text(mode.title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Text(mode.tagline, color = Color(0xE6FFFFFF), fontSize = 13.sp)
                        Text("Best $best", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 4.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun EndlessPlayScreen(mode: EndlessMode, data: AppData, feedback: GameFeedback, onExit: () -> Unit) {
    var runId by remember { mutableIntStateOf(0) }
    var paused by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<RunResult?>(null) }
    var newBest by remember { mutableStateOf(false) }
    val best by data.best(mode.id).collectAsState(initial = 0)
    val scope = rememberCoroutineScope()

    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { if (result == null) paused = true }

    Box(Modifier.fillMaxSize()) {
        EndlessModeGame(
            mode = mode,
            runId = runId,
            paused = paused || result != null,
            feedback = feedback,
            onRunEnded = { run ->
                newBest = run.score > best
                result = run
                scope.launch {
                    data.submitScore(mode.id, run.score)
                    data.addCoins(run.score)
                }
            },
        )
        if (result == null) {
            PauseButton(
                { paused = true },
                Modifier.align(Alignment.TopEnd).windowInsetsPadding(WindowInsets.safeDrawing).padding(14.dp),
            )
        }
        if (paused && result == null) {
            Overlay {
                Panel {
                    Text("Paused", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Sf.Ink)
                    BigButton("Resume", { paused = false })
                    BigButton("Restart", { paused = false; runId++ }, color = Sf.Cream, contentColor = Sf.Ink)
                    BigButton("Leave", onExit, color = Sf.Cream, contentColor = Sf.Ink)
                }
            }
        }
        result?.let { run ->
            Overlay {
                Panel {
                    Text(run.message, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Sf.Ink, textAlign = TextAlign.Center)
                    Text("${run.score}", fontSize = 54.sp, fontWeight = FontWeight.Bold, color = Sf.Ink)
                    Text(if (newBest) "New best!" else "Best ${maxOf(best, run.score)}", color = Sf.Ink, fontWeight = FontWeight.Bold)
                    Text("+${run.score} coins", color = Sf.InkSoft, fontSize = 14.sp)
                    BigButton("Play again", { result = null; runId++ })
                    BigButton("Flying styles", onExit, color = Sf.Cream, contentColor = Sf.Ink)
                }
            }
        }
    }
}

@Composable
fun FlockScreen(selected: Int, friends: Set<String>, onSelect: (Int) -> Unit, onBack: () -> Unit) {
    LightStatusIcons()
    NightBackdrop(Modifier.fillMaxSize())
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        TopBar("My flock", onBack, titleColor = Color.White)
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Birds.flock.chunked(2).forEachIndexed { row, pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    pair.forEachIndexed { col, b ->
                        val index = row * 2 + col
                        val open = b.id in friends
                        val isSelected = index == selected
                        Column(
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(22.dp))
                                .background(DarkCard)
                                .border(3.dp, if (isSelected) Sf.Sun else Color.Transparent, RoundedCornerShape(22.dp))
                                .clickable(enabled = open, role = Role.Button) { onSelect(index) }
                                .padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            BirdImage(b, 96.dp, locked = !open, glow = open)
                            Text(if (open) b.name else "Locked", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = Color.White)
                            Text(
                                if (!open) b.unlockHint else if (isSelected) "Flying with you" else "Tap to fly with",
                                fontSize = 12.sp, color = if (isSelected) Sf.Sun else SoftText, textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Public privacy policy page, also linked from the Play Store listing. */
const val PRIVACY_POLICY_URL = "https://eduardmer.github.io/Shardflight/privacy-policy/"

@Composable
fun SettingsScreen(
    sound: Boolean,
    vibration: Boolean,
    onSound: (Boolean) -> Unit,
    onVibration: (Boolean) -> Unit,
    onReset: () -> Unit,
    onBack: () -> Unit,
) {
    var confirm by remember { mutableStateOf(false) }
    var done by remember { mutableStateOf(false) }
    LightStatusIcons()
    NightBackdrop(Modifier.fillMaxSize())
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        TopBar("Settings", onBack, titleColor = Color.White)
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ToggleRow("Sound effects", sound, onSound)
            ToggleRow("Vibration", vibration, onVibration)
            Spacer(Modifier.size(8.dp))
            BigButton(
                if (confirm) "Tap again to erase stars, scores and coins" else "Reset progress",
                onClick = {
                    if (confirm) {
                        onReset()
                        confirm = false
                        done = true
                    } else {
                        confirm = true
                        done = false
                    }
                },
                color = DuskButton,
                contentColor = Color.White,
                fontSize = 17,
            )
            if (done) Text("Progress on this device was reset.", color = SoftText, fontSize = 13.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            Spacer(Modifier.size(8.dp))
            val uriHandler = LocalUriHandler.current
            BigButton(
                "Privacy policy",
                onClick = { runCatching { uriHandler.openUri(PRIVACY_POLICY_URL) } },
                color = DuskButton,
                contentColor = Color.White,
                fontSize = 17,
            )
        }
    }
}
