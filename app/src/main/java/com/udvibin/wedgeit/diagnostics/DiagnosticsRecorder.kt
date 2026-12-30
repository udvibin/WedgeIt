package com.udvibin.wedgeit.diagnostics

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

class DiagnosticsRecorder(context: Context) {

    private val appContext = context.applicationContext
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val diagnosticsDir = File(appContext.filesDir, "diagnostics")
    private val eventsFile = File(diagnosticsDir, "events.jsonl")
    private val prevEventsFile = File(diagnosticsDir, "events.prev.jsonl")
    private val latestReportFile = File(diagnosticsDir, "latest_report.json")

    private val fileLock = Any()
    private val stateLock = Any()
    private val metricsLock = Any()

    private val frameStats = FrameStatsCalculator()
    private var lastMetricsEmitMs = 0L

    private val nextEventId = AtomicLong(1L)
    private val clearGeneration = AtomicInteger(0)
    private val crashHandlerInstalled = AtomicBoolean(false)
    private val crashInProgress = AtomicBoolean(false)

    private var initialLoadComplete = false
    private val preLoadEvents = ArrayList<DiagnosticEvent>()

    private val _events = MutableStateFlow<List<DiagnosticEvent>>(emptyList())
    val events: StateFlow<List<DiagnosticEvent>> = _events.asStateFlow()

    private val _liveMetrics = MutableStateFlow(LivePerfMetrics())
    val liveMetrics: StateFlow<LivePerfMetrics> = _liveMetrics.asStateFlow()

    init {
        val gen = clearGeneration.get()
        ioScope.launch { loadPersisted(gen) }
    }

    fun record(
        category: DiagnosticCategory,
        event: String,
        detail: String = "",
        level: DiagnosticLevel = DiagnosticLevel.INFO
    ) {
        val entry = DiagnosticEvent(
            id = nextEventId.getAndIncrement(),
            timestampEpochMs = System.currentTimeMillis(),
            uptimeMs = SystemClock.elapsedRealtime(),
            category = category,
            level = level,
            event = event,
            detail = detail
        )
        val gen = clearGeneration.get()
        val persistNow = synchronized(stateLock) {
            val loaded = initialLoadComplete
            if (!loaded) preLoadEvents.add(entry)
            _events.value = DiagnosticsLogic.trimEvents(listOf(entry) + _events.value)
            loaded
        }
        if (persistNow) {
            val line = DiagnosticsLogic.encodeEventLine(entry)
            ioScope.launch {
                if (clearGeneration.get() != gen) return@launch
                appendLineLocked(line)
            }
        }
    }

    fun recordFrameSample(deltaMs: Float) {
        val emit = synchronized(metricsLock) {
            frameStats.record(deltaMs)
            val now = SystemClock.elapsedRealtime()
            if (now - lastMetricsEmitMs >= 1000L) {
                lastMetricsEmitMs = now
                frameStats.snapshot()
            } else null
        }
        if (emit != null) _liveMetrics.value = emit
    }

    fun captureDeviceSnapshot(): DeviceSnapshot {
        val mfg = Build.MANUFACTURER?.trim().orEmpty()
        val raw = Build.MODEL?.trim().orEmpty()
        val model = when {
            mfg.isEmpty() -> raw.ifEmpty { "Unknown" }
            raw.startsWith(mfg, ignoreCase = true) -> raw
            else -> "$mfg $raw"
        }
        val appVersion = runCatching {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                appContext.packageManager.getPackageInfo(
                    appContext.packageName,
                    PackageManager.PackageInfoFlags.of(0L)
                )
            } else {
                @Suppress("DEPRECATION")
                appContext.packageManager.getPackageInfo(appContext.packageName, 0)
            }
            info.versionName ?: "1.0.0"
        }.getOrDefault("1.0.0")

        val bm = appContext.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val batteryPct = runCatching {
            bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.takeIf { it in 0..100 } ?: -1
        }.getOrDefault(-1)
        val isCharging = runCatching { bm?.isCharging ?: false }.getOrDefault(false)

        val pm = appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val isPowerSave = runCatching { pm?.isPowerSaveMode ?: false }.getOrDefault(false)

        val rt = Runtime.getRuntime()
        val usedMb = ((rt.totalMemory() - rt.freeMemory()) / (1024L * 1024L)).toInt().coerceAtLeast(0)
        val maxMb = (rt.maxMemory() / (1024L * 1024L)).toInt().coerceAtLeast(0)

