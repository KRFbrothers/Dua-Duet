package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Channel
import com.example.data.CustomAgent
import com.example.data.TaskPriority
import com.example.data.TaskStatus
import com.example.data.WorkspaceTask
import com.example.ui.components.BottomNavTab
import com.example.ui.components.DuaAlert
import com.example.ui.components.DuaBottomNavigation
import com.example.ui.components.DuaSearchField
import com.example.ui.components.DuaTone
import com.example.ui.theme.DuaThemeTokens
import com.example.ui.theme.TileInk
import com.example.ui.theme.TileMint
import com.example.viewmodel.DataUiState
import com.example.viewmodel.TaskExecutionUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val DEFAULT_ACTIVE_STATUSES = setOf(
    TaskStatus.NEEDS_INPUT,
    TaskStatus.READY_FOR_REVIEW,
    TaskStatus.WORKING,
    TaskStatus.ON_HOLD,
)

private val ALL_TASK_PRIORITIES = TaskPriority.entries.toSet()

private data class TaskSection(
    val key: String,
    val title: String,
    val tasks: List<WorkspaceTask>,
)

private data class CompletedTaskFeedback(
    val task: WorkspaceTask,
    val previousStatus: String,
)

@Composable
fun TasksScreen(
    userInitial: String,
    channels: List<Channel>,
    agents: List<CustomAgent>,
    tasksState: DataUiState<List<WorkspaceTask>>,
    onOpenDrawer: () -> Unit,
    onOpenSpace: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenChat: () -> Unit,
    onOpenChannel: (String) -> Unit,
    onDispatchToAgent: (CustomAgent, String) -> Unit,
    onOpenAgents: () -> Unit,
    onCreateTask: (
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
    ) -> Unit,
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
    onCycleTaskStatus: (WorkspaceTask, String) -> Unit,
    onDeleteTask: (WorkspaceTask) -> Unit,
    taskExecutionState: TaskExecutionUiState = TaskExecutionUiState(),
    onRunTask: (WorkspaceTask, String) -> Unit = { _, _ -> },
    onStopTaskRun: (String) -> Unit = {},
    onSaveDeliverableToSpace: (WorkspaceTask) -> Unit = {},
    onOpenGlobalSearch: () -> Unit = {},
) {
    val colors = DuaThemeTokens.colors
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var selectedChannelId by rememberSaveable { mutableStateOf<String?>(null) }
    var sortOption by remember { mutableStateOf(TaskSortOption.PRIORITY) }
    var selectedPriorities by remember { mutableStateOf(ALL_TASK_PRIORITIES) }
    var selectedStatuses by remember { mutableStateOf(DEFAULT_ACTIVE_STATUSES) }
    var showChannelDropdown by remember { mutableStateOf(false) }
    var showFilterDropdown by remember { mutableStateOf(false) }
    var showSearchBar by remember { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var newTaskDraft by rememberSaveable { mutableStateOf("") }
    var showCreateSheet by remember { mutableStateOf(false) }
    var viewingTask by remember { mutableStateOf<WorkspaceTask?>(null) }
    var editingTask by remember { mutableStateOf<WorkspaceTask?>(null) }
    var collapsedSectionKeys by remember { mutableStateOf(setOf("completed")) }
    var justCompletedHoldIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var completedFeedback by remember { mutableStateOf<CompletedTaskFeedback?>(null) }

    LaunchedEffect(completedFeedback) {
        val current = completedFeedback ?: return@LaunchedEffect
        delay(3200L)
        if (completedFeedback == current) {
            completedFeedback = null
        }
    }

    val handleStatusTransition: (WorkspaceTask, String) -> Unit = { task, nextStatus ->
        val wasCompleted = TaskStatus.fromKey(task.status) == TaskStatus.COMPLETED
        val becomingCompleted = TaskStatus.fromKey(nextStatus) == TaskStatus.COMPLETED
        if (!wasCompleted && becomingCompleted) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            completedFeedback = CompletedTaskFeedback(task = task, previousStatus = task.status)
            if (TaskStatus.COMPLETED !in selectedStatuses) {
                justCompletedHoldIds = justCompletedHoldIds + task.id
                scope.launch {
                    delay(900L)
                    justCompletedHoldIds = justCompletedHoldIds - task.id
                }
            }
        } else if (wasCompleted && !becomingCompleted) {
            justCompletedHoldIds = justCompletedHoldIds - task.id
            if (completedFeedback?.task?.id == task.id) {
                completedFeedback = null
            }
        }
        onCycleTaskStatus(task, nextStatus)
    }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull().orEmpty()
            if (spoken.isNotBlank()) {
                newTaskDraft = if (newTaskDraft.isBlank()) spoken else "$newTaskDraft $spoken"
            }
        }
    }

    val launchVoiceTaskInput = {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Dictate task")
        }
        if (intent.resolveActivity(context.packageManager) != null) {
            speechLauncher.launch(intent)
        }
    }

    val selectedChannel = remember(channels, selectedChannelId) {
        channels.firstOrNull { it.id == selectedChannelId }
    }
    val isCustomStatusFilter = selectedStatuses != DEFAULT_ACTIVE_STATUSES
    val isCustomPriorityFilter = selectedPriorities != ALL_TASK_PRIORITIES
    val hasActiveCustomFilter = sortOption != TaskSortOption.PRIORITY ||
        isCustomStatusFilter ||
        isCustomPriorityFilter ||
        selectedChannelId != null

    val resetAllFilters = {
        sortOption = TaskSortOption.PRIORITY
        selectedPriorities = ALL_TASK_PRIORITIES
        selectedStatuses = DEFAULT_ACTIVE_STATUSES
        selectedChannelId = null
        searchQuery = ""
    }

    val cycleSortOption = {
        val entries = TaskSortOption.entries
        val nextIdx = (entries.indexOf(sortOption) + 1) % entries.size
        sortOption = entries[nextIdx]
    }

    val quickTogglePriority: (TaskPriority) -> Unit = { priority ->
        selectedPriorities = if (selectedPriorities == ALL_TASK_PRIORITIES) {
            setOf(priority)
        } else if (priority in selectedPriorities) {
            (selectedPriorities - priority).ifEmpty { ALL_TASK_PRIORITIES }
        } else {
            selectedPriorities + priority
        }
    }

    val quickToggleStatus: (TaskStatus) -> Unit = { status ->
        selectedStatuses = if (selectedStatuses == DEFAULT_ACTIVE_STATUSES) {
            setOf(status)
        } else if (status in selectedStatuses) {
            (selectedStatuses - status).ifEmpty { DEFAULT_ACTIVE_STATUSES }
        } else {
            selectedStatuses + status
        }
    }

    val dropdownTogglePriority: (TaskPriority) -> Unit = { priority ->
        selectedPriorities = if (priority in selectedPriorities) {
            (selectedPriorities - priority).ifEmpty { ALL_TASK_PRIORITIES }
        } else {
            selectedPriorities + priority
        }
    }

    val dropdownToggleStatus: (TaskStatus) -> Unit = { status ->
        selectedStatuses = if (status in selectedStatuses) {
            selectedStatuses - status
        } else {
            selectedStatuses + status
        }
    }

    val allTasks = (tasksState as? DataUiState.Success)?.data.orEmpty()
    val filteredTasks = remember(
        allTasks,
        selectedChannelId,
        selectedChannel,
        selectedPriorities,
        selectedStatuses,
        justCompletedHoldIds,
        searchQuery,
        sortOption,
    ) {
        allTasks
            .filter { task ->
                val channelMatch = selectedChannelId == null ||
                    task.channelId == selectedChannelId ||
                    (selectedChannel != null && task.channelTag.equals(selectedChannel.name, ignoreCase = true))
                val priorityEnum = TaskPriority.fromKey(task.priority)
                val statusEnum = TaskStatus.fromKey(task.status)
                val statusMatch = (statusEnum in selectedStatuses) || (task.id in justCompletedHoldIds)
                val queryMatch = searchQuery.isBlank() ||
                    task.title.contains(searchQuery, ignoreCase = true) ||
                    task.summary.contains(searchQuery, ignoreCase = true) ||
                    task.channelTag.contains(searchQuery, ignoreCase = true) ||
                    task.assignedAgentName.contains(searchQuery, ignoreCase = true) ||
                    task.attachmentTitle.contains(searchQuery, ignoreCase = true)
                channelMatch && (priorityEnum in selectedPriorities) && statusMatch && queryMatch
            }
            .let { list ->
                when (sortOption) {
                    TaskSortOption.RECENT -> {
                        list.sortedByDescending { (it.updatedAt ?: it.createdAt)?.toDate()?.time ?: 0L }
                    }
                    TaskSortOption.STATUS -> {
                        list.sortedWith(
                            compareBy<WorkspaceTask> { statusRank(it.status) }
                                .thenBy { priorityRank(it.priority) }
                                .thenByDescending { (it.updatedAt ?: it.createdAt)?.toDate()?.time ?: 0L }
                        )
                    }
                    TaskSortOption.PRIORITY -> {
                        list.sortedWith(
                            compareBy<WorkspaceTask> { priorityRank(it.priority) }
                                .thenBy { statusRank(it.status) }
                                .thenByDescending { (it.updatedAt ?: it.createdAt)?.toDate()?.time ?: 0L }
                        )
                    }
                }
            }
    }

    val taskSections = remember(filteredTasks, sortOption, justCompletedHoldIds) {
        buildTaskSections(filteredTasks, sortOption, justCompletedHoldIds)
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
            // Top Floating Header: [Menu Orb]   Tasks   [Grid | Avatar]
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    onClick = onOpenDrawer,
                    shape = CircleShape,
                    color = colors.chromeGlass,
                    border = BorderStroke(1.dp, colors.hairlineBorder),
                    shadowElevation = 3.dp,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("tasks_menu_button")
                        .semantics { contentDescription = "Open channels drawer" },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Menu,
                            contentDescription = null,
                            tint = colors.textPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Text(
                    text = "Tasks",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                    modifier = Modifier.testTag("tasks_screen_title"),
                )

                Surface(
                    shape = CircleShape,
                    color = colors.chromeGlass,
                    border = BorderStroke(1.dp, colors.hairlineBorder),
                    shadowElevation = 3.dp,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(role = Role.Button, onClick = onOpenGlobalSearch)
                                .testTag("tasks_global_search_button")
                                .semantics { contentDescription = "Search workspace and commands" },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = colors.textPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(role = Role.Button, onClick = onOpenSpace)
                                .testTag("tasks_space_button")
                                .semantics { contentDescription = "Open Space" },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.GridView,
                                contentDescription = null,
                                tint = colors.textPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(role = Role.Button, onClick = onOpenSettings)
                                .testTag("tasks_profile_button")
                                .semantics { contentDescription = "Open Settings and Profile" },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(TileMint)
                                    .border(1.dp, colors.hairlineBorder, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = userInitial.take(1).uppercase().ifBlank { "D" },
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = TileInk,
                                )
                            }
                        }
                    }
                }
            }

            // Sub-header: Channel selector dropdown + Search & Filter triggers
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box {
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showChannelDropdown = true }
                            .testTag("tasks_channel_dropdown_trigger")
                            .padding(horizontal = 4.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = selectedChannel?.name ?: "All channels",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Medium),
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Select channel",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    ChannelScopeDropdown(
                        expanded = showChannelDropdown,
                        channels = channels,
                        selectedChannelId = selectedChannelId,
                        onSelectChannelId = { selectedChannelId = it },
                        onDismiss = { showChannelDropdown = false },
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(role = Role.Button) {
                                showSearchBar = !showSearchBar
                                if (!showSearchBar) searchQuery = ""
                            }
                            .testTag("tasks_search_toggle_button")
                            .semantics { contentDescription = "Search tasks" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (showSearchBar) Icons.Rounded.Close else Icons.Rounded.Search,
                            contentDescription = null,
                            tint = colors.textPrimary,
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    Box {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(role = Role.Button) { showFilterDropdown = true }
                                .testTag("tasks_filter_dropdown_trigger")
                                .semantics { contentDescription = "Sort and filter tasks" },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FilterList,
                                contentDescription = null,
                                tint = colors.textPrimary,
                                modifier = Modifier.size(22.dp),
                            )
                            if (hasActiveCustomFilter) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 10.dp, end = 10.dp)
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(colors.accentPrimary),
                                )
                            }
                        }

                        SortAndStatusDropdown(
                            expanded = showFilterDropdown,
                            sortOption = sortOption,
                            selectedPriorities = selectedPriorities,
                            selectedStatuses = selectedStatuses,
                            onSelectSort = { sortOption = it },
                            onTogglePriority = dropdownTogglePriority,
                            onToggleStatus = dropdownToggleStatus,
                            onResetDefaults = resetAllFilters,
                            onDismiss = { showFilterDropdown = false },
                        )
                    }
                }
            }

            // On-screen Quick Sort, Priority & Status Tag Filter Chips
            TaskFilterChipsBar(
                sortOption = sortOption,
                selectedPriorities = selectedPriorities,
                selectedStatuses = selectedStatuses,
                isCustomStatusFilter = isCustomStatusFilter,
                hasActiveCustomFilter = hasActiveCustomFilter,
                onCycleSort = cycleSortOption,
                onQuickTogglePriority = quickTogglePriority,
                onQuickToggleStatus = quickToggleStatus,
                onResetDefaults = resetAllFilters,
            )

            AnimatedVisibility(visible = showSearchBar) {
                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                    DuaSearchField(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholder = "Search tasks, teams, or #channels",
                        testTag = "tasks_search_input",
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            // Tasks Feed
            LazyColumn(
                contentPadding = PaddingValues(start = 12.dp, end = 16.dp, top = 6.dp, bottom = 180.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
            ) {
                when (tasksState) {
                    is DataUiState.Loading -> {
                        item(key = "tasks_loading") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(color = colors.accentPrimary)
                            }
                        }
                    }

                    is DataUiState.Error -> {
                        item(key = "tasks_error") {
                            DuaAlert(
                                title = "Unable to load tasks",
                                message = tasksState.message,
                                tone = DuaTone.ERROR,
                                modifier = Modifier.padding(horizontal = 8.dp),
                            )
                        }
                    }

                    is DataUiState.Success -> {
                        if (taskSections.isEmpty()) {
                            item(key = "tasks_empty") {
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = colors.surfaceMuted,
                                    border = BorderStroke(1.dp, colors.hairlineBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 12.dp),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Checklist,
                                            contentDescription = null,
                                            tint = colors.textSecondary,
                                            modifier = Modifier.size(28.dp),
                                        )
                                        Text(
                                            text = "No matching tasks",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = colors.textPrimary,
                                        )
                                        Text(
                                            text = "Adjust your priority or status filters, or create a new task.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary,
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            if (hasActiveCustomFilter || searchQuery.isNotBlank()) {
                                                OutlinedButton(
                                                    onClick = resetAllFilters,
                                                    shape = RoundedCornerShape(999.dp),
                                                    modifier = Modifier
                                                        .heightIn(min = 48.dp)
                                                        .testTag("tasks_empty_reset_button"),
                                                ) {
                                                    Text("Reset filters")
                                                }
                                            }
                                            Button(
                                                onClick = { showCreateSheet = true },
                                                shape = RoundedCornerShape(999.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = colors.accentPrimary,
                                                    contentColor = colors.onAccentPrimary,
                                                ),
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("tasks_empty_create_button"),
                                            ) {
                                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("New task")
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            taskSections.forEach { section ->
                                val expanded = section.key !in collapsedSectionKeys
                                item(key = "section_${section.key}") {
                                    TaskGroupHeader(
                                        title = section.title,
                                        count = section.tasks.size,
                                        expanded = expanded,
                                        onToggle = {
                                            collapsedSectionKeys = if (expanded) {
                                                collapsedSectionKeys + section.key
                                            } else {
                                                collapsedSectionKeys - section.key
                                            }
                                        },
                                    )
                                }
                                if (expanded) {
                                    items(section.tasks, key = { it.id }) { task ->
                                        val isRunning = task.id in taskExecutionState.runningTaskIds
                                        val stepLabel = taskExecutionState.activeStepLabelByTaskId[task.id].orEmpty()
                                        val isCompleted = TaskStatus.fromKey(task.status) == TaskStatus.COMPLETED
                                        val toggleTaskComplete: () -> Unit = {
                                            val target = if (isCompleted) {
                                                TaskStatus.READY_FOR_REVIEW.key
                                            } else {
                                                TaskStatus.COMPLETED.key
                                            }
                                            handleStatusTransition(task, target)
                                        }
                                        SwipeableTaskRowContainer(
                                            task = task,
                                            isCompleted = isCompleted,
                                            onSwipeToggle = toggleTaskComplete,
                                            modifier = Modifier.animateItem(),
                                        ) {
                                            TaskRowItem(
                                                task = task,
                                                isRunning = isRunning,
                                                activeStepLabel = stepLabel,
                                                onRunTask = { onRunTask(task, "") },
                                                onStopRun = { onStopTaskRun(task.id) },
                                                onCycleStatus = {
                                                    handleStatusTransition(task, nextCycledStatus(task.status))
                                                },
                                                onToggleComplete = toggleTaskComplete,
                                                onOpenTask = { viewingTask = task },
                                                onOpenChannel = {
                                                    onOpenChannel(task.channelId.ifBlank { "everything" })
                                                },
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

        // Bottom Scrim + Completion Banner + Quick "Add a task..." pill + 3+1 Bottom Navigation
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
                    .background(colors.canvasBg.copy(alpha = 0.97f)),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
            AnimatedVisibility(
                visible = completedFeedback != null,
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 },
            ) {
                val feedback = completedFeedback
                if (feedback != null) {
                    Surface(
                        shape = CircleShape,
                        color = colors.surfaceCard,
                        border = BorderStroke(1.dp, colors.statusSuccess.copy(alpha = 0.4f)),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 8.dp)
                            .testTag("tasks_completed_feedback_banner"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, top = 2.dp, end = 6.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            TaskStatusGlyph(status = TaskStatus.COMPLETED, size = 18.dp)
                            Text(
                                text = "Completed · ${feedback.task.title}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                onClick = {
                                    completedFeedback = null
                                    handleStatusTransition(feedback.task, feedback.previousStatus)
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("tasks_undo_complete_button"),
                            ) {
                                Text(
                                    text = "Undo",
                                    color = colors.accentBrandText,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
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
                    .padding(horizontal = 16.dp)
                    .height(56.dp),
            ) {
                val submitTask = {
                    val clean = newTaskDraft.trim()
                    if (clean.isNotBlank()) {
                        val targetChannel = selectedChannel
                            ?: channels.firstOrNull { it.rootChannel }
                            ?: channels.firstOrNull()
                        onCreateTask(
                            clean,
                            "",
                            TaskStatus.NEEDS_INPUT.key,
                            TaskPriority.CAN_WAIT.key,
                            targetChannel?.id ?: "everything",
                            targetChannel?.name ?: "Everything",
                            "",
                            false,
                            "",
                            "",
                        )
                        newTaskDraft = ""
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(role = Role.Button) { showCreateSheet = true }
                            .testTag("tasks_open_create_sheet")
                            .semantics { contentDescription = "Create detailed task with priority and team assignment" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = colors.accentBrandText,
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (newTaskDraft.isEmpty()) {
                            Text(
                                text = "Add a task...",
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.textSecondary,
                            )
                        }
                        BasicTextField(
                            value = newTaskDraft,
                            onValueChange = { newTaskDraft = it },
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.textPrimary),
                            cursorBrush = SolidColor(colors.accentPrimary),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = { submitTask() }),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("tasks_quick_add_input"),
                        )
                    }

                    val hasDraft = newTaskDraft.isNotBlank()
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(role = Role.Button) {
                                if (hasDraft) submitTask() else launchVoiceTaskInput()
                            }
                            .testTag("tasks_quick_add_action")
                            .semantics {
                                contentDescription = if (hasDraft) "Add task" else "Dictate task"
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(if (hasDraft) colors.accentPrimary else colors.actionBlack),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (hasDraft) Icons.AutoMirrored.Rounded.Send else Icons.Outlined.Mic,
                                contentDescription = null,
                                tint = if (hasDraft) colors.onAccentPrimary else colors.onAction,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }

            DuaBottomNavigation(
                selectedTab = BottomNavTab.TASKS,
                onSelectChat = onOpenChat,
                onSelectTasks = { },
                onSelectSpace = onOpenSpace,
                onOpenAgents = onOpenAgents,
            )
            }
        }
    }

    if (showCreateSheet) {
        CreateTaskBottomSheet(
            initialTitle = newTaskDraft,
            defaultChannel = selectedChannel,
            channels = channels,
            agents = agents,
            onCreate = { title, summary, status, priority, channelId, channelTag, agentName, isTeam, attTitle, attBody ->
                showCreateSheet = false
                newTaskDraft = ""
                onCreateTask(
                    title,
                    summary,
                    status,
                    priority,
                    channelId,
                    channelTag,
                    agentName,
                    isTeam,
                    attTitle,
                    attBody,
                )
            },
            onDismiss = { showCreateSheet = false },
        )
    }

    val viewTask = viewingTask
    if (viewTask != null) {
        val currentList = (tasksState as? DataUiState.Success)?.data.orEmpty()
        val freshTask = currentList.firstOrNull { it.id == viewTask.id } ?: viewTask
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
            onCycleStatus = { nextStatus ->
                handleStatusTransition(freshTask, nextStatus)
            },
            onOpenEditSheet = {
                viewingTask = null
                editingTask = freshTask
            },
            onDelete = {
                viewingTask = null
                onDeleteTask(freshTask)
            },
            onReplyToTask = { reply ->
                onRunTask(freshTask, reply)
            },
            onDismiss = { viewingTask = null },
        )
    }

    val activeTask = editingTask
    if (activeTask != null) {
        TaskDetailBottomSheet(
            task = activeTask,
            channels = channels,
            agents = agents,
            onSave = { title, summary, status, priority, channelId, channelTag, agentName, isTeam ->
                val wasCompleted = TaskStatus.fromKey(activeTask.status) == TaskStatus.COMPLETED
                val becomingCompleted = TaskStatus.fromKey(status) == TaskStatus.COMPLETED
                if (!wasCompleted && becomingCompleted) {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    completedFeedback = CompletedTaskFeedback(task = activeTask, previousStatus = activeTask.status)
                    if (TaskStatus.COMPLETED !in selectedStatuses) {
                        justCompletedHoldIds = justCompletedHoldIds + activeTask.id
                        scope.launch {
                            delay(900L)
                            justCompletedHoldIds = justCompletedHoldIds - activeTask.id
                        }
                    }
                }
                editingTask = null
                onUpdateTask(
                    activeTask,
                    title,
                    summary,
                    status,
                    priority,
                    channelId,
                    channelTag,
                    agentName,
                    isTeam,
                )
            },
            onOpenChannel = { chId ->
                editingTask = null
                onOpenChannel(chId)
            },
            onDispatchToAgent = { agent, goal ->
                editingTask = null
                onDispatchToAgent(agent, goal)
            },
            onDelete = {
                editingTask = null
                onDeleteTask(activeTask)
            },
            onDismiss = { editingTask = null },
        )
    }
}

@Composable
private fun TaskGroupHeader(
    title: String,
    count: Int,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    val colors = DuaThemeTokens.colors
    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onToggle)
            .testTag("tasks_group_${title.lowercase().replace(" ", "_")}")
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = "$title · $count",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
            color = colors.textSecondary,
        )
        Icon(
            imageVector = if (expanded) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.KeyboardArrowUp,
            contentDescription = if (expanded) "Collapse $title" else "Expand $title",
            tint = colors.textSecondary,
            modifier = Modifier.size(18.dp),
        )
    }
}

private fun buildTaskSections(
    tasks: List<WorkspaceTask>,
    sortOption: TaskSortOption,
    justCompletedHoldIds: Set<String> = emptySet(),
): List<TaskSection> {
    if (tasks.isEmpty()) return emptyList()
    return when (sortOption) {
        TaskSortOption.PRIORITY -> buildList {
            val active = tasks.filter {
                TaskStatus.fromKey(it.status) != TaskStatus.COMPLETED || it.id in justCompletedHoldIds
            }
            val completed = tasks.filter {
                TaskStatus.fromKey(it.status) == TaskStatus.COMPLETED && it.id !in justCompletedHoldIds
            }
            TaskPriority.entries.forEach { priority ->
                val bucket = active.filter { TaskPriority.fromKey(it.priority) == priority }
                if (bucket.isNotEmpty()) {
                    add(TaskSection(key = priority.key, title = priority.label, tasks = bucket))
                }
            }
            if (completed.isNotEmpty()) {
                add(TaskSection(key = TaskStatus.COMPLETED.key, title = TaskStatus.COMPLETED.label, tasks = completed))
            }
        }
        TaskSortOption.STATUS -> buildList {
            listOf(
                TaskStatus.NEEDS_INPUT,
                TaskStatus.WORKING,
                TaskStatus.READY_FOR_REVIEW,
                TaskStatus.ON_HOLD,
                TaskStatus.COMPLETED,
            ).forEach { status ->
                val bucket = tasks.filter { TaskStatus.fromKey(it.status) == status }
                if (bucket.isNotEmpty()) {
                    add(TaskSection(key = status.key, title = status.label, tasks = bucket))
                }
            }
        }
        TaskSortOption.RECENT -> listOf(
            TaskSection(key = "recent", title = "Recent", tasks = tasks)
        )
    }
}

private fun priorityRank(raw: String): Int = when (TaskPriority.fromKey(raw)) {
    TaskPriority.URGENT -> 0
    TaskPriority.HIGH -> 1
    TaskPriority.CAN_WAIT -> 2
}

private fun statusRank(raw: String): Int = when (TaskStatus.fromKey(raw)) {
    TaskStatus.NEEDS_INPUT -> 0
    TaskStatus.WORKING -> 1
    TaskStatus.READY_FOR_REVIEW -> 2
    TaskStatus.ON_HOLD -> 3
    TaskStatus.COMPLETED -> 4
}

private fun nextCycledStatus(current: String): String = when (TaskStatus.fromKey(current)) {
    TaskStatus.NEEDS_INPUT -> TaskStatus.WORKING.key
    TaskStatus.WORKING -> TaskStatus.READY_FOR_REVIEW.key
    TaskStatus.READY_FOR_REVIEW -> TaskStatus.COMPLETED.key
    TaskStatus.ON_HOLD -> TaskStatus.NEEDS_INPUT.key
    TaskStatus.COMPLETED -> TaskStatus.READY_FOR_REVIEW.key
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableTaskRowContainer(
    task: WorkspaceTask,
    isCompleted: Boolean,
    onSwipeToggle: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val colors = DuaThemeTokens.colors
    val haptics = LocalHapticFeedback.current
    val latestToggle by rememberUpdatedState(onSwipeToggle)
    val latestCompleted by rememberUpdatedState(isCompleted)
    var thresholdHapticPlayed by remember(task.id) { mutableStateOf(false) }

    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { targetValue ->
            if (
                targetValue == SwipeToDismissBoxValue.StartToEnd ||
                targetValue == SwipeToDismissBoxValue.EndToStart
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                latestToggle()
            }
            // Return false so the card springs smoothly back into place while Firestore/Undo transitions state
            false
        },
        positionalThreshold = { totalDistance -> totalDistance * 0.28f },
    )

    val activeSwipe = dismissState.targetValue != SwipeToDismissBoxValue.Settled
    LaunchedEffect(activeSwipe) {
        if (activeSwipe && !thresholdHapticPlayed) {
            thresholdHapticPlayed = true
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        } else if (!activeSwipe) {
            thresholdHapticPlayed = false
        }
    }

    val targetBg = when {
        !activeSwipe -> colors.surfaceMuted.copy(alpha = 0.45f)
        latestCompleted -> colors.statusAmberBg
        else -> colors.statusSuccessBg
    }
    val containerColor by animateColorAsState(
        targetValue = targetBg,
        animationSpec = tween(durationMillis = 160),
        label = "task_swipe_bg",
    )
    val actionTint = if (latestCompleted) colors.statusAmber else colors.statusSuccess
    val actionLabel = if (latestCompleted) "Reopen" else "Complete"
    val actionIcon = if (latestCompleted) Icons.Rounded.Refresh else Icons.Outlined.CheckCircle
    val iconScale by animateFloatAsState(
        targetValue = if (activeSwipe) 1.08f else 0.88f,
        animationSpec = tween(durationMillis = 160),
        label = "task_swipe_icon_scale",
    )

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = true,
        enableDismissFromEndToStart = true,
        modifier = modifier
            .fillMaxWidth()
            .testTag("task_swipe_container_${task.id}"),
        backgroundContent = {
            val isEndToStart = dismissState.dismissDirection == SwipeToDismissBoxValue.EndToStart
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(18.dp))
                    .background(containerColor)
                    .padding(horizontal = 20.dp),
                horizontalArrangement = if (isEndToStart) Arrangement.End else Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isEndToStart) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = actionTint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = actionIcon,
                        contentDescription = null,
                        tint = actionTint,
                        modifier = Modifier
                            .size(22.dp)
                            .scale(iconScale),
                    )
                } else {
                    Icon(
                        imageVector = actionIcon,
                        contentDescription = null,
                        tint = actionTint,
                        modifier = Modifier
                            .size(22.dp)
                            .scale(iconScale),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = actionTint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        },
        content = { content() },
    )
}

