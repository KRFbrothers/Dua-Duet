package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.outlined.AutoAwesome
import com.example.data.AgentExecutionMetric
import com.example.data.AutomationRule
import com.example.data.Channel
import com.example.data.CustomAgent
import com.example.data.WorkflowSerializer
import com.example.data.WorkflowStepType
import com.example.data.WorkflowTriggerType
import com.example.ui.components.BottomNavTab
import com.example.ui.components.DuaAlert
import com.example.ui.components.DuaBadge
import com.example.ui.components.DuaBottomNavigation
import com.example.ui.components.DuaSearchField
import com.example.ui.components.DuaSkeleton
import com.example.ui.components.DuaTone
import com.example.ui.theme.AnthropicSerifFontFamily
import com.example.ui.theme.DuaThemeTokens
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.viewmodel.DataUiState
import com.example.viewmodel.PagedListState

enum class AgentsSectionTab(val title: String) {
    AGENTS("Agents"),
    TEAMS("Agent Teams"),
    AUTOMATIONS("Automations"),
}

@Composable
fun AgentsScreen(
    initialTab: AgentsSectionTab = AgentsSectionTab.AGENTS,
    channels: List<Channel>,
    soloAgentsState: DataUiState<PagedListState<CustomAgent>>,
    teamAgentsState: DataUiState<PagedListState<CustomAgent>>,
    automationsState: DataUiState<PagedListState<AutomationRule>>,
    agentMetrics: List<AgentExecutionMetric>,
    automationCategory: String,
    onlyEnabledFilter: Boolean,
    onAutomationFilterChange: (category: String, onlyEnabled: Boolean) -> Unit,
    onLoadMoreAgents: (teamAgent: Boolean) -> Unit,
    onLoadMoreAutomations: () -> Unit,
    onOpenChannel: (Channel) -> Unit,
    onChatWithAgent: (CustomAgent) -> Unit,
    onLaunchTeamWithTask: (CustomAgent, String) -> Unit,
    onCreateAgentOrTeam: (
        name: String,
        description: String,
        systemPrompt: String,
        teamAgent: Boolean,
        department: String,
        tags: String,
        memberCount: Int,
    ) -> Unit,
    onUpdateAgent: (
        agent: CustomAgent,
        name: String,
        description: String,
        systemPrompt: String,
        department: String,
        tags: String,
        memberCount: Int,
    ) -> Unit,
    onDeleteAgent: (CustomAgent) -> Unit,
    onCreateAutomation: (title: String, schedule: String, category: String, agentName: String) -> Unit,
    onUpdateAutomation: (
        rule: AutomationRule,
        title: String,
        schedule: String,
        category: String,
        agentName: String,
    ) -> Unit,
    onDeleteAutomation: (AutomationRule) -> Unit,
    onToggleAutomation: (AutomationRule) -> Unit,
    onOpenWorkflowBuilder: (AutomationRule?) -> Unit,
    onOpenAnalytics: () -> Unit,
    onSelectChat: () -> Unit,
    onSelectTasks: () -> Unit,
    onSelectSpace: () -> Unit,
    onOpenGlobalSearch: () -> Unit = {},
) {
    val colors = DuaThemeTokens.colors
    var selectedTab by remember(initialTab) { mutableStateOf(initialTab) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedDepartment by remember { mutableStateOf("All") }
    var filterMenuOpen by remember { mutableStateOf(false) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var managingAgent by remember { mutableStateOf<CustomAgent?>(null) }
    var managingAutomation by remember { mutableStateOf<AutomationRule?>(null) }

    val channelLookup = remember(channels) {
        channels.associateBy { it.agentName.ifBlank { it.name }.lowercase() }
    }
    val activeAgentChannels = remember(channels) {
        channels.filter { it.agentName.isNotBlank() }
    }

    val pagedSolo = (soloAgentsState as? DataUiState.Success)?.data
    val allSolo = pagedSolo?.items.orEmpty()
    val soloAgents = remember(allSolo, searchQuery) {
        allSolo.filter {
            searchQuery.isBlank() ||
                it.name.contains(searchQuery, ignoreCase = true) ||
                it.description.contains(searchQuery, ignoreCase = true) ||
                it.tags.contains(searchQuery, ignoreCase = true)
        }
    }

    val pagedTeams = (teamAgentsState as? DataUiState.Success)?.data
    val allTeams = pagedTeams?.items.orEmpty()
    val teamDepartments = remember(allTeams) {
        listOf("All") + allTeams.mapNotNull { it.department.trim().takeIf(String::isNotEmpty) }.distinct()
    }
    val teamAgents = remember(allTeams, searchQuery, selectedDepartment) {
        allTeams.filter { team ->
            val deptMatch = selectedDepartment == "All" ||
                team.department.equals(selectedDepartment, ignoreCase = true)
            val queryMatch = searchQuery.isBlank() ||
                team.name.contains(searchQuery, ignoreCase = true) ||
                team.description.contains(searchQuery, ignoreCase = true) ||
                team.department.contains(searchQuery, ignoreCase = true) ||
                team.tags.contains(searchQuery, ignoreCase = true)
            deptMatch && queryMatch
        }
    }

    val pagedAutomations = (automationsState as? DataUiState.Success)?.data
    val allAutomations = pagedAutomations?.items.orEmpty()
    val filteredAutomations = remember(allAutomations, searchQuery) {
        allAutomations.filter {
            searchQuery.isBlank() ||
                it.title.contains(searchQuery, ignoreCase = true) ||
                it.schedule.contains(searchQuery, ignoreCase = true) ||
                it.agentName.contains(searchQuery, ignoreCase = true)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBg),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter)
                .statusBarsPadding(),
        ) {
            // Top Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = when (selectedTab) {
                        AgentsSectionTab.AGENTS -> "Agents"
                        AgentsSectionTab.TEAMS -> "Agent Teams"
                        AgentsSectionTab.AUTOMATIONS -> "Automations"
                    },
                    style = MaterialTheme.typography.displaySmall,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        onClick = onOpenGlobalSearch,
                        shape = CircleShape,
                        color = colors.chromeGlass,
                        border = BorderStroke(1.dp, colors.hairlineBorder),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("agents_global_search_button")
                            .semantics { contentDescription = "Search workspace and commands" },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = colors.textPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Surface(
                        onClick = {
                            if (selectedTab == AgentsSectionTab.AUTOMATIONS) {
                                onOpenWorkflowBuilder(null)
                            } else {
                                showCreateDialog = true
                            }
                        },
                        shape = CircleShape,
                        color = colors.accentPrimary,
                        shadowElevation = 3.dp,
                        modifier = Modifier
                        .size(48.dp)
                        .testTag("agents_create_fab")
                        .semantics { contentDescription = "Create agent, team, or automation workflow" },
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
                }
            }

            val avgTelemetryMs = remember(agentMetrics) {
                if (agentMetrics.isEmpty()) 0L else agentMetrics.map { it.executionMs }.average().toLong()
            }
            val successTelemetryPct = remember(agentMetrics) {
                if (agentMetrics.isEmpty()) 100 else ((agentMetrics.count { it.success } * 100.0) / agentMetrics.size).toInt()
            }
            val totalTelemetryTokens = remember(agentMetrics) {
                agentMetrics.sumOf { it.totalTokens }
            }

            // Underline Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                AgentsSectionTab.entries.forEach { tab ->
                    val active = tab == selectedTab
                    Column(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable(role = Role.Tab) { selectedTab = tab }
                            .padding(vertical = 8.dp)
                            .testTag("agents_tab_${tab.name.lowercase()}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = tab.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (active) colors.textPrimary else colors.textSecondary,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .height(2.5.dp)
                                .width(if (active) 44.dp else 0.dp)
                                .background(colors.accentPrimary, CircleShape)
                        )
                    }
                }
            }
            HorizontalDivider(color = colors.hairlineBorder)

            // Search + Filter Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                DuaSearchField(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = when (selectedTab) {
                        AgentsSectionTab.AGENTS -> "Search agents"
                        AgentsSectionTab.TEAMS -> "Search agent teams or tags"
                        AgentsSectionTab.AUTOMATIONS -> "Search automations"
                    },
                    testTag = "agents_search_input",
                    modifier = Modifier.weight(1f),
                )
                Box {
                    Surface(
                        onClick = { filterMenuOpen = true },
                        shape = CircleShape,
                        color = if (onlyEnabledFilter || selectedDepartment != "All") colors.accentSoft else Color.Transparent,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("agents_filter_button")
                            .semantics { contentDescription = "Filter list" },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = null,
                                tint = if (onlyEnabledFilter || selectedDepartment != "All") colors.accentBrandText else colors.textPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    DropdownMenu(
                        expanded = filterMenuOpen,
                        onDismissRequest = { filterMenuOpen = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("Reset all filters") },
                            onClick = {
                                onAutomationFilterChange(automationCategory, false)
                                selectedDepartment = "All"
                                searchQuery = ""
                                filterMenuOpen = false
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Enabled automations only") },
                            onClick = {
                                onAutomationFilterChange(automationCategory, true)
                                selectedTab = AgentsSectionTab.AUTOMATIONS
                                filterMenuOpen = false
                            },
                        )
                    }
                }
            }

            // Tab Content
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 112.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f),
            ) {
                item(key = "agents_dashboard_overview") {
                    Box(modifier = Modifier.padding(top = 2.dp)) {
                        AgentDashboardOverview(
                            soloAgentsCount = allSolo.size,
                            teamCount = allTeams.size,
                            teamSpecialistsCount = allTeams.sumOf { it.memberCount },
                            enabledAutomationsCount = allAutomations.count { it.enabled },
                            totalAutomationsCount = allAutomations.size,
                            avgLatencyLabel = if (agentMetrics.isEmpty()) "—" else formatLatencyMs(avgTelemetryMs),
                            successRateLabel = if (agentMetrics.isEmpty()) "—" else "$successTelemetryPct%",
                            totalTokensLabel = formatCompactCount(totalTelemetryTokens),
                            activeAgentChannels = activeAgentChannels,
                            selectedTab = selectedTab,
                            onSelectTab = { selectedTab = it },
                            onOpenAnalytics = onOpenAnalytics,
                            onOpenChannel = onOpenChannel,
                        )
                    }
                }
                when (selectedTab) {
                    AgentsSectionTab.AGENTS -> {
                        if (soloAgentsState is DataUiState.Loading) {
                            item { CenteredLoading() }
                        } else if (soloAgentsState is DataUiState.Error) {
                            item { ErrorBanner(soloAgentsState.message) }
                        } else if (soloAgents.isEmpty()) {
                            item { EmptyWorkspaceNote("No matching agents yet. Tap + to create one.") }
                        } else {
                            items(soloAgents, key = { it.id }) { agent ->
                                AgentCard(
                                    agent = agent,
                                    linkedChannel = channelLookup[agent.name.lowercase()],
                                    onChat = { onChatWithAgent(agent) },
                                    onManage = { managingAgent = agent },
                                )
                            }
                            if (pagedSolo?.hasMore == true) {
                                item(key = "agents_load_more") {
                                    AgentsLoadMoreButton(
                                        isLoading = pagedSolo.isLoadingMore,
                                        onClick = { onLoadMoreAgents(false) },
                                    )
                                }
                            }
                        }
                    }

                    AgentsSectionTab.TEAMS -> {
                        item(key = "teams_overview_header") {
                            AgentTeamsDashboardHeader(
                                teamCount = allTeams.size,
                                specialistCount = allTeams.sumOf { it.memberCount },
                                activeRoomsCount = allTeams.count { channelLookup.containsKey(it.name.lowercase()) },
                                onCreateTeam = { showCreateDialog = true },
                            )
                        }
                        if (teamDepartments.size > 1) {
                            item(key = "teams_department_filter") {
                                DepartmentFilterStrip(
                                    departments = teamDepartments,
                                    selectedDepartment = selectedDepartment,
                                    onSelectDepartment = { selectedDepartment = it },
                                )
                            }
                        }
                        if (teamAgentsState is DataUiState.Loading) {
                            item { CenteredLoading() }
                        } else if (teamAgentsState is DataUiState.Error) {
                            item { ErrorBanner(teamAgentsState.message) }
                        } else if (teamAgents.isEmpty()) {
                            item { EmptyWorkspaceNote("No matching agent teams yet. Tap + to create a team.") }
                        } else {
                            items(teamAgents, key = { it.id }) { team ->
                                MultiAgentTeamCard(
                                    team = team,
                                    linkedChannel = channelLookup[team.name.lowercase()],
                                    onOpenOrCreateRoom = { onChatWithAgent(team) },
                                    onManage = { managingAgent = team },
                                )
                            }
                            if (pagedTeams?.hasMore == true) {
                                item(key = "teams_load_more") {
                                    AgentsLoadMoreButton(
                                        isLoading = pagedTeams.isLoadingMore,
                                        onClick = { onLoadMoreAgents(true) },
                                    )
                                }
                            }
                        }
                    }

                    AgentsSectionTab.AUTOMATIONS -> {
                        item(key = "automation_builder_header") {
                            AutomationsBuilderHeaderCard(
                                enabledCount = allAutomations.count { it.enabled },
                                totalCount = allAutomations.size,
                                onOpenBuilder = { onOpenWorkflowBuilder(null) },
                            )
                        }

                        item(key = "automation_subpills") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                listOf(
                                    "my" to "My Automations",
                                    "work" to "Work",
                                    "life" to "Life",
                                ).forEach { (key, label) ->
                                    val active = automationCategory == key
                                    Surface(
                                        onClick = { onAutomationFilterChange(key, onlyEnabledFilter) },
                                        shape = CircleShape,
                                        color = if (active) colors.accentSoft else Color.Transparent,
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("automation_subtab_$key"),
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(horizontal = 16.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = if (active) colors.accentBrandText else colors.textSecondary,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (automationsState is DataUiState.Loading) {
                            item { CenteredLoading() }
                        } else if (automationsState is DataUiState.Error) {
                            item { ErrorBanner(automationsState.message) }
                        } else if (filteredAutomations.isEmpty()) {
                            item { EmptyWorkspaceNote("No workflows in this category. Tap Build flow to create one.") }
                        } else {
                            items(filteredAutomations, key = { it.id }) { rule ->
                                AutomationCard(
                                    rule = rule,
                                    onToggle = { onToggleAutomation(rule) },
                                    onEditFlow = { onOpenWorkflowBuilder(rule) },
                                    onQuickManage = { managingAutomation = rule },
                                )
                            }
                            if (pagedAutomations?.hasMore == true) {
                                item(key = "automations_load_more") {
                                    AgentsLoadMoreButton(
                                        isLoading = pagedAutomations.isLoadingMore,
                                        onClick = onLoadMoreAutomations,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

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
                    selectedTab = BottomNavTab.AGENTS,
                    onSelectChat = onSelectChat,
                    onSelectTasks = onSelectTasks,
                    onSelectSpace = onSelectSpace,
                    onOpenAgents = { selectedTab = AgentsSectionTab.AGENTS },
                )
            }
        }
    }

    val activeAgentToManage = managingAgent
    if (activeAgentToManage != null) {
        ManageAgentBottomSheet(
            agent = activeAgentToManage,
            linkedChannel = channelLookup[activeAgentToManage.name.lowercase()],
            onDismiss = { managingAgent = null },
            onSave = { name, desc, prompt, dept, tags, count ->
                managingAgent = null
                onUpdateAgent(activeAgentToManage, name, desc, prompt, dept, tags, count)
            },
            onLaunchWithGoal = { goal ->
                managingAgent = null
                onLaunchTeamWithTask(activeAgentToManage, goal)
            },
            onDelete = {
                managingAgent = null
                onDeleteAgent(activeAgentToManage)
            },
        )
    }

    val activeAutomationToManage = managingAutomation
    if (activeAutomationToManage != null) {
        ManageAutomationBottomSheet(
            rule = activeAutomationToManage,
            onDismiss = { managingAutomation = null },
            onSave = { title, schedule, cat, agentName ->
                managingAutomation = null
                onUpdateAutomation(activeAutomationToManage, title, schedule, cat, agentName)
            },
            onDelete = {
                managingAutomation = null
                onDeleteAutomation(activeAutomationToManage)
            },
        )
    }

    if (showCreateDialog) {
        CreateAgentOrAutomationDialog(
            initialTab = selectedTab,
            onDismiss = { showCreateDialog = false },
            onCreateAgent = { name, desc, prompt, isTeam, dept, tags, count ->
                showCreateDialog = false
                onCreateAgentOrTeam(name, desc, prompt, isTeam, dept, tags, count)
            },
            onCreateAutomation = { title, schedule, cat ->
                showCreateDialog = false
                onCreateAutomation(title, schedule, cat, "Dua Assistant")
            },
        )
    }
}

@Composable
private fun AgentCard(
    agent: CustomAgent,
    linkedChannel: Channel?,
    onChat: () -> Unit,
    onManage: () -> Unit,
) {
    val colors = DuaThemeTokens.colors
    val badgeBg = when {
        agent.name.contains("Content", ignoreCase = true) -> colors.statusAmberBg
        agent.name.contains("Visual", ignoreCase = true) -> colors.statusErrorBg
        else -> colors.statusInfoBg
    }
    val badgeTint = when {
        agent.name.contains("Content", ignoreCase = true) -> colors.statusAmber
        agent.name.contains("Visual", ignoreCase = true) -> colors.statusError
        else -> colors.statusInfo
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = colors.surfaceMuted,
        border = BorderStroke(1.dp, colors.hairlineBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = badgeBg,
                modifier = Modifier.size(48.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.SmartToy,
                        contentDescription = null,
                        tint = badgeTint,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = agent.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (linkedChannel != null) {
                        DuaBadge(text = "Live", tone = DuaTone.SUCCESS)
                    }
                }
                Text(
                    text = agent.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Surface(
                onClick = onManage,
                shape = CircleShape,
                color = colors.surfaceCard,
                border = BorderStroke(1.dp, colors.hairlineBorder),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("agent_manage_${agent.id}")
                    .semantics { contentDescription = "Manage ${agent.name}" },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = null,
                        tint = colors.textPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Surface(
                onClick = onChat,
                shape = CircleShape,
                color = if (linkedChannel != null) colors.accentPrimary else colors.surfaceCard,
                border = if (linkedChannel != null) null else BorderStroke(1.dp, colors.hairlineBorder),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("agent_chat_${agent.id}"),
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (linkedChannel != null) "Open" else "Chat",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (linkedChannel != null) colors.onAccentPrimary else colors.textPrimary,
                    )
                }
            }
        }
    }
}

@Composable
private fun AutomationsBuilderHeaderCard(
    enabledCount: Int,
    totalCount: Int,
    onOpenBuilder: () -> Unit,
) {
    val colors = DuaThemeTokens.colors
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = colors.surfaceCard,
        border = BorderStroke(1.dp, colors.hairlineBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 10.dp),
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
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = colors.accentBrandText,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Automations Builder",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = AnthropicSerifFontFamily),
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "$enabledCount active of $totalCount trigger-action flows",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
            }

            Surface(
                onClick = onOpenBuilder,
                shape = CircleShape,
                color = colors.accentPrimary,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("automations_open_builder_button"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = colors.onAccentPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Build flow",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.onAccentPrimary,
                    )
                }
            }
        }
    }
}

@Composable
private fun AutomationCard(
    rule: AutomationRule,
    onToggle: () -> Unit,
    onEditFlow: () -> Unit,
    onQuickManage: () -> Unit,
) {
    val colors = DuaThemeTokens.colors
    val isMy = rule.category == "my"
    val steps = remember(rule.id, rule.stepsJson, rule.schedule, rule.agentName) {
        WorkflowSerializer.decodeSteps(rule)
    }
    val trigger = WorkflowTriggerType.fromKey(rule.triggerType)

    Surface(
        onClick = onEditFlow,
        shape = RoundedCornerShape(22.dp),
        color = colors.surfaceMuted,
        border = BorderStroke(1.dp, colors.hairlineBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("automation_card_${rule.id}"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (isMy) colors.actionBlack else colors.accentSoft,
                    modifier = Modifier.size(44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isMy) Icons.Outlined.Bolt else Icons.Outlined.NotificationsActive,
                            contentDescription = null,
                            tint = if (isMy) colors.onAction else colors.accentBrandText,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = rule.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = rule.schedule.ifBlank { trigger.defaultConfig },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Switch(
                    checked = rule.enabled,
                    onCheckedChange = { onToggle() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = colors.onAccentPrimary,
                        checkedTrackColor = colors.accentPrimary,
                        uncheckedThumbColor = colors.surfaceCard,
                        uncheckedTrackColor = colors.chromeActive,
                    ),
                    modifier = Modifier
                        .testTag("automation_switch_${rule.id}")
                        .semantics { contentDescription = "Toggle ${rule.title}" },
                )
            }

            // Trigger -> Action pipeline preview strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DuaBadge(
                    text = "${trigger.shortBadge} · ${steps.size} ${if (steps.size == 1) "step" else "steps"}",
                    tone = DuaTone.INFO,
                )
                steps.take(3).forEachIndexed { idx, step ->
                    val sType = WorkflowStepType.fromKey(step.stepType)
                    Surface(
                        shape = CircleShape,
                        color = colors.surfaceCard,
                        border = BorderStroke(1.dp, colors.hairlineBorder),
                    ) {
                        Text(
                            text = "${idx + 1}. ${step.agentName.ifBlank { sType.label }}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = colors.textSecondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
                if (rule.lastRunStatus != "Idle" && rule.lastRunStatus.isNotBlank()) {
                    DuaBadge(
                        text = rule.lastRunStatus,
                        tone = if (rule.lastRunStatus == "Success") DuaTone.SUCCESS else DuaTone.ERROR,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Tap to open Workflow Builder",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.accentBrandText,
                )
                Surface(
                    onClick = onQuickManage,
                    shape = CircleShape,
                    color = colors.surfaceCard,
                    border = BorderStroke(1.dp, colors.hairlineBorder),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("automation_manage_${rule.id}")
                        .semantics { contentDescription = "Quick settings for ${rule.title}" },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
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

@Composable
private fun CenteredLoading() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DuaSkeleton(height = 76.dp)
        DuaSkeleton(height = 76.dp)
        DuaSkeleton(height = 76.dp)
    }
}

@Composable
private fun ErrorBanner(message: String) {
    DuaAlert(
        title = "Workspace sync error",
        message = message,
        tone = DuaTone.ERROR,
    )
}

@Composable
private fun EmptyWorkspaceNote(text: String) {
    val colors = DuaThemeTokens.colors
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = colors.surfaceMuted,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
            modifier = Modifier.padding(18.dp),
        )
    }
}

@Composable
private fun AgentsLoadMoreButton(
    isLoading: Boolean,
    onClick: () -> Unit,
) {
    val colors = DuaThemeTokens.colors
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        TextButton(
            onClick = onClick,
            enabled = !isLoading,
        ) {
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            } else {
                Text("Load more", color = colors.accentBrandText)
            }
        }
    }
}
