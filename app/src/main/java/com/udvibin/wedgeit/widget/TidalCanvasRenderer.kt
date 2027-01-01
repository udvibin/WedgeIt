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
    private var cachedImdbBadge: Bitmap? = null
    private val cachedFonts = mutableMapOf<Int, Typeface>()

    /**
     * Renders crisp high-DPI transparent text Bitmap using a bundled TTF resource,
     * guaranteeing exact custom typography inside RemoteViews across ALL launchers
     * (Pixel Launcher / One UI silently drop @font/ references on TextView).
     */
    fun renderTextBitmap(
        context: Context,
        text: String,
        fontResId: Int,
        textSizeSp: Float,
        color: Int = 0xFFFFFBF4.toInt(),
        letterSpacing: Float = -0.02f,
        maxWidthPx: Int = 640
    ): Bitmap {
        val tf = cachedFonts.getOrPut(fontResId) {
            runCatching { ResourcesCompat.getFont(context, fontResId) }.getOrNull()
                ?: Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }
        val paint = android.text.TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            this.color = color
            typeface = tf
            textSize = textSizeSp * 3f
            this.letterSpacing = letterSpacing
            fontFeatureSettings = "tnum"
        }
        val safeText = android.text.TextUtils.ellipsize(
            text.ifBlank { " " },
            paint,
            maxWidthPx.toFloat(),
            android.text.TextUtils.TruncateAt.END
        ).toString()

        val bounds = android.graphics.Rect()
        paint.getTextBounds(safeText, 0, safeText.length, bounds)
        val measuredW = paint.measureText(safeText).toInt()
        val width = maxOf(bounds.width(), measuredW, 12) + 8
        val fm = paint.fontMetrics
        // Tight vertical framing aligned to visible glyphs so ↑H/↓L centers nicely
        val height = (fm.descent - fm.ascent).toInt().coerceAtLeast(16)
        val baseline = -fm.ascent

        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawText(safeText, 2f, baseline, paint)
        return bmp
    }

    /**
     * Crisp cached gold IMDb badge bitmap (#F5C518 rounded rect + bold black "IMDb"),
     * shared identically by RemoteViews widgets and Compose Studio preview.
     */
    fun renderImdbBadgeBitmap(width: Int = 76, height: Int = 34): Bitmap {
        cachedImdbBadge?.takeIf { !it.isRecycled && it.width == width && it.height == height }?.let { return it }
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFF5C518.toInt() }
        c.drawRoundRect(RectF(0f, 0f, width.toFloat(), height.toFloat()), height * 0.22f, height * 0.22f, bgPaint)
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF121212.toInt()
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = height * 0.62f
            textAlign = Paint.Align.CENTER
            letterSpacing = -0.02f
        }
        val textY = height / 2f - (textPaint.descent() + textPaint.ascent()) / 2f
        c.drawText("IMDb", width / 2f, textY, textPaint)
        cachedImdbBadge = bmp
        return bmp
    }

    private fun outfitTypeface(context: Context?): Typeface {
        cachedOutfit?.let { return it }
        val loaded = context?.let {
            runCatching { ResourcesCompat.getFont(it, R.font.google_sans_semibold) }.getOrNull()
        }
        return (loaded ?: Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)).also {
            if (loaded != null) cachedOutfit = loaded
        }
    }

    private fun geistMediumTypeface(context: Context?): Typeface {
        cachedGeistMedium?.let { return it }
        val loaded = context?.let {
            runCatching { ResourcesCompat.getFont(it, R.font.google_sans_medium) }.getOrNull()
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
        val horizonY = height * 0.42f

        // 1. Continuous 4-stop sky gradient
        val skyColors = celestial.skyStops.map { it.toInt() }.toIntArray()
        val skyPos = floatArrayOf(0f, 0.34f, 0.68f, 1f)
        c.drawRect(
            0f, 0f, width.toFloat(), horizonY * 1.15f,
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
                shader = LinearGradient(0f, 0f, 0f, horizonY * 1.15f, skyColors, skyPos, Shader.TileMode.CLAMP)
            }
        )

        // 2. Quiet night starfield (brighter & denser on New Moon, softer on Full Moon)
        if (celestial.moonAlpha > 0.08f) {
            val rng = Random(7741)
            val pColor = celestial.particleColor.toInt()
            val starPaint = Paint()
            val newMoonBoost = 1.25f - celestial.moonBrightnessFactor * 0.65f
            val maxAlpha = (celestial.moonAlpha * (1f - celestial.cloudCover * 0.65f) * newMoonBoost).coerceIn(0f, 0.95f)
            for (i in 0 until 34) {
                val sx = rng.nextFloat() * width
                val sy = rng.nextFloat() * (horizonY * 0.85f)
                val sz = 1.1f + rng.nextFloat() * 1.2f
                starPaint.color = adjustAlpha(pColor, (0.22f + rng.nextFloat() * 0.56f) * maxAlpha)
                c.drawRect(sx, sy, sx + sz, sy + sz, starPaint)
            }
        }

        // 3. Optical 3-layer radiant Sun (ZERO muddy green-yellow blob!)
        if (celestial.sunAlpha > 0.01f) {
            val dim = (1f - celestial.cloudCover * 0.36f).coerceIn(0.50f, 1f)
            val a = celestial.sunAlpha * dim
            val sx = celestial.sunXFrac * width
            val arcLift = sin(Math.PI * celestial.sunProgress).toFloat()
            val sy = horizonY - height * (0.02f + arcLift * 0.12f)
            val sr = width * 0.038f
            val isLowSun = celestial.sunProgress < 0.18f || celestial.sunProgress > 0.82f
            val haloCol = if (isLowSun) 0xFFFFA966.toInt() else 0xFFFFFDF7.toInt()
            val discRimCol = if (isLowSun) 0xFFFFE4A8.toInt() else 0xFFFFFCF0.toInt()

            // Layer 1: Wide pure atmospheric scatter halo
            c.drawCircle(
                sx, sy, sr * 5.2f,
                Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
                    shader = RadialGradient(
                        sx, sy, sr * 5.2f,
                        intArrayOf(adjustAlpha(haloCol, 0.28f * a), adjustAlpha(haloCol, 0.07f * a), Color.TRANSPARENT),
                        floatArrayOf(0f, 0.40f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
            )
            // Layer 2: Tight brilliant corona
            c.drawCircle(
                sx, sy, sr * 2.2f,
                Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
                    shader = RadialGradient(
                        sx, sy, sr * 2.2f,
                        intArrayOf(adjustAlpha(0xFFFFFFFF.toInt(), 0.72f * a), adjustAlpha(haloCol, 0.18f * a), Color.TRANSPARENT),
                        floatArrayOf(0f, 0.48f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
            )
            // Layer 3: Crisp incandescent solar disc
            c.drawCircle(
                sx, sy, sr,
                Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
                    shader = RadialGradient(
                        sx, sy, sr,
                        intArrayOf(adjustAlpha(0xFFFFFFFF.toInt(), 1.0f * a), adjustAlpha(discRimCol, 0.90f * a)),
                        floatArrayOf(0.55f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
            )
        }

        // 4. Realistic soft-terminator Moon scaled by real lunar illumination brightness
        if (celestial.moonAlpha > 0.01f) {
            val dim = (1f - celestial.cloudCover * 0.32f).coerceIn(0.50f, 1f)
            val a = celestial.moonAlpha * dim
            val bFactor = celestial.moonBrightnessFactor
            val mx = celestial.moonXFrac * width
            val arcLift = sin(Math.PI * celestial.moonProgress).toFloat()
            val my = horizonY - height * (0.02f + arcLift * 0.12f)
            val mr = width * 0.042f

            val moonBmp = renderSoftPhaseMoonBitmap(moon.phaseFraction, bFactor, (mr * 5.2f).toInt().coerceAtLeast(64))
            val left = mx - moonBmp.width / 2f
            val top = my - moonBmp.height / 2f
            c.drawBitmap(
                moonBmp,
                left,
                top,
                Paint(Paint.FILTER_BITMAP_FLAG).apply { alpha = (a * 255).toInt().coerceIn(0, 255) }
            )
            moonBmp.recycle()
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
     * Reusable software-rendered soft-terminator spherical Moon bitmap (transparent unlit side,
     * feathered BlurMaskFilter terminator shadow, illumination-scaled moonlight corona).
     * Shared by both RemoteViews AND Compose so the Moon looks photographic everywhere.
     */
    fun renderSoftPhaseMoonBitmap(
        phaseFraction: Double,
        brightnessFactor: Float,
        size: Int = 96
    ): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val cx = size / 2f
        val cy = size / 2f
        val r = size * 0.21f
        val glowScale = 0.28f + 0.85f * brightnessFactor

        // Soft feathered moonlight corona scaled directly by real lunar illumination
        c.drawCircle(
            cx, cy, size * 0.48f,
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
                shader = RadialGradient(
                    cx, cy, size * 0.48f,
                    intArrayOf(
                        adjustAlpha(0xFFE4F1FC.toInt(), 0.34f * glowScale),
                        adjustAlpha(0xFF9AC0E0.toInt(), 0.11f * glowScale),
                        Color.TRANSPARENT
                    ),
                    floatArrayOf(0f, 0.40f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
        )

        // Draw illuminated lunar sphere onto an isolated layer, then feather-carve shadow with DST_OUT
        val layerId = c.saveLayer(0f, 0f, size.toFloat(), size.toFloat(), null)
        val discPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
            shader = RadialGradient(
                cx - r * 0.24f, cy - r * 0.24f, r * 1.45f,
                intArrayOf(0xFFFFFDF8.toInt(), 0xFFD9E6F2.toInt(), 0xFFB3C7D9.toInt()),
                floatArrayOf(0f, 0.68f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        c.drawCircle(cx, cy, r, discPaint)

        // Subtle organic lunar maria
        val maria = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = adjustAlpha(0xFF314C66.toInt(), 0.12f)
            maskFilter = android.graphics.BlurMaskFilter(r * 0.14f, android.graphics.BlurMaskFilter.Blur.NORMAL)
        }
        c.drawCircle(cx - r * 0.26f, cy - r * 0.18f, r * 0.28f, maria)
        c.drawCircle(cx + r * 0.14f, cy + r * 0.22f, r * 0.24f, maria)
        c.drawCircle(cx - r * 0.08f, cy + r * 0.32f, r * 0.18f, maria)

        // Feathered twilight terminator shadow using BlurMaskFilter + DST_OUT (zero harsh knife-edge!)
        val f = ((phaseFraction % 1.0) + 1.0) % 1.0
        val cosA = cos(2.0 * Math.PI * f).toFloat() // +1 new, 0 quarter, -1 full
        val blurAmt = (r * 0.26f).coerceAtLeast(1.5f)
        val shadowCarve = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.DST_OUT)
            maskFilter = android.graphics.BlurMaskFilter(blurAmt, android.graphics.BlurMaskFilter.Blur.NORMAL)
        }
        val maskBox = RectF(cx - r * 1.35f, cy - r * 1.35f, cx + r * 1.35f, cy + r * 1.35f)
        val rx = abs(cosA) * r
        val termBox = RectF(cx - rx, cy - r * 1.15f, cx + rx, cy + r * 1.15f)

        if (f <= 0.5) {
            // Waxing: shadow on left; carve right bulge if crescent, leave left bulge if gibbous
            if (cosA > 0.02f) {
                c.drawArc(maskBox, 90f, 180f, true, shadowCarve)
                c.drawOval(termBox, shadowCarve)
            } else if (cosA < -0.02f) {
                val edgeShift = (-cosA) * r
                c.drawCircle(cx - r * 1.15f - edgeShift, cy, r * 1.15f, shadowCarve)
            } else {
                c.drawArc(maskBox, 90f, 180f, true, shadowCarve)
            }
        } else {
            // Waning: shadow on right
            if (cosA > 0.02f) {
                c.drawArc(maskBox, -90f, 180f, true, shadowCarve)
                c.drawOval(termBox, shadowCarve)
            } else if (cosA < -0.02f) {
                val edgeShift = (-cosA) * r
                c.drawCircle(cx + r * 1.15f + edgeShift, cy, r * 1.15f, shadowCarve)
            } else {
                c.drawArc(maskBox, -90f, 180f, true, shadowCarve)
            }
        }
        c.restoreToCount(layerId)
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
