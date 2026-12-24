package com.example.data

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.example.R

enum class CardLayoutVariant {
    IMAGE_BACKDROP,
    CARBON_WEAVE,
    SIGNATURE_PILL,
    METAL_BRUSHED,
    EDITORIAL_SPLIT,
    GLASS_STACK,
    SUNSET_BAND,
    LEDGER_RULE,
    BRUTALIST_GRID,
    AURORA_WAVE,
    TERMINAL_WINDOW,
    KEYNOTE_STRIPE,
    ARCTIC_WATERMARK,
    ROYAL_FOIL
}

enum class ProjectFrameStyle {
    TECH_CYBER,      // Tech, AI, SaaS, Software, Data, Robotics
    CLIMATE_NATURE,  // Climate, Agri, Bio, CleanTech, Safari, Energy
    FINTECH_GOLD,    // FinTech, Crypto, Payments, Banking, Insurance
    HEALTH_PULSE,    // Health, MedTech, Wellness, Biotech
    MINIMAL_LUXE     // Consumer, Design, Default
}

data class CardDesignSpec(
    val id: String,
    val name: String,
    val styleTag: String,
    val layout: CardLayoutVariant,
    val isDark: Boolean,
    val useMono: Boolean,
    val bgStart: Color,
    val bgEnd: Color,
    val bgAccent: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val accentColor: Color,
    val badgeBg: Color,
    val badgeText: Color,
    val borderColor: Color,
    val qrDark: Int,
    val qrLight: Int,
    @param:DrawableRes val bgDrawableRes: Int? = null
)

