package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.util.AppLanguage
import com.example.util.LocalAppLanguage
import com.example.util.LocalAppStrings
import com.example.util.stringsForLanguage

val LocalSemanticColors = staticCompositionLocalOf { ObsidianDarkSemantic }

val LocalIsDarkTheme = staticCompositionLocalOf { true }

val LocalThemePalette = staticCompositionLocalOf { AppThemePalette.OBSIDIAN }

private val LiteShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

// --- Obsidian ---
private val ObsidianDarkColorScheme = darkColorScheme(
    primary = ObsidianDarkPrimary,
    onPrimary = ObsidianDarkOnPrimary,
    primaryContainer = ObsidianDarkPrimaryContainer,
    onPrimaryContainer = ObsidianDarkOnPrimaryContainer,
    secondary = ObsidianDarkAllowed,
    onSecondary = ObsidianDarkOnAllowed,
    secondaryContainer = ObsidianDarkAllowedContainer,
    onSecondaryContainer = ObsidianDarkOnAllowedContainer,
    tertiary = ObsidianDarkException,
    onTertiary = ObsidianDarkOnException,
    tertiaryContainer = ObsidianDarkExceptionContainer,
    onTertiaryContainer = ObsidianDarkOnExceptionContainer,
    background = ObsidianDarkBackground,
    onBackground = ObsidianDarkOnSurface,
    surface = ObsidianDarkBackground,
    onSurface = ObsidianDarkOnSurface,
    surfaceVariant = ObsidianDarkSurfaceHigh,
    onSurfaceVariant = ObsidianDarkOnSurfaceVariant,
    surfaceContainerLowest = ObsidianDarkSurfaceLowest,
    surfaceContainerLow = ObsidianDarkSurfaceLow,
    surfaceContainer = ObsidianDarkSurface,
    surfaceContainerHigh = ObsidianDarkSurfaceHigh,
    surfaceContainerHighest = ObsidianDarkSurfaceHighest,
    outline = ObsidianDarkOutline,
    outlineVariant = ObsidianDarkOutlineVariant,
    error = ObsidianDarkHeld,
    onError = ObsidianDarkOnHeld,
    errorContainer = ObsidianDarkHeldContainer,
    onErrorContainer = ObsidianDarkOnHeldContainer,
)

private val ObsidianLightColorScheme = lightColorScheme(
    primary = ObsidianLightPrimary,
    onPrimary = ObsidianLightOnPrimary,
    primaryContainer = ObsidianLightPrimaryContainer,
    onPrimaryContainer = ObsidianLightOnPrimaryContainer,
    secondary = ObsidianLightAllowed,
    onSecondary = ObsidianLightOnAllowed,
    secondaryContainer = ObsidianLightAllowedContainer,
    onSecondaryContainer = ObsidianLightOnAllowedContainer,
    tertiary = ObsidianLightException,
    onTertiary = ObsidianLightOnException,
    tertiaryContainer = ObsidianLightExceptionContainer,
    onTertiaryContainer = ObsidianLightOnExceptionContainer,
    background = ObsidianLightBackground,
    onBackground = ObsidianLightOnSurface,
    surface = ObsidianLightBackground,
    onSurface = ObsidianLightOnSurface,
    surfaceVariant = ObsidianLightSurfaceHigh,
    onSurfaceVariant = ObsidianLightOnSurfaceVariant,
    surfaceContainerLowest = ObsidianLightSurfaceLowest,
    surfaceContainerLow = ObsidianLightSurfaceLow,
    surfaceContainer = ObsidianLightSurface,
    surfaceContainerHigh = ObsidianLightSurfaceHigh,
    surfaceContainerHighest = ObsidianLightSurfaceHighest,
    outline = ObsidianLightOutline,
    outlineVariant = ObsidianLightOutlineVariant,
    error = ObsidianLightHeld,
    onError = ObsidianLightOnHeld,
    errorContainer = ObsidianLightHeldContainer,
    onErrorContainer = ObsidianLightOnHeldContainer,
)

