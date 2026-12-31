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
import com.udvibin.wedgeit.domain.CelestialEngine
import com.udvibin.wedgeit.domain.CelestialState
import com.udvibin.wedgeit.domain.MoonPhaseCalculator
import com.udvibin.wedgeit.domain.MoonPhaseInfo
import com.udvibin.wedgeit.domain.MovieItem
import com.udvibin.wedgeit.domain.ResolvedMood
import com.udvibin.wedgeit.domain.TidalMood
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Off-screen Canvas-to-Bitmap renderers for continuous 24-hour celestial skies
 * (exact sunrise/sunset sun arc, real-phase moon arc, AQI haze, shimmering water column),
 * minimal AQI dot, offline Moon Phase disc, and Cinema Frame.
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
     * Continuous 24-hour celestial sky + exact sun/real-phase moon + AQI haze veil
     * + delicate water light column beneath the active light source.
     * Live natural ocean swells + single-hue drifting specks are drawn on top by RenderThread AVDs.
     */
    fun renderCelestialBackdrop(
        celestial: CelestialState,
        moon: MoonPhaseInfo,
        width: Int = 360,
        height: Int = 500
    ): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val horizonY = height * 0.45f

        // 1. Continuous 4-stop sky gradient
        val skyColors = celestial.skyStops.map { it.toInt() }.toIntArray()
        val skyPos = floatArrayOf(0f, 0.34f, 0.68f, 1f)
        c.drawRect(
            0f, 0f, width.toFloat(), horizonY * 1.15f,
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
                shader = LinearGradient(0f, 0f, 0f, horizonY * 1.15f, skyColors, skyPos, Shader.TileMode.CLAMP)
            }
        )

        // 2. Quiet night starfield when moon is up
        if (celestial.moonAlpha > 0.1f) {
            val rng = Random(7741)
            val pColor = celestial.particleColor.toInt()
            val starPaint = Paint()
            val maxAlpha = celestial.moonAlpha * (1f - celestial.cloudCover * 0.65f)
            for (i in 0 until 26) {
                val sx = rng.nextFloat() * width
                val sy = rng.nextFloat() * (horizonY * 0.85f)
                val sz = 1.2f + rng.nextFloat() * 1.1f
                starPaint.color = adjustAlpha(pColor, (0.20f + rng.nextFloat() * 0.50f) * maxAlpha)
                c.drawRect(sx, sy, sx + sz, sy + sz, starPaint)
            }
        }

        // 3. Exact-position Sun along the real solar arc (framed cleanly in open panoramic window)
        if (celestial.sunAlpha > 0.01f) {
            val dim = (1f - celestial.cloudCover * 0.42f).coerceIn(0.45f, 1f)
            val a = celestial.sunAlpha * dim
            val sx = celestial.sunXFrac * width
            val arcLift = sin(Math.PI * celestial.sunProgress).toFloat()
            val sy = horizonY - height * (0.04f + arcLift * 0.11f)
            val sr = width * 0.056f
            c.drawCircle(
                sx, sy, sr * 4.2f,
                Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
                    shader = RadialGradient(
                        sx, sy, sr * 4.2f,
                        intArrayOf(adjustAlpha(celestial.sunGlow.toInt(), 0.48f * a), adjustAlpha(celestial.sunGlow.toInt(), 0.14f * a), Color.TRANSPARENT),
                        floatArrayOf(0f, 0.42f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
            )
            c.drawCircle(
                sx, sy, sr,
                Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
                    shader = RadialGradient(
                        sx, sy, sr,
                        intArrayOf(adjustAlpha(celestial.sunCore.toInt(), 0.94f * a), adjustAlpha(celestial.sunGlow.toInt(), 0.40f * a)),
                        floatArrayOf(0.2f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
            )
        }

        // 4. Painterly real-phase Moon — unlit side melts transparently into the night sky (zero Yin-Yang disc!)
        if (celestial.moonAlpha > 0.01f) {
            val dim = (1f - celestial.cloudCover * 0.36f).coerceIn(0.50f, 1f)
            val a = celestial.moonAlpha * dim
            val mx = celestial.moonXFrac * width
            val arcLift = sin(Math.PI * celestial.moonProgress).toFloat()
            val my = horizonY - height * (0.04f + arcLift * 0.11f)
            val mr = width * 0.046f

            // Soft feathered moonlight corona
            c.drawCircle(
                mx, my, mr * 4.0f,
                Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
                    shader = RadialGradient(
                        mx, my, mr * 4.0f,
                        intArrayOf(
                            adjustAlpha(0xFFCDE2F6.toInt(), 0.30f * a),
                            adjustAlpha(0xFF8FB8DC.toInt(), 0.10f * a),
                            Color.TRANSPARENT
                        ),
                        floatArrayOf(0f, 0.42f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
            )

            // Draw only the softly illuminated lunar phase via DST_OUT masking so the night sky shines through cleanly
            val layerBounds = RectF(mx - mr * 1.2f, my - mr * 1.2f, mx + mr * 1.2f, my + mr * 1.2f)
            val layerId = c.saveLayer(layerBounds, null)
            val moonPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
                shader = RadialGradient(
                    mx - mr * 0.22f, my - mr * 0.22f, mr * 1.35f,
                    intArrayOf(adjustAlpha(0xFFFFFDF7.toInt(), 0.98f * a), adjustAlpha(0xFFD2E2F0.toInt(), 0.88f * a)),
                    floatArrayOf(0f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            c.drawCircle(mx, my, mr, moonPaint)

            // Subtle faint lunar maria patches
            val mariaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = adjustAlpha(0xFF284866.toInt(), 0.09f * a) }
            c.drawCircle(mx - mr * 0.25f, my - mr * 0.18f, mr * 0.28f, mariaPaint)
            c.drawCircle(mx + mr * 0.12f, my + mr * 0.20f, mr * 0.24f, mariaPaint)
            c.drawCircle(mx - mr * 0.08f, my + mr * 0.32f, mr * 0.16f, mariaPaint)

            // Carve out the unlit portion cleanly to transparent (never an opaque black half-disc!)
            val f = moon.phaseFraction
            val cosA = cos(2.0 * Math.PI * f).toFloat() // +1 new, 0 quarter, -1 full
            val clearPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.DST_OUT)
            }
            val discRect = RectF(mx - mr - 1f, my - mr - 1f, mx + mr + 1f, my + mr + 1f)
            val rx = abs(cosA) * mr
            val termRect = RectF(mx - rx, my - mr - 1f, mx + rx, my + mr + 1f)

            if (f <= 0.5) {
                // Waxing: left side is dark
                c.drawArc(discRect, 90f, 180f, true, clearPaint)
                if (cosA > 0f) {
                    // Crescent: also carve central ellipse on the lit right half
                    c.drawOval(termRect, clearPaint)
                } else {
                    // Gibbous: add back lit ellipse on the left side
                    val addPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
                        shader = moonPaint.shader
                    }
                    c.drawOval(termRect, addPaint)
                }
            } else {
                // Waning: right side is dark
                c.drawArc(discRect, -90f, 180f, true, clearPaint)
                if (cosA > 0f) {
                    // Crescent: carve central ellipse on the lit left half
                    c.drawOval(termRect, clearPaint)
                } else {
                    // Gibbous: add back lit ellipse on the right side
                    val addPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
                        shader = moonPaint.shader
                    }
                    c.drawOval(termRect, addPaint)
                }
            }
            c.restoreToCount(layerId)
        }

        // 5. Ocean base gradient below horizon
        c.drawRect(
            0f, horizonY, width.toFloat(), height.toFloat(),
            Paint(Paint.DITHER_FLAG).apply {
                shader = LinearGradient(
                    0f, horizonY, 0f, height.toFloat(),
                    intArrayOf(celestial.seaBack.toInt(), celestial.seaMid.toInt(), celestial.seaFront.toInt(), celestial.seaDeep.toInt()),
                    floatArrayOf(0f, 0.25f, 0.58f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
        )

        // 6. Soft horizon glow + visual AQI haze veil
        c.drawRect(
            0f, horizonY - height * 0.08f, width.toFloat(), horizonY + height * 0.08f,
            Paint(Paint.DITHER_FLAG).apply {
                shader = LinearGradient(
                    0f, horizonY - height * 0.08f, 0f, horizonY + height * 0.08f,
                    intArrayOf(Color.TRANSPARENT, adjustAlpha(skyColors.last(), 0.48f), Color.TRANSPARENT),
                    floatArrayOf(0f, 0.5f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
        )
        if (celestial.aqiHazeStrength > 0.02f) {
            val hCol = celestial.aqiHazeColor.toInt()
            c.drawRect(
                0f, horizonY * 0.4f, width.toFloat(), horizonY + height * 0.14f,
                Paint(Paint.DITHER_FLAG).apply {
                    shader = LinearGradient(
                        0f, horizonY * 0.4f, 0f, horizonY + height * 0.14f,
                        intArrayOf(Color.TRANSPARENT, adjustAlpha(hCol, celestial.aqiHazeStrength * 0.8f), adjustAlpha(hCol, celestial.aqiHazeStrength * 0.2f)),
                        floatArrayOf(0f, 0.6f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
            )
        }

        // 7. Delicate sun/moon vertical reflection shimmer column on water
        val lx = celestial.activeLightXFrac * width
        c.drawCircle(
            lx, horizonY + height * 0.08f, width * 0.24f,
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
                shader = RadialGradient(
                    lx, horizonY + height * 0.08f, width * 0.24f,
                    intArrayOf(adjustAlpha(celestial.glitterColor.toInt(), 0.28f), Color.TRANSPARENT),
                    floatArrayOf(0f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
        )

        return bmp
    }

    /**
     * Convenience wrapper for secondary 4x2 strip widgets (AI Radar / Spark Vault).
     */
    fun renderTidalSky(
        width: Int = 360,
        height: Int = 180,
        mood: ResolvedMood
    ): Bitmap {
        val tm = when (mood) {
            ResolvedMood.SUMMER_DAY -> TidalMood.SUMMER_DAY
            ResolvedMood.GOLDEN_HOUR -> TidalMood.GOLDEN_HOUR
            ResolvedMood.MIDNIGHT_TIDE -> TidalMood.MIDNIGHT_TIDE
        }
        val now = System.currentTimeMillis()
        val moon = MoonPhaseCalculator.calculate(now)
        val celestial = CelestialEngine.compute(now, moon = moon, forcedMood = tm)
        return renderCelestialBackdrop(celestial, moon, width, height)
    }

    /**
     * Tiny glowing colored AQI status dot for the line-free Lindy ambient row.
     */
    fun renderAqiDot(aqiValue: Int?, size: Int = 28): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val cx = size / 2f
        val safeAqi = (aqiValue ?: 0).coerceIn(0, 500)
        val col = when {
            aqiValue == null -> 0xFF9FB8CE.toInt()
            safeAqi <= 50 -> 0xFF4AD6B8.toInt()
            safeAqi <= 100 -> 0xFF95E38A.toInt()
            safeAqi <= 200 -> 0xFFFFCA62.toInt()
            safeAqi <= 300 -> 0xFFFF8057.toInt()
            else -> 0xFFE65353.toInt()
        }
        c.drawCircle(
            cx, cx, cx,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    cx, cx, cx,
                    intArrayOf(adjustAlpha(col, 0.45f), Color.TRANSPARENT),
                    floatArrayOf(0.45f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
        )
        c.drawCircle(cx, cx, size * 0.28f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col })
        return bmp
    }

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
            safeAqi <= 50 -> 0xFF4AD6B8.toInt()
            safeAqi <= 100 -> 0xFF95E38A.toInt()
            safeAqi <= 200 -> 0xFFFFCA62.toInt()
            safeAqi <= 300 -> 0xFFFF8057.toInt()
            else -> 0xFFE65353.toInt()
        }
        val stroke = size * 0.10f
        val pad = stroke * 0.72f
        val rect = RectF(pad, pad, size - pad, size - pad)
        c.drawArc(
            rect, 0f, 360f, false,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0x30FFFFFF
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
        mood: ResolvedMood = ResolvedMood.MIDNIGHT_TIDE,
        size: Int = 56
    ): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val cx = size / 2f
        val cy = size / 2f
        val r = size * 0.38f

        val litColor = 0xFFF4F7FA.toInt()
        val darkColor = 0xFF162C42.toInt()

        c.drawCircle(cx, cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = darkColor })

        val clipPath = Path().apply { addCircle(cx, cy, r, Path.Direction.CW) }
        c.save()
        c.clipPath(clipPath)

        val f = moon.phaseFraction
        val litPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = litColor }
        val halfRect = RectF(cx - r, cy - r, cx + r, cy + r)
        if (f <= 0.5) c.drawArc(halfRect, -90f, 180f, true, litPaint)
        else c.drawArc(halfRect, 90f, 180f, true, litPaint)

        val cosAngle = cos(2.0 * Math.PI * f).toFloat()
        val termRx = abs(cosAngle) * r
        val termRect = RectF(cx - termRx, cy - r, cx + termRx, cy + r)
        c.drawOval(termRect, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (cosAngle > 0f) darkColor else litColor
        })
        c.restore()

        c.drawCircle(
            cx, cy, r,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0x44FFFFFF
                style = Paint.Style.STROKE
                strokeWidth = 1.1f
            }
        )
        return bmp
    }

    /**
     * Clean widescreen film still + 5-color grading strip WITHOUT overlapping title text,
     * used inside the One-Pager's inline expandable Cinema Card.
     */
    fun renderCinemaStillOnly(
        backdrop: Bitmap?,
        movie: MovieItem,
        palette: List<Long>,
        width: Int = 420,
        height: Int = 148
    ): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val stripHeight = 16f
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

        val colors = if (palette.size >= 5) palette.take(5) else listOf(
            0xFF182B54, 0xFFE85D3F, 0xFFF9B248, 0xFF157A9E, 0xFFFFE3B8
        )
        val segW = width / colors.size.toFloat()
        val sepPaint = Paint().apply { color = 0x38000000; strokeWidth = 1f }
        colors.forEachIndexed { idx, col ->
            val left = idx * segW
            c.drawRect(left, artHeight, left + segW + 1f, height.toFloat(), Paint().apply { color = col.toInt() })
            if (idx > 0) c.drawLine(left, artHeight, left, height.toFloat(), sepPaint)
        }
        return bmp
    }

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

        val stripHeight = 26f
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
                shader = LinearGradient(0f, 0f, 0f, h, intArrayOf(c0, c1, c3, c4), floatArrayOf(0f, 0.36f, 0.72f, 1f), Shader.TileMode.CLAMP)
            }
        )

        val gx = if (style == "MONSOON" || style == "TWILIGHT") w * 0.72f else w * 0.28f
        val gy = h * 0.42f
        c.drawCircle(
            gx, gy, h * 0.62f,
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
                shader = RadialGradient(gx, gy, h * 0.62f, intArrayOf(adjustAlpha(c4, 0.48f), Color.TRANSPARENT), null, Shader.TileMode.CLAMP)
            }
        )
        c.drawCircle(gx, gy, h * 0.14f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = adjustAlpha(c4, 0.85f) })

        drawSwell(c, w.toInt(), h.toInt(), h * 0.64f, 12f, 0.008f, 0.8f, adjustAlpha(c2, 0.84f))
        drawSwell(c, w.toInt(), h.toInt(), h * 0.78f, 9f, 0.011f, 2.7f, c0)

        val rng = Random(style.hashCode() + 73)
        val dotPaint = Paint()
        for (i in 0 until 44) {
            val dx = rng.nextFloat() * w
            val dy = rng.nextFloat() * h
            val sz = 1.4f + rng.nextFloat() * 1.1f
            dotPaint.color = adjustAlpha(c4, 0.18f + rng.nextFloat() * 0.28f)
            c.drawRect(dx, dy, dx + sz, dy + sz, dotPaint)
        }
    }

    private fun drawSwell(c: Canvas, w: Int, h: Int, baseY: Float, amp: Float, freq: Float, phase: Float, fill: Int) {
        val path = Path().apply {
            moveTo(0f, h.toFloat())
            var x = 0f
            while (x <= w + 10) {
                val y = baseY + 0.6f * sin(x * freq + phase) * amp + 0.3f * sin(x * freq * 2.1f - phase) * amp
                lineTo(x, y)
                x += 10f
            }
            lineTo(w.toFloat(), h.toFloat())
            close()
        }
        c.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fill })
    }

    private fun ellipsize(s: String, maxLen: Int): String =
        if (s.length <= maxLen) s else s.take(maxLen - 1).trimEnd() + "…"

    private fun adjustAlpha(color: Int, factor: Float): Int {
        val a = (Color.alpha(color) * factor).toInt().coerceIn(0, 255)
        return Color.argb(a, Color.red(color), Color.green(color), Color.blue(color))
    }
}
