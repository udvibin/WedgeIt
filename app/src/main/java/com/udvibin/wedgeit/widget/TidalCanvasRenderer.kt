package com.udvibin.wedgeit.widget

import android.content.Context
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
import androidx.core.content.res.ResourcesCompat
import com.udvibin.wedgeit.R
import com.udvibin.wedgeit.domain.MoonPhaseInfo
import com.udvibin.wedgeit.domain.MovieItem
import com.udvibin.wedgeit.domain.ResolvedMood
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Off-screen Canvas-to-Bitmap renderers for Tidal Wave skies (without static waves —
 * live moving waves + drifting square micro-dots are rendered by RenderThread AVDs),
 * sleek circular AQI ring, offline Moon Phase disc, and upgraded Cinema Frame.
 * Bitmaps remain compact to keep RemoteViews Binder IPC well under 1 MB.
 */
object TidalCanvasRenderer {

    private var cachedOutfit: Typeface? = null
    private var cachedGeistMedium: Typeface? = null

    private fun outfitTypeface(context: Context?): Typeface {
        cachedOutfit?.let { return it }
        val loaded = context?.let {
            runCatching { ResourcesCompat.getFont(it, R.font.outfit_variable) }.getOrNull()
        }
        return (loaded ?: Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)).also {
            if (loaded != null) cachedOutfit = loaded
        }
    }

    private fun geistMediumTypeface(context: Context?): Typeface {
        cachedGeistMedium?.let { return it }
        val loaded = context?.let {
            runCatching { ResourcesCompat.getFont(it, R.font.geist_medium) }.getOrNull()
        }
        return (loaded ?: Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)).also {
            if (loaded != null) cachedGeistMedium = loaded
        }
    }

    /**
     * Paints ONLY the vibrant multi-stop coastal sky gradient + glowing sun/moon orb
     * + subtle horizon warmth so full-bleed animated AVD waves roll cleanly on top.
     */
    fun renderTidalSky(
        width: Int = 360,
        height: Int = 500,
        mood: ResolvedMood
    ): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)

        val (colors, positions, orbXFrac, orbYFrac, orbRFrac, coreCol, glowCol) = when (mood) {
            ResolvedMood.SUMMER_DAY -> SkySpec(
                colors = intArrayOf(0xFF136EC7.toInt(), 0xFF4BB7EA.toInt(), 0xFFB2E8F5.toInt(), 0xFFFFF2D6.toInt()),
                positions = floatArrayOf(0f, 0.34f, 0.56f, 0.72f),
                orbXFrac = 0.22f,
                orbYFrac = 0.24f,
                orbRFrac = 0.13f,
                coreCol = 0xFFFFB703.toInt(),
                glowCol = 0xFFFF6B4A.toInt()
            )
            ResolvedMood.GOLDEN_HOUR -> SkySpec(
                colors = intArrayOf(0xFF182B54.toInt(), 0xFF6D4278.toInt(), 0xFFE85D3F.toInt(), 0xFFF9B248.toInt(), 0xFFFFE3B8.toInt()),
                positions = floatArrayOf(0f, 0.24f, 0.44f, 0.60f, 0.76f),
                orbXFrac = 0.24f,
                orbYFrac = 0.31f,
                orbRFrac = 0.14f,
                coreCol = 0xFFFFE28A.toInt(),
                glowCol = 0xFFFF5E3A.toInt()
            )
            ResolvedMood.MIDNIGHT_TIDE -> SkySpec(
                colors = intArrayOf(0xFF040818.toInt(), 0xFF0E1A42.toInt(), 0xFF2D1D5E.toInt(), 0xFF6B2A63.toInt()),
                positions = floatArrayOf(0f, 0.30f, 0.56f, 0.78f),
                orbXFrac = 0.76f,
                orbYFrac = 0.24f,
                orbRFrac = 0.095f,
                coreCol = 0xFFF4F1DE.toInt(),
                glowCol = 0xFF48CAE4.toInt()
            )
        }

        val skyPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, height.toFloat(),
                colors, positions, Shader.TileMode.CLAMP
            )
        }
        c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), skyPaint)

        // Luminous sun / moon orb with warm multi-stop atmospheric bloom
        val ox = width * orbXFrac
        val oy = height * orbYFrac
        val or = width * orbRFrac
        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
            shader = RadialGradient(
                ox, oy, or * 3.2f,
                intArrayOf(adjustAlpha(glowCol, 0.52f), adjustAlpha(coreCol, 0.20f), Color.TRANSPARENT),
                floatArrayOf(0f, 0.42f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        c.drawCircle(ox, oy, or * 3.2f, haloPaint)

        val orbPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
            shader = RadialGradient(
                ox, oy, or,
                intArrayOf(adjustAlpha(coreCol, 0.92f), adjustAlpha(glowCol, 0.45f)),
                floatArrayOf(0.2f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        c.drawCircle(ox, oy, or, orbPaint)

        // Very light deterministic square dust specks baked softly into the deep sky
        val rng = Random(2026)
        val dotPaint = Paint()
        val dotPalette = intArrayOf(coreCol, glowCol, 0xFF48CAE4.toInt(), 0xFFFFF8EB.toInt())
        for (i in 0 until 42) {
            val x = rng.nextFloat() * width
            val y = rng.nextFloat() * (height * 0.55f)
            val sz = 1.6f + rng.nextFloat() * 1.4f
            dotPaint.color = adjustAlpha(dotPalette[i % dotPalette.size], 0.18f + rng.nextFloat() * 0.22f)
            c.drawRect(x, y, x + sz, y + sz, dotPaint)
        }
        return bmp
    }

    /**
     * Compact 360-degree circular AQI telemetry ring with crisp centered tabular numeral.
     */
    fun renderAqiRing(
        aqiValue: Int?,
        context: Context? = null,
        size: Int = 96
    ): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)

        val safeAqi = (aqiValue ?: 0).coerceIn(0, 500)
        val fraction = if (aqiValue == null) 0f else (safeAqi / 400f).coerceIn(0.06f, 1f)
        val activeColor = when {
            aqiValue == null -> 0xFF8AA1AA.toInt()
            safeAqi <= 50 -> 0xFF2EC4B6.toInt()
            safeAqi <= 100 -> 0xFF80ED99.toInt()
            safeAqi <= 200 -> 0xFFFFB703.toInt()
            safeAqi <= 300 -> 0xFFFF6B4A.toInt()
            else -> 0xFFE63946.toInt()
        }

        val stroke = size * 0.105f
        val pad = stroke * 0.72f
        val rect = RectF(pad, pad, size - pad, size - pad)

        // Subtle translucent track ring
        c.drawArc(
            rect, 0f, 360f, false,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0x38FFFFFF
                style = Paint.Style.STROKE
                strokeWidth = stroke
            }
        )

        if (aqiValue != null) {
            c.drawArc(
                rect, -90f, 360f * fraction, false,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = activeColor
                    style = Paint.Style.STROKE
                    strokeWidth = stroke
                    strokeCap = Paint.Cap.ROUND
                }
            )
        }

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFF8EE.toInt()
            textSize = if (safeAqi >= 100) size * 0.28f else size * 0.32f
            typeface = Typeface.create(outfitTypeface(context), Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            fontFeatureSettings = "tnum"
        }
        val textY = size / 2f - (labelPaint.descent() + labelPaint.ascent()) / 2f
        c.drawText(aqiValue?.toString() ?: "--", size / 2f, textY, labelPaint)
        return bmp
    }

    /**
     * Luminous offline lunar disc clipped with exact phase terminator.
     */
    fun renderMoonPhase(
        moon: MoonPhaseInfo,
        mood: ResolvedMood,
        size: Int = 88
    ): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val cx = size / 2f
        val cy = size / 2f
        val r = size * 0.36f

        val litColor = if (mood == ResolvedMood.MIDNIGHT_TIDE) 0xFFF4F7FA.toInt() else 0xFFFFF3DC.toInt()
        val darkColor = 0xFF132C40.toInt()
        val haloColor = when (mood) {
            ResolvedMood.SUMMER_DAY -> 0x44FFFFFF
            ResolvedMood.GOLDEN_HOUR -> 0x44FFB703
            ResolvedMood.MIDNIGHT_TIDE -> 0x4456E3F5
        }

        c.drawCircle(
            cx, cy, r * 1.46f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    cx, cy, r * 1.46f,
                    intArrayOf(haloColor, Color.TRANSPARENT),
                    floatArrayOf(0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
        )

        c.drawCircle(cx, cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = darkColor })

        val clipPath = Path().apply { addCircle(cx, cy, r, Path.Direction.CW) }
        c.save()
        c.clipPath(clipPath)

        val f = moon.phaseFraction
        val litPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = litColor }
        val halfRect = RectF(cx - r, cy - r, cx + r, cy + r)
        if (f <= 0.5) {
            c.drawArc(halfRect, -90f, 180f, true, litPaint)
        } else {
            c.drawArc(halfRect, 90f, 180f, true, litPaint)
        }

        val cosAngle = cos(2.0 * Math.PI * f).toFloat()
        val termRx = kotlin.math.abs(cosAngle) * r
        val termRect = RectF(cx - termRx, cy - r, cx + termRx, cy + r)
        c.drawOval(termRect, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (cosAngle > 0f) darkColor else litColor
        })

        // Delicate lunar mares
        val craterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x18132C40 }
        c.drawCircle(cx - r * 0.22f, cy - r * 0.16f, r * 0.14f, craterPaint)
        c.drawCircle(cx + r * 0.18f, cy + r * 0.22f, r * 0.18f, craterPaint)

        c.restore()

        c.drawCircle(
            cx, cy, r,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0x66FFF8EE
                style = Paint.Style.STROKE
                strokeWidth = 1.6f
            }
        )
        return bmp
    }

    /**
     * Upgraded Cinema Frame with Outfit/Geist typography, rich multi-stop still art,
     * crisp square film-grain specks, and a bold 5-color grading strip.
     */
    fun renderCinemaFrame(
        backdrop: Bitmap?,
        movie: MovieItem,
        palette: List<Long>,
        context: Context? = null,
        width: Int = 460,
        height: Int = 248
    ): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)

        val stripHeight = 28f
        val artHeight = height - stripHeight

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

        // Deep coastal gradient scrim for razor-sharp typography
        c.drawRect(
            0f, artHeight * 0.30f, width.toFloat(), artHeight,
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
                shader = LinearGradient(
                    0f, artHeight * 0.30f, 0f, artHeight,
                    intArrayOf(Color.TRANSPARENT, 0xD9051220.toInt()),
                    floatArrayOf(0f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
        )

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFF8EE.toInt()
            textSize = 26f
            typeface = Typeface.create(outfitTypeface(context), Typeface.BOLD)
            letterSpacing = -0.02f
        }
        c.drawText(ellipsize(movie.title, 26), 18f, artHeight - 33f, titlePaint)

        val metaParts = buildList {
            if (movie.director.isNotBlank()) add(movie.director)
            if (movie.year.isNotBlank()) add(movie.year)
            add(movie.language)
        }.joinToString(" · ")
        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xD4FFF8EE.toInt()
            textSize = 12.5f
            typeface = geistMediumTypeface(context)
            letterSpacing = 0.04f
        }
        c.drawText(ellipsize(metaParts, 46).uppercase(), 18f, artHeight - 13f, metaPaint)

        // Five-color film-grading palette bar with subtle dark hairlines
        val colors = if (palette.size >= 5) palette.take(5) else listOf(
            0xFF182B54, 0xFFE85D3F, 0xFFF9B248, 0xFF157A9E, 0xFFFFE3B8
        )
        val segW = width / colors.size.toFloat()
        val sepPaint = Paint().apply { color = 0x44000000; strokeWidth = 1f }
        colors.forEachIndexed { idx, col ->
            val left = idx * segW
            c.drawRect(left, artHeight, left + segW + 1f, height.toFloat(), Paint().apply { color = col.toInt() })
            if (idx > 0) c.drawLine(left, artHeight, left, height.toFloat(), sepPaint)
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
        val c0 = (palette.getOrNull(0) ?: 0xFF182B54).toInt()
        val c1 = (palette.getOrNull(1) ?: 0xFF6D4278).toInt()
        val c2 = (palette.getOrNull(2) ?: 0xFF157A9E).toInt()
        val c3 = (palette.getOrNull(3) ?: 0xFFE85D3F).toInt()
        val c4 = (palette.getOrNull(4) ?: 0xFFFFE3B8).toInt()

        c.drawRect(
            0f, 0f, w, h,
            Paint(Paint.DITHER_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, 0f, h,
                    intArrayOf(c0, c1, c3, c4),
                    floatArrayOf(0f, 0.36f, 0.72f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
        )

        val gx = if (style == "MONSOON" || style == "TWILIGHT") w * 0.72f else w * 0.28f
        val gy = h * 0.42f
        c.drawCircle(
            gx, gy, h * 0.62f,
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
                shader = RadialGradient(gx, gy, h * 0.62f, intArrayOf(adjustAlpha(c4, 0.56f), Color.TRANSPARENT), null, Shader.TileMode.CLAMP)
            }
        )
        c.drawCircle(gx, gy, h * 0.16f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = adjustAlpha(c4, 0.90f) })

        // Layered coastal wave silhouettes with luminous foam crests
        drawWave(c, w.toInt(), h.toInt(), h * 0.63f, 15f, 0.009f, 0.8f, adjustAlpha(c2, 0.88f), adjustAlpha(c4, 0.60f), true)
        drawWave(c, w.toInt(), h.toInt(), h * 0.77f, 12f, 0.012f, 2.7f, c0, adjustAlpha(c4, 0.32f), true)

        // Sharp square spice/film-grain micro-dots
        val rng = Random(style.hashCode() + 73)
        val dotPaint = Paint()
        val dots = intArrayOf(c4, c3, c2, 0xFFFFFFFF.toInt())
        for (i in 0 until 64) {
            val dx = rng.nextFloat() * w
            val dy = rng.nextFloat() * h
            val sz = 1.6f + rng.nextFloat() * 1.5f
            dotPaint.color = adjustAlpha(dots[i % dots.size], 0.26f + rng.nextFloat() * 0.35f)
            c.drawRect(dx, dy, dx + sz, dy + sz, dotPaint)
        }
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
                    strokeWidth = 1.8f
                    strokeCap = Paint.Cap.ROUND
                }
            )
        }
    }

    private fun ellipsize(s: String, maxLen: Int): String =
        if (s.length <= maxLen) s else s.take(maxLen - 1).trimEnd() + "…"

    private fun adjustAlpha(color: Int, factor: Float): Int {
        val a = (Color.alpha(color) * factor).toInt().coerceIn(0, 255)
        return Color.argb(a, Color.red(color), Color.green(color), Color.blue(color))
    }

    private data class SkySpec(
        val colors: IntArray,
        val positions: FloatArray,
        val orbXFrac: Float,
        val orbYFrac: Float,
        val orbRFrac: Float,
        val coreCol: Int,
        val glowCol: Int
    )
}