object CardDesignCatalog {
    val allDesigns: List<CardDesignSpec> = listOf(
        // === NEW V2 SIGNATURE LUXURY PACK ===
        CardDesignSpec(
            id = "safari_wildlife",
            name = "Safari Wildlife",
            styleTag = "Golden Savanna",
            layout = CardLayoutVariant.IMAGE_BACKDROP,
            isDark = true,
            useMono = false,
            bgStart = Color(0xFF1F1208),
            bgEnd = Color(0xFF6B3410),
            bgAccent = Color(0xFFF4A24B),
            primaryText = Color(0xFFFFF7EB),
            secondaryText = Color(0xFFEAC8A0),
            accentColor = Color(0xFFF6B75E),
            badgeBg = Color(0x441B0D04),
            badgeText = Color(0xFFFFE4BE),
            borderColor = Color(0x99F4A24B),
            qrDark = 0xFF2B1406.toInt(),
            qrLight = 0xFFFFF7EB.toInt(),
            bgDrawableRes = R.drawable.img_card_safari
        ),
        CardDesignSpec(
            id = "frosted_glass",
            name = "Liquid Glass",
            styleTag = "Refractive Frosted",
            layout = CardLayoutVariant.IMAGE_BACKDROP,
            isDark = true,
            useMono = false,
            bgStart = Color(0xFF0A142D),
            bgEnd = Color(0xFF112C5E),
            bgAccent = Color(0xFF5AE4FF),
            primaryText = Color(0xFFFFFFFF),
            secondaryText = Color(0xFFCDE7FF),
            accentColor = Color(0xFF6BE8FF),
            badgeBg = Color(0x38FFFFFF),
            badgeText = Color(0xFFEAFBFF),
            borderColor = Color(0x88B8ECFF),
            qrDark = 0xFF0A1838.toInt(),
            qrLight = 0xFFFFFFFF.toInt(),
            bgDrawableRes = R.drawable.img_card_glass
        ),
        CardDesignSpec(
            id = "botanical_velvet",
            name = "Botanical Velvet",
            styleTag = "Emerald & Gold",
            layout = CardLayoutVariant.IMAGE_BACKDROP,
            isDark = true,
            useMono = false,
            bgStart = Color(0xFF06271C),
            bgEnd = Color(0xFF0B3F2D),
            bgAccent = Color(0xFFD8BC7B),
            primaryText = Color(0xFFF8F5EC),
            secondaryText = Color(0xFFBFDACB),
            accentColor = Color(0xFFE5CA8C),
            badgeBg = Color(0x33D8BC7B),
            badgeText = Color(0xFFF3E2B5),
            borderColor = Color(0x88D8BC7B),
            qrDark = 0xFF06271C.toInt(),
            qrLight = 0xFFF8F5EC.toInt(),
            bgDrawableRes = R.drawable.img_card_botanical
        ),
        CardDesignSpec(
            id = "obsidian_gold",
            name = "Obsidian Gold",
            styleTag = "Kintsugi Slate",
            layout = CardLayoutVariant.IMAGE_BACKDROP,
            isDark = true,
            useMono = false,
            bgStart = Color(0xFF121316),
            bgEnd = Color(0xFF202227),
            bgAccent = Color(0xFFE5BD64),
            primaryText = Color(0xFFFFFBF2),
            secondaryText = Color(0xFFC8C5BC),
            accentColor = Color(0xFFF0CB75),
            badgeBg = Color(0x30E5BD64),
            badgeText = Color(0xFFF8DDA0),
            borderColor = Color(0xAAE5BD64),
            qrDark = 0xFF121316.toInt(),
            qrLight = 0xFFFFFBF2.toInt(),
            bgDrawableRes = R.drawable.img_card_obsidian_gold
        ),
        CardDesignSpec(
            id = "marble_editorial",
            name = "Marble Editorial",
            styleTag = "Calacatta Pearl",
            layout = CardLayoutVariant.IMAGE_BACKDROP,
            isDark = false,
            useMono = false,
            bgStart = Color(0xFFF7F5F2),
            bgEnd = Color(0xFFEDE8E1),
            bgAccent = Color(0xFFB58970),
            primaryText = Color(0xFF1B1917),
            secondaryText = Color(0xFF5A534C),
            accentColor = Color(0xFF9E6E54),
            badgeBg = Color(0x209E6E54),
            badgeText = Color(0xFF6B4634),
            borderColor = Color(0xFFD5C8BD),
            qrDark = 0xFF1B1917.toInt(),
            qrLight = 0xFFFAF8F5.toInt(),
            bgDrawableRes = R.drawable.img_card_marble
        ),
        CardDesignSpec(
            id = "carbon_fiber",
            name = "Carbon Fiber",
            styleTag = "Woven Twill",
            layout = CardLayoutVariant.CARBON_WEAVE,
            isDark = true,
            useMono = true,
            bgStart = Color(0xFF0E1014),
            bgEnd = Color(0xFF1E222A),
            bgAccent = Color(0xFF42F5C5),
            primaryText = Color(0xFFF4F6F9),
            secondaryText = Color(0xFFA0A9B8),
            accentColor = Color(0xFF42F5C5),
            badgeBg = Color(0x2642F5C5),
            badgeText = Color(0xFF6FFAD4),
            borderColor = Color(0x6642F5C5),
            qrDark = 0xFF0E1014.toInt(),
            qrLight = 0xFFF4F6F9.toInt()
        ),
        // === REFRESHED CLASSIC COLLECTION ===
        CardDesignSpec(
            id = "zest_signature",
            name = "Zest Signature",
            styleTag = "Playful Violet",
            layout = CardLayoutVariant.SIGNATURE_PILL,
            isDark = true,
            useMono = false,
            bgStart = Color(0xFF5D2AE0),
            bgEnd = Color(0xFF2B136B),
            bgAccent = Color(0xFFFF7A3D),
            primaryText = Color(0xFFFFFFFF),
            secondaryText = Color(0xFFE3DAFF),
            accentColor = Color(0xFFFEDB41),
            badgeBg = Color(0x33FFFFFF),
            badgeText = Color(0xFFFFFFFF),
            borderColor = Color(0x44FFFFFF),
            qrDark = 0xFF2B136B.toInt(),
            qrLight = 0xFFFFFFFF.toInt()
        ),
        CardDesignSpec(
            id = "obsidian_metal",
            name = "Obsidian Metal",
            styleTag = "Brushed Titanium",
            layout = CardLayoutVariant.METAL_BRUSHED,
            isDark = true,
            useMono = false,
            bgStart = Color(0xFF15161A),
            bgEnd = Color(0xFF2B2E36),
            bgAccent = Color(0xFF9EA5B5),
            primaryText = Color(0xFFF4F5F7),
            secondaryText = Color(0xFFA9B0BE),
            accentColor = Color(0xFFD8DEE9),
            badgeBg = Color(0xFF23262E),
            badgeText = Color(0xFFD8DEE9),
            borderColor = Color(0x669EA5B5),
            qrDark = 0xFF15161A.toInt(),
            qrLight = 0xFFF4F5F7.toInt()
        ),
        CardDesignSpec(
            id = "alabaster_editorial",
            name = "Alabaster Editorial",
            styleTag = "Press Paper",
            layout = CardLayoutVariant.EDITORIAL_SPLIT,
            isDark = false,
            useMono = false,
            bgStart = Color(0xFFFAF6EE),
            bgEnd = Color(0xFFF1E9DA),
            bgAccent = Color(0xFF8B3A2B),
            primaryText = Color(0xFF1D1A16),
            secondaryText = Color(0xFF5D544A),
            accentColor = Color(0xFF8B3A2B),
            badgeBg = Color(0x188B3A2B),
            badgeText = Color(0xFF8B3A2B),
            borderColor = Color(0xFFD4C7B2),
            qrDark = 0xFF1D1A16.toInt(),
            qrLight = 0xFFFAF6EE.toInt()
        ),
        CardDesignSpec(
            id = "cobalt_glass",
            name = "Cobalt Glass",
            styleTag = "Frosted Depth",
            layout = CardLayoutVariant.GLASS_STACK,
            isDark = true,
            useMono = false,
            bgStart = Color(0xFF0B46E5),
            bgEnd = Color(0xFF082064),
            bgAccent = Color(0xFF3FD5FF),
            primaryText = Color(0xFFFFFFFF),
            secondaryText = Color(0xFFCDE6FF),
            accentColor = Color(0xFF59E1FF),
            badgeBg = Color(0x2EFFFFFF),
            badgeText = Color(0xFFEAF7FF),
            borderColor = Color(0x55FFFFFF),
            qrDark = 0xFF082064.toInt(),
            qrLight = 0xFFFFFFFF.toInt()
        ),
        CardDesignSpec(
            id = "sunset_founder",
            name = "Sunset Founder",
            styleTag = "Warm Horizon",
            layout = CardLayoutVariant.SUNSET_BAND,
            isDark = true,
            useMono = false,
            bgStart = Color(0xFFFF5E3A),
            bgEnd = Color(0xFF9C1954),
            bgAccent = Color(0xFFFFC857),
            primaryText = Color(0xFFFFFFFF),
            secondaryText = Color(0xFFFFE6DC),
            accentColor = Color(0xFFFFD166),
            badgeBg = Color(0x331D0814),
            badgeText = Color(0xFFFFF3E6),
            borderColor = Color(0x55FFD166),
            qrDark = 0xFF6B103A.toInt(),
            qrLight = 0xFFFFFFFF.toInt()
        ),
        CardDesignSpec(
            id = "emerald_ledger",
            name = "Emerald Ledger",
            styleTag = "Private Banking",
            layout = CardLayoutVariant.LEDGER_RULE,
            isDark = true,
            useMono = false,
            bgStart = Color(0xFF063B2C),
            bgEnd = Color(0xFF042219),
            bgAccent = Color(0xFFD9B467),
            primaryText = Color(0xFFF6F2E8),
            secondaryText = Color(0xFFB5CEC4),
            accentColor = Color(0xFFD9B467),
            badgeBg = Color(0x26D9B467),
            badgeText = Color(0xFFE8C984),
            borderColor = Color(0x88D9B467),
            qrDark = 0xFF042219.toInt(),
            qrLight = 0xFFF6F2E8.toInt()
        ),
        CardDesignSpec(
            id = "brutalist_mono",
            name = "Brutalist Mono",
            styleTag = "Raw Poster",
            layout = CardLayoutVariant.BRUTALIST_GRID,
            isDark = false,
            useMono = true,
            bgStart = Color(0xFFF5FF3D),
            bgEnd = Color(0xFFEBF52C),
            bgAccent = Color(0xFF101010),
            primaryText = Color(0xFF101010),
            secondaryText = Color(0xFF2E2E2E),
            accentColor = Color(0xFF101010),
            badgeBg = Color(0xFF101010),
            badgeText = Color(0xFFF5FF3D),
            borderColor = Color(0xFF101010),
            qrDark = 0xFF101010.toInt(),
            qrLight = 0xFFF5FF3D.toInt()
        ),
        CardDesignSpec(
            id = "aurora_mesh",
            name = "Aurora Mesh",
            styleTag = "Iridescent",
            layout = CardLayoutVariant.AURORA_WAVE,
            isDark = true,
            useMono = false,
            bgStart = Color(0xFF0E1338),
            bgEnd = Color(0xFF1C1042),
            bgAccent = Color(0xFF2DF5B4),
            primaryText = Color(0xFFFFFFFF),
            secondaryText = Color(0xFFD4DAFF),
            accentColor = Color(0xFF5CE1E6),
            badgeBg = Color(0x2D5CE1E6),
            badgeText = Color(0xFFE6FFFC),
            borderColor = Color(0x555CE1E6),
            qrDark = 0xFF0E1338.toInt(),
            qrLight = 0xFFFFFFFF.toInt()
        ),
        CardDesignSpec(
            id = "terminal_dev",
            name = "Terminal Dev",
            styleTag = "Builder CLI",
            layout = CardLayoutVariant.TERMINAL_WINDOW,
            isDark = true,
            useMono = true,
            bgStart = Color(0xFF0D1117),
            bgEnd = Color(0xFF161B22),
            bgAccent = Color(0xFF3FB950),
            primaryText = Color(0xFFE6EDF3),
            secondaryText = Color(0xFF8B949E),
            accentColor = Color(0xFF3FB950),
            badgeBg = Color(0x223FB950),
            badgeText = Color(0xFF56D364),
            borderColor = Color(0xFF30363D),
            qrDark = 0xFF0D1117.toInt(),
            qrLight = 0xFFE6EDF3.toInt()
        ),
        CardDesignSpec(
            id = "crimson_keynote",
            name = "Crimson Keynote",
            styleTag = "Stage Bold",
            layout = CardLayoutVariant.KEYNOTE_STRIPE,
            isDark = true,
            useMono = false,
            bgStart = Color(0xFFB31227),
            bgEnd = Color(0xFF5A0714),
            bgAccent = Color(0xFFFFFFFF),
            primaryText = Color(0xFFFFFFFF),
            secondaryText = Color(0xFFFFD9DF),
            accentColor = Color(0xFFFFFFFF),
            badgeBg = Color(0x2EFFFFFF),
            badgeText = Color(0xFFFFFFFF),
            borderColor = Color(0x66FFFFFF),
            qrDark = 0xFF5A0714.toInt(),
            qrLight = 0xFFFFFFFF.toInt()
        ),
        CardDesignSpec(
            id = "arctic_minimal",
            name = "Arctic Minimal",
            styleTag = "Swiss Air",
            layout = CardLayoutVariant.ARCTIC_WATERMARK,
            isDark = false,
            useMono = false,
            bgStart = Color(0xFFFFFFFF),
            bgEnd = Color(0xFFEDF2F7),
            bgAccent = Color(0xFF2B6CB0),
            primaryText = Color(0xFF0F172A),
            secondaryText = Color(0xFF475569),
            accentColor = Color(0xFF2563EB),
            badgeBg = Color(0x162563EB),
            badgeText = Color(0xFF1D4ED8),
            borderColor = Color(0xFFCBD5E1),
            qrDark = 0xFF0F172A.toInt(),
            qrLight = 0xFFFFFFFF.toInt()
        ),
        CardDesignSpec(
            id = "royal_foil",
            name = "Royal Foil",
            styleTag = "Velvet & Gold",
            layout = CardLayoutVariant.ROYAL_FOIL,
            isDark = true,
            useMono = false,
            bgStart = Color(0xFF1D1040),
            bgEnd = Color(0xFF0D0721),
            bgAccent = Color(0xFFE7C46D),
            primaryText = Color(0xFFFFF8E7),
            secondaryText = Color(0xFFCBBEE6),
            accentColor = Color(0xFFE7C46D),
            badgeBg = Color(0x28E7C46D),
            badgeText = Color(0xFFF3D78D),
            borderColor = Color(0xAAE7C46D),
            qrDark = 0xFF1D1040.toInt(),
            qrLight = 0xFFFFF8E7.toInt()
        )
    )

