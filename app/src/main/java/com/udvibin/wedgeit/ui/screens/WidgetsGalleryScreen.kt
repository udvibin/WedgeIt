package com.udvibin.wedgeit.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.udvibin.wedgeit.domain.CelestialEngine
import com.udvibin.wedgeit.domain.CelestialState
import com.udvibin.wedgeit.domain.CircadianEngine
import com.udvibin.wedgeit.domain.CircadianSlot
import com.udvibin.wedgeit.domain.CuratedFallbackMovies
import com.udvibin.wedgeit.domain.MoviesTab
import com.udvibin.wedgeit.domain.SparkType
import com.udvibin.wedgeit.domain.WeatherAnimKind
import com.udvibin.wedgeit.domain.WedgeItUiState
import com.udvibin.wedgeit.domain.WidgetFont
import com.udvibin.wedgeit.domain.weatherCodeToShortWord
import com.udvibin.wedgeit.ui.components.TidalWaveMiniCanvas
import com.udvibin.wedgeit.ui.components.WedgeIcons
import com.udvibin.wedgeit.ui.theme.GeistFamily
import com.udvibin.wedgeit.ui.theme.GoogleSansFamily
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
import kotlin.math.cos
import kotlin.math.sin

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun WidgetsGalleryScreen(
    state: WedgeItUiState,
    celestial: CelestialState,
    activeWeatherKind: WeatherAnimKind,
    scrubHour: Float?,
    previewWeather: WeatherAnimKind?,
    isTimelapsePlaying: Boolean = false,
    previewMoonPhase: Double? = null,
    onScrubHourChange: (Float?) -> Unit,
    onToggleTimelapse: () -> Unit = {},
    onPreviewMoonPhaseChange: (Double?) -> Unit = {},
    onPreviewWeatherChange: (WeatherAnimKind?) -> Unit,
    onPinWidget: (Class<*>) -> Unit,
    onRefreshAll: () -> Unit,
    onSelectSlot: (CircadianSlot) -> Unit,
    onToggleMoviesTab: () -> Unit,
    onShuffleMovies: () -> Unit,
    onToggleMovieExpanded: () -> Unit,
    onShuffleCinema: () -> Unit,
    onDismissRadar: () -> Unit,
    onQuickCapture: (SparkType) -> Unit,
    onOpenSettings: () -> Unit = {}
) {
    var showMoreWidgets by remember { mutableStateOf(false) }
    var bannerDismissed by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Flagship Lindy One-Pager Hero Preview
        item(key = "one_pager") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ONE-PAGER  ·  ${celestial.phaseLabel.uppercase(Locale.US)}",
                    fontFamily = GeistFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 10.sp,
                    letterSpacing = 1.6.sp,
                    color = Color(0xD9FFFBF4),
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0x38FFFFFF))
                        .clickable { onPinWidget(OnePagerWidgetProvider::class.java) }
                        .padding(horizontal = 13.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "Pin to Home",
                        fontFamily = GeistFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                        color = Color(0xFFFFFBF4)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            OnePagerPreviewCard(
                state = state,
                celestial = celestial,
                activeWeatherKind = activeWeatherKind,
                scrubHour = scrubHour,
                onRefresh = onRefreshAll,
                onSelectSlot = onSelectSlot,
                onToggleMoviesTab = onToggleMoviesTab,
                onShuffleMovies = onShuffleMovies,
                onToggleMovieExpanded = onToggleMovieExpanded,
                onQuickCapture = onQuickCapture
            )
        }

        // 1b. Self-Starter Setup Guide Banner (appears only while key connections are missing)
        item(key = "setup_banner") {
            if (!bannerDismissed) {
                SetupGuideBanner(
                    state = state,
                    onRefreshAll = onRefreshAll,
                    onOpenSettings = onOpenSettings,
                    onDismiss = { bannerDismissed = true }
                )
            }
        }

        // 2. Interactive 24-Hour Celestial Scrubber
        item(key = "celestial_scrubber") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0x4504101C))
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = CelestialEngine.formatHourLabel(celestial.hourFloat),
                        fontFamily = OutfitFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 16.sp,
                        style = MaterialTheme.typography.titleMedium.tabular(),
                        color = Color(0xFFFFFBF4)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = celestial.phaseLabel,
                        fontFamily = GeistFamily,
                        fontSize = 11.5.sp,
                        color = Color(0xC2FFFBF4),
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (isTimelapsePlaying) Color(0xFFFF7A59) else Color(0x2EFFFFFF))
                            .clickable(onClick = onToggleTimelapse)
                            .padding(horizontal = 11.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (isTimelapsePlaying) "❚❚ Stop" else "▶ 10s",
                            fontFamily = GeistFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.5.sp,
                            color = Color(0xFFFFFBF4)
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (scrubHour == null && !isTimelapsePlaying) Color(0x47FFFFFF) else Color(0x1EFFFFFF))
                            .clickable { onScrubHourChange(null) }
                            .padding(horizontal = 11.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (scrubHour == null && !isTimelapsePlaying) "Live" else "Back to Live",
                            fontFamily = GeistFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 10.5.sp,
                            color = Color(0xFFFFFBF4)
                        )
                    }
                }

                Slider(
                    value = celestial.hourFloat,
                    onValueChange = { onScrubHourChange(it) },
                    valueRange = 0f..24f,
                    thumb = {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFFFBF4))
                        )
                    },
                    track = { sliderState ->
                        SliderDefaults.Track(
                            sliderState = sliderState,
                            colors = SliderDefaults.colors(
                                activeTrackColor = Color(celestial.particleColor),
                                inactiveTrackColor = Color(0x33FFFFFF)
                            ),
                            thumbTrackGapSize = 4.dp,
                            drawStopIndicator = null,
                            modifier = Modifier.height(4.dp)
                        )
                    },
                    modifier = Modifier.height(28.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "↑ ${CelestialEngine.formatHourLabel(celestial.sunriseHour)}",
                        fontFamily = GeistFamily,
                        fontSize = 10.sp,
                        style = MaterialTheme.typography.labelMedium.tabular(),
                        color = Color(0xB8FFE5BC)
                    )
                    Text(
                        text = "↓ ${CelestialEngine.formatHourLabel(celestial.sunsetHour)}",
                        fontFamily = GeistFamily,
                        fontSize = 10.sp,
                        style = MaterialTheme.typography.labelMedium.tabular(),
                        color = Color(0xB8FFD794)
                    )
                }

                Spacer(Modifier.height(10.dp))

                // Weather Atmosphere Preview Pills
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    val options = listOf(
                        null to "Live",
                        WeatherAnimKind.CLEAR_DAY to "Clear",
                        WeatherAnimKind.OVERCAST to "Cloudy",
                        WeatherAnimKind.RAIN to "Rain",
                        WeatherAnimKind.HAZE_FOG to "Haze"
                    )
                    options.forEach { (kind, label) ->
                        val selected = previewWeather == kind
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (selected) Color(0x47FFFFFF) else Color(0x1CFFFFFF))
                                .clickable { onPreviewWeatherChange(kind) }
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = label,
                                fontFamily = GeistFamily,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                fontSize = 11.sp,
                                color = Color(0xFFFFFBF4)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Moon Phase Preview Pills (compare Full Moon brightness vs New Moon darkness live!)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    val moonOptions = listOf(
                        null to "Live Moon",
                        0.50 to "Full 100%",
                        0.25 to "Half 50%",
                        0.00 to "New 0%"
                    )
                    moonOptions.forEach { (phase, label) ->
                        val selected = previewMoonPhase == phase
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (selected) Color(0x47FFFFFF) else Color(0x18FFFFFF))
                                .clickable { onPreviewMoonPhaseChange(phase) }
                                .padding(horizontal = 11.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = label,
                                fontFamily = GeistFamily,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                fontSize = 10.5.sp,
                                color = Color(0xE6FFFBF4)
                            )
                        }
                    }
                }
            }
        }

        // 3. Quiet disclosure toggle for secondary widgets
        item(key = "more_toggle") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showMoreWidgets = !showMoreWidgets }
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (showMoreWidgets) "Hide other widgets" else "More widgets  ·  Radar, Cinema, Sparks",
                    fontFamily = GeistFamily,
                    fontSize = 12.sp,
                    color = Color(0xCCFFFBF4),
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = if (showMoreWidgets) "–" else "+",
                    fontFamily = GeistFamily,
                    fontSize = 16.sp,
                    color = Color(0xCCFFFBF4)
                )
            }

            AnimatedVisibility(visible = showMoreWidgets) {
                Column(verticalArrangement = Arrangement.spacedBy(18.dp), modifier = Modifier.padding(top = 10.dp)) {
                    SecondaryWidgetHeader("Radar") { onPinWidget(AiRadarWidgetProvider::class.java) }
                    AiRadarPreviewCard(state = state, celestial = celestial, onDismiss = onDismissRadar, onRefresh = onRefreshAll)

                    SecondaryWidgetHeader("Cinema Frame") { onPinWidget(CinemaFrameWidgetProvider::class.java) }
                    CinemaFramePreviewCard(state = state, onShuffle = onShuffleCinema)

                    SecondaryWidgetHeader("Sparks") { onPinWidget(SparkVaultWidgetProvider::class.java) }
                    SparkVaultPreviewCard(state = state, celestial = celestial, onQuickCapture = onQuickCapture)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SetupGuideBanner(
    state: WedgeItUiState,
    onRefreshAll: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    fun hasPerm(p: String) = ContextCompat.checkSelfPermission(context, p) == PackageManager.PERMISSION_GRANTED

    var hasLocation by remember { mutableStateOf(hasPerm(Manifest.permission.ACCESS_COARSE_LOCATION)) }
    var hasCalendar by remember { mutableStateOf(hasPerm(Manifest.permission.READ_CALENDAR)) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasLocation = hasPerm(Manifest.permission.ACCESS_COARSE_LOCATION)
                hasCalendar = hasPerm(Manifest.permission.READ_CALENDAR)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val locLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasLocation = granted
        if (granted) onRefreshAll()
    }
    val calLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasCalendar = granted
        if (granted) onRefreshAll()
    }

    val hasLetterboxd = state.settings.letterboxdUsername.isNotBlank()
    val hasTmdb = state.settings.tmdbApiKey.isNotBlank()
    val coreDone = listOf(hasLocation, hasLetterboxd, hasTmdb).count { it }
    if (coreDone == 3) return

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0x5204101C))
            .border(0.6.dp, Color(0x33FFE0A8), RoundedCornerShape(22.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "FINISH SETUP  ·  $coreDone/3",
                fontFamily = GoogleSansFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 10.sp,
                letterSpacing = 1.4.sp,
                color = Color(0xFFFFE0A8),
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "Hide",
                fontFamily = GoogleSansFamily,
                fontSize = 11.sp,
                color = Color(0xB8FFFBF4),
                modifier = Modifier
                    .clickable(onClick = onDismiss)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }

        if (!hasLocation) {
            SetupBannerRow(
                title = "Location",
                subtitle = "Live weather, AQI & sunrise for your city",
                cta = "Allow",
                onClick = { locLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION) }
            )
        }
        if (!hasLetterboxd) {
            SetupBannerRow(
                title = "Connect Letterboxd",
                subtitle = "Pull your public watchlist, synopses & ratings",
                cta = "Set up",
                onClick = onOpenSettings
            )
        }
        if (!hasTmdb) {
            SetupBannerRow(
                title = "Local Screenings",
                subtitle = "Free 2-min TMDB key for Hindi & English in theatres",
                cta = "Set up",
                onClick = onOpenSettings
            )
        }
        if (!hasCalendar && coreDone >= 1) {
            SetupBannerRow(
                title = "Calendar (optional)",
                subtitle = "Show your next event in the ambient bar",
                cta = "Allow",
                onClick = { calLauncher.launch(Manifest.permission.READ_CALENDAR) }
            )
        }
    }
}

