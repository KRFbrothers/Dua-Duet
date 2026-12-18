package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.components.DuaChannelColorSwatch
import com.example.ui.components.DuaChannelDuotoneIcon
import com.example.ui.components.DuaChannelIcon
import com.example.ui.theme.DuaThemeTokens

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NewChannelDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, subtitle: String, colorKey: String, iconKey: String) -> Unit,
) {
    val colors = DuaThemeTokens.colors
    var name by rememberSaveable { mutableStateOf("") }
    var purpose by rememberSaveable { mutableStateOf("") }
    var selectedIconKey by rememberSaveable { mutableStateOf(DuaChannelIcon.CHECK.key) }
    var selectedColorKey by rememberSaveable { mutableStateOf(DuaChannelColorSwatch.BLUSH.key) }
    var iconPickerExpanded by rememberSaveable { mutableStateOf(false) }

    val selectedIcon = remember(selectedIconKey) { DuaChannelIcon.fromKey(selectedIconKey) }
    val selectedSwatch = remember(selectedColorKey) { DuaChannelColorSwatch.fromKey(selectedColorKey) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = colors.surfaceCard,
            border = BorderStroke(1.dp, colors.hairlineBorder),
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 24.dp)
                .widthIn(max = 420.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 22.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = "New channel",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                )

                // Icon Preview + Change Icon Pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(role = Role.Button) {
                                iconPickerExpanded = !iconPickerExpanded
                            }
                            .semantics {
                                contentDescription = "${selectedIcon.label} icon, ${selectedSwatch.label}. Tap to ${if (iconPickerExpanded) "hide" else "change"} icon"
                            }
                            .testTag("new_channel_icon_preview"),
                        contentAlignment = Alignment.Center,
                    ) {
                        DuaChannelDuotoneIcon(
                            iconKey = selectedIcon.key,
                            colorKey = selectedSwatch.key,
                            size = 42.dp,
                        )
                    }

                    AnimatedVisibility(visible = !iconPickerExpanded) {
                        Row {
                            Spacer(modifier = Modifier.size(14.dp))
                            Surface(
                                onClick = { iconPickerExpanded = true },
                                shape = CircleShape,
                                color = Color.Transparent,
                                border = BorderStroke(1.dp, colors.borderStrong),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("new_channel_change_icon_button"),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 18.dp),
                                ) {
                                    Text(
                                        text = "Change icon",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }

                // Name Input
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Name",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                        color = colors.textPrimary,
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        placeholder = {
                            Text(
                                text = "Q4 planning",
                                color = colors.textSubtle,
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.accentPrimary,
                            unfocusedBorderColor = colors.borderStrong,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary,
                            cursorColor = colors.accentPrimary,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("new_channel_name_input"),
                    )
                }

                // Expanded 31-Icon Duotone Grid & 10-Color Swatch Palette
                AnimatedVisibility(
                    visible = iconPickerExpanded,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            DuaChannelIcon.entries.forEach { icon ->
                                val isSelected = icon.key == selectedIcon.key
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable(role = Role.RadioButton) {
                                            selectedIconKey = icon.key
                                        }
                                        .semantics {
                                            selected = isSelected
                                            contentDescription = "${icon.label} icon"
                                        }
                                        .testTag("channel_icon_${icon.key}"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .then(
                                                if (isSelected) {
                                                    Modifier.border(
                                                        width = 1.8.dp,
                                                        color = colors.textPrimary,
                                                        shape = RoundedCornerShape(12.dp),
                                                    )
                                                } else {
                                                    Modifier
                                                }
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        DuaChannelDuotoneIcon(
                                            iconKey = icon.key,
                                            colorKey = selectedSwatch.key,
                                            size = 26.dp,
                                        )
                                    }
                                }
                            }
                        }

                        // 10-Color Palette (2 rows of 5)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            DuaChannelColorSwatch.entries.chunked(5).forEach { rowSwatches ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    rowSwatches.forEach { swatch ->
                                        val isSelected = swatch.key == selectedSwatch.key
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .clickable(role = Role.RadioButton) {
                                                    selectedColorKey = swatch.key
                                                }
                                                .semantics {
                                                    selected = isSelected
                                                    contentDescription = "${swatch.label} channel color"
                                                }
                                                .testTag("channel_color_${swatch.key}"),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .then(
                                                        if (isSelected) {
                                                            Modifier.border(
                                                                width = 2.dp,
                                                                color = colors.textPrimary,
                                                                shape = CircleShape,
                                                            )
                                                        } else {
                                                            Modifier
                                                        }
                                                    ),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(32.dp)
                                                        .clip(CircleShape)
                                                        .background(swatch.swatchColor),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Purpose Input
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Purpose",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                        color = colors.textPrimary,
                    )
                    OutlinedTextField(
                        value = purpose,
                        onValueChange = { purpose = it },
                        placeholder = {
                            Text(
                                text = "What should Dua know about this channel?",
                                color = colors.textSubtle,
                            )
                        },
                        minLines = 3,
                        maxLines = 4,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.accentPrimary,
                            unfocusedBorderColor = colors.hairlineBorder,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary,
                            cursorColor = colors.accentPrimary,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("new_channel_purpose_input"),
                    )
                }

                // Cancel / Create Action Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, colors.borderStrong),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("new_channel_cancel_button"),
                    ) {
                        Text(
                            text = "Cancel",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Button(
                        onClick = {
                            onConfirm(
                                name.trim(),
                                purpose.trim(),
                                selectedSwatch.key,
                                selectedIcon.key,
                            )
                        },
                        enabled = name.isNotBlank(),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accentPrimary,
                            contentColor = colors.onAccentPrimary,
                            disabledContainerColor = colors.textSubtle.copy(alpha = 0.45f),
                            disabledContentColor = colors.surfaceCard,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("new_channel_create_button"),
                    ) {
                        Text(
                            text = "Create",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
