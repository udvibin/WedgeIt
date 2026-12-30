package com.udvibin.wedgeit.domain

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.ByteArrayInputStream
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element

/**
 * Pure-Kotlin RSS 2.0, Atom, and Hacker News JSON parser with topic scoring,
 * mute-keyword filtering, deduplication, and AI Radar "major drop" detection.
 */
object RssBriefParser {

    private val aiKeywords = listOf(
        "ai", "llm", "gpt", "gemini", "claude", "anthropic", "openai", "deepmind",
        "model", "reasoning", "agent", "multimodal", "diffusion", "weights", "qwen",
        "llama", "mistral", "transformer", "nvidia", "gpu", "kotlin", "android"
    )

    private val majorDropKeywords = listOf(
        "introducing", "announcing", "launch", "launching", "released", "release",
        "now available", "general availability", "gemini", "claude", "gpt-", "o3",
        "o4", "llama", "qwen", "android 16", "android 17", "open weights", "open-source",
        "api", "v2", "v3", "v4", "4.0", "5.0", "sdk", "show hn"
    )

    private val json = Json { ignoreUnknownKeys = true }

    fun parseXmlFeed(
        xml: String,
        defaultSource: String,
        defaultCategory: String = "News",
        fallbackEpochMs: Long = 0L
    ): List<NewsItem> {
        val trimmed = xml.trim()
        if (trimmed.isEmpty()) return emptyList()

        return runCatching {
            val factory = DocumentBuilderFactory.newInstance().apply {
                isNamespaceAware = false
                setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
            }
            val doc = factory.newDocumentBuilder()
                .parse(ByteArrayInputStream(trimmed.toByteArray(Charsets.UTF_8)))
            doc.documentElement.normalize()

            val items = mutableListOf<NewsItem>()
            // RSS 2.0 <item>
            val rssNodes = doc.getElementsByTagName("item")
            for (i in 0 until rssNodes.length) {
                val el = rssNodes.item(i) as? Element ?: continue
                val rawTitle = childText(el, "title")
                val link = childText(el, "link").trim()
                val source = childText(el, "source").ifBlank { defaultSource }
                val pubDate = parseDateToEpochMs(childText(el, "pubDate"), fallbackEpochMs)
                val cleanTitle = cleanGoogleNewsTitle(decodeEntities(rawTitle), source)
                if (cleanTitle.isNotBlank() && link.startsWith("http")) {
                    items.add(
                        NewsItem(
                            id = makeStableId(link, cleanTitle),
                            title = cleanTitle,
                            source = decodeEntities(source).ifBlank { defaultSource },
                            url = link,
                            category = defaultCategory,
                            isAi = isAiRelated(cleanTitle),
                            publishedEpochMs = pubDate
                        )
                    )
                }
            }

            if (items.isNotEmpty()) return@runCatching items

            // Atom <entry>
            val atomNodes = doc.getElementsByTagName("entry")
            for (i in 0 until atomNodes.length) {
                val el = atomNodes.item(i) as? Element ?: continue
                val cleanTitle = decodeEntities(childText(el, "title")).trim()
                val link = extractAtomLink(el)
                val updated = childText(el, "published").ifBlank { childText(el, "updated") }
                val pubEpoch = parseDateToEpochMs(updated, fallbackEpochMs)
                if (cleanTitle.isNotBlank() && link.startsWith("http")) {
                    items.add(
                        NewsItem(
                            id = makeStableId(link, cleanTitle),
                            title = cleanTitle,
                            source = defaultSource,
                            url = link,
                            category = defaultCategory,
                            isAi = isAiRelated(cleanTitle),
                            publishedEpochMs = pubEpoch
                        )
                    )
                }
            }
            items
        }.getOrElse {
            parseRegexFallback(trimmed, defaultSource, defaultCategory, fallbackEpochMs)
        }
    }

