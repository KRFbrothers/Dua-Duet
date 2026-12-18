package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.MemoryRelevanceScorer
import com.example.data.Channel
import com.example.data.CustomAgent
import com.example.data.DocumentEmbedding
import com.example.data.MemoryItem
import com.example.data.TaskPriority
import com.example.data.TaskStatus
import com.example.data.WorkspaceTask
import com.example.ui.components.BottomNavTab
import com.example.ui.components.DuaBottomNavigation
import com.example.ui.components.DuaComposerBar
import com.example.ui.components.DuaFloatingTopBar
import com.example.ui.components.DuaSmartOrbState
import com.example.ui.components.DuaSmartPillFab
import com.example.ui.components.rememberReduceMotion
import com.example.ui.theme.DuaThemeTokens
import com.example.viewmodel.ChatStreamUiState
import com.example.viewmodel.TaskExecutionUiState
import java.util.Calendar

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    displayName: String,
    activeChannelName: String,
    channels: List<Channel> = emptyList(),
    agents: List<CustomAgent> = emptyList(),
    tasks: List<WorkspaceTask> = emptyList(),
    taskExecutionState: TaskExecutionUiState = TaskExecutionUiState(),
    chatUiState: ChatStreamUiState,
    allMemories: List<MemoryItem>,
    embeddings: List<DocumentEmbedding> = emptyList(),
    autoGroundingEnabled: Boolean = true,
    onOpenDrawer: () -> Unit,
    onOpenSpace: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenChat: () -> Unit,
    onOpenTasks: () -> Unit,
    onOpenChannelById: (String) -> Unit = {},
    onOpenAgents: () -> Unit,
    onToggleThinking: () -> Unit,
    onToggleAutoGrounding: () -> Unit = {},
    onToggleMemoryPinnedContext: (MemoryItem) -> Unit,
    onToggleChatMemoryAttachment: (String) -> Unit,
    onCycleTaskStatus: (WorkspaceTask, String) -> Unit = { _, _ -> },
    onUpdateTask: (
        task: WorkspaceTask,
        title: String,
        summary: String,
        status: String,
        priority: String,
        channelId: String,
        channelTag: String,
        assignedAgentName: String,
        assignedTeamAgent: Boolean,
    ) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    onDeleteTask: (WorkspaceTask) -> Unit = {},
    onRunTask: (WorkspaceTask, String) -> Unit = { _, _ -> },
    onStopTaskRun: (String) -> Unit = {},
    onSaveDeliverableToSpace: (WorkspaceTask) -> Unit = {},
    onDispatchToAgent: (CustomAgent, String) -> Unit = { _, _ -> },
    onAttachImage: (android.net.Uri) -> Unit,
    onClearAttachment: () -> Unit,
    onSendPrompt: (String) -> Unit,
    onStopGeneration: () -> Unit = {},
    pendingApprovalsCount: Int = 0,
    onOpenGlobalSearch: () -> Unit = {},
) {
    val colors = DuaThemeTokens.colors
    val context = LocalContext.current
    var draftText by rememberSaveable { mutableStateOf("") }
    var voiceUnavailableNotice by remember { mutableStateOf<String?>(null) }
    var showContextPickerSheet by remember { mutableStateOf(false) }
    var isVoiceCaptureActive by remember { mutableStateOf(false) }
    var viewingTaskId by remember { mutableStateOf<String?>(null) }
    var editingTaskId by remember { mutableStateOf<String?>(null) }
    var expandedTaskId by rememberSaveable { mutableStateOf<String?>(null) }
    val reduceMotion = rememberReduceMotion()

    val pinnedCount = remember(allMemories) { allMemories.count { it.pinnedContext } }
    val attachedCount = chatUiState.attachedMemoryIds.size
    val liveRecallPreview = remember(
        draftText,
        activeChannelName,
        allMemories,
        embeddings,
        chatUiState.attachedMemoryIds,
        autoGroundingEnabled,
    ) {
        MemoryRelevanceScorer.selectRelevantMemories(
            userPrompt = draftText,
            channelName = activeChannelName,
            allMemories = allMemories,
            attachedIds = chatUiState.attachedMemoryIds,
            embeddings = embeddings,
            maxItems = 8,
            autoGroundingEnabled = autoGroundingEnabled,
        )
    }
    val autoMatchedCount = liveRecallPreview.autoMatchedMemories.size

    val pulseTasks = remember(tasks) {
        val open = tasks.filter { !it.completed && it.status != TaskStatus.COMPLETED.key }
        open.sortedWith(
            compareBy<WorkspaceTask>(
                {
                    when (TaskStatus.fromKey(it.status)) {
                        TaskStatus.READY_FOR_REVIEW -> 0
                        TaskStatus.WORKING -> 1
                        TaskStatus.NEEDS_INPUT -> 2
                        TaskStatus.ON_HOLD -> 3
                        TaskStatus.COMPLETED -> 4
                    }
                },
                {
                    when (TaskPriority.fromKey(it.priority)) {
                        TaskPriority.URGENT -> 0
                        TaskPriority.HIGH -> 1
                        TaskPriority.CAN_WAIT -> 2
                    }
                },
            )
        ).take(2)
    }
    val reviewReadyCount = remember(tasks) {
        tasks.count { !it.completed && it.status == TaskStatus.READY_FOR_REVIEW.key }
    }

    val smartPrompts = remember(activeChannelName, pulseTasks, allMemories) {
        buildHomeSmartPrompts(
            activeChannelName = activeChannelName,
            pulseTasks = pulseTasks,
            memories = allMemories,
        )
    }

    val firstName = remember(displayName) {
        displayName.trim().split(" ").firstOrNull().orEmpty().ifBlank { "Fareed" }
    }
    val greetingPrefix = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            else -> "Good evening"
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onAttachImage(uri)
        }
    }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        isVoiceCaptureActive = false
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull().orEmpty()
            if (spoken.isNotBlank()) {
                draftText = if (draftText.isBlank()) spoken else "$draftText $spoken"
            }
        }
    }

    val launchVoiceInput = {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to Dua")
        }
        if (intent.resolveActivity(context.packageManager) != null) {
            isVoiceCaptureActive = true
            speechLauncher.launch(intent)
        } else {
            voiceUnavailableNotice = "Speech recognition is unavailable on this device. Type your message instead."
        }
    }

    val statusTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBg)
            .imePadding(),
    ) {
        // Center Greeting + Live Workspace Pulse
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(
                    top = statusTopPadding + 74.dp,
                    bottom = navBottomPadding + 244.dp,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = if (pulseTasks.isEmpty()) Arrangement.Center else Arrangement.Top,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val homeOrbState = when {
                    isVoiceCaptureActive -> DuaSmartOrbState.VOICE
                    chatUiState.isStreaming -> DuaSmartOrbState.THINKING
                    pendingApprovalsCount > 0 || reviewReadyCount > 0 -> DuaSmartOrbState.APPROVAL
                    else -> DuaSmartOrbState.IDLE
                }
                DuaSmartPillFab(
                    state = homeOrbState,
                    pendingApprovals = (pendingApprovalsCount + reviewReadyCount).coerceAtLeast(1),
                    isCollapsed = homeOrbState == DuaSmartOrbState.IDLE,
                    onTap = {
                        if (homeOrbState == DuaSmartOrbState.APPROVAL) {
                            onOpenTasks()
                        } else {
                            onOpenChat()
                        }
                    },
                    onLongPressVoice = launchVoiceInput,
                    testTagName = "home_smart_pill_orb",
                )

                Text(
                    text = "$greetingPrefix, $firstName",
                    style = MaterialTheme.typography.displaySmall,
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("home_greeting_title"),
                )
                Text(
                    text = stringResource(R.string.tagline_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                )

                if (pulseTasks.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_workspace_pulse_section"),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (reviewReadyCount > 0) {
                                    "READY FOR REVIEW ($reviewReadyCount)"
                                } else {
                                    "WORKSPACE PULSE"
                                },
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textSecondary,
                            )
                            TextButton(
                                onClick = onOpenTasks,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("home_pulse_view_all_tasks"),
                            ) {
                                Text("All tasks", color = colors.accentBrandText)
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = colors.accentBrandText,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }

                        pulseTasks.forEachIndexed { idx, task ->
                            val isRunning = task.id in taskExecutionState.runningTaskIds
                            val isExpanded = expandedTaskId == task.id
                            HomePulseTaskCard(
                                task = task,
                                isExpanded = isExpanded,
                                isRunning = isRunning,
                                reduceMotion = reduceMotion,
                                activeStepLabel = taskExecutionState.activeStepLabelByTaskId[task.id].orEmpty(),
                                onToggleExpand = {
                                    expandedTaskId = if (isExpanded) null else task.id
                                },
                                onOpenTask = { viewingTaskId = task.id },
                                onApprove = { onCycleTaskStatus(task, TaskStatus.COMPLETED.key) },
                                onRunOrStop = {
                                    if (isRunning) onStopTaskRun(task.id) else onRunTask(task, "")
                                },
                                modifier = Modifier.testTag("home_pulse_task_card_$idx"),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    smartPrompts.forEachIndexed { idx, prompt ->
                        Surface(
                            shape = CircleShape,
                            color = colors.surfaceCard,
                            border = BorderStroke(1.dp, colors.hairlineBorder),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(48.dp)
                                .widthIn(max = 260.dp)
                                .clip(CircleShape)
                                .clickable(role = Role.Button) {
                                    onSendPrompt(prompt)
                                    onOpenChat()
                                }
                                .testTag("home_smart_prompt_$idx"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AutoAwesome,
                                    contentDescription = null,
                                    tint = colors.accentBrandText,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = prompt,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                if (!voiceUnavailableNotice.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.statusAmberBg,
                        border = BorderStroke(1.dp, colors.hairlineBorder),
                    ) {
                        Text(
                            text = voiceUnavailableNotice.orEmpty(),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.statusAmber,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }

        // Top Floating Chrome (avoid duplicate Wave-Fold Orb on Home/Everything since SmartPillFab is centered below)
        DuaFloatingTopBar(
            userInitial = firstName,
            activeChannelName = activeChannelName.takeIf { it != "Everything" },
            showCenterBrand = activeChannelName != "Everything",
            onMenuClick = onOpenDrawer,
            onBrandClick = onOpenChat,
            onSearchClick = onOpenGlobalSearch,
            onGridClick = onOpenSpace,
            onProfileClick = onOpenSettings,
            modifier = Modifier.align(Alignment.TopCenter),
        )

        // Bottom Scrim + Quick-Composer + 3+1 Nav
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                colors.canvasBg.copy(alpha = 0.97f),
                            )
                        )
                    ),
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.canvasBg.copy(alpha = 0.97f)),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                DuaComposerBar(
                    text = draftText,
                    onTextChange = {
                        draftText = it
                        voiceUnavailableNotice = null
                    },
                    hint = stringResource(R.string.message_dua_hint),
                    isSending = chatUiState.isStreaming,
                    thinkingEnabled = chatUiState.thinkingModeHigh,
                    attachmentLabel = chatUiState.attachmentLabel,
                    onToggleThinking = onToggleThinking,
                    onAddAttachment = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onClearAttachment = onClearAttachment,
                    onVoiceDictation = launchVoiceInput,
                    onSend = {
                        val toSend = draftText
                        draftText = ""
                        onSendPrompt(toSend)
                        onOpenChat()
                    },
                    onStop = onStopGeneration,
                    memoryContextBar = {
                        val activeLabel = buildString {
                            append("Memory: ")
                            val parts = buildList {
                                if (pinnedCount > 0) add("$pinnedCount pinned")
                                if (attachedCount > 0) add("+$attachedCount attached")
                                if (autoMatchedCount > 0) {
                                    add("$autoMatchedCount auto-matched")
                                } else if (autoGroundingEnabled && allMemories.isNotEmpty()) {
                                    add("Auto-grounding")
                                }
                            }
                            append(
                                if (parts.isNotEmpty()) {
                                    parts.joinToString(" · ")
                                } else if (!autoGroundingEnabled) {
                                    "Auto-grounding off"
                                } else {
                                    "Attach snippets"
                                }
                            )
                        }
                        val hasActiveGrounding = pinnedCount > 0 || attachedCount > 0 || autoMatchedCount > 0
                        Surface(
                            onClick = { showContextPickerSheet = true },
                            shape = CircleShape,
                            color = if (hasActiveGrounding) colors.accentSoft else colors.surfaceCard,
                            border = BorderStroke(1.dp, colors.hairlineBorder),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("home_memory_context_pill"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.PushPin,
                                    contentDescription = null,
                                    tint = if (hasActiveGrounding) colors.accentBrandText else colors.textSecondary,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = activeLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (hasActiveGrounding) colors.accentBrandText else colors.textSecondary,
                                )
                            }
                        }
                    },
                )
            }

                DuaBottomNavigation(
                    selectedTab = BottomNavTab.CHAT,
                    onSelectChat = onOpenChat,
                    onSelectTasks = onOpenTasks,
                    onSelectSpace = onOpenSpace,
                    onOpenAgents = onOpenAgents,
                )
            }
        }
    }

    if (showContextPickerSheet) {
        WorkspaceContextPickerSheet(
            memories = allMemories,
            attachedMemoryIds = chatUiState.attachedMemoryIds,
            autoGroundingEnabled = autoGroundingEnabled,
            liveGroundedPreview = liveRecallPreview.groundedItems,
            onToggleAutoGrounding = onToggleAutoGrounding,
            onTogglePinnedContext = onToggleMemoryPinnedContext,
            onToggleAttachedForPrompt = onToggleChatMemoryAttachment,
            onInsertSnippet = { snippetText ->
                draftText = if (draftText.isBlank()) snippetText else "$draftText\n$snippetText"
            },
            onOpenMemorySpace = onOpenSpace,
            onDismiss = { showContextPickerSheet = false },
        )
    }

    val activeViewingTask = viewingTaskId?.let { id -> tasks.firstOrNull { it.id == id } }
    if (activeViewingTask != null) {
        val isRunning = activeViewingTask.id in taskExecutionState.runningTaskIds
        TaskDetailViewSheet(
            task = activeViewingTask,
            isRunning = isRunning,
            activeStepLabel = taskExecutionState.activeStepLabelByTaskId[activeViewingTask.id].orEmpty(),
            liveSteps = taskExecutionState.stepsByTaskId[activeViewingTask.id].orEmpty(),
            executionError = taskExecutionState.errorByTaskId[activeViewingTask.id],
            onRunWithAgent = { onRunTask(activeViewingTask, "") },
            onStopRun = { onStopTaskRun(activeViewingTask.id) },
            onSaveDeliverableToSpace = if (activeViewingTask.attachmentBody.isNotBlank() || activeViewingTask.attachmentTitle.isNotBlank()) {
                { onSaveDeliverableToSpace(activeViewingTask) }
            } else {
                null
            },
            onCycleStatus = { nextStatusKey -> onCycleTaskStatus(activeViewingTask, nextStatusKey) },
            onOpenEditSheet = {
                viewingTaskId = null
                editingTaskId = activeViewingTask.id
            },
            onDelete = {
                viewingTaskId = null
                onDeleteTask(activeViewingTask)
            },
            onReplyToTask = { reply -> onRunTask(activeViewingTask, reply) },
            onDismiss = { viewingTaskId = null },
        )
    }

    val activeEditingTask = editingTaskId?.let { id -> tasks.firstOrNull { it.id == id } }
    if (activeEditingTask != null) {
        TaskDetailBottomSheet(
            task = activeEditingTask,
            channels = channels,
            agents = agents,
            onSave = { title, summary, status, priority, chId, chTag, agentName, isTeam ->
                onUpdateTask(activeEditingTask, title, summary, status, priority, chId, chTag, agentName, isTeam)
                editingTaskId = null
            },
            onOpenChannel = { chId ->
                editingTaskId = null
                onOpenChannelById(chId)
            },
            onDispatchToAgent = { agent, goal ->
                editingTaskId = null
                onDispatchToAgent(agent, goal)
            },
            onDelete = {
                onDeleteTask(activeEditingTask)
                editingTaskId = null
            },
            onDismiss = { editingTaskId = null },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomePulseTaskCard(
    task: WorkspaceTask,
    isExpanded: Boolean,
    isRunning: Boolean,
    reduceMotion: Boolean,
    activeStepLabel: String,
    onToggleExpand: () -> Unit,
    onOpenTask: () -> Unit,
    onApprove: () -> Unit,
    onRunOrStop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DuaThemeTokens.colors
    val status = TaskStatus.fromKey(task.status)
    val priority = TaskPriority.fromKey(task.priority)
    val isReviewReady = status == TaskStatus.READY_FOR_REVIEW && !isRunning
    val statusTint = when {
        isRunning -> colors.accentBrandText
        status == TaskStatus.READY_FOR_REVIEW -> colors.statusSuccess
        status == TaskStatus.WORKING -> colors.statusInfo
        status == TaskStatus.NEEDS_INPUT -> colors.statusAmber
        else -> colors.textSecondary
    }
    val priorityBg = when (priority) {
        TaskPriority.URGENT -> colors.statusErrorBg
        TaskPriority.HIGH -> colors.statusAmberBg
        TaskPriority.CAN_WAIT -> colors.surfaceMuted
    }
    val priorityTint = when (priority) {
        TaskPriority.URGENT -> colors.statusError
        TaskPriority.HIGH -> colors.statusAmber
        TaskPriority.CAN_WAIT -> colors.textSecondary
    }

    val targetBorderColor = when {
        isExpanded -> colors.accentPrimary.copy(alpha = 0.52f)
        isReviewReady -> colors.statusSuccess.copy(alpha = 0.28f)
        else -> colors.hairlineBorder
    }
    val borderColor by animateColorAsState(
        targetValue = targetBorderColor,
        animationSpec = if (reduceMotion) snap() else tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "home_task_border",
    )
    val elevation by animateDpAsState(
        targetValue = if (isExpanded) 4.dp else 0.dp,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "home_task_elevation",
    )
    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "home_task_chevron",
    )
    val expandedStateLabel = if (isExpanded) "Expanded" else "Collapsed"

    Surface(
        onClick = onToggleExpand,
        shape = RoundedCornerShape(18.dp),
        color = colors.surfaceCard,
        shadowElevation = elevation,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .semantics { stateDescription = expandedStateLabel }
            .animateContentSize(
                animationSpec = if (reduceMotion) {
                    snap()
                } else {
                    spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    )
                },
            ),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TaskStatusGlyph(status = status, size = 20.dp)

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = task.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary,
                            maxLines = if (isExpanded) 4 else 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            imageVector = Icons.Rounded.ExpandMore,
                            contentDescription = if (isExpanded) "Collapse task preview" else "Expand task preview",
                            tint = colors.textSecondary,
                            modifier = Modifier
                                .size(18.dp)
                                .graphicsLayer { rotationZ = chevronRotation }
                                .testTag("home_pulse_expand_${task.id}"),
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = if (isRunning) {
                                activeStepLabel.ifBlank { "Agent working…" }
                            } else {
                                status.label
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = statusTint,
                        )
                        if (task.channelTag.isNotBlank()) {
                            Surface(
                                shape = CircleShape,
                                color = colors.surfaceMuted,
                            ) {
                                Text(
                                    text = "#${task.channelTag}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                )
                            }
                        }
                        if (task.assignedAgentName.isNotBlank()) {
                            Text(
                                text = task.assignedAgentName,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.accentBrandText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (!isExpanded && task.attachmentTitle.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Description,
                                contentDescription = null,
                                tint = colors.accentBrandText,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = task.attachmentTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                if (isReviewReady) {
                    Surface(
                        onClick = onApprove,
                        shape = CircleShape,
                        color = colors.statusSuccessBg,
                        border = BorderStroke(1.dp, colors.statusSuccess.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(48.dp)
                            .testTag("home_pulse_approve_${task.id}")
                            .semantics { contentDescription = "Approve ${task.title}" },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = colors.statusSuccess,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Approve",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.statusSuccess,
                            )
                        }
                    }
                } else {
                    Surface(
                        onClick = onRunOrStop,
                        shape = CircleShape,
                        color = if (isRunning) colors.statusErrorBg else colors.accentSoft,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(48.dp)
                            .testTag("home_pulse_run_${task.id}")
                            .semantics {
                                contentDescription = if (isRunning) {
                                    "Stop agent run for ${task.title}"
                                } else {
                                    "Run agent on ${task.title}"
                                }
                            },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isRunning) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = colors.statusError,
                                )
                                Icon(
                                    imageVector = Icons.Rounded.Stop,
                                    contentDescription = null,
                                    tint = colors.statusError,
                                    modifier = Modifier.size(10.dp),
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = colors.accentBrandText,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = if (reduceMotion) {
                    fadeIn(tween(80))
                } else {
                    expandVertically(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                    ) + fadeIn(animationSpec = tween(durationMillis = 180, delayMillis = 40))
                },
                exit = if (reduceMotion) {
                    fadeOut(tween(80))
                } else {
                    shrinkVertically(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMedium,
                        ),
                    ) + fadeOut(animationSpec = tween(durationMillis = 120))
                },
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    HorizontalDivider(color = colors.hairlineBorder)

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = priorityBg,
                        ) {
                            Text(
                                text = priority.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = priorityTint,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                        if (task.assignedAgentName.isNotBlank()) {
                            Surface(
                                shape = CircleShape,
                                color = colors.accentSoft,
                            ) {
                                Text(
                                    text = if (task.assignedTeamAgent) "Team · ${task.assignedAgentName}" else "Agent · ${task.assignedAgentName}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                    color = colors.accentBrandText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }

                    if (task.summary.isNotBlank()) {
                        Text(
                            text = task.summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    if (task.attachmentTitle.isNotBlank() || task.attachmentBody.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.surfaceMuted,
                            border = BorderStroke(1.dp, colors.hairlineBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Description,
                                        contentDescription = null,
                                        tint = colors.accentBrandText,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = task.attachmentTitle.ifBlank { "Attached deliverable" },
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (task.attachmentMeta.isNotBlank()) {
                                    Text(
                                        text = task.attachmentMeta,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (task.attachmentBody.isNotBlank()) {
                                    Text(
                                        text = task.attachmentBody,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            onClick = onOpenTask,
                            shape = CircleShape,
                            color = colors.surfaceMuted,
                            border = BorderStroke(1.dp, colors.hairlineBorder),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(48.dp)
                                .testTag("home_pulse_open_details_${task.id}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "Open details",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = colors.accentBrandText,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun truncateCleanWords(raw: String, maxChars: Int): String {
    val clean = raw.trim()
    if (clean.length <= maxChars) return clean
    val slice = clean.substring(0, maxChars)
    val lastSpace = slice.lastIndexOf(' ')
    val base = if (lastSpace >= 8) slice.substring(0, lastSpace) else slice
    return base.trimEnd(',', '.', '-', ':', ';', ' ') + "…"
}

internal fun buildHomeSmartPrompts(
    activeChannelName: String,
    pulseTasks: List<WorkspaceTask>,
    memories: List<MemoryItem>,
): List<String> {
    val prompts = mutableListOf<String>()
    val reviewTask = pulseTasks.firstOrNull { it.status == TaskStatus.READY_FOR_REVIEW.key }
    val activeTask = pulseTasks.firstOrNull { it.status != TaskStatus.READY_FOR_REVIEW.key }
    val channelLabel = activeChannelName.ifBlank { "Everything" }

    if (reviewTask != null) {
        prompts += "Review \"${truncateCleanWords(reviewTask.title, 20)}\""
    } else if (activeTask != null) {
        prompts += "Next steps: \"${truncateCleanWords(activeTask.title, 20)}\""
    }

    if (channelLabel != "Everything") {
        prompts += "Summarize #$channelLabel priorities"
    }

    val keyMemory = memories.firstOrNull { it.pinnedContext } ?: memories.firstOrNull()
    if (keyMemory != null && keyMemory.title.isNotBlank()) {
        prompts += "Apply \"${truncateCleanWords(keyMemory.title, 20)}\""
    }

    val defaults = listOf(
        "Plan today's top 3 priorities",
        "Turn recent notes into tasks",
        "Review pinned Memory Space",
    )
    defaults.forEach { fallback ->
        if (prompts.size < 3 && fallback !in prompts) {
            prompts += fallback
        }
    }
    return prompts.distinct().take(3)
}


