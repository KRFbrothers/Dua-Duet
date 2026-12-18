package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AgentExecutionMetric
import com.example.ui.components.DuaBadge
import com.example.ui.components.DuaTone
import com.example.ui.theme.AnthropicSerifFontFamily
import com.example.ui.theme.DuaThemeTokens
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.util.Locale
import kotlin.math.roundToInt

data class AgentPerformanceSummary(
    val agentName: String,
    val teamAgent: Boolean,
    val runCount: Int,
    val successCount: Int,
    val avgExecutionMs: Long,
    val promptTokens: Int,
    val outputTokens: Int,
    val totalTokens: Int,
) {
    val successRate: Float
        get() = if (runCount == 0) 0f else successCount.toFloat() / runCount.toFloat()
}

fun aggregateAgentSummaries(metrics: List<AgentExecutionMetric>): List<AgentPerformanceSummary> {
    if (metrics.isEmpty()) return emptyList()
    return metrics
        .groupBy { it.agentName.ifBlank { "Dua Assistant" } }
        .map { (name, items) ->
            val successes = items.count { it.success }
            val avgMs = items.map { it.executionMs }.average().roundToInt().toLong()
            AgentPerformanceSummary(
                agentName = name,
                teamAgent = items.any { it.teamAgent },
                runCount = items.size,
                successCount = successes,
                avgExecutionMs = avgMs,
                promptTokens = items.sumOf { it.promptTokens },
                outputTokens = items.sumOf { it.outputTokens },
                totalTokens = items.sumOf { it.totalTokens },
            )
        }
        .sortedByDescending { it.totalTokens }
}

fun formatLatencyMs(ms: Long): String {
    return if (ms < 1000L) "${ms}ms" else String.format(Locale.US, "%.2fs", ms / 1000.0)
}

fun formatCompactCount(value: Int): String {
    return when {
        value >= 1_000_000 -> String.format(Locale.US, "%.1fM", value / 1_000_000.0)
        value >= 1_000 -> String.format(Locale.US, "%.1fk", value / 1_000.0)
        else -> value.toString()
    }
}

