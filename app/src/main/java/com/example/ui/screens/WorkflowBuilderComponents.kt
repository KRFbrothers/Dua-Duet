package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BUILTIN_WORKFLOW_BLUEPRINTS
import com.example.data.WorkflowBlueprint
import com.example.data.WorkflowStep
import com.example.data.WorkflowStepType
import com.example.data.WorkflowTriggerType
import com.example.ui.components.DuaBadge
import com.example.ui.components.DuaTone
import com.example.ui.theme.AnthropicSerifFontFamily
import com.example.ui.theme.DuaThemeTokens
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.viewmodel.WorkflowRunUiState

@Composable
fun WorkflowBlueprintStrip(
    onApplyBlueprint: (WorkflowBlueprint) -> Unit,
) {
    val colors = DuaThemeTokens.colors
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "WORKFLOW TEMPLATES",
            style = MaterialTheme.typography.labelSmall,
            color = colors.textSecondary,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            BUILTIN_WORKFLOW_BLUEPRINTS.forEach { bp ->
                Surface(
                    onClick = { onApplyBlueprint(bp) },
                    shape = RoundedCornerShape(18.dp),
                    color = colors.surfaceCard,
                    border = BorderStroke(1.dp, colors.hairlineBorder),
                    modifier = Modifier
                        .width(236.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("workflow_blueprint_${bp.id}"),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            DuaBadge(text = "${bp.steps.size} steps", tone = DuaTone.INFO)
                            Text(
                                text = bp.category.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.accentBrandText,
                            )
                        }
                        Text(
                            text = bp.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = bp.subtitle,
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkflowTriggerNodeCard(
    triggerType: String,
    triggerConfig: String,
    channelNames: List<String>,
    onTriggerTypeChange: (String) -> Unit,
    onTriggerConfigChange: (String) -> Unit,
) {
    val colors = DuaThemeTokens.colors
    val selectedTrigger = WorkflowTriggerType.fromKey(triggerType)
    val triggerIcon = when (selectedTrigger) {
        WorkflowTriggerType.SCHEDULE -> Icons.Outlined.Schedule
        WorkflowTriggerType.CHANNEL_MESSAGE -> Icons.Outlined.Forum
        WorkflowTriggerType.MEMORY_ADDED -> Icons.Outlined.Layers
        WorkflowTriggerType.AGENT_HANDOFF -> Icons.Outlined.Hub
        WorkflowTriggerType.MANUAL -> Icons.Outlined.TouchApp
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = colors.surfaceCard,
        border = BorderStroke(1.5.dp, colors.accentPrimary.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("workflow_trigger_card"),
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
                                imageVector = triggerIcon,
                                contentDescription = null,
                                tint = colors.accentBrandText,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "WHEN · TRIGGER",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = colors.accentBrandText,
                        )
                        Text(
                            text = selectedTrigger.label,
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = AnthropicSerifFontFamily),
                            color = colors.textPrimary,
                        )
                    }
                }
                DuaBadge(text = selectedTrigger.shortBadge, tone = DuaTone.WARNING)
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                WorkflowTriggerType.entries.forEach { entry ->
                    val active = entry == selectedTrigger
                    Surface(
                        onClick = {
                            onTriggerTypeChange(entry.key)
                            if (triggerConfig.isBlank() || WorkflowTriggerType.entries.any { it.defaultConfig == triggerConfig }) {
                                onTriggerConfigChange(entry.defaultConfig)
                            }
                        },
                        shape = CircleShape,
                        color = if (active) colors.accentPrimary else colors.surfaceMuted,
                        border = BorderStroke(1.dp, if (active) colors.accentPrimary else colors.hairlineBorder),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("workflow_trigger_type_${entry.key}"),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = entry.label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (active) colors.onAccentPrimary else colors.textSecondary,
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = triggerConfig,
                onValueChange = { if (it.length <= 200) onTriggerConfigChange(it) },
                label = { Text("Trigger condition or schedule") },
                placeholder = { Text(selectedTrigger.defaultConfig) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("workflow_trigger_config_input"),
            )

            if (selectedTrigger == WorkflowTriggerType.CHANNEL_MESSAGE && channelNames.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    channelNames.take(6).forEach { ch ->
                        Surface(
                            onClick = { onTriggerConfigChange("New message in #$ch") },
                            shape = CircleShape,
                            color = colors.surfaceMuted,
                            border = BorderStroke(1.dp, colors.hairlineBorder),
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "#$ch",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textSecondary,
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
fun WorkflowFlowConnector(
    stepNumber: Int,
    isActiveRunning: Boolean = false,
) {
    val colors = DuaThemeTokens.colors
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .width(2.dp)
                .height(14.dp)
                .background(if (isActiveRunning) colors.accentPrimary else colors.borderStrong)
        )
        Surface(
            shape = CircleShape,
            color = if (isActiveRunning) colors.accentPrimary else colors.surfaceCard,
            border = BorderStroke(1.dp, if (isActiveRunning) colors.accentPrimary else colors.hairlineBorder),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Bolt,
                    contentDescription = null,
                    tint = if (isActiveRunning) colors.onAccentPrimary else colors.accentBrandText,
                    modifier = Modifier.size(13.dp),
                )
                Text(
                    text = "THEN · STEP 0$stepNumber",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = if (isActiveRunning) colors.onAccentPrimary else colors.textSecondary,
                )
            }
        }
        Box(
            modifier = Modifier
                .width(2.dp)
                .height(14.dp)
                .background(if (isActiveRunning) colors.accentPrimary else colors.borderStrong)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkflowActionStepCard(
    index: Int,
    totalCount: Int,
    step: WorkflowStep,
    agentOptions: List<String>,
    channelOptions: List<String>,
    isRunningThisStep: Boolean,
    isCompletedThisStep: Boolean,
    onUpdateStep: (WorkflowStep) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = DuaThemeTokens.colors
    var expanded by remember(step.id) { mutableStateOf(index == 0) }
    val stepType = WorkflowStepType.fromKey(step.stepType)
    val borderColor = when {
        isRunningThisStep -> colors.accentPrimary
        isCompletedThisStep -> colors.statusSuccess
        else -> colors.hairlineBorder
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = colors.surfaceMuted,
        border = BorderStroke(if (isRunningThisStep) 1.75.dp else 1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("workflow_step_card_$index"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                        color = when {
                            isRunningThisStep -> colors.accentPrimary
                            isCompletedThisStep -> colors.statusSuccessBg
                            else -> colors.surfaceCard
                        },
                        border = BorderStroke(1.dp, colors.hairlineBorder),
                        modifier = Modifier.size(36.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            when {
                                isRunningThisStep -> CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = colors.onAccentPrimary,
                                )
                                isCompletedThisStep -> Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = "Step completed",
                                    tint = colors.statusSuccess,
                                    modifier = Modifier.size(18.dp),
                                )
                                else -> Text(
                                    text = String.format("%02d", index + 1),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = colors.textPrimary,
                                )
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = step.title.ifBlank { stepType.defaultTitle },
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${stepType.label} · ${step.agentName.ifBlank { "Dua Assistant" }} · #${step.targetChannel.ifBlank { "Everything" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        onClick = { expanded = !expanded },
                        shape = CircleShape,
                        color = colors.surfaceCard,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("workflow_step_expand_$index")
                            .semantics {
                                contentDescription = if (expanded) "Collapse step ${index + 1}" else "Expand step ${index + 1}"
                            },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = null,
                                tint = colors.textPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }

            if (!expanded && step.instruction.isNotBlank()) {
                Text(
                    text = step.instruction,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    HorizontalDivider(color = colors.hairlineBorder)

                    // Action Type Selector
                    Text(
                        text = "ACTION TYPE",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        WorkflowStepType.entries.forEach { candidate ->
                            val selected = candidate == stepType
                            Surface(
                                onClick = {
                                    onUpdateStep(
                                        step.copy(
                                            stepType = candidate.key,
                                            title = if (step.title.isBlank() || WorkflowStepType.entries.any { it.defaultTitle == step.title }) {
                                                candidate.defaultTitle
                                            } else step.title,
                                        )
                                    )
                                },
                                shape = CircleShape,
                                color = if (selected) colors.accentPrimary else colors.surfaceCard,
                                border = BorderStroke(1.dp, if (selected) colors.accentPrimary else colors.hairlineBorder),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("workflow_step_${index}_type_${candidate.key}"),
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = candidate.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) colors.onAccentPrimary else colors.textSecondary,
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = step.title,
                        onValueChange = { if (it.length <= 100) onUpdateStep(step.copy(title = it)) },
                        label = { Text("Step title") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("workflow_step_${index}_title_input"),
                    )

                    // Assigned Agent / Team Picker
                    Text(
                        text = "ASSIGNED AGENT OR TEAM",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        agentOptions.forEach { agent ->
                            val selected = step.agentName.equals(agent, ignoreCase = true)
                            Surface(
                                onClick = { onUpdateStep(step.copy(agentName = agent)) },
                                shape = CircleShape,
                                color = if (selected) colors.accentSoft else colors.surfaceCard,
                                border = BorderStroke(1.dp, if (selected) colors.accentPrimary else colors.hairlineBorder),
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.SmartToy,
                                        contentDescription = null,
                                        tint = if (selected) colors.accentBrandText else colors.textSecondary,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Text(
                                        text = agent,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) colors.accentBrandText else colors.textPrimary,
                                    )
                                }
                            }
                        }
                    }

                    // Target Channel Picker
                    Text(
                        text = "TARGET CHANNEL",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        channelOptions.forEach { ch ->
                            val selected = step.targetChannel.equals(ch, ignoreCase = true)
                            Surface(
                                onClick = { onUpdateStep(step.copy(targetChannel = ch)) },
                                shape = CircleShape,
                                color = if (selected) colors.accentSoft else colors.surfaceCard,
                                border = BorderStroke(1.dp, if (selected) colors.accentPrimary else colors.hairlineBorder),
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "#$ch",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) colors.accentBrandText else colors.textSecondary,
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = step.instruction,
                        onValueChange = { if (it.length <= 800) onUpdateStep(step.copy(instruction = it)) },
                        label = { Text("Action prompt & instructions") },
                        placeholder = { Text("Use {{trigger.context}} or {{prev.output}} to chain data") },
                        minLines = 2,
                        maxLines = 5,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("workflow_step_${index}_instruction_input"),
                    )

                    // Variable Token Quick-Inserts
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf("{{trigger.context}}", "{{prev.output}}").forEach { token ->
                            Surface(
                                onClick = {
                                    val updated = if (step.instruction.isBlank()) token else "${step.instruction} $token"
                                    onUpdateStep(step.copy(instruction = updated.take(800)))
                                },
                                shape = CircleShape,
                                color = colors.surfaceCard,
                                border = BorderStroke(1.dp, colors.hairlineBorder),
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "+ $token",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = colors.accentBrandText,
                                    )
                                }
                            }
                        }
                    }

                    // Step Ordering + Delete Controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                onClick = onMoveUp,
                                enabled = index > 0,
                                shape = CircleShape,
                                color = colors.surfaceCard,
                                border = BorderStroke(1.dp, colors.hairlineBorder),
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("workflow_step_up_$index")
                                    .semantics { contentDescription = "Move step ${index + 1} up" },
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.KeyboardArrowUp,
                                        contentDescription = null,
                                        tint = if (index > 0) colors.textPrimary else colors.textSubtle,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                            Surface(
                                onClick = onMoveDown,
                                enabled = index < totalCount - 1,
                                shape = CircleShape,
                                color = colors.surfaceCard,
                                border = BorderStroke(1.dp, colors.hairlineBorder),
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("workflow_step_down_$index")
                                    .semantics { contentDescription = "Move step ${index + 1} down" },
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.KeyboardArrowDown,
                                        contentDescription = null,
                                        tint = if (index < totalCount - 1) colors.textPrimary else colors.textSubtle,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }

                        if (totalCount > 1) {
                            Surface(
                                onClick = onDelete,
                                shape = CircleShape,
                                color = colors.statusErrorBg,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("workflow_step_delete_$index")
                                    .semantics { contentDescription = "Delete step ${index + 1}" },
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
                    }
                }
            }
        }
    }
}

@Composable
fun WorkflowExecutionLogCard(
    runUiState: WorkflowRunUiState,
    lastPersistedSummary: String,
) {
    val colors = DuaThemeTokens.colors
    if (!runUiState.isRunning && runUiState.stepResults.isEmpty() && runUiState.errorMessage == null && lastPersistedSummary.isBlank()) {
        return
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = colors.surfaceCard,
        border = BorderStroke(1.dp, colors.hairlineBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("workflow_execution_log_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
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
                    text = runUiState.statusLabel.ifBlank { "Last Run Summary" },
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                )
            }

            if (!runUiState.errorMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.statusErrorBg,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = runUiState.errorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.statusError,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            if (runUiState.stepResults.isNotEmpty()) {
                runUiState.stepResults.forEachIndexed { idx, res ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.surfaceMuted,
                        border = BorderStroke(1.dp, colors.hairlineBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Step 0${idx + 1} · ${res.stepTitle}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.textPrimary,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = res.modelUsed,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = colors.accentBrandText,
                                )
                            }
                            if (res.persistedAction.isNotBlank()) {
                                DuaBadge(text = res.persistedAction, tone = DuaTone.SUCCESS)
                            }
                            Text(
                                text = res.output,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                            )
                        }
                    }
                }
            } else if (lastPersistedSummary.isNotBlank()) {
                Text(
                    text = lastPersistedSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
        }
    }
}
