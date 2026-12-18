package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.GroundedMemoryItem
import com.example.ai.MemoryGroundSource
import com.example.data.ChatMessage
import com.example.data.MemoryItem
import com.example.data.MemoryKind
import com.example.ui.components.DuaAlert
import com.example.ui.components.DuaBadge
import com.example.ui.components.DuaTone
import com.example.ui.theme.DuaThemeTokens
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.viewmodel.MemoryOrganizerUiState

private val PRESET_MEMORY_CATEGORIES = listOf(
    "ENGINEERING",
    "DESIGN SYSTEM",
    "PROMPTING",
    "ARCHITECTURE",
    "PRODUCT",
    "WORKSPACE",
    "NEXT ACTIONS",
    "RESEARCH",
)

private val MEMORY_HUB_OPTIONS = listOf(
    "topic" to "Knowledge",
    "profile" to "Profile",
    "actions" to "Actions",
    "meetings" to "Meetings",
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MemoryEditorBottomSheet(
    existingMemory: MemoryItem?,
    initialKind: String = MemoryKind.KNOWLEDGE.key,
    organizerState: MemoryOrganizerUiState,
    isEmbeddedInGraph: Boolean,
    onDismiss: () -> Unit,
    onOrganizeWithGemini: (title: String, body: String, currentKind: String) -> Unit,
    onClearOrganizer: () -> Unit,
    onSave: (title: String, hub: String, kind: String, category: String, body: String, tags: String, pinnedContext: Boolean) -> Unit,
    onUseInChat: ((MemoryItem) -> Unit)? = null,
    onEmbedToGraph: ((MemoryItem) -> Unit)? = null,
    onDelete: ((MemoryItem) -> Unit)? = null,
) {
    val colors = DuaThemeTokens.colors
    val clipboard = LocalClipboardManager.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sheetKey = existingMemory?.id ?: "new_$initialKind"

    var selectedKind by remember(sheetKey) {
        mutableStateOf(
            existingMemory?.let { MemoryKind.fromKey(it.kind).key }
                ?: MemoryKind.fromKey(initialKind).key
        )
    }
    var title by remember(sheetKey) { mutableStateOf(existingMemory?.title.orEmpty()) }
    var body by remember(sheetKey) { mutableStateOf(existingMemory?.body.orEmpty()) }
    var category by remember(sheetKey) {
        mutableStateOf(existingMemory?.category?.ifBlank { "WORKSPACE" } ?: "WORKSPACE")
    }
    var hub by remember(sheetKey) {
        mutableStateOf(existingMemory?.hub?.ifBlank { "topic" } ?: "topic")
    }
    var tags by remember(sheetKey) {
        mutableStateOf(existingMemory?.tags?.ifBlank { "#dua-space" } ?: "#dua-space")
    }
    var pinnedContext by remember(sheetKey) {
        mutableStateOf(existingMemory?.pinnedContext ?: (selectedKind == MemoryKind.CONTEXT.key))
    }
    var confirmDelete by remember { mutableStateOf(false) }
    var copiedNotice by remember(sheetKey) { mutableStateOf(false) }

    LaunchedEffect(organizerState.suggestion) {
        val suggestion = organizerState.suggestion ?: return@LaunchedEffect
        title = suggestion.title
        selectedKind = suggestion.kind
        category = suggestion.category
        hub = if (suggestion.hub in setOf("topic", "profile", "actions", "meetings")) suggestion.hub else "topic"
        tags = suggestion.tags
        pinnedContext = suggestion.recommendPinContext
        onClearOrganizer()
    }

    ModalBottomSheet(
        onDismissRequest = {
            onClearOrganizer()
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = colors.surfaceCard,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (existingMemory == null) "New Memory Space Item" else "Edit Memory Item",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary,
                    )
                    if (existingMemory != null && existingMemory.sourceChannel.isNotBlank()) {
                        Text(
                            text = "Captured from #${existingMemory.sourceChannel}",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary,
                        )
                    }
                }
                if (existingMemory != null) {
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(body.ifBlank { title }))
                            copiedNotice = true
                        },
                        shape = CircleShape,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("memory_editor_copy_button"),
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (copiedNotice) "Copied" else "Copy")
                    }
                }
            }

            // Kind selector chips
            Text(
                text = "Memory Type",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textSecondary,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MemoryKind.entries.forEach { kindOption ->
                    val selected = selectedKind == kindOption.key
                    Surface(
                        onClick = {
                            selectedKind = kindOption.key
                            if (existingMemory == null && kindOption == MemoryKind.CONTEXT) {
                                pinnedContext = true
                            }
                        },
                        shape = CircleShape,
                        color = if (selected) colors.textPrimary else colors.surfaceMuted,
                        border = BorderStroke(1.dp, if (selected) colors.textPrimary else colors.hairlineBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("memory_kind_${kindOption.key}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = when (kindOption) {
                                    MemoryKind.SNIPPET -> Icons.Outlined.Code
                                    MemoryKind.CONTEXT -> Icons.Outlined.Bolt
                                    MemoryKind.KNOWLEDGE -> Icons.Outlined.Description
                                },
                                contentDescription = null,
                                tint = if (selected) colors.canvasBg else colors.accentBrandText,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = kindOption.label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (selected) colors.canvasBg else colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = {
                    Text(
                        when (selectedKind) {
                            MemoryKind.SNIPPET.key -> "Snippet title"
                            MemoryKind.CONTEXT.key -> "Context rule title"
                            else -> "Knowledge title"
                        }
                    )
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("memory_editor_title_input"),
            )

            OutlinedTextField(
                value = body,
                onValueChange = { body = it },
                label = {
                    Text(
                        when (selectedKind) {
                            MemoryKind.SNIPPET.key -> "Code, prompt template, or reusable text"
                            MemoryKind.CONTEXT.key -> "Standing preference, guideline, or workspace rule"
                            else -> "Knowledge note, fact, or decision"
                        }
                    )
                },
                textStyle = if (selectedKind == MemoryKind.SNIPPET.key) {
                    MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                    )
                } else {
                    MaterialTheme.typography.bodyLarge
                },
                minLines = 3,
                maxLines = 8,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("memory_editor_body_input"),
            )

            // Organize with Gemini helper
            Surface(
                onClick = {
                    if (!organizerState.isOrganizing) {
                        onOrganizeWithGemini(title, body, selectedKind)
                    }
                },
                shape = RoundedCornerShape(14.dp),
                color = colors.accentSoft,
                border = BorderStroke(1.dp, colors.accentPrimary.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("memory_ai_organize_button"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    if (organizerState.isOrganizing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = colors.accentBrandText,
                            strokeWidth = 2.dp,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Organizing with Gemini...",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.accentBrandText,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = colors.accentBrandText,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Auto-organize Type, Category & Tags with Gemini",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.accentBrandText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (!organizerState.errorMessage.isNullOrBlank()) {
                DuaAlert(
                    title = null,
                    message = organizerState.errorMessage,
                    tone = DuaTone.WARNING,
                )
            }

            // Category presets + field
            Text(
                text = "Category",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textSecondary,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PRESET_MEMORY_CATEGORIES.forEach { preset ->
                    val selected = category.equals(preset, ignoreCase = true)
                    Surface(
                        onClick = { category = preset },
                        shape = CircleShape,
                        color = if (selected) colors.textPrimary else colors.surfaceMuted,
                        modifier = Modifier.height(48.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                            Text(
                                text = preset,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (selected) colors.canvasBg else colors.textPrimary,
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it.uppercase() },
                    label = { Text("Category") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = tags,
                    onValueChange = { tags = it },
                    label = { Text("Tags") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }

            // Hub selector
            Text(
                text = "Workspace Hub",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textSecondary,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MEMORY_HUB_OPTIONS.forEach { (hubKey, label) ->
                    val selected = hub == hubKey
                    Surface(
                        onClick = { hub = hubKey },
                        shape = CircleShape,
                        color = if (selected) colors.textPrimary else colors.surfaceMuted,
                        modifier = Modifier.height(48.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) colors.canvasBg else colors.textPrimary,
                            )
                        }
                    }
                }
            }

            // Pin to AI Workspace Context switch
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (pinnedContext) colors.accentSoft else colors.surfaceMuted,
                border = BorderStroke(1.dp, if (pinnedContext) colors.accentPrimary.copy(alpha = 0.4f) else colors.hairlineBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PushPin,
                            contentDescription = null,
                            tint = if (pinnedContext) colors.accentBrandText else colors.textSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                        Column {
                            Text(
                                text = "Include in AI Workspace Context",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.textPrimary,
                            )
                            Text(
                                text = "Automatically grounds Gemini responses across channels",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary,
                            )
                        }
                    }
                    Switch(
                        checked = pinnedContext,
                        onCheckedChange = { pinnedContext = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = colors.canvasBg,
                            checkedTrackColor = colors.accentPrimary,
                        ),
                        modifier = Modifier
                            .testTag("memory_editor_pin_switch")
                            .semantics { contentDescription = "Include in AI Workspace Context" },
                    )
                }
            }

            if (existingMemory != null && (onUseInChat != null || onEmbedToGraph != null)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (onUseInChat != null) {
                        OutlinedButton(
                            onClick = {
                                onUseInChat(existingMemory)
                                onDismiss()
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("memory_use_in_chat_button"),
                        ) {
                            Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Use in Chat")
                        }
                    }
                    if (onEmbedToGraph != null) {
                        OutlinedButton(
                            onClick = {
                                onEmbedToGraph(existingMemory)
                                onDismiss()
                            },
                            enabled = !isEmbeddedInGraph,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("memory_embed_graph_button"),
                        ) {
                            Icon(Icons.Outlined.Hub, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isEmbeddedInGraph) "In Vector Graph" else "Embed to Graph")
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TextButton(
                    onClick = {
                        onClearOrganizer()
                        onDismiss()
                    },
                    modifier = Modifier.height(48.dp),
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        onSave(
                            title.trim(),
                            hub,
                            selectedKind,
                            category.trim().ifBlank { "WORKSPACE" },
                            body.trim(),
                            tags.trim(),
                            pinnedContext,
                        )
                        onClearOrganizer()
                        onDismiss()
                    },
                    enabled = title.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accentPrimary,
                        contentColor = colors.onAccentPrimary,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("memory_editor_save_button"),
                ) {
                    Text(if (existingMemory == null) "Save to Memory Space" else "Save Changes")
                }
            }

            if (existingMemory != null && onDelete != null) {
                TextButton(
                    onClick = { confirmDelete = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("memory_editor_delete_button"),
                ) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = colors.statusError)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Delete Memory Item", color = colors.statusError)
                }
            }
        }
    }

    if (confirmDelete && existingMemory != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete Memory Item?") },
            text = { Text("Remove \"${existingMemory.title}\" permanently from your Memory Space?") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDelete = false
                        onDelete(existingMemory)
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.statusError,
                        contentColor = colors.canvasBg,
                    ),
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkspaceContextPickerSheet(
    memories: List<MemoryItem>,
    attachedMemoryIds: Set<String>,
    autoGroundingEnabled: Boolean = true,
    liveGroundedPreview: List<GroundedMemoryItem> = emptyList(),
    onToggleAutoGrounding: (() -> Unit)? = null,
    onTogglePinnedContext: (MemoryItem) -> Unit,
    onToggleAttachedForPrompt: (String) -> Unit,
    onInsertSnippet: (String) -> Unit,
    onOpenMemorySpace: () -> Unit,
    onExtractFromChat: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val colors = DuaThemeTokens.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val pinnedItems = remember(memories) { memories.filter { it.pinnedContext } }
    val autoMatchedEntries = remember(liveGroundedPreview) {
        liveGroundedPreview.filter { it.source == MemoryGroundSource.AUTO_RETRIEVED }
    }
    val autoMatchedIds = remember(autoMatchedEntries) {
        autoMatchedEntries.map { it.item.id }.toSet()
    }
    val selectableItems = remember(memories, autoMatchedIds) {
        memories.filter { !it.pinnedContext && it.id !in autoMatchedIds }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surfaceCard,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AI Workspace Memory Context",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "${pinnedItems.size} pinned · ${attachedMemoryIds.size} attached · ${autoMatchedEntries.size} auto-grounded",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary,
                    )
                }
                TextButton(
                    onClick = {
                        onDismiss()
                        onOpenMemorySpace()
                    },
                    modifier = Modifier.height(48.dp),
                ) {
                    Text("Open Space", color = colors.accentBrandText)
                }
            }

            if (onToggleAutoGrounding != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (autoGroundingEnabled) colors.accentSoft.copy(alpha = 0.65f) else colors.surfaceMuted,
                    border = BorderStroke(1.dp, colors.hairlineBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = if (autoGroundingEnabled) colors.accentBrandText else colors.textSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Automatic prompt grounding",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.textPrimary,
                            )
                            Text(
                                text = if (autoGroundingEnabled) {
                                    "Retrieves top relevant Memory Space items into Gemini requests"
                                } else {
                                    "Only pinned and manually attached items are injected"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary,
                            )
                        }
                        Switch(
                            checked = autoGroundingEnabled,
                            onCheckedChange = { onToggleAutoGrounding() },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = colors.onAccentPrimary,
                                checkedTrackColor = colors.accentPrimary,
                            ),
                            modifier = Modifier.testTag("memory_auto_grounding_switch"),
                        )
                    }
                }
            }

            if (onExtractFromChat != null) {
                Surface(
                    onClick = {
                        onDismiss()
                        onExtractFromChat()
                    },
                    shape = RoundedCornerShape(16.dp),
                    color = colors.accentSoft,
                    border = BorderStroke(1.dp, colors.accentPrimary.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("context_picker_extract_memories_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = colors.accentBrandText,
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Extract memories from this chat",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.accentBrandText,
                        )
                    }
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp),
            ) {
                if (autoMatchedEntries.isNotEmpty()) {
                    item(key = "ctx_header_auto") {
                        Text(
                            text = "AUTO-GROUNDED FOR PROMPT (${autoMatchedEntries.size})",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.accentBrandText,
                        )
                    }
                    items(autoMatchedEntries, key = { "auto_${it.item.id}" }) { entry ->
                        ContextPickerRow(
                            item = entry.item,
                            isAttached = entry.item.id in attachedMemoryIds,
                            isPinned = false,
                            reasonBadge = entry.reason,
                            onTogglePin = { onTogglePinnedContext(entry.item) },
                            onToggleAttach = { onToggleAttachedForPrompt(entry.item.id) },
                            onInsertSnippet = {
                                onInsertSnippet(entry.item.body.ifBlank { entry.item.title })
                                onDismiss()
                            },
                        )
                    }
                }

                if (pinnedItems.isNotEmpty()) {
                    item(key = "ctx_header_pinned") {
                        Text(
                            text = "ACTIVE CONTEXT (${pinnedItems.size})",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.accentBrandText,
                            modifier = Modifier.padding(top = if (autoMatchedEntries.isNotEmpty()) 6.dp else 0.dp),
                        )
                    }
                    items(pinnedItems, key = { "pinned_${it.id}" }) { item ->
                        ContextPickerRow(
                            item = item,
                            isAttached = true,
                            isPinned = true,
                            onTogglePin = { onTogglePinnedContext(item) },
                            onToggleAttach = { onTogglePinnedContext(item) },
                            onInsertSnippet = {
                                onInsertSnippet(item.body.ifBlank { item.title })
                                onDismiss()
                            },
                        )
                    }
                }

                if (selectableItems.isNotEmpty()) {
                    item(key = "ctx_header_library") {
                        Text(
                            text = "SNIPPETS & KNOWLEDGE (${selectableItems.size})",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textSecondary,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                    items(selectableItems, key = { "lib_${it.id}" }) { item ->
                        ContextPickerRow(
                            item = item,
                            isAttached = item.id in attachedMemoryIds,
                            isPinned = false,
                            onTogglePin = { onTogglePinnedContext(item) },
                            onToggleAttach = { onToggleAttachedForPrompt(item.id) },
                            onInsertSnippet = {
                                onInsertSnippet(item.body.ifBlank { item.title })
                                onDismiss()
                            },
                        )
                    }
                }

                if (memories.isEmpty()) {
                    item(key = "ctx_empty") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = colors.surfaceMuted,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "No memory items yet. Save chat responses or open Space > Memory to build reusable context and snippets.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                                modifier = Modifier.padding(16.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContextPickerRow(
    item: MemoryItem,
    isAttached: Boolean,
    isPinned: Boolean,
    reasonBadge: String? = null,
    onTogglePin: () -> Unit,
    onToggleAttach: () -> Unit,
    onInsertSnippet: () -> Unit,
) {
    val colors = DuaThemeTokens.colors
    val kind = MemoryKind.fromKey(item.kind)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isAttached || isPinned) colors.accentSoft.copy(alpha = 0.7f) else colors.surfaceMuted,
        border = BorderStroke(1.dp, if (isAttached || isPinned) colors.accentPrimary.copy(alpha = 0.35f) else colors.hairlineBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Checkbox(
                checked = isAttached || isPinned,
                onCheckedChange = { onToggleAttach() },
                modifier = Modifier.semantics { contentDescription = "Use ${item.title} in AI prompt" },
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    DuaBadge(
                        text = kind.label,
                        tone = when (kind) {
                            MemoryKind.SNIPPET -> DuaTone.INFO
                            MemoryKind.CONTEXT -> DuaTone.WARNING
                            MemoryKind.KNOWLEDGE -> DuaTone.NEUTRAL
                        },
                    )
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (item.body.isNotBlank()) {
                    Text(
                        text = item.body,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (!reasonBadge.isNullOrBlank()) {
                    Text(
                        text = reasonBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accentBrandText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            TextButton(
                onClick = onInsertSnippet,
                modifier = Modifier.height(48.dp),
            ) {
                Text("Insert", color = colors.accentBrandText)
            }
            Surface(
                onClick = onTogglePin,
                shape = CircleShape,
                color = if (isPinned) colors.accentPrimary else colors.surfaceCard,
                border = BorderStroke(1.dp, colors.hairlineBorder),
                modifier = Modifier
                    .size(48.dp)
                    .semantics {
                        contentDescription = if (isPinned) "Unpin from always-on context" else "Pin to always-on context"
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
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SaveMessageToMemorySheet(
    message: ChatMessage,
    organizerState: MemoryOrganizerUiState,
    onOrganizeWithGemini: (title: String, body: String, currentKind: String) -> Unit,
    onClearOrganizer: () -> Unit,
    onSave: (title: String, kind: String, category: String, tags: String, pinnedContext: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = DuaThemeTokens.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val initialKind = remember(message.id) {
        if ("```" in message.content || "`" in message.content) MemoryKind.SNIPPET.key else MemoryKind.KNOWLEDGE.key
    }
    val defaultTitle = remember(message.id) {
        message.content.lines()
            .firstOrNull { it.isNotBlank() && !it.trim().startsWith("```") }
            ?.replace(Regex("[#*`]+"), "")
            ?.trim()
            ?.take(64)
            ?.ifBlank { "Saved Chat Note" }
            ?: "Saved Chat Note"
    }

    var title by remember(message.id) { mutableStateOf(defaultTitle) }
    var selectedKind by remember(message.id) { mutableStateOf(initialKind) }
    var category by remember(message.id) { mutableStateOf("WORKSPACE") }
    var tags by remember(message.id) {
        val chTag = message.channelTag.lowercase().replace(' ', '-').takeIf { it.isNotBlank() }
        mutableStateOf(if (chTag != null) "#$chTag #$initialKind" else "#dua-space #$initialKind")
    }
    var pinnedContext by remember(message.id) { mutableStateOf(false) }

    LaunchedEffect(organizerState.suggestion) {
        val suggestion = organizerState.suggestion ?: return@LaunchedEffect
        title = suggestion.title
        selectedKind = suggestion.kind
        category = suggestion.category
        tags = suggestion.tags
        pinnedContext = suggestion.recommendPinContext
        onClearOrganizer()
    }

    ModalBottomSheet(
        onDismissRequest = {
            onClearOrganizer()
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = colors.surfaceCard,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Save to Memory Space",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
            )
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.surfaceMuted,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(12.dp),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MemoryKind.entries.forEach { kindOption ->
                    val selected = selectedKind == kindOption.key
                    Surface(
                        onClick = { selectedKind = kindOption.key },
                        shape = CircleShape,
                        color = if (selected) colors.textPrimary else colors.surfaceMuted,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("save_memory_kind_${kindOption.key}"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = kindOption.label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (selected) colors.canvasBg else colors.textPrimary,
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Surface(
                onClick = {
                    if (!organizerState.isOrganizing) {
                        onOrganizeWithGemini(title, message.content, selectedKind)
                    }
                },
                shape = RoundedCornerShape(14.dp),
                color = colors.accentSoft,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    if (organizerState.isOrganizing) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = colors.accentBrandText)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Categorizing with Gemini...", style = MaterialTheme.typography.labelMedium, color = colors.accentBrandText)
                    } else {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = colors.accentBrandText, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Organize with Gemini", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = colors.accentBrandText)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it.uppercase() },
                    label = { Text("Category") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = tags,
                    onValueChange = { tags = it },
                    label = { Text("Tags") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Pin as AI Workspace Context",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textPrimary,
                )
                Switch(
                    checked = pinnedContext,
                    onCheckedChange = { pinnedContext = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = colors.canvasBg,
                        checkedTrackColor = colors.accentPrimary,
                    ),
                )
            }

            HorizontalDivider(color = colors.hairlineBorder)

            Button(
                onClick = {
                    onSave(title.trim(), selectedKind, category.trim().ifBlank { "WORKSPACE" }, tags.trim(), pinnedContext)
                    onClearOrganizer()
                    onDismiss()
                },
                enabled = title.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accentPrimary,
                    contentColor = colors.onAccentPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("save_message_memory_confirm"),
            ) {
                Text("Save to Memory Space")
            }
        }
    }
}
