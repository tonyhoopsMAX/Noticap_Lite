package com.example.ui.theme

import androidx.compose.ui.graphics.Color

enum class AppThemePalette(
    val label: String,
    val subtitle: String,
    val lightPreviewBg: Color,
    val lightPreviewPrimary: Color,
    val lightPreviewAccent: Color,
    val darkPreviewBg: Color,
    val darkPreviewPrimary: Color,
    val darkPreviewAccent: Color,
) {
    OBSIDIAN(
        label = "Obsidian",
        subtitle = "Crisp teal & calm slate",
        lightPreviewBg = Color(0xFFF3F9FB),
        lightPreviewPrimary = Color(0xFF0E7490),
        lightPreviewAccent = Color(0xFF0D9468),
        darkPreviewBg = Color(0xFF091418),
        darkPreviewPrimary = Color(0xFF3AD1E0),
        darkPreviewAccent = Color(0xFF34E0A1),
    ),
    FOREST(
        label = "Forest",
        subtitle = "Soft sage & pine tones",
        lightPreviewBg = Color(0xFFF2F8F4),
        lightPreviewPrimary = Color(0xFF1B7A54),
        lightPreviewAccent = Color(0xFF2EA36F),
        darkPreviewBg = Color(0xFF0B1510),
        darkPreviewPrimary = Color(0xFF6BD6A0),
        darkPreviewAccent = Color(0xFF4CD99B),
    ),
    AMBER(
        label = "Amber",
        subtitle = "Warm copper & parchment",
        lightPreviewBg = Color(0xFFFAF6F0),
        lightPreviewPrimary = Color(0xFFB45309),
        lightPreviewAccent = Color(0xFF3F7D58),
        darkPreviewBg = Color(0xFF15100B),
        darkPreviewPrimary = Color(0xFFFFB75E),
        darkPreviewAccent = Color(0xFF73C68F),
    ),
}

enum class ThemeMode(val label: String, val subtitle: String) {
    SYSTEM("System", "Match Android appearance"),
    LIGHT("Light", "Bright clean surfaces"),
    DARK("Dark", "Low-glare dark surfaces"),
}

data class SemanticColors(
    val allowed: Color,
    val allowedContainer: Color,
    val onAllowedContainer: Color,
    val held: Color,
    val heldContainer: Color,
    val onHeldContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val exception: Color,
    val exceptionContainer: Color,
    val onExceptionContainer: Color,
)

// ============================================================================
// Palette 1: OBSIDIAN (Teal + Slate)
// ============================================================================
val ObsidianDarkBackground = Color(0xFF091418)
val ObsidianDarkSurfaceLowest = Color(0xFF060E11)
val ObsidianDarkSurfaceLow = Color(0xFF0E1D23)
val ObsidianDarkSurface = Color(0xFF13252C)
val ObsidianDarkSurfaceHigh = Color(0xFF1A313A)
val ObsidianDarkSurfaceHighest = Color(0xFF23404B)
val ObsidianDarkOutline = Color(0xFF3D5E6B)
val ObsidianDarkOutlineVariant = Color(0xFF233B44)
val ObsidianDarkOnSurface = Color(0xFFEDF6F8)
val ObsidianDarkOnSurfaceVariant = Color(0xFF9DB6BF)

val ObsidianDarkPrimary = Color(0xFF3AD1E0)
val ObsidianDarkOnPrimary = Color(0xFF003238)
val ObsidianDarkPrimaryContainer = Color(0xFF0C4852)
val ObsidianDarkOnPrimaryContainer = Color(0xFFCFF7FB)

val ObsidianDarkAllowed = Color(0xFF34E0A1)
val ObsidianDarkOnAllowed = Color(0xFF003221)
val ObsidianDarkAllowedContainer = Color(0xFF0B3D2C)
val ObsidianDarkOnAllowedContainer = Color(0xFFBBFCE3)

