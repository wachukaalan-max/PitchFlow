package com.example.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

/**
 * Reactive palette state backing both MaterialTheme ColorScheme and Zest semantic color tokens
 * so every screen switches smoothly between airy light and rich dark Zest playful palettes.
 */
object ZestThemeState {
    var isDark by mutableStateOf(false)
}

// --- Static Light Tokens (Vibrant Violet · Sunny Mango · Sky Blue) ---
val ZestLightPrimary = Color(0xFF7C3AED)        // Vibrant violet
val ZestLightPrimarySoft = Color(0xFFEEE6FF)    // Soft lavender tint
val ZestLightOnPrimarySoft = Color(0xFF28124D)
val ZestLightSecondary = Color(0xFFFFA726)      // Sunny mango
val ZestLightSecondarySoft = Color(0xFFFFF0D4)  // Warm mango cream
val ZestLightTertiary = Color(0xFF0EA5E9)       // Crisp sky blue
val ZestLightTertiarySoft = Color(0xFFDDF3FE)   // Airy sky mist
val ZestLightBackground = Color(0xFFF7F5FF)     // Airy lavender-cloud canvas
val ZestLightSurface = Color(0xFFFFFFFF)
val ZestLightSurface2 = Color(0xFFF2EEFC)       // Soft lilac container
val ZestLightInk = Color(0xFF1F1635)
val ZestLightInk2 = Color(0xFF605975)
val ZestLightLine = Color(0xFFE4DEF5)
val ZestLightInverse = Color(0xFF2A1950)        // Deep playful plum
val ZestLightSuccess = Color(0xFF12805C)        // Fresh mint-emerald
val ZestLightSuccessSoft = Color(0xFFDEF7EC)
val ZestLightWarning = Color(0xFFB86300)        // Deep mango amber
val ZestLightWarningSoft = Color(0xFFFFF1D6)
val ZestLightDanger = Color(0xFFD63B4F)         // Crisp berry-coral
val ZestLightDangerSoft = Color(0xFFFDE6EA)

// --- Static Dark Tokens (Rich Velvet Plum · Glowing Violet · Mango · Sky) ---
val ZestDarkPrimary = Color(0xFFA77BFF)
val ZestDarkPrimarySoft = Color(0xFF2D1F54)
val ZestDarkOnPrimarySoft = Color(0xFFF4EEFF)
val ZestDarkSecondary = Color(0xFFFFBA49)
val ZestDarkSecondarySoft = Color(0xFF3A2910)
val ZestDarkTertiary = Color(0xFF38C4FF)
val ZestDarkTertiarySoft = Color(0xFF103147)
val ZestDarkBackground = Color(0xFF100C1C)
val ZestDarkSurface = Color(0xFF1A142B)
val ZestDarkSurface2 = Color(0xFF241D3A)
val ZestDarkInk = Color(0xFFF4F1FF)
val ZestDarkInk2 = Color(0xFFB7B0CC)
val ZestDarkLine = Color(0xFF352C52)
val ZestDarkInverse = Color(0xFF3B2873)
val ZestDarkSuccess = Color(0xFF4ADE9A)
val ZestDarkSuccessSoft = Color(0xFF113527)
val ZestDarkWarning = Color(0xFFFFC14D)
val ZestDarkWarningSoft = Color(0xFF3A2910)
val ZestDarkDanger = Color(0xFFFF7285)
val ZestDarkDangerSoft = Color(0xFF401A24)

// --- Dynamic Semantic Tokens (read by screens & components) ---
val ZestPrimary: Color get() = if (ZestThemeState.isDark) ZestDarkPrimary else ZestLightPrimary
val ZestOnPrimary: Color = Color(0xFFFFFFFF)
val ZestPrimarySoft: Color get() = if (ZestThemeState.isDark) ZestDarkPrimarySoft else ZestLightPrimarySoft
val ZestOnPrimarySoft: Color get() = if (ZestThemeState.isDark) ZestDarkOnPrimarySoft else ZestLightOnPrimarySoft

val ZestSecondary: Color get() = if (ZestThemeState.isDark) ZestDarkSecondary else ZestLightSecondary
val ZestOnSecondary: Color get() = if (ZestThemeState.isDark) Color(0xFF1F1608) else ZestLightInk
val ZestSecondarySoft: Color get() = if (ZestThemeState.isDark) ZestDarkSecondarySoft else ZestLightSecondarySoft

val ZestTertiary: Color get() = if (ZestThemeState.isDark) ZestDarkTertiary else ZestLightTertiary
val ZestOnTertiary: Color get() = if (ZestThemeState.isDark) Color(0xFF071B29) else Color(0xFFFFFFFF)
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
