package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.LaptopMac
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AutomationRule
import com.example.data.Channel
import com.example.data.CustomAgent
import com.example.data.DocumentEmbedding
import com.example.data.MemoryItem
import com.example.data.MemoryKind
import com.example.data.SpaceArtifact
import com.example.data.TaskPriority
import com.example.data.TaskStatus
import com.example.data.WorkspaceTask
import com.example.ui.components.DuaChannelDuotoneIcon
import com.example.ui.components.DuaSearchField
import com.example.ui.components.rememberReduceMotion
import com.example.ui.theme.DuaThemeTokens
import kotlinx.coroutines.delay

enum class GlobalSearchScope(val label: String) {
    ALL("All"),
    COMMANDS("Commands"),
    CHANNELS("Channels"),
    TASKS("Tasks"),
    AGENTS("Agents"),
    MEMORY("Memory"),
    ARTIFACTS("Artifacts"),
    EMBEDDINGS("Docs"),
    AUTOMATIONS("Workflows"),
}

private data class QuickCommandItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val keywords: String,
    val icon: ImageVector,
    val action: () -> Unit,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlobalSearchSheet(
    channels: List<Channel>,
    tasks: List<WorkspaceTask>,
    agents: List<CustomAgent>,
    memories: List<MemoryItem>,
    artifacts: List<SpaceArtifact>,
    embeddings: List<DocumentEmbedding>,
    automations: List<AutomationRule>,
    onSelectChannel: (Channel) -> Unit,
    onOpenTask: (WorkspaceTask) -> Unit,
    onOpenAgent: (CustomAgent) -> Unit,
    onOpenMemory: (MemoryItem) -> Unit,
    onOpenArtifact: (SpaceArtifact) -> Unit,
    onOpenEmbedding: (DocumentEmbedding) -> Unit,
    onOpenAutomation: (AutomationRule) -> Unit,
    onNewChatInEverything: () -> Unit,
    onOpenTasksScreen: () -> Unit,
    onOpenSpaceScreen: () -> Unit,
    onOpenAgentsScreen: () -> Unit,
    onOpenWorkflowBuilder: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenComputer: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = DuaThemeTokens.colors
    val reduceMotion = rememberReduceMotion()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val focusRequester = remember { FocusRequester() }

    var query by rememberSaveable { mutableStateOf("") }
    var activeScope by rememberSaveable { mutableStateOf(GlobalSearchScope.ALL) }

    LaunchedEffect(Unit) {
        delay(120L)
        runCatching { focusRequester.requestFocus() }
    }

    val normalizedQuery = query.trim()

    val quickCommands = remember(
        onNewChatInEverything,
        onOpenTasksScreen,
        onOpenSpaceScreen,
        onOpenAgentsScreen,
        onOpenWorkflowBuilder,
        onOpenAnalytics,
        onOpenComputer,
        onOpenAppearance,
        onOpenSettings,
        onDismiss,
    ) {
        listOf(
            QuickCommandItem(
                id = "cmd_new_chat",
                title = "New chat in Everything",
                subtitle = "Start a conversation with Dua",
                keywords = "chat message prompt ask new conversation everything",
                icon = Icons.AutoMirrored.Rounded.Chat,
                action = {
                    onDismiss()
                    onNewChatInEverything()
                },
            ),
            QuickCommandItem(
                id = "cmd_tasks",
                title = "Open Tasks",
                subtitle = "Review approvals, runs, and active queue",
                keywords = "tasks todo approvals queue checklist",
                icon = Icons.Outlined.Checklist,
                action = {
                    onDismiss()
                    onOpenTasksScreen()
                },
            ),
            QuickCommandItem(
                id = "cmd_space",
                title = "Open Space & Memory",
                subtitle = "Artifacts, knowledge graph, and snippets",
                keywords = "space memory graph artifacts documents embeddings",
                icon = Icons.Outlined.Layers,
                action = {
                    onDismiss()
                    onOpenSpaceScreen()
                },
            ),
            QuickCommandItem(
                id = "cmd_agents",
                title = "Open Agents & Teams",
                subtitle = "Browse solo specialists and agent crews",
                keywords = "agents teams specialists crew bots",
                icon = Icons.Outlined.SmartToy,
                action = {
                    onDismiss()
                    onOpenAgentsScreen()
                },
            ),
            QuickCommandItem(
                id = "cmd_workflow",
                title = "Build Workflow Automation",
                subtitle = "Create a scheduled or triggered multi-step flow",
                keywords = "workflow automation trigger schedule builder rule",
                icon = Icons.Outlined.Bolt,
                action = {
                    onDismiss()
                    onOpenWorkflowBuilder()
                },
            ),
            QuickCommandItem(
                id = "cmd_analytics",
                title = "Open Agent Telemetry",
                subtitle = "Latency, tokens, and run reliability",
                keywords = "analytics telemetry metrics tokens latency performance",
                icon = Icons.Outlined.Insights,
                action = {
                    onDismiss()
                    onOpenAnalytics()
                },
            ),
            QuickCommandItem(
                id = "cmd_computer",
                title = "Open Computer Nodes",
                subtitle = "Inspect local and cloud sessions",
                keywords = "computer nodes local cloud sessions machine",
                icon = Icons.Outlined.LaptopMac,
                action = {
                    onDismiss()
                    onOpenComputer()
                },
            ),
            QuickCommandItem(
                id = "cmd_appearance",
                title = "Appearance & Accent",
                subtitle = "Switch light, dark, or brand accent",
                keywords = "appearance theme dark light color accent palette",
                icon = Icons.Outlined.Palette,
                action = {
                    onDismiss()
                    onOpenAppearance()
                },
            ),
            QuickCommandItem(
                id = "cmd_settings",
                title = "Open Settings & Profile",
                subtitle = "Account, alerts, export, and preferences",
                keywords = "settings profile account export notifications",
                icon = Icons.Outlined.Settings,
                action = {
                    onDismiss()
                    onOpenSettings()
                },
            ),
        )
    }

    val matchedCommands = remember(quickCommands, normalizedQuery) {
        if (normalizedQuery.isBlank()) {
            quickCommands
        } else {
            quickCommands.filter {
                it.title.contains(normalizedQuery, ignoreCase = true) ||
                    it.subtitle.contains(normalizedQuery, ignoreCase = true) ||
                    it.keywords.contains(normalizedQuery, ignoreCase = true)
            }
        }
    }

    val matchedChannels = remember(channels, normalizedQuery) {
        if (normalizedQuery.isBlank()) {
            channels
        } else {
            channels.filter {
                it.name.contains(normalizedQuery, ignoreCase = true) ||
                    it.subtitle.contains(normalizedQuery, ignoreCase = true) ||
                    it.agentName.contains(normalizedQuery, ignoreCase = true)
            }
        }
    }

    val matchedTasks = remember(tasks, normalizedQuery) {
        val base = if (normalizedQuery.isBlank()) {
            tasks.filterNot { TaskStatus.fromKey(it.status) == TaskStatus.COMPLETED }
                .ifEmpty { tasks }
        } else {
            tasks.filter {
                it.title.contains(normalizedQuery, ignoreCase = true) ||
                    it.summary.contains(normalizedQuery, ignoreCase = true) ||
                    it.channelTag.contains(normalizedQuery, ignoreCase = true) ||
                    it.assignedAgentName.contains(normalizedQuery, ignoreCase = true) ||
                    it.attachmentTitle.contains(normalizedQuery, ignoreCase = true) ||
                    TaskStatus.fromKey(it.status).label.contains(normalizedQuery, ignoreCase = true) ||
                    TaskPriority.fromKey(it.priority).label.contains(normalizedQuery, ignoreCase = true)
            }
        }
        base.sortedByDescending { (it.updatedAt ?: it.createdAt)?.toDate()?.time ?: 0L }
    }

    val matchedAgents = remember(agents, normalizedQuery) {
        if (normalizedQuery.isBlank()) {
            agents
        } else {
            agents.filter {
                it.name.contains(normalizedQuery, ignoreCase = true) ||
                    it.description.contains(normalizedQuery, ignoreCase = true) ||
                    it.department.contains(normalizedQuery, ignoreCase = true) ||
                    it.tags.contains(normalizedQuery, ignoreCase = true)
            }
        }
    }

    val matchedMemories = remember(memories, normalizedQuery) {
        val base = if (normalizedQuery.isBlank()) {
            memories.sortedByDescending { it.pinnedContext }
        } else {
            memories.filter {
                it.title.contains(normalizedQuery, ignoreCase = true) ||
                    it.body.contains(normalizedQuery, ignoreCase = true) ||
                    it.tags.contains(normalizedQuery, ignoreCase = true) ||
                    it.category.contains(normalizedQuery, ignoreCase = true) ||
                    MemoryKind.fromKey(it.kind).label.contains(normalizedQuery, ignoreCase = true)
            }
        }
        base
    }

    val matchedArtifacts = remember(artifacts, normalizedQuery) {
        if (normalizedQuery.isBlank()) {
            artifacts.sortedByDescending { it.bookmarked }
        } else {
            artifacts.filter {
                it.title.contains(normalizedQuery, ignoreCase = true) ||
                    it.summary.contains(normalizedQuery, ignoreCase = true) ||
                    it.kind.contains(normalizedQuery, ignoreCase = true) ||
                    it.sourceTag.contains(normalizedQuery, ignoreCase = true)
            }
        }
    }

    val matchedEmbeddings = remember(embeddings, normalizedQuery) {
        if (normalizedQuery.isBlank()) {
            embeddings
        } else {
            embeddings.filter {
                it.title.contains(normalizedQuery, ignoreCase = true) ||
                    it.contentPreview.contains(normalizedQuery, ignoreCase = true) ||
                    it.semanticTags.contains(normalizedQuery, ignoreCase = true) ||
                    it.sourceType.contains(normalizedQuery, ignoreCase = true) ||
                    it.clusterCategory.contains(normalizedQuery, ignoreCase = true)
            }
        }
    }

    val matchedAutomations = remember(automations, normalizedQuery) {
        if (normalizedQuery.isBlank()) {
            automations
        } else {
            automations.filter {
                it.title.contains(normalizedQuery, ignoreCase = true) ||
                    it.schedule.contains(normalizedQuery, ignoreCase = true) ||
                    it.agentName.contains(normalizedQuery, ignoreCase = true) ||
                    it.triggerType.contains(normalizedQuery, ignoreCase = true)
            }
        }
    }

    fun showSection(scope: GlobalSearchScope): Boolean =
        activeScope == GlobalSearchScope.ALL || activeScope == scope

    val sectionLimit: (GlobalSearchScope) -> Int = { scope ->
        if (activeScope == scope) {
            Int.MAX_VALUE
        } else if (normalizedQuery.isBlank()) {
            when (scope) {
                GlobalSearchScope.COMMANDS -> 4
                GlobalSearchScope.CHANNELS -> 4
                GlobalSearchScope.TASKS -> 4
                GlobalSearchScope.AGENTS -> 3
                GlobalSearchScope.MEMORY -> 3
                GlobalSearchScope.ARTIFACTS -> 3
                GlobalSearchScope.EMBEDDINGS -> 3
                GlobalSearchScope.AUTOMATIONS -> 3
                GlobalSearchScope.ALL -> 4
            }
        } else {
            6
        }
    }

    val visibleCommands = if (showSection(GlobalSearchScope.COMMANDS)) {
        matchedCommands.take(sectionLimit(GlobalSearchScope.COMMANDS))
    } else emptyList()
    val visibleChannels = if (showSection(GlobalSearchScope.CHANNELS)) {
        matchedChannels.take(sectionLimit(GlobalSearchScope.CHANNELS))
    } else emptyList()
    val visibleTasks = if (showSection(GlobalSearchScope.TASKS)) {
        matchedTasks.take(sectionLimit(GlobalSearchScope.TASKS))
    } else emptyList()
    val visibleAgents = if (showSection(GlobalSearchScope.AGENTS)) {
        matchedAgents.take(sectionLimit(GlobalSearchScope.AGENTS))
    } else emptyList()
    val visibleMemories = if (showSection(GlobalSearchScope.MEMORY)) {
        matchedMemories.take(sectionLimit(GlobalSearchScope.MEMORY))
    } else emptyList()
    val visibleArtifacts = if (showSection(GlobalSearchScope.ARTIFACTS)) {
        matchedArtifacts.take(sectionLimit(GlobalSearchScope.ARTIFACTS))
    } else emptyList()
    val visibleEmbeddings = if (showSection(GlobalSearchScope.EMBEDDINGS)) {
        matchedEmbeddings.take(sectionLimit(GlobalSearchScope.EMBEDDINGS))
    } else emptyList()
    val visibleAutomations = if (showSection(GlobalSearchScope.AUTOMATIONS)) {
        matchedAutomations.take(sectionLimit(GlobalSearchScope.AUTOMATIONS))
    } else emptyList()

    val totalMatches = remember(
        activeScope,
        matchedCommands,
        matchedChannels,
        matchedTasks,
        matchedAgents,
        matchedMemories,
        matchedArtifacts,
        matchedEmbeddings,
        matchedAutomations,
    ) {
        when (activeScope) {
            GlobalSearchScope.ALL -> matchedCommands.size +
                matchedChannels.size +
                matchedTasks.size +
                matchedAgents.size +
                matchedMemories.size +
                matchedArtifacts.size +
                matchedEmbeddings.size +
                matchedAutomations.size
            GlobalSearchScope.COMMANDS -> matchedCommands.size
            GlobalSearchScope.CHANNELS -> matchedChannels.size
            GlobalSearchScope.TASKS -> matchedTasks.size
            GlobalSearchScope.AGENTS -> matchedAgents.size
            GlobalSearchScope.MEMORY -> matchedMemories.size
            GlobalSearchScope.ARTIFACTS -> matchedArtifacts.size
            GlobalSearchScope.EMBEDDINGS -> matchedEmbeddings.size
            GlobalSearchScope.AUTOMATIONS -> matchedAutomations.size
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surfaceCard,
        contentColor = colors.textPrimary,
        tonalElevation = 0.dp,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            BottomSheetDefaults.DragHandle(color = colors.hairlineBorder)
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .heightIn(max = 680.dp)
                .testTag("global_search_sheet"),
        ) {
            // Header row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 8.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Search & Commands",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (normalizedQuery.isBlank()) {
                            "Jump anywhere across your workspace"
                        } else {
                            "$totalMatches ${if (totalMatches == 1) "match" else "matches"} across Dua"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .testTag("global_search_close_button")
                        .semantics { contentDescription = "Close search" },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        tint = colors.textSecondary,
                    )
                }
            }

            // Live Search Input
            DuaSearchField(
                query = query,
                onQueryChange = { query = it },
                placeholder = "Search tasks, channels, memory, or run a command...",
                testTag = "global_search_input",
                inputModifier = Modifier.focusRequester(focusRequester),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            )

            // Instant scope pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlobalSearchScope.entries.forEach { scope ->
                    val count = when (scope) {
                        GlobalSearchScope.ALL -> null
                        GlobalSearchScope.COMMANDS -> matchedCommands.size
                        GlobalSearchScope.CHANNELS -> matchedChannels.size
                        GlobalSearchScope.TASKS -> matchedTasks.size
                        GlobalSearchScope.AGENTS -> matchedAgents.size
                        GlobalSearchScope.MEMORY -> matchedMemories.size
                        GlobalSearchScope.ARTIFACTS -> matchedArtifacts.size
                        GlobalSearchScope.EMBEDDINGS -> matchedEmbeddings.size
                        GlobalSearchScope.AUTOMATIONS -> matchedAutomations.size
                    }
                    val selected = activeScope == scope
                    Surface(
                        onClick = { activeScope = scope },
                        shape = CircleShape,
                        color = if (selected) colors.actionBlack else colors.surfaceMuted.copy(alpha = 0.72f),
                        border = BorderStroke(
                            1.dp,
                            if (selected) colors.actionBlack else colors.hairlineBorder,
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("global_search_scope_${scope.name.lowercase()}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = scope.label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                ),
                                color = if (selected) colors.onAction else colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (count != null && normalizedQuery.isNotBlank() && count > 0) {
                                Text(
                                    text = count.toString(),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (selected) {
                                        colors.onAction.copy(alpha = 0.85f)
                                    } else {
                                        colors.textSecondary
                                    },
                                )
                            }
                        }
                    }
                }
            }

            // Results area
            val hasVisibleResults = visibleCommands.isNotEmpty() ||
                visibleChannels.isNotEmpty() ||
                visibleTasks.isNotEmpty() ||
                visibleAgents.isNotEmpty() ||
                visibleMemories.isNotEmpty() ||
                visibleArtifacts.isNotEmpty() ||
                visibleEmbeddings.isNotEmpty() ||
                visibleAutomations.isNotEmpty()

            AnimatedContent(
                targetState = hasVisibleResults,
                transitionSpec = {
                    if (reduceMotion) {
                        fadeIn(animationSpec = androidx.compose.animation.core.snap()) togetherWith
                            fadeOut(animationSpec = androidx.compose.animation.core.snap())
                    } else {
                        fadeIn() togetherWith fadeOut()
                    }
                },
                label = "global_search_results_state",
                modifier = Modifier.weight(1f, fill = false),
            ) { hasResults ->
                if (!hasResults) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 40.dp)
                            .testTag("global_search_empty_state"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = colors.surfaceMuted,
                            border = BorderStroke(1.dp, colors.hairlineBorder),
                            modifier = Modifier.size(56.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.SearchOff,
                                    contentDescription = null,
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                        }
                        Text(
                            text = if (normalizedQuery.isBlank()) {
                                "Nothing here yet"
                            } else {
                                "No matches for \"$normalizedQuery\""
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "Try a shorter keyword or switch back to All sections.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (activeScope != GlobalSearchScope.ALL) {
                                TextButton(
                                    onClick = { activeScope = GlobalSearchScope.ALL },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Text("Show all", color = colors.accentBrandText)
                                }
                            }
                            if (normalizedQuery.isNotBlank()) {
                                TextButton(
                                    onClick = { query = "" },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Text("Clear search", color = colors.accentBrandText)
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("global_search_results_list"),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        // 1. Quick Commands
                        if (visibleCommands.isNotEmpty()) {
                            item(key = "hdr_commands") {
                                GlobalSearchSectionHeader(
                                    title = "Quick actions",
                                    totalCount = matchedCommands.size,
                                    shownCount = visibleCommands.size,
                                    onShowAll = { activeScope = GlobalSearchScope.COMMANDS },
                                )
                            }
                            items(visibleCommands, key = { it.id }) { cmd ->
                                GlobalSearchRow(
                                    title = cmd.title,
                                    subtitle = cmd.subtitle,
                                    leadingIcon = cmd.icon,
                                    leadingTint = colors.accentBrandText,
                                    leadingBg = colors.accentSoft,
                                    trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                                    onClick = cmd.action,
                                    modifier = Modifier
                                        .then(if (reduceMotion) Modifier else Modifier.animateItem())
                                        .testTag("search_result_${cmd.id}"),
                                )
                            }
                        }

                        // 2. Channels
                        if (visibleChannels.isNotEmpty()) {
                            item(key = "hdr_channels") {
                                GlobalSearchSectionHeader(
                                    title = "Channels",
                                    totalCount = matchedChannels.size,
                                    shownCount = visibleChannels.size,
                                    onShowAll = { activeScope = GlobalSearchScope.CHANNELS },
                                )
                            }
                            items(visibleChannels, key = { "ch_${it.id}" }) { ch ->
                                GlobalSearchRow(
                                    title = ch.name,
                                    subtitle = ch.subtitle.ifBlank {
                                        if (ch.agentName.isNotBlank()) "Led by ${ch.agentName}" else "Workspace channel"
                                    },
                                    leadingContent = {
                                        DuaChannelDuotoneIcon(
                                            iconKey = ch.iconKey.ifBlank { "check" },
                                            colorKey = ch.badgeColor.ifBlank { "blush" },
                                            size = 34.dp,
                                        )
                                    },
                                    badgeText = if (ch.rootChannel) "Main" else null,
                                    onClick = {
                                        onDismiss()
                                        onSelectChannel(ch)
                                    },
                                    modifier = if (reduceMotion) Modifier else Modifier.animateItem(),
                                )
                            }
                        }

                        // 3. Tasks
                        if (visibleTasks.isNotEmpty()) {
                            item(key = "hdr_tasks") {
                                GlobalSearchSectionHeader(
                                    title = "Tasks",
                                    totalCount = matchedTasks.size,
                                    shownCount = visibleTasks.size,
                                    onShowAll = { activeScope = GlobalSearchScope.TASKS },
                                )
                            }
                            items(visibleTasks, key = { "task_${it.id}" }) { task ->
                                val statusEnum = TaskStatus.fromKey(task.status)
                                val priorityEnum = TaskPriority.fromKey(task.priority)
                                val statusMeta = buildString {
                                    append(statusEnum.label)
                                    if (task.channelTag.isNotBlank()) {
                                        append(" · #")
                                        append(task.channelTag.removePrefix("#"))
                                    }
                                    if (task.assignedAgentName.isNotBlank()) {
                                        append(" · ")
                                        append(task.assignedAgentName)
                                    }
                                }
                                GlobalSearchRow(
                                    title = task.title,
                                    subtitle = statusMeta,
                                    leadingContent = {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(colors.surfaceMuted),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            TaskStatusGlyph(status = statusEnum, size = 18.dp)
                                        }
                                    },
                                    badgeText = when (priorityEnum) {
                                        TaskPriority.URGENT -> "Urgent"
                                        TaskPriority.HIGH -> "High"
                                        TaskPriority.CAN_WAIT -> null
                                    },
                                    badgeTint = if (priorityEnum == TaskPriority.URGENT) colors.statusError else colors.statusAmber,
                                    badgeBg = if (priorityEnum == TaskPriority.URGENT) colors.statusErrorBg else colors.statusAmberBg,
                                    onClick = {
                                        onDismiss()
                                        onOpenTask(task)
                                    },
                                    modifier = if (reduceMotion) Modifier else Modifier.animateItem(),
                                )
                            }
                        }

                        // 4. Agents & Teams
                        if (visibleAgents.isNotEmpty()) {
                            item(key = "hdr_agents") {
                                GlobalSearchSectionHeader(
                                    title = "Agents & teams",
                                    totalCount = matchedAgents.size,
                                    shownCount = visibleAgents.size,
                                    onShowAll = { activeScope = GlobalSearchScope.AGENTS },
                                )
                            }
                            items(visibleAgents, key = { "agent_${it.id}" }) { agent ->
                                GlobalSearchRow(
                                    title = agent.name,
                                    subtitle = agent.description.ifBlank {
                                        agent.department.ifBlank {
                                            if (agent.teamAgent) "${agent.memberCount}-member crew" else "Solo specialist"
                                        }
                                    },
                                    leadingIcon = if (agent.teamAgent) Icons.Rounded.Groups else Icons.Outlined.SmartToy,
                                    leadingTint = if (agent.teamAgent) colors.accentBrandText else colors.textPrimary,
                                    leadingBg = if (agent.teamAgent) colors.accentSoft else colors.surfaceMuted,
                                    badgeText = if (agent.teamAgent) "Team" else "Solo",
                                    onClick = {
                                        onDismiss()
                                        onOpenAgent(agent)
                                    },
                                    modifier = if (reduceMotion) Modifier else Modifier.animateItem(),
                                )
                            }
                        }

                        // 5. Memory Space
                        if (visibleMemories.isNotEmpty()) {
                            item(key = "hdr_memory") {
                                GlobalSearchSectionHeader(
                                    title = "Memory space",
                                    totalCount = matchedMemories.size,
                                    shownCount = visibleMemories.size,
                                    onShowAll = { activeScope = GlobalSearchScope.MEMORY },
                                )
                            }
                            items(visibleMemories, key = { "mem_${it.id}" }) { mem ->
                                val kindLabel = MemoryKind.fromKey(mem.kind).label
                                GlobalSearchRow(
                                    title = mem.title,
                                    subtitle = buildString {
                                        append(kindLabel)
                                        if (mem.category.isNotBlank()) {
                                            append(" · ")
                                            append(mem.category)
                                        }
                                        if (mem.body.isNotBlank()) {
                                            append(" · ")
                                            append(mem.body.replace("\n", " ").take(60))
                                        }
                                    },
                                    leadingIcon = if (mem.pinnedContext) Icons.Rounded.PushPin else Icons.Outlined.Psychology,
                                    leadingTint = if (mem.pinnedContext) colors.accentBrandText else colors.textPrimary,
                                    leadingBg = if (mem.pinnedContext) colors.accentSoft else colors.surfaceMuted,
                                    badgeText = if (mem.pinnedContext) "Pinned" else null,
                                    onClick = {
                                        onDismiss()
                                        onOpenMemory(mem)
                                    },
                                    modifier = if (reduceMotion) Modifier else Modifier.animateItem(),
                                )
                            }
                        }

                        // 6. Artifacts
                        if (visibleArtifacts.isNotEmpty()) {
                            item(key = "hdr_artifacts") {
                                GlobalSearchSectionHeader(
                                    title = "Artifacts",
                                    totalCount = matchedArtifacts.size,
                                    shownCount = visibleArtifacts.size,
                                    onShowAll = { activeScope = GlobalSearchScope.ARTIFACTS },
                                )
                            }
                            items(visibleArtifacts, key = { "art_${it.id}" }) { art ->
                                GlobalSearchRow(
                                    title = art.title,
                                    subtitle = buildString {
                                        append(art.kind.ifBlank { "Artifact" })
                                        if (art.sourceTag.isNotBlank()) {
                                            append(" · ")
                                            append(art.sourceTag)
                                        }
                                    },
                                    leadingIcon = if (art.bookmarked) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                                    leadingTint = if (art.bookmarked) colors.accentBrandText else colors.textPrimary,
                                    leadingBg = if (art.bookmarked) colors.accentSoft else colors.surfaceMuted,
                                    badgeText = if (art.bookmarked) "Saved" else null,
                                    onClick = {
                                        onDismiss()
                                        onOpenArtifact(art)
                                    },
                                    modifier = if (reduceMotion) Modifier else Modifier.animateItem(),
                                )
                            }
                        }

                        // 7. Document Embeddings
                        if (visibleEmbeddings.isNotEmpty()) {
                            item(key = "hdr_embeddings") {
                                GlobalSearchSectionHeader(
                                    title = "Indexed docs",
                                    totalCount = matchedEmbeddings.size,
                                    shownCount = visibleEmbeddings.size,
                                    onShowAll = { activeScope = GlobalSearchScope.EMBEDDINGS },
                                )
                            }
                            items(visibleEmbeddings, key = { "emb_${it.id}" }) { emb ->
                                GlobalSearchRow(
                                    title = emb.title,
                                    subtitle = "${emb.sourceType} · ${emb.chunkCount} chunks · ${emb.vectorDimensions}d",
                                    leadingIcon = if (emb.includedInGraph) Icons.Outlined.Hub else Icons.Outlined.Description,
                                    leadingTint = if (emb.includedInGraph) colors.accentBrandText else colors.textPrimary,
                                    leadingBg = if (emb.includedInGraph) colors.accentSoft else colors.surfaceMuted,
                                    badgeText = emb.status.takeIf { it.isNotBlank() },
                                    onClick = {
                                        onDismiss()
                                        onOpenEmbedding(emb)
                                    },
                                    modifier = if (reduceMotion) Modifier else Modifier.animateItem(),
                                )
                            }
                        }

                        // 8. Workflows / Automations
                        if (visibleAutomations.isNotEmpty()) {
                            item(key = "hdr_automations") {
                                GlobalSearchSectionHeader(
                                    title = "Workflows",
                                    totalCount = matchedAutomations.size,
                                    shownCount = visibleAutomations.size,
                                    onShowAll = { activeScope = GlobalSearchScope.AUTOMATIONS },
                                )
                            }
                            items(visibleAutomations, key = { "auto_${it.id}" }) { rule ->
                                GlobalSearchRow(
                                    title = rule.title,
                                    subtitle = buildString {
                                        append(rule.triggerType.replaceFirstChar { it.uppercase() })
                                        if (rule.schedule.isNotBlank()) {
                                            append(" · ")
                                            append(rule.schedule)
                                        }
                                        if (rule.agentName.isNotBlank()) {
                                            append(" · ")
                                            append(rule.agentName)
                                        }
                                    },
                                    leadingIcon = Icons.Outlined.Bolt,
                                    leadingTint = if (rule.enabled) colors.statusSuccess else colors.textSecondary,
                                    leadingBg = if (rule.enabled) colors.statusSuccessBg else colors.surfaceMuted,
                                    badgeText = if (rule.enabled) "Active" else "Paused",
                                    badgeTint = if (rule.enabled) colors.statusSuccess else colors.textSecondary,
                                    badgeBg = if (rule.enabled) colors.statusSuccessBg else colors.surfaceMuted,
                                    onClick = {
                                        onDismiss()
                                        onOpenAutomation(rule)
                                    },
                                    modifier = if (reduceMotion) Modifier else Modifier.animateItem(),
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
private fun GlobalSearchSectionHeader(
    title: String,
    totalCount: Int,
    shownCount: Int,
    onShowAll: () -> Unit,
) {
    val colors = DuaThemeTokens.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp, bottom = 2.dp, start = 4.dp, end = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "${title.uppercase()} ($totalCount)",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (totalCount > shownCount) {
            Text(
                text = "See all",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.accentBrandText,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(role = Role.Button, onClick = onShowAll)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
private fun GlobalSearchRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    leadingTint: Color = DuaThemeTokens.colors.textPrimary,
    leadingBg: Color = DuaThemeTokens.colors.surfaceMuted,
    leadingContent: (@Composable () -> Unit)? = null,
    badgeText: String? = null,
    badgeTint: Color = DuaThemeTokens.colors.textSecondary,
    badgeBg: Color = DuaThemeTokens.colors.surfaceMuted,
    trailingIcon: ImageVector = Icons.Rounded.ChevronRight,
) {
    val colors = DuaThemeTokens.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = colors.canvasBg.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, colors.hairlineBorder.copy(alpha = 0.7f)),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (leadingContent != null) {
                leadingContent()
            } else if (leadingIcon != null) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(leadingBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = leadingTint,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (!badgeText.isNullOrBlank()) {
                Surface(
                    shape = CircleShape,
                    color = badgeBg,
                    modifier = Modifier.widthIn(max = 92.dp),
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = badgeTint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
            Icon(
                imageVector = trailingIcon,
                contentDescription = null,
                tint = colors.textSecondary.copy(alpha = 0.7f),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
