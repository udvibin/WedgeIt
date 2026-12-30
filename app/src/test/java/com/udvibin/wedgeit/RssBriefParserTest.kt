package com.udvibin.wedgeit

import com.udvibin.wedgeit.domain.RssBriefParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RssBriefParserTest {

    @Test
    fun parsesRssAndAtomFeedsWithEntityDecoding() {
        val rss = """
            <rss version="2.0"><channel>
              <item>
                <title>Introducing Gemini 4 &amp; faster reasoning - Google Blog</title>
                <link>https://example.com/gemini</link>
                <source>Google Blog</source>
              </item>
              <item>
                <title>Best crypto betting tips today</title>
                <link>https://example.com/spam</link>
              </item>
            </channel></rss>
        """.trimIndent()

        val parsed = RssBriefParser.parseXmlFeed(rss, "News")
        assertEquals(2, parsed.size)
        assertEquals("Introducing Gemini 4 & faster reasoning", parsed[0].title)
        assertTrue(parsed[0].isAi)

        val curated = RssBriefParser.curateBrief(parsed, listOf("AI"), listOf("crypto", "betting"))
        assertEquals(1, curated.size)
        assertEquals("https://example.com/gemini", curated[0].url)

        val drops = RssBriefParser.extractMajorDrops(curated, dismissedIds = emptySet(), nowEpochMs = 0L)
        assertEquals(1, drops.size)
        assertEquals("GOOGLE", drops[0].tag)
    }

    @Test
    fun parsesAtomFeedEntries() {
        val atom = """
            <feed xmlns="http://www.w3.org/2005/Atom">
              <entry>
                <title>Android 16 SDK Beta Released</title>
                <link rel="alternate" href="https://android-developers.googleblog.com/a16"/>
              </entry>
            </feed>
        """.trimIndent()
        val parsed = RssBriefParser.parseXmlFeed(atom, "Android Dev")
        assertEquals(1, parsed.size)
        assertEquals("https://android-developers.googleblog.com/a16", parsed[0].url)
        val drops = RssBriefParser.extractMajorDrops(parsed)
        assertEquals(1, drops.size)
        assertEquals("ANDROID", drops[0].tag)
    }

    @Test
    fun parsesHackerNewsJsonItem() {
        val json = """{"id":42,"title":"Show HN: Local Kotlin LLM engine","url":"https://example.com/llm","time":1798632000}"""
        val item = RssBriefParser.parseHackerNewsItem(json)
        assertEquals("hn_42", item?.id)
        assertTrue(item?.isAi == true)
    }
}
