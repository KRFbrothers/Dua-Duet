package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DocumentEmbedding
import com.example.data.MemoryItem
import com.example.data.MemoryKind
import com.example.ui.components.DuaBadge
import com.example.ui.components.DuaTone
import com.example.ui.theme.DuaThemeTokens
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.TileCyan
import com.example.ui.theme.TileViolet
import com.example.ui.theme.TileYellow
import com.example.ui.theme.WidgetCobalt
import com.example.ui.theme.WidgetForest
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class GraphNodeKind(val label: String) {
    HUB("Hub"),
    TOPIC("Topic"),
    EMBEDDING("Embedded Doc"),
}

private data class KnowledgeNode(
    val id: String,
    val title: String,
    val subtitle: String,
    val kind: GraphNodeKind,
    val cluster: String,
    val hubKey: String,
    val tags: Set<String>,
    val nx: Float,
    val ny: Float,
    val memoryRef: MemoryItem? = null,
    val embeddingRef: DocumentEmbedding? = null,
)

private data class KnowledgeEdge(
    val fromId: String,
    val toId: String,
    val reason: String,
    val weight: Float,
)

private fun parseGraphTags(raw: String): Set<String> =
    raw.split(',', ' ', ';')
        .map { it.trim().lowercase().removePrefix("#") }
        .filter { it.length >= 2 }
        .toSet()

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SpaceKnowledgeGraph(
    memories: List<MemoryItem>,
    embeddings: List<DocumentEmbedding>,
    searchQuery: String,
    onSelectMemory: (MemoryItem) -> Unit,
    onSelectEmbedding: (DocumentEmbedding) -> Unit,
    onOpenHub: (String) -> Unit,
    onManageEmbeddings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DuaThemeTokens.colors
    var graphZoom by remember { mutableFloatStateOf(1f) }
    var graphPan by remember { mutableStateOf(Offset.Zero) }
    var kindFilter by remember { mutableStateOf<GraphNodeKind?>(null) }
    var selectedNodeId by remember { mutableStateOf<String?>(null) }

    val activeEmbeddings = remember(embeddings, searchQuery) {
        embeddings.filter { it.includedInGraph }.filter { emb ->
            searchQuery.isBlank() ||
                emb.title.contains(searchQuery, ignoreCase = true) ||
                emb.semanticTags.contains(searchQuery, ignoreCase = true) ||
                emb.clusterCategory.contains(searchQuery, ignoreCase = true)
        }
    }

    val filteredMemories = remember(memories, searchQuery) {
        memories.filter { mem ->
            searchQuery.isBlank() ||
                mem.title.contains(searchQuery, ignoreCase = true) ||
                mem.tags.contains(searchQuery, ignoreCase = true) ||
                mem.category.contains(searchQuery, ignoreCase = true) ||
                MemoryKind.fromKey(mem.kind).label.contains(searchQuery, ignoreCase = true)
        }
    }

    val (nodes, edges) = remember(filteredMemories, activeEmbeddings, kindFilter) {
        buildKnowledgeGraph(
            memories = filteredMemories,
            embeddings = activeEmbeddings,
            kindFilter = kindFilter,
        )
    }

    val selectedNode = remember(nodes, selectedNodeId) {
        nodes.firstOrNull { it.id == selectedNodeId }
    }

    val connectedNodeIds = remember(edges, selectedNodeId) {
        val id = selectedNodeId ?: return@remember emptySet()
        edges.flatMap { e ->
            when (id) {
                e.fromId -> listOf(e.toId)
                e.toId -> listOf(e.fromId)
                else -> emptyList()
            }
        }.toSet()
    }

    Column(
        modifier = modifier
            .padding(horizontal = 16.dp)
            .padding(bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Filter + Telemetry Pill Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GraphFilterChip(
                label = "All (${nodes.size})",
                selected = kindFilter == null,
                onClick = { kindFilter = null },
                testTag = "graph_filter_all",
            )
            GraphFilterChip(
                label = "Embedded Docs",
                selected = kindFilter == GraphNodeKind.EMBEDDING,
                onClick = {
                    kindFilter = if (kindFilter == GraphNodeKind.EMBEDDING) null else GraphNodeKind.EMBEDDING
                },
                testTag = "graph_filter_embeddings",
            )
            GraphFilterChip(
                label = "Memory Topics",
                selected = kindFilter == GraphNodeKind.TOPIC,
                onClick = {
                    kindFilter = if (kindFilter == GraphNodeKind.TOPIC) null else GraphNodeKind.TOPIC
                },
                testTag = "graph_filter_topics",
            )
            GraphFilterChip(
                label = "Hubs",
                selected = kindFilter == GraphNodeKind.HUB,
                onClick = {
                    kindFilter = if (kindFilter == GraphNodeKind.HUB) null else GraphNodeKind.HUB
                },
                testTag = "graph_filter_hubs",
            )
        }

        // Legend & Edge Count Summary
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = colors.surfaceCard,
            border = BorderStroke(1.dp, colors.hairlineBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LegendDotLabel(color = WidgetCobalt, label = "Hubs")
                    LegendDotLabel(color = colors.accentPrimary, label = "Topics")
                    LegendDotLabel(color = WidgetForest, label = "Docs")
                }
                Text(
                    text = "${nodes.size} nodes · ${edges.size} links",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = colors.textSecondary,
                )
            }
        }

        // Graph Canvas
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = colors.surfaceMuted,
            border = BorderStroke(1.dp, colors.hairlineBorder),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clipToBounds(),
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .clipToBounds()
                    .pointerInput(Unit) {
                        detectTransformGestures { _, panDelta, zoomChange, _ ->
                            graphZoom = (graphZoom * zoomChange).coerceIn(0.65f, 2.3f)
                            graphPan = Offset(
                                x = (graphPan.x + panDelta.x).coerceIn(-360f, 360f),
                                y = (graphPan.y + panDelta.y).coerceIn(-360f, 360f),
                            )
                        }
                    },
            ) {
                val canvasWidth = maxWidth
                val canvasHeight = maxHeight

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(
                            scaleX = graphZoom,
                            scaleY = graphZoom,
                            translationX = graphPan.x,
                            translationY = graphPan.y,
                        ),
                ) {
                    val nodeLookup = remember(nodes) { nodes.associateBy { it.id } }

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                        edges.forEach { edge ->
                            val from = nodeLookup[edge.fromId] ?: return@forEach
                            val to = nodeLookup[edge.toId] ?: return@forEach
                            val touchesSelected = selectedNodeId != null &&
                                (edge.fromId == selectedNodeId || edge.toId == selectedNodeId)
                            val dimmed = selectedNodeId != null && !touchesSelected
                            val lineColor = when {
                                touchesSelected -> colors.accentPrimary
                                dimmed -> colors.hairlineBorder.copy(alpha = 0.35f)
                                edge.weight >= 1.5f -> WidgetCobalt.copy(alpha = 0.55f)
                                else -> colors.hairlineBorder
                            }
                            drawLine(
                                color = lineColor,
                                start = Offset(size.width * from.nx, size.height * from.ny),
                                end = Offset(size.width * to.nx, size.height * to.ny),
                                strokeWidth = if (touchesSelected) 4f else (1.5f + edge.weight),
                                pathEffect = if (edge.weight < 1.2f && !touchesSelected) dashEffect else null,
                            )
                        }
                    }

                    nodes.forEach { node ->
                        val dotColor = when (node.kind) {
                            GraphNodeKind.HUB -> when (node.hubKey) {
                                "profile" -> TileCyan
                                "actions" -> TileYellow
                                "artifacts" -> TileViolet
                                "meetings" -> WidgetForest
                                else -> WidgetCobalt
                            }
                            GraphNodeKind.TOPIC -> colors.accentPrimary
                            GraphNodeKind.EMBEDDING -> WidgetForest
                        }
                        val isSelected = node.id == selectedNodeId
                        val isNeighbor = node.id in connectedNodeIds
                        val isDimmed = selectedNodeId != null && !isSelected && !isNeighbor

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .offset(
                                    x = (canvasWidth * node.nx) - 58.dp,
                                    y = (canvasHeight * node.ny) - 24.dp,
                                )
                                .width(116.dp)
                                .minimumInteractiveComponentSize()
                                .clickable(role = Role.Button) {
                                    selectedNodeId = if (isSelected) null else node.id
                                }
                                .testTag("graph_node_${node.id}"),
                        ) {
                            Surface(
                                shape = if (node.kind == GraphNodeKind.EMBEDDING) RoundedCornerShape(8.dp) else CircleShape,
                                color = dotColor.copy(alpha = if (isDimmed) 0.08f else 0.24f),
                                border = if (isSelected) BorderStroke(2.dp, colors.textPrimary) else null,
                                modifier = Modifier.size(if (node.kind == GraphNodeKind.HUB) 28.dp else 24.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Box(
                                        modifier = Modifier
                                            .size(if (node.kind == GraphNodeKind.HUB) 12.dp else 10.dp)
                                            .clip(if (node.kind == GraphNodeKind.EMBEDDING) RoundedCornerShape(3.dp) else CircleShape)
                                            .background(dotColor.copy(alpha = if (isDimmed) 0.35f else 1f)),
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Surface(
                                shape = CircleShape,
                                color = if (isSelected) colors.textPrimary else colors.canvasBg.copy(alpha = if (isDimmed) 0.55f else 0.96f),
                                border = BorderStroke(1.dp, if (isSelected) colors.textPrimary else colors.hairlineBorder),
                            ) {
                                Text(
                                    text = node.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isSelected) colors.canvasBg else colors.textPrimary.copy(alpha = if (isDimmed) 0.5f else 1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }
                }

                // Zoom Controls
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.surfaceCard,
                    border = BorderStroke(1.dp, colors.hairlineBorder),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp),
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clickable(onClick = { graphZoom = (graphZoom + 0.2f).coerceAtMost(2.3f) })
                                .semantics { contentDescription = "Zoom in" },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                        }
                        HorizontalDivider(color = colors.hairlineBorder, modifier = Modifier.width(48.dp))
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clickable(onClick = { graphZoom = (graphZoom - 0.2f).coerceAtLeast(0.65f) })
                                .semantics { contentDescription = "Zoom out" },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                        }
                        HorizontalDivider(color = colors.hairlineBorder, modifier = Modifier.width(48.dp))
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clickable {
                                    graphZoom = 1f
                                    graphPan = Offset.Zero
                                    selectedNodeId = null
                                }
                                .semantics { contentDescription = "Reset zoom" },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                // Hint Pill when no node is selected
                if (selectedNode == null) {
                    Surface(
                        shape = CircleShape,
                        color = colors.surfaceCard.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, colors.hairlineBorder),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(12.dp),
                    ) {
                        Text(
                            text = "Tap any node to inspect semantic links",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        )
                    }
                }
            }
        }

        // Selected Node Semantic Inspector Card
        AnimatedVisibility(visible = selectedNode != null) {
            selectedNode?.let { node ->
                val nodeEdges = edges.filter { it.fromId == node.id || it.toId == node.id }
                val nodeById = nodes.associateBy { it.id }

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = colors.surfaceCard,
                    border = BorderStroke(1.dp, colors.hairlineBorder),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("graph_selected_inspector"),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    imageVector = when (node.kind) {
                                        GraphNodeKind.HUB -> Icons.Outlined.Hub
                                        GraphNodeKind.TOPIC -> Icons.Outlined.AutoAwesome
                                        GraphNodeKind.EMBEDDING -> Icons.Outlined.Description
                                    },
                                    contentDescription = null,
                                    tint = colors.accentBrandText,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = node.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            val badgeLabel = node.memoryRef?.let { mem ->
                                val k = MemoryKind.fromKey(mem.kind).label
                                if (mem.pinnedContext) "$k · AI Context" else k
                            } ?: node.kind.label
                            DuaBadge(
                                text = badgeLabel,
                                tone = when (node.kind) {
                                    GraphNodeKind.EMBEDDING -> DuaTone.SUCCESS
                                    GraphNodeKind.TOPIC -> DuaTone.WARNING
                                    GraphNodeKind.HUB -> DuaTone.INFO
                                },
                            )
                            Surface(
                                onClick = { selectedNodeId = null },
                                shape = CircleShape,
                                color = Color.Transparent,
                                modifier = Modifier
                                    .size(48.dp)
                                    .semantics { contentDescription = "Close inspector" },
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Outlined.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        Text(
                            text = node.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )

                        if (nodeEdges.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                nodeEdges.take(4).forEach { edge ->
                                    val neighborId = if (edge.fromId == node.id) edge.toId else edge.fromId
                                    val neighbor = nodeById[neighborId] ?: return@forEach
                                    Surface(
                                        onClick = { selectedNodeId = neighbor.id },
                                        shape = CircleShape,
                                        color = colors.surfaceMuted,
                                        border = BorderStroke(1.dp, colors.hairlineBorder),
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    ) {
                                        Text(
                                            text = "↔ ${neighbor.title} (${edge.reason})",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(
                                onClick = {
                                    when {
                                        node.memoryRef != null -> onSelectMemory(node.memoryRef)
                                        node.embeddingRef != null -> onSelectEmbedding(node.embeddingRef)
                                        else -> onOpenHub(node.hubKey)
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = colors.accentSoft,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("graph_inspector_open_button"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = if (node.kind == GraphNodeKind.EMBEDDING) "Manage Embedding" else "Open Node",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.accentBrandText,
                                    )
                                }
                            }
                            Surface(
                                onClick = onManageEmbeddings,
                                shape = RoundedCornerShape(14.dp),
                                color = colors.surfaceMuted,
                                border = BorderStroke(1.dp, colors.hairlineBorder),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("graph_manage_embeddings_button"),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                ) {
                                    Text(
                                        text = "Vector Index",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.textPrimary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GraphFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    val colors = DuaThemeTokens.colors
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) colors.textPrimary else colors.surfaceCard,
        border = BorderStroke(1.dp, if (selected) colors.textPrimary else colors.hairlineBorder),
        modifier = Modifier
            .height(48.dp)
            .testTag(testTag),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 14.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (selected) colors.canvasBg else colors.textPrimary,
            )
        }
    }
}

@Composable
private fun LegendDotLabel(color: Color, label: String) {
    val colors = DuaThemeTokens.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = colors.textSecondary,
        )
    }
}

private fun buildKnowledgeGraph(
    memories: List<MemoryItem>,
    embeddings: List<DocumentEmbedding>,
    kindFilter: GraphNodeKind?,
): Pair<List<KnowledgeNode>, List<KnowledgeEdge>> {
    val rawNodes = mutableListOf<KnowledgeNode>()

    val hubDefinitions = listOf(
        Triple("hub_profile", "My Profile", "profile" to "Work & persona identity"),
        Triple("hub_actions", "Next Actions", "actions" to "Anticipated tasks & follow-ups"),
        Triple("hub_artifacts", "My Artifacts", "artifacts" to "Agent deliverables & specs"),
        Triple("hub_meetings", "My Meetings", "meetings" to "Minutes & action transcripts"),
    )

    if (kindFilter == null || kindFilter == GraphNodeKind.HUB) {
        hubDefinitions.forEachIndexed { i, (id, title, pair) ->
            val (hubKey, desc) = pair
            val angle = (PI / 4.0) + (i * PI / 2.0)
            val rx = 0.21f
            val ry = 0.19f
            rawNodes += KnowledgeNode(
                id = id,
                title = title,
                subtitle = desc,
                kind = GraphNodeKind.HUB,
                cluster = "CORE",
                hubKey = hubKey,
                tags = setOf(hubKey),
                nx = (0.50f + rx * cos(angle).toFloat()),
                ny = (0.48f + ry * sin(angle).toFloat()),
            )
        }
    }

    val topicList = if (kindFilter == null || kindFilter == GraphNodeKind.TOPIC) {
        memories.take(10)
    } else emptyList()

    val embeddingList = if (kindFilter == null || kindFilter == GraphNodeKind.EMBEDDING) {
        embeddings.take(10)
    } else emptyList()

    val outerItemsCount = (topicList.size + embeddingList.size).coerceAtLeast(1)
    var outerIdx = 0

    topicList.forEach { mem ->
        val angle = ((2.0 * PI * outerIdx) / outerItemsCount) - (PI / 2.0)
        val radiusX = if (outerIdx % 2 == 0) 0.38f else 0.31f
        val radiusY = if (outerIdx % 2 == 0) 0.36f else 0.29f
        rawNodes += KnowledgeNode(
            id = "mem_${mem.id}",
            title = mem.title,
            subtitle = mem.body.ifBlank { mem.category },
            kind = GraphNodeKind.TOPIC,
            cluster = mem.category.ifBlank { "WORKSPACE" }.uppercase(),
            hubKey = mem.hub.ifBlank { "topic" },
            tags = parseGraphTags(mem.tags),
            nx = (0.50f + radiusX * cos(angle).toFloat()).coerceIn(0.11f, 0.89f),
            ny = (0.48f + radiusY * sin(angle).toFloat()).coerceIn(0.11f, 0.89f),
            memoryRef = mem,
        )
        outerIdx++
    }

    embeddingList.forEach { emb ->
        val angle = ((2.0 * PI * outerIdx) / outerItemsCount) - (PI / 2.0)
        val radiusX = if (outerIdx % 2 == 0) 0.39f else 0.33f
        val radiusY = if (outerIdx % 2 == 0) 0.37f else 0.30f
        rawNodes += KnowledgeNode(
            id = "emb_${emb.id}",
            title = emb.title,
            subtitle = "${emb.vectorDimensions}d · ${emb.chunkCount} chunks · ${emb.semanticTags}",
            kind = GraphNodeKind.EMBEDDING,
            cluster = emb.clusterCategory.ifBlank { "WORKSPACE" }.uppercase(),
            hubKey = emb.linkedHub.ifBlank { "topic" },
            tags = parseGraphTags(emb.semanticTags),
            nx = (0.50f + radiusX * cos(angle).toFloat()).coerceIn(0.11f, 0.89f),
            ny = (0.48f + radiusY * sin(angle).toFloat()).coerceIn(0.11f, 0.89f),
            embeddingRef = emb,
        )
        outerIdx++
    }

    val edges = mutableListOf<KnowledgeEdge>()
    for (i in rawNodes.indices) {
        for (j in (i + 1) until rawNodes.size) {
            val a = rawNodes[i]
            val b = rawNodes[j]

            // Avoid linking two hubs blindly
            if (a.kind == GraphNodeKind.HUB && b.kind == GraphNodeKind.HUB) continue

            val sharedTags = a.tags.intersect(b.tags)
            val sameHub = a.hubKey == b.hubKey && (a.kind == GraphNodeKind.HUB || b.kind == GraphNodeKind.HUB)
            val sameCluster = a.cluster == b.cluster && a.cluster != "CORE" && a.kind != b.kind

            when {
                sharedTags.isNotEmpty() -> {
                    edges += KnowledgeEdge(
                        fromId = a.id,
                        toId = b.id,
                        reason = "#${sharedTags.first()}",
                        weight = (1.2f + sharedTags.size * 0.45f).coerceAtMost(2.5f),
                    )
                }
                sameHub -> {
                    edges += KnowledgeEdge(
                        fromId = a.id,
                        toId = b.id,
                        reason = a.hubKey,
                        weight = 1.4f,
                    )
                }
                sameCluster -> {
                    edges += KnowledgeEdge(
                        fromId = a.id,
                        toId = b.id,
                        reason = a.cluster.lowercase(),
                        weight = 0.9f,
                    )
                }
            }
        }
    }

    return rawNodes to edges
}
