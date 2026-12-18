package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.MemoryItem
import com.example.data.MemoryKind
import com.example.ui.components.DuaBadge
import com.example.ui.components.DuaTone
import com.example.ui.theme.DuaShapeTokens
import com.example.ui.theme.DuaThemeTokens
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ViewerBg
import com.example.ui.theme.ViewerText

@Composable
fun MemorySpaceItemCard(
    item: MemoryItem,
    onInspect: () -> Unit,
    onTogglePin: () -> Unit,
    onUseInChat: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DuaThemeTokens.colors
    val clipboard = LocalClipboardManager.current
    val kind = MemoryKind.fromKey(item.kind)
    var copiedJustNow by remember(item.id) { mutableStateOf(false) }

    val cardColor = when {
        item.pinnedContext -> colors.accentSoft.copy(alpha = 0.55f)
        kind == MemoryKind.CONTEXT -> colors.statusInfoBg.copy(alpha = 0.45f)
        else -> colors.surfaceCard
    }
    val borderColor = if (item.pinnedContext) colors.accentPrimary.copy(alpha = 0.4f) else colors.hairlineBorder

    Surface(
        onClick = onInspect,
        shape = RoundedCornerShape(20.dp),
        color = cardColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .testTag("memory_item_card_${item.id}"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = when (kind) {
                        MemoryKind.SNIPPET -> ViewerBg
                        MemoryKind.CONTEXT -> colors.accentSoft
                        MemoryKind.KNOWLEDGE -> colors.surfaceMuted
                    },
                    modifier = Modifier.size(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = when (kind) {
                                MemoryKind.SNIPPET -> Icons.Outlined.Code
                                MemoryKind.CONTEXT -> Icons.Outlined.Bolt
                                MemoryKind.KNOWLEDGE -> Icons.Outlined.Description
                            },
                            contentDescription = null,
                            tint = when (kind) {
                                MemoryKind.SNIPPET -> ViewerText
                                MemoryKind.CONTEXT -> colors.accentBrandText
                                MemoryKind.KNOWLEDGE -> colors.textSecondary
                            },
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        DuaBadge(
                            text = kind.label,
                            tone = when (kind) {
                                MemoryKind.SNIPPET -> DuaTone.INFO
                                MemoryKind.CONTEXT -> DuaTone.WARNING
                                MemoryKind.KNOWLEDGE -> DuaTone.NEUTRAL
                            },
                        )
                        if (item.pinnedContext) {
                            DuaBadge(text = "AI Context", tone = DuaTone.SUCCESS)
                        }
                        if (item.highlightedNew) {
                            Text(
                                text = "● NEW",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.statusSuccess,
                            )
                        }
                    }
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Surface(
                    onClick = onTogglePin,
                    shape = CircleShape,
                    color = if (item.pinnedContext) colors.accentPrimary else colors.surfaceMuted,
                    border = BorderStroke(1.dp, if (item.pinnedContext) colors.accentPrimary else colors.hairlineBorder),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("memory_pin_button_${item.id}")
                        .semantics {
                            contentDescription = if (item.pinnedContext) {
                                "Unpin ${item.title} from AI context"
                            } else {
                                "Pin ${item.title} to AI context"
                            }
                        },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.PushPin,
                            contentDescription = null,
                            tint = if (item.pinnedContext) colors.onAccentPrimary else colors.textSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            if (item.body.isNotBlank()) {
                if (kind == MemoryKind.SNIPPET) {
                    Surface(
                        shape = RoundedCornerShape(DuaShapeTokens.codeBlockRadius),
                        color = ViewerBg,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = item.body,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 12.sp,
                                lineHeight = 18.sp,
                            ),
                            color = ViewerText,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .horizontalScroll(rememberScrollState())
                                .padding(10.dp),
                        )
                    }
                } else {
                    Text(
                        text = item.body,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val metaLine = buildString {
                    if (item.tags.isNotBlank()) append(item.tags.trim())
                    if (item.sourceChannel.isNotBlank()) {
                        if (isNotEmpty()) append(" · ")
                        append("#${item.sourceChannel}")
                    }
                }
                Text(
                    text = metaLine.ifBlank { item.hub.replaceFirstChar { it.uppercase() } },
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }

            HorizontalDivider(color = colors.hairlineBorder.copy(alpha = 0.7f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    onClick = {
                        clipboard.setText(AnnotatedString(item.body.ifBlank { item.title }))
                        copiedJustNow = true
                    },
                    shape = CircleShape,
                    color = colors.surfaceMuted,
                    border = BorderStroke(1.dp, colors.hairlineBorder),
                    modifier = Modifier
                        .widthIn(min = 48.dp)
                        .height(48.dp)
                        .testTag("memory_copy_button_${item.id}"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = null,
                            tint = colors.textPrimary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = if (copiedJustNow) "Copied" else "Copy",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textPrimary,
                        )
                    }
                }

                Surface(
                    onClick = onUseInChat,
                    shape = CircleShape,
                    color = colors.accentSoft,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("memory_use_chat_${item.id}"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ChatBubbleOutline,
                            contentDescription = null,
                            tint = colors.accentBrandText,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Use in Chat",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.accentBrandText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MemoryHubCard(
    title: String,
    subtitle: String,
    tileColor: Color,
    tileTint: Color,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit,
) {
    val colors = DuaThemeTokens.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = colors.surfaceMuted,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = tileColor,
                modifier = Modifier.size(48.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = tileTint,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
