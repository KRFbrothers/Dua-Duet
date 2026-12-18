package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BrandClay
import com.example.ui.theme.BrandInk
import com.example.ui.theme.DuaShapeTokens
import com.example.ui.theme.DuaThemeTokens
import com.example.ui.theme.DuaTypeScale
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OnAccentWhite

enum class DuaButtonVariant { PRIMARY, SECONDARY, GHOST, DANGER }
enum class DuaButtonSize { SM, MD, LG }
enum class DuaTone { NEUTRAL, SUCCESS, WARNING, ERROR, INFO }
enum class DuaFieldState { DEFAULT, ERROR, SUCCESS, WARNING, DISABLED }
enum class DuaAvatarSize(val dp: Dp) { SM(28.dp), MD(40.dp), LG(56.dp) }

@Composable
fun DuaButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: DuaButtonVariant = DuaButtonVariant.PRIMARY,
    size: DuaButtonSize = DuaButtonSize.MD,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
) {
    val colors = DuaThemeTokens.colors
    val radii = DuaThemeTokens.radii
    val shape = RoundedCornerShape(radii.xl)
    val contentPadding = when (size) {
        DuaButtonSize.SM -> PaddingValues(horizontal = 12.dp, vertical = 6.dp)
        DuaButtonSize.MD -> PaddingValues(horizontal = 18.dp, vertical = 10.dp)
        DuaButtonSize.LG -> PaddingValues(horizontal = 24.dp, vertical = 14.dp)
    }
    val labelStyle = when (size) {
        DuaButtonSize.SM -> DuaTypeScale.xs.copy(fontWeight = FontWeight.SemiBold)
        DuaButtonSize.MD -> DuaTypeScale.sm.copy(fontWeight = FontWeight.SemiBold)
        DuaButtonSize.LG -> DuaTypeScale.base.copy(fontWeight = FontWeight.SemiBold)
    }
    val minHeightModifier = modifier
        .minimumInteractiveComponentSize()
        .heightIn(min = 48.dp)

    val content: @Composable () -> Unit = {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(text = text, style = labelStyle)
        }
    }

    when (variant) {
        DuaButtonVariant.PRIMARY -> Button(
            onClick = onClick,
            enabled = enabled,
            shape = shape,
            contentPadding = contentPadding,
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.accentPrimary,
                contentColor = colors.onAccentPrimary,
            ),
            modifier = minHeightModifier,
        ) { content() }

        DuaButtonVariant.SECONDARY -> OutlinedButton(
            onClick = onClick,
            enabled = enabled,
            shape = shape,
            contentPadding = contentPadding,
            border = BorderStroke(1.dp, colors.borderStrong),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = colors.surfaceCard,
                contentColor = colors.textPrimary,
            ),
            modifier = minHeightModifier,
        ) { content() }

        DuaButtonVariant.GHOST -> TextButton(
            onClick = onClick,
            enabled = enabled,
            shape = shape,
            contentPadding = contentPadding,
            colors = ButtonDefaults.textButtonColors(
                contentColor = colors.textPrimary,
            ),
            modifier = minHeightModifier,
        ) { content() }

        DuaButtonVariant.DANGER -> Button(
            onClick = onClick,
            enabled = enabled,
            shape = shape,
            contentPadding = contentPadding,
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.statusError,
                contentColor = if (colors.isDark) colors.canvasBg else OnAccentWhite,
            ),
            modifier = minHeightModifier,
        ) { content() }
    }
}

