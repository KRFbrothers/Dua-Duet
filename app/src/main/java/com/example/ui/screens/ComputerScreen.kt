package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.LaptopMac
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.unit.dp
import com.example.ui.theme.DuaThemeTokens
import com.example.viewmodel.SessionsUiState

@Composable
fun ComputerScreen(
    sessionsUiState: SessionsUiState,
    onClose: () -> Unit,
    onRefresh: () -> Unit,
    onToggleShowAll: () -> Unit,
    onOpenSessionChannel: (String) -> Unit,
    onCheckAgain: () -> Unit,
    onAddComputer: (name: String, folders: String) -> Unit,
) {
    val colors = DuaThemeTokens.colors
    var showAddComputerDialog by remember { mutableStateOf(false) }
    var showMissingHelpDialog by remember { mutableStateOf(false) }

    val visibleSessions = if (sessionsUiState.showAllSessions) {
        sessionsUiState.sessions
    } else {
        sessionsUiState.sessions.take(3)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBg)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                onClick = onClose,
                shape = CircleShape,
                color = Color.Transparent,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("sessions_close_button")
                    .semantics { contentDescription = "Close Sessions" },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Close, contentDescription = null, tint = colors.textPrimary)
                }
            }
            Text(
                text = "Sessions",
                style = MaterialTheme.typography.displaySmall,
                color = colors.textPrimary,
            )
            Surface(
                onClick = onRefresh,
                shape = CircleShape,
                color = Color.Transparent,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("sessions_refresh_button")
                    .semantics { contentDescription = "Refresh sessions" },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = colors.textPrimary)
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .align(Alignment.CenterHorizontally),
        ) {
            // Sessions Card
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = colors.surfaceMuted,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        if (visibleSessions.isEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.LaptopMac,
                                    contentDescription = null,
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(28.dp),
                                )
                                Text(
                                    text = "No AI runs recorded yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary,
                                )
                                Text(
                                    text = "Live chat replies, memory dream synthesis, and agent workflows appear here automatically.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary,
                                )
                            }
                        } else {
                            visibleSessions.forEachIndexed { idx, session ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .clickable(role = Role.Button) { onOpenSessionChannel(session.channelHint) }
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = session.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = colors.textPrimary,
                                        )
                                        Text(
                                            text = session.subtitle,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (session.hasError) colors.statusError else colors.textSecondary,
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = colors.textSecondary,
                                    )
                                }
                                if (idx < visibleSessions.lastIndex || sessionsUiState.sessions.size > 3) {
                                    HorizontalDivider(color = colors.hairlineBorder)
                                }
                            }

                            if (sessionsUiState.sessions.size > 3) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .clickable(role = Role.Button, onClick = onToggleShowAll)
                                        .padding(horizontal = 16.dp, vertical = 14.dp)
                                        .testTag("sessions_show_all_button"),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = if (sessionsUiState.showAllSessions) "Show less" else "Show all ${sessionsUiState.sessions.size}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.statusInfo,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Missing something?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.statusInfo,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable(role = Role.Button) { showMissingHelpDialog = true }
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                )
            }

            // Computers
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Computers",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                    sessionsUiState.computers.filter { !it.isCloud }.forEach { computer ->
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = colors.surfaceMuted,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(modifier = Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.LaptopMac,
                                        contentDescription = null,
                                        tint = colors.textPrimary,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .size(9.dp)
                                            .clip(CircleShape)
                                            .background(if (computer.online) colors.statusSuccess else colors.textSecondary),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(computer.name, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                    Text(computer.detail, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "Checked at ${sessionsUiState.checkedLabel} ·",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                        )
                        Text(
                            text = "Check again",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.statusInfo,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable(role = Role.Button, onClick = onCheckAgain)
                                .padding(horizontal = 8.dp, vertical = 8.dp)
                                .testTag("check_again_button"),
                        )
                    }
                }
            }

            // In the cloud
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "In the cloud",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                    sessionsUiState.computers.filter { it.isCloud }.forEach { cloud ->
                        Surface(
                            onClick = { onOpenSessionChannel("dua_gen_ai") },
                            shape = RoundedCornerShape(22.dp),
                            color = colors.surfaceMuted,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Icon(Icons.Outlined.Cloud, contentDescription = null, tint = colors.textSecondary)
                                    Column {
                                        Text(cloud.name, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                        Text(cloud.detail, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                                    }
                                }
                                if (cloud.actionHint.isNotBlank()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = cloud.actionHint,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.accentBrandText,
                                        )
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                            contentDescription = null,
                                            tint = colors.textSecondary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Surface(
                        onClick = { showAddComputerDialog = true },
                        shape = RoundedCornerShape(22.dp),
                        color = colors.surfaceMuted,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_computer_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = colors.textPrimary)
                            Text("Add a computer", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        }
                    }
                }
            }
        }
    }

    if (showAddComputerDialog) {
        var name by remember { mutableStateOf("") }
        var folders by remember { mutableStateOf("2") }
        AlertDialog(
            onDismissRequest = { showAddComputerDialog = false },
            title = { Text("Add a computer", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Host name") },
                        placeholder = { Text("e.g. WORKSTATION-02") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = folders,
                        onValueChange = { folders = it },
                        label = { Text("Synced folders") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddComputer(name, folders)
                        showAddComputerDialog = false
                    },
                    enabled = name.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DuaThemeTokens.colors.accentPrimary,
                        contentColor = DuaThemeTokens.colors.onAccentPrimary,
                    ),
                ) {
                    Text("Connect")
                }
            },
            dismissButton = { TextButton(onClick = { showAddComputerDialog = false }) { Text("Cancel") } },
        )
    }

    if (showMissingHelpDialog) {
        AlertDialog(
            onDismissRequest = { showMissingHelpDialog = false },
            title = { Text("Missing a session?", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    "Ensure your desktop runtime is signed into the same Google account and tap Check again to refresh connected folders.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                TextButton(onClick = { showMissingHelpDialog = false }) { Text("Got it") }
            },
        )
    }
}
