package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Channel
import com.example.data.TaskPriority
import com.example.data.TaskStatus
import com.example.data.WorkspaceTask
import com.example.ui.components.resolveTileColor
import com.example.ui.theme.AnthropicSerifFontFamily
import com.example.ui.theme.BrandClay
import com.example.ui.theme.DuaThemeTokens
import com.example.ui.theme.OnAccentWhite
import com.example.ui.theme.TileBrown
import com.example.ui.theme.TilePink
import com.example.ui.theme.TileYellow
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun TaskStatusGlyph(
    status: TaskStatus,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
) {
    val colors = DuaThemeTokens.colors
    val ringColor = when (status) {
        TaskStatus.NEEDS_INPUT -> colors.statusAmber
        TaskStatus.READY_FOR_REVIEW -> colors.statusSuccess
        TaskStatus.WORKING -> colors.statusInfo
        TaskStatus.ON_HOLD -> colors.textSecondary
        TaskStatus.COMPLETED -> colors.statusSuccess
    }
    val isCompleted = status == TaskStatus.COMPLETED

    var previousStatus by remember { mutableStateOf(status) }
    val burstProgress = remember { Animatable(0f) }

    LaunchedEffect(status) {
        if (previousStatus != TaskStatus.COMPLETED && isCompleted) {
            burstProgress.snapTo(0f)
            burstProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing),
            )
        } else if (!isCompleted) {
            burstProgress.snapTo(0f)
        }
        previousStatus = status
    }

    val fillScale by animateFloatAsState(
        targetValue = if (isCompleted) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 0.56f,
            stiffness = 460f,
        ),
        label = "task_status_fill_scale",
    )
    val checkDrawProgress by animateFloatAsState(
        targetValue = if (isCompleted) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (isCompleted) 300 else 120,
            delayMillis = if (isCompleted) 65 else 0,
            easing = FastOutSlowInEasing,
        ),
        label = "task_check_draw",
    )
    val checkMeasure = remember { PathMeasure() }
    val fullCheckPath = remember { Path() }
    val segmentCheckPath = remember { Path() }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val strokePx = 2.dp.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            val baseRadius = this.size.minDimension / 2f
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f

            val burst = burstProgress.value
            if (burst > 0f && burst < 1f) {
                val burstFade = (1f - burst).coerceIn(0f, 1f)
                drawCircle(
                    color = colors.statusSuccess.copy(alpha = 0.52f * burstFade),
                    radius = baseRadius * (0.95f + 0.78f * burst),
                    style = Stroke(width = 1.6.dp.toPx() * (1f - 0.45f * burst)),
                )
                val dotCount = 6
                val sparkleOrbit = baseRadius * (1.0f + 1.05f * burst)
                for (i in 0 until dotCount) {
                    val angleRad = Math.toRadians(i * (360.0 / dotCount) - 30.0)
                    val dotColor = if (i % 2 == 0) colors.statusSuccess else colors.accentPrimary
                    drawCircle(
                        color = dotColor.copy(alpha = 0.85f * burstFade),
                        radius = 1.8.dp.toPx() * (1f - 0.5f * burst),
                        center = Offset(
                            x = cx + (sparkleOrbit * cos(angleRad)).toFloat(),
                            y = cy + (sparkleOrbit * sin(angleRad)).toFloat(),
                        ),
                    )
                }
            }

            when (status) {
                TaskStatus.NEEDS_INPUT -> {
                    drawArc(
                        color = ringColor.copy(alpha = 0.25f),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = ringColor,
                        startAngle = -90f,
                        sweepAngle = 225f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round),
                    )
                }

                TaskStatus.READY_FOR_REVIEW -> {
                    drawCircle(
                        color = ringColor,
                        radius = (this.size.minDimension - strokePx) / 2f,
                        style = Stroke(width = strokePx),
                    )
                }

                TaskStatus.WORKING -> {
                    drawArc(
                        color = ringColor,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(
                            width = strokePx,
                            cap = StrokeCap.Round,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f),
                        ),
                    )
                }

                TaskStatus.ON_HOLD -> {
                    val r = (this.size.minDimension - strokePx * 1.4f) / 2f
                    val dotCount = 10
                    for (i in 0 until dotCount) {
                        val angleRad = Math.toRadians((i * (360.0 / dotCount)))
                        drawCircle(
                            color = ringColor.copy(alpha = 0.72f),
                            radius = strokePx * 0.6f,
                            center = Offset(
                                x = cx + (r * cos(angleRad)).toFloat(),
                                y = cy + (r * sin(angleRad)).toFloat(),
                            ),
                        )
                    }
                }

                TaskStatus.COMPLETED -> {
                    drawCircle(
                        color = ringColor.copy(alpha = 0.22f),
                        radius = baseRadius,
                    )
                }
            }

            if (fillScale > 0.01f) {
                drawCircle(
                    color = colors.statusSuccess,
                    radius = (baseRadius * fillScale).coerceAtLeast(0f),
                )
            }

            if (checkDrawProgress > 0.01f) {
                val w = this.size.width
                val h = this.size.height
                fullCheckPath.reset()
                fullCheckPath.moveTo(w * 0.27f, h * 0.53f)
                fullCheckPath.lineTo(w * 0.44f, h * 0.69f)
                fullCheckPath.lineTo(w * 0.74f, h * 0.34f)
                checkMeasure.setPath(fullCheckPath, false)
                segmentCheckPath.reset()
                checkMeasure.getSegment(
                    startDistance = 0f,
                    stopDistance = checkMeasure.length * checkDrawProgress.coerceIn(0f, 1f),
                    destination = segmentCheckPath,
                    startWithMoveTo = true,
                )
                drawPath(
                    path = segmentCheckPath,
                    color = OnAccentWhite,
                    style = Stroke(
                        width = (this.size.minDimension * 0.13f).coerceAtLeast(1.8.dp.toPx()),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )
            }
        }
    }
}

