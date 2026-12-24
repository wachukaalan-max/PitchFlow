package com.example.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

/**
 * Reactive palette state backing both MaterialTheme ColorScheme and Zest semantic color tokens
 * so every screen switches smoothly between light and dark Zest palettes.
 */
object ZestThemeState {
    var isDark by mutableStateOf(false)
}

// --- Static Light Tokens ---
val ZestLightPrimary = Color(0xFF853EFE)
val ZestLightPrimarySoft = Color(0xFFE9E4FF)
val ZestLightOnPrimarySoft = Color(0xFF221D35)
val ZestLightSecondary = Color(0xFFF49900)
val ZestLightSecondarySoft = Color(0xFFFFF1D6)
val ZestLightTertiary = Color(0xFF00A3DD)
val ZestLightTertiarySoft = Color(0xFFDDF5FC)
val ZestLightBackground = Color(0xFFF6F5FF)
val ZestLightSurface = Color(0xFFFEFEFF)
val ZestLightSurface2 = Color(0xFFEEEBFF)
val ZestLightInk = Color(0xFF221D35)
val ZestLightInk2 = Color(0xFF5F5B6E)
val ZestLightLine = Color(0xFFDDDAEB)
val ZestLightInverse = Color(0xFF2F2054)
val ZestLightSuccess = Color(0xFF217B44)
val ZestLightSuccessSoft = Color(0xFFE2F5EA)
val ZestLightWarning = Color(0xFFAB6C00)
val ZestLightWarningSoft = Color(0xFFFFF3DC)
val ZestLightDanger = Color(0xFFBE423F)
val ZestLightDangerSoft = Color(0xFFFCE6E6)

// --- Static Dark Tokens ---
val ZestDarkPrimary = Color(0xFFA06DFF)
val ZestDarkPrimarySoft = Color(0xFF2E2052)
val ZestDarkOnPrimarySoft = Color(0xFFF2EEFF)
val ZestDarkSecondary = Color(0xFFFFB433)
val ZestDarkSecondarySoft = Color(0xFF3A2B12)
val ZestDarkTertiary = Color(0xFF38C6FF)
val ZestDarkTertiarySoft = Color(0xFF133345)
val ZestDarkBackground = Color(0xFF110E1B)
val ZestDarkSurface = Color(0xFF1A1629)
val ZestDarkSurface2 = Color(0xFF241F38)
val ZestDarkInk = Color(0xFFF3F1FF)
val ZestDarkInk2 = Color(0xFFB3ADC8)
val ZestDarkLine = Color(0xFF342E4C)
val ZestDarkInverse = Color(0xFF43317A)
val ZestDarkSuccess = Color(0xFF4ADE80)
val ZestDarkSuccessSoft = Color(0xFF133424)
val ZestDarkWarning = Color(0xFFFBBF24)
val ZestDarkWarningSoft = Color(0xFF3A2B12)
val ZestDarkDanger = Color(0xFFFF706D)
val ZestDarkDangerSoft = Color(0xFF3E1A1E)

// --- Dynamic Semantic Tokens (read by screens & components) ---
val ZestPrimary: Color get() = if (ZestThemeState.isDark) ZestDarkPrimary else ZestLightPrimary
val ZestOnPrimary: Color = Color(0xFFFFFFFF)
val ZestPrimarySoft: Color get() = if (ZestThemeState.isDark) ZestDarkPrimarySoft else ZestLightPrimarySoft
val ZestOnPrimarySoft: Color get() = if (ZestThemeState.isDark) ZestDarkOnPrimarySoft else ZestLightOnPrimarySoft

val ZestSecondary: Color get() = if (ZestThemeState.isDark) ZestDarkSecondary else ZestLightSecondary
val ZestOnSecondary: Color get() = if (ZestThemeState.isDark) Color(0xFF1E170A) else ZestLightInk
val ZestSecondarySoft: Color get() = if (ZestThemeState.isDark) ZestDarkSecondarySoft else ZestLightSecondarySoft

val ZestTertiary: Color get() = if (ZestThemeState.isDark) ZestDarkTertiary else ZestLightTertiary
val ZestOnTertiary: Color get() = if (ZestThemeState.isDark) Color(0xFF0A1D28) else Color(0xFFFFFFFF)
val ZestTertiarySoft: Color get() = if (ZestThemeState.isDark) ZestDarkTertiarySoft else ZestLightTertiarySoft

val ZestBackground: Color get() = if (ZestThemeState.isDark) ZestDarkBackground else ZestLightBackground
val ZestOnBackground: Color get() = if (ZestThemeState.isDark) ZestDarkInk else ZestLightInk

val ZestSurface: Color get() = if (ZestThemeState.isDark) ZestDarkSurface else ZestLightSurface
val ZestOnSurface: Color get() = if (ZestThemeState.isDark) ZestDarkInk else ZestLightInk

val ZestSurface2: Color get() = if (ZestThemeState.isDark) ZestDarkSurface2 else ZestLightSurface2
val ZestOnSurface2: Color get() = if (ZestThemeState.isDark) ZestDarkInk else ZestLightInk

val ZestInk: Color get() = if (ZestThemeState.isDark) ZestDarkInk else ZestLightInk
val ZestInk2: Color get() = if (ZestThemeState.isDark) ZestDarkInk2 else ZestLightInk2
val ZestLine: Color get() = if (ZestThemeState.isDark) ZestDarkLine else ZestLightLine

val ZestInverse: Color get() = if (ZestThemeState.isDark) ZestDarkInverse else ZestLightInverse
val ZestOnInverse: Color = Color(0xFFFFFFFF)

val ZestSuccess: Color get() = if (ZestThemeState.isDark) ZestDarkSuccess else ZestLightSuccess
val ZestSuccessSoft: Color get() = if (ZestThemeState.isDark) ZestDarkSuccessSoft else ZestLightSuccessSoft
val ZestWarning: Color get() = if (ZestThemeState.isDark) ZestDarkWarning else ZestLightWarning
val ZestWarningSoft: Color get() = if (ZestThemeState.isDark) ZestDarkWarningSoft else ZestLightWarningSoft
val ZestDanger: Color get() = if (ZestThemeState.isDark) ZestDarkDanger else ZestLightDanger
val ZestDangerSoft: Color get() = if (ZestThemeState.isDark) ZestDarkDangerSoft else ZestLightDangerSoft
