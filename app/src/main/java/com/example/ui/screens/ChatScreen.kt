package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AddTask
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ai.ExtractedMemoryCandidate
import com.example.ai.MemoryRelevanceScorer
import com.example.data.Channel
import com.example.data.ChatMessage
import com.example.data.CustomAgent
import com.example.data.DocumentEmbedding
import com.example.data.MemoryItem
import com.example.ui.components.DuaAlert
import com.example.ui.components.DuaComposerBar
import com.example.ui.components.DuaFloatingTopBar
import com.example.ui.components.DuaRunStatus
import com.example.ui.components.DuaShimmerStyle
import com.example.ui.components.DuaSkeleton
import com.example.ui.components.DuaSmartOrbState
import com.example.ui.components.DuaStatusPill
import com.example.ui.components.DuaTextShimmer
import com.example.ui.components.DuaTone
import com.example.ui.components.DuaWaveFoldOrb
import com.example.ui.theme.DuaShapeTokens
import com.example.ui.theme.DuaThemeTokens
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ViewerBg
import com.example.ui.theme.ViewerText
import com.example.viewmodel.ChatStreamUiState
import com.example.viewmodel.DataUiState
import com.example.viewmodel.MemoryExtractionUiState
import com.example.viewmodel.MemoryOrganizerUiState
import com.example.viewmodel.PagedListState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChatScreen(
    displayName: String,
    activeChannel: Channel?,
    channels: List<Channel> = emptyList(),
    agents: List<CustomAgent> = emptyList(),
    messagesState: DataUiState<PagedListState<ChatMessage>>,
    chatUiState: ChatStreamUiState,
    allMemories: List<MemoryItem>,
    embeddings: List<DocumentEmbedding> = emptyList(),
    autoGroundingEnabled: Boolean = true,
    memoryOrganizerState: MemoryOrganizerUiState,
    memoryExtractionState: MemoryExtractionUiState = MemoryExtractionUiState(),
    onBackHome: () -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenSpace: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenChannelByTag: (String) -> Unit,
    onOpenChannelHub: (Channel) -> Unit = {},
    onToggleThinking: () -> Unit,
    onToggleAutoGrounding: () -> Unit = {},
    onToggleMemoryPinnedContext: (MemoryItem) -> Unit,
    onToggleChatMemoryAttachment: (String) -> Unit,
    onUpdateMemoryItem: (memory: MemoryItem, title: String, hub: String, kind: String, category: String, body: String, tags: String, pinnedContext: Boolean) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onDeleteMemoryItem: (MemoryItem) -> Unit = {},
    onEmbedMemory: (MemoryItem) -> Unit = {},
    onSaveMessageToMemory: (message: ChatMessage, title: String, kind: String, category: String, tags: String, pinnedContext: Boolean) -> Unit,
    onCreateTaskFromMessage: (
        title: String,
        summary: String,
        status: String,
        priority: String,
        channelId: String,
        channelTag: String,
        assignedAgentName: String,
        assignedTeamAgent: Boolean,
        attachmentTitle: String,
        attachmentBody: String,
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _ -> },
    onOrganizeMemoryDraft: (title: String, body: String, currentKind: String) -> Unit,
    onClearMemoryOrganizer: () -> Unit,
    onExtractMemories: () -> Unit = {},
    onSaveExtractedMemories: (List<Pair<ExtractedMemoryCandidate, Boolean>>) -> Unit = {},
    onClearMemoryExtraction: () -> Unit = {},
    onRegenerateLastReply: () -> Unit = {},
    onAttachImage: (Uri) -> Unit,
    onClearAttachment: () -> Unit,
    onSendPrompt: (String) -> Unit,
    onStopGeneration: () -> Unit = {},
    onRetryPrompt: () -> Unit = {},
    onLoadOlderMessages: () -> Unit,
    onDismissError: () -> Unit,
    onOpenGlobalSearch: () -> Unit = {},
) {
    BackHandler(onBack = onBackHome)

    val colors = DuaThemeTokens.colors
    val context = LocalContext.current
    var draftText by rememberSaveable { mutableStateOf("") }
    var voiceNotice by remember { mutableStateOf<String?>(null) }
    var showContextPickerSheet by remember { mutableStateOf(false) }
    var messageToSave by remember { mutableStateOf<ChatMessage?>(null) }
    var messageForTask by remember { mutableStateOf<ChatMessage?>(null) }
    var inspectingMemory by remember { mutableStateOf<MemoryItem?>(null) }
    var traceExpanded by rememberSaveable(activeChannel?.id) { mutableStateOf(false) }
    var topBarVisible by remember { mutableStateOf(true) }
    val listState = rememberLazyListState()
    val pinnedCount = remember(allMemories) { allMemories.count { it.pinnedContext } }
    val attachedCount = chatUiState.attachedMemoryIds.size
    val isSubChannel = activeChannel != null && !activeChannel.rootChannel
    val liveRecallPreview = remember(
        draftText,
        activeChannel?.name,
        activeChannel?.subtitle,
        allMemories,
        embeddings,
        chatUiState.attachedMemoryIds,
        autoGroundingEnabled,
    ) {
        MemoryRelevanceScorer.selectRelevantMemories(
            userPrompt = draftText,
            channelName = activeChannel?.name ?: "Everything",
            allMemories = allMemories,
            attachedIds = chatUiState.attachedMemoryIds,
            embeddings = embeddings,
            maxItems = 8,
            channelSubtitle = activeChannel?.subtitle.orEmpty(),
            autoGroundingEnabled = autoGroundingEnabled,
        )
    }
    val autoMatchedCount = liveRecallPreview.autoMatchedMemories.size

    LaunchedEffect(chatUiState.runStatus.isActive) {
        if (chatUiState.runStatus.isActive) {
            traceExpanded = false
        }
    }

    LaunchedEffect(listState, activeChannel?.id) {
        topBarVisible = true
        var prevIndex = listState.firstVisibleItemIndex
        var prevOffset = listState.firstVisibleItemScrollOffset
        snapshotFlow {
            Triple(
                listState.firstVisibleItemIndex,
                listState.firstVisibleItemScrollOffset,
                listState.canScrollForward,
            )
        }.collect { (index, offset, canScrollForward) ->
            if (index == 0 && offset < 24) {
                topBarVisible = true
            } else if (!canScrollForward && !listState.canScrollBackward) {
                topBarVisible = true
            } else if (index > prevIndex) {
                topBarVisible = false
            } else if (index < prevIndex) {
                topBarVisible = true
            } else {
                val delta = offset - prevOffset
                if (delta > 14) {
                    topBarVisible = false
                } else if (delta < -10) {
                    topBarVisible = true
                }
            }
            prevIndex = index
            prevOffset = offset
        }
    }

    val firstName = remember(displayName) {
        displayName.trim().split(" ").firstOrNull().orEmpty().ifBlank { "F" }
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
            speechLauncher.launch(intent)
        } else {
            voiceNotice = "Speech recognition unavailable on this device."
        }
    }

    val pagedMessages = (messagesState as? DataUiState.Success)?.data
    val messageList = pagedMessages?.items.orEmpty()
    val hasOlderMessages = pagedMessages?.hasMore == true
    val isLoadingOlder = pagedMessages?.isLoadingMore == true

    val hasRunStatusPill = chatUiState.runStatus !is DuaRunStatus.Idle

    LaunchedEffect(activeChannel?.id, chatUiState.streamingText.length, chatUiState.isStreaming, chatUiState.runStatus) {
        val total = messageList.size +
            (if (hasOlderMessages) 1 else 0) +
            (if (hasRunStatusPill) 1 else 0) +
            (if (chatUiState.isStreaming) 1 else 0)
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    val statusTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val attachmentExtraPadding = if (!chatUiState.attachmentLabel.isNullOrBlank()) 44.dp else 0.dp
    val showQuickSuggestions = isSubChannel && draftText.isBlank() && !chatUiState.isStreaming
    val quickSuggestionsExtra = if (showQuickSuggestions) 48.dp else 0.dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBg)
            .imePadding(),
    ) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = statusTopPadding + 82.dp,
                bottom = navBottomPadding + 156.dp + attachmentExtraPadding + quickSuggestionsExtra,
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter),
        ) {
            if (messagesState is DataUiState.Loading) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        DuaSkeleton(height = 18.dp, modifier = Modifier.fillMaxWidth(0.75f))
                        DuaSkeleton(height = 68.dp)
                        DuaSkeleton(height = 18.dp, modifier = Modifier.fillMaxWidth(0.55f))
                    }
                }
            } else if (messagesState is DataUiState.Error) {
                item {
                    DuaAlert(
                        title = "Channel sync error",
                        message = messagesState.message,
                        tone = DuaTone.ERROR,
                    )
                }
            } else if (messageList.isEmpty() && !chatUiState.isStreaming) {
                item {
                    EmptyChannelCard(
                        channel = activeChannel,
                        thinkingHigh = chatUiState.thinkingModeHigh,
                        onQuickPrompt = { prompt -> onSendPrompt(prompt) },
                    )
                }
            }

            if (hasOlderMessages) {
                item(key = "load_older_messages") {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        TextButton(
                            onClick = onLoadOlderMessages,
                            enabled = !isLoadingOlder,
                            modifier = Modifier.testTag("chat_load_older_button"),
                        ) {
                            if (isLoadingOlder) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = colors.accentPrimary,
                                )
                            } else {
                                Text("Load older messages", color = colors.accentBrandText)
                            }
                        }
                    }
                }
            }

            itemsIndexed(
                items = messageList,
                key = { _, it -> it.id.ifBlank { it.hashCode().toString() } },
            ) { idx, msg ->
                if (msg.role == "user") {
                    UserChatBubble(message = msg)
                } else {
                    val isLatestAssistant = idx == messageList.lastIndex &&
                        !chatUiState.isStreaming &&
                        messageList.take(idx).any { it.role == "user" }
                    AssistantChatCard(
                        message = msg,
                        allMemories = allMemories,
                        isLatestAssistant = isLatestAssistant,
                        onRegenerate = if (isLatestAssistant) onRegenerateLastReply else null,
                        onChannelTagClick = onOpenChannelByTag,
                        onGroundedMemoryClick = { matchedMemory ->
                            if (matchedMemory != null) {
                                onClearMemoryOrganizer()
                                inspectingMemory = matchedMemory
                            } else {
                                showContextPickerSheet = true
                            }
                        },
                        onCreateTask = { messageForTask = msg },
                        onSaveToMemory = {
                            onClearMemoryOrganizer()
                            messageToSave = msg
                        },
                    )
                }
            }

            val latestAssistantMsg = messageList.lastOrNull()?.takeIf {
                it.role == "assistant" && !chatUiState.isStreaming && it.content.isNotBlank()
            }
            if (latestAssistantMsg != null) {
                item(key = "smart_followups_${latestAssistantMsg.id}") {
                    val followUps = remember(latestAssistantMsg.id, latestAssistantMsg.content, activeChannel?.name) {
                        buildChatFollowUpPrompts(
                            message = latestAssistantMsg,
                            channelName = activeChannel?.name ?: "Everything",
                        )
                    }
                    if (followUps.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "SUGGESTED FOLLOW-UPS",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textSecondary,
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                followUps.forEachIndexed { idx, prompt ->
                                    Surface(
                                        onClick = { onSendPrompt(prompt) },
                                        shape = CircleShape,
                                        color = colors.surfaceCard,
                                        border = BorderStroke(1.dp, colors.hairlineBorder),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .heightIn(min = 48.dp)
                                            .testTag("chat_followup_chip_$idx"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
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
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (hasRunStatusPill) {
                item(key = "run_status_pill") {
                    DuaStatusPill(
                        status = chatUiState.runStatus,
                        expanded = traceExpanded,
                        onToggleExpanded = { traceExpanded = !traceExpanded },
                        onRetry = if (chatUiState.runStatus is DuaRunStatus.Error && !chatUiState.lastFailedPrompt.isNullOrBlank()) {
                            onRetryPrompt
                        } else {
                            null
                        },
                        whisperPhrases = listOf(
                            "Analyzing channel context…",
                            "Reviewing Memory Space…",
                            "Synthesizing response…",
                        ),
                    )
                }
            }

            if (chatUiState.isStreaming) {
                item(key = "streaming_assistant") {
                    StreamingAssistantCard(
                        thinkingStatus = chatUiState.thinkingStatus,
                        streamingText = chatUiState.streamingText,
                    )
                }
            }

            if (!chatUiState.errorMessage.isNullOrBlank() && chatUiState.runStatus !is DuaRunStatus.Error) {
                item(key = "chat_error") {
                    DuaAlert(
                        title = null,
                        message = chatUiState.errorMessage.orEmpty(),
                        tone = DuaTone.ERROR,
                        action = {
                            TextButton(onClick = onDismissError) {
                                Text("Dismiss", color = colors.statusError)
                            }
                        },
                    )
                }
            }

            if (!voiceNotice.isNullOrBlank()) {
                item(key = "voice_notice") {
                    DuaAlert(
                        title = null,
                        message = voiceNotice.orEmpty(),
                        tone = DuaTone.WARNING,
                    )
                }
            }

            item(key = "disclaimer") {
                Text(
                    text = stringResource(R.string.ai_disclaimer),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                )
            }
        }

        AnimatedVisibility(
            visible = topBarVisible,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            DuaFloatingTopBar(
                userInitial = firstName,
                activeChannelName = activeChannel?.name?.takeIf { !activeChannel.rootChannel },
                activeChannel = activeChannel,
                isAiThinking = chatUiState.isStreaming,
                onMenuClick = onOpenDrawer,
                onBrandClick = onBackHome,
                onChannelPillClick = {
                    if (activeChannel != null && !activeChannel.rootChannel) {
                        onOpenChannelHub(activeChannel)
                    } else {
                        onBackHome()
                    }
                },
                onGridClick = onOpenSpace,
                onProfileClick = onOpenSettings,
                onSearchClick = onOpenGlobalSearch,
            )
        }

        // Floating 1+1 Chat Dock + Channel Suggestion Pills
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(20.dp)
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
                    .background(colors.canvasBg.copy(alpha = 0.97f))
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
            AnimatedVisibility(visible = showQuickSuggestions) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val channelSuggestions = listOf(
                        "What's still open?",
                        "What changed recently?",
                    )
                    channelSuggestions.forEach { prompt ->
                        Surface(
                            onClick = { onSendPrompt(prompt) },
                            shape = CircleShape,
                            color = colors.surfaceCard,
                            border = BorderStroke(1.dp, colors.hairlineBorder),
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("chat_quick_suggestion_${prompt.hashCode()}"),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = prompt,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.textPrimary,
                                )
                            }
                        }
                    }
                }
            }

            DuaComposerBar(
                text = draftText,
                onTextChange = {
                    draftText = it
                    voiceNotice = null
                },
                hint = if (isSubChannel) {
                    "Ask about #${activeChannel?.name}"
                } else {
                    stringResource(R.string.message_hint)
                },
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
                },
                onStop = onStopGeneration,
                leadingOrb = {
                    Surface(
                        onClick = onOpenDrawer,
                        shape = CircleShape,
                        color = colors.surfaceCard,
                        border = BorderStroke(1.dp, colors.hairlineBorder),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .size(58.dp)
                            .testTag("chat_channels_orb")
                            .semantics { contentDescription = "All chats and channels" },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            DuaWaveFoldOrb(
                                orbSize = 40.dp,
                                state = if (chatUiState.isStreaming) {
                                    DuaSmartOrbState.THINKING
                                } else {
                                    DuaSmartOrbState.IDLE
                                },
                                showAmbientHalo = false,
                                isCompact = true,
                            )
                        }
                    }
                },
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
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            onClick = { showContextPickerSheet = true },
                            shape = CircleShape,
                            color = if (hasActiveGrounding) colors.accentSoft else colors.surfaceCard,
                            border = BorderStroke(1.dp, colors.hairlineBorder),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("chat_memory_context_pill"),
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

                        if (messageList.isNotEmpty() && !chatUiState.isStreaming) {
                            Surface(
                                onClick = onExtractMemories,
                                shape = CircleShape,
                                color = colors.surfaceCard,
                                border = BorderStroke(1.dp, colors.accentPrimary.copy(alpha = 0.25f)),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("chat_extract_memories_pill"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.AutoAwesome,
                                        contentDescription = null,
                                        tint = colors.accentBrandText,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Text(
                                        text = "Extract memories",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.accentBrandText,
                                    )
                                }
                            }
                        }
                    }
                },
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
            onExtractFromChat = if (messageList.isNotEmpty() && !chatUiState.isStreaming) {
                onExtractMemories
            } else {
                null
            },
            onDismiss = { showContextPickerSheet = false },
        )
    }

    if (memoryExtractionState.isOpen) {
        MemoryExtractionReviewSheet(
            state = memoryExtractionState,
            onRetryExtract = onExtractMemories,
            onSaveSelected = onSaveExtractedMemories,
            onDismiss = onClearMemoryExtraction,
        )
    }

    messageToSave?.let { msg ->
        SaveMessageToMemorySheet(
            message = msg,
            organizerState = memoryOrganizerState,
            onOrganizeWithGemini = onOrganizeMemoryDraft,
            onClearOrganizer = onClearMemoryOrganizer,
            onSave = { title, kind, category, tags, pinned ->
                onSaveMessageToMemory(msg, title, kind, category, tags, pinned)
            },
            onDismiss = { messageToSave = null },
        )
    }

    messageForTask?.let { msg ->
        val suggestedTitle = remember(msg.id, msg.content) {
            deriveTaskTitleFromMessage(msg.content)
        }
        val channelAgent = remember(activeChannel, agents) {
            val name = activeChannel?.agentName.orEmpty()
            agents.firstOrNull { it.name.equals(name, ignoreCase = true) }
        }
        CreateTaskBottomSheet(
            initialTitle = suggestedTitle,
            defaultChannel = activeChannel,
            channels = channels.ifEmpty { listOfNotNull(activeChannel) },
            agents = agents,
            initialSummary = msg.content.trim().take(280),
            initialAgentName = activeChannel?.agentName.orEmpty(),
            initialTeamAgent = channelAgent?.teamAgent == true,
            initialAttachmentTitle = "From #${activeChannel?.name ?: "Everything"} chat",
            initialAttachmentBody = msg.content.trim().take(1950),
            onCreate = { title, summary, status, priority, chId, chTag, agentName, isTeam, attTitle, attBody ->
                messageForTask = null
                onCreateTaskFromMessage(title, summary, status, priority, chId, chTag, agentName, isTeam, attTitle, attBody)
            },
            onDismiss = { messageForTask = null },
        )
    }

    inspectingMemory?.let { mem ->
        val isEmbedded = remember(mem.id, embeddings) {
            embeddings.any { it.sourceRefId == mem.id && it.includedInGraph }
        }
        MemoryEditorBottomSheet(
            existingMemory = mem,
            initialKind = mem.kind,
            organizerState = memoryOrganizerState,
            isEmbeddedInGraph = isEmbedded,
            onDismiss = { inspectingMemory = null },
            onOrganizeWithGemini = onOrganizeMemoryDraft,
            onClearOrganizer = onClearMemoryOrganizer,
            onSave = { title, hub, kind, category, body, tags, pinned ->
                onUpdateMemoryItem(mem, title, hub, kind, category, body, tags, pinned)
                inspectingMemory = null
            },
            onUseInChat = { chosen ->
                if (!chosen.pinnedContext && chosen.id !in chatUiState.attachedMemoryIds) {
                    onToggleChatMemoryAttachment(chosen.id)
                }
                inspectingMemory = null
            },
            onEmbedToGraph = { chosen ->
                onEmbedMemory(chosen)
                inspectingMemory = null
            },
            onDelete = { chosen ->
                onDeleteMemoryItem(chosen)
                inspectingMemory = null
            },
        )
    }
}

