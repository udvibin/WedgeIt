package com.udvibin.wedgeit.domain

import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Resolves both the Tidal Wave mood palette (Day / Golden Hour / Midnight Tide)
 * and the Circadian middle slot of The One-Pager widget.
 */
object CircadianEngine {

    fun defaultSlotForHour(hourOfDay: Int): CircadianSlot = when (hourOfDay) {
        in 6..11 -> CircadianSlot.BRIEF
        in 12..17 -> CircadianSlot.TASKS
        in 18..21 -> CircadianSlot.TONIGHT
        else -> CircadianSlot.NIGHT
    }

    fun boundaryKey(epochMs: Long, zoneId: ZoneId = ZoneId.systemDefault()): String {
        val dt = LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMs), zoneId)
        val slot = defaultSlotForHour(dt.hour)
        // Late night before 6am belongs to previous night's cycle boundary for consistency
        val date = if (dt.hour < 6) dt.toLocalDate().minusDays(1) else dt.toLocalDate()
        return "${date}_${slot.name}"
    }

    fun resolveSlot(
        epochMs: Long,
        autoSwitch: Boolean,
        override: SlotOverride?,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): CircadianSlot {
        val dt = LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMs), zoneId)
        val currentBoundary = boundaryKey(epochMs, zoneId)
        if (override != null && (!autoSwitch || override.activeBoundaryKey == currentBoundary)) {
            return override.slot
        }
        return defaultSlotForHour(dt.hour)
    }

    fun resolveMood(
        setting: TidalMood,
        epochMs: Long,
        sunriseEpochMs: Long? = null,
        sunsetEpochMs: Long? = null,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): ResolvedMood {
        return when (setting) {
            TidalMood.SUMMER_DAY -> ResolvedMood.SUMMER_DAY
            TidalMood.GOLDEN_HOUR -> ResolvedMood.GOLDEN_HOUR
            TidalMood.MIDNIGHT_TIDE -> ResolvedMood.MIDNIGHT_TIDE
            TidalMood.AUTO -> {
                if (sunriseEpochMs != null && sunsetEpochMs != null && sunsetEpochMs > sunriseEpochMs) {
                    val goldenWindowMs = 75L * 60_000L
                    val duskEndMs = sunsetEpochMs + 45L * 60_000L
                    val dawnStartMs = sunriseEpochMs - 30L * 60_000L
                    when {
                        epochMs in (sunsetEpochMs - goldenWindowMs)..duskEndMs -> ResolvedMood.GOLDEN_HOUR
                        epochMs in dawnStartMs..(sunriseEpochMs + 45L * 60_000L) -> ResolvedMood.GOLDEN_HOUR
                        epochMs in sunriseEpochMs..sunsetEpochMs -> ResolvedMood.SUMMER_DAY
                        else -> ResolvedMood.MIDNIGHT_TIDE
                    }
                } else {
                    val hour = LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMs), zoneId).hour
                    when (hour) {
                        in 7..16 -> ResolvedMood.SUMMER_DAY
                        in 17..19 -> ResolvedMood.GOLDEN_HOUR
                        else -> ResolvedMood.MIDNIGHT_TIDE
                    }
                }
            }
        }
    }

    fun nextSlot(current: CircadianSlot): CircadianSlot = when (current) {
        CircadianSlot.BRIEF -> CircadianSlot.TASKS
        CircadianSlot.TASKS -> CircadianSlot.TONIGHT
        CircadianSlot.TONIGHT -> CircadianSlot.NIGHT
        CircadianSlot.NIGHT -> CircadianSlot.BRIEF
    }
}
