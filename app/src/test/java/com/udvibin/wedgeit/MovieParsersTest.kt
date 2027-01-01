package com.udvibin.wedgeit

import com.udvibin.wedgeit.domain.MovieParsers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MovieParsersTest {

    @Test
    fun filtersTmdbStrictlyToHindiAndEnglish() {
        val tmdbJson = """
            {
              "results": [
                {"id":1,"title":"The Coastal Film","original_language":"en","release_date":"2026-12-10","vote_average":8.2,"backdrop_path":"/abc.jpg"},
                {"id":2,"title":"Monsoon Story","original_language":"hi","release_date":"2026-12-15","vote_average":7.6},
                {"id":3,"title":"French Drama","original_language":"fr","release_date":"2026-12-18","vote_average":8.0}
              ]
            }
        """.trimIndent()
        val parsed = MovieParsers.parseTmdbDiscoverJson(tmdbJson, includeHindi = true, includeEnglish = true)
        assertEquals(2, parsed.size)
        assertEquals("EN", parsed[0].language)
        assertEquals("HI", parsed[1].language)
        assertEquals("/abc.jpg", parsed[0].backdropPath)
    }

    @Test
    fun parsesLetterboxdHtmlAndCsvAndTagsCrossovers() {
        val html = """
            <div data-target-link="/film/monsoon-story/" data-item-name="Monsoon Story (2026)"></div>
            <div data-film-slug="aftersun"><img alt="Aftersun (2022)"/></div>
        """.trimIndent()
        val watch = MovieParsers.parseLetterboxdWatchlistHtml(html)
        assertEquals(2, watch.size)
        assertEquals("Monsoon Story", watch[0].title)
        assertEquals("2026", watch[0].year)

        val csv = """
            Date,Name,Year,Letterboxd URI
            2026-12-01,"In the Mood for Love",2000,https://boxd.it/123
        """.trimIndent()
        val csvList = MovieParsers.parseLetterboxdCsv(csv)
        assertEquals(1, csvList.size)
        assertEquals("In the Mood for Love", csvList[0].title)

        val theatres = MovieParsers.parseTmdbDiscoverJson(
            """{"results":[{"id":1,"title":"Monsoon Story","original_language":"hi"},{"id":2,"title":"Other Film","original_language":"en"}]}"""
        )
        val tagged = MovieParsers.tagWatchlistCrossovers(theatres, watch)
        assertTrue(tagged[0].onWatchlist)
        assertFalse(tagged[1].onWatchlist)
    }

    @Test
    fun parsesLetterboxdFilmPageJsonLdAndOmdbRating() {
        val sampleHtml = """
            <html><head>
            <script type="application/ld+json">
            /* <![CDATA[ */
            {
              "@type": "Movie",
              "name": "In the Mood for Love",
              "description": "Two neighbors form a strong bond after both suspect extramarital activities of their spouses.",
              "director": [{"@type": "Person", "name": "Wong Kar-Wai"}],
              "actor": [
                {"@type": "Person", "name": "Maggie Cheung"},
                {"@type": "Person", "name": "Tony Leung Chiu-wai"},
                {"@type": "Person", "name": "Siu Ping-Lam"}
              ],
              "duration": "PT1H39M",
              "dateCreated": "2000-05-20",
              "genre": ["Romance", "Drama"],
              "aggregateRating": {"ratingValue": 4.37}
            }
            /* ]]> */
            </script>
            </head><body>
            <a href="http://www.imdb.com/title/tt0118694/">IMDb</a>
            </body></html>
        """.trimIndent()
        val base = com.udvibin.wedgeit.domain.MovieItem(id = "lb_in-the-mood-for-love", title = "In the Mood for Love")
        val enriched = MovieParsers.parseLetterboxdFilmPageHtml(sampleHtml, base)
        assertEquals("Wong Kar-Wai", enriched.director)
        assertEquals(listOf("Maggie Cheung", "Tony Leung Chiu-wai"), enriched.cast)
        assertEquals(4.37, enriched.letterboxdRating!!, 0.001)
        assertEquals(99, enriched.runtimeMin)
        assertEquals("2000", enriched.year)
        assertEquals("tt0118694", enriched.imdbId)
        assertTrue(enriched.overview.startsWith("Two neighbors form a strong bond"))
        assertEquals(listOf("Romance", "Drama"), enriched.genres)

        assertEquals(8.1, MovieParsers.parseOmdbRatingJson("""{"imdbRating":"8.1"}""")!!, 0.001)
        assertEquals(null, MovieParsers.parseOmdbRatingJson("""{"imdbRating":"N/A"}"""))
    }
}