@Composable
private fun EmptyChannelCard(
    channel: Channel?,
    thinkingHigh: Boolean,
    onQuickPrompt: (String) -> Unit,
) {
    val colors = DuaThemeTokens.colors
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = colors.surfaceMuted,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = colors.accentBrandText,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "#${channel?.name ?: "Everything"}",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                )
                Surface(
                    shape = CircleShape,
                    color = colors.accentSoft,
                ) {
                    Text(
                        text = if (thinkingHigh) "Thinking High" else "Thinking Low",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.accentBrandText,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
            Text(
                text = channel?.subtitle?.ifBlank { "Your main workspace channel powered by Gemini 4 Carbon." }
                    ?: "Your main workspace channel powered by Gemini 4 Carbon.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )
            Surface(
                shape = CircleShape,
                color = colors.surfaceCard,
                border = BorderStroke(1.dp, colors.hairlineBorder),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable(role = Role.Button) {
                        onQuickPrompt("Summarize priorities and suggest next steps for #${channel?.name ?: "Everything"}.")
                    },
            ) {
                Text(
                    text = "Ask for next steps →",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textPrimary,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun UserChatBubble(message: ChatMessage) {
    val colors = DuaThemeTokens.colors
    val isShortPill = message.content.length < 44 && !message.content.contains('\n') && message.attachmentLabel.isBlank()
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.CenterEnd,
    ) {
        Surface(
            shape = if (isShortPill) CircleShape else RoundedCornerShape(22.dp),
            color = colors.userBubbleBg,
            modifier = Modifier.widthIn(max = 320.dp),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (message.attachmentLabel.isNotBlank()) {
                    Text(
                        text = message.attachmentLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.accentBrandText,
                    )
                }
                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.textPrimary,
                )
            }
        }
    }
}

private data class GroundedMemoryChipRef(
    val title: String,
    val sourceLabel: String,
    val memoryItem: MemoryItem?,
)

private val GROUNDED_ITEM_REGEX = Regex("([^,]+?)\\s*\\((Attached|Pinned|Auto)\\)")

private fun extractGroundedMemoryRefs(
    thoughtSummary: String,
    allMemories: List<MemoryItem>,
): List<GroundedMemoryChipRef> {
    val groundingLine = thoughtSummary
        .lines()
        .firstOrNull { it.trim().startsWith("Grounded with ") && it.contains(":") }
        ?: return emptyList()
    val payload = groundingLine.substringAfter(":", "").trim()
    if (payload.isBlank()) return emptyList()

    return GROUNDED_ITEM_REGEX.findAll(payload)
        .map { match ->
            val rawTitle = match.groupValues[1].trim().trimStart(',', ' ')
            val sourceLabel = match.groupValues[2].trim()
            val matchedMemory = allMemories.firstOrNull { mem ->
                val clean = mem.title.trim()
                clean.equals(rawTitle, ignoreCase = true) ||
                    clean.take(28).equals(rawTitle, ignoreCase = true) ||
                    clean.startsWith(rawTitle, ignoreCase = true)
            }
            GroundedMemoryChipRef(
                title = matchedMemory?.title?.trim()?.ifBlank { rawTitle } ?: rawTitle,
                sourceLabel = sourceLabel,
                memoryItem = matchedMemory,
            )
        }
        .filter { it.title.isNotBlank() }
        .distinctBy { it.title.lowercase() }
        .toList()
}

private fun deriveTaskTitleFromMessage(content: String): String {
    val firstLine = content
        .lines()
        .map { line ->
            line.trim()
                .removePrefix("#")
                .removePrefix("#")
                .removePrefix("#")
                .removePrefix("- ")
                .removePrefix("* ")
                .replace("**", "")
                .replace("`", "")
                .trim()
        }
        .firstOrNull { it.isNotBlank() }
        .orEmpty()
    if (firstLine.isBlank()) return "Follow up on Dua response"
    val sentence = firstLine.substringBefore(". ").trim()
    return sentence.ifBlank { firstLine }.take(96)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AssistantChatCard(
    message: ChatMessage,
    allMemories: List<MemoryItem> = emptyList(),
    isLatestAssistant: Boolean = false,
    onRegenerate: (() -> Unit)? = null,
    onChannelTagClick: (String) -> Unit,
    onGroundedMemoryClick: (MemoryItem?) -> Unit = {},
    onCreateTask: () -> Unit = {},
    onSaveToMemory: () -> Unit,
) {
    val colors = DuaThemeTokens.colors
    val clipboard = LocalClipboardManager.current
    var thoughtExpanded by remember { mutableStateOf(false) }
    var copiedMessage by remember(message.id) { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (message.channelTag.isNotBlank()) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.padding(start = 12.dp),
            ) {
                Canvas(
                    modifier = Modifier
                        .width(14.dp)
                        .height(22.dp)
                ) {
                    val strokePx = 1.5.dp.toPx()
                    val r = 5.dp.toPx()
                    val path = Path().apply {
                        moveTo(size.width * 0.25f, size.height)
                        lineTo(size.width * 0.25f, (size.height * 0.45f) + r)
                        quadraticTo(
                            size.width * 0.25f,
                            size.height * 0.45f,
                            (size.width * 0.25f) + r,
                            size.height * 0.45f,
                        )
                        lineTo(size.width, size.height * 0.45f)
                    }
                    drawPath(
                        path = path,
                        color = colors.hairlineBorder,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round),
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = colors.surfaceCard,
                    border = BorderStroke(1.dp, colors.hairlineBorder),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable(role = Role.Button) {
                            onChannelTagClick(message.channelTag)
                        },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Bolt,
                            contentDescription = null,
                            tint = colors.accentBrandText,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "#${message.channelTag}",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textPrimary,
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(22.dp),
            color = colors.surfaceMuted,
            modifier = Modifier
                .fillMaxWidth(0.94f),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (message.thoughtSummary.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { thoughtExpanded = !thoughtExpanded }
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = colors.accentBrandText,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = if (thoughtExpanded) "Hide steps" else "Thinking steps",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.accentBrandText,
                        )
                        Icon(
                            imageVector = if (thoughtExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (thoughtExpanded) "Hide steps" else "Expand thinking steps",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    AnimatedVisibility(visible = thoughtExpanded) {
                        val stepLines = remember(message.thoughtSummary) {
                            message.thoughtSummary
                                .lines()
                                .map { it.trim().removePrefix("- ").removePrefix("* ").removePrefix("• ").trim() }
                                .filter { it.isNotBlank() }
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = colors.surfaceCard,
                            border = BorderStroke(1.dp, colors.hairlineBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                stepLines.forEach { step ->
                                    Row(
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .padding(top = 6.dp)
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(colors.accentPrimary),
                                        )
                                        Text(
                                            text = step,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textSecondary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                FormattedMessageText(
                    content = message.content,
                    textColor = colors.textPrimary,
                    codeColor = colors.accentBrandText,
                    codeBg = colors.surfaceCard,
                )

                val groundedChips = remember(message.thoughtSummary, allMemories) {
                    extractGroundedMemoryRefs(message.thoughtSummary, allMemories)
                }
                if (groundedChips.isNotEmpty()) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        groundedChips.forEachIndexed { idx, chip ->
                            val isPinned = chip.sourceLabel.equals("Pinned", ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable(role = Role.Button) { onGroundedMemoryClick(chip.memoryItem) }
                                    .testTag("grounded_chip_${message.id}_$idx")
                                    .semantics {
                                        contentDescription = "Inspect grounded memory ${chip.title}"
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (isPinned) colors.accentSoft else colors.surfaceCard,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isPinned) colors.accentPrimary.copy(alpha = 0.28f) else colors.hairlineBorder,
                                    ),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Icon(
                                            imageVector = if (isPinned) Icons.Outlined.PushPin else Icons.Outlined.Link,
                                            contentDescription = null,
                                            tint = if (isPinned) colors.accentBrandText else colors.textSecondary,
                                            modifier = Modifier.size(13.dp),
                                        )
                                        Text(
                                            text = "${chip.title} · ${chip.sourceLabel}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                            color = if (isPinned) colors.accentBrandText else colors.textPrimary,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        onClick = {
                            clipboard.setText(AnnotatedString(message.content))
                            copiedMessage = true
                        },
                        shape = CircleShape,
                        color = colors.surfaceCard,
                        border = BorderStroke(1.dp, colors.hairlineBorder),
                        modifier = Modifier.height(48.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = if (copiedMessage) "Copied" else "Copy",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary,
                            )
                        }
                    }

                    Surface(
                        onClick = onCreateTask,
                        shape = CircleShape,
                        color = colors.surfaceCard,
                        border = BorderStroke(1.dp, colors.hairlineBorder),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("create_task_from_msg_${message.id}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AddTask,
                                contentDescription = null,
                                tint = colors.accentBrandText,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = "Create task",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary,
                            )
                        }
                    }

                    Surface(
                        onClick = onSaveToMemory,
                        shape = CircleShape,
                        color = colors.accentSoft,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("save_msg_memory_${message.id}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.BookmarkAdd,
                                contentDescription = null,
                                tint = colors.accentBrandText,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Save to Memory",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.accentBrandText,
                            )
                        }
                    }

                    if (isLatestAssistant && onRegenerate != null) {
                        Surface(
                            onClick = onRegenerate,
                            shape = CircleShape,
                            color = colors.surfaceCard,
                            border = BorderStroke(1.dp, colors.hairlineBorder),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("regenerate_last_reply_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    tint = colors.accentBrandText,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = "Regenerate",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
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

@Composable
private fun StreamingAssistantCard(
    thinkingStatus: String,
    streamingText: String,
) {
    val colors = DuaThemeTokens.colors
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = colors.surfaceMuted,
        modifier = Modifier.fillMaxWidth(0.94f),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(15.dp),
                    color = colors.accentPrimary,
                    strokeWidth = 2.dp,
                )
                DuaTextShimmer(
                    text = thinkingStatus.ifBlank { "Thinking with gemini-4-carbon..." },
                    style = DuaShimmerStyle.WarmClaySweep,
                    textStyle = MaterialTheme.typography.labelMedium,
                )
            }
            if (streamingText.isNotBlank()) {
                FormattedMessageText(
                    content = streamingText,
                    textColor = colors.textPrimary,
                    codeColor = colors.accentBrandText,
                    codeBg = colors.surfaceCard,
                )
            }
        }
    }
}

private sealed interface MessageSegment {
    data class TextBlock(val text: String) : MessageSegment
    data class CodeBlock(val language: String, val code: String) : MessageSegment
}

@Composable
private fun FormattedMessageText(
    content: String,
    textColor: Color,
    codeColor: Color,
    codeBg: Color,
) {
    val segments = remember(content) {
        val result = mutableListOf<MessageSegment>()
        val fenceRegex = Regex("```([a-zA-Z0-9_-]*)\\n([\\s\\S]*?)```")
        var lastIdx = 0
        for (match in fenceRegex.findAll(content)) {
            if (match.range.first > lastIdx) {
                val prose = content.substring(lastIdx, match.range.first).trim()
                if (prose.isNotEmpty()) result.add(MessageSegment.TextBlock(prose))
            }
            val lang = match.groups[1]?.value.orEmpty().trim()
            val code = match.groups[2]?.value.orEmpty().trimEnd('\n')
            result.add(MessageSegment.CodeBlock(lang, code))
            lastIdx = match.range.last + 1
        }
        if (lastIdx < content.length) {
            val tail = content.substring(lastIdx).trim()
            if (tail.isNotEmpty()) result.add(MessageSegment.TextBlock(tail))
        }
        if (result.isEmpty()) result.add(MessageSegment.TextBlock(content))
        result
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        segments.forEach { segment ->
            when (segment) {
                is MessageSegment.CodeBlock -> {
                    Surface(
                        shape = RoundedCornerShape(DuaShapeTokens.codeBlockRadius),
                        color = ViewerBg,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (segment.language.isNotBlank()) {
                                Text(
                                    text = segment.language.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DuaThemeTokens.colors.accentPrimary,
                                )
                            }
                            Text(
                                text = segment.code,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp,
                                ),
                                color = ViewerText,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                            )
                        }
                    }
                }
                is MessageSegment.TextBlock -> {
                    val formatted = remember(segment.text, textColor, codeColor, codeBg) {
                        val normalized = segment.text
                            .lines()
                            .joinToString("\n") { line ->
                                when {
                                    line.startsWith("- ") -> "  •  ${line.removePrefix("- ")}"
                                    line.startsWith("* ") -> "  •  ${line.removePrefix("* ")}"
                                    else -> line
                                }
                            }
                        buildAnnotatedString {
                            val inlineRegex = Regex("`([^`]+)`|\\*\\*([^*]+)\\*\\*")
                            var last = 0
                            for (match in inlineRegex.findAll(normalized)) {
                                if (match.range.first > last) {
                                    append(normalized.substring(last, match.range.first))
                                }
                                val codeGroup = match.groups[1]?.value
                                val boldGroup = match.groups[2]?.value
                                if (codeGroup != null) {
                                    withStyle(
                                        SpanStyle(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            color = codeColor,
                                            background = codeBg,
                                            fontWeight = FontWeight.Medium,
                                        )
                                    ) {
                                        append(" $codeGroup ")
                                    }
                                } else if (boldGroup != null) {
                                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = textColor)) {
                                        append(boldGroup)
                                    }
                                }
                                last = match.range.last + 1
                            }
                            if (last < normalized.length) {
                                append(normalized.substring(last))
                            }
                        }
                    }
                    Text(
                        text = formatted,
                        style = MaterialTheme.typography.bodyLarge,
                        color = textColor,
                    )
                }
            }
        }
    }
}

internal fun buildChatFollowUpPrompts(
    message: ChatMessage,
    channelName: String,
): List<String> {
    val content = message.content.trim()
    if (content.isBlank()) return emptyList()
    val lower = content.lowercase()
    val prompts = mutableListOf<String>()

    if ("```" in content) {
        prompts += "Explain edge cases and add unit tests"
    }
    if (lower.contains("\n1.") || lower.contains("\n- ") || lower.contains("\n* ")) {
        prompts += "Turn these into prioritized action items"
    }
    if (lower.contains("option") || lower.contains("approach") || lower.contains("trade") || lower.contains("vs")) {
        prompts += "Recommend the best option with trade-offs"
    }
    if (content.length > 420) {
        prompts += "Summarize this in 3 crisp bullets"
    }

    val ch = channelName.ifBlank { "Everything" }
    val fallbacks = listOf(
        "What should I do next in #$ch?",
        "Go deeper on the key takeaway",
        "Draft a concise update I can share",
    )
    fallbacks.forEach { candidate ->
        if (prompts.size < 3 && candidate !in prompts) {
            prompts += candidate
        }
    }
    return prompts.distinct().take(3)
}

