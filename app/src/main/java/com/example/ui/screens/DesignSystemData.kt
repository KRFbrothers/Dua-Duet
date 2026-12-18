package com.example.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.ui.theme.AccentBlue
import com.example.ui.theme.AccentBlueLight
import com.example.ui.theme.AccentGreen
import com.example.ui.theme.AccentGreenLight
import com.example.ui.theme.AccentMagenta
import com.example.ui.theme.AccentMagentaLight
import com.example.ui.theme.AccentPink
import com.example.ui.theme.AccentPinkLight
import com.example.ui.theme.AccentRed
import com.example.ui.theme.AccentRedLight
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.AccentTealLight
import com.example.ui.theme.AccentViolet
import com.example.ui.theme.AccentVioletLight
import com.example.ui.theme.AccentYellow
import com.example.ui.theme.AccentYellowLight
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandClay
import com.example.ui.theme.BrandClayDark
import com.example.ui.theme.BrandEmber
import com.example.ui.theme.BrandInk
import com.example.ui.theme.BrandPaper
import com.example.ui.theme.DuaGradients
import com.example.ui.theme.LightStatusError
import com.example.ui.theme.LightStatusInfo
import com.example.ui.theme.LightStatusSuccess
import com.example.ui.theme.LightStatusAmber
import com.example.ui.theme.Neutral0
import com.example.ui.theme.Neutral100
import com.example.ui.theme.Neutral1000
import com.example.ui.theme.Neutral150
import com.example.ui.theme.Neutral200
import com.example.ui.theme.Neutral300
import com.example.ui.theme.Neutral400
import com.example.ui.theme.Neutral50
import com.example.ui.theme.Neutral500
import com.example.ui.theme.Neutral700
import com.example.ui.theme.Neutral800
import com.example.ui.theme.Neutral900

data class DsColorSwatch(val name: String, val hex: String, val color: Color)

data class DsContrastRow(
    val label: String,
    val fgHex: String,
    val bgHex: String,
    val fg: Color,
    val bg: Color,
    val ratio: String,
    val required: String,
)

data class DsIconCategory(
    val title: String,
    val count: Int,
    val path: String,
    val samples: List<String>,
)

data class DsRemovedAsset(val name: String, val reason: String)
data class DsTypeRow(val token: String, val meta: String, val sizeSp: Int, val bold: Boolean = false)
data class DsSpacingRow(val token: String, val dpVal: Int)
data class DsRadiusItem(val token: String, val label: String, val dpVal: Int)
data class DsGradientItem(val name: String, val detail: String, val brush: Brush)
data class DsIllustrationItem(
    val name: String,
    val themeTag: String,
    val group: String,
    @param:DrawableRes val drawableRes: Int,
)

object DesignSystemCatalog {
    val brandSwatches = listOf(
        DsColorSwatch("clay", "#D97757", BrandClay),
        DsColorSwatch("clay-dark", "#BF360C", BrandClayDark),
        DsColorSwatch("ember", "#FFA359", BrandEmber),
        DsColorSwatch("amber", "#D47628", BrandAmber),
        DsColorSwatch("ink", "#141413", BrandInk),
        DsColorSwatch("paper", "#FAF9F5", BrandPaper),
    )

    val accentSwatches = listOf(
        DsColorSwatch("blue", "#1A85D4", AccentBlue),
        DsColorSwatch("blue-light", "#69B1FF", AccentBlueLight),
        DsColorSwatch("violet", "#693ACF", AccentViolet),
        DsColorSwatch("violet-light", "#9D6AFB", AccentVioletLight),
        DsColorSwatch("teal", "#17A5AF", AccentTeal),
        DsColorSwatch("teal-light", "#64D1DB", AccentTealLight),
        DsColorSwatch("green", "#199F43", AccentGreen),
        DsColorSwatch("green-light", "#5ECC71", AccentGreenLight),
        DsColorSwatch("pink", "#D32A61", AccentPink),
        DsColorSwatch("pink-light", "#FF678D", AccentPinkLight),
        DsColorSwatch("magenta", "#A631BE", AccentMagenta),
        DsColorSwatch("magenta-light", "#D568EA", AccentMagentaLight),
        DsColorSwatch("red", "#D52C36", AccentRed),
        DsColorSwatch("red-light", "#FF6762", AccentRedLight),
        DsColorSwatch("yellow", "#D5A910", AccentYellow),
        DsColorSwatch("yellow-light", "#FFD452", AccentYellowLight),
    )