val ObsidianDarkHeld = Color(0xFFFF7A8A)
val ObsidianDarkOnHeld = Color(0xFF4C0012)
val ObsidianDarkHeldContainer = Color(0xFF4A1822)
val ObsidianDarkOnHeldContainer = Color(0xFFFFDAE0)

val ObsidianDarkWarning = Color(0xFFFFC857)
val ObsidianDarkWarningContainer = Color(0xFF433005)
val ObsidianDarkOnWarningContainer = Color(0xFFFFECC0)

val ObsidianDarkException = Color(0xFF60C5FF)
val ObsidianDarkOnException = Color(0xFF002E46)
val ObsidianDarkExceptionContainer = Color(0xFF0E3B54)
val ObsidianDarkOnExceptionContainer = Color(0xFFD2F0FF)

val ObsidianLightBackground = Color(0xFFF3F9FB)
val ObsidianLightSurfaceLowest = Color(0xFFFFFFFF)
val ObsidianLightSurfaceLow = Color(0xFFFFFFFF)
val ObsidianLightSurface = Color(0xFFEAF3F6)
val ObsidianLightSurfaceHigh = Color(0xFFDFECEF)
val ObsidianLightSurfaceHighest = Color(0xFFD1E3E8)
val ObsidianLightOutline = Color(0xFF6E8B94)
val ObsidianLightOutlineVariant = Color(0xFFCADCE1)
val ObsidianLightOnSurface = Color(0xFF0D1E24)
val ObsidianLightOnSurfaceVariant = Color(0xFF476069)

val ObsidianLightPrimary = Color(0xFF0E7490)
val ObsidianLightOnPrimary = Color(0xFFFFFFFF)
val ObsidianLightPrimaryContainer = Color(0xFFCFEEF5)
val ObsidianLightOnPrimaryContainer = Color(0xFF003240)

val ObsidianLightAllowed = Color(0xFF0D9468)
val ObsidianLightOnAllowed = Color(0xFFFFFFFF)
val ObsidianLightAllowedContainer = Color(0xFFD1F5E8)
val ObsidianLightOnAllowedContainer = Color(0xFF003120)

val ObsidianLightHeld = Color(0xFFD93F5C)
val ObsidianLightOnHeld = Color(0xFFFFFFFF)
val ObsidianLightHeldContainer = Color(0xFFFFDFE6)
val ObsidianLightOnHeldContainer = Color(0xFF4A0013)

val ObsidianLightWarning = Color(0xFFC27803)
val ObsidianLightWarningContainer = Color(0xFFFFF0C7)
val ObsidianLightOnWarningContainer = Color(0xFF3E2400)

val ObsidianLightException = Color(0xFF0284C7)
val ObsidianLightOnException = Color(0xFFFFFFFF)
val ObsidianLightExceptionContainer = Color(0xFFD6F0FF)
val ObsidianLightOnExceptionContainer = Color(0xFF002D45)

// ============================================================================
// Palette 2: FOREST (Sage + Pine)
// ============================================================================
val ForestDarkBackground = Color(0xFF0B1510)
val ForestDarkSurfaceLowest = Color(0xFF070E0B)
val ForestDarkSurfaceLow = Color(0xFF111F18)
val ForestDarkSurface = Color(0xFF16281F)
val ForestDarkSurfaceHigh = Color(0xFF1E3429)
val ForestDarkSurfaceHighest = Color(0xFF284336)
val ForestDarkOutline = Color(0xFF456656)
val ForestDarkOutlineVariant = Color(0xFF273E33)
val ForestDarkOnSurface = Color(0xFFEDF6F0)
val ForestDarkOnSurfaceVariant = Color(0xFF9FB8AA)

val ForestDarkPrimary = Color(0xFF6BD6A0)
val ForestDarkOnPrimary = Color(0xFF04341D)
val ForestDarkPrimaryContainer = Color(0xFF154E34)
val ForestDarkOnPrimaryContainer = Color(0xFFC8F7DF)

