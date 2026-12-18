package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.Channel
import com.example.ui.theme.BrandClay
import com.example.ui.theme.DuaGradients
import com.example.ui.theme.DuaThemeTokens
import com.example.ui.theme.TileBrown
import com.example.ui.theme.TileCyan
import com.example.ui.theme.TileInk
import com.example.ui.theme.TileMint
import com.example.ui.theme.TilePink
import com.example.ui.theme.TileViolet
import com.example.ui.theme.TileYellow

enum class BottomNavTab {
    CHAT,
    TASKS,
    SPACE,
    AGENTS,
}

@Composable
fun DuaWaveLogo(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    iconSize: Dp = 16.dp,
) {
    val colors = DuaThemeTokens.colors
    val tileModifier = if (colors.accentKey == "clay") {
        modifier
            .size(size)
            .clip(CircleShape)
            .background(DuaGradients.brandClayTile)
    } else {
        modifier
            .size(size)
            .clip(CircleShape)
            .background(colors.accentPrimary)
    }
    Box(
        modifier = tileModifier,
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(iconSize)) {
            val w = this.size.width
            val h = this.size.height
            val path = Path().apply {
                moveTo(w * 0.12f, h * 0.50f)
                cubicTo(w * 0.28f, h * 0.26f, w * 0.42f, h * 0.26f, w * 0.52f, h * 0.50f)
                cubicTo(w * 0.62f, h * 0.74f, w * 0.76f, h * 0.74f, w * 0.88f, h * 0.44f)
            }
            drawPath(
                path = path,
                color = colors.onAccentPrimary,
                style = Stroke(
                    width = w * 0.13f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )
        }
    }
}