    val neutralSwatches = listOf(
        DsColorSwatch("0", "#FFFFFF", Neutral0),
        DsColorSwatch("50", "#FEFEFE", Neutral50),
        DsColorSwatch("100", "#F5F5F5", Neutral100),
        DsColorSwatch("150", "#F1F1F1", Neutral150),
        DsColorSwatch("200", "#ECEAE7", Neutral200),
        DsColorSwatch("300", "#E3DACC", Neutral300),
        DsColorSwatch("400", "#ADADB1", Neutral400),
        DsColorSwatch("500", "#84848A", Neutral500),
        DsColorSwatch("700", "#444746", Neutral700),
        DsColorSwatch("800", "#263238", Neutral800),
        DsColorSwatch("900", "#141413", Neutral900),
        DsColorSwatch("1000", "#000000", Neutral1000),
    )

    val semanticSwatches = listOf(
        DsColorSwatch("success", "#199F43", LightStatusSuccess),
        DsColorSwatch("warning", "#D5A910", LightStatusAmber),
        DsColorSwatch("error", "#D52C36", LightStatusError),
        DsColorSwatch("info", "#1A85D4", LightStatusInfo),
    )

    val typeRows = listOf(
        DsTypeRow("text-xs", "12 / 16 · 400", 12),
        DsTypeRow("text-sm", "14 / 20 · 400", 14),
        DsTypeRow("text-base", "16 / 24 · 400", 16),
        DsTypeRow("text-lg", "18 / 28 · 500", 18),
        DsTypeRow("text-xl", "20 / 28 · 500", 20),
        DsTypeRow("text-2xl", "24 / 32 · 600", 24, bold = true),
        DsTypeRow("text-3xl", "30 / 36 · 600", 30, bold = true),
        DsTypeRow("text-4xl", "36 / 40 · 700", 36, bold = true),
    )

    val spacingRows = listOf(
        DsSpacingRow("space-1", 4),
        DsSpacingRow("space-2", 8),
        DsSpacingRow("space-3", 12),
        DsSpacingRow("space-4", 16),
        DsSpacingRow("space-6", 24),
        DsSpacingRow("space-8", 32),
        DsSpacingRow("space-12", 48),
        DsSpacingRow("space-16", 64),
    )

    val radiusItems = listOf(
        DsRadiusItem("radius-sm", "4dp", 4),
        DsRadiusItem("radius-md", "5dp", 5),
        DsRadiusItem("radius-lg", "6dp", 6),
        DsRadiusItem("radius-xl", "10dp", 10),
        DsRadiusItem("radius-2xl", "16dp", 16),
        DsRadiusItem("radius-full", "9999dp", 32),
    )

    val gradientItems = listOf(
        DsGradientItem("Brand Clay Tile", "#DC6038 → #D97757", DuaGradients.brandClayTile),
        DsGradientItem("Warm App Icon", "#E2B08E → #9A4B33", DuaGradients.warmAppIcon),
        DsGradientItem("Link · Chrome Green", "#1E8E3E → #34A853", DuaGradients.linkMarkChromeGreen),
        DsGradientItem("Link · Outlook Blue", "#1784D9 → #0A63C9", DuaGradients.linkMarkOutlookDeep),
        DsGradientItem("Pay · JCB Green", "#007B40 → #55B330", DuaGradients.payBrandGreen),
        DsGradientItem("Pay · JCB Crimson", "#6E2B2F → #E30138", DuaGradients.payBrandCrimson),
    )

