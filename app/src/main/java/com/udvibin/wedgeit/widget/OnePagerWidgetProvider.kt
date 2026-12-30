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

        private fun shortAqiCategory(cat: String): String = when {
            cat.contains("Satisfactory", ignoreCase = true) -> "OK"
            cat.contains("Moderate", ignoreCase = true) -> "MOD"
            cat.contains("Very Poor", ignoreCase = true) -> "V.POOR"
            cat.contains("Severe", ignoreCase = true) -> "SEVERE"
            cat.contains("Poor", ignoreCase = true) -> "POOR"
            cat.contains("Good", ignoreCase = true) -> "GOOD"
            else -> cat.take(6).uppercase(Locale.US)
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

            // Upper sky text adapts to bright Noon sky vs deep Sunset/Midnight sky.
            // Lower ocean zone sits over the translucent dark ocean wash so ivory always pops.
            val skyPrimary = if (mood == ResolvedMood.SUMMER_DAY) 0xFFFFFBF4.toInt() else 0xFFFFF8EE.toInt()
            val skySecondary = if (mood == ResolvedMood.SUMMER_DAY) 0xE6E8F7FF.toInt() else 0xD9FFE3C8.toInt()
            val accentGold = when (mood) {
                ResolvedMood.SUMMER_DAY -> 0xFFFFD166.toInt()
                ResolvedMood.GOLDEN_HOUR -> 0xFFFFB703.toInt()
                ResolvedMood.MIDNIGHT_TIDE -> 0xFFFFD166.toInt()
            }
            val accentSurf = when (mood) {
                ResolvedMood.SUMMER_DAY -> 0xFF72EFDD.toInt()
                ResolvedMood.GOLDEN_HOUR -> 0xFF48CAE4.toInt()
                ResolvedMood.MIDNIGHT_TIDE -> 0xFF56E3F5.toInt()
            }
            val cardBg = when (mood) {
                ResolvedMood.SUMMER_DAY -> R.drawable.bg_tidal_card_day
                ResolvedMood.GOLDEN_HOUR -> R.drawable.bg_tidal_card_golden
                ResolvedMood.MIDNIGHT_TIDE -> R.drawable.bg_tidal_card_midnight
            }

            // Compact Canvas bitmaps (sky ONLY — no static waves!)
            val skyBmp = TidalCanvasRenderer.renderTidalSky(360, 500, mood)
            val aqiVal = aqi?.valueFor(settings.aqiScale)
            val aqiRingBmp = TidalCanvasRenderer.renderAqiRing(aqiVal, context, 96)
            val moonBmp = TidalCanvasRenderer.renderMoonPhase(moon, mood, 88)

            val rv = RemoteViews(context.packageName, R.layout.widget_one_pager)
            rv.setInt(R.id.one_pager_root, "setBackgroundResource", cardBg)
            rv.setImageViewBitmap(R.id.iv_tidal_backdrop, skyBmp)
            rv.setImageViewBitmap(R.id.iv_aqi_ring, aqiRingBmp)
            rv.setImageViewBitmap(R.id.iv_moon_phase, moonBmp)

            // Switch full-bleed 60fps living waves + square micro-dots AVD by mood
            rv.setViewVisibility(R.id.pb_living_sunset, if (mood == ResolvedMood.GOLDEN_HOUR) View.VISIBLE else View.GONE)
            rv.setViewVisibility(R.id.pb_living_noon, if (mood == ResolvedMood.SUMMER_DAY) View.VISIBLE else View.GONE)
            rv.setViewVisibility(R.id.pb_living_midnight, if (mood == ResolvedMood.MIDNIGHT_TIDE) View.VISIBLE else View.GONE)

            // Animated weather icon
            val weatherKind = if (weather != null) {
                mapWeatherCodeToKind(weather.weatherCode, weather.isDay)
            } else if (mood == ResolvedMood.MIDNIGHT_TIDE) WeatherKind.NIGHT else WeatherKind.SUN
            rv.setViewVisibility(R.id.pb_weather_sun, if (weatherKind == WeatherKind.SUN) View.VISIBLE else View.GONE)
            rv.setViewVisibility(R.id.pb_weather_clouds, if (weatherKind == WeatherKind.CLOUDS) View.VISIBLE else View.GONE)
            rv.setViewVisibility(R.id.pb_weather_rain, if (weatherKind == WeatherKind.RAIN) View.VISIBLE else View.GONE)
            rv.setViewVisibility(R.id.pb_weather_night, if (weatherKind == WeatherKind.NIGHT) View.VISIBLE else View.GONE)

            // Zone 1: Minimal Sky Header
            val city = (weather?.cityName ?: settings.manualCityName).uppercase(Locale.US)
            val nextTemps = weather?.nextHours?.take(3)?.joinToString(" ") { "${it.tempC}°" }.orEmpty()
            rv.setTextViewText(R.id.tv_temp, weather?.let { "${it.currentTempC}°" } ?: "--°")
            rv.setTextViewText(
                R.id.tv_city_condition,
                if (nextTemps.isNotBlank()) "$city · $nextTemps" else city
            )
            rv.setTextColor(R.id.tv_temp, skyPrimary)
            rv.setTextColor(R.id.tv_city_condition, skySecondary)
            rv.setTextColor(R.id.tc_clock, skyPrimary)
            rv.setTextColor(R.id.tc_date, skySecondary)

            rv.setOnClickPendingIntent(R.id.btn_weather, WidgetIntents.openWeather(context, 101))
            rv.setOnClickPendingIntent(R.id.btn_clock, WidgetIntents.openAlarms(context, 102))

            // Zone 3: Minimal Telemetry Bar
            rv.setTextViewText(
                R.id.tv_aqi_title,
                aqi?.let { shortAqiCategory(it.categoryFor(settings.aqiScale)) } ?: "AQI"
            )
            rv.setTextViewText(R.id.tv_moon_pct, "${moon.illuminationPct}%")
            val ghShort = weather?.goldenHourLabel
                ?.substringBefore(' ')
                ?.ifBlank { "--" }
                ?: "--"
            rv.setTextViewText(R.id.tv_golden_hour, "☀ $ghShort")
            rv.setTextColor(R.id.tv_golden_hour, accentGold)
            rv.setInt(R.id.btn_refresh_one_pager, "setColorFilter", 0xE6FFF8EE.toInt())

            rv.setOnClickPendingIntent(R.id.iv_aqi_ring, WidgetIntents.openMain(context, 103, "HUB"))
            rv.setOnClickPendingIntent(R.id.tv_aqi_title, WidgetIntents.openMain(context, 103, "HUB"))
            rv.setOnClickPendingIntent(R.id.iv_moon_phase, WidgetIntents.openMain(context, 104, "HUB"))
            rv.setOnClickPendingIntent(
                R.id.btn_refresh_one_pager,
                WidgetIntents.broadcast(context, OnePagerWidgetProvider::class.java, ACTION_REFRESH, 105)
            )

            // Zone 4: Circadian Slot (2 clean lines, zero card clutter)
            rv.setTextColor(R.id.tv_slot_header, accentGold)
            rv.setOnClickPendingIntent(
                R.id.btn_cycle_slot,
                WidgetIntents.broadcast(context, OnePagerWidgetProvider::class.java, ACTION_CYCLE_SLOT, 106)
            )
            rv.setOnClickPendingIntent(
                R.id.btn_middle_add,
                WidgetIntents.openQuickCapture(context, SparkType.TASK, 107)
            )

            rv.setTextViewText(R.id.tv_mid_row_0, "")
            rv.setTextViewText(R.id.tv_mid_row_1, "")

            when (activeSlot) {
                CircadianSlot.BRIEF -> {
                    rv.setTextViewText(R.id.tv_slot_header, "BRIEF")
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
                    rv.setTextViewText(R.id.tv_slot_header, "TASKS")
                    val items = persisted.tasks.sortedBy { it.completed }.take(2)
                    if (items.isEmpty()) {
                        rv.setTextViewText(R.id.tv_mid_row_0, "All clear — tap + to add.")
                    } else {
                        items.forEachIndexed { idx, task ->
                            val rowId = if (idx == 0) R.id.tv_mid_row_0 else R.id.tv_mid_row_1
                            val box = if (task.completed) "☑" else "○"
                            rv.setTextViewText(rowId, "$box  ${task.text}")
                            rv.setOnClickPendingIntent(rowId, WidgetIntents.openMain(context, 120 + idx, "HUB"))
                        }
                    }
                }
                CircadianSlot.TONIGHT -> {
                    rv.setTextViewText(R.id.tv_slot_header, "TONIGHT")
                    val sunsetText = weather?.let { "Sunset ${it.sunsetLabel} · Golden ${it.goldenHourLabel}" }
                        ?: "Golden hour syncing…"
                    val pick = (cache.theatreMovies.firstOrNull { it.onWatchlist }
                        ?: cache.theatreMovies.firstOrNull()
                        ?: persisted.customWatchlist.firstOrNull())?.let { "Watch · ${it.title}" }
                        ?: aqi?.let { "Air ${it.indianNaqi} · ${it.advice}" }
                        ?: "Air quality syncing…"
                    rv.setTextViewText(R.id.tv_mid_row_0, sunsetText)
                    rv.setTextViewText(R.id.tv_mid_row_1, pick)
                    rv.setOnClickPendingIntent(R.id.tv_mid_row_0, WidgetIntents.openMain(context, 130, "HUB"))
                    rv.setOnClickPendingIntent(R.id.tv_mid_row_1, WidgetIntents.openMain(context, 131, "HUB"))
                }
                CircadianSlot.NIGHT -> {
                    rv.setTextViewText(R.id.tv_slot_header, "NIGHT")
                    val tomLine = if (weather?.tomorrowHighC != null && weather.tomorrowLowC != null) {
                        "Tomorrow · ${weather.tomorrowLowC}° / ${weather.tomorrowHighC}°"
                    } else "Forecast syncing…"
                    val alarmEpoch = app.container.syncRepository.readNextAlarmEpochMs() ?: cache.nextAlarmEpochMs
                    val alarmLine = if (alarmEpoch != null) {
                        val fmt = DateTimeFormatter.ofPattern("EEE h:mm a", Locale.US)
                        "Alarm · ${Instant.ofEpochMilli(alarmEpoch).atZone(ZoneId.systemDefault()).format(fmt)}"
                    } else "Full moon in ${moon.daysToFullMoon}d"
                    rv.setTextViewText(R.id.tv_mid_row_0, tomLine)
                    rv.setTextViewText(R.id.tv_mid_row_1, alarmLine)
                    rv.setOnClickPendingIntent(R.id.tv_mid_row_1, WidgetIntents.openAlarms(context, 141))
                }
            }

            // Zone 5: Movies Strip (clean compact format)
            val isWatchlistTab = persisted.activeMoviesTab == MoviesTab.WATCHLIST
            rv.setTextColor(R.id.tv_movies_header, accentSurf)
            rv.setTextViewText(
                R.id.tv_movies_header,
                if (isWatchlistTab) "WATCHLIST" else "THEATRES · $city"
            )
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
                val badge = if (m.onWatchlist && m.inTheatres) "★ " else ""
                val rate = m.rating?.let { " · ${String.format(Locale.US, "%.1f", it)}" }.orEmpty()
                return "$badge${m.title} · ${m.language}$rate"
            }

            rv.setTextViewText(R.id.tv_movie_0, formatMovieLine(m0))
            rv.setOnClickPendingIntent(
                R.id.tv_movie_0,
                WidgetIntents.openMovie(context, m0, settings.ticketingApp, settings.manualCityName, isWatchlistTab, 160)
            )
            if (m1 != null) {
                rv.setTextViewText(R.id.tv_movie_1, formatMovieLine(m1))
                rv.setOnClickPendingIntent(
                    R.id.tv_movie_1,
                    WidgetIntents.openMovie(context, m1, settings.ticketingApp, settings.manualCityName, isWatchlistTab, 161)
                )
            } else {
                rv.setTextViewText(R.id.tv_movie_1, "")
            }

            manager.updateAppWidget(ids, rv)
        }
    }
}
