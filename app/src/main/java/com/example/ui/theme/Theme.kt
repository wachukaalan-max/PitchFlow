package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ZestLightColorScheme = lightColorScheme(
    primary = ZestLightPrimary,
    onPrimary = ZestOnPrimary,
    primaryContainer = ZestLightPrimarySoft,
    onPrimaryContainer = ZestLightOnPrimarySoft,
    secondary = ZestLightSecondary,
    onSecondary = ZestLightInk,
    secondaryContainer = ZestLightSecondarySoft,
    onSecondaryContainer = ZestLightInk,
    tertiary = ZestLightTertiary,
    onTertiary = ZestOnPrimary,
    tertiaryContainer = ZestLightTertiarySoft,
    onTertiaryContainer = ZestLightInk,
    background = ZestLightBackground,
    onBackground = ZestLightInk,
    surface = ZestLightSurface,
    onSurface = ZestLightInk,
    surfaceVariant = ZestLightSurface2,
    onSurfaceVariant = ZestLightInk2,
    outline = ZestLightLine,
    outlineVariant = ZestLightLine,
    inverseSurface = ZestLightInverse,
    inverseOnSurface = ZestOnInverse,
    error = ZestLightDanger,
    onError = ZestOnPrimary,
    errorContainer = ZestLightDangerSoft,
    onErrorContainer = ZestLightDanger
)

private val ZestDarkColorScheme = darkColorScheme(
    primary = ZestDarkPrimary,
    onPrimary = ZestOnPrimary,
    primaryContainer = ZestDarkPrimarySoft,
    onPrimaryContainer = ZestDarkOnPrimarySoft,
    secondary = ZestDarkSecondary,
    onSecondary = ZestDarkBackground,
    secondaryContainer = ZestDarkSecondarySoft,
    onSecondaryContainer = ZestDarkInk,
    tertiary = ZestDarkTertiary,
    onTertiary = ZestDarkBackground,
    tertiaryContainer = ZestDarkTertiarySoft,
    onTertiaryContainer = ZestDarkInk,
    background = ZestDarkBackground,
    onBackground = ZestDarkInk,
    surface = ZestDarkSurface,
    onSurface = ZestDarkInk,
    surfaceVariant = ZestDarkSurface2,
    onSurfaceVariant = ZestDarkInk2,
    outline = ZestDarkLine,
    outlineVariant = ZestDarkLine,
    inverseSurface = ZestDarkInverse,
    inverseOnSurface = ZestOnInverse,
    error = ZestDarkDanger,
    onError = ZestDarkBackground,
    errorContainer = ZestDarkDangerSoft,
    onErrorContainer = ZestDarkDanger
)

val ZestShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun resolveDarkTheme(themeMode: String): Boolean {
    val systemDark = isSystemInDarkTheme()
    return when (themeMode.uppercase()) {
        "DARK" -> true
        "LIGHT" -> false
        else -> systemDark
    }
}

@Composable
fun PitchFlowTheme(
    themeMode: String = "SYSTEM",
    content: @Composable () -> Unit
) {
    val dark = resolveDarkTheme(themeMode)
    ZestThemeState.isDark = dark

    MaterialTheme(
        colorScheme = if (dark) ZestDarkColorScheme else ZestLightColorScheme,
        typography = PitchFlowTypography,
        shapes = ZestShapes,
        content = content
    )
}