    private val byId = allDesigns.associateBy { it.id }

    fun find(id: String): CardDesignSpec = byId[id] ?: allDesigns.first()

    /**
     * Picks a cohesive decorative frame style for the avatar / logo border on both cards,
     * derived automatically from the user's top/active project's industry focus.
     */
    fun resolveProjectFrameStyle(industryFocus: String, projectName: String = ""): ProjectFrameStyle {
        val haystack = "$industryFocus $projectName".lowercase()
        return when {
            listOf("ai", "tech", "saas", "software", "cloud", "cyber", "robot", "dev", "data", "ml", "app")
                .any { it in haystack } -> ProjectFrameStyle.TECH_CYBER
            listOf("climate", "agri", "eco", "solar", "energy", "green", "safari", "wildlife", "nature", "sustain", "farm")
                .any { it in haystack } -> ProjectFrameStyle.CLIMATE_NATURE
            listOf("fin", "bank", "pay", "insur", "wealth", "capital", "invest", "treasury", "credit")
                .any { it in haystack } -> ProjectFrameStyle.FINTECH_GOLD
            listOf("health", "med", "bio", "clinic", "pharma", "wellness", "care", "genom")
                .any { it in haystack } -> ProjectFrameStyle.HEALTH_PULSE
            else -> ProjectFrameStyle.MINIMAL_LUXE
        }
    }
}

fun safeCardDesignId(raw: String): String =
    CardDesignCatalog.allDesigns.firstOrNull { it.id == raw }?.id ?: "safari_wildlife"