@Composable
fun DuaBadge(
    text: String,
    modifier: Modifier = Modifier,
    tone: DuaTone = DuaTone.NEUTRAL,
    leadingIcon: ImageVector? = null,
) {
    val colors = DuaThemeTokens.colors
    val (bg, fg, border) = when (tone) {
        DuaTone.NEUTRAL -> Triple(colors.surfaceRaised, colors.textPrimary, colors.borderStrong)
        DuaTone.SUCCESS -> Triple(colors.statusSuccessBg, colors.statusSuccess, colors.accentGreen)
        DuaTone.WARNING -> Triple(colors.statusAmberBg, colors.statusAmber, colors.accentYellow)
        DuaTone.ERROR -> Triple(colors.statusErrorBg, colors.statusError, colors.accentRed)
        DuaTone.INFO -> Triple(colors.statusInfoBg, colors.statusInfo, colors.accentBlue)
    }

    Surface(
        shape = CircleShape,
        color = bg,
        border = BorderStroke(1.dp, border),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(14.dp),
                )
            }
            Text(
                text = text,
                style = DuaTypeScale.xs.copy(fontWeight = FontWeight.SemiBold),
                color = fg,
            )
        }
    }
}

@Composable
fun DuaAlert(
    title: String?,
    message: String,
    modifier: Modifier = Modifier,
    tone: DuaTone = DuaTone.INFO,
    icon: ImageVector? = null,
    action: (@Composable () -> Unit)? = null,
) {
    val colors = DuaThemeTokens.colors
    val radii = DuaThemeTokens.radii
    val (bg, fg, border) = when (tone) {
        DuaTone.NEUTRAL -> Triple(colors.surfaceCard, colors.textPrimary, colors.borderStrong)
        DuaTone.SUCCESS -> Triple(colors.statusSuccessBg, colors.statusSuccess, colors.accentGreen)
        DuaTone.WARNING -> Triple(colors.statusAmberBg, colors.statusAmber, colors.accentYellow)
        DuaTone.ERROR -> Triple(colors.statusErrorBg, colors.statusError, colors.accentRed)
        DuaTone.INFO -> Triple(colors.statusInfoBg, colors.statusInfo, colors.accentBlue)
    }

    Surface(
        shape = RoundedCornerShape(radii.xl),
        color = bg,
        border = BorderStroke(1.dp, border),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (!title.isNullOrBlank()) {
                    Text(
                        text = title,
                        style = DuaTypeScale.sm.copy(fontWeight = FontWeight.SemiBold),
                        color = fg,
                    )
                }
                Text(
                    text = message,
                    style = DuaTypeScale.sm,
                    color = fg,
                )
            }
            if (action != null) {
                action()
            }
        }
    }
}

@Composable
fun DuaCard(
    modifier: Modifier = Modifier,
    tonal: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = DuaThemeTokens.colors
    val radii = DuaThemeTokens.radii
    Surface(
        shape = RoundedCornerShape(radii.xxl),
        color = if (tonal) colors.surfaceMuted else colors.surfaceCard,
        border = BorderStroke(1.dp, if (tonal) colors.hairlineBorder else colors.borderStrong),
        shadowElevation = if (tonal) 0.dp else 1.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content,
        )
    }
}

@Composable
fun DuaAvatar(
    initials: String,
    modifier: Modifier = Modifier,
    size: DuaAvatarSize = DuaAvatarSize.MD,
    neutral: Boolean = false,
) {
    val colors = DuaThemeTokens.colors
    val fontStyle = when (size) {
        DuaAvatarSize.SM -> DuaTypeScale.xs.copy(fontWeight = FontWeight.Bold)
        DuaAvatarSize.MD -> DuaTypeScale.sm.copy(fontWeight = FontWeight.Bold)
        DuaAvatarSize.LG -> DuaTypeScale.lg.copy(fontWeight = FontWeight.Bold)
    }
    Surface(
        shape = CircleShape,
        color = if (neutral) colors.surfaceMuted else colors.accentPrimary,
        modifier = modifier.size(size.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = initials.take(2).uppercase(),
                style = fontStyle,
                color = if (neutral) colors.textPrimary else colors.onAccentPrimary,
            )
        }
    }
}

