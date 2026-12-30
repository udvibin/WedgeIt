package com.udvibin.wedgeit

import android.content.Context
import com.udvibin.wedgeit.data.FeedSyncRepository
import com.udvibin.wedgeit.data.LocationHelper
import com.udvibin.wedgeit.data.NetworkClient
import com.udvibin.wedgeit.data.SyncWorker
import com.udvibin.wedgeit.data.WedgeItStore
import com.udvibin.wedgeit.diagnostics.DiagnosticsRecorder
import com.udvibin.wedgeit.domain.CircadianEngine
import com.udvibin.wedgeit.domain.CircadianSlot
import com.udvibin.wedgeit.domain.MoonPhaseCalculator
import com.udvibin.wedgeit.domain.MoviesTab
import com.udvibin.wedgeit.domain.SlotOverride
import com.udvibin.wedgeit.domain.SparkRouter
import com.udvibin.wedgeit.domain.SparkType
import com.udvibin.wedgeit.domain.TaskBucket
import com.udvibin.wedgeit.domain.WedgeItUiState
import com.udvibin.wedgeit.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.util.UUID

class WedgeItContainer(private val context: Context) {

    val diagnostics = DiagnosticsRecorder(context)
    val store = WedgeItStore(context)
    val network = NetworkClient(diagnostics)
    val locationHelper = LocationHelper(context, diagnostics)
    val syncRepository = FeedSyncRepository(context, store, network, locationHelper, diagnostics)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _uiState = MutableStateFlow(WedgeItUiState())
    val uiState: StateFlow<WedgeItUiState> = _uiState.asStateFlow()

    init {
        scope.launch {
            store.ensureV2AutoCelestialDefault()
            store.stateFlow.collectLatest { persisted ->
                val now = System.currentTimeMillis()
                val prunedSparks = SparkRouter.pruneExpiredSparks(persisted.sparks, now)
                if (prunedSparks.size != persisted.sparks.size) {
                    store.saveSparks(prunedSparks)
                }
                val mood = CircadianEngine.resolveMood(
                    setting = persisted.settings.tidalMood,
                    epochMs = now,
                    sunriseEpochMs = persisted.cache.weather?.sunriseEpochMs,
                    sunsetEpochMs = persisted.cache.weather?.sunsetEpochMs
                )
                val slot = CircadianEngine.resolveSlot(
                    epochMs = now,
                    autoSwitch = persisted.settings.circadianAutoSwitch,
                    override = persisted.slotOverride
                )
                _uiState.value = WedgeItUiState(
                    settings = persisted.settings,
                    cache = persisted.cache,
                    tasks = persisted.tasks,
                    sparks = prunedSparks,
                    customWatchlist = persisted.customWatchlist,
                    dismissedRadarIds = persisted.dismissedRadarIds,
                    slotOverride = persisted.slotOverride,
                    activeMoviesTab = persisted.activeMoviesTab,
                    moviesShuffleSeed = persisted.moviesShuffleSeed,
                    cinemaFrameIndex = persisted.cinemaFrameIndex,
                    movieExpanded = persisted.movieExpanded,
                    isRefreshing = _uiState.value.isRefreshing,
                    moon = MoonPhaseCalculator.calculate(now),
                    resolvedMood = mood,
                    activeSlot = slot
                )
            }
        }
    }

    fun ensurePeriodicSync() {
        scope.launch {
            val s = store.getCurrent().settings
            SyncWorker.schedule(context, s.refreshIntervalMinutes)
        }
    }

    suspend fun refreshAll(force: Boolean = true) {
        if (_uiState.value.isRefreshing) return
        _uiState.value = _uiState.value.copy(isRefreshing = true)
        try {
            syncRepository.syncAll(force = force)
            WidgetUpdater.updateAll(context)
        } finally {
            _uiState.value = _uiState.value.copy(isRefreshing = false)
        }
    }

    suspend fun routeQuickCapture(text: String, type: SparkType, bucket: TaskBucket) {
        val now = System.currentTimeMillis()
        val idSuffix = UUID.randomUUID().toString().take(8)
        val routed = SparkRouter.route(text, type, bucket, now, idSuffix) ?: return
        val current = store.getCurrent()
        when (routed) {
            is SparkRouter.RoutedEntry.NewTask -> store.saveTasks(listOf(routed.task) + current.tasks)
            is SparkRouter.RoutedEntry.NewWatch -> store.saveCustomWatchlist(listOf(routed.movie) + current.customWatchlist)
            is SparkRouter.RoutedEntry.NewIdea -> store.saveSparks(listOf(routed.spark) + current.sparks)
        }
        WidgetUpdater.updateAll(context)
    }

