package com.udvibin.wedgeit

import com.udvibin.wedgeit.diagnostics.DeviceSnapshotDto
import com.udvibin.wedgeit.diagnostics.DiagnosticCategory
import com.udvibin.wedgeit.diagnostics.DiagnosticEvent
import com.udvibin.wedgeit.diagnostics.DiagnosticLevel
import com.udvibin.wedgeit.diagnostics.DiagnosticsExportBundle
import com.udvibin.wedgeit.diagnostics.DiagnosticsLogic
import com.udvibin.wedgeit.diagnostics.FrameStatsCalculator
import com.udvibin.wedgeit.diagnostics.LivePerfMetricsDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DiagnosticsLogicTest {

    @Test
    fun jsonlRoundTripAndSkipsMalformedLines() {
        val ev = DiagnosticEvent(1L, 1000L, 500L, DiagnosticCategory.WEATHER, DiagnosticLevel.INFO, "weather_ok", "28C")
        val line = DiagnosticsLogic.encodeEventLine(ev)
        assertEquals(ev, DiagnosticsLogic.decodeEventLine(line))
        assertNull(DiagnosticsLogic.decodeEventLine(""))
        assertNull(DiagnosticsLogic.decodeEventLine("{broken json"))

        val decoded = DiagnosticsLogic.decodeEventLines(sequenceOf(line, "bad", "", line))
        assertEquals(2, decoded.size)
    }

    @Test
    fun trimsEventsAndCountsAnomalies() {
        val events = (1L..10L).map { id ->
            DiagnosticEvent(
                id = id,
                timestampEpochMs = id * 100L,
                uptimeMs = id,
                category = if (id == 3L) DiagnosticCategory.CRASH else DiagnosticCategory.NETWORK,
                level = if (id in listOf(3L, 5L)) DiagnosticLevel.WARN else DiagnosticLevel.INFO,
                event = if (id == 7L) "weather_parse_error" else "http_ok",
                detail = ""
            )
        }
        val trimmed = DiagnosticsLogic.trimEvents(events, maxEvents = 3)
        assertEquals(listOf(10L, 9L, 8L), trimmed.map { it.id })

        val anomalies = DiagnosticsLogic.countAnomalies(events)
        assertEquals(1, anomalies["crashes"])
        assertEquals(1, anomalies["networkErrors"])
        assertEquals(1, anomalies["parseErrors"])
    }

    @Test
    fun formatsCrashAndTruncatesLongTraces() {
        val detail = DiagnosticsLogic.formatCrashDetail("main", RuntimeException("Boom"))
        assertTrue(detail.contains("thread=main"))
        assertTrue(detail.contains("Boom"))
        assertTrue(detail.length <= 8192)
    }

    @Test
    fun frameStatsCalculatorHandlesBadInputsAndResets() {
        val calc = FrameStatsCalculator(windowSize = 4, jankThresholdMs = 20f)
        calc.record(Float.NaN)
        calc.record(-5f)
        calc.record(0f)
        calc.record(16f)
        calc.record(24f)
        val snap = calc.snapshot()
        assertEquals(50, snap.fps)
        assertEquals(24f, snap.maxFrameMs, 0.01f)
        assertEquals(1, snap.jankFrameCount)
        calc.reset()
        assertEquals(0, calc.snapshot().fps)
    }

    @Test
    fun exportBundleRoundTrips() {
        val bundle = DiagnosticsExportBundle(
            exportedAtEpochMs = 1234L,
            visualMood = "SUMMER_DAY",
            device = DeviceSnapshotDto("Pixel", "15", 35, "1.0.0", 85, true, false, 20, 256, true, true),
            liveMetrics = LivePerfMetricsDto(60, 16.6f, 20f, 0),
            anomalies = mapOf("crashes" to 0),
            events = emptyList()
        )
        val encoded = DiagnosticsLogic.encodeExportBundle(bundle)
        assertEquals(bundle, DiagnosticsLogic.decodeExportBundle(encoded))
    }
}
