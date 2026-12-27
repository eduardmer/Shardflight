package com.shardflight.story

import com.shardflight.progress.KeyValueStore
import com.shardflight.story.rules.LevelCatalog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

/** Story progress, saved under keys that start with "story.". */
class StoryProgress(private val store: KeyValueStore) {
    private val levels = LevelCatalog.allLevels
    private val worlds = LevelCatalog.worlds

    val seenIntro: Flow<Boolean> = store.boolFlow("story.seenIntro")

    /** Ids of the worlds whose opening scene has been shown. */
    val seenWorlds: Flow<Set<String>> = combine(worlds.map { store.boolFlow(seenKey(it.id)) }) { seen ->
        worlds.filterIndexed { i, _ -> seen[i] }.map { it.id }.toSet()
    }

    val stars: Flow<Map<Int, Int>> = combine(levels.map { store.intFlow("story.stars.${it.number}") }) { values ->
        levels.mapIndexed { i, level -> level.number to values[i] }.toMap()
    }

    /**
     * Ids of the birds that have joined the flock: Pip, then one friend per finished world after the forest.
     * Debug builds open the whole flock so every bird can be tested straight away.
     */
    val friends: Flow<Set<String>> = stars.map { s ->
        buildSet {
            add("pip")
            if (BuildConfig.DEBUG) addAll(listOf("bubbles", "cherry", "midnight"))
            if ((s[20] ?: 0) > 0) add("bubbles")
            if ((s[30] ?: 0) > 0) add("cherry")
            if ((s[40] ?: 0) > 0) add("midnight")
        }
    }

    /** True once all four Star Shards are home and the Sky Lantern shines again. */
    val lanternLit: Flow<Boolean> = stars.map { s -> worlds.all { (s[it.levels.last().number] ?: 0) > 0 } }

    suspend fun markIntroSeen() = store.setBool("story.seenIntro", true)
    suspend fun markWorldSeen(id: String) = store.setBool(seenKey(id), true)

    suspend fun recordStars(level: Int, stars: Int) {
        store.updateInt("story.stars.$level") { maxOf(it, stars) }
    }

    // The forest key keeps its first name so saved progress from the first version still counts.
    private fun seenKey(id: String) = if (id == "forest") "story.seenForest" else "story.seen.$id"
}

/**
 * A level is open when it is the first one or the one before it has at least one star.
 * Debug builds open every level so any of them can be tested straight away.
 */
internal fun isUnlocked(level: Int, stars: Map<Int, Int>, unlockAll: Boolean = BuildConfig.DEBUG): Boolean =
    unlockAll || level == 1 || (stars[level - 1] ?: 0) > 0

/** A world is open when its first level is open, so debug builds open every world too. */
internal fun isWorldUnlocked(world: Int, stars: Map<Int, Int>, unlockAll: Boolean = BuildConfig.DEBUG): Boolean =
    isUnlocked(world * 10 + 1, stars, unlockAll)
