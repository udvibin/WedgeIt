package com.udvibin.wedgeit.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.udvibin.wedgeit.R
import com.udvibin.wedgeit.domain.ResolvedMood
import com.udvibin.wedgeit.domain.WidgetFont

val OutfitFamily = FontFamily(
    Font(R.font.outfit_variable, FontWeight.Light),
    Font(R.font.outfit_variable, FontWeight.Normal),
    Font(R.font.outfit_variable, FontWeight.Medium),
    Font(R.font.outfit_variable, FontWeight.SemiBold),
    Font(R.font.outfit_variable, FontWeight.Bold)
)

val GeistFamily = FontFamily(
    Font(R.font.geist_regular, FontWeight.Normal),
    Font(R.font.geist_medium, FontWeight.Medium),
    Font(R.font.geist_semibold, FontWeight.SemiBold),
    Font(R.font.geist_bold, FontWeight.Bold)
)

val FrauncesFamily = FontFamily(
    Font(R.font.fraunces_regular, FontWeight.Light),
    Font(R.font.fraunces_regular, FontWeight.Normal),
    Font(R.font.fraunces_semibold, FontWeight.Medium),
    Font(R.font.fraunces_semibold, FontWeight.SemiBold),
    Font(R.font.fraunces_semibold, FontWeight.Bold)
)

val BricolageFamily = FontFamily(
    Font(R.font.bricolage_regular, FontWeight.Light),
    Font(R.font.bricolage_regular, FontWeight.Normal),
    Font(R.font.bricolage_semibold, FontWeight.Medium),
    Font(R.font.bricolage_semibold, FontWeight.SemiBold),
    Font(R.font.bricolage_semibold, FontWeight.Bold)
)

val CormorantFamily = FontFamily(
    Font(R.font.cormorant_medium, FontWeight.Light),
    Font(R.font.cormorant_medium, FontWeight.Normal),
    Font(R.font.cormorant_medium, FontWeight.Medium),
    Font(R.font.cormorant_semibold, FontWeight.SemiBold),
    Font(R.font.cormorant_semibold, FontWeight.Bold)
)

val SpaceGroteskFamily = FontFamily(
    Font(R.font.space_grotesk_regular, FontWeight.Light),
    Font(R.font.space_grotesk_regular, FontWeight.Normal),
    Font(R.font.space_grotesk_semibold, FontWeight.Medium),
    Font(R.font.space_grotesk_semibold, FontWeight.SemiBold),
    Font(R.font.space_grotesk_semibold, FontWeight.Bold)
)

val DmSansFamily = FontFamily(
    Font(R.font.dm_sans_regular, FontWeight.Normal),
    Font(R.font.dm_sans_medium, FontWeight.Medium),
    Font(R.font.dm_sans_medium, FontWeight.SemiBold),
    Font(R.font.dm_sans_medium, FontWeight.Bold)
)

val ManropeFamily = FontFamily(
    Font(R.font.manrope_regular, FontWeight.Normal),
    Font(R.font.manrope_medium, FontWeight.Medium),
    Font(R.font.manrope_medium, FontWeight.SemiBold),
    Font(R.font.manrope_medium, FontWeight.Bold)
)

@Immutable
data class FontPair(val display: FontFamily, val body: FontFamily)

fun fontPairFor(font: WidgetFont): FontPair = when (font) {
    WidgetFont.FRAUNCES -> FontPair(FrauncesFamily, DmSansFamily)
    WidgetFont.BRICOLAGE -> FontPair(BricolageFamily, DmSansFamily)
    WidgetFont.CORMORANT -> FontPair(CormorantFamily, ManropeFamily)
    WidgetFont.SPACE -> FontPair(SpaceGroteskFamily, ManropeFamily)
}

val LocalWidgetFontPair = staticCompositionLocalOf { fontPairFor(WidgetFont.FRAUNCES) }

