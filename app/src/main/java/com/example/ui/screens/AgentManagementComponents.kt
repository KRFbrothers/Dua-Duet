package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AutomationRule
import com.example.data.Channel
import com.example.data.CustomAgent
import com.example.ui.theme.AnthropicSerifFontFamily
import com.example.ui.theme.DuaThemeTokens
import com.example.ui.theme.OnAccentWhite

@Composable
fun AgentDashboardOverview(
    soloAgentsCount: Int,
    teamCount: Int,
    teamSpecialistsCount: Int,
    enabledAutomationsCount: Int,
    totalAutomationsCount: Int,
    avgLatencyLabel: String,
    successRateLabel: String,
    totalTokensLabel: String,
    activeAgentChannels: List<Channel>,
    selectedTab: AgentsSectionTab,
    onSelectTab: (AgentsSectionTab) -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenChannel: (Channel) -> Unit,
) {
    val colors = DuaThemeTokens.colors
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DashboardMetricTile(
                title = "Agents",
                value = soloAgentsCount.toString(),
                subtitle = "Personas",
                active = selectedTab == AgentsSectionTab.AGENTS,
                testTag = "dashboard_metric_agents",
                onClick = { onSelectTab(AgentsSectionTab.AGENTS) },
                modifier = Modifier.weight(1f),
            )
            DashboardMetricTile(
                title = "Teams",
                value = teamCount.toString(),
                subtitle = "$teamSpecialistsCount roles",
                active = selectedTab == AgentsSectionTab.TEAMS,
                testTag = "dashboard_metric_teams",
                onClick = { onSelectTab(AgentsSectionTab.TEAMS) },
                modifier = Modifier.weight(1f),
            )
            DashboardMetricTile(
                title = "Runs",
                value = "$enabledAutomationsCount/$totalAutomationsCount",
                subtitle = "Active",
                active = selectedTab == AgentsSectionTab.AUTOMATIONS,
                testTag = "dashboard_metric_automations",
                onClick = { onSelectTab(AgentsSectionTab.AUTOMATIONS) },
                modifier = Modifier.weight(1f),
            )
        }

        Surface(
            onClick = onOpenAnalytics,
            shape = RoundedCornerShape(18.dp),
            color = colors.surfaceCard,
            border = BorderStroke(1.dp, colors.hairlineBorder),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("agents_open_analytics_card"),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colors.accentSoft,
                        modifier = Modifier.size(36.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Insights,
                                contentDescription = null,
                                tint = colors.accentBrandText,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "Telemetry & Usage Charts",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary,
                        )
                        Text(
                            text = "$avgLatencyLabel avg · $successRateLabel pass · $totalTokensLabel tok",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = colors.accentSoft,
                ) {
                    Text(
                        text = "View charts",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.accentBrandText,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
        }

        if (activeAgentChannels.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "ACTIVE AGENT & TEAM ROOMS",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    activeAgentChannels.forEach { channel ->
                        Surface(
                            onClick = { onOpenChannel(channel) },
                            shape = CircleShape,
                            color = colors.surfaceCard,
                            border = BorderStroke(1.dp, colors.hairlineBorder),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("active_room_chip_${channel.id}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Forum,
                                    contentDescription = null,
                                    tint = colors.accentBrandText,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = channel.name,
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
    }
}

@Composable
private fun DashboardMetricTile(
    title: String,
    value: String,
    subtitle: String,
    active: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DuaThemeTokens.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = if (active) colors.accentSoft else colors.surfaceCard,
        border = BorderStroke(1.dp, if (active) colors.accentPrimary else colors.hairlineBorder),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = if (active) colors.accentBrandText else colors.textSecondary,
                maxLines = 1,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = AnthropicSerifFontFamily),
                color = colors.textPrimary,
                maxLines = 1,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ManageAgentBottomSheet(
    agent: CustomAgent,
    linkedChannel: Channel?,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        description: String,
        systemPrompt: String,
        department: String,
        tags: String,
        memberCount: Int,
    ) -> Unit,
    onLaunchWithGoal: (initialGoal: String) -> Unit,
    onDelete: () -> Unit,
) {
    val colors = DuaThemeTokens.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember(agent.id) { mutableStateOf(agent.name) }
    var description by remember(agent.id) { mutableStateOf(agent.description) }
    var systemPrompt by remember(agent.id) { mutableStateOf(agent.systemPrompt) }
    var department by remember(agent.id) { mutableStateOf(agent.department) }
    var tags by remember(agent.id) { mutableStateOf(agent.tags) }
    var memberCount by remember(agent.id) { mutableIntStateOf(agent.memberCount.coerceIn(1, 20)) }
    var kickoffGoal by remember(agent.id) { mutableStateOf("") }
    var confirmDelete by remember { mutableStateOf(false) }

    val previewRoles = remember(agent.teamAgent, memberCount, department, tags) {
        if (agent.teamAgent) {
            buildTeamSquadRoles(
                agent.copy(
                    department = department,
                    tags = tags,
                    memberCount = memberCount,
                )
            )
        } else {
            emptyList()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surfaceCard,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colors.accentSoft,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (agent.teamAgent) Icons.Outlined.Group else Icons.Outlined.SmartToy,
                                contentDescription = null,
                                tint = colors.accentBrandText,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Column {
                        Text(
                            text = if (agent.teamAgent) "Manage Agent Team" else "Manage Agent",
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = AnthropicSerifFontFamily),
                            color = colors.textPrimary,
                        )
                        Text(
                            text = if (linkedChannel != null) {
                                "Active room: #${linkedChannel.name}"
                            } else {
                                "No room created yet"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                    }
                }
                Surface(
                    onClick = { confirmDelete = true },
                    shape = CircleShape,
                    color = colors.statusErrorBg,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("manage_agent_delete_button")
                        .semantics { contentDescription = "Delete ${agent.name}" },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = null,
                            tint = colors.statusError,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(if (agent.teamAgent) "Team name" else "Agent name") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("manage_agent_name_input"),
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = systemPrompt,
                onValueChange = { systemPrompt = it },
                label = { Text("System instructions") },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth(),
            )

            if (agent.teamAgent) {
                OutlinedTextField(
                    value = department,
                    onValueChange = { department = it },
                    label = { Text("Department") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = tags,
                    onValueChange = { tags = it },
                    label = { Text("Tags (comma separated)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                MemberCountStepperRow(
                    memberCount = memberCount,
                    onChange = { memberCount = it },
                )

                if (previewRoles.isNotEmpty()) {
                    Text(
                        text = "Squad roles ($memberCount)",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        previewRoles.forEachIndexed { idx, role ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.surfaceMuted,
                                border = BorderStroke(1.dp, colors.hairlineBorder),
                            ) {
                                Text(
                                    text = "${idx + 1}. $role",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = colors.hairlineBorder)

            OutlinedTextField(
                value = kickoffGoal,
                onValueChange = { kickoffGoal = it },
                label = {
                    Text(
                        if (agent.teamAgent) "Kickoff brief for this team (optional)"
                        else "Quick prompt to run (optional)"
                    )
                },
                placeholder = { Text("e.g. Audit our launch checklist and assign next tasks") },
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("manage_agent_goal_input"),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = { onLaunchWithGoal(kickoffGoal) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("manage_agent_launch_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = if (kickoffGoal.isNotBlank()) "Run brief" else if (linkedChannel != null) "Open room" else "Create room",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Button(
                    onClick = {
                        onSave(
                            name.trim(),
                            description.trim(),
                            systemPrompt.trim(),
                            department.trim(),
                            tags.trim(),
                            memberCount,
                        )
                    },
                    enabled = name.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accentPrimary, contentColor = colors.onAccentPrimary),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("manage_agent_save_button"),
                ) {
                    Text("Save changes")
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(if (agent.teamAgent) "Remove agent team?" else "Remove agent?") },
            text = {
                Text("\"${agent.name}\" will be removed from your workspace directory. Existing chat rooms remain in your channels list.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDelete = false
                        onDelete()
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManageAutomationBottomSheet(
    rule: AutomationRule,
    onDismiss: () -> Unit,
    onSave: (title: String, schedule: String, category: String, agentName: String) -> Unit,
    onDelete: () -> Unit,
) {
    val colors = DuaThemeTokens.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember(rule.id) { mutableStateOf(rule.title) }
    var schedule by remember(rule.id) { mutableStateOf(rule.schedule) }
    var category by remember(rule.id) { mutableStateOf(rule.category) }
    var agentName by remember(rule.id) { mutableStateOf(rule.agentName.ifBlank { "Dua Assistant" }) }
    var confirmDelete by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surfaceCard,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colors.accentSoft,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Bolt,
                                contentDescription = null,
                                tint = colors.accentBrandText,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Text(
                        text = "Manage Automation",
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = AnthropicSerifFontFamily),
                        color = colors.textPrimary,
                    )
                }
                Surface(
                    onClick = { confirmDelete = true },
                    shape = CircleShape,
                    color = colors.statusErrorBg,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("manage_automation_delete_button")
                        .semantics { contentDescription = "Delete ${rule.title}" },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = null,
                            tint = colors.statusError,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Automation title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = schedule,
                onValueChange = { schedule = it },
                label = { Text("Schedule / trigger") },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = agentName,
                onValueChange = { agentName = it },
                label = { Text("Assigned agent") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("my" to "My", "work" to "Work", "life" to "Life").forEach { (k, label) ->
                    val active = category == k
                    Surface(
                        onClick = { category = k },
                        shape = CircleShape,
                        color = if (active) colors.accentPrimary else colors.surfaceMuted,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(48.dp),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) colors.onAccentPrimary else colors.textSecondary,
                            )
                        }
                    }
                }
            }

            Button(
                onClick = { onSave(title.trim(), schedule.trim(), category, agentName.trim()) },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = colors.accentPrimary, contentColor = colors.onAccentPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("manage_automation_save_button"),
            ) {
                Text("Save changes")
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete automation?") },
            text = { Text("Remove \"${rule.title}\" from your scheduled workspace runs?") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDelete = false
                        onDelete()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.statusError,
                        contentColor = if (colors.isDark) colors.canvasBg else OnAccentWhite,
                    ),
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
fun MemberCountStepperRow(
    memberCount: Int,
    onChange: (Int) -> Unit,
) {
    val colors = DuaThemeTokens.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            Text(
                text = "Squad size",
                style = MaterialTheme.typography.titleSmall,
                color = colors.textPrimary,
            )
            Text(
                text = "1 to 20 specialist agents",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                onClick = { onChange((memberCount - 1).coerceAtLeast(1)) },
                enabled = memberCount > 1,
                shape = CircleShape,
                color = colors.surfaceMuted,
                border = BorderStroke(1.dp, colors.hairlineBorder),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("member_count_decrement")
                    .semantics { contentDescription = "Decrease squad size" },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = null,
                        tint = if (memberCount > 1) colors.textPrimary else colors.textSubtle,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Text(
                text = memberCount.toString(),
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
            )
            Surface(
                onClick = { onChange((memberCount + 1).coerceAtMost(20)) },
                enabled = memberCount < 20,
                shape = CircleShape,
                color = colors.surfaceMuted,
                border = BorderStroke(1.dp, colors.hairlineBorder),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("member_count_increment")
                    .semantics { contentDescription = "Increase squad size" },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = if (memberCount < 20) colors.textPrimary else colors.textSubtle,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun CreateAgentOrAutomationDialog(
    initialTab: AgentsSectionTab,
    onDismiss: () -> Unit,
    onCreateAgent: (String, String, String, Boolean, String, String, Int) -> Unit,
    onCreateAutomation: (String, String, String) -> Unit,
) {
    val colors = DuaThemeTokens.colors
    var mode by remember { mutableStateOf(initialTab) }
    var title by remember { mutableStateOf("") }
    var detail by remember { mutableStateOf("") }
    var systemPrompt by remember { mutableStateOf("") }
    var department by remember { mutableStateOf("ENGINEERING") }
    var tags by remember { mutableStateOf("workflow,ai") }
    var memberCount by remember { mutableIntStateOf(4) }
    var automationCat by remember { mutableStateOf("my") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = when (mode) {
                    AgentsSectionTab.AGENTS -> "New Agent"
                    AgentsSectionTab.TEAMS -> "New Agent Team"
                    AgentsSectionTab.AUTOMATIONS -> "New Automation"
                },
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AgentsSectionTab.entries.forEach { tab ->
                        val active = mode == tab
                        Surface(
                            onClick = { mode = tab },
                            shape = CircleShape,
                            color = if (active) colors.accentPrimary else colors.surfaceMuted,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 48.dp),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = tab.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) colors.onAccentPrimary else colors.textSecondary,
                                )
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(if (mode == AgentsSectionTab.AUTOMATIONS) "Automation title" else "Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = detail,
                    onValueChange = { detail = it },
                    label = {
                        Text(if (mode == AgentsSectionTab.AUTOMATIONS) "Schedule / trigger" else "Description")
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                if (mode != AgentsSectionTab.AUTOMATIONS) {
                    OutlinedTextField(
                        value = systemPrompt,
                        onValueChange = { systemPrompt = it },
                        label = { Text("System instructions") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (mode == AgentsSectionTab.TEAMS) {
                        OutlinedTextField(
                            value = department,
                            onValueChange = { department = it },
                            label = { Text("Department") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = tags,
                            onValueChange = { tags = it },
                            label = { Text("Tags (comma separated)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        MemberCountStepperRow(
                            memberCount = memberCount,
                            onChange = { memberCount = it },
                        )
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("my" to "My", "work" to "Work", "life" to "Life").forEach { (k, label) ->
                            val active = automationCat == k
                            Surface(
                                onClick = { automationCat = k },
                                shape = CircleShape,
                                color = if (active) colors.accentPrimary else colors.surfaceMuted,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .heightIn(min = 48.dp),
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (active) colors.onAccentPrimary else colors.textSecondary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (mode == AgentsSectionTab.AUTOMATIONS) {
                        onCreateAutomation(
                            title.trim(),
                            detail.trim().ifBlank { "Daily at 9:00 AM" },
                            automationCat,
                        )
                    } else {
                        onCreateAgent(
                            title.trim(),
                            detail.trim().ifBlank { "Specialized Dua agent." },
                            systemPrompt.trim().ifBlank { "Be helpful, accurate, and concise." },
                            mode == AgentsSectionTab.TEAMS,
                            department.trim(),
                            tags.trim(),
                            if (mode == AgentsSectionTab.TEAMS) memberCount else 1,
                        )
                    }
                },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = colors.accentPrimary, contentColor = colors.onAccentPrimary),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