@Composable
fun ChannelGlyphIcon(
    channel: Channel,
    modifier: Modifier = Modifier,
) {
    val nameLower = channel.name.lowercase()
    val (icon, tint) = when {
        nameLower == "everything" -> Icons.Outlined.Layers to TileBrown
        nameLower == "dua-adk" -> Icons.Outlined.CheckBox to TilePink
        nameLower == "dua-gen-ai" -> Icons.Rounded.Bolt to BrandClay
        nameLower == "dua-langgraph" -> Icons.Rounded.Favorite to TileYellow
        nameLower == "duet" -> Icons.Outlined.CheckBox to TileBrown
        else -> Icons.Rounded.Tag to resolveTileColor(channel.badgeColor)
    }
    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = tint,
        modifier = modifier.size(19.dp),
    )
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun TaskRowItem(
    task: WorkspaceTask,
    isRunning: Boolean = false,
    activeStepLabel: String = "",
    onRunTask: (() -> Unit)? = null,
    onStopRun: (() -> Unit)? = null,
    onCycleStatus: () -> Unit,
    onToggleComplete: () -> Unit,
    onOpenTask: () -> Unit,
    onOpenChannel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DuaThemeTokens.colors
    val status = TaskStatus.fromKey(task.status)
    val isCompleted = status == TaskStatus.COMPLETED
    val priority = TaskPriority.fromKey(task.priority)
    val statusTint = when (status) {
        TaskStatus.NEEDS_INPUT -> colors.statusAmber
        TaskStatus.READY_FOR_REVIEW -> colors.statusSuccess
        TaskStatus.WORKING -> colors.statusInfo
        TaskStatus.ON_HOLD -> colors.textSecondary
        TaskStatus.COMPLETED -> colors.statusSuccess
    }
    val ageLabel = remember(task.updatedAt, task.createdAt) {
        formatRelativeTaskAge((task.updatedAt ?: task.createdAt)?.toDate()?.time)
    }

    var previousCompleted by remember(task.id) { mutableStateOf(isCompleted) }
    val flashAlpha = remember(task.id) { Animatable(0f) }
    val pulseScale = remember(task.id) { Animatable(1f) }

    LaunchedEffect(isCompleted) {
        if (!previousCompleted && isCompleted) {
            flashAlpha.snapTo(0.72f)
            pulseScale.snapTo(0.982f)
            pulseScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.62f, stiffness = 420f),
            )
            flashAlpha.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 720, easing = FastOutSlowInEasing),
            )
        }
        previousCompleted = isCompleted
    }

    val titleColor by animateColorAsState(
        targetValue = if (isCompleted) colors.textSecondary else colors.textPrimary,
        animationSpec = tween(durationMillis = 260),
        label = "task_title_color",
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = pulseScale.value
                scaleY = pulseScale.value
            }
            .clip(RoundedCornerShape(16.dp))
            .background(colors.statusSuccessBg.copy(alpha = flashAlpha.value))
            .clickable(onClick = onOpenTask)
            .testTag("task_row_${task.id}")
            .padding(vertical = 6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .clip(CircleShape)
                    .combinedClickable(
                        role = Role.Button,
                        onClick = onCycleStatus,
                        onLongClick = onToggleComplete,
                    )
                    .testTag("task_status_ring_${task.id}")
                    .semantics {
                        contentDescription = "Cycle status or long-press to complete ${task.title}"
                    },
                contentAlignment = Alignment.Center,
            ) {
                TaskStatusGlyph(status = status, size = 21.dp)
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 16.5.sp,
                            fontWeight = FontWeight.Medium,
                            textDecoration = if (isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                        ),
                        color = titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = ageLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = if (isRunning) "Running" else status.label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isRunning) colors.accentBrandText else statusTint,
                        maxLines = 1,
                        modifier = Modifier.align(Alignment.CenterVertically),
                    )
                    val subtitleNote = if (isRunning && activeStepLabel.isNotBlank()) {
                        activeStepLabel
                    } else {
                        task.summary
                    }
                    if (subtitleNote.isNotBlank()) {
                        Text(
                            text = "· $subtitleNote",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.align(Alignment.CenterVertically),
                        )
                    }
                    if (task.channelTag.isNotBlank()) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.CenterVertically)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(role = Role.Button, onClick = onOpenChannel)
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = BrandClay,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "#${task.channelTag}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                                maxLines = 1,
                            )
                        }
                    }
                }

                if (priority != TaskPriority.CAN_WAIT || task.assignedAgentName.isNotBlank()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(top = 2.dp),
                    ) {
                        if (priority != TaskPriority.CAN_WAIT) {
                            val badgeBg = if (priority == TaskPriority.URGENT) {
                                colors.statusErrorBg
                            } else {
                                colors.statusAmberBg
                            }
                            val badgeFg = if (priority == TaskPriority.URGENT) {
                                colors.statusError
                            } else {
                                colors.statusAmber
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = badgeBg,
                                border = BorderStroke(0.5.dp, badgeFg.copy(alpha = 0.28f)),
                            ) {
                                Text(
                                    text = priority.label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                    color = badgeFg,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }

                        if (task.assignedAgentName.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (task.assignedTeamAgent) colors.accentSoft else colors.surfaceMuted,
                                border = BorderStroke(
                                    0.5.dp,
                                    if (task.assignedTeamAgent) {
                                        colors.accentPrimary.copy(alpha = 0.35f)
                                    } else {
                                        colors.hairlineBorder
                                    },
                                ),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = if (task.assignedTeamAgent) {
                                            Icons.Outlined.Groups
                                        } else {
                                            Icons.Outlined.SmartToy
                                        },
                                        contentDescription = null,
                                        tint = if (task.assignedTeamAgent) colors.accentBrandText else colors.textSecondary,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Text(
                                        text = task.assignedAgentName,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                        color = if (task.assignedTeamAgent) colors.accentBrandText else colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (!isCompleted && (onRunTask != null || (isRunning && onStopRun != null))) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (isRunning) colors.statusErrorBg else colors.accentSoft)
                        .clickable(role = Role.Button) {
                            if (isRunning) onStopRun?.invoke() else onRunTask?.invoke()
                        }
                        .testTag("task_run_button_${task.id}")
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
                            modifier = Modifier.size(20.dp),
                            color = colors.statusError,
                            strokeWidth = 2.dp,
                        )
                        Icon(
                            imageVector = Icons.Rounded.Stop,
                            contentDescription = null,
                            tint = colors.statusError,
                            modifier = Modifier.size(11.dp),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = colors.accentBrandText,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }

        if (task.attachmentTitle.isNotBlank() || task.attachmentBody.isNotBlank()) {
            val connectorColor = colors.hairlineBorder
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, end = 12.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Canvas(
                    modifier = Modifier
                        .width(56.dp)
                        .height(72.dp),
                ) {
                    val startX = 24.dp.toPx()
                    val endX = size.width
                    val curveY = 56.dp.toPx()
                    val corner = 14.dp.toPx()
                    val path = Path().apply {
                        moveTo(startX, 0f)
                        lineTo(startX, curveY - corner)
                        quadraticTo(startX, curveY, startX + corner, curveY)
                        lineTo(endX, curveY)
                    }
                    drawPath(
                        path = path,
                        color = connectorColor,
                        style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round),
                    )
                }

                Surface(
                    onClick = onOpenTask,
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surfaceCard,
                    border = BorderStroke(1.dp, colors.hairlineBorder),
                    shadowElevation = 1.dp,
                    modifier = Modifier
                        .weight(1f)
                        .width(196.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (task.attachmentTitle.isNotBlank()) {
                            Text(
                                text = task.attachmentTitle,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = AnthropicSerifFontFamily,
                                    fontWeight = FontWeight.Normal,
                                    fontSize = 15.sp,
                                    lineHeight = 20.sp,
                                ),
                                color = colors.textPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (task.attachmentMeta.isNotBlank()) {
                            Text(
                                text = task.attachmentMeta,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary,
                            )
                        }
                        if (task.attachmentBody.isNotBlank()) {
                            Text(
                                text = task.attachmentBody,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatRelativeTaskAge(epochMs: Long?): String {
    if (epochMs == null || epochMs <= 0L) return "now"
    val diffMs = (System.currentTimeMillis() - epochMs).coerceAtLeast(0L)
    val mins = diffMs / 60_000L
    val hours = mins / 60L
    val days = hours / 24L
    return when {
        mins < 2L -> "now"
        mins < 60L -> "${mins}m"
        hours < 24L -> "${hours}h"
        else -> "${days}d"
    }
}
