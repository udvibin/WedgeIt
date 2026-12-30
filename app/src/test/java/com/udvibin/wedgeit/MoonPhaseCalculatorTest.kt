package com.udvibin.wedgeit

import com.udvibin.wedgeit.domain.MoonPhaseCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MoonPhaseCalculatorTest {

    private val refNewMoonMs = 947_182_440_000L // 2000-01-06T18:14:00Z
    private val synodicMs = (29.53058867 * 86_400_000.0).toLong()

    @Test
    fun referenceNewMoonIsZeroIllumination() {
        val info = MoonPhaseCalculator.calculate(refNewMoonMs)
        assertEquals("New Moon", info.phaseName)
        assertEquals(0, info.illuminationPct)
        assertTrue(info.isWaxing)
    }

    @Test
    fun halfCycleIsFullMoon() {
        val info = MoonPhaseCalculator.calculate(refNewMoonMs + synodicMs / 2)
        assertEquals("Full Moon", info.phaseName)
        assertTrue(info.illuminationPct >= 99)
    }

    @Test
    fun quarterCyclesAreWaxingAndWaning() {
        val firstQ = MoonPhaseCalculator.calculate(refNewMoonMs + synodicMs / 4)
        assertEquals("First Quarter", firstQ.phaseName)
        assertTrue(firstQ.illuminationPct in 45..55)
        assertTrue(firstQ.isWaxing)

        val lastQ = MoonPhaseCalculator.calculate(refNewMoonMs + (synodicMs * 3) / 4)
        assertEquals("Last Quarter", lastQ.phaseName)
        assertTrue(lastQ.illuminationPct in 45..55)
        assertFalse(lastQ.isWaxing)
    }

    @Test
    fun handlesPreEpochDatesCleanly() {
        val info = MoonPhaseCalculator.calculate(refNewMoonMs - synodicMs / 2)
        assertEquals("Full Moon", info.phaseName)
        assertTrue(info.phaseFraction in 0.0..1.0)
    }
}
