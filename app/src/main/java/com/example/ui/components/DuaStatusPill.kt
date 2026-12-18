package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.DuaThemeTokens
import com.example.ui.theme.LightStatusSuccess

enum class DuaStepOutcome {
    COMPLETED,
    FAILED,
    CANCELLED,
}

data class DuaTraceStep(
    val id: String,
    val label: String,
    val outcome: DuaStepOutcome,
    val durationLabel: String? = null,
)

sealed interface DuaRunStatus {
    val isActive: Boolean
        get() = this is Thinking || this is ToolCall || this is Streaming

    val steps: List<DuaTraceStep>
        get() = when (this) {
            is Completed -> traceSteps
            is Stopped -> traceSteps
            is Error -> traceSteps
            else -> emptyList()
        }

    val isExpandable: Boolean
        get() = steps.isNotEmpty()

    data object Idle : DuaRunStatus

    data class Thinking(
        val label: String,
    ) : DuaRunStatus

    data class ToolCall(
        val label: String,
        /** Null renders an indeterminate gliding 2dp hairline beam. */
        val progress: Float? = null,
    ) : DuaRunStatus

    data class Streaming(
        val label: String,
    ) : DuaRunStatus

    data class Completed(
        val summary: String,
        val traceSteps: List<DuaTraceStep> = emptyList(),
    ) : DuaRunStatus

    data class Stopped(
        val summary: String,
        /**
         * True only when cancelled mid-stream (Phase 3) with partial text on screen.
         * When false (early stop in Thinking/ToolCall), callers should omit any empty
         * bubble or inline "— stopped" marker and render only this pill.
         */
        val hasPartialOutput: Boolean,
        val traceSteps: List<DuaTraceStep> = emptyList(),
    ) : DuaRunStatus

    data class Error(
        val summary: String,
        val traceSteps: List<DuaTraceStep> = emptyList(),
    ) : DuaRunStatus
}

/**
 * Minimal frosted capsule status pill with an expandable hairline trace accordion.
 *
 * - Visual pill stays compact (28.dp height) inside a 48.dp minimum touch target.
 * - Retry sits as a sibling 48.dp target so tapping Retry never toggles the trace accordion.
 * - Uses [MaterialTheme.colorScheme] roles and [DuaThemeTokens] tokens with strings.xml labels.
 */
