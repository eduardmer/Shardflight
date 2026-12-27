package com.shardflight.story.rules

import com.shardflight.engine.Obstacle
import com.shardflight.engine.Pickup
import com.shardflight.engine.RunState
import java.util.Locale

/**
 * Writes one try at a story level down as JSON lines, to study where players struggle.
 * Call [frame] after every display frame and [tap] right after every tap. It only reads the game.
 */
class StoryRecorder(private val game: StoryGame, private val startedAt: Long) {
    private val lines = ArrayList<String>()
    private val closedStars = HashSet<Pickup>()
    private val closedWalls = HashSet<Obstacle>()
    private var taps = 0
    private var hits = 0
    private var rings = 0
    private var pads = 0
    private var rescued = false
    private var frames = 0
    private var slowFrames = 0
    private var lastTime = -1f
    private var lastSample = -1f
    private var spaceAbove = Float.MAX_VALUE
    private var spaceBelow = Float.MAX_VALUE

    var finished = false
        private set

    val name: String get() = String.format(Locale.ROOT, "%d-story-%02d.jsonl", startedAt, game.spec.number)

    fun log(): List<String> = lines.toList()

    /** Ignores taps that the game ignored because the run was over. */
    fun tap() {
        if (finished || game.state != RunState.Playing) return
        if (taps++ == 0) {
            add(
                "start", "mode" to game.modeId, "at" to startedAt, "level" to game.spec.number, "name" to game.spec.name,
                "walls" to game.spec.obstacles, "challenge" to game.spec.challenge.name,
            )
        }
        add("tap", *place())
    }

    /** [realSeconds] is how long the display frame took. */
    fun frame(realSeconds: Float) {
        if (finished || taps == 0 || game.time == lastTime) return
        lastTime = game.time
        frames++
        if (realSeconds > 0.04f) slowFrames++
        watchWalls()
        watchStars()
        if (game.ringsPassed > rings) add("ring", "count" to game.ringsPassed).also { rings = game.ringsPassed }
        if (game.padsUsed > pads) add("pad", "count" to game.padsUsed).also { pads = game.padsUsed }
        if (game.rescued && !rescued) add("rescued").also { rescued = true }
        if (game.hits > hits) {
            hits = game.hits
            add("hit", "by" to game.lastHitBy, *place())
        }
        if (game.time - lastSample >= 0.1f) {
            lastSample = game.time
            add("pos", *place())
        }
        if (game.state == RunState.Won || game.state == RunState.Lost) end(if (game.state == RunState.Won) "won" else "lost")
    }

    /** Ends the log of a try the player left. Returns false when there is nothing new to save. */
    fun leave(): Boolean {
        if (finished || taps == 0) return false
        end("left")
        return true
    }

    private fun end(how: String) {
        val by = if (how == "lost") arrayOf<Pair<String, Any>>("by" to game.lastHitBy) else emptyArray()
        add(
            "end", "how" to how, *by, "stars" to game.starsEarned(), "collected" to game.collected, "of" to game.totalStars,
            "needed" to game.spec.starTarget, "hits" to game.hits, "rings" to "${game.ringsPassed}/${game.rings.size}",
            "pads" to "${game.padsUsed}/${game.padsTotal}", "rescued" to game.rescued.toString(),
            "taps" to taps, "frames" to frames, "slowFrames" to slowFrames, *place(),
        )
        finished = true
    }

    private fun watchWalls() {
        for (o in game.obstacles) {
            if (o in closedWalls) continue
            if (game.x + game.radius <= o.x) return
            if (game.x - game.radius < o.x + o.width) {
                spaceAbove = minOf(spaceAbove, game.y - game.radius - o.top)
                spaceBelow = minOf(spaceBelow, o.bottom - game.y - game.radius)
                return
            }
            closedWalls += o
            add("passed", "id" to closedWalls.size, "spaceAbove" to spaceAbove, "spaceBelow" to spaceBelow)
            spaceAbove = Float.MAX_VALUE
            spaceBelow = Float.MAX_VALUE
        }
    }

    private fun watchStars() {
        game.pickups.forEachIndexed { i, p ->
            if (p in closedStars || (!p.taken && p.x >= game.x - StoryGame.PICKUP_REACH)) return@forEachIndexed
            closedStars += p
            add(if (p.taken) "star" else "missedStar", "id" to i + 1, "starY" to p.y, *place())
        }
    }

    private fun place(): Array<Pair<String, Any>> {
        val zones = game.zones.filter { it.covers(game.x) }.joinToString("+") { it.kind.name }
        val out = arrayListOf<Pair<String, Any>>("y" to game.y, "vy" to game.vy)
        game.obstacles.firstOrNull { it.x + it.width + game.radius > game.x }?.let {
            out += "wallX" to it.x
            out += "wallTop" to it.top
            out += "wallBottom" to it.bottom
        }
        if (zones.isNotEmpty()) out += "zone" to zones
        return out.toTypedArray()
    }

    private fun add(event: String, vararg values: Pair<String, Any>) {
        val all = listOf<Pair<String, Any>>("e" to event, "t" to game.time, "score" to game.score) + values
        lines += all.joinToString(",", "{", "}") { (k, v) -> "\"$k\":${json(v)}" }
    }

    private fun json(v: Any): String = when (v) {
        is Float -> String.format(Locale.ROOT, "%.2f", v)
        is Number -> v.toString()
        else -> "\"" + v.toString().replace("\\", "\\\\").replace("\"", "\\\"") + "\""
    }
}
