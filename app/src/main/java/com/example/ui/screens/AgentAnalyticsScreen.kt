package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AgentExecutionMetric
import com.example.ui.components.DuaAlert
import com.example.ui.components.DuaBadge
import com.example.ui.components.DuaSkeleton
import com.example.ui.components.DuaTone
import com.example.ui.theme.AnthropicSerifFontFamily
import com.example.ui.theme.DuaThemeTokens
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.viewmodel.DataUiState
import java.util.Locale
import kotlin.math.roundToInt

private enum class TelemetryScopeFilter(val key: String, val label: String) {
    ALL("all", "All Runs"),
    TEAMS("teams", "Multi-Agent Teams"),
    SOLO("solo", "Solo Agents"),
    WORKFLOWS("workflows", "Workflows"),
}

private enum class TelemetryWindowOption(val count: Int, val label: String) {
    LAST_10(10, "Last 10"),
    LAST_25(25, "Last 25"),
    ALL(80, "All"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AgentAnalyticsScreen(
    metricsState: DataUiState<List<AgentExecutionMetric>>,
    onOpenWorkflowBuilder: () -> Unit,
    onBack: () -> Unit,
) {
    val colors = DuaThemeTokens.colors
    var scopeFilter by remember { mutableStateOf(TelemetryScopeFilter.ALL) }
    var windowOption by remember { mutableStateOf(TelemetryWindowOption.LAST_25) }
    var selectedAgentName by remember { mutableStateOf<String?>(null) }

    val rawMetrics = (metricsState as? DataUiState.Success)?.data.orEmpty()
    val scopedMetrics = remember(rawMetrics, scopeFilter, windowOption) {
        val byScope = when (scopeFilter) {
            TelemetryScopeFilter.ALL -> rawMetrics
            TelemetryScopeFilter.TEAMS -> rawMetrics.filter { it.teamAgent }
            TelemetryScopeFilter.SOLO -> rawMetrics.filter { !it.teamAgent }
            TelemetryScopeFilter.WORKFLOWS -> rawMetrics.filter { it.sourceKind == "workflow" }
        }
        byScope.take(windowOption.count)
    }

    val focusedMetrics = remember(scopedMetrics, selectedAgentName) {
        if (selectedAgentName == null) scopedMetrics
        else scopedMetrics.filter { it.agentName.equals(selectedAgentName, ignoreCase = true) }
    }
    val chronologicalRuns = remember(focusedMetrics) { focusedMetrics.asReversed() }
    val allSummaries = remember(scopedMetrics) { aggregateAgentSummaries(scopedMetrics) }

    val avgLatencyMs = remember(focusedMetrics) {
        if (focusedMetrics.isEmpty()) 0L else focusedMetrics.map { it.executionMs }.average().roundToInt().toLong()
    }
    val p95LatencyMs = remember(focusedMetrics) {
        if (focusedMetrics.isEmpty()) 0L else {
            val sorted = focusedMetrics.map { it.executionMs }.sorted()
            val idx = ((sorted.size - 1) * 0.95).roundToInt().coerceIn(0, sorted.lastIndex)
            sorted[idx]
        }
    }
    val successRatePct = remember(focusedMetrics) {
        if (focusedMetrics.isEmpty()) 0.0 else (focusedMetrics.count { it.success } * 100.0 / focusedMetrics.size)
    }
    val totalTokens = remember(focusedMetrics) { focusedMetrics.sumOf { it.totalTokens } }
    val promptTokens = remember(focusedMetrics) { focusedMetrics.sumOf { it.promptTokens } }
    val outputTokens = remember(focusedMetrics) { focusedMetrics.sumOf { it.outputTokens } }
    val modelBreakdown = remember(focusedMetrics) {
        focusedMetrics
            .groupBy { it.modelUsed.ifBlank { "gemini-4-carbon" } }
            .map { (model, list) -> Triple(model, list.size, list.sumOf { it.totalTokens }) }
            .sortedByDescending { it.second }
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
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .testTag("analytics_back_button")
                            .semantics { contentDescription = "Back from Agent Telemetry" },
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = null,
                            tint = colors.textPrimary,
                        )
                    }
                    Column {
                        Text(
                            text = "Agent Telemetry",
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = AnthropicSerifFontFamily),
                            color = colors.textPrimary,
                        )
                        Text(
                            text = "Execution times · Success rates · Token usage",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Surface(
                    onClick = onOpenWorkflowBuilder,
                    shape = CircleShape,
                    color = colors.accentSoft,
                    border = BorderStroke(1.dp, colors.accentPrimary.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("analytics_open_builder_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Bolt,
                            contentDescription = null,
                            tint = colors.accentBrandText,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Run flow",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.accentBrandText,
                        )
                    }
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.weight(1f),
            ) {
                // Scope & Window Filters
                item(key = "telemetry_filters") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            TelemetryScopeFilter.entries.forEach { option ->
                                val active = option == scopeFilter
                                Surface(
                                    onClick = {
                                        scopeFilter = option
                                        selectedAgentName = null
                                    },
                                    shape = CircleShape,
                                    color = if (active) colors.accentPrimary else colors.surfaceCard,
                                    border = BorderStroke(1.dp, if (active) colors.accentPrimary else colors.hairlineBorder),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .heightIn(min = 48.dp)
                                        .testTag("analytics_scope_${option.key}"),
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 14.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = option.label,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (active) colors.onAccentPrimary else colors.textSecondary,
                                        )
                                    }
                                }
                            }
                        }

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = if (selectedAgentName != null) {
                                    "Focused: $selectedAgentName"
                                } else {
                                    "${focusedMetrics.size} tracked executions"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .align(Alignment.CenterVertically)
                                    .padding(end = 8.dp),
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .align(Alignment.CenterVertically)
                                    .horizontalScroll(rememberScrollState()),
                            ) {
                                TelemetryWindowOption.entries.forEach { win ->
                                    val active = win == windowOption
                                    Surface(
                                        onClick = { windowOption = win },
                                        shape = CircleShape,
                                        color = if (active) colors.accentSoft else colors.surfaceMuted,
                                        border = BorderStroke(
                                            1.dp,
                                            if (active) colors.accentPrimary else colors.hairlineBorder,
                                        ),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .heightIn(min = 48.dp)
                                            .testTag("analytics_window_${win.count}"),
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(horizontal = 12.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = win.label,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = if (active) colors.accentBrandText else colors.textSecondary,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                when (metricsState) {
                    is DataUiState.Loading -> {
                        item(key = "loading_skeletons") {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                DuaSkeleton(height = 96.dp)
                                DuaSkeleton(height = 220.dp)
                                DuaSkeleton(height = 220.dp)
                            }
                        }
                    }
                    is DataUiState.Error -> {
                        item(key = "error_banner") {
                            DuaAlert(
                                title = "Telemetry unavailable",
                                message = metricsState.message,
                                tone = DuaTone.ERROR,
                            )
                        }
                    }
                    is DataUiState.Success -> {
                        if (scopedMetrics.isEmpty()) {
                            item(key = "empty_state") {
                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = colors.surfaceMuted,
                                    border = BorderStroke(1.dp, colors.hairlineBorder),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(22.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Insights,
                                            contentDescription = null,
                                            tint = colors.accentBrandText,
                                            modifier = Modifier.size(32.dp),
                                        )
                                        Text(
                                            text = "No matching telemetry runs yet",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = colors.textPrimary,
                                        )
                                        Text(
                                            text = "Chat with an agent or test a multi-step flow in Workflow Builder to record live latency, success, and token data.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary,
                                        )
                                    }
                                }
                            }
                        } else {
                            // 2x2 KPI Summary Grid
                            item(key = "kpi_grid") {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        TelemetryKpiCard(
                                            icon = Icons.Outlined.Speed,
                                            title = "Avg Execution",
                                            value = formatLatencyMs(avgLatencyMs),
                                            subtitle = "p95 ${formatLatencyMs(p95LatencyMs)}",
                                            modifier = Modifier.weight(1f),
                                        )
                                        TelemetryKpiCard(
                                            icon = Icons.Outlined.Verified,
                                            title = "Success Rate",
                                            value = String.format(Locale.US, "%.1f%%", successRatePct),
                                            subtitle = "${focusedMetrics.count { it.success }}/${focusedMetrics.size} runs",
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        TelemetryKpiCard(
                                            icon = Icons.Outlined.Memory,
                                            title = "Total Tokens",
                                            value = formatCompactCount(totalTokens),
                                            subtitle = "${formatCompactCount(promptTokens)} in · ${formatCompactCount(outputTokens)} out",
                                            modifier = Modifier.weight(1f),
                                        )
                                        TelemetryKpiCard(
                                            icon = Icons.Outlined.Bolt,
                                            title = "Team Share",
                                            value = "${focusedMetrics.count { it.teamAgent }}/${focusedMetrics.size}",
                                            subtitle = "${allSummaries.size} active agents",
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }

                            // Chart 1: Execution Latency Area Chart
                            item(key = "latency_chart") {
                                ExecutionLatencyAreaChart(chronologicalRuns = chronologicalRuns)
                            }

                            // Chart 2: Success Rate Donut Gauge + Agent Comparison Bars
                            item(key = "success_chart") {
                                SuccessRateGaugeAndBreakdown(
                                    metrics = scopedMetrics,
                                    summaries = allSummaries,
                                    selectedAgentName = selectedAgentName,
                                    onSelectAgent = { selectedAgentName = it },
                                )
                            }

                            // Chart 3: Stacked Token Usage Bar Chart
                            item(key = "token_chart") {
                                TokenUsageStackedBarChart(
                                    summaries = allSummaries,
                                    selectedAgentName = selectedAgentName,
                                    onSelectAgent = { selectedAgentName = it },
                                )
                            }

                            // Model Distribution Card
                            if (modelBreakdown.isNotEmpty()) {
                                item(key = "model_breakdown") {
                                    Surface(
                                        shape = RoundedCornerShape(22.dp),
                                        color = colors.surfaceCard,
                                        border = BorderStroke(1.dp, colors.hairlineBorder),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(16.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            Text(
                                                text = "Model Routing Distribution",
                                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = AnthropicSerifFontFamily),
                                                color = colors.textPrimary,
                                            )
                                            modelBreakdown.forEach { (model, runs, tokens) ->
                                                val share = if (focusedMetrics.isEmpty()) 0f else runs.toFloat() / focusedMetrics.size.toFloat()
                                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                    ) {
                                                        Text(
                                                            text = model,
                                                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                                            color = colors.textPrimary,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .padding(end = 8.dp),
                                                        )
                                                        Text(
                                                            text = "$runs runs · ${formatCompactCount(tokens)} tok",
                                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                                            color = colors.textSecondary,
                                                        )
                                                    }
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(7.dp)
                                                            .clip(CircleShape)
                                                            .background(colors.chromeActive),
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxWidth(share.coerceIn(0.05f, 1f))
                                                                .height(7.dp)
                                                                .clip(CircleShape)
                                                                .background(colors.accentPrimary),
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Recent Execution Log Header
                            item(key = "recent_runs_header") {
                                Text(
                                    text = "RECENT EXECUTIONS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary,
                                    modifier = Modifier.padding(top = 4.dp),
                                )
                            }

                            items(focusedMetrics.take(15), key = { it.id.ifBlank { "${it.agentName}_${it.executionMs}_${it.totalTokens}" } }) { run ->
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = colors.surfaceMuted,
                                    border = BorderStroke(1.dp, colors.hairlineBorder),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 10.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.dp),
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Text(
                                                    text = run.agentName,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = colors.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false),
                                                )
                                                DuaBadge(
                                                    text = run.sourceKind.uppercase(),
                                                    tone = DuaTone.NEUTRAL,
                                                )
                                            }
                                            Text(
                                                text = if (run.success) {
                                                    "#${run.channelName.ifBlank { "Everything" }} · ${run.modelUsed}"
                                                } else {
                                                    run.errorSummary.ifBlank { "Execution failed" }
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (run.success) colors.textSecondary else colors.statusError,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }

                                        Column(
                                            horizontalAlignment = Alignment.End,
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            DuaBadge(
                                                text = if (run.success) formatLatencyMs(run.executionMs) else "Fail · ${formatLatencyMs(run.executionMs)}",
                                                tone = if (run.success) DuaTone.SUCCESS else DuaTone.ERROR,
                                            )
                                            Text(
                                                text = "${run.totalTokens} tok",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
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
        }
    }
}

@Composable
private fun TelemetryKpiCard(
    icon: ImageVector,
    title: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    val colors = DuaThemeTokens.colors
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = colors.surfaceCard,
        border = BorderStroke(1.dp, colors.hairlineBorder),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.accentBrandText,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                    maxLines = 1,
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                ),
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
