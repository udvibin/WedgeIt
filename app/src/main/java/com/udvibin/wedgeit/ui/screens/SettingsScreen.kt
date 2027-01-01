package com.udvibin.wedgeit.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.draw.clip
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

    fun checkPerm(p: String) = ContextCompat.checkSelfPermission(context, p) == PackageManager.PERMISSION_GRANTED

    var locationGranted by remember { mutableStateOf(checkPerm(Manifest.permission.ACCESS_COARSE_LOCATION)) }
    var calendarGranted by remember { mutableStateOf(checkPerm(Manifest.permission.READ_CALENDAR)) }

    var letterboxdText by remember(settings.letterboxdUsername) { mutableStateOf(settings.letterboxdUsername) }
    var tmdbText by remember(settings.tmdbApiKey) { mutableStateOf(settings.tmdbApiKey) }
    var omdbText by remember(settings.omdbApiKey) { mutableStateOf(settings.omdbApiKey) }
    var topicsText by remember(settings.briefTopicsCsv) { mutableStateOf(settings.briefTopicsCsv) }
    var mutesText by remember(settings.muteKeywordsCsv) { mutableStateOf(settings.muteKeywordsCsv) }

    var cityQuery by remember { mutableStateOf(settings.manualCityName) }
    var cityResults by remember { mutableStateOf<List<CityOption>>(emptyList()) }
    var showCitySearch by remember { mutableStateOf(false) }
    var showOmdb by remember { mutableStateOf(settings.omdbApiKey.isNotBlank()) }
    var showAdvanced by remember { mutableStateOf(false) }
    var statusMsg by remember { mutableStateOf<String?>(null) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                locationGranted = checkPerm(Manifest.permission.ACCESS_COARSE_LOCATION)
                calendarGranted = checkPerm(Manifest.permission.READ_CALENDAR)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val locLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        locationGranted = granted
        if (granted) scope.launch { container.refreshAll(force = true) }
    }

    val calLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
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

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = palette.accent,
        unfocusedBorderColor = palette.border,
        focusedTextColor = palette.textPrimary,
        unfocusedTextColor = palette.textPrimary
    )

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Movies & Letterboxd — Guided Setup
        item {
            SettingsCard(title = "Movies & Letterboxd") {
                // Letterboxd section
                SectionHeaderWithPill(
                    title = "Letterboxd Watchlist",
                    status = if (settings.letterboxdUsername.isNotBlank()) "Connected" else "Optional",
                    active = settings.letterboxdUsername.isNotBlank()
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "1. Open Letterboxd → Profile to copy your username.\n2. Keep your Watchlist public (or import CSV in Hub).",
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp, lineHeight = 15.sp),
                    color = palette.textSecondary
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = letterboxdText,
                    onValueChange = { letterboxdText = it },
                    label = { Text("Letterboxd username") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors
                )
                Spacer(Modifier.height(8.dp))
                SmallOutlineLink("Open Letterboxd ↗") { openUrl(context, "https://letterboxd.com/") }

                Spacer(Modifier.height(16.dp))

                // Local screenings (TMDB) section
                SectionHeaderWithPill(
                    title = "Local Screenings (In Theatres)",
                    status = if (settings.tmdbApiKey.isNotBlank()) "Live" else "Curated",
                    active = settings.tmdbApiKey.isNotBlank()
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "1. Tap below → sign in free → Settings → API → copy Read Access Token (~2 min).\n2. Fetches Hindi & English movies in India and marks Watchlist matches with ★.",
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp, lineHeight = 15.sp),
                    color = palette.textSecondary
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TicketingApp.entries.forEach { t ->
                        val sel = settings.ticketingApp == t
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (sel) palette.accent else palette.pillBg)
                                .clickable {
                                    scope.launch { container.store.saveSettings(settings.copy(ticketingApp = t)) }
                                }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(t.label, style = MaterialTheme.typography.labelMedium, color = if (sel) palette.onAccent else palette.textPrimary)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = tmdbText,
                    onValueChange = { tmdbText = it },
                    label = { Text("Free TMDB API Key or Read Token") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors
                )
                Spacer(Modifier.height(8.dp))
                SmallOutlineLink("Get Free TMDB Key ↗") { openUrl(context, "https://www.themoviedb.org/settings/api") }

                Spacer(Modifier.height(14.dp))

                // Optional OMDb IMDb toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 40.dp)
                        .clickable { showOmdb = !showOmdb },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (showOmdb) "Hide optional IMDb ratings (OMDb)" else "Optional: Live IMDb ratings (OMDb)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                        modifier = Modifier.weight(1f)
                    )
                    Text(if (showOmdb) "–" else "+", color = palette.textSecondary, fontSize = 18.sp)
                }
                AnimatedVisibility(visible = showOmdb) {
                    Column(modifier = Modifier.padding(top = 6.dp)) {
                        Text(
                            text = "Curated films already show IMDb scores. Paste a free OMDb key for live scores on any watchlist film.",
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp, lineHeight = 15.sp),
                            color = palette.textSecondary
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = omdbText,
                            onValueChange = { omdbText = it },
                            label = { Text("Free OMDb API Key") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors
                        )
                        Spacer(Modifier.height(8.dp))
                        SmallOutlineLink("Get Free OMDb Key ↗") { openUrl(context, "https://www.omdbapi.com/apikey.aspx") }
                    }
                }

                Spacer(Modifier.height(14.dp))
                PrimaryButton("Save & Sync Movies") {
                    scope.launch {
                        container.store.saveSettings(
                            settings.copy(
                                letterboxdUsername = letterboxdText.trim(),
                                tmdbApiKey = tmdbText.trim(),
                                omdbApiKey = omdbText.trim()
                            )
                        )
                        container.refreshAll(force = true)
                        statusMsg = "Movies synced & widgets updated"
                    }
                }
                if (statusMsg != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(statusMsg!!, style = MaterialTheme.typography.labelMedium, color = palette.surf)
                }
            }
        }

        // 2. Location, Calendar & AQI
        item {
            SettingsCard(title = "Location, Calendar & AQI") {
                PermissionRow(
                    label = "Location",
                    detail = if (locationGranted) "Granted · live weather, AQI & sunrise" else "Tap Allow for automatic city weather",
                    granted = locationGranted,
                    onClick = {
                        if (!locationGranted) locLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                        else openAppSettings(context)
                    }
                )
                Spacer(Modifier.height(4.dp))
                PermissionRow(
                    label = "Calendar (optional)",
                    detail = if (calendarGranted) "Granted · shows next event" else "Show your next event in the ambient bar",
                    granted = calendarGranted,
                    onClick = {
                        if (!calendarGranted) calLauncher.launch(Manifest.permission.READ_CALENDAR)
                        else openAppSettings(context)
                    }
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AqiScale.entries.forEach { s ->
                        val sel = settings.aqiScale == s
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (sel) palette.surf else palette.pillBg)
                                .clickable {
                                    scope.launch {
                                        container.store.saveSettings(settings.copy(aqiScale = s))
                                        WidgetUpdater.updateAll(context)
                                    }
                                }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(s.label, style = MaterialTheme.typography.labelMedium, color = if (sel) palette.onAccent else palette.textPrimary)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 40.dp)
                        .clickable { showCitySearch = !showCitySearch },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Fallback city: ${settings.manualCityName}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = if (showCitySearch) "Done" else "Change",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.surf
                    )
                }
                AnimatedVisibility(visible = showCitySearch) {
                    Column(modifier = Modifier.padding(top = 6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = cityQuery,
                                onValueChange = { cityQuery = it },
                                label = { Text("Search city") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                colors = fieldColors
                            )
                            Spacer(Modifier.width(8.dp))
                            ActionChip("Find") {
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
                                            showCitySearch = false
                                            container.refreshAll(force = true)
                                        }
                                    }
                                    .padding(vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        // 3. Daily Brief
        item {
            SettingsCard(title = "Daily Brief") {
                OutlinedTextField(
                    value = topicsText,
                    onValueChange = { topicsText = it },
                    label = { Text("Topics (comma-separated)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors
                )
                Spacer(Modifier.height(10.dp))
                PrimaryButton("Save Topics") {
                    scope.launch {
                        container.store.saveSettings(settings.copy(briefTopicsCsv = topicsText.trim()))
                        container.refreshAll(force = true)
                        statusMsg = "Brief topics updated"
                    }
                }
            }
        }

        // 4. Collapsed Advanced Accordion
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = palette.card,
                border = BorderStroke(0.75.dp, palette.border)
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 38.dp)
                            .clickable { showAdvanced = !showAdvanced },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ADVANCED",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 10.sp,
                                letterSpacing = 1.4.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = palette.accent,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = if (showAdvanced) "Hide" else "Show",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textSecondary
                        )
                    }
                    AnimatedVisibility(visible = showAdvanced) {
                        Column(modifier = Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = mutesText,
                                onValueChange = { mutesText = it },
                                label = { Text("Mute keywords") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                colors = fieldColors
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Circadian auto-switch", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                                    Text("Brief → Tasks → Tonight → Night", style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.5.sp), color = palette.textSecondary)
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
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(15, 30, 60, 0).forEach { mins ->
                                    val sel = settings.refreshIntervalMinutes == mins
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(if (sel) palette.surf else palette.pillBg)
                                            .clickable {
                                                scope.launch {
                                                    container.store.saveSettings(settings.copy(refreshIntervalMinutes = mins))
                                                    SyncWorker.schedule(context, mins)
                                                }
                                            }
                                            .padding(horizontal = 12.dp, vertical = 7.dp)
                                    ) {
                                        Text(if (mins == 0) "Manual" else "${mins}m", style = MaterialTheme.typography.labelMedium, color = if (sel) palette.onAccent else palette.textPrimary)
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ActionChip("Save Mutes") {
                                    scope.launch {
                                        container.store.saveSettings(settings.copy(muteKeywordsCsv = mutesText.trim()))
                                        container.refreshAll(force = true)
                                    }
                                }
                                ActionChip("Export Backup") { backupExportLauncher.launch("wedgeit-backup.json") }
                                ActionChip("Diagnostics") { onOpenDiagnostics() }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Zero Accessibility permissions — safe for banking & UPI.",
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.5.sp),
                color = palette.textSecondary,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SectionHeaderWithPill(title: String, status: String, active: Boolean) {
    val palette = LocalTidalPalette.current
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = palette.textPrimary,
            modifier = Modifier.weight(1f)
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(if (active) palette.surf else palette.pillBg)
                .padding(horizontal = 10.dp, vertical = 3.dp)
        ) {
            Text(
                text = status,
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                color = if (active) palette.onAccent else palette.textSecondary
            )
        }
    }
}

@Composable
private fun SmallOutlineLink(label: String, onClick: () -> Unit) {
    val palette = LocalTidalPalette.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(palette.pillBg)
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 7.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = palette.surf)
    }
}

@Composable
private fun PrimaryButton(label: String, onClick: () -> Unit) {
    val palette = LocalTidalPalette.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(palette.accent)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = palette.onAccent
        )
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
            .heightIn(min = 48.dp)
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
                .clip(RoundedCornerShape(999.dp))
                .background(if (granted) palette.surf else palette.accent)
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(if (granted) "OK" else "Allow", style = MaterialTheme.typography.labelMedium, color = palette.onAccent)
        }
    }
}

private fun openUrl(context: Context, url: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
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
