package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import com.example.data.WorkflowSerializer
import com.example.data.WorkflowStep
import com.example.data.WorkflowStepType
import com.example.data.WorkflowTriggerType
import com.example.ui.theme.AnthropicSerifFontFamily
import com.example.ui.theme.DuaThemeTokens
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OnAccentWhite
import com.example.viewmodel.WorkflowRunUiState

@Composable
fun AutomationsWorkflowBuilderScreen(
    existingRule: AutomationRule?,
    agents: List<CustomAgent>,
    channels: List<Channel>,
    runUiState: WorkflowRunUiState,
    onBack: () -> Unit,
    onSaveWorkflow: (
        existingRule: AutomationRule?,
        title: String,
        category: String,
        enabled: Boolean,
        triggerType: String,
        triggerConfig: String,
        steps: List<WorkflowStep>,
    ) -> Unit,
    onRunWorkflow: (
        ruleId: String?,
        title: String,
        triggerType: String,
        triggerConfig: String,
        steps: List<WorkflowStep>,
        runtimeContext: String,
    ) -> Unit,
    onDeleteWorkflow: ((AutomationRule) -> Unit)? = null,
) {
    val colors = DuaThemeTokens.colors
    val ruleKey = existingRule?.id ?: "new_workflow"

    var title by remember(ruleKey) {
        mutableStateOf(existingRule?.title.orEmpty().ifBlank { "Multi-Step Agent Flow" })
    }
    var category by remember(ruleKey) {
        mutableStateOf(existingRule?.category?.takeIf { it in listOf("my", "work", "life") } ?: "my")
    }
    var enabled by remember(ruleKey) {
        mutableStateOf(existingRule?.enabled ?: true)
    }
    var triggerType by remember(ruleKey) {
        mutableStateOf(existingRule?.triggerType?.ifBlank { WorkflowTriggerType.SCHEDULE.key } ?: WorkflowTriggerType.SCHEDULE.key)
    }
    var triggerConfig by remember(ruleKey) {
        mutableStateOf(
            existingRule?.triggerConfig?.ifBlank { existingRule.schedule }.orEmpty()
                .ifBlank { WorkflowTriggerType.fromKey(triggerType).defaultConfig }
        )
    }
    var runtimeInput by remember(ruleKey) { mutableStateOf("") }
    var confirmDelete by remember { mutableStateOf(false) }

    val initialSteps = remember(ruleKey) {
        if (existingRule != null) {
            WorkflowSerializer.decodeSteps(existingRule)
        } else {
            listOf(
                WorkflowStep(
                    id = "step_1",
                    stepType = WorkflowStepType.AGENT_PROMPT.key,
                    title = "Analyze workspace updates",
                    agentName = agents.firstOrNull()?.name ?: "Content Creator",
                    targetChannel = channels.firstOrNull()?.name ?: "Everything",
                    instruction = "Review recent updates using {{trigger.context}} and highlight key takeaways.",
                ),
                WorkflowStep(
                    id = "step_2",
                    stepType = WorkflowStepType.MEMORY_SAVE.key,
                    title = "Capture prioritized Next Actions",
                    agentName = "Dua Assistant",
                    targetChannel = channels.firstOrNull()?.name ?: "Everything",
                    instruction = "Extract 2-3 clear action items from {{prev.output}}.",
                ),
            )
        }
    }
    val steps = remember(ruleKey) {
        mutableStateListOf<WorkflowStep>().apply { addAll(initialSteps) }
    }

    val agentOptions = remember(agents) {
        (agents.map { it.name } + listOf("Dua Assistant", "Content Creator", "Visual Storyteller"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
    }
    val channelOptions = remember(channels) {
        (channels.map { it.name } + listOf("Everything", "dua-gen-ai", "dua-adk"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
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
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter)
                .statusBarsPadding(),
        ) {
            // Top Builder Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        onClick = onBack,
                        shape = CircleShape,
                        color = colors.surfaceCard,
                        border = BorderStroke(1.dp, colors.hairlineBorder),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("workflow_builder_back")
                            .semantics { contentDescription = "Back to Automations" },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = null,
                                tint = colors.textPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = if (existingRule == null) "Workflow Builder" else "Edit Workflow",
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = AnthropicSerifFontFamily),
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${steps.size} action ${if (steps.size == 1) "step" else "steps"} · Multi-agent flow",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (existingRule != null && onDeleteWorkflow != null) {
                        Surface(
                            onClick = { confirmDelete = true },
                            shape = CircleShape,
                            color = colors.statusErrorBg,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("workflow_builder_delete")
                                .semantics { contentDescription = "Delete workflow" },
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

                    Button(
                        onClick = {
                            onSaveWorkflow(
                                existingRule,
                                title,
                                category,
                                enabled,
                                triggerType,
                                triggerConfig,
                                steps.toList(),
                            )
                        },
                        enabled = title.isNotBlank() && steps.isNotEmpty(),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accentPrimary,
                            contentColor = colors.onAccentPrimary,
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("workflow_builder_save"),
                    ) {
                        Text(
                            text = "Save flow",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Pipeline Canvas
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .navigationBarsPadding(),
            ) {
                item(key = "workflow_blueprints") {
                    WorkflowBlueprintStrip(
                        onApplyBlueprint = { bp ->
                            title = bp.title
                            category = bp.category
                            triggerType = bp.triggerType
                            triggerConfig = bp.triggerConfig
                            steps.clear()
                            steps.addAll(bp.steps.mapIndexed { idx, s -> s.copy(id = "step_${System.currentTimeMillis()}_$idx") })
                        },
                    )
                }

                item(key = "workflow_metadata") {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = colors.surfaceCard,
                        border = BorderStroke(1.dp, colors.hairlineBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "WORKFLOW DETAILS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary,
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = if (enabled) "Active" else "Paused",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (enabled) colors.accentBrandText else colors.textSecondary,
                                    )
                                    Switch(
                                        checked = enabled,
                                        onCheckedChange = { enabled = it },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = colors.onAccentPrimary,
                                            checkedTrackColor = colors.accentPrimary,
                                            uncheckedThumbColor = colors.surfaceCard,
                                            uncheckedTrackColor = colors.chromeActive,
                                        ),
                                        modifier = Modifier
                                            .testTag("workflow_enabled_switch")
                                            .semantics { contentDescription = "Toggle workflow active state" },
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = title,
                                onValueChange = { if (it.length <= 120) title = it },
                                label = { Text("Workflow name") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("workflow_title_input"),
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("my" to "My", "work" to "Work", "life" to "Life").forEach { (catKey, label) ->
                                    val selected = category == catKey
                                    Surface(
                                        onClick = { category = catKey },
                                        shape = CircleShape,
                                        color = if (selected) colors.accentPrimary else colors.surfaceMuted,
                                        border = BorderStroke(1.dp, if (selected) colors.accentPrimary else colors.hairlineBorder),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("workflow_category_$catKey"),
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(horizontal = 16.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = if (selected) colors.onAccentPrimary else colors.textSecondary,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "workflow_trigger_node") {
                    WorkflowTriggerNodeCard(
                        triggerType = triggerType,
                        triggerConfig = triggerConfig,
                        channelNames = channelOptions,
                        onTriggerTypeChange = { triggerType = it },
                        onTriggerConfigChange = { triggerConfig = it },
                    )
                }

                itemsIndexed(steps, key = { _, step -> step.id }) { idx, step ->
                    val isRunningThis = runUiState.isRunning && runUiState.activeStepIndex == idx
                    val isCompletedThis = runUiState.stepResults.any { it.stepId == step.id }

                    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                        WorkflowFlowConnector(
                            stepNumber = idx + 1,
                            isActiveRunning = isRunningThis,
                        )
                        WorkflowActionStepCard(
                            index = idx,
                            totalCount = steps.size,
                            step = step,
                            agentOptions = agentOptions,
                            channelOptions = channelOptions,
                            isRunningThisStep = isRunningThis,
                            isCompletedThisStep = isCompletedThis,
                            onUpdateStep = { updated -> steps[idx] = updated },
                            onMoveUp = {
                                if (idx > 0) {
                                    val moved = steps.removeAt(idx)
                                    steps.add(idx - 1, moved)
                                }
                            },
                            onMoveDown = {
                                if (idx < steps.lastIndex) {
                                    val moved = steps.removeAt(idx)
                                    steps.add(idx + 1, moved)
                                }
                            },
                            onDelete = {
                                if (steps.size > 1) {
                                    steps.removeAt(idx)
                                }
                            },
                        )
                    }
                }

                item(key = "workflow_add_step") {
                    val canAddMore = steps.size < 10
                    Surface(
                        onClick = {
                            if (canAddMore) {
                                val nextNum = steps.size + 1
                                steps.add(
                                    WorkflowStep(
                                        id = "step_${System.currentTimeMillis()}_$nextNum",
                                        stepType = WorkflowStepType.CHANNEL_POST.key,
                                        title = "Action step $nextNum",
                                        agentName = agentOptions.firstOrNull() ?: "Content Creator",
                                        targetChannel = channelOptions.firstOrNull() ?: "Everything",
                                        instruction = "Synthesize {{prev.output}} into clear action points.",
                                    )
                                )
                            }
                        },
                        enabled = canAddMore,
                        shape = RoundedCornerShape(18.dp),
                        color = colors.surfaceCard,
                        border = BorderStroke(1.dp, if (canAddMore) colors.accentPrimary else colors.hairlineBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 52.dp)
                            .testTag("workflow_add_step_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = if (canAddMore) colors.accentBrandText else colors.textSubtle,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (canAddMore) "Add action step (${steps.size}/10)" else "Maximum 10 steps reached",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (canAddMore) colors.accentBrandText else colors.textSubtle,
                            )
                        }
                    }
                }

                item(key = "workflow_test_runner") {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = colors.surfaceMuted,
                        border = BorderStroke(1.dp, colors.hairlineBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "TEST & RUN PIPELINE",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary,
                            )
                            OutlinedTextField(
                                value = runtimeInput,
                                onValueChange = { runtimeInput = it },
                                label = { Text("Sample trigger payload (optional)") },
                                placeholder = { Text("e.g. Sprint 14 blockers and #dua-gen-ai review") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("workflow_runtime_input"),
                            )
                            Button(
                                onClick = {
                                    onRunWorkflow(
                                        existingRule?.id,
                                        title,
                                        triggerType,
                                        triggerConfig,
                                        steps.toList(),
                                        runtimeInput,
                                    )
                                },
                                enabled = !runUiState.isRunning && steps.isNotEmpty(),
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.actionBlack,
                                    contentColor = colors.onAction,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("workflow_run_button"),
                            ) {
                                if (runUiState.isRunning) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = colors.onAction,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Running step ${runUiState.activeStepIndex + 1} of ${steps.size}...",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Outlined.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Run ${steps.size}-step workflow with Gemini",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "workflow_execution_log") {
                    WorkflowExecutionLogCard(
                        runUiState = runUiState,
                        lastPersistedSummary = existingRule?.lastRunSummary.orEmpty(),
                    )
                }
            }
        }
    }

    if (confirmDelete && existingRule != null && onDeleteWorkflow != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete workflow?") },
            text = { Text("Remove \"${existingRule.title}\" and its multi-step automation pipeline?") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDelete = false
                        onDeleteWorkflow(existingRule)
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
