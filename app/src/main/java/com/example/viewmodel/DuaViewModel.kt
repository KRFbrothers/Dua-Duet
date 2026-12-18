package com.example.viewmodel

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.text.format.DateUtils
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.DuaAiService
import com.example.ai.ExtractedMemoryCandidate
import com.example.ai.GroundedMemoryItem
import com.example.ai.MemoryOrganizationResult
import com.example.ai.MemoryRelevanceScorer
import com.example.data.AgentExecutionMetric
import com.example.data.AppearancePreferences
import com.example.data.AutomationRule
import com.example.data.Channel
import com.example.data.ChatMessage
import com.example.data.ComputerNode
import com.example.data.CustomAgent
import com.example.data.DeviceSessionItem
import com.example.data.DocumentEmbedding
import com.example.data.DuaRepository
import com.example.data.MemoryItem
import com.example.data.MemoryKind
import com.example.data.PagedSlice
import com.example.data.SpaceArtifact
import com.example.data.TaskPriority
import com.example.data.TaskStatus
import com.example.data.UserProfile
import com.example.data.WorkflowSerializer
import com.example.data.WorkflowStep
import com.example.data.WorkflowStepType
import com.example.data.WorkflowTriggerType
import com.example.data.WorkspaceExportPayload
import com.example.data.WorkspaceExportScope
import com.example.data.WorkspaceJsonExporter
import com.example.data.WorkspaceTask
import com.example.ui.components.DuaRunStatus
import com.example.ui.components.DuaStepOutcome
import com.example.ui.components.DuaTraceStep
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date
import java.util.Locale

private class UserStoppedGenerationException : CancellationException("Generation stopped by user")

sealed interface DataUiState<out T> {
    data object Loading : DataUiState<Nothing>
    data class Success<T>(val data: T) : DataUiState<T>
    data class Error(val message: String) : DataUiState<Nothing>
}

data class PagedListState<T>(
    val items: List<T> = emptyList(),
    val hasMore: Boolean = false,
    val isLoadingMore: Boolean = false,
)

private data class PagedAppendState<T>(
    val extraItems: List<T> = emptyList(),
    val cursor: DocumentSnapshot? = null,
    val hasMore: Boolean? = null,
    val isLoadingMore: Boolean = false,
)

data class ChatStreamUiState(
    val isStreaming: Boolean = false,
    val thinkingStatus: String = "",
    val streamingText: String = "",
    val thinkingModeHigh: Boolean = true,
    val attachedBitmap: Bitmap? = null,
    val attachmentLabel: String? = null,
    val attachedMemoryIds: Set<String> = emptySet(),
    val lastGroundedMemories: List<GroundedMemoryItem> = emptyList(),
    val errorMessage: String? = null,
    val runStatus: DuaRunStatus = DuaRunStatus.Idle,
    val lastFailedPrompt: String? = null,
)

data class MemoryOrganizerUiState(
    val isOrganizing: Boolean = false,
    val suggestion: MemoryOrganizationResult? = null,
    val errorMessage: String? = null,
)

data class MemoryExtractionUiState(
    val isOpen: Boolean = false,
    val isExtracting: Boolean = false,
    val isSaving: Boolean = false,
    val channelName: String = "Everything",
    val candidates: List<ExtractedMemoryCandidate> = emptyList(),
    val errorMessage: String? = null,
)

data class DreamUiState(
    val isDreaming: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
)

data class WorkflowStepRunResult(
    val stepId: String,
    val stepTitle: String,
    val agentName: String,
    val output: String,
    val modelUsed: String,
    val persistedAction: String = "",
)

data class WorkflowRunUiState(
    val isRunning: Boolean = false,
    val activeRuleId: String? = null,
    val activeStepIndex: Int = -1,
    val statusLabel: String = "",
    val stepResults: List<WorkflowStepRunResult> = emptyList(),
    val errorMessage: String? = null,
)

data class WorkspaceExportUiState(
    val isGenerating: Boolean = false,
    val isSaving: Boolean = false,
    val selectedScope: WorkspaceExportScope = WorkspaceExportScope.ALL,
    val payload: WorkspaceExportPayload? = null,
    val errorMessage: String? = null,
    val statusMessage: String? = null,
)

data class TaskExecutionUiState(
    val runningTaskIds: Set<String> = emptySet(),
    val activeStepLabelByTaskId: Map<String, String> = emptyMap(),
    val stepsByTaskId: Map<String, List<DuaTraceStep>> = emptyMap(),
    val errorByTaskId: Map<String, String> = emptyMap(),
)

data class SessionsUiState(
    val showAllSessions: Boolean = false,
    val checkedLabel: String = "",
    val sessions: List<DeviceSessionItem> = emptyList(),
    val computers: List<ComputerNode> = emptyList(),
)

private data class SessionsLocalPrefs(
    val showAllSessions: Boolean = false,
    val checkedLabel: String = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date()),
    val customComputers: List<ComputerNode> = emptyList(),
)