@Composable
private fun SetupBannerRow(title: String, subtitle: String, cta: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 46.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0x1CFFFFFF))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = GoogleSansFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 12.5.sp,
                color = Color(0xFFFFFBF4)
            )
            Text(
                text = subtitle,
                fontFamily = GoogleSansFamily,
                fontSize = 10.5.sp,
                color = Color(0xC2FFFBF4),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(Color(0x38FFE0A8))
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(
                text = cta,
                fontFamily = GoogleSansFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                color = Color(0xFFFFFBF4)
            )
        }
    }
}

@Composable
private fun SecondaryWidgetHeader(title: String, onPin: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = title.uppercase(Locale.US),
            fontFamily = GeistFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 10.sp,
            letterSpacing = 1.6.sp,
            color = Color(0xD9FFFBF4),
            modifier = Modifier.weight(1f)
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(Color(0x2EFFFFFF))
                .clickable(onClick = onPin)
                .padding(horizontal = 12.dp, vertical = 4.dp)
        ) {
            Text("Pin", fontFamily = GeistFamily, fontSize = 10.5.sp, color = Color(0xFFFFFBF4))
        }
    }
}

@Composable
fun OnePagerPreviewCard(
    state: WedgeItUiState,
    celestial: CelestialState,
    activeWeatherKind: WeatherAnimKind,
    scrubHour: Float? = null,
    onRefresh: () -> Unit,
    onSelectSlot: (CircadianSlot) -> Unit,
    onToggleMoviesTab: () -> Unit,
    onShuffleMovies: () -> Unit,
    onToggleMovieExpanded: () -> Unit = {},
    onQuickCapture: (SparkType) -> Unit
) {
    val weather = state.cache.weather
    val aqi = state.cache.aqi
    val aqiVal = aqi?.valueFor(state.settings.aqiScale)
    val moon = state.moon
    val city = weather?.cityName ?: state.settings.manualCityName
    val condWord = weather?.let { weatherCodeToShortWord(it.weatherCode) } ?: "Syncing"

    val aqiDotBmp = remember(aqiVal) { TidalCanvasRenderer.renderAqiDot(aqiVal, 24).asImageBitmap() }
    val moonBmp = remember(moon.phaseFraction) { TidalCanvasRenderer.renderMoonPhase(moon, size = 44).asImageBitmap() }

    val nowZoned = remember(weather?.fetchedAtEpochMs) { Instant.now().atZone(ZoneId.systemDefault()) }
    val timeParts = if (scrubHour != null) {
        val lbl = CelestialEngine.formatHourLabel(scrubHour)
        lbl.substringBefore(' ') to lbl.substringAfter(' ')
    } else {
        nowZoned.format(DateTimeFormatter.ofPattern("h:mm", Locale.US)) to
            nowZoned.format(DateTimeFormatter.ofPattern("a", Locale.US)).uppercase(Locale.US)
    }
    val dateLabel = nowZoned.format(DateTimeFormatter.ofPattern("EEE d MMM", Locale.US))

    val nextEvent = state.cache.upcomingEvents.firstOrNull { it.endEpochMs >= System.currentTimeMillis() }
    val ambientRight = nextEvent?.let { if (it.isAllDay) it.title else "${it.timeLabel} · ${it.title}" }
        ?: when {
            weather == null -> "Solar cycle"
            celestial.isDaylight -> "Sunset ${weather.sunsetLabel}"
            else -> "Sunrise ${weather.sunriseLabel}"
        }

    val isWatch = state.activeMoviesTab == MoviesTab.WATCHLIST
    val combinedWatch = state.customWatchlist + state.cache.letterboxdWatchlist
    val pool = if (isWatch) combinedWatch.ifEmpty { CuratedFallbackMovies }
    else state.cache.theatreMovies.ifEmpty { combinedWatch.ifEmpty { CuratedFallbackMovies } }
    val movie = pool[state.moviesShuffleSeed.coerceAtLeast(0) % pool.size]
    val imdbBadgeBmp = remember { TidalCanvasRenderer.renderImdbBadgeBitmap().asImageBitmap() }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(412.dp)
            .clip(RoundedCornerShape(28.dp))
            .border(0.6.dp, Color(0x28FFFFFF), RoundedCornerShape(28.dp))
    ) {
        // Live continuous 24h curling foam Tidal Wave ocean + larger real-phase moon + single-hue specks
        TidalWaveMiniCanvas(
            celestial = celestial,
            weatherKind = activeWeatherKind,
            horizonFraction = 0.44f,
            dotCount = 44,
            modifier = Modifier.fillMaxSize()
        )

        // Seamless deep-water gradient fade (compact even when expanded since strip is removed!)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (state.movieExpanded) 264.dp else 228.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = if (state.movieExpanded) {
                            listOf(Color.Transparent, Color(0x78040F1C), Color(0xC2030B14), Color(0xE0030B14))
                        } else {
                            listOf(Color.Transparent, Color(0x66040F1C), Color(0xCC030B14))
                        }
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            // ROW 1: Top Sky Header — Weather (centered behind-temp symbol + condition word) & Clock (AM/PM)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                ) {
                    BehindTempWeatherScene(
                        kind = activeWeatherKind,
                        modifier = Modifier
                            .width(120.dp)
                            .height(74.dp)
                    )
                    Column(modifier = Modifier.align(Alignment.TopStart).padding(top = 2.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = weather?.let { "${it.currentTempC}°" } ?: "--°",
                                fontFamily = GoogleSansFamily,
                                fontWeight = FontWeight.Normal,
                                fontSize = 39.sp,
                                lineHeight = 39.sp,
                                letterSpacing = (-1.0).sp,
                                style = MaterialTheme.typography.displaySmall.tabular().copy(
                                    platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                                ),
                                color = Color(0xFFFFFBF4)
                            )
                            Spacer(Modifier.width(7.dp))
                            Text(
                                text = weather?.let { "↑${it.highC}°\n↓${it.lowC}°" } ?: "↑--°\n↓--°",
                                fontFamily = GoogleSansFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 10.5.sp,
                                lineHeight = 12.5.sp,
                                style = MaterialTheme.typography.labelMedium.tabular().copy(
                                    platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                                ),
                                color = Color(0xE0FFFBF4)
                            )
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = "$condWord · $city",
                            fontFamily = GoogleSansFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.5.sp,
                            color = Color(0xE8FFFBF4),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = timeParts.first,
                            fontFamily = GoogleSansFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = 39.sp,
                            lineHeight = 39.sp,
                            letterSpacing = (-1.0).sp,
                            style = MaterialTheme.typography.displaySmall.tabular().copy(
                                platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                            ),
                            color = Color(0xFFFFFBF4)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = timeParts.second,
                            fontFamily = GoogleSansFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 10.5.sp,
                            letterSpacing = 0.8.sp,
                            color = Color(0xD9FFFBF4),
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }
                    Text(
                        text = dateLabel,
                        fontFamily = GoogleSansFamily,
                        fontSize = 10.5.sp,
                        color = Color(0xD4FFFBF4)
                    )
                }
            }

            // ROW 2: Quiet Ambient Bar moved directly underneath Top Header (enlarged!)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 34.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(bitmap = aqiDotBmp, contentDescription = "AQI", modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = aqiVal?.toString() ?: "--",
                    fontFamily = GoogleSansFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    style = MaterialTheme.typography.labelMedium.tabular(),
                    color = Color(0xFFF5FAFE)
                )
                Spacer(Modifier.width(12.dp))
                Image(bitmap = moonBmp, contentDescription = "Moon", modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "${moon.illuminationPct}%",
                    fontFamily = GoogleSansFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    style = MaterialTheme.typography.labelMedium.tabular(),
                    color = Color(0xFFF5FAFE)
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = ambientRight,
                    fontFamily = GoogleSansFamily,
                    fontSize = 13.5.sp,
                    color = Color(0xE8F4FBFF),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clickable(onClick = onRefresh),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = WedgeIcons.Refresh,
                        contentDescription = "Refresh",
                        tint = Color(0xD9FFFBF4),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // UNINTERRUPTED PANORAMIC 24H CELESTIAL OCEAN WINDOW
            Spacer(Modifier.weight(1f))

            // PUSH-UP FOCUS BLOCK (Always visible; compacts to 1 line when Letterboxd card expands!)
            Row(modifier = Modifier.fillMaxWidth().heightIn(min = 34.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${state.activeSlot.label.uppercase(Locale.US)}  ›",
                    fontFamily = GoogleSansFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 10.5.sp,
                    letterSpacing = 1.4.sp,
                    color = Color(0xD4FFE0A8),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onSelectSlot(CircadianEngine.nextSlot(state.activeSlot)) }
                        .padding(vertical = 8.dp)
                )
                Box(
                    modifier = Modifier
                        .widthIn(min = 38.dp)
                        .heightIn(min = 34.dp)
                        .clickable { onQuickCapture(SparkType.TASK) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "+",
                        fontFamily = GoogleSansFamily,
                        fontSize = 20.sp,
                        color = Color(0xE6FFFBF4)
                    )
                }
            }
            Spacer(Modifier.height(2.dp))
            when (state.activeSlot) {
                CircadianSlot.BRIEF -> {
                    val items = state.cache.briefItems.take(2)
                    if (items.isEmpty()) {
                        Text("Tap ↻ to load today's brief.", fontFamily = GoogleSansFamily, fontSize = 12.5.sp, color = Color(0xFFF7F6F2), maxLines = 1)
                    } else {
                        Text(items[0].title, fontFamily = GoogleSansFamily, fontWeight = FontWeight.Medium, fontSize = 12.5.sp, color = Color(0xFFF7F6F2), maxLines = if (state.movieExpanded) 1 else 2, overflow = TextOverflow.Ellipsis)
                        if (!state.movieExpanded && items.size > 1) {
                            Spacer(Modifier.height(2.dp))
                            Text(items[1].title, fontFamily = GoogleSansFamily, fontSize = 11.5.sp, color = Color(0xFFB8CCD8), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                CircadianSlot.TASKS -> {
                    val items = state.tasks.sortedBy { it.completed }.take(if (state.movieExpanded) 1 else 2)
                    if (items.isEmpty()) {
                        Text("Clear horizon — tap + to add.", fontFamily = GoogleSansFamily, fontSize = 12.5.sp, color = Color(0xFFF7F6F2), maxLines = 1)
                    } else {
                        items.forEachIndexed { idx, t ->
                            Text(
                                text = "${if (t.completed) "☑" else "○"}  ${t.text}",
                                fontFamily = GoogleSansFamily,
                                fontWeight = if (idx == 0) FontWeight.Medium else FontWeight.Normal,
                                fontSize = if (idx == 0) 12.5.sp else 11.5.sp,
                                color = if (idx == 0) Color(0xFFF7F6F2) else Color(0xFFB8CCD8),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                CircadianSlot.TONIGHT -> {
                    Text(
                        text = weather?.let { "Golden hour ${it.goldenHourLabel} · Sunset ${it.sunsetLabel}" } ?: "Golden hour syncing…",
                        fontFamily = GoogleSansFamily, fontWeight = FontWeight.Medium, fontSize = 12.5.sp, color = Color(0xFFF7F6F2), maxLines = 1
                    )
                    if (!state.movieExpanded) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = aqi?.let { "Air ${it.valueFor(state.settings.aqiScale)} · ${it.advice}" } ?: "",
                            fontFamily = GoogleSansFamily, fontSize = 11.5.sp, color = Color(0xFFB8CCD8), maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                CircadianSlot.NIGHT -> {
                    Text(
                        text = weather?.tomorrowHighC?.let { "Tomorrow ${weather.tomorrowLowC}° / ${it}°" } ?: "Forecast syncing…",
                        fontFamily = GoogleSansFamily, fontWeight = FontWeight.Medium, fontSize = 12.5.sp, color = Color(0xFFF7F6F2), maxLines = 1
                    )
                    if (!state.movieExpanded) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Full moon in ${moon.daysToFullMoon}d",
                            fontFamily = GoogleSansFamily, fontSize = 11.5.sp, color = Color(0xFFB8CCD8), maxLines = 1
                        )
                    }
                }
            }

            if (!state.movieExpanded) {
                Spacer(Modifier.height(10.dp))
                val badge = if (isWatch) "Watchlist · " else if (movie.onWatchlist && movie.inTheatres) "★ " else ""
                val rate = movie.letterboxdRating?.let { String.format(Locale.US, " · %.1f", it) }
                    ?: movie.rating?.let { String.format(Locale.US, " · %.1f", it) }.orEmpty()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 38.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onToggleMovieExpanded)
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Letterboxd 3-dot logo
                        Row(horizontalArrangement = Arrangement.spacedBy((-1.5).dp), modifier = Modifier.padding(end = 6.dp)) {
                            Box(Modifier.size(7.dp).clip(CircleShape).background(Color(0xFFFF8000)))
                            Box(Modifier.size(7.dp).clip(CircleShape).background(Color(0xFF00E054)))
                            Box(Modifier.size(7.dp).clip(CircleShape).background(Color(0xFF40BCF4)))
                        }
                        Text(
                            text = "$badge${movie.title}$rate",
                            fontFamily = GoogleSansFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.5.sp,
                            color = Color(0xFFE6F0F7),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Box(Modifier.widthIn(min = 34.dp).heightIn(min = 36.dp).clickable(onClick = onToggleMovieExpanded), contentAlignment = Alignment.Center) {
                        Text("▾", fontSize = 16.sp, color = Color(0xE0FFFBF4))
                    }
                    Box(Modifier.widthIn(min = 34.dp).heightIn(min = 36.dp).clickable(onClick = onToggleMoviesTab), contentAlignment = Alignment.Center) {
                        Text("⇄", fontSize = 15.sp, color = Color(0xB8FFFBF4))
                    }
                    Box(Modifier.widthIn(min = 34.dp).heightIn(min = 36.dp).clickable(onClick = onShuffleMovies), contentAlignment = Alignment.Center) {
                        Text("↻", fontSize = 15.sp, color = Color(0xB8FFFBF4))
                    }
                }
            } else {
                // Ultra-concise Expanded Letterboxd + IMDb Card (zero strip, info-dense!)
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth().heightIn(min = 34.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (isWatch) "LETTERBOXD · WATCHLIST" else "LETTERBOXD · THEATRES",
                        fontFamily = GoogleSansFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 10.sp,
                        letterSpacing = 1.4.sp,
                        color = Color(0xD4FFE0A8),
                        modifier = Modifier.weight(1f)
                    )
                    Box(Modifier.widthIn(min = 36.dp).heightIn(min = 34.dp).clickable(onClick = onToggleMoviesTab), contentAlignment = Alignment.Center) {
                        Text("⇄", fontSize = 15.sp, color = Color(0xE0FFFBF4))
                    }
                    Box(Modifier.widthIn(min = 36.dp).heightIn(min = 34.dp).clickable(onClick = onShuffleMovies), contentAlignment = Alignment.Center) {
                        Text("↻", fontSize = 15.sp, color = Color(0xE0FFFBF4))
                    }
                    Box(Modifier.widthIn(min = 36.dp).heightIn(min = 34.dp).clickable(onClick = onToggleMovieExpanded), contentAlignment = Alignment.Center) {
                        Text("▴", fontSize = 16.sp, color = Color(0xF0FFFBF4))
                    }
                }
                Spacer(Modifier.height(4.dp))
                // Single row: Title hyperlink ("The Lunchbox ↗") + inline Letterboxd & IMDb logos
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${movie.title} ↗",
                        fontFamily = GoogleSansFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        color = Color(0xFFFFFBF4),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    val lbScore = movie.letterboxdRating
                    if (lbScore != null) {
                        Spacer(Modifier.width(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy((-1.5).dp)) {
                            Box(Modifier.size(7.dp).clip(CircleShape).background(Color(0xFFFF8000)))
                            Box(Modifier.size(7.dp).clip(CircleShape).background(Color(0xFF00E054)))
                            Box(Modifier.size(7.dp).clip(CircleShape).background(Color(0xFF40BCF4)))
                        }
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = String.format(Locale.US, "%.1f", lbScore),
                            fontFamily = GoogleSansFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.sp,
                            style = MaterialTheme.typography.labelMedium.tabular(),
                            color = Color(0xFFFFFBF4)
                        )
                    }
                    val imdbScore = movie.imdbRating ?: movie.rating
                    if (imdbScore != null) {
                        Spacer(Modifier.width(8.dp))
                        Image(
                            bitmap = imdbBadgeBmp,
                            contentDescription = "IMDb",
                            modifier = Modifier.width(24.dp).height(11.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = String.format(Locale.US, "%.1f", imdbScore),
                            fontFamily = GoogleSansFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.sp,
                            style = MaterialTheme.typography.labelMedium.tabular(),
                            color = Color(0xFFFFFBF4)
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = movie.overview.ifBlank { "Tap to view full synopsis and reviews on Letterboxd." },
                    fontFamily = GoogleSansFamily,
                    fontSize = 10.5.sp,
                    lineHeight = 14.sp,
                    color = Color(0xFFE6F0F7),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                val credits = buildList {
                    if (movie.director.isNotBlank()) add("Dir. ${movie.director}")
                    if (movie.cast.isNotEmpty()) add(movie.cast.take(2).joinToString(", "))
                    if (movie.year.isNotBlank()) add(movie.year)
                    if (movie.runtimeMin != null) add("${movie.runtimeMin}m")
                }.joinToString(" · ")
                if (credits.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = credits,
                        fontFamily = GoogleSansFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 10.sp,
                        color = Color(0xFFB8CFE0),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun BehindTempWeatherScene(kind: WeatherAnimKind, modifier: Modifier = Modifier) {
    var timeSec by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        val start = withFrameNanos { it }
        while (true) {
            withFrameNanos { now -> timeSec = (now - start) / 1_000_000_000f }
        }
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        when (kind) {
            WeatherAnimKind.CLEAR_DAY -> {
                val pulse = 0.85f + 0.15f * sin(timeSec * 0.9f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x40FFF5CC), Color.Transparent),
                        center = Offset(w * 0.24f, h * 0.44f),
                        radius = h * 0.62f * pulse
                    ),
                    radius = h * 0.62f * pulse,
                    center = Offset(w * 0.24f, h * 0.44f)
                )
            }
            WeatherAnimKind.CLEAR_NIGHT -> {
                listOf(0.18f to 0.22f, 0.48f to 0.16f, 0.72f to 0.36f, 0.34f to 0.72f, 0.85f to 0.62f).forEachIndexed { i, (fx, fy) ->
                    val tw = 0.3f + 0.7f * (0.5f + 0.5f * sin(timeSec * (1.1f + i * 0.3f) + i))
                    drawRect(
                        color = Color(0xFFDCEBFA).copy(alpha = 0.55f * tw),
                        topLeft = Offset(fx * w, fy * h),
                        size = Size(2.dp.toPx(), 2.dp.toPx())
                    )
                }
            }
            WeatherAnimKind.PARTLY_CLOUDY, WeatherAnimKind.OVERCAST -> {
                val c1x = ((timeSec * 0.045f) % 1.3f - 0.15f) * w
                val c2x = ((timeSec * 0.065f + 0.55f) % 1.3f - 0.15f) * w
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.22f), Color.Transparent),
                        center = Offset(c1x, h * 0.28f),
                        radius = h * 0.56f
                    ),
                    radius = h * 0.56f,
                    center = Offset(c1x, h * 0.28f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.18f), Color.Transparent),
                        center = Offset(c2x, h * 0.62f),
                        radius = h * 0.48f
                    ),
                    radius = h * 0.48f,
                    center = Offset(c2x, h * 0.62f)
                )
            }
            WeatherAnimKind.RAIN -> {
                val cloudX = w * 0.34f + sin(timeSec * 0.5f) * 8f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFDCEBFA).copy(alpha = 0.28f), Color.Transparent),
                        center = Offset(cloudX, h * 0.20f),
                        radius = h * 0.58f
                    ),
                    radius = h * 0.58f,
                    center = Offset(cloudX, h * 0.20f)
                )
                for (i in 0 until 10) {
                    val p = (i * 0.13f + timeSec * 0.58f) % 1f
                    val rx = (i % 5) * (w * 0.16f) + 12f - p * 12f
                    val ry = h * 0.28f + p * h * 0.72f
                    drawLine(
                        color = Color(0xFFCFE6F7).copy(alpha = 0.52f * (1f - p * 0.3f)),
                        start = Offset(rx, ry),
                        end = Offset(rx - 5f, ry + 13f),
                        strokeWidth = 1.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
            WeatherAnimKind.HAZE_FOG -> {
                val dx1 = cos(timeSec * 0.45f) * 10f
                val dx2 = sin(timeSec * 0.38f) * 12f
                drawLine(Color(0xFFF4EBD9).copy(alpha = 0.26f), Offset(6f + dx1, h * 0.30f), Offset(w * 0.72f + dx1, h * 0.30f), strokeWidth = 5.dp.toPx(), cap = StrokeCap.Round)
                drawLine(Color(0xFFE8D7B9).copy(alpha = 0.20f), Offset(18f + dx2, h * 0.62f), Offset(w * 0.90f + dx2, h * 0.62f), strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round)
            }
        }
    }
}

