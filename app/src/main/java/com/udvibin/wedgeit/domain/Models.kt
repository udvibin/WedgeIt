package com.udvibin.wedgeit.domain

import kotlinx.serialization.Serializable

@Serializable
enum class AqiScale(val label: String) {
    INDIAN_NAQI("Indian NAQI"),
    US_AQI("US AQI")
}

@Serializable
enum class TidalMood(val label: String) {
    AUTO("Auto by Sun"),
    SUMMER_DAY("Summer Day"),
    GOLDEN_HOUR("Golden Hour"),
    MIDNIGHT_TIDE("Midnight Tide")
}

@Serializable
enum class ResolvedMood(val label: String) {
    SUMMER_DAY("Summer Day"),
    GOLDEN_HOUR("Golden Hour"),
    MIDNIGHT_TIDE("Midnight Tide")
}

@Serializable
enum class CircadianSlot(val label: String) {
    BRIEF("Brief"),
    TASKS("Tasks"),
    TONIGHT("Tonight"),
    NIGHT("Night")
}

@Serializable
enum class MoviesTab(val label: String) {
    THEATRES("Theatres"),
    WATCHLIST("Watchlist")
}

@Serializable
enum class TicketingApp(val label: String, val packageName: String) {
    DISTRICT("District", "com.application.zomato.district"),
    BOOKMYSHOW("BookMyShow", "com.bt.bms")
}

@Serializable
enum class TaskBucket(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly")
}

@Serializable
enum class SparkType(val label: String) {
    IDEA("Idea"),
    WATCH("Watch"),
    TASK("Task")
}

@Serializable
enum class WeatherKind {
    SUN,
    CLOUDS,
    RAIN,
    NIGHT
}

@Serializable
enum class WeatherAnimKind(val label: String) {
    CLEAR_DAY("Clear"),
    CLEAR_NIGHT("Night"),
    PARTLY_CLOUDY("Partly Cloudy"),
    OVERCAST("Cloudy"),
    RAIN("Rain"),
    HAZE_FOG("Haze")
}

@Serializable
data class CalendarEventItem(
    val id: Long,
    val title: String,
    val startEpochMs: Long,
    val endEpochMs: Long,
    val isAllDay: Boolean = false,
    val timeLabel: String = ""
)

@Serializable
data class HourlyTemp(
    val label: String,
    val tempC: Int,
    val weatherCode: Int
)

@Serializable
data class WeatherSnapshot(
    val cityName: String,
    val latitude: Double,
    val longitude: Double,
    val currentTempC: Int,
    val feelsLikeC: Int,
    val highC: Int,
    val lowC: Int,
    val weatherCode: Int,
    val conditionLabel: String,
    val isDay: Boolean,
    val sunriseEpochMs: Long,
    val sunsetEpochMs: Long,
    val sunriseLabel: String,
    val sunsetLabel: String,
    val goldenHourLabel: String,
    val nextHours: List<HourlyTemp> = emptyList(),
    val tomorrowTempC: Int? = null,
    val tomorrowHighC: Int? = null,
    val tomorrowLowC: Int? = null,
    val tomorrowCondition: String? = null,
    val fetchedAtEpochMs: Long = 0L
)

@Serializable
data class AqiReading(
    val indianNaqi: Int,
    val indianCategory: String,
    val usAqi: Int,
    val usCategory: String,
    val pm25: Double,
    val pm10: Double,
    val advice: String,
    val fetchedAtEpochMs: Long = 0L
) {
    fun valueFor(scale: AqiScale): Int = when (scale) {
        AqiScale.INDIAN_NAQI -> indianNaqi
        AqiScale.US_AQI -> usAqi
    }

    fun categoryFor(scale: AqiScale): String = when (scale) {
        AqiScale.INDIAN_NAQI -> indianCategory
        AqiScale.US_AQI -> usCategory
    }
}

@Serializable
data class MoonPhaseInfo(
    val phaseFraction: Double,
    val illuminationPct: Int,
    val phaseName: String,
    val ageDays: Double,
    val isWaxing: Boolean,
    val daysToFullMoon: Int,
    val daysToNewMoon: Int
)

@Serializable
data class NewsItem(
    val id: String,
    val title: String,
    val source: String,
    val url: String,
    val category: String,
    val isAi: Boolean = false,
    val publishedEpochMs: Long = 0L
)

@Serializable
data class RadarDrop(
    val id: String,
    val title: String,
    val source: String,
    val url: String,
    val tag: String,
    val publishedEpochMs: Long = 0L
)

@Serializable
data class MovieItem(
    val id: String,
    val title: String,
    val year: String = "",
    val language: String = "EN",
    val rating: Double? = null,
    val director: String = "",
    val runtimeMin: Int? = null,
    val overview: String = "",
    val backdropPath: String? = null,
    val letterboxdSlug: String? = null,
    val letterboxdUrl: String? = null,
    val onWatchlist: Boolean = false,
    val inTheatres: Boolean = false,
    val presetPaletteHex: List<Long> = emptyList(),
    val presetArtStyle: String = "COASTAL"
)

