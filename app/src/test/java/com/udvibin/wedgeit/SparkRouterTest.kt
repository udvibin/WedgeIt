package com.udvibin.wedgeit

import com.udvibin.wedgeit.domain.SparkRouter
import com.udvibin.wedgeit.domain.SparkType
import com.udvibin.wedgeit.domain.TaskBucket
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SparkRouterTest {

    @Test
    fun routesTaskWatchAndIdeaWithoutSilos() {
        val now = 1_000_000L
        val task = SparkRouter.route("Run intervals", SparkType.TASK, TaskBucket.DAILY, now, "1")
        assertTrue(task is SparkRouter.RoutedEntry.NewTask)
        assertEquals(TaskBucket.DAILY, (task as SparkRouter.RoutedEntry.NewTask).task.bucket)

        val watch = SparkRouter.route("Past Lives", SparkType.WATCH, TaskBucket.DAILY, now, "2")
        assertTrue(watch is SparkRouter.RoutedEntry.NewWatch)
        assertTrue((watch as SparkRouter.RoutedEntry.NewWatch).movie.onWatchlist)

        val idea = SparkRouter.route("Vinyl sunset widget", SparkType.IDEA, TaskBucket.DAILY, now, "3")
        assertTrue(idea is SparkRouter.RoutedEntry.NewIdea)
        assertEquals(now + SparkRouter.SPARK_EXPIRY_MS, (idea as SparkRouter.RoutedEntry.NewIdea).spark.expiresAtEpochMs)

        assertNull(SparkRouter.route("   ", SparkType.IDEA, TaskBucket.DAILY, now, "4"))
    }

    @Test
    fun prunesExpiredUnpinnedSparksAndKeepsPinned() {
        val now = 10_000_000L
        val expiredUnpinned = (SparkRouter.route("Old idea", SparkType.IDEA, TaskBucket.DAILY, 0L, "a") as SparkRouter.RoutedEntry.NewIdea).spark.copy(expiresAtEpochMs = now - 100)
        val expiredPinned = expiredUnpinned.copy(id = "spark_b", pinned = true)
        val fresh = expiredUnpinned.copy(id = "spark_c", expiresAtEpochMs = now + 5000)

        val kept = SparkRouter.pruneExpiredSparks(listOf(expiredUnpinned, expiredPinned, fresh), now)
        assertEquals(listOf("spark_b", "spark_c"), kept.map { it.id })

        val md = SparkRouter.exportToMarkdown(kept, emptyList(), emptyList(), now)
        assertTrue(md.contains("# WedgeIt Export"))
        assertTrue(md.contains("📌"))
    }
}