@Composable
fun ExecutionLatencyAreaChart(
    chronologicalRuns: List<AgentExecutionMetric>,
    modifier: Modifier = Modifier,
) {
    val colors = DuaThemeTokens.colors
    val drawProgress = remember(chronologicalRuns.size) { Animatable(0f) }
    LaunchedEffect(chronologicalRuns) {
        drawProgress.snapTo(0f)
        drawProgress.animateTo(1f, tween(durationMillis = 550, easing = FastOutSlowInEasing))
    }

    var selectedIdx by remember(chronologicalRuns.size) {
        mutableIntStateOf((chronologicalRuns.size - 1).coerceAtLeast(0))
    }
    val safeSelected = selectedIdx.coerceIn(0, (chronologicalRuns.size - 1).coerceAtLeast(0))
    val selectedRun = chronologicalRuns.getOrNull(safeSelected)

    val maxMs = remember(chronologicalRuns) {
        val peak = chronologicalRuns.maxOfOrNull { it.executionMs } ?: 2000L
        peak.coerceAtLeast(800L)
    }
    val avgMs = remember(chronologicalRuns) {
        if (chronologicalRuns.isEmpty()) 0L else chronologicalRuns.map { it.executionMs }.average().roundToInt().toLong()
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = colors.surfaceCard,
        border = BorderStroke(1.dp, colors.hairlineBorder),
        modifier = modifier
            .fillMaxWidth()
            .testTag("chart_execution_latency"),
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Execution Latency Trend",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = AnthropicSerifFontFamily),
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "Tap or scrub points · Avg ${formatLatencyMs(avgMs)}/run",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
                if (selectedRun != null) {
                    DuaBadge(
                        text = formatLatencyMs(selectedRun.executionMs),
                        tone = if (selectedRun.success) DuaTone.INFO else DuaTone.ERROR,
                    )
                }
            }

            if (selectedRun != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.surfaceMuted,
                    border = BorderStroke(1.dp, colors.hairlineBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Run #${safeSelected + 1} · ${selectedRun.agentName}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${selectedRun.sourceKind.uppercase()} · ${selectedRun.modelUsed} · ${selectedRun.totalTokens} tok",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        DuaBadge(
                            text = if (selectedRun.success) "Pass" else "Fail",
                            tone = if (selectedRun.success) DuaTone.SUCCESS else DuaTone.ERROR,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier
                        .height(172.dp)
                        .padding(end = 8.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.End,
                ) {
                    Text(
                        text = formatLatencyMs(maxMs),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = colors.textSubtle,
                    )
                    Text(
                        text = formatLatencyMs(maxMs / 2L),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = colors.textSubtle,
                    )
                    Text(
                        text = "0ms",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = colors.textSubtle,
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(172.dp)
                        .pointerInput(chronologicalRuns.size) {
                            detectTapGestures { offset ->
                                if (chronologicalRuns.isNotEmpty()) {
                                    val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    val idx = (frac * (chronologicalRuns.size - 1)).roundToInt()
                                    selectedIdx = idx.coerceIn(0, chronologicalRuns.lastIndex)
                                }
                            }
                        }
                        .pointerInput(chronologicalRuns.size) {
                            detectHorizontalDragGestures { change, _ ->
                                change.consume()
                                if (chronologicalRuns.isNotEmpty()) {
                                    val frac = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    val idx = (frac * (chronologicalRuns.size - 1)).roundToInt()
                                    selectedIdx = idx.coerceIn(0, chronologicalRuns.lastIndex)
                                }
                            }
                        }
                        .semantics { contentDescription = "Execution latency area chart across ${chronologicalRuns.size} runs" },
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val padV = 12.dp.toPx()
                        val padH = 8.dp.toPx()
                        val plotW = (size.width - padH * 2f).coerceAtLeast(1f)
                        val plotH = (size.height - padV * 2f).coerceAtLeast(1f)
                        val gridEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)

                        // Horizontal dashed gridlines (top, mid, bottom)
                        listOf(0f, 0.5f, 1f).forEach { frac ->
                            val y = padV + plotH * frac
                            drawLine(
                                color = colors.hairlineBorder,
                                start = Offset(padH, y),
                                end = Offset(padH + plotW, y),
                                strokeWidth = 1.dp.toPx(),
                                pathEffect = gridEffect,
                            )
                        }

                        if (chronologicalRuns.isEmpty()) return@Canvas

                        // Average reference dashed line
                        val avgRatio = (avgMs.toFloat() / maxMs.toFloat()).coerceIn(0f, 1f)
                        val avgY = padV + plotH * (1f - avgRatio)
                        drawLine(
                            color = colors.statusAmber.copy(alpha = 0.7f),
                            start = Offset(padH, avgY),
                            end = Offset(padH + plotW, avgY),
                            strokeWidth = 1.2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f),
                        )

                        val stepX = if (chronologicalRuns.size == 1) 0f else plotW / (chronologicalRuns.size - 1)
                        val points = chronologicalRuns.mapIndexed { idx, item ->
                            val x = if (chronologicalRuns.size == 1) padH + plotW / 2f else padH + idx * stepX
                            val norm = (item.executionMs.toFloat() / maxMs.toFloat()).coerceIn(0f, 1f)
                            val animatedY = padV + plotH * (1f - norm * drawProgress.value)
                            Offset(x, animatedY)
                        }

                        val linePath = Path().apply {
                            moveTo(points.first().x, points.first().y)
                            for (i in 1 until points.size) {
                                val prev = points[i - 1]
                                val cur = points[i]
                                val ctrlX = (prev.x + cur.x) / 2f
                                cubicTo(ctrlX, prev.y, ctrlX, cur.y, cur.x, cur.y)
                            }
                        }

                        val fillPath = Path().apply {
                            addPath(linePath)
                            lineTo(points.last().x, padV + plotH)
                            lineTo(points.first().x, padV + plotH)
                            close()
                        }

                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    colors.accentPrimary.copy(alpha = 0.28f),
                                    colors.accentPrimary.copy(alpha = 0.02f),
                                ),
                                startY = padV,
                                endY = padV + plotH,
                            ),
                        )

                        drawPath(
                            path = linePath,
                            color = colors.accentPrimary,
                            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
                        )

                        // Selected vertical crosshair
                        val selPt = points.getOrNull(safeSelected)
                        if (selPt != null) {
                            drawLine(
                                color = colors.textSecondary.copy(alpha = 0.45f),
                                start = Offset(selPt.x, padV),
                                end = Offset(selPt.x, padV + plotH),
                                strokeWidth = 1.2.dp.toPx(),
                            )
                        }

                        // Data points
                        points.forEachIndexed { idx, pt ->
                            val isSel = idx == safeSelected
                            val isSuccess = chronologicalRuns[idx].success
                            val dotColor = if (isSuccess) colors.statusSuccess else colors.statusError
                            if (isSel) {
                                drawCircle(
                                    color = dotColor.copy(alpha = 0.22f),
                                    radius = 10.dp.toPx(),
                                    center = pt,
                                )
                            }
                            drawCircle(
                                color = colors.surfaceCard,
                                radius = if (isSel) 5.5.dp.toPx() else 4.dp.toPx(),
                                center = pt,
                            )
                            drawCircle(
                                color = dotColor,
                                radius = if (isSel) 4.dp.toPx() else 2.6.dp.toPx(),
                                center = pt,
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                ChartLegendDot(color = colors.accentPrimary, label = "Latency")
                ChartLegendDot(color = colors.statusAmber, label = "Mean (${formatLatencyMs(avgMs)})")
                ChartLegendDot(color = colors.statusSuccess, label = "Pass")
                ChartLegendDot(color = colors.statusError, label = "Fail")
            }
        }
    }
}

