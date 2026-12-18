package com.example.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

enum class DuaAccentPreset(
    val key: String,
    val displayName: String,
    val tokenTag: String,
    val hexLabel: String,
    val lightPrimary: Color,
    val darkPrimary: Color,
    val lightOnPrimary: Color,
    val darkOnPrimary: Color,
    val lightBrandText: Color,
    val darkBrandText: Color,
    val lightSoftBg: Color,
    val darkSoftBg: Color,
) {
    CLAY(
        key = "clay",
        displayName = "Clay",
        tokenTag = "brand-clay",
        hexLabel = "#D97757",
        lightPrimary = BrandClay,
        darkPrimary = BrandClay,
        lightOnPrimary = TileInk,
        darkOnPrimary = TileInk,
        lightBrandText = LightAccentBrandText,
        darkBrandText = DarkAccentBrandText,
        lightSoftBg = LightUserBubbleBg,
        darkSoftBg = DarkUserBubbleBg,
    ),
    BLUE(
        key = "blue",
        displayName = "Cobalt",
        tokenTag = "accent-blue",
        hexLabel = "#1A85D4",
        lightPrimary = AccentBlue,
        darkPrimary = AccentBlueLight,
        lightOnPrimary = TileInk,
        darkOnPrimary = TileInk,
        lightBrandText = LightStatusInfo,
        darkBrandText = AccentBlueLight,
        lightSoftBg = LightStatusInfoBg,
        darkSoftBg = DarkStatusInfoBg,
    ),
    VIOLET(
        key = "violet",
        displayName = "Violet",
        tokenTag = "accent-violet",
        hexLabel = "#693ACF",
        lightPrimary = AccentViolet,
        darkPrimary = AccentVioletLight,
        lightOnPrimary = OnAccentWhite,
        darkOnPrimary = TileInk,
        lightBrandText = Color(0xFF5024AC),
        darkBrandText = Color(0xFFB995FC),
        lightSoftBg = Color(0xFFEFEAFE),
        darkSoftBg = Color(0xFF251842),
    ),
    TEAL(
        key = "teal",
        displayName = "Teal",
        tokenTag = "accent-teal",
        hexLabel = "#17A5AF",
        lightPrimary = AccentTeal,
        darkPrimary = AccentTealLight,
        lightOnPrimary = TileInk,
        darkOnPrimary = TileInk,
        lightBrandText = Color(0xFF0C666D),
        darkBrandText = AccentTealLight,
        lightSoftBg = Color(0xFFE2F6F8),
        darkSoftBg = Color(0xFF0F2D31),
    ),
    GREEN(
        key = "green",
        displayName = "Forest",
        tokenTag = "accent-green",
        hexLabel = "#199F43",
        lightPrimary = AccentGreen,
        darkPrimary = AccentGreenLight,
        lightOnPrimary = TileInk,
        darkOnPrimary = TileInk,
        lightBrandText = LightStatusSuccess,
        darkBrandText = DarkStatusSuccess,
        lightSoftBg = LightStatusSuccessBg,
        darkSoftBg = DarkStatusSuccessBg,
    ),
    PINK(
        key = "pink",
        displayName = "Rose",
        tokenTag = "accent-pink",
        hexLabel = "#D32A61",
        lightPrimary = AccentPink,
        darkPrimary = AccentPinkLight,
        lightOnPrimary = OnAccentWhite,
        darkOnPrimary = TileInk,
        lightBrandText = Color(0xFFA11B47),
        darkBrandText = Color(0xFFFF85A4),
        lightSoftBg = Color(0xFFFBE8EE),
        darkSoftBg = Color(0xFF381421),
    ),
    AMBER(
        key = "amber",
        displayName = "Ember",
        tokenTag = "brand-amber",
        hexLabel = "#D47628",
        lightPrimary = BrandAmber,
        darkPrimary = AccentYellowLight,
        lightOnPrimary = TileInk,
        darkOnPrimary = TileInk,
        lightBrandText = LightStatusAmber,
        darkBrandText = AccentYellowLight,
        lightSoftBg = LightStatusAmberBg,
        darkSoftBg = DarkStatusAmberBg,
    ),
    MAGENTA(
        key = "magenta",
        displayName = "Orchid",
        tokenTag = "accent-magenta",
        hexLabel = "#A631BE",
        lightPrimary = AccentMagenta,
        darkPrimary = AccentMagentaLight,
        lightOnPrimary = OnAccentWhite,
        darkOnPrimary = TileInk,
        lightBrandText = Color(0xFF7D1E92),
        darkBrandText = Color(0xFFE18CF2),
        lightSoftBg = Color(0xFFF7EAFA),
        darkSoftBg = Color(0xFF2E1436),
    );

    companion object {
        fun fromKey(key: String?): DuaAccentPreset =
            entries.firstOrNull { it.key.equals(key?.trim(), ignoreCase = true) } ?: CLAY
    }
}

