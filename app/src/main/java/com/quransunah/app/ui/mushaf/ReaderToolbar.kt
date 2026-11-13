package com.quransunah.app.ui.mushaf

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
        Surface(modifier.fillMaxWidth(), color = colors.surface, contentColor = colors.onSurface) {
            Column {
                Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).padding(start = 8.dp)) {
                        Text(
                            name.ifBlank { stringResource(R.string.tab_reading) },
                            style = MaterialTheme.typography.titleMedium,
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
                    TextButton(onClick = onOpenPage, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.madinah_current_page, EasternArabic.format(pageNumber)))
                    }
                    ReaderAction(R.drawable.ic_search, R.string.search_title, onSearch)
                    ReaderAction(R.drawable.ic_bookmark, R.string.bookmarks_save_current, onSavePage)
                    Box {
                        ReaderAction(R.drawable.ic_more_horiz, R.string.madinah_reader_more) { menuOpen = true }
                        DropdownMenu(
                            expanded = menuOpen,
                            onDismissRequest = { menuOpen = false },
                            containerColor = colors.surface,
                        ) {
                            val items = listOf(
                                R.string.index_tab_surah to onOpenSurahs,
                                R.string.index_tab_juz to onOpenJuz,
                                R.string.home_saved_places to onOpenBookmarks,
                                (if (meaningsSelected) R.string.reading_mode_mushaf else R.string.reading_mode_meanings) to {
                                    onSelectMeanings(!meaningsSelected)
                                },
                                (if (tajweedEnabled) R.string.madinah_tajweed_off else R.string.madinah_tajweed_on) to onToggleTajweed,
                                R.string.tajweed_guide to onTajweedGuide,
                                (if (night) R.string.theme_to_light else R.string.theme_to_dark) to onThemeToggle,
                            )
                            items.forEach { (label, action) ->
                                DropdownMenuItem(
                                    text = { Text(stringResource(label)) },
                                    onClick = {
                                        menuOpen = false
                                        action()
                                    },
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(color = colors.outlineVariant)
            }
        }
    }
}

@Composable
private fun ReaderAction(icon: Int, label: Int, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(48.dp)) {
        Icon(painterResource(icon), stringResource(label), Modifier.size(23.dp), tint = MaterialTheme.colorScheme.primary)
    }
}