@Immutable
data class TidalPalette(
    val mood: ResolvedMood,
    val isDark: Boolean,
    val skyStops: List<Color>,
    val sunCore: Color,
    val sunGlow: Color,
    val waveBack: Color,
    val waveMid: Color,
    val waveFront: Color,
    val foam: Color,
    val dotColors: List<Color>,
    val background: Color,
    val backgroundMid: Color,
    val backgroundBottom: Color,
    val card: Color,
    val cardElevated: Color,
    val widgetInk: Color,
    val widgetTextPrimary: Color,
    val widgetTextSecondary: Color,
    val skyTextPrimary: Color,
    val skyTextSecondary: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val onAccent: Color,
    val surf: Color,
    val gold: Color,
    val orchid: Color,
    val danger: Color,
    val pillBg: Color
)

/**
 * High Noon Cove — vivid azure sky, turquoise reef waves, coral & mango spray specks.
 */
val SummerDayPalette = TidalPalette(
    mood = ResolvedMood.SUMMER_DAY,
    isDark = false,
    skyStops = listOf(
        Color(0xFF136EC7),
        Color(0xFF4BB7EA),
        Color(0xFFB2E8F5),
        Color(0xFFFFF2D6)
    ),
    sunCore = Color(0xFFFFB703),
    sunGlow = Color(0xFFFF6B4A),
    waveBack = Color(0xFF00A8A8),
    waveMid = Color(0xFF00779E),
    waveFront = Color(0xFF063B59),
    foam = Color(0xFFFFFFFF),
    dotColors = listOf(
        Color(0xFFFFB703),
        Color(0xFFFF5942),
        Color(0xFF48CAE4),
        Color(0xFFFFF8EB)
    ),
    background = Color(0xFF136EC7),
    backgroundMid = Color(0xFF4BB7EA),
    backgroundBottom = Color(0xFF063B59),
    card = Color(0xD9F5FCFF),
    cardElevated = Color(0xE8FFFFFF),
    widgetInk = Color(0xCC072438),
    widgetTextPrimary = Color(0xFFFFF9F0),
    widgetTextSecondary = Color(0xFFB8DBE6),
    skyTextPrimary = Color(0xFFFFFBF4),
    skyTextSecondary = Color(0xE6E8F7FF),
    border = Color(0x30072133),
    textPrimary = Color(0xFF072133),
    textSecondary = Color(0xFF284F63),
    accent = Color(0xFFFF5942),
    onAccent = Color(0xFFFFFBF5),
    surf = Color(0xFF0096B4),
    gold = Color(0xFFF4A261),
    orchid = Color(0xFFE76F51),
    danger = Color(0xFFD62828),
    pillBg = Color(0x2EFFFFFF)
)

/**
 * Sunset Surf — Tidal Wave hero story: cobalt twilight -> plum -> tangerine -> mango gold -> cerulean/abyssal surf.
 */
val GoldenHourPalette = TidalPalette(
    mood = ResolvedMood.GOLDEN_HOUR,
    isDark = true,
    skyStops = listOf(
        Color(0xFF182B54),
        Color(0xFF6D4278),
        Color(0xFFE85D3F),
        Color(0xFFF9B248),
        Color(0xFFFFE3B8)
    ),
    sunCore = Color(0xFFFFE28A),
    sunGlow = Color(0xFFFF5E3A),
    waveBack = Color(0xFF157A9E),
    waveMid = Color(0xFF0C4F66),
    waveFront = Color(0xFF071D33),
    foam = Color(0xFFFFF3D6),
    dotColors = listOf(
        Color(0xFFFFD166),
        Color(0xFFFF6B4A),
        Color(0xFF48CAE4),
        Color(0xFFFFE8C2)
    ),
    background = Color(0xFF182B54),
    backgroundMid = Color(0xFFE85D3F),
    backgroundBottom = Color(0xFF071D33),
    card = Color(0xB80A192B),
    cardElevated = Color(0xCC10263F),
    widgetInk = Color(0xBA061626),
    widgetTextPrimary = Color(0xFFFFF8EE),
    widgetTextSecondary = Color(0xFFD6C8C4),
    skyTextPrimary = Color(0xFFFFF8EE),
    skyTextSecondary = Color(0xD9FFE3C8),
    border = Color(0x33FFE3B8),
    textPrimary = Color(0xFFFFF8EE),
    textSecondary = Color(0xFFD6C8C4),
    accent = Color(0xFFFF6B4A),
    onAccent = Color(0xFFFFF9F2),
    surf = Color(0xFF38D9D6),
    gold = Color(0xFFFFB703),
    orchid = Color(0xFFE086B8),
    danger = Color(0xFFFF5E5B),
    pillBg = Color(0x2EFFF3D6)
)

