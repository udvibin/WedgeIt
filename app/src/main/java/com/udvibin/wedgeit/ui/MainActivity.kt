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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.udvibin.wedgeit.WedgeItApp
import com.udvibin.wedgeit.ui.components.TidalWaveBackground
import com.udvibin.wedgeit.ui.components.WedgeIcons
import com.udvibin.wedgeit.ui.screens.DiagnosticsScreen
import com.udvibin.wedgeit.ui.screens.HubScreen
import com.udvibin.wedgeit.ui.screens.SettingsScreen
import com.udvibin.wedgeit.ui.screens.WidgetsGalleryScreen
import com.udvibin.wedgeit.ui.theme.LocalTidalPalette
import com.udvibin.wedgeit.ui.theme.OutfitFamily
import com.udvibin.wedgeit.ui.theme.WedgeItTheme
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
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        handleTabIntent(intent)
        val app = application as WedgeItApp

        setContent {
            val state by app.container.uiState.collectAsStateWithLifecycle()
            val scope = rememberCoroutineScope()
            var rootTab by initialTabState
            var showDiagnostics by remember { mutableStateOf(false) }

            LaunchedEffect(Unit) {
                val cur = app.container.store.getCurrent().cache
                if (cur.weather == null || cur.aqi == null || cur.briefItems.isEmpty()) {
                    app.container.refreshAll(force = true)
                }
            }

            WedgeItTheme(mood = state.resolvedMood) {
                val palette = LocalTidalPalette.current

                LaunchedEffect(Unit) {
                    val darkStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    enableEdgeToEdge(statusBarStyle = darkStyle, navigationBarStyle = darkStyle)
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    // Live 60fps Tidal Wave canvas with 220 drifting square spice/spray specks
                    TidalWaveBackground(
                        mood = state.resolvedMood,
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
                                    visualMood = state.resolvedMood.name,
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
                                                .background(palette.pillBg)
                                                .clickable { rootTab = RootTab.WIDGETS },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = WedgeIcons.Back,
                                                contentDescription = "Back",
                                                tint = palette.skyTextPrimary,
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
                                            color = palette.skyTextPrimary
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
                                    // Streamlined single-line chrome: Wordmark + 2 pills + Refresh + Settings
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
                                            color = palette.skyTextPrimary,
                                            modifier = Modifier.weight(1f)
                                        )

                                        listOf(RootTab.WIDGETS, RootTab.HUB).forEach { tab ->
                                            val selected = tab == rootTab
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .background(if (selected) palette.accent else palette.pillBg)
                                                    .clickable { rootTab = tab }
                                                    .padding(horizontal = 13.dp, vertical = 7.dp)
                                            ) {
                                                Text(
                                                    text = tab.label,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (selected) palette.onAccent else palette.skyTextPrimary
                                                )
                                            }
                                        }

                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(palette.pillBg)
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
                                                    tint = palette.skyTextPrimary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }

                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(palette.pillBg)
                                                .clickable { rootTab = RootTab.SETTINGS },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = WedgeIcons.Settings,
                                                contentDescription = "Settings",
                                                tint = palette.skyTextPrimary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }

                                    Spacer(Modifier.height(2.dp))

                                    when (rootTab) {
                                        RootTab.WIDGETS -> WidgetsGalleryScreen(
                                            state = state,
                                            onPinWidget = { cls -> requestPinWidget(this@MainActivity, cls) },
                                            onRefreshAll = { scope.launch { app.container.refreshAll(force = true) } },
                                            onSelectMood = { mood ->
                                                scope.launch {
                                                    app.container.store.saveSettings(state.settings.copy(tidalMood = mood))
                                                    com.udvibin.wedgeit.widget.WidgetUpdater.updateAll(this@MainActivity)
                                                }
                                            },
                                            onSelectSlot = { slot -> scope.launch { app.container.setOnePagerSlot(slot) } },
                                            onToggleMoviesTab = { scope.launch { app.container.toggleMoviesTab() } },
                                            onShuffleMovies = { scope.launch { app.container.shuffleMovies() } },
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