    suspend fun toggleTask(taskId: String) {
        val current = store.getCurrent()
        val updated = current.tasks.map { if (it.id == taskId) it.copy(completed = !it.completed) else it }
        store.saveTasks(updated)
        WidgetUpdater.updateAll(context)
    }

    suspend fun deleteTask(taskId: String) {
        val current = store.getCurrent()
        store.saveTasks(current.tasks.filterNot { it.id == taskId })
        WidgetUpdater.updateAll(context)
    }

    suspend fun togglePinSpark(sparkId: String) {
        val current = store.getCurrent()
        val updated = current.sparks.map { if (it.id == sparkId) it.copy(pinned = !it.pinned) else it }
        store.saveSparks(updated)
        WidgetUpdater.updateAll(context)
    }

    suspend fun promoteSparkToTask(sparkId: String, bucket: TaskBucket = TaskBucket.DAILY) {
        val current = store.getCurrent()
        val spark = current.sparks.find { it.id == sparkId } ?: return
        routeQuickCapture(spark.text, SparkType.TASK, bucket)
        store.saveSparks(current.sparks.filterNot { it.id == sparkId })
        WidgetUpdater.updateAll(context)
    }

    suspend fun deleteSpark(sparkId: String) {
        val current = store.getCurrent()
        store.saveSparks(current.sparks.filterNot { it.id == sparkId })
        WidgetUpdater.updateAll(context)
    }

    suspend fun removeWatchlistItem(movieId: String) {
        val current = store.getCurrent()
        store.saveCustomWatchlist(current.customWatchlist.filterNot { it.id == movieId })
        WidgetUpdater.updateAll(context)
    }

    suspend fun cycleOnePagerSlot() {
        val now = System.currentTimeMillis()
        val current = store.getCurrent()
        val active = CircadianEngine.resolveSlot(now, current.settings.circadianAutoSwitch, current.slotOverride)
        val next = CircadianEngine.nextSlot(active)
        store.saveSlotOverride(SlotOverride(next, CircadianEngine.boundaryKey(now)))
        WidgetUpdater.updateAll(context)
    }

    suspend fun setOnePagerSlot(slot: CircadianSlot) {
        val now = System.currentTimeMillis()
        store.saveSlotOverride(SlotOverride(slot, CircadianEngine.boundaryKey(now)))
        WidgetUpdater.updateAll(context)
    }

    suspend fun toggleMoviesTab() {
        val current = store.getCurrent()
        val next = if (current.activeMoviesTab == MoviesTab.THEATRES) MoviesTab.WATCHLIST else MoviesTab.THEATRES
        store.saveMoviesTab(next)
        WidgetUpdater.updateAll(context)
    }

    suspend fun setMoviesTab(tab: MoviesTab) {
        store.saveMoviesTab(tab)
        WidgetUpdater.updateAll(context)
    }

    suspend fun shuffleMovies() {
        val current = store.getCurrent()
        store.saveShuffleSeed(current.moviesShuffleSeed + 1)
        WidgetUpdater.updateAll(context)
    }

    suspend fun shuffleCinemaFrame() {
        val current = store.getCurrent()
        store.saveCinemaIndex(current.cinemaFrameIndex + 1)
        WidgetUpdater.updateAll(context)
    }

    suspend fun toggleMovieExpanded() {
        val current = store.getCurrent()
        store.saveMovieExpanded(!current.movieExpanded)
        WidgetUpdater.updateAll(context)
    }

    suspend fun dismissCurrentRadarDrops() {
        val current = store.getCurrent()
        val activeIds = current.cache.radarDrops.map { it.id }.toSet()
        store.saveDismissedRadar(current.dismissedRadarIds + activeIds)
        WidgetUpdater.updateAll(context)
    }

    suspend fun resetRadarDismissed() {
        store.saveDismissedRadar(emptySet())
        WidgetUpdater.updateAll(context)
    }
}