    val lightContrastRows = listOf(
        DsContrastRow("body text", "#141413", "#FAF9F5", Color(0xFF141413), Color(0xFFFAF9F5), "17.50:1", "4.5:1"),
        DsContrastRow("h1 / h2 (serif)", "#141413", "#FAF9F5", Color(0xFF141413), Color(0xFFFAF9F5), "17.50:1", "3.0:1"),
        DsContrastRow("lede paragraph", "#444746", "#FAF9F5", Color(0xFF444746), Color(0xFFFAF9F5), "8.92:1", "4.5:1"),
        DsContrastRow("eyebrow (clay text)", "#C0502B", "#FAF9F5", Color(0xFFC0502B), Color(0xFFFAF9F5), "4.51:1", "4.5:1"),
        DsContrastRow("muted caption", "#727278", "#FAF9F5", Color(0xFF727278), Color(0xFFFAF9F5), "4.54:1", "4.5:1"),
        DsContrastRow("subtle mono meta", "#717177", "#FAF9F5", Color(0xFF717177), Color(0xFFFAF9F5), "4.60:1", "4.5:1"),
        DsContrastRow("card title", "#141413", "#FFFFFF", Color(0xFF141413), Color(0xFFFFFFFF), "18.43:1", "4.5:1"),
        DsContrastRow("card meta", "#727278", "#FFFFFF", Color(0xFF727278), Color(0xFFFFFFFF), "4.78:1", "4.5:1"),
        DsContrastRow("card border", "#9A8F7F", "#FAF9F5", Color(0xFF9A8F7F), Color(0xFFFAF9F5), "3.02:1", "3.0:1"),
        DsContrastRow("card border on card", "#9A8F7F", "#FFFFFF", Color(0xFF9A8F7F), Color(0xFFFFFFFF), "3.18:1", "3.0:1"),
        DsContrastRow("radius box border", "#918574", "#ECEAE7", Color(0xFF918574), Color(0xFFECEAE7), "3.01:1", "3.0:1"),
        DsContrastRow("error message", "#B71C1C", "#FAF9F5", Color(0xFFB71C1C), Color(0xFFFAF9F5), "6.16:1", "4.5:1"),
        DsContrastRow("success message", "#146C2E", "#FAF9F5", Color(0xFF146C2E), Color(0xFFFAF9F5), "6.31:1", "4.5:1"),
        DsContrastRow("warning message", "#8A5300", "#FAF9F5", Color(0xFF8A5300), Color(0xFFFAF9F5), "4.81:1", "4.5:1"),
    )