val ForestDarkAllowed = Color(0xFF4CD99B)
val ForestDarkOnAllowed = Color(0xFF00341E)
val ForestDarkAllowedContainer = Color(0xFF0E3F29)
val ForestDarkOnAllowedContainer = Color(0xFFBFF7DC)

val ForestDarkHeld = Color(0xFFF29072)
val ForestDarkOnHeld = Color(0xFF4A1809)
val ForestDarkHeldContainer = Color(0xFF4C2217)
val ForestDarkOnHeldContainer = Color(0xFFFFDFD5)

val ForestDarkWarning = Color(0xFFEBC567)
val ForestDarkWarningContainer = Color(0xFF3E300B)
val ForestDarkOnWarningContainer = Color(0xFFFBEAC0)

val ForestDarkException = Color(0xFF68C9C3)
val ForestDarkOnException = Color(0xFF003331)
val ForestDarkExceptionContainer = Color(0xFF10413F)
val ForestDarkOnExceptionContainer = Color(0xFFC7F5F2)

val ForestLightBackground = Color(0xFFF2F8F4)
val ForestLightSurfaceLowest = Color(0xFFFFFFFF)
val ForestLightSurfaceLow = Color(0xFFFFFFFF)
val ForestLightSurface = Color(0xFFE9F2EC)
val ForestLightSurfaceHigh = Color(0xFFDDEAE2)
val ForestLightSurfaceHighest = Color(0xFFCFE0D6)
val ForestLightOutline = Color(0xFF6F8A7B)
val ForestLightOutlineVariant = Color(0xFFC8D9CF)
val ForestLightOnSurface = Color(0xFF102118)
val ForestLightOnSurfaceVariant = Color(0xFF465E51)

val ForestLightPrimary = Color(0xFF1B7A54)
val ForestLightOnPrimary = Color(0xFFFFFFFF)
val ForestLightPrimaryContainer = Color(0xFFCDEEE0)
val ForestLightOnPrimaryContainer = Color(0xFF00321F)

val ForestLightAllowed = Color(0xFF21885A)
val ForestLightOnAllowed = Color(0xFFFFFFFF)
val ForestLightAllowedContainer = Color(0xFFD0F2E1)
val ForestLightOnAllowedContainer = Color(0xFF00321C)

val ForestLightHeld = Color(0xFFC85436)
val ForestLightOnHeld = Color(0xFFFFFFFF)
val ForestLightHeldContainer = Color(0xFFFFE2D9)
val ForestLightOnHeldContainer = Color(0xFF451205)

val ForestLightWarning = Color(0xFFB57B00)
val ForestLightWarningContainer = Color(0xFFFCEFC8)
val ForestLightOnWarningContainer = Color(0xFF3A2500)

val ForestLightException = Color(0xFF0F7F7A)
val ForestLightOnException = Color(0xFFFFFFFF)
val ForestLightExceptionContainer = Color(0xFFCFF1EF)
val ForestLightOnExceptionContainer = Color(0xFF002E2C)

// ============================================================================
// Palette 3: AMBER (Warm Copper + Parchment / Espresso)
// ============================================================================
val AmberDarkBackground = Color(0xFF15100B)
val AmberDarkSurfaceLowest = Color(0xFF0E0A06)
val AmberDarkSurfaceLow = Color(0xFF1E1710)
val AmberDarkSurface = Color(0xFF261D14)
val AmberDarkSurfaceHigh = Color(0xFF31261B)
val AmberDarkSurfaceHighest = Color(0xFF3F3123)
val AmberDarkOutline = Color(0xFF6B5946)
val AmberDarkOutlineVariant = Color(0xFF3E3125)
val AmberDarkOnSurface = Color(0xFFF7EFE6)
val AmberDarkOnSurfaceVariant = Color(0xFFC2B19F)

