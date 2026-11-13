package com.quransunah.app.ui.shell

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.quransunah.app.R
import com.quransunah.app.core.ArabicRtl
import com.quransunah.app.core.EasternArabic
import com.quransunah.app.core.WirdPlan
import com.quransunah.app.ui.index.SurahNames
import com.quransunah.app.ui.theme.ModernMadinahTheme

private data class HomeShortcut(
    val title: Int,
    val icon: Int,
    val action: () -> Unit,
    val description: Int? = null,
)

@Composable
fun HomeScreen(
    currentSurah: String,
    currentSurahNumber: Int?,
    currentAyah: Int?,
    currentPage: Int,
    onOpenReading: () -> Unit,
    onOpenTraining: () -> Unit,
    onOpenListening: () -> Unit,
    onOpenIndex: () -> Unit,
    onOpenSavedPlaces: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSearch: () -> Unit,
    wirdPlan: WirdPlan.State?,
    todayEpochDay: Long,
    onStartWird: () -> Unit,
    onSaveWird: (Int) -> Unit,
    onRemoveWird: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var wirdSetupOpen by rememberSaveable { mutableStateOf(false) }
    val openWird = {
        if (wirdPlan?.current != null) onStartWird() else wirdSetupOpen = true
    }
    val position = if (currentSurahNumber != null && currentAyah != null) {
        val surahLabel = SurahNames.displayName(
            ArabicRtl.currentTag(LocalContext.current),
            currentSurahNumber,
            currentSurah.ifEmpty { stringResource(R.string.surah_fallback, EasternArabic.format(currentSurahNumber)) },
        )
        stringResource(R.string.home_last_page, surahLabel, EasternArabic.format(currentAyah))
    } else {
        null
    }
    val shortcuts = listOf(
        HomeShortcut(R.string.home_index_title, R.drawable.ic_format_list_bulleted, onOpenIndex, R.string.home_index_description),
        HomeShortcut(R.string.home_listening_title, R.drawable.ic_headset, onOpenListening, R.string.home_listening_description),
        HomeShortcut(R.string.home_training_title, R.drawable.ic_training_brain, onOpenTraining, R.string.home_training_description),
        HomeShortcut(R.string.home_saved_places, R.drawable.ic_bookmark, onOpenSavedPlaces),
        HomeShortcut(R.string.wird_title, R.drawable.ic_nav_quran, openWird),
        HomeShortcut(R.string.search_title, R.drawable.ic_search, onOpenSearch),
    )

    ModernMadinahTheme {
        val colors = MaterialTheme.colorScheme
        Column(
            modifier = modifier.background(colors.background),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.inverseSurface)
                        .statusBarsPadding()
                        .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    HomeHeader(onOpenSearch, onOpenSettings)
                    ReadingCard(
                        position = position,
                        page = currentPage,
                        onOpenReading = onOpenReading,
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    BoxWithConstraints(Modifier.fillMaxWidth()) {
                        val columns = if (maxWidth >= 360.dp) 3 else 2
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            shortcuts.chunked(columns).forEach { row ->
                                Row(
                                    modifier = Modifier.height(IntrinsicSize.Min),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    row.forEach { shortcut ->
                                        HomeShortcutCard(shortcut, Modifier.weight(1f).fillMaxHeight())
                                    }
                                }
                            }
                        }
                    }
                    WirdCard(
                        state = wirdPlan,
                        todayEpochDay = todayEpochDay,
                        onStartReading = onStartWird,
                        onOpenSetup = { wirdSetupOpen = true },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            CurvedBottomNav(
                activeTab = AppTab.Home,
                onTabChange = { if (it == AppTab.Reading) onOpenReading() else onOpenListening() },
                onIndexPress = onOpenIndex,
                onTrainingPress = onOpenTraining,
                onSettingsPress = onOpenSettings,
            )
        }
    }

    if (wirdSetupOpen) {
        WirdSetupDialog(
            currentDays = wirdPlan?.takeIf { !it.finished }?.days,
            onConfirm = {
                onSaveWird(it)
                wirdSetupOpen = false
            },
            onRemove = if (wirdPlan != null) ({
                onRemoveWird()
                wirdSetupOpen = false
            }) else null,
            onDismiss = { wirdSetupOpen = false },
        )
    }
}

@Composable
private fun HomeHeader(onSearch: () -> Unit, onSettings: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onSearch) {
            Icon(painterResource(R.drawable.ic_search), stringResource(R.string.search_title), tint = colors.inverseOnSurface)
        }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(R.string.home_title), color = colors.inverseOnSurface, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
            Text(stringResource(R.string.madinah_home_subtitle), color = colors.tertiary, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
        }
        IconButton(onClick = onSettings) {
            Icon(painterResource(R.drawable.ic_settings), stringResource(R.string.home_settings), tint = colors.inverseOnSurface)
        }
    }
}

@Composable
private fun ReadingCard(position: String?, page: Int, onOpenReading: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onOpenReading,
        shape = RoundedCornerShape(20.dp),
        color = colors.secondary,
        contentColor = colors.onSecondary,
    ) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(stringResource(R.string.madinah_last_read), color = colors.tertiary, style = MaterialTheme.typography.labelLarge)
            position?.let { Text(it, style = MaterialTheme.typography.titleMedium) }
            Text(stringResource(R.string.madinah_current_page, EasternArabic.format(page)), style = MaterialTheme.typography.bodySmall)
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .background(colors.surface, RoundedCornerShape(14.dp))
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    stringResource(R.string.home_reading_title),
                    color = colors.primary,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
private fun HomeShortcutCard(shortcut: HomeShortcut, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = shortcut.action,
        modifier = modifier.heightIn(min = 92.dp),
        shape = RoundedCornerShape(16.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outlineVariant),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                Modifier.size(36.dp).background(colors.surfaceVariant, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(shortcut.icon), null, Modifier.size(20.dp), tint = colors.primary)
            }
            Text(stringResource(shortcut.title), style = MaterialTheme.typography.titleMedium)
            shortcut.description?.let {
                Text(stringResource(it), color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
