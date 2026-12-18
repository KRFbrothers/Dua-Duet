package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ai.ExtractedMemoryCandidate
import com.example.data.MemoryKind
import com.example.ui.components.DuaAlert
import com.example.ui.components.DuaBadge
import com.example.ui.components.DuaShimmerStyle
import com.example.ui.components.DuaSkeleton
import com.example.ui.components.DuaTextShimmer
import com.example.ui.components.DuaTone
import com.example.ui.theme.DuaThemeTokens
import com.example.viewmodel.MemoryExtractionUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MemoryExtractionReviewSheet(
    state: MemoryExtractionUiState,
    onRetryExtract: () -> Unit,
    onSaveSelected: (List<Pair<ExtractedMemoryCandidate, Boolean>>) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = DuaThemeTokens.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val selectedMap = remember(state.candidates) {
        mutableStateMapOf<String, Boolean>().apply {
            state.candidates.forEach { put(it.id, true) }
        }
    }
    val pinnedMap = remember(state.candidates) {
        mutableStateMapOf<String, Boolean>().apply {
            state.candidates.forEach { put(it.id, it.recommendPinContext) }
        }
    }

    val chosenCandidates = state.candidates.filter { selectedMap[it.id] == true }

    ModalBottomSheet(
        onDismissRequest = {
            if (!state.isSaving) onDismiss()
        },
        sheetState = sheetState,
        containerColor = colors.surfaceCard,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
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
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colors.accentSoft,
                        modifier = Modifier.size(38.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = colors.accentBrandText,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Extract Memory Candidates",
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "From #${state.channelName} conversation",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (!state.isExtracting && !state.isSaving) {
                    TextButton(
                        onClick = onRetryExtract,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("extract_memories_rescan_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = colors.accentBrandText,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Rescan", color = colors.accentBrandText)
                    }
                }
            }

            if (!state.errorMessage.isNullOrBlank()) {
                DuaAlert(
                    title = "Extraction notice",
                    message = state.errorMessage.orEmpty(),
                    tone = DuaTone.WARNING,
                    action = {
                        TextButton(
                            onClick = onRetryExtract,
                            modifier = Modifier.height(48.dp),
                        ) {
                            Text("Retry", color = colors.statusAmber)
                        }
                    },
                )
            }

            when {
                state.isExtracting -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = colors.accentPrimary,
                            )
                            DuaTextShimmer(
                                text = "Scanning #${state.channelName} for preferences, snippets & decisions…",
                                style = DuaShimmerStyle.WarmClaySweep,
                                textStyle = MaterialTheme.typography.labelMedium,
                            )
                        }
                        DuaSkeleton(height = 88.dp)
                        DuaSkeleton(height = 88.dp)
                    }
                }

                state.candidates.isEmpty() && state.errorMessage.isNullOrBlank() -> {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = colors.surfaceMuted,
                        border = BorderStroke(1.dp, colors.hairlineBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(26.dp),
                            )
                            Text(
                                text = "No new memories to extract yet",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.textPrimary,
                            )
                            Text(
                                text = "Everything notable in #${state.channelName} is either already saved or still too brief to promote to Memory Space.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                            )
                        }
                    }
                }

                state.candidates.isNotEmpty() -> {
                    LazyColumn(
                        contentPadding = PaddingValues(vertical = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 390.dp),
                    ) {
                        itemsIndexed(state.candidates, key = { _, item -> item.id }) { idx, candidate ->
                            val isSelected = selectedMap[candidate.id] == true
                            val isPinned = pinnedMap[candidate.id] == true
                            val kind = MemoryKind.fromKey(candidate.kind)
                            Surface(
                                onClick = {
                                    if (!state.isSaving) {
                                        selectedMap[candidate.id] = !isSelected
                                    }
                                },
                                enabled = !state.isSaving,
                                shape = RoundedCornerShape(18.dp),
                                color = if (isSelected) colors.accentSoft.copy(alpha = 0.52f) else colors.surfaceMuted,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) colors.accentPrimary.copy(alpha = 0.35f) else colors.hairlineBorder,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("extracted_memory_card_$idx"),
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Checkbox(
                                            checked = isSelected,
                                            onCheckedChange = {
                                                if (!state.isSaving) selectedMap[candidate.id] = it
                                            },
                                            colors = CheckboxDefaults.colors(
                                                checkedColor = colors.accentPrimary,
                                                checkmarkColor = colors.onAccentPrimary,
                                            ),
                                            modifier = Modifier
                                                .semantics { contentDescription = "Select ${candidate.title}" }
                                                .testTag("extracted_memory_checkbox_$idx"),
                                        )
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(top = 6.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                DuaBadge(
                                                    text = kind.label,
                                                    tone = when (kind) {
                                                        MemoryKind.SNIPPET -> DuaTone.INFO
                                                        MemoryKind.CONTEXT -> DuaTone.WARNING
                                                        MemoryKind.KNOWLEDGE -> DuaTone.NEUTRAL
                                                    },
                                                )
                                                if (candidate.category.isNotBlank()) {
                                                    DuaBadge(
                                                        text = candidate.category,
                                                        tone = DuaTone.NEUTRAL,
                                                    )
                                                }
                                            }
                                            Text(
                                                text = candidate.title,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = colors.textPrimary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        Surface(
                                            onClick = {
                                                if (!state.isSaving) {
                                                    pinnedMap[candidate.id] = !isPinned
                                                }
                                            },
                                            shape = CircleShape,
                                            color = if (isPinned) colors.accentPrimary else colors.surfaceCard,
                                            border = BorderStroke(1.dp, colors.hairlineBorder),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(48.dp)
                                                .testTag("extracted_memory_pin_$idx")
                                                .semantics {
                                                    contentDescription = if (isPinned) {
                                                        "Pinned to always-on context"
                                                    } else {
                                                        "Pin to always-on context"
                                                    }
                                                },
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Outlined.PushPin,
                                                    contentDescription = null,
                                                    tint = if (isPinned) colors.onAccentPrimary else colors.textSecondary,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                    }

                                    Text(
                                        text = candidate.body,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textPrimary,
                                        maxLines = 4,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(start = 10.dp, end = 6.dp),
                                    )

                                    if (candidate.rationale.isNotBlank() || candidate.tags.isNotBlank()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 10.dp, end = 6.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = candidate.rationale.ifBlank { candidate.tags },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.accentBrandText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            if (candidate.tags.isNotBlank() && candidate.rationale.isNotBlank()) {
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = candidate.tags,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.textSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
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

            HorizontalDivider(color = colors.hairlineBorder)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    enabled = !state.isSaving,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("extract_memories_cancel_button"),
                ) {
                    Text("Close", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                if (state.candidates.isNotEmpty()) {
                    Button(
                        onClick = {
                            val pairs = chosenCandidates.map { it to (pinnedMap[it.id] == true) }
                            onSaveSelected(pairs)
                        },
                        enabled = chosenCandidates.isNotEmpty() && !state.isSaving && !state.isExtracting,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accentPrimary,
                            contentColor = colors.onAccentPrimary,
                        ),
                        modifier = Modifier
                            .weight(1.6f)
                            .height(48.dp)
                            .testTag("extract_memories_save_button"),
                    ) {
                        if (state.isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = colors.onAccentPrimary,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Saving…", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        } else {
                            val count = chosenCandidates.size
                            Text(
                                text = "Save $count ${if (count == 1) "memory" else "memories"}",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}
