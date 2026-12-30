package com.udvibin.wedgeit.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.udvibin.wedgeit.domain.MoonPhaseInfo
import com.udvibin.wedgeit.domain.MovieItem
import com.udvibin.wedgeit.domain.ResolvedMood
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Off-screen Canvas-to-Bitmap renderers for Tidal Wave coastal visuals,
 * CPCB/US AQI arc gauge, offline Moon Phase disc, and Cinema Frame + 5-color strip.
 * Bitmaps are deliberately compact to keep RemoteViews Binder IPC well under 1 MB.
 */
object TidalCanvasRenderer {

    fun renderTidalBackdrop(
        width: Int = 340,
        height: Int = 460,
        mood: ResolvedMood
    ): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)

        val (skyTop, skyMid, skyBot, sunCol, wave1, wave2, wave3, foamCol) = when (mood) {
            ResolvedMood.SUMMER_DAY -> MoodStops(
                skyTop = 0xFFF7EDE0.toInt(),
                skyMid = 0xFFF4DFC7.toInt(),
                skyBot = 0xFFEFCEAE.toInt(),
                sunCol = 0xFFFFF5E0.toInt(),
                wave1 = 0xFF69B7B2.toInt(),
                wave2 = 0xFF2A8C8D.toInt(),
                wave3 = 0xFF195E68.toInt(),
                foamCol = 0x99FFF7EB.toInt()
            )
            ResolvedMood.GOLDEN_HOUR -> MoodStops(
                skyTop = 0xFFF6D2B2.toInt(),
                skyMid = 0xFFEA9C75.toInt(),
                skyBot = 0xFFD96B48.toInt(),
                sunCol = 0xFFFFE1A3.toInt(),
                wave1 = 0xFF8E5E63.toInt(),
                wave2 = 0xFF2E5C69.toInt(),
                wave3 = 0xFF183642.toInt(),
                foamCol = 0x99FFE7C7.toInt()
            )
            ResolvedMood.MIDNIGHT_TIDE -> MoodStops(
                skyTop = 0xFF07131C.toInt(),
                skyMid = 0xFF0C202C.toInt(),
                skyBot = 0xFF143545.toInt(),
                sunCol = 0xFFE6B66B.toInt(),
                wave1 = 0xFF184552.toInt(),
                wave2 = 0xFF10313E.toInt(),
                wave3 = 0xFF091B24.toInt(),
                foamCol = 0x7776C5C4
            )
        }

        val skyPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, height.toFloat(),
                intArrayOf(skyTop, skyMid, skyBot),
                floatArrayOf(0f, 0.56f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), skyPaint)

        // Low coastal sun / golden moon glow (kept subtle behind clock numerals)
        val orbX = width * if (mood == ResolvedMood.MIDNIGHT_TIDE) 0.78f else 0.24f
        val orbY = height * 0.25f
        val orbR = width * if (mood == ResolvedMood.MIDNIGHT_TIDE) 0.08f else 0.14f
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
            shader = RadialGradient(
                orbX, orbY, orbR * 3.1f,
                intArrayOf(adjustAlpha(sunCol, 0.28f), adjustAlpha(sunCol, 0.06f), Color.TRANSPARENT),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        c.drawCircle(orbX, orbY, orbR * 3.1f, glowPaint)

        val orbPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply { color = adjustAlpha(sunCol, 0.32f) }
        c.drawCircle(orbX, orbY, orbR, orbPaint)

        // Three painterly coastal rolling waves in the bottom quarter
        drawWave(c, width, height, height * 0.74f, 22f, 0.011f, 0.4f, wave1, foamCol, false)
        drawWave(c, width, height, height * 0.83f, 20f, 0.013f, 2.2f, wave2, foamCol, true)
        drawWave(c, width, height, height * 0.91f, 16f, 0.015f, 4.1f, wave3, foamCol, true)

        // Subtle painterly film grain dots (very light so bitmap compresses neatly)
        val rng = Random(4207)
        val grainPaint = Paint().apply { strokeWidth = 1f }
        for (i in 0 until 450) {
            val gx = rng.nextFloat() * width
            val gy = rng.nextFloat() * height
            grainPaint.color = if (rng.nextBoolean()) 0x0AFFFFFF else 0x0A000000
            c.drawPoint(gx, gy, grainPaint)
        }
        return bmp
    }

    private fun drawWave(
        c: Canvas,
        w: Int,
        h: Int,
        baseY: Float,
        amp: Float,
        freq: Float,
        phase: Float,
        fill: Int,
        foam: Int,
        strokeFoam: Boolean
    ) {
        val path = Path().apply {
            moveTo(0f, h.toFloat())
            var x = 0f
            while (x <= w + 8) {
                val y = baseY + sin(x * freq + phase) * amp + cos(x * freq * 0.55f - phase) * (amp * 0.45f)
                lineTo(x, y)
                x += 8f
            }
            lineTo(w.toFloat(), h.toFloat())
            close()
        }
        c.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fill })

        if (strokeFoam) {
            val crest = Path().apply {
                var x = 0f
                while (x <= w + 8) {
                    val y = baseY + sin(x * freq + phase) * amp + cos(x * freq * 0.55f - phase) * (amp * 0.45f)
                    if (x == 0f) moveTo(x, y) else lineTo(x, y)
                    x += 8f
                }
            }
            c.drawPath(
                crest,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = foam
                    style = Paint.Style.STROKE
                    strokeWidth = 2.0f
                    strokeCap = Paint.Cap.ROUND
                }
            )
        }
    }

    fun renderAqiGauge(
        aqiValue: Int?,
        mood: ResolvedMood,
        width: Int = 180,
        height: Int = 112
    ): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val isDark = mood == ResolvedMood.MIDNIGHT_TIDE
        val trackColor = if (isDark) 0x33F4EFE6 else 0x29162933
        val textColor = if (isDark) 0xFFF4EFE6.toInt() else 0xFF162933.toInt()

        val safeAqi = (aqiValue ?: 0).coerceIn(0, 500)
        val fraction = if (aqiValue == null) 0f else (safeAqi / 400f).coerceIn(0.03f, 1f)
        val activeColor = when {
            aqiValue == null -> 0xFF8AA1AA.toInt()
            safeAqi <= 50 -> 0xFF2A9D8F.toInt()
            safeAqi <= 100 -> 0xFF7CB342.toInt()
            safeAqi <= 200 -> 0xFFE6B66B.toInt()
            safeAqi <= 300 -> 0xFFE06D4B.toInt()
            else -> 0xFFC0392B.toInt()
        }

        val stroke = 15f
        val rect = RectF(stroke, stroke, width - stroke, height * 1.55f)
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = trackColor
            style = Paint.Style.STROKE
            strokeWidth = stroke
            strokeCap = Paint.Cap.ROUND
        }
        c.drawArc(rect, 180f, 180f, false, trackPaint)

        if (aqiValue != null) {
            val activePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = activeColor
                style = Paint.Style.STROKE
                strokeWidth = stroke
                strokeCap = Paint.Cap.ROUND
            }
            c.drawArc(rect, 180f, 180f * fraction, false, activePaint)
        }

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            textSize = 40f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            fontFeatureSettings = "tnum"
        }
        c.drawText(aqiValue?.toString() ?: "--", width / 2f, height - 10f, labelPaint)
        return bmp
    }

    fun renderMoonPhase(
        moon: MoonPhaseInfo,
        mood: ResolvedMood,
        size: Int = 112
    ): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val cx = size / 2f
        val cy = size / 2f
        val r = size * 0.36f
        val isDark = mood == ResolvedMood.MIDNIGHT_TIDE

        val litColor = if (isDark) 0xFFF4EFE6.toInt() else 0xFFFFF4DE.toInt()
        val darkColor = if (isDark) 0xFF1A3544.toInt() else 0xFF334C58.toInt()
        val haloColor = if (isDark) 0x33E6B66B else 0x26E06D4B

        // Subtle atmospheric halo
        val halo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cy, r * 1.48f,
                intArrayOf(haloColor, Color.TRANSPARENT),
                floatArrayOf(0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        c.drawCircle(cx, cy, r * 1.48f, halo)

        // Unlit lunar disc
        c.drawCircle(cx, cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = darkColor })

        // Accurate illuminated terminator clipped to circle
        val clipPath = Path().apply { addCircle(cx, cy, r, Path.Direction.CW) }
        c.save()
        c.clipPath(clipPath)

        val f = moon.phaseFraction // 0=new, 0.25=firstQ, 0.5=full, 0.75=lastQ
        val litPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = litColor }

        // Draw illuminated semicircle (right half for waxing, left half for waning)
        val halfRect = RectF(cx - r, cy - r, cx + r, cy + r)
        if (f <= 0.5) {
            c.drawArc(halfRect, -90f, 180f, true, litPaint)
        } else {
            c.drawArc(halfRect, 90f, 180f, true, litPaint)
        }

        // Terminator ellipse carving shadow (crescent) or adding light (gibbous)
        val cosAngle = cos(2.0 * Math.PI * f).toFloat() // +1 new, 0 quarter, -1 full
        val termRx = kotlin.math.abs(cosAngle) * r
        val termRect = RectF(cx - termRx, cy - r, cx + termRx, cy + r)
        val terminatorColor = if (cosAngle > 0f) darkColor else litColor
        c.drawOval(termRect, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = terminatorColor })

        // Subtle delicate craters
        val craterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x16162933 }
        c.drawCircle(cx - r * 0.24f, cy - r * 0.18f, r * 0.14f, craterPaint)
        c.drawCircle(cx + r * 0.18f, cy + r * 0.22f, r * 0.18f, craterPaint)
        c.drawCircle(cx + r * 0.28f, cy - r * 0.30f, r * 0.09f, craterPaint)

        c.restore()

        // Crisp hairline rim
        c.drawCircle(
            cx, cy, r,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (isDark) 0x55F4EFE6 else 0x55162933
                style = Paint.Style.STROKE
                strokeWidth = 2f
            }
        )
        return bmp
    }

    fun renderCinemaFrame(
        backdrop: Bitmap?,
        movie: MovieItem,
        palette: List<Long>,
        width: Int = 460,
        height: Int = 248
    ): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)

        val stripHeight = 32f
        val artHeight = height - stripHeight

        // 1. Widescreen still (real TMDB backdrop if downloaded, else bespoke procedural art print)
        if (backdrop != null && !backdrop.isRecycled) {
            val srcRatio = backdrop.width.toFloat() / backdrop.height.toFloat()
            val dstRatio = width / artHeight
            val srcRect = if (srcRatio > dstRatio) {
                val newW = (backdrop.height * dstRatio).toInt()
                val left = (backdrop.width - newW) / 2
                android.graphics.Rect(left, 0, left + newW, backdrop.height)
            } else {
                val newH = (backdrop.width / dstRatio).toInt()
                val top = (backdrop.height - newH) / 2
                android.graphics.Rect(0, top, backdrop.width, top + newH)
            }
            c.drawBitmap(backdrop, srcRect, RectF(0f, 0f, width.toFloat(), artHeight), Paint(Paint.FILTER_BITMAP_FLAG))
        } else {
            drawProceduralFilmStill(c, width.toFloat(), artHeight, palette, movie.presetArtStyle)
        }

        // Bottom gradient scrim for crisp serif typography
        val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
            shader = LinearGradient(
                0f, artHeight * 0.35f, 0f, artHeight,
                intArrayOf(Color.TRANSPARENT, 0xCC071218.toInt()),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        c.drawRect(0f, artHeight * 0.35f, width.toFloat(), artHeight, scrimPaint)

        // Film title & meta
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFF7F2EA.toInt()
            textSize = 27f
            typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
        }
        c.drawText(ellipsize(movie.title, 28), 18f, artHeight - 34f, titlePaint)

        val metaParts = buildList {
            if (movie.director.isNotBlank()) add(movie.director)
            if (movie.year.isNotBlank()) add(movie.year)
            if (movie.runtimeMin != null) add("${movie.runtimeMin}m")
            add(movie.language)
        }.joinToString(" · ")
        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xD9F7F2EA.toInt()
            textSize = 13.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        c.drawText(ellipsize(metaParts, 46), 18f, artHeight - 13f, metaPaint)

        // 2. Five-color film-grading palette swatch strip
        val colors = if (palette.size >= 5) palette.take(5) else listOf(
            0xFF102430, 0xFF24757B, 0xFF7BB8B4, 0xFFE8B788, 0xFFF7E9D7
        )
        val segW = width / colors.size.toFloat()
        colors.forEachIndexed { idx, col ->
            c.drawRect(
                idx * segW,
                artHeight,
                (idx + 1) * segW + 1f,
                height.toFloat(),
                Paint().apply { color = col.toInt() }
            )
        }
        return bmp
    }

    private fun drawProceduralFilmStill(
        c: Canvas,
        w: Float,
        h: Float,
        palette: List<Long>,
        style: String
    ) {
        val c0 = (palette.getOrNull(0) ?: 0xFF102430).toInt()
        val c1 = (palette.getOrNull(1) ?: 0xFF24757B).toInt()
        val c2 = (palette.getOrNull(2) ?: 0xFF7BB8B4).toInt()
        val c3 = (palette.getOrNull(3) ?: 0xFFE8B788).toInt()
        val c4 = (palette.getOrNull(4) ?: 0xFFF7E9D7).toInt()

        c.drawRect(
            0f, 0f, w, h,
            Paint(Paint.DITHER_FLAG).apply {
                shader = LinearGradient(0f, 0f, 0f, h, intArrayOf(c0, c1, c3), floatArrayOf(0f, 0.58f, 1f), Shader.TileMode.CLAMP)
            }
        )

        // Cinematic sun / lantern glow
        val gx = if (style == "MONSOON" || style == "TWILIGHT") w * 0.72f else w * 0.30f
        val gy = h * 0.44f
        c.drawCircle(
            gx, gy, h * 0.55f,
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
                shader = RadialGradient(gx, gy, h * 0.55f, intArrayOf(adjustAlpha(c4, 0.48f), Color.TRANSPARENT), null, Shader.TileMode.CLAMP)
            }
        )
        c.drawCircle(gx, gy, h * 0.14f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = adjustAlpha(c4, 0.85f) })

        // Layered silhouette horizon
        drawWave(c, w.toInt(), h.toInt(), h * 0.66f, 16f, 0.008f, 1.1f, adjustAlpha(c2, 0.85f), adjustAlpha(c4, 0.35f), true)
        drawWave(c, w.toInt(), h.toInt(), h * 0.79f, 14f, 0.011f, 3.0f, c0, adjustAlpha(c4, 0.25f), false)

        // Subtle widescreen letterbox hairline at top
        c.drawRect(0f, 0f, w, 3f, Paint().apply { color = adjustAlpha(c4, 0.28f) })
    }

    private fun ellipsize(s: String, maxLen: Int): String =
        if (s.length <= maxLen) s else s.take(maxLen - 1).trimEnd() + "…"

    private fun adjustAlpha(color: Int, factor: Float): Int {
        val a = (Color.alpha(color) * factor).toInt().coerceIn(0, 255)
        return Color.argb(a, Color.red(color), Color.green(color), Color.blue(color))
    }

    private data class MoodStops(
        val skyTop: Int,
        val skyMid: Int,
        val skyBot: Int,
        val sunCol: Int,
        val wave1: Int,
        val wave2: Int,
        val wave3: Int,
        val foamCol: Int
    )
}