    fun parseHackerNewsItem(rawJson: String, fallbackEpochMs: Long = 0L): NewsItem? {
        return runCatching {
            val obj = json.parseToJsonElement(rawJson).jsonObject
            val title = obj["title"]?.jsonPrimitive?.content?.trim().orEmpty()
            val id = obj["id"]?.jsonPrimitive?.content?.trim().orEmpty()
            val url = obj["url"]?.jsonPrimitive?.content?.trim()
                ?.takeIf { it.startsWith("http") }
                ?: if (id.isNotEmpty()) "https://news.ycombinator.com/item?id=$id" else ""
            val epochSec = obj["time"]?.jsonPrimitive?.content?.toLongOrNull()
            if (title.isBlank() || url.isBlank()) return null
            NewsItem(
                id = "hn_$id",
                title = decodeEntities(title),
                source = "Hacker News",
                url = url,
                category = if (isAiRelated(title)) "AI" else "Tech",
                isAi = isAiRelated(title),
                publishedEpochMs = if (epochSec != null) epochSec * 1000L else fallbackEpochMs
            )
        }.getOrNull()
    }

    fun curateBrief(
        rawItems: List<NewsItem>,
        topics: List<String>,
        muteKeywords: List<String>,
        maxItems: Int = 8
    ): List<NewsItem> {
        val normalizedMutes = muteKeywords.map { it.lowercase(Locale.US) }.filter { it.isNotEmpty() }
        val normalizedTopics = topics.map { it.lowercase(Locale.US) }.filter { it.isNotEmpty() }

        val seenUrls = HashSet<String>()
        val seenTitles = HashSet<String>()

        val filtered = rawItems.filter { item ->
            val lower = item.title.lowercase(Locale.US)
            if (normalizedMutes.any { lower.contains(it) }) return@filter false
            val urlKey = item.url.substringBefore('?').lowercase(Locale.US)
            val titleKey = lower.replace(Regex("[^a-z0-9]"), "").take(48)
            if (titleKey.isEmpty()) return@filter false
            seenUrls.add(urlKey) && seenTitles.add(titleKey)
        }

        val scored = filtered.sortedWith(
            compareByDescending<NewsItem> { item ->
                val lower = item.title.lowercase(Locale.US)
                var score = 0
                if (item.isAi) score += 3
                if (normalizedTopics.any { lower.contains(it) || item.category.lowercase(Locale.US).contains(it) }) {
                    score += 2
                }
                score
            }.thenByDescending { it.publishedEpochMs }
        )

        // Guarantee top slice mixes AI + general stories cleanly
        val ai = scored.filter { it.isAi }.take(2)
        val rest = scored.filter { candidate -> ai.none { it.id == candidate.id } }
        return (ai + rest).take(maxItems.coerceAtLeast(1))
    }

    fun extractMajorDrops(
        items: List<NewsItem>,
        dismissedIds: Set<String> = emptySet(),
        muteKeywords: List<String> = emptyList(),
        maxAgeMs: Long = 72L * 3_600_000L,
        nowEpochMs: Long = 0L,
        maxDrops: Int = 3
    ): List<RadarDrop> {
        val normalizedMutes = muteKeywords.map { it.lowercase(Locale.US) }.filter { it.isNotEmpty() }
        val seen = HashSet<String>()
        return items
            .filter { item ->
                if (item.id in dismissedIds) return@filter false
                val lower = item.title.lowercase(Locale.US)
                if (normalizedMutes.any { lower.contains(it) }) return@filter false
                if (nowEpochMs > 0L && item.publishedEpochMs > 0L && nowEpochMs - item.publishedEpochMs > maxAgeMs) {
                    return@filter false
                }
                val hasDropSignal = majorDropKeywords.any { lower.contains(it) }
                val hasAiOrPlatform = isAiRelated(item.title) || lower.contains("android") || lower.contains("kotlin")
                val key = lower.replace(Regex("[^a-z0-9]"), "").take(44)
                hasDropSignal && hasAiOrPlatform && seen.add(key)
            }
            .sortedByDescending { it.publishedEpochMs }
            .take(maxDrops)
            .map { item ->
                val lower = item.title.lowercase(Locale.US)
                val tag = when {
                    lower.contains("gemini") || lower.contains("deepmind") -> "GOOGLE"
                    lower.contains("claude") || lower.contains("anthropic") -> "ANTHROPIC"
                    lower.contains("openai") || lower.contains("gpt") -> "OPENAI"
                    lower.contains("android") || lower.contains("kotlin") -> "ANDROID"
                    lower.contains("open") && lower.contains("weight") -> "OPEN WEIGHTS"
                    else -> "DROP"
                }
                RadarDrop(
                    id = item.id,
                    title = item.title,
                    source = item.source,
                    url = item.url,
                    tag = tag,
                    publishedEpochMs = item.publishedEpochMs
                )
            }
    }

