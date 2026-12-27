package com.shardflight.progress

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/**
 * Small local store for progress and settings. Each feature uses its own key prefix
 * (for example "story." or "endless.") so a feature can move to another app with its data.
 */
interface KeyValueStore {
    fun intFlow(key: String, default: Int = 0): Flow<Int>
    fun boolFlow(key: String, default: Boolean = false): Flow<Boolean>
    suspend fun setInt(key: String, value: Int)
    suspend fun setBool(key: String, value: Boolean)
    suspend fun updateInt(key: String, default: Int = 0, transform: (Int) -> Int)

    /** Removes every key that starts with [prefix]. */
    suspend fun clear(prefix: String)
}

class DataStoreKeyValueStore(private val dataStore: DataStore<Preferences>) : KeyValueStore {
    override fun intFlow(key: String, default: Int): Flow<Int> =
        dataStore.data.map { it[intPreferencesKey(key)] ?: default }.distinctUntilChanged()

    override fun boolFlow(key: String, default: Boolean): Flow<Boolean> =
        dataStore.data.map { it[booleanPreferencesKey(key)] ?: default }.distinctUntilChanged()

    override suspend fun setInt(key: String, value: Int) {
        dataStore.edit { it[intPreferencesKey(key)] = value }
    }

    override suspend fun setBool(key: String, value: Boolean) {
        dataStore.edit { it[booleanPreferencesKey(key)] = value }
    }

    override suspend fun updateInt(key: String, default: Int, transform: (Int) -> Int) {
        dataStore.edit {
            val k = intPreferencesKey(key)
            it[k] = transform(it[k] ?: default)
        }
    }

    override suspend fun clear(prefix: String) {
        dataStore.edit { prefs ->
            prefs.asMap().keys.filter { it.name.startsWith(prefix) }.forEach {
                @Suppress("UNCHECKED_CAST")
                prefs.remove(it as Preferences.Key<Any>)
            }
        }
    }
}

/** In-memory store for previews and tests. */
class InMemoryKeyValueStore : KeyValueStore {
    private val values = MutableStateFlow<Map<String, Any>>(emptyMap())

    override fun intFlow(key: String, default: Int): Flow<Int> =
        values.map { it[key] as? Int ?: default }.distinctUntilChanged()

    override fun boolFlow(key: String, default: Boolean): Flow<Boolean> =
        values.map { it[key] as? Boolean ?: default }.distinctUntilChanged()

    override suspend fun setInt(key: String, value: Int) = values.update { it + (key to value) }
    override suspend fun setBool(key: String, value: Boolean) = values.update { it + (key to value) }
    override suspend fun updateInt(key: String, default: Int, transform: (Int) -> Int) =
        values.update { it + (key to transform(it[key] as? Int ?: default)) }

    override suspend fun clear(prefix: String) = values.update { map -> map.filterKeys { !it.startsWith(prefix) } }
}

private val Context.shardflightPreferences: DataStore<Preferences> by preferencesDataStore(name = "shardflight")

/** The app-wide store, backed by Preferences DataStore. */
fun Context.keyValueStore(): KeyValueStore = DataStoreKeyValueStore(applicationContext.shardflightPreferences)
