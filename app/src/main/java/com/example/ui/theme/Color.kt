package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// ---- Brand Tokens (colors.json / figma-tokens.json / tokens.css) ----
val BrandClay = Color(0xFFD97757)
val BrandClayDark = Color(0xFFBF360C)
val BrandEmber = Color(0xFFFFA359)
val BrandAmber = Color(0xFFD47628)
val BrandInk = Color(0xFF141413)
val BrandPaper = Color(0xFFFAF9F5)

val OnAccentWhite = Color(0xFFFFFFFF)
val ViewerBg = BrandInk
val ViewerText = BrandPaper

// ---- Neutral Scale (neutral.0 .. neutral.1000) ----
val Neutral0 = Color(0xFFFFFFFF)
val Neutral50 = Color(0xFFFEFEFE)
val Neutral100 = Color(0xFFF5F5F5)
val Neutral150 = Color(0xFFF1F1F1)
val Neutral200 = Color(0xFFECEAE7)
val Neutral300 = Color(0xFFE3DACC)
val Neutral400 = Color(0xFFADADB1)
val Neutral500 = Color(0xFF84848A)
val Neutral700 = Color(0xFF444746)
val Neutral800 = Color(0xFF263238)
val Neutral900 = Color(0xFF141413)
val Neutral1000 = Color(0xFF000000)

// ---- Accent Palette (Light & Dark variants) ----
val AccentBlue = Color(0xFF1A85D4)
val AccentBlueLight = Color(0xFF69B1FF)
val AccentViolet = Color(0xFF693ACF)
val AccentVioletLight = Color(0xFF9D6AFB)
val AccentTeal = Color(0xFF17A5AF)
val AccentTealLight = Color(0xFF64D1DB)
val AccentGreen = Color(0xFF199F43)
val AccentGreenLight = Color(0xFF5ECC71)
val AccentPink = Color(0xFFD32A61)
val AccentPinkLight = Color(0xFFFF678D)
val AccentMagenta = Color(0xFFA631BE)
val AccentMagentaLight = Color(0xFFD568EA)
val AccentRed = Color(0xFFD52C36)
val AccentRedLight = Color(0xFFFF6762)
val AccentYellow = Color(0xFFD5A910)
val AccentYellowLight = Color(0xFFFFD452)

// ---- Tile & Category Accents ----
val TileMint = Color(0xFF9BE3B8)
val TileCyan = Color(0xFF3EC0EA)
val TileYellow = AccentYellowLight
val TileViolet = AccentVioletLight
val TileInk = BrandInk
val TileBrown = Color(0xFF9A8F7F)
val TilePink = AccentPink
val WidgetForest = Color(0xFF1B5E3A)
val WidgetCobalt = Color(0xFF1A70E5)

// ---- Light Mode Palette (WCAG 2.1 AA verified against contrast-report.json) ----
val LightCanvasBg = BrandPaper                    // #FAF9F5
val LightSurfaceCard = Neutral0                   // #FFFFFF
val LightSurfaceMuted = Neutral200                // #ECEAE7
val LightSurfaceRaised = Neutral100               // #F5F5F5
val LightChromeActive = Neutral300                // #E3DACC
val LightUserBubbleBg = Color(0xFFF6E3DB)
val LightAccentBrandText = Color(0xFFC0502B)      // 4.51:1 on paper
val LightHairlineBorder = Neutral300              // #E3DACC
val LightBorderStrong = Color(0xFF9A8F7F)         // 3.02:1 on paper, 3.18:1 on white
val LightBorderOnFill = Color(0xFF918574)         // 3.01:1 on neutral-200
val LightTextPrimary = BrandInk                   // #141413 (17.5:1 on paper)
val LightTextLede = Neutral700                    // #444746 (8.92:1 on paper)
val LightTextSecondary = Color(0xFF727278)        // 4.54:1 on paper, 4.78:1 on white
val LightTextSubtle = Color(0xFF717177)           // 4.60:1 on paper, 4.85:1 on white
val LightActionBlack = BrandInk
val LightOnAction = Neutral0

val LightStatusSuccess = Color(0xFF0F6B2C)        // 6.31:1 on paper, 6.65:1 on white
val LightStatusSuccessBg = Color(0xFFE6F4EA)
val LightStatusInfo = Color(0xFF0B4F80)
val LightStatusInfoBg = Color(0xFFE4F1FB)
val LightStatusAmber = Color(0xFF8A6A00)          // 4.81:1 on paper, 5.07:1 on white
val LightStatusAmberBg = Color(0xFFFBF3D9)
val LightStatusError = Color(0xFFB3262E)          // 6.16:1 on paper, 6.49:1 on white
val LightStatusErrorBg = Color(0xFFFBE7E8)

// ---- Dark Mode Palette (WCAG 2.1 AA verified against figma-tokens & contrast-report.json) ----
val DarkCanvasBg = Color(0xFF141413)              // #141413
val DarkSurfaceCard = Color(0xFF1E1E1C)           // #1E1E1C (figma-tokens dark.surface)
val DarkSurfaceMuted = Color(0xFF21201E)          // #21201E
val DarkSurfaceRaised = Color(0xFF262624)         // #262624 (figma-tokens dark.surface-raised)
val DarkChromeActive = Color(0xFF34322E)
val DarkUserBubbleBg = Color(0xFF362219)
val DarkAccentBrandText = BrandEmber              // #FFA359 (9.34:1 on #141413)
val DarkHairlineBorder = Color(0xFF3A3A37)        // #3A3A37 (figma-tokens dark.border)
val DarkBorderStrong = Color(0xFF696964)          // 3.34:1 on #141413, 3.03:1 on #1E1E1C
val DarkBorderOnFill = Color(0xFF84847E)          // 3.03:1 on #3A3A37
val DarkTextPrimary = BrandPaper                  // #FAF9F5 (17.5:1 on #141413)
val DarkTextLede = Color(0xFFD6D4CE)              // 12.44:1 on #141413
val DarkTextSecondary = Neutral400                // #ADADB1 (8.24:1 on #141413, 7.47:1 on #1E1E1C)
val DarkTextSubtle = Color(0xFF8A8A86)            // 5.32:1 on #141413, 4.82:1 on #1E1E1C
val DarkActionBlack = BrandPaper
val DarkOnAction = BrandInk

val DarkStatusSuccess = Color(0xFF7FE39A)         // 11.72:1 on ink (README.md / components.html)
val DarkStatusSuccessBg = Color(0xFF12301C)
val DarkStatusInfo = AccentBlueLight              // #69B1FF
val DarkStatusInfoBg = Color(0xFF0E2A3D)
val DarkStatusAmber = AccentYellowLight           // #FFD452 (12.98:1 on ink)
val DarkStatusAmberBg = Color(0xFF33290A)
val DarkStatusError = Color(0xFFFF9A9A)           // 9.08:1 on ink (README.md / components.html)
val DarkStatusErrorBg = Color(0xFF3A1417)