@Composable
fun DuaFloatingTopBar(
    userInitial: String,
    activeChannelName: String? = null,
    activeChannel: Channel? = null,
    isAiThinking: Boolean = false,
    showCenterBrand: Boolean = true,
    onMenuClick: () -> Unit,
    onBrandClick: () -> Unit,
    onChannelPillClick: (() -> Unit)? = null,
    onSearchClick: (() -> Unit)? = null,
    onGridClick: () -> Unit,
    onProfileClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DuaThemeTokens.colors
    val resolvedChannelName = activeChannel?.name?.ifBlank { activeChannelName.orEmpty() } ?: activeChannelName.orEmpty()
    val hasSubChannel = (activeChannel != null && !activeChannel.rootChannel) ||
        (resolvedChannelName.isNotBlank() && !resolvedChannelName.equals("Everything", ignoreCase = true))

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        colors.canvasBg,
                        colors.canvasBg.copy(alpha = 0.88f),
                        Color.Transparent,
                    )
                )
            )
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .align(Alignment.Center),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Left Menu Orb (48dp touch target)
            Surface(
                onClick = onMenuClick,
                shape = CircleShape,
                color = colors.chromeGlass,
                border = BorderStroke(1.dp, colors.hairlineBorder),
                shadowElevation = 3.dp,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("top_menu_button")
                    .semantics { contentDescription = "Open channels drawer" },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Menu,
                        contentDescription = null,
                        tint = colors.textPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                    if (hasSubChannel) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(colors.accentPrimary)
                        )
                    }
                }
            }

            // Center Brand Mark: live Wave-Fold Orb on Home/Everything, or clickable Channel Pill
            if (showCenterBrand) {
                Box(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (hasSubChannel) {
                        Surface(
                            onClick = { onChannelPillClick?.invoke() ?: onBrandClick() },
                            shape = CircleShape,
                            color = colors.chromeGlass,
                            border = BorderStroke(1.dp, colors.hairlineBorder),
                            shadowElevation = 4.dp,
                            modifier = Modifier
                                .height(48.dp)
                                .widthIn(max = 210.dp)
                                .testTag("top_channel_pill_button")
                                .semantics { contentDescription = "Open $resolvedChannelName channel hub" },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                DuaChannelDuotoneIcon(
                                    iconKey = activeChannel?.iconKey?.ifBlank { "check" } ?: "check",
                                    colorKey = activeChannel?.badgeColor?.ifBlank { "blush" } ?: "blush",
                                    size = 22.dp,
                                )
                                Text(
                                    text = resolvedChannelName,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    } else {
                        Surface(
                            onClick = onBrandClick,
                            shape = CircleShape,
                            color = colors.chromeGlass,
                            border = BorderStroke(1.dp, colors.hairlineBorder),
                            shadowElevation = 4.dp,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("top_brand_button")
                                .semantics { contentDescription = "Dua Home" },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                DuaWaveFoldOrb(
                                    orbSize = 34.dp,
                                    state = if (isAiThinking) DuaSmartOrbState.THINKING else DuaSmartOrbState.IDLE,
                                    showAmbientHalo = false,
                                    isCompact = true,
                                )
                            }
                        }
                    }
                }
            }

            // Right Capsule [Search? | Grid | Avatar]
            Surface(
                shape = CircleShape,
                color = colors.chromeGlass,
                border = BorderStroke(1.dp, colors.hairlineBorder),
                shadowElevation = 4.dp,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (onSearchClick != null) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(role = Role.Button, onClick = onSearchClick)
                                .testTag("top_search_button")
                                .semantics { contentDescription = "Search workspace and commands" },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = colors.textPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(role = Role.Button, onClick = onGridClick)
                            .testTag("top_grid_button")
                            .semantics { contentDescription = "Open Space" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.GridView,
                            contentDescription = null,
                            tint = colors.textPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(role = Role.Button, onClick = onProfileClick)
                            .testTag("top_profile_button")
                            .semantics { contentDescription = "Open Settings and Profile" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(TileMint)
                                .border(1.dp, colors.hairlineBorder, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = userInitial.take(1).uppercase().ifBlank { "D" },
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = TileInk,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DuaBottomNavigation(
    selectedTab: BottomNavTab,
    onSelectChat: () -> Unit,
    onSelectTasks: () -> Unit,
    onSelectSpace: () -> Unit,
    onOpenAgents: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DuaThemeTokens.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 600.dp)
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = CircleShape,
            color = colors.chromeGlass,
            border = BorderStroke(1.dp, colors.hairlineBorder),
            shadowElevation = 4.dp,
            modifier = Modifier
                .weight(1f)
                .height(58.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                BottomNavItem(
                    selected = selectedTab == BottomNavTab.CHAT,
                    icon = if (selectedTab == BottomNavTab.CHAT) Icons.Rounded.ChatBubble else Icons.Outlined.ChatBubbleOutline,
                    label = "Chat",
                    testTag = "nav_chat_tab",
                    onClick = onSelectChat,
                    modifier = Modifier.weight(1f),
                )
                BottomNavItem(
                    selected = selectedTab == BottomNavTab.TASKS,
                    icon = Icons.Outlined.Checklist,
                    label = "Tasks",
                    testTag = "nav_tasks_tab",
                    onClick = onSelectTasks,
                    modifier = Modifier.weight(1f),
                )
                BottomNavItem(
                    selected = selectedTab == BottomNavTab.SPACE,
                    icon = Icons.Outlined.Layers,
                    label = "Space",
                    testTag = "nav_space_tab",
                    onClick = onSelectSpace,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        val agentsSelected = selectedTab == BottomNavTab.AGENTS
        Surface(
            onClick = onOpenAgents,
            shape = CircleShape,
            color = if (agentsSelected) colors.accentSoft else colors.surfaceCard,
            border = BorderStroke(
                1.dp,
                if (agentsSelected) colors.accentPrimary.copy(alpha = 0.45f) else colors.hairlineBorder,
            ),
            shadowElevation = 4.dp,
            modifier = Modifier
                .size(58.dp)
                .testTag("nav_agents_orb")
                .semantics { contentDescription = "Open Agents" },
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Outlined.SmartToy,
                    contentDescription = null,
                    tint = if (agentsSelected) colors.accentBrandText else colors.textSecondary,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun BottomNavItem(
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DuaThemeTokens.colors
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(CircleShape)
            .background(if (selected) colors.chromeActive else Color.Transparent)
            .clickable(role = Role.Tab, onClick = onClick)
            .testTag(testTag)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) colors.textPrimary else colors.textSecondary,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
fun DuaComposerBar(
    text: String,
    onTextChange: (String) -> Unit,
    hint: String,
    isSending: Boolean,
    thinkingEnabled: Boolean,
    attachmentLabel: String?,
    onToggleThinking: () -> Unit,
    onAddAttachment: () -> Unit,
    onClearAttachment: () -> Unit,
    onVoiceDictation: () -> Unit,
    onSend: () -> Unit,
    onStop: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    leadingOrb: (@Composable () -> Unit)? = null,
    memoryContextBar: (@Composable () -> Unit)? = null,
) {
    val colors = DuaThemeTokens.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 600.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (memoryContextBar != null) {
            Box(
                modifier = Modifier.padding(start = if (leadingOrb != null) 70.dp else 4.dp),
            ) {
                memoryContextBar()
            }
        }

        if (!attachmentLabel.isNullOrBlank()) {
            Surface(
                shape = CircleShape,
                color = colors.accentSoft,
                border = BorderStroke(1.dp, colors.hairlineBorder),
                modifier = Modifier
                    .padding(start = if (leadingOrb != null) 70.dp else 4.dp)
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onClearAttachment)
                    .semantics { contentDescription = "Remove $attachmentLabel attachment" },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = attachmentLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.accentBrandText,
                    )
                    Text(
                        text = "×",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.accentBrandText,
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (leadingOrb != null) {
                leadingOrb()
            }

            Surface(
                shape = CircleShape,
                color = colors.chromeGlass,
                border = BorderStroke(1.dp, colors.hairlineBorder),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 58.dp),
            ) {
                val canSend = text.isNotBlank() || !attachmentLabel.isNullOrBlank()
                val showStop = isSending && onStop != null
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(role = Role.Button, onClick = onAddAttachment)
                            .testTag("composer_attach_button")
                            .semantics { contentDescription = "Add image attachment" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = colors.textPrimary,
                            modifier = Modifier.size(21.dp),
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(role = Role.Switch, onClick = onToggleThinking)
                            .testTag("composer_thinking_toggle")
                            .semantics {
                                contentDescription = if (thinkingEnabled) {
                                    "Thinking mode enabled"
                                } else {
                                    "Thinking mode disabled"
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(if (thinkingEnabled) colors.accentSoft else Color.Transparent),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = if (thinkingEnabled) colors.accentBrandText else colors.textSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (text.isEmpty()) {
                            Text(
                                text = hint,
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        BasicTextField(
                            value = text,
                            onValueChange = onTextChange,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.textPrimary),
                            cursorBrush = SolidColor(colors.accentPrimary),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(
                                onSend = {
                                    if (text.isNotBlank() && !isSending) onSend()
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("composer_text_input"),
                        )
                    }

                    if (canSend && !showStop) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(role = Role.Button, onClick = onVoiceDictation)
                                .testTag("composer_voice_button")
                                .semantics { contentDescription = "Dictate message" },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Mic,
                                contentDescription = null,
                                tint = colors.textPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(
                                enabled = showStop || !isSending,
                                role = Role.Button,
                                onClick = {
                                    when {
                                        showStop -> onStop.invoke()
                                        canSend -> onSend()
                                        else -> onVoiceDictation()
                                    }
                                },
                            )
                            .testTag(if (showStop) "composer_stop_button" else "composer_send_button")
                            .semantics {
                                contentDescription = when {
                                    showStop -> "Stop generating"
                                    canSend -> "Send message"
                                    else -> "Voice mode"
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        showStop -> colors.actionBlack
                                        canSend -> colors.accentPrimary
                                        else -> colors.actionBlack
                                    }
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = when {
                                    showStop -> Icons.Rounded.Stop
                                    canSend -> Icons.AutoMirrored.Rounded.Send
                                    else -> Icons.Rounded.GraphicEq
                                },
                                contentDescription = null,
                                tint = when {
                                    showStop -> colors.onAction
                                    canSend -> colors.onAccentPrimary
                                    else -> colors.onAction
                                },
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DuaSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    testTag: String,
    modifier: Modifier = Modifier,
    inputModifier: Modifier = Modifier,
) {
    val colors = DuaThemeTokens.colors
    Surface(
        shape = CircleShape,
        color = colors.surfaceMuted.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, colors.hairlineBorder),
        modifier = modifier.height(48.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = if (query.isNotEmpty()) 4.dp else 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(18.dp),
            )
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                    cursorBrush = SolidColor(colors.accentPrimary),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(inputModifier)
                        .testTag(testTag),
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.semantics { contentDescription = "Clear search" },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

fun resolveTileColor(badgeColor: String): Color {
    return when (badgeColor.lowercase()) {
        "yellow" -> TileYellow
        "pink" -> TilePink
        "mint" -> TileMint
        "cyan" -> TileCyan
        "violet" -> TileViolet
        "clay" -> BrandClay
        "brown" -> TileBrown
        "rose", "blush", "sand", "amber", "green", "mist", "blue", "lavender" ->
            DuaChannelColorSwatch.fromKey(badgeColor).swatchColor
        else -> TileBrown
    }
}
