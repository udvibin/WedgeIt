package com.udvibin.wedgeit.domain

import java.net.URLEncoder
import java.util.Locale

/**
 * Pure-Kotlin deep-link URL builders for District, BookMyShow, Letterboxd, and browsers.
 */
object DeepLinkBuilder {

    fun citySlug(cityName: String): String {
        val lower = cityName.trim().lowercase(Locale.US)
        return when {
            lower.contains("gurugram") || lower.contains("gurgaon") -> "national-capital-region-ncr"
            lower.contains("delhi") || lower.contains("noida") || lower.contains("ncr") -> "national-capital-region-ncr"
            lower.contains("bengaluru") || lower.contains("bangalore") -> "bengaluru"
            lower.contains("mumbai") -> "mumbai"
            lower.contains("hyderabad") -> "hyderabad"
            lower.contains("chennai") -> "chennai"
            lower.contains("pune") -> "pune"
            lower.contains("kolkata") -> "kolkata"
            lower.isBlank() -> "national-capital-region-ncr"
            else -> lower.replace(Regex("[^a-z0-9]+"), "-").trim('-')
        }
    }

    fun ticketingWebUrl(app: TicketingApp, cityName: String): String = when (app) {
        TicketingApp.DISTRICT -> "https://www.district.in/movies"
        TicketingApp.BOOKMYSHOW -> "https://in.bookmyshow.com/explore/movies-${citySlug(cityName)}"
    }

    fun letterboxdFilmUrl(movie: MovieItem): String {
        movie.letterboxdUrl?.takeIf { it.startsWith("http") }?.let { return it }
        movie.letterboxdSlug?.takeIf { it.isNotBlank() }?.let {
            return "https://letterboxd.com/film/$it/"
        }
        return letterboxdSearchUrl(movie.title)
    }

    fun letterboxdSearchUrl(title: String): String {
        val encoded = URLEncoder.encode(title.trim(), "UTF-8")
        return "https://letterboxd.com/search/$encoded/"
    }

    fun letterboxdWatchlistUrl(username: String): String {
        val clean = username.trim().removePrefix("@").trim('/')
        return "https://letterboxd.com/$clean/watchlist/"
    }

    fun tmdbBackdropUrl(path: String): String =
        "https://image.tmdb.org/t/p/w780$path"
}