    fun isAiRelated(title: String): Boolean {
        val lower = " ${title.lowercase(Locale.US)} "
        return aiKeywords.any { kw ->
            if (kw.length <= 3) Regex("""\b${Regex.escape(kw)}\b""").containsMatchIn(lower)
            else lower.contains(kw)
        }
    }

    fun decodeEntities(input: String): String = input
        .replace("&amp;", "&")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&apos;", "'")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&#8217;", "'")
        .replace("&#8216;", "'")
        .replace("&#8220;", "\"")
        .replace("&#8221;", "\"")
        .replace("&#8211;", "–")
        .replace("&#8212;", "—")
        .replace(Regex("<[^>]+>"), "")
        .replace(Regex("\\s+"), " ")
        .trim()

    private fun cleanGoogleNewsTitle(title: String, source: String): String {
        val suffix = " - $source"
        return if (source.isNotBlank() && title.endsWith(suffix, ignoreCase = true)) {
            title.removeSuffix(suffix).trim()
        } else {
            title.trim()
        }
    }

    private fun childText(parent: Element, tagName: String): String {
        val nodes = parent.getElementsByTagName(tagName)
        if (nodes.length == 0) return ""
        return nodes.item(0)?.textContent.orEmpty().trim()
    }

    private fun extractAtomLink(entry: Element): String {
        val links = entry.getElementsByTagName("link")
        for (i in 0 until links.length) {
            val el = links.item(i) as? Element ?: continue
            val rel = el.getAttribute("rel")
            val href = el.getAttribute("href").trim()
            if (href.startsWith("http") && (rel.isBlank() || rel.equals("alternate", ignoreCase = true))) {
                return href
            }
        }
        return childText(entry, "id").takeIf { it.startsWith("http") }.orEmpty()
    }

    private fun parseRegexFallback(
        xml: String,
        defaultSource: String,
        defaultCategory: String,
        fallbackEpochMs: Long
    ): List<NewsItem> {
        val itemRegex = Regex("<item>(.*?)</item>", RegexOption.DOT_MATCHES_ALL)
        val titleRegex = Regex("<title>(?:<!\\[CDATA\\[)?(.*?)(?:]]>)?</title>", RegexOption.DOT_MATCHES_ALL)
        val linkRegex = Regex("<link>(?:<!\\[CDATA\\[)?(https?://[^<\\]]+)(?:]]>)?</link>")
        return itemRegex.findAll(xml).mapNotNull { match ->
            val block = match.groupValues[1]
            val title = decodeEntities(titleRegex.find(block)?.groupValues?.getOrNull(1).orEmpty())
            val link = linkRegex.find(block)?.groupValues?.getOrNull(1)?.trim().orEmpty()
            if (title.isBlank() || link.isBlank()) null
            else NewsItem(
                id = makeStableId(link, title),
                title = title,
                source = defaultSource,
                url = link,
                category = defaultCategory,
                isAi = isAiRelated(title),
                publishedEpochMs = fallbackEpochMs
            )
        }.toList()
    }

    private fun parseDateToEpochMs(raw: String, fallback: Long): Long {
        if (raw.isBlank()) return fallback
        runCatching { return ZonedDateTime.parse(raw, DateTimeFormatter.RFC_1123_DATE_TIME).toInstant().toEpochMilli() }
        runCatching { return OffsetDateTime.parse(raw).toInstant().toEpochMilli() }
        runCatching { return Instant.parse(raw).toEpochMilli() }
        return fallback
    }

    private fun makeStableId(url: String, title: String): String {
        val h = (url + "|" + title).hashCode().toUInt().toString(16)
        return "n_$h"
    }
}
