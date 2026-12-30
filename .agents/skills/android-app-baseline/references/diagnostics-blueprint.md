# Diagnostics Module Blueprint

Distilled from **PaceBlock** (`DiagnosticsModels.kt`, `DiagnosticsLogic.kt`, `DiagnosticsRecorder.kt`, `DiagnosticsTab.kt`) and **Cadence** (`DiagnosticLogger.kt`).

Goal: **100% offline, crash-safe, bounded local telemetry** with 1-tap **Copy JSON / Share** so real-device bugs can be pasted straight into Antigravity Mobile with zero USB cable.

---

## 1. File Layout

```text
app/src/main/java/<pkg>/diagnostics/
├── DiagnosticModels.kt        # @Serializable models, LivePerfMetrics, DeviceSnapshot, bridge
├── DiagnosticsLogic.kt        # Pure-Kotlin JSONL codec, caps, crash formatting, FrameStatsCalculator
└── DiagnosticsRecorder.kt     # Rotating file writer, crash handler, snapshot builder, export JSON

app/src/main/java/<pkg>/ui/diagnostics/
└── DiagnosticsSection.kt      # Live telemetry cards, filter chips, Copy JSON / Share / Clear

app/src/test/java/<pkg>/diagnostics/
└── DiagnosticsLogicTest.kt    # Pure JVM tests (zero Android imports)
```

---

## 2. Core Design Requirements

### `DiagnosticModels.kt`
- `enum class DiagnosticCategory`: Include base categories (`LIFECYCLE`, `PERF`, `CRASH`, `SYSTEM`) plus domain-specific ones (e.g., `TIMER`, `AUDIO`, `SERVICE`, `SHADER`, `STORAGE`, `SMS`).
- `enum class DiagnosticLevel`: `INFO`, `WARN`, `ERROR`.
- `@Serializable data class DiagnosticEvent`: `id: Long`, `timestampEpochMs: Long`, `uptimeMs: Long` (`SystemClock.elapsedRealtime()`), `category`, `level`, `event: String`, `detail: String = ""`.
- `@Serializable data class SessionSummaryRecord` *(optional, for session/timer apps)*: start/end epoch ms, outcome, key counters, max tick drift, jank frame count, active theme.
- `data class DeviceSnapshot`: `model`, `androidVersion`, `sdkInt`, `appVersion`, `batteryPct`, `isCharging`, `isPowerSave`, `heapUsedMb`, `heapMaxMb`, plus app-specific capability/permission flags (e.g., `notificationPermissionGranted`, `usageAccessGranted`, `overlayGranted`, `agslSupported`).
- `@Serializable data class DiagnosticsExportBundle`: `exportedAtEpochMs`, `visualTheme`, `themeMode`, `device`, `liveMetrics`, `anomalies: Map<String, Int>`, `sessions`, `events`.

### `DiagnosticsLogic.kt` (Pure Kotlin — Zero `android.*` Imports)
- Constants: `MAX_EVENTS = 1000`, `MAX_SESSIONS = 200`, `MAX_FILE_BYTES = 1_500_000L`, `RETENTION_DAYS = 7L`, `JANK_THRESHOLD_MS = 20f`, `MAX_CRASH_DETAIL_CHARS = 8192`.
- Use `Json { ignoreUnknownKeys = true; encodeDefaults = true }` for JSONL lines and a `prettyPrint = true` instance for export bundles.
- `decodeEventLine(line)` / `decodeSessionLine(line)`: Skip blank or corrupted lines gracefully (return `null`).
- `trimEvents(events, max)` / `trimSessions(sessions, max)`: Keep the newest records sorted descending.
- `formatCrashDetail(threadName, throwable)`: Header + `stackTraceToString()`, truncated to `MAX_CRASH_DETAIL_CHARS`.
- `FrameStatsCalculator(windowSize = 60, jankThresholdMs = 20f)`: Sliding `FloatArray` ring buffer computing `fps`, `avgFrameMs`, `maxFrameMs`, `jankFrameCount` (ignore non-finite / `<= 0` deltas).

### `DiagnosticsRecorder.kt`
- Store files exclusively under `File(appContext.filesDir, "diagnostics")`:
  - `events.jsonl` (rotate to `events.prev.jsonl` when `>= MAX_FILE_BYTES`, or trim to `MAX_EVENTS` / 7-day retention).
  - `sessions.jsonl`
  - `latest_report.json`
- **Dedicated background writer:** Single-thread daemon executor or `CoroutineScope(SupervisorJob() + Dispatchers.IO)` guarded by `fileLock`.
- **Optional zero-overhead toggle (Cadence pattern):** If the app lets users toggle Diagnostic Mode OFF, check an inline `@Volatile var enabled: Boolean` before allocating strings or touching the writer thread:
  ```kotlin
  inline fun log(category: DiagnosticCategory, event: String, detail: () -> String) {
      if (!enabled) return
      record(category, event, detail())
  }
  ```
- **Crash handler:**
  - Guard installation with `AtomicBoolean.compareAndSet(false, true)`.
  - Guard re-entrancy with a second `AtomicBoolean`.
  - Write the `CRASH` event **synchronously** under `fileLock` inside `try/catch`.
  - Always invoke `previousHandler?.uncaughtException(thread, throwable)` in `finally` so crashes are never masked.
- **Clear safety:** Use an `AtomicInteger` `clearGeneration` so in-flight background writes started before `clearAll()` cannot repopulate deleted files.
- **Never block cold start:** Load persisted history asynchronously on `Dispatchers.IO`, buffering any early `preLoadEvents` and merging cleanly when load completes.
- **Permission & settings snapshot:** Include live permission checks and a compact summary of key user settings (no sensitive personal values, raw phone numbers, or SMS bodies).

### `DiagnosticsSection.kt` (Compose UI)
1. **2-column live telemetry grid:** FPS/jank, tick drift (or domain metric), battery % + charging/saver, heap used/max MB, event/run counts, anomaly counters.
2. **Compact device metadata card:** Model, Android version/SDK, app version, permission flags.
3. **Action strip:**
   - **Copy JSON** (`ClipboardManager` + brief `"Copied"` confirmation state).
   - **Share** (`Intent.ACTION_SEND` with `type = "text/plain"` via chooser).
   - **Clear** (opens confirmation `AlertDialog` before wiping).
4. **Filter chips:** `All`, domain categories, `Errors` (`WARN` / `ERROR`).
5. **Recent sessions** (top 5, if applicable) + chronological event list using tabular numerals (`fontFeatureSettings = "tnum"`).
6. **Mandatory `@Preview`s:** Light mode, Dark mode, Empty state, Populated/Errors state.

---

## 3. Required Unit Tests (`DiagnosticsLogicTest.kt`)
- Round-trip JSONL encode/decode for events and sessions.
- Malformed or blank JSONL lines return `null` without throwing.
- `trimEvents` and `trimSessions` retain the newest entries up to cap (and return empty list for `<= 0`).
- `formatCrashDetail` includes thread + exception + stack trace and respects `MAX_CRASH_DETAIL_CHARS`.
- `FrameStatsCalculator`: ignores `NaN`/negative/zero deltas, computes FPS/avg/max/jank accurately, resets cleanly.
- Full `DiagnosticsExportBundle` pretty JSON round-trip.
