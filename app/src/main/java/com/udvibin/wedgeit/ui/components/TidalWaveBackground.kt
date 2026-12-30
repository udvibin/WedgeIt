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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.udvibin.wedgeit.domain.ResolvedMood
import com.udvibin.wedgeit.ui.theme.paletteFor
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private class SprayDot(
    val x0: Float,
    val y0: Float,
    val sizeDp: Float,
    val colorIdx: Int,
    val alphaBase: Float,
    val vx: Float,
    val vy: Float,
    val phase: Float,
    val shimmerFreq: Float
)

private fun buildDots(count: Int, seed: Long): List<SprayDot> {
    var s = seed
    fun nextFloat(): Float {
        s = (s * 48271L) % 2147483647L
        return s.toFloat() / 2147483647f
    }
    return List(count) { i ->
        SprayDot(
            x0 = nextFloat(),
            y0 = nextFloat(),
            sizeDp = 1.4f + nextFloat() * 1.1f,
            colorIdx = i % 4,
            alphaBase = 0.28f + nextFloat() * 0.56f,
            vx = 0.012f + nextFloat() * 0.032f,
            vy = -0.008f + (nextFloat() - 0.5f) * 0.014f,
            phase = nextFloat() * (2f * PI.toFloat()),
            shimmerFreq = 1.1f + nextFloat() * 2.1f
        )
    }
}

@Composable
fun TidalWaveBackground(
    mood: ResolvedMood,
    modifier: Modifier = Modifier
) {
    val palette = paletteFor(mood)
    val dots = remember { buildDots(count = 220, seed = 918273L) }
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
        val w = size.width
        val h = size.height

        // 1. Multi-stop chromatic sky gradient
        drawRect(
            brush = Brush.verticalGradient(colors = palette.skyStops)
        )

        // 2. Radiant sun / glowing moon orb
        val orbX = if (mood == ResolvedMood.MIDNIGHT_TIDE) w * 0.78f else w * 0.22f
        val orbY = h * (if (mood == ResolvedMood.GOLDEN_HOUR) 0.24f else 0.20f)
        val orbR = w * (if (mood == ResolvedMood.MIDNIGHT_TIDE) 0.11f else 0.16f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    palette.sunGlow.copy(alpha = 0.52f),
                    palette.sunCore.copy(alpha = 0.18f),
                    Color.Transparent
                ),
                center = Offset(orbX, orbY),
                radius = orbR * 3.4f
            ),
            radius = orbR * 3.4f,
            center = Offset(orbX, orbY)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(palette.sunCore.copy(alpha = 0.92f), palette.sunGlow.copy(alpha = 0.45f)),
                center = Offset(orbX, orbY),
                radius = orbR
            ),
            radius = orbR,
            center = Offset(orbX, orbY)
        )

        // 3. Drifting sharp square spice/spray micro-dots (behind foreground crests)
        drawMicroDots(dots, palette.dotColors, timeSec, w, h)

        // 4. Four organically rolling coastal wave layers
        drawAnimatedWave(w, h, h * 0.60f, 18.dp.toPx(), 0.0085f, timeSec * 0.55f, palette.waveBack.copy(alpha = 0.80f), palette.foam.copy(alpha = 0.42f), 1.2.dp.toPx())
        drawAnimatedWave(w, h, h * 0.69f, 20.dp.toPx(), 0.0105f, -timeSec * 0.72f + 1.8f, palette.waveMid.copy(alpha = 0.88f), palette.foam.copy(alpha = 0.52f), 1.5.dp.toPx())
        drawAnimatedWave(w, h, h * 0.79f, 16.dp.toPx(), 0.0125f, timeSec * 0.95f + 3.4f, palette.waveFront.copy(alpha = 0.92f), palette.foam.copy(alpha = 0.64f), 1.8.dp.toPx())
        drawAnimatedWave(w, h, h * 0.89f, 13.dp.toPx(), 0.014f, -timeSec * 1.15f + 5.1f, palette.waveFront, palette.foam.copy(alpha = 0.30f), 1.1.dp.toPx())
    }
}

