package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.Channel
import com.example.data.CustomAgent
import com.example.data.TaskPriority
import com.example.data.TaskStatus
import com.example.data.WorkspaceTask
import com.example.ui.theme.AnthropicSerifFontFamily
import com.example.ui.theme.DuaThemeTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateTaskBottomSheet(
    initialTitle: String,
    defaultChannel: Channel?,
    channels: List<Channel>,
    agents: List<CustomAgent>,
    initialSummary: String = "",
    initialAgentName: String = "",
    initialTeamAgent: Boolean = false,
    initialAttachmentTitle: String = "",
    initialAttachmentBody: String = "",
    onCreate: (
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
    onDismiss: () -> Unit,
) {
    val colors = DuaThemeTokens.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val initialChannel = defaultChannel
        ?: channels.firstOrNull { it.rootChannel }
        ?: channels.firstOrNull()

    var title by remember { mutableStateOf(initialTitle) }
    var summary by remember { mutableStateOf(initialSummary) }
    var selectedStatus by remember { mutableStateOf(TaskStatus.NEEDS_INPUT) }
    var selectedPriority by remember { mutableStateOf(TaskPriority.HIGH) }
    var selectedChannelId by remember { mutableStateOf(initialChannel?.id ?: "everything") }
    var selectedChannelTag by remember { mutableStateOf(initialChannel?.name ?: "Everything") }
    var assignedAgentName by remember { mutableStateOf(initialAgentName) }
    var assignedTeamAgent by remember { mutableStateOf(initialTeamAgent) }
    var showAttachmentFields by remember { mutableStateOf(initialAttachmentTitle.isNotBlank() || initialAttachmentBody.isNotBlank()) }
    var attachmentTitle by remember { mutableStateOf(initialAttachmentTitle) }
    var attachmentBody by remember { mutableStateOf(initialAttachmentBody) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.canvasBg,
        contentColor = colors.textPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        modifier = Modifier.testTag("task_create_sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "New Task",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.semantics { contentDescription = "Close new task sheet" },
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = null, tint = colors.textSecondary)
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Task title") },
                placeholder = { Text("What needs to get done?") },
                maxLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("task_create_title_input"),
            )

            OutlinedTextField(
                value = summary,
                onValueChange = { summary = it },
                label = { Text("Summary or context") },
                placeholder = { Text("Optional status note or acceptance criteria") },
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("task_create_summary_input"),
            )

            PrioritySelectorSection(
                selectedPriority = selectedPriority,
                onSelectPriority = { selectedPriority = it },
                tagPrefix = "task_create_priority",
            )

            StatusSelectorSection(
                selectedStatus = selectedStatus,
                onSelectStatus = { selectedStatus = it },
                tagPrefix = "task_create_status",
            )

            TeamAgentAssignmentSection(
                agents = agents,
                assignedAgentName = assignedAgentName,
                onSelectAssignment = { name, isTeam ->
                    assignedAgentName = name
                    assignedTeamAgent = isTeam
                },
                tagPrefix = "task_create_assignee",
            )

            ChannelSelectorSection(
                channels = channels,
                selectedChannelId = selectedChannelId,
                selectedChannelTag = selectedChannelTag,
                onSelectChannel = { id, tag ->
                    selectedChannelId = id
                    selectedChannelTag = tag
                },
                tagPrefix = "task_create_channel",
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.surfaceMuted,
                border = BorderStroke(1.dp, colors.hairlineBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { showAttachmentFields = !showAttachmentFields }
                    .testTag("task_create_attachment_toggle"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Description,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Attach plan or brief note",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textPrimary,
                        )
                    }
                    Icon(
                        imageVector = if (showAttachmentFields) {
                            Icons.Rounded.KeyboardArrowUp
                        } else {
                            Icons.Rounded.KeyboardArrowDown
                        },
                        contentDescription = null,
                        tint = colors.textSecondary,
                    )
                }
            }

            AnimatedVisibility(visible = showAttachmentFields) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = attachmentTitle,
                        onValueChange = { attachmentTitle = it },
                        label = { Text("Plan / doc title") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("task_create_attachment_title_input"),
                    )
                    OutlinedTextField(
                        value = attachmentBody,
                        onValueChange = { attachmentBody = it },
                        label = { Text("Plan summary") },
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("task_create_attachment_body_input"),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("task_create_cancel_button"),
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        onCreate(
                            title,
                            summary,
                            selectedStatus.key,
                            selectedPriority.key,
                            selectedChannelId,
                            selectedChannelTag,
                            assignedAgentName,
                            assignedTeamAgent,
                            attachmentTitle,
                            attachmentBody,
                        )
                    },
                    enabled = title.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accentPrimary,
                        contentColor = colors.onAccentPrimary,
                    ),
                    modifier = Modifier
                        .weight(1.4f)
                        .heightIn(min = 48.dp)
                        .testTag("task_create_save_button"),
                ) {
                    Text("Create Task", maxLines = 1)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskDetailBottomSheet(
    task: WorkspaceTask,
    channels: List<Channel>,
    agents: List<CustomAgent>,
    onSave: (
        title: String,
        summary: String,
        status: String,
        priority: String,
        channelId: String,
        channelTag: String,
        assignedAgentName: String,
        assignedTeamAgent: Boolean,
    ) -> Unit,
    onOpenChannel: (String) -> Unit,
    onDispatchToAgent: (CustomAgent, String) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = DuaThemeTokens.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember(task.id) { mutableStateOf(task.title) }
    var summary by remember(task.id) { mutableStateOf(task.summary) }
    var selectedStatus by remember(task.id) { mutableStateOf(TaskStatus.fromKey(task.status)) }
    var selectedPriority by remember(task.id) { mutableStateOf(TaskPriority.fromKey(task.priority)) }
    var selectedChannelId by remember(task.id) { mutableStateOf(task.channelId) }
    var selectedChannelTag by remember(task.id) { mutableStateOf(task.channelTag) }
    var assignedAgentName by remember(task.id) { mutableStateOf(task.assignedAgentName) }
    var assignedTeamAgent by remember(task.id) { mutableStateOf(task.assignedTeamAgent) }

    val matchedAgent = remember(agents, assignedAgentName) {
        if (assignedAgentName.isBlank()) {
            null
        } else {
            agents.firstOrNull { it.name.equals(assignedAgentName, ignoreCase = true) }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.canvasBg,
        contentColor = colors.textPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        modifier = Modifier.testTag("task_detail_sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Task Details",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.semantics { contentDescription = "Close task details" },
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = null, tint = colors.textSecondary)
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Task title") },
                singleLine = false,
                maxLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("task_edit_title_input"),
            )

            OutlinedTextField(
                value = summary,
                onValueChange = { summary = it },
                label = { Text("Status note / summary") },
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("task_edit_summary_input"),
            )

            PrioritySelectorSection(
                selectedPriority = selectedPriority,
                onSelectPriority = { selectedPriority = it },
                tagPrefix = "task_edit_priority",
            )

            StatusSelectorSection(
                selectedStatus = selectedStatus,
                onSelectStatus = { selectedStatus = it },
                tagPrefix = "task_edit_status",
            )

            TeamAgentAssignmentSection(
                agents = agents,
                assignedAgentName = assignedAgentName,
                onSelectAssignment = { name, isTeam ->
                    assignedAgentName = name
                    assignedTeamAgent = isTeam
                },
                tagPrefix = "task_edit_assignee",
            )

            ChannelSelectorSection(
                channels = channels,
                selectedChannelId = selectedChannelId,
                selectedChannelTag = selectedChannelTag,
                onSelectChannel = { id, tag ->
                    selectedChannelId = id
                    selectedChannelTag = tag
                },
                tagPrefix = "task_edit_channel",
            )

            if (task.attachmentTitle.isNotBlank() || task.attachmentBody.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surfaceMuted,
                    border = BorderStroke(1.dp, colors.hairlineBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (task.attachmentTitle.isNotBlank()) {
                            Text(
                                text = task.attachmentTitle,
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = AnthropicSerifFontFamily),
                                color = colors.textPrimary,
                            )
                        }
                        if (task.attachmentBody.isNotBlank()) {
                            Text(
                                text = task.attachmentBody,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onDelete,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, colors.statusError.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("task_delete_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = null,
                        tint = colors.statusError,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Delete", color = colors.statusError)
                }

                OutlinedButton(
                    onClick = {
                        if (matchedAgent != null) {
                            val prompt = listOf(title.trim(), summary.trim())
                                .filter { it.isNotBlank() }
                                .joinToString("\n\nContext: ")
                            onDispatchToAgent(matchedAgent, prompt)
                        } else {
                            onOpenChannel(selectedChannelId.ifBlank { "everything" })
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("task_open_channel_button"),
                ) {
                    Icon(
                        imageVector = if (matchedAgent != null) {
                            Icons.Rounded.PlayArrow
                        } else {
                            Icons.AutoMirrored.Rounded.OpenInNew
                        },
                        contentDescription = null,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (matchedAgent != null) "Run team" else "Open chat",
                        maxLines = 1,
                    )
                }

                Button(
                    onClick = {
                        onSave(
                            title,
                            summary,
                            selectedStatus.key,
                            selectedPriority.key,
                            selectedChannelId,
                            selectedChannelTag,
                            assignedAgentName,
                            assignedTeamAgent,
                        )
                    },
                    enabled = title.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accentPrimary,
                        contentColor = colors.onAccentPrimary,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("task_save_button"),
                ) {
                    Text("Save", maxLines = 1)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PrioritySelectorSection(
    selectedPriority: TaskPriority,
    onSelectPriority: (TaskPriority) -> Unit,
    tagPrefix: String,
) {
    val colors = DuaThemeTokens.colors
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Priority", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TaskPriority.entries.forEach { pr ->
                val selected = selectedPriority == pr
                val dotColor = when (pr) {
                    TaskPriority.URGENT -> colors.statusError
                    TaskPriority.HIGH -> colors.statusAmber
                    TaskPriority.CAN_WAIT -> colors.textSecondary
                }
                FilterChip(
                    selected = selected,
                    onClick = { onSelectPriority(pr) },
                    label = { Text(pr.label) },
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(dotColor),
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colors.accentSoft,
                        selectedLabelColor = colors.accentPrimary,
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("${tagPrefix}_${pr.key}"),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StatusSelectorSection(
    selectedStatus: TaskStatus,
    onSelectStatus: (TaskStatus) -> Unit,
    tagPrefix: String,
) {
    val colors = DuaThemeTokens.colors
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Status tag", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TaskStatus.entries.forEach { st ->
                val selected = selectedStatus == st
                FilterChip(
                    selected = selected,
                    onClick = { onSelectStatus(st) },
                    label = { Text(st.label) },
                    leadingIcon = { TaskStatusGlyph(status = st, size = 16.dp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colors.accentSoft,
                        selectedLabelColor = colors.accentPrimary,
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("${tagPrefix}_${st.key}"),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TeamAgentAssignmentSection(
    agents: List<CustomAgent>,
    assignedAgentName: String,
    onSelectAssignment: (name: String, teamAgent: Boolean) -> Unit,
    tagPrefix: String,
) {
    val colors = DuaThemeTokens.colors
    val sortedAgents = remember(agents) {
        agents.sortedWith(compareByDescending<CustomAgent> { it.teamAgent }.thenBy { it.name })
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "Assign to multi-agent team or agent",
            style = MaterialTheme.typography.labelLarge,
            color = colors.textSecondary,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = assignedAgentName.isBlank(),
                onClick = { onSelectAssignment("", false) },
                label = { Text("Unassigned") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = colors.accentSoft,
                    selectedLabelColor = colors.accentPrimary,
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("${tagPrefix}_unassigned"),
            )
            sortedAgents.forEach { agent ->
                val selected = assignedAgentName.equals(agent.name, ignoreCase = true)
                val suffix = if (agent.teamAgent) " (${agent.memberCount})" else ""
                FilterChip(
                    selected = selected,
                    onClick = { onSelectAssignment(agent.name, agent.teamAgent) },
                    label = {
                        Text(
                            text = "${agent.name}$suffix",
                            fontWeight = if (agent.teamAgent) FontWeight.Medium else FontWeight.Normal,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = if (agent.teamAgent) {
                                Icons.Outlined.Groups
                            } else {
                                Icons.Outlined.SmartToy
                            },
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colors.accentSoft,
                        selectedLabelColor = colors.accentPrimary,
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("${tagPrefix}_${agent.id.ifBlank { agent.name }}"),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChannelSelectorSection(
    channels: List<Channel>,
    selectedChannelId: String,
    selectedChannelTag: String,
    onSelectChannel: (id: String, name: String) -> Unit,
    tagPrefix: String,
) {
    val colors = DuaThemeTokens.colors
    if (channels.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Channel", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            channels.forEach { ch ->
                val selected = selectedChannelId == ch.id || selectedChannelTag.equals(ch.name, ignoreCase = true)
                FilterChip(
                    selected = selected,
                    onClick = { onSelectChannel(ch.id, ch.name) },
                    label = { Text("#${ch.name}") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colors.accentSoft,
                        selectedLabelColor = colors.accentBrandText,
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("${tagPrefix}_${ch.id}"),
                )
            }
        }
    }
}