private val ObsidianDarkSemantic = SemanticColors(
    allowed = ObsidianDarkAllowed,
    allowedContainer = ObsidianDarkAllowedContainer,
    onAllowedContainer = ObsidianDarkOnAllowedContainer,
    held = ObsidianDarkHeld,
    heldContainer = ObsidianDarkHeldContainer,
    onHeldContainer = ObsidianDarkOnHeldContainer,
    warning = ObsidianDarkWarning,
    warningContainer = ObsidianDarkWarningContainer,
    onWarningContainer = ObsidianDarkOnWarningContainer,
    exception = ObsidianDarkException,
    exceptionContainer = ObsidianDarkExceptionContainer,
    onExceptionContainer = ObsidianDarkOnExceptionContainer,
)

private val ObsidianLightSemantic = SemanticColors(
    allowed = ObsidianLightAllowed,
    allowedContainer = ObsidianLightAllowedContainer,
    onAllowedContainer = ObsidianLightOnAllowedContainer,
    held = ObsidianLightHeld,
    heldContainer = ObsidianLightHeldContainer,
    onHeldContainer = ObsidianLightOnHeldContainer,
    warning = ObsidianLightWarning,
    warningContainer = ObsidianLightWarningContainer,
    onWarningContainer = ObsidianLightOnWarningContainer,
    exception = ObsidianLightException,
    exceptionContainer = ObsidianLightExceptionContainer,
    onExceptionContainer = ObsidianLightOnExceptionContainer,
)

// --- Forest ---
private val ForestDarkColorScheme = darkColorScheme(
    primary = ForestDarkPrimary,
    onPrimary = ForestDarkOnPrimary,
    primaryContainer = ForestDarkPrimaryContainer,
    onPrimaryContainer = ForestDarkOnPrimaryContainer,
    secondary = ForestDarkAllowed,
    onSecondary = ForestDarkOnAllowed,
    secondaryContainer = ForestDarkAllowedContainer,
    onSecondaryContainer = ForestDarkOnAllowedContainer,
    tertiary = ForestDarkException,
    onTertiary = ForestDarkOnException,
    tertiaryContainer = ForestDarkExceptionContainer,
    onTertiaryContainer = ForestDarkOnExceptionContainer,
    background = ForestDarkBackground,
    onBackground = ForestDarkOnSurface,
    surface = ForestDarkBackground,
    onSurface = ForestDarkOnSurface,
    surfaceVariant = ForestDarkSurfaceHigh,
    onSurfaceVariant = ForestDarkOnSurfaceVariant,
    surfaceContainerLowest = ForestDarkSurfaceLowest,
    surfaceContainerLow = ForestDarkSurfaceLow,
    surfaceContainer = ForestDarkSurface,
    surfaceContainerHigh = ForestDarkSurfaceHigh,
    surfaceContainerHighest = ForestDarkSurfaceHighest,
    outline = ForestDarkOutline,
    outlineVariant = ForestDarkOutlineVariant,
    error = ForestDarkHeld,
    onError = ForestDarkOnHeld,
    errorContainer = ForestDarkHeldContainer,
    onErrorContainer = ForestDarkOnHeldContainer,
)

private val ForestLightColorScheme = lightColorScheme(
    primary = ForestLightPrimary,
    onPrimary = ForestLightOnPrimary,
    primaryContainer = ForestLightPrimaryContainer,
    onPrimaryContainer = ForestLightOnPrimaryContainer,
    secondary = ForestLightAllowed,
    onSecondary = ForestLightOnAllowed,
    secondaryContainer = ForestLightAllowedContainer,
    onSecondaryContainer = ForestLightOnAllowedContainer,
    tertiary = ForestLightException,
    onTertiary = ForestLightOnException,
    tertiaryContainer = ForestLightExceptionContainer,
    onTertiaryContainer = ForestLightOnExceptionContainer,
    background = ForestLightBackground,
    onBackground = ForestLightOnSurface,
    surface = ForestLightBackground,
    onSurface = ForestLightOnSurface,
    surfaceVariant = ForestLightSurfaceHigh,
    onSurfaceVariant = ForestLightOnSurfaceVariant,
    surfaceContainerLowest = ForestLightSurfaceLowest,
    surfaceContainerLow = ForestLightSurfaceLow,
    surfaceContainer = ForestLightSurface,
    surfaceContainerHigh = ForestLightSurfaceHigh,
    surfaceContainerHighest = ForestLightSurfaceHighest,
    outline = ForestLightOutline,
    outlineVariant = ForestLightOutlineVariant,
    error = ForestLightHeld,
    onError = ForestLightOnHeld,
    errorContainer = ForestLightHeldContainer,
    onErrorContainer = ForestLightOnHeldContainer,
)

