package com.udvibin.wedgeit.domain

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Anti-silo routing for the 2-Second Spark Vault:
 *  - + TASK  -> routes directly into Daily/Weekly Tasks (One-Pager Afternoon slot)
 *  - + WATCH -> routes directly into Movies / Watchlist (with Letterboxd search URL)
 *  - + IDEA  -> stays in Spark Vault with 7-day soft expiry unless pinned
 */
object SparkRouter {
    const val SPARK_EXPIRY_MS: Long = 7L * 86_400_000L

    sealed interface RoutedEntry {
        data class NewTask(val task: TaskItem) : RoutedEntry
        data class NewWatch(val movie: MovieItem) : RoutedEntry
        data class NewIdea(val spark: SparkItem) : RoutedEntry
    }

    fun route(
        rawText: String,
        type: SparkType,
        bucket: TaskBucket = TaskBucket.DAILY,
        nowEpochMs: Long,
        idSuffix: String
    ): RoutedEntry? {
        val clean = rawText.trim()
        if (clean.isEmpty()) return null
        return when (type) {
            SparkType.TASK -> RoutedEntry.NewTask(
                TaskItem(
                    id = "task_$idSuffix",
                    text = clean,
                    bucket = bucket,
                    completed = false,
                    createdAtEpochMs = nowEpochMs
                )
            )
            SparkType.WATCH -> RoutedEntry.NewWatch(
                MovieItem(
                    id = "watch_$idSuffix",
                    title = clean,
                    language = "EN",
                    letterboxdSlug = MovieParsers.slugify(clean),
                    letterboxdUrl = DeepLinkBuilder.letterboxdSearchUrl(clean),
                    onWatchlist = true
                )
            )
            SparkType.IDEA -> RoutedEntry.NewIdea(
                SparkItem(
                    id = "spark_$idSuffix",
                    text = clean,
                    pinned = false,
                    createdAtEpochMs = nowEpochMs,
                    expiresAtEpochMs = nowEpochMs + SPARK_EXPIRY_MS
                )
            )
        }
    }

    fun pruneExpiredSparks(sparks: List<SparkItem>, nowEpochMs: Long): List<SparkItem> =
        sparks.filter { it.pinned || it.expiresAtEpochMs == 0L || it.expiresAtEpochMs > nowEpochMs }

    fun exportToMarkdown(
        sparks: List<SparkItem>,
        tasks: List<TaskItem>,
        watchlist: List<MovieItem>,
        nowEpochMs: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val dateStr = Instant.ofEpochMilli(nowEpochMs)
            .atZone(zoneId)
            .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))

        return buildString {
            appendLine("# WedgeIt Export ($dateStr)")
            appendLine()
            appendLine("## Sparks & Ideas")
            if (sparks.isEmpty()) {
                appendLine("- *(empty)*")
            } else {
                sparks.forEach { s ->
                    val pin = if (s.pinned) "📌 " else ""
                    appendLine("- $pin${s.text}")
                }
            }
            appendLine()
            appendLine("## Tasks")
            if (tasks.isEmpty()) {
                appendLine("- *(empty)*")
            } else {
                tasks.forEach { t ->
                    val mark = if (t.completed) "x" else " "
                    appendLine("- [$mark] (${t.bucket.label}) ${t.text}")
                }
            }
            appendLine()
            appendLine("## Watchlist")
            if (watchlist.isEmpty()) {
                appendLine("- *(empty)*")
            } else {
                watchlist.forEach { m ->
                    val year = if (m.year.isNotBlank()) " (${m.year})" else ""
                    appendLine("- ${m.title}$year")
                }
            }
        }
    }
}
