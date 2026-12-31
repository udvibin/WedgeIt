package com.udvibin.wedgeit.domain

import java.time.Instant
import java.time.ZoneId
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Pure-Kotlin 24-hour celestial engine.
 * Anchors the entire sky palette, ocean palette, sun/moon arc, water reflection column,
 * single-hue drifting atmospheric particles, and AQI haze veil directly to real sunrise/sunset.
 * All colors are ARGB Longs (0xAARRGGBB) so this engine stays 100% JVM unit-testable.
 */
data class CelestialState(
    val hourFloat: Float,
    val sunriseHour: Float,
    val sunsetHour: Float,
    val isDaylight: Boolean,
    val sunProgress: Float,
    val sunAlpha: Float,
    val sunXFrac: Float,
    val sunYFrac: Float,
    val moonProgress: Float,
    val moonAlpha: Float,
    val moonXFrac: Float,
    val moonYFrac: Float,
    val moonPhaseFraction: Double,
    val moonBrightnessFactor: Float,
    val skyStops: List<Long>,
    val seaBack: Long,
    val seaMid: Long,
    val seaFront: Long,
    val seaDeep: Long,
    val glitterColor: Long,
    val particleColor: Long,
    val sunCore: Long,
    val sunGlow: Long,
    val aqiHazeStrength: Float,
    val aqiHazeColor: Long,
    val cloudCover: Float,
    val waveAvdTier: ResolvedMood,
    val activeLightXFrac: Float,
    val phaseLabel: String
)

object CelestialEngine {

    private data class Keyframe(
        val hour: Float,
        val sky0: Long,
        val sky1: Long,
        val sky2: Long,
        val sky3: Long,
        val seaBack: Long,
        val seaMid: Long,
        val seaFront: Long,
        val seaDeep: Long,
        val glitter: Long,
        val particle: Long,
        val sunCore: Long,
        val sunGlow: Long
    )