    val darkContrastRows = listOf(
        DsContrastRow("body text", "#FAF9F5", "#141413", Color(0xFFFAF9F5), Color(0xFF141413), "17.50:1", "4.5:1"),
        DsContrastRow("h1 / h2 (serif)", "#FAF9F5", "#141413", Color(0xFFFAF9F5), Color(0xFF141413), "17.50:1", "3.0:1"),
        DsContrastRow("lede paragraph", "#D6D4CE", "#141413", Color(0xFFD6D4CE), Color(0xFF141413), "12.44:1", "4.5:1"),
        DsContrastRow("eyebrow (clay text)", "#FFA359", "#141413", Color(0xFFFFA359), Color(0xFF141413), "9.34:1", "4.5:1"),
        DsContrastRow("muted caption", "#ADADB1", "#141413", Color(0xFFADADB1), Color(0xFF141413), "8.24:1", "4.5:1"),
        DsContrastRow("subtle mono meta", "#8A8A86", "#141413", Color(0xFF8A8A86), Color(0xFF141413), "5.32:1", "4.5:1"),
        DsContrastRow("card title", "#FAF9F5", "#1E1E1C", Color(0xFFFAF9F5), Color(0xFF1E1E1C), "15.85:1", "4.5:1"),
        DsContrastRow("card meta", "#ADADB1", "#1E1E1C", Color(0xFFADADB1), Color(0xFF1E1E1C), "7.47:1", "4.5:1"),
        DsContrastRow("card border", "#696964", "#141413", Color(0xFF696964), Color(0xFF141413), "3.34:1", "3.0:1"),
        DsContrastRow("card border on card", "#696964", "#1E1E1C", Color(0xFF696964), Color(0xFF1E1E1C), "3.03:1", "3.0:1"),
        DsContrastRow("radius box border", "#84847E", "#3A3A37", Color(0xFF84847E), Color(0xFF3A3A37), "3.03:1", "3.0:1"),
        DsContrastRow("error message", "#FF9A9A", "#141413", Color(0xFFFF9A9A), Color(0xFF141413), "9.08:1", "4.5:1"),
        DsContrastRow("success message", "#7FE39A", "#141413", Color(0xFF7FE39A), Color(0xFF141413), "11.72:1", "4.5:1"),
        DsContrastRow("warning message", "#FFD452", "#141413", Color(0xFFFFD452), Color(0xFF141413), "12.98:1", "4.5:1"),
    )

    val iconCategories = listOf(
        DsIconCategory("File types — light", 53, "icons/file-types/light/", listOf("astro", "claude", "kotlin", "markdown", "python", "react", "typescript", "zip")),
        DsIconCategory("File types — dark", 50, "icons/file-types/dark/", listOf("astro", "babel", "docker", "go", "json", "rust", "swift", "vite")),
        DsIconCategory("Channel glyphs — line", 33, "icons/channel-glyphs/line/", listOf("all_channels", "bolt", "book", "calendar", "code_window", "mascot", "sprout")),
        DsIconCategory("Channel glyphs — wash", 33, "icons/channel-glyphs/wash/", listOf("all_channels", "bag", "chart", "checklist", "globe", "palette", "slides")),
        DsIconCategory("UI icons", 18, "icons/ui/", listOf("artifacts", "code", "edit", "file", "globe", "microphone", "play_filled", "ticked_lines", "voice")),
        DsIconCategory("Notification marks", 11, "icons/notifications/", listOf("block", "flower", "line_acorn", "line_bean", "line_drop", "line_leaf", "pebble", "tofu")),
        DsIconCategory("Payment brands", 9, "icons/brands/payment/", listOf("amex", "diners", "discover", "jcb", "mastercard", "unionpay", "visa")),
        DsIconCategory("Brand link marks", 8, "icons/brands/link-marks/", listOf("chrome", "gmail", "google_calendar", "google_drive", "linear", "notion", "outlook", "slack")),
        DsIconCategory("Mascot", 7, "icons/mascot/", listOf("icon_fg", "icon_mono", "notification_mark", "show_app_icon", "show_figure", "splash", "widget_preview")),
        DsIconCategory("Showcase", 7, "icons/showcase/", listOf("app_icon", "claude_app_icon", "fan_clawd", "orbit_figma", "venue_garden", "venue_loft", "venue_rooftop")),
        DsIconCategory("Brand logos", 4, "icons/brands/logos/", listOf("365_logo", "google_docs", "google_sheets", "google_slides")),
        DsIconCategory("Call controls", 3, "icons/call/", listOf("answer", "answer_video", "decline")),
        DsIconCategory("Branding", 1, "icons/branding/", listOf("branding")),
        DsIconCategory("Plugin marks", 1, "icons/brands/plugins/", listOf("mark_salesforce")),
        DsIconCategory("Shop marks", 1, "icons/brands/shop/", listOf("pay_mark")),
        DsIconCategory("Security", 1, "icons/security/", listOf("manager_mark")),
    )

