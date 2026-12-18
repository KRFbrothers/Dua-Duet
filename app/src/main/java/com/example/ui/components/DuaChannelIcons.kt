package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.DuaThemeTokens

enum class DuaChannelColorSwatch(
    val key: String,
    val label: String,
    val swatchColor: Color,
    val fillLight: Color,
    val fillDark: Color,
) {
    ROSE("rose", "Rose Pink", Color(0xFFEA709C), Color(0xFFF6C2D4), Color(0xFF5A2E3F)),
    BLUSH("blush", "Soft Blush", Color(0xFFEAC8C9), Color(0xFFF5DFDF), Color(0xFF4F3839)),
    SAND("sand", "Warm Sand", Color(0xFFE5C4A3), Color(0xFFF3E2D0), Color(0xFF4C3C2D)),
    CLAY("clay", "Terracotta Clay", Color(0xFFEC8652), Color(0xFFF7CCB3), Color(0xFF583320)),
    AMBER("amber", "Amber Gold", Color(0xFFDF9900), Color(0xFFF6DA9E), Color(0xFF503B14)),
    GREEN("green", "Leaf Green", Color(0xFF4CB04E), Color(0xFFC0E8C1), Color(0xFF234726)),
    MINT("mint", "Mint Teal", Color(0xFF3EBA88), Color(0xFFBDEBD7), Color(0xFF1F4737)),
    MIST("mist", "Cool Mist", Color(0xFFC3D1DD), Color(0xFFE2EBF2), Color(0xFF34414B)),
    BLUE("blue", "Sky Blue", Color(0xFF6BA6E3), Color(0xFFC4DFF8), Color(0xFF263E57)),
    LAVENDER("lavender", "Lavender", Color(0xFF9C93EA), Color(0xFFDAD6F9), Color(0xFF383459));

    companion object {
        fun fromKey(raw: String?): DuaChannelColorSwatch {
            val normalized = raw?.trim()?.lowercase()
            return entries.firstOrNull { it.key == normalized }
                ?: when (normalized) {
                    "pink" -> ROSE
                    "brown" -> SAND
                    "yellow" -> AMBER
                    "cyan" -> BLUE
                    "violet" -> LAVENDER
                    else -> BLUSH
                }
        }
    }
}

enum class DuaChannelIcon(val key: String, val label: String) {
    CHECK("check", "Checklist"),
    CALENDAR("calendar", "Calendar"),
    MAIL("mail", "Mail"),
    FINANCE("finance", "Finance"),
    ANALYTICS("analytics", "Analytics"),
    GLOBE("globe", "Web"),
    LOCATION("location", "Location"),
    HOME("home", "Home"),
    CUBE("cube", "3D Object"),
    MEDIA("media", "Media"),
    FOLDER("folder", "Folder"),
    WRITE("write", "Writing"),
    SEARCH("search", "Research"),
    HEART("heart", "Personal"),
    PEOPLE("people", "Team"),
    WORK("work", "Work"),
    BOOK("book", "Reading"),
    TRAVEL("travel", "Travel"),
    CAR("car", "Commute"),
    DINING("dining", "Dining"),
    SHOPPING("shopping", "Shopping"),
    GIFT("gift", "Gifts"),
    GROWTH("growth", "Growth"),
    MUSIC("music", "Music"),
    DESIGN("design", "Design"),
    BOLT("bolt", "Automation"),
    ANNOUNCE("announce", "Announcements"),
    HEALTH("health", "Health"),
    LEGAL("legal", "Legal"),
    VIDEO("video", "Video"),
    CODE("code", "Code");

    companion object {
        fun fromKey(raw: String?): DuaChannelIcon {
            val normalized = raw?.trim()?.lowercase()
            return entries.firstOrNull { it.key == normalized } ?: CHECK
        }
    }
}

/**
 * Renders one of the 31 duotone channel icons with a soft tinted interior fill from [colorKey]
 * and a crisp rounded stroke matching the @dua Warm Paper / Warm Charcoal ink palette.
 */
@Composable
fun DuaChannelDuotoneIcon(
    iconKey: String,
    colorKey: String,
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
    strokeColor: Color = DuaThemeTokens.colors.textPrimary,
    contentDescriptionText: String? = null,
) {
    val isDark = DuaThemeTokens.colors.isDark
    val icon = DuaChannelIcon.fromKey(iconKey)
    val swatch = DuaChannelColorSwatch.fromKey(colorKey)
    val fillColor = if (isDark) swatch.fillDark else swatch.fillLight

    val semanticsMod = if (contentDescriptionText != null) {
        Modifier.semantics { contentDescription = contentDescriptionText }
    } else {
        Modifier
    }

    Canvas(
        modifier = modifier
            .size(size)
            .then(semanticsMod)
    ) {
        drawDuotoneChannelIcon(
            icon = icon,
            fillColor = fillColor,
            strokeColor = strokeColor,
        )
    }
}
