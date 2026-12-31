package com.udvibin.wedgeit.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class CelestialEngineTest {

    private val zone = ZoneId.of("Asia/Kolkata")
    private val baseDay = ZonedDateTime.of(2026, 12, 30, 0, 0, 0, 0, zone)
    private val sunriseMs = baseDay.withHour(7).withMinute(12).toInstant().toEpochMilli()
    private val sunsetMs = baseDay.withHour(17).withMinute(35).toInstant().toEpochMilli()
    private val moon = MoonPhaseCalculator.calculate(sunriseMs)

    @Test
    fun exactSunrisePlacesSunOnLeftHorizonWithWarmParticles() {
        val state = CelestialEngine.compute(
            epochMs = sunriseMs,
            sunriseEpochMs = sunriseMs,
            sunsetEpochMs = sunsetMs,
            moon = moon,
            zoneId = zone
        )
        assertTrue(state.isDaylight)
        assertEquals(0.0f, state.sunProgress, 0.02f)
        assertEquals(0.46f, state.sunYFrac, 0.03f)
        assertEquals(0.12f, state.sunXFrac, 0.03f)
        assertEquals(ResolvedMood.GOLDEN_HOUR, state.waveAvdTier)
        assertEquals(0xFFFFE5BCL, state.particleColor)
    }

    @Test
    fun solarNoonPeaksSunAndUsesWhiteSprayParticles() {
        val state = CelestialEngine.compute(
            epochMs = sunriseMs,
            sunriseEpochMs = sunriseMs,
            sunsetEpochMs = sunsetMs,
            moon = moon,
            forcedHourFloat = (stateHour(sunriseMs) + stateHour(sunsetMs)) / 2f,
            zoneId = zone
        )
        assertTrue(state.isDaylight)
        assertEquals(0.5f, state.sunProgress, 0.02f)
        assertEquals(0.18f, state.sunYFrac, 0.02f)
        assertEquals(1.0f, state.sunAlpha, 0.01f)
        assertEquals(ResolvedMood.SUMMER_DAY, state.waveAvdTier)
        assertEquals(0xFFFFFFFFL, state.particleColor)
    }

    @Test
    fun exactSunsetPlacesSunOnRightHorizonWithAmberParticles() {
        val state = CelestialEngine.compute(
            epochMs = sunsetMs,
            sunriseEpochMs = sunriseMs,
            sunsetEpochMs = sunsetMs,
            moon = moon,
            zoneId = zone
        )
        assertEquals(1.0f, state.sunProgress, 0.02f)
        assertEquals(0.88f, state.sunXFrac, 0.03f)
        assertEquals(ResolvedMood.GOLDEN_HOUR, state.waveAvdTier)
        assertEquals(0xFFFFD794L, state.particleColor)
    }

    @Test
    fun midnightHidesSunShowsMoonAndSilverParticles() {
        val midnightMs = baseDay.withHour(23).withMinute(30).toInstant().toEpochMilli()
        val state = CelestialEngine.compute(
            epochMs = midnightMs,
            sunriseEpochMs = sunriseMs,
            sunsetEpochMs = sunsetMs,
            moon = moon,
            zoneId = zone
        )
        assertFalse(state.isDaylight)
        assertEquals(0.0f, state.sunAlpha, 0.001f)
        assertTrue(state.moonAlpha > 0.9f)
        assertEquals(ResolvedMood.MIDNIGHT_TIDE, state.waveAvdTier)
        assertEquals(0xFFCFE6F7L, state.particleColor)
    }

    @Test
    fun aqiHazeScalesSmoothlyWithPollution() {
        val clean = CelestialEngine.compute(sunriseMs, sunriseMs, sunsetMs, moon, aqiValue = 35, zoneId = zone)
        val polluted = CelestialEngine.compute(sunriseMs, sunriseMs, sunsetMs, moon, aqiValue = 260, zoneId = zone)
        assertEquals(0.0f, clean.aqiHazeStrength, 0.001f)
        assertTrue(polluted.aqiHazeStrength > 0.4f)
    }

    @Test
    fun fullMoonNightIsBrighterThanNewMoonNight() {
        val midnightMs = baseDay.withHour(23).withMinute(30).toInstant().toEpochMilli()
        val fullMoon = MoonPhaseInfo(0.5, 100, "Full Moon", 14.8, false, 0, 15)
        val newMoon = MoonPhaseInfo(0.0, 0, "New Moon", 0.0, true, 15, 0)
        val fullState = CelestialEngine.compute(midnightMs, sunriseMs, sunsetMs, fullMoon, zoneId = zone)
        val newState = CelestialEngine.compute(midnightMs, sunriseMs, sunsetMs, newMoon, zoneId = zone)

        assertTrue(fullState.moonBrightnessFactor > newState.moonBrightnessFactor)
        fun luminance(c: Long): Double {
            val r = (c ushr 16) and 0xFF
            val g = (c ushr 8) and 0xFF
            val b = c and 0xFF
            return 0.2126 * r + 0.7152 * g + 0.0722 * b
        }
        assertTrue(luminance(fullState.skyStops[0]) > luminance(newState.skyStops[0]))
    }

    private fun stateHour(ms: Long): Float {
        val t = java.time.Instant.ofEpochMilli(ms).atZone(zone).toLocalTime()
        return t.hour + t.minute / 60f
    }
}
