package com.example.ui.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.ai.DuaAiService
import com.example.auth.authStateFlow
import com.example.auth.signOutUser
import com.example.data.AppearancePreferences
import com.example.data.AutomationRule
import com.example.data.Channel
import com.example.data.DuaRepository
import com.example.data.TaskStatus
import com.example.ui.components.WorkspaceAppearanceModal
import com.example.ui.components.rememberReduceMotion
import com.example.ui.screens.AgentAnalyticsScreen
import com.example.ui.screens.AgentsScreen
import com.example.ui.screens.AgentsSectionTab
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.AutomationsWorkflowBuilderScreen
import com.example.ui.screens.ChannelHubScreen
import com.example.ui.screens.ChannelsDrawerSheet
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.ComputerScreen
import com.example.ui.screens.DesignSystemScreen
import com.example.ui.screens.GlobalSearchSheet
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MyArtifactsDetailScreen
import com.example.ui.screens.MyMeetingsDetailScreen
import com.example.ui.screens.MyProfileDetailScreen
import com.example.ui.screens.NextActionsDetailScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SpaceScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.theme.DuaTheme
import com.example.ui.theme.DuaThemeTokens
import com.example.viewmodel.DataUiState
import com.example.viewmodel.DuaViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

object DuaRoutes {
    const val HOME = "home"
    const val CHAT = "chat"
    const val CHANNEL_HUB = "channel_hub"
    const val TASKS = "tasks"
    const val AGENTS = "agents"
    const val AGENT_TEAMS = "agent_teams"
    const val AUTOMATIONS = "automations"
    const val AUTOMATION_BUILDER = "automation_builder"
    const val ANALYTICS = "analytics"
    const val SPACE = "space"
    const val MEMORY_PROFILE = "memory_profile"
    const val MEMORY_ACTIONS = "memory_actions"
    const val MEMORY_ARTIFACTS = "memory_artifacts"
    const val MEMORY_MEETINGS = "memory_meetings"
    const val COMPUTER = "computer"
    const val SETTINGS = "settings"
    const val DESIGN_SYSTEM = "design_system"
}

private fun tabIndexForRoute(route: String?): Int? = when (route) {
    DuaRoutes.HOME, DuaRoutes.CHAT -> 0
    DuaRoutes.TASKS -> 1
    DuaRoutes.SPACE -> 2
    DuaRoutes.AGENTS, DuaRoutes.AGENT_TEAMS, DuaRoutes.AUTOMATIONS -> 3
    else -> null
}

private fun duaEnterTransition(
    fromRoute: String?,
    toRoute: String?,
    isPop: Boolean,
    reduceMotion: Boolean,
): EnterTransition {
    if (reduceMotion) return fadeIn(animationSpec = tween(durationMillis = 90))
    val fromTab = tabIndexForRoute(fromRoute)
    val toTab = tabIndexForRoute(toRoute)
    return when {
        fromTab != null && toTab != null && fromTab != toTab -> {
            // Material 3 Shared Axis X between primary navigation tabs
            val forward = toTab > fromTab
            slideInHorizontally(
                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
                initialOffsetX = { fullWidth -> (fullWidth * if (forward) 0.12f else -0.12f).toInt() },
            ) + fadeIn(
                animationSpec = tween(durationMillis = 220, delayMillis = 45, easing = LinearOutSlowInEasing),
            ) + scaleIn(
                initialScale = 0.96f,
                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
            )
        }
        fromTab != null && toTab != null && fromTab == toTab -> {
            // Material 3 Fade Through within the same tab slot (e.g. Home <-> Chat)
            fadeIn(
                animationSpec = tween(durationMillis = 220, delayMillis = 55, easing = LinearOutSlowInEasing),
            ) + scaleIn(
                initialScale = 0.94f,
                animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
            )
        }
        isPop -> {
            // Returning from a secondary screen: subtle Shared Axis settle-in
            slideInHorizontally(
                animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                initialOffsetX = { fullWidth -> (-fullWidth * 0.08f).toInt() },
            ) + fadeIn(
                animationSpec = tween(durationMillis = 200, delayMillis = 35, easing = LinearOutSlowInEasing),
            ) + scaleIn(
                initialScale = 0.97f,
                animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
            )
        }
        else -> {
            // Drilling into a secondary destination: Shared Axis X/Z forward
            slideInHorizontally(
                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
                initialOffsetX = { fullWidth -> (fullWidth * 0.10f).toInt() },
            ) + fadeIn(
                animationSpec = tween(durationMillis = 220, delayMillis = 40, easing = LinearOutSlowInEasing),
            ) + scaleIn(
                initialScale = 0.96f,
                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
            )
        }
    }
}