        val locationOk = ContextCompat.checkSelfPermission(
            appContext, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val notifOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                appContext, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else true

        return DeviceSnapshot(
            model = model,
            androidVersion = Build.VERSION.RELEASE ?: "unknown",
            sdkInt = Build.VERSION.SDK_INT,
            appVersion = appVersion,
            batteryPct = batteryPct,
            isCharging = isCharging,
            isPowerSave = isPowerSave,
            heapUsedMb = usedMb,
            heapMaxMb = maxMb,
            locationPermissionGranted = locationOk,
            notificationPermissionGranted = notifOk
        )
    }

    fun buildExportJson(visualMood: String): String {
        val metrics = synchronized(metricsLock) { frameStats.snapshot() }
        _liveMetrics.value = metrics
        val currentEvents = _events.value
        val bundle = DiagnosticsExportBundle(
            exportedAtEpochMs = System.currentTimeMillis(),
            visualMood = visualMood,
            device = captureDeviceSnapshot().toDto(),
            liveMetrics = metrics.toDto(),
            anomalies = DiagnosticsLogic.countAnomalies(currentEvents),
            events = currentEvents
        )
        val json = DiagnosticsLogic.encodeExportBundle(bundle)
        ioScope.launch {
            synchronized(fileLock) {
                runCatching {
                    if (!diagnosticsDir.exists()) diagnosticsDir.mkdirs()
                    latestReportFile.writeText(json)
                }
            }
        }
        return json
    }

    fun clearAll() {
        clearGeneration.incrementAndGet()
        synchronized(stateLock) {
            initialLoadComplete = true
            preLoadEvents.clear()
            _events.value = emptyList()
            nextEventId.set(1L)
        }
        synchronized(metricsLock) {
            frameStats.reset()
            lastMetricsEmitMs = 0L
        }
        _liveMetrics.value = LivePerfMetrics()
        ioScope.launch {
            synchronized(fileLock) {
                runCatching { eventsFile.delete() }
                runCatching { prevEventsFile.delete() }
                runCatching { latestReportFile.delete() }
            }
        }
    }

    fun installCrashHandler() {
        if (!crashHandlerInstalled.compareAndSet(false, true)) return
        val prev = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                if (crashInProgress.compareAndSet(false, true)) {
                    val ev = DiagnosticEvent(
                        id = nextEventId.getAndIncrement(),
                        timestampEpochMs = System.currentTimeMillis(),
                        uptimeMs = SystemClock.elapsedRealtime(),
                        category = DiagnosticCategory.CRASH,
                        level = DiagnosticLevel.ERROR,
                        event = "uncaught_exception",
                        detail = DiagnosticsLogic.formatCrashDetail(thread.name, throwable)
                    )
                    appendLineLocked(DiagnosticsLogic.encodeEventLine(ev))
                }
            } catch (_: Throwable) {
            } finally {
                prev?.uncaughtException(thread, throwable)
            }
        }
    }

    private fun loadPersisted(genAtStart: Int) {
        val loaded = synchronized(fileLock) {
            val out = mutableListOf<DiagnosticEvent>()
            for (f in listOf(prevEventsFile, eventsFile)) {
                if (f.exists()) {
                    runCatching { f.useLines { out.addAll(DiagnosticsLogic.decodeEventLines(it)) } }
                }
            }
            DiagnosticsLogic.trimEvents(out.asReversed())
        }
        if (clearGeneration.get() != genAtStart) return
        val pendingToSave = synchronized(stateLock) {
            if (clearGeneration.get() != genAtStart) return
            val maxId = loaded.maxOfOrNull { it.id } ?: 0L
            val remapped = preLoadEvents.mapIndexed { idx, e -> e.copy(id = maxId + idx + 1L) }
            nextEventId.updateAndGet { cur -> maxOf(cur, maxId + remapped.size + 1L) }
            _events.value = DiagnosticsLogic.trimEvents(remapped.asReversed() + loaded)
            preLoadEvents.clear()
            initialLoadComplete = true
            remapped
        }
        if (pendingToSave.isNotEmpty() && clearGeneration.get() == genAtStart) {
            appendLineLocked(pendingToSave.joinToString("\n") { DiagnosticsLogic.encodeEventLine(it) })
        }
    }

    private fun appendLineLocked(content: String) {
        synchronized(fileLock) {
            runCatching {
                if (!diagnosticsDir.exists()) diagnosticsDir.mkdirs()
                if (eventsFile.exists() && eventsFile.length() >= MAX_FILE_BYTES) {
                    prevEventsFile.delete()
                    eventsFile.renameTo(prevEventsFile)
                }
                eventsFile.appendText("$content\n")
            }
        }
    }

    companion object {
        private const val MAX_FILE_BYTES = 1_500_000L
    }
}
