package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.TaskPriority
import com.example.data.TaskStatus
import com.example.data.WorkspaceTask
import com.example.ui.components.DuaAlert
import com.example.ui.components.DuaShimmerStyle
import com.example.ui.components.DuaStepOutcome
import com.example.ui.components.DuaTextShimmer
import com.example.ui.components.DuaTone
import com.example.ui.components.DuaTraceStep
import com.example.ui.components.DuaTraceTimeline
import com.example.ui.theme.AnthropicSerifFontFamily
import com.example.ui.theme.DuaThemeTokens

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TaskDetailViewSheet(
    task: WorkspaceTask,
    isRunning: Boolean = false,
    activeStepLabel: String = "",
    liveSteps: List<DuaTraceStep> = emptyList(),
    executionError: String? = null,
    onRunWithAgent: () -> Unit = {},
    onStopRun: () -> Unit = {},
    onSaveDeliverableToSpace: (() -> Unit)? = null,
    onCycleStatus: (String) -> Unit,
    onOpenEditSheet: () -> Unit,
    onDelete: () -> Unit,
    onReplyToTask: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = DuaThemeTokens.colors
    val clipboard = LocalClipboardManager.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val currentStatus = TaskStatus.fromKey(task.status)
    val currentPriority = TaskPriority.fromKey(task.priority)
    val isDone = currentStatus == TaskStatus.COMPLETED
    val effectiveAgent = task.assignedAgentName.trim().ifBlank { "Dua Agent" }

    var statusMenuExpanded by remember { mutableStateOf(false) }
    var overflowMenuExpanded by remember { mutableStateOf(false) }
    var stepsExpanded by rememberSaveable(task.id) { mutableStateOf(false) }
    var deliverableExpanded by rememberSaveable(task.id) { mutableStateOf(true) }
    var replyDraft by rememberSaveable(task.id) { mutableStateOf("") }
    var copiedBanner by remember { mutableStateOf(false) }

    val executionSteps = remember(task, liveSteps) {
        if (liveSteps.isNotEmpty()) {
            liveSteps
        } else {
            buildList {
                add(
                    DuaTraceStep(
                        id = "queued",
                        label = "Created in #${task.channelTag.ifBlank { "Everything" }}",
                        outcome = DuaStepOutcome.COMPLETED,
                    )
                )
                add(
                    DuaTraceStep(
                        id = "priority",
                        label = "Triaged priority · ${currentPriority.label}",
                        outcome = DuaStepOutcome.COMPLETED,
                    )
                )
                if (task.assignedAgentName.isNotBlank()) {
                    val roleLabel = if (task.assignedTeamAgent) "team" else "agent"
                    add(
                        DuaTraceStep(
                            id = "assigned",
                            label = "Assigned to ${task.assignedAgentName} ($roleLabel)",
                            outcome = DuaStepOutcome.COMPLETED,
                        )
                    )
                }
                if (task.attachmentTitle.isNotBlank()) {
                    add(
                        DuaTraceStep(
                            id = "deliverable",
                            label = "Attached deliverable · ${task.attachmentTitle}",
                            outcome = DuaStepOutcome.COMPLETED,
                        )
                    )
                }
                add(
                    DuaTraceStep(
                        id = "status",
                        label = "Status · ${currentStatus.label}",
                        outcome = if (currentStatus == TaskStatus.ON_HOLD) {
                            DuaStepOutcome.CANCELLED
                        } else {
                            DuaStepOutcome.COMPLETED
                        },
                    )
                )
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.canvasBg,
        contentColor = colors.textPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        modifier = Modifier.testTag("task_detail_view_sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding(),
        ) {
            // Top Editorial Bar: Back | Status Dropdown Pill | Overflow Menu
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    onClick = onDismiss,
                    shape = CircleShape,
                    color = colors.surfaceCard,
                    border = BorderStroke(1.dp, colors.hairlineBorder),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("task_view_back_button")
                        .semantics { contentDescription = "Close task view" },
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

                Box {
                    Surface(
                        onClick = { statusMenuExpanded = true },
                        shape = CircleShape,
                        color = colors.surfaceCard,
                        border = BorderStroke(1.dp, colors.hairlineBorder),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("task_view_status_dropdown"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            TaskStatusGlyph(status = currentStatus, size = 18.dp)
                            Text(
                                text = currentStatus.label,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                                color = colors.textPrimary,
                            )
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Change task status",
                                tint = colors.textSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = statusMenuExpanded,
                        onDismissRequest = { statusMenuExpanded = false },
                    ) {
                        TaskStatus.entries.forEach { st ->
                            DropdownMenuItem(
                                leadingIcon = { TaskStatusGlyph(status = st, size = 16.dp) },
                                text = { Text(st.label) },
                                onClick = {
                                    statusMenuExpanded = false
                                    onCycleStatus(st.key)
                                },
                            )
                        }
                    }
                }

                Box {
                    Surface(
                        onClick = { overflowMenuExpanded = true },
                        shape = CircleShape,
                        color = colors.surfaceCard,
                        border = BorderStroke(1.dp, colors.hairlineBorder),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("task_view_overflow_button")
                            .semantics { contentDescription = "More task actions" },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = null,
                                tint = colors.textPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = overflowMenuExpanded,
                        onDismissRequest = { overflowMenuExpanded = false },
                    ) {
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            },
                            text = { Text(if (isDone) "Mark not done" else "Mark done") },
                            onClick = {
                                overflowMenuExpanded = false
                                onCycleStatus(
                                    if (isDone) TaskStatus.READY_FOR_REVIEW.key else TaskStatus.COMPLETED.key
                                )
                            },
                        )
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                            },
                            text = { Text("Copy summary") },
                            onClick = {
                                overflowMenuExpanded = false
                                val summaryText = buildString {
                                    append(task.title)
                                    if (task.summary.isNotBlank()) append("\n\n${task.summary}")
                                    if (task.attachmentTitle.isNotBlank()) {
                                        append("\n\nDeliverable: ${task.attachmentTitle}")
                                        if (task.attachmentBody.isNotBlank()) append("\n${task.attachmentBody}")
                                    }
                                }
                                clipboard.setText(AnnotatedString(summaryText))
                                copiedBanner = true
                            },
                        )
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            },
                            text = { Text("Edit details") },
                            onClick = {
                                overflowMenuExpanded = false
                                onOpenEditSheet()
                            },
                        )
                        HorizontalDivider(color = colors.hairlineBorder)
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(
                                    Icons.Outlined.DeleteOutline,
                                    contentDescription = null,
                                    tint = colors.statusError,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            text = { Text("Delete", color = colors.statusError) },
                            onClick = {
                                overflowMenuExpanded = false
                                onDelete()
                            },
                        )
                    }
                }
            }

            // Scrollable Editorial Content
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colors.surfaceMuted,
                    ) {
                        Text(
                            text = "#${task.channelTag.ifBlank { "Everything" }}",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = colors.accentSoft,
                    ) {
                        Text(
                            text = currentPriority.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.accentBrandText,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    if (task.assignedAgentName.isNotBlank()) {
                        Surface(
                            shape = CircleShape,
                            color = colors.surfaceMuted,
                        ) {
                            Text(
                                text = task.assignedAgentName,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }

                Text(
                    text = task.title,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                )

                if (task.summary.isNotBlank()) {
                    Text(
                        text = task.summary,
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.textSecondary,
                    )
                }

                if (copiedBanner) {
                    Text(
                        text = "Summary copied to clipboard",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.statusSuccess,
                    )
                }

                // Autonomous Run / Approve / Save to Space Actions
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        onClick = if (isRunning) onStopRun else onRunWithAgent,
                        shape = CircleShape,
                        color = if (isRunning) colors.statusErrorBg else colors.accentPrimary,
                        border = if (isRunning) BorderStroke(1.dp, colors.statusError.copy(alpha = 0.35f)) else null,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("task_view_run_agent_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (isRunning) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(15.dp),
                                    color = colors.statusError,
                                    strokeWidth = 2.dp,
                                )
                                Icon(
                                    imageVector = Icons.Rounded.Stop,
                                    contentDescription = null,
                                    tint = colors.statusError,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = "Stop run",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.statusError,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = colors.onAccentPrimary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = if (task.attachmentTitle.isNotBlank()) {
                                        "Re-run $effectiveAgent"
                                    } else {
                                        "Run $effectiveAgent"
                                    },
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.onAccentPrimary,
                                )
                            }
                        }
                    }

                    if (!isRunning && task.attachmentTitle.isNotBlank() && currentStatus == TaskStatus.READY_FOR_REVIEW) {
                        Surface(
                            onClick = { onCycleStatus(TaskStatus.COMPLETED.key) },
                            shape = CircleShape,
                            color = colors.statusSuccessBg,
                            border = BorderStroke(1.dp, colors.statusSuccess.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("task_view_approve_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = colors.statusSuccess,
                                    modifier = Modifier.size(17.dp),
                                )
                                Text(
                                    text = "Approve",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.statusSuccess,
                                )
                            }
                        }
                    }

                    if (onSaveDeliverableToSpace != null && (task.attachmentTitle.isNotBlank() || task.attachmentBody.isNotBlank())) {
                        Surface(
                            onClick = onSaveDeliverableToSpace,
                            shape = CircleShape,
                            color = colors.surfaceCard,
                            border = BorderStroke(1.dp, colors.hairlineBorder),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("task_view_save_space_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.BookmarkAdd,
                                    contentDescription = null,
                                    tint = colors.accentBrandText,
                                    modifier = Modifier.size(17.dp),
                                )
                                Text(
                                    text = "Save to Space",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                                    color = colors.textPrimary,
                                )
                            }
                        }
                    }
                }

                if (isRunning) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.accentSoft,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = colors.accentPrimary,
                                strokeWidth = 2.dp,
                            )
                            DuaTextShimmer(
                                text = activeStepLabel.ifBlank { "$effectiveAgent executing task…" },
                                style = DuaShimmerStyle.WarmClaySweep,
                                textStyle = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }

                if (!executionError.isNullOrBlank()) {
                    DuaAlert(
                        title = "Agent run failed",
                        message = executionError,
                        tone = DuaTone.ERROR,
                    )
                }

                // Attached Deliverable Preview Card
                if (task.attachmentTitle.isNotBlank() || task.attachmentBody.isNotBlank()) {
                    Surface(
                        onClick = { deliverableExpanded = !deliverableExpanded },
                        shape = RoundedCornerShape(18.dp),
                        color = colors.surfaceCard,
                        border = BorderStroke(1.dp, colors.hairlineBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("task_view_deliverable_card"),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Description,
                                        contentDescription = null,
                                        tint = colors.accentBrandText,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = task.attachmentTitle.ifBlank { "Attached deliverable" },
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = AnthropicSerifFontFamily,
                                            fontWeight = FontWeight.Medium,
                                        ),
                                        color = colors.textPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Icon(
                                    imageVector = if (deliverableExpanded) {
                                        Icons.Rounded.ExpandLess
                                    } else {
                                        Icons.AutoMirrored.Rounded.KeyboardArrowRight
                                    },
                                    contentDescription = if (deliverableExpanded) "Collapse deliverable" else "Read deliverable",
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            if (task.attachmentBody.isNotBlank()) {
                                Text(
                                    text = task.attachmentBody,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary,
                                    maxLines = if (deliverableExpanded) Int.MAX_VALUE else 3,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                // Collapsible Steps Accordion: "> N earlier steps" / "v Hide steps"
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val showTimeline = stepsExpanded || isRunning || liveSteps.isNotEmpty()
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(role = Role.Button) { stepsExpanded = !stepsExpanded }
                            .padding(horizontal = 4.dp, vertical = 6.dp)
                            .testTag("task_view_steps_toggle"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = if (showTimeline) {
                                Icons.Rounded.ExpandMore
                            } else {
                                Icons.AutoMirrored.Rounded.KeyboardArrowRight
                            },
                            contentDescription = if (showTimeline) "Hide steps" else "Show earlier steps",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = if (isRunning) {
                                "Live execution steps (${executionSteps.size})"
                            } else if (showTimeline) {
                                "Hide steps"
                            } else {
                                "${executionSteps.size} earlier steps"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textSecondary,
                        )
                    }

                    AnimatedVisibility(
                        visible = showTimeline,
                        enter = expandVertically(),
                        exit = shrinkVertically(),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = colors.surfaceMuted,
                            border = BorderStroke(1.dp, colors.hairlineBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            DuaTraceTimeline(
                                steps = executionSteps,
                                lineColor = colors.hairlineBorder,
                                completedColor = colors.accentPrimary,
                                failedColor = colors.statusError,
                                cancelledColor = colors.textSecondary,
                                modifier = Modifier.padding(14.dp),
                            )
                        }
                    }
                }
            }

            // Bottom "Reply to task" Pill Bar
            Surface(
                shape = CircleShape,
                color = colors.surfaceCard,
                border = BorderStroke(1.dp, colors.hairlineBorder),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .heightIn(min = 52.dp),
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
                        if (replyDraft.isEmpty()) {
                            Text(
                                text = if (isRunning) {
                                    "$effectiveAgent is working…"
                                } else {
                                    "Instruct $effectiveAgent to refine…"
                                },
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        BasicTextField(
                            value = replyDraft,
                            onValueChange = { replyDraft = it },
                            enabled = !isRunning,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.textPrimary),
                            cursorBrush = SolidColor(colors.accentPrimary),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(
                                onSend = {
                                    if (!isRunning && replyDraft.isNotBlank()) {
                                        val msg = replyDraft.trim()
                                        replyDraft = ""
                                        onReplyToTask(msg)
                                    }
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("task_view_reply_input"),
                        )
                    }

                    val canSend = !isRunning && replyDraft.isNotBlank()
                    Surface(
                        onClick = {
                            if (isRunning) {
                                onStopRun()
                            } else if (canSend) {
                                val msg = replyDraft.trim()
                                replyDraft = ""
                                onReplyToTask(msg)
                            }
                        },
                        shape = CircleShape,
                        color = when {
                            isRunning -> colors.statusErrorBg
                            canSend -> colors.accentPrimary
                            else -> colors.surfaceMuted
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("task_view_reply_send")
                            .semantics {
                                contentDescription = if (isRunning) "Stop agent run" else "Send AI instruction to task"
                            },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isRunning) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.Send,
                                contentDescription = null,
                                tint = when {
                                    isRunning -> colors.statusError
                                    canSend -> colors.onAccentPrimary
                                    else -> colors.textSecondary
                                },
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
