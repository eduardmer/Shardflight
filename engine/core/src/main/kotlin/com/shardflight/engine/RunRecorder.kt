package com.shardflight.engine

import java.util.IdentityHashMap
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Writes one endless run down as JSON lines, to study how hard the game is for real players.
 * Call [frame] after every display frame and [tap] right after every tap. It only reads the game.
 */
class RunRecorder(private val game: EndlessGame, private val startedAt: Long) {
    private class Gate(val id: Int) {
        var above = Float.MAX_VALUE
        var below = Float.MAX_VALUE
        var closed = false
    }

    private class Ember(val id: Int) {
        var nearest = Float.MAX_VALUE
        var closed = false
    }

    private val lines = ArrayList<String>()
    private val gates = IdentityHashMap<Obstacle, Gate>()
    private val embers = IdentityHashMap<Pickup, Ember>()
    private var gateCount = 0
    private var emberCount = 0
    private var taps = 0
    private var lastTime = -1f
    private var lastSample = -1f

    var finished = false
        private set

    val name: String get() = "$startedAt-${game.modeId}.jsonl"

    fun log(): List<String> = lines.toList()

    /** Ignores taps that the game ignored because the run was over. */
    fun tap() {
        if (finished || game.state != RunState.Playing) return
        if (taps++ == 0) {
            add("start", "mode" to game.modeId, "at" to startedAt, "x" to game.x, "floor" to World.FLOOR)
        }
        add("tap", *situation())
    }

    /** [realSeconds] is how long the display frame took. */
    fun frame(realSeconds: Float) {
        if (finished || taps == 0) return
        if (game.time == lastTime) return
        lastTime = game.time
        if (realSeconds > 0.04f) add("lag", "seconds" to realSeconds)
        watchGates()
        watchEmbers()
        if (game.time - lastSample >= 0.1f) {
            lastSample = game.time
            add("pos", *situation())
        }
        if (game.state == RunState.Lost) end(game.endMessage)
    }

    /** Ends the log of a run the player left. Returns false when there is nothing new to save. */
    fun leave(): Boolean {
        if (finished || taps == 0) return false
        end("left")
        return true
    }

    private fun end(why: String) {
        add("end", "why" to why, "stage" to game.stageName, "taps" to taps, *situation())
        finished = true
    }

    private fun watchGates() {
        for (o in game.obstacles) {
            val g = gates.getOrPut(o) {
                Gate(++gateCount).also {
                    add(
                        "gate", "id" to it.id, "kind" to game.logKind(o), "x" to o.x, "width" to o.width, "center" to o.baseY,
                        "gap" to o.gap, "reach" to o.amplitude, "swing" to o.swing, "phase" to o.phase,
                    )
                }
            }
            if (g.closed) continue
            if (game.x + game.radius > o.x && game.x - game.radius < o.x + o.width) {
                g.above = minOf(g.above, game.y - game.radius - o.top)
                g.below = minOf(g.below, o.bottom - game.y - game.radius)
            }
            if (o.passed && game.x - game.radius >= o.x + o.width) {
                g.closed = true
                add("passed", "id" to g.id, "kind" to game.logKind(o), "spaceAbove" to g.above, "spaceBelow" to g.below)
            }
        }
    }

    private fun watchEmbers() {
        for (p in game.pickups) {
            embers.getOrPut(p) { Ember(++emberCount).also { add("ember", "id" to it.id, "x" to p.x, "y" to p.y) } }
        }
        for ((p, e) in embers) {
            if (e.closed) continue
            e.nearest = minOf(e.nearest, hypot(p.x - game.x, p.y - game.y))
            if (p.taken || p.x < game.x - 28f) {
                e.closed = true
                add(if (p.taken) "caught" else "missed", "id" to e.id, "nearest" to e.nearest, *situation())
            }
        }
    }

    private fun situation(): Array<Pair<String, Any>> {
        val next = game.obstacles.firstOrNull { it.x + it.width + game.radius > game.x }
        val out = arrayListOf<Pair<String, Any>>(
            "y" to game.y, "vy" to game.vy, "radius" to game.radius, "speed" to game.baseSpeed * game.speedScale(),
        )
        if (next != null) {
            gates[next]?.let { out += "gate" to it.id }
            out += "gateX" to next.x
            out += "gateTop" to next.top
            out += "gateBottom" to next.bottom
        }
        out += game.logValues(next)
        return out.toTypedArray()
    }

    private fun add(event: String, vararg values: Pair<String, Any>) {
        val all = listOf<Pair<String, Any>>("e" to event, "t" to game.time, "score" to game.score) + values
        lines += all.joinToString(",", "{", "}") { (k, v) -> "\"$k\":${json(v)}" }
    }

    private fun json(v: Any): String = when (v) {
        is Float -> (((v * 1000f).roundToInt()) / 1000.0).toString()
        is Number -> v.toString()
        else -> "\"" + v.toString().replace("\\", "\\\\").replace("\"", "\\\"") + "\""
    }
}
