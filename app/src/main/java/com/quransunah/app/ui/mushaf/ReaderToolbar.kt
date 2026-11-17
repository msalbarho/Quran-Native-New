package com.quransunah.app.ui.mushaf

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import com.quransunah.app.ui.theme.LuxMoonIcon
import com.quransunah.app.ui.theme.luxCard
import com.quransunah.app.ui.theme.luxHairline
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.quransunah.app.R
import com.quransunah.app.core.ArabicRtl
import com.quransunah.app.core.EasternArabic
import com.quransunah.app.domain.model.MushafPage
import com.quransunah.app.ui.index.SurahNames
import com.quransunah.app.ui.theme.ModernMadinahTheme

@Composable
internal fun ReaderToolbar(
    page: MushafPage?,
    pageNumber: Int,
    surahNames: Map<Int, String>,
    hizbLabel: String,
    night: Boolean,
    meaningsSelected: Boolean,
    tajweedEnabled: Boolean,
    onSearch: () -> Unit,
    onSavePage: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenPage: () -> Unit,
    onOpenSurahs: () -> Unit,
    onOpenJuz: () -> Unit,
    onSelectMeanings: (Boolean) -> Unit,
    onToggleTajweed: () -> Unit,
    onTajweedGuide: () -> Unit,
    onThemeToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val language = ArabicRtl.currentTag(LocalContext.current)
    val surah = HeaderGlyphFit.firstSurahOnPage(page)
    val name = surah?.let {
        SurahNames.localized(language, it) ?: surahNames[it]
    }.orEmpty()
    val juz = page?.let {
        stringResource(R.string.header_juz, EasternArabic.format(it.juzNumber))
    }.orEmpty()

    ModernMadinahTheme {
        val colors = MaterialTheme.colorScheme
        // Floating glass toolbar: rounded card with gold hairline, page pill and tonal actions.
        Box(modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp), contentAlignment = Alignment.TopCenter) {
            Row(
                Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .luxCard(RoundedCornerShape(20.dp), elevation = 8.dp, opaque = true)
                    .padding(horizontal = 6.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f).padding(start = 10.dp)) {
                    Text(
                        name.ifBlank { stringResource(R.string.tab_reading) },
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (juz.isNotEmpty()) {
                        Text(
                            listOf(juz, hizbLabel).filter { it.isNotBlank() }.joinToString(" · "),
                            color = colors.onSurfaceVariant,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Surface(
                    onClick = onOpenPage,
                    shape = RoundedCornerShape(50),
                    color = colors.secondaryContainer,
                    contentColor = colors.onSecondaryContainer,
                    modifier = Modifier.heightIn(min = 40.dp),
                ) {
                    Box(Modifier.padding(horizontal = 14.dp, vertical = 9.dp), contentAlignment = Alignment.Center) {
                        Text(
                            stringResource(R.string.madinah_current_page, EasternArabic.format(pageNumber)),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                        )
                    }
                }
                Spacer(Modifier.size(2.dp))
                ReaderAction(R.drawable.ic_search, R.string.search_title, onSearch)
                ReaderAction(R.drawable.ic_bookmark, R.string.bookmarks_save_current, onSavePage)
                Box {
                    ReaderAction(R.drawable.ic_more_horiz, R.string.madinah_reader_more) { menuOpen = true }
                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false },
                        containerColor = colors.surface,
                        shape = RoundedCornerShape(20.dp),
                        border = luxHairline(),
                        shadowElevation = 10.dp,
                    ) {
                        val items = listOf(
                            Triple(R.string.index_tab_surah, R.drawable.ic_tab_surahs, onOpenSurahs),
                            Triple(R.string.index_tab_juz, R.drawable.ic_format_list_bulleted, onOpenJuz),
                            Triple(R.string.home_saved_places, R.drawable.ic_bookmark_border, onOpenBookmarks),
                            Triple(if (meaningsSelected) R.string.reading_mode_mushaf else R.string.reading_mode_meanings, R.drawable.ic_nav_quran) {
                                onSelectMeanings(!meaningsSelected)
                            },
                            Triple(if (tajweedEnabled) R.string.madinah_tajweed_off else R.string.madinah_tajweed_on, if (tajweedEnabled) R.drawable.ic_visibility_off_eye else R.drawable.ic_visibility, onToggleTajweed),
                            Triple(R.string.tajweed_guide, R.drawable.ic_info_outline, onTajweedGuide),
                            Triple(if (night) R.string.theme_to_light else R.string.theme_to_dark, 0, onThemeToggle),
                        )
                        items.forEach { (label, icon, action) ->
                            DropdownMenuItem(
                                text = { Text(stringResource(label), style = MaterialTheme.typography.bodyLarge) },
                                leadingIcon = {
                                    if (icon == 0) LuxMoonIcon(colors.primary) else Icon(painterResource(icon), null, Modifier.size(20.dp), tint = colors.primary)
                                },
                                onClick = {
                                    menuOpen = false
                                    action()
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReaderAction(icon: Int, label: Int, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(44.dp)) {
        Icon(painterResource(icon), stringResource(label), Modifier.size(22.dp), tint = MaterialTheme.colorScheme.primary)
    }
}
