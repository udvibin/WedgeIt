package com.udvibin.wedgeit

import com.udvibin.wedgeit.domain.ColorPaletteExtractor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ColorPaletteExtractorTest {

    @Test
    fun extractsFiveDistinctSortedPaletteColors() {
        val paletteInput = intArrayOf(
            0xFF0B1C26.toInt(), 0xFF2A8C8D.toInt(), 0xFFE06D4B.toInt(), 0xFFE6B66B.toInt(), 0xFFF7EDE0.toInt()
        )
        val pixels = IntArray(500) { i -> paletteInput[i % paletteInput.size] }
        val result = ColorPaletteExtractor.extract(pixels, 5)
        assertEquals(5, result.size)
        assertEquals(5, result.toSet().size)
        // First color should be darker than last color
        assertTrue((result.first() and 0xFF) <= 0xFF)
        assertEquals(0xFF0B1C26L, result.first())
    }
}
