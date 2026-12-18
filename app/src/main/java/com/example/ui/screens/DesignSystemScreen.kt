package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.DuaCard
import com.example.ui.components.DuaTextField
import com.example.ui.components.DuaUnderlineTabs
import com.example.ui.theme.DuaThemeTokens
import com.example.ui.theme.DuaTypeScale
import com.example.ui.theme.AnthropicSerifFontFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DesignSystemScreen(
    onChangeAppearance: (String) -> Unit,
    onOpenAppearanceCustomizer: () -> Unit,
    onBack: () -> Unit,
) {
    val colors = DuaThemeTokens.colors
    val isDark = colors.isDark
    var selectedSection by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedGlyphCategory by remember { mutableStateOf("all") }
    var copiedGlyph by remember { mutableStateOf<String?>(null) }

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
                    .testTag("ds_back_button")
                    .semantics { contentDescription = "Back" },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = colors.textPrimary)
                }
            }

            Text(
                text = "Design System",
                style = MaterialTheme.typography.displaySmall,
                color = colors.textPrimary,
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    onClick = onOpenAppearanceCustomizer,
                    shape = CircleShape,
                    color = colors.surfaceCard,
                    border = BorderStroke(1.dp, colors.borderStrong),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("ds_appearance_button")
                        .semantics { contentDescription = "Customize workspace appearance" },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Palette,
                            contentDescription = null,
                            tint = colors.accentBrandText,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
                Surface(
                    onClick = { onChangeAppearance(if (isDark) "light" else "dark") },
                    shape = CircleShape,
                    color = colors.surfaceCard,
                    border = BorderStroke(1.dp, colors.borderStrong),
                    modifier = Modifier
                        .testTag("ds_theme_toggle")
                        .semantics { contentDescription = if (isDark) "Switch to light theme" else "Switch to dark theme" },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = if (isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                            contentDescription = null,
                            tint = colors.accentBrandText,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = if (isDark) "Light" else "Dark",
                            style = DuaTypeScale.xs.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary,
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .align(Alignment.CenterHorizontally)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            DuaTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = "Filter design system",
                placeholder = "Search tokens, components, icons or contrast…",
                leadingIcon = Icons.Rounded.Search,
                modifier = Modifier.testTag("ds_search_input"),
            )

            DuaUnderlineTabs(
                tabs = listOf("Tokens", "Components", "Audit", "Manifest"),
                selectedIndex = selectedSection,
                onSelect = { selectedSection = it },
            )
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .align(Alignment.CenterHorizontally),
        ) {
            item(key = "ds_hero_stats") {
                DuaCard(tonal = true) {
                    Text(
                        text = "DUA WARM · AIBO DESIGN SYSTEM",
                        style = DuaTypeScale.xs.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.accentBrandText,
                    )
                    Text(
                        text = "Verified tokens, components, WCAG AA contrast & 240 icons.",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = AnthropicSerifFontFamily),
                        color = colors.textPrimary,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StatBadge("240", "icons")
                        StatBadge("18", "styles")
                        StatBadge("17", "illustrations")
                        StatBadge("18", "components")
                        StatBadge("54/54", "WCAG AA")
                        StatBadge("13", "cleaned")
                    }
                }
            }

            when (selectedSection) {
                0 -> designTokensSection(searchQuery = searchQuery)
                1 -> designComponentsSection(searchQuery = searchQuery)
                2 -> designAuditSection(searchQuery = searchQuery, initialDark = isDark)
                else -> designManifestSection(
                    searchQuery = searchQuery,
                    selectedGlyphCategory = selectedGlyphCategory,
                    copiedGlyph = copiedGlyph,
                    onSelectGlyphCategory = { selectedGlyphCategory = it },
                    onCopyGlyph = { copiedGlyph = it },
                )
            }
        }
    }
}

@Composable
private fun StatBadge(value: String, label: String) {
    val colors = DuaThemeTokens.colors
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colors.surfaceCard,
        border = BorderStroke(1.dp, colors.hairlineBorder),
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = AnthropicSerifFontFamily),
                color = colors.textPrimary,
            )
            Text(
                text = label,
                style = DuaTypeScale.xs,
                color = colors.textSecondary,
            )
        }
    }
}