    fun compute(
        epochMs: Long,
        sunriseEpochMs: Long? = null,
        sunsetEpochMs: Long? = null,
        moon: MoonPhaseInfo = MoonPhaseCalculator.calculate(epochMs),
        aqiValue: Int? = null,
        weatherCode: Int = 0,
        forcedHourFloat: Float? = null,
        forcedMood: TidalMood = TidalMood.AUTO,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): CelestialState {
        val srHour = sunriseEpochMs?.takeIf { it > 0L }
            ?.let { epochToHourFloat(it, zoneId) }
            ?.coerceIn(4.0f, 9.5f) ?: 6.75f
        val ssHour = sunsetEpochMs?.takeIf { it > 0L }
            ?.let { epochToHourFloat(it, zoneId) }
            ?.coerceIn(16.0f, 21.5f) ?: 18.0f

        val hour = when {
            forcedHourFloat != null -> ((forcedHourFloat % 24f) + 24f) % 24f
            forcedMood == TidalMood.SUMMER_DAY -> (srHour + ssHour) / 2f
            forcedMood == TidalMood.GOLDEN_HOUR -> (ssHour - 0.12f).coerceIn(0f, 23.9f)
            forcedMood == TidalMood.MIDNIGHT_TIDE -> 23.5f
            else -> epochToHourFloat(epochMs, zoneId)
        }

        val solarNoon = (srHour + ssHour) / 2f
        val keyframes = listOf(
            // Deep Midnight
            Keyframe(
                hour = 0.0f,
                sky0 = 0xFF040A17, sky1 = 0xFF0A1730, sky2 = 0xFF122645, sky3 = 0xFF1B3554,
                seaBack = 0xFF132F48, seaMid = 0xFF0B2236, seaFront = 0xFF061626, seaDeep = 0xFF030D17,
                glitter = 0xFFCBE4F5, particle = 0xFFCFE6F7, sunCore = 0xFFF4F7FA, sunGlow = 0xFF7CAFD4
            ),
            // Pre-Dawn Blue
            Keyframe(
                hour = (srHour - 0.85f).coerceAtLeast(1.0f),
                sky0 = 0xFF0E1D3D, sky1 = 0xFF283A63, sky2 = 0xFF6B536E, sky3 = 0xFFB87E78,
                seaBack = 0xFF294A63, seaMid = 0xFF19354B, seaFront = 0xFF0E2133, seaDeep = 0xFF07131E,
                glitter = 0xFFF2D6BD, particle = 0xFFFFE5BC, sunCore = 0xFFFFE9C4, sunGlow = 0xFFE8936C
            ),
            // Exact Sunrise
            Keyframe(
                hour = srHour,
                sky0 = 0xFF274A7A, sky1 = 0xFF6E779A, sky2 = 0xFFD9957E, sky3 = 0xFFF9D5AA,
                seaBack = 0xFF3E788E, seaMid = 0xFF235266, seaFront = 0xFF123244, seaDeep = 0xFF081B27,
                glitter = 0xFFFFE3B5, particle = 0xFFFFE5BC, sunCore = 0xFFFFF2CF, sunGlow = 0xFFFFB278
            ),
            // Crisp Morning
            Keyframe(
                hour = (srHour + 2.0f).coerceAtMost(solarNoon - 0.5f),
                sky0 = 0xFF1C6BB0, sky1 = 0xFF4CA0D6, sky2 = 0xFF9AD1EC, sky3 = 0xFFEAF5F8,
                seaBack = 0xFF1D89A3, seaMid = 0xFF0F627D, seaFront = 0xFF093B52, seaDeep = 0xFF042030,
                glitter = 0xFFFFFFFF, particle = 0xFFFFFFFF, sunCore = 0xFFFFF9E0, sunGlow = 0xFFFFDB8C
            ),
            // Solar Noon
            Keyframe(
                hour = solarNoon,
                sky0 = 0xFF1264B5, sky1 = 0xFF3B9BD8, sky2 = 0xFF8CD3EE, sky3 = 0xFFE1F3F7,
                seaBack = 0xFF0D8E9E, seaMid = 0xFF08657B, seaFront = 0xFF053B52, seaDeep = 0xFF031F2E,
                glitter = 0xFFFFFFFF, particle = 0xFFFFFFFF, sunCore = 0xFFFFFBEC, sunGlow = 0xFFFFDC85
            ),
            // Late Afternoon
            Keyframe(
                hour = (ssHour - 1.5f).coerceAtLeast(solarNoon + 0.5f),
                sky0 = 0xFF215D94, sky1 = 0xFF5683AA, sky2 = 0xFFBC9E8E, sky3 = 0xFFF4D1A6,
                seaBack = 0xFF1F6E85, seaMid = 0xFF11495E, seaFront = 0xFF092A3A, seaDeep = 0xFF051824,
                glitter = 0xFFFFE5B4, particle = 0xFFFFE7BA, sunCore = 0xFFFFEBB8, sunGlow = 0xFFFFB266
            ),
            // Exact Sunset
            Keyframe(
                hour = ssHour,
                sky0 = 0xFF1E325D, sky1 = 0xFF6A4870, sky2 = 0xFFD96D4F, sky3 = 0xFFF7B975,
                seaBack = 0xFF265D73, seaMid = 0xFF143C50, seaFront = 0xFF0A2130, seaDeep = 0xFF05121D,
                glitter = 0xFFFFCF86, particle = 0xFFFFD794, sunCore = 0xFFFFE79F, sunGlow = 0xFFFF884E
            ),
            // Blue Hour Dusk
            Keyframe(
                hour = (ssHour + 0.95f).coerceAtMost(22.5f),
                sky0 = 0xFF0B1633, sky1 = 0xFF1F2B52, sky2 = 0xFF423C63, sky3 = 0xFF6E4B63,
                seaBack = 0xFF173652, seaMid = 0xFF0D243A, seaFront = 0xFF071626, seaDeep = 0xFF040D17,
                glitter = 0xFFCFE0F0, particle = 0xFFD2E2F2, sunCore = 0xFFEAEFF5, sunGlow = 0xFF7CA4C7
            ),
            // Midnight wrap
            Keyframe(
                hour = 24.0f,
                sky0 = 0xFF040A17, sky1 = 0xFF0A1730, sky2 = 0xFF122645, sky3 = 0xFF1B3554,
                seaBack = 0xFF132F48, seaMid = 0xFF0B2236, seaFront = 0xFF061626, seaDeep = 0xFF030D17,
                glitter = 0xFFCBE4F5, particle = 0xFFCFE6F7, sunCore = 0xFFF4F7FA, sunGlow = 0xFF7CAFD4
            )
        )

        val k = interpolateKeyframes(keyframes, hour)

        // Exact Sun arc: rises on left horizon at sunriseHour, peaks at solar noon, sets right horizon at sunsetHour
        val dayLen = (ssHour - srHour).coerceAtLeast(1f)
        val rawSunProg = (hour - srHour) / dayLen
        val sunProgress = rawSunProg.coerceIn(0f, 1f)
        val isDaylight = hour in srHour..ssHour
        val sunAlpha = when {
            rawSunProg in 0.08f..0.92f -> 1f
            rawSunProg in -0.06f..0.08f -> ((rawSunProg + 0.06f) / 0.14f).coerceIn(0f, 1f)
            rawSunProg in 0.92f..1.06f -> ((1.06f - rawSunProg) / 0.14f).coerceIn(0f, 1f)
            else -> 0f
        }
        val sunX = 0.12f + 0.76f * sunProgress
        val sunY = 0.46f - 0.28f * sin(PI * sunProgress).toFloat()

        // Exact Moon arc across the night span (sunsetHour -> next sunriseHour)
        val nightLen = (24f - ssHour) + srHour
        val nightElapsed = when {
            hour >= ssHour -> hour - ssHour
            hour <= srHour -> (24f - ssHour) + hour
            else -> -1f
        }
        val rawMoonProg = if (nightElapsed >= 0f) nightElapsed / nightLen else -1f
        val moonProgress = rawMoonProg.coerceIn(0f, 1f)
        val moonAlpha = when {
            rawMoonProg in 0.08f..0.92f -> 1f
            rawMoonProg in 0.0f..0.08f -> (rawMoonProg / 0.08f).coerceIn(0f, 1f)
            rawMoonProg in 0.92f..1.0f -> ((1.0f - rawMoonProg) / 0.08f).coerceIn(0f, 1f)
            else -> 0f
        }
        val moonX = 0.12f + 0.76f * moonProgress
        val moonY = 0.46f - 0.28f * sin(PI * moonProgress).toFloat()
        val moonBrightnessFactor = (moon.illuminationPct / 100f).coerceIn(0f, 1f)

        // Modulate night sky & sea luminance smoothly by real lunar illumination
        // (Full Moon -> bright moonlit silver-indigo; New Moon -> deep velvety dark sky)
        val sky0: Long
        val sky1: Long
        val sky2: Long
        val sky3: Long
        val seaBackAdj: Long
        val seaMidAdj: Long
        val seaFrontAdj: Long
        val glitterAdj: Long
        if (moonAlpha > 0.05f) {
            val w = moonAlpha
            val brightTarget = 0xFF1F3859L
            val darkTarget = 0xFF020610L
            val shift: (Long, Float) -> Long = { base, strength ->
                if (moonBrightnessFactor >= 0.5f) {
                    val t = ((moonBrightnessFactor - 0.5f) * 2f) * 0.34f * w * strength
                    lerpColor(base, brightTarget, t)
                } else {
                    val t = ((0.5f - moonBrightnessFactor) * 2f) * 0.42f * w * strength
                    lerpColor(base, darkTarget, t)
                }
            }
            sky0 = shift(k.sky0, 1.0f)
            sky1 = shift(k.sky1, 0.9f)
            sky2 = shift(k.sky2, 0.8f)
            sky3 = shift(k.sky3, 0.65f)
            seaBackAdj = shift(k.seaBack, 0.75f)
            seaMidAdj = shift(k.seaMid, 0.6f)
            seaFrontAdj = shift(k.seaFront, 0.45f)
            glitterAdj = lerpColor(0xFF6B859CL, 0xFFEBF5FFL, moonBrightnessFactor)
        } else {
            sky0 = k.sky0; sky1 = k.sky1; sky2 = k.sky2; sky3 = k.sky3
            seaBackAdj = k.seaBack; seaMidAdj = k.seaMid; seaFrontAdj = k.seaFront
            glitterAdj = k.glitter
        }

        // Visual cloud cover & AQI haze baked right into the atmosphere
        val cloudCover = when (weatherCode) {
            0 -> 0f
            1 -> 0.14f
            2 -> 0.34f
            3 -> 0.56f
            45, 48 -> 0.62f
            in listOf(51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82, 95, 96, 99) -> 0.68f
            else -> 0.22f
        }
        val aqiHazeStrength = when {
            aqiValue == null || aqiValue <= 80 -> 0f
            else -> ((aqiValue - 80) / 300f).coerceIn(0f, 0.58f)
        }
        val aqiHazeColor = if (isDaylight) 0xFFCDB999L else 0xFF6B6572L

        // Which RenderThread natural ocean AVD tint matches this exact solar moment
        val goldenWindow = 1.25f
        val waveAvdTier = when {
            kotlin.math.abs(hour - srHour) <= goldenWindow -> ResolvedMood.GOLDEN_HOUR
            kotlin.math.abs(hour - ssHour) <= goldenWindow -> ResolvedMood.GOLDEN_HOUR
            isDaylight -> ResolvedMood.SUMMER_DAY
            else -> ResolvedMood.MIDNIGHT_TIDE
        }

        val activeLightX = if (sunAlpha >= moonAlpha) sunX else moonX

        val phaseLabel = when {
            kotlin.math.abs(hour - srHour) <= 0.45f -> "Sunrise"
            kotlin.math.abs(hour - ssHour) <= 0.45f -> "Sunset"
            hour in (srHour - 0.85f)..srHour -> "Dawn"
            hour in ssHour..(ssHour + 0.9f) -> "Dusk"
            hour in (ssHour - 1.3f)..ssHour -> "Golden Hour"
            kotlin.math.abs(hour - solarNoon) <= 1.5f -> "Solar Noon"
            isDaylight -> if (hour < solarNoon) "Morning" else "Afternoon"
            else -> "Night"
        }

        return CelestialState(
            hourFloat = hour,
            sunriseHour = srHour,
            sunsetHour = ssHour,
            isDaylight = isDaylight,
            sunProgress = sunProgress,
            sunAlpha = sunAlpha,
            sunXFrac = sunX,
            sunYFrac = sunY,
            moonProgress = moonProgress,
            moonAlpha = moonAlpha,
            moonXFrac = moonX,
            moonYFrac = moonY,
            moonPhaseFraction = moon.phaseFraction,
            moonBrightnessFactor = moonBrightnessFactor,
            skyStops = listOf(sky0, sky1, sky2, sky3),
            seaBack = seaBackAdj,
            seaMid = seaMidAdj,
            seaFront = seaFrontAdj,
            seaDeep = k.seaDeep,
            glitterColor = glitterAdj,
            particleColor = k.particle,
            sunCore = k.sunCore,
            sunGlow = k.sunGlow,
            aqiHazeStrength = aqiHazeStrength,
            aqiHazeColor = aqiHazeColor,
            cloudCover = cloudCover,
            waveAvdTier = waveAvdTier,
            activeLightXFrac = activeLightX,
            phaseLabel = phaseLabel
        )
    }

