package com.udvibin.wedgeit.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.udvibin.wedgeit.domain.CircadianSlot
import com.udvibin.wedgeit.domain.CuratedFallbackMovies
import com.udvibin.wedgeit.domain.MoviesTab
import com.udvibin.wedgeit.domain.ResolvedMood
import com.udvibin.wedgeit.domain.SparkType
import com.udvibin.wedgeit.domain.WedgeItUiState
import com.udvibin.wedgeit.ui.components.WedgeIcons
import com.udvibin.wedgeit.ui.theme.InstrumentSerifFamily
import com.udvibin.wedgeit.ui.theme.LocalTidalPalette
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
    onSelectSlot: (CircadianSlot) -> Unit,
    onToggleMoviesTab: () -> Unit,
    onShuffleMovies: () -> Unit,
    onShuffleCinema: () -> Unit,
    onDismissRadar: () -> Unit,
    onQuickCapture: (SparkType) -> Unit
) {
    val palette = LocalTidalPalette.current

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // 1. Flagship: The One-Pager
        item(key = "one_pager") {
            SectionHeader(
                title = "The One-Pager",
                subtitle = "4×5 full-page · ${state.resolvedMood.label}",
                actionLabel = "Pin to Home",
                onAction = { onPinWidget(OnePagerWidgetProvider::class.java) }
            )
            Spacer(Modifier.height(8.dp))
            OnePagerPreviewCard(
                state = state,
                onRefresh = onRefreshAll,
                onSelectSlot = onSelectSlot,
                onToggleMoviesTab = onToggleMoviesTab,
                onShuffleMovies = onShuffleMovies,
                onQuickCapture = onQuickCapture
            )
        }

        // 2. Cinema Frame & Film Palette
        item(key = "cinema_frame") {
            SectionHeader(
                title = "Cinema Frame",
                subtitle = "4×2 · widescreen still + 5-color grade",
                actionLabel = "Pin",
                onAction = { onPinWidget(CinemaFrameWidgetProvider::class.java) }
            )
            Spacer(Modifier.height(8.dp))
            CinemaFramePreviewCard(state = state, onShuffle = onShuffleCinema)
        }

        // 3. AI & Release Radar
        item(key = "ai_radar") {
            SectionHeader(
                title = "AI & Release Radar",
                subtitle = "4×2 · animated Tidal Wave horizon",
                actionLabel = "Pin",
                onAction = { onPinWidget(AiRadarWidgetProvider::class.java) }
            )
            Spacer(Modifier.height(8.dp))
            AiRadarPreviewCard(state = state, onDismiss = onDismissRadar, onRefresh = onRefreshAll)
        }

        // 4. Spark Vault
        item(key = "spark_vault") {
            SectionHeader(
                title = "Spark Vault",
                subtitle = "4×2 · 2-second anti-silo capture",
                actionLabel = "Pin",
                onAction = { onPinWidget(SparkVaultWidgetProvider::class.java) }
            )
            Spacer(Modifier.height(8.dp))
            SparkVaultPreviewCard(state = state, onQuickCapture = onQuickCapture)
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    subtitle: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    val palette = LocalTidalPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = palette.textPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = palette.textSecondary
            )
        }
        Box(
            modifier = Modifier
                .background(palette.accent, RoundedCornerShape(999.dp))
                .clickable(onClick = onAction)
                .padding(horizontal = 13.dp, vertical = 7.dp)
        ) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelMedium,
                color = palette.onAccent,
                fontWeight = FontWeight.SemiBold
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
    val weather = state.cache.weather
    val aqi = state.cache.aqi
    val moon = state.moon
    val city = weather?.cityName ?: state.settings.manualCityName

    val aqiBmp = remember(aqi?.valueFor(state.settings.aqiScale), state.resolvedMood) {
        TidalCanvasRenderer.renderAqiGauge(aqi?.valueFor(state.settings.aqiScale), state.resolvedMood).asImageBitmap()
    }
    val moonBmp = remember(moon.phaseFraction, state.resolvedMood) {
        TidalCanvasRenderer.renderMoonPhase(moon, state.resolvedMood).asImageBitmap()
    }
    val backdropBmp = remember(state.resolvedMood) {
        TidalCanvasRenderer.renderTidalBackdrop(420, 560, state.resolvedMood).asImageBitmap()
    }

    val clockFmt = remember { DateTimeFormatter.ofPattern("h:mm", Locale.US) }
    val dateFmt = remember { DateTimeFormatter.ofPattern("EEE · d MMM", Locale.US) }
    val nowZoned = remember(weather?.fetchedAtEpochMs) {
        Instant.now().atZone(ZoneId.systemDefault())
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        border = BorderStroke(1.dp, palette.border),
        shadowElevation = 6.dp
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                bitmap = backdropBmp,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            Column(modifier = Modifier.padding(16.dp)) {
                // Band 1: Weather & Clock
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = weather?.let { "${it.currentTempC}°" } ?: "--°",
                            style = MaterialTheme.typography.titleMedium.tabular().copy(
                                fontSize = 34.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = palette.textPrimary
                        )
                        Text(
                            text = weather?.let { "${it.cityName} · ${it.conditionLabel}" } ?: "$city · Syncing",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textPrimary
                        )
                        val hours = weather?.nextHours?.take(3)
                            ?.joinToString("  ") { "${it.label} ${it.tempC}°" }
                            ?: "Pulling Open-Meteo…"
                        Text(
                            text = hours,
                            style = MaterialTheme.typography.labelMedium.tabular().copy(fontSize = 10.5.sp),
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = nowZoned.format(clockFmt),
                            fontFamily = InstrumentSerifFamily,
                            fontStyle = FontStyle.Italic,
                            fontSize = 40.sp,
                            lineHeight = 40.sp,
                            style = MaterialTheme.typography.displaySmall.tabular(),
                            color = palette.textPrimary
                        )
                        Text(
                            text = nowZoned.format(dateFmt).uppercase(Locale.US),
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp, letterSpacing = 0.8.sp),
                            color = palette.textSecondary
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Band 2: AQI + Moon + Golden Hr + Refresh
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = palette.card,
                    border = BorderStroke(1.dp, palette.border)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            bitmap = aqiBmp,
                            contentDescription = "AQI gauge",
                            modifier = Modifier.size(width = 52.dp, height = 34.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            val aqiText = if (aqi != null) {
                                "${if (state.settings.aqiScale.name.startsWith("IN")) "NAQI" else "AQI"} ${aqi.valueFor(state.settings.aqiScale)} · ${aqi.categoryFor(state.settings.aqiScale)}"
                            } else "AQI syncing"
                            Text(
                                text = aqiText,
                                style = MaterialTheme.typography.labelMedium.tabular(),
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = weather?.let { "Golden hr ${it.goldenHourLabel}" } ?: "Golden hr --",
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp, fontWeight = FontWeight.Normal),
                                color = palette.textSecondary
                            )
                        }
                        Image(
                            bitmap = moonBmp,
                            contentDescription = "Moon phase",
                            modifier = Modifier.size(30.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Column {
                            Text(
                                text = moon.phaseName.substringBefore(' '),
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.5.sp),
                                color = palette.textPrimary
                            )
                            Text(
                                text = "${moon.illuminationPct}%",
                                style = MaterialTheme.typography.labelMedium.tabular().copy(fontSize = 10.sp, fontWeight = FontWeight.Normal),
                                color = palette.textSecondary
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .background(palette.pillBg, RoundedCornerShape(999.dp))
                                .clickable(onClick = onRefresh),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = WedgeIcons.Refresh,
                                contentDescription = "Refresh",
                                tint = palette.textPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Band 3: Circadian Flippable Middle Slot
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = palette.card,
                    border = BorderStroke(1.dp, palette.border)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                CircadianSlot.entries.forEach { slot ->
                                    val selected = slot == state.activeSlot
                                    Box(
                                        modifier = Modifier
                                            .background(
                                                if (selected) palette.surf else palette.pillBg,
                                                RoundedCornerShape(999.dp)
                                            )
                                            .clickable { onSelectSlot(slot) }
                                            .padding(horizontal = 9.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = slot.label,
                                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                                            color = if (selected) palette.onAccent else palette.textPrimary
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .background(palette.accent, RoundedCornerShape(999.dp))
                                    .clickable { onQuickCapture(SparkType.TASK) }
                                    .padding(horizontal = 9.dp, vertical = 4.dp)
                            ) {
                                Text("+", color = palette.onAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        when (state.activeSlot) {
                            CircadianSlot.BRIEF -> {
                                val items = state.cache.briefItems.take(3)
                                if (items.isEmpty()) {
                                    Text("No headlines yet — tap refresh above.", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                                } else {
                                    items.forEach { n ->
                                        Text(
                                            text = "${if (n.isAi) "AI · " else "• "}${n.title}",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
                                            color = palette.textPrimary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            CircadianSlot.TASKS -> {
                                val items = state.tasks.sortedBy { it.completed }.take(3)
                                if (items.isEmpty()) {
                                    Text("All clear — tap + to add a task.", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                                } else {
                                    items.forEach { t ->
                                        Text(
                                            text = "${if (t.completed) "☑" else "☐"}  ${t.text}",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
                                            color = if (t.completed) palette.textSecondary else palette.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            CircadianSlot.TONIGHT -> {
                                Text(
                                    text = weather?.let { "Sunset ${it.sunsetLabel} · Golden hr ${it.goldenHourLabel}" } ?: "Sunset syncing…",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = aqi?.let { "Air: ${it.indianCategory} (${it.indianNaqi}) — ${it.advice}" } ?: "Air quality syncing…",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                                    color = palette.textSecondary,
                                    modifier = Modifier.padding(top = 3.dp)
                                )
                            }
                            CircadianSlot.NIGHT -> {
                                Text(
                                    text = weather?.tomorrowHighC?.let { "Tomorrow: ${weather.tomorrowCondition ?: "Clear"} · ${weather.tomorrowLowC}° / ${it}°" }
                                        ?: "Tomorrow forecast syncing…",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
                                    color = palette.textPrimary
                                )
                                val alarmText = state.cache.nextAlarmEpochMs?.let {
                                    "Next alarm: ${Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("EEE h:mm a", Locale.US))}"
                                } ?: "No alarm set — tap Clock to add one"
                                Text(
                                    text = alarmText,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                                    color = palette.textSecondary,
                                    modifier = Modifier.padding(top = 3.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Band 4: Flippable Movies Card
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = palette.card,
                    border = BorderStroke(1.dp, palette.border)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        val isWatch = state.activeMoviesTab == MoviesTab.WATCHLIST
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isWatch) "LETTERBOXD WATCHLIST" else "MOVIES · $city",
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp, letterSpacing = 0.8.sp),
                                color = palette.textSecondary,
                                modifier = Modifier.weight(1f)
                            )
                            Box(
                                modifier = Modifier
                                    .background(palette.pillBg, RoundedCornerShape(999.dp))
                                    .clickable(onClick = onToggleMoviesTab)
                                    .padding(horizontal = 9.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = if (isWatch) "Watchlist ⇄" else "Theatres ⇄",
                                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                                    color = palette.textPrimary
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .background(palette.pillBg, RoundedCornerShape(999.dp))
                                    .clickable(onClick = onShuffleMovies)
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text("↻", color = palette.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        val combinedWatch = state.customWatchlist + state.cache.letterboxdWatchlist
                        val pool = if (isWatch) combinedWatch.ifEmpty { CuratedFallbackMovies }
                        else state.cache.theatreMovies.ifEmpty { combinedWatch.ifEmpty { CuratedFallbackMovies } }
                        val seed = state.moviesShuffleSeed.coerceAtLeast(0)
                        listOf(pool[seed % pool.size], pool[(seed + 1) % pool.size]).distinctBy { it.title }.forEach { m ->
                            val badge = if (m.onWatchlist && m.inTheatres) "★ WATCHLIST · " else ""
                            Text(
                                text = "• $badge${m.title} (${m.language}${m.rating?.let { " · ★${String.format(Locale.US, "%.1f", it)}" }.orEmpty()})",
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(vertical = 1.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CinemaFramePreviewCard(state: WedgeItUiState, onShuffle: () -> Unit) {
    val palette = LocalTidalPalette.current
    val pool = remember(state.cache.theatreMovies, state.cache.letterboxdWatchlist, state.customWatchlist) {
        (state.cache.theatreMovies + state.cache.letterboxdWatchlist + state.customWatchlist)
            .distinctBy { it.title }
            .ifEmpty { CuratedFallbackMovies }
    }
    val movie = pool[state.cinemaFrameIndex.coerceAtLeast(0) % pool.size]
    val frameBmp = remember(movie.id, movie.presetPaletteHex) {
        val pal = movie.presetPaletteHex.takeIf { it.size >= 5 }
            ?: listOf(0xFF102430, 0xFF24757B, 0xFF7BB8B4, 0xFFE8B788, 0xFFF7E9D7)
        TidalCanvasRenderer.renderCinemaFrame(null, movie, pal).asImageBitmap()
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(175.dp)
            .clip(RoundedCornerShape(22.dp))
    ) {
        Image(
            bitmap = frameBmp,
            contentDescription = movie.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp)
                .background(Color(0x990B1C26), RoundedCornerShape(999.dp))
                .clickable(onClick = onShuffle)
                .padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Text("↻ Next frame", color = Color(0xFFF4EFE6), fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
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
            .height(128.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF07131C), Color(0xFF11303E), Color(0xFF1E575D))
                )
            )
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.matchParentSize()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (drops.isEmpty()) "AI & RELEASE RADAR" else "DROP · ${drops.first().tag}",
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp, letterSpacing = 1.sp),
                    color = Color(0xFFA9BEC6),
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .background(Color(0x334CB5B6), RoundedCornerShape(999.dp))
                        .clickable { if (drops.isEmpty()) onRefresh() else onDismiss() }
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = if (drops.isEmpty()) "↻" else "Quiet",
                        color = Color(0xFFF4EFE6),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = drops.firstOrNull()?.title ?: "All quiet",
                fontFamily = InstrumentSerifFamily,
                fontStyle = FontStyle.Italic,
                fontSize = if (drops.isEmpty()) 28.sp else 20.sp,
                lineHeight = 24.sp,
                color = Color(0xFFF4EFE6),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = drops.firstOrNull()?.source ?: "Calm tide — watching OpenAI, Android Dev & AI drops",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Normal),
                color = Color(0xFFA9BEC6),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SparkVaultPreviewCard(
    state: WedgeItUiState,
    onQuickCapture: (SparkType) -> Unit
) {
    val palette = LocalTidalPalette.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = palette.card,
        border = BorderStroke(1.dp, palette.border)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "SPARK VAULT",
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp, letterSpacing = 1.sp),
                color = palette.textSecondary
            )
            Spacer(Modifier.height(6.dp))
            if (state.sparks.isEmpty()) {
                Text("Clear horizon — capture a spark below.", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
            } else {
                state.sparks.take(3).forEach { s ->
                    Text(
                        text = "${if (s.pinned) "★ " else "• "}${s.text}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(vertical = 1.dp)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SparkType.entries.forEach { t ->
                    val isIdea = t == SparkType.IDEA
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .background(if (isIdea) palette.accent else palette.pillBg, RoundedCornerShape(999.dp))
                            .clickable { onQuickCapture(t) }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "+ ${t.label}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isIdea) palette.onAccent else palette.textPrimary
                        )
                    }
                }
            }
        }
    }
}
