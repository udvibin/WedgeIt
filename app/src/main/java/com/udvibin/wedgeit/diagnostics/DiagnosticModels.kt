package com.udvibin.wedgeit.diagnostics

import kotlinx.serialization.Serializable

@Serializable
enum class DiagnosticCategory {
    LIFECYCLE,
    PERF,
    CRASH,
    SYSTEM,
    NETWORK,
    WEATHER,
    AQI,
    NEWS,
    RADAR,
    MOVIES,
    LOCATION,
    WIDGET
}

@Serializable
enum class DiagnosticLevel {
    INFO,
    WARN,
    ERROR
}

@Serializable
data class DiagnosticEvent(
    val id: Long,
    val timestampEpochMs: Long,
    val uptimeMs: Long,
    val category: DiagnosticCategory,
    val level: DiagnosticLevel,
    val event: String,
    val detail: String = ""
)

data class LivePerfMetrics(
    val fps: Int = 0,
    val avgFrameMs: Float = 0f,
    val maxFrameMs: Float = 0f,
    val jankFrameCount: Int = 0
)

data class DeviceSnapshot(
    val model: String,
    val androidVersion: String,
    val sdkInt: Int,
    val appVersion: String,
    val batteryPct: Int,
    val isCharging: Boolean,
    val isPowerSave: Boolean,
    val heapUsedMb: Int,
    val heapMaxMb: Int,
    val locationPermissionGranted: Boolean,
    val notificationPermissionGranted: Boolean
)

@Serializable
data class LivePerfMetricsDto(
    val fps: Int,
    val avgFrameMs: Float,
    val maxFrameMs: Float,
    val jankFrameCount: Int
)

@Serializable
data class DeviceSnapshotDto(
    val model: String,
    val androidVersion: String,
    val sdkInt: Int,
    val appVersion: String,
    val batteryPct: Int,
    val isCharging: Boolean,
    val isPowerSave: Boolean,
    val heapUsedMb: Int,
    val heapMaxMb: Int,
    val locationPermissionGranted: Boolean,
    val notificationPermissionGranted: Boolean
)

@Serializable
data class DiagnosticsExportBundle(
    val exportedAtEpochMs: Long,
    val visualMood: String,
    val device: DeviceSnapshotDto,
    val liveMetrics: LivePerfMetricsDto,
    val anomalies: Map<String, Int>,
    val events: List<DiagnosticEvent>
)

fun LivePerfMetrics.toDto(): LivePerfMetricsDto = LivePerfMetricsDto(
    fps = fps,
    avgFrameMs = avgFrameMs,
    maxFrameMs = maxFrameMs,
    jankFrameCount = jankFrameCount
)

fun DeviceSnapshot.toDto(): DeviceSnapshotDto = DeviceSnapshotDto(
    model = model,
    androidVersion = androidVersion,
    sdkInt = sdkInt,
    appVersion = appVersion,
    batteryPct = batteryPct,
    isCharging = isCharging,
    isPowerSave = isPowerSave,
    heapUsedMb = heapUsedMb,
    heapMaxMb = heapMaxMb,
    locationPermissionGranted = locationPermissionGranted,
    notificationPermissionGranted = notificationPermissionGranted
)