val AmberDarkPrimary = Color(0xFFFFB75E)
val AmberDarkOnPrimary = Color(0xFF3B2000)
val AmberDarkPrimaryContainer = Color(0xFF563206)
val AmberDarkOnPrimaryContainer = Color(0xFFFFE3C0)

val AmberDarkAllowed = Color(0xFF73C68F)
val AmberDarkOnAllowed = Color(0xFF09361C)
val AmberDarkAllowedContainer = Color(0xFF164126)
val AmberDarkOnAllowedContainer = Color(0xFFC9F2D7)

val AmberDarkHeld = Color(0xFFF27B83)
val AmberDarkOnHeld = Color(0xFF4B0712)
val AmberDarkHeldContainer = Color(0xFF4D1C21)
val AmberDarkOnHeldContainer = Color(0xFFFFDADF)

val AmberDarkWarning = Color(0xFFFFCE5C)
val AmberDarkWarningContainer = Color(0xFF453100)
val AmberDarkOnWarningContainer = Color(0xFFFFECB8)

val AmberDarkException = Color(0xFF82B7F7)
val AmberDarkOnException = Color(0xFF052D55)
val AmberDarkExceptionContainer = Color(0xFF163A63)
val AmberDarkOnExceptionContainer = Color(0xFFD6E9FF)

val AmberLightBackground = Color(0xFFFAF6F0)
val AmberLightSurfaceLowest = Color(0xFFFFFFFF)
val AmberLightSurfaceLow = Color(0xFFFFFFFF)
val AmberLightSurface = Color(0xFFF3ECE2)
val AmberLightSurfaceHigh = Color(0xFFEBE2D4)
val AmberLightSurfaceHighest = Color(0xFFDFD3C1)
val AmberLightOutline = Color(0xFF8C7B68)
val AmberLightOutlineVariant = Color(0xFFDAD0C2)
val AmberLightOnSurface = Color(0xFF221A12)
val AmberLightOnSurfaceVariant = Color(0xFF605141)

val AmberLightPrimary = Color(0xFFB45309)
val AmberLightOnPrimary = Color(0xFFFFFFFF)
val AmberLightPrimaryContainer = Color(0xFFFFE4C4)
val AmberLightOnPrimaryContainer = Color(0xFF3E1900)

val AmberLightAllowed = Color(0xFF317A4F)
val AmberLightOnAllowed = Color(0xFFFFFFFF)
val AmberLightAllowedContainer = Color(0xFFD2F0DE)
val AmberLightOnAllowedContainer = Color(0xFF062E18)

val AmberLightHeld = Color(0xFFC43B4B)
val AmberLightOnHeld = Color(0xFFFFFFFF)
val AmberLightHeldContainer = Color(0xFFFFDEE2)
val AmberLightOnHeldContainer = Color(0xFF470812)

val AmberLightWarning = Color(0xFFA66B00)
val AmberLightWarningContainer = Color(0xFFFFECC0)
val AmberLightOnWarningContainer = Color(0xFF362000)

val AmberLightException = Color(0xFF2563A6)
val AmberLightOnException = Color(0xFFFFFFFF)
val AmberLightExceptionContainer = Color(0xFFD9EAFF)
val AmberLightOnExceptionContainer = Color(0xFF04264B)

// App icon tint accents (neutral brand picks)
val BrandWhatsApp = Color(0xFF16C163)
val BrandInstagram = Color(0xFFF03C86)
val BrandYouTube = Color(0xFFFF3D33)
val BrandGmail = Color(0xFFEA4335)
val BrandTelegram = Color(0xFF1DA1F2)
val BrandSnapchat = Color(0xFFFFCC00)
val BrandFacebook = Color(0xFF1877F2)
val BrandShopping = Color(0xFFFF7A21)
val BrandGame = Color(0xFF7C4DFF)
val BrandBank = Color(0xFF00A39A)
