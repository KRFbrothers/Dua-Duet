package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.DuaThemeTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.hypot

private const val HOLD_VOICE_DURATION_MS = 450L

/**
 * Floating Smart Pill FAB <-> 66dp Wave-Fold Orb for Dua.
 *
 * - Strictly @dua Warm Paper & Brand Clay tokens (zero green/teal/cyan/purple).
 * - 4 states: Idle ("Ask Dua"), Thinking ("Thinking..." shimmer), Approval ("N Approvals"), Voice ("Listening...").
 * - Smoothly morphs between expanded capsule pill and collapsed 66dp ambient orb while keeping
 *   the underlying [DuaWaveFoldOrb] continuous with zero phase jump.
 * - Supports quick tap ([onTap]) and 450ms hold-to-voice ([onLongPressVoice]) with circular sweep
 *   feedback and >8dp drag cancellation so list scrolling never misfires voice capture.
 */
@Composable
fun DuaSmartPillFab(
    state: DuaSmartOrbState,
    onTap: () -> Unit,
    onLongPressVoice: () -> Unit,
    modifier: Modifier = Modifier,
    pendingApprovals: Int = 1,
    isCollapsed: Boolean = false,
    morphMode: DuaOrbMorphMode = DuaOrbMorphMode.AUTO_LOOP,
    micRms: Float = 0f,
    onHoldCancelled: (() -> Unit)? = null,
    onTelemetryUpdate: ((DuaOrbTelemetry) -> Unit)? = null,
    testTagName: String = "dua_smart_pill_fab",
) {
    val isDark = DuaThemeTokens.colors.isDark
    val reduceMotion = rememberReduceMotion()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val currentOnTap by rememberUpdatedState(onTap)
    val currentOnLongPressVoice by rememberUpdatedState(onLongPressVoice)
    val currentOnHoldCancelled by rememberUpdatedState(onHoldCancelled)

    var isPressed by remember { mutableStateOf(false) }
    var holdProgress by remember { mutableFloatStateOf(0f) }

    val safeApprovals = pendingApprovals.coerceAtLeast(1)
    val pillLabel = when (state) {
        DuaSmartOrbState.IDLE -> "Ask Dua"
        DuaSmartOrbState.THINKING -> "Thinking…"
        DuaSmartOrbState.APPROVAL -> if (safeApprovals == 1) "1 Approval" else "$safeApprovals Approvals"
        DuaSmartOrbState.VOICE -> "Listening…"
    }

    val targetContainerColor = if (isCollapsed) {
        Color.Transparent
    } else if (isDark) {
        when (state) {
            DuaSmartOrbState.IDLE, DuaSmartOrbState.THINKING -> Color(0xFF1E1E1C)
            DuaSmartOrbState.APPROVAL -> Color(0xFFFFA359)
            DuaSmartOrbState.VOICE -> Color(0xFFFAF9F5)
        }
    } else {
        when (state) {
            DuaSmartOrbState.IDLE, DuaSmartOrbState.THINKING -> Color(0xFFFFFFFF).copy(alpha = 0.96f)
            DuaSmartOrbState.APPROVAL -> Color(0xFFD97757)
            DuaSmartOrbState.VOICE -> Color(0xFF141413)
        }
    }

    val targetBorderColor = if (isCollapsed) {
        Color.Transparent
    } else if (isDark) {
        when (state) {
            DuaSmartOrbState.IDLE, DuaSmartOrbState.THINKING -> Color(0xFF696964)
            DuaSmartOrbState.APPROVAL -> Color(0xFFFFA359)
            DuaSmartOrbState.VOICE -> Color(0xFFFAF9F5)
        }
    } else {
        when (state) {
            DuaSmartOrbState.IDLE, DuaSmartOrbState.THINKING -> Color(0xFFE3DACC)
            DuaSmartOrbState.APPROVAL -> Color(0xFFD97757)
            DuaSmartOrbState.VOICE -> Color(0xFF141413)
        }
    }

    val targetInkColor = if (isDark) {
        when (state) {
            DuaSmartOrbState.IDLE, DuaSmartOrbState.THINKING -> Color(0xFFFAF9F5)
            DuaSmartOrbState.APPROVAL -> Color(0xFF141413)
            DuaSmartOrbState.VOICE -> Color(0xFF141413)
        }
    } else {
        when (state) {
            DuaSmartOrbState.IDLE, DuaSmartOrbState.THINKING -> Color(0xFF141413)
            DuaSmartOrbState.APPROVAL -> Color(0xFF141413)
            DuaSmartOrbState.VOICE -> Color(0xFFFAF9F5)
        }
    }

    val thinkingBaseInk = if (isDark) Color(0xFFADADB1) else Color(0xFF57534E)
    val thinkingHighlightInk = if (isDark) Color(0xFFFFA359) else Color(0xFFA8472A)

    val containerColor by animateColorAsState(
        targetValue = targetContainerColor,
        animationSpec = if (reduceMotion) tween(0) else tween(220),
        label = "smart_pill_bg",
    )
    val borderColor by animateColorAsState(
        targetValue = targetBorderColor,
        animationSpec = if (reduceMotion) tween(0) else tween(220),
        label = "smart_pill_border",
    )
    val inkColor by animateColorAsState(
        targetValue = targetInkColor,
        animationSpec = if (reduceMotion) tween(0) else tween(220),
        label = "smart_pill_ink",
    )

    val orbSize by animateDpAsState(
        targetValue = if (isCollapsed) 66.dp else 38.dp,
        animationSpec = if (reduceMotion) tween(0) else spring(
            dampingRatio = 0.78f,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "smart_pill_orb_size",
    )
    val startPadding by animateDpAsState(
        targetValue = if (isCollapsed) 0.dp else 6.dp,
        animationSpec = if (reduceMotion) tween(0) else tween(220),
        label = "smart_pill_pad_start",
    )
    val endPadding by animateDpAsState(
        targetValue = if (isCollapsed) 0.dp else 15.dp,
        animationSpec = if (reduceMotion) tween(0) else tween(220),
        label = "smart_pill_pad_end",
    )
    val verticalPadding by animateDpAsState(
        targetValue = if (isCollapsed) 0.dp else 5.dp,
        animationSpec = if (reduceMotion) tween(0) else tween(220),
        label = "smart_pill_pad_vert",
    )
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && !reduceMotion) 0.93f else 1f,
        animationSpec = spring(
            dampingRatio = 0.62f,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "smart_pill_press_scale",
    )

    val dragSlopPx = with(density) { 8.dp.toPx() }
    val accessibleDesc = "$pillLabel. Tap to open, hold to speak"

    Surface(
        shape = CircleShape,
        color = containerColor,
        border = if (isCollapsed) null else BorderStroke(1.dp, borderColor),
        shadowElevation = if (isCollapsed) 0.dp else if (isDark) 10.dp else 6.dp,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .testTag(testTagName)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription = accessibleDesc
                onClick(label = pillLabel) {
                    currentOnTap()
                    true
                }
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val startPos = down.position
                    val startMs = System.currentTimeMillis()
                    var holdFired = false
                    var cancelledByDrag = false
                    isPressed = true
                    holdProgress = 0f

                    val timerJob = scope.launch {
                        while (!holdFired && !cancelledByDrag) {
                            val elapsed = System.currentTimeMillis() - startMs
                            val p = (elapsed.toFloat() / HOLD_VOICE_DURATION_MS).coerceIn(0f, 1f)
                            holdProgress = p
                            if (elapsed >= HOLD_VOICE_DURATION_MS) {
                                holdFired = true
                                isPressed = false
                                holdProgress = 0f
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                currentOnLongPressVoice()
                                break
                            }
                            delay(16L)
                        }
                    }

                    try {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Main)
                            val change = event.changes.firstOrNull { it.id == down.id }
                            if (change == null || !change.pressed) {
                                break
                            }
                            val dist = hypot(
                                change.position.x - startPos.x,
                                change.position.y - startPos.y,
                            )
                            if (dist > dragSlopPx && !holdFired) {
                                cancelledByDrag = true
                                isPressed = false
                                holdProgress = 0f
                                timerJob.cancel()
                                currentOnHoldCancelled?.invoke()
                                break
                            }
                        }
                    } finally {
                        timerJob.cancel()
                        isPressed = false
                        holdProgress = 0f
                    }

                    if (!holdFired && !cancelledByDrag) {
                        currentOnTap()
                    }
                }
            },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(
                start = startPadding,
                end = endPadding,
                top = verticalPadding,
                bottom = verticalPadding,
            ),
        ) {
            DuaWaveFoldOrb(
                orbSize = orbSize,
                state = state,
                morphMode = morphMode,
                showAmbientHalo = isCollapsed,
                showApprovalBadge = isCollapsed,
                onApprovalPill = !isCollapsed,
                isCompact = !isCollapsed,
                holdProgress = holdProgress,
                micRms = micRms,
                onTelemetryUpdate = onTelemetryUpdate,
            )

            AnimatedVisibility(
                visible = !isCollapsed,
                enter = if (reduceMotion) fadeIn(tween(0)) else fadeIn(tween(180)) + expandHorizontally(tween(200)),
                exit = if (reduceMotion) fadeOut(tween(0)) else fadeOut(tween(140)) + shrinkHorizontally(tween(180)),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Spacer(modifier = Modifier.width(9.dp))
                    if (state == DuaSmartOrbState.THINKING) {
                        DuaTextShimmer(
                            text = pillLabel,
                            style = DuaShimmerStyle.WarmClaySweep,
                            pace = DuaShimmerPace.BALANCED,
                            textStyle = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            baseColor = thinkingBaseInk,
                            highlightColor = thinkingHighlightInk,
                            maxLines = 1,
                        )
                    } else {
                        Text(
                            text = pillLabel,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = inkColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