@Composable
fun DuaTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    required: Boolean = false,
    fieldState: DuaFieldState = DuaFieldState.DEFAULT,
    message: String? = null,
    maxLength: Int? = null,
    leadingIcon: ImageVector? = null,
    suffix: String? = null,
    singleLine: Boolean = true,
) {
    val colors = DuaThemeTokens.colors
    val radii = DuaThemeTokens.radii
    val enabled = fieldState != DuaFieldState.DISABLED

    val borderColor = when (fieldState) {
        DuaFieldState.ERROR -> colors.statusError
        DuaFieldState.SUCCESS -> colors.statusSuccess
        DuaFieldState.WARNING -> colors.statusAmber
        DuaFieldState.DISABLED -> colors.hairlineBorder
        DuaFieldState.DEFAULT -> colors.borderStrong
    }
    val stateColor = when (fieldState) {
        DuaFieldState.ERROR -> colors.statusError
        DuaFieldState.SUCCESS -> colors.statusSuccess
        DuaFieldState.WARNING -> colors.statusAmber
        DuaFieldState.DISABLED -> colors.textSubtle
        DuaFieldState.DEFAULT -> colors.textSecondary
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = label,
                style = DuaTypeScale.sm.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
            )
            if (required) {
                Text(
                    text = " *",
                    style = DuaTypeScale.sm.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.statusError,
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(radii.xl))
                .background(if (enabled) colors.surfaceCard else colors.surfaceRaised)
                .border(1.dp, borderColor, RoundedCornerShape(radii.xl))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = stateColor,
                    modifier = Modifier.size(18.dp),
                )
            }
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (value.isEmpty() && placeholder.isNotEmpty()) {
                    Text(
                        text = placeholder,
                        style = DuaTypeScale.sm,
                        color = colors.textSubtle,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = { next ->
                        if (maxLength == null || next.length <= maxLength) {
                            onValueChange(next)
                        }
                    },
                    enabled = enabled,
                    singleLine = singleLine,
                    textStyle = DuaTypeScale.sm.copy(
                        color = if (enabled) colors.textPrimary else colors.textSecondary,
                    ),
                    cursorBrush = SolidColor(colors.accentPrimary),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (!suffix.isNullOrBlank()) {
                Text(
                    text = suffix,
                    style = DuaTypeScale.xs,
                    color = colors.textSecondary,
                )
            }
        }

        if (!message.isNullOrBlank() || maxLength != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = message.orEmpty(),
                    style = DuaTypeScale.xs,
                    color = stateColor,
                    modifier = Modifier.weight(1f),
                )
                if (maxLength != null) {
                    Text(
                        text = "${value.length}/$maxLength",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                        ),
                        color = colors.textSubtle,
                    )
                }
            }
        }
    }
}

@Composable
fun DuaProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    trackColor: Color = DuaThemeTokens.colors.surfaceMuted,
    barColor: Color = DuaThemeTokens.colors.accentPrimary,
) {
    val clamped = progress.coerceIn(0f, 1f)
    val shape = RoundedCornerShape(DuaShapeTokens.progressRadius)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(shape)
            .background(trackColor),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(clamped)
                .fillMaxHeight()
                .clip(shape)
                .background(barColor),
        )
    }
}

@Composable
fun DuaSkeleton(
    modifier: Modifier = Modifier,
    height: Dp = 14.dp,
) {
    val colors = DuaThemeTokens.colors
    val radii = DuaThemeTokens.radii
    val transition = rememberInfiniteTransition(label = "skeleton_shimmer")
    val shift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 600f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "skeleton_offset",
    )
    val shimmer = Brush.linearGradient(
        colors = listOf(
            colors.surfaceRaised,
            colors.surfaceMuted,
            colors.surfaceRaised,
        ),
        start = Offset(shift - 300f, 0f),
        end = Offset(shift, 0f),
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(radii.lg))
            .background(shimmer),
    )
}

@Composable
fun DuaListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leadingIcon: ImageVector? = null,
    trailing: (@Composable () -> Unit)? = null,
    showDivider: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    val colors = DuaThemeTokens.colors
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .let { if (onClick != null) it.clickable(role = Role.Button, onClick = onClick) else it }
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = colors.textSecondary,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = DuaTypeScale.sm.copy(fontWeight = FontWeight.Medium),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = DuaTypeScale.xs,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (trailing != null) {
                Spacer(modifier = Modifier.width(4.dp))
                trailing()
            }
        }
        if (showDivider) {
            HorizontalDivider(color = colors.hairlineBorder)
        }
    }
}

