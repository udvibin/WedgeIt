package com.udvibin.wedgeit.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.udvibin.wedgeit.WedgeItContainer
import com.udvibin.wedgeit.data.SyncWorker
import com.udvibin.wedgeit.domain.AqiScale
import com.udvibin.wedgeit.domain.CityOption
import com.udvibin.wedgeit.domain.TicketingApp
import com.udvibin.wedgeit.domain.TidalMood
import com.udvibin.wedgeit.domain.WedgeItUiState
import com.udvibin.wedgeit.ui.theme.LocalTidalPalette
import com.udvibin.wedgeit.widget.WidgetUpdater
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    state: WedgeItUiState,
    container: WedgeItContainer,
    onOpenDiagnostics: () -> Unit
) {
    val palette = LocalTidalPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings = state.settings
    val lifecycleOwner = LocalLifecycleOwner.current

    fun checkLocation() = ContextCompat.checkSelfPermission(
        context, Manifest.permission.ACCESS_COARSE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED

    fun checkCalendar() = ContextCompat.checkSelfPermission(
        context, Manifest.permission.READ_CALENDAR
    ) == PackageManager.PERMISSION_GRANTED

    fun checkNotif() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    } else true

    var locationGranted by remember { mutableStateOf(checkLocation()) }
    var calendarGranted by remember { mutableStateOf(checkCalendar()) }
    var notifGranted by remember { mutableStateOf(checkNotif()) }
    var cityQuery by remember { mutableStateOf(settings.manualCityName) }
    var cityResults by remember { mutableStateOf<List<CityOption>>(emptyList()) }
    var topicsText by remember(settings.briefTopicsCsv) { mutableStateOf(settings.briefTopicsCsv) }
    var mutesText by remember(settings.muteKeywordsCsv) { mutableStateOf(settings.muteKeywordsCsv) }
    var letterboxdText by remember(settings.letterboxdUsername) { mutableStateOf(settings.letterboxdUsername) }
    var tmdbText by remember(settings.tmdbApiKey) { mutableStateOf(settings.tmdbApiKey) }
    var omdbText by remember(settings.omdbApiKey) { mutableStateOf(settings.omdbApiKey) }
    var statusMsg by remember { mutableStateOf<String?>(null) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                locationGranted = checkLocation()
                calendarGranted = checkCalendar()
                notifGranted = checkNotif()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val locPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        locationGranted = granted
        if (granted) scope.launch { container.refreshAll(force = true) }
    }

    val calendarPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        calendarGranted = granted
        if (granted) scope.launch { container.refreshAll(force = true) }
    }

    val backupExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = container.store.exportBackupJson()
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
                    statusMsg = "Backup saved"
                }
            }
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Permission Health
        item {
            SettingsCard(title = "Permissions (Banking-Safe)") {
                PermissionRow(
                    label = "Coarse Location",
                    detail = if (locationGranted) "Granted · city weather & movies" else "Missing · using manual city fallback",
                    granted = locationGranted,
                    onClick = {
                        if (!locationGranted) {
                            locPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                        } else {
                            openAppSettings(context)
                        }
                    }
                )
                Spacer(Modifier.height(6.dp))
                PermissionRow(
                    label = "Calendar (optional)",
                    detail = if (calendarGranted) "Granted · shows next event on One-Pager" else "Optional · shows upcoming event instead of sunset",
                    granted = calendarGranted,
                    onClick = {
                        if (!calendarGranted) {
                            calendarPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)
                        } else {
                            openAppSettings(context)
                        }
                    }
                )
                Spacer(Modifier.height(6.dp))
                PermissionRow(
                    label = "Notifications (optional)",
                    detail = if (notifGranted) "Granted" else "Not granted — widgets still work fully",
                    granted = notifGranted,
                    onClick = { openAppSettings(context) }
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Accessibility: NOT used (safe for banking & UPI).",
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.5.sp),
                    color = palette.surf
                )
            }
        }

        // 2. Tidal Wave Appearance
        item {
            SettingsCard(title = "Tidal Wave Mood") {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val moodChips = listOf(
                        TidalMood.AUTO to "Auto",
                        TidalMood.SUMMER_DAY to "Noon",
                        TidalMood.GOLDEN_HOUR to "Sunset",
                        TidalMood.MIDNIGHT_TIDE to "Midnight"
                    )
                    moodChips.forEach { (m, shortLabel) ->
                        val sel = settings.tidalMood == m
                        Box(
                            modifier = Modifier
                                .background(if (sel) palette.accent else palette.pillBg, RoundedCornerShape(999.dp))
                                .clickable {
                                    scope.launch {
                                        container.store.saveSettings(settings.copy(tidalMood = m))
                                        WidgetUpdater.updateAll(context)
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(shortLabel, style = MaterialTheme.typography.labelMedium, color = if (sel) palette.onAccent else palette.textPrimary)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Circadian auto-switch", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                        Text("Brief → Tasks → Tonight → Night Tide", style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.5.sp), color = palette.textSecondary)
                    }
                    Switch(
                        checked = settings.circadianAutoSwitch,
                        onCheckedChange = { v ->
                            scope.launch {
                                container.store.saveSettings(settings.copy(circadianAutoSwitch = v))
                                WidgetUpdater.updateAll(context)
                            }
                        }
                    )
                }
            }
        }

        // 3. Location & AQI Scale
        item {
            SettingsCard(title = "Location & AQI") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Use coarse GPS when available", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary, modifier = Modifier.weight(1f))
                    Switch(
                        checked = settings.useGpsLocation,
                        onCheckedChange = { v ->
                            scope.launch { container.store.saveSettings(settings.copy(useGpsLocation = v)) }
                        }
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = cityQuery,
                        onValueChange = { cityQuery = it },
                        label = { Text("Fallback city") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.accent,
                            unfocusedBorderColor = palette.border,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary
                        )
                    )
                    Spacer(Modifier.width(8.dp))
                    ActionChip("Search") {
                        scope.launch { cityResults = container.syncRepository.searchCities(cityQuery) }
                    }
                }
                cityResults.forEach { c ->
                    Text(
                        text = "→ ${c.displayLabel} (${c.country})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.surf,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                scope.launch {
                                    container.store.saveSettings(
                                        settings.copy(
                                            manualCityName = c.name,
                                            manualLatitude = c.latitude,
                                            manualLongitude = c.longitude
                                        )
                                    )
                                    cityQuery = c.name
                                    cityResults = emptyList()
                                    container.refreshAll(force = true)
                                    statusMsg = "City set to ${c.name}"
                                }
                            }
                            .padding(vertical = 6.dp)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AqiScale.entries.forEach { s ->
                        val sel = settings.aqiScale == s
                        Box(
                            modifier = Modifier
                                .background(if (sel) palette.surf else palette.pillBg, RoundedCornerShape(999.dp))
                                .clickable {
                                    scope.launch {
                                        container.store.saveSettings(settings.copy(aqiScale = s))
                                        WidgetUpdater.updateAll(context)
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(s.label, style = MaterialTheme.typography.labelMedium, color = if (sel) palette.onAccent else palette.textPrimary)
                        }
                    }
                }
            }
        }

        // 4. Daily Brief, Movies & Letterboxd
        item {
            SettingsCard(title = "Brief, Movies & Letterboxd") {
                OutlinedTextField(
                    value = topicsText,
                    onValueChange = { topicsText = it },
                    label = { Text("Brief topics (comma-separated)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = palette.accent, unfocusedBorderColor = palette.border)
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = mutesText,
                    onValueChange = { mutesText = it },
                    label = { Text("Mute keywords") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = palette.accent, unfocusedBorderColor = palette.border)
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = letterboxdText,
                    onValueChange = { letterboxdText = it },
                    label = { Text("Letterboxd username (public watchlist)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = palette.accent, unfocusedBorderColor = palette.border)
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = tmdbText,
                    onValueChange = { tmdbText = it },
                    label = { Text("Optional TMDB API Key / Bearer Token") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = palette.accent, unfocusedBorderColor = palette.border)
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = omdbText,
                    onValueChange = { omdbText = it },
                    label = { Text("Optional OMDb API Key (live IMDb ratings)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = palette.accent, unfocusedBorderColor = palette.border)
                )
                Spacer(Modifier.height(10.dp))
                Text("Default ticketing app", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TicketingApp.entries.forEach { t ->
                        val sel = settings.ticketingApp == t
                        Box(
                            modifier = Modifier
                                .background(if (sel) palette.accent else palette.pillBg, RoundedCornerShape(999.dp))
                                .clickable {
                                    scope.launch { container.store.saveSettings(settings.copy(ticketingApp = t)) }
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(t.label, style = MaterialTheme.typography.labelMedium, color = if (sel) palette.onAccent else palette.textPrimary)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                ActionChip("Save & Refresh Feeds") {
                    scope.launch {
                        container.store.saveSettings(
                            settings.copy(
                                briefTopicsCsv = topicsText.trim(),
                                muteKeywordsCsv = mutesText.trim(),
                                letterboxdUsername = letterboxdText.trim(),
                                tmdbApiKey = tmdbText.trim(),
                                omdbApiKey = omdbText.trim()
                            )
                        )
                        container.refreshAll(force = true)
                        statusMsg = "Saved & synced"
                    }
                }
            }
        }

        // 5. Refresh Interval, Backup & Diagnostics
        item {
            SettingsCard(title = "Sync, Backup & Diagnostics") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(15, 30, 60, 0).forEach { mins ->
                        val sel = settings.refreshIntervalMinutes == mins
                        Box(
                            modifier = Modifier
                                .background(if (sel) palette.surf else palette.pillBg, RoundedCornerShape(999.dp))
                                .clickable {
                                    scope.launch {
                                        container.store.saveSettings(settings.copy(refreshIntervalMinutes = mins))
                                        SyncWorker.schedule(context, mins)
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(if (mins == 0) "Manual" else "${mins}m", style = MaterialTheme.typography.labelMedium, color = if (sel) palette.onAccent else palette.textPrimary)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ActionChip("Export Backup JSON") { backupExportLauncher.launch("wedgeit-backup.json") }
                    ActionChip("Open Diagnostics") { onOpenDiagnostics() }
                }
                if (statusMsg != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(statusMsg!!, style = MaterialTheme.typography.labelMedium, color = palette.surf)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
    val palette = LocalTidalPalette.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = palette.card,
        border = BorderStroke(0.75.dp, palette.border)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title.uppercase(java.util.Locale.US),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 10.sp,
                    letterSpacing = 1.4.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = palette.accent
            )
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun PermissionRow(label: String, detail: String, granted: Boolean, onClick: () -> Unit) {
    val palette = LocalTidalPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary, fontWeight = FontWeight.Medium)
            Text(detail, style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.5.sp), color = palette.textSecondary)
        }
        Box(
            modifier = Modifier
                .background(if (granted) palette.surf else palette.accent, RoundedCornerShape(999.dp))
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(if (granted) "OK" else "Grant", style = MaterialTheme.typography.labelMedium, color = palette.onAccent)
        }
    }
}

private fun openAppSettings(context: Context) {
    runCatching {
        context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
