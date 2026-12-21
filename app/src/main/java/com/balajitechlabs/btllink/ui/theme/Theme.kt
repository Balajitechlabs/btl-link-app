package com.balajitechlabs.btllink.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.balajitechlabs.btllink.data.UrlShortener
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.balajitechlabs.btllink.R

private val Purple80 = Color(0xFFD0BCFF)
private val PurpleGrey80 = Color(0xFFCCC2DC)
private val Pink80 = Color(0xFFEFB8C8)
private val Purple40 = Color(0xFF6650A4)
private val PurpleGrey40 = Color(0xFF625B71)
private val Pink40 = Color(0xFF7D5260)

private val DarkColorScheme =
    darkColorScheme(
        primary = Purple80,
        secondary = PurpleGrey80,
        tertiary = Pink80,
    )

private val LightColorScheme =
    lightColorScheme(
        primary = Purple40,
        secondary = PurpleGrey40,
        tertiary = Pink40,
    )

val Shapes =
    Shapes(
        small = RoundedCornerShape(12.dp),
        medium = RoundedCornerShape(16.dp),
        large = RoundedCornerShape(20.dp),
    )

val GoogleSansFlex =
    FontFamily(
        Font(
            R.font.google_sans_flex,
            weight = FontWeight.Normal,
            variationSettings =
                FontVariation.Settings(
                    FontVariation.Setting("ROND", 100f),
                    FontVariation.weight(FontWeight.Normal.weight),
                ),
        ),
        Font(
            R.font.google_sans_flex,
            weight = FontWeight.Medium,
            variationSettings =
                FontVariation.Settings(
                    FontVariation.Setting("ROND", 100f),
                    FontVariation.weight(FontWeight.Medium.weight),
                ),
        ),
        Font(
            R.font.google_sans_flex,
            weight = FontWeight.SemiBold,
            variationSettings =
                FontVariation.Settings(
                    FontVariation.Setting("ROND", 100f),
                    FontVariation.weight(FontWeight.SemiBold.weight),
                ),
        ),
        Font(
            R.font.google_sans_flex,
            weight = FontWeight.Bold,
            variationSettings =
                FontVariation.Settings(
                    FontVariation.Setting("ROND", 100f),
                    FontVariation.weight(FontWeight.Bold.weight),
                ),
        ),
    )

