package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Channel
import com.example.ui.components.DuaChannelDuotoneIcon
import com.example.ui.components.DuaWaveLogo
import com.example.ui.components.resolveTileColor
import com.example.ui.theme.DuaThemeTokens
import com.example.ui.theme.OnAccentWhite
import com.example.ui.theme.TileInk

@Composable
fun ChannelsDrawerSheet(
    channels: List<Channel>,
    activeChannelId: String,
    onSelectChannel: (String) -> Unit,
    onCreateChannel: (name: String, subtitle: String, color: String, iconKey: String) -> Unit,
    onOpenAgents: () -> Unit,
    onOpenAgentTeams: () -> Unit,
    onOpenAutomations: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenSpace: () -> Unit,
    onOpenComputer: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenChat: () -> Unit,
) {
    val colors = DuaThemeTokens.colors
    var showNewChannelDialog by remember { mutableStateOf(false) }
    var channelsExpanded by rememberSaveable { mutableStateOf(true) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (channelsExpanded) 180f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "channels_expand_chevron",
    )

    val rootChannel = channels.firstOrNull { it.rootChannel } ?: channels.firstOrNull()
    val subChannels = channels.filter { it.id != rootChannel?.id }

    ModalDrawerSheet(
        drawerContainerColor = colors.canvasBg,
        drawerContentColor = colors.textPrimary,
        modifier = Modifier.widthIn(min = 264.dp, max = 320.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 16.dp),
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                DuaWaveLogo(size = 36.dp, iconSize = 18.dp)
                Text(
                    text = "Dua",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                )
            }

            HorizontalDivider(color = colors.hairlineBorder)
            Spacer(modifier = Modifier.height(14.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item(key = "channels_tree") {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        if (rootChannel != null) {
                            val selected = rootChannel.id == activeChannelId
                            Surface(
                                onClick = { channelsExpanded = !channelsExpanded },
                                shape = RoundedCornerShape(22.dp),
                                color = colors.surfaceMuted,
                                border = if (selected) {
                                    BorderStroke(1.dp, colors.textPrimary.copy(alpha = 0.55f))
                                } else {
                                    BorderStroke(1.dp, colors.hairlineBorder)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("drawer_channel_${rootChannel.id}")
                                    .semantics {
                                        contentDescription = if (channelsExpanded) {
                                            "${rootChannel.name}, expanded. Tap to hide ${subChannels.size} channels"
                                        } else {
                                            "${rootChannel.name}, collapsed. Tap to show ${subChannels.size} channels"
                                        }
                                    },
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = resolveTileColor(rootChannel.badgeColor),
                                        modifier = Modifier.size(34.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Outlined.Layers,
                                                contentDescription = null,
                                                tint = OnAccentWhite,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = rootChannel.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = if (channelsExpanded) {
                                                rootChannel.subtitle.ifBlank { "Your main channel" }
                                            } else {
                                                "${subChannels.size} channels hidden"
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    IconButton(
                                        onClick = { onSelectChannel(rootChannel.id) },
                                        modifier = Modifier.testTag("drawer_open_${rootChannel.id}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.ChatBubbleOutline,
                                            contentDescription = "Open ${rootChannel.name} chat",
                                            tint = if (selected) colors.accentBrandText else colors.textSecondary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.ExpandMore,
                                        contentDescription = null,
                                        tint = colors.textPrimary,
                                        modifier = Modifier
                                            .size(22.dp)
                                            .rotate(chevronRotation),
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = channelsExpanded,
                            enter = expandVertically(
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            ) + fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)),
                            exit = shrinkVertically(
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            ) + fadeOut(animationSpec = spring(stiffness = Spring.StiffnessMedium)),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = if (rootChannel != null) 8.dp else 0.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                subChannels.forEach { channel ->
                                    val selected = channel.id == activeChannelId
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(IntrinsicSize.Min),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        ChannelBranchConnector(
                                            lineColor = colors.hairlineBorder,
                                            isLast = false,
                                        )
                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .minimumInteractiveComponentSize()
                                                .clip(RoundedCornerShape(18.dp))
                                                .background(if (selected) colors.surfaceMuted else Color.Transparent)
                                                .border(
                                                    width = if (selected) 1.dp else 0.dp,
                                                    color = if (selected) colors.textPrimary.copy(alpha = 0.45f) else Color.Transparent,
                                                    shape = RoundedCornerShape(18.dp),
                                                )
                                                .clickable(role = Role.Tab) { onSelectChannel(channel.id) }
                                                .padding(horizontal = 10.dp, vertical = 10.dp)
                                                .testTag("drawer_channel_${channel.id}"),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        ) {
                                            val tileColor = resolveTileColor(channel.badgeColor)
                                            if (channel.iconKey.isNotBlank()) {
                                                Surface(
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = colors.surfaceCard,
                                                    border = BorderStroke(1.dp, colors.hairlineBorder),
                                                    modifier = Modifier.size(34.dp),
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        DuaChannelDuotoneIcon(
                                                            iconKey = channel.iconKey,
                                                            colorKey = channel.badgeColor,
                                                            size = 22.dp,
                                                        )
                                                    }
                                                }
                                            } else {
                                                val iconVec = when (channel.badgeColor) {
                                                    "yellow" -> Icons.Outlined.Hub
                                                    "pink" -> Icons.Outlined.Bolt
                                                    "mint" -> Icons.Outlined.TaskAlt
                                                    else -> Icons.Outlined.SmartToy
                                                }
                                                Surface(
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = if (channel.badgeColor == "clay") colors.surfaceMuted else tileColor,
                                                    border = if (channel.badgeColor == "clay") BorderStroke(1.dp, colors.hairlineBorder) else null,
                                                    modifier = Modifier.size(34.dp),
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(
                                                            imageVector = iconVec,
                                                            contentDescription = null,
                                                            tint = if (channel.badgeColor == "pink") OnAccentWhite else TileInk,
                                                            modifier = Modifier.size(18.dp),
                                                        )
                                                    }
                                                }
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = channel.name,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = colors.textPrimary,
                                                )
                                                if (channel.subtitle.isNotBlank()) {
                                                    Text(
                                                        text = channel.subtitle,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = colors.textSecondary,
                                                        maxLines = 1,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Min),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    ChannelBranchConnector(
                                        lineColor = colors.hairlineBorder,
                                        isLast = true,
                                    )
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .clip(CircleShape)
                                            .clickable(role = Role.Button) { showNewChannelDialog = true }
                                            .padding(horizontal = 12.dp, vertical = 12.dp)
                                            .testTag("drawer_new_channel_button"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = null,
                                            tint = colors.accentBrandText,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Text(
                                            text = "New channel",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = colors.textPrimary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "workspace_destinations") {
                    Column(
                        modifier = Modifier.padding(top = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        HorizontalDivider(color = colors.hairlineBorder, modifier = Modifier.padding(bottom = 8.dp))
                        DrawerDestinationRow(
                            icon = Icons.Outlined.SmartToy,
                            label = "Agents",
                            testTag = "drawer_agents_item",
                            onClick = onOpenAgents,
                        )
                        DrawerDestinationRow(
                            icon = Icons.Outlined.Group,
                            label = "Agent Teams",
                            testTag = "drawer_agent_teams_item",
                            onClick = onOpenAgentTeams,
                        )
                        DrawerDestinationRow(
                            icon = Icons.Outlined.Bolt,
                            label = "Workflow Builder",
                            testTag = "drawer_automations_item",
                            onClick = onOpenAutomations,
                        )
                        DrawerDestinationRow(
                            icon = Icons.Outlined.Insights,
                            label = "Agent Telemetry",
                            testTag = "drawer_analytics_item",
                            onClick = onOpenAnalytics,
                        )
                        DrawerDestinationRow(
                            icon = Icons.Outlined.Layers,
                            label = "Space",
                            testTag = "drawer_space_item",
                            onClick = onOpenSpace,
                        )
                        DrawerDestinationRow(
                            icon = Icons.Outlined.Computer,
                            label = "Computer",
                            testTag = "drawer_computer_item",
                            onClick = onOpenComputer,
                        )
                    }
                }
            }

            // Bottom Drawer Bar: Settings + Customize Appearance + Chat Pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        onClick = onOpenSettings,
                        shape = CircleShape,
                        color = colors.surfaceCard,
                        border = BorderStroke(1.dp, colors.hairlineBorder),
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("drawer_settings_button")
                            .semantics { contentDescription = "Open Settings" },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = null,
                                tint = colors.textPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    Surface(
                        onClick = onOpenAppearance,
                        shape = CircleShape,
                        color = colors.surfaceCard,
                        border = BorderStroke(1.dp, colors.hairlineBorder),
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("drawer_appearance_button")
                            .semantics { contentDescription = "Customize workspace appearance" },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Palette,
                                contentDescription = null,
                                tint = colors.accentBrandText,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }

                Button(
                    onClick = onOpenChat,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accentPrimary,
                        contentColor = colors.onAccentPrimary,
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("drawer_chat_pill"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.EditNote,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Chat",
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
        }
    }

    if (showNewChannelDialog) {
        NewChannelDialog(
            onDismiss = { showNewChannelDialog = false },
            onConfirm = { name, subtitle, color, iconKey ->
                showNewChannelDialog = false
                onCreateChannel(name, subtitle, color, iconKey)
            },
        )
    }
}

@Composable
private fun DrawerDestinationRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    testTag: String,
    onClick: () -> Unit,
) {
    val colors = DuaThemeTokens.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(18.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = colors.surfaceMuted,
            border = BorderStroke(1.dp, colors.hairlineBorder),
            modifier = Modifier.size(34.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.textPrimary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary,
        )
    }
}

@Composable
private fun ChannelBranchConnector(
    lineColor: Color,
    isLast: Boolean,
) {
    Canvas(
        modifier = Modifier
            .width(22.dp)
            .fillMaxHeight()
    ) {
        val strokePx = 1.5.dp.toPx()
        val x = size.width * 0.45f
        val midY = size.height * 0.5f
        if (!isLast) {
            drawLine(
                color = lineColor,
                start = Offset(x, 0f),
                end = Offset(x, size.height),
                strokeWidth = strokePx,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = lineColor,
                start = Offset(x, midY),
                end = Offset(size.width, midY),
                strokeWidth = strokePx,
                cap = StrokeCap.Round,
            )
        } else {
            val corner = 6.dp.toPx()
            val path = Path().apply {
                moveTo(x, 0f)
                lineTo(x, (midY - corner).coerceAtLeast(0f))
                quadraticTo(x, midY, x + corner, midY)
                lineTo(size.width, midY)
            }
            drawPath(
                path = path,
                color = lineColor,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
        }
    }
}