private fun duaExitTransition(
    fromRoute: String?,
    toRoute: String?,
    isPop: Boolean,
    reduceMotion: Boolean,
): ExitTransition {
    if (reduceMotion) return fadeOut(animationSpec = tween(durationMillis = 90))
    val fromTab = tabIndexForRoute(fromRoute)
    val toTab = tabIndexForRoute(toRoute)
    return when {
        fromTab != null && toTab != null && fromTab != toTab -> {
            val forward = toTab > fromTab
            slideOutHorizontally(
                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                targetOffsetX = { fullWidth -> (fullWidth * if (forward) -0.10f else 0.10f).toInt() },
            ) + fadeOut(
                animationSpec = tween(durationMillis = 140, easing = FastOutLinearInEasing),
            )
        }
        fromTab != null && toTab != null && fromTab == toTab -> {
            fadeOut(
                animationSpec = tween(durationMillis = 110, easing = FastOutLinearInEasing),
            ) + scaleOut(
                targetScale = 0.98f,
                animationSpec = tween(durationMillis = 110, easing = FastOutLinearInEasing),
            )
        }
        isPop -> {
            slideOutHorizontally(
                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                targetOffsetX = { fullWidth -> (fullWidth * 0.10f).toInt() },
            ) + fadeOut(
                animationSpec = tween(durationMillis = 140, easing = FastOutLinearInEasing),
            )
        }
        else -> {
            slideOutHorizontally(
                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                targetOffsetX = { fullWidth -> (-fullWidth * 0.08f).toInt() },
            ) + fadeOut(
                animationSpec = tween(durationMillis = 130, easing = FastOutLinearInEasing),
            ) + scaleOut(
                targetScale = 0.98f,
                animationSpec = tween(durationMillis = 180, easing = FastOutLinearInEasing),
            )
        }
    }
}

@Composable
fun AppNavigation(
    auth: FirebaseAuth = Firebase.auth,
) {
    val context = LocalContext.current
    val preferences = remember(context) { AppearancePreferences(context.applicationContext) }
    val persistedAppearance by preferences.appearanceMode.collectAsStateWithLifecycle(initialValue = "system")
    val persistedAccent by preferences.accentColor.collectAsStateWithLifecycle(initialValue = "clay")

    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        DuaTheme(appearanceMode = persistedAppearance, accentColor = persistedAccent) {
            AuthScreen(onAuthSuccess = { })
        }
    } else {
        key(user.uid) {
            AuthenticatedWorkspace(
                currentUserId = user.uid,
                preferences = preferences,
                persistedAppearance = persistedAppearance,
                persistedAccent = persistedAccent,
            )
        }
    }
}

@Composable
private fun AgentsDashboardRoute(
    initialTab: AgentsSectionTab,
    viewModel: DuaViewModel,
    channels: List<Channel>,
    onOpenWorkflowBuilder: (AutomationRule?) -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenChat: () -> Unit,
    onSelectTasks: () -> Unit,
    onSelectSpace: () -> Unit,
    onOpenGlobalSearch: () -> Unit,
) {
    val soloAgentsState by viewModel.soloAgentsState.collectAsStateWithLifecycle()
    val teamAgentsState by viewModel.teamAgentsState.collectAsStateWithLifecycle()
    val automationsState by viewModel.automationsState.collectAsStateWithLifecycle()
    val agentMetricsState by viewModel.agentMetricsState.collectAsStateWithLifecycle()
    val automationCategory by viewModel.automationCategory.collectAsStateWithLifecycle()
    val automationOnlyEnabled by viewModel.automationOnlyEnabled.collectAsStateWithLifecycle()
    val agentMetrics = (agentMetricsState as? DataUiState.Success)?.data.orEmpty()

    AgentsScreen(
        initialTab = initialTab,
        channels = channels,
        soloAgentsState = soloAgentsState,
        teamAgentsState = teamAgentsState,
        automationsState = automationsState,
        agentMetrics = agentMetrics,
        automationCategory = automationCategory,
        onlyEnabledFilter = automationOnlyEnabled,
        onAutomationFilterChange = viewModel::setAutomationFilter,
        onLoadMoreAgents = viewModel::loadMoreAgents,
        onLoadMoreAutomations = viewModel::loadMoreAutomations,
        onOpenChannel = { channel ->
            viewModel.selectChannel(channel.id)
            onOpenChat()
        },
        onChatWithAgent = { agent ->
            viewModel.launchAgentChat(agent, onOpenChat)
        },
        onLaunchTeamWithTask = { agent, goal ->
            viewModel.launchTeamWithTask(agent, goal, onOpenChat)
        },
        onCreateAgentOrTeam = viewModel::createAgentOrTeam,
        onUpdateAgent = viewModel::updateAgent,
        onDeleteAgent = viewModel::deleteAgent,
        onCreateAutomation = viewModel::createAutomation,
        onUpdateAutomation = viewModel::updateAutomation,
        onDeleteAutomation = viewModel::deleteAutomation,
        onToggleAutomation = viewModel::toggleAutomation,
        onOpenWorkflowBuilder = onOpenWorkflowBuilder,
        onOpenAnalytics = onOpenAnalytics,
        onSelectChat = onOpenChat,
        onSelectTasks = onSelectTasks,
        onSelectSpace = onSelectSpace,
        onOpenGlobalSearch = onOpenGlobalSearch,
    )
}

