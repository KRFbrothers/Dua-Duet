package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.SettingsSuggest
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.DuaAccentPreset
import com.example.ui.theme.DuaThemeTokens
import com.example.ui.theme.JetBrainsMonoFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkspaceAppearanceModal(
    appearanceMode: String,
    accentColor: String,
    onSelectAppearanceMode: (String) -> Unit,
    onSelectAccentColor: (String) -> Unit,
    onResetDefault: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = DuaThemeTokens.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val selectedPreset = DuaAccentPreset.fromKey(accentColor)
    val systemDark = isSystemInDarkTheme()
    val effectiveDark = when (appearanceMode.lowercase()) {
        "dark" -> true
        "light" -> false
        else -> systemDark
    }
    val isCustomized = !appearanceMode.equals("system", ignoreCase = true) ||
        selectedPreset != DuaAccentPreset.CLAY

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surfaceCard,
        contentColor = colors.textPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.accentSoft,
                        modifier = Modifier.size(44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Palette,
                                contentDescription = null,
                                tint = colors.accentBrandText,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    Column(
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = "Workspace Appearance",
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "Customize theme mode & Dua accent palette",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Surface(
                    onClick = onDismiss,
                    shape = CircleShape,
                    color = Color.Transparent,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("appearance_modal_close")
                        .semantics { contentDescription = "Close appearance settings" },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            // Live Workspace Preview Card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.canvasBg,
                border = BorderStroke(1.dp, colors.hairlineBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("appearance_live_preview"),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(colors.accentPrimary),
                                contentAlignment = Alignment.Center,
                            ) {
                                Canvas(modifier = Modifier.size(14.dp)) {
                                    val w = size.width
                                    val h = size.height
                                    val path = Path().apply {
                                        moveTo(w * 0.12f, h * 0.50f)
                                        cubicTo(w * 0.28f, h * 0.26f, w * 0.42f, h * 0.26f, w * 0.52f, h * 0.50f)
                                        cubicTo(w * 0.62f, h * 0.74f, w * 0.76f, h * 0.74f, w * 0.88f, h * 0.44f)
                                    }
                                    drawPath(
                                        path = path,
                                        color = colors.onAccentPrimary,
                                        style = Stroke(
                                            width = w * 0.14f,
                                            cap = StrokeCap.Round,
                                            join = StrokeJoin.Round,
                                        ),
                                    )
                                }
                            }
                            Text(
                                text = "Dua Workspace",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.textPrimary,
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = colors.surfaceCard,
                            border = BorderStroke(1.dp, colors.hairlineBorder),
                        ) {
                            Text(
                                text = "${selectedPreset.displayName} · ${if (effectiveDark) "Dark" else "Light"}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = colors.accentBrandText,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = colors.userBubbleBg,
                        ) {
                            Text(
                                text = "Synthesize sprint actions & memory links",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = colors.surfaceCard,
                            border = BorderStroke(1.dp, colors.hairlineBorder),
                        ) {
                            Text(
                                text = selectedPreset.tokenTag,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = colors.textSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = colors.accentPrimary,
                        ) {
                            Text(
                                text = "Active Accent",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.onAccentPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }

            // Theme Mode Section
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "THEME MODE",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textSecondary,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ThemeModeOptionCard(
                        label = "Light",
                        icon = Icons.Outlined.LightMode,
                        selected = appearanceMode.equals("light", ignoreCase = true),
                        testTag = "appearance_mode_light",
                        onClick = { onSelectAppearanceMode("light") },
                        modifier = Modifier.weight(1f),
                    )
                    ThemeModeOptionCard(
                        label = "Dark",
                        icon = Icons.Outlined.DarkMode,
                        selected = appearanceMode.equals("dark", ignoreCase = true),
                        testTag = "appearance_mode_dark",
                        onClick = { onSelectAppearanceMode("dark") },
                        modifier = Modifier.weight(1f),
                    )
                    ThemeModeOptionCard(
                        label = "System",
                        icon = Icons.Outlined.SettingsSuggest,
                        selected = !appearanceMode.equals("light", ignoreCase = true) &&
                            !appearanceMode.equals("dark", ignoreCase = true),
                        testTag = "appearance_mode_system",
                        onClick = { onSelectAppearanceMode("system") },
                        modifier = Modifier.weight(1f),
                    )
                }

                // Quick Dark / Light Toggle Row
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.surfaceMuted,
                    border = BorderStroke(1.dp, colors.hairlineBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clickable(role = Role.Switch) {
                                onSelectAppearanceMode(if (effectiveDark) "light" else "dark")
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = "Dark mode",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.textPrimary,
                            )
                            Text(
                                text = if (appearanceMode.equals("system", ignoreCase = true)) {
                                    "Following device (${if (effectiveDark) "Dark" else "Light"})"
                                } else if (effectiveDark) {
                                    "Studio Ink surface (#141413)"
                                } else {
                                    "Warm Paper surface (#FAF9F5)"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary,
                            )
                        }
                        Switch(
                            checked = effectiveDark,
                            onCheckedChange = { checked ->
                                onSelectAppearanceMode(if (checked) "dark" else "light")
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = colors.onAccentPrimary,
                                checkedTrackColor = colors.accentPrimary,
                                uncheckedThumbColor = colors.surfaceCard,
                                uncheckedTrackColor = colors.chromeActive,
                            ),
                            modifier = Modifier
                                .testTag("appearance_dark_switch")
                                .semantics { contentDescription = "Toggle dark mode" },
                        )
                    }
                }
            }

            HorizontalDivider(color = colors.hairlineBorder)

            // Accent Color Selection Grid (Dua Design System Palette)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "ACCENT COLOR",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textSecondary,
                    )
                    Text(
                        text = "${selectedPreset.displayName} · ${selectedPreset.hexLabel}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = colors.accentBrandText,
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DuaAccentPreset.entries.chunked(4).forEach { rowPresets ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            rowPresets.forEach { preset ->
                                AccentSwatchCard(
                                    preset = preset,
                                    isDark = effectiveDark,
                                    selected = selectedPreset == preset,
                                    onClick = { onSelectAccentColor(preset.key) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            repeat(4 - rowPresets.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // Bottom Action Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = onResetDefault,
                    enabled = isCustomized,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("appearance_reset_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Reset")
                }

                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accentPrimary,
                        contentColor = colors.onAccentPrimary,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("appearance_done_button"),
                ) {
                    Text(
                        text = "Done",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemeModeOptionCard(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DuaThemeTokens.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) colors.accentSoft else colors.surfaceMuted,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) colors.accentPrimary else colors.hairlineBorder,
        ),
        modifier = modifier
            .height(68.dp)
            .testTag(testTag),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) colors.accentBrandText else colors.textSecondary,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                ),
                color = if (selected) colors.accentBrandText else colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AccentSwatchCard(
    preset: DuaAccentPreset,
    isDark: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DuaThemeTokens.colors
    val swatchFill = if (isDark) preset.darkPrimary else preset.lightPrimary
    val checkTint = if (isDark) preset.darkOnPrimary else preset.lightOnPrimary

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) colors.accentSoft else colors.surfaceMuted,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) colors.accentPrimary else colors.hairlineBorder,
        ),
        modifier = modifier
            .height(76.dp)
            .testTag("appearance_accent_${preset.key}")
            .semantics { contentDescription = "Select ${preset.displayName} accent color" },
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Surface(
                shape = CircleShape,
                color = swatchFill,
                border = BorderStroke(1.dp, colors.borderOnFill.copy(alpha = 0.35f)),
                modifier = Modifier.size(32.dp),
            ) {
                if (selected) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = checkTint,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = preset.displayName,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                ),
                color = if (selected) colors.accentBrandText else colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
