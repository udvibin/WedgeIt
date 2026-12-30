package com.udvibin.wedgeit.diagnostics

import kotlinx.serialization.json.Json
import kotlin.math.roundToInt

/**
 * Pure-Kotlin diagnostics serialization, rotation trimming, crash formatting,
 * and sliding-window frame timing stats. Zero android.* imports.
 */
object DiagnosticsLogic {
    const val MAX_EVENTS: Int = 1000
    const val JANK_THRESHOLD_MS: Float = 20f
    private const val MAX_CRASH_DETAIL_CHARS: Int = 8192

    private val lineJson = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val prettyJson = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    fun encodeEventLine(event: DiagnosticEvent): String =
        lineJson.encodeToString(DiagnosticEvent.serializer(), event)

    fun decodeEventLine(line: String): DiagnosticEvent? {
        if (line.isBlank()) return null
        return try {
            lineJson.decodeFromString(DiagnosticEvent.serializer(), line)
        } catch (_: Throwable) {
            null
        }
    }

    fun decodeEventLines(lines: Sequence<String>): List<DiagnosticEvent> =
        lines.mapNotNull(::decodeEventLine).toList()

    fun trimEvents(
        events: List<DiagnosticEvent>,
        maxEvents: Int = MAX_EVENTS
    ): List<DiagnosticEvent> {
        if (maxEvents <= 0) return emptyList()
        if (events.size <= maxEvents) return events
        return events
            .sortedWith(
                compareByDescending<DiagnosticEvent> { it.id }
                    .thenByDescending { it.timestampEpochMs }
            )
            .take(maxEvents)
    }

    fun formatCrashDetail(threadName: String, throwable: Throwable): String {
        val header = "thread=$threadName | ${throwable.javaClass.name}: ${throwable.message.orEmpty()}"
        val combined = "$header\n${throwable.stackTraceToString()}"
        return if (combined.length > MAX_CRASH_DETAIL_CHARS) {
            combined.take(MAX_CRASH_DETAIL_CHARS)
        } else {
            combined
        }
    }

    fun encodeExportBundle(bundle: DiagnosticsExportBundle): String =
        prettyJson.encodeToString(DiagnosticsExportBundle.serializer(), bundle)

    fun decodeExportBundle(raw: String): DiagnosticsExportBundle =
        prettyJson.decodeFromString(DiagnosticsExportBundle.serializer(), raw)

    fun countAnomalies(events: List<DiagnosticEvent>): Map<String, Int> {
        var crashes = 0
        var netErrors = 0
        var parseErrors = 0
        var locationFallbacks = 0
        for (ev in events) {
            when {
                ev.category == DiagnosticCategory.CRASH -> crashes++
                ev.category == DiagnosticCategory.NETWORK && ev.level != DiagnosticLevel.INFO -> netErrors++
                ev.event.contains("parse_error", ignoreCase = true) -> parseErrors++
                ev.event.contains("location_fallback", ignoreCase = true) -> locationFallbacks++
            }
        }
        return mapOf(
            "crashes" to crashes,
            "networkErrors" to netErrors,
            "parseErrors" to parseErrors,
            "locationFallbacks" to locationFallbacks
        )
    }
}

class FrameStatsCalculator(
    private val windowSize: Int = 60,
    private val jankThresholdMs: Float = DiagnosticsLogic.JANK_THRESHOLD_MS
) {
    private val window = FloatArray(windowSize.coerceAtLeast(1))
    private var cursor = 0
    private var count = 0
    private var maxFrameMs = 0f
    private var jankFrameCount = 0

    fun record(frameDeltaMs: Float) {
        if (!frameDeltaMs.isFinite() || frameDeltaMs <= 0f) return
        window[cursor] = frameDeltaMs
        cursor = (cursor + 1) % window.size
        if (count < window.size) count++
        if (frameDeltaMs > maxFrameMs) maxFrameMs = frameDeltaMs
        if (frameDeltaMs > jankThresholdMs) jankFrameCount++
    }

    fun snapshot(): LivePerfMetrics {
        if (count == 0) return LivePerfMetrics()
        var sum = 0f
        for (i in 0 until count) sum += window[i]
        val avg = sum / count
        val fps = if (avg > 0f) (1000f / avg).roundToInt().coerceIn(0, 240) else 0
        return LivePerfMetrics(
            fps = fps,
            avgFrameMs = avg,
            maxFrameMs = maxFrameMs,
            jankFrameCount = jankFrameCount
        )
    }

    fun reset() {
        window.fill(0f)
        cursor = 0
        count = 0
        maxFrameMs = 0f
        jankFrameCount = 0
    }
}
