package com.udvibin.wedgeit.domain

import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Pure-Kotlin CPCB Indian NAQI + US EPA AQI calculator.
 */
object AqiCalculator {

    private data class Breakpoint(
        val cLow: Double,
        val cHigh: Double,
        val iLow: Int,
        val iHigh: Int
    )

    // Official CPCB (India) National Air Quality Index breakpoints (24h equivalent)
    private val IN_PM25 = listOf(
        Breakpoint(0.0, 30.0, 0, 50),
        Breakpoint(30.0, 60.0, 51, 100),
        Breakpoint(60.0, 90.0, 101, 200),
        Breakpoint(90.0, 120.0, 201, 300),
        Breakpoint(120.0, 250.0, 301, 400),
        Breakpoint(250.0, 500.0, 401, 500)
    )

    private val IN_PM10 = listOf(
        Breakpoint(0.0, 50.0, 0, 50),
        Breakpoint(50.0, 100.0, 51, 100),
        Breakpoint(100.0, 250.0, 101, 200),
        Breakpoint(250.0, 350.0, 201, 300),
        Breakpoint(350.0, 430.0, 301, 400),
        Breakpoint(430.0, 700.0, 401, 500)
    )

    // US EPA PM2.5 fallback breakpoints when upstream us_aqi is omitted
    private val US_PM25 = listOf(
        Breakpoint(0.0, 9.0, 0, 50),
        Breakpoint(9.1, 35.4, 51, 100),
        Breakpoint(35.5, 55.4, 101, 150),
        Breakpoint(55.5, 125.4, 151, 200),
        Breakpoint(125.5, 225.4, 201, 300),
        Breakpoint(225.5, 500.4, 301, 500)
    )

    fun compute(
        pm25: Double,
        pm10: Double,
        upstreamUsAqi: Int? = null,
        fetchedAtEpochMs: Long = 0L
    ): AqiReading {
        val safePm25 = pm25.coerceAtLeast(0.0)
        val safePm10 = pm10.coerceAtLeast(0.0)

        val inPm25 = interpolate(safePm25, IN_PM25)
        val inPm10 = interpolate(safePm10, IN_PM10)
        val indianNaqi = max(inPm25, inPm10).coerceIn(0, 500)

        val usAqi = (upstreamUsAqi?.takeIf { it >= 0 } ?: interpolate(safePm25, US_PM25))
            .coerceIn(0, 500)

        val inCategory = indianCategory(indianNaqi)
        val usCategory = usCategory(usAqi)

        return AqiReading(
            indianNaqi = indianNaqi,
            indianCategory = inCategory,
            usAqi = usAqi,
            usCategory = usCategory,
            pm25 = safePm25,
            pm10 = safePm10,
            advice = adviceForIndian(indianNaqi),
            fetchedAtEpochMs = fetchedAtEpochMs
        )
    }

    fun indianCategory(aqi: Int): String = when {
        aqi <= 50 -> "Good"
        aqi <= 100 -> "Satisfactory"
        aqi <= 200 -> "Moderate"
        aqi <= 300 -> "Poor"
        aqi <= 400 -> "Very Poor"
        else -> "Severe"
    }

    fun usCategory(aqi: Int): String = when {
        aqi <= 50 -> "Good"
        aqi <= 100 -> "Moderate"
        aqi <= 150 -> "Sensitive"
        aqi <= 200 -> "Unhealthy"
        aqi <= 300 -> "Very Unhealthy"
        else -> "Hazardous"
    }

    fun adviceForIndian(aqi: Int): String = when {
        aqi <= 50 -> "Crisp air — great for an outdoor run."
        aqi <= 100 -> "Comfortable air for most outdoor plans."
        aqi <= 200 -> "Moderate haze; light outdoor activity is fine."
        aqi <= 300 -> "Limit prolonged heavy cardio outdoors."
        aqi <= 400 -> "Consider indoor workouts and a mask outside."
        else -> "Stay indoors and keep purifier running."
    }

    fun nextRecommended(current: CircadianSlot): CircadianSlot = when (current) {
        CircadianSlot.BRIEF -> CircadianSlot.TASKS
        CircadianSlot.TASKS -> CircadianSlot.TONIGHT
        CircadianSlot.TONIGHT -> CircadianSlot.NIGHT
        CircadianSlot.NIGHT -> CircadianSlot.BRIEF
    }

    private fun interpolate(value: Double, table: List<Breakpoint>): Int {
        if (value <= 0.0) return 0
        for (bp in table) {
            if (value <= bp.cHigh) {
                val ratio = (value - bp.cLow) / (bp.cHigh - bp.cLow).coerceAtLeast(0.0001)
                return (bp.iLow + ratio * (bp.iHigh - bp.iLow)).roundToInt().coerceIn(0, 500)
            }
        }
        return 500
    }
}
