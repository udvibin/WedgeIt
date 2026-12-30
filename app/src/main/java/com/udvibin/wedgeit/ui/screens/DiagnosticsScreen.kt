package com.udvibin.wedgeit.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.udvibin.wedgeit.diagnostics.DiagnosticCategory
import com.udvibin.wedgeit.diagnostics.DiagnosticEvent
import com.udvibin.wedgeit.diagnostics.DiagnosticLevel
import com.udvibin.wedgeit.diagnostics.DiagnosticsLogic
import com.udvibin.wedgeit.diagnostics.DiagnosticsRecorder
import com.udvibin.wedgeit.ui.theme.LocalTidalPalette
import com.udvibin.wedgeit.ui.theme.tabular
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class DiagFilter(val label: String) {
    ALL("All"),
    NETWORK("Network"),
    FEEDS("Feeds"),
    LOCATION("Location"),
    ERRORS("Errors");

    fun matches(ev: DiagnosticEvent): Boolean = when (this) {
        ALL -> true
        NETWORK -> ev.category == DiagnosticCategory.NETWORK
        FEEDS -> ev.category in setOf(DiagnosticCategory.WEATHER, DiagnosticCategory.AQI, DiagnosticCategory.NEWS, DiagnosticCategory.RADAR, DiagnosticCategory.MOVIES)
        LOCATION -> ev.category == DiagnosticCategory.LOCATION
        ERRORS -> ev.level != DiagnosticLevel.INFO || ev.category == DiagnosticCategory.CRASH
    }
}

@Composable
fun DiagnosticsScreen(
    recorder: DiagnosticsRecorder,
    visualMood: String,
    onBack: () -> Unit
) {
    val palette = LocalTidalPalette.current
    val context = LocalContext.current
    val events by recorder.events.collectAsStateWithLifecycle()
    val live by recorder.liveMetrics.collectAsStateWithLifecycle()
    var snapshot by remember(recorder) { mutableStateOf(recorder.captureDeviceSnapshot()) }
    var filter by remember { mutableStateOf(DiagFilter.ALL) }
    var copied by remember { mutableStateOf(false) }
    var showClear by remember { mutableStateOf(false) }

    LaunchedEffect(recorder) {
        while (true) {
            delay(3000L)
            snapshot = recorder.captureDeviceSnapshot()
        }
    }
    LaunchedEffect(copied) {
        if (copied) {
            delay(2000L)
            copied = false
        }
    }

    val anomalies = remember(events) { DiagnosticsLogic.countAnomalies(events) }
    val filtered = remember(events, filter) { events.filter(filter::matches) }
    val timeFmt = remember { SimpleDateFormat("HH:mm:ss.SSS", Locale.US) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .background(palette.pillBg, RoundedCornerShape(999.dp))
                    .clickable(onClick = onBack)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text("‹ Back", style = MaterialTheme.typography.labelMedium, color = palette.skyTextPrimary)
            }
            Spacer(Modifier.weight(1f))
            Text("Diagnostics", style = MaterialTheme.typography.headlineSmall, color = palette.skyTextPrimary)
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 2-col telemetry grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetricTile("EVENTS", "${events.size}", "retained local", Modifier.weight(1f))
                        MetricTile("HEAP", "${snapshot.heapUsedMb}/${snapshot.heapMaxMb} MB", "FPS ${live.fps} · ${live.jankFrameCount} jank", Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetricTile("BATTERY", "${snapshot.batteryPct}%", if (snapshot.isPowerSave) "Power save" else if (snapshot.isCharging) "Charging" else "Normal", Modifier.weight(1f))
                        MetricTile("ANOMALIES", "C:${anomalies["crashes"] ?: 0} N:${anomalies["networkErrors"] ?: 0}", "P:${anomalies["parseErrors"] ?: 0} LocFB:${anomalies["locationFallbacks"] ?: 0}", Modifier.weight(1f))
                    }
                }
            }

            // Device snapshot
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = palette.card,
                    border = BorderStroke(1.dp, palette.border)
                ) {
                    Text(
                        text = "${snapshot.model} · Android ${snapshot.androidVersion} (SDK ${snapshot.sdkInt}) · v${snapshot.appVersion}\nLocation=${snapshot.locationPermissionGranted} · Notifications=${snapshot.notificationPermissionGranted} · Mood=$visualMood",
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp, fontWeight = FontWeight.Normal),
                        color = palette.textSecondary,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // Action strip
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ActionChip(if (copied) "Copied JSON" else "Copy JSON") {
                        val json = recorder.buildExportJson(visualMood)
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("WedgeIt Diagnostics", json))
                        copied = true
                    }
                    ActionChip("Share") {
                        val json = recorder.buildExportJson(visualMood)
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "WedgeIt Diagnostics")
                            putExtra(Intent.EXTRA_TEXT, json)
                        }
                        context.startActivity(Intent.createChooser(send, "Share Diagnostics").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                    ActionChip("Clear") { showClear = true }
                }
            }

            // Filter chips
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DiagFilter.entries.forEach { f ->
                        val sel = f == filter
                        Box(
                            modifier = Modifier
                                .background(if (sel) palette.accent else palette.pillBg, RoundedCornerShape(999.dp))
                                .clickable { filter = f }
                                .padding(horizontal = 11.dp, vertical = 5.dp)
                        ) {
                            Text(f.label, style = MaterialTheme.typography.labelMedium, color = if (sel) palette.onAccent else palette.textPrimary)
                        }
                    }
                }
            }

            items(filtered, key = { it.id }) { ev ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.card,
                    border = BorderStroke(1.dp, palette.border)
                ) {
                    Column(modifier = Modifier.padding(11.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${ev.category.name} · ${ev.event}",
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                                color = if (ev.level == DiagnosticLevel.INFO) palette.surf else palette.danger,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = timeFmt.format(Date(ev.timestampEpochMs)),
                                style = MaterialTheme.typography.labelMedium.tabular().copy(fontSize = 10.sp),
                                color = palette.textSecondary
                            )
                        }
                        if (ev.detail.isNotBlank()) {
                            Text(
                                text = ev.detail,
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp),
                                color = palette.textSecondary,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }

    if (showClear) {
        AlertDialog(
            onDismissRequest = { showClear = false },
            title = { Text("Clear diagnostics?") },
            text = { Text("This deletes the local rotating diagnostic logs on this device.") },
            confirmButton = {
                TextButton(onClick = { recorder.clearAll(); showClear = false }) {
                    Text("Clear", color = palette.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClear = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun MetricTile(label: String, value: String, detail: String, modifier: Modifier = Modifier) {
    val palette = LocalTidalPalette.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = palette.card,
        border = BorderStroke(1.dp, palette.border)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium.copy(fontSize = 9.5.sp, letterSpacing = 0.8.sp), color = palette.textSecondary)
            Text(value, style = MaterialTheme.typography.titleMedium.tabular(), color = palette.textPrimary)
            Text(detail, style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp, fontWeight = FontWeight.Normal), color = palette.textSecondary, maxLines = 1)
        }
    }
}
