package com.udvibin.wedgeit.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.dp
import com.udvibin.wedgeit.domain.CelestialEngine
import com.udvibin.wedgeit.domain.CelestialState
import com.udvibin.wedgeit.domain.MoonPhaseCalculator
import com.udvibin.wedgeit.domain.ResolvedMood
import com.udvibin.wedgeit.domain.TidalMood
import com.udvibin.wedgeit.domain.WeatherAnimKind
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private class AtmosDot(
    val x0: Float,
    val y0: Float,
    val sizeDp: Float,
    val alphaBase: Float,
    val vx: Float,
    val vy: Float,
    val phase: Float,
    val shimmerFreq: Float
)

private class GlitterBar(
    val yFrac: Float,
    val xSpread: Float,
    val widthDp: Float,
    val phase: Float,
    val speed: Float
)

private class CloudPuff(
    val x0: Float,
    val yFrac: Float,
    val rxFrac: Float,
    val ryFrac: Float,
    val speed: Float,
    val alpha: Float
)

private class RainStreak(
    val x0: Float,
    val y0: Float,
    val lenDp: Float,
    val speed: Float,
    val alpha: Float
)

private fun buildAtmosDots(count: Int, seed: Long): List<AtmosDot> {
    var s = seed
    fun next(): Float {
        s = (s * 48271L) % 2147483647L
        return s.toFloat() / 2147483647f
    }
    return List(count) {
        AtmosDot(
            x0 = next(),
            y0 = next(),
            sizeDp = 1.25f + next() * 0.85f,
            alphaBase = 0.16f + next() * 0.44f,
            vx = 0.008f + next() * 0.018f,
            vy = -0.004f + (next() - 0.5f) * 0.009f,
            phase = next() * (2f * PI.toFloat()),
            shimmerFreq = 0.7f + next() * 1.4f
        )
    }
}

private fun buildGlitter(count: Int, seed: Long): List<GlitterBar> {
    var s = seed
    fun next(): Float {
        s = (s * 48271L) % 2147483647L
        return s.toFloat() / 2147483647f
    }
    return List(count) {
        val depth = next()
        GlitterBar(
            yFrac = depth,
            xSpread = (next() - 0.5f) * (0.14f + depth * 0.48f),
            widthDp = 8f + depth * 30f + next() * 14f,
            phase = next() * (2f * PI.toFloat()),
            speed = 0.9f + next() * 1.4f
        )
    }
}

private fun buildClouds(): List<CloudPuff> = listOf(
    CloudPuff(0.14f, 0.13f, 0.24f, 0.055f, 0.012f, 0.18f),
    CloudPuff(0.56f, 0.18f, 0.30f, 0.068f, 0.008f, 0.14f),
    CloudPuff(0.84f, 0.10f, 0.22f, 0.048f, 0.015f, 0.16f),
    CloudPuff(0.32f, 0.26f, 0.26f, 0.052f, 0.010f, 0.12f)
)

private fun buildRain(count: Int, seed: Long): List<RainStreak> {
    var s = seed
    fun next(): Float {
        s = (s * 48271L) % 2147483647L
        return s.toFloat() / 2147483647f
    }
    return List(count) {
        RainStreak(
            x0 = next(),
            y0 = next(),
            lenDp = 12f + next() * 12f,
            speed = 0.38f + next() * 0.24f,
            alpha = 0.18f + next() * 0.28f
        )
    }
}

@Composable
fun TidalWaveBackground(
    celestial: CelestialState,
    weatherKind: WeatherAnimKind = WeatherAnimKind.CLEAR_DAY,
    modifier: Modifier = Modifier
) {
    val dots = remember { buildAtmosDots(count = 130, seed = 884211L) }
    val glitter = remember { buildGlitter(count = 26, seed = 330917L) }
    val clouds = remember { buildClouds() }
    val rain = remember { buildRain(count = 26, seed = 551003L) }
    var timeSec by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        val startNanos = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                timeSec = (now - startNanos) / 1_000_000_000f
            }
        }
    }

    Canvas(modifier = modifier) {
        drawCelestialOcean(
            celestial = celestial,
            weatherKind = weatherKind,
            horizonFrac = 0.56f,
            dots = dots,
            glitter = glitter,
            clouds = clouds,
            rain = rain,
            timeSec = timeSec,
            isMini = false
        )
    }
}

