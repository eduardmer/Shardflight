package com.shardflight.app

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.shardflight.engine.RunResult
import com.shardflight.engine.compose.GameFeedback
import com.shardflight.mode.echo.EchoMoth
import com.shardflight.mode.echo.EchoMothBadge
import com.shardflight.mode.echo.EchoMothGame
import com.shardflight.mode.ember.EmberDrift
import com.shardflight.mode.ember.EmberDriftBadge
import com.shardflight.mode.ember.EmberDriftGame
import com.shardflight.mode.tick.Tickwing
import com.shardflight.mode.tick.TickwingBadge
import com.shardflight.mode.tick.TickwingGame

/** The endless modes this app ships. Each one lives in its own module. */
enum class EndlessMode(val id: String, val title: String, val tagline: String, val card: Brush) {
    Echo(EchoMoth.ID, EchoMoth.TITLE, EchoMoth.TAGLINE, Brush.linearGradient(listOf(Color(0xFF1B1A3D), Color(0xFF2D2A66)))),
    Ember(EmberDrift.ID, EmberDrift.TITLE, EmberDrift.TAGLINE, Brush.linearGradient(listOf(Color(0xFF5A1610), Color(0xFFB3401C)))),
    Tick(Tickwing.ID, Tickwing.TITLE, Tickwing.TAGLINE, Brush.linearGradient(listOf(Color(0xFF3B3424), Color(0xFF7A6532)))),
}

@Composable
fun EndlessModeGame(
    mode: EndlessMode,
    runId: Int,
    paused: Boolean,
    feedback: GameFeedback,
    onRunEnded: (RunResult) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (mode) {
        EndlessMode.Echo -> EchoMothGame(runId, paused, feedback, onRunEnded, modifier)
        EndlessMode.Ember -> EmberDriftGame(runId, paused, feedback, onRunEnded, modifier)
        EndlessMode.Tick -> TickwingGame(runId, paused, feedback, onRunEnded, modifier)
    }
}

@Composable
fun EndlessModeBadge(mode: EndlessMode, modifier: Modifier = Modifier) {
    when (mode) {
        EndlessMode.Echo -> EchoMothBadge(modifier)
        EndlessMode.Ember -> EmberDriftBadge(modifier)
        EndlessMode.Tick -> TickwingBadge(modifier)
    }
}
