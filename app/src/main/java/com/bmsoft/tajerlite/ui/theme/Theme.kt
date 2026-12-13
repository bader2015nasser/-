package com.bmsoft.tajerlite.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val BrandBlue = Color(0xFF0A3B8A)
val BrandBlueDark = Color(0xFF072963)
val BrandBlueContainer = Color(0xFFDCE6F9)
val BrandGold = Color(0xFFD4AF37)
val BrandGoldContainer = Color(0xFFF9F0D0)
val BrandGreen = Color(0xFF00B06B)
val BrandGreenContainer = Color(0xFFD8F5E8)
val BrandGray = Color(0xFFF4F6FA)
val BrandRed = Color(0xFFD32F2F)
val BrandRedContainer = Color(0xFFFFEBEE)

data class AppPaletteOption(
    val key: String,
    val labelAr: String,
    val labelEn: String,
    val primary: Color,
    val primaryDark: Color,
    val primaryContainer: Color,
    val secondary: Color,
    val darkPrimary: Color
)

val APP_COLOR_PALETTES = listOf(
    AppPaletteOption("royal", "أزرق ملكي", "Royal Blue", BrandBlue, BrandBlueDark, BrandBlueContainer, BrandGold, Color(0xFF60A5FA)),
    AppPaletteOption("emerald", "زمردي", "Emerald", Color(0xFF05694E), Color(0xFF034432), Color(0xFFD2F3E7), Color(0xFF10B981), Color(0xFF34D399)),
    AppPaletteOption("midnight", "كحلي ليلي", "Midnight", Color(0xFF1E293B), Color(0xFF0F172A), Color(0xFFDCE3EE), Color(0xFF38BDF8), Color(0xFF38BDF8)),
    AppPaletteOption("indigo", "نيلي ملكي", "Indigo", Color(0xFF4338CA), Color(0xFF312E81), Color(0xFFE0E7FF), Color(0xFFA855F7), Color(0xFFA5B4FC)),
    AppPaletteOption("crimson", "ياقوتي", "Crimson", Color(0xFF881337), Color(0xFF4C0519), Color(0xFFFFE4E6), Color(0xFFF59E0B), Color(0xFFFB7185)),
    AppPaletteOption("teal", "فيروزي", "Teal", Color(0xFF0F766E), Color(0xFF115E59), Color(0xFFCCFBF1), Color(0xFF2DD4BF), Color(0xFF2DD4BF)),
    AppPaletteOption("amber_bronze", "كهرماني", "Amber Bronze", Color(0xFF92400E), Color(0xFF78350F), Color(0xFFFEF3C7), Color(0xFFF59E0B), Color(0xFFFBBF24)),
    AppPaletteOption("violet_plum", "أرجواني", "Violet Plum", Color(0xFF6D28D9), Color(0xFF4C1D95), Color(0xFFEDE9FE), Color(0xFFEC4899), Color(0xFFC084FC))
)

val CairoFontFamily = FontFamily(
    Font(R.font.cairo, FontWeight.Normal),
    Font(R.font.cairo, FontWeight.Medium),
    Font(R.font.cairo, FontWeight.SemiBold),
    Font(R.font.cairo, FontWeight.Bold)
)

val TajawalFontFamily = FontFamily(
    Font(R.font.tajawal, FontWeight.Normal),
    Font(R.font.tajawal, FontWeight.Medium),
    Font(R.font.tajawal, FontWeight.SemiBold),
    Font(R.font.tajawal, FontWeight.Bold)
)

val AlmaraiFontFamily = FontFamily(
    Font(R.font.almarai, FontWeight.Normal),
    Font(R.font.almarai, FontWeight.Medium),
    Font(R.font.almarai, FontWeight.SemiBold),
    Font(R.font.almarai, FontWeight.Bold)
)

fun resolveFontFamily(fontChoice: String): FontFamily = when (fontChoice) {
    "system" -> FontFamily.Default
    "tajawal" -> TajawalFontFamily
    "almarai" -> AlmaraiFontFamily
    else -> CairoFontFamily
}

fun buildTypography(fontFamily: FontFamily): Typography = Typography(
    headlineLarge = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 34.sp),
    headlineMedium = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 30.sp),
    titleLarge = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = 19.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 18.sp),
    labelSmall = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp)
)

@Composable
fun TajerLiteTheme(
    fontChoice: String = "cairo",
    themeMode: String = "light",
    accentPalette: String = "royal",
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        "dark" -> true
        "system" -> isSystemInDarkTheme()
        else -> false
    }

    val palette = APP_COLOR_PALETTES.find { it.key == accentPalette } ?: APP_COLOR_PALETTES.first()

    val colors = if (isDark) {
        darkColorScheme(
            primary = palette.darkPrimary,
            onPrimary = Color(0xFF0A1426),
            primaryContainer = Color(0xFF1D345D),
            onPrimaryContainer = Color(0xFFDCE6F9),
            secondary = palette.secondary,
            onSecondary = Color(0xFF1A1400),
            secondaryContainer = Color(0xFF42360A),
            tertiary = Color(0xFF34D399),
            background = Color(0xFF0D131F),
            onBackground = Color(0xFFF1F5F9),
            surface = Color(0xFF161E2E),
            onSurface = Color(0xFFF1F5F9),
            surfaceVariant = Color(0xFF222C40),
            onSurfaceVariant = Color(0xFF94A3B8),
            outlineVariant = Color(0xFF2D3950),
            error = Color(0xFFF87171),
            errorContainer = Color(0xFF4C1D1D)
        )
    } else {
        lightColorScheme(
            primary = palette.primary,
            onPrimary = Color.White,
            primaryContainer = palette.primaryContainer,
            onPrimaryContainer = palette.primaryDark,
            secondary = palette.secondary,
            onSecondary = Color.White,
            secondaryContainer = BrandGoldContainer,
            tertiary = BrandGreen,
            onTertiary = Color.White,
            tertiaryContainer = BrandGreenContainer,
            background = Color(0xFFF1F4F9),
            onBackground = Color(0xFF141821),
            surface = Color.White,
            onSurface = Color(0xFF141821),
            surfaceVariant = Color(0xFFE3E9F3),
            onSurfaceVariant = Color(0xFF4E5B73),
            outlineVariant = Color(0xFFD5DCE8),
            error = BrandRed,
            errorContainer = BrandRedContainer
        )
    }

    MaterialTheme(
        colorScheme = colors,
        typography = buildTypography(resolveFontFamily(fontChoice)),
        content = content
    )
}
