package com.shardflight.app

import com.shardflight.progress.KeyValueStore
import kotlinx.coroutines.flow.Flow

/** App-level data: coins, best scores, the chosen bird and settings. */
class AppData(val store: KeyValueStore) {
    val coins: Flow<Int> = store.intFlow("coins")
    val sound: Flow<Boolean> = store.boolFlow("settings.sound", default = true)
    val vibration: Flow<Boolean> = store.boolFlow("settings.vibration", default = true)
    val bird: Flow<Int> = store.intFlow("flock.bird")

    fun best(modeId: String): Flow<Int> = store.intFlow("endless.best.$modeId")

    suspend fun addCoins(amount: Int) = store.updateInt("coins") { it + amount }
    suspend fun submitScore(modeId: String, score: Int) = store.updateInt("endless.best.$modeId") { maxOf(it, score) }
    suspend fun setSound(on: Boolean) = store.setBool("settings.sound", on)
    suspend fun setVibration(on: Boolean) = store.setBool("settings.vibration", on)
    suspend fun setBird(index: Int) = store.setInt("flock.bird", index)

    /** Erases stars, best scores and coins on this device. Settings stay. */
    suspend fun resetProgress() {
        store.clear("story.")
        store.clear("endless.")
        store.clear("coins")
        store.clear("flock.")
    }
}
