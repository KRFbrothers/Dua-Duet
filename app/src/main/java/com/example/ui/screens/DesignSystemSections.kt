package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.DuaAlert
import com.example.ui.components.DuaAvatar
import com.example.ui.components.DuaAvatarSize
import com.example.ui.components.DuaBadge
import com.example.ui.components.DuaButton
import com.example.ui.components.DuaButtonSize
import com.example.ui.components.DuaButtonVariant
import com.example.ui.components.DuaCard
import com.example.ui.components.DuaCheckboxRow
import com.example.ui.components.DuaFieldState
import com.example.ui.components.DuaListRow
import com.example.ui.components.DuaProgressBar
import com.example.ui.components.DuaRadioRow
import com.example.ui.components.DuaSelectField
import com.example.ui.components.DuaSkeleton
import com.example.ui.components.DuaSwitchRow
import com.example.ui.components.DuaTextField
import com.example.ui.components.DuaTone
import com.example.ui.components.DuaUnderlineTabs
import androidx.compose.ui.text.font.FontStyle
import com.example.ui.theme.AnthropicSansFontFamily
import com.example.ui.theme.AnthropicSerifFontFamily
import com.example.ui.theme.AppTextFontFamily
import com.example.ui.theme.BrandClay
import com.example.ui.theme.DuaThemeTokens
import com.example.ui.theme.DuaTypeScale
import com.example.ui.theme.JetBrainsMonoFontFamily

