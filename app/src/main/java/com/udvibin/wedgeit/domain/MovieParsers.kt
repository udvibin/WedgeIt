package com.udvibin.wedgeit.domain

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.util.Locale

/**
 * Pure-Kotlin parsers for TMDB Now Playing (strictly Hindi/English),
 * Letterboxd public watchlist HTML, Letterboxd watchlist.csv, and
 * Watchlist x In-Theatres crossover tagging.
 */
object MovieParsers {

    private val json = Json { ignoreUnknownKeys = true }

    fun parseTmdbDiscoverJson(
        rawJson: String,
        includeHindi: Boolean = true,
        includeEnglish: Boolean = true,
        limit: Int = 20
    ): List<MovieItem> {
        if (rawJson.isBlank()) return emptyList()
        return runCatching {
            val results = json.parseToJsonElement(rawJson).jsonObject["results"]?.jsonArray
                ?: return emptyList()
            results.mapNotNull { el ->
                val obj = el.jsonObject
                val lang = obj["original_language"]?.jsonPrimitive?.content?.lowercase(Locale.US).orEmpty()
                val allowed = (lang == "hi" && includeHindi) || (lang == "en" && includeEnglish)
                if (!allowed) return@mapNotNull null

                val id = obj["id"]?.jsonPrimitive?.content?.trim().orEmpty()
                val title = obj["title"]?.jsonPrimitive?.content?.trim().orEmpty()
                if (id.isBlank() || title.isBlank()) return@mapNotNull null

                val releaseDate = obj["release_date"]?.jsonPrimitive?.content.orEmpty()
                val year = releaseDate.take(4)
                val rating = obj["vote_average"]?.jsonPrimitive?.doubleOrNull?.takeIf { it > 0.0 }
                val overview = obj["overview"]?.jsonPrimitive?.content.orEmpty().trim()
                val backdrop = obj["backdrop_path"]?.jsonPrimitive?.content
                    ?.takeIf { it.startsWith("/") && it != "null" }

                MovieItem(
                    id = "tmdb_$id",
                    title = title,
                    year = year,
                    language = lang.uppercase(Locale.US),
                    rating = rating,
                    overview = overview,
                    backdropPath = backdrop,
                    inTheatres = true
                )
            }.take(limit)
        }.getOrDefault(emptyList())
    }

