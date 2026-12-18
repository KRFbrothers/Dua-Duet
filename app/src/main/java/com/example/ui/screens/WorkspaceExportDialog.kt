package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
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
import com.example.data.WorkspaceExportScope
import com.example.ui.components.DuaBadge
import com.example.ui.components.DuaTone
import com.example.ui.theme.DuaThemeTokens
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.viewmodel.WorkspaceExportUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WorkspaceExportSheet(
    exportUiState: WorkspaceExportUiState,
    onGenerateExport: (WorkspaceExportScope) -> Unit,
    onSaveToUri: (Uri) -> Unit,
    onCopySuccess: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = DuaThemeTokens.colors
    val clipboard = LocalClipboardManager.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            onSaveToUri(uri)
        }
    }

    LaunchedEffect(Unit) {
        if (exportUiState.payload == null && !exportUiState.isGenerating) {
            onGenerateExport(exportUiState.selectedScope)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surfaceCard,
        contentColor = colors.textPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        modifier = Modifier.testTag("workspace_export_sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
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
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Code,
                                contentDescription = null,
                                tint = colors.accentBrandText,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Column(
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = "Export Workspace JSON",
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "Memory Space graph & agent conversation logs",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .testTag("export_sheet_close_button")
                        .semantics { contentDescription = "Close export sheet" },
                ) {
                    Icon(Icons.Outlined.Close, contentDescription = null, tint = colors.textSecondary)
                }
            }

            // Scope selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Export scope",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textSecondary,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    WorkspaceExportScope.entries.forEach { scope ->
                        val selected = exportUiState.selectedScope == scope
                        FilterChip(
                            selected = selected,
                            onClick = { onGenerateExport(scope) },
                            enabled = !exportUiState.isGenerating,
                            label = {
                                Text(
                                    text = scope.label,
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            },
                            leadingIcon = {
                                val icon = when (scope) {
                                    WorkspaceExportScope.ALL -> Icons.Outlined.Code
                                    WorkspaceExportScope.KNOWLEDGE_GRAPH -> Icons.Outlined.Hub
                                    WorkspaceExportScope.CONVERSATIONS -> Icons.Outlined.Forum
                                }
                                Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.accentSoft,
                                selectedLabelColor = colors.accentBrandText,
                                selectedLeadingIconColor = colors.accentBrandText,
                                containerColor = colors.surfaceMuted,
                                labelColor = colors.textSecondary,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = colors.hairlineBorder,
                                selectedBorderColor = colors.accentPrimary.copy(alpha = 0.5f),
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("export_scope_chip_${scope.key}"),
                        )
                    }
                }
                Text(
                    text = exportUiState.selectedScope.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }

            // Summary / Loading / Error card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = colors.canvasBg,
                border = BorderStroke(1.dp, colors.hairlineBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (exportUiState.isGenerating) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(vertical = 8.dp),
                        ) {
                            CircularProgressIndicator(
                                strokeWidth = 2.5.dp,
                                color = colors.accentPrimary,
                                modifier = Modifier.size(22.dp),
                            )
                            Text(
                                text = exportUiState.statusMessage ?: "Building JSON export...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textPrimary,
                            )
                        }
                    } else if (!exportUiState.errorMessage.isNullOrBlank()) {
                        Text(
                            text = exportUiState.errorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.statusError,
                            modifier = Modifier.testTag("export_error_text"),
                        )
                        OutlinedButton(
                            onClick = { onGenerateExport(exportUiState.selectedScope) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("export_retry_button"),
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Retry export")
                        }
                    } else if (exportUiState.payload != null) {
                        val payload = exportUiState.payload
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = payload.suggestedFileName,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                ),
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = { onGenerateExport(exportUiState.selectedScope) },
                                modifier = Modifier
                                    .testTag("export_refresh_button")
                                    .semantics { contentDescription = "Refresh export snapshot" },
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, tint = colors.textSecondary)
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (payload.scope != WorkspaceExportScope.CONVERSATIONS) {
                                DuaBadge(
                                    text = "${payload.nodeCount} graph nodes",
                                    tone = DuaTone.INFO,
                                )
                                DuaBadge(
                                    text = "${payload.edgeCount} edges",
                                    tone = DuaTone.NEUTRAL,
                                )
                            }
                            if (payload.scope != WorkspaceExportScope.KNOWLEDGE_GRAPH) {
                                DuaBadge(
                                    text = "${payload.channelCount} channels",
                                    tone = DuaTone.INFO,
                                )
                                DuaBadge(
                                    text = "${payload.messageCount} messages",
                                    tone = DuaTone.SUCCESS,
                                )
                                DuaBadge(
                                    text = "${payload.agentCount} agents",
                                    tone = DuaTone.NEUTRAL,
                                )
                            }
                        }

                        if (!exportUiState.statusMessage.isNullOrBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = colors.statusSuccess,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = exportUiState.statusMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                    modifier = Modifier.testTag("export_status_text"),
                                )
                            }
                        }

                        HorizontalDivider(color = colors.hairlineBorder)

                        val previewSnippet = remember(payload.jsonString) {
                            val lines = payload.jsonString.lines()
                            if (lines.size > 26) {
                                lines.take(26).joinToString("\n") + "\n  ...\n}"
                            } else {
                                payload.jsonString
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.surfaceMuted,
                            border = BorderStroke(1.dp, colors.hairlineBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 120.dp, max = 210.dp)
                                    .verticalScroll(rememberScrollState())
                                    .horizontalScroll(rememberScrollState())
                                    .padding(12.dp),
                            ) {
                                Text(
                                    text = previewSnippet,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Normal,
                                    ),
                                    color = colors.textPrimary,
                                    modifier = Modifier.testTag("export_json_preview"),
                                )
                            }
                        }
                    }
                }
            }

            // Primary actions: Save .json file & Copy JSON
            val payloadReady = exportUiState.payload != null && !exportUiState.isGenerating && !exportUiState.isSaving
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        val json = exportUiState.payload?.jsonString ?: return@OutlinedButton
                        clipboard.setText(AnnotatedString(json))
                        onCopySuccess()
                    },
                    enabled = payloadReady,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, colors.hairlineBorder),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("export_copy_json_button"),
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Copy JSON", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                Button(
                    onClick = {
                        val fileName = exportUiState.payload?.suggestedFileName ?: return@Button
                        createDocumentLauncher.launch(fileName)
                    },
                    enabled = payloadReady,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accentPrimary,
                        contentColor = colors.onAccentPrimary,
                    ),
                    modifier = Modifier
                        .weight(1.25f)
                        .heightIn(min = 48.dp)
                        .testTag("export_save_file_button"),
                ) {
                    if (exportUiState.isSaving) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = colors.onAccentPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                    } else {
                        Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (exportUiState.isSaving) "Saving..." else "Save .json File",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
