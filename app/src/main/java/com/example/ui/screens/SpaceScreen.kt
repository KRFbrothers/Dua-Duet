package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DocumentEmbedding
import com.example.data.MemoryItem
import com.example.data.MemoryKind
import com.example.data.SpaceArtifact
import com.example.ui.components.BottomNavTab
import com.example.ui.components.DuaBottomNavigation
import com.example.ui.components.DuaSearchField
import com.example.ui.components.DuaSmartOrbState
import com.example.ui.components.DuaSmartPillFab
import com.example.ui.theme.DuaThemeTokens
import com.example.viewmodel.DataUiState
import com.example.viewmodel.MemoryOrganizerUiState
import com.example.viewmodel.PagedListState

enum class SpaceMode { ARTIFACT, MEMORY, EMBEDDINGS }

@Composable
fun SpaceScreen(
    artifactsState: DataUiState<PagedListState<SpaceArtifact>>,
    memoriesState: DataUiState<PagedListState<MemoryItem>>,
    embeddingsState: DataUiState<PagedListState<DocumentEmbedding>>,
    memoryOrganizerState: MemoryOrganizerUiState,
    kindFilter: String?,
    embeddingStatusFilter: String,
    reindexingEmbeddingIds: Set<String>,
    onKindFilterChange: (String?) -> Unit,
    onEmbeddingStatusFilterChange: (String) -> Unit,
    onLoadMoreArtifacts: () -> Unit,
    onLoadMoreMemories: () -> Unit,
    onLoadMoreEmbeddings: () -> Unit,
    onToggleBookmark: (SpaceArtifact) -> Unit,
    onCreateArtifact: (title: String, kind: String, summary: String) -> Unit,
    onCreateMemoryItem: (title: String, hub: String, kind: String, category: String, body: String, tags: String, pinnedContext: Boolean) -> Unit,
    onUpdateMemoryItem: (memory: MemoryItem, title: String, hub: String, kind: String, category: String, body: String, tags: String, pinnedContext: Boolean) -> Unit,
    onDeleteMemoryItem: (MemoryItem) -> Unit,
    onToggleMemoryPinnedContext: (MemoryItem) -> Unit,
    onEmbedMemory: (MemoryItem) -> Unit,
    onUseMemoryInChat: (MemoryItem) -> Unit,
    onOrganizeMemoryDraft: (title: String, body: String, currentKind: String) -> Unit,
    onClearMemoryOrganizer: () -> Unit,
    onEmbedArtifact: (SpaceArtifact) -> Unit,
    onCreateEmbedding: (title: String, sourceType: String, content: String, tags: String, analyzeWithGemini: Boolean) -> Unit,
    onImportEmbeddingUri: (Uri) -> Unit,
    onToggleEmbeddingInGraph: (DocumentEmbedding) -> Unit,
    onReindexEmbedding: (DocumentEmbedding) -> Unit,
    onUpdateEmbedding: (embedding: DocumentEmbedding, title: String, content: String, tags: String, hub: String, category: String) -> Unit,
    onDeleteEmbedding: (DocumentEmbedding) -> Unit,
    onOpenAgents: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenMyProfile: () -> Unit,
    onOpenNextActions: () -> Unit,
    onOpenMyArtifacts: () -> Unit,
    onOpenMyMeetings: () -> Unit,
    onSelectChat: () -> Unit,
    onSelectTasks: () -> Unit,
    isAiThinking: Boolean = false,
    pendingApprovalsCount: Int = 0,
    onSendVoicePrompt: (String) -> Unit = {},
    onOpenGlobalSearch: () -> Unit = {},
) {
    val colors = DuaThemeTokens.colors
    val context = LocalContext.current
    var spaceMode by rememberSaveable { mutableStateOf(SpaceMode.ARTIFACT) }
    var isGridView by rememberSaveable { mutableStateOf(false) }
    var isGraphView by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var filterMenuOpen by remember { mutableStateOf(false) }
    var createMenuOpen by remember { mutableStateOf(false) }
    var pendingCreateKind by remember { mutableStateOf<String?>(null) }
    var createMemoryInitialKind by remember { mutableStateOf<MemoryKind?>(null) }
    var showCreateEmbeddingDialog by remember { mutableStateOf(false) }
    var selectedArtifact by remember { mutableStateOf<SpaceArtifact?>(null) }
    var selectedMemory by remember { mutableStateOf<MemoryItem?>(null) }
    var selectedEmbedding by remember { mutableStateOf<DocumentEmbedding?>(null) }
    var isScrolledPast48 by remember { mutableStateOf(false) }
    var isVoiceCaptureActive by remember { mutableStateOf(false) }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        isVoiceCaptureActive = false
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull().orEmpty()
            if (spoken.isNotBlank()) {
                onSendVoicePrompt(spoken)
                onSelectChat()
            }
        }
    }

    val launchVoiceFromFab = {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to Dua")
        }
        if (intent.resolveActivity(context.packageManager) != null) {
            isVoiceCaptureActive = true
            speechLauncher.launch(intent)
        } else {
            onSelectChat()
        }
    }

    val pickMediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val fileName = uri.lastPathSegment?.substringAfterLast("/")?.take(60) ?: "Uploaded media"
            onCreateArtifact(fileName, "Upload", "Uploaded via Android Photo Picker")
        }
    }

    val allArtifacts = (artifactsState as? DataUiState.Success)?.data?.items.orEmpty()
    val filteredArtifacts = remember(allArtifacts, searchQuery) {
        allArtifacts.filter {
            searchQuery.isBlank() ||
                it.title.contains(searchQuery, ignoreCase = true) ||
                it.kind.contains(searchQuery, ignoreCase = true) ||
                it.summary.contains(searchQuery, ignoreCase = true)
        }
    }

    val pagedMemories = (memoriesState as? DataUiState.Success)?.data
    val allMemories = pagedMemories?.items.orEmpty()
    val filteredMemories = remember(allMemories, searchQuery) {
        allMemories.filter {
            searchQuery.isBlank() ||
                it.title.contains(searchQuery, ignoreCase = true) ||
                it.body.contains(searchQuery, ignoreCase = true) ||
                it.tags.contains(searchQuery, ignoreCase = true) ||
                it.category.contains(searchQuery, ignoreCase = true) ||
                MemoryKind.fromKey(it.kind).label.contains(searchQuery, ignoreCase = true)
        }
    }
    val activeSelectedMemory = selectedMemory?.let { sel ->
        allMemories.firstOrNull { it.id == sel.id } ?: sel
    }

    val allEmbeddings = (embeddingsState as? DataUiState.Success)?.data?.items.orEmpty()
    val embeddedSourceIds = remember(allEmbeddings) {
        allEmbeddings.mapNotNull { it.sourceRefId.takeIf { ref -> ref.isNotBlank() } }.toSet()
    }
    val activeSelectedEmbedding = selectedEmbedding?.let { sel ->
        allEmbeddings.firstOrNull { it.id == sel.id } ?: sel
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBg)
            .imePadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter)
                .statusBarsPadding(),
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Space",
                    style = MaterialTheme.typography.displaySmall,
                    color = colors.textPrimary,
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Surface(
                        onClick = onOpenGlobalSearch,
                        shape = CircleShape,
                        color = Color.Transparent,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("space_global_search_button")
                            .semantics { contentDescription = "Search workspace and commands" },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = colors.textPrimary,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                    }

                    Surface(
                        onClick = onOpenNotifications,
                        shape = CircleShape,
                        color = Color.Transparent,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("space_notifications_button")
                            .semantics { contentDescription = "Notifications" },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Notifications,
                                contentDescription = null,
                                tint = colors.textPrimary,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                    }

                    Box {
                        Surface(
                            onClick = {
                                when (spaceMode) {
                                    SpaceMode.ARTIFACT -> createMenuOpen = true
                                    SpaceMode.MEMORY -> {
                                        onClearMemoryOrganizer()
                                        createMemoryInitialKind = MemoryKind.KNOWLEDGE
                                    }
                                    SpaceMode.EMBEDDINGS -> showCreateEmbeddingDialog = true
                                }
                            },
                            shape = CircleShape,
                            color = colors.accentPrimary,
                            shadowElevation = 3.dp,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("space_create_fab")
                                .semantics { contentDescription = "Create in Space" },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = colors.onAccentPrimary,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = createMenuOpen,
                            onDismissRequest = { createMenuOpen = false },
                        ) {
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = colors.accentBrandText)
                                },
                                text = { Text("Create Anything with Agents") },
                                onClick = {
                                    createMenuOpen = false
                                    onOpenAgents()
                                },
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Outlined.Description, contentDescription = null) },
                                text = { Text("Cloud Document") },
                                onClick = {
                                    createMenuOpen = false
                                    pendingCreateKind = "Document"
                                },
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Outlined.Brush, contentDescription = null) },
                                text = { Text("Whiteboard") },
                                onClick = {
                                    createMenuOpen = false
                                    pendingCreateKind = "Whiteboard"
                                },
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Outlined.CloudUpload, contentDescription = null) },
                                text = { Text("Upload Photo") },
                                onClick = {
                                    createMenuOpen = false
                                    pickMediaLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Outlined.Hub, contentDescription = null) },
                                text = { Text("Embed Document to Graph") },
                                onClick = {
                                    createMenuOpen = false
                                    showCreateEmbeddingDialog = true
                                },
                            )
                        }
                    }
                }
            }

            // 3-Way Segmented Mode Switcher (Artifact | Memory | Embeddings)
            Surface(
                shape = CircleShape,
                color = colors.surfaceMuted,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    SpaceModeSegment(
                        label = "Artifact",
                        selected = spaceMode == SpaceMode.ARTIFACT,
                        onClick = { spaceMode = SpaceMode.ARTIFACT },
                        testTag = "space_mode_artifact",
                        modifier = Modifier.weight(1f),
                    )
                    SpaceModeSegment(
                        label = "Memory",
                        selected = spaceMode == SpaceMode.MEMORY,
                        onClick = { spaceMode = SpaceMode.MEMORY },
                        testTag = "space_mode_memory",
                        modifier = Modifier.weight(1f),
                    )
                    SpaceModeSegment(
                        label = "Embeddings",
                        selected = spaceMode == SpaceMode.EMBEDDINGS,
                        onClick = { spaceMode = SpaceMode.EMBEDDINGS },
                        testTag = "space_mode_embeddings",
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Search + Filter + View Toggle Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DuaSearchField(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = when (spaceMode) {
                        SpaceMode.ARTIFACT -> "Search artifacts"
                        SpaceMode.MEMORY -> "Search snippets, context & knowledge"
                        SpaceMode.EMBEDDINGS -> "Semantic search across docs & chunks"
                    },
                    testTag = "space_search_input",
                    modifier = Modifier.weight(1f),
                )

                if (spaceMode == SpaceMode.ARTIFACT) {
                    Box {
                        Surface(
                            onClick = { filterMenuOpen = true },
                            shape = CircleShape,
                            color = if (kindFilter != null) colors.accentPrimary.copy(alpha = 0.24f) else colors.surfaceMuted,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("space_filter_button")
                                .semantics { contentDescription = "Filter artifacts" },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Tune,
                                    contentDescription = null,
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = filterMenuOpen,
                            onDismissRequest = { filterMenuOpen = false },
                        ) {
                            listOf<String?>(null, "Document", "Whiteboard", "Web Page", "Upload").forEach { kind ->
                                DropdownMenuItem(
                                    text = { Text(kind ?: "All") },
                                    onClick = {
                                        filterMenuOpen = false
                                        onKindFilterChange(kind)
                                    },
                                )
                            }
                        }
                    }
                } else if (spaceMode == SpaceMode.EMBEDDINGS) {
                    Surface(
                        onClick = {
                            spaceMode = SpaceMode.MEMORY
                            isGraphView = true
                        },
                        shape = CircleShape,
                        color = colors.surfaceMuted,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("space_embeddings_to_graph_button")
                            .semantics { contentDescription = "View Knowledge Graph" },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.AccountTree,
                                contentDescription = null,
                                tint = colors.accentBrandText,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                }

                if (spaceMode != SpaceMode.EMBEDDINGS) {
                    Surface(
                        shape = CircleShape,
                        color = colors.surfaceMuted,
                        modifier = Modifier.height(48.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val listSelected = if (spaceMode == SpaceMode.ARTIFACT) !isGridView else !isGraphView
                            Surface(
                                onClick = {
                                    if (spaceMode == SpaceMode.ARTIFACT) isGridView = false else isGraphView = false
                                },
                                shape = CircleShape,
                                color = Color.Transparent,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("space_view_list")
                                    .semantics { contentDescription = "List view" },
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (listSelected) colors.surfaceCard else Color.Transparent,
                                        modifier = Modifier.size(44.dp, 40.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.FormatListBulleted,
                                                contentDescription = null,
                                                tint = colors.textPrimary,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            }
                            Surface(
                                onClick = {
                                    if (spaceMode == SpaceMode.ARTIFACT) isGridView = true else isGraphView = true
                                },
                                shape = CircleShape,
                                color = Color.Transparent,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("space_view_alt")
                                    .semantics {
                                        contentDescription = if (spaceMode == SpaceMode.ARTIFACT) "Grid view" else "Graph view"
                                    },
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (!listSelected) colors.surfaceCard else Color.Transparent,
                                        modifier = Modifier.size(44.dp, 40.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = if (spaceMode == SpaceMode.ARTIFACT) Icons.Outlined.GridView else Icons.Outlined.AccountTree,
                                                contentDescription = null,
                                                tint = colors.textPrimary,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            when (spaceMode) {
                SpaceMode.ARTIFACT -> SpaceArtifactsSection(
                    artifactsState = artifactsState,
                    filteredArtifacts = filteredArtifacts,
                    isGridView = isGridView,
                    embeddedSourceIds = embeddedSourceIds,
                    onSelectArtifact = { selectedArtifact = it },
                    onToggleBookmark = onToggleBookmark,
                    onLoadMoreArtifacts = onLoadMoreArtifacts,
                    onScrolledPastThreshold = { isScrolledPast48 = it },
                    modifier = Modifier.weight(1f),
                )

                SpaceMode.MEMORY -> if (!isGraphView) {
                    SpaceMemoryListSection(
                        memoriesState = memoriesState,
                        filteredMemories = filteredMemories,
                        indexedDocsCount = allEmbeddings.count { it.status == "Indexed" && it.includedInGraph },
                        totalVectorsCount = allEmbeddings.filter { it.includedInGraph }.sumOf { it.chunkCount },
                        onOpenGraph = {
                            isScrolledPast48 = false
                            isGraphView = true
                        },
                        onOpenEmbeddings = {
                            isScrolledPast48 = false
                            spaceMode = SpaceMode.EMBEDDINGS
                        },
                        onOpenMyProfile = onOpenMyProfile,
                        onOpenNextActions = onOpenNextActions,
                        onOpenMyArtifacts = onOpenMyArtifacts,
                        onOpenMyMeetings = onOpenMyMeetings,
                        onQuickCreateKind = { kind ->
                            onClearMemoryOrganizer()
                            createMemoryInitialKind = kind
                        },
                        onSelectMemory = { mem ->
                            onClearMemoryOrganizer()
                            selectedMemory = mem
                        },
                        onTogglePinContext = onToggleMemoryPinnedContext,
                        onUseMemoryInChat = onUseMemoryInChat,
                        onLoadMoreMemories = onLoadMoreMemories,
                        onScrolledPastThreshold = { isScrolledPast48 = it },
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    SpaceKnowledgeGraph(
                        memories = filteredMemories,
                        embeddings = allEmbeddings,
                        searchQuery = searchQuery,
                        onSelectMemory = { mem ->
                            onClearMemoryOrganizer()
                            selectedMemory = mem
                        },
                        onSelectEmbedding = { selectedEmbedding = it },
                        onOpenHub = { hubKey ->
                            when (hubKey) {
                                "profile" -> onOpenMyProfile()
                                "actions" -> onOpenNextActions()
                                "artifacts" -> onOpenMyArtifacts()
                                "meetings" -> onOpenMyMeetings()
                                else -> onOpenMyProfile()
                            }
                        },
                        onManageEmbeddings = {
                            isScrolledPast48 = false
                            spaceMode = SpaceMode.EMBEDDINGS
                        },
                        modifier = Modifier.weight(1f),
                    )
                }

                SpaceMode.EMBEDDINGS -> SpaceEmbeddingsSection(
                    embeddingsState = embeddingsState,
                    artifacts = allArtifacts,
                    statusFilter = embeddingStatusFilter,
                    searchQuery = searchQuery,
                    reindexingIds = reindexingEmbeddingIds,
                    onStatusFilterChange = onEmbeddingStatusFilterChange,
                    onLoadMoreEmbeddings = onLoadMoreEmbeddings,
                    onToggleGraphInclusion = onToggleEmbeddingInGraph,
                    onReindexWithGemini = onReindexEmbedding,
                    onImportFileUri = onImportEmbeddingUri,
                    onOpenCreateDialog = { showCreateEmbeddingDialog = true },
                    onInspectEmbedding = { selectedEmbedding = it },
                    onEmbedArtifact = onEmbedArtifact,
                    onScrolledPastThreshold = { isScrolledPast48 = it },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        val fabState = when {
            isVoiceCaptureActive -> DuaSmartOrbState.VOICE
            isAiThinking -> DuaSmartOrbState.THINKING
            pendingApprovalsCount > 0 -> DuaSmartOrbState.APPROVAL
            else -> DuaSmartOrbState.IDLE
        }
        val isFabCollapsed = isScrolledPast48 && fabState == DuaSmartOrbState.IDLE

        DuaSmartPillFab(
            state = fabState,
            pendingApprovals = pendingApprovalsCount.coerceAtLeast(1),
            isCollapsed = isFabCollapsed,
            onTap = {
                if (fabState == DuaSmartOrbState.APPROVAL) {
                    onSelectTasks()
                } else {
                    onSelectChat()
                }
            },
            onLongPressVoice = launchVoiceFromFab,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 16.dp, bottom = 92.dp),
            testTagName = "space_smart_pill_fab",
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(20.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, colors.canvasBg.copy(alpha = 0.97f)),
                        ),
                    ),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.canvasBg.copy(alpha = 0.97f)),
                contentAlignment = Alignment.Center,
            ) {
                DuaBottomNavigation(
                    selectedTab = BottomNavTab.SPACE,
                    onSelectChat = onSelectChat,
                    onSelectTasks = onSelectTasks,
                    onSelectSpace = { },
                    onOpenAgents = onOpenAgents,
                )
            }
        }
    }

    pendingCreateKind?.let { kind ->
        CreateArtifactDialog(
            kind = kind,
            onDismiss = { pendingCreateKind = null },
            onConfirm = { title, summary ->
                onCreateArtifact(title, kind, summary)
                pendingCreateKind = null
            },
        )
    }

    createMemoryInitialKind?.let { initialKind ->
        MemoryEditorBottomSheet(
            existingMemory = null,
            initialKind = initialKind.key,
            organizerState = memoryOrganizerState,
            isEmbeddedInGraph = false,
            onDismiss = { createMemoryInitialKind = null },
            onOrganizeWithGemini = onOrganizeMemoryDraft,
            onClearOrganizer = onClearMemoryOrganizer,
            onSave = { title, hub, kind, category, body, tags, pinned ->
                onCreateMemoryItem(title, hub, kind, category, body, tags, pinned)
                createMemoryInitialKind = null
            },
        )
    }

    if (showCreateEmbeddingDialog) {
        CreateEmbeddingDialog(
            onDismiss = { showCreateEmbeddingDialog = false },
            onConfirm = { title, sourceType, content, tags, analyze ->
                onCreateEmbedding(title, sourceType, content, tags, analyze)
                showCreateEmbeddingDialog = false
                spaceMode = SpaceMode.EMBEDDINGS
            },
        )
    }

    selectedArtifact?.let { artifact ->
        ArtifactDetailDialog(
            artifact = artifact,
            isEmbedded = artifact.id in embeddedSourceIds,
            onDismiss = { selectedArtifact = null },
            onEmbedArtifact = {
                onEmbedArtifact(artifact)
                selectedArtifact = null
                spaceMode = SpaceMode.EMBEDDINGS
            },
        )
    }

    activeSelectedMemory?.let { mem ->
        MemoryEditorBottomSheet(
            existingMemory = mem,
            organizerState = memoryOrganizerState,
            isEmbeddedInGraph = mem.id in embeddedSourceIds,
            onDismiss = { selectedMemory = null },
            onOrganizeWithGemini = onOrganizeMemoryDraft,
            onClearOrganizer = onClearMemoryOrganizer,
            onSave = { title, hub, kind, category, body, tags, pinned ->
                onUpdateMemoryItem(mem, title, hub, kind, category, body, tags, pinned)
            },
            onUseInChat = { chosen ->
                onUseMemoryInChat(chosen)
            },
            onEmbedToGraph = { chosen ->
                onEmbedMemory(chosen)
                spaceMode = SpaceMode.EMBEDDINGS
            },
            onDelete = { chosen ->
                onDeleteMemoryItem(chosen)
                selectedMemory = null
            },
        )
    }

    activeSelectedEmbedding?.let { emb ->
        ManageEmbeddingBottomSheet(
            embedding = emb,
            isReindexing = emb.id in reindexingEmbeddingIds,
            onDismiss = { selectedEmbedding = null },
            onSave = { title, content, tags, hub, category ->
                onUpdateEmbedding(emb, title, content, tags, hub, category)
            },
            onReindex = { onReindexEmbedding(emb) },
            onDelete = {
                onDeleteEmbedding(emb)
                selectedEmbedding = null
            },
        )
    }
}

@Composable
private fun SpaceModeSegment(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val colors = DuaThemeTokens.colors
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) colors.surfaceCard else Color.Transparent,
        shadowElevation = if (selected) 1.dp else 0.dp,
        modifier = modifier
            .height(48.dp)
            .testTag(testTag),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                ),
                color = if (selected) colors.textPrimary else colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