@Composable
fun DuaSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DuaThemeTokens.colors
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Switch) { onCheckedChange(!checked) }
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.surfaceCard,
                checkedTrackColor = colors.accentPrimary,
                uncheckedThumbColor = colors.surfaceCard,
                uncheckedTrackColor = colors.hairlineBorder,
                uncheckedBorderColor = colors.borderStrong,
            ),
        )
        Text(
            text = label,
            style = DuaTypeScale.sm,
            color = colors.textPrimary,
        )
    }
}

@Composable
fun DuaCheckboxRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
) {
    val colors = DuaThemeTokens.colors
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(role = Role.Checkbox) { onCheckedChange(!checked) }
            .padding(end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(
                checkedColor = colors.accentPrimary,
                checkmarkColor = colors.onAccentPrimary,
                uncheckedColor = if (isError) colors.statusError else colors.borderStrong,
            ),
        )
        Text(
            text = label,
            style = DuaTypeScale.sm,
            color = if (isError) colors.statusError else colors.textPrimary,
        )
    }
}

@Composable
fun DuaRadioRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DuaThemeTokens.colors
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(
            selected = selected,
            onClick = onClick,
            colors = RadioButtonDefaults.colors(
                selectedColor = colors.accentPrimary,
                unselectedColor = colors.borderStrong,
            ),
        )
        Text(
            text = label,
            style = DuaTypeScale.sm,
            color = colors.textPrimary,
        )
    }
}

@Composable
fun DuaUnderlineTabs(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DuaThemeTokens.colors
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            tabs.forEachIndexed { idx, title ->
                val selected = idx == selectedIndex
                Column(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(role = Role.Tab) { onSelect(idx) }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = title,
                        style = DuaTypeScale.sm.copy(fontWeight = FontWeight.SemiBold),
                        color = if (selected) colors.textPrimary else colors.textSecondary,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .height(2.dp)
                            .width(if (selected) 36.dp else 0.dp)
                            .background(colors.accentPrimary, CircleShape)
                    )
                }
            }
        }
        HorizontalDivider(color = colors.hairlineBorder)
    }
}

@Composable
fun DuaSelectField(
    label: String,
    selectedValue: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Choose…",
    fieldState: DuaFieldState = DuaFieldState.DEFAULT,
    message: String? = null,
) {
    val colors = DuaThemeTokens.colors
    val radii = DuaThemeTokens.radii
    var expanded by remember { mutableStateOf(false) }
    val borderColor = when (fieldState) {
        DuaFieldState.ERROR -> colors.statusError
        DuaFieldState.SUCCESS -> colors.statusSuccess
        DuaFieldState.WARNING -> colors.statusAmber
        DuaFieldState.DISABLED -> colors.hairlineBorder
        DuaFieldState.DEFAULT -> colors.borderStrong
    }
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = label,
            style = DuaTypeScale.sm.copy(fontWeight = FontWeight.SemiBold),
            color = colors.textPrimary,
        )
        Box {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(radii.xl))
                    .background(colors.surfaceCard)
                    .border(1.dp, borderColor, RoundedCornerShape(radii.xl))
                    .clickable(enabled = fieldState != DuaFieldState.DISABLED, role = Role.DropdownList) {
                        expanded = true
                    }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = selectedValue.ifBlank { placeholder },
                    style = DuaTypeScale.sm,
                    color = if (selectedValue.isBlank()) colors.textSubtle else colors.textPrimary,
                )
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = colors.textSecondary,
                    modifier = Modifier.size(18.dp),
                )
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
            ) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option) },
                        onClick = {
                            onSelect(option)
                            expanded = false
                        },
                    )
                }
            }
        }
        if (!message.isNullOrBlank()) {
            Text(
                text = message,
                style = DuaTypeScale.xs,
                color = if (fieldState == DuaFieldState.ERROR) colors.statusError else colors.textSecondary,
            )
        }
    }
}
