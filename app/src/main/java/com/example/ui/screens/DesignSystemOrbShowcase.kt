package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.DuaBadge
import com.example.ui.components.DuaCard
import com.example.ui.components.DuaOrbMorphMode
import com.example.ui.components.DuaOrbTelemetry
import com.example.ui.components.DuaSmartOrbState
import com.example.ui.components.DuaSmartPillFab
import com.example.ui.components.DuaTone
import com.example.ui.components.DuaWaveFoldOrb
import com.example.ui.theme.DuaThemeTokens
import com.example.ui.theme.DuaTypeScale
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DuaOrbStudioShowcaseCard() {
    val colors = DuaThemeTokens.colors
    var orbState by remember { mutableStateOf(DuaSmartOrbState.IDLE) }
    var morphMode by remember { mutableStateOf(DuaOrbMorphMode.AUTO_LOOP) }
    var isCollapsed by remember { mutableStateOf(false) }
    var pendingApprovals by remember { mutableIntStateOf(1) }
    var telemetry by remember { mutableStateOf(DuaOrbTelemetry()) }
    var lastEvent by remember { mutableStateOf("Tap orb to cycle state · Hold pill 450ms for Voice") }

    DuaCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "DuaSmartPillFab · Wave-Fold Orb",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                )
                Text(
                    text = "180-dot Sphere ↔ 3D Wave Fold · 450ms Hold-to-Voice · Brand Clay",
                    style = DuaTypeScale.xs,
                    color = colors.textSecondary,
                )
            }
            DuaBadge(text = "AA", tone = DuaTone.INFO)
        }

        // Live Orb Stage + Smart Pill Stage
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = colors.surfaceMuted,
            border = BorderStroke(1.dp, colors.hairlineBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(144.dp)
                        .clip(CircleShape)
                        .clickable {
                            val values = DuaSmartOrbState.entries
                            orbState = values[(values.indexOf(orbState) + 1) % values.size]
                            lastEvent = "Orb tapped → ${orbState.label}"
                        }
                        .testTag("ds_orb_zoom_stage"),
                    contentAlignment = Alignment.Center,
                ) {
                    DuaWaveFoldOrb(
                        orbSize = 144.dp,
                        state = orbState,
                        morphMode = morphMode,
                        showAmbientHalo = true,
                        showApprovalBadge = true,
                        onTelemetryUpdate = { telemetry = it },
                        contentDescriptionText = "Wave-Fold Orb preview. Tap to cycle state",
                    )
                }

                // Live Telemetry & Morph Meter
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Sphere ↔ Wave Fold",
                            style = DuaTypeScale.xs,
                            color = colors.textSecondary,
                        )
                        Text(
                            text = String.format(
                                Locale.US,
                                "%d%% · phase %.2f rad",
                                telemetry.foldPercent,
                                telemetry.phaseRad,
                            ),
                            style = DuaTypeScale.xs.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = colors.textPrimary,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(colors.hairlineBorder),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((telemetry.foldPercent / 100f).coerceIn(0.02f, 1f))
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            Color(0xFFB84E2C),
                                            Color(0xFFD97757),
                                            Color(0xFFFFA359),
                                        )
                                    )
                                ),
                        )
                    }
                }

                // Live Smart Pill / Collapsed 66dp Orb Interactive Preview
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    DuaSmartPillFab(
                        state = orbState,
                        pendingApprovals = pendingApprovals,
                        isCollapsed = isCollapsed,
                        morphMode = morphMode,
                        onTap = {
                            lastEvent = "Tap → ${orbState.label} (${if (isCollapsed) "66dp Orb" else "Pill"})"
                        },
                        onLongPressVoice = {
                            orbState = DuaSmartOrbState.VOICE
                            lastEvent = "Hold 450ms → Voice Live"
                        },
                        onHoldCancelled = {
                            lastEvent = "Drag > 8dp cancelled hold"
                        },
                        testTagName = "ds_smart_pill_preview",
                    )
                }

                Text(
                    text = lastEvent,
                    style = DuaTypeScale.xs,
                    color = colors.accentBrandText,
                )
            }
        }

        // State Selector
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "STATE",
                style = DuaTypeScale.xs.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textSecondary,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DuaSmartOrbState.entries.forEach { st ->
                    StudioOptionPill(
                        label = st.label,
                        selected = orbState == st,
                        onClick = {
                            orbState = st
                            lastEvent = "State → ${st.label}"
                        },
                    )
                }
            }
        }

        // Morph Mode Selector
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "MORPH POSE",
                style = DuaTypeScale.xs.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textSecondary,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DuaOrbMorphMode.entries.forEach { mode ->
                    StudioOptionPill(
                        label = mode.label,
                        selected = morphMode == mode,
                        onClick = {
                            morphMode = mode
                            lastEvent = "Morph → ${mode.label}"
                        },
                    )
                }
            }
        }

        // Form & Approvals Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StudioOptionPill(
                    label = "Pill",
                    selected = !isCollapsed,
                    onClick = { isCollapsed = false },
                )
                StudioOptionPill(
                    label = "66dp Orb",
                    selected = isCollapsed,
                    onClick = { isCollapsed = true },
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Surface(
                    onClick = {
                        pendingApprovals = (pendingApprovals - 1).coerceAtLeast(1)
                        orbState = DuaSmartOrbState.APPROVAL
                    },
                    shape = CircleShape,
                    color = colors.surfaceMuted,
                    border = BorderStroke(1.dp, colors.hairlineBorder),
                    modifier = Modifier
                        .size(48.dp)
                        .semantics { contentDescription = "Decrease pending approvals" },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Remove, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                    }
                }
                Text(
                    text = "$pendingApprovals",
                    style = DuaTypeScale.sm.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                Surface(
                    onClick = {
                        pendingApprovals = (pendingApprovals + 1).coerceAtMost(5)
                        orbState = DuaSmartOrbState.APPROVAL
                    },
                    shape = CircleShape,
                    color = colors.surfaceMuted,
                    border = BorderStroke(1.dp, colors.hairlineBorder),
                    modifier = Modifier
                        .size(48.dp)
                        .semantics { contentDescription = "Increase pending approvals" },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioOptionPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = DuaThemeTokens.colors
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) colors.textPrimary else colors.surfaceMuted,
        border = BorderStroke(1.dp, if (selected) colors.textPrimary else colors.hairlineBorder),
        modifier = Modifier.height(48.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 14.dp),
        ) {
            Text(
                text = label,
                style = DuaTypeScale.xs.copy(fontWeight = FontWeight.SemiBold),
                color = if (selected) colors.canvasBg else colors.textPrimary,
            )
        }
    }
}
