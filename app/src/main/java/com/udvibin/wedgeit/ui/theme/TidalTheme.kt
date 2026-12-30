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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.udvibin.wedgeit.R
import com.udvibin.wedgeit.domain.ResolvedMood

val InstrumentSerifFamily = FontFamily(
    Font(R.font.instrument_serif_regular, FontWeight.Normal, FontStyle.Normal),
    Font(R.font.instrument_serif_italic, FontWeight.Normal, FontStyle.Italic)
)

val JakartaSansFamily = FontFamily(
    Font(R.font.plus_jakarta_sans_variable, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans_variable, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans_variable, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans_variable, FontWeight.Bold)
)

@Immutable
data class TidalPalette(
    val mood: ResolvedMood,
    val isDark: Boolean,
    val background: Color,
    val backgroundMid: Color,
    val backgroundBottom: Color,
    val card: Color,
    val cardElevated: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val onAccent: Color,
    val surf: Color,
    val gold: Color,
    val danger: Color,
    val pillBg: Color
)

val SummerDayPalette = TidalPalette(
    mood = ResolvedMood.SUMMER_DAY,
    isDark = false,
    background = Color(0xFFF7EDE0),
    backgroundMid = Color(0xFFF4DFC7),
    backgroundBottom = Color(0xFFEBD0B4),
    card = Color(0xEBFFF9F1),
    cardElevated = Color(0xFFFDF2E4),
    border = Color(0x26162933),
    textPrimary = Color(0xFF162933),
    textSecondary = Color(0xFF4A626D),
    accent = Color(0xFFD96443),
    onAccent = Color(0xFFFFF8EE),
    surf = Color(0xFF2A8C8D),
    gold = Color(0xFFC98D36),
    danger = Color(0xFFC0392B),
    pillBg = Color(0x1C162933)
)

val GoldenHourPalette = TidalPalette(
    mood = ResolvedMood.GOLDEN_HOUR,
    isDark = false,
    background = Color(0xFFF6D2B2),
    backgroundMid = Color(0xFFEA9C75),
    backgroundBottom = Color(0xFFD96B48),
    card = Color(0xECFFF4EA),
    cardElevated = Color(0xFFFBE6D6),
    border = Color(0x2B23140E),
    textPrimary = Color(0xFF23140E),
    textSecondary = Color(0xFF633C2C),
    accent = Color(0xFFB8492A),
    onAccent = Color(0xFFFFF8EE),
    surf = Color(0xFF285F6B),
    gold = Color(0xFFD48935),
    danger = Color(0xFF9F2318),
    pillBg = Color(0x1F23140E)
)

val MidnightTidePalette = TidalPalette(
    mood = ResolvedMood.MIDNIGHT_TIDE,
    isDark = true,
    background = Color(0xFF07131C),
    backgroundMid = Color(0xFF0D2330),
    backgroundBottom = Color(0xFF143545),
    card = Color(0xE8102633),
    cardElevated = Color(0xFF173545),
    border = Color(0x2EF4EFE6),
    textPrimary = Color(0xFFF4EFE6),
    textSecondary = Color(0xFFA9BEC6),
    accent = Color(0xFFE06D4B),
    onAccent = Color(0xFFFFF8EE),
    surf = Color(0xFF4CB5B6),
    gold = Color(0xFFE6B66B),
    danger = Color(0xFFFF6B57),
    pillBg = Color(0x2E4CB5B6)
)

val LocalTidalPalette = staticCompositionLocalOf { MidnightTidePalette }

fun paletteFor(mood: ResolvedMood): TidalPalette = when (mood) {
    ResolvedMood.SUMMER_DAY -> SummerDayPalette
    ResolvedMood.GOLDEN_HOUR -> GoldenHourPalette
    ResolvedMood.MIDNIGHT_TIDE -> MidnightTidePalette
}

fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")

private val WedgeTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = InstrumentSerifFamily,
        fontStyle = FontStyle.Italic,
        fontSize = 34.sp,
        lineHeight = 36.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = InstrumentSerifFamily,
        fontStyle = FontStyle.Italic,
        fontSize = 24.sp,
        lineHeight = 28.sp
    ),
    titleMedium = TextStyle(
        fontFamily = JakartaSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = JakartaSansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 19.sp
    ),
    labelMedium = TextStyle(
        fontFamily = JakartaSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.5.sp,
        letterSpacing = 0.4.sp
    )
)

@Composable
fun WedgeItTheme(
    mood: ResolvedMood,
    content: @Composable () -> Unit
) {
    val palette = paletteFor(mood)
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
    CompositionLocalProvider(LocalTidalPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = WedgeTypography,
            content = content
        )
    }
}
