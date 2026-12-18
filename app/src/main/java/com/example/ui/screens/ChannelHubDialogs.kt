package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.Channel
import com.example.data.SpaceArtifact
import com.example.ui.components.DuaChannelColorSwatch
import com.example.ui.components.DuaChannelDuotoneIcon
import com.example.ui.components.DuaChannelIcon
import com.example.ui.theme.AnthropicSerifFontFamily
import com.example.ui.theme.DuaThemeTokens

data class ChannelPluginSpec(
    val key: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val suggested: Boolean = false,
)

val ChannelPluginCatalog = listOf(
    ChannelPluginSpec(
        key = "files_docs",
        title = "Files and docs",
        subtitle = "Read & search Memory Space deliverables",
        icon = Icons.Outlined.FolderOpen,
    ),
    ChannelPluginSpec(
        key = "mail",
        title = "Mail",
        subtitle = "Reference thread summaries and drafts",
        icon = Icons.Outlined.MailOutline,
    ),
    ChannelPluginSpec(
        key = "calendar",
        title = "Calendar",
        subtitle = "Pull upcoming milestones and deadlines",
        icon = Icons.Outlined.CalendarMonth,
    ),
    ChannelPluginSpec(
        key = "team_chat",
        title = "Team chat",
        subtitle = "Sync agent run handoffs across channels",
        icon = Icons.Outlined.Forum,
    ),
    ChannelPluginSpec(
        key = "notion",
        title = "Notion",
        subtitle = "Sync project briefs and specs",
        icon = Icons.Outlined.Description,
        suggested = true,
    ),
    ChannelPluginSpec(
        key = "linear",
        title = "Linear",
        subtitle = "Link sprint issues and blockers",
        icon = Icons.Outlined.Tune,
        suggested = true,
    ),
    ChannelPluginSpec(
        key = "github",
        title = "GitHub",
        subtitle = "Inspect PR status and release tags",
        icon = Icons.Outlined.Code,
        suggested = true,
    ),
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditChannelDialog(
    channel: Channel,
    onDismiss: () -> Unit,
    onSave: (name: String, subtitle: String, colorKey: String, iconKey: String) -> Unit,
) {
    val colors = DuaThemeTokens.colors
    var name by rememberSaveable(channel.id) { mutableStateOf(channel.name) }
    var purpose by rememberSaveable(channel.id) { mutableStateOf(channel.subtitle) }
    var selectedIconKey by rememberSaveable(channel.id) {
        mutableStateOf(channel.iconKey.ifBlank { DuaChannelIcon.CHECK.key })
    }
    var selectedColorKey by rememberSaveable(channel.id) {
        mutableStateOf(DuaChannelColorSwatch.fromKey(channel.badgeColor).key)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = colors.surfaceCard,
            border = BorderStroke(1.dp, colors.hairlineBorder),
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp)
                .widthIn(max = 420.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 22.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = "Edit channel",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                )

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    DuaChannelDuotoneIcon(
                        iconKey = selectedIconKey,
                        colorKey = selectedColorKey,
                        size = 44.dp,
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Name",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                        color = colors.textPrimary,
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = { if (!channel.rootChannel) name = it },
                        readOnly = channel.rootChannel,
                        placeholder = { Text("Channel name", color = colors.textSubtle) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.accentPrimary,
                            unfocusedBorderColor = colors.hairlineBorder,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_channel_name_input"),
                    )
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    DuaChannelIcon.entries.forEach { icon ->
                        val selected = icon.key == selectedIconKey
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .then(
                                    if (selected) {
                                        Modifier.border(
                                            width = 2.dp,
                                            color = colors.textPrimary,
                                            shape = RoundedCornerShape(14.dp),
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable(role = Role.RadioButton) { selectedIconKey = icon.key }
                                .semantics {
                                    this.selected = selected
                                    contentDescription = "${icon.label} icon"
                                }
                                .testTag("edit_channel_icon_${icon.key}"),
                            contentAlignment = Alignment.Center,
                        ) {
                            DuaChannelDuotoneIcon(
                                iconKey = icon.key,
                                colorKey = selectedColorKey,
                                size = 28.dp,
                            )
                        }
                    }
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DuaChannelColorSwatch.entries.forEach { swatch ->
                        val selected = swatch.key == selectedColorKey
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(role = Role.RadioButton) { selectedColorKey = swatch.key }
                                .semantics {
                                    this.selected = selected
                                    contentDescription = "${swatch.label} color"
                                }
                                .testTag("edit_channel_color_${swatch.key}"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .then(
                                        if (selected) {
                                            Modifier
                                                .border(2.dp, colors.textPrimary, CircleShape)
                                                .padding(3.dp)
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .background(swatch.swatchColor, CircleShape),
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Purpose",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                        color = colors.textPrimary,
                    )
                    OutlinedTextField(
                        value = purpose,
                        onValueChange = { purpose = it },
                        placeholder = { Text("What should Dua know about this channel?", color = colors.textSubtle) },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.accentPrimary,
                            unfocusedBorderColor = colors.hairlineBorder,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_channel_purpose_input"),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, colors.hairlineBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("edit_channel_cancel_button"),
                    ) {
                        Text("Cancel", color = colors.textPrimary)
                    }
                    Button(
                        onClick = {
                            onSave(name.trim(), purpose.trim(), selectedColorKey, selectedIconKey)
                        },
                        enabled = name.isNotBlank(),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accentPrimary,
                            contentColor = colors.onAccentPrimary,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("edit_channel_save_button"),
                    ) {
                        Text("Save", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
fun ChannelInstructionsDialog(
    channelName: String,
    initialInstructions: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    val colors = DuaThemeTokens.colors
    var instructions by rememberSaveable(channelName) { mutableStateOf(initialInstructions) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = colors.surfaceCard,
            border = BorderStroke(1.dp, colors.hairlineBorder),
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .widthIn(max = 420.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = "Instructions for #$channelName",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                )
                Text(
                    text = "Channel guidelines and focus context sent with every Gemini 4 Carbon run in this channel.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
                OutlinedTextField(
                    value = instructions,
                    onValueChange = { instructions = it },
                    placeholder = {
                        Text(
                            "e.g. Keep summaries concise, highlight engineering blockers, and link deliverables in Space.",
                            color = colors.textSubtle,
                        )
                    },
                    minLines = 4,
                    maxLines = 7,
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accentPrimary,
                        unfocusedBorderColor = colors.hairlineBorder,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("channel_instructions_input"),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, colors.hairlineBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("channel_instructions_cancel"),
                    ) {
                        Text("Cancel", color = colors.textPrimary)
                    }
                    Button(
                        onClick = { onSave(instructions.trim()) },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accentPrimary,
                            contentColor = colors.onAccentPrimary,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("channel_instructions_save"),
                    ) {
                        Text("Save", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChannelPluginsBottomSheet(
    channelName: String,
    enabledPlugins: Set<String>,
    onTogglePlugin: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = DuaThemeTokens.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val workspacePlugins = remember { ChannelPluginCatalog.filter { !it.suggested } }
    val suggestedPlugins = remember { ChannelPluginCatalog.filter { it.suggested } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.canvasBg,
        contentColor = colors.textPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        modifier = Modifier.testTag("channel_plugins_sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Plugins",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "Sources & tools active in #$channelName",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.semantics { contentDescription = "Close plugins sheet" },
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = null, tint = colors.textSecondary)
                }
            }

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.surfaceCard,
                border = BorderStroke(1.dp, colors.hairlineBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    workspacePlugins.forEachIndexed { idx, spec ->
                        ChannelPluginRow(
                            spec = spec,
                            checked = spec.key in enabledPlugins,
                            onToggle = { onTogglePlugin(spec.key) },
                        )
                        if (idx < workspacePlugins.lastIndex) {
                            HorizontalDivider(color = colors.hairlineBorder, thickness = 0.75.dp)
                        }
                    }
                }
            }

            Text(
                text = "Suggested integrations",
                style = MaterialTheme.typography.labelLarge,
                color = colors.textSecondary,
                modifier = Modifier.padding(top = 4.dp, start = 4.dp),
            )

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.surfaceCard,
                border = BorderStroke(1.dp, colors.hairlineBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    suggestedPlugins.forEachIndexed { idx, spec ->
                        ChannelPluginRow(
                            spec = spec,
                            checked = spec.key in enabledPlugins,
                            onToggle = { onTogglePlugin(spec.key) },
                        )
                        if (idx < suggestedPlugins.lastIndex) {
                            HorizontalDivider(color = colors.hairlineBorder, thickness = 0.75.dp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChannelPluginRow(
    spec: ChannelPluginSpec,
    checked: Boolean,
    onToggle: () -> Unit,
) {
    val colors = DuaThemeTokens.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(role = Role.Switch, onClick = onToggle)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("channel_plugin_${spec.key}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            shape = CircleShape,
            color = if (checked) colors.accentSoft else colors.surfaceMuted,
            modifier = Modifier.size(38.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = spec.icon,
                    contentDescription = null,
                    tint = if (checked) colors.accentBrandText else colors.textSecondary,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = spec.title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = colors.textPrimary,
            )
            Text(
                text = spec.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = { onToggle() },
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.onAccentPrimary,
                checkedTrackColor = colors.accentPrimary,
            ),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChannelArtifactPreviewSheet(
    artifact: SpaceArtifact,
    onAskInChat: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = DuaThemeTokens.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.canvasBg,
        contentColor = colors.textPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        modifier = Modifier.testTag("channel_artifact_preview_sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = colors.accentSoft,
                ) {
                    Text(
                        text = "${artifact.kind} · ${artifact.sourceTag}",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.accentBrandText,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.semantics { contentDescription = "Close deliverable preview" },
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = null, tint = colors.textSecondary)
                }
            }

            Text(
                text = artifact.title,
                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = AnthropicSerifFontFamily),
                color = colors.textPrimary,
            )

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colors.surfaceCard,
                border = BorderStroke(1.dp, colors.hairlineBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = artifact.summary.ifBlank { "Deliverable saved to Dua Space." },
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.textPrimary,
                    modifier = Modifier.padding(16.dp),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, colors.hairlineBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                ) {
                    Text("Close", color = colors.textPrimary)
                }
                Button(
                    onClick = {
                        onAskInChat("Review and expand on deliverable \"${artifact.title}\".")
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accentPrimary,
                        contentColor = colors.onAccentPrimary,
                    ),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(48.dp),
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Discuss in chat")
                }
            }
        }
    }
}
