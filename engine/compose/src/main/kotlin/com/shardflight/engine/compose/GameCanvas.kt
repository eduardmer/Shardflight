package com.shardflight.engine.compose

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import com.shardflight.engine.FlightGame
import com.shardflight.engine.World
import kotlin.math.min

/**
 * Draws a game in world units scaled to fit the screen. On tall screens the world extends above and below,
 * so renderers should paint sky and ground past 0 and [World.HEIGHT].
 */
@Composable
fun <G : FlightGame> GameCanvas(
    game: G,
    frames: State<Long>,
    letterbox: Color,
    modifier: Modifier = Modifier,
    onTap: () -> Unit = { game.tap() },
    render: DrawScope.(G) -> Unit,
) {
    val tap by rememberUpdatedState(onTap)
    Canvas(
        modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    tap()
                }
            },
    ) {
        frames.value
        drawRect(letterbox)
        val k = min(size.width / World.WIDTH, size.height / World.HEIGHT)
        val ox = (size.width - World.WIDTH * k) / 2f
        val oy = (size.height - World.HEIGHT * k) / 2f
        val extra = oy / k
        withTransform({
            translate(ox, oy)
            scale(k, k, pivot = Offset.Zero)
        }) {
            clipRect(0f, -extra, World.WIDTH, World.HEIGHT + extra) {
                render(game)
            }
        }
    }
}
