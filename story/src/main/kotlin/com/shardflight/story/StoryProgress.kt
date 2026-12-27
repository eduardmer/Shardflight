package com.shardflight.story

import com.shardflight.progress.KeyValueStore
import com.shardflight.story.rules.LevelCatalog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** Story progress, saved under keys that start with "story.". */
class StoryProgress(private val store: KeyValueStore) {
    private val levels = LevelCatalog.sunnyForest.levels

    val seenIntro: Flow<Boolean> = store.boolFlow("story.seenIntro")
    val seenForest: Flow<Boolean> = store.boolFlow("story.seenForest")

    val stars: Flow<Map<Int, Int>> = combine(levels.map { store.intFlow("story.stars.${it.number}") }) { values ->
        levels.mapIndexed { i, level -> level.number to values[i] }.toMap()
    }

    suspend fun markIntroSeen() = store.setBool("story.seenIntro", true)
    suspend fun markForestSeen() = store.setBool("story.seenForest", true)

    suspend fun recordStars(level: Int, stars: Int) {
        store.updateInt("story.stars.$level") { maxOf(it, stars) }
    }
}

/**
 * A level is open when it is the first one or the one before it has at least one star.
 * Debug builds open every level so any of them can be tested straight away.
 */
internal fun isUnlocked(level: Int, stars: Map<Int, Int>, unlockAll: Boolean = BuildConfig.DEBUG): Boolean =
    unlockAll || level == 1 || (stars[level - 1] ?: 0) > 0

/** Only the first world on the sky map is open for now. Debug builds open every world. */
internal fun isWorldUnlocked(index: Int, unlockAll: Boolean = BuildConfig.DEBUG): Boolean = unlockAll || index == 0