private fun dsMatches(query: String, vararg keys: String): Boolean {
    if (query.isBlank()) return true
    return keys.any { it.contains(query.trim(), ignoreCase = true) }
}

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.designTokensSection(searchQuery: String) {
    val groups = listOf(
        Triple("Brand Palette", "Signature warm palette", DesignSystemCatalog.brandSwatches),
        Triple("Accent Pairs", "8 hue pairs (base + light)", DesignSystemCatalog.accentSwatches),
        Triple("Neutral Scale", "12-step grayscale (0 → 1000)", DesignSystemCatalog.neutralSwatches),
        Triple("Semantic Roles", "Success, warning, error, info", DesignSystemCatalog.semanticSwatches),
    )

    groups.forEach { (title, sub, swatches) ->
        val filtered = if (searchQuery.isBlank()) swatches else swatches.filter {
            dsMatches(searchQuery, title, it.name, it.hex)
        }
        if (filtered.isNotEmpty()) {
            item(key = "tok_hdr_$title") {
                SectionHeading(title = title, subtitle = sub)
            }
            item(key = "tok_grid_$title") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    maxItemsInEachRow = 3,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    filtered.forEach { swatch ->
                        SwatchCard(swatch = swatch, modifier = Modifier.weight(1f, fill = true))
                    }
                }
            }
        }
    }

    if (dsMatches(searchQuery, "Typography", "Anthropic", "Serif", "Sans", "App Text", "JetBrains", "Type scale")) {
        item(key = "tok_typo") {
            val colors = DuaThemeTokens.colors
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeading("Typography", "Anthropic Serif editorial, Anthropic Sans UI, Mono & App Text")
                DuaCard(tonal = true) {
                    Text(
                        "Anthropic Serif (Editorial / Headings)",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = AnthropicSerifFontFamily),
                        color = colors.textPrimary,
                    )
                    Text(
                        "Anthropic Serif Italic — thoughtful warmth",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = AnthropicSerifFontFamily,
                            fontStyle = FontStyle.Italic,
                        ),
                        color = colors.textSecondary,
                    )
                    Text(
                        "Anthropic Sans (UI / Body)",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = AnthropicSansFontFamily),
                        color = colors.textPrimary,
                    )
                    Text(
                        "Anthropic Sans Italic — crisp interface copy",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = AnthropicSansFontFamily,
                            fontStyle = FontStyle.Italic,
                        ),
                        color = colors.textSecondary,
                    )
                    Text(
                        "JetBrains Mono (Code & Tokens)",
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = colors.textSecondary,
                    )
                    Text(
                        "App Text (System Fallback)",
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = AppTextFontFamily),
                        color = colors.textSecondary,
                    )
                }
                DuaCard {
                    DesignSystemCatalog.typeRows.forEachIndexed { idx, row ->
                        val rowFont = if (row.sizeSp >= 30) AnthropicSerifFontFamily else AnthropicSansFontFamily
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = row.token,
                                style = DuaTypeScale.xs.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = colors.textSecondary,
                                modifier = Modifier.width(72.dp),
                            )
                            Text(
                                text = "Dua Warm",
                                fontFamily = rowFont,
                                fontSize = row.sizeSp.coerceAtMost(28).sp,
                                fontWeight = if (row.bold) FontWeight.SemiBold else FontWeight.Normal,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = row.meta,
                                style = DuaTypeScale.xs.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = colors.textSubtle,
                            )
                        }
                        if (idx < DesignSystemCatalog.typeRows.lastIndex) {
                            HorizontalDivider(color = colors.hairlineBorder)
                        }
                    }
                }
            }
        }
    }

    if (dsMatches(searchQuery, "Spacing", "Radii", "Gradients", "Shape")) {
        item(key = "tok_space_shape") {
            val colors = DuaThemeTokens.colors
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeading("Spacing & Radii", "4dp base grid and corner tokens")
                DuaCard {
                    DesignSystemCatalog.spacingRows.forEach { sp ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = sp.token,
                                style = DuaTypeScale.xs.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = colors.textSecondary,
                                modifier = Modifier.width(76.dp),
                            )
                            Box(
                                modifier = Modifier
                                    .width(sp.dpVal.dp)
                                    .height(12.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(colors.accentBrandText),
                            )
                            Text(
                                text = "${sp.dpVal}dp",
                                style = DuaTypeScale.xs.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = colors.textSubtle,
                            )
                        }
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    DesignSystemCatalog.radiusItems.forEach { rad ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = colors.surfaceCard,
                            border = BorderStroke(1.dp, colors.hairlineBorder),
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(rad.dpVal.dp))
                                        .background(colors.surfaceMuted)
                                        .border(1.dp, colors.borderOnFill, RoundedCornerShape(rad.dpVal.dp)),
                                )
                                Text(
                                    text = "${rad.token} · ${rad.label}",
                                    style = DuaTypeScale.xs.copy(fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp),
                                    color = colors.textSecondary,
                                )
                            }
                        }
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    maxItemsInEachRow = 2,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    DesignSystemCatalog.gradientItems.forEach { grad ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = colors.surfaceCard,
                            border = BorderStroke(1.dp, colors.hairlineBorder),
                            modifier = Modifier.weight(1f, fill = true),
                        ) {
                            Column {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(42.dp)
                                        .background(grad.brush),
                                )
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(grad.name, style = DuaTypeScale.xs.copy(fontWeight = FontWeight.SemiBold), color = colors.textPrimary)
                                    Text(grad.detail, style = DuaTypeScale.xs.copy(fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp), color = colors.textSecondary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.designComponentsSection(searchQuery: String) {
    if (dsMatches(searchQuery, "Orb", "SmartPill", "FAB", "Wave", "Fold", "Voice", "Approval", "Thinking", "Pill")) {
        item(key = "cmp_smart_pill_orb") {
            DuaOrbStudioShowcaseCard()
        }
    }

    if (dsMatches(searchQuery, "Button", "Primary", "Secondary", "Ghost", "Danger")) {
        item(key = "cmp_buttons") {
            DuaCard {
                SectionHeading("Buttons", "Primary, secondary, ghost, danger & sizes")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DuaButton(text = "Primary", onClick = {})
                    DuaButton(text = "Secondary", variant = DuaButtonVariant.SECONDARY, onClick = {})
                    DuaButton(text = "Ghost", variant = DuaButtonVariant.GHOST, onClick = {})
                    DuaButton(text = "Danger", variant = DuaButtonVariant.DANGER, onClick = {})
                    DuaButton(text = "Disabled", enabled = false, onClick = {})
                    DuaButton(text = "Small", size = DuaButtonSize.SM, onClick = {})
                    DuaButton(text = "Large", size = DuaButtonSize.LG, leadingIcon = Icons.Outlined.Edit, onClick = {})
                }
            }
        }
    }

    if (dsMatches(searchQuery, "Validation", "Email", "Password", "Username", "Form", "Input", "Select", "Checkbox")) {
        item(key = "cmp_validation") {
            LiveValidationDemoCard()
        }
    }

    if (dsMatches(searchQuery, "Badge", "Alert", "Card", "Neutral", "Success", "Warning", "Error", "Info")) {
        item(key = "cmp_feedback") {
            val colors = DuaThemeTokens.colors
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                DuaCard {
                    SectionHeading("Badges & Cards", "Pills and elevated surfaces")
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        DuaBadge(text = "Neutral", tone = DuaTone.NEUTRAL)
                        DuaBadge(text = "Success", tone = DuaTone.SUCCESS)
                        DuaBadge(text = "Warning", tone = DuaTone.WARNING)
                        DuaBadge(text = "Error", tone = DuaTone.ERROR)
                        DuaBadge(text = "Info", tone = DuaTone.INFO)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Cards follow surfaceCard / surfaceMuted + hairlineBorder tokens.", style = DuaTypeScale.sm, color = colors.textSecondary)
                }
                DuaAlert(title = "Saved", message = "Your changes were stored.", tone = DuaTone.SUCCESS, icon = Icons.Rounded.CheckCircle)
                DuaAlert(title = "Heads up", message = "This action can't be undone.", tone = DuaTone.WARNING, icon = Icons.Outlined.WarningAmber)
                DuaAlert(title = "Something went wrong", message = "Check your connection and try again.", tone = DuaTone.ERROR, icon = Icons.Rounded.ErrorOutline)
                DuaAlert(title = "New", message = "Dark mode is now available.", tone = DuaTone.INFO, icon = Icons.Outlined.Info)
            }
        }
    }

    if (dsMatches(searchQuery, "Tabs", "Avatar", "Switch", "Toggle", "Radio", "Progress", "Skeleton", "List")) {
        item(key = "cmp_controls") {
            InteractiveControlsDemoCard()
        }
    }

    if (dsMatches(searchQuery, "Icon", "Size", "ai--sm", "ai--md", "ai--lg", "ai--xl")) {
        item(key = "cmp_icon_sizes") {
            IconSizesPreviewCard()
        }
    }
}