/**
 * Convenience overload for screens that only know ResolvedMood.
 */
@Composable
fun TidalWaveBackground(
    mood: ResolvedMood,
    modifier: Modifier = Modifier
) {
    val tidalMood = when (mood) {
        ResolvedMood.SUMMER_DAY -> TidalMood.SUMMER_DAY
        ResolvedMood.GOLDEN_HOUR -> TidalMood.GOLDEN_HOUR
        ResolvedMood.MIDNIGHT_TIDE -> TidalMood.MIDNIGHT_TIDE
    }
    val celestial = remember(mood) {
        CelestialEngine.compute(
            epochMs = System.currentTimeMillis(),
            moon = MoonPhaseCalculator.calculate(System.currentTimeMillis()),
            forcedMood = tidalMood
        )
    }
    TidalWaveBackground(celestial = celestial, modifier = modifier)
}

@Composable
fun TidalWaveMiniCanvas(
    celestial: CelestialState,
    weatherKind: WeatherAnimKind = WeatherAnimKind.CLEAR_DAY,
    horizonFraction: Float = 0.48f,
    dotCount: Int = 46,
    modifier: Modifier = Modifier
) {
    val dots = remember(dotCount) { buildAtmosDots(count = dotCount, seed = 447119L) }
    val glitter = remember { buildGlitter(count = 20, seed = 219043L) }
    val clouds = remember { buildClouds() }
    val rain = remember { buildRain(count = 18, seed = 772111L) }
    var timeSec by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        val startNanos = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                timeSec = (now - startNanos) / 1_000_000_000f
            }
        }
    }

    Canvas(modifier = modifier) {
        drawCelestialOcean(
            celestial = celestial,
            weatherKind = weatherKind,
            horizonFrac = horizonFraction,
            dots = dots,
            glitter = glitter,
            clouds = clouds,
            rain = rain,
            timeSec = timeSec,
            isMini = true
        )
    }
}