@Serializable
data class TaskItem(
    val id: String,
    val text: String,
    val bucket: TaskBucket = TaskBucket.DAILY,
    val completed: Boolean = false,
    val createdAtEpochMs: Long = 0L
)

@Serializable
data class SparkItem(
    val id: String,
    val text: String,
    val pinned: Boolean = false,
    val createdAtEpochMs: Long = 0L,
    val expiresAtEpochMs: Long = 0L
)

@Serializable
data class CityOption(
    val name: String,
    val region: String = "",
    val country: String = "",
    val latitude: Double,
    val longitude: Double
) {
    val displayLabel: String
        get() = listOf(name, region).filter { it.isNotBlank() }.joinToString(", ")
}

@Serializable
data class SyncSourceStatus(
    val source: String,
    val lastSuccessEpochMs: Long = 0L,
    val lastLatencyMs: Long = 0L,
    val lastError: String? = null,
    val errorCount: Int = 0
)

@Serializable
data class WedgeItSettings(
    val useGpsLocation: Boolean = true,
    val manualCityName: String = "Gurugram",
    val manualLatitude: Double = 28.4595,
    val manualLongitude: Double = 77.0266,
    val aqiScale: AqiScale = AqiScale.INDIAN_NAQI,
    val tidalMood: TidalMood = TidalMood.AUTO,
    val refreshIntervalMinutes: Int = 15,
    val briefTopicsCsv: String = "AI, Technology, India, Cinema",
    val muteKeywordsCsv: String = "crypto, betting, horoscope",
    val customRssUrlsCsv: String = "",
    val includeHindiMovies: Boolean = true,
    val includeEnglishMovies: Boolean = true,
    val ticketingApp: TicketingApp = TicketingApp.DISTRICT,
    val tmdbApiKey: String = "",
    val letterboxdUsername: String = "",
    val circadianAutoSwitch: Boolean = true
) {
    val briefTopics: List<String>
        get() = briefTopicsCsv.split(',').map { it.trim() }.filter { it.isNotEmpty() }

    val muteKeywords: List<String>
        get() = muteKeywordsCsv.split(',').map { it.trim() }.filter { it.isNotEmpty() }

    val customRssUrls: List<String>
        get() = customRssUrlsCsv.split(',').map { it.trim() }.filter { it.startsWith("http") }
}

@Serializable
data class WedgeItCacheSnapshot(
    val weather: WeatherSnapshot? = null,
    val aqi: AqiReading? = null,
    val briefItems: List<NewsItem> = emptyList(),
    val radarDrops: List<RadarDrop> = emptyList(),
    val theatreMovies: List<MovieItem> = emptyList(),
    val letterboxdWatchlist: List<MovieItem> = emptyList(),
    val upcomingEvents: List<CalendarEventItem> = emptyList(),
    val nextAlarmEpochMs: Long? = null,
    val lastBriefFetchMs: Long = 0L,
    val lastRadarFetchMs: Long = 0L,
    val lastMoviesFetchMs: Long = 0L,
    val lastLetterboxdFetchMs: Long = 0L,
    val tmdbStatusNote: String? = null,
    val sourceStatuses: Map<String, SyncSourceStatus> = emptyMap()
)

@Serializable
data class SlotOverride(
    val slot: CircadianSlot,
    val activeBoundaryKey: String
)

@Serializable
data class WedgeItBackupBundle(
    val exportedAtEpochMs: Long,
    val settings: WedgeItSettings,
    val tasks: List<TaskItem>,
    val sparks: List<SparkItem>,
    val customWatchlist: List<MovieItem>
)

data class WedgeItUiState(
    val settings: WedgeItSettings = WedgeItSettings(),
    val cache: WedgeItCacheSnapshot = WedgeItCacheSnapshot(),
    val tasks: List<TaskItem> = emptyList(),
    val sparks: List<SparkItem> = emptyList(),
    val customWatchlist: List<MovieItem> = emptyList(),
    val dismissedRadarIds: Set<String> = emptySet(),
    val slotOverride: SlotOverride? = null,
    val activeMoviesTab: MoviesTab = MoviesTab.THEATRES,
    val moviesShuffleSeed: Int = 0,
    val cinemaFrameIndex: Int = 0,
    val movieExpanded: Boolean = false,
    val isRefreshing: Boolean = false,
    val moon: MoonPhaseInfo = MoonPhaseCalculator.calculate(System.currentTimeMillis()),
    val resolvedMood: ResolvedMood = ResolvedMood.SUMMER_DAY,
    val activeSlot: CircadianSlot = CircadianSlot.BRIEF
)

fun mapWeatherCodeToKind(code: Int, isDay: Boolean): WeatherKind = when {
    !isDay && (code == 0 || code == 1 || code == 2) -> WeatherKind.NIGHT
    code in listOf(0, 1) -> if (isDay) WeatherKind.SUN else WeatherKind.NIGHT
    code in listOf(51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82, 95, 96, 99) -> WeatherKind.RAIN
    else -> WeatherKind.CLOUDS
}