@Immutable
data class DuaSpacing(
    val space1: Dp = 4.dp,
    val space2: Dp = 8.dp,
    val space3: Dp = 12.dp,
    val space4: Dp = 16.dp,
    val space6: Dp = 24.dp,
    val space8: Dp = 32.dp,
    val space12: Dp = 48.dp,
    val space16: Dp = 64.dp,
)

@Immutable
data class DuaRadii(
    val sm: Dp = 4.dp,
    val md: Dp = 5.dp,
    val lg: Dp = 6.dp,
    val xl: Dp = 10.dp,
    val xxl: Dp = 16.dp,
    val card: Dp = 22.dp,
)

@Immutable
data class DuaStrokes(
    val hairline: Dp = 1.dp,
    val thin: Dp = 1.6.dp,
    val regular: Dp = 2.5.dp,
    val bold: Dp = 5.dp,
)

@Immutable
data class DuaIconSizes(
    val sm: Dp = 16.dp,
    val md: Dp = 20.dp,
    val lg: Dp = 24.dp,
    val xl: Dp = 32.dp,
    val xxl: Dp = 48.dp,
)

@Immutable
data class DuaMotion(
    val fastMs: Int = 150,
    val normalMs: Int = 300,
)

@Immutable
data class DuaExtendedColors(
    val isDark: Boolean,
    val accentKey: String,
    val accentPrimary: Color,
    val onAccentPrimary: Color,
    val canvasBg: Color,
    val surfaceCard: Color,
    val surfaceMuted: Color,
    val surfaceRaised: Color,
    val chromeActive: Color,
    val chromeGlass: Color,
    val userBubbleBg: Color,
    val accentSoft: Color,
    val accentBrandText: Color,
    val hairlineBorder: Color,
    val borderStrong: Color,
    val borderOnFill: Color,
    val actionBlack: Color,
    val onAction: Color,
    val textPrimary: Color,
    val textLede: Color,
    val textSecondary: Color,
    val textSubtle: Color,
    val statusSuccess: Color,
    val statusSuccessBg: Color,
    val statusInfo: Color,
    val statusInfoBg: Color,
    val statusAmber: Color,
    val statusAmberBg: Color,
    val statusError: Color,
    val statusErrorBg: Color,
    val accentBlue: Color,
    val accentViolet: Color,
    val accentTeal: Color,
    val accentGreen: Color,
    val accentPink: Color,
    val accentMagenta: Color,
    val accentRed: Color,
    val accentYellow: Color,
)

