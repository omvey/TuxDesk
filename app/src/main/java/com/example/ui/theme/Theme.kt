package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val TuxDarkColorScheme = darkColorScheme(
    primary = TuxCyan,
    onPrimary = Color(0xFF001E2E),
    primaryContainer = TuxCyanContainer,
    onPrimaryContainer = TuxOnCyanContainer,
    secondary = TuxGreen,
    onSecondary = Color(0xFF00210B),
    secondaryContainer = TuxGreenContainer,
    onSecondaryContainer = Color(0xFFAFF5C0),
    tertiary = TuxAmber,
    onTertiary = Color(0xFF2B1300),
    tertiaryContainer = TuxAmberContainer,
    onTertiaryContainer = Color(0xFFFFD6B0),
    error = TuxRed,
    errorContainer = TuxRedContainer,
    onError = Color.White,
    onErrorContainer = Color(0xFFFFDAD6),
    background = TuxBgDark,
    onBackground = TuxTextPrimaryDark,
    surface = TuxSurfaceDark,
    onSurface = TuxTextPrimaryDark,
    surfaceVariant = TuxSurfaceElevatedDark,
    onSurfaceVariant = TuxTextSecondaryDark,
    outline = TuxBorderDark,
    outlineVariant = Color(0xFF1F2A3A),
    surfaceContainerLowest = Color(0xFF070A0E),
    surfaceContainerLow = TuxSurfaceDark,
    surfaceContainer = TuxSurfaceElevatedDark,
    surfaceContainerHigh = TuxSurfaceHighDark,
    surfaceContainerHighest = Color(0xFF2D3C50),
)

private val TuxLightColorScheme = lightColorScheme(
    primary = TuxCyanLight,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD0ECFF),
    onPrimaryContainer = Color(0xFF002A45),
    secondary = Color(0xFF1A7F37),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCCF2D6),
    onSecondaryContainer = Color(0xFF04260E),
    tertiary = Color(0xFFBC4C00),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFDFC7),
    onTertiaryContainer = Color(0xFF331400),
    error = Color(0xFFCF222E),
    errorContainer = Color(0xFFFFEBE9),
    onError = Color.White,
    onErrorContainer = Color(0xFF490202),
    background = TuxBgLight,
    onBackground = TuxTextPrimaryLight,
    surface = TuxSurfaceLight,
    onSurface = TuxTextPrimaryLight,
    surfaceVariant = TuxSurfaceElevatedLight,
    onSurfaceVariant = TuxTextSecondaryLight,
    outline = TuxBorderLight,
    outlineVariant = Color(0xFFDCE5F0),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF7F9FC),
    surfaceContainer = TuxSurfaceElevatedLight,
    surfaceContainerHigh = TuxSurfaceHighLight,
    surfaceContainerHighest = Color(0xFFCBD5E1),
)

private val TuxShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp),
)

@Composable
fun TuxDeskTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) TuxDarkColorScheme else TuxLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = TuxShapes,
        content = content
    )
}