    fun formatHourLabel(hourFloat: Float): String {
        val norm = ((hourFloat % 24f) + 24f) % 24f
        val totalMin = (norm * 60f).roundToInt().coerceIn(0, 1439)
        val h24 = totalMin / 60
        val m = totalMin % 60
        val ampm = if (h24 < 12) "AM" else "PM"
        val h12 = when {
            h24 == 0 -> 12
            h24 > 12 -> h24 - 12
            else -> h24
        }
        return "%d:%02d %s".format(h12, m, ampm)
    }

    private fun epochToHourFloat(epochMs: Long, zoneId: ZoneId): Float {
        val dt = Instant.ofEpochMilli(epochMs).atZone(zoneId).toLocalTime()
        return dt.hour + dt.minute / 60f + dt.second / 3600f
    }

    private fun interpolateKeyframes(frames: List<Keyframe>, hour: Float): Keyframe {
        val h = hour.coerceIn(0f, 24f)
        for (i in 0 until frames.lastIndex) {
            val a = frames[i]
            val b = frames[i + 1]
            if (h in a.hour..b.hour) {
                val span = (b.hour - a.hour).coerceAtLeast(0.001f)
                val t = ((h - a.hour) / span).coerceIn(0f, 1f)
                // Smoothstep easing for ultra-natural dawn/dusk transitions
                val s = t * t * (3f - 2f * t)
                return Keyframe(
                    hour = h,
                    sky0 = lerpColor(a.sky0, b.sky0, s),
                    sky1 = lerpColor(a.sky1, b.sky1, s),
                    sky2 = lerpColor(a.sky2, b.sky2, s),
                    sky3 = lerpColor(a.sky3, b.sky3, s),
                    seaBack = lerpColor(a.seaBack, b.seaBack, s),
                    seaMid = lerpColor(a.seaMid, b.seaMid, s),
                    seaFront = lerpColor(a.seaFront, b.seaFront, s),
                    seaDeep = lerpColor(a.seaDeep, b.seaDeep, s),
                    glitter = lerpColor(a.glitter, b.glitter, s),
                    particle = lerpColor(a.particle, b.particle, s),
                    sunCore = lerpColor(a.sunCore, b.sunCore, s),
                    sunGlow = lerpColor(a.sunGlow, b.sunGlow, s)
                )
            }
        }
        return frames.last()
    }

    fun lerpColor(c0: Long, c1: Long, t: Float): Long {
        val f = t.coerceIn(0f, 1f)
        val a0 = ((c0 ushr 24) and 0xFF).toFloat()
        val r0 = ((c0 ushr 16) and 0xFF).toFloat()
        val g0 = ((c0 ushr 8) and 0xFF).toFloat()
        val b0 = (c0 and 0xFF).toFloat()

        val a1 = ((c1 ushr 24) and 0xFF).toFloat()
        val r1 = ((c1 ushr 16) and 0xFF).toFloat()
        val g1 = ((c1 ushr 8) and 0xFF).toFloat()
        val b1 = (c1 and 0xFF).toFloat()

        val a = (a0 + (a1 - a0) * f).roundToInt().coerceIn(0, 255).toLong()
        val r = (r0 + (r1 - r0) * f).roundToInt().coerceIn(0, 255).toLong()
        val g = (g0 + (g1 - g0) * f).roundToInt().coerceIn(0, 255).toLong()
        val b = (b0 + (b1 - b0) * f).roundToInt().coerceIn(0, 255).toLong()
        return (a shl 24) or (r shl 16) or (g shl 8) or b
    }
}
