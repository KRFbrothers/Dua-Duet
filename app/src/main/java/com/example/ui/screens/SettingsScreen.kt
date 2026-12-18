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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.Build
import android.net.Uri
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.LaptopMac
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.UserProfile
import com.example.data.WorkspaceExportScope
import com.example.ui.theme.DuaAccentPreset
import com.example.ui.theme.DuaThemeTokens
import com.example.ui.theme.OnAccentWhite
import com.example.viewmodel.WorkspaceExportUiState

@Composable
fun SettingsScreen(
    profile: UserProfile?,
    appearanceMode: String,
    accentColor: String,
    notificationTypes: Set<String>,
    exportUiState: WorkspaceExportUiState,
    onBack: () -> Unit,
    onSaveProfile: (displayName: String, about: String, username: String, taskAlerts: Boolean, appearance: String) -> Unit,
    onToggleTaskAlerts: (Boolean) -> Unit,
    onOpenAppearanceCustomizer: () -> Unit,
    onToggleNotificationType: (String) -> Unit,
    onGenerateWorkspaceExport: (WorkspaceExportScope) -> Unit,
    onSaveWorkspaceExportToUri: (Uri) -> Unit,
    onMarkWorkspaceExportCopied: () -> Unit,
    onResetWorkspaceExport: () -> Unit,
    onReplayOnboarding: () -> Unit,
    onOpenDesignSystem: () -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccountData: () -> Unit,
) {
    val colors = DuaThemeTokens.colors
    val searchFocusRequester = remember { FocusRequester() }
    var searchQuery by remember { mutableStateOf("") }
    var showEditProfile by remember { mutableStateOf(false) }
    var showTokenInfo by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showRuntimesInfo by remember { mutableStateOf(false) }
    var showSkillsInfo by remember { mutableStateOf(false) }
    var showNotificationsDialog by remember { mutableStateOf(false) }
    var showExportSheet by remember { mutableStateOf(false) }

    val displayName = profile?.displayName?.ifBlank { "Fareed Ahmad" } ?: "Fareed Ahmad"
    val initials = remember(displayName) {
        displayName.trim().split(" ").filter { it.isNotBlank() }.take(2)
            .joinToString("") { it.first().uppercase() }.ifBlank { "FA" }
    }
    val taskAlerts = profile?.taskAlertsEnabled ?: true

    fun matches(vararg tokens: String): Boolean {
        if (searchQuery.isBlank()) return true
        return tokens.any { it.contains(searchQuery, ignoreCase = true) }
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
                onClick = onBack,
                shape = CircleShape,
                color = colors.surfaceCard,
                border = BorderStroke(1.dp, colors.hairlineBorder),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("settings_back_button")
                    .semantics { contentDescription = "Back" },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = colors.textPrimary)
                }
            }
            Text(
                text = "Settings",
                style = MaterialTheme.typography.displaySmall,
                color = colors.textPrimary,
            )
            Surface(
                onClick = {
                    if (searchQuery.isNotEmpty()) {
                        searchQuery = ""
                    } else {
                        searchFocusRequester.requestFocus()
                    }
                },
                shape = CircleShape,
                color = colors.surfaceCard,
                border = BorderStroke(1.dp, colors.hairlineBorder),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("settings_header_search_button")
                    .semantics { contentDescription = "Search settings" },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.textPrimary)
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .align(Alignment.CenterHorizontally),
        ) {
            // Profile Identity Card
            if (matches(displayName, "profile", "username", "photo")) {
                item(key = "profile_card") {
                    Surface(
                        onClick = { showEditProfile = true },
                        shape = RoundedCornerShape(22.dp),
                        color = colors.surfaceMuted,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = colors.userBubbleBg,
                                modifier = Modifier.size(48.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(initials, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(displayName, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                Text("Name, about, username and photo", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                            }
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.textSecondary)
                        }
                    }
                }
            }

            // Account Group
            if (matches("Edit profile", "Token Login", "Delete Account", "account")) {
                item(key = "account_group") {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = colors.surfaceMuted,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column {
                            SettingsRow(
                                icon = Icons.Outlined.PersonOutline,
                                title = "Edit profile",
                                subtitle = "Name, about, username and photo",
                                onClick = { showEditProfile = true },
                            )
                            HorizontalDivider(color = colors.hairlineBorder)
                            SettingsRow(
                                icon = Icons.Outlined.Key,
                                title = "Token Login",
                                subtitle = "Managed securely via Firebase App Check & Google Auth.",
                                onClick = { showTokenInfo = true },
                            )
                            HorizontalDivider(color = colors.hairlineBorder)
                            SettingsRow(
                                icon = Icons.Outlined.DeleteOutline,
                                title = stringResource(R.string.delete_account_title),
                                subtitle = stringResource(R.string.delete_account_subtitle),
                                onClick = { showDeleteConfirm = true },
                            )
                        }
                    }
                }
            }

            // Dua Gen AI Design System card
            if (matches("Dua Gen AI", "Design kit", "Design System", "Tokens", "WCAG", "Material 3")) {
                item(key = "dua_gen_ai_card") {
                    Surface(
                        onClick = onOpenDesignSystem,
                        shape = RoundedCornerShape(22.dp),
                        color = colors.surfaceMuted,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_design_system_card"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text("Dua Gen AI", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                Text("Design system · Tokens, 18 components & 54 AA pairs", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                            }
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.textSecondary)
                        }
                    }
                }
            }

            // Replay Onboarding
            if (matches("Replay Onboarding Guide", "welcome tour")) {
                item(key = "onboarding_card") {
                    Surface(
                        onClick = onReplayOnboarding,
                        shape = RoundedCornerShape(22.dp),
                        color = colors.surfaceMuted,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_replay_onboarding"),
                    ) {
                        SettingsRow(
                            icon = Icons.Outlined.Info,
                            title = "Replay Onboarding Guide",
                            subtitle = "Watch the welcome tour again",
                            onClick = onReplayOnboarding,
                        )
                    }
                }
            }

            // Search Settings Input
            item(key = "search_settings") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.surfaceCard,
                    border = BorderStroke(1.dp, colors.hairlineBorder),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Search settings",
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.textSecondary,
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.textPrimary),
                            cursorBrush = SolidColor(colors.accentPrimary),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(searchFocusRequester)
                                .testTag("settings_search_input"),
                        )
                    }
                }
            }

            // AI & Agent Setup
            if (matches("Runtimes", "Skill Configuration", "AI", "Agent")) {
                item(key = "ai_setup") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "AI & Agent Setup",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = colors.surfaceMuted,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column {
                                SettingsRow(
                                    icon = Icons.Outlined.LaptopMac,
                                    title = "Runtimes",
                                    subtitle = "Backend status · Gemini 4 Carbon",
                                    onClick = { showRuntimesInfo = true },
                                )
                                HorizontalDivider(color = colors.hairlineBorder)
                                SettingsRow(
                                    icon = Icons.Outlined.Build,
                                    title = "Skill Configuration",
                                    subtitle = "Thinking High & Memory Dreamer",
                                    onClick = { showSkillsInfo = true },
                                )
                            }
                        }
                    }
                }
            }

            // Preferences & Security
            if (matches("Task completion alerts", "Preferences", "Security")) {
                item(key = "prefs_security") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Preferences & Security",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = colors.surfaceMuted,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Task completion alerts",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary,
                                )
                                Switch(
                                    checked = taskAlerts,
                                    onCheckedChange = onToggleTaskAlerts,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = OnAccentWhite,
                                        checkedTrackColor = colors.statusSuccess,
                                        uncheckedThumbColor = colors.surfaceCard,
                                        uncheckedTrackColor = colors.chromeActive,
                                    ),
                                    modifier = Modifier.testTag("settings_task_alerts_switch"),
                                )
                            }
                        }
                    }
                }
            }

            // Data & Export
            if (matches("Export", "JSON", "Knowledge Graph", "Conversation", "Logs", "Backup", "Data", "Memory Space")) {
                item(key = "data_export") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Data & Export",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = colors.surfaceMuted,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            SettingsRow(
                                icon = Icons.Outlined.Download,
                                title = "Export Workspace Data (JSON)",
                                subtitle = "Download Memory Space knowledge graph & agent conversation logs",
                                testTag = "settings_export_json_row",
                                onClick = {
                                    showExportSheet = true
                                    onGenerateWorkspaceExport(exportUiState.selectedScope)
                                },
                            )
                        }
                    }
                }
            }

            // Profile & Device
            if (matches("Appearance", "Notifications", "Sign out", "light", "dark")) {
                item(key = "profile_device") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Profile & Device",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = colors.surfaceMuted,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column {
                                val appearanceLabel = when (appearanceMode.lowercase()) {
                                    "light" -> "Light"
                                    "dark" -> "Dark"
                                    else -> "System"
                                }
                                val accentPreset = DuaAccentPreset.fromKey(accentColor)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(onClick = onOpenAppearanceCustomizer)
                                        .testTag("settings_appearance_row")
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    Icon(Icons.Outlined.DarkMode, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(20.dp))
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("Appearance", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                        Text(
                                            text = "$appearanceLabel · ${accentPreset.displayName}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.textSecondary,
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .background(colors.accentPrimary, CircleShape)
                                    )
                                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.textSecondary)
                                }
                                HorizontalDivider(color = colors.hairlineBorder)
                                SettingsRow(
                                    icon = Icons.Outlined.Notifications,
                                    title = "Notifications",
                                    subtitle = "${notificationTypes.size} of 3 on",
                                    onClick = { showNotificationsDialog = true },
                                )
                                HorizontalDivider(color = colors.hairlineBorder)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(onClick = onSignOut)
                                        .padding(horizontal = 16.dp, vertical = 14.dp)
                                        .testTag("settings_sign_out_button"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = colors.textSecondary)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(R.string.sign_out_title),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = colors.statusError,
                                        )
                                        Text(
                                            text = stringResource(R.string.sign_out_subtitle),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.textSecondary,
                                        )
                                    }
                                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.textSecondary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditProfile) {
        var name by remember { mutableStateOf(displayName) }
        var about by remember { mutableStateOf(profile?.about.orEmpty()) }
        var username by remember { mutableStateOf(profile?.username.orEmpty()) }
        AlertDialog(
            onDismissRequest = { showEditProfile = false },
            title = { Text("Edit profile", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Display name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text("Username") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = about,
                        onValueChange = { about = it },
                        label = { Text("About") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveProfile(name, about, username, taskAlerts, appearanceMode)
                        showEditProfile = false
                    },
                    enabled = name.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accentPrimary,
                        contentColor = colors.onAccentPrimary,
                    ),
                ) {
                    Text("Save")
                }
            },
            dismissButton = { TextButton(onClick = { showEditProfile = false }) { Text("Cancel") } },
        )
    }

    if (showNotificationsDialog) {
        AlertDialog(
            onDismissRequest = { showNotificationsDialog = false },
            title = { Text("Notifications", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column {
                    listOf("tasks" to "Task completion alerts", "agents" to "Agent handoff updates", "meetings" to "Meeting minutes ready").forEach { (k, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleNotificationType(k) }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = k in notificationTypes,
                                onCheckedChange = { onToggleNotificationType(k) },
                            )
                            Text(label, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showNotificationsDialog = false }) { Text("Done") } },
        )
    }

    if (showTokenInfo) {
        AlertDialog(
            onDismissRequest = { showTokenInfo = false },
            title = { Text("Authentication & Attestation", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    "Your session uses Google Sign-In via Android Credential Manager and Firebase App Check attestation. No manual bearer tokens or API keys are required.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = { TextButton(onClick = { showTokenInfo = false }) { Text("Close") } },
        )
    }

    if (showRuntimesInfo) {
        AlertDialog(
            onDismissRequest = { showRuntimesInfo = false },
            title = { Text("AI Runtimes", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    "Primary model: gemini-4-carbon (ThinkingLevel.HIGH)\nFailover model: gemini-3.5-flash-lite\nDatabase: Cloud Firestore enterprise instance.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = { TextButton(onClick = { showRuntimesInfo = false }) { Text("Close") } },
        )
    }

    if (showSkillsInfo) {
        AlertDialog(
            onDismissRequest = { showSkillsInfo = false },
            title = { Text("Skill Configuration", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    "Active skills: Multi-turn Thinking Mode, Agent Channels, Memory Dreamer Synthesis, and Multimodal Photo Picker Attachments.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = { TextButton(onClick = { showSkillsInfo = false }) { Text("Close") } },
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Account Data?", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    "This permanently deletes your channels, messages, artifacts, memories, automations, and agents from Dua.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAccountData()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.statusError,
                        contentColor = OnAccentWhite,
                    ),
                ) {
                    Text("Delete")
                }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") } },
        )
    }

    if (showExportSheet) {
        WorkspaceExportSheet(
            exportUiState = exportUiState,
            onGenerateExport = onGenerateWorkspaceExport,
            onSaveToUri = onSaveWorkspaceExportToUri,
            onCopySuccess = onMarkWorkspaceExportCopied,
            onDismiss = {
                showExportSheet = false
                onResetWorkspaceExport()
            },
        )
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    testTag: String? = null,
    onClick: () -> Unit,
) {
    val colors = DuaThemeTokens.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .let { if (testTag != null) it.testTag(testTag) else it }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(icon, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(20.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
            }
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.textSecondary)
    }
}
