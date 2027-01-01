package com.udvibin.wedgeit.data

import android.app.AlarmManager
import android.content.Context
import android.graphics.BitmapFactory
import com.udvibin.wedgeit.diagnostics.DiagnosticCategory
import com.udvibin.wedgeit.diagnostics.DiagnosticLevel
import com.udvibin.wedgeit.diagnostics.DiagnosticsRecorder
import com.udvibin.wedgeit.domain.AqiCalculator
import com.udvibin.wedgeit.domain.AqiReading
import com.udvibin.wedgeit.domain.CityOption
import com.udvibin.wedgeit.domain.ColorPaletteExtractor
import com.udvibin.wedgeit.domain.DeepLinkBuilder
import com.udvibin.wedgeit.domain.HourlyTemp
import com.udvibin.wedgeit.domain.MovieItem
import com.udvibin.wedgeit.domain.MovieParsers
import com.udvibin.wedgeit.domain.NewsItem
import com.udvibin.wedgeit.domain.RssBriefParser
import com.udvibin.wedgeit.domain.SyncSourceStatus
import com.udvibin.wedgeit.domain.WeatherSnapshot
import com.udvibin.wedgeit.domain.WedgeItCacheSnapshot
import com.udvibin.wedgeit.domain.WedgeItSettings
import com.udvibin.wedgeit.domain.weatherCodeToLabel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.net.URLEncoder
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

