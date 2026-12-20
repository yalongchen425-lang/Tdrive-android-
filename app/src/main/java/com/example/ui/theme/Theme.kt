package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Material 3 Expressive Palettes (Android & Web)
private val ExpressiveLightColorScheme = lightColorScheme(
    primary = SkyPrimary,
    onPrimary = Color.White,
    primaryContainer = SkyContainer,
    onPrimaryContainer = OnSkyContainer,
    secondary = Color(0xFF4F46E5),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0E7FF),
    onSecondaryContainer = Color(0xFF1E1B4B),
    tertiary = SuccessGreen,
    onTertiary = Color.White,
    tertiaryContainer = SuccessContainer,
    onTertiaryContainer = Color(0xFF065F46),
    error = DangerRed,
    onError = Color.White,
    errorContainer = DangerContainer,
    onErrorContainer = Color(0xFF991B1B),
    background = Color(0xFFF3F7FE),
    onBackground = LightInk,
    surface = Color.White,
    onSurface = LightInk,
    surfaceVariant = Color(0xFFE8EFFA),
    onSurfaceVariant = LightInkMuted,
    outline = Color(0xFFD5E1F2),
    outlineVariant = Color(0xFFEDF2FA)
)

private val ExpressiveDarkColorScheme = darkColorScheme(
    primary = SkyPrimaryBright,
    onPrimary = Color(0xFF082F49),
    primaryContainer = DarkSkyContainer,
    onPrimaryContainer = DarkOnSkyContainer,
    secondary = Color(0xFFA5B4FC),
    onSecondary = Color(0xFF1E1B4B),
    secondaryContainer = Color(0xFF312E81),
    onSecondaryContainer = Color(0xFFE0E7FF),
    tertiary = Color(0xFF34D399),
    onTertiary = Color(0xFF022C22),
    tertiaryContainer = DarkSuccessContainer,
    onTertiaryContainer = Color(0xFFA7F3D0),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = DarkDangerContainer,
    onErrorContainer = Color(0xFFFECACA),
    background = DarkCanvas,
    onBackground = DarkInk,
    surface = DarkSurface,
    onSurface = DarkInk,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkInkMuted,
    outline = DarkOutline,
    outlineVariant = Color(0xFF1E293B)
)

// WinUI 3 Fluent Palettes (Windows Desktop)
private val WinUiLightColorScheme = lightColorScheme(
    primary = Color(0xFF0067C0), // Windows 11 Accent Blue
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCEBFF),
    onPrimaryContainer = Color(0xFF00386B),
    secondary = Color(0xFF0F6CBD),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEBEBEB),
    onSecondaryContainer = Color(0xFF1B1B1B),
    tertiary = Color(0xFF0F7B0F),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFDFF6DD),
    onTertiaryContainer = Color(0xFF0F7B0F),
    error = Color(0xFFC42B1C),
    onError = Color.White,
    errorContainer = Color(0xFFFDE7E9),
    onErrorContainer = Color(0xFF750B1C),
    background = Color(0xFFF3F3F3), // Windows 11 Mica Base
    onBackground = Color(0xFF1B1B1B),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1B1B1B),
    surfaceVariant = Color(0xFFF9F9F9),
    onSurfaceVariant = Color(0xFF5D5D5D),
    outline = Color(0xFFE0E0E0), // Crisp 1dp WinUI Hairline
    outlineVariant = Color(0xFFEDEDED)
)

private val WinUiDarkColorScheme = darkColorScheme(
    primary = Color(0xFF60CDFF), // Windows 11 Dark Accent
    onPrimary = Color(0xFF002B4D),
    primaryContainer = Color(0xFF1F4B75),
    onPrimaryContainer = Color(0xFFD6EEFF),
    secondary = Color(0xFF4CC2FF),
    onSecondary = Color(0xFF00243A),
    secondaryContainer = Color(0xFF333333),
    onSecondaryContainer = Color(0xFFFFFFFF),
    tertiary = Color(0xFF6CCB5F),
    onTertiary = Color(0xFF0E2A0B),
    tertiaryContainer = Color(0xFF21421E),
    onTertiaryContainer = Color(0xFFC8F5C2),
    error = Color(0xFFFF99A4),
    onError = Color(0xFF4F0E15),
    errorContainer = Color(0xFF442726),
    onErrorContainer = Color(0xFFFFCBD1),
    background = Color(0xFF202020), // Windows 11 Dark Mica Base
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF2B2B2B),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF323232),
    onSurfaceVariant = Color(0xFFC5C5C5),
    outline = Color(0xFF3D3D3D),
    outlineVariant = Color(0xFF353535)
)

val ExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(30.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

val WinUiShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(10.dp),
    extraLarge = RoundedCornerShape(12.dp)
)

data class DesignTokens(
    val isWinUi3: Boolean = false,
    val cardCorner: Dp = 24.dp,
    val buttonCorner: Dp = 18.dp,
    val chipCorner: Dp = 50.dp,
    val badgeName: String = "Material 3 Expressive"
)

val LocalDesignTokens = staticCompositionLocalOf { DesignTokens() }

@Composable
fun TeleDriveTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    isWinUi3: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        isWinUi3 && darkTheme -> WinUiDarkColorScheme
        isWinUi3 && !darkTheme -> WinUiLightColorScheme
        darkTheme -> ExpressiveDarkColorScheme
        else -> ExpressiveLightColorScheme
    }

    val shapes = if (isWinUi3) WinUiShapes else ExpressiveShapes
    val tokens = if (isWinUi3) {
        DesignTokens(
            isWinUi3 = true,
            cardCorner = 8.dp,
            buttonCorner = 6.dp,
            chipCorner = 6.dp,
            badgeName = "WinUI 3 Fluent"
        )
    } else {
        DesignTokens(
            isWinUi3 = false,
            cardCorner = 26.dp,
            buttonCorner = 18.dp,
            chipCorner = 24.dp,
            badgeName = "Material 3 Expressive"
        )
    }

    CompositionLocalProvider(LocalDesignTokens provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = shapes,
            content = content
        )
    }
}
