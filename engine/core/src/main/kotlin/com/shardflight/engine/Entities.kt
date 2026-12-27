package com.shardflight.engine

/** A pair of walls with a gap the player flies through. */
class Obstacle(
    var x: Float,
    val width: Float,
    /** Gap centre when the obstacle does not move. */
    val baseY: Float,
    val gap: Float,
    val moves: Boolean = false,
    val amplitude: Float = 0f,
    val phase: Float = 0f,
    /** How fast the gap swings up and down, in radians per second. Fixed for the obstacle's whole life. */
    val swing: Float = 0f,
) {
    /** Current gap centre, updated by the game every step. */
    var centerY: Float = baseY
    var passed: Boolean = false

    /** Free slot for modes, for example the last time a light pulse reached this obstacle. */
    var mark: Float = -99f

    val top: Float get() = centerY - gap / 2f
    val bottom: Float get() = centerY + gap / 2f
}

class Pickup(var x: Float, var y: Float) {
    var taken: Boolean = false
}

class Particle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var life: Float,
    val kind: Int = 0,
) {
    val maxLife: Float = life
}

enum class RunState { Ready, Playing, Won, Lost }

sealed interface GameEvent {
    data object Flap : GameEvent
    data object Pickup : GameEvent
    data object Shield : GameEvent
    data class StageUp(val name: String) : GameEvent
    data object Won : GameEvent
    data object Lost : GameEvent
}

data class RunResult(
    val modeId: String,
    val score: Int,
    val won: Boolean,
    val pickups: Int,
    val totalPickups: Int,
    val hits: Int,
    val message: String,
)
