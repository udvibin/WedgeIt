package com.udvibin.wedgeit.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.udvibin.wedgeit.domain.TidalMood
import androidx.datastore.preferences.preferencesDataStore
import com.udvibin.wedgeit.domain.MoviesTab
import com.udvibin.wedgeit.domain.MovieItem
import com.udvibin.wedgeit.domain.SlotOverride
import com.udvibin.wedgeit.domain.SparkItem
import com.udvibin.wedgeit.domain.TaskBucket
import com.udvibin.wedgeit.domain.TaskItem
import com.udvibin.wedgeit.domain.WedgeItBackupBundle
import com.udvibin.wedgeit.domain.WedgeItCacheSnapshot
import com.udvibin.wedgeit.domain.WedgeItSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.wedgeItDataStore by preferencesDataStore(name = "wedgeit_prefs")

data class PersistedState(
    val settings: WedgeItSettings = WedgeItSettings(),
    val cache: WedgeItCacheSnapshot = WedgeItCacheSnapshot(),
    val tasks: List<TaskItem> = defaultStarterTasks(),
    val sparks: List<SparkItem> = defaultStarterSparks(),
    val customWatchlist: List<MovieItem> = emptyList(),
    val dismissedRadarIds: Set<String> = emptySet(),
    val slotOverride: SlotOverride? = null,
    val activeMoviesTab: MoviesTab = MoviesTab.THEATRES,
    val moviesShuffleSeed: Int = 0,
    val cinemaFrameIndex: Int = 0,
    val movieExpanded: Boolean = false
)

private fun defaultStarterTasks(): List<TaskItem> = listOf(
    TaskItem(
        id = "starter_task_1",
        text = "Configure topics & Letterboxd username in Settings",
        bucket = TaskBucket.DAILY,
        completed = false,
        createdAtEpochMs = System.currentTimeMillis()
    ),
    TaskItem(
        id = "starter_task_2",
        text = "Pick weekend movie from Watchlist or In Theatres",
        bucket = TaskBucket.WEEKLY,
        completed = false,
        createdAtEpochMs = System.currentTimeMillis()
    )
)

private fun defaultStarterSparks(): List<SparkItem> = listOf(
    SparkItem(
        id = "starter_spark_1",
        text = "Pin a floating thought here with + Idea — 7-day auto-expiry keeps it tidy",
        pinned = false,
        createdAtEpochMs = System.currentTimeMillis(),
        expiresAtEpochMs = System.currentTimeMillis() + 7L * 86_400_000L
    )
)

