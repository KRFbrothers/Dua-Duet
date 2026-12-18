package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Channel
import com.example.data.TaskPriority
import com.example.data.TaskStatus
import com.example.ui.theme.DuaThemeTokens

enum class TaskSortOption(val label: String) {
    PRIORITY("Priority"),
    STATUS("Status"),
    RECENT("Recent"),
}

@Composable
fun TaskFilterChipsBar(
    sortOption: TaskSortOption,
    selectedPriorities: Set<TaskPriority>,
    selectedStatuses: Set<TaskStatus>,
    isCustomStatusFilter: Boolean,
    hasActiveCustomFilter: Boolean,
    onCycleSort: () -> Unit,
    onQuickTogglePriority: (TaskPriority) -> Unit,
    onQuickToggleStatus: (TaskStatus) -> Unit,
    onResetDefaults: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DuaThemeTokens.colors
    val isPriorityFiltered = selectedPriorities.size < TaskPriority.entries.size

    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (hasActiveCustomFilter) {
            item(key = "chip_reset") {
                FilterChip(
                    selected = false,
                    onClick = onResetDefaults,
                    label = { Text("Reset") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, colors.hairlineBorder),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("tasks_chip_reset"),
                )
            }
        }

        item(key = "chip_sort") {
            FilterChip(
                selected = sortOption != TaskSortOption.PRIORITY,
                onClick = onCycleSort,
                label = {
                    Text(
                        text = "Sort: ${sortOption.label}",
                        fontWeight = FontWeight.Medium,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.SwapVert,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                },
                shape = RoundedCornerShape(999.dp),
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = colors.surfaceMuted,
                    selectedContainerColor = colors.accentSoft,
                    selectedLabelColor = colors.accentBrandText,
                    selectedLeadingIconColor = colors.accentBrandText,
                ),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (sortOption != TaskSortOption.PRIORITY) {
                        colors.accentPrimary.copy(alpha = 0.35f)
                    } else {
                        colors.hairlineBorder
                    },
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("tasks_sort_cycle_chip"),
            )
        }

        items(TaskPriority.entries, key = { "priority_${it.key}" }) { priority ->
            val selected = isPriorityFiltered && priority in selectedPriorities
            val dotColor = when (priority) {
                TaskPriority.URGENT -> colors.statusError
                TaskPriority.HIGH -> colors.statusAmber
                TaskPriority.CAN_WAIT -> colors.textSecondary
            }
            FilterChip(
                selected = selected,
                onClick = { onQuickTogglePriority(priority) },
                label = { Text(priority.label) },
                leadingIcon = {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(dotColor),
                    )
                },
                shape = RoundedCornerShape(999.dp),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = colors.accentSoft,
                    selectedLabelColor = colors.accentBrandText,
                    selectedLeadingIconColor = colors.accentBrandText,
                ),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (selected) colors.accentPrimary.copy(alpha = 0.35f) else colors.hairlineBorder,
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("tasks_chip_priority_${priority.key}"),
            )
        }

        items(TaskStatus.entries, key = { "status_${it.key}" }) { status ->
            val selected = isCustomStatusFilter && status in selectedStatuses
            FilterChip(
                selected = selected,
                onClick = { onQuickToggleStatus(status) },
                label = { Text(status.label) },
                leadingIcon = { TaskStatusGlyph(status = status, size = 15.dp) },
                shape = RoundedCornerShape(999.dp),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = colors.accentSoft,
                    selectedLabelColor = colors.accentBrandText,
                    selectedLeadingIconColor = colors.accentBrandText,
                ),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (selected) colors.accentPrimary.copy(alpha = 0.35f) else colors.hairlineBorder,
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("tasks_chip_status_${status.key}"),
            )
        }
    }
}

@Composable
fun ChannelScopeDropdown(
    expanded: Boolean,
    channels: List<Channel>,
    selectedChannelId: String?,
    onSelectChannelId: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = DuaThemeTokens.colors
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceCard,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .width(248.dp)
            .testTag("tasks_channel_dropdown"),
    ) {
        Text(
            text = "Show tasks from",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable {
                    onSelectChannelId(null)
                    onDismiss()
                }
                .testTag("tasks_channel_option_all")
                .padding(horizontal = 18.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "All channels",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
            )
            if (selectedChannelId == null) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Selected",
                    tint = colors.statusInfo,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        HorizontalDivider(color = colors.hairlineBorder)
        channels.forEach { channel ->
            val selected = selectedChannelId == channel.id
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable {
                        onSelectChannelId(channel.id)
                        onDismiss()
                    }
                    .testTag("tasks_channel_option_${channel.id}")
                    .padding(horizontal = 18.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                ChannelGlyphIcon(channel = channel)
                Text(
                    text = channel.name,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Selected",
                        tint = colors.statusInfo,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun SortAndStatusDropdown(
    expanded: Boolean,
    sortOption: TaskSortOption,
    selectedPriorities: Set<TaskPriority>,
    selectedStatuses: Set<TaskStatus>,
    onSelectSort: (TaskSortOption) -> Unit,
    onTogglePriority: (TaskPriority) -> Unit,
    onToggleStatus: (TaskStatus) -> Unit,
    onResetDefaults: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = DuaThemeTokens.colors
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceCard,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .width(256.dp)
            .testTag("tasks_filter_dropdown"),
    ) {
        Text(
            text = "Sort by",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
        )
        TaskSortOption.entries.forEach { option ->
            val selected = sortOption == option
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { onSelectSort(option) }
                    .testTag("tasks_sort_${option.name.lowercase()}")
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(modifier = Modifier.width(20.dp), contentAlignment = Alignment.Center) {
                    if (selected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Selected",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Text(
                    text = option.label,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.textPrimary,
                )
            }
        }

        HorizontalDivider(color = colors.hairlineBorder, modifier = Modifier.padding(vertical = 4.dp))

        Text(
            text = "Priority levels",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
        )
        TaskPriority.entries.forEach { priority ->
            val checked = priority in selectedPriorities
            val dotColor = when (priority) {
                TaskPriority.URGENT -> colors.statusError
                TaskPriority.HIGH -> colors.statusAmber
                TaskPriority.CAN_WAIT -> colors.textSecondary
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { onTogglePriority(priority) }
                    .testTag("tasks_priority_filter_${priority.key}")
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(modifier = Modifier.width(20.dp), contentAlignment = Alignment.Center) {
                    if (checked) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Checked",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(dotColor),
                )
                Text(
                    text = priority.label,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.textPrimary,
                )
            }
        }

        HorizontalDivider(color = colors.hairlineBorder, modifier = Modifier.padding(vertical = 4.dp))

        Text(
            text = "Status tags",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
        )
        TaskStatus.entries.forEach { status ->
            val checked = status in selectedStatuses
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { onToggleStatus(status) }
                    .testTag("tasks_status_filter_${status.key}")
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(modifier = Modifier.width(20.dp), contentAlignment = Alignment.Center) {
                    if (checked) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Checked",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                TaskStatusGlyph(status = status, size = 18.dp)
                Text(
                    text = status.label,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.textPrimary,
                )
            }
        }

        HorizontalDivider(color = colors.hairlineBorder, modifier = Modifier.padding(vertical = 4.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable {
                    onResetDefaults()
                    onDismiss()
                }
                .testTag("tasks_reset_defaults")
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Spacer(modifier = Modifier.width(34.dp))
            Text(
                text = "Reset to defaults",
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textPrimary,
            )
        }
    }
}