    fun parseLetterboxdWatchlistHtml(html: String, limit: Int = 40): List<MovieItem> {
        if (html.isBlank()) return emptyList()
        val results = mutableListOf<MovieItem>()
        val seen = HashSet<String>()

        // Modern Letterboxd data attributes on poster containers / film links
        val blockRegex = Regex(
            """data-target-link="/film/([^/"']+)/"[^>]*data-item-name="([^"]+)"|data-film-slug="([^"]+)"[^>]*>.*?alt="([^"]+)"""",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
        )
        for (m in blockRegex.findAll(html)) {
            val slug = (m.groupValues[1].ifBlank { m.groupValues[3] }).trim()
            val rawName = (m.groupValues[2].ifBlank { m.groupValues[4] }).trim()
            val decoded = RssBriefParser.decodeEntities(rawName)
            if (slug.isBlank() || decoded.isBlank() || !seen.add(slug)) continue

            val yearMatch = Regex("""\((\d{4})\)$""").find(decoded)
            val year = yearMatch?.groupValues?.getOrNull(1).orEmpty()
            val cleanTitle = if (yearMatch != null) decoded.removeSuffix(yearMatch.value).trim() else decoded

            results.add(
                MovieItem(
                    id = "lb_$slug",
                    title = cleanTitle,
                    year = year,
                    language = "EN",
                    letterboxdSlug = slug,
                    letterboxdUrl = "https://letterboxd.com/film/$slug/",
                    onWatchlist = true
                )
            )
            if (results.size >= limit) return results
        }

        // Secondary simple fallback: <li class="poster-container"> ... data-film-slug + alt
        if (results.isEmpty()) {
            val slugRegex = Regex("""data-film-slug="([a-z0-9-]+)"""", RegexOption.IGNORE_CASE)
            for (m in slugRegex.findAll(html)) {
                val slug = m.groupValues[1]
                if (!seen.add(slug)) continue
                val title = slug.split('-').joinToString(" ") { part ->
                    part.replaceFirstChar { it.titlecase(Locale.US) }
                }
                results.add(
                    MovieItem(
                        id = "lb_$slug",
                        title = title,
                        letterboxdSlug = slug,
                        letterboxdUrl = "https://letterboxd.com/film/$slug/",
                        onWatchlist = true
                    )
                )
                if (results.size >= limit) break
            }
        }
        return results
    }

    fun parseLetterboxdCsv(csv: String, limit: Int = 60): List<MovieItem> {
        val lines = csv.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        if (lines.isEmpty()) return emptyList()
        val startIndex = if (lines.first().contains("Name", ignoreCase = true) &&
            lines.first().contains("Year", ignoreCase = true)
        ) 1 else 0

        val out = mutableListOf<MovieItem>()
        for (i in startIndex until lines.size) {
            val cols = parseCsvRow(lines[i])
            if (cols.size < 2) continue
            val name = cols.getOrNull(1)?.trim().orEmpty()
            val year = cols.getOrNull(2)?.trim().orEmpty()
            val uri = cols.getOrNull(3)?.trim().orEmpty()
            if (name.isBlank()) continue
            val slug = slugify(name)
            out.add(
                MovieItem(
                    id = "lbcsv_${slug}_${year}",
                    title = name,
                    year = year,
                    letterboxdSlug = slug,
                    letterboxdUrl = uri.takeIf { it.startsWith("http") } ?: DeepLinkBuilder.letterboxdSearchUrl(name),
                    onWatchlist = true
                )
            )
            if (out.size >= limit) break
        }
        return out
    }

    fun parseLetterboxdFilmPageHtml(html: String, base: MovieItem): MovieItem {
        if (html.isBlank()) return base
        var synopsis = base.overview
        var director = base.director
        var cast = base.cast
        var lbRating = base.letterboxdRating
        var runtimeMin = base.runtimeMin
        var year = base.year
        var genres = base.genres

        val ldMatch = Regex(
            """<script[^>]*type="application/ld\+json"[^>]*>([\s\S]*?)</script>""",
            RegexOption.IGNORE_CASE
        ).find(html)
        if (ldMatch != null) {
            val cleaned = ldMatch.groupValues[1]
                .replace(Regex("""/\*\s*<!\[CDATA\[\s*\*/"""), "")
                .replace(Regex("""/\*\s*\]\]>\s*\*/"""), "")
                .trim()
            runCatching {
                val obj = json.parseToJsonElement(cleaned).jsonObject
                obj["description"]?.jsonPrimitive?.content?.trim()
                    ?.takeIf { it.isNotBlank() }
                    ?.let { synopsis = RssBriefParser.decodeEntities(it) }
                obj["director"]?.jsonArray?.firstOrNull()?.jsonObject?.get("name")?.jsonPrimitive?.content?.trim()
                    ?.takeIf { it.isNotBlank() }
                    ?.let { director = RssBriefParser.decodeEntities(it) }
                obj["actor"]?.jsonArray
                    ?.mapNotNull { it.jsonObject["name"]?.jsonPrimitive?.content?.trim()?.takeIf(String::isNotBlank) }
                    ?.take(2)
                    ?.takeIf { it.isNotEmpty() }
                    ?.let { list -> cast = list.map { RssBriefParser.decodeEntities(it) } }
                obj["aggregateRating"]?.jsonObject?.get("ratingValue")?.jsonPrimitive?.doubleOrNull
                    ?.takeIf { it > 0.0 && it <= 5.0 }
                    ?.let { lbRating = it }
                obj["duration"]?.jsonPrimitive?.content?.let { iso ->
                    parseIsoDurationMinutes(iso)?.let { runtimeMin = it }
                }
                if (year.isBlank()) {
                    obj["dateCreated"]?.jsonPrimitive?.content?.take(4)
                        ?.takeIf { it.length == 4 && it.all(Char::isDigit) }
                        ?.let { year = it }
                }
                obj["genre"]?.jsonArray
                    ?.mapNotNull { it.jsonPrimitive.content.trim().takeIf(String::isNotBlank) }
                    ?.take(3)
                    ?.takeIf { it.isNotEmpty() }
                    ?.let { genres = it }
            }
        }

        if (synopsis.isBlank()) {
            val metaDesc = Regex(
                """<meta[^>]*name="description"[^>]*content="([^"]+)"""",
                RegexOption.IGNORE_CASE
            ).find(html)?.groupValues?.getOrNull(1)
            if (!metaDesc.isNullOrBlank()) {
                synopsis = RssBriefParser.decodeEntities(metaDesc.trim())
            }
        }

        val imdbId = Regex("""imdb\.com/title/(tt\d+)""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.getOrNull(1) ?: base.imdbId

        return base.copy(
            overview = synopsis,
            director = director,
            cast = cast,
            letterboxdRating = lbRating,
            runtimeMin = runtimeMin,
            year = year,
            genres = genres,
            imdbId = imdbId
        )
    }

    fun parseOmdbRatingJson(rawJson: String): Double? {
        if (rawJson.isBlank()) return null
        return runCatching {
            val raw = json.parseToJsonElement(rawJson).jsonObject["imdbRating"]?.jsonPrimitive?.content?.trim()
            if (raw.isNullOrBlank() || raw.equals("N/A", ignoreCase = true)) null
            else raw.toDoubleOrNull()?.takeIf { it in 0.1..10.0 }
        }.getOrNull()
    }

    private fun parseIsoDurationMinutes(iso: String): Int? {
        val m = Regex("""PT(?:(\d+)H)?(?:(\d+)M)?""", RegexOption.IGNORE_CASE).find(iso) ?: return null
        val h = m.groupValues[1].toIntOrNull() ?: 0
        val min = m.groupValues[2].toIntOrNull() ?: 0
        val total = h * 60 + min
        return total.takeIf { it > 0 }
    }

    fun tagWatchlistCrossovers(
        inTheatres: List<MovieItem>,
        watchlist: List<MovieItem>
    ): List<MovieItem> {
        if (watchlist.isEmpty()) return inTheatres
        val normalizedWatch = watchlist.map { normalizeTitle(it.title) }.toSet()
        return inTheatres.map { movie ->
            val match = normalizeTitle(movie.title) in normalizedWatch
            if (match) movie.copy(onWatchlist = true) else movie
        }
    }

    fun normalizeTitle(title: String): String =
        title.lowercase(Locale.US)
            .replace(Regex("""^(the|a|an)\s+"""), "")
            .replace(Regex("""[^a-z0-9]"""), "")

    fun slugify(title: String): String =
        title.lowercase(Locale.US)
            .replace(Regex("""[^a-z0-9]+"""), "-")
            .trim('-')

    private fun parseCsvRow(line: String): List<String> {
        val result = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                c == '"' && inQuotes && i + 1 < line.length && line[i + 1] == '"' -> {
                    sb.append('"'); i++
                }
                c == '"' -> inQuotes = !inQuotes
                c == ',' && !inQuotes -> {
                    result.add(sb.toString()); sb.setLength(0)
                }
                else -> sb.append(c)
            }
            i++
        }
        result.add(sb.toString())
        return result
    }
}
