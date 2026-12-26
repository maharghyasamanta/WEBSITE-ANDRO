package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R

object NocturneColors {
    val BgObsidian = Color(0xFF0B0E14)
    val BgDeep = Color(0xFF080A0F)
    val BgRadialTop = Color(0xFF161C28)
    val CardSurface = Color(0xFF121620)
    val CardElevated = Color(0xFF171C28)
    val CardMuted = Color(0xFF202634)
    val CaramelGold = Color(0xFFD0A473)
    val CaramelBright = Color(0xFFE8BE84)
    val CaramelLine = Color(0xFFCF9E61)
    val CaramelSoft = Color(0xFFF3CFA5)
    val CaramelInk = Color(0xFF14100A)
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xBFFFFFFF)
    val TextMuted = Color(0x99FFFFFF)
    val BorderSubtle = Color(0x14FFFFFF)
    val BorderMedium = Color(0x24FFFFFF)
    val EmeraldAvailable = Color(0xFF34D399)
    val EmeraldSurface = Color(0xFF0F2419)
    val CrimsonOccupied = Color(0xFFB91C1C)
    val CrimsonSoft = Color(0xFFFCA5A5)
    val AmberPreparing = Color(0xFFFBBF24)
}

val ArchivoFontFamily = FontFamily(
    Font(R.font.archivo, FontWeight.Normal),
    Font(R.font.archivo, FontWeight.SemiBold),
    Font(R.font.archivo, FontWeight.Bold),
    Font(R.font.archivo, FontWeight.ExtraBold),
    Font(R.font.archivo, FontWeight.Black)
)

val ManropeFontFamily = FontFamily(
    Font(R.font.manrope, FontWeight.Normal),
    Font(R.font.manrope, FontWeight.Medium),
    Font(R.font.manrope, FontWeight.SemiBold),
    Font(R.font.manrope, FontWeight.Bold),
    Font(R.font.manrope, FontWeight.ExtraBold)
)

val NewsreaderFontFamily = FontFamily(
    Font(R.font.newsreader, FontWeight.Normal),
    Font(R.font.newsreader, FontWeight.Medium, FontStyle.Italic),
    Font(R.font.newsreader, FontWeight.SemiBold)
)

private val NocturneDarkColorScheme = darkColorScheme(
    primary = NocturneColors.CaramelGold,
    onPrimary = NocturneColors.CaramelInk,
    primaryContainer = Color(0xFF3A2916),
    onPrimaryContainer = NocturneColors.CaramelSoft,
    secondary = NocturneColors.CaramelBright,
    onSecondary = NocturneColors.CaramelInk,
    secondaryContainer = NocturneColors.CardMuted,
    onSecondaryContainer = NocturneColors.TextPrimary,
    tertiary = NocturneColors.EmeraldAvailable,
    onTertiary = Color(0xFF062116),
    background = NocturneColors.BgObsidian,
    onBackground = NocturneColors.TextPrimary,
    surface = NocturneColors.CardSurface,
    onSurface = NocturneColors.TextPrimary,
    surfaceVariant = NocturneColors.CardElevated,
    onSurfaceVariant = NocturneColors.TextSecondary,
    outline = NocturneColors.BorderMedium,
    outlineVariant = NocturneColors.BorderSubtle,
    error = Color(0xFFF87171),
    onError = Color(0xFF3B0909),
    errorContainer = Color(0xFF450A0A),
    onErrorContainer = Color(0xFFFEE2E2)
)

val ResutoranTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = ArchivoFontFamily,
        fontWeight = FontWeight.Black,
        fontSize = 44.sp,
        lineHeight = 44.sp,
        letterSpacing = (-0.5).sp
    ),
    displayMedium = TextStyle(
        fontFamily = ArchivoFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 32.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.3).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = ManropeFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.3).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = ArchivoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 24.sp
    ),
    titleLarge = TextStyle(
        fontFamily = ManropeFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = ManropeFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = ManropeFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = ManropeFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp
    ),
    labelLarge = TextStyle(
        fontFamily = ManropeFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = ArchivoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 1.4.sp
    )
)

val ResutoranShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ResutoranTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NocturneDarkColorScheme,
        typography = ResutoranTypography,
        shapes = ResutoranShapes,
        content = content
    )
}
