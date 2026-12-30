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
}
