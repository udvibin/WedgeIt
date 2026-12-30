package com.udvibin.wedgeit

import com.udvibin.wedgeit.domain.CircadianEngine
import com.udvibin.wedgeit.domain.CircadianSlot
import com.udvibin.wedgeit.domain.ResolvedMood
import com.udvibin.wedgeit.domain.SlotOverride
import com.udvibin.wedgeit.domain.TidalMood
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class CircadianEngineTest {

    private val zone = ZoneId.of("UTC")

    private fun ms(y: Int, m: Int, d: Int, h: Int, min: Int = 0): Long =
        LocalDateTime.of(y, m, d, h, min).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun defaultSlotTransitionsAcrossDay() {
        assertEquals(CircadianSlot.BRIEF, CircadianEngine.defaultSlotForHour(8))
        assertEquals(CircadianSlot.TASKS, CircadianEngine.defaultSlotForHour(13))
        assertEquals(CircadianSlot.TONIGHT, CircadianEngine.defaultSlotForHour(19))
        assertEquals(CircadianSlot.NIGHT, CircadianEngine.defaultSlotForHour(23))
        assertEquals(CircadianSlot.NIGHT, CircadianEngine.defaultSlotForHour(3))
    }

    @Test
    fun manualOverrideResetsAtNextCircadianBoundary() {
        val morning = ms(2026, 12, 30, 9)
        val afternoon = ms(2026, 12, 30, 14)
        val override = SlotOverride(CircadianSlot.TASKS, CircadianEngine.boundaryKey(morning, zone))

        assertEquals(CircadianSlot.TASKS, CircadianEngine.resolveSlot(morning, true, override, zone))
        // Afternoon boundary differs, so auto-switch clears override back to TASKS naturally;
        // verify with an evening check where override would disagree:
        val evening = ms(2026, 12, 30, 19)
        assertEquals(CircadianSlot.TONIGHT, CircadianEngine.resolveSlot(evening, true, override, zone))
        // When auto-switch is off, manual override persists across boundaries:
        assertEquals(CircadianSlot.TASKS, CircadianEngine.resolveSlot(evening, false, override, zone))
    }

    @Test
    fun resolvesAutoTidalMoodFromSunriseSunset() {
        val sunrise = ms(2026, 12, 30, 7, 0)
        val sunset = ms(2026, 12, 30, 17, 30)
        assertEquals(ResolvedMood.SUMMER_DAY, CircadianEngine.resolveMood(TidalMood.AUTO, ms(2026, 12, 30, 12, 0), sunrise, sunset, zone))
        assertEquals(ResolvedMood.GOLDEN_HOUR, CircadianEngine.resolveMood(TidalMood.AUTO, ms(2026, 12, 30, 17, 0), sunrise, sunset, zone))
        assertEquals(ResolvedMood.MIDNIGHT_TIDE, CircadianEngine.resolveMood(TidalMood.AUTO, ms(2026, 12, 30, 22, 0), sunrise, sunset, zone))
    }
}
