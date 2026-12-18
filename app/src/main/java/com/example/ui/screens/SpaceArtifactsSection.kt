package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.SpaceArtifact
import com.example.ui.components.DuaAlert
import com.example.ui.components.DuaBadge
import com.example.ui.components.DuaSkeleton
import com.example.ui.components.DuaTone
import com.example.ui.theme.DuaThemeTokens
import com.example.viewmodel.DataUiState
import com.example.viewmodel.PagedListState

@Composable
fun SpaceArtifactsSection(
    artifactsState: DataUiState<PagedListState<SpaceArtifact>>,
    filteredArtifacts: List<SpaceArtifact>,
    isGridView: Boolean,
    embeddedSourceIds: Set<String>,
    onSelectArtifact: (SpaceArtifact) -> Unit,
    onToggleBookmark: (SpaceArtifact) -> Unit,
    onLoadMoreArtifacts: () -> Unit,
    onScrolledPastThreshold: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = DuaThemeTokens.colors
    val pagedArtifacts = (artifactsState as? DataUiState.Success)?.data
    val listState = rememberLazyListState()
    val scrolledPast by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset >= 48
        }
    }
    LaunchedEffect(scrolledPast) {
        onScrolledPastThreshold(scrolledPast)
    }

    BoxWithConstraints(modifier = modifier) {
        val gridColumns = if (maxWidth >= 600.dp) 3 else 2

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 148.dp),
            verticalArrangement = Arrangement.spacedBy(if (isGridView) 12.dp else 0.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (artifactsState is DataUiState.Loading) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        DuaSkeleton(height = 56.dp)
                        DuaSkeleton(height = 56.dp)
                        DuaSkeleton(height = 56.dp)
                    }
                }
            } else if (artifactsState is DataUiState.Error) {
                item {
                    DuaAlert(
                        title = "Failed to load artifacts",
                        message = artifactsState.message,
                        tone = DuaTone.ERROR,
                    )
                }
            } else if (filteredArtifacts.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = colors.surfaceMuted,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "No artifacts found. Tap + to create a document or whiteboard.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(18.dp),
                        )
                    }
                }
            } else if (isGridView) {
                items(
                    items = filteredArtifacts.chunked(gridColumns),
                    key = { row -> row.joinToString("_") { it.id } },
                ) { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        rowItems.forEach { artifact ->
                            ArtifactGridCard(
                                artifact = artifact,
                                isEmbedded = artifact.id in embeddedSourceIds,
                                onClick = { onSelectArtifact(artifact) },
                                onToggleBookmark = { onToggleBookmark(artifact) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        repeat(gridColumns - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            } else {
            items(filteredArtifacts, key = { it.id }) { artifact ->
                ArtifactListRow(
                    artifact = artifact,
                    isEmbedded = artifact.id in embeddedSourceIds,
                    onClick = { onSelectArtifact(artifact) },
                    onToggleBookmark = { onToggleBookmark(artifact) },
                )
                HorizontalDivider(color = colors.hairlineBorder)
            }
        }

        if (pagedArtifacts?.hasMore == true) {
            item(key = "artifacts_load_more") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    TextButton(
                        onClick = onLoadMoreArtifacts,
                        enabled = !pagedArtifacts.isLoadingMore,
                    ) {
                        if (pagedArtifacts.isLoadingMore) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Text("Load more", color = colors.accentBrandText)
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun ArtifactListRow(
    artifact: SpaceArtifact,
    isEmbedded: Boolean,
    onClick: () -> Unit,
    onToggleBookmark: () -> Unit,
) {
    val colors = DuaThemeTokens.colors
    val icon = when (artifact.kind) {
        "Whiteboard" -> Icons.Outlined.Brush
        "Web Page" -> Icons.Outlined.Language
        else -> Icons.Outlined.Description
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = when (artifact.kind) {
                "Whiteboard" -> colors.accentSoft
                "Web Page" -> colors.statusInfoBg
                else -> colors.surfaceMuted
            },
            modifier = Modifier.size(44.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = when (artifact.kind) {
                        "Whiteboard" -> colors.accentBrandText
                        "Web Page" -> colors.statusInfo
                        else -> colors.textSecondary
                    },
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = artifact.title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                DuaBadge(
                    text = artifact.kind,
                    tone = when (artifact.kind) {
                        "Agent" -> DuaTone.SUCCESS
                        "Web Page" -> DuaTone.INFO
                        else -> DuaTone.NEUTRAL
                    },
                )
                if (isEmbedded) {
                    DuaBadge(
                        text = "Embedded",
                        tone = DuaTone.WARNING,
                    )
                }
                Text(
                    text = artifact.sourceTag,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                )
            }
        }
        Surface(
            onClick = onToggleBookmark,
            shape = CircleShape,
            color = Color.Transparent,
            modifier = Modifier
                .size(48.dp)
                .testTag("bookmark_${artifact.id}")
                .semantics {
                    contentDescription = if (artifact.bookmarked) "Remove bookmark" else "Bookmark artifact"
                },
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (artifact.bookmarked) Icons.Outlined.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = null,
                    tint = if (artifact.bookmarked) colors.accentBrandText else colors.textSecondary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun ArtifactGridCard(
    artifact: SpaceArtifact,
    isEmbedded: Boolean,
    onClick: () -> Unit,
    onToggleBookmark: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DuaThemeTokens.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = colors.surfaceMuted,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .background(colors.surfaceMuted),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.surfaceCard,
                    border = BorderStroke(1.dp, colors.hairlineBorder),
                    modifier = Modifier.size(64.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (artifact.kind == "Whiteboard") Icons.Outlined.Brush else Icons.Outlined.Description,
                            contentDescription = null,
                            tint = if (artifact.kind == "Whiteboard") colors.accentBrandText else colors.textSecondary,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
                if (isEmbedded) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(12.dp),
                    ) {
                        DuaBadge(text = "In Vector Graph", tone = DuaTone.WARNING)
                    }
                }
                Surface(
                    onClick = onToggleBookmark,
                    shape = CircleShape,
                    color = colors.surfaceCard,
                    border = BorderStroke(1.dp, colors.hairlineBorder),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .size(48.dp)
                        .semantics { contentDescription = "Bookmark artifact" },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (artifact.bookmarked) Icons.Outlined.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = null,
                            tint = if (artifact.bookmarked) colors.accentBrandText else colors.textSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = artifact.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${artifact.kind} · ${artifact.summary}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun ArtifactDetailDialog(
    artifact: SpaceArtifact,
    isEmbedded: Boolean,
    onDismiss: () -> Unit,
    onEmbedArtifact: () -> Unit,
) {
    val colors = DuaThemeTokens.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(artifact.title, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${artifact.kind} · ${artifact.sourceTag}",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.accentBrandText,
                )
                Text(
                    text = artifact.summary.ifBlank { "Created inside Dua Space." },
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textPrimary,
                )
                if (!isEmbedded) {
                    OutlinedButton(
                        onClick = onEmbedArtifact,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("embed_artifact_action"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccountTree,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Embed into Knowledge Graph")
                    }
                } else {
                    DuaBadge(text = "Indexed in Memory Knowledge Graph", tone = DuaTone.SUCCESS)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

@Composable
fun CreateArtifactDialog(
    kind: String,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var summary by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New $kind", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = summary,
                    onValueChange = { summary = it },
                    label = { Text("Notes / summary") },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(title.trim(), summary.trim()) },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = DuaThemeTokens.colors.accentPrimary,
                    contentColor = DuaThemeTokens.colors.onAccentPrimary,
                ),
            ) {
                Text("Create")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
