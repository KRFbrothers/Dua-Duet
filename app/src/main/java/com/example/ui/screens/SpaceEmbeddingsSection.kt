package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DocumentEmbedding
import com.example.data.SpaceArtifact
import com.example.ui.components.DuaAlert
import com.example.ui.components.DuaBadge
import com.example.ui.components.DuaSkeleton
import com.example.ui.components.DuaTone
import com.example.ui.theme.DuaThemeTokens
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OnAccentWhite
import com.example.viewmodel.DataUiState
import com.example.viewmodel.PagedListState

@Composable
fun SpaceEmbeddingsSection(
    embeddingsState: DataUiState<PagedListState<DocumentEmbedding>>,
    artifacts: List<SpaceArtifact>,
    statusFilter: String,
    searchQuery: String,
    reindexingIds: Set<String>,
    onStatusFilterChange: (String) -> Unit,
    onLoadMoreEmbeddings: () -> Unit,
    onToggleGraphInclusion: (DocumentEmbedding) -> Unit,
    onReindexWithGemini: (DocumentEmbedding) -> Unit,
    onImportFileUri: (Uri) -> Unit,
    onOpenCreateDialog: () -> Unit,
    onInspectEmbedding: (DocumentEmbedding) -> Unit,
    onEmbedArtifact: (SpaceArtifact) -> Unit,
    onScrolledPastThreshold: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = DuaThemeTokens.colors
    val paged = (embeddingsState as? DataUiState.Success)?.data
    val allEmbeddings = paged?.items.orEmpty()
    val listState = rememberLazyListState()
    val scrolledPast by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset >= 48
        }
    }
    LaunchedEffect(scrolledPast) {
        onScrolledPastThreshold(scrolledPast)
    }

    val openDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) onImportFileUri(uri)
    }

    val filtered = remember(allEmbeddings, searchQuery) {
        if (searchQuery.isBlank()) {
            allEmbeddings.map { it to null }
        } else {
            val qTerms = searchQuery.lowercase().split(Regex("\\s+")).filter { it.length >= 2 }
            allEmbeddings.mapNotNull { item ->
                val haystack = "${item.title} ${item.semanticTags} ${item.chunkSummaries} ${item.contentPreview}".lowercase()
                val matchedTerms = qTerms.count { it in haystack }
                if (matchedTerms > 0 || haystack.contains(searchQuery, ignoreCase = true)) {
                    val score = ((matchedTerms.toFloat() / qTerms.size.coerceAtLeast(1)) * 34f + 64f)
                        .toInt()
                        .coerceIn(68, 99)
                    item to score
                } else null
            }.sortedByDescending { it.second ?: 0 }
        }
    }

    val activeGraphCount = remember(allEmbeddings) { allEmbeddings.count { it.includedInGraph } }
    val totalChunks = remember(allEmbeddings) { allEmbeddings.sumOf { it.chunkCount } }
    val totalTokens = remember(allEmbeddings) { allEmbeddings.sumOf { it.tokenCount } }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 148.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier,
    ) {
        // Vector Index Telemetry Card
        item(key = "vector_index_summary") {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.surfaceCard,
                border = BorderStroke(1.dp, colors.hairlineBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Document Vector Index",
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.textPrimary,
                            )
                            Text(
                                text = "gemini-embedding-001 · 768 dims · Gemini 4 concept extraction",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = colors.textSecondary,
                            )
                        }
                        DuaBadge(text = "$activeGraphCount in Graph", tone = DuaTone.SUCCESS)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        VectorStatPill(label = "Docs", value = "${allEmbeddings.size}", modifier = Modifier.weight(1f))
                        VectorStatPill(label = "Chunks", value = "$totalChunks", modifier = Modifier.weight(1f))
                        VectorStatPill(label = "Tokens", value = "~$totalTokens", modifier = Modifier.weight(1f))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = onOpenCreateDialog,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accentPrimary,
                                contentColor = colors.onAccentPrimary,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("embeddings_add_button"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Embed Document", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = {
                                openDocLauncher.launch(arrayOf("text/*", "application/json", "application/pdf"))
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("embeddings_import_file_button"),
                        ) {
                            Icon(Icons.Outlined.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Import File", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        // Status Filter Chips
        item(key = "embedding_status_filters") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("All", "Indexed", "Needs Re-index", "Paused").forEach { option ->
                    val selected = statusFilter == option
                    Surface(
                        onClick = { onStatusFilterChange(option) },
                        shape = CircleShape,
                        color = if (selected) colors.textPrimary else colors.surfaceCard,
                        border = BorderStroke(1.dp, if (selected) colors.textPrimary else colors.hairlineBorder),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("embedding_filter_${option.lowercase().replace(' ', '_')}"),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp),
                        ) {
                            Text(
                                text = option,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (selected) colors.canvasBg else colors.textPrimary,
                            )
                        }
                    }
                }
            }
        }

        if (embeddingsState is DataUiState.Loading) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    DuaSkeleton(height = 108.dp)
                    DuaSkeleton(height = 108.dp)
                }
            }
        } else if (embeddingsState is DataUiState.Error) {
            item {
                DuaAlert(
                    title = "Failed to load embeddings",
                    message = embeddingsState.message,
                    tone = DuaTone.ERROR,
                )
            }
        } else if (filtered.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = colors.surfaceMuted,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Hub,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(28.dp),
                        )
                        Text(
                            text = "No embedded documents match this filter. Import a file or embed a Space artifact to enrich the Knowledge Graph.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                        )
                    }
                }
            }
        } else {
            items(filtered, key = { it.first.id }) { (embedding, matchScore) ->
                DocumentEmbeddingCard(
                    embedding = embedding,
                    similarityScore = matchScore,
                    isReindexing = embedding.id in reindexingIds,
                    onInspect = { onInspectEmbedding(embedding) },
                    onToggleGraph = { onToggleGraphInclusion(embedding) },
                    onReindex = { onReindexWithGemini(embedding) },
                )
            }
        }

        // Quick-Embed Suggested Space Artifacts not yet indexed
        val indexedArtifactIds = allEmbeddings.mapNotNull { it.sourceRefId.takeIf { ref -> ref.isNotBlank() } }.toSet()
        val unindexedArtifacts = artifacts.filter { it.id !in indexedArtifactIds }.take(3)
        if (unindexedArtifacts.isNotEmpty() && searchQuery.isBlank()) {
            item(key = "unindexed_artifacts_prompt") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.surfaceMuted,
                    border = BorderStroke(1.dp, colors.hairlineBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Unindexed Space Artifacts (${unindexedArtifacts.size})",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textSecondary,
                        )
                        unindexedArtifacts.forEach { art ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Inventory2,
                                        contentDescription = null,
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = art.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                TextButton(
                                    onClick = { onEmbedArtifact(art) },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Text("Embed", color = colors.accentBrandText)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (paged?.hasMore == true) {
            item(key = "embeddings_load_more") {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    TextButton(
                        onClick = onLoadMoreEmbeddings,
                        enabled = !paged.isLoadingMore,
                    ) {
                        if (paged.isLoadingMore) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Text("Load more documents", color = colors.accentBrandText)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VectorStatPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val colors = DuaThemeTokens.colors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.surfaceMuted,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                color = colors.textPrimary,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary,
            )
        }
    }
}

@Composable
private fun DocumentEmbeddingCard(
    embedding: DocumentEmbedding,
    similarityScore: Int?,
    isReindexing: Boolean,
    onInspect: () -> Unit,
    onToggleGraph: () -> Unit,
    onReindex: () -> Unit,
) {
    val colors = DuaThemeTokens.colors
    var chunksExpanded by remember { mutableStateOf(false) }
    val chunks = remember(embedding.chunkSummaries) {
        embedding.chunkSummaries.lines().map { it.trim() }.filter { it.isNotEmpty() }
    }

    Surface(
        onClick = onInspect,
        shape = RoundedCornerShape(22.dp),
        color = colors.surfaceCard,
        border = BorderStroke(1.dp, colors.hairlineBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("embedding_card_${embedding.id}"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.accentSoft,
                    modifier = Modifier.size(42.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Description,
                            contentDescription = null,
                            tint = colors.accentBrandText,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = embedding.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${embedding.sourceType} · ${embedding.vectorDimensions}d · ${embedding.chunkCount} chunks · ~${embedding.tokenCount} tok",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                DuaBadge(
                    text = if (similarityScore != null) "$similarityScore% match" else embedding.status,
                    tone = when {
                        similarityScore != null -> DuaTone.INFO
                        embedding.status == "Indexed" -> DuaTone.SUCCESS
                        embedding.status == "Needs Re-index" -> DuaTone.WARNING
                        else -> DuaTone.NEUTRAL
                    },
                )
            }

            if (embedding.contentPreview.isNotBlank()) {
                Text(
                    text = embedding.contentPreview,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (embedding.semanticTags.isNotBlank()) {
                Text(
                    text = "${embedding.clusterCategory} · ${embedding.semanticTags}",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.accentBrandText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            AnimatedVisibility(visible = chunksExpanded && chunks.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.surfaceMuted,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "Vector Chunks (${chunks.size})",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary,
                        )
                        chunks.forEachIndexed { idx, chunk ->
                            Text(
                                text = "[${idx + 1}] $chunk",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = colors.hairlineBorder)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Switch(
                        checked = embedding.includedInGraph,
                        onCheckedChange = { onToggleGraph() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = colors.canvasBg,
                            checkedTrackColor = colors.statusSuccess,
                        ),
                        modifier = Modifier.semantics { contentDescription = "Include in knowledge graph" },
                    )
                    Text(
                        text = if (embedding.includedInGraph) "In Graph" else "Paused",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary,
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (chunks.isNotEmpty()) {
                        TextButton(
                            onClick = { chunksExpanded = !chunksExpanded },
                            modifier = Modifier.height(48.dp),
                        ) {
                            Text(if (chunksExpanded) "Hide Chunks" else "Chunks", color = colors.textSecondary)
                            Icon(
                                imageVector = Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    Surface(
                        onClick = { if (!isReindexing) onReindex() },
                        shape = RoundedCornerShape(12.dp),
                        color = colors.accentSoft,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("reindex_embedding_${embedding.id}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (isReindexing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    color = colors.accentBrandText,
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.AutoAwesome,
                                    contentDescription = null,
                                    tint = colors.accentBrandText,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            Text(
                                text = if (isReindexing) "Indexing..." else "Re-index",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.accentBrandText,
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ManageEmbeddingBottomSheet(
    embedding: DocumentEmbedding,
    isReindexing: Boolean,
    onDismiss: () -> Unit,
    onSave: (title: String, content: String, tags: String, hub: String, category: String) -> Unit,
    onReindex: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = DuaThemeTokens.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember(embedding.id) { mutableStateOf(embedding.title) }
    var content by remember(embedding.id) { mutableStateOf(embedding.contentPreview) }
    var tags by remember(embedding.id) { mutableStateOf(embedding.semanticTags) }
    var linkedHub by remember(embedding.id) { mutableStateOf(embedding.linkedHub) }
    var category by remember(embedding.id) { mutableStateOf(embedding.clusterCategory) }
    var confirmDelete by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surfaceCard,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Manage Embedded Document",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
            )
            Text(
                text = "${embedding.embeddingModel} · ${embedding.vectorDimensions}d · ${embedding.chunkCount} chunks · ${embedding.status}",
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                color = colors.textSecondary,
            )
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Document title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                label = { Text("Indexed document excerpt") },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = tags,
                onValueChange = { tags = it },
                label = { Text("Semantic tags (Knowledge Graph links)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = category,
                onValueChange = { category = it },
                label = { Text("Cluster category") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Text("Linked Memory Hub", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("topic", "profile", "actions", "artifacts", "meetings").forEach { hub ->
                    val selected = linkedHub == hub
                    Surface(
                        onClick = { linkedHub = hub },
                        shape = CircleShape,
                        color = if (selected) colors.textPrimary else colors.surfaceMuted,
                        modifier = Modifier.height(48.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                            Text(
                                text = hub.replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) colors.canvasBg else colors.textPrimary,
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { onReindex() },
                    enabled = !isReindexing,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isReindexing) "Indexing..." else "Re-index AI")
                }
                Button(
                    onClick = {
                        onSave(title, content, tags, linkedHub, category)
                        onDismiss()
                    },
                    enabled = title.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accentPrimary,
                        contentColor = colors.onAccentPrimary,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                ) {
                    Text("Save Changes")
                }
            }

            TextButton(
                onClick = { confirmDelete = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = colors.statusError)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Remove from Vector Store", color = colors.statusError)
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Remove Document Embedding?") },
            text = { Text("This deletes the vector chunks and removes \"${embedding.title}\" from the Knowledge Graph.") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDelete = false
                        onDelete()
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.statusError,
                        contentColor = if (colors.isDark) colors.canvasBg else OnAccentWhite,
                    ),
                ) {
                    Text("Remove")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
fun CreateEmbeddingDialog(
    onDismiss: () -> Unit,
    onConfirm: (title: String, sourceType: String, content: String, tags: String, analyzeWithGemini: Boolean) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var tags by remember { mutableStateOf("") }
    var sourceType by remember { mutableStateOf("Document") }
    var analyzeWithGemini by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Embed Document", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Document", "Markdown", "Note").forEach { kind ->
                        val active = sourceType == kind
                        Surface(
                            onClick = { sourceType = kind },
                            shape = CircleShape,
                            color = if (active) DuaThemeTokens.colors.accentPrimary else DuaThemeTokens.colors.surfaceMuted,
                            modifier = Modifier.height(48.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                Text(
                                    text = kind,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) DuaThemeTokens.colors.onAccentPrimary else DuaThemeTokens.colors.textPrimary,
                                )
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Document title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Document content / notes") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = tags,
                    onValueChange = { tags = it },
                    label = { Text("Semantic tags (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clickable(role = Role.Checkbox) { analyzeWithGemini = !analyzeWithGemini },
                ) {
                    Checkbox(checked = analyzeWithGemini, onCheckedChange = { analyzeWithGemini = it })
                    Text(
                        text = "Extract chunks & graph links with Gemini",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(title.trim(), sourceType, content.trim(), tags.trim(), analyzeWithGemini) },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = DuaThemeTokens.colors.accentPrimary,
                    contentColor = DuaThemeTokens.colors.onAccentPrimary,
                ),
            ) {
                Text("Embed")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