val Typography =
    Typography(
        headlineSmall = TextStyle(fontFamily = GoogleSansFlex, fontWeight = FontWeight.SemiBold, fontSize = 24.sp, lineHeight = 32.sp),
        titleLarge = TextStyle(fontFamily = GoogleSansFlex, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 28.sp),
        titleMedium = TextStyle(fontFamily = GoogleSansFlex, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 24.sp),
        titleSmall = TextStyle(fontFamily = GoogleSansFlex, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp),
        bodyLarge = TextStyle(fontFamily = GoogleSansFlex, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
        bodyMedium = TextStyle(fontFamily = GoogleSansFlex, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
        bodySmall = TextStyle(fontFamily = GoogleSansFlex, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
        labelLarge = TextStyle(fontFamily = GoogleSansFlex, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp),
        labelMedium = TextStyle(fontFamily = GoogleSansFlex, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
        labelSmall = TextStyle(fontFamily = GoogleSansFlex, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 16.sp),
    )

private val MonochromeDarkColorScheme =
    darkColorScheme(
        primary = Color(0xFFFFFFFF),
        onPrimary = Color(0xFF080808),
        primaryContainer = Color(0xFF262626),
        onPrimaryContainer = Color(0xFFFFFFFF),
        secondary = Color(0xFFD4D4D4),
        onSecondary = Color(0xFF121212),
        secondaryContainer = Color(0xFF232323),
        onSecondaryContainer = Color(0xFFEAEAEA),
        tertiary = Color(0xFFA3A3A3),
        onTertiary = Color(0xFF101010),
        tertiaryContainer = Color(0xFF2A2A2A),
        onTertiaryContainer = Color(0xFFF5F5F5),
        background = Color(0xFF0B0B0B),
        onBackground = Color(0xFFF5F5F5),
        surface = Color(0xFF0B0B0B),
        onSurface = Color(0xFFF5F5F5),
        surfaceVariant = Color(0xFF1E1E1E),
        onSurfaceVariant = Color(0xFF9E9E9E),
        surfaceDim = Color(0xFF080808),
        surfaceBright = Color(0xFF1A1A1A),
        surfaceContainerLowest = Color(0xFF060606),
        surfaceContainerLow = Color(0xFF0F0F0F),
        surfaceContainer = Color(0xFF0B0B0B),
        surfaceContainerHigh = Color(0xFF171717),
        surfaceContainerHighest = Color(0xFF222222),
        outline = Color(0xFF3A3A3A),
        outlineVariant = Color(0xFF262626),
    )

private val MonochromeLightColorScheme =
    lightColorScheme(
        primary = Color(0xFF111111),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFE4E4E4),
        onPrimaryContainer = Color(0xFF111111),
        secondary = Color(0xFF424242),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFE8E8E8),
        onSecondaryContainer = Color(0xFF1A1A1A),
        tertiary = Color(0xFF616161),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFEEEEEE),
        onTertiaryContainer = Color(0xFF1A1A1A),
        background = Color(0xFFF4F4F4),
        onBackground = Color(0xFF111111),
        surface = Color(0xFFF4F4F4),
        onSurface = Color(0xFF111111),
        surfaceVariant = Color(0xFFE5E5E5),
        onSurfaceVariant = Color(0xFF5F5F5F),
        surfaceDim = Color(0xFFE0E0E0),
        surfaceBright = Color(0xFFFFFFFF),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF8F8F8),
        surfaceContainer = Color(0xFFF2F2F2),
        surfaceContainerHigh = Color(0xFFECECEC),
        surfaceContainerHighest = Color(0xFFE3E3E3),
        outline = Color(0xFFC8C8C8),
        outlineVariant = Color(0xFFDFDFDF),
    )

private fun ColorScheme.asPitchBlack(): ColorScheme =
    copy(
        background = Color.Black,
        surface = Color.Black,
        surfaceContainer = Color.Black,
        surfaceContainerLowest = Color.Black,
        surfaceContainerLow = Color.Black,
    )

@Composable
fun BtlLinkTheme(
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()

    var themeMode by remember(context) { mutableStateOf(UrlShortener.getThemeMode(context)) }
    var monochrome by remember(context) { mutableStateOf(UrlShortener.isMonochromeEnabled(context)) }
    var dynamicColor by remember(context) { mutableStateOf(UrlShortener.isDynamicColorEnabled(context)) }
    var pitchBlack by remember(context) { mutableStateOf(UrlShortener.isPitchBlackEnabled(context)) }

    DisposableEffect(context) {
        val listener = UrlShortener.registerHistoryListener(context) {
            themeMode = UrlShortener.getThemeMode(context)
            monochrome = UrlShortener.isMonochromeEnabled(context)
            dynamicColor = UrlShortener.isDynamicColorEnabled(context)
            pitchBlack = UrlShortener.isPitchBlackEnabled(context)
        }
        onDispose {
            UrlShortener.unregisterHistoryListener(context, listener)
        }
    }

    val darkTheme = when (themeMode) {
        UrlShortener.ThemeMode.SYSTEM -> systemDark
        UrlShortener.ThemeMode.LIGHT -> false
        UrlShortener.ThemeMode.DARK -> true
    }

    val baseScheme =
        when {
            monochrome -> if (darkTheme) MonochromeDarkColorScheme else MonochromeLightColorScheme
            dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }
            darkTheme -> DarkColorScheme
            else -> LightColorScheme
        }

    val colorScheme = if (darkTheme && pitchBlack) baseScheme.asPitchBlack() else baseScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = Shapes,
        content = content,
    )
}