@Composable
fun SuccessRateGaugeAndBreakdown(
    metrics: List<AgentExecutionMetric>,
    summaries: List<AgentPerformanceSummary>,
    selectedAgentName: String?,
    onSelectAgent: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DuaThemeTokens.colors
    val totalRuns = metrics.size
    val passedRuns = metrics.count { it.success }
    val failedRuns = totalRuns - passedRuns
    val passRate = if (totalRuns == 0) 0f else passedRuns.toFloat() / totalRuns.toFloat()
    val passPct = (passRate * 100f)

    val sweepProgress = remember(passRate) { Animatable(0f) }
    LaunchedEffect(passRate) {
        sweepProgress.snapTo(0f)
        sweepProgress.animateTo(passRate, tween(durationMillis = 650, easing = FastOutSlowInEasing))
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = colors.surfaceCard,
        border = BorderStroke(1.dp, colors.hairlineBorder),
        modifier = modifier
            .fillMaxWidth()
            .testTag("chart_success_rate"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Agent & Team Success Rate",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = AnthropicSerifFontFamily),
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "Tap an agent bar to focus telemetry",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
                if (selectedAgentName != null) {
                    Surface(
                        onClick = { onSelectAgent(null) },
                        shape = CircleShape,
                        color = colors.accentSoft,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Clear focus",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.accentBrandText,
                            )
                        }
                    }
                }
            }

            // Donut Gauge + Summary Readout
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Box(
                    modifier = Modifier.size(116.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.size(104.dp)) {
                        val strokePx = 12.dp.toPx()
                        val arcInset = strokePx / 2f
                        val arcSize = Size(size.width - strokePx, size.height - strokePx)
                        val trackColor = if (failedRuns > 0) colors.statusError.copy(alpha = 0.45f) else colors.chromeActive
                        drawArc(
                            color = trackColor,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(arcInset, arcInset),
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round),
                        )
                        drawArc(
                            color = colors.statusSuccess,
                            startAngle = -90f,
                            sweepAngle = 360f * sweepProgress.value,
                            useCenter = false,
                            topLeft = Offset(arcInset, arcInset),
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round),
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = String.format(Locale.US, "%.0f%%", passPct),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = colors.textPrimary,
                        )
                        Text(
                            text = "Pass rate",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary,
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SuccessStatPillRow(
                        dotColor = colors.statusSuccess,
                        label = "Completed runs",
                        value = passedRuns.toString(),
                    )
                    SuccessStatPillRow(
                        dotColor = colors.statusError,
                        label = "Failed / timed out",
                        value = failedRuns.toString(),
                    )
                    SuccessStatPillRow(
                        dotColor = colors.accentPrimary,
                        label = "Distinct agents",
                        value = summaries.size.toString(),
                    )
                }
            }

            // Per-Agent Success Rate Bars
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                summaries.take(6).forEach { summary ->
                    val isSelected = selectedAgentName == summary.agentName
                    val pct = (summary.successRate * 100f).roundToInt()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) colors.accentSoft.copy(alpha = 0.65f) else colors.surfaceMuted)
                            .clickable(role = Role.Button) {
                                onSelectAgent(if (isSelected) null else summary.agentName)
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("success_agent_bar_${summary.agentName}"),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = summary.agentName,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                if (summary.teamAgent) {
                                    DuaBadge(text = "Team", tone = DuaTone.INFO)
                                }
                            }
                            Text(
                                text = "$pct% · ${formatLatencyMs(summary.avgExecutionMs)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = colors.textSecondary,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape)
                                .background(colors.chromeActive),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(summary.successRate.coerceIn(0.04f, 1f))
                                    .height(8.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            summary.successRate >= 0.85f -> colors.statusSuccess
                                            summary.successRate >= 0.60f -> colors.statusAmber
                                            else -> colors.statusError
                                        }
                                    ),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TokenUsageStackedBarChart(
    summaries: List<AgentPerformanceSummary>,
    selectedAgentName: String?,
    onSelectAgent: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DuaThemeTokens.colors
    val topAgents = remember(summaries) { summaries.take(6) }
    val barProgress = remember(topAgents.size) { Animatable(0f) }
    LaunchedEffect(topAgents) {
        barProgress.snapTo(0f)
        barProgress.animateTo(1f, tween(durationMillis = 600, easing = FastOutSlowInEasing))
    }

    val maxTokens = remember(topAgents) {
        (topAgents.maxOfOrNull { it.totalTokens } ?: 500).coerceAtLeast(100)
    }
    val focused = remember(topAgents, selectedAgentName) {
        topAgents.firstOrNull { it.agentName == selectedAgentName } ?: topAgents.firstOrNull()
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = colors.surfaceCard,
        border = BorderStroke(1.dp, colors.hairlineBorder),
        modifier = modifier
            .fillMaxWidth()
            .testTag("chart_token_usage"),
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Token Usage by Agent",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = AnthropicSerifFontFamily),
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "Prompt vs output tokens · Tap any bar to inspect",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
                DuaBadge(
                    text = "${formatCompactCount(topAgents.sumOf { it.totalTokens })} tok",
                    tone = DuaTone.WARNING,
                )
            }

            if (focused != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.surfaceMuted,
                    border = BorderStroke(1.dp, colors.hairlineBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = focused.agentName,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "In ${formatCompactCount(focused.promptTokens)} · Out ${formatCompactCount(focused.outputTokens)} · ${focused.runCount} runs",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = colors.textSecondary,
                            )
                        }
                        Text(
                            text = "${formatCompactCount(focused.totalTokens)} tok",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = colors.accentBrandText,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
            ) {
                Column(
                    modifier = Modifier
                        .height(164.dp)
                        .padding(end = 8.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.End,
                ) {
                    Text(
                        text = formatCompactCount(maxTokens),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = colors.textSubtle,
                    )
                    Text(
                        text = formatCompactCount(maxTokens / 2),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = colors.textSubtle,
                    )
                    Text(
                        text = "0",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = colors.textSubtle,
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(164.dp)
                        .pointerInput(topAgents) {
                            detectTapGestures { offset ->
                                if (topAgents.isNotEmpty()) {
                                    val slotW = size.width.toFloat() / topAgents.size.toFloat()
                                    val idx = (offset.x / slotW).toInt().coerceIn(0, topAgents.lastIndex)
                                    val tapped = topAgents[idx].agentName
                                    onSelectAgent(if (selectedAgentName == tapped) null else tapped)
                                }
                            }
                        }
                        .semantics { contentDescription = "Stacked bar chart of prompt and output token usage by agent" },
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val padV = 10.dp.toPx()
                        val plotH = (size.height - padV * 2f).coerceAtLeast(1f)
                        val gridEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)

                        listOf(0f, 0.5f, 1f).forEach { frac ->
                            val y = padV + plotH * frac
                            drawLine(
                                color = colors.hairlineBorder,
                                start = Offset(0f, y),
                                end = Offset(size.width, y),
                                strokeWidth = 1.dp.toPx(),
                                pathEffect = gridEffect,
                            )
                        }

                        if (topAgents.isEmpty()) return@Canvas

                        val slotW = size.width / topAgents.size.toFloat()
                        val barW = (slotW * 0.52f).coerceIn(14.dp.toPx(), 38.dp.toPx())
                        val radius = CornerRadius(6.dp.toPx(), 6.dp.toPx())

                        topAgents.forEachIndexed { idx, summary ->
                            val isSelected = selectedAgentName == null || selectedAgentName == summary.agentName
                            val alpha = if (isSelected) 1f else 0.35f
                            val cx = idx * slotW + slotW / 2f
                            val left = cx - barW / 2f

                            val totalH = (summary.totalTokens.toFloat() / maxTokens.toFloat()) * plotH * barProgress.value
                            val promptH = if (summary.totalTokens > 0) {
                                totalH * (summary.promptTokens.toFloat() / summary.totalTokens.toFloat())
                            } else 0f
                            val outputH = (totalH - promptH).coerceAtLeast(0f)
                            val bottomY = padV + plotH

                            if (outputH > 1f) {
                                drawRoundRect(
                                    color = colors.statusInfo.copy(alpha = alpha),
                                    topLeft = Offset(left, bottomY - totalH),
                                    size = Size(barW, totalH.coerceAtLeast(2f)),
                                    cornerRadius = radius,
                                )
                            }
                            if (promptH > 1f) {
                                drawRoundRect(
                                    color = colors.accentPrimary.copy(alpha = alpha),
                                    topLeft = Offset(left, bottomY - promptH),
                                    size = Size(barW, promptH.coerceAtLeast(2f)),
                                    cornerRadius = radius,
                                )
                            }
                        }
                    }
                }
            }

            // Bar X-axis short labels
            if (topAgents.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 34.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    topAgents.forEach { summary ->
                        val shortName = summary.agentName.split(" ")
                            .firstOrNull()
                            .orEmpty()
                            .take(7)
                        Text(
                            text = shortName,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selectedAgentName == summary.agentName) colors.accentBrandText else colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                ChartLegendDot(color = colors.accentPrimary, label = "Prompt tokens")
                ChartLegendDot(color = colors.statusInfo, label = "Output tokens")
            }
        }
    }
}

@Composable
private fun ChartLegendDot(
    color: Color,
    label: String,
) {
    val colors = DuaThemeTokens.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.textSecondary,
        )
    }
}

@Composable
private fun SuccessStatPillRow(
    dotColor: Color,
    label: String,
    value: String,
) {
    val colors = DuaThemeTokens.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.SemiBold,
            ),
            color = colors.textPrimary,
        )
    }
}