fun mapWeatherToAnimKind(code: Int, isDay: Boolean, aqiVal: Int? = null): WeatherAnimKind = when {
    code in listOf(51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82, 95, 96, 99) -> WeatherAnimKind.RAIN
    code in listOf(45, 48) -> WeatherAnimKind.HAZE_FOG
    code == 3 -> WeatherAnimKind.OVERCAST
    code == 2 -> WeatherAnimKind.PARTLY_CLOUDY
    aqiVal != null && aqiVal >= 220 -> WeatherAnimKind.HAZE_FOG
    isDay -> WeatherAnimKind.CLEAR_DAY
    else -> WeatherAnimKind.CLEAR_NIGHT
}

fun weatherCodeToShortWord(code: Int): String = when (code) {
    0 -> "Clear"
    1 -> "Fair"
    2 -> "Cloudy"
    3 -> "Overcast"
    45, 48 -> "Haze"
    51, 53, 55, 56, 57 -> "Drizzle"
    61, 63, 65, 66, 67 -> "Rain"
    71, 73, 75, 77 -> "Snow"
    80, 81, 82 -> "Showers"
    95, 96, 99 -> "Storm"
    else -> "Breeze"
}

fun weatherCodeToLabel(code: Int): String = when (code) {
    0 -> "Clear"
    1 -> "Mostly clear"
    2 -> "Partly cloudy"
    3 -> "Overcast"
    45, 48 -> "Haze / Fog"
    51, 53, 55 -> "Drizzle"
    56, 57 -> "Freezing drizzle"
    61, 63, 65 -> "Rain"
    66, 67 -> "Cold rain"
    71, 73, 75, 77 -> "Snow"
    80, 81, 82 -> "Showers"
    95, 96, 99 -> "Thunderstorm"
    else -> "Coastal breeze"
}

val CuratedFallbackMovies: List<MovieItem> = listOf(
    MovieItem(
        id = "curated_tidal_city",
        title = "In the Mood for Love",
        year = "2000",
        language = "EN",
        rating = 8.1,
        director = "Wong Kar-wai",
        runtimeMin = 98,
        overview = "Crimson corridors, rain-slicked asphalt, and restrained longing.",
        letterboxdSlug = "in-the-mood-for-love",
        letterboxdUrl = "https://letterboxd.com/film/in-the-mood-for-love/",
        presetPaletteHex = listOf(0xFF1A0D0E, 0xFF6B1E1F, 0xFFC7422E, 0xFFD99A4E, 0xFF28423F),
        presetArtStyle = "SUNSET_CORRIDOR"
    ),
    MovieItem(
        id = "curated_aftersun",
        title = "Aftersun",
        year = "2022",
        language = "EN",
        rating = 8.0,
        director = "Charlotte Wells",
        runtimeMin = 102,
        overview = "Faded Turkish coast summers, turquoise pools, and memory.",
        letterboxdSlug = "aftersun",
        letterboxdUrl = "https://letterboxd.com/film/aftersun/",
        presetPaletteHex = listOf(0xFF102430, 0xFF24757B, 0xFF7BB8B4, 0xFFE8B788, 0xFFF7E9D7),
        presetArtStyle = "COASTAL"
    ),
    MovieItem(
        id = "curated_lunchbox",
        title = "The Lunchbox",
        year = "2013",
        language = "HI",
        rating = 7.8,
        director = "Ritesh Batra",
        runtimeMin = 104,
        overview = "Warm monsoon letters crossing Mumbai by steel tiffin.",
        letterboxdSlug = "the-lunchbox",
        letterboxdUrl = "https://letterboxd.com/film/the-lunchbox/",
        presetPaletteHex = listOf(0xFF1E2623, 0xFF3E5A52, 0xFF8CA08E, 0xFFD99B52, 0xFFF1E2C6),
        presetArtStyle = "MONSOON"
    ),
    MovieItem(
        id = "curated_arrival",
        title = "Arrival",
        year = "2016",
        language = "EN",
        rating = 7.9,
        director = "Denis Villeneuve",
        runtimeMin = 116,
        overview = "Low coastal mist, slate skies, and quiet circular language.",
        letterboxdSlug = "arrival-2016",
        letterboxdUrl = "https://letterboxd.com/film/arrival-2016/",
        presetPaletteHex = listOf(0xFF111820, 0xFF304452, 0xFF6B7F88, 0xFFBAC4C2, 0xFFE3C8A8),
        presetArtStyle = "MIST"
    ),
    MovieItem(
        id = "curated_masaan",
        title = "Masaan",
        year = "2015",
        language = "HI",
        rating = 8.1,
        director = "Neeraj Ghaywan",
        runtimeMin = 109,
        overview = "Ganga twilight reflections, brass lanterns, and quiet grace.",
        letterboxdSlug = "masaan",
        letterboxdUrl = "https://letterboxd.com/film/masaan/",
        presetPaletteHex = listOf(0xFF0E1B24, 0xFF1F4255, 0xFF4F7B84, 0xFFD67E44, 0xFFF4D19E),
        presetArtStyle = "TWILIGHT"
    )
)
