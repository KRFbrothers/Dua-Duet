package com.example.ui.theme

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Shape radii, border constants, and gradient brushes derived from shapes.css.
 */
object DuaShapeTokens {
    val activityRowRadius = 10.dp       // .aibo-activity-row-ground
    val shortcutBackgroundLight = Neutral100 // #F5F5F5 (.aibo-shortcut-background)
    val codeBlockRadius = 6.dp          // .bg-ccr-code-block
    val progressRadius = 5.dp           // .glance-progress-horizontal
    val editTextBorderRadius = 4.dp     // .sentry-edit-text-border
    val editTextBorderColor = Color(0xFFAAAAAA)
    val editTextPadding = 8.dp
}

object DuaGradients {
    private fun diagonal135(colors: List<Color>, stops: List<Float>? = null): Brush =
        if (stops != null && stops.size == colors.size) {
            Brush.linearGradient(
                colorStops = stops.zip(colors).toTypedArray(),
                start = Offset.Zero,
                end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
            )
        } else {
            Brush.linearGradient(
                colors = colors,
                start = Offset.Zero,
                end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
            )
        }

    // .aibo-show-claude-app-icon--0
    val brandClayTile: Brush = diagonal135(listOf(Color(0xFFDC6038), BrandClay))

    // .aibo-show-app-icon--0
    val warmAppIcon: Brush = diagonal135(
        colors = listOf(
            Color(0xFFE2B08E),
            Color(0xFFD49470),
            Color(0xFFBE6F4F),
            Color(0xFF9A4B33),
        ),
        stops = listOf(0f, 0.55f, 0.85f, 1f),
    )

    // .aibo-link-mark-chrome--0..2
    val linkMarkChromeGreen: Brush = diagonal135(listOf(Color(0xFF1E8E3E), Color(0xFF34A853)))
    val linkMarkChromeYellow: Brush = diagonal135(listOf(Color(0xFFFCC934), Color(0xFFFBBC04)))
    val linkMarkChromeRed: Brush = diagonal135(listOf(Color(0xFFD93025), Color(0xFFEA4335)))

    // .aibo-link-mark-outlook--0..1
    val linkMarkOutlookLight: Brush = diagonal135(listOf(Color(0xFF35B8F1), Color(0xFF28A8EA)))
    val linkMarkOutlookDeep: Brush = diagonal135(
        colors = listOf(Color(0xFF1784D9), Color(0xFF107AD5), Color(0xFF0A63C9)),
        stops = listOf(0f, 0.5f, 1f),
    )

    // .aibo-pay-brand-jcb--0..2
    val payBrandGreen: Brush = diagonal135(listOf(Color(0xFF007B40), Color(0xFF55B330)))
    val payBrandBlue: Brush = diagonal135(listOf(Color(0xFF1D2970), Color(0xFF006DBA)))
    val payBrandCrimson: Brush = diagonal135(listOf(Color(0xFF6E2B2F), Color(0xFFE30138)))
}