private val ForestDarkSemantic = SemanticColors(
    allowed = ForestDarkAllowed,
    allowedContainer = ForestDarkAllowedContainer,
    onAllowedContainer = ForestDarkOnAllowedContainer,
    held = ForestDarkHeld,
    heldContainer = ForestDarkHeldContainer,
    onHeldContainer = ForestDarkOnHeldContainer,
    warning = ForestDarkWarning,
    warningContainer = ForestDarkWarningContainer,
    onWarningContainer = ForestDarkOnWarningContainer,
    exception = ForestDarkException,
    exceptionContainer = ForestDarkExceptionContainer,
    onExceptionContainer = ForestDarkOnExceptionContainer,
)

private val ForestLightSemantic = SemanticColors(
    allowed = ForestLightAllowed,
    allowedContainer = ForestLightAllowedContainer,
    onAllowedContainer = ForestLightOnAllowedContainer,
    held = ForestLightHeld,
    heldContainer = ForestLightHeldContainer,
    onHeldContainer = ForestLightOnHeldContainer,
    warning = ForestLightWarning,
    warningContainer = ForestLightWarningContainer,
    onWarningContainer = ForestLightOnWarningContainer,
    exception = ForestLightException,
    exceptionContainer = ForestLightExceptionContainer,
    onExceptionContainer = ForestLightOnExceptionContainer,
)

// --- Amber ---
private val AmberDarkColorScheme = darkColorScheme(
    primary = AmberDarkPrimary,
    onPrimary = AmberDarkOnPrimary,
    primaryContainer = AmberDarkPrimaryContainer,
    onPrimaryContainer = AmberDarkOnPrimaryContainer,
    secondary = AmberDarkAllowed,
    onSecondary = AmberDarkOnAllowed,
    secondaryContainer = AmberDarkAllowedContainer,
    onSecondaryContainer = AmberDarkOnAllowedContainer,
    tertiary = AmberDarkException,
    onTertiary = AmberDarkOnException,
    tertiaryContainer = AmberDarkExceptionContainer,
    onTertiaryContainer = AmberDarkOnExceptionContainer,
    background = AmberDarkBackground,
    onBackground = AmberDarkOnSurface,
    surface = AmberDarkBackground,
    onSurface = AmberDarkOnSurface,
    surfaceVariant = AmberDarkSurfaceHigh,
    onSurfaceVariant = AmberDarkOnSurfaceVariant,
    surfaceContainerLowest = AmberDarkSurfaceLowest,
    surfaceContainerLow = AmberDarkSurfaceLow,
    surfaceContainer = AmberDarkSurface,
    surfaceContainerHigh = AmberDarkSurfaceHigh,
    surfaceContainerHighest = AmberDarkSurfaceHighest,
    outline = AmberDarkOutline,
    outlineVariant = AmberDarkOutlineVariant,
    error = AmberDarkHeld,
    onError = AmberDarkOnHeld,
    errorContainer = AmberDarkHeldContainer,
    onErrorContainer = AmberDarkOnHeldContainer,
)

