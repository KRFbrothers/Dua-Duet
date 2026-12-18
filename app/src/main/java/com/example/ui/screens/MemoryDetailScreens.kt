package com.example.ui.screens

import android.text.format.DateUtils
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.MemoryItem
import com.example.data.SpaceArtifact
import com.example.ui.components.DuaAlert
import com.example.ui.components.DuaProgressBar
import com.example.ui.components.DuaRunStatus
import com.example.ui.components.DuaStatusPill
import com.example.ui.components.DuaTone
import com.example.ui.theme.DuaThemeTokens
import com.example.ui.theme.AnthropicSerifFontFamily
import com.example.ui.theme.OnAccentWhite
import com.example.ui.theme.WidgetForest
import com.example.viewmodel.DataUiState
import com.example.viewmodel.DreamUiState
import com.example.viewmodel.PagedListState

@Composable
fun MyProfileDetailScreen(
    displayName: String,
    memoriesState: DataUiState<PagedListState<MemoryItem>>,
    dreamUiState: DreamUiState,
    onLoadMore: () -> Unit,
    onDream: () -> Unit,
    onBack: () -> Unit,
) {
    val colors = DuaThemeTokens.colors
    val paged = (memoriesState as? DataUiState.Success)?.data
    val profileMemories = paged?.items.orEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBg)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        MemoryDetailHeader(
            title = "My Profile",
            showDream = true,
            isDreaming = dreamUiState.isDreaming,
            onBack = onBack,
            onDream = onDream,
        )
        HorizontalDivider(color = colors.hairlineBorder)
        UpdatedTimestampSubbar(memories = profileMemories)

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .align(Alignment.CenterHorizontally),
        ) {
            item {
                DreamStatusCard(dreamUiState)
            }
            item {
                Text(
                    text = "My Profile",
                    style = MaterialTheme.typography.displaySmall,
                    color = colors.textPrimary,
                )
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("At a glance", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                    Text("• Owner: $displayName", style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
                    Text("• Work profiles: 1", style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
                    Text("• Active memory entries: ${profileMemories.size}", style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
                    HorizontalDivider(color = colors.hairlineBorder, modifier = Modifier.padding(top = 8.dp))
                }
            }
            if (profileMemories.isEmpty() && memoriesState !is DataUiState.Loading) {
                item(key = "profile_empty") {
                    MemoryDetailEmptyCard(
                        icon = Icons.Outlined.PersonOutline,
                        title = "No profile memories yet",
                        subtitle = "Tap Dream above to synthesize profile context from your workspace chats and tasks.",
                    )
                }
            }
            items(profileMemories, key = { it.id }) { item ->
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary,
                    )
                    Surface(
                        shape = RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp),
                        color = colors.surfaceMuted.copy(alpha = 0.75f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .fillMaxHeight()
                                    .background(colors.textSecondary.copy(alpha = 0.45f))
                            )
                            Text(
                                text = item.body,
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.textPrimary,
                                modifier = Modifier.padding(14.dp),
                            )
                        }
                    }
                }
            }
            if (paged?.hasMore == true) {
                item(key = "profile_load_more") {
                    MemoryLoadMoreButton(
                        isLoading = paged.isLoadingMore,
                        onClick = onLoadMore,
                    )
                }
            }
        }
    }
}

@Composable
fun NextActionsDetailScreen(
    memoriesState: DataUiState<PagedListState<MemoryItem>>,
    dreamUiState: DreamUiState,
    onLoadMore: () -> Unit,
    onToggleAction: (MemoryItem) -> Unit,
    onDream: () -> Unit,
    onBack: () -> Unit,
) {
    val colors = DuaThemeTokens.colors
    val paged = (memoriesState as? DataUiState.Success)?.data
    val actions = paged?.items.orEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBg)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        MemoryDetailHeader(
            title = "Next Actions",
            showDream = true,
            isDreaming = dreamUiState.isDreaming,
            onBack = onBack,
            onDream = onDream,
        )
        HorizontalDivider(color = colors.hairlineBorder)
        UpdatedTimestampSubbar(memories = actions)

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .align(Alignment.CenterHorizontally),
        ) {
            item { DreamStatusCard(dreamUiState) }
            item {
                Text(
                    text = "Next Actions",
                    style = MaterialTheme.typography.displaySmall,
                    color = colors.textPrimary,
                )
            }
            if (actions.isEmpty() && memoriesState !is DataUiState.Loading) {
                item(key = "actions_empty") {
                    MemoryDetailEmptyCard(
                        icon = Icons.Outlined.CheckCircle,
                        title = "All caught up",
                        subtitle = "No anticipated actions queued right now. Tap Dream to surface upcoming follow-ups.",
                    )
                }
            }
            items(actions, key = { it.id }) { item ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.surfaceMuted,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(role = Role.Checkbox) { onToggleAction(item) }
                        .testTag("next_action_${item.id}"),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = if (item.completed) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                            contentDescription = if (item.completed) "Completed" else "Pending",
                            tint = if (item.completed) colors.statusSuccess else colors.accentBrandText,
                            modifier = Modifier.padding(top = 2.dp).size(20.dp),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    textDecoration = if (item.completed) TextDecoration.LineThrough else TextDecoration.None
                                ),
                                color = if (item.completed) colors.textSecondary else colors.textPrimary,
                            )
                            if (item.body.isNotBlank()) {
                                Text(
                                    text = item.body,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary,
                                )
                            }
                        }
                    }
                }
            }
            if (paged?.hasMore == true) {
                item(key = "actions_load_more") {
                    MemoryLoadMoreButton(
                        isLoading = paged.isLoadingMore,
                        onClick = onLoadMore,
                    )
                }
            }
        }
    }
}

