package com.udvibin.wedgeit.ui

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.udvibin.wedgeit.WedgeItApp
import com.udvibin.wedgeit.domain.CelestialEngine
import com.udvibin.wedgeit.domain.MoonPhaseInfo
import com.udvibin.wedgeit.domain.WeatherAnimKind
import com.udvibin.wedgeit.domain.WidgetFont
import com.udvibin.wedgeit.domain.mapWeatherToAnimKind
import kotlin.math.cos
import kotlin.math.roundToInt
import com.udvibin.wedgeit.ui.components.TidalWaveBackground
import com.udvibin.wedgeit.ui.components.WedgeIcons
import com.udvibin.wedgeit.ui.screens.DiagnosticsScreen
import com.udvibin.wedgeit.ui.screens.HubScreen
import com.udvibin.wedgeit.ui.screens.SettingsScreen
import com.udvibin.wedgeit.ui.screens.WidgetsGalleryScreen
import com.udvibin.wedgeit.ui.theme.LocalTidalPalette
import com.udvibin.wedgeit.ui.theme.OutfitFamily
import com.udvibin.wedgeit.ui.theme.WedgeItTheme
import com.udvibin.wedgeit.widget.WidgetUpdater
import kotlinx.coroutines.launch

enum class RootTab(val label: String) {
    WIDGETS("Widgets"),
    HUB("Hub"),
    SETTINGS("Settings")
}

class MainActivity : ComponentActivity() {