@Composable
private fun AuthenticatedWorkspace(
    currentUserId: String,
    preferences: AppearancePreferences,
    persistedAppearance: String,
    persistedAccent: String,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: DuaViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                DuaViewModel(
                    repository = DuaRepository(db),
                    aiService = DuaAiService(),
                    preferences = preferences,
                    currentUserId = currentUserId,
                )
            }
        }
    )

    val appearanceMode by viewModel.appearanceMode.collectAsStateWithLifecycle(initialValue = persistedAppearance)
    val accentColor by viewModel.accentColor.collectAsStateWithLifecycle(initialValue = persistedAccent)
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val channelsState by viewModel.channelsState.collectAsStateWithLifecycle()
    val activeChannelId by viewModel.activeChannelId.collectAsStateWithLifecycle()
    val chatUiState by viewModel.chatUiState.collectAsStateWithLifecycle()
    val dreamUiState by viewModel.dreamUiState.collectAsStateWithLifecycle()
    val sessionsUiState by viewModel.sessionsUiState.collectAsStateWithLifecycle()
    val onboardingSeen by viewModel.onboardingSeen.collectAsStateWithLifecycle()
    val notificationTypes by viewModel.notificationTypes.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.actionBannerMessage.collectAsStateWithLifecycle()
    val allMemoriesState by viewModel.allMemoriesState.collectAsStateWithLifecycle()
    val embeddingsState by viewModel.embeddingsState.collectAsStateWithLifecycle()
    val artifactsStateGlobal by viewModel.artifactsState.collectAsStateWithLifecycle()
    val automationsStateGlobal by viewModel.automationsState.collectAsStateWithLifecycle()
    val autoMemoryGroundingEnabled by viewModel.autoMemoryGroundingEnabled.collectAsStateWithLifecycle()
    val memoryOrganizerState by viewModel.memoryOrganizerUiState.collectAsStateWithLifecycle()
    val memoryExtractionState by viewModel.memoryExtractionState.collectAsStateWithLifecycle()
    val tasksState by viewModel.tasksState.collectAsStateWithLifecycle()
    val taskExecutionState by viewModel.taskExecutionState.collectAsStateWithLifecycle()
    val soloAgentsState by viewModel.soloAgentsState.collectAsStateWithLifecycle()
    val teamAgentsState by viewModel.teamAgentsState.collectAsStateWithLifecycle()
    val allAgents = remember(teamAgentsState, soloAgentsState) {
        ((teamAgentsState as? DataUiState.Success)?.data?.items.orEmpty() +
            (soloAgentsState as? DataUiState.Success)?.data?.items.orEmpty())
    }

    val profile = (profileState as? DataUiState.Success)?.data
    val channels = (channelsState as? DataUiState.Success)?.data.orEmpty()
    val activeChannel = channels.firstOrNull { it.id == activeChannelId } ?: channels.firstOrNull()
    val displayName = profile?.displayName?.ifBlank { "Fareed Ahmad" } ?: "Fareed Ahmad"
    val allMemories = (allMemoriesState as? DataUiState.Success)?.data?.items.orEmpty()
    val allEmbeddings = (embeddingsState as? DataUiState.Success)?.data?.items.orEmpty()
    val allArtifacts = (artifactsStateGlobal as? DataUiState.Success)?.data?.items.orEmpty()
    val allAutomations = (automationsStateGlobal as? DataUiState.Success)?.data?.items.orEmpty()
    val tasksList = (tasksState as? DataUiState.Success)?.data.orEmpty()
    val pendingApprovalsCount = remember(tasksList) {
        tasksList.count {
            !it.completed && it.status == TaskStatus.NEEDS_INPUT.key
        }
    }

    var showOnboardingModal by remember { mutableStateOf(false) }
    var showAppearanceModal by remember { mutableStateOf(false) }
    var showGlobalSearch by remember { mutableStateOf(false) }
    var editingWorkflowRule by remember { mutableStateOf<AutomationRule?>(null) }
    LaunchedEffect(onboardingSeen) {
        if (!onboardingSeen) {
            delay(350L)
            showOnboardingModal = true
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(bannerMessage) {
        if (!bannerMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(bannerMessage.orEmpty())
            viewModel.clearBanner()
        }
    }

    val navController = rememberNavController()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    val navigateSingleTop = { route: String ->
        navController.navigate(route) {
            launchSingleTop = true
        }
    }

    val openWorkflowBuilder = { rule: AutomationRule? ->
        editingWorkflowRule = rule
        viewModel.clearWorkflowRunState()
        navigateSingleTop(DuaRoutes.AUTOMATION_BUILDER)
    }

    DuaTheme(appearanceMode = appearanceMode, accentColor = accentColor) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                ChannelsDrawerSheet(
                    channels = channels,
                    activeChannelId = activeChannelId,
                    onSelectChannel = { chId ->
                        viewModel.selectChannel(chId)
                        scope.launch { drawerState.close() }
                        navigateSingleTop(DuaRoutes.CHAT)
                    },
                    onCreateChannel = { name, subtitle, color, iconKey ->
                        viewModel.createNewChannel(name, subtitle, color, iconKey) {
                            scope.launch { drawerState.close() }
                            navigateSingleTop(DuaRoutes.CHAT)
                        }
                    },
                    onOpenAgents = {
                        scope.launch { drawerState.close() }
                        navigateSingleTop(DuaRoutes.AGENTS)
                    },
                    onOpenAgentTeams = {
                        scope.launch { drawerState.close() }
                        navigateSingleTop(DuaRoutes.AGENT_TEAMS)
                    },
                    onOpenAutomations = {
                        scope.launch { drawerState.close() }
                        openWorkflowBuilder(null)
                    },
                    onOpenAnalytics = {
                        scope.launch { drawerState.close() }
                        navigateSingleTop(DuaRoutes.ANALYTICS)
                    },
                    onOpenSpace = {
                        scope.launch { drawerState.close() }
                        navigateSingleTop(DuaRoutes.SPACE)
                    },
                    onOpenComputer = {
                        scope.launch { drawerState.close() }
                        navigateSingleTop(DuaRoutes.COMPUTER)
                    },
                    onOpenSettings = {
                        scope.launch { drawerState.close() }
                        navigateSingleTop(DuaRoutes.SETTINGS)
                    },
                    onOpenAppearance = {
                        scope.launch { drawerState.close() }
                        showAppearanceModal = true
                    },
                    onOpenChat = {
                        scope.launch { drawerState.close() }
                        navigateSingleTop(DuaRoutes.CHAT)
                    },
                )
            },
        ) {
            val reduceMotion = rememberReduceMotion()
            Box(modifier = Modifier.fillMaxSize()) {
                NavHost(
                    navController = navController,
                    startDestination = DuaRoutes.HOME,
                    enterTransition = {
                        duaEnterTransition(
                            fromRoute = initialState.destination.route,
                            toRoute = targetState.destination.route,
                            isPop = false,
                            reduceMotion = reduceMotion,
                        )
                    },
                    exitTransition = {
                        duaExitTransition(
                            fromRoute = initialState.destination.route,
                            toRoute = targetState.destination.route,
                            isPop = false,
                            reduceMotion = reduceMotion,
                        )
                    },
                    popEnterTransition = {
                        duaEnterTransition(
                            fromRoute = initialState.destination.route,
                            toRoute = targetState.destination.route,
                            isPop = true,
                            reduceMotion = reduceMotion,
                        )
                    },
                    popExitTransition = {
                        duaExitTransition(
                            fromRoute = initialState.destination.route,
                            toRoute = targetState.destination.route,
                            isPop = true,
                            reduceMotion = reduceMotion,
                        )
                    },
                ) {
                composable(DuaRoutes.HOME) {
                    HomeScreen(
                        displayName = displayName,
                        activeChannelName = activeChannel?.name ?: "Everything",
                        channels = channels,
                        agents = allAgents,
                        tasks = tasksList,
                        taskExecutionState = taskExecutionState,
                        chatUiState = chatUiState,
                        allMemories = allMemories,
                        embeddings = allEmbeddings,
                        autoGroundingEnabled = autoMemoryGroundingEnabled,
                        onOpenDrawer = { scope.launch { drawerState.open() } },
                        onOpenSpace = { navigateSingleTop(DuaRoutes.SPACE) },
                        onOpenSettings = { navigateSingleTop(DuaRoutes.SETTINGS) },
                        onOpenChat = { navigateSingleTop(DuaRoutes.CHAT) },
                        onOpenTasks = { navigateSingleTop(DuaRoutes.TASKS) },
                        onOpenChannelById = { chId ->
                            viewModel.selectChannel(chId)
                            navigateSingleTop(DuaRoutes.CHAT)
                        },
                        onOpenAgents = { navigateSingleTop(DuaRoutes.AGENTS) },
                        onToggleThinking = viewModel::toggleThinkingMode,
                        onToggleAutoGrounding = viewModel::toggleAutoMemoryGrounding,
                        onToggleMemoryPinnedContext = viewModel::toggleMemoryPinnedContext,
                        onToggleChatMemoryAttachment = viewModel::toggleChatMemoryAttachment,
                        onCycleTaskStatus = viewModel::updateTaskStatus,
                        onUpdateTask = viewModel::updateTask,
                        onDeleteTask = viewModel::deleteTask,
                        onRunTask = viewModel::runTaskWithAgent,
                        onStopTaskRun = viewModel::stopTaskExecution,
                        onSaveDeliverableToSpace = viewModel::saveTaskDeliverableToSpace,
                        onDispatchToAgent = { agent, goal ->
                            viewModel.launchTeamWithTask(agent, goal) {
                                navigateSingleTop(DuaRoutes.CHAT)
                            }
                        },
                        onAttachImage = { uri -> viewModel.attachImageFromUri(context.contentResolver, uri) },
                        onClearAttachment = viewModel::clearAttachment,
                        onSendPrompt = viewModel::sendChatMessage,
                        onStopGeneration = viewModel::stopChatGeneration,
                        pendingApprovalsCount = pendingApprovalsCount,
                        onOpenGlobalSearch = { showGlobalSearch = true },
                    )
                }

                composable(DuaRoutes.CHAT) {
                    val messagesState by viewModel.messagesState.collectAsStateWithLifecycle()
                    ChatScreen(
                        displayName = displayName,
                        activeChannel = activeChannel,
                        channels = channels,
                        agents = allAgents,
                        messagesState = messagesState,
                        chatUiState = chatUiState,
                        allMemories = allMemories,
                        embeddings = allEmbeddings,
                        autoGroundingEnabled = autoMemoryGroundingEnabled,
                        memoryOrganizerState = memoryOrganizerState,
                        memoryExtractionState = memoryExtractionState,
                        onBackHome = {
                            navController.popBackStack(DuaRoutes.HOME, inclusive = false)
                        },
                        onOpenDrawer = { scope.launch { drawerState.open() } },
                        onOpenSpace = { navigateSingleTop(DuaRoutes.SPACE) },
                        onOpenSettings = { navigateSingleTop(DuaRoutes.SETTINGS) },
                        onOpenChannelByTag = { tag -> viewModel.selectChannelByName(tag) },
                        onOpenChannelHub = { ch ->
                            viewModel.selectChannel(ch.id)
                            navigateSingleTop(DuaRoutes.CHANNEL_HUB)
                        },
                        onToggleThinking = viewModel::toggleThinkingMode,
                        onToggleAutoGrounding = viewModel::toggleAutoMemoryGrounding,
                        onToggleMemoryPinnedContext = viewModel::toggleMemoryPinnedContext,
                        onToggleChatMemoryAttachment = viewModel::toggleChatMemoryAttachment,
                        onUpdateMemoryItem = viewModel::updateMemoryItem,
                        onDeleteMemoryItem = viewModel::deleteMemoryItem,
                        onEmbedMemory = viewModel::embedMemoryToKnowledgeGraph,
                        onSaveMessageToMemory = viewModel::saveChatMessageToMemory,
                        onCreateTaskFromMessage = { title, summary, status, priority, chId, chTag, agentName, isTeam, attTitle, attBody ->
                            viewModel.createTask(
                                title = title,
                                summary = summary,
                                status = status,
                                priority = priority,
                                channelId = chId,
                                channelTag = chTag,
                                assignedAgentName = agentName,
                                assignedTeamAgent = isTeam,
                                attachmentTitle = attTitle,
                                attachmentBody = attBody,
                            )
                        },
                        onOrganizeMemoryDraft = viewModel::organizeMemoryDraftWithGemini,
                        onClearMemoryOrganizer = viewModel::clearMemoryOrganizerState,
                        onExtractMemories = viewModel::extractMemoriesFromActiveChannel,
                        onSaveExtractedMemories = viewModel::saveExtractedMemoryCandidates,
                        onClearMemoryExtraction = viewModel::clearMemoryExtractionState,
                        onRegenerateLastReply = viewModel::regenerateLastAssistantReply,
                        onAttachImage = { uri -> viewModel.attachImageFromUri(context.contentResolver, uri) },
                        onClearAttachment = viewModel::clearAttachment,
                        onSendPrompt = viewModel::sendChatMessage,
                        onStopGeneration = viewModel::stopChatGeneration,
                        onRetryPrompt = viewModel::retryLastChatMessage,
                        onLoadOlderMessages = viewModel::loadOlderMessages,
                        onDismissError = viewModel::dismissChatError,
                        onOpenGlobalSearch = { showGlobalSearch = true },
                    )
                }

                composable(DuaRoutes.CHANNEL_HUB) {
                    val hubChannel = activeChannel ?: channels.firstOrNull()
                    val artifactsState by viewModel.artifactsState.collectAsStateWithLifecycle()
                    val enabledPlugins by viewModel.activeChannelPlugins.collectAsStateWithLifecycle()
                    val tasksList = (tasksState as? DataUiState.Success)?.data.orEmpty()
                    val artifactsList = (artifactsState as? DataUiState.Success)?.data?.items.orEmpty()
                    if (hubChannel != null) {
                        ChannelHubScreen(
                            channel = hubChannel,
                            tasks = tasksList,
                            artifacts = artifactsList,
                            agents = allAgents,
                            allChannels = channels,
                            enabledPlugins = enabledPlugins,
                            onBack = { navController.popBackStack() },
                            onTogglePlugin = viewModel::toggleActiveChannelPlugin,
                            onUpdateChannel = { name, subtitle, colorKey, iconKey ->
                                viewModel.updateChannelDetails(hubChannel, name, subtitle, colorKey, iconKey)
                            },
                            onArchiveChannel = {
                                viewModel.archiveChannel(hubChannel) {
                                    navController.popBackStack()
                                }
                            },
                            onCycleTaskStatus = viewModel::updateTaskStatus,
                            onUpdateTask = viewModel::updateTask,
                            onDeleteTask = viewModel::deleteTask,
                            onReplyToTask = { task, reply ->
                                viewModel.runTaskWithAgent(task, reply)
                            },
                            onOpenTasks = { navigateSingleTop(DuaRoutes.TASKS) },
                            onOpenSpace = { navigateSingleTop(DuaRoutes.SPACE) },
                            onAskInChannel = { prompt ->
                                viewModel.selectChannel(hubChannel.id)
                                viewModel.sendChatMessage(prompt)
                                navigateSingleTop(DuaRoutes.CHAT)
                            },
                            taskExecutionState = taskExecutionState,
                            onRunTask = viewModel::runTaskWithAgent,
                            onStopTaskRun = viewModel::stopTaskExecution,
                            onSaveDeliverableToSpace = viewModel::saveTaskDeliverableToSpace,
                        )
                    }
                }

                composable(DuaRoutes.TASKS) {
                    TasksScreen(
                        userInitial = displayName,
                        channels = channels,
                        agents = allAgents,
                        tasksState = tasksState,
                        onOpenDrawer = { scope.launch { drawerState.open() } },
                        onOpenSpace = { navigateSingleTop(DuaRoutes.SPACE) },
                        onOpenSettings = { navigateSingleTop(DuaRoutes.SETTINGS) },
                        onOpenChat = { navigateSingleTop(DuaRoutes.CHAT) },
                        onOpenChannel = { chId ->
                            viewModel.selectChannel(chId)
                            navigateSingleTop(DuaRoutes.CHAT)
                        },
                        onDispatchToAgent = { agent, goal ->
                            viewModel.launchTeamWithTask(agent, goal) {
                                navigateSingleTop(DuaRoutes.CHAT)
                            }
                        },
                        onOpenAgents = { navigateSingleTop(DuaRoutes.AGENTS) },
                        onCreateTask = { title, summary, status, priority, channelId, channelTag, agentName, isTeam, attTitle, attBody ->
                            viewModel.createTask(
                                title = title,
                                summary = summary,
                                status = status,
                                priority = priority,
                                channelId = channelId,
                                channelTag = channelTag,
                                assignedAgentName = agentName,
                                assignedTeamAgent = isTeam,
                                attachmentTitle = attTitle,
                                attachmentBody = attBody,
                            )
                        },
                        onUpdateTask = { task, title, summary, status, priority, channelId, channelTag, agentName, isTeam ->
                            viewModel.updateTask(
                                task = task,
                                title = title,
                                summary = summary,
                                status = status,
                                priority = priority,
                                channelId = channelId,
                                channelTag = channelTag,
                                assignedAgentName = agentName,
                                assignedTeamAgent = isTeam,
                            )
                        },
                        onCycleTaskStatus = viewModel::updateTaskStatus,
                        onDeleteTask = viewModel::deleteTask,
                        taskExecutionState = taskExecutionState,
                        onRunTask = viewModel::runTaskWithAgent,
                        onStopTaskRun = viewModel::stopTaskExecution,
                        onSaveDeliverableToSpace = viewModel::saveTaskDeliverableToSpace,
                        onOpenGlobalSearch = { showGlobalSearch = true },
                    )
                }

                composable(DuaRoutes.AGENTS) {
                    AgentsDashboardRoute(
                        initialTab = AgentsSectionTab.AGENTS,
                        viewModel = viewModel,
                        channels = channels,
                        onOpenWorkflowBuilder = openWorkflowBuilder,
                        onOpenAnalytics = { navigateSingleTop(DuaRoutes.ANALYTICS) },
                        onOpenChat = { navigateSingleTop(DuaRoutes.CHAT) },
                        onSelectTasks = { navigateSingleTop(DuaRoutes.TASKS) },
                        onSelectSpace = { navigateSingleTop(DuaRoutes.SPACE) },
                        onOpenGlobalSearch = { showGlobalSearch = true },
                    )
                }

                composable(DuaRoutes.AGENT_TEAMS) {
                    AgentsDashboardRoute(
                        initialTab = AgentsSectionTab.TEAMS,
                        viewModel = viewModel,
                        channels = channels,
                        onOpenWorkflowBuilder = openWorkflowBuilder,
                        onOpenAnalytics = { navigateSingleTop(DuaRoutes.ANALYTICS) },
                        onOpenChat = { navigateSingleTop(DuaRoutes.CHAT) },
                        onSelectTasks = { navigateSingleTop(DuaRoutes.TASKS) },
                        onSelectSpace = { navigateSingleTop(DuaRoutes.SPACE) },
                        onOpenGlobalSearch = { showGlobalSearch = true },
                    )
                }

                composable(DuaRoutes.AUTOMATIONS) {
                    AgentsDashboardRoute(
                        initialTab = AgentsSectionTab.AUTOMATIONS,
                        viewModel = viewModel,
                        channels = channels,
                        onOpenWorkflowBuilder = openWorkflowBuilder,
                        onOpenAnalytics = { navigateSingleTop(DuaRoutes.ANALYTICS) },
                        onOpenChat = { navigateSingleTop(DuaRoutes.CHAT) },
                        onSelectTasks = { navigateSingleTop(DuaRoutes.TASKS) },
                        onSelectSpace = { navigateSingleTop(DuaRoutes.SPACE) },
                        onOpenGlobalSearch = { showGlobalSearch = true },
                    )
                }

                composable(DuaRoutes.ANALYTICS) {
                    val agentMetricsState by viewModel.agentMetricsState.collectAsStateWithLifecycle()
                    AgentAnalyticsScreen(
                        metricsState = agentMetricsState,
                        onOpenWorkflowBuilder = { openWorkflowBuilder(null) },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(DuaRoutes.AUTOMATION_BUILDER) {
                    val soloAgentsState by viewModel.soloAgentsState.collectAsStateWithLifecycle()
                    val teamAgentsState by viewModel.teamAgentsState.collectAsStateWithLifecycle()
                    val workflowRunUiState by viewModel.workflowRunUiState.collectAsStateWithLifecycle()
                    val allAgents = remember(soloAgentsState, teamAgentsState) {
                        ((soloAgentsState as? DataUiState.Success)?.data?.items.orEmpty() +
                            (teamAgentsState as? DataUiState.Success)?.data?.items.orEmpty())
                    }
                    AutomationsWorkflowBuilderScreen(
                        existingRule = editingWorkflowRule,
                        agents = allAgents,
                        channels = channels,
                        runUiState = workflowRunUiState,
                        onBack = { navController.popBackStack() },
                        onSaveWorkflow = { existing, flowTitle, cat, isEnabled, trigType, trigCfg, flowSteps ->
                            viewModel.saveWorkflowAutomation(
                                existingRule = existing,
                                title = flowTitle,
                                category = cat,
                                enabled = isEnabled,
                                triggerType = trigType,
                                triggerConfig = trigCfg,
                                steps = flowSteps,
                            ) {
                                navController.popBackStack()
                            }
                        },
                        onRunWorkflow = viewModel::runAutomationWorkflow,
                        onDeleteWorkflow = { rule ->
                            viewModel.deleteAutomation(rule)
                            navController.popBackStack()
                        },
                    )
                }

                composable(DuaRoutes.SPACE) {
                    val artifactsState by viewModel.artifactsState.collectAsStateWithLifecycle()
                    val embeddingsState by viewModel.embeddingsState.collectAsStateWithLifecycle()
                    val kindFilter by viewModel.artifactKindFilter.collectAsStateWithLifecycle()
                    val embeddingStatusFilter by viewModel.embeddingStatusFilter.collectAsStateWithLifecycle()
                    val reindexingEmbeddingIds by viewModel.reindexingEmbeddingIds.collectAsStateWithLifecycle()
                    SpaceScreen(
                        artifactsState = artifactsState,
                        memoriesState = allMemoriesState,
                        embeddingsState = embeddingsState,
                        memoryOrganizerState = memoryOrganizerState,
                        kindFilter = kindFilter,
                        embeddingStatusFilter = embeddingStatusFilter,
                        reindexingEmbeddingIds = reindexingEmbeddingIds,
                        onKindFilterChange = viewModel::setArtifactKindFilter,
                        onEmbeddingStatusFilterChange = viewModel::setEmbeddingStatusFilter,
                        onLoadMoreArtifacts = viewModel::loadMoreArtifacts,
                        onLoadMoreMemories = viewModel::loadMoreAllMemories,
                        onLoadMoreEmbeddings = viewModel::loadMoreEmbeddings,
                        onToggleBookmark = viewModel::toggleBookmark,
                        onCreateArtifact = viewModel::createSpaceArtifact,
                        onCreateMemoryItem = { title, hub, kind, category, body, tags, pinned ->
                            viewModel.createMemoryItem(
                                title = title,
                                hub = hub,
                                kind = kind,
                                category = category,
                                body = body,
                                tags = tags,
                                pinnedContext = pinned,
                            )
                        },
                        onUpdateMemoryItem = viewModel::updateMemoryItem,
                        onDeleteMemoryItem = viewModel::deleteMemoryItem,
                        onToggleMemoryPinnedContext = viewModel::toggleMemoryPinnedContext,
                        onEmbedMemory = viewModel::embedMemoryToKnowledgeGraph,
                        onUseMemoryInChat = { mem ->
                            if (!mem.pinnedContext && mem.id !in chatUiState.attachedMemoryIds) {
                                viewModel.toggleChatMemoryAttachment(mem.id)
                            }
                            navigateSingleTop(DuaRoutes.CHAT)
                        },
                        onOrganizeMemoryDraft = viewModel::organizeMemoryDraftWithGemini,
                        onClearMemoryOrganizer = viewModel::clearMemoryOrganizerState,
                        onEmbedArtifact = viewModel::embedArtifactToKnowledgeGraph,
                        onCreateEmbedding = { title, sourceType, content, tags, analyzeWithGemini ->
                            viewModel.createDocumentEmbedding(
                                title = title,
                                sourceType = sourceType,
                                content = content,
                                semanticTags = tags,
                                analyzeWithGemini = analyzeWithGemini,
                            )
                        },
                        onImportEmbeddingUri = { uri ->
                            viewModel.importDocumentUriForEmbedding(context.contentResolver, uri)
                        },
                        onToggleEmbeddingInGraph = viewModel::toggleEmbeddingInGraph,
                        onReindexEmbedding = viewModel::reindexEmbeddingWithGemini,
                        onUpdateEmbedding = viewModel::updateEmbeddingMetadata,
                        onDeleteEmbedding = viewModel::deleteEmbedding,
                        onOpenAgents = { navigateSingleTop(DuaRoutes.AGENTS) },
                        onOpenNotifications = { navigateSingleTop(DuaRoutes.SETTINGS) },
                        onOpenMyProfile = { navigateSingleTop(DuaRoutes.MEMORY_PROFILE) },
                        onOpenNextActions = { navigateSingleTop(DuaRoutes.MEMORY_ACTIONS) },
                        onOpenMyArtifacts = { navigateSingleTop(DuaRoutes.MEMORY_ARTIFACTS) },
                        onOpenMyMeetings = { navigateSingleTop(DuaRoutes.MEMORY_MEETINGS) },
                        onSelectChat = { navigateSingleTop(DuaRoutes.CHAT) },
                        onSelectTasks = { navigateSingleTop(DuaRoutes.TASKS) },
                        isAiThinking = chatUiState.isStreaming,
                        pendingApprovalsCount = pendingApprovalsCount,
                        onSendVoicePrompt = viewModel::sendChatMessage,
                        onOpenGlobalSearch = { showGlobalSearch = true },
                    )
                }

                composable(DuaRoutes.MEMORY_PROFILE) {
                    val profileMemoriesState by viewModel.profileMemoriesState.collectAsStateWithLifecycle()
                    MyProfileDetailScreen(
                        displayName = displayName,
                        memoriesState = profileMemoriesState,
                        dreamUiState = dreamUiState,
                        onLoadMore = { viewModel.loadMoreMemories("profile") },
                        onDream = { viewModel.runDreamSynthesis("profile", "My Profile") },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(DuaRoutes.MEMORY_ACTIONS) {
                    val actionMemoriesState by viewModel.actionMemoriesState.collectAsStateWithLifecycle()
                    NextActionsDetailScreen(
                        memoriesState = actionMemoriesState,
                        dreamUiState = dreamUiState,
                        onLoadMore = { viewModel.loadMoreMemories("actions") },
                        onToggleAction = viewModel::toggleActionCompleted,
                        onDream = { viewModel.runDreamSynthesis("actions", "Next Actions") },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(DuaRoutes.MEMORY_ARTIFACTS) {
                    val myArtifactsState by viewModel.myArtifactsState.collectAsStateWithLifecycle()
                    val sourceFilter by viewModel.artifactSourceFilter.collectAsStateWithLifecycle()
                    MyArtifactsDetailScreen(
                        artifactsState = myArtifactsState,
                        selectedFilter = sourceFilter ?: "All",
                        onFilterChange = { viewModel.setArtifactSourceFilter(it) },
                        onLoadMore = viewModel::loadMoreMyArtifacts,
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(DuaRoutes.MEMORY_MEETINGS) {
                    val meetingMemoriesState by viewModel.meetingMemoriesState.collectAsStateWithLifecycle()
                    MyMeetingsDetailScreen(
                        memoriesState = meetingMemoriesState,
                        onLoadMore = { viewModel.loadMoreMemories("meetings") },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(DuaRoutes.COMPUTER) {
                    ComputerScreen(
                        sessionsUiState = sessionsUiState,
                        onClose = { navController.popBackStack() },
                        onRefresh = viewModel::checkComputersAgain,
                        onToggleShowAll = viewModel::toggleShowAllSessions,
                        onOpenSessionChannel = { chId ->
                            viewModel.selectChannel(chId)
                            navigateSingleTop(DuaRoutes.CHAT)
                        },
                        onCheckAgain = viewModel::checkComputersAgain,
                        onAddComputer = viewModel::addComputerNode,
                    )
                }

                composable(DuaRoutes.SETTINGS) {
                    val exportUiState by viewModel.exportUiState.collectAsStateWithLifecycle()
                    SettingsScreen(
                        profile = profile,
                        appearanceMode = appearanceMode,
                        accentColor = accentColor,
                        notificationTypes = notificationTypes,
                        exportUiState = exportUiState,
                        onBack = { navController.popBackStack() },
                        onSaveProfile = viewModel::updateProfileDetails,
                        onToggleTaskAlerts = viewModel::toggleTaskAlerts,
                        onOpenAppearanceCustomizer = { showAppearanceModal = true },
                        onToggleNotificationType = viewModel::toggleNotificationChannel,
                        onGenerateWorkspaceExport = viewModel::generateWorkspaceExport,
                        onSaveWorkspaceExportToUri = { uri ->
                            viewModel.saveWorkspaceExportToUri(context.contentResolver, uri)
                        },
                        onMarkWorkspaceExportCopied = viewModel::markWorkspaceExportCopied,
                        onResetWorkspaceExport = viewModel::resetWorkspaceExport,
                        onReplayOnboarding = { showOnboardingModal = true },
                        onOpenDesignSystem = { navigateSingleTop(DuaRoutes.DESIGN_SYSTEM) },
                        onSignOut = {
                            signOutUser(credentialManager, scope)
                        },
                        onDeleteAccountData = {
                            viewModel.deleteAccountData {
                                signOutUser(credentialManager, scope)
                            }
                        },
                    )
                }

                composable(DuaRoutes.DESIGN_SYSTEM) {
                    DesignSystemScreen(
                        onChangeAppearance = viewModel::setAppearance,
                        onOpenAppearanceCustomizer = { showAppearanceModal = true },
                        onBack = { navController.popBackStack() },
                    )
                }
                }

                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 92.dp),
                )
            }
        }

        if (showOnboardingModal) {
            AlertDialog(
                onDismissRequest = {
                    showOnboardingModal = false
                    viewModel.markOnboardingSeen(true)
                },
                title = { Text("Welcome to Dua", style = MaterialTheme.typography.displaySmall) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "• Channels Drawer: Switch between Everything, #dua-langgraph, #dua-adk, #dua-gen-ai, or create new channels.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            "• Thinking Mode: Gemini 4 Carbon uses High Reasoning by default for deep answers and Memory Dreamer synthesis.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            "• Space & Agents: Organize deliverables, inspect the Memory Graph, and launch custom agent channels.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showOnboardingModal = false
                            viewModel.markOnboardingSeen(true)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DuaThemeTokens.colors.accentPrimary,
                            contentColor = DuaThemeTokens.colors.onAccentPrimary,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Get started")
                    }
                },
            )
        }

        if (showAppearanceModal) {
            WorkspaceAppearanceModal(
                appearanceMode = appearanceMode,
                accentColor = accentColor,
                onSelectAppearanceMode = viewModel::setAppearance,
                onSelectAccentColor = viewModel::setAccentColor,
                onResetDefault = viewModel::resetAppearanceCustomization,
                onDismiss = { showAppearanceModal = false },
            )
        }

        if (showGlobalSearch) {
            GlobalSearchSheet(
                channels = channels,
                tasks = tasksList,
                agents = allAgents,
                memories = allMemories,
                artifacts = allArtifacts,
                embeddings = allEmbeddings,
                automations = allAutomations,
                onSelectChannel = { channel ->
                    viewModel.selectChannel(channel.id)
                    navigateSingleTop(DuaRoutes.CHAT)
                },
                onOpenTask = {
                    navigateSingleTop(DuaRoutes.TASKS)
                },
                onOpenAgent = { agent ->
                    viewModel.launchAgentChat(agent) {
                        navigateSingleTop(DuaRoutes.CHAT)
                    }
                },
                onOpenMemory = {
                    navigateSingleTop(DuaRoutes.SPACE)
                },
                onOpenArtifact = {
                    navigateSingleTop(DuaRoutes.SPACE)
                },
                onOpenEmbedding = {
                    navigateSingleTop(DuaRoutes.SPACE)
                },
                onOpenAutomation = { rule ->
                    openWorkflowBuilder(rule)
                },
                onNewChatInEverything = {
                    val root = channels.firstOrNull { it.rootChannel } ?: channels.firstOrNull()
                    if (root != null) {
                        viewModel.selectChannel(root.id)
                    }
                    navigateSingleTop(DuaRoutes.CHAT)
                },
                onOpenTasksScreen = { navigateSingleTop(DuaRoutes.TASKS) },
                onOpenSpaceScreen = { navigateSingleTop(DuaRoutes.SPACE) },
                onOpenAgentsScreen = { navigateSingleTop(DuaRoutes.AGENTS) },
                onOpenWorkflowBuilder = { openWorkflowBuilder(null) },
                onOpenAnalytics = { navigateSingleTop(DuaRoutes.ANALYTICS) },
                onOpenComputer = { navigateSingleTop(DuaRoutes.COMPUTER) },
                onOpenAppearance = { showAppearanceModal = true },
                onOpenSettings = { navigateSingleTop(DuaRoutes.SETTINGS) },
                onDismiss = { showGlobalSearch = false },
            )
        }
    }
}