    val removedAssets = listOf(
        DsRemovedAsset("abc_vector_test", "test placeholder"),
        DsRemovedAsset("file_type_icon_claude_dark", "duplicate of file_type_icon_claude"),
        DsRemovedAsset("file_type_icon_cpp", "duplicate of file_type_icon_c"),
        DsRemovedAsset("file_type_icon_cpp_dark", "duplicate of file_type_icon_c_dark"),
        DsRemovedAsset("aibo_shortcut_agent", "adaptive-icon wrapper"),
        DsRemovedAsset("aibo_shortcut_converse", "adaptive-icon wrapper"),
        DsRemovedAsset("aibo_shortcut_talk", "adaptive-icon wrapper"),
        DsRemovedAsset("aibo_shortcut_text", "adaptive-icon wrapper"),
        DsRemovedAsset("aibo_mascot_splash_icon", "inset wrapper"),
        DsRemovedAsset("aibo_widget_preview_background", "adaptive-icon wrapper"),
        DsRemovedAsset("aibo_widget_talk_disc", "unresolved theme color"),
        DsRemovedAsset("glance_button_ripple", "Glance widget plumbing"),
        DsRemovedAsset("glance_ripple", "Glance widget plumbing"),
    )

    val illustrations = listOf(
        DsIllustrationItem("light_aibo_show_consent_card_1", "Light", "Consent Cards", R.drawable.light_aibo_show_consent_card_1),
        DsIllustrationItem("dark_aibo_show_consent_card_1", "Dark", "Consent Cards", R.drawable.dark_aibo_show_consent_card_1),
        DsIllustrationItem("light_aibo_show_consent_card_2", "Light", "Consent Cards", R.drawable.light_aibo_show_consent_card_2),
        DsIllustrationItem("dark_aibo_show_consent_card_2", "Dark", "Consent Cards", R.drawable.dark_aibo_show_consent_card_2),
        DsIllustrationItem("light_aibo_show_consent_card_3", "Light", "Consent Cards", R.drawable.light_aibo_show_consent_card_3),
        DsIllustrationItem("dark_aibo_show_consent_card_3", "Dark", "Consent Cards", R.drawable.dark_aibo_show_consent_card_3),
        DsIllustrationItem("light_aibo_first_week_chrome_art", "Light", "Onboarding", R.drawable.light_aibo_first_week_chrome_art),
        DsIllustrationItem("light_aibo_show_logo_canva", "Light", "Partner Logos", R.drawable.light_aibo_show_logo_canva),
        DsIllustrationItem("light_aibo_show_logo_dropbox", "Light", "Partner Logos", R.drawable.light_aibo_show_logo_dropbox),
        DsIllustrationItem("light_aibo_show_logo_figma", "Light", "Partner Logos", R.drawable.light_aibo_show_logo_figma),
        DsIllustrationItem("light_aibo_show_logo_notion", "Light", "Partner Logos", R.drawable.light_aibo_show_logo_notion),
        DsIllustrationItem("light_aibo_show_logo_spotify", "Light", "Partner Logos", R.drawable.light_aibo_show_logo_spotify),
        DsIllustrationItem("light_aibo_show_logo_stripe", "Light", "Partner Logos", R.drawable.light_aibo_show_logo_stripe),
        DsIllustrationItem("light_aibo_show_orbit_canva", "Light", "Orbit Art", R.drawable.light_aibo_show_orbit_canva),
        DsIllustrationItem("light_aibo_show_orbit_doodle", "Light", "Orbit Art", R.drawable.light_aibo_show_orbit_doodle),
        DsIllustrationItem("light_aibo_show_orbit_dropbox", "Light", "Orbit Art", R.drawable.light_aibo_show_orbit_dropbox),
        DsIllustrationItem("light_aibo_show_orbit_spotify", "Light", "Orbit Art", R.drawable.light_aibo_show_orbit_spotify),
    )
}