@Composable
fun TidalWaveMiniCanvas(
    mood: ResolvedMood,
    waveStartFraction: Float = 0.44f,
    dotCount: Int = 55,
    showOrb: Boolean = true,
    modifier: Modifier = Modifier
) {
    val palette = paletteFor(mood)
    val dots = remember(dotCount) { buildDots(count = dotCount, seed = 447119L) }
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
        val w = size.width
        val h = size.height

        drawRect(brush = Brush.verticalGradient(colors = palette.skyStops))

        if (showOrb) {
            val orbX = w * 0.50f
            val orbY = h * 0.24f
            val orbR = (minOf(w, h) * 0.11f).coerceAtLeast(12f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.sunGlow.copy(alpha = 0.42f), Color.Transparent),
                    center = Offset(orbX, orbY),
                    radius = orbR * 2.8f
                ),
                radius = orbR * 2.8f,
                center = Offset(orbX, orbY)
            )
            drawCircle(
                color = palette.sunCore.copy(alpha = 0.68f),
                radius = orbR * 0.78f,
                center = Offset(orbX, orbY)
            )
        }

        val y0 = h * waveStartFraction
        val span = h - y0
        val ampScale = (span / 140f).coerceIn(0.45f, 1.3f)

        drawAnimatedWave(w, h, y0, 12.dp.toPx() * ampScale, 0.011f, timeSec * 0.85f, palette.waveBack.copy(alpha = 0.86f), palette.foam.copy(alpha = 0.55f), 1.3.dp.toPx())
        drawAnimatedWave(w, h, y0 + span * 0.24f, 13.dp.toPx() * ampScale, 0.013f, -timeSec * 1.1f + 2.1f, palette.waveMid.copy(alpha = 0.90f), palette.foam.copy(alpha = 0.65f), 1.5.dp.toPx())
        drawAnimatedWave(w, h, y0 + span * 0.50f, 10.dp.toPx() * ampScale, 0.015f, timeSec * 1.35f + 4.0f, palette.waveFront.copy(alpha = 0.95f), palette.foam.copy(alpha = 0.72f), 1.6.dp.toPx())

        drawMicroDots(dots, palette.dotColors, timeSec, w, h)
    }
}

private fun DrawScope.drawMicroDots(
    dots: List<SprayDot>,
    colors: List<Color>,
    timeSec: Float,
    w: Float,
    h: Float
) {
    val paletteSize = colors.size
    if (paletteSize == 0) return
    dots.forEach { d ->
        val rawX = (d.x0 + timeSec * d.vx + sin(timeSec * 0.6f + d.phase) * 0.018f) % 1f
        val x = if (rawX < 0f) (rawX + 1f) * w else rawX * w
        val rawY = (d.y0 + timeSec * d.vy + cos(timeSec * 0.45f + d.phase) * 0.016f) % 1f
        val y = if (rawY < 0f) (rawY + 1f) * h else rawY * h
        val twinkle = 0.55f + 0.45f * sin(timeSec * d.shimmerFreq + d.phase)
        val px = d.sizeDp.dp.toPx()
        drawRect(
            color = colors[d.colorIdx % paletteSize].copy(alpha = (d.alphaBase * twinkle).coerceIn(0.1f, 0.95f)),
            topLeft = Offset(x, y),
            size = Size(px, px)
        )
    }
}

private fun DrawScope.drawAnimatedWave(
    w: Float,
    h: Float,
    baseY: Float,
    amp: Float,
    freq: Float,
    phase: Float,
    fill: Color,
    foam: Color,
    foamStroke: Float
) {
    val step = 12f
    val fillPath = Path().apply {
        moveTo(0f, h)
        var x = 0f
        while (x <= w + step) {
            val y = baseY +
                sin(x * freq + phase) * amp +
                cos(x * freq * 0.52f - phase * 0.8f) * (amp * 0.42f)
            lineTo(x, y)
            x += step
        }
        lineTo(w, h)
        close()
    }
    drawPath(fillPath, color = fill)

    val crestPath = Path().apply {
        var x = 0f
        while (x <= w + step) {
            val y = baseY +
                sin(x * freq + phase) * amp +
                cos(x * freq * 0.52f - phase * 0.8f) * (amp * 0.42f)
            if (x == 0f) moveTo(x, y) else lineTo(x, y)
            x += step
        }
    }
    drawPath(crestPath, color = foam, style = Stroke(width = foamStroke))
}
