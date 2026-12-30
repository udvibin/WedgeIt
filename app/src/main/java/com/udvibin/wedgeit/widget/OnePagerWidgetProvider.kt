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
import com.udvibin.wedgeit.domain.CircadianEngine
import com.udvibin.wedgeit.domain.CircadianSlot
import com.udvibin.wedgeit.domain.CuratedFallbackMovies
import com.udvibin.wedgeit.domain.MoonPhaseCalculator
import com.udvibin.wedgeit.domain.MoviesTab
import com.udvibin.wedgeit.domain.ResolvedMood
import com.udvibin.wedgeit.domain.SparkType
import com.udvibin.wedgeit.domain.WeatherKind
import com.udvibin.wedgeit.domain.mapWeatherCodeToKind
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
            ACTION_REFRESH -> handleAsync {
                app?.container?.refreshAll(force = true)
            }
            ACTION_CYCLE_SLOT -> handleAsync {
                app?.container?.cycleOnePagerSlot()
            }
            ACTION_TOGGLE_MOVIES -> handleAsync {
                app?.container?.toggleMoviesTab()
            }
            ACTION_SHUFFLE_MOVIES -> handleAsync {
                app?.container?.shuffleMovies()
            }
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
            val moon = MoonPhaseCalculator.calculate(now)

            val mood = CircadianEngine.resolveMood(
                settings.tidalMood,
                now,
                weather?.sunriseEpochMs,
                weather?.sunsetEpochMs
            )
            val activeSlot = CircadianEngine.resolveSlot(
                now,
                settings.circadianAutoSwitch,
                persisted.slotOverride
            )

            val isDark = mood == ResolvedMood.MIDNIGHT_TIDE
            val primaryText = if (isDark) 0xFFF4EFE6.toInt() else 0xFF162933.toInt()
            val secondaryText = if (isDark) 0xFFA9BEC6.toInt() else 0xFF4A626D.toInt()
            val subcardBg = if (isDark) R.drawable.bg_tidal_subcard_dark else R.drawable.bg_tidal_subcard_light
            val pillBg = if (isDark) R.drawable.bg_tidal_pill_dark else R.drawable.bg_tidal_pill_light
            val cardBg = when (mood) {
                ResolvedMood.SUMMER_DAY -> R.drawable.bg_tidal_card_day
                ResolvedMood.GOLDEN_HOUR -> R.drawable.bg_tidal_card_golden
                ResolvedMood.MIDNIGHT_TIDE -> R.drawable.bg_tidal_card_midnight
            }

            // Render compact Canvas bitmaps once per batch
            val backdropBmp = TidalCanvasRenderer.renderTidalBackdrop(420, 560, mood)
            val aqiVal = aqi?.valueFor(settings.aqiScale)
            val aqiGaugeBmp = TidalCanvasRenderer.renderAqiGauge(aqiVal, mood)
            val moonBmp = TidalCanvasRenderer.renderMoonPhase(moon, mood)

            val rv = RemoteViews(context.packageName, R.layout.widget_one_pager)
            rv.setInt(R.id.one_pager_root, "setBackgroundResource", cardBg)
            rv.setImageViewBitmap(R.id.iv_tidal_backdrop, backdropBmp)
            rv.setImageViewBitmap(R.id.iv_aqi_gauge, aqiGaugeBmp)
            rv.setImageViewBitmap(R.id.iv_moon_phase, moonBmp)

            // Apply mood backgrounds & ink
            for (subId in intArrayOf(R.id.row_status_strip, R.id.card_middle_slot, R.id.card_movies)) {
                rv.setInt(subId, "setBackgroundResource", subcardBg)
            }
            for (pId in intArrayOf(R.id.btn_cycle_slot, R.id.btn_toggle_movies_tab, R.id.btn_shuffle_movies, R.id.btn_refresh_one_pager)) {
                rv.setInt(pId, "setBackgroundResource", pillBg)
            }

            val weatherKind = if (weather != null) {
                mapWeatherCodeToKind(weather.weatherCode, weather.isDay)
            } else if (isDark) WeatherKind.NIGHT else WeatherKind.SUN
            rv.setViewVisibility(R.id.pb_weather_sun, if (weatherKind == WeatherKind.SUN) View.VISIBLE else View.GONE)
            rv.setViewVisibility(R.id.pb_weather_clouds, if (weatherKind == WeatherKind.CLOUDS) View.VISIBLE else View.GONE)
            rv.setViewVisibility(R.id.pb_weather_rain, if (weatherKind == WeatherKind.RAIN) View.VISIBLE else View.GONE)
            rv.setViewVisibility(R.id.pb_weather_night, if (weatherKind == WeatherKind.NIGHT) View.VISIBLE else View.GONE)

            // Band 1: Weather & Clock
            val city = weather?.cityName ?: settings.manualCityName
            rv.setTextViewText(R.id.tv_temp, weather?.let { "${it.currentTempC}°" } ?: "--°")
            rv.setTextViewText(
                R.id.tv_city_condition,
                if (weather != null) "${weather.cityName} · ${weather.conditionLabel}" else "$city · Syncing"
            )
            val nextStr = weather?.nextHours?.take(3)
                ?.joinToString("  ") { "${it.label} ${it.tempC}°" }
                ?.ifBlank { "H ${weather.highC}° · L ${weather.lowC}°" }
                ?: "Tap ↻ to fetch live forecast"
            rv.setTextViewText(R.id.tv_next_hours, nextStr)

            rv.setTextColor(R.id.tv_temp, primaryText)
            rv.setTextColor(R.id.tv_city_condition, primaryText)
            rv.setTextColor(R.id.tv_next_hours, secondaryText)
            rv.setTextColor(R.id.tc_clock, primaryText)
            rv.setTextColor(R.id.tc_date, secondaryText)

            rv.setOnClickPendingIntent(R.id.btn_weather, WidgetIntents.openWeather(context, 101))
            rv.setOnClickPendingIntent(R.id.btn_clock, WidgetIntents.openAlarms(context, 102))

            // Band 2: AQI + Moon + Golden Hour + Refresh
            val aqiLabel = if (aqi != null) {
                "${if (settings.aqiScale.name.startsWith("IN")) "NAQI" else "AQI"} ${aqi.valueFor(settings.aqiScale)} · ${aqi.categoryFor(settings.aqiScale)}"
            } else "AQI --"
            rv.setTextViewText(R.id.tv_aqi_title, aqiLabel)
            rv.setTextViewText(R.id.tv_golden_hour, weather?.let { "Golden hr ${it.goldenHourLabel}" } ?: "Golden hr --")
            rv.setTextViewText(R.id.tv_moon_name, moon.phaseName.substringBefore(' '))
            rv.setTextViewText(R.id.tv_moon_pct, "${moon.illuminationPct}% lit")
            rv.setTextColor(R.id.tv_aqi_title, primaryText)
            rv.setTextColor(R.id.tv_golden_hour, secondaryText)
            rv.setTextColor(R.id.tv_moon_name, primaryText)
            rv.setTextColor(R.id.tv_moon_pct, secondaryText)
            rv.setInt(R.id.btn_refresh_one_pager, "setColorFilter", primaryText)

            rv.setOnClickPendingIntent(R.id.btn_aqi, WidgetIntents.openMain(context, 103, "HUB"))
            rv.setOnClickPendingIntent(R.id.btn_moon, WidgetIntents.openMain(context, 104, "HUB"))
            rv.setOnClickPendingIntent(
                R.id.btn_refresh_one_pager,
                WidgetIntents.broadcast(context, OnePagerWidgetProvider::class.java, ACTION_REFRESH, 105)
            )

            // Band 3: Circadian Middle Slot
            rv.setTextColor(R.id.tv_slot_header, secondaryText)
            rv.setTextColor(R.id.btn_cycle_slot, primaryText)
            rv.setTextColor(R.id.tv_mid_row_0, primaryText)
            rv.setTextColor(R.id.tv_mid_row_1, primaryText)
            rv.setTextColor(R.id.tv_mid_row_2, secondaryText)

            rv.setOnClickPendingIntent(
                R.id.btn_cycle_slot,
                WidgetIntents.broadcast(context, OnePagerWidgetProvider::class.java, ACTION_CYCLE_SLOT, 106)
            )
            rv.setOnClickPendingIntent(
                R.id.btn_middle_add,
                WidgetIntents.openQuickCapture(context, SparkType.TASK, 107)
            )

            val rowIds = intArrayOf(R.id.tv_mid_row_0, R.id.tv_mid_row_1, R.id.tv_mid_row_2)
            rowIds.forEach { rv.setTextViewText(it, "") }

            when (activeSlot) {
                CircadianSlot.BRIEF -> {
                    rv.setTextViewText(R.id.tv_slot_header, "DAILY BRIEF")
                    rv.setTextViewText(R.id.btn_cycle_slot, "Brief ›")
                    val items = cache.briefItems.take(3)
                    if (items.isEmpty()) {
                        rv.setTextViewText(R.id.tv_mid_row_0, "Tap ↻ to load your curated AI & news brief.")
                        rv.setOnClickPendingIntent(R.id.tv_mid_row_0, WidgetIntents.openMain(context, 110, "HUB"))
                    } else {
                        items.forEachIndexed { idx, news ->
                            val prefix = if (news.isAi) "AI · " else ""
                            rv.setTextViewText(rowIds[idx], "• $prefix${news.title}")
                            rv.setOnClickPendingIntent(rowIds[idx], WidgetIntents.openUrl(context, news.url, 110 + idx))
                        }
                    }
                }
                CircadianSlot.TASKS -> {
                    rv.setTextViewText(R.id.tv_slot_header, "DAILY & WEEKLY TASKS")
                    rv.setTextViewText(R.id.btn_cycle_slot, "Tasks ›")
                    val pendingTasks = persisted.tasks.sortedBy { it.completed }.take(3)
                    if (pendingTasks.isEmpty()) {
                        rv.setTextViewText(R.id.tv_mid_row_0, "All clear — tap + to add a task.")
                    } else {
                        pendingTasks.forEachIndexed { idx, task ->
                            val box = if (task.completed) "☑" else "☐"
                            rv.setTextViewText(rowIds[idx], "$box  ${task.text}")
                            rv.setOnClickPendingIntent(rowIds[idx], WidgetIntents.openMain(context, 120 + idx, "HUB"))
                        }
                    }
                }
                CircadianSlot.TONIGHT -> {
                    rv.setTextViewText(R.id.tv_slot_header, "TONIGHT'S WINDOW")
                    rv.setTextViewText(R.id.btn_cycle_slot, "Tonight ›")
                    val sunsetText = weather?.let { "Sunset ${it.sunsetLabel} · Golden hr ${it.goldenHourLabel}" }
                        ?: "Golden hour info syncing…"
                    val airText = aqi?.let { "Air: ${it.indianCategory} (${it.indianNaqi}) — ${it.advice}" }
                        ?: "Air quality syncing…"
                    val pick = (cache.theatreMovies.firstOrNull { it.onWatchlist }
                        ?: cache.theatreMovies.firstOrNull()
                        ?: persisted.customWatchlist.firstOrNull())?.let { "Tonight's pick: ${it.title} (${it.language})" }
                        ?: "Pick a film below for movie night."
                    rv.setTextViewText(R.id.tv_mid_row_0, sunsetText)
                    rv.setTextViewText(R.id.tv_mid_row_1, airText)
                    rv.setTextViewText(R.id.tv_mid_row_2, pick)
                    rv.setOnClickPendingIntent(R.id.tv_mid_row_0, WidgetIntents.openMain(context, 130, "HUB"))
                    rv.setOnClickPendingIntent(R.id.tv_mid_row_1, WidgetIntents.openMain(context, 131, "HUB"))
                    rv.setOnClickPendingIntent(R.id.tv_mid_row_2, WidgetIntents.openMain(context, 132, "HUB"))
                }
                CircadianSlot.NIGHT -> {
                    rv.setTextViewText(R.id.tv_slot_header, "NIGHT TIDE · TOMORROW")
                    rv.setTextViewText(R.id.btn_cycle_slot, "Night ›")
                    val tomLine = if (weather?.tomorrowHighC != null && weather.tomorrowLowC != null) {
                        "Tomorrow: ${weather.tomorrowCondition ?: "Clear"} · ${weather.tomorrowLowC}° / ${weather.tomorrowHighC}°"
                    } else "Tomorrow forecast syncing…"
                    val alarmEpoch = app.container.syncRepository.readNextAlarmEpochMs() ?: cache.nextAlarmEpochMs
                    val alarmLine = if (alarmEpoch != null) {
                        val fmt = DateTimeFormatter.ofPattern("EEE h:mm a", Locale.US)
                        "Next alarm: ${Instant.ofEpochMilli(alarmEpoch).atZone(ZoneId.systemDefault()).format(fmt)}"
                    } else "No alarm set — tap to add one"
                    val moonLine = "${moon.phaseName} (${moon.illuminationPct}%) · Full moon in ${moon.daysToFullMoon}d"
                    rv.setTextViewText(R.id.tv_mid_row_0, tomLine)
                    rv.setTextViewText(R.id.tv_mid_row_1, alarmLine)
                    rv.setTextViewText(R.id.tv_mid_row_2, moonLine)
                    rv.setOnClickPendingIntent(R.id.tv_mid_row_1, WidgetIntents.openAlarms(context, 141))
                }
            }

            // Band 4: Flippable Movies Card (In Theatres HI/EN <-> Watchlist)
            val isWatchlistTab = persisted.activeMoviesTab == MoviesTab.WATCHLIST
            rv.setTextViewText(
                R.id.tv_movies_header,
                if (isWatchlistTab) "LETTERBOXD WATCHLIST" else "MOVIES · $city"
            )
            rv.setTextViewText(
                R.id.btn_toggle_movies_tab,
                if (isWatchlistTab) "Watchlist ⇄" else "Theatres ⇄"
            )
            rv.setTextColor(R.id.tv_movies_header, secondaryText)
            rv.setTextColor(R.id.btn_toggle_movies_tab, primaryText)
            rv.setTextColor(R.id.btn_shuffle_movies, primaryText)
            rv.setTextColor(R.id.tv_movie_0, primaryText)
            rv.setTextColor(R.id.tv_movie_1, secondaryText)

            rv.setOnClickPendingIntent(
                R.id.btn_toggle_movies_tab,
                WidgetIntents.broadcast(context, OnePagerWidgetProvider::class.java, ACTION_TOGGLE_MOVIES, 150)
            )
            rv.setOnClickPendingIntent(
                R.id.btn_shuffle_movies,
                WidgetIntents.broadcast(context, OnePagerWidgetProvider::class.java, ACTION_SHUFFLE_MOVIES, 151)
            )

            val combinedWatchlist = (persisted.customWatchlist + cache.letterboxdWatchlist)
            val pool = if (isWatchlistTab) {
                combinedWatchlist.ifEmpty { CuratedFallbackMovies }
            } else {
                cache.theatreMovies.ifEmpty { combinedWatchlist.ifEmpty { CuratedFallbackMovies } }
            }

            val seed = persisted.moviesShuffleSeed.coerceAtLeast(0)
            val m0 = pool[seed % pool.size]
            val m1 = if (pool.size > 1) pool[(seed + 1) % pool.size] else null

            fun formatMovieLine(m: com.udvibin.wedgeit.domain.MovieItem): String {
                val badge = if (m.onWatchlist && m.inTheatres) "★ WATCHLIST · " else ""
                val rate = m.rating?.let { " · ★${String.format(Locale.US, "%.1f", it)}" }.orEmpty()
                return "• $badge${m.title} (${m.language}$rate)"
            }

            rv.setTextViewText(R.id.tv_movie_0, formatMovieLine(m0))
            rv.setOnClickPendingIntent(
                R.id.tv_movie_0,
                WidgetIntents.openMovie(context, m0, settings.ticketingApp, city, isWatchlistTab, 160)
            )
            if (m1 != null) {
                rv.setTextViewText(R.id.tv_movie_1, formatMovieLine(m1))
                rv.setOnClickPendingIntent(
                    R.id.tv_movie_1,
                    WidgetIntents.openMovie(context, m1, settings.ticketingApp, city, isWatchlistTab, 161)
                )
            } else {
                rv.setTextViewText(R.id.tv_movie_1, "")
            }

            manager.updateAppWidget(ids, rv)
        }
    }
}
