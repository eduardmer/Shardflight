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

/** A level is open when it is the first one or the one before it has at least one star. */
internal fun isUnlocked(level: Int, stars: Map<Int, Int>): Boolean = level == 1 || (stars[level - 1] ?: 0) > 0