class FeedSyncRepository(
    private val context: Context,
    private val store: WedgeItStore,
    private val network: NetworkClient,
    private val locationHelper: LocationHelper,
    private val diagnostics: DiagnosticsRecorder
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val cinemaCacheDir = File(context.filesDir, "cinema_cache")
    private val calendarHelper = CalendarHelper(context)

    suspend fun syncAll(force: Boolean = false): WedgeItCacheSnapshot = withContext(Dispatchers.IO) {
        val persisted = store.getCurrent()
        val settings = persisted.settings
        val now = System.currentTimeMillis()
        var cache = persisted.cache
        val statuses = cache.sourceStatuses.toMutableMap()

        val coords = locationHelper.resolveCoordinates(
            useGps = settings.useGpsLocation,
            fallbackCity = settings.manualCityName,
            fallbackLat = settings.manualLatitude,
            fallbackLon = settings.manualLongitude
        )

        val nextAlarm = readNextAlarmEpochMs()
        val upcomingEvents = calendarHelper.readUpcomingEvents(now)
        cache = cache.copy(nextAlarmEpochMs = nextAlarm, upcomingEvents = upcomingEvents)

        coroutineScope {
            val weatherJob = async { fetchWeather(coords, now) }
            val aqiJob = async { fetchAqi(coords, now) }
            val briefJob = async {
                if (force || now - cache.lastBriefFetchMs > 90L * 60_000L || cache.briefItems.isEmpty()) {
                    fetchDailyBrief(settings, now)
                } else null
            }
            val radarJob = async {
                if (force || now - cache.lastRadarFetchMs > 90L * 60_000L) {
                    fetchAiRadar(settings, persisted.dismissedRadarIds, now)
                } else null
            }
            val moviesJob = async {
                if (force || now - cache.lastMoviesFetchMs > 6L * 3_600_000L || cache.theatreMovies.isEmpty()) {
                    fetchTmdbMovies(settings, now)
                } else null
            }
            val letterboxdJob = async {
                if (settings.letterboxdUsername.isNotBlank() &&
                    (force || now - cache.lastLetterboxdFetchMs > 6L * 3_600_000L || cache.letterboxdWatchlist.isEmpty())
                ) {
                    fetchLetterboxdWatchlist(settings.letterboxdUsername, now)
                } else null
            }

            weatherJob.await().let { (data, status) ->
                statuses["weather"] = status
                if (data != null) cache = cache.copy(weather = data)
            }
            aqiJob.await().let { (data, status) ->
                statuses["aqi"] = status
                if (data != null) cache = cache.copy(aqi = data)
            }
            briefJob.await()?.let { (data, status) ->
                statuses["brief"] = status
                if (data.isNotEmpty()) cache = cache.copy(briefItems = data, lastBriefFetchMs = now)
            }
            radarJob.await()?.let { (data, status) ->
                statuses["radar"] = status
                cache = cache.copy(radarDrops = data, lastRadarFetchMs = now)
            }
            moviesJob.await()?.let { (data, note, status) ->
                statuses["movies"] = status
                if (data.isNotEmpty()) {
                    cache = cache.copy(theatreMovies = data, lastMoviesFetchMs = now, tmdbStatusNote = note)
                } else if (note != null) {
                    cache = cache.copy(tmdbStatusNote = note)
                }
            }
            letterboxdJob.await()?.let { (data, status) ->
                statuses["letterboxd"] = status
                if (data.isNotEmpty()) {
                    cache = cache.copy(letterboxdWatchlist = data, lastLetterboxdFetchMs = now)
                }
            }
        }

        // Tag watchlist x in-theatres crossovers across combined watchlist
        val combinedWatchlist = (persisted.customWatchlist + cache.letterboxdWatchlist)
            .distinctBy { MovieParsers.normalizeTitle(it.title) }
        val taggedTheatres = MovieParsers.tagWatchlistCrossovers(cache.theatreMovies, combinedWatchlist)

        // Enrich top movies with official Letterboxd synopsis, director, cast, rating & optional OMDb IMDb score
        val enrichedWatchlist = enrichMoviesFromLetterboxd(
            movies = cache.letterboxdWatchlist,
            omdbApiKey = settings.omdbApiKey,
            maxEnrich = 5
        )
        val enrichedTheatres = enrichMoviesFromLetterboxd(
            movies = taggedTheatres,
            omdbApiKey = settings.omdbApiKey,
            maxEnrich = 5
        )

        cache = cache.copy(
            theatreMovies = enrichedTheatres,
            letterboxdWatchlist = enrichedWatchlist,
            sourceStatuses = statuses
        )
        store.saveCache(cache)

        // Best-effort download of one backdrop bitmap for Cinema Frame when TMDB key is configured
        val candidateWithBackdrop = (enrichedTheatres + combinedWatchlist).firstOrNull { !it.backdropPath.isNullOrBlank() }
        if (candidateWithBackdrop?.backdropPath != null) {
            ensureCinemaBackdropCached(candidateWithBackdrop.backdropPath)
        }

        cache
    }

    suspend fun enrichMoviesFromLetterboxd(
        movies: List<MovieItem>,
        omdbApiKey: String,
        maxEnrich: Int = 5
    ): List<MovieItem> = withContext(Dispatchers.IO) {
        if (movies.isEmpty()) return@withContext movies
        val key = omdbApiKey.trim()
        var enrichedCount = 0
        movies.map { movie ->
            val needsLb = movie.overview.isBlank() || movie.letterboxdRating == null || movie.cast.isEmpty()
            val needsImdb = key.isNotEmpty() && movie.imdbRating == null && !movie.imdbId.isNullOrBlank()
            if ((!needsLb && !needsImdb) || enrichedCount >= maxEnrich) {
                movie
            } else {
                enrichedCount++
                var updated = movie
                if (needsLb) {
                    val slug = (movie.letterboxdSlug?.takeIf { it.isNotBlank() } ?: MovieParsers.slugify(movie.title))
                    if (slug.isNotBlank()) {
                        val url = "https://letterboxd.com/film/$slug/"
                        val res = network.getText("lb_film", url, maxBytes = 500_000)
                        if (res.ok) {
                            updated = MovieParsers.parseLetterboxdFilmPageHtml(res.body, updated)
                        }
                    }
                }
                val id = updated.imdbId
                if (key.isNotEmpty() && updated.imdbRating == null && !id.isNullOrBlank()) {
                    val omdbUrl = "https://www.omdbapi.com/?i=$id&apikey=$key"
                    val omdbRes = network.getText("omdb", omdbUrl, maxBytes = 32_000)
                    if (omdbRes.ok) {
                        MovieParsers.parseOmdbRatingJson(omdbRes.body)?.let { r ->
                            updated = updated.copy(imdbRating = r)
                        }
                    }
                }
                updated
            }
        }
    }

    suspend fun searchCities(query: String): List<CityOption> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2) return@withContext emptyList()
        val encoded = URLEncoder.encode(clean, "UTF-8")
        val url = "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=6&language=en&format=json"
        val res = network.getText("geocode", url)
        if (!res.ok) return@withContext emptyList()
        runCatching {
            val results = json.parseToJsonElement(res.body).jsonObject["results"]?.jsonArray ?: return@runCatching emptyList()
            results.mapNotNull { el ->
                val o = el.jsonObject
                val name = o["name"]?.jsonPrimitive?.content ?: return@mapNotNull null
                val lat = o["latitude"]?.jsonPrimitive?.doubleOrNull ?: return@mapNotNull null
                val lon = o["longitude"]?.jsonPrimitive?.doubleOrNull ?: return@mapNotNull null
                CityOption(
                    name = name,
                    region = o["admin1"]?.jsonPrimitive?.content.orEmpty(),
                    country = o["country"]?.jsonPrimitive?.content.orEmpty(),
                    latitude = lat,
                    longitude = lon
                )
            }
        }.getOrDefault(emptyList())
    }

    fun getCachedBackdropFile(backdropPath: String): File {
        val safeName = backdropPath.trim('/').replace(Regex("[^a-zA-Z0-9._-]"), "_")
        return File(cinemaCacheDir, safeName)
    }

    suspend fun ensureCinemaBackdropCached(backdropPath: String): File? = withContext(Dispatchers.IO) {
        val target = getCachedBackdropFile(backdropPath)
        if (target.exists() && target.length() > 1000L) return@withContext target
        val bytes = network.getBytes("backdrop", DeepLinkBuilder.tmdbBackdropUrl(backdropPath)) ?: return@withContext null
        runCatching {
            if (!cinemaCacheDir.exists()) cinemaCacheDir.mkdirs()
            target.writeBytes(bytes)
            // Keep cache folder small (max 8 files)
            cinemaCacheDir.listFiles()
                ?.sortedByDescending { it.lastModified() }
                ?.drop(8)
                ?.forEach { it.delete() }
            target
        }.getOrNull()
    }

    fun extractPaletteFromFile(file: File): List<Long>? {
        if (!file.exists()) return null
        return runCatching {
            val opts = BitmapFactory.Options().apply { inSampleSize = 8 }
            val bmp = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return null
            val w = bmp.width
            val h = bmp.height
            val pixels = IntArray(w * h)
            bmp.getPixels(pixels, 0, w, 0, 0, w, h)
            bmp.recycle()
            ColorPaletteExtractor.extract(pixels, 5)
        }.getOrNull()
    }

    fun readNextAlarmEpochMs(): Long? {
        return runCatching {
            val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            am?.nextAlarmClock?.triggerTime
        }.getOrNull()
    }

    private suspend fun fetchWeather(
        coords: ResolvedCoords,
        now: Long
    ): Pair<WeatherSnapshot?, SyncSourceStatus> {
        val url = "https://api.open-meteo.com/v1/forecast" +
            "?latitude=${coords.latitude}&longitude=${coords.longitude}" +
            "&current=temperature_2m,apparent_temperature,weather_code,is_day" +
            "&hourly=temperature_2m,weather_code" +
            "&daily=temperature_2m_max,temperature_2m_min,sunrise,sunset,weather_code" +
            "&timezone=auto&forecast_days=2"
        val res = network.getText("weather", url)
        if (!res.ok) {
            return null to SyncSourceStatus("weather", 0L, res.latencyMs, res.error, 1)
        }
        return runCatching {
            val root = json.parseToJsonElement(res.body).jsonObject
            val cur = root["current"]?.jsonObject ?: error("Missing current")
            val curTemp = (cur["temperature_2m"]?.jsonPrimitive?.doubleOrNull ?: 25.0).roundToInt()
            val feels = (cur["apparent_temperature"]?.jsonPrimitive?.doubleOrNull ?: curTemp.toDouble()).roundToInt()
            val code = cur["weather_code"]?.jsonPrimitive?.intOrNull ?: 0
            val isDay = (cur["is_day"]?.jsonPrimitive?.intOrNull ?: 1) == 1

            val daily = root["daily"]?.jsonObject
            val highs = daily?.get("temperature_2m_max")?.jsonArray
            val lows = daily?.get("temperature_2m_min")?.jsonArray
            val sunrises = daily?.get("sunrise")?.jsonArray
            val sunsets = daily?.get("sunset")?.jsonArray
            val dailyCodes = daily?.get("weather_code")?.jsonArray

            val highC = (highs?.getOrNull(0)?.jsonPrimitive?.doubleOrNull ?: (curTemp + 3).toDouble()).roundToInt()
            val lowC = (lows?.getOrNull(0)?.jsonPrimitive?.doubleOrNull ?: (curTemp - 4).toDouble()).roundToInt()

            val zone = ZoneId.systemDefault()
            val riseStr = sunrises?.getOrNull(0)?.jsonPrimitive?.content.orEmpty()
            val setStr = sunsets?.getOrNull(0)?.jsonPrimitive?.content.orEmpty()
            val riseMs = parseLocalIsoToEpochMs(riseStr, zone) ?: defaultTodayHourMs(6, 45, zone)
            val setMs = parseLocalIsoToEpochMs(setStr, zone) ?: defaultTodayHourMs(17, 45, zone)
            val goldenMs = setMs - 45L * 60_000L

            val hourFmt = DateTimeFormatter.ofPattern("h:mm a", Locale.US)
            val riseLabel = Instant.ofEpochMilli(riseMs).atZone(zone).format(hourFmt)
            val setLabel = Instant.ofEpochMilli(setMs).atZone(zone).format(hourFmt)
            val goldenLabel = Instant.ofEpochMilli(goldenMs).atZone(zone).format(hourFmt)

            val hourly = root["hourly"]?.jsonObject
            val hTimes = hourly?.get("time")?.jsonArray
            val hTemps = hourly?.get("temperature_2m")?.jsonArray
            val hCodes = hourly?.get("weather_code")?.jsonArray
            val nextHours = mutableListOf<HourlyTemp>()
            if (hTimes != null && hTemps != null && hCodes != null) {
                val shortFmt = DateTimeFormatter.ofPattern("ha", Locale.US)
                for (i in 0 until hTimes.size) {
                    val tStr = hTimes[i].jsonPrimitive.content
                    val epoch = parseLocalIsoToEpochMs(tStr, zone) ?: continue
                    if (epoch > now && nextHours.size < 4) {
                        val lbl = Instant.ofEpochMilli(epoch).atZone(zone).format(shortFmt).lowercase(Locale.US)
                        val tmp = (hTemps.getOrNull(i)?.jsonPrimitive?.doubleOrNull ?: curTemp.toDouble()).roundToInt()
                        val hc = hCodes.getOrNull(i)?.jsonPrimitive?.intOrNull ?: code
                        nextHours.add(HourlyTemp(lbl, tmp, hc))
                    }
                }
            }

            val tomHigh = highs?.getOrNull(1)?.jsonPrimitive?.doubleOrNull?.roundToInt()
            val tomLow = lows?.getOrNull(1)?.jsonPrimitive?.doubleOrNull?.roundToInt()
            val tomTemp = if (tomHigh != null && tomLow != null) ((tomHigh + tomLow) / 2) else null
            val tomCond = dailyCodes?.getOrNull(1)?.jsonPrimitive?.intOrNull?.let { weatherCodeToLabel(it) }

            val snap = WeatherSnapshot(
                cityName = coords.cityName,
                latitude = coords.latitude,
                longitude = coords.longitude,
                currentTempC = curTemp,
                feelsLikeC = feels,
                highC = highC,
                lowC = lowC,
                weatherCode = code,
                conditionLabel = weatherCodeToLabel(code),
                isDay = isDay,
                sunriseEpochMs = riseMs,
                sunsetEpochMs = setMs,
                sunriseLabel = riseLabel,
                sunsetLabel = setLabel,
                goldenHourLabel = goldenLabel,
                nextHours = nextHours,
                tomorrowTempC = tomTemp,
                tomorrowHighC = tomHigh,
                tomorrowLowC = tomLow,
                tomorrowCondition = tomCond,
                fetchedAtEpochMs = now
            )
            diagnostics.record(DiagnosticCategory.WEATHER, "weather_ok", "${snap.cityName} ${snap.currentTempC}C")
            snap to SyncSourceStatus("weather", now, res.latencyMs, null, 0)
        }.getOrElse { t ->
            diagnostics.record(DiagnosticCategory.WEATHER, "weather_parse_error", t.message.orEmpty(), DiagnosticLevel.WARN)
            null to SyncSourceStatus("weather", 0L, res.latencyMs, t.message, 1)
        }
    }

    private suspend fun fetchAqi(
        coords: ResolvedCoords,
        now: Long
    ): Pair<AqiReading?, SyncSourceStatus> {
        val url = "https://air-quality-api.open-meteo.com/v1/air-quality" +
            "?latitude=${coords.latitude}&longitude=${coords.longitude}" +
            "&current=pm10,pm2_5,us_aqi"
        val res = network.getText("aqi", url)
        if (!res.ok) {
            return null to SyncSourceStatus("aqi", 0L, res.latencyMs, res.error, 1)
        }
        return runCatching {
            val cur = json.parseToJsonElement(res.body).jsonObject["current"]?.jsonObject ?: error("Missing current")
            val pm25 = cur["pm2_5"]?.jsonPrimitive?.doubleOrNull ?: 0.0
            val pm10 = cur["pm10"]?.jsonPrimitive?.doubleOrNull ?: 0.0
            val usAqi = cur["us_aqi"]?.jsonPrimitive?.intOrNull
            val reading = AqiCalculator.compute(pm25, pm10, usAqi, now)
            diagnostics.record(DiagnosticCategory.AQI, "aqi_ok", "IN=${reading.indianNaqi} US=${reading.usAqi}")
            reading to SyncSourceStatus("aqi", now, res.latencyMs, null, 0)
        }.getOrElse { t ->
            diagnostics.record(DiagnosticCategory.AQI, "aqi_parse_error", t.message.orEmpty(), DiagnosticLevel.WARN)
            null to SyncSourceStatus("aqi", 0L, res.latencyMs, t.message, 1)
        }
    }

    private suspend fun fetchDailyBrief(
        settings: WedgeItSettings,
        now: Long
    ): Pair<List<NewsItem>, SyncSourceStatus> = coroutineScope {
        val start = System.currentTimeMillis()
        val combined = mutableListOf<NewsItem>()
        var lastError: String? = null

        // 1. Hacker News official free JSON API (zero key, rock-solid)
        val hnJob = async {
            val topRes = network.getText("hn_top", "https://hacker-news.firebaseio.com/v0/topstories.json", maxBytes = 64_000)
            if (!topRes.ok) return@async emptyList<NewsItem>()
            val ids = runCatching {
                json.parseToJsonElement(topRes.body).jsonArray.take(10).mapNotNull { it.jsonPrimitive.content.toLongOrNull() }
            }.getOrDefault(emptyList())
            ids.map { id ->
                async {
                    val itemRes = network.getText("hn_item", "https://hacker-news.firebaseio.com/v0/item/$id.json", maxBytes = 16_000)
                    if (itemRes.ok) RssBriefParser.parseHackerNewsItem(itemRes.body, now) else null
                }
            }.awaitAll().filterNotNull()
        }

        // 2. Google News India RSS per top 2 topics
        val topicsToFetch = settings.briefTopics.ifEmpty { listOf("AI", "India") }.take(2)
        val rssJobs = topicsToFetch.map { topic ->
            async {
                val enc = URLEncoder.encode(topic, "UTF-8")
                val url = "https://news.google.com/rss/search?q=$enc&hl=en-IN&gl=IN&ceid=IN:en"
                val res = network.getText("gnews_$topic", url, maxBytes = 400_000)
                if (!res.ok) {
                    lastError = res.error
                    emptyList()
                } else {
                    RssBriefParser.parseXmlFeed(res.body, defaultSource = "Google News", defaultCategory = topic, fallbackEpochMs = now).take(10)
                }
            }
        }

        // 3. Optional user custom RSS feeds
        val customJobs = settings.customRssUrls.take(3).map { feedUrl ->
            async {
                val res = network.getText("custom_rss", feedUrl, maxBytes = 400_000)
                if (res.ok) RssBriefParser.parseXmlFeed(res.body, "Custom Feed", "Brief", now).take(8) else emptyList()
            }
        }

        combined.addAll(hnJob.await())
        rssJobs.awaitAll().forEach { combined.addAll(it) }
        customJobs.awaitAll().forEach { combined.addAll(it) }

        val curated = RssBriefParser.curateBrief(combined, settings.briefTopics, settings.muteKeywords, maxItems = 10)
        val latency = System.currentTimeMillis() - start
        diagnostics.record(DiagnosticCategory.NEWS, "brief_sync", "raw=${combined.size} curated=${curated.size}")
        curated to SyncSourceStatus("brief", if (curated.isNotEmpty()) now else 0L, latency, if (curated.isEmpty()) lastError ?: "No items" else null, if (curated.isEmpty()) 1 else 0)
    }

    private suspend fun fetchAiRadar(
        settings: WedgeItSettings,
        dismissedIds: Set<String>,
        now: Long
    ): Pair<List<com.udvibin.wedgeit.domain.RadarDrop>, SyncSourceStatus> = coroutineScope {
        val start = System.currentTimeMillis()
        val feeds = listOf(
            "OpenAI" to "https://openai.com/news/rss.xml",
            "Android Dev" to "https://android-developers.googleblog.com/feeds/posts/default",
            "Simon Willison" to "https://simonwillison.net/atom/everything/"
        )
        val all = feeds.map { (src, url) ->
            async {
                val res = network.getText("radar_$src", url, maxBytes = 400_000)
                if (res.ok) RssBriefParser.parseXmlFeed(res.body, src, "AI", now).take(12) else emptyList()
            }
        }.awaitAll().flatten()

        val drops = RssBriefParser.extractMajorDrops(
            items = all,
            dismissedIds = dismissedIds,
            muteKeywords = settings.muteKeywords,
            nowEpochMs = now,
            maxDrops = 3
        )
        val latency = System.currentTimeMillis() - start
        diagnostics.record(DiagnosticCategory.RADAR, "radar_sync", "scanned=${all.size} drops=${drops.size}")
        drops to SyncSourceStatus("radar", now, latency, null, 0)
    }

    private suspend fun fetchTmdbMovies(
        settings: WedgeItSettings,
        now: Long
    ): Triple<List<MovieItem>, String?, SyncSourceStatus> {
        val key = settings.tmdbApiKey.trim()
        if (key.isEmpty()) {
            return Triple(
                emptyList(),
                "Add a free TMDB key in Settings for live Hindi & English theatrical releases.",
                SyncSourceStatus("movies", 0L, 0L, "No TMDB key", 0)
            )
        }
        val langs = buildList {
            if (settings.includeHindiMovies) add("hi")
            if (settings.includeEnglishMovies) add("en")
        }.ifEmpty { listOf("hi", "en") }.joinToString("|")

        val isBearer = key.length > 40
        val url = if (isBearer) {
            "https://api.themoviedb.org/3/discover/movie?include_adult=false&language=en-US&page=1&region=IN&with_original_language=$langs&with_release_type=2|3&sort_by=popularity.desc"
        } else {
            "https://api.themoviedb.org/3/discover/movie?api_key=$key&include_adult=false&language=en-US&page=1&region=IN&with_original_language=$langs&with_release_type=2|3&sort_by=popularity.desc"
        }
        val headers = if (isBearer) mapOf("Authorization" to "Bearer $key") else emptyMap()
        val res = network.getText("tmdb", url, extraHeaders = headers, maxBytes = 400_000)
        if (!res.ok) {
            val note = "TMDB unreachable (${res.error}). Some Indian ISPs throttle api.themoviedb.org."
            return Triple(emptyList(), note, SyncSourceStatus("movies", 0L, res.latencyMs, res.error, 1))
        }
        val movies = MovieParsers.parseTmdbDiscoverJson(
            res.body,
            includeHindi = settings.includeHindiMovies,
            includeEnglish = settings.includeEnglishMovies
        )
        diagnostics.record(DiagnosticCategory.MOVIES, "tmdb_ok", "count=${movies.size}")
        return Triple(movies, if (movies.isEmpty()) "No matching releases returned." else null, SyncSourceStatus("movies", now, res.latencyMs, null, 0))
    }

    private suspend fun fetchLetterboxdWatchlist(
        username: String,
        now: Long
    ): Pair<List<MovieItem>, SyncSourceStatus> {
        val url = DeepLinkBuilder.letterboxdWatchlistUrl(username)
        val res = network.getText("letterboxd", url, maxBytes = 600_000)
        if (!res.ok) {
            return emptyList<MovieItem>() to SyncSourceStatus("letterboxd", 0L, res.latencyMs, res.error, 1)
        }
        val movies = MovieParsers.parseLetterboxdWatchlistHtml(res.body)
        diagnostics.record(DiagnosticCategory.MOVIES, "letterboxd_ok", "user=$username count=${movies.size}")
        val note = if (movies.isEmpty()) "Parsed 0 films (profile may be private — CSV import works too)." else null
        return movies to SyncSourceStatus("letterboxd", now, res.latencyMs, note, if (movies.isEmpty()) 1 else 0)
    }

    private fun parseLocalIsoToEpochMs(raw: String, zone: ZoneId): Long? {
        if (raw.isBlank()) return null
        return runCatching {
            LocalDateTime.parse(raw).atZone(zone).toInstant().toEpochMilli()
        }.getOrNull()
    }

    private fun defaultTodayHourMs(hour: Int, minute: Int, zone: ZoneId): Long =
        LocalDate.now(zone).atTime(hour, minute).atZone(zone).toInstant().toEpochMilli()
}