private fun buildLightDuaColors(preset: DuaAccentPreset) = DuaExtendedColors(
    isDark = false,
    accentKey = preset.key,
    accentPrimary = preset.lightPrimary,
    onAccentPrimary = preset.lightOnPrimary,
    canvasBg = LightCanvasBg,
    surfaceCard = LightSurfaceCard,
    surfaceMuted = LightSurfaceMuted,
    surfaceRaised = LightSurfaceRaised,
    chromeActive = LightChromeActive,
    chromeGlass = LightSurfaceCard.copy(alpha = 0.94f),
    userBubbleBg = preset.lightSoftBg,
    accentSoft = preset.lightSoftBg,
    accentBrandText = preset.lightBrandText,
    hairlineBorder = LightHairlineBorder,
    borderStrong = LightBorderStrong,
    borderOnFill = LightBorderOnFill,
    actionBlack = LightActionBlack,
    onAction = LightOnAction,
    textPrimary = LightTextPrimary,
    textLede = LightTextLede,
    textSecondary = LightTextSecondary,
    textSubtle = LightTextSubtle,
    statusSuccess = LightStatusSuccess,
    statusSuccessBg = LightStatusSuccessBg,
    statusInfo = LightStatusInfo,
    statusInfoBg = LightStatusInfoBg,
    statusAmber = LightStatusAmber,
    statusAmberBg = LightStatusAmberBg,
    statusError = LightStatusError,
    statusErrorBg = LightStatusErrorBg,
    accentBlue = AccentBlue,
    accentViolet = AccentViolet,
    accentTeal = AccentTeal,
    accentGreen = AccentGreen,
    accentPink = AccentPink,
    accentMagenta = AccentMagenta,
    accentRed = AccentRed,
    accentYellow = AccentYellow,
)

private fun buildDarkDuaColors(preset: DuaAccentPreset) = DuaExtendedColors(
    isDark = true,
    accentKey = preset.key,
    accentPrimary = preset.darkPrimary,
    onAccentPrimary = preset.darkOnPrimary,
    canvasBg = DarkCanvasBg,
    surfaceCard = DarkSurfaceCard,
    surfaceMuted = DarkSurfaceMuted,
    surfaceRaised = DarkSurfaceRaised,
    chromeActive = DarkChromeActive,
    chromeGlass = DarkSurfaceCard.copy(alpha = 0.92f),
    userBubbleBg = preset.darkSoftBg,
    accentSoft = preset.darkSoftBg,
    accentBrandText = preset.darkBrandText,
    hairlineBorder = DarkHairlineBorder,
    borderStrong = DarkBorderStrong,
    borderOnFill = DarkBorderOnFill,
    actionBlack = DarkActionBlack,
    onAction = DarkOnAction,
    textPrimary = DarkTextPrimary,
    textLede = DarkTextLede,
    textSecondary = DarkTextSecondary,
    textSubtle = DarkTextSubtle,
    statusSuccess = DarkStatusSuccess,
    statusSuccessBg = DarkStatusSuccessBg,
    statusInfo = DarkStatusInfo,
    statusInfoBg = DarkStatusInfoBg,
    statusAmber = DarkStatusAmber,
    statusAmberBg = DarkStatusAmberBg,
    statusError = DarkStatusError,
    statusErrorBg = DarkStatusErrorBg,
    accentBlue = AccentBlueLight,
    accentViolet = AccentVioletLight,
    accentTeal = AccentTealLight,
    accentGreen = AccentGreenLight,
    accentPink = AccentPinkLight,
    accentMagenta = AccentMagentaLight,
    accentRed = AccentRedLight,
    accentYellow = AccentYellowLight,
)

private val LightDuaExtendedColors = buildLightDuaColors(DuaAccentPreset.CLAY)

val LocalDuaColors = staticCompositionLocalOf { LightDuaExtendedColors }
val LocalDuaSpacing = staticCompositionLocalOf { DuaSpacing() }
val LocalDuaRadii = staticCompositionLocalOf { DuaRadii() }
val LocalDuaStrokes = staticCompositionLocalOf { DuaStrokes() }
val LocalDuaIconSizes = staticCompositionLocalOf { DuaIconSizes() }
val LocalDuaMotion = staticCompositionLocalOf { DuaMotion() }

object DuaThemeTokens {
    val colors: DuaExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalDuaColors.current

    val spacing: DuaSpacing
        @Composable
        @ReadOnlyComposable
        get() = LocalDuaSpacing.current