private fun DrawScope.drawCelestialOcean(
    celestial: CelestialState,
    weatherKind: WeatherAnimKind,
    horizonFrac: Float,
    dots: List<AtmosDot>,
    glitter: List<GlitterBar>,
    clouds: List<CloudPuff>,
    rain: List<RainStreak>,
    timeSec: Float,
    isMini: Boolean
) {
    val w = size.width
    val h = size.height
    val horizonY = h * horizonFrac

    val skyColors = celestial.skyStops.map { Color(it) }
    val seaBack = Color(celestial.seaBack)
    val seaMid = Color(celestial.seaMid)
    val seaFront = Color(celestial.seaFront)
    val seaDeep = Color(celestial.seaDeep)
    val glitterCol = Color(celestial.glitterColor)
    val particleCol = Color(celestial.particleColor)
    val sunCore = Color(celestial.sunCore)
    val sunGlow = Color(celestial.sunGlow)

    // 1. Continuous 24-hour multi-stop sky gradient
    drawRect(
        brush = Brush.verticalGradient(
            colors = skyColors,
            startY = 0f,
            endY = horizonY * 1.12f
        )
    )

    // 2. Quiet starfield emerging at night / twilight
    if (celestial.moonAlpha > 0.08f) {
        val starAlpha = (celestial.moonAlpha * (1f - celestial.cloudCover * 0.7f)).coerceIn(0f, 0.75f)
        dots.take(if (isMini) 18 else 36).forEachIndexed { idx, d ->
            val twinkle = 0.45f + 0.55f * sin(timeSec * d.shimmerFreq + d.phase)
            val sz = (1.1f + (idx % 2) * 0.55f).dp.toPx()
            drawRect(
                color = particleCol.copy(alpha = (starAlpha * twinkle * 0.72f).coerceIn(0f, 0.8f)),
                topLeft = Offset(d.x0 * w, d.y0 * horizonY * 0.88f),
                size = Size(sz, sz)
            )
        }
    }

    // 3. Exact-position Sun along the 24h solar arc (framed cleanly in open ocean sky window)
    if (celestial.sunAlpha > 0.01f) {
        val dimByCloud = (1f - celestial.cloudCover * 0.42f).coerceIn(0.45f, 1f)
        val sx = celestial.sunXFrac * w
        val arcLift = sin(PI * celestial.sunProgress).toFloat()
        val sy = horizonY - arcLift * h * (if (isMini) 0.14f else 0.18f)
        val sr = minOf(w, h) * if (isMini) 0.060f else 0.052f
        val a = celestial.sunAlpha * dimByCloud
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    sunGlow.copy(alpha = 0.44f * a),
                    sunGlow.copy(alpha = 0.14f * a),
                    Color.Transparent
                ),
                center = Offset(sx, sy),
                radius = sr * 4.4f
            ),
            radius = sr * 4.4f,
            center = Offset(sx, sy)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(sunCore.copy(alpha = 0.94f * a), sunGlow.copy(alpha = 0.38f * a)),
                center = Offset(sx, sy),
                radius = sr
            ),
            radius = sr,
            center = Offset(sx, sy)
        )
    }

    // 4. Phase-accurate Moon gliding cleanly in the open window below the ambient bar
    if (celestial.moonAlpha > 0.01f) {
        val dimByCloud = (1f - celestial.cloudCover * 0.36f).coerceIn(0.50f, 1f)
        val mx = celestial.moonXFrac * w
        val arcLift = sin(PI * celestial.moonProgress).toFloat()
        val my = horizonY - arcLift * h * (if (isMini) 0.14f else 0.18f)
        val mr = minOf(w, h) * if (isMini) 0.052f else 0.046f
        drawPhaseMoon(
            cx = mx,
            cy = my,
            r = mr,
            phaseFraction = celestial.moonPhaseFraction,
            alpha = celestial.moonAlpha * dimByCloud,
            glowColor = Color(0xFFCDE6FA),
            shadowColor = Color(0xFF1A2F47)
        )
    }

    // 5. Soft radial-gradient atmospheric cloud veil (ZERO hard bubble edges)
    val showClouds = weatherKind in setOf(WeatherAnimKind.PARTLY_CLOUDY, WeatherAnimKind.OVERCAST, WeatherAnimKind.RAIN)
    if (showClouds) {
        val cloudBoost = if (weatherKind == WeatherAnimKind.OVERCAST || weatherKind == WeatherAnimKind.RAIN) 1.0f else 0.6f
        clouds.forEach { cp ->
            val driftX = ((cp.x0 + timeSec * cp.speed) % 1.38f) - 0.19f
            val cx = driftX * w
            val cy = cp.yFrac * horizonY * 1.45f
            val r = cp.rxFrac * w * 1.15f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = cp.alpha * cloudBoost * 0.72f),
                        Color.White.copy(alpha = cp.alpha * cloudBoost * 0.25f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = r
                ),
                radius = r,
                center = Offset(cx, cy)
            )
        }
    }

    // 6. Horizon atmospheric glow blending sky naturally into distant ocean
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.Transparent,
                skyColors.last().copy(alpha = 0.56f),
                seaBack.copy(alpha = 0.65f),
                Color.Transparent
            ),
            startY = horizonY - h * 0.08f,
            endY = horizonY + h * 0.10f
        ),
        topLeft = Offset(0f, horizonY - h * 0.08f),
        size = Size(w, h * 0.18f)
    )

    // 7. Visual AQI haze veil across the horizon (felt naturally, zero loud banners)
    if (celestial.aqiHazeStrength > 0.02f || weatherKind == WeatherAnimKind.HAZE_FOG) {
        val hazeAlpha = maxOf(celestial.aqiHazeStrength, if (weatherKind == WeatherAnimKind.HAZE_FOG) 0.34f else 0f)
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    Color(celestial.aqiHazeColor).copy(alpha = hazeAlpha * 0.85f),
                    Color(celestial.aqiHazeColor).copy(alpha = hazeAlpha * 0.35f)
                ),
                startY = horizonY * 0.35f,
                endY = horizonY + h * 0.18f
            ),
            topLeft = Offset(0f, horizonY * 0.35f),
            size = Size(w, h * 0.45f)
        )
    }

    // 8. Natural ocean base gradient below the horizon (smooth mist fade-in, ZERO hard seam)
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color.Transparent, seaBack.copy(alpha = 0.78f), seaMid, seaFront, seaDeep),
            startY = horizonY - h * 0.015f,
            endY = h
        ),
        topLeft = Offset(0f, horizonY - h * 0.015f),
        size = Size(w, h - horizonY + h * 0.015f)
    )

    // 9. Five curling Tidal Wave ocean swells with calligraphic white sea foam caps
    val oceanSpan = h - horizonY
    val foamCol = if (celestial.isDaylight) Color.White else if (celestial.waveAvdTier == ResolvedMood.GOLDEN_HOUR) Color(0xFFFFF4DE) else Color(0xFFE4F4FF)
    drawExoticSwell(w, h, horizonY + oceanSpan * 0.03f, (if (isMini) 6f else 10f), 0.010f, timeSec * 0.42f, seaBack, seaMid, foamCol, 0f)
    drawExoticSwell(w, h, horizonY + oceanSpan * 0.17f, (if (isMini) 9f else 14f), 0.0115f, -timeSec * 0.54f + 1.6f, seaMid.copy(alpha = 0.90f), seaFront, foamCol, 0.42f)

    // Shimmering sun/moon glitter path dancing across the ocean waves
    val lightX = celestial.activeLightXFrac * w
    val glitterAlphaScale = if (celestial.sunAlpha > 0.2f) 0.56f else if (celestial.moonAlpha > 0.2f) 0.46f else 0.20f
    glitter.forEach { g ->
        val gy = horizonY + g.yFrac * (oceanSpan * 0.58f)
        val drift = sin(timeSec * g.speed + g.phase) * (if (isMini) 5f else 9f)
        val gx = lightX + g.xSpread * w + drift
        val pulse = 0.30f + 0.70f * (0.5f + 0.5f * sin(timeSec * (g.speed * 1.4f) + g.phase))
        val barW = g.widthDp.dp.toPx() * (0.65f + 0.35f * pulse)
        drawLine(
            color = glitterCol.copy(alpha = glitterAlphaScale * pulse * (1f - g.yFrac * 0.44f)),
            start = Offset(gx - barW / 2f, gy),
            end = Offset(gx + barW / 2f, gy),
            strokeWidth = (1.1f + g.yFrac * 1.0f).dp.toPx(),
            cap = StrokeCap.Round
        )
    }

    drawExoticSwell(w, h, horizonY + oceanSpan * 0.34f, (if (isMini) 11f else 16f), 0.013f, timeSec * 0.66f + 3.4f, seaFront.copy(alpha = 0.88f), seaDeep, foamCol, 0.74f)
    drawExoticSwell(w, h, horizonY + oceanSpan * 0.55f, (if (isMini) 9f else 13f), 0.0145f, -timeSec * 0.74f + 0.9f, seaFront.copy(alpha = 0.94f), seaDeep, foamCol, 0.44f)
    drawExoticSwell(w, h, horizonY + oceanSpan * 0.78f, (if (isMini) 6f else 10f), 0.016f, timeSec * 0.78f + 2.4f, seaDeep.copy(alpha = 0.97f), seaDeep, foamCol, 0f)

    // 10. Delicate slanted rain streaks when Weather == Rain
    if (weatherKind == WeatherAnimKind.RAIN) {
        rain.forEach { r ->
            val p = (r.y0 + timeSec * r.speed) % 1f
            val ry = p * h * 0.78f
            val rx = ((r.x0 - p * 0.09f) + 1f) % 1f * w
            val len = r.lenDp.dp.toPx()
            drawLine(
                color = Color(0xFFD9ECFA).copy(alpha = r.alpha * (1f - p * 0.3f)),
                start = Offset(rx, ry),
                end = Offset(rx - len * 0.34f, ry + len),
                strokeWidth = 1.0.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }

    // 11. Single-hue time-driven sharp square drifting atmospheric micro-dots
    dots.forEach { d ->
        val rawX = (d.x0 + timeSec * d.vx + sin(timeSec * 0.4f + d.phase) * 0.014f) % 1f
        val x = if (rawX < 0f) (rawX + 1f) * w else rawX * w
        val rawY = (d.y0 + timeSec * d.vy + cos(timeSec * 0.32f + d.phase) * 0.012f) % 1f
        val y = if (rawY < 0f) (rawY + 1f) * h else rawY * h
        val twinkle = 0.42f + 0.58f * sin(timeSec * d.shimmerFreq + d.phase)
        val px = d.sizeDp.dp.toPx()
        drawRect(
            color = particleCol.copy(alpha = (d.alphaBase * twinkle).coerceIn(0.06f, 0.65f)),
            topLeft = Offset(x, y),
            size = Size(px, px)
        )
    }
}

private fun DrawScope.drawPhaseMoon(
    cx: Float,
    cy: Float,
    r: Float,
    phaseFraction: Double,
    alpha: Float,
    glowColor: Color,
    shadowColor: Color
) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(glowColor.copy(alpha = 0.32f * alpha), Color.Transparent),
            center = Offset(cx, cy),
            radius = r * 3.2f
        ),
        radius = r * 3.2f,
        center = Offset(cx, cy)
    )

    val discPath = Path().apply { addOval(Rect(cx - r, cy - r, cx + r, cy + r)) }
    clipPath(discPath) {
        drawCircle(color = shadowColor.copy(alpha = 0.22f * alpha), radius = r, center = Offset(cx, cy))
        val lit = Color(0xFFF6F9FC).copy(alpha = 0.96f * alpha)
        val oval = Rect(cx - r, cy - r, cx + r, cy + r)
        if (phaseFraction <= 0.5) {
            drawArc(color = lit, startAngle = -90f, sweepAngle = 180f, useCenter = true, topLeft = oval.topLeft, size = oval.size)
        } else {
            drawArc(color = lit, startAngle = 90f, sweepAngle = 180f, useCenter = true, topLeft = oval.topLeft, size = oval.size)
        }
        val cosA = cos(2.0 * PI * phaseFraction).toFloat()
        val rx = abs(cosA) * r
        val termColor = if (cosA > 0f) shadowColor.copy(alpha = 0.24f * alpha) else lit
        drawOval(color = termColor, topLeft = Offset(cx - rx, cy - r), size = Size(rx * 2f, r * 2f))
    }
}

