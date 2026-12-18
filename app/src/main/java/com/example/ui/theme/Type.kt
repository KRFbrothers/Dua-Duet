@file:OptIn(ExperimentalTextApi::class)

package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

// Bundled local typography families matching typography.json (Anthropic Serif, Anthropic Sans, JetBrains Mono, App Text) + Aibo Icons PUA glyph font
val AnthropicSerifFontFamily = FontFamily(
    Font(
        resId = R.font.anthropic_serif,
        weight = FontWeight.Normal,
        style = FontStyle.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400)),
    ),
    Font(
        resId = R.font.anthropic_serif,
        weight = FontWeight.Medium,
        style = FontStyle.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(500)),
    ),
    Font(
        resId = R.font.anthropic_serif,
        weight = FontWeight.SemiBold,
        style = FontStyle.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(600)),
    ),
    Font(
        resId = R.font.anthropic_serif,
        weight = FontWeight.Bold,
        style = FontStyle.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(700)),
    ),
    Font(
        resId = R.font.anthropic_serif_italic,
        weight = FontWeight.Normal,
        style = FontStyle.Italic,
        variationSettings = FontVariation.Settings(FontVariation.weight(400)),
    ),
    Font(
        resId = R.font.anthropic_serif_italic,
        weight = FontWeight.SemiBold,
        style = FontStyle.Italic,
        variationSettings = FontVariation.Settings(FontVariation.weight(600)),
    ),
)

val AnthropicSansFontFamily = FontFamily(
    Font(
        resId = R.font.anthropic_sans,
        weight = FontWeight.Normal,
        style = FontStyle.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400)),
    ),
    Font(
        resId = R.font.anthropic_sans,
        weight = FontWeight.Medium,
        style = FontStyle.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(500)),
    ),
    Font(
        resId = R.font.anthropic_sans,
        weight = FontWeight.SemiBold,
        style = FontStyle.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(600)),
    ),
    Font(
        resId = R.font.anthropic_sans,
        weight = FontWeight.Bold,
        style = FontStyle.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(700)),
    ),
    Font(
        resId = R.font.anthropic_sans_italic,
        weight = FontWeight.Normal,
        style = FontStyle.Italic,
        variationSettings = FontVariation.Settings(FontVariation.weight(400)),
    ),
    Font(
        resId = R.font.anthropic_sans_italic,
        weight = FontWeight.Medium,
        style = FontStyle.Italic,
        variationSettings = FontVariation.Settings(FontVariation.weight(500)),
    ),
)

val JetBrainsMonoFontFamily = FontFamily(
    Font(
        resId = R.font.jetbrains_mono,
        weight = FontWeight.Normal,
        style = FontStyle.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400)),
    ),
    Font(
        resId = R.font.jetbrains_mono,
        weight = FontWeight.Medium,
        style = FontStyle.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(500)),
    ),
    Font(
        resId = R.font.jetbrains_mono,
        weight = FontWeight.SemiBold,
        style = FontStyle.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(600)),
    ),
)

val AppTextFontFamily = FontFamily(
    Font(R.font.app_text, FontWeight.Normal),
    Font(R.font.app_text, FontWeight.Medium),
    Font(R.font.app_text, FontWeight.SemiBold),
)

val AiboIconsFontFamily = FontFamily(
    Font(R.font.aibo_icons, FontWeight.Normal),
)

// Design system scale tokens (typography.json / tokens.css: text-xs through text-4xl)
object DuaTypeScale {
    val xs = TextStyle(
        fontFamily = AnthropicSansFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    )
    val sm = TextStyle(
        fontFamily = AnthropicSansFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    )
    val base = TextStyle(
        fontFamily = AnthropicSansFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    )
    val lg = TextStyle(
        fontFamily = AnthropicSansFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 18.sp,
        lineHeight = 28.sp,
    )
    val xl = TextStyle(
        fontFamily = AnthropicSansFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 20.sp,
        lineHeight = 28.sp,
    )
    val xl2 = TextStyle(
        fontFamily = AnthropicSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 32.sp,
    )
    val xl3 = TextStyle(
        fontFamily = AnthropicSerifFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.4).sp,
    )
    val xl4 = TextStyle(
        fontFamily = AnthropicSerifFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 36.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.6).sp,
    )
}

val DuaTypography = Typography(
    displayLarge = DuaTypeScale.xl4.copy(fontSize = 42.sp, lineHeight = 46.sp),
    displayMedium = DuaTypeScale.xl4,
    displaySmall = DuaTypeScale.xl3.copy(fontWeight = FontWeight.Medium),
    headlineLarge = DuaTypeScale.xl3,
    headlineMedium = DuaTypeScale.xl2.copy(letterSpacing = (-0.4).sp),
    headlineSmall = DuaTypeScale.xl.copy(fontWeight = FontWeight.SemiBold),
    titleLarge = DuaTypeScale.xl.copy(fontWeight = FontWeight.SemiBold, letterSpacing = (-0.2).sp),
    titleMedium = DuaTypeScale.base.copy(fontWeight = FontWeight.SemiBold, lineHeight = 22.sp),
    titleSmall = DuaTypeScale.sm.copy(fontWeight = FontWeight.SemiBold),
    bodyLarge = DuaTypeScale.base.copy(lineHeight = 23.sp),
    bodyMedium = DuaTypeScale.sm,
    bodySmall = DuaTypeScale.xs,
    labelLarge = DuaTypeScale.sm.copy(fontWeight = FontWeight.Medium),
    labelMedium = DuaTypeScale.xs.copy(fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(
        fontFamily = JetBrainsMonoFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.sp,
    ),
)
