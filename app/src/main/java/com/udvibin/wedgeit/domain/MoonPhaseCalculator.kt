package com.udvibin.wedgeit.domain

import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.roundToInt

/**
 * 100% offline astronomical moon phase calculator using the mean synodic month.
 * Reference New Moon: 2000-01-06T18:14:00Z (epoch ms: 947182440000).
 */
object MoonPhaseCalculator {
    private const val SYNODIC_MONTH_DAYS = 29.53058867
    private const val MS_PER_DAY = 86_400_000.0
    private const val REF_NEW_MOON_EPOCH_MS = 947_182_440_000L

    fun calculate(epochMs: Long): MoonPhaseInfo {
        val elapsedDays = (epochMs - REF_NEW_MOON_EPOCH_MS) / MS_PER_DAY
        val rawFrac = (elapsedDays / SYNODIC_MONTH_DAYS) % 1.0
        val fraction = if (rawFrac < 0.0) rawFrac + 1.0 else rawFrac

        val ageDays = fraction * SYNODIC_MONTH_DAYS
        val illumination = ((1.0 - cos(2.0 * PI * fraction)) * 0.5 * 100.0)
            .roundToInt()
            .coerceIn(0, 100)
        val isWaxing = fraction <= 0.5

        val phaseName = when {
            fraction < 0.03 || fraction >= 0.97 -> "New Moon"
            fraction < 0.22 -> "Waxing Crescent"
            fraction < 0.28 -> "First Quarter"
            fraction < 0.47 -> "Waxing Gibbous"
            fraction < 0.53 -> "Full Moon"
            fraction < 0.72 -> "Waning Gibbous"
            fraction < 0.78 -> "Last Quarter"
            else -> "Waning Crescent"
        }

        val toFullFrac = if (fraction <= 0.5) 0.5 - fraction else 1.5 - fraction
        val toNewFrac = if (fraction == 0.0) 0.0 else 1.0 - fraction

        val daysToFull = ceil(toFullFrac * SYNODIC_MONTH_DAYS).toInt().coerceAtLeast(0)
        val daysToNew = ceil(toNewFrac * SYNODIC_MONTH_DAYS).toInt().coerceAtLeast(0)

        return MoonPhaseInfo(
            phaseFraction = fraction,
            illuminationPct = illumination,
            phaseName = phaseName,
            ageDays = ageDays,
            isWaxing = isWaxing,
            daysToFullMoon = daysToFull,
            daysToNewMoon = daysToNew
        )
    }
}