    private var initialTabState = mutableStateOf(RootTab.WIDGETS)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val darkStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = darkStyle, navigationBarStyle = darkStyle)
        handleTabIntent(intent)
        val app = application as WedgeItApp

        setContent {
            val state by app.container.uiState.collectAsStateWithLifecycle()
            val scope = rememberCoroutineScope()
            var rootTab by initialTabState
            var showDiagnostics by remember { mutableStateOf(false) }

            // Interactive 24-hour Studio controls (null = Live real-time data)
            var scrubHour by remember { mutableStateOf<Float?>(null) }
            var previewWeather by remember { mutableStateOf<WeatherAnimKind?>(null) }
            var isTimelapsePlaying by remember { mutableStateOf(false) }
            var previewMoonPhase by remember { mutableStateOf<Double?>(null) }

            // 10-second full 24-hour timelapse preview loop (60/120 Hz!)
            LaunchedEffect(isTimelapsePlaying) {
                if (!isTimelapsePlaying) return@LaunchedEffect
                if (scrubHour == null) scrubHour = 5.0f
                var lastNanos = withFrameNanos { it }
                while (isTimelapsePlaying) {
                    withFrameNanos { nowNanos ->
                        val dtSec = ((nowNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.25f)
                        lastNanos = nowNanos
                        val cur = scrubHour ?: 5.0f
                        scrubHour = (cur + dtSec * (24f / 10f)) % 24f
                    }
                }
            }

            LaunchedEffect(Unit) {
                val cur = app.container.store.getCurrent().cache
                if (cur.weather == null || cur.aqi == null || cur.briefItems.isEmpty()) {
                    app.container.refreshAll(force = true)
                }
            }

            val effectiveMoon = remember(state.moon, previewMoonPhase) {
                val forced = previewMoonPhase
                if (forced == null) state.moon
                else {
                    val illum = (((1.0 - cos(2.0 * Math.PI * forced)) / 2.0) * 100.0).roundToInt().coerceIn(0, 100)
                    val pName = when {
                        forced < 0.08 || forced > 0.92 -> "New Moon"
                        forced in 0.42..0.58 -> "Full Moon"
                        forced < 0.5 -> "Waxing Quarter"
                        else -> "Waning Quarter"
                    }
                    MoonPhaseInfo(
                        phaseFraction = forced,
                        illuminationPct = illum,
                        phaseName = pName,
                        ageDays = forced * 29.53,
                        isWaxing = forced <= 0.5,
                        daysToFullMoon = if (forced in 0.45..0.55) 0 else 7,
                        daysToNewMoon = if (forced < 0.05 || forced > 0.95) 0 else 15
                    )
                }
            }

            val nowMs = remember(state.cache.weather?.fetchedAtEpochMs) { System.currentTimeMillis() }
            val aqiVal = state.cache.aqi?.valueFor(state.settings.aqiScale)
            val weatherCodeForAnim = when (previewWeather) {
                WeatherAnimKind.CLEAR_DAY, WeatherAnimKind.CLEAR_NIGHT -> 0
                WeatherAnimKind.PARTLY_CLOUDY -> 2
                WeatherAnimKind.OVERCAST -> 3
                WeatherAnimKind.RAIN -> 61
                WeatherAnimKind.HAZE_FOG -> 45
                null -> state.cache.weather?.weatherCode ?: 0
            }
            val celestial = remember(
                nowMs,
                state.cache.weather?.sunriseEpochMs,
                state.cache.weather?.sunsetEpochMs,
                effectiveMoon.phaseFraction,
                aqiVal,
                weatherCodeForAnim,
                scrubHour,
                state.settings.tidalMood
            ) {
                CelestialEngine.compute(
                    epochMs = nowMs,
                    sunriseEpochMs = state.cache.weather?.sunriseEpochMs,
                    sunsetEpochMs = state.cache.weather?.sunsetEpochMs,
                    moon = effectiveMoon,
                    aqiValue = aqiVal,
                    weatherCode = weatherCodeForAnim,
                    forcedHourFloat = scrubHour,
                    forcedMood = com.udvibin.wedgeit.domain.TidalMood.AUTO
                )
            }
            val activeWeatherKind = previewWeather ?: run {
                val w = state.cache.weather
                if (w != null) mapWeatherToAnimKind(w.weatherCode, celestial.isDaylight, aqiVal)
                else if (celestial.isDaylight) WeatherAnimKind.CLEAR_DAY else WeatherAnimKind.CLEAR_NIGHT
            }

            WedgeItTheme(mood = celestial.waveAvdTier, widgetFont = state.settings.widgetFont) {
                val palette = LocalTidalPalette.current

                Box(modifier = Modifier.fillMaxSize()) {
                    // Full-screen continuous 24-hour natural celestial ocean + single-hue drifting specks
                    TidalWaveBackground(
                        celestial = celestial,
                        weatherKind = activeWeatherKind,
                        modifier = Modifier.fillMaxSize()
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .safeDrawingPadding()
                    ) {
                        when {
                            showDiagnostics -> {
                                DiagnosticsScreen(
                                    recorder = app.container.diagnostics,
                                    visualMood = celestial.phaseLabel,
                                    onBack = { showDiagnostics = false }
                                )
                            }
                            rootTab == RootTab.SETTINGS -> {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 20.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(Color(0x2EFFFFFF))
                                                .clickable { rootTab = RootTab.WIDGETS },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = WedgeIcons.Back,
                                                contentDescription = "Back",
                                                tint = Color(0xFFFFFBF4),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Text(
                                            text = "Settings",
                                            fontFamily = OutfitFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 22.sp,
                                            letterSpacing = (-0.5).sp,
                                            color = Color(0xFFFFFBF4)
                                        )
                                    }
                                    SettingsScreen(
                                        state = state,
                                        container = app.container,
                                        onOpenDiagnostics = { showDiagnostics = true }
                                    )
                                }
                            }
                            else -> {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    // Minimal calm header
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 20.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "WedgeIt",
                                            fontFamily = OutfitFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 24.sp,
                                            letterSpacing = (-0.7).sp,
                                            color = Color(0xFFFFFBF4),
                                            modifier = Modifier.weight(1f)
                                        )

                                        listOf(RootTab.WIDGETS, RootTab.HUB).forEach { tab ->
                                            val selected = tab == rootTab
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .background(if (selected) Color(0x40FFFFFF) else Color(0x1CFFFFFF))
                                                    .clickable { rootTab = tab }
                                                    .padding(horizontal = 13.dp, vertical = 7.dp)
                                            ) {
                                                Text(
                                                    text = tab.label,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                    color = Color(0xFFFFFBF4)
                                                )
                                            }
                                        }

                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(Color(0x1CFFFFFF))
                                                .clickable(enabled = !state.isRefreshing) {
                                                    scope.launch { app.container.refreshAll(force = true) }
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (state.isRefreshing) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(15.dp),
                                                    strokeWidth = 1.8.dp,
                                                    color = palette.accent
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = WedgeIcons.Refresh,
                                                    contentDescription = "Refresh all feeds",
                                                    tint = Color(0xFFFFFBF4),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }

                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(Color(0x1CFFFFFF))
                                                .clickable { rootTab = RootTab.SETTINGS },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = WedgeIcons.Settings,
                                                contentDescription = "Settings",
                                                tint = Color(0xFFFFFBF4),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }

                                    when (rootTab) {
                                        RootTab.WIDGETS -> WidgetsGalleryScreen(
                                            state = state.copy(moon = effectiveMoon),
                                            celestial = celestial,
                                            activeWeatherKind = activeWeatherKind,
                                            scrubHour = scrubHour,
                                            previewWeather = previewWeather,
                                            isTimelapsePlaying = isTimelapsePlaying,
                                            previewMoonPhase = previewMoonPhase,
                                            onScrubHourChange = {
                                                isTimelapsePlaying = false
                                                scrubHour = it
                                            },
                                            onToggleTimelapse = {
                                                if (!isTimelapsePlaying && scrubHour == null) {
                                                    scrubHour = 5.0f
                                                }
                                                isTimelapsePlaying = !isTimelapsePlaying
                                            },
                                            onPreviewMoonPhaseChange = { previewMoonPhase = it },
                                            onSelectWidgetFont = { font: WidgetFont ->
                                                scope.launch {
                                                    app.container.store.saveSettings(state.settings.copy(widgetFont = font))
                                                    WidgetUpdater.updateAll(this@MainActivity)
                                                }
                                            },
                                            onPreviewWeatherChange = { previewWeather = it },
                                            onPinWidget = { cls -> requestPinWidget(this@MainActivity, cls) },
                                            onRefreshAll = {
                                                scope.launch {
                                                    app.container.refreshAll(force = true)
                                                    WidgetUpdater.updateAll(this@MainActivity)
                                                }
                                            },
                                            onSelectSlot = { slot -> scope.launch { app.container.setOnePagerSlot(slot) } },
                                            onToggleMoviesTab = { scope.launch { app.container.toggleMoviesTab() } },
                                            onShuffleMovies = { scope.launch { app.container.shuffleMovies() } },
                                            onToggleMovieExpanded = { scope.launch { app.container.toggleMovieExpanded() } },
                                            onShuffleCinema = { scope.launch { app.container.shuffleCinemaFrame() } },
                                            onDismissRadar = { scope.launch { app.container.dismissCurrentRadarDrops() } },
                                            onQuickCapture = { type ->
                                                startActivity(
                                                    Intent(this@MainActivity, QuickCaptureActivity::class.java).apply {
                                                        putExtra(QuickCaptureActivity.EXTRA_SPARK_TYPE, type.name)
                                                    }
                                                )
                                            }
                                        )
                                        RootTab.HUB -> HubScreen(
                                            state = state,
                                            container = app.container
                                        )
                                        RootTab.SETTINGS -> Unit
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleTabIntent(intent)
    }

    private fun handleTabIntent(intent: Intent?) {
        val raw = intent?.getStringExtra(EXTRA_OPEN_TAB) ?: return
        RootTab.entries.find { it.name == raw }?.let { initialTabState.value = it }
    }

    private fun requestPinWidget(context: Context, providerClass: Class<*>) {
        val mgr = AppWidgetManager.getInstance(context)
        if (mgr.isRequestPinAppWidgetSupported) {
            mgr.requestPinAppWidget(ComponentName(context, providerClass), null, null)
        }
    }

    companion object {
        const val EXTRA_OPEN_TAB = "open_tab"
    }
}
