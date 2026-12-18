package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.DuaBadge
import com.example.ui.components.DuaCard
import com.example.ui.components.DuaTone
import com.example.ui.theme.AiboIconsFontFamily
import com.example.ui.theme.DuaAiboIconSize
import com.example.ui.theme.DuaIconGlyph
import com.example.ui.theme.DuaIconRegistry
import com.example.ui.theme.DuaThemeTokens
import com.example.ui.theme.DuaTypeScale
import com.example.ui.theme.JetBrainsMonoFontFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IconSizesPreviewCard() {
    val colors = DuaThemeTokens.colors
    DuaCard {
        Text("Icon Sizes", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
        Text("Scale helpers from aibo-icons.css (.ai--sm/md/lg/xl)", style = DuaTypeScale.xs, color = colors.textSecondary)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            DuaAiboIconSize.entries.forEach { entry ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.surfaceMuted,
                        border = BorderStroke(1.dp, colors.hairlineBorder),
                        modifier = Modifier.size(60.dp),
                    ) {
                        androidx.compose.foundation.layout.Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.semantics {
                                contentDescription = "${entry.cssClass} ${entry.dp.value.toInt()}dp"
                            },
                        ) {
                            Text(
                                text = "\ue0df",
                                fontFamily = AiboIconsFontFamily,
                                fontSize = entry.dp.value.sp,
                                lineHeight = entry.dp.value.sp,
                                color = colors.textPrimary,
                            )
                        }
                    }
                    Text(
                        text = "${entry.cssClass} · ${entry.dp.value.toInt()}dp",
                        style = DuaTypeScale.xs.copy(fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp),
                        color = colors.textSecondary,
                    )
                }
            }
        }
    }
}

fun LazyListScope.iconGlyphExplorerSection(
    searchQuery: String,
    selectedCategory: String,
    copiedGlyph: String?,
    onSelectCategory: (String) -> Unit,
    onCopyGlyph: (String) -> Unit,
) {
    val filteredGlyphs = DuaIconRegistry.allGlyphs.filter { item ->
        val catMatch = selectedCategory == "all" || item.category == selectedCategory
        val queryMatch = searchQuery.isBlank() ||
            item.name.contains(searchQuery, ignoreCase = true) ||
            item.category.contains(searchQuery, ignoreCase = true) ||
            item.glyph.contains(searchQuery, ignoreCase = true) ||
            item.codepoint.contains(searchQuery, ignoreCase = true)
        catMatch && queryMatch
    }

    item(key = "glyph_explorer_hdr") {
        val colors = DuaThemeTokens.colors
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Aibo Glyph Map (PUA)", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                    Text(
                        text = "240 glyphs · U+E000–U+E0EF · Tap any tile to copy CSS class",
                        style = DuaTypeScale.xs,
                        color = colors.textSecondary,
                    )
                }
                DuaBadge(text = "${filteredGlyphs.size}", tone = DuaTone.INFO)
            }

            if (copiedGlyph != null) {
                DuaBadge(text = "Copied: $copiedGlyph", tone = DuaTone.SUCCESS)
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DuaIconRegistry.categories.forEach { category ->
                    val selected = selectedCategory == category
                    val count = if (category == "all") {
                        DuaIconRegistry.allGlyphs.size
                    } else {
                        DuaIconRegistry.allGlyphs.count { it.category == category }
                    }
                    Surface(
                        onClick = { onSelectCategory(category) },
                        shape = CircleShape,
                        color = if (selected) colors.accentPrimary else colors.surfaceCard,
                        border = BorderStroke(1.dp, if (selected) colors.accentPrimary else colors.borderStrong),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp)
                            .testTag("ds_glyph_cat_$category"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "$category ($count)",
                                style = DuaTypeScale.xs.copy(fontWeight = FontWeight.SemiBold),
                                color = if (selected) colors.onAccentPrimary else colors.textPrimary,
                            )
                        }
                    }
                }
            }
        }
    }

    val rows = filteredGlyphs.chunked(3)
    items(rows.size, key = { idx -> "glyph_row_${selectedCategory}_$idx" }) { idx ->
        val context = LocalContext.current
        val rowItems = rows[idx]
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            rowItems.forEach { glyph ->
                GlyphTile(
                    glyph = glyph,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        val token = "${glyph.cssClass} (${glyph.codepoint})"
                        val clipboard = context.getSystemService(ClipboardManager::class.java)
                        clipboard?.setPrimaryClip(ClipData.newPlainText("Aibo Glyph", glyph.cssClass))
                        onCopyGlyph(token)
                    },
                )
            }
            repeat(3 - rowItems.size) {
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun GlyphTile(
    glyph: DuaIconGlyph,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = DuaThemeTokens.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = colors.surfaceCard,
        border = BorderStroke(1.dp, colors.hairlineBorder),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 84.dp)
            .semantics { contentDescription = "${glyph.name}, ${glyph.codepoint}" },
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = glyph.codeChar.toString(),
                fontFamily = AiboIconsFontFamily,
                fontSize = 22.sp,
                lineHeight = 24.sp,
                color = colors.textPrimary,
            )
            Text(
                text = glyph.name,
                style = DuaTypeScale.xs.copy(fontWeight = FontWeight.Medium, fontSize = 11.sp),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = glyph.codepoint,
                style = DuaTypeScale.xs.copy(fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp),
                color = colors.textSecondary,
                maxLines = 1,
            )
        }
    }
}

fun LazyListScope.illustrationsGallerySection(searchQuery: String) {
    val filtered = DesignSystemCatalog.illustrations.filter { item ->
        searchQuery.isBlank() ||
            item.name.contains(searchQuery, ignoreCase = true) ||
            item.group.contains(searchQuery, ignoreCase = true) ||
            item.themeTag.contains(searchQuery, ignoreCase = true) ||
            "illustration".contains(searchQuery, ignoreCase = true)
    }
    if (filtered.isEmpty()) return

    item(key = "illustrations_hdr") {
        val colors = DuaThemeTokens.colors
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Illustrations", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                Text("17 WebP light/dark consent cards, partner marks & orbit art", style = DuaTypeScale.xs, color = colors.textSecondary)
            }
            DuaBadge(text = "${filtered.size}", tone = DuaTone.NEUTRAL)
        }
    }

    val rows = filtered.chunked(2)
    items(rows.size, key = { idx -> "ill_row_$idx" }) { idx ->
        val colors = DuaThemeTokens.colors
        val rowItems = rows[idx]
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            rowItems.forEach { ill ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.surfaceCard,
                    border = BorderStroke(1.dp, colors.borderStrong),
                    modifier = Modifier.weight(1f),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Image(
                            painter = painterResource(id = ill.drawableRes),
                            contentDescription = ill.name,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(104.dp)
                                .clip(RoundedCornerShape(10.dp)),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = ill.group,
                                style = DuaTypeScale.xs.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary,
                            )
                            DuaBadge(
                                text = ill.themeTag,
                                tone = if (ill.themeTag == "Dark") DuaTone.INFO else DuaTone.NEUTRAL,
                            )
                        }
                        Text(
                            text = "${ill.name}.webp",
                            style = DuaTypeScale.xs.copy(fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp),
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            if (rowItems.size == 1) {
                Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}