class WedgeItStore(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val prettyJson = Json {
        prettyPrint = true
        encodeDefaults = true
    }

    private val keySettings = stringPreferencesKey("settings_json")
    private val keyCache = stringPreferencesKey("cache_json")
    private val keyTasks = stringPreferencesKey("tasks_json")
    private val keySparks = stringPreferencesKey("sparks_json")
    private val keyWatchlist = stringPreferencesKey("custom_watchlist_json")
    private val keyDismissedRadar = stringPreferencesKey("dismissed_radar_json")
    private val keySlotOverride = stringPreferencesKey("slot_override_json")
    private val keyMoviesTab = stringPreferencesKey("active_movies_tab")
    private val keyShuffleSeed = intPreferencesKey("movies_shuffle_seed")
    private val keyCinemaIndex = intPreferencesKey("cinema_frame_index")
    private val keyMovieExpanded = booleanPreferencesKey("movie_expanded")
    private val keyCelestialV2Migrated = booleanPreferencesKey("celestial_v2_auto_migrated")

    val stateFlow: Flow<PersistedState> = context.wedgeItDataStore.data.map { prefs ->
        val settings = prefs[keySettings]?.let {
            runCatching { json.decodeFromString<WedgeItSettings>(it) }.getOrNull()
        } ?: WedgeItSettings()
        val cache = prefs[keyCache]?.let {
            runCatching { json.decodeFromString<WedgeItCacheSnapshot>(it) }.getOrNull()
        } ?: WedgeItCacheSnapshot()
        val tasks = prefs[keyTasks]?.let {
            runCatching { json.decodeFromString<List<TaskItem>>(it) }.getOrNull()
        } ?: defaultStarterTasks()
        val sparks = prefs[keySparks]?.let {
            runCatching { json.decodeFromString<List<SparkItem>>(it) }.getOrNull()
        } ?: defaultStarterSparks()
        val watchlist = prefs[keyWatchlist]?.let {
            runCatching { json.decodeFromString<List<MovieItem>>(it) }.getOrNull()
        } ?: emptyList()
        val dismissed = prefs[keyDismissedRadar]?.let {
            runCatching { json.decodeFromString<Set<String>>(it) }.getOrNull()
        } ?: emptySet()
        val override = prefs[keySlotOverride]?.let {
            runCatching { json.decodeFromString<SlotOverride>(it) }.getOrNull()
        }
        val moviesTab = prefs[keyMoviesTab]?.let { name ->
            MoviesTab.entries.find { it.name == name }
        } ?: MoviesTab.THEATRES

        PersistedState(
            settings = settings,
            cache = cache,
            tasks = tasks,
            sparks = sparks,
            customWatchlist = watchlist,
            dismissedRadarIds = dismissed,
            slotOverride = override,
            activeMoviesTab = moviesTab,
            moviesShuffleSeed = prefs[keyShuffleSeed] ?: 0,
            cinemaFrameIndex = prefs[keyCinemaIndex] ?: 0,
            movieExpanded = prefs[keyMovieExpanded] ?: false
        )
    }

    suspend fun getCurrent(): PersistedState = stateFlow.first()

    suspend fun saveSettings(settings: WedgeItSettings) {
        context.wedgeItDataStore.edit { it[keySettings] = json.encodeToString(settings) }
    }

    suspend fun saveCache(cache: WedgeItCacheSnapshot) {
        context.wedgeItDataStore.edit { it[keyCache] = json.encodeToString(cache) }
    }

    suspend fun saveTasks(tasks: List<TaskItem>) {
        context.wedgeItDataStore.edit { it[keyTasks] = json.encodeToString(tasks) }
    }

    suspend fun saveSparks(sparks: List<SparkItem>) {
        context.wedgeItDataStore.edit { it[keySparks] = json.encodeToString(sparks) }
    }

    suspend fun saveCustomWatchlist(list: List<MovieItem>) {
        context.wedgeItDataStore.edit { it[keyWatchlist] = json.encodeToString(list) }
    }

    suspend fun saveDismissedRadar(ids: Set<String>) {
        context.wedgeItDataStore.edit { it[keyDismissedRadar] = json.encodeToString(ids.toList().takeLast(60).toSet()) }
    }

    suspend fun saveSlotOverride(override: SlotOverride?) {
        context.wedgeItDataStore.edit { prefs ->
            if (override == null) prefs.remove(keySlotOverride)
            else prefs[keySlotOverride] = json.encodeToString(override)
        }
    }

    suspend fun saveMoviesTab(tab: MoviesTab) {
        context.wedgeItDataStore.edit { it[keyMoviesTab] = tab.name }
    }

    suspend fun saveShuffleSeed(seed: Int) {
        context.wedgeItDataStore.edit { it[keyShuffleSeed] = seed }
    }

    suspend fun saveCinemaIndex(index: Int) {
        context.wedgeItDataStore.edit { it[keyCinemaIndex] = index }
    }

    suspend fun saveMovieExpanded(expanded: Boolean) {
        context.wedgeItDataStore.edit { it[keyMovieExpanded] = expanded }
    }

    /**
     * One-time migration clearing any stale v1.1 GOLDEN_HOUR lock so the real
     * 24-hour solar/lunar sky runs immediately on upgrade.
     */
    suspend fun ensureV2AutoCelestialDefault() {
        context.wedgeItDataStore.edit { prefs ->
            if (prefs[keyCelestialV2Migrated] != true) {
                val cur = prefs[keySettings]?.let {
                    runCatching { json.decodeFromString<WedgeItSettings>(it) }.getOrNull()
                } ?: WedgeItSettings()
                if (cur.tidalMood != TidalMood.AUTO) {
                    prefs[keySettings] = json.encodeToString(cur.copy(tidalMood = TidalMood.AUTO))
                }
                prefs[keyCelestialV2Migrated] = true
            }
        }
    }

    suspend fun exportBackupJson(): String {
        val current = getCurrent()
        val bundle = WedgeItBackupBundle(
            exportedAtEpochMs = System.currentTimeMillis(),
            settings = current.settings,
            tasks = current.tasks,
            sparks = current.sparks,
            customWatchlist = current.customWatchlist
        )
        return prettyJson.encodeToString(bundle)
    }

    suspend fun importBackupJson(raw: String): Result<Unit> = runCatching {
        val bundle = json.decodeFromString<WedgeItBackupBundle>(raw)
        context.wedgeItDataStore.edit { prefs ->
            prefs[keySettings] = json.encodeToString(bundle.settings)
            prefs[keyTasks] = json.encodeToString(bundle.tasks)
            prefs[keySparks] = json.encodeToString(bundle.sparks)
            prefs[keyWatchlist] = json.encodeToString(bundle.customWatchlist)
        }
    }
}