/**
 * Midnight Bioluminescence — ultramarine dusk -> violet-magenta horizon -> glowing cyan crests & neon specks.
 */
val MidnightTidePalette = TidalPalette(
    mood = ResolvedMood.MIDNIGHT_TIDE,
    isDark = true,
    skyStops = listOf(
        Color(0xFF040818),
        Color(0xFF0E1A42),
        Color(0xFF2D1D5E),
        Color(0xFF6B2A63)
    ),
    sunCore = Color(0xFFF4F1DE),
    sunGlow = Color(0xFF48CAE4),
    waveBack = Color(0xFF0A284A),
    waveMid = Color(0xFF0C668E),
    waveFront = Color(0xFF051629),
    foam = Color(0xFF56E3F5),
    dotColors = listOf(
        Color(0xFF56E3F5),
        Color(0xFFFFD166),
        Color(0xFFFF6B8B),
        Color(0xFFC77DFF)
    ),
    background = Color(0xFF040818),
    backgroundMid = Color(0xFF2D1D5E),
    backgroundBottom = Color(0xFF051629),
    card = Color(0xB8081428),
    cardElevated = Color(0xCC0F223D),
    widgetInk = Color(0xC2041021),
    widgetTextPrimary = Color(0xFFF4F7FA),
    widgetTextSecondary = Color(0xFF9FB8CE),
    skyTextPrimary = Color(0xFFF4F7FA),
    skyTextSecondary = Color(0xC9B4CDE3),
    border = Color(0x3056E3F5),
    textPrimary = Color(0xFFF4F7FA),
    textSecondary = Color(0xFF9FB8CE),
    accent = Color(0xFFFF6B6B),
    onAccent = Color(0xFFFFF8F6),
    surf = Color(0xFF48CAE4),
    gold = Color(0xFFFFD166),
    orchid = Color(0xFFC77DFF),
    danger = Color(0xFFFF5C77),
    pillBg = Color(0x2948CAE4)
)

val LocalTidalPalette = staticCompositionLocalOf { GoldenHourPalette }

fun paletteFor(mood: ResolvedMood): TidalPalette = when (mood) {
    ResolvedMood.SUMMER_DAY -> SummerDayPalette
    ResolvedMood.GOLDEN_HOUR -> GoldenHourPalette
    ResolvedMood.MIDNIGHT_TIDE -> MidnightTidePalette
}

fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")

private val WedgeTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = OutfitFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 30.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.8).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = OutfitFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.3).sp
    ),
    titleMedium = TextStyle(
        fontFamily = GeistFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.5.sp,
        lineHeight = 19.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = GeistFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = GeistFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.6.sp
    )
)

@Composable
fun WedgeItTheme(
    mood: ResolvedMood,
    widgetFont: WidgetFont = WidgetFont.FRAUNCES,
    content: @Composable () -> Unit
) {
    val palette = paletteFor(mood)
    val fontPair = fontPairFor(widgetFont)
    val colorScheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            secondary = palette.surf,
            background = palette.background,
            surface = palette.card,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary,
            error = palette.danger
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            secondary = palette.surf,
            background = palette.background,
            surface = palette.card,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary,
            error = palette.danger
        )
    }
    CompositionLocalProvider(
        LocalTidalPalette provides palette,
        LocalWidgetFontPair provides fontPair
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = WedgeTypography,
            content = content
        )
    }
}