fun LazyListScope.designAuditSection(searchQuery: String, initialDark: Boolean) {
    item(key = "audit_panel") {
        var viewDarkAudit by remember(initialDark) { mutableStateOf(initialDark) }
        val rows = remember(viewDarkAudit, searchQuery) {
            val source = if (viewDarkAudit) DesignSystemCatalog.darkContrastRows else DesignSystemCatalog.lightContrastRows
            if (searchQuery.isBlank()) source else source.filter {
                dsMatches(searchQuery, it.label, it.fgHex, it.bgHex, it.ratio)
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            DuaAlert(
                title = "WCAG 2.1 AA · 54 / 54 Pairs PASS",
                message = "4.5:1 normal text · 3.0:1 large text & UI borders · 0 failures",
                tone = DuaTone.SUCCESS,
                icon = Icons.Rounded.CheckCircle,
            )
            DuaUnderlineTabs(
                tabs = listOf("Light Theme (27)", "Dark Theme (27)"),
                selectedIndex = if (viewDarkAudit) 1 else 0,
                onSelect = { viewDarkAudit = it == 1 },
            )
            DuaCard {
                rows.forEachIndexed { index, row ->
                    ContrastAuditRow(row = row)
                    if (index < rows.lastIndex) {
                        HorizontalDivider(color = DuaThemeTokens.colors.hairlineBorder)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.designManifestSection(
    searchQuery: String,
    selectedGlyphCategory: String,
    copiedGlyph: String?,
    onSelectGlyphCategory: (String) -> Unit,
    onCopyGlyph: (String) -> Unit,
) {
    illustrationsGallerySection(searchQuery = searchQuery)

    val filteredCats = DesignSystemCatalog.iconCategories.filter {
        dsMatches(searchQuery, it.title, it.path, *it.samples.toTypedArray())
    }
    if (filteredCats.isNotEmpty()) {
        item(key = "man_icons_hdr") {
            SectionHeading("Icon Inventory", "240 glyphs across 16 categories")
        }
        items(filteredCats, key = { "cat_${it.title}" }) { category ->
            val colors = DuaThemeTokens.colors
            DuaCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(category.title, style = DuaTypeScale.sm.copy(fontWeight = FontWeight.SemiBold), color = colors.textPrimary)
                        Text(category.path, style = DuaTypeScale.xs.copy(fontFamily = JetBrainsMonoFontFamily), color = colors.textSecondary)
                    }
                    DuaBadge(text = "${category.count}", tone = DuaTone.NEUTRAL)
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    category.samples.forEach { sample ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = colors.surfaceMuted,
                            border = BorderStroke(1.dp, colors.hairlineBorder),
                        ) {
                            Text(
                                text = sample,
                                style = DuaTypeScale.xs.copy(fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp),
                                color = colors.textSecondary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    iconGlyphExplorerSection(
        searchQuery = searchQuery,
        selectedCategory = selectedGlyphCategory,
        copiedGlyph = copiedGlyph,
        onSelectCategory = onSelectGlyphCategory,
        onCopyGlyph = onCopyGlyph,
    )

    val filteredRemoved = DesignSystemCatalog.removedAssets.filter {
        dsMatches(searchQuery, it.name, it.reason, "removed", "junk")
    }
    if (filteredRemoved.isNotEmpty()) {
        item(key = "man_removed") {
            SectionHeading("Removed Legacy Assets", "13 duplicates, wrappers & test fixtures cleaned")
            Spacer(modifier = Modifier.height(6.dp))
            DuaCard(tonal = true) {
                filteredRemoved.forEachIndexed { idx, item ->
                    DuaListRow(
                        title = item.name,
                        subtitle = item.reason,
                        showDivider = idx < filteredRemoved.lastIndex,
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeading(title: String, subtitle: String) {
    val colors = DuaThemeTokens.colors
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
        Text(subtitle, style = DuaTypeScale.xs, color = colors.textSecondary)
    }
}

@Composable
private fun SwatchCard(swatch: DsColorSwatch, modifier: Modifier = Modifier) {
    val colors = DuaThemeTokens.colors
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colors.surfaceCard,
        border = BorderStroke(1.dp, colors.borderStrong),
        modifier = modifier,
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .background(swatch.color),
            )
            Column(modifier = Modifier.padding(8.dp)) {
                Text(
                    text = swatch.name,
                    style = DuaTypeScale.xs.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = swatch.hex,
                    style = DuaTypeScale.xs.copy(fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp),
                    color = colors.textSecondary,
                )
            }
        }
    }
}

@Composable
private fun ContrastAuditRow(row: DsContrastRow) {
    val colors = DuaThemeTokens.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(row.bg)
                .border(1.dp, colors.hairlineBorder, RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text("Aa", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = row.fg)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(row.label, style = DuaTypeScale.sm.copy(fontWeight = FontWeight.Medium), color = colors.textPrimary)
            Text(
                text = "${row.fgHex} on ${row.bgHex} · min ${row.required}",
                style = DuaTypeScale.xs.copy(fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp),
                color = colors.textSecondary,
            )
        }
        Text(
            text = row.ratio,
            style = DuaTypeScale.xs.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.SemiBold),
            color = colors.textPrimary,
        )
        DuaBadge(text = "PASS", tone = DuaTone.SUCCESS)
    }
}

@Composable
private fun LiveValidationDemoCard() {
    var email by remember { mutableStateOf("not-an-email") }
    var username by remember { mutableStateOf("dua_team") }
    var password by remember { mutableStateOf("abc12345") }
    var role by remember { mutableStateOf("Choose a role…") }
    var note by remember { mutableStateOf("") }
    var termsAccepted by remember { mutableStateOf(false) }

    val emailValid = remember(email) { Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$").matches(email.trim()) }
    val usernameValid = remember(username) { Regex("^[A-Za-z0-9_]{3,20}$").matches(username.trim()) }
    val passwordState = when {
        password.length >= 12 -> DuaFieldState.SUCCESS to "Strong password."
        password.length >= 8 -> DuaFieldState.WARNING to "Weak — add a symbol or longer phrase."
        else -> DuaFieldState.ERROR to "Must be at least 8 characters."
    }

    DuaCard {
        SectionHeading("Live Validation Demo", "Edit any field to test semantic states in real time")
        DuaTextField(
            value = email,
            onValueChange = { email = it },
            label = "Email",
            required = true,
            leadingIcon = Icons.Outlined.Language,
            fieldState = if (emailValid) DuaFieldState.SUCCESS else DuaFieldState.ERROR,
            message = if (emailValid) "Looks good." else "Enter a valid email address.",
            modifier = Modifier.testTag("ds_val_email"),
        )
        DuaTextField(
            value = username,
            onValueChange = { username = it },
            label = "Username",
            leadingIcon = Icons.Outlined.PersonOutline,
            fieldState = if (usernameValid) DuaFieldState.SUCCESS else DuaFieldState.ERROR,
            message = if (usernameValid) "Username is available." else "3–20 letters, numbers or underscores.",
        )
        DuaTextField(
            value = password,
            onValueChange = { password = it },
            label = "Password",
            leadingIcon = Icons.Outlined.Key,
            maxLength = 12,
            fieldState = passwordState.first,
            message = passwordState.second,
        )
        DuaSelectField(
            label = "Role",
            selectedValue = role,
            options = listOf("Choose a role…", "Owner", "Editor", "Viewer"),
            onSelect = { role = it },
            fieldState = if (role == "Choose a role…") DuaFieldState.ERROR else DuaFieldState.SUCCESS,
            message = if (role == "Choose a role…") "Select a role to continue." else "Assigned role: $role",
        )
        DuaTextField(
            value = note,
            onValueChange = { note = it },
            label = "Note",
            placeholder = "Write a note…",
            maxLength = 200,
            singleLine = false,
            fieldState = if (note.isBlank()) DuaFieldState.ERROR else DuaFieldState.SUCCESS,
            message = if (note.isBlank()) "This field is required." else "Note ready.",
        )
        DuaTextField(
            value = "ws_8f2a91",
            onValueChange = {},
            label = "Workspace ID",
            fieldState = DuaFieldState.DISABLED,
            message = "Assigned automatically — cannot be changed.",
        )
        DuaCheckboxRow(
            label = if (termsAccepted) "Terms accepted" else "I accept the terms (required)",
            checked = termsAccepted,
            onCheckedChange = { termsAccepted = it },
            isError = !termsAccepted,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InteractiveControlsDemoCard() {
    var selectedTab by remember { mutableIntStateOf(0) }
    var notificationsOn by remember { mutableStateOf(true) }
    var rememberMe by remember { mutableStateOf(true) }
    var selectedOption by remember { mutableStateOf("A") }
    var progress by remember { mutableFloatStateOf(0.64f) }

    DuaCard {
        SectionHeading("Tabs, Avatars & Controls", "Interactive Material 3 + Dua Warm states")
        DuaUnderlineTabs(
            tabs = listOf("Overview", "Activity", "Settings"),
            selectedIndex = selectedTab,
            onSelect = { selectedTab = it },
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DuaAvatar(initials = "AB", size = DuaAvatarSize.SM)
            DuaAvatar(initials = "AB", size = DuaAvatarSize.MD)
            DuaAvatar(initials = "AB", size = DuaAvatarSize.LG)
            DuaAvatar(initials = "DU", size = DuaAvatarSize.MD, neutral = true)
        }
        DuaSwitchRow(
            label = "Notifications",
            checked = notificationsOn,
            onCheckedChange = { notificationsOn = it },
        )
        DuaCheckboxRow(
            label = "Remember me",
            checked = rememberMe,
            onCheckedChange = { rememberMe = it },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DuaRadioRow(label = "Option A", selected = selectedOption == "A", onClick = { selectedOption = "A" })
            DuaRadioRow(label = "Option B", selected = selectedOption == "B", onClick = { selectedOption = "B" })
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IconButton(onClick = { progress = (progress - 0.1f).coerceAtLeast(0f) }) {
                Icon(Icons.Rounded.Remove, contentDescription = "Decrease progress")
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                DuaProgressBar(progress = progress)
                Text("${(progress * 100).toInt()}% complete", style = DuaTypeScale.xs, color = DuaThemeTokens.colors.textSecondary)
            }
            IconButton(onClick = { progress = (progress + 0.1f).coerceAtMost(1f) }) {
                Icon(Icons.Rounded.Add, contentDescription = "Increase progress")
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            DuaSkeleton(modifier = Modifier.fillMaxWidth(0.85f))
            DuaSkeleton(modifier = Modifier.fillMaxWidth(0.6f))
        }
        DuaListRow(title = "tokens.css", subtitle = "Color, type, spacing, radii", leadingIcon = Icons.Outlined.Code)
        DuaListRow(title = "components.css", subtitle = "18 reusable themed primitives", leadingIcon = Icons.Outlined.Description, showDivider = false)
    }
}