private val AmberLightColorScheme = lightColorScheme(
    primary = AmberLightPrimary,
    onPrimary = AmberLightOnPrimary,
    primaryContainer = AmberLightPrimaryContainer,
    onPrimaryContainer = AmberLightOnPrimaryContainer,
    secondary = AmberLightAllowed,
    onSecondary = AmberLightOnAllowed,
    secondaryContainer = AmberLightAllowedContainer,
    onSecondaryContainer = AmberLightOnAllowedContainer,
    tertiary = AmberLightException,
    onTertiary = AmberLightOnException,
    tertiaryContainer = AmberLightExceptionContainer,
    onTertiaryContainer = AmberLightOnExceptionContainer,
    background = AmberLightBackground,
    onBackground = AmberLightOnSurface,
    surface = AmberLightBackground,
    onSurface = AmberLightOnSurface,
    surfaceVariant = AmberLightSurfaceHigh,
    onSurfaceVariant = AmberLightOnSurfaceVariant,
    surfaceContainerLowest = AmberLightSurfaceLowest,
    surfaceContainerLow = AmberLightSurfaceLow,
    surfaceContainer = AmberLightSurface,
    surfaceContainerHigh = AmberLightSurfaceHigh,
    surfaceContainerHighest = AmberLightSurfaceHighest,
    outline = AmberLightOutline,
    outlineVariant = AmberLightOutlineVariant,
    error = AmberLightHeld,
    onError = AmberLightOnHeld,
    errorContainer = AmberLightHeldContainer,
    onErrorContainer = AmberLightOnHeldContainer,
)

private val AmberDarkSemantic = SemanticColors(
    allowed = AmberDarkAllowed,
    allowedContainer = AmberDarkAllowedContainer,
    onAllowedContainer = AmberDarkOnAllowedContainer,
    held = AmberDarkHeld,
    heldContainer = AmberDarkHeldContainer,
    onHeldContainer = AmberDarkOnHeldContainer,
    warning = AmberDarkWarning,
    warningContainer = AmberDarkWarningContainer,
    onWarningContainer = AmberDarkOnWarningContainer,
    exception = AmberDarkException,
    exceptionContainer = AmberDarkExceptionContainer,
    onExceptionContainer = AmberDarkOnExceptionContainer,
)

private val AmberLightSemantic = SemanticColors(
    allowed = AmberLightAllowed,
    allowedContainer = AmberLightAllowedContainer,
    onAllowedContainer = AmberLightOnAllowedContainer,
    held = AmberLightHeld,
    heldContainer = AmberLightHeldContainer,
    onHeldContainer = AmberLightOnHeldContainer,
    warning = AmberLightWarning,
    warningContainer = AmberLightWarningContainer,
    onWarningContainer = AmberLightOnWarningContainer,
    exception = AmberLightException,
    exceptionContainer = AmberLightExceptionContainer,
    onExceptionContainer = AmberLightOnExceptionContainer,
)

private fun resolvePalette(
    palette: AppThemePalette,
    useDark: Boolean,
): Pair<ColorScheme, SemanticColors> = when (palette) {
    AppThemePalette.OBSIDIAN -> if (useDark) {
        ObsidianDarkColorScheme to ObsidianDarkSemantic
    } else {
        ObsidianLightColorScheme to ObsidianLightSemantic
    }
    AppThemePalette.FOREST -> if (useDark) {
        ForestDarkColorScheme to ForestDarkSemantic
    } else {
        ForestLightColorScheme to ForestLightSemantic
    }
    AppThemePalette.AMBER -> if (useDark) {
        AmberDarkColorScheme to AmberDarkSemantic
    } else {
        AmberLightColorScheme to AmberLightSemantic
    }
}

@Composable
fun NotiCapTheme(
    themePalette: AppThemePalette = AppThemePalette.OBSIDIAN,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    appLanguage: AppLanguage = AppLanguage.ENGLISH,
    fontStyle: AppFontStyle = AppFontStyle.SPACE_GROTESK,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !useDark
                isAppearanceLightNavigationBars = !useDark
            }
        }
    }

    val (colorScheme, semanticColors) = remember(themePalette, useDark) {
        resolvePalette(themePalette, useDark)
    }
    val localizedStrings = remember(appLanguage) { stringsForLanguage(appLanguage) }
    val typography = remember(fontStyle) { buildTypography(fontStyle) }
    val layoutDirection = if (appLanguage == AppLanguage.ARABIC) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(
        LocalSemanticColors provides semanticColors,
        LocalIsDarkTheme provides useDark,
        LocalThemePalette provides themePalette,
        LocalAppLanguage provides appLanguage,
        LocalAppStrings provides localizedStrings,
        LocalLayoutDirection provides layoutDirection,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = LiteShapes,
            content = content,
        )
    }
}
