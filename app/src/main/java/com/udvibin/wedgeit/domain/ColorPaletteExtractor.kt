package com.udvibin.wedgeit.domain

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Pure-Kotlin 5-color film-grade palette extractor working on raw ARGB IntArrays.
 * Zero android.* imports so it is fully unit-testable on the JVM.
 */
object ColorPaletteExtractor {

    fun extract(pixels: IntArray, count: Int = 5): List<Long> {
        if (pixels.isEmpty() || count <= 0) {
            return listOf(0xFF102430, 0xFF24757B, 0xFF7BB8B4, 0xFFE8B788, 0xFFF7E9D7)
        }

        // Quantize RGB into 4-bit buckets (16 levels per channel)
        val buckets = HashMap<Int, IntArray>()
        val step = max(1, pixels.size / 1600)
        var i = 0
        while (i < pixels.size) {
            val argb = pixels[i]
            val a = (argb ushr 24) and 0xFF
            if (a >= 128) {
                val r = (argb ushr 16) and 0xFF
                val g = (argb ushr 8) and 0xFF
                val b = argb and 0xFF
                val key = ((r ushr 4) shl 8) or ((g ushr 4) shl 4) or (b ushr 4)
                val acc = buckets.getOrPut(key) { IntArray(4) }
                acc[0] += 1
                acc[1] += r
                acc[2] += g
                acc[3] += b
            }
            i += step
        }

        if (buckets.isEmpty()) {
            return listOf(0xFF102430, 0xFF24757B, 0xFF7BB8B4, 0xFFE8B788, 0xFFF7E9D7)
        }

        val candidates = buckets.entries
            .sortedByDescending { it.value[0] }
            .map { e ->
                val n = e.value[0]
                val r = e.value[1] / n
                val g = e.value[2] / n
                val b = e.value[3] / n
                Triple(r, g, b)
            }

        val picked = mutableListOf<Triple<Int, Int, Int>>()
        val minDistance = 48
        for (c in candidates) {
            if (picked.size >= count) break
            if (picked.all { colorDist(it, c) >= minDistance }) {
                picked.add(c)
            }
        }
        // Fill remaining slots if the image is nearly monochrome
        if (picked.size < count) {
            for (c in candidates) {
                if (picked.size >= count) break
                if (picked.none { it == c }) {
                    picked.add(c)
                }
            }
        }
        while (picked.size < count) {
            val last = picked.last()
            val factor = 1.0 + (picked.size * 0.12)
            picked.add(
                Triple(
                    min(255, (last.first * factor).toInt()),
                    min(255, (last.second * factor).toInt()),
                    min(255, (last.third * factor).toInt())
                )
            )
        }

        // Sort smoothly by perceptual luminance (dark -> highlight) for cinematic film-strip look
        return picked
            .sortedBy { 0.2126 * it.first + 0.7152 * it.second + 0.0722 * it.third }
            .map { (r, g, b) ->
                (0xFF000000L) or (r.toLong() shl 16) or (g.toLong() shl 8) or b.toLong()
            }
    }

    private fun colorDist(a: Triple<Int, Int, Int>, b: Triple<Int, Int, Int>): Int =
        abs(a.first - b.first) + abs(a.second - b.second) + abs(a.third - b.third)
}
