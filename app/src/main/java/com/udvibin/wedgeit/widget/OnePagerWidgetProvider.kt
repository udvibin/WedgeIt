package com.udvibin.wedgeit.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.udvibin.wedgeit.R
import com.udvibin.wedgeit.WedgeItApp
import com.udvibin.wedgeit.domain.CelestialEngine
import com.udvibin.wedgeit.domain.CircadianEngine
import com.udvibin.wedgeit.domain.CircadianSlot
import com.udvibin.wedgeit.domain.CuratedFallbackMovies
import com.udvibin.wedgeit.domain.MoonPhaseCalculator
import com.udvibin.wedgeit.domain.MoviesTab
import com.udvibin.wedgeit.domain.ResolvedMood
import com.udvibin.wedgeit.domain.SparkType
import com.udvibin.wedgeit.domain.TidalMood
import com.udvibin.wedgeit.domain.WeatherAnimKind
import com.udvibin.wedgeit.domain.mapWeatherToAnimKind
import com.udvibin.wedgeit.domain.weatherCodeToShortWord
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

class OnePagerWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as? WedgeItApp
        when (intent.action) {
            ACTION_REFRESH -> handleAsync { app?.container?.refreshAll(force = true) }
            ACTION_CYCLE_SLOT -> handleAsync { app?.container?.cycleOnePagerSlot() }
            ACTION_TOGGLE_MOVIES -> handleAsync { app?.container?.toggleMoviesTab() }
            ACTION_SHUFFLE_MOVIES -> handleAsync { app?.container?.shuffleMovies() }
            ACTION_TOGGLE_MOVIE_EXPAND -> handleAsync { app?.container?.toggleMovieExpanded() }
            else -> super.onReceive(context, intent)
        }
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        if (ids.isEmpty()) return
        val pending = goAsync()
        scope.launch {
            try {
                updateWidgets(context, manager, ids)
            } finally {
                pending.finish()
            }
        }
    }

    private fun handleAsync(block: suspend () -> Unit) {
        val pending = goAsync()
        scope.launch {
            try {
                block()
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_REFRESH = "com.udvibin.wedgeit.ONE_PAGER_REFRESH"
        const val ACTION_CYCLE_SLOT = "com.udvibin.wedgeit.ONE_PAGER_CYCLE_SLOT"
        const val ACTION_TOGGLE_MOVIES = "com.udvibin.wedgeit.ONE_PAGER_TOGGLE_MOVIES"
        const val ACTION_SHUFFLE_MOVIES = "com.udvibin.wedgeit.ONE_PAGER_SHUFFLE_MOVIES"
        const val ACTION_TOGGLE_MOVIE_EXPAND = "com.udvibin.wedgeit.ONE_PAGER_TOGGLE_MOVIE_EXPAND"

        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        suspend fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, OnePagerWidgetProvider::class.java))
            if (ids.isEmpty()) return
            updateWidgets(context, manager, ids)
        }

        private suspend fun updateWidgets(context: Context, manager: AppWidgetManager, ids: IntArray) {
            val app = context.applicationContext as? WedgeItApp ?: return
            val persisted = app.container.store.getCurrent()
            val settings = persisted.settings
            val cache = persisted.cache
            val now = System.currentTimeMillis()
            val weather = cache.weather
            val aqi = cache.aqi
            val aqiVal = aqi?.valueFor(settings.aqiScale)
            val moon = MoonPhaseCalculator.calculate(now)

            // ALWAYS compute live real-time 24-hour solar/lunar sky so night shows real moon phase!
            val celestial = CelestialEngine.compute(
                epochMs = now,
                sunriseEpochMs = weather?.sunriseEpochMs,
                sunsetEpochMs = weather?.sunsetEpochMs,
                moon = moon,
                aqiValue = aqiVal,
                weatherCode = weather?.weatherCode ?: 0,
                forcedMood = TidalMood.AUTO
            )
            val activeSlot = CircadianEngine.resolveSlot(
                now,
                settings.circadianAutoSwitch,
                persisted.slotOverride
            )

            // Compact Canvas bitmaps (under Binder 1 MB limit)
            val skyBmp = TidalCanvasRenderer.renderCelestialBackdrop(celestial, moon, 340, 440)
            val aqiDotBmp = TidalCanvasRenderer.renderAqiDot(aqiVal, 24)
            val moonBmp = TidalCanvasRenderer.renderMoonPhase(moon, celestial.waveAvdTier, 44)

            val cardBg = when (celestial.waveAvdTier) {
                ResolvedMood.SUMMER_DAY -> R.drawable.bg_tidal_card_day
                ResolvedMood.GOLDEN_HOUR -> R.drawable.bg_tidal_card_golden
                ResolvedMood.MIDNIGHT_TIDE -> R.drawable.bg_tidal_card_midnight
            }

            val rv = RemoteViews(context.packageName, R.layout.widget_one_pager)
            rv.setInt(R.id.one_pager_root, "setBackgroundResource", cardBg)
            rv.setImageViewBitmap(R.id.iv_tidal_backdrop, skyBmp)
            rv.setImageViewBitmap(R.id.iv_aqi_dot, aqiDotBmp)
            rv.setImageViewBitmap(R.id.iv_moon_phase, moonBmp)

            // Smooth translucent Tidal Wave ocean swell AVD
            rv.setViewVisibility(R.id.pb_ocean_day, if (celestial.waveAvdTier == ResolvedMood.SUMMER_DAY) View.VISIBLE else View.GONE)
            rv.setViewVisibility(R.id.pb_ocean_golden, if (celestial.waveAvdTier == ResolvedMood.GOLDEN_HOUR) View.VISIBLE else View.GONE)
            rv.setViewVisibility(R.id.pb_ocean_night, if (celestial.waveAvdTier == ResolvedMood.MIDNIGHT_TIDE) View.VISIBLE else View.GONE)

            // Centered behind-temperature animated weather symbol
            val animKind = if (weather != null) {
                mapWeatherToAnimKind(weather.weatherCode, celestial.isDaylight, aqiVal)
            } else if (celestial.isDaylight) WeatherAnimKind.CLEAR_DAY else WeatherAnimKind.CLEAR_NIGHT

            rv.setViewVisibility(R.id.pb_scene_clear_day, if (animKind == WeatherAnimKind.CLEAR_DAY) View.VISIBLE else View.GONE)
            rv.setViewVisibility(R.id.pb_scene_clear_night, if (animKind == WeatherAnimKind.CLEAR_NIGHT) View.VISIBLE else View.GONE)
            rv.setViewVisibility(
                R.id.pb_scene_cloudy,
                if (animKind == WeatherAnimKind.PARTLY_CLOUDY || animKind == WeatherAnimKind.OVERCAST) View.VISIBLE else View.GONE
            )
            rv.setViewVisibility(R.id.pb_scene_rain, if (animKind == WeatherAnimKind.RAIN) View.VISIBLE else View.GONE)
            rv.setViewVisibility(R.id.pb_scene_haze, if (animKind == WeatherAnimKind.HAZE_FOG) View.VISIBLE else View.GONE)

            // Row 1: Temp (launcher-proof Google Sans TTF bitmap) + High/Low + Condition Word · City
            val city = weather?.cityName ?: settings.manualCityName
            val condWord = weather?.let { weatherCodeToShortWord(it.weatherCode) } ?: "Syncing"
            val tempText = weather?.let { "${it.currentTempC}°" } ?: "--°"
            rv.setImageViewBitmap(
                R.id.iv_temp_hero,
                TidalCanvasRenderer.renderTextBitmap(
                    context = context,
                    text = tempText,
                    fontResId = R.font.google_sans_regular,
                    textSizeSp = 42f,
                    letterSpacing = -0.02f,
                    maxWidthPx = 440
                )
            )
            rv.setTextViewText(
                R.id.tv_temp_hl,
                weather?.let { "↑${it.highC}°\n↓${it.lowC}°" } ?: "↑--°\n↓--°"
            )
            rv.setTextViewText(R.id.tv_city_condition, "$condWord · $city")

            rv.setOnClickPendingIntent(R.id.btn_weather, WidgetIntents.openWeather(context, 101))
            rv.setOnClickPendingIntent(R.id.btn_clock, WidgetIntents.openAlarms(context, 102))

            // Row 2: Ambient AQI · Moon · Calendar/Solar · Refresh
            rv.setTextViewText(R.id.tv_aqi_inline, aqiVal?.toString() ?: "--")
            rv.setTextViewText(R.id.tv_moon_pct, "${moon.illuminationPct}%")
            rv.setInt(R.id.btn_refresh_one_pager, "setColorFilter", 0xB3FFFBF4.toInt())

            val nextEvent = cache.upcomingEvents.firstOrNull { it.endEpochMs >= now }
            if (nextEvent != null) {
                val eventLabel = if (nextEvent.isAllDay) nextEvent.title else "${nextEvent.timeLabel} · ${nextEvent.title}"
                rv.setTextViewText(R.id.tv_next_event, eventLabel)
                rv.setOnClickPendingIntent(R.id.tv_next_event, WidgetIntents.openCalendar(context, nextEvent.id, nextEvent.startEpochMs, 108))
            } else {
                val solarText = when {
                    weather == null -> "Solar cycle"
                    celestial.isDaylight -> "Sunset ${weather.sunsetLabel}"
                    else -> "Sunrise ${weather.sunriseLabel}"
                }
                rv.setTextViewText(R.id.tv_next_event, solarText)
                rv.setOnClickPendingIntent(R.id.tv_next_event, WidgetIntents.openCalendar(context, null, now, 108))
            }

            rv.setOnClickPendingIntent(R.id.iv_aqi_dot, WidgetIntents.openMain(context, 103, "HUB"))
            rv.setOnClickPendingIntent(R.id.tv_aqi_inline, WidgetIntents.openMain(context, 103, "HUB"))
            rv.setOnClickPendingIntent(R.id.iv_moon_phase, WidgetIntents.openMain(context, 104, "HUB"))
            rv.setOnClickPendingIntent(R.id.tv_moon_pct, WidgetIntents.openMain(context, 104, "HUB"))
            rv.setOnClickPendingIntent(
                R.id.btn_refresh_one_pager,
                WidgetIntents.broadcast(context, OnePagerWidgetProvider::class.java, ACTION_REFRESH, 105)
            )

            // Resolve active movie
            val isWatchlistTab = persisted.activeMoviesTab == MoviesTab.WATCHLIST
            val combinedWatchlist = (persisted.customWatchlist + cache.letterboxdWatchlist)
            val pool = if (isWatchlistTab) {
                combinedWatchlist.ifEmpty { CuratedFallbackMovies }
            } else {
                cache.theatreMovies.ifEmpty { combinedWatchlist.ifEmpty { CuratedFallbackMovies } }
            }
            val movie = pool[persisted.moviesShuffleSeed.coerceAtLeast(0) % pool.size]
            val expanded = persisted.movieExpanded

            // ALWAYS populate the Focus Block — pushes upward cleanly (1 compact line when expanded!)
            rv.setOnClickPendingIntent(
                R.id.tv_slot_header,
                WidgetIntents.broadcast(context, OnePagerWidgetProvider::class.java, ACTION_CYCLE_SLOT, 106)
            )
            rv.setOnClickPendingIntent(
                R.id.btn_middle_add,
                WidgetIntents.openQuickCapture(context, SparkType.TASK, 107)
            )
            rv.setInt(R.id.tv_mid_row_0, "setMaxLines", if (expanded) 1 else 2)
            rv.setTextViewText(R.id.tv_mid_row_0, "")
            rv.setTextViewText(R.id.tv_mid_row_1, "")

            when (activeSlot) {
                CircadianSlot.BRIEF -> {
                    rv.setTextViewText(R.id.tv_slot_header, "BRIEF  ›")
                    val items = cache.briefItems.take(2)
                    if (items.isEmpty()) {
                        rv.setTextViewText(R.id.tv_mid_row_0, "Tap ↻ to load today's brief.")
                        rv.setOnClickPendingIntent(R.id.tv_mid_row_0, WidgetIntents.openMain(context, 110, "HUB"))
                    } else {
                        rv.setTextViewText(R.id.tv_mid_row_0, items[0].title)
                        rv.setOnClickPendingIntent(R.id.tv_mid_row_0, WidgetIntents.openUrl(context, items[0].url, 110))
                        if (items.size > 1) {
                            rv.setTextViewText(R.id.tv_mid_row_1, items[1].title)
                            rv.setOnClickPendingIntent(R.id.tv_mid_row_1, WidgetIntents.openUrl(context, items[1].url, 111))
                        }
                    }
                }
                CircadianSlot.TASKS -> {
                    rv.setTextViewText(R.id.tv_slot_header, "TASKS  ›")
                    val items = persisted.tasks.sortedBy { it.completed }.take(2)
                    if (items.isEmpty()) {
                        rv.setTextViewText(R.id.tv_mid_row_0, "Clear horizon — tap + to add.")
                    } else {
                        items.forEachIndexed { idx, task ->
                            val rowId = if (idx == 0) R.id.tv_mid_row_0 else R.id.tv_mid_row_1
                            val mark = if (task.completed) "☑" else "○"
                            rv.setTextViewText(rowId, "$mark  ${task.text}")
                            rv.setOnClickPendingIntent(rowId, WidgetIntents.openMain(context, 120 + idx, "HUB"))
                        }
                    }
                }
                CircadianSlot.TONIGHT -> {
                    rv.setTextViewText(R.id.tv_slot_header, "TONIGHT  ›")
                    val golden = weather?.let { "Golden hour ${it.goldenHourLabel} · Sunset ${it.sunsetLabel}" }
                        ?: "Golden hour syncing…"
                    val second = aqi?.let { "Air ${it.valueFor(settings.aqiScale)} · ${it.advice}" } ?: ""
                    rv.setTextViewText(R.id.tv_mid_row_0, golden)
                    rv.setTextViewText(R.id.tv_mid_row_1, second)
                    rv.setOnClickPendingIntent(R.id.tv_mid_row_0, WidgetIntents.openMain(context, 130, "HUB"))
                }
                CircadianSlot.NIGHT -> {
                    rv.setTextViewText(R.id.tv_slot_header, "NIGHT  ›")
                    val tomLine = if (weather?.tomorrowHighC != null && weather.tomorrowLowC != null) {
                        "Tomorrow ${weather.tomorrowLowC}° / ${weather.tomorrowHighC}°"
                    } else "Forecast syncing…"
                    val alarmEpoch = app.container.syncRepository.readNextAlarmEpochMs() ?: cache.nextAlarmEpochMs
                    val alarmLine = if (alarmEpoch != null) {
                        val fmt = DateTimeFormatter.ofPattern("EEE h:mm a", Locale.US)
                        "Alarm ${Instant.ofEpochMilli(alarmEpoch).atZone(ZoneId.systemDefault()).format(fmt)}"
                    } else "Full moon in ${moon.daysToFullMoon}d"
                    rv.setTextViewText(R.id.tv_mid_row_0, tomLine)
                    rv.setTextViewText(R.id.tv_mid_row_1, alarmLine)
                    rv.setOnClickPendingIntent(R.id.tv_mid_row_1, WidgetIntents.openAlarms(context, 141))
                }
            }
            rv.setViewVisibility(R.id.tv_mid_row_1, if (expanded) View.GONE else View.VISIBLE)

            // Toggle collapsed whisper row vs ultra-concise expanded Letterboxd/IMDb card
            rv.setViewVisibility(R.id.iv_ocean_wash, if (expanded) View.GONE else View.VISIBLE)
            rv.setViewVisibility(R.id.iv_ocean_wash_tall, if (expanded) View.VISIBLE else View.GONE)
            rv.setViewVisibility(R.id.row_movie_collapsed, if (expanded) View.GONE else View.VISIBLE)
            rv.setViewVisibility(R.id.panel_movie_expanded, if (expanded) View.VISIBLE else View.GONE)

            if (!expanded) {
                val badge = if (isWatchlistTab) "Watchlist · " else if (movie.onWatchlist && movie.inTheatres) "★ " else ""
                val displayRate = movie.letterboxdRating?.let { String.format(Locale.US, " · %.1f", it) }
                    ?: movie.rating?.let { String.format(Locale.US, " · %.1f", it) }.orEmpty()
                rv.setTextViewText(R.id.tv_movie_0, "$badge${movie.title}$displayRate")

                val expandIntent = WidgetIntents.broadcast(context, OnePagerWidgetProvider::class.java, ACTION_TOGGLE_MOVIE_EXPAND, 170)
                rv.setOnClickPendingIntent(R.id.iv_collapsed_lb_logo, expandIntent)
                rv.setOnClickPendingIntent(R.id.tv_movie_0, expandIntent)
                rv.setOnClickPendingIntent(R.id.btn_movie_expand, expandIntent)
                rv.setOnClickPendingIntent(
                    R.id.btn_toggle_movies_tab,
                    WidgetIntents.broadcast(context, OnePagerWidgetProvider::class.java, ACTION_TOGGLE_MOVIES, 150)
                )
                rv.setOnClickPendingIntent(
                    R.id.btn_shuffle_movies,
                    WidgetIntents.broadcast(context, OnePagerWidgetProvider::class.java, ACTION_SHUFFLE_MOVIES, 151)
                )
            } else {
                rv.setTextViewText(
                    R.id.tv_inline_cinema_kicker,
                    if (isWatchlistTab) "LETTERBOXD · WATCHLIST" else "LETTERBOXD · THEATRES"
                )
                // Title itself is the Letterboxd / ticketing hyperlink in crisp Google Sans SemiBold
                rv.setImageViewBitmap(
                    R.id.iv_inline_movie_title,
                    TidalCanvasRenderer.renderTextBitmap(
                        context = context,
                        text = "${movie.title} ↗",
                        fontResId = R.font.google_sans_semibold,
                        textSizeSp = 17f,
                        letterSpacing = -0.01f,
                        maxWidthPx = 440
                    )
                )

                val lbScore = movie.letterboxdRating
                if (lbScore != null) {
                    rv.setViewVisibility(R.id.iv_inline_lb_logo, View.VISIBLE)
                    rv.setViewVisibility(R.id.tv_inline_lb_rating, View.VISIBLE)
                    rv.setTextViewText(R.id.tv_inline_lb_rating, String.format(Locale.US, "%.1f", lbScore))
                } else {
                    rv.setViewVisibility(R.id.iv_inline_lb_logo, View.GONE)
                    rv.setViewVisibility(R.id.tv_inline_lb_rating, View.GONE)
                }

                val imdbScore = movie.imdbRating ?: movie.rating
                if (imdbScore != null) {
                    rv.setViewVisibility(R.id.iv_inline_imdb_logo, View.VISIBLE)
                    rv.setViewVisibility(R.id.tv_inline_imdb_rating, View.VISIBLE)
                    rv.setImageViewBitmap(R.id.iv_inline_imdb_logo, TidalCanvasRenderer.renderImdbBadgeBitmap())
                    rv.setTextViewText(R.id.tv_inline_imdb_rating, String.format(Locale.US, "%.1f", imdbScore))
                } else {
                    rv.setViewVisibility(R.id.iv_inline_imdb_logo, View.GONE)
                    rv.setViewVisibility(R.id.tv_inline_imdb_rating, View.GONE)
                }

                rv.setTextViewText(
                    R.id.tv_inline_movie_synopsis,
                    movie.overview.ifBlank { "Tap to view full synopsis and reviews on Letterboxd." }
                )

                val credits = buildList {
                    if (movie.director.isNotBlank()) add("Dir. ${movie.director}")
                    if (movie.cast.isNotEmpty()) add(movie.cast.take(2).joinToString(", "))
                    if (movie.year.isNotBlank()) add(movie.year)
                    if (movie.runtimeMin != null) add("${movie.runtimeMin}m")
                }.joinToString(" · ")
                rv.setViewVisibility(R.id.tv_inline_movie_credits, if (credits.isNotEmpty()) View.VISIBLE else View.GONE)
                rv.setTextViewText(R.id.tv_inline_movie_credits, credits)

                val openMovieIntent = WidgetIntents.openMovie(context, movie, settings.ticketingApp, settings.manualCityName, isWatchlistTab, 160)
                rv.setOnClickPendingIntent(R.id.iv_inline_movie_title, openMovieIntent)
                rv.setOnClickPendingIntent(R.id.tv_inline_movie_synopsis, openMovieIntent)
                rv.setOnClickPendingIntent(R.id.tv_inline_movie_credits, openMovieIntent)
                rv.setOnClickPendingIntent(
                    R.id.btn_inline_toggle_tab,
                    WidgetIntents.broadcast(context, OnePagerWidgetProvider::class.java, ACTION_TOGGLE_MOVIES, 152)
                )
                rv.setOnClickPendingIntent(
                    R.id.btn_inline_next,
                    WidgetIntents.broadcast(context, OnePagerWidgetProvider::class.java, ACTION_SHUFFLE_MOVIES, 153)
                )
                rv.setOnClickPendingIntent(
                    R.id.btn_inline_collapse,
                    WidgetIntents.broadcast(context, OnePagerWidgetProvider::class.java, ACTION_TOGGLE_MOVIE_EXPAND, 171)
                )
            }

            manager.updateAppWidget(ids, rv)
        }
    }
}