@Composable
fun MyArtifactsDetailScreen(
    artifactsState: DataUiState<PagedListState<SpaceArtifact>>,
    selectedFilter: String,
    onFilterChange: (String) -> Unit,
    onLoadMore: () -> Unit,
    onBack: () -> Unit,
) {
    val colors = DuaThemeTokens.colors
    val paged = (artifactsState as? DataUiState.Success)?.data
    val visible = paged?.items.orEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBg)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        MemoryDetailHeader(
            title = "My Artifacts",
            showDream = false,
            isDreaming = false,
            onBack = onBack,
            onDream = {},
        )

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .align(Alignment.CenterHorizontally),
        ) {
            item {
                Surface(
                    shape = CircleShape,
                    color = colors.surfaceMuted,
                    border = BorderStroke(1.dp, colors.hairlineBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        listOf("All", "My chats", "Groups").forEach { option ->
                            val active = selectedFilter == option
                            Surface(
                                onClick = { onFilterChange(option) },
                                shape = CircleShape,
                                color = if (active) colors.surfaceCard else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = option,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (active) colors.textPrimary else colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (visible.isEmpty() && artifactsState !is DataUiState.Loading) {
                item(key = "artifacts_empty") {
                    MemoryDetailEmptyCard(
                        icon = Icons.Outlined.Inventory2,
                        title = "No artifacts here yet",
                        subtitle = "Deliverables created by your agents and chats will show up in this filter.",
                    )
                }
            }

            items(visible, key = { it.id }) { artifact ->
                val isForestHero = artifact.kind == "Web Page"
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = colors.surfaceMuted,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        if (isForestHero) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(WidgetForest)
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = OnAccentWhite.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, OnAccentWhite.copy(alpha = 0.25f)),
                                ) {
                                    Text(
                                        text = "DESIGN GUIDELINE",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = OnAccentWhite.copy(alpha = 0.92f),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                                Text(
                                    text = artifact.title,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = OnAccentWhite,
                                )
                                Text(
                                    text = artifact.summary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = OnAccentWhite.copy(alpha = 0.9f),
                                )
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = colors.surfaceCard,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(8.dp),
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = artifact.title,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = colors.textPrimary,
                                    )
                                    Text(
                                        text = artifact.summary,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.textPrimary,
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${artifact.kind} · ${artifact.sourceTag}",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
            if (paged?.hasMore == true) {
                item(key = "artifacts_detail_load_more") {
                    MemoryLoadMoreButton(
                        isLoading = paged.isLoadingMore,
                        onClick = onLoadMore,
                    )
                }
            }
        }
    }
}

@Composable
fun MyMeetingsDetailScreen(
    memoriesState: DataUiState<PagedListState<MemoryItem>>,
    onLoadMore: () -> Unit,
    onBack: () -> Unit,
) {
    val colors = DuaThemeTokens.colors
    var selectedTab by remember { mutableStateOf("Attended") }
    val paged = (memoriesState as? DataUiState.Success)?.data
    val meetings = paged?.items.orEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBg)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        MemoryDetailHeader(
            title = "My Meetings",
            showDream = false,
            isDreaming = false,
            onBack = onBack,
            onDream = {},
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.CenterHorizontally)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = colors.surfaceMuted,
                border = BorderStroke(1.dp, colors.hairlineBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    listOf("Attended", "All").forEach { tab ->
                        val active = selectedTab == tab
                        Surface(
                            onClick = { selectedTab = tab },
                            shape = CircleShape,
                            color = if (active) colors.surfaceCard else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = tab,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (active) colors.textPrimary else colors.textSecondary,
                                )
                            }
                        }
                    }
                }
            }

            Text(
                text = "Every recorded meeting you attended or organized, newest first.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )

            if (meetings.isEmpty()) {
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.widthIn(max = 260.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = colors.surfaceMuted,
                            modifier = Modifier.size(56.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.GraphicEq,
                                    contentDescription = null,
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                        }
                        Text(
                            text = "No recorded meetings yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = "Record a meeting and its playback and minutes will appear here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(meetings, key = { it.id }) { m ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = colors.surfaceMuted,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(m.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                Text(m.body, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                            }
                        }
                    }
                    if (paged?.hasMore == true) {
                        item(key = "meetings_load_more") {
                            MemoryLoadMoreButton(
                                isLoading = paged.isLoadingMore,
                                onClick = onLoadMore,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MemoryLoadMoreButton(
    isLoading: Boolean,
    onClick: () -> Unit,
) {
    val colors = DuaThemeTokens.colors
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.material3.TextButton(
            onClick = onClick,
            enabled = !isLoading,
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                )
            } else {
                Text(
                    text = "Load more",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.accentBrandText,
                )
            }
        }
    }
}

@Composable
private fun MemoryDetailHeader(
    title: String,
    showDream: Boolean,
    isDreaming: Boolean,
    onBack: () -> Unit,
    onDream: () -> Unit,
) {
    val colors = DuaThemeTokens.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            onClick = onBack,
            shape = CircleShape,
            color = Color.Transparent,
            modifier = Modifier
                .size(48.dp)
                .testTag("memory_back_button")
                .semantics { contentDescription = "Back to Space Memory" },
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = null,
                    tint = colors.textPrimary,
                )
            }
        }

        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = AnthropicSerifFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 22.sp,
            ),
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp),
        )

        if (showDream) {
            Surface(
                onClick = { if (!isDreaming) onDream() },
                shape = CircleShape,
                color = colors.accentSoft,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("dream_synthesize_button"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (isDreaming) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = colors.accentBrandText,
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = colors.accentBrandText,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Text(
                        text = "Dream",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.accentBrandText,
                    )
                }
            }
        } else {
            Spacer(modifier = Modifier.size(48.dp))
        }
    }
}