@Composable
private fun AiRadarPreviewCard(
    state: WedgeItUiState,
    celestial: CelestialState,
    onDismiss: () -> Unit,
    onRefresh: () -> Unit
) {
    val drops = state.cache.radarDrops.filterNot { it.id in state.dismissedRadarIds }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(124.dp)
            .clip(RoundedCornerShape(24.dp))
    ) {
        TidalWaveMiniCanvas(celestial = celestial, horizonFraction = 0.48f, dotCount = 30, modifier = Modifier.fillMaxSize())
        Box(modifier = Modifier.fillMaxSize().background(Color(0x55040F1C)))
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (drops.isEmpty()) "RADAR" else "DROP · ${drops.first().tag}",
                    fontFamily = GeistFamily, fontSize = 9.5.sp, letterSpacing = 1.6.sp, color = Color(0xCCFFE0A8),
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = if (drops.isEmpty()) "↻" else "Quiet",
                    fontFamily = GeistFamily, fontSize = 11.sp, color = Color(0xFFFFFBF4),
                    modifier = Modifier.clickable { if (drops.isEmpty()) onRefresh() else onDismiss() }
                )
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = drops.firstOrNull()?.title ?: "All quiet",
                fontFamily = OutfitFamily,
                fontWeight = if (drops.isEmpty()) FontWeight.Light else FontWeight.Medium,
                fontSize = if (drops.isEmpty()) 25.sp else 16.sp,
                color = Color(0xFFFFFBF4), maxLines = 2, overflow = TextOverflow.Ellipsis
            )
            Text(
                text = drops.firstOrNull()?.source ?: "OpenAI · Android Dev",
                fontFamily = GeistFamily, fontSize = 10.5.sp, color = Color(0xC2FFFBF4), maxLines = 1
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
    Box(modifier = Modifier.fillMaxWidth().height(172.dp).clip(RoundedCornerShape(24.dp))) {
        Image(bitmap = frameBmp, contentDescription = movie.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        Text(
            text = "↻",
            color = Color(0xFFFFFBF4),
            fontSize = 14.sp,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp)
                .clip(CircleShape)
                .background(Color(0x44040F1C))
                .clickable(onClick = onShuffle)
                .padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun SparkVaultPreviewCard(
    state: WedgeItUiState,
    celestial: CelestialState,
    onQuickCapture: (SparkType) -> Unit
) {
    Box(modifier = Modifier.fillMaxWidth().height(126.dp).clip(RoundedCornerShape(24.dp))) {
        TidalWaveMiniCanvas(celestial = celestial, horizonFraction = 0.48f, dotCount = 26, modifier = Modifier.fillMaxSize())
        Box(modifier = Modifier.fillMaxSize().background(Color(0x55040F1C)))
        Column(modifier = Modifier.fillMaxSize().padding(15.dp)) {
            Text("SPARKS", fontFamily = GeistFamily, fontSize = 9.5.sp, letterSpacing = 1.6.sp, color = Color(0xCCFFE0A8))
            Spacer(Modifier.height(5.dp))
            Text(
                text = state.sparks.firstOrNull()?.text ?: "Clear horizon — capture a spark",
                fontFamily = GeistFamily, fontSize = 12.sp, color = Color(0xFFFFFBF4), maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SparkType.entries.forEach { t ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0x2EFFFFFF))
                            .clickable { onQuickCapture(t) }
                            .padding(vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("+ ${t.label}", fontFamily = GeistFamily, fontSize = 11.sp, color = Color(0xFFFFFBF4))
                    }
                }
            }
        }
    }
}
