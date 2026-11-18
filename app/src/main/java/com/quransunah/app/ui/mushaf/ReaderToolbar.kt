package com.quransunah.app.ui.mushaf

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import com.quransunah.app.ui.theme.luxHairline
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import com.quransunah.app.R
import com.quransunah.app.domain.model.MushafPage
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
    onGoHome: () -> Unit = {},
    /** Height of the page's header slot (status bar excluded); the bar never grows past it onto line 1. */
    barHeight: androidx.compose.ui.unit.Dp = 56.dp,
) {
    @Suppress("UNUSED_VARIABLE")
    val keepSignature = Triple(page, pageNumber, hizbLabel) to (surahNames to onOpenPage)
    var menuOpen by remember { mutableStateOf(false) }

    ModernMadinahTheme {
        val colors = MaterialTheme.colorScheme
        // Floating glass toolbar: rounded card with gold hairline, page pill and tonal actions.
        // Slim glass strip inside the page's header slot (never taller than the space above line 1).
        // Actions only: the printed page header already names the surah, juz and hizb.
        val rowHeight = (barHeight - 4.dp).coerceIn(32.dp, 44.dp)
        val actionSize = rowHeight
        Box(modifier.fillMaxWidth().height(rowHeight + 4.dp).padding(horizontal = 10.dp, vertical = 2.dp), contentAlignment = Alignment.TopCenter) {
            Row(
                Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .height(rowHeight)
                    // No clip: the 48dp touch slots may extend past the slim pill.
                    .background(colors.surface, RoundedCornerShape(rowHeight / 2))
                    .border(0.8.dp, com.quransunah.app.ui.theme.LuxGold.Line.copy(alpha = if (night) 0.30f else 0.45f), RoundedCornerShape(rowHeight / 2))
                    .padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                // 48dp slots side by side (visual discs keep their own gap).
            ) {
                // Right to left (t268u): Home, search, tajweed, meanings, day/night … settings, ⋮.
                ReaderAction(R.drawable.ic_home, R.string.tab_home, onGoHome, actionSize)
                ReaderAction(R.drawable.ic_search, R.string.search_title, onSearch, actionSize)
                TajweedToggleButton(enabled = tajweedEnabled, onToggle = onToggleTajweed, buttonSize = actionSize)
                MeaningsToggleButton(selected = meaningsSelected, onToggle = { onSelectMeanings(!meaningsSelected) }, buttonSize = actionSize)
                // Day/night is always one tap away (never hidden in the menu).
                com.quransunah.app.ui.shell.ThemeToggleButton(
                    night = night, onToggle = onThemeToggle, tint = colors.primary, size = actionSize,
                )
                Spacer(Modifier.weight(1f))
                com.quransunah.app.ui.shell.LocalOpenSettings.current?.let { openSettings ->
                    com.quransunah.app.ui.shell.SettingsGearButton(openSettings, tint = colors.primary, size = actionSize)
                }
                Box {
                    ReaderAction(R.drawable.ic_more_horiz, R.string.madinah_reader_more, { menuOpen = true }, actionSize)
                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false },
                        containerColor = colors.surface,
                        shape = RoundedCornerShape(20.dp),
                        border = luxHairline(),
                        shadowElevation = 10.dp,
                    ) {
                        // Settings and day/night stay in the bar only, never in this menu.
                        val items = listOf(
                            Triple(R.string.bookmarks_save_current, R.drawable.ic_bookmark, onSavePage),
                            Triple(R.string.home_saved_places, R.drawable.ic_bookmark_border, onOpenBookmarks),
                            Triple(R.string.index_tab_surah, R.drawable.ic_tab_surahs, onOpenSurahs),
                            Triple(R.string.index_tab_juz, R.drawable.ic_format_list_bulleted, onOpenJuz),
                            Triple(R.string.tajweed_guide, R.drawable.ic_info_outline, onTajweedGuide),
                        )
                        items.forEach { (label, icon, action) ->
                            DropdownMenuItem(
                                text = { Text(stringResource(label), style = MaterialTheme.typography.bodyLarge) },
                                leadingIcon = {
                                    Icon(painterResource(icon), null, Modifier.size(20.dp), tint = colors.primary)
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

/**
 * Always-visible meanings/translation switch. On: accent disc (meanings page). Off: muted.
 * Spoken as «معاني» or «مصحف» depending on the current mode.
 */
@Composable
private fun MeaningsToggleButton(selected: Boolean, onToggle: () -> Unit, buttonSize: androidx.compose.ui.unit.Dp) {
    val colors = MaterialTheme.colorScheme
    val label = stringResource(if (selected) R.string.reading_mode_mushaf else R.string.reading_mode_meanings)
    val ink = if (selected) colors.primary else colors.onSurfaceVariant.copy(alpha = 0.75f)
    com.quransunah.app.ui.shell.TopBarSlot(
        visualSize = buttonSize,
        interaction = Modifier
            .toggleable(
                value = selected,
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = androidx.compose.material3.ripple(bounded = false, radius = buttonSize / 2),
                role = androidx.compose.ui.semantics.Role.Switch,
                onValueChange = { onToggle() },
            )
            .semantics { contentDescription = label },
        background = if (selected) colors.primary.copy(alpha = 0.14f) else androidx.compose.ui.graphics.Color.Transparent,
    ) {
        Icon(painterResource(R.drawable.ic_translate), null, Modifier.size(com.quransunah.app.ui.shell.TopBarIconSize), tint = ink)
    }
}

@Composable
private fun ReaderAction(icon: Int, label: Int, onClick: () -> Unit, size: androidx.compose.ui.unit.Dp = 48.dp) {
    com.quransunah.app.ui.shell.TopBarIconButton(icon, stringResource(label), onClick, tint = MaterialTheme.colorScheme.primary, size = size)
}

/**
 * Always-visible tajweed colours switch. On: accent palette on a soft accent disc. Off: muted palette
 * with a slash. Spoken as «إخفاء/إظهار ألوان التجويد»; the touch area is expanded to 48dp by Compose.
 */
@Composable
private fun TajweedToggleButton(enabled: Boolean, onToggle: () -> Unit, buttonSize: androidx.compose.ui.unit.Dp) {
    val colors = MaterialTheme.colorScheme
    val label = stringResource(if (enabled) R.string.madinah_tajweed_off else R.string.madinah_tajweed_on)
    val ink = if (enabled) colors.primary else colors.onSurfaceVariant.copy(alpha = 0.75f)
    com.quransunah.app.ui.shell.TopBarSlot(
        visualSize = buttonSize,
        interaction = Modifier
            .toggleable(
                value = enabled,
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = androidx.compose.material3.ripple(bounded = false, radius = buttonSize / 2),
                role = androidx.compose.ui.semantics.Role.Switch,
                onValueChange = { onToggle() },
            )
            .semantics { contentDescription = label },
        background = if (enabled) colors.primary.copy(alpha = 0.14f) else androidx.compose.ui.graphics.Color.Transparent,
    ) {
        Icon(painterResource(R.drawable.ic_tajweed), null, Modifier.size(com.quransunah.app.ui.shell.TopBarIconSize), tint = ink)
        if (!enabled) {
            val slashBg = colors.surface
            androidx.compose.foundation.Canvas(Modifier.size(22.dp)) {
                val a = androidx.compose.ui.geometry.Offset(size.width * 0.12f, size.height * 0.12f)
                val b = androidx.compose.ui.geometry.Offset(size.width * 0.88f, size.height * 0.88f)
                drawLine(slashBg, a, b, strokeWidth = 4.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                drawLine(ink, a, b, strokeWidth = 1.8.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
            }
        }
    }
}
