package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Channel
import com.example.data.CustomAgent
import com.example.ui.components.DuaBadge
import com.example.ui.components.DuaTone
import com.example.ui.theme.AnthropicSerifFontFamily
import com.example.ui.theme.DuaThemeTokens
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun AgentTeamsDashboardHeader(
    teamCount: Int,
    specialistCount: Int,
    activeRoomsCount: Int,
    onCreateTeam: () -> Unit,
) {
    val colors = DuaThemeTokens.colors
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
                Row(
                    modifier = Modifier.weight(1f),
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
                                imageVector = Icons.Outlined.Hub,
                                contentDescription = null,
                                tint = colors.accentBrandText,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Multi-Agent Collaboration",
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = AnthropicSerifFontFamily),
                            color = colors.textPrimary,
                        )
                        Text(
                            text = "$teamCount teams · $specialistCount specialist seats · $activeRoomsCount live rooms",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                    }
                }
                Surface(
                    onClick = onCreateTeam,
                    shape = CircleShape,
                    color = colors.accentPrimary,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("teams_header_new_button"),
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
                            text = "New team",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.onAccentPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DepartmentFilterStrip(
    departments: List<String>,
    selectedDepartment: String,
    onSelectDepartment: (String) -> Unit,
) {
    val colors = DuaThemeTokens.colors
    if (departments.size <= 1) return

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        departments.forEach { dept ->
            val selected = dept.equals(selectedDepartment, ignoreCase = true)
            Surface(
                onClick = { onSelectDepartment(dept) },
                shape = CircleShape,
                color = if (selected) colors.accentSoft else colors.surfaceCard,
                border = BorderStroke(1.dp, if (selected) colors.accentPrimary else colors.hairlineBorder),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 48.dp)
                    .testTag("team_dept_chip_${dept.lowercase()}"),
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (dept == "All") "All teams" else dept.uppercase(),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (selected) colors.accentBrandText else colors.textSecondary,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MultiAgentTeamCard(
    team: CustomAgent,
    linkedChannel: Channel?,
    onOpenOrCreateRoom: () -> Unit,
    onManage: () -> Unit,
) {
    val colors = DuaThemeTokens.colors
    var rosterExpanded by remember { mutableStateOf(false) }
    val tagList = remember(team.tags) {
        team.tags.split(",").map { it.trim() }.filter { it.isNotEmpty() }
    }
    val rosterRoles = remember(team.memberCount, team.department, team.tags) {
        buildTeamSquadRoles(team)
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = colors.surfaceMuted,
        border = BorderStroke(1.dp, colors.hairlineBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("team_card_${team.id}"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = team.department.ifBlank { "TEAM" }.uppercase(),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = colors.accentBrandText,
                        )
                        if (linkedChannel != null) {
                            DuaBadge(text = "Room live", tone = DuaTone.SUCCESS)
                        }
                    }
                    Text(
                        text = team.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                    )
                }

                Surface(
                    onClick = onOpenOrCreateRoom,
                    shape = CircleShape,
                    color = if (linkedChannel != null) colors.accentPrimary else colors.surfaceCard,
                    border = if (linkedChannel != null) null else BorderStroke(1.dp, colors.hairlineBorder),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("team_create_${team.id}"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Forum,
                            contentDescription = null,
                            tint = if (linkedChannel != null) colors.onAccentPrimary else colors.textPrimary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = if (linkedChannel != null) "Open room" else "Create",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (linkedChannel != null) colors.onAccentPrimary else colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Text(
                text = team.description,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                maxLines = if (rosterExpanded) 5 else 2,
                overflow = TextOverflow.Ellipsis,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val avatarTints = listOf(
                        colors.statusErrorBg to colors.statusError,
                        colors.statusInfoBg to colors.statusInfo,
                        colors.statusSuccessBg to colors.statusSuccess,
                        colors.statusAmberBg to colors.statusAmber,
                    )
                    val shownCount = team.memberCount.coerceIn(1, 4)
                    avatarTints.take(shownCount).forEachIndexed { idx, (bg, fg) ->
                        Surface(
                            shape = CircleShape,
                            color = bg,
                            border = BorderStroke(2.dp, colors.surfaceCard),
                            modifier = Modifier
                                .size(28.dp)
                                .offset(x = (-6 * idx).dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.SmartToy,
                                    contentDescription = null,
                                    tint = fg,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    }
                    if (team.memberCount > 4) {
                        Surface(
                            shape = CircleShape,
                            color = colors.chromeActive,
                            border = BorderStroke(2.dp, colors.surfaceCard),
                            modifier = Modifier
                                .size(28.dp)
                                .offset(x = (-24).dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "+${team.memberCount - 4}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textPrimary,
                                )
                            }
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        onClick = { rosterExpanded = !rosterExpanded },
                        shape = CircleShape,
                        color = colors.surfaceCard,
                        border = BorderStroke(1.dp, colors.hairlineBorder),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("team_roster_toggle_${team.id}")
                            .semantics {
                                contentDescription = if (rosterExpanded) "Hide team roster" else "Inspect team roster"
                            },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Group,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "${team.memberCount} roles",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary,
                            )
                            Icon(
                                imageVector = if (rosterExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }

                    Surface(
                        onClick = onManage,
                        shape = CircleShape,
                        color = colors.surfaceCard,
                        border = BorderStroke(1.dp, colors.hairlineBorder),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("team_manage_${team.id}")
                            .semantics { contentDescription = "Manage ${team.name}" },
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

            if (tagList.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    tagList.forEach { tag ->
                        Surface(
                            shape = CircleShape,
                            color = Color.Transparent,
                            border = BorderStroke(1.dp, colors.hairlineBorder),
                        ) {
                            Text(
                                text = tag,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = rosterExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HorizontalDivider(color = colors.hairlineBorder)
                    Text(
                        text = "SQUAD HANDOFF PIPELINE",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        rosterRoles.forEachIndexed { index, role ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.surfaceCard,
                                border = BorderStroke(1.dp, colors.hairlineBorder),
                            ) {
                                Text(
                                    text = "${index + 1}. $role",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                    if (team.systemPrompt.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.surfaceCard,
                            border = BorderStroke(1.dp, colors.hairlineBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = team.systemPrompt,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

fun buildTeamSquadRoles(team: CustomAgent): List<String> {
    val dept = team.department.trim().uppercase()
    val baseRoles = when {
        dept.contains("ENG") -> listOf(
            "Lead Architect",
            "Backend Specialist",
            "UI Engineer",
            "Test & QA Reviewer",
            "Release Coordinator",
        )
        dept.contains("PROD") -> listOf(
            "Product Strategist",
            "Research Analyst",
            "UX Copy Lead",
            "Launch Coordinator",
            "Metrics Reviewer",
        )
        dept.contains("DESIGN") -> listOf(
            "Creative Director",
            "Token Systems Lead",
            "Interaction Designer",
            "Accessibility Auditor",
        )
        else -> listOf(
            "Coordinator",
            "Domain Specialist",
            "Execution Agent",
            "Quality Reviewer",
            "Synthesizer",
        )
    }
    val tagHints = team.tags.split(",")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .map { tag ->
            tag.replace("-", " ")
                .split(" ")
                .joinToString(" ") { word ->
                    word.replaceFirstChar { ch -> ch.uppercaseChar() }
                } + " Agent"
        }
    val combined = (baseRoles + tagHints).distinct()
    val targetCount = team.memberCount.coerceIn(1, 20)
    return if (combined.size >= targetCount) {
        combined.take(targetCount)
    } else {
        combined + List(targetCount - combined.size) { idx -> "Specialist #${combined.size + idx + 1}" }
    }
}