@Composable
fun DuaStatusPill(
    status: DuaRunStatus,
    modifier: Modifier = Modifier,
    shimmerStyle: DuaShimmerStyle = DuaShimmerStyle.WarmClaySweep,
    shimmerPace: DuaShimmerPace = DuaShimmerPace.BALANCED,
    expanded: Boolean = false,
    onToggleExpanded: () -> Unit = {},
    onRetry: (() -> Unit)? = null,
    whisperPhrases: List<String> = emptyList(),
) {
    if (status is DuaRunStatus.Idle) return

    val spacing = DuaThemeTokens.spacing
    val strokes = DuaThemeTokens.strokes
    val reduceMotion = rememberReduceMotion()
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.background.luminance() < 0.5f

    val accentColor = if (isDark) colorScheme.primary else LightStatusSuccess
    val pillBackground = colorScheme.surface.copy(alpha = if (isDark) 0.92f else 0.94f)
    val pillBorderColor = when (status) {
        is DuaRunStatus.Error -> colorScheme.error.copy(alpha = 0.45f)
        else -> colorScheme.outline
    }
    val expandedStateText = stringResource(
        if (expanded) R.string.dua_status_trace_expanded else R.string.dua_status_trace_collapsed,
    )

    Column(
        modifier = modifier.animateContentSize(
            animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        ),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.space1),
        ) {
            val pillInteractive = status.isExpandable
            val interactionSource = remember { MutableInteractionSource() }
            val outerClickModifier = if (pillInteractive) {
                Modifier
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Button,
                        onClick = onToggleExpanded,
                    )
                    .semantics {
                        stateDescription = expandedStateText
                    }
                    .testTag("dua_status_pill")
            } else {
                Modifier
                    .sizeIn(minHeight = 48.dp)
                    .testTag("dua_status_pill")
            }

            Box(
                modifier = outerClickModifier,
                contentAlignment = Alignment.CenterStart,
            ) {
                Surface(
                    shape = CircleShape,
                    color = pillBackground,
                    border = BorderStroke(strokes.hairline, pillBorderColor),
                    modifier = Modifier.height(28.dp),
                ) {
                    AnimatedContent(
                        targetState = status,
                        contentKey = { it::class },
                        transitionSpec = {
                            fadeIn(tween(150)) togetherWith fadeOut(tween(150)) using
                                SizeTransform(clip = false)
                        },
                        label = "dua_status_pill_phase",
                    ) { current ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(spacing.space2),
                            modifier = Modifier
                                .padding(horizontal = spacing.space3)
                                .height(28.dp),
                        ) {
                            when (current) {
                                is DuaRunStatus.Thinking,
                                is DuaRunStatus.Streaming,
                                -> {
                                    val label = if (current is DuaRunStatus.Thinking) {
                                        current.label
                                    } else {
                                        (current as DuaRunStatus.Streaming).label
                                    }
                                    DuaBreathingDot(
                                        color = accentColor,
                                        reduceMotion = reduceMotion,
                                        pace = shimmerPace,
                                    )
                                    DuaTextShimmer(
                                        text = label,
                                        style = shimmerStyle,
                                        pace = shimmerPace,
                                        textStyle = MaterialTheme.typography.labelMedium,
                                        whisperPhrases = if (current is DuaRunStatus.Thinking) {
                                            whisperPhrases
                                        } else {
                                            emptyList()
                                        },
                                    )
                                }

                                is DuaRunStatus.ToolCall -> {
                                    DuaTextShimmer(
                                        text = current.label,
                                        style = shimmerStyle,
                                        pace = shimmerPace,
                                        textStyle = MaterialTheme.typography.labelMedium,
                                    )
                                    DuaHairlineProgressBar(
                                        progress = current.progress,
                                        trackColor = colorScheme.outline.copy(alpha = 0.35f),
                                        indicatorColor = accentColor,
                                        reduceMotion = reduceMotion,
                                    )
                                }

                                is DuaRunStatus.Completed -> {
                                    DuaStaticDot(color = accentColor)
                                    Text(
                                        text = current.summary,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.semantics {
                                            liveRegion = LiveRegionMode.Polite
                                        },
                                    )
                                    if (current.traceSteps.isNotEmpty()) {
                                        DuaChevronIcon(
                                            expanded = expanded,
                                            color = colorScheme.onSurfaceVariant,
                                            reduceMotion = reduceMotion,
                                        )
                                    }
                                }

                                is DuaRunStatus.Stopped -> {
                                    DuaStaticDot(color = colorScheme.onSurfaceVariant)
                                    Text(
                                        text = current.summary,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.semantics {
                                            liveRegion = LiveRegionMode.Polite
                                        },
                                    )
                                    if (current.traceSteps.isNotEmpty()) {
                                        DuaChevronIcon(
                                            expanded = expanded,
                                            color = colorScheme.onSurfaceVariant,
                                            reduceMotion = reduceMotion,
                                        )
                                    }
                                }

                                is DuaRunStatus.Error -> {
                                    DuaStaticDot(color = colorScheme.error)
                                    Text(
                                        text = current.summary,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colorScheme.error,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.semantics {
                                            liveRegion = LiveRegionMode.Polite
                                        },
                                    )
                                    if (current.traceSteps.isNotEmpty()) {
                                        DuaChevronIcon(
                                            expanded = expanded,
                                            color = colorScheme.error,
                                            reduceMotion = reduceMotion,
                                        )
                                    }
                                }

                                DuaRunStatus.Idle -> Unit
                            }
                        }
                    }
                }
            }

            if (status is DuaRunStatus.Error && onRetry != null) {
                Box(
                    modifier = Modifier
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = LocalIndication.current,
                            role = Role.Button,
                            onClick = onRetry,
                        )
                        .testTag("dua_status_retry_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.dua_status_retry),
                        style = MaterialTheme.typography.labelMedium,
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = spacing.space3),
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = expanded && status.isExpandable,
            enter = fadeIn(tween(150)) + expandVertically(tween(180)),
            exit = fadeOut(tween(120)) + shrinkVertically(tween(150)),
        ) {
            DuaTraceTimeline(
                steps = status.steps,
                lineColor = colorScheme.outline,
                completedColor = accentColor,
                failedColor = colorScheme.error,
                cancelledColor = colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(
                    start = spacing.space3,
                    top = 2.dp,
                    bottom = spacing.space1,
                ),
            )
        }
    }
}