private fun DrawScope.drawExoticSwell(
    w: Float,
    h: Float,
    baseY: Float,
    ampPx: Float,
    freq: Float,
    phase: Float,
    topColor: Color,
    bottomColor: Color,
    foamColor: Color,
    foamStrength: Float
) {
    val step = 12f
    fun waveY(x: Float): Float {
        val t = x * freq + phase
        val v = (0.56f * sin(t)) - (0.24f * sin(2f * t - 0.65f)) + (0.11f * sin(3f * t - 1.15f))
        return baseY - v * ampPx
    }

    val fill = Path().apply {
        moveTo(0f, h)
        var x = 0f
        while (x <= w + step) {
            lineTo(x, waveY(x))
            x += step
        }
        lineTo(w, h)
        close()
    }
    drawPath(
        path = fill,
        brush = Brush.verticalGradient(
            colors = listOf(topColor, bottomColor),
            startY = baseY - ampPx,
            endY = h
        )
    )

    // Variable-thickness calligraphic white sea foam cap hugging only the curling crests
    if (foamStrength > 0.02f) {
        val maxThick = 4.6.dp.toPx() * foamStrength
        val xs = mutableListOf<Float>()
        val yTop = mutableListOf<Float>()
        val yBot = mutableListOf<Float>()
        var x = 0f
        while (x <= w + step) {
            val t = x * freq + phase
            val y = waveY(x)
            val crest = maxOf(0f, sin(t + 0.35f))
            val thick = (crest * crest) * maxThick
            xs.add(x)
            yTop.add(y - thick * 0.25f)
            yBot.add(y + thick * 0.90f)
            x += step
        }
        val foamCap = Path().apply {
            moveTo(xs.first(), yTop.first())
            for (i in 1 until xs.size) lineTo(xs[i], yTop[i])
            for (i in xs.lastIndex downTo 0) lineTo(xs[i], yBot[i])
            close()
        }
        drawPath(foamCap, color = foamColor.copy(alpha = (0.72f * foamStrength).coerceIn(0f, 0.80f)))

        // Delicate lacy trailing foam ribbons below curling shoulders
        var lx = 16f
        while (lx < w - 16f) {
            val t = lx * freq + phase
            if (sin(t + 0.2f) > 0.15f) {
                val ly = waveY(lx) + 6.dp.toPx()
                val len = (10f + 16f * sin(t + 0.2f)).dp.toPx()
                drawLine(
                    color = foamColor.copy(alpha = 0.26f * foamStrength),
                    start = Offset(lx, ly),
                    end = Offset(lx + len, ly),
                    strokeWidth = 1.1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
            lx += 48f
        }
    }
}