    val radii: DuaRadii
        @Composable
        @ReadOnlyComposable
        get() = LocalDuaRadii.current

    val strokes: DuaStrokes
        @Composable
        @ReadOnlyComposable
        get() = LocalDuaStrokes.current

    val iconSizes: DuaIconSizes
        @Composable
        @ReadOnlyComposable
        get() = LocalDuaIconSizes.current

    val motion: DuaMotion
        @Composable
        @ReadOnlyComposable
        get() = LocalDuaMotion.current
}

private fun buildLightColorScheme(preset: DuaAccentPreset) = lightColorScheme(
    primary = preset.lightPrimary,
    onPrimary = preset.lightOnPrimary,
    primaryContainer = preset.lightSoftBg,
    onPrimaryContainer = LightTextPrimary,
    secondary = LightActionBlack,
    onSecondary = LightOnAction,
    secondaryContainer = LightChromeActive,
    onSecondaryContainer = LightTextPrimary,
    tertiary = LightStatusInfo,
    onTertiary = OnAccentWhite,
    background = LightCanvasBg,
    onBackground = LightTextPrimary,
    surface = LightSurfaceCard,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceMuted,
    onSurfaceVariant = LightTextSecondary,
    outline = LightBorderStrong,
    outlineVariant = LightHairlineBorder,
    error = LightStatusError,
    onError = OnAccentWhite,
    errorContainer = LightStatusErrorBg,
    onErrorContainer = LightStatusError,
)

private fun buildDarkColorScheme(preset: DuaAccentPreset) = darkColorScheme(
    primary = preset.darkPrimary,
    onPrimary = preset.darkOnPrimary,
    primaryContainer = preset.darkSoftBg,
    onPrimaryContainer = DarkTextPrimary,
    secondary = DarkActionBlack,
    onSecondary = DarkOnAction,
    secondaryContainer = DarkChromeActive,
    onSecondaryContainer = DarkTextPrimary,
    tertiary = DarkStatusInfo,
    onTertiary = DarkCanvasBg,
    background = DarkCanvasBg,
    onBackground = DarkTextPrimary,
    surface = DarkSurfaceCard,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceMuted,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkBorderStrong,
    outlineVariant = DarkHairlineBorder,
    error = DarkStatusError,
    onError = DarkCanvasBg,
    errorContainer = DarkStatusErrorBg,
    onErrorContainer = DarkStatusError,
)

val DuaShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp),
)

@Composable
fun DuaTheme(
    appearanceMode: String = "system",
    accentColor: String = "clay",
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (appearanceMode.lowercase()) {
        "dark" -> true
        "light" -> false
        else -> systemDark
    }
    val preset = DuaAccentPreset.fromKey(accentColor)
    val colorScheme = if (darkTheme) buildDarkColorScheme(preset) else buildLightColorScheme(preset)
    val extendedColors = if (darkTheme) buildDarkDuaColors(preset) else buildLightDuaColors(preset)

    val view = LocalView.current
    if (!view.isInEditMode) {
        LaunchedEffect(view, darkTheme) {
            val window = view.context.findThemeActivity()?.window ?: return@LaunchedEffect
            val controller = WindowCompat.getInsetsController(window, view)
            if (controller.isAppearanceLightStatusBars != !darkTheme) {
                controller.isAppearanceLightStatusBars = !darkTheme
            }
            if (controller.isAppearanceLightNavigationBars != !darkTheme) {
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(
        LocalDuaColors provides extendedColors,
        LocalDuaSpacing provides DuaSpacing(),
        LocalDuaRadii provides DuaRadii(),
        LocalDuaStrokes provides DuaStrokes(),
        LocalDuaIconSizes provides DuaIconSizes(),
        LocalDuaMotion provides DuaMotion(),
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = DuaTypography,
            shapes = DuaShapes,
            content = content,
        )
    }
}

private tailrec fun Context?.findThemeActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findThemeActivity()
    else -> null
}
