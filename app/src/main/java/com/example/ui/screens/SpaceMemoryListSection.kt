package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.MemoryItem
import com.example.data.MemoryKind
import com.example.ui.components.DuaAlert
import com.example.ui.components.DuaBadge
import com.example.ui.components.DuaSkeleton
import com.example.ui.components.DuaTone
import com.example.ui.theme.DuaThemeTokens
import com.example.ui.theme.OnAccentWhite
import com.example.ui.theme.TileCyan
import com.example.ui.theme.TileInk
import com.example.ui.theme.TileViolet
import com.example.ui.theme.TileYellow
import com.example.ui.theme.WidgetForest
import com.example.viewmodel.DataUiState
import com.example.viewmodel.PagedListState

enum class MemorySpaceFilter(val key: String, val label: String) {
    ALL("all", "All"),
    SNIPPET("snippet", "Snippets"),
    CONTEXT("context", "Context"),
    KNOWLEDGE("knowledge", "Knowledge"),
    PINNED("pinned", "AI Context"),
}

@Composable
fun SpaceMemoryListSection(
    memoriesState: DataUiState<PagedListState<MemoryItem>>,
    filteredMemories: List<MemoryItem>,
    indexedDocsCount: Int,
    totalVectorsCount: Int,
    onOpenGraph: () -> Unit,
    onOpenEmbeddings: () -> Unit,
    onOpenMyProfile: () -> Unit,
    onOpenNextActions: () -> Unit,
    onOpenMyArtifacts: () -> Unit,
    onOpenMyMeetings: () -> Unit,
    onQuickCreateKind: (MemoryKind) -> Unit,
    onSelectMemory: (MemoryItem) -> Unit,
    onTogglePinContext: (MemoryItem) -> Unit,
    onUseMemoryInChat: (MemoryItem) -> Unit,
    onLoadMoreMemories: () -> Unit,
    onScrolledPastThreshold: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = DuaThemeTokens.colors
    val pagedMemories = (memoriesState as? DataUiState.Success)?.data
    val listState = rememberLazyListState()
    val scrolledPast by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset >= 48
        }
    }
    LaunchedEffect(scrolledPast) {
        onScrolledPastThreshold(scrolledPast)
    }
    var selectedFilter by remember { mutableStateOf(MemorySpaceFilter.ALL) }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var hubsExpanded by remember { mutableStateOf(false) }
    var collapsedCategories by remember { mutableStateOf<Set<String>>(emptySet()) }

    val pinnedCount = remember(filteredMemories) { filteredMemories.count { it.pinnedContext } }
    val snippetCount = remember(filteredMemories) {
        filteredMemories.count { MemoryKind.fromKey(it.kind) == MemoryKind.SNIPPET }
    }
    val contextCount = remember(filteredMemories) {
        filteredMemories.count { MemoryKind.fromKey(it.kind) == MemoryKind.CONTEXT }
    }
    val knowledgeCount = remember(filteredMemories) {
        filteredMemories.count { MemoryKind.fromKey(it.kind) == MemoryKind.KNOWLEDGE }
    }

    val kindFiltered = remember(filteredMemories, selectedFilter) {
        when (selectedFilter) {
            MemorySpaceFilter.ALL -> filteredMemories
            MemorySpaceFilter.SNIPPET -> filteredMemories.filter { MemoryKind.fromKey(it.kind) == MemoryKind.SNIPPET }
            MemorySpaceFilter.CONTEXT -> filteredMemories.filter { MemoryKind.fromKey(it.kind) == MemoryKind.CONTEXT }
            MemorySpaceFilter.KNOWLEDGE -> filteredMemories.filter { MemoryKind.fromKey(it.kind) == MemoryKind.KNOWLEDGE }
            MemorySpaceFilter.PINNED -> filteredMemories.filter { it.pinnedContext }
        }
    }

    val availableCategories = remember(kindFiltered) {
        kindFiltered
            .map { it.category.ifBlank { "WORKSPACE" }.uppercase() }
            .distinct()
            .sorted()
    }

    val visibleMemories = remember(kindFiltered, selectedCategory) {
        val cat = selectedCategory
        if (cat == null) kindFiltered
        else kindFiltered.filter { it.category.ifBlank { "WORKSPACE" }.uppercase() == cat }
    }

    val groupedMemories = remember(visibleMemories) {
        visibleMemories.groupBy { it.category.ifBlank { "WORKSPACE" }.uppercase() }
    }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 148.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier,
    ) {
        // Memory Space Intelligence & Quick Actions Header
        item(key = "memory_space_intelligence_strip") {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.surfaceCard,
                border = BorderStroke(1.dp, colors.hairlineBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Dua Memory Space",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                            )
                            Text(
                                text = "$pinnedCount active AI context · $indexedDocsCount docs · $totalVectorsCount chunks",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                            )
                        }
                        if (pinnedCount > 0) {
                            DuaBadge(
                                text = "$pinnedCount Pinned",
                                tone = DuaTone.SUCCESS,
                            )
                        }
                    }

                    // Quick Create Snippets / Context / Knowledge row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        QuickCreateKindPill(
                            label = "+ Snippet",
                            icon = Icons.Outlined.Code,
                            testTag = "memory_quick_create_snippet",
                            onClick = { onQuickCreateKind(MemoryKind.SNIPPET) },
                        )
                        QuickCreateKindPill(
                            label = "+ Context",
                            icon = Icons.Outlined.Bolt,
                            testTag = "memory_quick_create_context",
                            onClick = { onQuickCreateKind(MemoryKind.CONTEXT) },
                        )
                        QuickCreateKindPill(
                            label = "+ Knowledge",
                            icon = Icons.Outlined.Description,
                            testTag = "memory_quick_create_knowledge",
                            onClick = { onQuickCreateKind(MemoryKind.KNOWLEDGE) },
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            onClick = onOpenGraph,
                            shape = RoundedCornerShape(14.dp),
                            color = colors.accentSoft,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("memory_open_graph_cta"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AccountTree,
                                    contentDescription = null,
                                    tint = colors.accentBrandText,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "Knowledge Graph",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.accentBrandText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        Surface(
                            onClick = onOpenEmbeddings,
                            shape = RoundedCornerShape(14.dp),
                            color = colors.surfaceMuted,
                            border = BorderStroke(1.dp, colors.hairlineBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("memory_open_embeddings_cta"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Hub,
                                    contentDescription = null,
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "Doc Embeddings",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Kind Filter Strip (All | Snippets | Context | Knowledge | AI Context)
        item(key = "memory_kind_filters") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    MemorySpaceFilter.ALL to filteredMemories.size,
                    MemorySpaceFilter.SNIPPET to snippetCount,
                    MemorySpaceFilter.CONTEXT to contextCount,
                    MemorySpaceFilter.KNOWLEDGE to knowledgeCount,
                    MemorySpaceFilter.PINNED to pinnedCount,
                ).forEach { (filter, count) ->
                    val active = selectedFilter == filter
                    Surface(
                        onClick = {
                            selectedFilter = filter
                            selectedCategory = null
                        },
                        shape = CircleShape,
                        color = if (active) colors.textPrimary else colors.surfaceCard,
                        border = BorderStroke(1.dp, if (active) colors.textPrimary else colors.hairlineBorder),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("memory_filter_${filter.key}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (filter == MemorySpaceFilter.PINNED) {
                                Icon(
                                    imageVector = Icons.Outlined.PushPin,
                                    contentDescription = null,
                                    tint = if (active) colors.canvasBg else colors.accentBrandText,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                            Text(
                                text = "${filter.label} ($count)",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (active) colors.canvasBg else colors.textPrimary,
                            )
                        }
                    }
                }
            }
        }

        // Category Filter Strip
        if (availableCategories.size > 1) {
            item(key = "memory_category_filters") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        onClick = { selectedCategory = null },
                        shape = CircleShape,
                        color = if (selectedCategory == null) colors.accentSoft else colors.surfaceMuted,
                        modifier = Modifier.height(48.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                            Text(
                                text = "All categories",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (selectedCategory == null) colors.accentBrandText else colors.textSecondary,
                            )
                        }
                    }
                    availableCategories.forEach { cat ->
                        val active = selectedCategory == cat
                        Surface(
                            onClick = { selectedCategory = if (active) null else cat },
                            shape = CircleShape,
                            color = if (active) colors.accentSoft else colors.surfaceMuted,
                            modifier = Modifier.height(48.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                Text(
                                    text = cat,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (active) colors.accentBrandText else colors.textSecondary,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Collapsible Memory Hubs (Profile, Next Actions, Artifacts, Meetings)
        item(key = "memory_hubs_toggle") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(role = Role.Button) { hubsExpanded = !hubsExpanded }
                    .padding(horizontal = 4.dp, vertical = 6.dp)
                    .testTag("memory_hubs_toggle"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "WORKSPACE HUBS (PROFILE · ACTIONS · ARTIFACTS · MEETINGS)",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = if (hubsExpanded) Icons.Rounded.ExpandMore else Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = if (hubsExpanded) "Collapse workspace hubs" else "Expand workspace hubs",
                    tint = colors.textSecondary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        if (hubsExpanded) {
            item(key = "memory_hubs") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    MemoryHubCard(
                        title = "My Profile",
                        subtitle = "Your work & life profile",
                        tileColor = TileCyan,
                        tileTint = TileInk,
                        icon = Icons.Outlined.PersonOutline,
                        testTag = "hub_my_profile",
                        onClick = onOpenMyProfile,
                    )
                    MemoryHubCard(
                        title = "Next Actions",
                        subtitle = "Anticipated upcoming",
                        tileColor = TileYellow,
                        tileTint = TileInk,
                        icon = Icons.Outlined.Schedule,
                        testTag = "hub_next_actions",
                        onClick = onOpenNextActions,
                    )
                    MemoryHubCard(
                        title = "My Artifacts",
                        subtitle = "All deliverables agents made",
                        tileColor = TileViolet,
                        tileTint = OnAccentWhite,
                        icon = Icons.Outlined.Inventory2,
                        testTag = "hub_my_artifacts",
                        onClick = onOpenMyArtifacts,
                    )
                    MemoryHubCard(
                        title = "My Meetings",
                        subtitle = "Recorded meetings: playback and minutes",
                        tileColor = WidgetForest,
                        tileTint = OnAccentWhite,
                        icon = Icons.Outlined.GraphicEq,
                        testTag = "hub_my_meetings",
                        onClick = onOpenMyMeetings,
                    )
                }
            }
        }

        if (memoriesState is DataUiState.Loading) {
            item(key = "memory_loading") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    DuaSkeleton(height = 104.dp)
                    DuaSkeleton(height = 104.dp)
                }
            }
        } else if (memoriesState is DataUiState.Error) {
            item(key = "memory_error") {
                DuaAlert(
                    title = "Failed to load Memory Space",
                    message = memoriesState.message,
                    tone = DuaTone.ERROR,
                )
            }
        } else if (groupedMemories.isEmpty()) {
            item(key = "memory_empty") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.surfaceMuted,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Description,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(28.dp),
                        )
                        Text(
                            text = "No memory items match this filter. Tap + Snippet, + Context, or + Knowledge to add items for your AI workspace.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                        )
                    }
                }
            }
        } else {
            groupedMemories.forEach { (category, categoryItems) ->
                val isCollapsed = category in collapsedCategories
                item(key = "cat_header_$category") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(role = Role.Button) {
                                collapsedCategories = if (isCollapsed) {
                                    collapsedCategories - category
                                } else {
                                    collapsedCategories + category
                                }
                            }
                            .padding(top = 6.dp, bottom = 2.dp, start = 2.dp, end = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = category,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textSecondary,
                            )
                            Text(
                                text = categoryItems.size.toString(),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary,
                            )
                        }
                        Icon(
                            imageVector = if (isCollapsed) Icons.AutoMirrored.Rounded.KeyboardArrowRight else Icons.Rounded.ExpandMore,
                            contentDescription = if (isCollapsed) "Expand $category" else "Collapse $category",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                if (!isCollapsed) {
                    items(categoryItems, key = { it.id }) { item ->
                        MemorySpaceItemCard(
                            item = item,
                            onInspect = { onSelectMemory(item) },
                            onTogglePin = { onTogglePinContext(item) },
                            onUseInChat = { onUseMemoryInChat(item) },
                        )
                    }
                }
            }
        }

        if (pagedMemories?.hasMore == true) {
            item(key = "memories_load_more") {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    TextButton(
                        onClick = onLoadMoreMemories,
                        enabled = !pagedMemories.isLoadingMore,
                        modifier = Modifier.testTag("memory_load_more_button"),
                    ) {
                        if (pagedMemories.isLoadingMore) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Text("Load more memories", color = colors.accentBrandText)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickCreateKindPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    testTag: String,
    onClick: () -> Unit,
) {
    val colors = DuaThemeTokens.colors
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = colors.surfaceMuted,
        border = BorderStroke(1.dp, colors.hairlineBorder),
        modifier = Modifier
            .height(48.dp)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.accentBrandText,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
            )
        }
    }
}
