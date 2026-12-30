package com.udvibin.wedgeit.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.udvibin.wedgeit.domain.CircadianSlot
import com.udvibin.wedgeit.domain.CuratedFallbackMovies
import com.udvibin.wedgeit.domain.MoviesTab
import com.udvibin.wedgeit.domain.ResolvedMood
import com.udvibin.wedgeit.domain.SparkType
import com.udvibin.wedgeit.domain.TidalMood
import com.udvibin.wedgeit.domain.WedgeItUiState
import com.udvibin.wedgeit.ui.components.TidalWaveMiniCanvas
import com.udvibin.wedgeit.ui.components.WedgeIcons
import com.udvibin.wedgeit.ui.theme.GeistFamily
import com.udvibin.wedgeit.ui.theme.LocalTidalPalette
import com.udvibin.wedgeit.ui.theme.OutfitFamily
import com.udvibin.wedgeit.ui.theme.tabular
import com.udvibin.wedgeit.widget.AiRadarWidgetProvider
import com.udvibin.wedgeit.widget.CinemaFrameWidgetProvider
import com.udvibin.wedgeit.widget.OnePagerWidgetProvider
import com.udvibin.wedgeit.widget.SparkVaultWidgetProvider
import com.udvibin.wedgeit.widget.TidalCanvasRenderer
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun WidgetsGalleryScreen(
    state: WedgeItUiState,
    onPinWidget: (Class<*>) -> Unit,
    onRefreshAll: () -> Unit,
    onSelectMood: (TidalMood) -> Unit,
    onSelectSlot: (CircadianSlot) -> Unit,
    onToggleMoviesTab: () -> Unit,
    onShuffleMovies: () -> Unit,
    onShuffleCinema: () -> Unit,
    onDismissRadar: () -> Unit,
    onQuickCapture: (SparkType) -> Unit
) {
    val palette = LocalTidalPalette.current

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        // Minimal 1-line palette mood strip with glowing color swatches
        item(key = "mood_strip") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val options = listOf(
                    Triple(TidalMood.AUTO, "Auto", palette.gold),
                    Triple(TidalMood.SUMMER_DAY, "Noon", Color(0xFF00A8A8)),
                    Triple(TidalMood.GOLDEN_HOUR, "Sunset", Color(0xFFFF6B4A)),
                    Triple(TidalMood.MIDNIGHT_TIDE, "Midnight", Color(0xFF56E3F5))
                )
                options.forEach { (moodOpt, label, swatch) ->
                    val selected = state.settings.tidalMood == moodOpt
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (selected) Color(0xD9071B2B) else palette.pillBg)
                            .border(
                                width = 0.75.dp,
                                color = if (selected) swatch.copy(alpha = 0.8f) else Color(0x28FFFFFF),
                                shape = RoundedCornerShape(999.dp)
                            )
                            .clickable { onSelectMood(moodOpt) }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(swatch)
                        )
                        Text(
                            text = label,
                            fontFamily = GeistFamily,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            fontSize = 11.sp,
                            color = if (selected) Color(0xFFFFF8EE) else palette.skyTextPrimary
                        )
                    }
                }
            }
        }

        // 1. Flagship One-Pager
        item(key = "one_pager") {
            MinimalSectionHeader(
                title = "One-Pager",
                onPin = { onPinWidget(OnePagerWidgetProvider::class.java) }
            )
            Spacer(Modifier.height(10.dp))
            OnePagerPreviewCard(
                state = state,
                onRefresh = onRefreshAll,
                onSelectSlot = onSelectSlot,
                onToggleMoviesTab = onToggleMoviesTab,
                onShuffleMovies = onShuffleMovies,
                onQuickCapture = onQuickCapture
            )
        }

        // 2. AI & Release Radar
        item(key = "ai_radar") {
            MinimalSectionHeader(
                title = "Radar",
                onPin = { onPinWidget(AiRadarWidgetProvider::class.java) }
            )
            Spacer(Modifier.height(10.dp))
            AiRadarPreviewCard(state = state, onDismiss = onDismissRadar, onRefresh = onRefreshAll)
        }

        // 3. Cinema Frame & Film Palette
        item(key = "cinema_frame") {
            MinimalSectionHeader(
                title = "Cinema Frame",
                onPin = { onPinWidget(CinemaFrameWidgetProvider::class.java) }
            )
            Spacer(Modifier.height(10.dp))
            CinemaFramePreviewCard(state = state, onShuffle = onShuffleCinema)
        }

        // 4. Spark Vault
        item(key = "spark_vault") {
            MinimalSectionHeader(
                title = "Sparks",
                onPin = { onPinWidget(SparkVaultWidgetProvider::class.java) }
            )
            Spacer(Modifier.height(10.dp))
            SparkVaultPreviewCard(state = state, onQuickCapture = onQuickCapture)
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun MinimalSectionHeader(
    title: String,
    onPin: () -> Unit
) {
    val palette = LocalTidalPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title.uppercase(Locale.US),
            fontFamily = GeistFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 10.5.sp,
            letterSpacing = 1.6.sp,
            color = Color(0xF0FFF8EE),
            modifier = Modifier.weight(1f)
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(palette.accent)
                .clickable(onClick = onPin)
                .padding(horizontal = 13.dp, vertical = 5.dp)
        ) {
            Text(
                text = "Pin",
                fontFamily = GeistFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                color = palette.onAccent
            )
        }
    }
}

