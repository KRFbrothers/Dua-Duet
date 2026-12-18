package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Channel
import com.example.data.CustomAgent
import com.example.data.SpaceArtifact
import com.example.data.TaskPriority
import com.example.data.TaskStatus
import com.example.data.WorkspaceTask
import com.example.ui.components.DuaChannelColorSwatch
import com.example.ui.components.DuaChannelDuotoneIcon
import com.example.ui.components.DuaSearchField
import com.example.ui.theme.AnthropicSerifFontFamily
import com.example.ui.theme.DuaThemeTokens
import com.example.ui.theme.OnAccentWhite
import com.example.viewmodel.TaskExecutionUiState

private enum class HubTaskFilter(val label: String) {
    CAN_WAIT("Can wait"),
    NEEDS_INPUT("Needs input"),
    READY_FOR_REVIEW("Ready for review"),
    ALL("All tasks"),
}

@Composable
fun ChannelHubScreen(
    channel: Channel,
    tasks: List<WorkspaceTask>,
    artifacts: List<SpaceArtifact>,
    agents: List<CustomAgent>,
    allChannels: List<Channel>,
    enabledPlugins: Set<String>,
    onBack: () -> Unit,
    onTogglePlugin: (String) -> Unit,
    onUpdateChannel: (name: String, subtitle: String, colorKey: String, iconKey: String) -> Unit,
    onArchiveChannel: () -> Unit,
    onCycleTaskStatus: (WorkspaceTask, String) -> Unit,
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
    ) -> Unit,
    onDeleteTask: (WorkspaceTask) -> Unit,
    onReplyToTask: (WorkspaceTask, String) -> Unit,
    onOpenTasks: () -> Unit,
    onOpenSpace: () -> Unit,
    onAskInChannel: (String) -> Unit,
    taskExecutionState: TaskExecutionUiState = TaskExecutionUiState(),
    onRunTask: (WorkspaceTask, String) -> Unit = { _, _ -> },
    onStopTaskRun: (String) -> Unit = {},
    onSaveDeliverableToSpace: (WorkspaceTask) -> Unit = {},
) {
    BackHandler(onBack = onBack)

    val colors = DuaThemeTokens.colors
    val listState = rememberLazyListState()
    val showCollapsedTitle by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 140
        }
    }

    var searchOpen by rememberSaveable(channel.id) { mutableStateOf(false) }
    var searchQuery by rememberSaveable(channel.id) { mutableStateOf("") }
    var taskFilter by rememberSaveable(channel.id) { mutableStateOf(HubTaskFilter.CAN_WAIT) }
    var filterMenuExpanded by remember { mutableStateOf(false) }

    var showEditChannelDialog by remember { mutableStateOf(false) }
    var showInstructionsDialog by remember { mutableStateOf(false) }
    var showPluginsSheet by remember { mutableStateOf(false) }
    var showArchiveConfirm by remember { mutableStateOf(false) }
    var selectedTaskForView by remember { mutableStateOf<WorkspaceTask?>(null) }
    var selectedTaskForFullEdit by remember { mutableStateOf<WorkspaceTask?>(null) }
    var selectedArtifact by remember { mutableStateOf<SpaceArtifact?>(null) }
    var askDraft by rememberSaveable(channel.id) { mutableStateOf("") }

    val channelTasks = remember(tasks, channel, searchQuery) {
        val scoped = if (channel.rootChannel) {
            tasks
        } else {
            val matched = tasks.filter {
                it.channelId == channel.id ||
                    it.channelTag.equals(channel.name, ignoreCase = true)
            }
            matched.ifEmpty { tasks }
        }
        val q = searchQuery.trim()
        if (q.isBlank()) scoped else {
            scoped.filter {
                it.title.contains(q, ignoreCase = true) ||
                    it.summary.contains(q, ignoreCase = true)
            }
        }
    }

    val filteredTasks = remember(channelTasks, taskFilter) {
        val matching = when (taskFilter) {
            HubTaskFilter.CAN_WAIT -> channelTasks.filter {
                !it.completed && TaskPriority.fromKey(it.priority) == TaskPriority.CAN_WAIT
            }
            HubTaskFilter.NEEDS_INPUT -> channelTasks.filter {
                TaskStatus.fromKey(it.status) == TaskStatus.NEEDS_INPUT
            }
            HubTaskFilter.READY_FOR_REVIEW -> channelTasks.filter {
                TaskStatus.fromKey(it.status) == TaskStatus.READY_FOR_REVIEW
            }
            HubTaskFilter.ALL -> channelTasks
        }
        matching.ifEmpty { channelTasks.filter { !it.completed }.ifEmpty { channelTasks } }
    }

    val channelArtifacts = remember(artifacts, channel, searchQuery) {
        val scoped = if (channel.rootChannel) {
            artifacts
        } else {
            val matched = artifacts.filter {
                it.sourceTag.contains(channel.name, ignoreCase = true) ||
                    it.title.contains(channel.name, ignoreCase = true) ||
                    it.summary.contains(channel.name, ignoreCase = true)
            }
            matched.ifEmpty { artifacts }
        }
        val q = searchQuery.trim()
        if (q.isBlank()) scoped else {
            scoped.filter {
                it.title.contains(q, ignoreCase = true) ||
                    it.summary.contains(q, ignoreCase = true)
            }
        }
    }

    val swatch = remember(channel.badgeColor) { DuaChannelColorSwatch.fromKey(channel.badgeColor) }
    val heroFill = if (colors.isDark) swatch.fillDark else swatch.fillLight
    val statusTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBg)
            .imePadding()
            .testTag("channel_hub_screen"),
    ) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = statusTopPadding + 74.dp,
                bottom = navBottomPadding + 148.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter),
        ) {
            if (searchOpen) {
                item(key = "hub_search") {
                    DuaSearchField(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholder = "Search tasks and deliverables in #${channel.name}",
                        testTag = "channel_hub_search_input",
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            // Hero Header: 76dp tinted icon + 48dp edit pencil badge + Title + Purpose
            item(key = "hub_hero") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier.size(92.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(CircleShape)
                                .background(heroFill.copy(alpha = 0.55f))
                                .border(1.dp, colors.hairlineBorder, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            DuaChannelDuotoneIcon(
                                iconKey = channel.iconKey.ifBlank { "check" },
                                colorKey = channel.badgeColor.ifBlank { "blush" },
                                size = 40.dp,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(role = Role.Button) { showEditChannelDialog = true }
                                .testTag("channel_hub_edit_button")
                                .semantics { contentDescription = "Edit channel icon and details" },
                            contentAlignment = Alignment.BottomEnd,
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = colors.surfaceCard,
                                border = BorderStroke(1.dp, colors.hairlineBorder),
                                shadowElevation = 3.dp,
                                modifier = Modifier
                                    .padding(4.dp)
                                    .size(28.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = null,
                                        tint = colors.textPrimary,
                                        modifier = Modifier.size(15.dp),
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = channel.name,
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("channel_hub_title"),
                    )

                    Text(
                        text = channel.subtitle.ifBlank {
                            "Tap the pencil icon to add purpose and context for #${channel.name}."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.widthIn(max = 320.dp),
                    )
                }
            }

            // Tasks Section
            item(key = "hub_tasks_section") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box {
                            Row(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(role = Role.Button) { filterMenuExpanded = true }
                                    .padding(horizontal = 4.dp, vertical = 6.dp)
                                    .testTag("channel_hub_task_filter_button"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "${taskFilter.label} · ${filteredTasks.size}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.textPrimary,
                                )
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = "Filter channel tasks",
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }

                            DropdownMenu(
                                expanded = filterMenuExpanded,
                                onDismissRequest = { filterMenuExpanded = false },
                            ) {
                                HubTaskFilter.entries.forEach { option ->
                                    DropdownMenuItem(
                                        text = { Text(option.label) },
                                        onClick = {
                                            taskFilter = option
                                            filterMenuExpanded = false
                                        },
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(role = Role.Button, onClick = onOpenTasks)
                                .padding(horizontal = 6.dp, vertical = 6.dp)
                                .testTag("channel_hub_all_tasks_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = "All tasks",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.textSecondary,
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    if (filteredTasks.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = colors.surfaceMuted,
                            border = BorderStroke(1.dp, colors.hairlineBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "No tasks queued in #${channel.name} yet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                                modifier = Modifier.padding(16.dp),
                            )
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = colors.surfaceCard,
                            border = BorderStroke(1.dp, colors.hairlineBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column {
                                val visibleTasks = filteredTasks.take(4)
                                visibleTasks.forEachIndexed { index, task ->
                                    val isRunning = task.id in taskExecutionState.runningTaskIds
                                    val activeStep = taskExecutionState.activeStepLabelByTaskId[task.id].orEmpty()
                                    HubTaskRow(
                                        task = task,
                                        isRunning = isRunning,
                                        activeStepLabel = activeStep,
                                        onRunTask = { onRunTask(task, "") },
                                        onStopRun = { onStopTaskRun(task.id) },
                                        onCycleStatus = {
                                            val nextStatus = when (TaskStatus.fromKey(task.status)) {
                                                TaskStatus.NEEDS_INPUT -> TaskStatus.WORKING.key
                                                TaskStatus.WORKING -> TaskStatus.READY_FOR_REVIEW.key
                                                TaskStatus.READY_FOR_REVIEW -> TaskStatus.COMPLETED.key
                                                TaskStatus.ON_HOLD -> TaskStatus.NEEDS_INPUT.key
                                                TaskStatus.COMPLETED -> TaskStatus.READY_FOR_REVIEW.key
                                            }
                                            onCycleTaskStatus(task, nextStatus)
                                        },
                                        onClick = { selectedTaskForView = task },
                                    )
                                    if (index < visibleTasks.lastIndex) {
                                        HorizontalDivider(color = colors.hairlineBorder, thickness = 0.75.dp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Made Here Deliverable Carousel
            item(key = "hub_made_here_section") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Made here",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary,
                        )
                        Row(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(role = Role.Button, onClick = onOpenSpace)
                                .padding(horizontal = 6.dp, vertical = 6.dp)
                                .testTag("channel_hub_see_all_artifacts"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = "See all ${channelArtifacts.size}",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.textSecondary,
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    if (channelArtifacts.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = colors.surfaceMuted,
                            border = BorderStroke(1.dp, colors.hairlineBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "Deliverables created in #${channel.name} will appear here.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                                modifier = Modifier.padding(16.dp),
                            )
                        }
                    } else {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(channelArtifacts.take(8), key = { it.id }) { artifact ->
                                Surface(
                                    onClick = { selectedArtifact = artifact },
                                    shape = RoundedCornerShape(20.dp),
                                    color = colors.surfaceCard,
                                    border = BorderStroke(1.dp, colors.hairlineBorder),
                                    modifier = Modifier
                                        .width(214.dp)
                                        .testTag("channel_hub_artifact_${artifact.id}"),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Description,
                                                contentDescription = null,
                                                tint = colors.accentBrandText,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Text(
                                                text = artifact.kind,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.accentBrandText,
                                                maxLines = 1,
                                            )
                                        }
                                        Text(
                                            text = artifact.title,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontFamily = AnthropicSerifFontFamily,
                                                fontWeight = FontWeight.Medium,
                                            ),
                                            color = colors.textPrimary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = artifact.summary.ifBlank { artifact.sourceTag },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Channel Settings Group Card: Instructions, Plugins, Archive channel
            item(key = "hub_settings_group") {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = colors.surfaceCard,
                    border = BorderStroke(1.dp, colors.hairlineBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        HubSettingsRow(
                            icon = Icons.Outlined.Tune,
                            title = "Instructions",
                            trailingBadge = if (channel.subtitle.isNotBlank()) "Set" else null,
                            onClick = { showInstructionsDialog = true },
                            testTag = "channel_hub_instructions_row",
                        )
                        HorizontalDivider(color = colors.hairlineBorder, thickness = 0.75.dp)
                        HubSettingsRow(
                            icon = Icons.Outlined.Extension,
                            title = "Plugins",
                            trailingBadge = "${enabledPlugins.size} active",
                            onClick = { showPluginsSheet = true },
                            testTag = "channel_hub_plugins_row",
                        )
                        if (!channel.rootChannel) {
                            HorizontalDivider(color = colors.hairlineBorder, thickness = 0.75.dp)
                            HubSettingsRow(
                                icon = Icons.Outlined.Archive,
                                title = "Archive channel",
                                isDestructive = true,
                                onClick = { showArchiveConfirm = true },
                                testTag = "channel_hub_archive_row",
                            )
                        }
                    }
                }
            }
        }

        // Collapsing Floating Top Header
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            colors.canvasBg,
                            colors.canvasBg.copy(alpha = 0.90f),
                            Color.Transparent,
                        )
                    )
                )
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .align(Alignment.Center),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    onClick = onBack,
                    shape = CircleShape,
                    color = colors.chromeGlass,
                    border = BorderStroke(1.dp, colors.hairlineBorder),
                    shadowElevation = 3.dp,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("channel_hub_back_button")
                        .semantics { contentDescription = "Back to channel chat" },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = null,
                            tint = colors.textPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                AnimatedVisibility(
                    visible = showCollapsedTitle,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colors.chromeGlass,
                        border = BorderStroke(1.dp, colors.hairlineBorder),
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .height(48.dp)
                            .widthIn(max = 200.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            DuaChannelDuotoneIcon(
                                iconKey = channel.iconKey.ifBlank { "check" },
                                colorKey = channel.badgeColor.ifBlank { "blush" },
                                size = 20.dp,
                            )
                            Text(
                                text = channel.name,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                Surface(
                    onClick = {
                        searchOpen = !searchOpen
                        if (!searchOpen) searchQuery = ""
                    },
                    shape = CircleShape,
                    color = colors.chromeGlass,
                    border = BorderStroke(1.dp, colors.hairlineBorder),
                    shadowElevation = 3.dp,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("channel_hub_search_toggle")
                        .semantics { contentDescription = "Search inside channel" },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (searchOpen) Icons.Rounded.Close else Icons.Rounded.Search,
                            contentDescription = null,
                            tint = colors.textPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }

        // Bottom Ask Channel Dock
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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("What's still open?", "What changed recently?").forEach { suggestion ->
                    Surface(
                        onClick = { onAskInChannel(suggestion) },
                        shape = CircleShape,
                        color = colors.surfaceCard,
                        border = BorderStroke(1.dp, colors.hairlineBorder),
                        shadowElevation = 2.dp,
                        modifier = Modifier.height(48.dp),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = suggestion,
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.textPrimary,
                            )
                        }
                    }
                }
            }

            Surface(
                shape = CircleShape,
                color = colors.chromeGlass,
                border = BorderStroke(1.dp, colors.hairlineBorder),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .height(56.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (askDraft.isEmpty()) {
                            Text(
                                text = "Ask about #${channel.name}",
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        BasicTextField(
                            value = askDraft,
                            onValueChange = { askDraft = it },
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.textPrimary),
                            cursorBrush = SolidColor(colors.accentPrimary),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(
                                onSend = {
                                    if (askDraft.isNotBlank()) {
                                        val msg = askDraft.trim()
                                        askDraft = ""
                                        onAskInChannel(msg)
                                    }
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("channel_hub_ask_input"),
                        )
                    }

                    val canSend = askDraft.isNotBlank()
                    Surface(
                        onClick = {
                            if (canSend) {
                                val msg = askDraft.trim()
                                askDraft = ""
                                onAskInChannel(msg)
                            } else {
                                onBack()
                            }
                        },
                        shape = CircleShape,
                        color = if (canSend) colors.accentPrimary else colors.surfaceMuted,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("channel_hub_ask_send_button")
                            .semantics {
                                contentDescription = if (canSend) "Send message to channel" else "Open channel chat"
                            },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (canSend) {
                                    Icons.AutoMirrored.Rounded.Send
                                } else {
                                    Icons.Outlined.ChatBubbleOutline
                                },
                                contentDescription = null,
                                tint = if (canSend) colors.onAccentPrimary else colors.textPrimary,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                }
            }
            }
        }
    }

    if (showEditChannelDialog) {
        EditChannelDialog(
            channel = channel,
            onDismiss = { showEditChannelDialog = false },
            onSave = { name, subtitle, colorKey, iconKey ->
                showEditChannelDialog = false
                onUpdateChannel(name, subtitle, colorKey, iconKey)
            },
        )
    }

    if (showInstructionsDialog) {
        ChannelInstructionsDialog(
            channelName = channel.name,
            initialInstructions = channel.subtitle,
            onDismiss = { showInstructionsDialog = false },
            onSave = { updatedInstructions ->
                showInstructionsDialog = false
                onUpdateChannel(
                    channel.name,
                    updatedInstructions,
                    channel.badgeColor.ifBlank { "blush" },
                    channel.iconKey.ifBlank { "check" },
                )
            },
        )
    }

    if (showPluginsSheet) {
        ChannelPluginsBottomSheet(
            channelName = channel.name,
            enabledPlugins = enabledPlugins,
            onTogglePlugin = onTogglePlugin,
            onDismiss = { showPluginsSheet = false },
        )
    }

    if (showArchiveConfirm) {
        AlertDialog(
            onDismissRequest = { showArchiveConfirm = false },
            title = { Text("Archive #${channel.name}?") },
            text = {
                Text(
                    "This removes the channel from your workspace drawer and returns you to Everything.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showArchiveConfirm = false
                        onArchiveChannel()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.statusError,
                        contentColor = if (colors.isDark) colors.canvasBg else OnAccentWhite,
                    ),
                ) {
                    Text("Archive")
                }
            },
            dismissButton = {
                TextButton(onClick = { showArchiveConfirm = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    selectedArtifact?.let { artifact ->
        ChannelArtifactPreviewSheet(
            artifact = artifact,
            onAskInChat = { prompt ->
                selectedArtifact = null
                onAskInChannel(prompt)
            },
            onDismiss = { selectedArtifact = null },
        )
    }

    selectedTaskForView?.let { task ->
        val freshTask = tasks.firstOrNull { it.id == task.id } ?: task
        val isRunning = freshTask.id in taskExecutionState.runningTaskIds
        val activeStep = taskExecutionState.activeStepLabelByTaskId[freshTask.id].orEmpty()
        val liveSteps = taskExecutionState.stepsByTaskId[freshTask.id].orEmpty()
        val execError = taskExecutionState.errorByTaskId[freshTask.id]
        TaskDetailViewSheet(
            task = freshTask,
            isRunning = isRunning,
            activeStepLabel = activeStep,
            liveSteps = liveSteps,
            executionError = execError,
            onRunWithAgent = { onRunTask(freshTask, "") },
            onStopRun = { onStopTaskRun(freshTask.id) },
            onSaveDeliverableToSpace = { onSaveDeliverableToSpace(freshTask) },
            onCycleStatus = { nextStatus -> onCycleTaskStatus(freshTask, nextStatus) },
            onOpenEditSheet = {
                selectedTaskForView = null
                selectedTaskForFullEdit = freshTask
            },
            onDelete = {
                selectedTaskForView = null
                onDeleteTask(freshTask)
            },
            onReplyToTask = { reply ->
                onRunTask(freshTask, reply)
            },
            onDismiss = { selectedTaskForView = null },
        )
    }

    selectedTaskForFullEdit?.let { activeTask ->
        TaskDetailBottomSheet(
            task = activeTask,
            channels = allChannels,
            agents = agents,
            onSave = { title, summary, status, priority, chId, chTag, agentName, isTeam ->
                selectedTaskForFullEdit = null
                onUpdateTask(activeTask, title, summary, status, priority, chId, chTag, agentName, isTeam)
            },
            onOpenChannel = { selectedTaskForFullEdit = null },
            onDispatchToAgent = { _, goal ->
                selectedTaskForFullEdit = null
                onReplyToTask(activeTask, goal)
            },
            onDelete = {
                selectedTaskForFullEdit = null
                onDeleteTask(activeTask)
            },
            onDismiss = { selectedTaskForFullEdit = null },
        )
    }
}

@Composable
private fun HubTaskRow(
    task: WorkspaceTask,
    isRunning: Boolean = false,
    activeStepLabel: String = "",
    onRunTask: () -> Unit = {},
    onStopRun: () -> Unit = {},
    onCycleStatus: () -> Unit,
    onClick: () -> Unit,
) {
    val colors = DuaThemeTokens.colors
    val status = TaskStatus.fromKey(task.status)
    val isCompleted = status == TaskStatus.COMPLETED
    val ageLabel = remember(task.updatedAt, task.createdAt) {
        val ts = task.updatedAt ?: task.createdAt
        if (ts == null) {
            "now"
        } else {
            val diffMs = (System.currentTimeMillis() - ts.toDate().time).coerceAtLeast(0L)
            val days = diffMs / 86_400_000L
            val hours = diffMs / 3_600_000L
            when {
                days >= 1 -> "${days}d"
                hours >= 1 -> "${hours}h"
                else -> "now"
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("channel_hub_task_${task.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onCycleStatus)
                .semantics { contentDescription = "Toggle status for ${task.title}" },
            contentAlignment = Alignment.Center,
        ) {
            TaskStatusGlyph(status = status, size = 20.dp)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = task.title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val subtitle = if (isRunning && activeStepLabel.isNotBlank()) {
                activeStepLabel
            } else {
                task.assignedAgentName.ifBlank { task.summary }
            }
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isRunning) colors.accentBrandText else colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Text(
            text = ageLabel,
            style = MaterialTheme.typography.labelMedium,
            color = colors.textSecondary,
        )
        if (!isCompleted) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(if (isRunning) colors.statusErrorBg else colors.accentSoft)
                    .clickable(role = Role.Button) {
                        if (isRunning) onStopRun() else onRunTask()
                    }
                    .testTag("channel_hub_task_run_${task.id}")
                    .semantics {
                        contentDescription = if (isRunning) {
                            "Stop agent run on ${task.title}"
                        } else {
                            "Run ${task.assignedAgentName.ifBlank { "Dua agent" }} on ${task.title}"
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                if (isRunning) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = colors.statusError,
                        strokeWidth = 2.dp,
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
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun HubSettingsRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    trailingBadge: String? = null,
    isDestructive: Boolean = false,
    onClick: () -> Unit,
    testTag: String,
) {
    val colors = DuaThemeTokens.colors
    val tint = if (isDestructive) colors.statusError else colors.textPrimary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isDestructive) colors.statusError else colors.textSecondary,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
            color = tint,
            modifier = Modifier.weight(1f),
        )
        if (!trailingBadge.isNullOrBlank()) {
            Surface(
                shape = CircleShape,
                color = colors.surfaceMuted,
            ) {
                Text(
                    text = trailingBadge,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
        if (!isDestructive) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