@OptIn(ExperimentalCoroutinesApi::class)
class DuaViewModel(
    private val repository: DuaRepository,
    private val aiService: DuaAiService,
    private val preferences: AppearancePreferences,
    val currentUserId: String,
) : ViewModel() {

    private val _activeChannelId = MutableStateFlow("everything")
    val activeChannelId: StateFlow<String> = _activeChannelId.asStateFlow()

    private val _chatUiState = MutableStateFlow(ChatStreamUiState())
    val chatUiState: StateFlow<ChatStreamUiState> = _chatUiState.asStateFlow()

    private val _dreamUiState = MutableStateFlow(DreamUiState())
    val dreamUiState: StateFlow<DreamUiState> = _dreamUiState.asStateFlow()

    private val _memoryOrganizerUiState = MutableStateFlow(MemoryOrganizerUiState())
    val memoryOrganizerUiState: StateFlow<MemoryOrganizerUiState> = _memoryOrganizerUiState.asStateFlow()

    private val _memoryExtractionState = MutableStateFlow(MemoryExtractionUiState())
    val memoryExtractionState: StateFlow<MemoryExtractionUiState> = _memoryExtractionState.asStateFlow()

    private val _workflowRunUiState = MutableStateFlow(WorkflowRunUiState())
    val workflowRunUiState: StateFlow<WorkflowRunUiState> = _workflowRunUiState.asStateFlow()

    private val _exportUiState = MutableStateFlow(WorkspaceExportUiState())
    val exportUiState: StateFlow<WorkspaceExportUiState> = _exportUiState.asStateFlow()

    private val _taskExecutionState = MutableStateFlow(TaskExecutionUiState())
    val taskExecutionState: StateFlow<TaskExecutionUiState> = _taskExecutionState.asStateFlow()

    private val _sessionsLocalPrefs = MutableStateFlow(SessionsLocalPrefs())
    private var activeChatJob: Job? = null
    private val taskExecutionJobs = mutableMapOf<String, Job>()

    private val _actionBannerMessage = MutableStateFlow<String?>(null)
    val actionBannerMessage: StateFlow<String?> = _actionBannerMessage.asStateFlow()

    val appearanceMode: StateFlow<String> = preferences.appearanceMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), "system")

    val accentColor: StateFlow<String> = preferences.accentColor
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), "clay")

    val onboardingSeen: StateFlow<Boolean> = preferences.onboardingSeen
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), true)

    val notificationTypes: StateFlow<Set<String>> = preferences.notificationChannelsEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), setOf("tasks", "agents"))

    val autoMemoryGroundingEnabled: StateFlow<Boolean> = preferences.autoMemoryGroundingEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), true)

    val profileState: StateFlow<DataUiState<UserProfile?>> =
        repository.observeProfile(currentUserId).toDataUiState("Failed to load profile")

    val channelsState: StateFlow<DataUiState<List<Channel>>> =
        repository.observeChannels(currentUserId).toDataUiState("Failed to load channels")

    // --- Paginated Messages (latest page live + older pages via cursor) ---
    private val _olderMessagesByChannel = MutableStateFlow<Map<String, PagedAppendState<ChatMessage>>>(emptyMap())
    private val _latestMessageCursor = mutableMapOf<String, DocumentSnapshot?>()
    private val _latestMessageHasMore = mutableMapOf<String, Boolean>()

    val messagesState: StateFlow<DataUiState<PagedListState<ChatMessage>>> =
        _activeChannelId.flatMapLatest { chId ->
            combine(
                repository.observeLatestMessages(currentUserId, chId)
                    .onEach { slice ->
                        _latestMessageCursor[chId] = slice.lastSnapshot
                        _latestMessageHasMore[chId] = slice.hasMore
                    },
                _olderMessagesByChannel,
            ) { liveSlice, olderMap ->
                val older = olderMap[chId]
                val combined = (older?.extraItems.orEmpty() + liveSlice.items).distinctBy { it.id }
                PagedListState(
                    items = combined,
                    hasMore = older?.hasMore ?: liveSlice.hasMore,
                    isLoadingMore = older?.isLoadingMore == true,
                )
            }
        }.toDataUiState("Failed to load messages")

    // --- Filtered & Paginated Artifacts (Space & My Artifacts screens) ---
    private val _artifactKindFilter = MutableStateFlow<String?>(null)
    val artifactKindFilter: StateFlow<String?> = _artifactKindFilter.asStateFlow()
    private val _artifactExtra = MutableStateFlow(PagedAppendState<SpaceArtifact>())
    private var latestArtifactLiveSlice: PagedSlice<SpaceArtifact>? = null

    val artifactsState: StateFlow<DataUiState<PagedListState<SpaceArtifact>>> =
        _artifactKindFilter.flatMapLatest { kind ->
            combine(
                repository.observeArtifacts(currentUserId, kindFilter = kind)
                    .onEach { latestArtifactLiveSlice = it },
                _artifactExtra,
            ) { live, extra ->
                PagedListState(
                    items = (live.items + extra.extraItems).distinctBy { it.id },
                    hasMore = extra.hasMore ?: live.hasMore,
                    isLoadingMore = extra.isLoadingMore,
                )
            }
        }.toDataUiState("Failed to load artifacts")

    private val _artifactSourceFilter = MutableStateFlow<String?>("My chats")
    val artifactSourceFilter: StateFlow<String?> = _artifactSourceFilter.asStateFlow()
    private val _myArtifactExtra = MutableStateFlow(PagedAppendState<SpaceArtifact>())
    private var latestMyArtifactLiveSlice: PagedSlice<SpaceArtifact>? = null

    val myArtifactsState: StateFlow<DataUiState<PagedListState<SpaceArtifact>>> =
        _artifactSourceFilter.flatMapLatest { sourceTag ->
            combine(
                repository.observeArtifacts(currentUserId, sourceTagFilter = sourceTag)
                    .onEach { latestMyArtifactLiveSlice = it },
                _myArtifactExtra,
            ) { live, extra ->
                PagedListState(
                    items = (live.items + extra.extraItems).distinctBy { it.id },
                    hasMore = extra.hasMore ?: live.hasMore,
                    isLoadingMore = extra.isLoadingMore,
                )
            }
        }.toDataUiState("Failed to load artifacts")

    // --- Hub-Scoped & Paginated Memories ---
    private val _memoryExtrasByHub = mutableMapOf(
        "profile" to MutableStateFlow(PagedAppendState<MemoryItem>()),
        "actions" to MutableStateFlow(PagedAppendState<MemoryItem>()),
        "meetings" to MutableStateFlow(PagedAppendState<MemoryItem>()),
        "topic" to MutableStateFlow(PagedAppendState<MemoryItem>()),
    )
    private val _latestMemorySliceByHub = mutableMapOf<String, PagedSlice<MemoryItem>?>()

    private fun buildHubMemoryState(hub: String): StateFlow<DataUiState<PagedListState<MemoryItem>>> {
        val extraFlow = _memoryExtrasByHub.getValue(hub)
        return combine(
            repository.observeMemoriesByHub(currentUserId, hub)
                .onEach { _latestMemorySliceByHub[hub] = it },
            extraFlow,
        ) { live, extra ->
            PagedListState(
                items = (live.items + extra.extraItems).distinctBy { it.id },
                hasMore = extra.hasMore ?: live.hasMore,
                isLoadingMore = extra.isLoadingMore,
            )
        }.toDataUiState("Failed to load memories")
    }

    val profileMemoriesState: StateFlow<DataUiState<PagedListState<MemoryItem>>> = buildHubMemoryState("profile")
    val actionMemoriesState: StateFlow<DataUiState<PagedListState<MemoryItem>>> = buildHubMemoryState("actions")
    val meetingMemoriesState: StateFlow<DataUiState<PagedListState<MemoryItem>>> = buildHubMemoryState("meetings")
    val topicMemoriesState: StateFlow<DataUiState<PagedListState<MemoryItem>>> = buildHubMemoryState("topic")

    // --- Unified Memory Space (Snippets, Context, Knowledge across all hubs) ---
    private val _allMemoriesExtra = MutableStateFlow(PagedAppendState<MemoryItem>())
    private var latestAllMemoriesLiveSlice: PagedSlice<MemoryItem>? = null

    val allMemoriesState: StateFlow<DataUiState<PagedListState<MemoryItem>>> =
        combine(
            repository.observeAllMemories(currentUserId)
                .onEach { latestAllMemoriesLiveSlice = it },
            _allMemoriesExtra,
        ) { live, extra ->
            PagedListState(
                items = (live.items + extra.extraItems).distinctBy { it.id },
                hasMore = extra.hasMore ?: live.hasMore,
                isLoadingMore = extra.isLoadingMore,
            )
        }.toDataUiState("Failed to load memory space")

    val activeContextMemories: StateFlow<List<MemoryItem>> =
        allMemoriesState.map { state ->
            (state as? DataUiState.Success)?.data?.items
                ?.filter { it.pinnedContext }
                .orEmpty()
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList(),
        )

    // --- Filtered & Paginated Automations ---
    private val _automationCategory = MutableStateFlow("my")
    val automationCategory: StateFlow<String> = _automationCategory.asStateFlow()
    private val _automationOnlyEnabled = MutableStateFlow(false)
    val automationOnlyEnabled: StateFlow<Boolean> = _automationOnlyEnabled.asStateFlow()
    private val _automationExtra = MutableStateFlow(PagedAppendState<AutomationRule>())
    private var latestAutomationLiveSlice: PagedSlice<AutomationRule>? = null

    val automationsState: StateFlow<DataUiState<PagedListState<AutomationRule>>> =
        combine(_automationCategory, _automationOnlyEnabled) { cat, onlyEnabled -> cat to onlyEnabled }
            .flatMapLatest { (cat, onlyEnabled) ->
                combine(
                    repository.observeAutomations(currentUserId, cat, onlyEnabled)
                        .onEach { latestAutomationLiveSlice = it },
                    _automationExtra,
                ) { live, extra ->
                    PagedListState(
                        items = (live.items + extra.extraItems).distinctBy { it.id },
                        hasMore = extra.hasMore ?: live.hasMore,
                        isLoadingMore = extra.isLoadingMore,
                    )
                }
            }.toDataUiState("Failed to load automations")

    // --- Type-Scoped & Paginated Agents ---
    private val _soloAgentsExtra = MutableStateFlow(PagedAppendState<CustomAgent>())
    private var latestSoloAgentsLiveSlice: PagedSlice<CustomAgent>? = null
    val soloAgentsState: StateFlow<DataUiState<PagedListState<CustomAgent>>> =
        combine(
            repository.observeAgents(currentUserId, teamAgent = false)
                .onEach { latestSoloAgentsLiveSlice = it },
            _soloAgentsExtra,
        ) { live, extra ->
            PagedListState(
                items = (live.items + extra.extraItems).distinctBy { it.id },
                hasMore = extra.hasMore ?: live.hasMore,
                isLoadingMore = extra.isLoadingMore,
            )
        }.toDataUiState("Failed to load agents")

    private val _teamAgentsExtra = MutableStateFlow(PagedAppendState<CustomAgent>())
    private var latestTeamAgentsLiveSlice: PagedSlice<CustomAgent>? = null
    val teamAgentsState: StateFlow<DataUiState<PagedListState<CustomAgent>>> =
        combine(
            repository.observeAgents(currentUserId, teamAgent = true)
                .onEach { latestTeamAgentsLiveSlice = it },
            _teamAgentsExtra,
        ) { live, extra ->
            PagedListState(
                items = (live.items + extra.extraItems).distinctBy { it.id },
                hasMore = extra.hasMore ?: live.hasMore,
                isLoadingMore = extra.isLoadingMore,
            )
        }.toDataUiState("Failed to load agent teams")

    // --- Filtered & Paginated Document Embeddings ---
    private val _embeddingStatusFilter = MutableStateFlow("All")
    val embeddingStatusFilter: StateFlow<String> = _embeddingStatusFilter.asStateFlow()
    private val _embeddingExtra = MutableStateFlow(PagedAppendState<DocumentEmbedding>())
    private var latestEmbeddingLiveSlice: PagedSlice<DocumentEmbedding>? = null
    private val _reindexingEmbeddingIds = MutableStateFlow<Set<String>>(emptySet())
    val reindexingEmbeddingIds: StateFlow<Set<String>> = _reindexingEmbeddingIds.asStateFlow()

    val embeddingsState: StateFlow<DataUiState<PagedListState<DocumentEmbedding>>> =
        _embeddingStatusFilter.flatMapLatest { status ->
            combine(
                repository.observeEmbeddings(currentUserId, statusFilter = status)
                    .onEach { latestEmbeddingLiveSlice = it },
                _embeddingExtra,
            ) { live, extra ->
                PagedListState(
                    items = (live.items + extra.extraItems).distinctBy { it.id },
                    hasMore = extra.hasMore ?: live.hasMore,
                    isLoadingMore = extra.isLoadingMore,
                )
            }
        }.toDataUiState("Failed to load document embeddings")

    val agentMetricsState: StateFlow<DataUiState<List<AgentExecutionMetric>>> =
        repository.observeAgentMetrics(currentUserId).toDataUiState("Failed to load agent telemetry")

    val tasksState: StateFlow<DataUiState<List<WorkspaceTask>>> =
        repository.observeTasks(currentUserId).toDataUiState("Failed to load tasks")

    val sessionsUiState: StateFlow<SessionsUiState> =
        combine(_sessionsLocalPrefs, agentMetricsState, tasksState, channelsState) { prefs, metricsRes, tasksRes, channelsRes ->
            val metrics = (metricsRes as? DataUiState.Success)?.data.orEmpty()
            val tasks = (tasksRes as? DataUiState.Success)?.data.orEmpty()
            val channels = (channelsRes as? DataUiState.Success)?.data.orEmpty()

            val now = System.currentTimeMillis()
            val liveSessions = metrics.take(30).map { metric ->
                val timestampMs = metric.createdAt?.toDate()?.time
                val relTime = if (timestampMs != null) {
                    DateUtils.getRelativeTimeSpanString(timestampMs, now, DateUtils.MINUTE_IN_MILLIS).toString()
                } else {
                    "just now"
                }
                val durationLabel = String.format(Locale.US, "%.1fs", metric.executionMs / 1000.0)
                val statusLabel = if (metric.success) {
                    "Completed"
                } else {
                    metric.errorSummary.ifBlank { "Couldn't finish" }.take(44)
                }
                val kindLabel = metric.sourceKind.replaceFirstChar { it.uppercase() }
                val channelHint = channels.firstOrNull {
                    it.name.equals(metric.channelName, ignoreCase = true) ||
                        it.id.equals(metric.channelName.replace("-", "_"), ignoreCase = true)
                }?.id ?: "everything"

                DeviceSessionItem(
                    id = metric.id.ifBlank { "${metric.agentName}_${metric.executionMs}" },
                    title = "${metric.agentName.ifBlank { "Dua Assistant" }} · #${metric.channelName}",
                    subtitle = "$statusLabel · $relTime · $kindLabel · ${metric.modelUsed} ($durationLabel, ${metric.totalTokens} tok)",
                    hasError = !metric.success,
                    channelHint = channelHint,
                )
            }

            val needsInputCount = tasks.count {
                !it.completed && it.status == TaskStatus.NEEDS_INPUT.key
            }
            val liveNodes = buildList {
                add(
                    ComputerNode(
                        id = "comp_android_local",
                        name = "This Android workspace",
                        detail = "Online · Memory Space synced",
                        online = true,
                        isCloud = false,
                    )
                )
                addAll(prefs.customComputers)
                add(
                    ComputerNode(
                        id = "comp_cloud_runtime",
                        name = "Dua Cloud Runtime",
                        detail = "Always on · ${liveSessions.size} recorded runs",
                        online = true,
                        isCloud = true,
                        actionHint = if (needsInputCount > 0) "$needsInputCount tasks need input" else "",
                    )
                )
            }

            SessionsUiState(
                showAllSessions = prefs.showAllSessions,
                checkedLabel = prefs.checkedLabel,
                sessions = liveSessions,
                computers = liveNodes,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = SessionsUiState(
                checkedLabel = _sessionsLocalPrefs.value.checkedLabel,
            ),
        )

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val seedRes = repository.ensureSeededWorkspace(currentUserId)
            if (seedRes.isFailure) {
                Log.w(TAG, "Workspace seed warning", seedRes.exceptionOrNull())
            }
        }
    }

    private fun <T> Flow<T>.toDataUiState(fallbackError: String): StateFlow<DataUiState<T>> =
        this.map<T, DataUiState<T>> { DataUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, fallbackError, root)
                emit(DataUiState.Error(root.localizedMessage ?: fallbackError))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = DataUiState.Loading,
            )

    fun loadOlderMessages() {
        val chId = _activeChannelId.value
        val currentOlder = _olderMessagesByChannel.value[chId] ?: PagedAppendState()
        val cursor = currentOlder.cursor ?: _latestMessageCursor[chId] ?: return
        val hasMore = currentOlder.hasMore ?: (_latestMessageHasMore[chId] == true)
        if (!hasMore || currentOlder.isLoadingMore) return

        viewModelScope.launch {
            _olderMessagesByChannel.update { map ->
                map + (chId to currentOlder.copy(isLoadingMore = true))
            }
            val res = repository.loadOlderMessages(currentUserId, chId, cursor)
            res.onSuccess { page ->
                _olderMessagesByChannel.update { map ->
                    val latest = map[chId] ?: PagedAppendState()
                    map + (chId to PagedAppendState(
                        extraItems = (page.items + latest.extraItems).distinctBy { it.id },
                        cursor = page.lastSnapshot ?: cursor,
                        hasMore = page.hasMore,
                        isLoadingMore = false,
                    ))
                }
            }.onFailure { err ->
                _olderMessagesByChannel.update { map ->
                    map + (chId to (map[chId] ?: currentOlder).copy(isLoadingMore = false))
                }
                _actionBannerMessage.value = err.localizedMessage ?: "Failed to load older messages."
            }
        }
    }

    fun setArtifactKindFilter(kind: String?) {
        if (_artifactKindFilter.value == kind) return
        _artifactExtra.value = PagedAppendState()
        latestArtifactLiveSlice = null
        _artifactKindFilter.value = kind
    }

    fun loadMoreArtifacts() {
        val extra = _artifactExtra.value
        val cursor = extra.cursor ?: latestArtifactLiveSlice?.lastSnapshot ?: return
        val hasMore = extra.hasMore ?: (latestArtifactLiveSlice?.hasMore == true)
        if (!hasMore || extra.isLoadingMore) return

        viewModelScope.launch {
            _artifactExtra.update { it.copy(isLoadingMore = true) }
            val res = repository.loadMoreArtifacts(
                userId = currentUserId,
                kindFilter = _artifactKindFilter.value,
                sourceTagFilter = null,
                afterSnapshot = cursor,
            )
            res.onSuccess { page ->
                _artifactExtra.update { cur ->
                    PagedAppendState(
                        extraItems = (cur.extraItems + page.items).distinctBy { it.id },
                        cursor = page.lastSnapshot ?: cursor,
                        hasMore = page.hasMore,
                        isLoadingMore = false,
                    )
                }
            }.onFailure { err ->
                _artifactExtra.update { it.copy(isLoadingMore = false) }
                _actionBannerMessage.value = err.localizedMessage ?: "Failed to load more artifacts."
            }
        }
    }

    fun setArtifactSourceFilter(sourceTag: String?) {
        val normalized = sourceTag?.takeUnless { it.equals("All", ignoreCase = true) }
        if (_artifactSourceFilter.value == normalized) return
        _myArtifactExtra.value = PagedAppendState()
        latestMyArtifactLiveSlice = null
        _artifactSourceFilter.value = normalized
    }

    fun loadMoreMyArtifacts() {
        val extra = _myArtifactExtra.value
        val cursor = extra.cursor ?: latestMyArtifactLiveSlice?.lastSnapshot ?: return
        val hasMore = extra.hasMore ?: (latestMyArtifactLiveSlice?.hasMore == true)
        if (!hasMore || extra.isLoadingMore) return

        viewModelScope.launch {
            _myArtifactExtra.update { it.copy(isLoadingMore = true) }
            val res = repository.loadMoreArtifacts(
                userId = currentUserId,
                kindFilter = null,
                sourceTagFilter = _artifactSourceFilter.value,
                afterSnapshot = cursor,
            )
            res.onSuccess { page ->
                _myArtifactExtra.update { cur ->
                    PagedAppendState(
                        extraItems = (cur.extraItems + page.items).distinctBy { it.id },
                        cursor = page.lastSnapshot ?: cursor,
                        hasMore = page.hasMore,
                        isLoadingMore = false,
                    )
                }
            }.onFailure { err ->
                _myArtifactExtra.update { it.copy(isLoadingMore = false) }
                _actionBannerMessage.value = err.localizedMessage ?: "Failed to load more artifacts."
            }
        }
    }

    fun loadMoreMemories(hub: String) {
        val extraFlow = _memoryExtrasByHub[hub] ?: return
        val extra = extraFlow.value
        val live = _latestMemorySliceByHub[hub]
        val cursor = extra.cursor ?: live?.lastSnapshot ?: return
        val hasMore = extra.hasMore ?: (live?.hasMore == true)
        if (!hasMore || extra.isLoadingMore) return

        viewModelScope.launch {
            extraFlow.update { it.copy(isLoadingMore = true) }
            val res = repository.loadMoreMemoriesByHub(currentUserId, hub, cursor)
            res.onSuccess { page ->
                extraFlow.update { cur ->
                    PagedAppendState(
                        extraItems = (cur.extraItems + page.items).distinctBy { it.id },
                        cursor = page.lastSnapshot ?: cursor,
                        hasMore = page.hasMore,
                        isLoadingMore = false,
                    )
                }
            }.onFailure { err ->
                extraFlow.update { it.copy(isLoadingMore = false) }
                _actionBannerMessage.value = err.localizedMessage ?: "Failed to load more memories."
            }
        }
    }

    fun loadMoreAllMemories() {
        val extra = _allMemoriesExtra.value
        val cursor = extra.cursor ?: latestAllMemoriesLiveSlice?.lastSnapshot ?: return
        val hasMore = extra.hasMore ?: (latestAllMemoriesLiveSlice?.hasMore == true)
        if (!hasMore || extra.isLoadingMore) return

        viewModelScope.launch {
            _allMemoriesExtra.update { it.copy(isLoadingMore = true) }
            val res = repository.loadMoreAllMemories(currentUserId, cursor)
            res.onSuccess { page ->
                _allMemoriesExtra.update { cur ->
                    PagedAppendState(
                        extraItems = (cur.extraItems + page.items).distinctBy { it.id },
                        cursor = page.lastSnapshot ?: cursor,
                        hasMore = page.hasMore,
                        isLoadingMore = false,
                    )
                }
            }.onFailure { err ->
                _allMemoriesExtra.update { it.copy(isLoadingMore = false) }
                _actionBannerMessage.value = err.localizedMessage ?: "Failed to load more memories."
            }
        }
    }

    fun setAutomationFilter(category: String, onlyEnabled: Boolean) {
        if (_automationCategory.value == category && _automationOnlyEnabled.value == onlyEnabled) return
        _automationExtra.value = PagedAppendState()
        latestAutomationLiveSlice = null
        _automationCategory.value = category
        _automationOnlyEnabled.value = onlyEnabled
    }

    fun loadMoreAutomations() {
        val extra = _automationExtra.value
        val cursor = extra.cursor ?: latestAutomationLiveSlice?.lastSnapshot ?: return
        val hasMore = extra.hasMore ?: (latestAutomationLiveSlice?.hasMore == true)
        if (!hasMore || extra.isLoadingMore) return

        viewModelScope.launch {
            _automationExtra.update { it.copy(isLoadingMore = true) }
            val res = repository.loadMoreAutomations(
                userId = currentUserId,
                category = _automationCategory.value,
                onlyEnabled = _automationOnlyEnabled.value,
                afterSnapshot = cursor,
            )
            res.onSuccess { page ->
                _automationExtra.update { cur ->
                    PagedAppendState(
                        extraItems = (cur.extraItems + page.items).distinctBy { it.id },
                        cursor = page.lastSnapshot ?: cursor,
                        hasMore = page.hasMore,
                        isLoadingMore = false,
                    )
                }
            }.onFailure { err ->
                _automationExtra.update { it.copy(isLoadingMore = false) }
                _actionBannerMessage.value = err.localizedMessage ?: "Failed to load more automations."
            }
        }
    }

    fun loadMoreAgents(teamAgent: Boolean) {
        val extraFlow = if (teamAgent) _teamAgentsExtra else _soloAgentsExtra
        val liveSlice = if (teamAgent) latestTeamAgentsLiveSlice else latestSoloAgentsLiveSlice
        val extra = extraFlow.value
        val cursor = extra.cursor ?: liveSlice?.lastSnapshot ?: return
        val hasMore = extra.hasMore ?: (liveSlice?.hasMore == true)
        if (!hasMore || extra.isLoadingMore) return

        viewModelScope.launch {
            extraFlow.update { it.copy(isLoadingMore = true) }
            val res = repository.loadMoreAgents(currentUserId, teamAgent, cursor)
            res.onSuccess { page ->
                extraFlow.update { cur ->
                    PagedAppendState(
                        extraItems = (cur.extraItems + page.items).distinctBy { it.id },
                        cursor = page.lastSnapshot ?: cursor,
                        hasMore = page.hasMore,
                        isLoadingMore = false,
                    )
                }
            }.onFailure { err ->
                extraFlow.update { it.copy(isLoadingMore = false) }
                _actionBannerMessage.value = err.localizedMessage ?: "Failed to load more agents."
            }
        }
    }

    fun selectChannel(channelId: String) {
        if (channelId.isNotBlank()) {
            _activeChannelId.value = channelId
            _chatUiState.update {
                it.copy(
                    errorMessage = null,
                    runStatus = DuaRunStatus.Idle,
                    lastFailedPrompt = null,
                )
            }
        }
    }

    fun selectChannelByName(channelName: String) {
        val channels = (channelsState.value as? DataUiState.Success)?.data.orEmpty()
        val found = channels.firstOrNull {
            it.name.equals(channelName, ignoreCase = true) ||
                it.id.equals(channelName.replace("-", "_"), ignoreCase = true)
        }
        if (found != null) {
            selectChannel(found.id)
        }
    }

    fun toggleThinkingMode() {
        _chatUiState.update { it.copy(thinkingModeHigh = !it.thinkingModeHigh) }
    }

    fun dismissChatError() {
        _chatUiState.update {
            it.copy(
                errorMessage = null,
                runStatus = if (it.runStatus is DuaRunStatus.Error) DuaRunStatus.Idle else it.runStatus,
            )
        }
    }

    fun retryLastChatMessage() {
        val prompt = _chatUiState.value.lastFailedPrompt?.takeIf { it.isNotBlank() } ?: return
        sendChatMessage(prompt)
    }

    fun stopChatGeneration() {
        if (!_chatUiState.value.isStreaming) return
        activeChatJob?.cancel(UserStoppedGenerationException())
    }

    fun clearBanner() {
        _actionBannerMessage.value = null
    }

    fun attachImageFromUri(contentResolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            try {
                val bitmap = withContext(Dispatchers.IO) {
                    decodeSampledBitmap(contentResolver, uri, 1280)
                }
                if (bitmap != null) {
                    _chatUiState.update {
                        it.copy(
                            attachedBitmap = bitmap,
                            attachmentLabel = "Image attached",
                            errorMessage = null,
                        )
                    }
                } else {
                    _chatUiState.update { it.copy(errorMessage = "Could not decode selected image.") }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Image attachment failed", e)
                _chatUiState.update { it.copy(errorMessage = "Unable to attach image.") }
            }
        }
    }

    fun clearAttachment() {
        _chatUiState.update { it.copy(attachedBitmap = null, attachmentLabel = null) }
    }

    fun toggleChatMemoryAttachment(memoryId: String) {
        if (memoryId.isBlank()) return
        _chatUiState.update { state ->
            val nextIds = if (memoryId in state.attachedMemoryIds) {
                state.attachedMemoryIds - memoryId
            } else {
                state.attachedMemoryIds + memoryId
            }
            state.copy(attachedMemoryIds = nextIds)
        }
    }

    fun clearChatMemoryAttachments() {
        _chatUiState.update { it.copy(attachedMemoryIds = emptySet()) }
    }

    fun toggleAutoMemoryGrounding() {
        val next = !autoMemoryGroundingEnabled.value
        viewModelScope.launch {
            preferences.setAutoMemoryGroundingEnabled(next)
        }
    }

    fun sendChatMessage(rawPrompt: String) {
        val trimmed = rawPrompt.trim()
        val currentAttachment = _chatUiState.value.attachedBitmap
        val currentAttachmentLabel = _chatUiState.value.attachmentLabel.orEmpty()
        if (trimmed.isBlank() && currentAttachment == null) return
        val promptToSend = trimmed.ifBlank { "Please inspect this attached image." }
        if (_chatUiState.value.isStreaming) return

        val cachedMessages = (messagesState.value as? DataUiState.Success)?.data?.items
        launchChatStream(
            promptToSend = promptToSend,
            attachedImage = currentAttachment,
            attachmentLabel = currentAttachmentLabel,
            historyOverride = cachedMessages,
            saveUserMessage = true,
            deleteMessageIdBeforeStream = null,
        )
    }

    fun regenerateLastAssistantReply() {
        if (_chatUiState.value.isStreaming) return
        val channelId = _activeChannelId.value
        viewModelScope.launch {
            val currentMessages = (messagesState.value as? DataUiState.Success)?.data?.items
                ?: repository.getRecentMessages(currentUserId, channelId, 18)
            val lastAssistant = currentMessages.lastOrNull()
            if (lastAssistant == null || lastAssistant.role != "assistant") return@launch
            val lastUserIdx = currentMessages.indexOfLast { it.role == "user" }
            if (lastUserIdx < 0) return@launch
            val targetPrompt = currentMessages[lastUserIdx].content.trim()
            if (targetPrompt.isBlank()) return@launch
            val historyBeforeUser = currentMessages.take(lastUserIdx)
            launchChatStream(
                promptToSend = targetPrompt,
                attachedImage = null,
                attachmentLabel = "",
                historyOverride = historyBeforeUser,
                saveUserMessage = false,
                deleteMessageIdBeforeStream = lastAssistant.id.takeIf { it.isNotBlank() },
            )
        }
    }

    private fun launchChatStream(
        promptToSend: String,
        attachedImage: Bitmap?,
        attachmentLabel: String,
        historyOverride: List<ChatMessage>?,
        saveUserMessage: Boolean,
        deleteMessageIdBeforeStream: String?,
    ) {
        val channelId = _activeChannelId.value
        val channels = (channelsState.value as? DataUiState.Success)?.data.orEmpty()
        val activeChannel = channels.firstOrNull { it.id == channelId }
        val channelName = activeChannel?.name ?: "Everything"
        val channelSubtitle = activeChannel?.subtitle.orEmpty()
        val agentName = activeChannel?.agentName.orEmpty()
        val highThinking = _chatUiState.value.thinkingModeHigh
        val attachedIds = _chatUiState.value.attachedMemoryIds
        val loadedMemories = (allMemoriesState.value as? DataUiState.Success)?.data?.items
        val loadedEmbeddings = (embeddingsState.value as? DataUiState.Success)?.data?.items
        val autoGrounding = autoMemoryGroundingEnabled.value

        activeChatJob?.cancel()
        activeChatJob = viewModelScope.launch {
            val ctxStartMs = System.currentTimeMillis()
            val traceSteps = mutableListOf<DuaTraceStep>()
            val initialThinkingLabel = if (highThinking) {
                "Thinking High · gemini-4-carbon…"
            } else {
                "Thinking · gemini-4-carbon…"
            }
            _chatUiState.update {
                it.copy(
                    isStreaming = true,
                    thinkingStatus = initialThinkingLabel,
                    streamingText = "",
                    attachedBitmap = null,
                    attachmentLabel = null,
                    attachedMemoryIds = emptySet(),
                    lastGroundedMemories = emptyList(),
                    errorMessage = null,
                    lastFailedPrompt = null,
                    runStatus = DuaRunStatus.ToolCall(
                        label = if (autoGrounding) {
                            "Retrieving relevant Memory Space items…"
                        } else {
                            "Loading pinned Memory context…"
                        }
                    ),
                )
            }

            if (!deleteMessageIdBeforeStream.isNullOrBlank()) {
                repository.deleteMessage(currentUserId, channelId, deleteMessageIdBeforeStream)
            }

            val history = historyOverride ?: repository.getRecentMessages(currentUserId, channelId, 15)
            val activeAgent = repository.findAgentByName(currentUserId, agentName)
            val candidateMemories = if (loadedMemories != null && loadedMemories.size >= 40) {
                loadedMemories
            } else {
                val fetched = repository.getGroundingMemories(currentUserId, limit = 80)
                if (loadedMemories != null) {
                    (loadedMemories + fetched).distinctBy { it.id }
                } else {
                    fetched
                }
            }
            val candidateEmbeddings = if (!loadedEmbeddings.isNullOrEmpty()) {
                loadedEmbeddings
            } else if (autoGrounding) {
                repository.getGraphEmbeddingsForGrounding(currentUserId, limit = 40)
            } else {
                emptyList()
            }
            val recallResult = MemoryRelevanceScorer.selectRelevantMemories(
                userPrompt = promptToSend,
                channelName = channelName,
                allMemories = candidateMemories,
                attachedIds = attachedIds,
                embeddings = candidateEmbeddings,
                maxItems = 8,
                channelSubtitle = channelSubtitle,
                autoGroundingEnabled = autoGrounding,
            )
            val memoryContextItems = recallResult.selectedMemories
            val groundedItems = recallResult.groundedItems
            _chatUiState.update { it.copy(lastGroundedMemories = groundedItems) }

            val ctxDurationMs = (System.currentTimeMillis() - ctxStartMs).coerceAtLeast(1L)
            traceSteps += DuaTraceStep(
                id = "context",
                label = "Loaded ${history.size} channel messages",
                outcome = DuaStepOutcome.COMPLETED,
                durationLabel = "${ctxDurationMs}ms",
            )
            if (groundedItems.isNotEmpty()) {
                val breakdown = buildList {
                    if (recallResult.pinnedCount > 0) add("${recallResult.pinnedCount} pinned")
                    if (recallResult.attachedCount > 0) add("${recallResult.attachedCount} attached")
                    if (recallResult.autoMatchedMemories.isNotEmpty()) {
                        val titles = recallResult.autoMatchedMemories
                            .joinToString(", ") { it.title.trim().take(24) }
                            .take(56)
                        add("${recallResult.autoMatchedMemories.size} auto ($titles)")
                    }
                }.joinToString(" · ")
                traceSteps += DuaTraceStep(
                    id = "memory_recall",
                    label = "Grounded with ${groundedItems.size} memories: $breakdown",
                    outcome = DuaStepOutcome.COMPLETED,
                )
            }

            if (saveUserMessage) {
                val userSaveRes = repository.addMessage(
                    userId = currentUserId,
                    channelId = channelId,
                    role = "user",
                    content = promptToSend,
                    channelTag = channelName,
                    attachmentLabel = attachmentLabel,
                )
                if (userSaveRes.isFailure) {
                    val msg = userSaveRes.exceptionOrNull()?.localizedMessage ?: "Failed to save message."
                    val failedSteps = traceSteps + DuaTraceStep(
                        id = "save_user",
                        label = "Failed to save prompt to #$channelName",
                        outcome = DuaStepOutcome.FAILED,
                    )
                    _chatUiState.update {
                        it.copy(
                            isStreaming = false,
                            thinkingStatus = "",
                            errorMessage = msg,
                            lastFailedPrompt = promptToSend,
                            runStatus = DuaRunStatus.Error(summary = msg, traceSteps = failedSteps),
                        )
                    }
                    return@launch
                }
            } else {
                traceSteps += DuaTraceStep(
                    id = "regenerate",
                    label = "Regenerating response for #$channelName",
                    outcome = DuaStepOutcome.COMPLETED,
                )
            }

            _chatUiState.update {
                it.copy(runStatus = DuaRunStatus.Thinking(label = initialThinkingLabel))
            }

            val callStartMs = System.currentTimeMillis()
            val promptEstTokens = (promptToSend.length / 4).coerceAtLeast(12)
            var latestPartialText = ""
            try {
                val reply = aiService.streamChatReply(
                    historyMessages = history,
                    userPrompt = promptToSend,
                    attachedImage = attachedImage,
                    thinkingModeHigh = highThinking,
                    agentName = agentName,
                    agentSystemPrompt = activeAgent?.systemPrompt.orEmpty(),
                    channelName = channelName,
                    channelSubtitle = channelSubtitle,
                    memoryContextItems = memoryContextItems,
                    groundedMemories = groundedItems,
                    onThinkingUpdate = { status ->
                        _chatUiState.update { state ->
                            state.copy(
                                thinkingStatus = status,
                                runStatus = if (state.streamingText.isBlank()) {
                                    DuaRunStatus.Thinking(label = status)
                                } else {
                                    state.runStatus
                                },
                            )
                        }
                    },
                    onPartialText = { partial ->
                        latestPartialText = partial
                        _chatUiState.update {
                            it.copy(
                                streamingText = partial,
                                runStatus = DuaRunStatus.Streaming(label = "Streaming · gemini-4-carbon"),
                            )
                        }
                    },
                )

                val assistantSaveRes = repository.addMessage(
                    userId = currentUserId,
                    channelId = channelId,
                    role = "assistant",
                    content = reply.content,
                    thoughtSummary = reply.thoughtSummary,
                    channelTag = channelName,
                )
                repository.recordAgentMetric(
                    userId = currentUserId,
                    agentName = agentName.ifBlank { "Dua Assistant" },
                    teamAgent = activeAgent?.teamAgent == true,
                    sourceKind = "chat",
                    channelName = channelName,
                    modelUsed = reply.modelUsed,
                    executionMs = reply.executionMs,
                    promptTokens = reply.promptTokens,
                    outputTokens = reply.outputTokens,
                    totalTokens = reply.totalTokens,
                    success = assistantSaveRes.isSuccess,
                    errorSummary = assistantSaveRes.exceptionOrNull()?.localizedMessage.orEmpty(),
                )
                val execSeconds = String.format(Locale.US, "%.1fs", reply.executionMs / 1000.0)
                traceSteps += DuaTraceStep(
                    id = "reason",
                    label = "${reply.modelUsed} · ${reply.outputTokens} output tokens",
                    outcome = DuaStepOutcome.COMPLETED,
                    durationLabel = execSeconds,
                )
                if (assistantSaveRes.isFailure) {
                    val errText = assistantSaveRes.exceptionOrNull()?.localizedMessage
                        ?: "Failed to save assistant reply."
                    traceSteps += DuaTraceStep(
                        id = "save_reply",
                        label = "Could not persist reply",
                        outcome = DuaStepOutcome.FAILED,
                    )
                    _chatUiState.update {
                        it.copy(
                            errorMessage = errText,
                            runStatus = DuaRunStatus.Error(summary = errText, traceSteps = traceSteps),
                        )
                    }
                } else {
                    traceSteps += DuaTraceStep(
                        id = "save_reply",
                        label = "Saved reply to #$channelName",
                        outcome = DuaStepOutcome.COMPLETED,
                    )
                    _chatUiState.update {
                        it.copy(
                            runStatus = DuaRunStatus.Completed(
                                summary = "${reply.modelUsed} · $execSeconds",
                                traceSteps = traceSteps,
                            ),
                        )
                    }
                }
            } catch (_: UserStoppedGenerationException) {
                val elapsedMs = (System.currentTimeMillis() - callStartMs).coerceAtLeast(1L)
                val execSeconds = String.format(Locale.US, "%.1fs", elapsedMs / 1000.0)
                val partialSaved = latestPartialText.trim()
                val hasPartial = partialSaved.isNotEmpty()
                withContext(NonCancellable) {
                    if (hasPartial) {
                        val outEst = (partialSaved.length / 4).coerceAtLeast(4)
                        val partialSaveRes = repository.addMessage(
                            userId = currentUserId,
                            channelId = channelId,
                            role = "assistant",
                            content = partialSaved,
                            thoughtSummary = "Stopped by user mid-stream · $execSeconds partial reply",
                            channelTag = channelName,
                        )
                        repository.recordAgentMetric(
                            userId = currentUserId,
                            agentName = agentName.ifBlank { "Dua Assistant" },
                            teamAgent = activeAgent?.teamAgent == true,
                            sourceKind = "chat",
                            channelName = channelName,
                            modelUsed = "gemini-4-carbon",
                            executionMs = elapsedMs,
                            promptTokens = promptEstTokens,
                            outputTokens = outEst,
                            totalTokens = promptEstTokens + outEst,
                            success = partialSaveRes.isSuccess,
                            errorSummary = "Stopped mid-stream",
                        )
                        traceSteps += DuaTraceStep(
                            id = "reason",
                            label = if (partialSaveRes.isSuccess) {
                                "Stopped mid-stream · partial reply saved"
                            } else {
                                "Stopped mid-stream · partial save failed"
                            },
                            outcome = DuaStepOutcome.CANCELLED,
                            durationLabel = execSeconds,
                        )
                        _chatUiState.update {
                            it.copy(
                                runStatus = DuaRunStatus.Stopped(
                                    summary = if (partialSaveRes.isSuccess) "Stopped · partial saved" else "Stopped",
                                    hasPartialOutput = partialSaveRes.isSuccess,
                                    traceSteps = traceSteps,
                                ),
                            )
                        }
                    } else {
                        repository.recordAgentMetric(
                            userId = currentUserId,
                            agentName = agentName.ifBlank { "Dua Assistant" },
                            teamAgent = activeAgent?.teamAgent == true,
                            sourceKind = "chat",
                            channelName = channelName,
                            modelUsed = "gemini-4-carbon",
                            executionMs = elapsedMs,
                            promptTokens = promptEstTokens,
                            outputTokens = 0,
                            totalTokens = promptEstTokens,
                            success = false,
                            errorSummary = "Stopped before output",
                        )
                        traceSteps += DuaTraceStep(
                            id = "reason",
                            label = "Stopped before output started",
                            outcome = DuaStepOutcome.CANCELLED,
                            durationLabel = execSeconds,
                        )
                        _chatUiState.update {
                            it.copy(
                                lastFailedPrompt = promptToSend,
                                runStatus = DuaRunStatus.Stopped(
                                    summary = "Stopped",
                                    hasPartialOutput = false,
                                    traceSteps = traceSteps,
                                ),
                            )
                        }
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI chat timed out", e)
                val elapsedMs = System.currentTimeMillis() - callStartMs
                repository.recordAgentMetric(
                    userId = currentUserId,
                    agentName = agentName.ifBlank { "Dua Assistant" },
                    teamAgent = activeAgent?.teamAgent == true,
                    sourceKind = "chat",
                    channelName = channelName,
                    modelUsed = "gemini-4-carbon",
                    executionMs = elapsedMs,
                    promptTokens = promptEstTokens,
                    outputTokens = 0,
                    totalTokens = promptEstTokens,
                    success = false,
                    errorSummary = "Chat response timed out",
                )
                val errText = "Response timed out. Please try again."
                traceSteps += DuaTraceStep(
                    id = "reason",
                    label = "Model reasoning timed out",
                    outcome = DuaStepOutcome.FAILED,
                    durationLabel = String.format(Locale.US, "%.1fs", elapsedMs / 1000.0),
                )
                _chatUiState.update {
                    it.copy(
                        errorMessage = errText,
                        lastFailedPrompt = promptToSend,
                        runStatus = DuaRunStatus.Error(summary = errText, traceSteps = traceSteps),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI chat failed", e)
                val elapsedMs = System.currentTimeMillis() - callStartMs
                repository.recordAgentMetric(
                    userId = currentUserId,
                    agentName = agentName.ifBlank { "Dua Assistant" },
                    teamAgent = activeAgent?.teamAgent == true,
                    sourceKind = "chat",
                    channelName = channelName,
                    modelUsed = "gemini-4-carbon",
                    executionMs = elapsedMs,
                    promptTokens = promptEstTokens,
                    outputTokens = 0,
                    totalTokens = promptEstTokens,
                    success = false,
                    errorSummary = e.localizedMessage ?: "AI chat failure",
                )
                val errText = e.localizedMessage ?: "Unable to reach Gemini right now."
                traceSteps += DuaTraceStep(
                    id = "reason",
                    label = errText,
                    outcome = DuaStepOutcome.FAILED,
                    durationLabel = String.format(Locale.US, "%.1fs", elapsedMs / 1000.0),
                )
                _chatUiState.update {
                    it.copy(
                        errorMessage = errText,
                        lastFailedPrompt = promptToSend,
                        runStatus = DuaRunStatus.Error(summary = errText, traceSteps = traceSteps),
                    )
                }
            } finally {
                _chatUiState.update {
                    it.copy(isStreaming = false, thinkingStatus = "", streamingText = "")
                }
            }
        }
    }

    fun createNewChannel(
        name: String,
        subtitle: String,
        badgeColor: String = "blush",
        iconKey: String = "check",
        onCreated: () -> Unit = {},
    ) {
        viewModelScope.launch {
            val res = repository.createChannel(
                userId = currentUserId,
                name = name,
                subtitle = subtitle,
                badgeColor = badgeColor,
                iconKey = iconKey,
            )
            res.onSuccess { newId ->
                _activeChannelId.value = newId
                onCreated()
            }.onFailure { err ->
                _actionBannerMessage.value = err.localizedMessage ?: "Could not create channel."
            }
        }
    }

    val activeChannelPlugins: StateFlow<Set<String>> =
        _activeChannelId.flatMapLatest { chId ->
            preferences.channelPluginsFlow(chId)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = setOf("files_docs", "calendar", "team_chat"),
        )

    fun toggleActiveChannelPlugin(pluginKey: String) {
        val channelId = _activeChannelId.value
        viewModelScope.launch {
            preferences.toggleChannelPlugin(channelId, pluginKey)
        }
    }

    fun updateChannelDetails(
        channel: Channel,
        name: String,
        subtitle: String,
        badgeColor: String,
        iconKey: String,
    ) {
        viewModelScope.launch {
            repository.updateChannel(
                userId = currentUserId,
                channelId = channel.id,
                name = name,
                subtitle = subtitle,
                badgeColor = badgeColor,
                iconKey = iconKey,
                agentName = channel.agentName,
            ).onSuccess {
                _actionBannerMessage.value = "Updated #${name.trim()}"
            }.onFailure { err ->
                _actionBannerMessage.value = err.localizedMessage ?: "Could not update channel."
            }
        }
    }

    fun archiveChannel(
        channel: Channel,
        onArchived: () -> Unit = {},
    ) {
        if (channel.rootChannel) {
            _actionBannerMessage.value = "Your main channel cannot be archived."
            return
        }
        viewModelScope.launch {
            repository.deleteChannel(currentUserId, channel.id)
                .onSuccess {
                    if (_activeChannelId.value == channel.id) {
                        val fallback = (channelsState.value as? DataUiState.Success)?.data
                            ?.firstOrNull { it.rootChannel || it.id != channel.id }?.id
                            ?: "everything"
                        _activeChannelId.value = fallback
                    }
                    _actionBannerMessage.value = "Archived #${channel.name}"
                    onArchived()
                }
                .onFailure { err ->
                    _actionBannerMessage.value = err.localizedMessage ?: "Could not archive channel."
                }
        }
    }

    fun launchAgentChat(agent: CustomAgent, onReady: () -> Unit) {
        launchTeamWithTask(agent = agent, initialGoal = "", onReady = onReady)
    }

    fun launchTeamWithTask(agent: CustomAgent, initialGoal: String, onReady: () -> Unit) {
        viewModelScope.launch {
            val channels = (channelsState.value as? DataUiState.Success)?.data.orEmpty()
            val existing = channels.firstOrNull {
                it.agentName.equals(agent.name, ignoreCase = true) ||
                    it.name.equals(agent.name, ignoreCase = true)
            }
            val targetChannelId = if (existing != null) {
                existing.id
            } else {
                val res = repository.createAgentChannelWithGreeting(currentUserId, agent)
                val newId = res.getOrNull()
                if (newId == null) {
                    _actionBannerMessage.value =
                        res.exceptionOrNull()?.localizedMessage ?: "Could not start agent chat."
                    return@launch
                }
                newId
            }

            _activeChannelId.value = targetChannelId
            onReady()

            val cleanGoal = initialGoal.trim()
            if (cleanGoal.isNotBlank()) {
                sendChatMessage(cleanGoal)
            }
        }
    }

    fun createAgentOrTeam(
        name: String,
        description: String,
        systemPrompt: String,
        teamAgent: Boolean,
        department: String,
        tags: String,
        memberCount: Int,
    ) {
        viewModelScope.launch {
            val res = repository.createAgent(
                userId = currentUserId,
                name = name,
                description = description,
                systemPrompt = systemPrompt,
                teamAgent = teamAgent,
                department = department,
                tags = tags,
                memberCount = memberCount,
            )
            res.onSuccess {
                _actionBannerMessage.value = if (teamAgent) "Created team $name" else "Created agent $name"
            }.onFailure { err ->
                _actionBannerMessage.value = err.localizedMessage ?: "Could not save agent."
            }
        }
    }

    fun updateAgent(
        agent: CustomAgent,
        name: String,
        description: String,
        systemPrompt: String,
        department: String,
        tags: String,
        memberCount: Int,
    ) {
        viewModelScope.launch {
            val res = repository.updateAgent(
                userId = currentUserId,
                agent = agent,
                name = name,
                description = description,
                systemPrompt = systemPrompt,
                department = department,
                tags = tags,
                memberCount = memberCount,
            )
            res.onSuccess {
                _actionBannerMessage.value = "Saved changes to ${name.trim()}"
            }.onFailure { err ->
                _actionBannerMessage.value = err.localizedMessage ?: "Could not update agent."
            }
        }
    }

    fun deleteAgent(agent: CustomAgent) {
        viewModelScope.launch {
            val res = repository.deleteAgent(currentUserId, agent.id)
            res.onSuccess {
                _actionBannerMessage.value = "Removed ${agent.name}"
            }.onFailure { err ->
                _actionBannerMessage.value = err.localizedMessage ?: "Could not remove agent."
            }
        }
    }

    fun createAutomation(title: String, schedule: String, category: String, agentName: String) {
        viewModelScope.launch {
            val res = repository.createAutomation(currentUserId, title, schedule, category, agentName)
            res.onSuccess {
                _actionBannerMessage.value = "Added automation $title"
            }.onFailure { err ->
                _actionBannerMessage.value = err.localizedMessage ?: "Could not create automation."
            }
        }
    }

    fun updateAutomation(
        rule: AutomationRule,
        title: String,
        schedule: String,
        category: String,
        agentName: String,
    ) {
        viewModelScope.launch {
            val res = repository.updateAutomation(
                userId = currentUserId,
                rule = rule,
                title = title,
                schedule = schedule,
                category = category,
                agentName = agentName,
            )
            res.onSuccess {
                _actionBannerMessage.value = "Updated ${title.trim()}"
            }.onFailure { err ->
                _actionBannerMessage.value = err.localizedMessage ?: "Could not update automation."
            }
        }
    }

    fun saveWorkflowAutomation(
        existingRule: AutomationRule?,
        title: String,
        category: String,
        enabled: Boolean,
        triggerType: String,
        triggerConfig: String,
        steps: List<WorkflowStep>,
        onSaved: (String) -> Unit = {},
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isBlank()) return
        val normalizedSteps = steps.take(10).ifEmpty {
            listOf(
                WorkflowStep(
                    id = "step_1",
                    stepType = WorkflowStepType.AGENT_PROMPT.key,
                    title = cleanTitle.take(90),
                    agentName = "Content Creator",
                    targetChannel = "Everything",
                    instruction = "Execute $cleanTitle workflow.",
                )
            )
        }
        val summarySchedule = WorkflowSerializer.buildScheduleSummary(triggerType, triggerConfig, normalizedSteps)
        val leadAgent = normalizedSteps.firstOrNull()?.agentName?.ifBlank { "Dua Assistant" } ?: "Dua Assistant"

        viewModelScope.launch {
            if (existingRule == null || existingRule.id.isBlank()) {
                val res = repository.createAutomation(
                    userId = currentUserId,
                    title = cleanTitle,
                    schedule = summarySchedule,
                    category = category,
                    agentName = leadAgent,
                    enabled = enabled,
                    triggerType = triggerType,
                    triggerConfig = triggerConfig,
                    steps = normalizedSteps,
                )
                res.onSuccess { newId ->
                    _actionBannerMessage.value = "Saved workflow $cleanTitle (${normalizedSteps.size} steps)"
                    onSaved(newId)
                }.onFailure { err ->
                    _actionBannerMessage.value = err.localizedMessage ?: "Could not save workflow."
                }
            } else {
                val res = repository.updateAutomation(
                    userId = currentUserId,
                    rule = existingRule,
                    title = cleanTitle,
                    schedule = summarySchedule,
                    category = category,
                    agentName = leadAgent,
                    enabled = enabled,
                    triggerType = triggerType,
                    triggerConfig = triggerConfig,
                    steps = normalizedSteps,
                )
                res.onSuccess {
                    _actionBannerMessage.value = "Updated workflow $cleanTitle (${normalizedSteps.size} steps)"
                    onSaved(existingRule.id)
                }.onFailure { err ->
                    _actionBannerMessage.value = err.localizedMessage ?: "Could not update workflow."
                }
            }
        }
    }

    fun clearWorkflowRunState() {
        if (!_workflowRunUiState.value.isRunning) {
            _workflowRunUiState.value = WorkflowRunUiState()
        }
    }

    fun runAutomationWorkflow(
        ruleId: String?,
        title: String,
        triggerType: String,
        triggerConfig: String,
        steps: List<WorkflowStep>,
        runtimeContext: String = "",
    ) {
        if (_workflowRunUiState.value.isRunning || steps.isEmpty()) return
        val trigger = WorkflowTriggerType.fromKey(triggerType)
        val triggerSummary = buildString {
            append("${trigger.label}: ${triggerConfig.ifBlank { trigger.defaultConfig }}")
            if (runtimeContext.isNotBlank()) {
                append(" · Input: ${runtimeContext.trim()}")
            }
        }

        val allAgents = ((soloAgentsState.value as? DataUiState.Success)?.data?.items.orEmpty() +
            (teamAgentsState.value as? DataUiState.Success)?.data?.items.orEmpty())
            .associateBy { it.name.lowercase() }
        val channels = (channelsState.value as? DataUiState.Success)?.data.orEmpty()

        viewModelScope.launch {
            _workflowRunUiState.value = WorkflowRunUiState(
                isRunning = true,
                activeRuleId = ruleId,
                activeStepIndex = 0,
                statusLabel = "Starting ${steps.size}-step workflow...",
                stepResults = emptyList(),
                errorMessage = null,
            )

            val results = mutableListOf<WorkflowStepRunResult>()
            var previousOutput = ""
            var activeStepAgent = steps.firstOrNull()?.agentName?.ifBlank { "Dua Assistant" } ?: "Dua Assistant"
            var activeStepTeam = false
            var activeStepChannel = steps.firstOrNull()?.targetChannel?.ifBlank { "Everything" } ?: "Everything"
            var stepStartMs = System.currentTimeMillis()

            try {
                for ((idx, step) in steps.withIndex()) {
                    val stepType = WorkflowStepType.fromKey(step.stepType)
                    val agentName = step.agentName.ifBlank { "Dua Assistant" }
                    val matchedAgent = allAgents[agentName.lowercase()]
                    activeStepAgent = agentName
                    activeStepTeam = matchedAgent?.teamAgent == true || stepType == WorkflowStepType.TEAM_HANDOFF
                    activeStepChannel = step.targetChannel.ifBlank { "Everything" }
                    stepStartMs = System.currentTimeMillis()

                    _workflowRunUiState.update {
                        it.copy(
                            activeStepIndex = idx,
                            statusLabel = "Step ${idx + 1}/${steps.size}: ${step.title.ifBlank { stepType.label }} ($agentName)...",
                        )
                    }

                    val aiRes = aiService.executeWorkflowStep(
                        workflowTitle = title.ifBlank { "Untitled Workflow" },
                        stepIndex = idx,
                        totalSteps = steps.size,
                        stepTitle = step.title.ifBlank { stepType.defaultTitle },
                        stepTypeLabel = stepType.label,
                        agentName = agentName,
                        targetChannel = activeStepChannel,
                        instruction = step.instruction.ifBlank { stepType.verb },
                        triggerSummary = triggerSummary,
                        previousOutput = previousOutput,
                        agentSystemPrompt = matchedAgent?.systemPrompt.orEmpty(),
                    )
                    previousOutput = aiRes.content

                    val persistedNote = when (stepType) {
                        WorkflowStepType.MEMORY_SAVE -> {
                            val memRes = repository.createMemory(
                                userId = currentUserId,
                                title = step.title.ifBlank { "$title Action" }.take(110),
                                hub = "actions",
                                category = "AUTOMATION FLOW",
                                body = aiRes.content,
                                tags = "#automation #workflow",
                                highlightedNew = true,
                            )
                            if (memRes.isSuccess) "Saved to Memory · Next Actions" else ""
                        }
                        WorkflowStepType.ARTIFACT_CREATE -> {
                            val artRes = repository.createArtifact(
                                userId = currentUserId,
                                title = step.title.ifBlank { "$title Brief" }.take(110),
                                kind = "Document",
                                sourceTag = "My chats",
                                summary = aiRes.content.take(1800),
                            )
                            if (artRes.isSuccess) "Saved Artifact in Space" else ""
                        }
                        WorkflowStepType.CHANNEL_POST -> {
                            val targetCh = channels.firstOrNull {
                                it.name.equals(step.targetChannel, ignoreCase = true)
                            } ?: channels.firstOrNull { it.rootChannel } ?: channels.firstOrNull()
                            if (targetCh != null) {
                                val msgRes = repository.addMessage(
                                    userId = currentUserId,
                                    channelId = targetCh.id,
                                    role = "assistant",
                                    content = "[Workflow: ${title.ifBlank { "Automation" }}]\n${aiRes.content}",
                                    thoughtSummary = "Automation by $agentName (${aiRes.modelUsed})",
                                    channelTag = targetCh.name,
                                )
                                if (msgRes.isSuccess) "Posted to #${targetCh.name}" else ""
                            } else ""
                        }
                        else -> ""
                    }

                    repository.recordAgentMetric(
                        userId = currentUserId,
                        agentName = agentName,
                        teamAgent = activeStepTeam,
                        sourceKind = "workflow",
                        channelName = activeStepChannel,
                        modelUsed = aiRes.modelUsed,
                        executionMs = aiRes.executionMs,
                        promptTokens = aiRes.promptTokens,
                        outputTokens = aiRes.outputTokens,
                        totalTokens = aiRes.totalTokens,
                        success = true,
                    )

                    results.add(
                        WorkflowStepRunResult(
                            stepId = step.id,
                            stepTitle = step.title.ifBlank { stepType.defaultTitle },
                            agentName = agentName,
                            output = aiRes.content,
                            modelUsed = aiRes.modelUsed,
                            persistedAction = persistedNote,
                        )
                    )
                    _workflowRunUiState.update { it.copy(stepResults = results.toList()) }
                }

                val summaryText = "${steps.size}/${steps.size} steps completed · ${previousOutput.take(260)}"
                if (!ruleId.isNullOrBlank()) {
                    repository.updateAutomationRunResult(
                        userId = currentUserId,
                        automationId = ruleId,
                        status = "Success",
                        summary = summaryText,
                    )
                }
                _workflowRunUiState.update {
                    it.copy(
                        isRunning = false,
                        activeStepIndex = -1,
                        statusLabel = "Workflow completed (${results.size} steps)",
                        errorMessage = null,
                    )
                }
                _actionBannerMessage.value = "Workflow finished (${results.size} steps)"
            } catch (e: TimeoutCancellationException) {
                repository.recordAgentMetric(
                    userId = currentUserId,
                    agentName = activeStepAgent,
                    teamAgent = activeStepTeam,
                    sourceKind = "workflow",
                    channelName = activeStepChannel,
                    modelUsed = "gemini-4-carbon",
                    executionMs = System.currentTimeMillis() - stepStartMs,
                    promptTokens = 140,
                    outputTokens = 0,
                    totalTokens = 140,
                    success = false,
                    errorSummary = "Timed out during workflow step",
                )
                if (!ruleId.isNullOrBlank()) {
                    repository.updateAutomationRunResult(currentUserId, ruleId, "Failed", "Timed out during execution.")
                }
                _workflowRunUiState.update {
                    it.copy(
                        isRunning = false,
                        activeStepIndex = -1,
                        statusLabel = "Timed out",
                        errorMessage = "Workflow step timed out. Try again.",
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Workflow execution failed", e)
                val errMsg = e.localizedMessage ?: "Workflow execution failed."
                repository.recordAgentMetric(
                    userId = currentUserId,
                    agentName = activeStepAgent,
                    teamAgent = activeStepTeam,
                    sourceKind = "workflow",
                    channelName = activeStepChannel,
                    modelUsed = "gemini-4-carbon",
                    executionMs = System.currentTimeMillis() - stepStartMs,
                    promptTokens = 140,
                    outputTokens = 0,
                    totalTokens = 140,
                    success = false,
                    errorSummary = errMsg.take(280),
                )
                if (!ruleId.isNullOrBlank()) {
                    repository.updateAutomationRunResult(currentUserId, ruleId, "Failed", errMsg.take(300))
                }
                _workflowRunUiState.update {
                    it.copy(
                        isRunning = false,
                        activeStepIndex = -1,
                        statusLabel = "Failed",
                        errorMessage = errMsg,
                    )
                }
            }
        }
    }

    fun deleteAutomation(rule: AutomationRule) {
        viewModelScope.launch {
            val res = repository.deleteAutomation(currentUserId, rule.id)
            res.onSuccess {
                _actionBannerMessage.value = "Deleted ${rule.title}"
            }.onFailure { err ->
                _actionBannerMessage.value = err.localizedMessage ?: "Could not delete automation."
            }
        }
    }

    fun toggleAutomation(rule: AutomationRule) {
        viewModelScope.launch {
            val res = repository.toggleAutomationEnabled(currentUserId, rule)
            res.onFailure { err ->
                _actionBannerMessage.value = err.localizedMessage ?: "Failed to update automation."
            }
        }
    }

    fun createSpaceArtifact(title: String, kind: String, summary: String) {
        viewModelScope.launch {
            val res = repository.createArtifact(
                userId = currentUserId,
                title = title,
                kind = kind,
                sourceTag = "My chats",
                summary = summary,
            )
            res.onFailure { err ->
                _actionBannerMessage.value = err.localizedMessage ?: "Could not save artifact."
            }
        }
    }

    fun toggleBookmark(artifact: SpaceArtifact) {
        viewModelScope.launch {
            val res = repository.toggleArtifactBookmark(currentUserId, artifact)
            res.onFailure { err ->
                _actionBannerMessage.value = err.localizedMessage ?: "Could not update bookmark."
            }
        }
    }

    fun createMemoryTopic(title: String, hub: String, category: String, body: String, tags: String) {
        createMemoryItem(
            title = title,
            hub = hub,
            kind = MemoryKind.KNOWLEDGE.key,
            category = category,
            body = body,
            tags = tags,
            pinnedContext = false,
            sourceChannel = "",
        )
    }

    fun createMemoryItem(
        title: String,
        hub: String,
        kind: String,
        category: String,
        body: String,
        tags: String,
        pinnedContext: Boolean,
        sourceChannel: String = "",
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isBlank()) return
        viewModelScope.launch {
            val res = repository.createMemory(
                userId = currentUserId,
                title = cleanTitle,
                hub = hub,
                category = category.ifBlank { "WORKSPACE" },
                body = body,
                tags = tags,
                highlightedNew = true,
                kind = kind,
                pinnedContext = pinnedContext,
                sourceChannel = sourceChannel,
            )
            res.onSuccess {
                val label = MemoryKind.fromKey(kind).label
                _actionBannerMessage.value = "Saved $label: $cleanTitle"
            }.onFailure { err ->
                _actionBannerMessage.value = err.localizedMessage ?: "Could not save memory item."
            }
        }
    }

    fun updateMemoryItem(
        memory: MemoryItem,
        title: String,
        hub: String,
        kind: String,
        category: String,
        body: String,
        tags: String,
        pinnedContext: Boolean,
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isBlank()) return
        viewModelScope.launch {
            val res = repository.updateMemory(
                userId = currentUserId,
                memory = memory,
                title = cleanTitle,
                hub = hub,
                kind = kind,
                category = category.ifBlank { "WORKSPACE" },
                body = body,
                tags = tags,
                pinnedContext = pinnedContext,
            )
            res.onSuccess {
                _actionBannerMessage.value = "Updated $cleanTitle"
            }.onFailure { err ->
                _actionBannerMessage.value = err.localizedMessage ?: "Could not update memory item."
            }
        }
    }

    fun deleteMemoryItem(memory: MemoryItem) {
        viewModelScope.launch {
            val res = repository.deleteMemory(currentUserId, memory.id)
            res.onSuccess {
                _chatUiState.update { it.copy(attachedMemoryIds = it.attachedMemoryIds - memory.id) }
                _actionBannerMessage.value = "Removed \"${memory.title}\""
            }.onFailure { err ->
                _actionBannerMessage.value = err.localizedMessage ?: "Could not delete memory item."
            }
        }
    }

    fun toggleMemoryPinnedContext(memory: MemoryItem) {
        viewModelScope.launch {
            val res = repository.toggleMemoryPinnedContext(currentUserId, memory)
            res.onSuccess {
                _actionBannerMessage.value = if (!memory.pinnedContext) {
                    "Pinned \"${memory.title}\" to AI Workspace Context"
                } else {
                    "Unpinned \"${memory.title}\" from AI Workspace Context"
                }
            }.onFailure { err ->
                _actionBannerMessage.value = err.localizedMessage ?: "Could not toggle AI context pin."
            }
        }
    }

    fun saveChatMessageToMemory(
        message: ChatMessage,
        title: String,
        kind: String,
        category: String,
        tags: String,
        pinnedContext: Boolean,
    ) {
        val channels = (channelsState.value as? DataUiState.Success)?.data.orEmpty()
        val channelName = message.channelTag.ifBlank {
            channels.firstOrNull { it.id == _activeChannelId.value }?.name ?: "Everything"
        }
        createMemoryItem(
            title = title,
            hub = if (kind == MemoryKind.CONTEXT.key) "profile" else "topic",
            kind = kind,
            category = category,
            body = message.content,
            tags = tags,
            pinnedContext = pinnedContext,
            sourceChannel = channelName,
        )
    }

    fun embedMemoryToKnowledgeGraph(memory: MemoryItem) {
        val content = buildString {
            appendLine(memory.title)
            if (memory.body.isNotBlank()) appendLine(memory.body)
            append("Memory Kind: ${MemoryKind.fromKey(memory.kind).label} · Category: ${memory.category.ifBlank { "WORKSPACE" }}")
        }
        createDocumentEmbedding(
            title = memory.title,
            sourceType = "Note",
            sourceRefId = memory.id,
            content = content,
            semanticTags = memory.tags.ifBlank { "#${MemoryKind.fromKey(memory.kind).key} #dua-space" },
            linkedHub = memory.hub.ifBlank { "topic" },
            clusterCategory = memory.category.ifBlank { "WORKSPACE" },
            analyzeWithGemini = true,
        )
    }

    fun organizeMemoryDraftWithGemini(
        title: String,
        body: String,
        currentKind: String,
    ) {
        if (title.isBlank() && body.isBlank()) return
        if (_memoryOrganizerUiState.value.isOrganizing) return
        viewModelScope.launch {
            _memoryOrganizerUiState.value = MemoryOrganizerUiState(isOrganizing = true)
            val startMs = System.currentTimeMillis()
            try {
                val suggestion = aiService.organizeMemoryDraft(
                    title = title,
                    body = body,
                    currentKind = currentKind,
                )
                repository.recordAgentMetric(
                    userId = currentUserId,
                    agentName = "Dua Memory Organizer",
                    teamAgent = false,
                    sourceKind = "dream",
                    channelName = "Space",
                    modelUsed = suggestion.modelUsed,
                    executionMs = suggestion.executionMs,
                    promptTokens = suggestion.promptTokens,
                    outputTokens = suggestion.outputTokens,
                    totalTokens = suggestion.totalTokens,
                    success = true,
                )
                _memoryOrganizerUiState.value = MemoryOrganizerUiState(
                    isOrganizing = false,
                    suggestion = suggestion,
                )
            } catch (e: TimeoutCancellationException) {
                repository.recordAgentMetric(
                    userId = currentUserId,
                    agentName = "Dua Memory Organizer",
                    teamAgent = false,
                    sourceKind = "dream",
                    channelName = "Space",
                    modelUsed = "gemini-4-hydrogen",
                    executionMs = System.currentTimeMillis() - startMs,
                    promptTokens = ((title.length + body.length) / 4).coerceAtLeast(24),
                    outputTokens = 0,
                    totalTokens = ((title.length + body.length) / 4).coerceAtLeast(24),
                    success = false,
                    errorSummary = "Memory organizer timed out",
                )
                _memoryOrganizerUiState.value = MemoryOrganizerUiState(
                    isOrganizing = false,
                    errorMessage = "Auto-organize timed out. Try again.",
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Memory organizer failed", e)
                repository.recordAgentMetric(
                    userId = currentUserId,
                    agentName = "Dua Memory Organizer",
                    teamAgent = false,
                    sourceKind = "dream",
                    channelName = "Space",
                    modelUsed = "gemini-4-hydrogen",
                    executionMs = System.currentTimeMillis() - startMs,
                    promptTokens = ((title.length + body.length) / 4).coerceAtLeast(24),
                    outputTokens = 0,
                    totalTokens = ((title.length + body.length) / 4).coerceAtLeast(24),
                    success = false,
                    errorSummary = e.localizedMessage ?: "Memory organizer failed",
                )
                _memoryOrganizerUiState.value = MemoryOrganizerUiState(
                    isOrganizing = false,
                    errorMessage = e.localizedMessage ?: "Could not auto-organize with Gemini.",
                )
            }
        }
    }

    fun clearMemoryOrganizerState() {
        _memoryOrganizerUiState.value = MemoryOrganizerUiState()
    }

    fun extractMemoriesFromActiveChannel() {
        if (_memoryExtractionState.value.isExtracting || _memoryExtractionState.value.isSaving) return
        val channelId = _activeChannelId.value
        val channels = (channelsState.value as? DataUiState.Success)?.data.orEmpty()
        val channelName = channels.firstOrNull { it.id == channelId }?.name ?: "Everything"
        val loadedMessages = (messagesState.value as? DataUiState.Success)?.data?.items

        viewModelScope.launch {
            _memoryExtractionState.value = MemoryExtractionUiState(
                isOpen = true,
                isExtracting = true,
                channelName = channelName,
            )
            val startMs = System.currentTimeMillis()
            try {
                val recentMessages = (loadedMessages ?: repository.getRecentMessages(currentUserId, channelId, 16))
                    .filter { it.content.isNotBlank() }
                if (recentMessages.isEmpty()) {
                    _memoryExtractionState.value = MemoryExtractionUiState(
                        isOpen = true,
                        isExtracting = false,
                        channelName = channelName,
                        errorMessage = "Send a message in #$channelName first so Dua can extract reusable memories.",
                    )
                    return@launch
                }
                val existingMemories = (allMemoriesState.value as? DataUiState.Success)?.data?.items
                    ?: repository.getGroundingMemories(currentUserId, limit = 60)

                val result = aiService.extractMemoriesFromConversation(
                    channelName = channelName,
                    recentMessages = recentMessages,
                    existingMemories = existingMemories,
                )
                repository.recordAgentMetric(
                    userId = currentUserId,
                    agentName = "Dua Memory Extractor",
                    teamAgent = false,
                    sourceKind = "dream",
                    channelName = channelName,
                    modelUsed = result.modelUsed,
                    executionMs = result.executionMs,
                    promptTokens = result.promptTokens,
                    outputTokens = result.outputTokens,
                    totalTokens = result.totalTokens,
                    success = true,
                )
                _memoryExtractionState.value = MemoryExtractionUiState(
                    isOpen = true,
                    isExtracting = false,
                    channelName = channelName,
                    candidates = result.candidates,
                )
            } catch (e: TimeoutCancellationException) {
                repository.recordAgentMetric(
                    userId = currentUserId,
                    agentName = "Dua Memory Extractor",
                    teamAgent = false,
                    sourceKind = "dream",
                    channelName = channelName,
                    modelUsed = "gemini-4-hydrogen",
                    executionMs = (System.currentTimeMillis() - startMs).coerceAtLeast(1L),
                    promptTokens = 64,
                    outputTokens = 0,
                    totalTokens = 64,
                    success = false,
                    errorSummary = "Memory extraction timed out",
                )
                _memoryExtractionState.value = MemoryExtractionUiState(
                    isOpen = true,
                    isExtracting = false,
                    channelName = channelName,
                    errorMessage = "Memory extraction timed out. Try again.",
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Memory extraction failed", e)
                repository.recordAgentMetric(
                    userId = currentUserId,
                    agentName = "Dua Memory Extractor",
                    teamAgent = false,
                    sourceKind = "dream",
                    channelName = channelName,
                    modelUsed = "gemini-4-hydrogen",
                    executionMs = (System.currentTimeMillis() - startMs).coerceAtLeast(1L),
                    promptTokens = 64,
                    outputTokens = 0,
                    totalTokens = 64,
                    success = false,
                    errorSummary = e.localizedMessage ?: "Memory extraction failed",
                )
                _memoryExtractionState.value = MemoryExtractionUiState(
                    isOpen = true,
                    isExtracting = false,
                    channelName = channelName,
                    errorMessage = e.localizedMessage ?: "Could not extract memories from #$channelName.",
                )
            }
        }
    }

    fun saveExtractedMemoryCandidates(selected: List<Pair<ExtractedMemoryCandidate, Boolean>>) {
        if (selected.isEmpty() || _memoryExtractionState.value.isSaving) return
        val channelName = _memoryExtractionState.value.channelName
        viewModelScope.launch {
            _memoryExtractionState.update { it.copy(isSaving = true, errorMessage = null) }
            var savedCount = 0
            var firstError: String? = null
            selected.forEach { (candidate, pinContext) ->
                val res = repository.createMemory(
                    userId = currentUserId,
                    title = candidate.title.trim(),
                    hub = candidate.hub,
                    category = candidate.category.ifBlank { "WORKSPACE" },
                    body = candidate.body,
                    tags = candidate.tags,
                    highlightedNew = true,
                    kind = candidate.kind,
                    pinnedContext = pinContext,
                    sourceChannel = channelName,
                )
                if (res.isSuccess) {
                    savedCount++
                } else if (firstError == null) {
                    firstError = res.exceptionOrNull()?.localizedMessage
                }
            }
            if (savedCount > 0) {
                _memoryExtractionState.value = MemoryExtractionUiState()
                _actionBannerMessage.value = "Saved $savedCount ${if (savedCount == 1) "memory" else "memories"} from #$channelName"
            } else {
                _memoryExtractionState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = firstError ?: "Could not save selected memories.",
                    )
                }
            }
        }
    }

    fun clearMemoryExtractionState() {
        _memoryExtractionState.value = MemoryExtractionUiState()
    }

    fun toggleActionCompleted(item: MemoryItem) {
        viewModelScope.launch {
            val res = repository.toggleMemoryCompleted(currentUserId, item)
            res.onFailure { err ->
                _actionBannerMessage.value = err.localizedMessage ?: "Could not update action item."
            }
        }
    }

    fun setEmbeddingStatusFilter(status: String) {
        val normalized = status.ifBlank { "All" }
        if (_embeddingStatusFilter.value == normalized) return
        _embeddingExtra.value = PagedAppendState()
        latestEmbeddingLiveSlice = null
        _embeddingStatusFilter.value = normalized
    }

    fun loadMoreEmbeddings() {
        val extra = _embeddingExtra.value
        val cursor = extra.cursor ?: latestEmbeddingLiveSlice?.lastSnapshot ?: return
        val hasMore = extra.hasMore ?: (latestEmbeddingLiveSlice?.hasMore == true)
        if (!hasMore || extra.isLoadingMore) return

        viewModelScope.launch {
            _embeddingExtra.update { it.copy(isLoadingMore = true) }
            val res = repository.loadMoreEmbeddings(
                userId = currentUserId,
                statusFilter = _embeddingStatusFilter.value,
                afterSnapshot = cursor,
            )
            res.onSuccess { page ->
                _embeddingExtra.update { cur ->
                    PagedAppendState(
                        extraItems = (cur.extraItems + page.items).distinctBy { it.id },
                        cursor = page.lastSnapshot ?: cursor,
                        hasMore = page.hasMore,
                        isLoadingMore = false,
                    )
                }
            }.onFailure { err ->
                _embeddingExtra.update { it.copy(isLoadingMore = false) }
                _actionBannerMessage.value = err.localizedMessage ?: "Failed to load more embeddings."
            }
        }
    }

    fun createDocumentEmbedding(
        title: String,
        sourceType: String,
        sourceRefId: String = "",
        content: String,
        semanticTags: String = "",
        linkedHub: String = "topic",
        clusterCategory: String = "WORKSPACE",
        analyzeWithGemini: Boolean = true,
    ) {
        val cleanTitle = title.trim().take(120)
        val cleanContent = content.trim().take(6000)
        if (cleanTitle.isBlank()) return

        viewModelScope.launch {
            val estimatedWords = cleanContent.split(Regex("\\s+")).count { it.isNotBlank() }
            val tokenEstimate = (estimatedWords * 1.35).toInt().coerceAtLeast(18)
            val fallbackChunks = cleanContent
                .split(Regex("\\n\\s*\\n|(?<=[.!?])\\s+"))
                .map { it.trim() }
                .filter { it.length >= 20 }
                .chunked(2)
                .map { it.joinToString(" ").take(220) }
                .ifEmpty { listOf(cleanContent.ifBlank { cleanTitle }.take(220)) }
                .take(8)

            var finalCategory = clusterCategory.trim().ifBlank { "WORKSPACE" }
            var finalHub = linkedHub.ifBlank { "topic" }
            var finalTags = semanticTags.trim().ifBlank { "#dua-space #knowledge" }
            var finalChunks = fallbackChunks
            var finalStatus = "Indexed"

            if (analyzeWithGemini && cleanContent.isNotBlank()) {
                _actionBannerMessage.value = "Indexing \"$cleanTitle\" with Gemini..."
                val embedStart = System.currentTimeMillis()
                try {
                    val topicHints = (topicMemoriesState.value as? DataUiState.Success)
                        ?.data?.items?.map { it.title }.orEmpty()
                    val ai = aiService.analyzeDocumentForEmbedding(
                        title = cleanTitle,
                        content = cleanContent,
                        existingTopics = topicHints,
                    )
                    finalCategory = ai.clusterCategory
                    finalHub = ai.linkedHub
                    if (semanticTags.isBlank()) finalTags = ai.semanticTags
                    finalChunks = ai.chunkSummaries
                    finalStatus = "Indexed"
                    repository.recordAgentMetric(
                        userId = currentUserId,
                        agentName = "Dua Vector Indexer",
                        teamAgent = false,
                        sourceKind = "embedding",
                        channelName = "Space",
                        modelUsed = ai.modelUsed,
                        executionMs = ai.executionMs,
                        promptTokens = ai.promptTokens,
                        outputTokens = ai.outputTokens,
                        totalTokens = ai.totalTokens,
                        success = true,
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Gemini embedding analysis fallback to local chunker", e)
                    finalStatus = "Needs Re-index"
                    repository.recordAgentMetric(
                        userId = currentUserId,
                        agentName = "Dua Vector Indexer",
                        teamAgent = false,
                        sourceKind = "embedding",
                        channelName = "Space",
                        modelUsed = "gemini-4-hydrogen",
                        executionMs = System.currentTimeMillis() - embedStart,
                        promptTokens = tokenEstimate,
                        outputTokens = 0,
                        totalTokens = tokenEstimate,
                        success = false,
                        errorSummary = e.localizedMessage ?: "Embedding analysis failed",
                    )
                }
            }

            val res = repository.createDocumentEmbedding(
                userId = currentUserId,
                title = cleanTitle,
                sourceType = sourceType,
                sourceRefId = sourceRefId,
                contentPreview = cleanContent,
                chunkCount = finalChunks.size.coerceAtLeast(1),
                tokenCount = tokenEstimate,
                status = finalStatus,
                includedInGraph = true,
                semanticTags = finalTags,
                linkedHub = finalHub,
                clusterCategory = finalCategory,
                chunkSummaries = finalChunks.joinToString("\n"),
            )
            res.onSuccess {
                _actionBannerMessage.value = if (finalStatus == "Indexed") {
                    "Embedded $cleanTitle (${finalChunks.size} chunks)"
                } else {
                    "Saved $cleanTitle locally — tap Re-index to enrich with Gemini"
                }
            }.onFailure { err ->
                _actionBannerMessage.value = err.localizedMessage ?: "Could not save document embedding."
            }
        }
    }

    fun embedArtifactToKnowledgeGraph(artifact: SpaceArtifact) {
        val content = buildString {
            appendLine(artifact.title)
            if (artifact.summary.isNotBlank()) appendLine(artifact.summary)
            append("Source: ${artifact.kind} (${artifact.sourceTag})")
        }
        createDocumentEmbedding(
            title = artifact.title,
            sourceType = "Artifact",
            sourceRefId = artifact.id,
            content = content,
            semanticTags = "#${artifact.kind.lowercase().replace(' ', '-')} #dua-space",
            linkedHub = "artifacts",
            clusterCategory = "WORKSPACE",
            analyzeWithGemini = true,
        )
    }

    fun reindexEmbeddingWithGemini(embedding: DocumentEmbedding) {
        if (embedding.id in _reindexingEmbeddingIds.value) return
        viewModelScope.launch {
            _reindexingEmbeddingIds.update { it + embedding.id }
            val reindexStart = System.currentTimeMillis()
            try {
                val topicHints = (topicMemoriesState.value as? DataUiState.Success)
                    ?.data?.items?.map { it.title }.orEmpty()
                val sourceText = embedding.contentPreview.ifBlank { embedding.title }
                val ai = aiService.analyzeDocumentForEmbedding(
                    title = embedding.title,
                    content = sourceText,
                    existingTopics = topicHints,
                )
                val wordCount = sourceText.split(Regex("\\s+")).count { it.isNotBlank() }
                val tokenEstimate = (wordCount * 1.35).toInt().coerceAtLeast(embedding.tokenCount.coerceAtLeast(18))
                val res = repository.updateDocumentEmbedding(
                    userId = currentUserId,
                    embedding = embedding,
                    chunkCount = ai.chunkSummaries.size.coerceAtLeast(1),
                    tokenCount = tokenEstimate,
                    status = "Indexed",
                    includedInGraph = true,
                    semanticTags = ai.semanticTags,
                    linkedHub = ai.linkedHub,
                    clusterCategory = ai.clusterCategory,
                    chunkSummaries = ai.chunkSummaries.joinToString("\n"),
                )
                repository.recordAgentMetric(
                    userId = currentUserId,
                    agentName = "Dua Vector Indexer",
                    teamAgent = false,
                    sourceKind = "embedding",
                    channelName = "Space",
                    modelUsed = ai.modelUsed,
                    executionMs = ai.executionMs,
                    promptTokens = ai.promptTokens,
                    outputTokens = ai.outputTokens,
                    totalTokens = ai.totalTokens,
                    success = res.isSuccess,
                    errorSummary = res.exceptionOrNull()?.localizedMessage.orEmpty(),
                )
                res.onSuccess {
                    _actionBannerMessage.value = "Re-indexed ${embedding.title} via ${ai.modelUsed}"
                }.onFailure { err ->
                    _actionBannerMessage.value = err.localizedMessage ?: "Failed to save re-indexed embedding."
                }
            } catch (e: TimeoutCancellationException) {
                repository.recordAgentMetric(
                    userId = currentUserId,
                    agentName = "Dua Vector Indexer",
                    teamAgent = false,
                    sourceKind = "embedding",
                    channelName = "Space",
                    modelUsed = "gemini-4-hydrogen",
                    executionMs = System.currentTimeMillis() - reindexStart,
                    promptTokens = 160,
                    outputTokens = 0,
                    totalTokens = 160,
                    success = false,
                    errorSummary = "Re-indexing timed out",
                )
                _actionBannerMessage.value = "Re-indexing timed out. Please try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Re-index embedding failed", e)
                repository.recordAgentMetric(
                    userId = currentUserId,
                    agentName = "Dua Vector Indexer",
                    teamAgent = false,
                    sourceKind = "embedding",
                    channelName = "Space",
                    modelUsed = "gemini-4-hydrogen",
                    executionMs = System.currentTimeMillis() - reindexStart,
                    promptTokens = 160,
                    outputTokens = 0,
                    totalTokens = 160,
                    success = false,
                    errorSummary = e.localizedMessage ?: "Re-index failed",
                )
                _actionBannerMessage.value = e.localizedMessage ?: "Could not re-index document with Gemini."
            } finally {
                _reindexingEmbeddingIds.update { it - embedding.id }
            }
        }
    }

    fun toggleEmbeddingInGraph(embedding: DocumentEmbedding) {
        viewModelScope.launch {
            val res = repository.toggleEmbeddingInGraph(currentUserId, embedding)
            res.onFailure { err ->
                _actionBannerMessage.value = err.localizedMessage ?: "Failed to update graph inclusion."
            }
        }
    }

    fun updateEmbeddingMetadata(
        embedding: DocumentEmbedding,
        title: String,
        contentPreview: String,
        semanticTags: String,
        linkedHub: String,
        clusterCategory: String,
    ) {
        viewModelScope.launch {
            val words = contentPreview.trim().split(Regex("\\s+")).count { it.isNotBlank() }
            val tokenEstimate = (words * 1.35).toInt().coerceAtLeast(16)
            val res = repository.updateDocumentEmbedding(
                userId = currentUserId,
                embedding = embedding,
                title = title,
                contentPreview = contentPreview,
                tokenCount = tokenEstimate,
                semanticTags = semanticTags,
                linkedHub = linkedHub,
                clusterCategory = clusterCategory,
            )
            res.onSuccess {
                _actionBannerMessage.value = "Updated ${title.trim()}"
            }.onFailure { err ->
                _actionBannerMessage.value = err.localizedMessage ?: "Could not update document embedding."
            }
        }
    }

    fun deleteEmbedding(embedding: DocumentEmbedding) {
        viewModelScope.launch {
            val res = repository.deleteDocumentEmbedding(currentUserId, embedding.id)
            res.onSuccess {
                _actionBannerMessage.value = "Removed ${embedding.title} from vector index"
            }.onFailure { err ->
                _actionBannerMessage.value = err.localizedMessage ?: "Could not remove document embedding."
            }
        }
    }

    fun importDocumentUriForEmbedding(contentResolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            try {
                val (fileName, fileText) = withContext(Dispatchers.IO) {
                    var name = uri.lastPathSegment?.substringAfterLast("/") ?: "Imported Document"
                    contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                        if (c.moveToFirst()) {
                            val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                            if (idx >= 0) name = c.getString(idx) ?: name
                        }
                    }
                    val bytes = contentResolver.openInputStream(uri)?.use { stream ->
                        stream.readNBytes(24_000)
                    } ?: ByteArray(0)
                    val decoded = bytes.decodeToString()
                        .replace("\u0000", " ")
                        .trim()
                        .take(5800)
                    name.take(110) to decoded
                }
                val isMarkdown = fileName.endsWith(".md", ignoreCase = true)
                val effectiveContent = fileText.ifBlank {
                    "Imported document $fileName via Android Document Picker for Dua Memory Space."
                }
                createDocumentEmbedding(
                    title = fileName,
                    sourceType = if (isMarkdown) "Markdown" else "Upload",
                    content = effectiveContent,
                    analyzeWithGemini = true,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Document import failed", e)
                _actionBannerMessage.value = e.localizedMessage ?: "Could not read selected document."
            }
        }
    }

    fun runDreamSynthesis(hub: String, hubTitle: String) {
        if (_dreamUiState.value.isDreaming) return
        val hubState = when (hub) {
            "profile" -> profileMemoriesState.value
            "actions" -> actionMemoriesState.value
            "meetings" -> meetingMemoriesState.value
            else -> topicMemoriesState.value
        }
        val hubMemories = (hubState as? DataUiState.Success)?.data?.items.orEmpty()
        val hubNotes = hubMemories.joinToString("\n") { "- ${it.title}: ${it.body}" }

        viewModelScope.launch {
            _dreamUiState.value = DreamUiState(
                isDreaming = true,
                statusMessage = "Dreaming with gemini-4-carbon (Thinking High)...",
                errorMessage = null,
            )
            val dreamStart = System.currentTimeMillis()
            try {
                val topicTitles = if (hub == "topic") {
                    hubMemories.map { it.title }
                } else {
                    repository.getRecentTopicsPreview(currentUserId, 10)
                }
                val res = aiService.dreamSynthesize(
                    hubTitle = hubTitle,
                    existingNotes = hubNotes,
                    recentTopics = topicTitles,
                    onStatus = { msg ->
                        _dreamUiState.update { it.copy(statusMessage = msg) }
                    },
                )
                val saveRes = repository.createMemory(
                    userId = currentUserId,
                    title = if (hub == "actions") "Dreamed Next Actions" else "Dreamed Profile Insight",
                    hub = hub,
                    category = if (hub == "actions") "NEXT ACTIONS" else "DREAMED SYNTHESIS",
                    body = res.content,
                    tags = "#dream #gemini-4-carbon",
                    highlightedNew = true,
                )
                repository.recordAgentMetric(
                    userId = currentUserId,
                    agentName = "Dua Memory Dreamer",
                    teamAgent = false,
                    sourceKind = "dream",
                    channelName = hubTitle,
                    modelUsed = res.modelUsed,
                    executionMs = res.executionMs,
                    promptTokens = res.promptTokens,
                    outputTokens = res.outputTokens,
                    totalTokens = res.totalTokens,
                    success = saveRes.isSuccess,
                    errorSummary = saveRes.exceptionOrNull()?.localizedMessage.orEmpty(),
                )
                if (saveRes.isFailure) {
                    _dreamUiState.value = DreamUiState(
                        isDreaming = false,
                        errorMessage = saveRes.exceptionOrNull()?.localizedMessage ?: "Failed to save synthesis.",
                    )
                } else {
                    _dreamUiState.value = DreamUiState(
                        isDreaming = false,
                        statusMessage = "Updated via ${res.thoughtSummary}",
                    )
                }
            } catch (e: TimeoutCancellationException) {
                repository.recordAgentMetric(
                    userId = currentUserId,
                    agentName = "Dua Memory Dreamer",
                    teamAgent = false,
                    sourceKind = "dream",
                    channelName = hubTitle,
                    modelUsed = "gemini-4-carbon",
                    executionMs = System.currentTimeMillis() - dreamStart,
                    promptTokens = (hubNotes.length / 4).coerceAtLeast(32),
                    outputTokens = 0,
                    totalTokens = (hubNotes.length / 4).coerceAtLeast(32),
                    success = false,
                    errorSummary = "Dream synthesis timed out",
                )
                _dreamUiState.value = DreamUiState(
                    isDreaming = false,
                    errorMessage = "Dream synthesis timed out. Please try again.",
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Dream synthesis failed", e)
                repository.recordAgentMetric(
                    userId = currentUserId,
                    agentName = "Dua Memory Dreamer",
                    teamAgent = false,
                    sourceKind = "dream",
                    channelName = hubTitle,
                    modelUsed = "gemini-4-carbon",
                    executionMs = System.currentTimeMillis() - dreamStart,
                    promptTokens = (hubNotes.length / 4).coerceAtLeast(32),
                    outputTokens = 0,
                    totalTokens = (hubNotes.length / 4).coerceAtLeast(32),
                    success = false,
                    errorSummary = e.localizedMessage ?: "Dream synthesis failed",
                )
                _dreamUiState.value = DreamUiState(
                    isDreaming = false,
                    errorMessage = e.localizedMessage ?: "Dream synthesis failed.",
                )
            }
        }
    }

    fun updateProfileDetails(
        displayName: String,
        about: String,
        username: String,
        taskAlertsEnabled: Boolean,
        appearance: String,
    ) {
        viewModelScope.launch {
            preferences.setAppearanceMode(appearance)
            val res = repository.updateProfile(
                userId = currentUserId,
                displayName = displayName,
                about = about,
                username = username,
                taskAlertsEnabled = taskAlertsEnabled,
                appearance = appearance,
                accentColor = accentColor.value,
            )
            res.onFailure { err ->
                _actionBannerMessage.value = err.localizedMessage ?: "Failed to update settings."
            }
        }
    }

    fun setAppearance(mode: String) {
        viewModelScope.launch {
            preferences.setAppearanceMode(mode)
            val current = (profileState.value as? DataUiState.Success)?.data
            if (current != null) {
                repository.updateProfile(
                    userId = currentUserId,
                    displayName = current.displayName.ifBlank { "Fareed Ahmad" },
                    about = current.about,
                    username = current.username,
                    taskAlertsEnabled = current.taskAlertsEnabled,
                    appearance = mode,
                    accentColor = accentColor.value,
                )
            }
        }
    }

    fun setAccentColor(accent: String) {
        viewModelScope.launch {
            preferences.setAccentColor(accent)
            val current = (profileState.value as? DataUiState.Success)?.data
            if (current != null) {
                repository.updateAccentColor(
                    userId = currentUserId,
                    accentColor = accent,
                )
            }
        }
    }

    fun resetAppearanceCustomization() {
        viewModelScope.launch {
            preferences.setAppearanceMode("system")
            preferences.setAccentColor("clay")
            val current = (profileState.value as? DataUiState.Success)?.data
            if (current != null) {
                repository.updateProfile(
                    userId = currentUserId,
                    displayName = current.displayName.ifBlank { "Fareed Ahmad" },
                    about = current.about,
                    username = current.username,
                    taskAlertsEnabled = current.taskAlertsEnabled,
                    appearance = "system",
                    accentColor = "clay",
                )
            }
        }
    }

    fun toggleTaskAlerts(enabled: Boolean) {
        val current = (profileState.value as? DataUiState.Success)?.data ?: return
        updateProfileDetails(
            displayName = current.displayName.ifBlank { "Fareed Ahmad" },
            about = current.about,
            username = current.username,
            taskAlertsEnabled = enabled,
            appearance = appearanceMode.value,
        )
    }

    fun toggleNotificationChannel(type: String) {
        viewModelScope.launch {
            preferences.toggleNotificationType(type)
        }
    }

    fun markOnboardingSeen(seen: Boolean) {
        viewModelScope.launch {
            preferences.setOnboardingSeen(seen)
        }
    }

    fun toggleShowAllSessions() {
        _sessionsLocalPrefs.update { it.copy(showAllSessions = !it.showAllSessions) }
    }

    fun checkComputersAgain() {
        val nowLabel = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date())
        _sessionsLocalPrefs.update { it.copy(checkedLabel = nowLabel) }
    }

    fun addComputerNode(name: String, folderCount: String) {
        val cleanName = name.trim()
        if (cleanName.isBlank()) return
        val cleanFolders = folderCount.trim().ifBlank { "1" }
        val node = ComputerNode(
            id = "comp_${System.currentTimeMillis()}",
            name = cleanName,
            detail = "Connected · $cleanFolders folders",
            online = true,
            isCloud = false,
        )
        val nowLabel = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date())
        _sessionsLocalPrefs.update {
            it.copy(
                customComputers = it.customComputers + node,
                checkedLabel = nowLabel,
            )
        }
    }

    fun generateWorkspaceExport(scope: WorkspaceExportScope = _exportUiState.value.selectedScope) {
        if (_exportUiState.value.isGenerating) return
        viewModelScope.launch {
            _exportUiState.update {
                it.copy(
                    isGenerating = true,
                    selectedScope = scope,
                    errorMessage = null,
                    statusMessage = "Preparing ${scope.label} JSON...",
                )
            }
            val bundleRes = repository.fetchWorkspaceExportBundle(currentUserId, scope)
            bundleRes.onSuccess { bundle ->
                val payload = withContext(Dispatchers.Default) {
                    WorkspaceJsonExporter.buildExportPayload(bundle)
                }
                _exportUiState.update {
                    it.copy(
                        isGenerating = false,
                        selectedScope = scope,
                        payload = payload,
                        errorMessage = null,
                        statusMessage = "Export ready · ${(payload.byteSize / 1024f).coerceAtLeast(0.1f).let { kb -> "%.1f KB".format(kb) }}",
                    )
                }
            }.onFailure { err ->
                _exportUiState.update {
                    it.copy(
                        isGenerating = false,
                        errorMessage = err.localizedMessage ?: "Could not generate JSON export.",
                        statusMessage = null,
                    )
                }
            }
        }
    }

    fun saveWorkspaceExportToUri(contentResolver: ContentResolver, uri: Uri) {
        val currentPayload = _exportUiState.value.payload ?: return
        viewModelScope.launch {
            _exportUiState.update { it.copy(isSaving = true, errorMessage = null) }
            try {
                withContext(Dispatchers.IO) {
                    contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(currentPayload.jsonString.toByteArray(Charsets.UTF_8))
                        out.flush()
                    } ?: throw IllegalStateException("Unable to open destination file stream.")
                }
                _exportUiState.update {
                    it.copy(
                        isSaving = false,
                        statusMessage = "Saved ${currentPayload.suggestedFileName}",
                    )
                }
                _actionBannerMessage.value = "Exported ${currentPayload.suggestedFileName}"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed writing JSON export", e)
                _exportUiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = e.localizedMessage ?: "Could not write JSON file.",
                    )
                }
            }
        }
    }

    fun markWorkspaceExportCopied() {
        val name = _exportUiState.value.payload?.suggestedFileName ?: "JSON"
        _exportUiState.update { it.copy(statusMessage = "Copied $name to clipboard") }
        _actionBannerMessage.value = "Workspace JSON copied to clipboard"
    }

    fun resetWorkspaceExport() {
        _exportUiState.value = WorkspaceExportUiState()
    }

    fun createTask(
        title: String,
        summary: String = "",
        status: String = TaskStatus.NEEDS_INPUT.key,
        priority: String = TaskPriority.CAN_WAIT.key,
        channelId: String = "everything",
        channelTag: String = "Everything",
        assignedAgentName: String = "",
        assignedTeamAgent: Boolean = false,
        attachmentTitle: String = "",
        attachmentMeta: String = "",
        attachmentBody: String = "",
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isBlank()) return
        viewModelScope.launch {
            val res = repository.createTask(
                userId = currentUserId,
                title = cleanTitle,
                summary = summary,
                status = status,
                priority = priority,
                channelId = channelId,
                channelTag = channelTag,
                assignedAgentName = assignedAgentName,
                assignedTeamAgent = assignedTeamAgent,
                attachmentTitle = attachmentTitle,
                attachmentMeta = attachmentMeta,
                attachmentBody = attachmentBody,
            )
            res.onSuccess {
                _actionBannerMessage.value = if (assignedAgentName.isNotBlank()) {
                    "Added task for ${assignedAgentName.trim()}"
                } else {
                    "Added task"
                }
            }.onFailure { err ->
                _actionBannerMessage.value = err.localizedMessage ?: "Could not add task."
            }
        }
    }

    fun updateTask(
        task: WorkspaceTask,
        title: String,
        summary: String,
        status: String,
        priority: String,
        channelId: String,
        channelTag: String,
        assignedAgentName: String = task.assignedAgentName,
        assignedTeamAgent: Boolean = task.assignedTeamAgent,
        attachmentTitle: String = task.attachmentTitle,
        attachmentMeta: String = task.attachmentMeta,
        attachmentBody: String = task.attachmentBody,
    ) {
        viewModelScope.launch {
            val res = repository.updateTask(
                userId = currentUserId,
                task = task,
                title = title,
                summary = summary,
                status = status,
                priority = priority,
                channelId = channelId,
                channelTag = channelTag,
                assignedAgentName = assignedAgentName,
                assignedTeamAgent = assignedTeamAgent,
                attachmentTitle = attachmentTitle,
                attachmentMeta = attachmentMeta,
                attachmentBody = attachmentBody,
            )
            res.onSuccess {
                _actionBannerMessage.value = "Updated task"
            }.onFailure { err ->
                _actionBannerMessage.value = err.localizedMessage ?: "Could not update task."
            }
        }
    }

    fun updateTaskStatus(task: WorkspaceTask, nextStatus: String) {
        viewModelScope.launch {
            val res = repository.updateTask(
                userId = currentUserId,
                task = task,
                status = nextStatus,
            )
            res.onFailure { err ->
                _actionBannerMessage.value = err.localizedMessage ?: "Could not update task status."
            }
        }
    }

    fun deleteTask(task: WorkspaceTask) {
        taskExecutionJobs.remove(task.id)?.cancel()
        viewModelScope.launch {
            val res = repository.deleteTask(currentUserId, task.id)
            res.onSuccess {
                _actionBannerMessage.value = "Removed task"
            }.onFailure { err ->
                _actionBannerMessage.value = err.localizedMessage ?: "Could not delete task."
            }
        }
    }

    fun stopTaskExecution(taskId: String) {
        taskExecutionJobs.remove(taskId)?.cancel()
    }

    fun clearTaskExecutionError(taskId: String) {
        _taskExecutionState.update { state ->
            state.copy(errorByTaskId = state.errorByTaskId - taskId)
        }
    }

    fun saveTaskDeliverableToSpace(task: WorkspaceTask) {
        val cleanTitle = task.attachmentTitle.ifBlank { task.title }.trim().take(120)
        val cleanBody = task.attachmentBody.ifBlank { task.summary }.trim()
        if (cleanTitle.isBlank() || cleanBody.isBlank()) {
            _actionBannerMessage.value = "Run the task first to generate a deliverable."
            return
        }
        viewModelScope.launch {
            val res = repository.createArtifact(
                userId = currentUserId,
                title = cleanTitle,
                kind = "Document",
                sourceTag = "#${task.channelTag.ifBlank { "Everything" }}",
                summary = cleanBody.take(2000),
            )
            res.onSuccess {
                _actionBannerMessage.value = "Saved \"$cleanTitle\" to Space Artifacts"
            }.onFailure { err ->
                _actionBannerMessage.value = err.localizedMessage ?: "Could not save deliverable to Space."
            }
        }
    }

    fun runTaskWithAgent(
        task: WorkspaceTask,
        userInstruction: String = "",
    ) {
        val taskId = task.id
        if (taskId.isBlank()) return
        if (taskId in _taskExecutionState.value.runningTaskIds) return

        val effectiveAgentName = task.assignedAgentName.trim().ifBlank { "Dua Workspace Agent" }
        val cleanInstruction = userInstruction.trim()

        val job = viewModelScope.launch {
            val runStartMs = System.currentTimeMillis()
            val steps = mutableListOf(
                DuaTraceStep(
                    id = "task_start",
                    label = if (cleanInstruction.isNotBlank()) {
                        "Instruction: \"${cleanInstruction.take(48)}\""
                    } else {
                        "Started $effectiveAgentName on #${task.channelTag.ifBlank { "Everything" }}"
                    },
                    outcome = DuaStepOutcome.COMPLETED,
                ),
                DuaTraceStep(
                    id = "task_grounding",
                    label = "Retrieving Memory Space & channel context…",
                    outcome = DuaStepOutcome.COMPLETED,
                    durationLabel = "running",
                ),
            )

            _taskExecutionState.update { state ->
                state.copy(
                    runningTaskIds = state.runningTaskIds + taskId,
                    activeStepLabelByTaskId = state.activeStepLabelByTaskId + (taskId to "Retrieving Memory Space context…"),
                    stepsByTaskId = state.stepsByTaskId + (taskId to steps.toList()),
                    errorByTaskId = state.errorByTaskId - taskId,
                )
            }

            if (task.status != TaskStatus.WORKING.key) {
                repository.updateTask(
                    userId = currentUserId,
                    task = task,
                    status = TaskStatus.WORKING.key,
                )
            }

            try {
                val channels = (channelsState.value as? DataUiState.Success)?.data.orEmpty()
                val targetChannel = channels.firstOrNull {
                    it.id == task.channelId || it.name.equals(task.channelTag, ignoreCase = true)
                }
                val channelName = targetChannel?.name ?: task.channelTag.ifBlank { "Everything" }
                val channelSubtitle = targetChannel?.subtitle.orEmpty()

                val agent = if (task.assignedAgentName.isNotBlank()) {
                    repository.findAgentByName(currentUserId, task.assignedAgentName)
                } else {
                    null
                }

                val loadedMemories = (allMemoriesState.value as? DataUiState.Success)?.data?.items
                val candidateMemories = if (loadedMemories != null && loadedMemories.size >= 40) {
                    loadedMemories
                } else {
                    val fetched = repository.getGroundingMemories(currentUserId, limit = 80)
                    if (loadedMemories != null) (loadedMemories + fetched).distinctBy { it.id } else fetched
                }
                val loadedEmbeddings = (embeddingsState.value as? DataUiState.Success)?.data?.items
                val autoGrounding = autoMemoryGroundingEnabled.value
                val candidateEmbeddings = if (!loadedEmbeddings.isNullOrEmpty()) {
                    loadedEmbeddings
                } else if (autoGrounding) {
                    repository.getGraphEmbeddingsForGrounding(currentUserId, limit = 40)
                } else {
                    emptyList()
                }

                val queryText = listOf(task.title, task.summary, cleanInstruction)
                    .filter { it.isNotBlank() }
                    .joinToString(" ")
                val recallResult = MemoryRelevanceScorer.selectRelevantMemories(
                    userPrompt = queryText,
                    channelName = channelName,
                    allMemories = candidateMemories,
                    attachedIds = emptySet(),
                    embeddings = candidateEmbeddings,
                    maxItems = 8,
                    channelSubtitle = channelSubtitle,
                    autoGroundingEnabled = autoGrounding,
                )

                val groundingSummary = if (recallResult.groundedItems.isNotEmpty()) {
                    "Grounded with ${recallResult.groundedItems.size} Memory Space items"
                } else {
                    "Loaded #$channelName channel context"
                }
                steps[steps.lastIndex] = DuaTraceStep(
                    id = "task_grounding",
                    label = groundingSummary,
                    outcome = DuaStepOutcome.COMPLETED,
                )
                steps += DuaTraceStep(
                    id = "task_agent_run",
                    label = "$effectiveAgentName drafting deliverable…",
                    outcome = DuaStepOutcome.COMPLETED,
                    durationLabel = "running",
                )
                _taskExecutionState.update { state ->
                    state.copy(
                        activeStepLabelByTaskId = state.activeStepLabelByTaskId + (taskId to "$effectiveAgentName drafting deliverable…"),
                        stepsByTaskId = state.stepsByTaskId + (taskId to steps.toList()),
                    )
                }

                val aiResult = aiService.executeTaskWithAgent(
                    taskTitle = task.title,
                    taskSummary = task.summary,
                    channelName = channelName,
                    channelSubtitle = channelSubtitle,
                    agentName = effectiveAgentName,
                    agentSystemPrompt = agent?.systemPrompt.orEmpty(),
                    existingDeliverableTitle = task.attachmentTitle,
                    existingDeliverableBody = task.attachmentBody,
                    userInstruction = cleanInstruction,
                    groundedMemories = recallResult.groundedItems,
                    onStatus = { statusText ->
                        _taskExecutionState.update { state ->
                            state.copy(
                                activeStepLabelByTaskId = state.activeStepLabelByTaskId + (taskId to statusText),
                            )
                        }
                    },
                )

                steps.removeAt(steps.lastIndex)
                aiResult.executionSteps.forEachIndexed { idx, stepLabel ->
                    steps += DuaTraceStep(
                        id = "task_ai_step_$idx",
                        label = stepLabel,
                        outcome = DuaStepOutcome.COMPLETED,
                    )
                }
                steps += DuaTraceStep(
                    id = "task_review_ready",
                    label = "Deliverable attached · Ready for review",
                    outcome = DuaStepOutcome.COMPLETED,
                    durationLabel = String.format("%.1fs", aiResult.executionMs / 1000.0),
                )

                val updateRes = repository.updateTask(
                    userId = currentUserId,
                    task = task,
                    summary = aiResult.updatedSummary,
                    status = TaskStatus.READY_FOR_REVIEW.key,
                    attachmentTitle = aiResult.deliverableTitle,
                    attachmentMeta = aiResult.deliverableMeta,
                    attachmentBody = aiResult.deliverableBody,
                )

                repository.recordAgentMetric(
                    userId = currentUserId,
                    agentName = effectiveAgentName,
                    teamAgent = task.assignedTeamAgent || (agent?.teamAgent == true),
                    sourceKind = "workflow",
                    channelName = channelName,
                    modelUsed = aiResult.modelUsed,
                    executionMs = aiResult.executionMs,
                    promptTokens = aiResult.promptTokens,
                    outputTokens = aiResult.outputTokens,
                    totalTokens = aiResult.totalTokens,
                    success = updateRes.isSuccess,
                    errorSummary = updateRes.exceptionOrNull()?.localizedMessage.orEmpty(),
                )

                if (updateRes.isSuccess) {
                    _taskExecutionState.update { state ->
                        state.copy(
                            stepsByTaskId = state.stepsByTaskId + (taskId to steps.toList()),
                        )
                    }
                    _actionBannerMessage.value = "$effectiveAgentName finished \"${task.title.take(28)}\""
                } else {
                    val err = updateRes.exceptionOrNull()?.localizedMessage ?: "Failed to save deliverable."
                    _taskExecutionState.update { state ->
                        state.copy(errorByTaskId = state.errorByTaskId + (taskId to err))
                    }
                    _actionBannerMessage.value = err
                }
            } catch (e: CancellationException) {
                steps.removeAll { it.durationLabel == "running" }
                steps += DuaTraceStep(
                    id = "task_cancelled",
                    label = "Stopped by user",
                    outcome = DuaStepOutcome.CANCELLED,
                )
                _taskExecutionState.update { state ->
                    state.copy(stepsByTaskId = state.stepsByTaskId + (taskId to steps.toList()))
                }
                val fallbackStatus = if (task.attachmentTitle.isNotBlank()) {
                    TaskStatus.READY_FOR_REVIEW.key
                } else {
                    TaskStatus.NEEDS_INPUT.key
                }
                withContext(NonCancellable) {
                    repository.updateTask(userId = currentUserId, task = task, status = fallbackStatus)
                }
                _actionBannerMessage.value = "Stopped task run"
                throw e
            } catch (e: TimeoutCancellationException) {
                Log.w(TAG, "Task execution timed out", e)
                val elapsed = (System.currentTimeMillis() - runStartMs).coerceAtLeast(1L)
                steps.removeAll { it.durationLabel == "running" }
                steps += DuaTraceStep(
                    id = "task_timeout",
                    label = "Execution timed out",
                    outcome = DuaStepOutcome.FAILED,
                )
                _taskExecutionState.update { state ->
                    state.copy(
                        stepsByTaskId = state.stepsByTaskId + (taskId to steps.toList()),
                        errorByTaskId = state.errorByTaskId + (taskId to "Timed out. Tap Run to retry."),
                    )
                }
                repository.updateTask(userId = currentUserId, task = task, status = TaskStatus.NEEDS_INPUT.key)
                repository.recordAgentMetric(
                    userId = currentUserId,
                    agentName = effectiveAgentName,
                    teamAgent = task.assignedTeamAgent,
                    sourceKind = "workflow",
                    channelName = task.channelTag.ifBlank { "Everything" },
                    modelUsed = "gemini-4-carbon",
                    executionMs = elapsed,
                    promptTokens = 64,
                    outputTokens = 0,
                    totalTokens = 64,
                    success = false,
                    errorSummary = "Task execution timed out",
                )
            } catch (e: Exception) {
                Log.e(TAG, "Task execution failed", e)
                val msg = e.localizedMessage ?: "Agent could not complete task."
                val elapsed = (System.currentTimeMillis() - runStartMs).coerceAtLeast(1L)
                steps.removeAll { it.durationLabel == "running" }
                steps += DuaTraceStep(
                    id = "task_failed",
                    label = msg.take(100),
                    outcome = DuaStepOutcome.FAILED,
                )
                _taskExecutionState.update { state ->
                    state.copy(
                        stepsByTaskId = state.stepsByTaskId + (taskId to steps.toList()),
                        errorByTaskId = state.errorByTaskId + (taskId to msg),
                    )
                }
                repository.updateTask(userId = currentUserId, task = task, status = TaskStatus.NEEDS_INPUT.key)
                repository.recordAgentMetric(
                    userId = currentUserId,
                    agentName = effectiveAgentName,
                    teamAgent = task.assignedTeamAgent,
                    sourceKind = "workflow",
                    channelName = task.channelTag.ifBlank { "Everything" },
                    modelUsed = "gemini-4-carbon",
                    executionMs = elapsed,
                    promptTokens = 64,
                    outputTokens = 0,
                    totalTokens = 64,
                    success = false,
                    errorSummary = msg.take(250),
                )
            } finally {
                taskExecutionJobs.remove(taskId)
                _taskExecutionState.update { state ->
                    state.copy(
                        runningTaskIds = state.runningTaskIds - taskId,
                        activeStepLabelByTaskId = state.activeStepLabelByTaskId - taskId,
                    )
                }
            }
        }
        taskExecutionJobs[taskId] = job
    }

    fun deleteAccountData(onComplete: () -> Unit) {
        viewModelScope.launch {
            val res = repository.deleteUserAccountData(currentUserId)
            res.onSuccess { onComplete() }
                .onFailure { err ->
                    _actionBannerMessage.value = err.localizedMessage ?: "Failed to delete workspace data."
                }
        }
    }

    private fun decodeSampledBitmap(
        contentResolver: ContentResolver,
        uri: Uri,
        maxDimension: Int,
    ): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        val w = boundsOpts.outWidth
        val h = boundsOpts.outHeight
        if (w <= 0 || h <= 0) return null
        var inSampleSize = 1
        while (w / inSampleSize > maxDimension || h / inSampleSize > maxDimension) {
            inSampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { this.inSampleSize = inSampleSize }
        return contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        }
    }

    private companion object {
        const val TAG = "DuaViewModel"
    }
}