@Composable
fun OnePagerPreviewCard(
    state: WedgeItUiState,
    onRefresh: () -> Unit,
    onSelectSlot: (CircadianSlot) -> Unit,
    onToggleMoviesTab: () -> Unit,
    onShuffleMovies: () -> Unit,
    onQuickCapture: (SparkType) -> Unit
) {
    val palette = LocalTidalPalette.current
    val context = LocalContext.current
    val weather = state.cache.weather
    val aqi = state.cache.aqi
    val moon = state.moon
    val city = (weather?.cityName ?: state.settings.manualCityName).uppercase(Locale.US)

    val aqiRingBmp = remember(aqi?.valueFor(state.settings.aqiScale)) {
        TidalCanvasRenderer.renderAqiRing(aqi?.valueFor(state.settings.aqiScale), context, 96).asImageBitmap()
    }
    val moonBmp = remember(moon.phaseFraction, state.resolvedMood) {
        TidalCanvasRenderer.renderMoonPhase(moon, state.resolvedMood, 88).asImageBitmap()
    }

    val clockFmt = remember { DateTimeFormatter.ofPattern("h:mm", Locale.US) }
    val dateFmt = remember { DateTimeFormatter.ofPattern("EEE d", Locale.US) }
    val nowZoned = remember(weather?.fetchedAtEpochMs) { Instant.now().atZone(ZoneId.systemDefault()) }

    val shortCat = aqi?.categoryFor(state.settings.aqiScale)?.let { cat ->
        when {
            cat.contains("Satisfactory", ignoreCase = true) -> "OK"
            cat.contains("Moderate", ignoreCase = true) -> "MOD"
            cat.contains("Very Poor", ignoreCase = true) -> "V.POOR"
            cat.contains("Severe", ignoreCase = true) -> "SEVERE"
            cat.contains("Poor", ignoreCase = true) -> "POOR"
            cat.contains("Good", ignoreCase = true) -> "GOOD"
            else -> cat.take(6).uppercase(Locale.US)
        }
    } ?: "AQI"

    val ghShort = weather?.goldenHourLabel?.substringBefore(' ')?.ifBlank { "--" } ?: "--"

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(352.dp)
            .clip(RoundedCornerShape(28.dp))
            .border(0.75.dp, Color(0x38FFFFFF), RoundedCornerShape(28.dp))
    ) {
        // Live animated coastal waves + drifting square micro-dots
        TidalWaveMiniCanvas(
            mood = state.resolvedMood,
            waveStartFraction = 0.36f,
            dotCount = 68,
            modifier = Modifier.fillMaxSize()
        )

        // Seamless lower ocean ink wash (NO nested opaque cards!)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(216.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color(0x90061626), Color(0xD6051220))
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 16.dp)
        ) {
            // ZONE 1: Open-air sky header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = weather?.let { "${it.currentTempC}°" } ?: "--°",
                        fontFamily = OutfitFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 36.sp,
                        lineHeight = 36.sp,
                        letterSpacing = (-1.0).sp,
                        style = MaterialTheme.typography.displaySmall.tabular(),
                        color = palette.skyTextPrimary
                    )
                    val nextTemps = weather?.nextHours?.take(3)?.joinToString(" ") { "${it.tempC}°" }.orEmpty()
                    Text(
                        text = if (nextTemps.isNotBlank()) "$city · $nextTemps" else city,
                        fontFamily = GeistFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 10.sp,
                        letterSpacing = 0.9.sp,
                        style = MaterialTheme.typography.labelMedium.tabular(),
                        color = palette.skyTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = nowZoned.format(clockFmt),
                        fontFamily = OutfitFamily,
                        fontWeight = FontWeight.Light,
                        fontSize = 42.sp,
                        lineHeight = 40.sp,
                        letterSpacing = (-1.2).sp,
                        style = MaterialTheme.typography.displaySmall.tabular(),
                        color = palette.skyTextPrimary
                    )
                    Text(
                        text = nowZoned.format(dateFmt).uppercase(Locale.US),
                        fontFamily = GeistFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 10.sp,
                        letterSpacing = 1.4.sp,
                        color = palette.skyTextSecondary
                    )
                }
            }

            // ZONE 2: Open rolling-wave horizon
            Spacer(Modifier.weight(1f))

            // ZONE 3: Minimal hairline telemetry bar
            HorizontalDivider(thickness = 0.75.dp, color = Color(0x33FFFFFF))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    bitmap = aqiRingBmp,
                    contentDescription = "AQI",
                    modifier = Modifier.size(30.dp)
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = shortCat,
                    fontFamily = GeistFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 10.sp,
                    letterSpacing = 1.2.sp,
                    color = Color(0xFFFFF8EE),
                    modifier = Modifier.weight(1f)
                )
                Image(
                    bitmap = moonBmp,
                    contentDescription = "Moon phase",
                    modifier = Modifier.size(21.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "${moon.illuminationPct}%",
                    fontFamily = GeistFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.sp,
                    style = MaterialTheme.typography.labelMedium.tabular(),
                    color = Color(0xFFFFF8EE)
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = "☀ $ghShort",
                    fontFamily = GeistFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.sp,
                    style = MaterialTheme.typography.labelMedium.tabular(),
                    color = Color(0xFFFFD166)
                )
                Spacer(Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onRefresh),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = WedgeIcons.Refresh,
                        contentDescription = "Refresh",
                        tint = Color(0xE6FFF8EE),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            // ZONE 4: Hairline-separated Circadian Slot
            HorizontalDivider(thickness = 0.75.dp, color = Color(0x28FFFFFF))
            Column(modifier = Modifier.padding(vertical = 8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircadianSlot.entries.forEach { slot ->
                            val selected = slot == state.activeSlot
                            Text(
                                text = slot.label.uppercase(Locale.US),
                                fontFamily = GeistFamily,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 9.5.sp,
                                letterSpacing = 1.4.sp,
                                color = if (selected) Color(0xFFFFD166) else Color(0x88FFF8EE),
                                modifier = Modifier.clickable { onSelectSlot(slot) }
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0xFFFF5E45))
                            .clickable { onQuickCapture(SparkType.TASK) }
                            .padding(horizontal = 9.dp, vertical = 2.dp)
                    ) {
                        Text("+", color = Color(0xFFFFF8EE), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(6.dp))
                when (state.activeSlot) {
                    CircadianSlot.BRIEF -> {
                        val items = state.cache.briefItems.take(2)
                        if (items.isEmpty()) {
                            Text("Tap ↻ to load today's brief.", fontFamily = GeistFamily, fontSize = 12.sp, color = Color(0xC2D5E0FF))
                        } else {
                            items.forEachIndexed { i, n ->
                                Text(
                                    text = n.title,
                                    fontFamily = GeistFamily,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp,
                                    color = if (i == 0) Color(0xFFFFF8EE) else Color(0xFFD0DFE8),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(vertical = 1.5.dp)
                                )
                            }
                        }
                    }
                    CircadianSlot.TASKS -> {
                        val items = state.tasks.sortedBy { it.completed }.take(2)
                        if (items.isEmpty()) {
                            Text("All clear — tap + to add.", fontFamily = GeistFamily, fontSize = 12.sp, color = Color(0xFFD0DFE8))
                        } else {
                            items.forEach { t ->
                                Text(
                                    text = "${if (t.completed) "☑" else "○"}  ${t.text}",
                                    fontFamily = GeistFamily,
                                    fontSize = 12.sp,
                                    color = if (t.completed) Color(0x99FFF8EE) else Color(0xFFFFF8EE),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(vertical = 1.5.dp)
                                )
                            }
                        }
                    }
                    CircadianSlot.TONIGHT -> {
                        Text(
                            text = weather?.let { "Sunset ${it.sunsetLabel} · Golden ${it.goldenHourLabel}" } ?: "Golden hour syncing…",
                            fontFamily = GeistFamily, fontSize = 12.sp, color = Color(0xFFFFF8EE), maxLines = 1
                        )
                        Text(
                            text = aqi?.let { "Air ${it.indianNaqi} · ${it.advice}" } ?: "Air quality syncing…",
                            fontFamily = GeistFamily, fontSize = 11.5.sp, color = Color(0xFFD0DFE8), maxLines = 1,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                    CircadianSlot.NIGHT -> {
                        Text(
                            text = weather?.tomorrowHighC?.let { "Tomorrow · ${weather.tomorrowLowC}° / ${it}°" } ?: "Forecast syncing…",
                            fontFamily = GeistFamily, fontSize = 12.sp, color = Color(0xFFFFF8EE), maxLines = 1
                        )
                        Text(
                            text = "Full moon in ${moon.daysToFullMoon}d",
                            fontFamily = GeistFamily, fontSize = 11.5.sp, color = Color(0xFFD0DFE8), maxLines = 1,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            }

            // ZONE 5: Hairline-separated Movies Strip
            HorizontalDivider(thickness = 0.75.dp, color = Color(0x28FFFFFF))
            Column(modifier = Modifier.padding(top = 8.dp)) {
                val isWatch = state.activeMoviesTab == MoviesTab.WATCHLIST
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isWatch) "WATCHLIST" else "THEATRES · $city",
                        fontFamily = GeistFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 9.5.sp,
                        letterSpacing = 1.4.sp,
                        color = Color(0xFF56E3F5),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0x2EFFFFFF))
                            .clickable(onClick = onToggleMoviesTab)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text("⇄", color = Color(0xFFFFF8EE), fontSize = 10.5.sp, fontWeight = FontWeight.Medium)
                    }
                    Spacer(Modifier.width(5.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0x2EFFFFFF))
                            .clickable(onClick = onShuffleMovies)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text("↻", color = Color(0xFFFFF8EE), fontSize = 10.5.sp, fontWeight = FontWeight.Medium)
                    }
                }
                Spacer(Modifier.height(5.dp))
                val combinedWatch = state.customWatchlist + state.cache.letterboxdWatchlist
                val pool = if (isWatch) combinedWatch.ifEmpty { CuratedFallbackMovies }
                else state.cache.theatreMovies.ifEmpty { combinedWatch.ifEmpty { CuratedFallbackMovies } }
                val seed = state.moviesShuffleSeed.coerceAtLeast(0)
                listOf(pool[seed % pool.size], pool[(seed + 1) % pool.size]).distinctBy { it.title }.forEachIndexed { i, m ->
                    val badge = if (m.onWatchlist && m.inTheatres) "★ " else ""
                    val rate = m.rating?.let { " · ${String.format(Locale.US, "%.1f", it)}" }.orEmpty()
                    Text(
                        text = "$badge${m.title} · ${m.language}$rate",
                        fontFamily = GeistFamily,
                        fontWeight = if (i == 0) FontWeight.Medium else FontWeight.Normal,
                        fontSize = 11.5.sp,
                        color = if (i == 0) Color(0xFFFFF8EE) else Color(0xFFC2D5E0),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(vertical = 1.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AiRadarPreviewCard(
    state: WedgeItUiState,
    onDismiss: () -> Unit,
    onRefresh: () -> Unit
) {
    val drops = state.cache.radarDrops.filterNot { it.id in state.dismissedRadarIds }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(126.dp)
            .clip(RoundedCornerShape(24.dp))
            .border(0.75.dp, Color(0x33FFFFFF), RoundedCornerShape(24.dp))
    ) {
        TidalWaveMiniCanvas(
            mood = state.resolvedMood,
            waveStartFraction = 0.42f,
            dotCount = 46,
            showOrb = false,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0x22041021), Color(0x88041021), Color(0xC9041021))
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (drops.isEmpty()) "RADAR" else "DROP · ${drops.first().tag}",
                    fontFamily = GeistFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 9.5.sp,
                    letterSpacing = 1.6.sp,
                    color = Color(0xFF56E3F5),
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0x2EFFFFFF))
                        .clickable { if (drops.isEmpty()) onRefresh() else onDismiss() }
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = if (drops.isEmpty()) "↻" else "Quiet",
                        fontFamily = GeistFamily,
                        color = Color(0xFFFFF8EE),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = drops.firstOrNull()?.title ?: "All quiet",
                fontFamily = OutfitFamily,
                fontWeight = if (drops.isEmpty()) FontWeight.Light else FontWeight.Medium,
                fontSize = if (drops.isEmpty()) 26.sp else 17.sp,
                lineHeight = 22.sp,
                letterSpacing = (-0.5).sp,
                color = Color(0xFFFFF8EE),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = drops.firstOrNull()?.source ?: "OpenAI · Android Dev",
                fontFamily = GeistFamily,
                fontSize = 10.5.sp,
                color = Color(0xFFC2D5E0),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CinemaFramePreviewCard(state: WedgeItUiState, onShuffle: () -> Unit) {
    val context = LocalContext.current
    val pool = remember(state.cache.theatreMovies, state.cache.letterboxdWatchlist, state.customWatchlist) {
        (state.cache.theatreMovies + state.cache.letterboxdWatchlist + state.customWatchlist)
            .distinctBy { it.title }
            .ifEmpty { CuratedFallbackMovies }
    }
    val movie = pool[state.cinemaFrameIndex.coerceAtLeast(0) % pool.size]
    val frameBmp = remember(movie.id, movie.presetPaletteHex) {
        val pal = movie.presetPaletteHex.takeIf { it.size >= 5 }
            ?: listOf(0xFF182B54, 0xFF6D4278, 0xFF157A9E, 0xFFE85D3F, 0xFFFFE3B8)
        TidalCanvasRenderer.renderCinemaFrame(null, movie, pal, context).asImageBitmap()
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(176.dp)
            .clip(RoundedCornerShape(24.dp))
            .border(0.75.dp, Color(0x33FFFFFF), RoundedCornerShape(24.dp))
    ) {
        Image(
            bitmap = frameBmp,
            contentDescription = movie.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(Color(0x55051220))
                .border(0.75.dp, Color(0x40FFFFFF), RoundedCornerShape(999.dp))
                .clickable(onClick = onShuffle)
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text("↻", color = Color(0xFFFFF8EE), fontSize = 12.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun SparkVaultPreviewCard(
    state: WedgeItUiState,
    onQuickCapture: (SparkType) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(132.dp)
            .clip(RoundedCornerShape(24.dp))
            .border(0.75.dp, Color(0x33FFFFFF), RoundedCornerShape(24.dp))
    ) {
        TidalWaveMiniCanvas(
            mood = state.resolvedMood,
            waveStartFraction = 0.45f,
            dotCount = 42,
            showOrb = false,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0x33041021), Color(0x88041021), Color(0xCC041021))
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(15.dp)
        ) {
            Text(
                text = "SPARKS",
                fontFamily = GeistFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 9.5.sp,
                letterSpacing = 1.6.sp,
                color = Color(0xFFFFD166)
            )
            Spacer(Modifier.height(5.dp))
            if (state.sparks.isEmpty()) {
                Text(
                    text = "Clear horizon — capture a spark",
                    fontFamily = GeistFamily,
                    fontSize = 12.sp,
                    color = Color(0xFFFFF8EE)
                )
            } else {
                state.sparks.take(2).forEachIndexed { idx, s ->
                    Text(
                        text = "${if (s.pinned) "★ " else ""}${s.text}",
                        fontFamily = GeistFamily,
                        fontWeight = if (idx == 0) FontWeight.Medium else FontWeight.Normal,
                        fontSize = 12.sp,
                        color = if (idx == 0) Color(0xFFFFF8EE) else Color(0xFFC2D5E0),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                SparkType.entries.forEach { t ->
                    val isIdea = t == SparkType.IDEA
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (isIdea) Color(0xFFFF5E45) else Color(0x2EFFFFFF))
                            .clickable { onQuickCapture(t) }
                            .padding(vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "+ ${t.label}",
                            fontFamily = GeistFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.sp,
                            color = Color(0xFFFFF8EE)
                        )
                    }
                }
            }
        }
    }
}