@Composable
private fun UpdatedTimestampSubbar(memories: List<MemoryItem>) {
    val colors = DuaThemeTokens.colors
    val latestMillis = remember(memories) {
        memories.mapNotNull { it.updatedAt?.toDate()?.time }.maxOrNull()
    }
    val label = remember(latestMillis) {
        if (latestMillis != null) {
            val rel = DateUtils.getRelativeTimeSpanString(
                latestMillis,
                System.currentTimeMillis(),
                DateUtils.MINUTE_IN_MILLIS,
            )
            "Updated $rel"
        } else {
            "Updated recently"
        }
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surfaceMuted.copy(alpha = 0.5f))
            .padding(horizontal = 16.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.textSecondary,
        )
    }
    HorizontalDivider(color = colors.hairlineBorder)
}

@Composable
private fun DreamStatusCard(dreamUiState: DreamUiState) {
    if (dreamUiState.isDreaming) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DuaStatusPill(
                status = DuaRunStatus.Thinking(
                    label = dreamUiState.statusMessage ?: "Synthesizing memory insights…",
                ),
            )
            DuaProgressBar(progress = 0.65f)
            DuaAlert(
                title = "Dreaming synthesis",
                message = dreamUiState.statusMessage ?: "Synthesizing memory insights with Gemini 4 Carbon…",
                tone = DuaTone.INFO,
            )
        }
    } else if (!dreamUiState.errorMessage.isNullOrBlank()) {
        DuaAlert(
            title = "Dream synthesis failed",
            message = dreamUiState.errorMessage,
            tone = DuaTone.ERROR,
        )
    } else if (!dreamUiState.statusMessage.isNullOrBlank()) {
        DuaAlert(
            title = null,
            message = dreamUiState.statusMessage,
            tone = DuaTone.SUCCESS,
        )
    }
}

@Composable
private fun MemoryDetailEmptyCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
) {
    val colors = DuaThemeTokens.colors
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = colors.surfaceMuted,
        border = BorderStroke(1.dp, colors.hairlineBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(28.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
            )
        }
    }
}
