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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.udvibin.wedgeit.widget.TidalCanvasRenderer
import kotlin.math.roundToInt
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
    val moonImage = remember(celestial.moonPhaseFraction, celestial.moonBrightnessFactor) {
        TidalCanvasRenderer.renderSoftPhaseMoonBitmap(
            celestial.moonPhaseFraction,
            celestial.moonBrightnessFactor,
            size = 128
        ).asImageBitmap()
    }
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
            moonImage = moonImage,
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
    val moonImage = remember(celestial.moonPhaseFraction, celestial.moonBrightnessFactor) {
        TidalCanvasRenderer.renderSoftPhaseMoonBitmap(
            celestial.moonPhaseFraction,
            celestial.moonBrightnessFactor,
            size = 112
        ).asImageBitmap()
    }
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
            moonImage = moonImage,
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
    moonImage: androidx.compose.ui.graphics.ImageBitmap,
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

    // 2. Quiet starfield (brighter & denser on New Moon, softer on Full Moon)
    if (celestial.moonAlpha > 0.08f) {
        val newMoonBoost = 1.25f - celestial.moonBrightnessFactor * 0.65f
        val starAlpha = (celestial.moonAlpha * (1f - celestial.cloudCover * 0.7f) * newMoonBoost).coerceIn(0f, 0.90f)
        dots.take(if (isMini) 24 else 46).forEachIndexed { idx, d ->
            val twinkle = 0.45f + 0.55f * sin(timeSec * d.shimmerFreq + d.phase)
            val sz = (1.1f + (idx % 2) * 0.55f).dp.toPx()
            drawRect(
                color = particleCol.copy(alpha = (starAlpha * twinkle * 0.78f).coerceIn(0f, 0.85f)),
                topLeft = Offset(d.x0 * w, d.y0 * horizonY * 0.88f),
                size = Size(sz, sz)
            )
        }
    }

    // 3. Optical 3-layer radiant Sun (ZERO muddy green-yellow tint over blue sky!)
    if (celestial.sunAlpha > 0.01f) {
        val dimByCloud = (1f - celestial.cloudCover * 0.36f).coerceIn(0.50f, 1f)
        val sx = celestial.sunXFrac * w
        val arcLift = sin(PI * celestial.sunProgress).toFloat()
        val sy = horizonY - h * (if (isMini) (0.025f + arcLift * 0.095f) else (0.03f + arcLift * 0.14f))
        val sr = minOf(w, h) * if (isMini) 0.036f else 0.032f
        val a = celestial.sunAlpha * dimByCloud
        val isLowSun = celestial.sunProgress < 0.18f || celestial.sunProgress > 0.82f
        val haloCol = if (isLowSun) Color(0xFFFFA966) else Color(0xFFFFFDF7)
        val discRimCol = if (isLowSun) Color(0xFFFFE4A8) else Color(0xFFFFFCF0)

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(haloCol.copy(alpha = 0.28f * a), haloCol.copy(alpha = 0.07f * a), Color.Transparent),
                center = Offset(sx, sy),
                radius = sr * 5.2f
            ),
            radius = sr * 5.2f,
            center = Offset(sx, sy)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.72f * a), haloCol.copy(alpha = 0.18f * a), Color.Transparent),
                center = Offset(sx, sy),
                radius = sr * 2.2f
            ),
            radius = sr * 2.2f,
            center = Offset(sx, sy)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = a), discRimCol.copy(alpha = 0.90f * a)),
                center = Offset(sx, sy),
                radius = sr
            ),
            radius = sr,
            center = Offset(sx, sy)
        )
    }

    // 4. Shared photographic soft-terminator Moon (identical quality to home screen widget!)
    if (celestial.moonAlpha > 0.01f) {
        val dimByCloud = (1f - celestial.cloudCover * 0.32f).coerceIn(0.50f, 1f)
        val mx = celestial.moonXFrac * w
        val arcLift = sin(PI * celestial.moonProgress).toFloat()
        val my = horizonY - h * (if (isMini) (0.025f + arcLift * 0.095f) else (0.03f + arcLift * 0.14f))
        val drawSz = (minOf(w, h) * (if (isMini) 0.19f else 0.17f)).roundToInt().coerceAtLeast(48)
        drawImage(
            image = moonImage,
            dstOffset = IntOffset((mx - drawSz / 2f).roundToInt(), (my - drawSz / 2f).roundToInt()),
            dstSize = IntSize(drawSz, drawSz),
            alpha = celestial.moonAlpha * dimByCloud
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

    // 9. Six smooth translucent Tidal Wave swells with soft double-pass feathered sea-foam mist
    val oceanSpan = h - horizonY
    val foamCol = if (celestial.isDaylight) Color.White else if (celestial.waveAvdTier == ResolvedMood.GOLDEN_HOUR) Color(0xFFFFF3DD) else Color(0xFFE0F1FC)
    drawTranslucentSwell(w, h, horizonY + oceanSpan * 0.02f, (if (isMini) 5f else 8f), 0.0092f, timeSec * 0.30f, seaBack.copy(alpha = 0.44f), seaMid.copy(alpha = 0.65f), foamCol, 0f)
    drawTranslucentSwell(w, h, horizonY + oceanSpan * 0.12f, (if (isMini) 7f else 11f), 0.0104f, -timeSec * 0.38f + 1.5f, seaMid.copy(alpha = 0.56f), seaFront.copy(alpha = 0.78f), foamCol, 0.22f)

    // Tapered elliptical water-glitter ripples dancing calmly under the sun / moon
    val lightX = celestial.activeLightXFrac * w
    val glitterAlphaScale = if (celestial.sunAlpha > 0.2f) 0.40f else if (celestial.moonAlpha > 0.2f) 0.34f else 0.15f
    glitter.forEach { g ->
        val gy = horizonY + g.yFrac * (oceanSpan * 0.54f)
        val drift = sin(timeSec * g.speed + g.phase) * (if (isMini) 5f else 9f)
        val gx = lightX + g.xSpread * w + drift
        val pulse = 0.35f + 0.65f * (0.5f + 0.5f * sin(timeSec * (g.speed * 1.3f) + g.phase))
        val rw = g.widthDp.dp.toPx() * (0.65f + 0.35f * pulse)
        val rh = (1.1f + g.yFrac * 0.65f).dp.toPx()
        drawOval(
            color = glitterCol.copy(alpha = glitterAlphaScale * pulse * (1f - g.yFrac * 0.48f)),
            topLeft = Offset(gx - rw / 2f, gy - rh / 2f),
            size = Size(rw, rh)
        )
    }

    drawTranslucentSwell(w, h, horizonY + oceanSpan * 0.27f, (if (isMini) 9f else 13f), 0.0116f, timeSec * 0.48f + 3.1f, seaMid.copy(alpha = 0.68f), seaDeep.copy(alpha = 0.88f), foamCol, 0.32f)
    drawTranslucentSwell(w, h, horizonY + oceanSpan * 0.45f, (if (isMini) 10f else 14f), 0.0128f, -timeSec * 0.58f + 0.8f, seaFront.copy(alpha = 0.78f), seaDeep.copy(alpha = 0.94f), foamCol, 0.24f)
    drawTranslucentSwell(w, h, horizonY + oceanSpan * 0.65f, (if (isMini) 8f else 11f), 0.0142f, timeSec * 0.64f + 2.4f, seaFront.copy(alpha = 0.90f), seaDeep, foamCol, 0.12f)
    drawTranslucentSwell(w, h, horizonY + oceanSpan * 0.84f, (if (isMini) 5f else 8f), 0.0155f, -timeSec * 0.52f + 4.2f, seaDeep.copy(alpha = 0.96f), seaDeep, foamCol, 0f)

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
    alpha: Float
) {
    // Soft atmospheric moonlight corona
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFCDE2F6).copy(alpha = 0.30f * alpha),
                Color(0xFF8FB8DC).copy(alpha = 0.10f * alpha),
                Color.Transparent
            ),
            center = Offset(cx, cy),
            radius = r * 4.0f
        ),
        radius = r * 4.0f,
        center = Offset(cx, cy)
    )

    // Analytical lit-only phase path — leaves the unlit side 100% transparent!
    val cosA = cos(2.0 * PI * phaseFraction).toFloat()
    val rx = (abs(cosA) * r).coerceAtLeast(0.4f)
    val litBrush = Brush.radialGradient(
        colors = listOf(
            Color(0xFFFFFDF7).copy(alpha = 0.98f * alpha),
            Color(0xFFD2E2F0).copy(alpha = 0.86f * alpha)
        ),
        center = Offset(cx - r * 0.22f, cy - r * 0.22f),
        radius = r * 1.35f
    )
    val discOval = Rect(cx - r, cy - r, cx + r, cy + r)
    val termOval = Rect(cx - rx, cy - r, cx + rx, cy + r)

    val phasePath = Path().apply {
        if (phaseFraction <= 0.5) {
            // Waxing: outer limb is RIGHT semicircle (-90 -> +90)
            arcTo(discOval, -90f, 180f, true)
            if (cosA > 0f) {
                // Crescent: curve back along inner RIGHT terminator (+90 -> -90)
                arcTo(termOval, 90f, -180f, false)
            } else {
                // Gibbous: curve outward along LEFT terminator (+90 -> +270)
                arcTo(termOval, 90f, 180f, false)
            }
        } else {
            // Waning: outer limb is LEFT semicircle (90 -> 270)
            arcTo(discOval, 90f, 180f, true)
            if (cosA > 0f) {
                // Crescent: curve back along inner LEFT terminator (270 -> 90)
                arcTo(termOval, -90f, -180f, false)
            } else {
                // Gibbous: curve outward along RIGHT terminator (-90 -> +90)
                arcTo(termOval, -90f, 180f, false)
            }
        }
        close()
    }
    drawPath(phasePath, brush = litBrush)

    // Ultra-faint lunar maria clipped gently inside the lit shape
    clipPath(phasePath) {
        val maria = Color(0xFF284866).copy(alpha = 0.08f * alpha)
        drawCircle(maria, radius = r * 0.28f, center = Offset(cx - r * 0.24f, cy - r * 0.16f))
        drawCircle(maria, radius = r * 0.22f, center = Offset(cx + r * 0.14f, cy + r * 0.20f))
    }
}

private fun DrawScope.drawTranslucentSwell(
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
    val step = 10f
    fun waveY(x: Float): Float {
        val t = x * freq + phase
        val v = (0.60f * sin(t)) - (0.18f * sin(2f * t - 0.5f)) + (0.08f * sin(3f * t - 1.0f))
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

    // Soft double-pass feathered sea-foam mist (ZERO jagged white polygons or dashed sticks!)
    if (foamStrength > 0.02f) {
        val crest = Path().apply {
            var x = 0f
            while (x <= w + step) {
                if (x == 0f) moveTo(x, waveY(x)) else lineTo(x, waveY(x))
                x += step
            }
        }
        // Wide frothy mist bloom
        drawPath(
            path = crest,
            color = foamColor.copy(alpha = (0.30f * foamStrength).coerceIn(0f, 0.11f)),
            style = Stroke(width = 4.6.dp.toPx())
        )
        // Delicate luminous rolling crest lip
        drawPath(
            path = crest,
            color = foamColor.copy(alpha = (0.95f * foamStrength).coerceIn(0f, 0.30f)),
            style = Stroke(width = 1.05.dp.toPx())
        )
    }
}