@Composable
private fun DuaBreathingDot(
    color: Color,
    reduceMotion: Boolean,
    pace: DuaShimmerPace,
) {
    val transition = rememberInfiniteTransition(label = "dua_breathing_dot")
    val pulseState = transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = pace.durationMillis / 2,
                easing = FastOutSlowInEasing,
            ),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "dua_dot_pulse",
    )

    Canvas(
        modifier = Modifier
            .size(6.dp)
            .clearAndSetSemantics {}
            .graphicsLayer {
                alpha = if (reduceMotion) 0.85f else pulseState.value
                if (!reduceMotion) {
                    val scale = 0.85f + 0.2f * pulseState.value
                    scaleX = scale
                    scaleY = scale
                }
            },
    ) {
        drawCircle(color = color)
    }
}

@Composable
private fun DuaStaticDot(color: Color) {
    Canvas(
        modifier = Modifier
            .size(5.dp)
            .clearAndSetSemantics {},
    ) {
        drawCircle(color = color)
    }
}

@Composable
private fun DuaHairlineProgressBar(
    progress: Float?,
    trackColor: Color,
    indicatorColor: Color,
    reduceMotion: Boolean,
) {
    val animatedDeterminate by animateFloatAsState(
        targetValue = (progress ?: 0f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "dua_progress_determinate",
    )
    val infiniteTransition = rememberInfiniteTransition(label = "dua_progress_indeterminate")
    val glideState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "dua_progress_glide",
    )

    Canvas(
        modifier = Modifier
            .width(56.dp)
            .height(2.dp) // 2.dp hairline legibility on high-DPI mobile screens
            .clearAndSetSemantics {},
    ) {
        val radius = size.height / 2f
        val centerY = size.height / 2f
        val usableWidth = (size.width - size.height).coerceAtLeast(0f)

        // Subtle track
        drawLine(
            color = trackColor,
            start = Offset(radius, centerY),
            end = Offset(radius + usableWidth, centerY),
            strokeWidth = size.height,
            cap = StrokeCap.Round,
        )

        if (progress != null) {
            val endX = radius + usableWidth * animatedDeterminate
            drawLine(
                color = indicatorColor,
                start = Offset(radius, centerY),
                end = Offset(endX, centerY),
                strokeWidth = size.height,
                cap = StrokeCap.Round,
            )
        } else if (reduceMotion) {
            val segWidth = usableWidth * 0.4f
            val startX = radius + (usableWidth - segWidth) / 2f
            drawLine(
                color = indicatorColor.copy(alpha = 0.7f),
                start = Offset(startX, centerY),
                end = Offset(startX + segWidth, centerY),
                strokeWidth = size.height,
                cap = StrokeCap.Round,
            )
        } else {
            val segWidth = usableWidth * 0.42f
            val rawStart = -segWidth + (usableWidth + segWidth) * glideState.value
            val startX = (radius + rawStart).coerceIn(radius, radius + usableWidth)
            val endX = (radius + rawStart + segWidth).coerceIn(radius, radius + usableWidth)
            if (endX > startX) {
                drawLine(
                    color = indicatorColor,
                    start = Offset(startX, centerY),
                    end = Offset(endX, centerY),
                    strokeWidth = size.height,
                    cap = StrokeCap.Round,
                )
            }
        }
    }
}

@Composable
private fun DuaChevronIcon(
    expanded: Boolean,
    color: Color,
    reduceMotion: Boolean,
) {
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 160),
        label = "dua_chevron_rotation",
    )

    Canvas(
        modifier = Modifier
            .size(10.dp)
            .clearAndSetSemantics {}
            .graphicsLayer { rotationZ = rotation },
    ) {
        val path = Path().apply {
            moveTo(size.width * 0.15f, size.height * 0.35f)
            lineTo(size.width * 0.5f, size.height * 0.7f)
            lineTo(size.width * 0.85f, size.height * 0.35f)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(
                width = 1.4.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )
    }
}
