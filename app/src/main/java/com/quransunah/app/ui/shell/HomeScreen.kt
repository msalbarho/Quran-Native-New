package com.quransunah.app.ui.shell

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.quransunah.app.R
import com.quransunah.app.core.ArabicRtl
import com.quransunah.app.core.EasternArabic
import com.quransunah.app.core.WirdPlan
import com.quransunah.app.ui.index.SurahNames
import com.quransunah.app.ui.theme.IslamicSceneBackground
import com.quransunah.app.ui.theme.LocalNightMode
import com.quransunah.app.ui.theme.LuxCard
import com.quransunah.app.ui.theme.LuxChevron
import com.quransunah.app.ui.theme.LuxIconTile
import com.quransunah.app.ui.theme.LuxRoundIconButton
import com.quransunah.app.ui.theme.LuxSectionLabel
import com.quransunah.app.ui.theme.LuxShape
import com.quransunah.app.ui.theme.ModernMadinahTheme
import com.quransunah.app.ui.theme.luxCardColor

private data class HomeFeature(
    val title: Int,
    val description: Int?,
    val icon: Int,
    val art: Int?,
    val action: () -> Unit,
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
    val features = listOf(
        HomeFeature(R.string.home_listening_title, R.string.home_listening_description, R.drawable.ic_headset, R.drawable.home_listening, onOpenListening),
        HomeFeature(R.string.home_training_title, R.string.home_training_description, R.drawable.ic_training_brain, R.drawable.home_training, onOpenTraining),
        HomeFeature(R.string.home_index_title, R.string.home_index_description, R.drawable.ic_format_list_bulleted, R.drawable.home_index, onOpenIndex),
    )
    val quick = listOf(
        HomeFeature(R.string.home_saved_places, null, R.drawable.ic_bookmark, null, onOpenSavedPlaces),
        HomeFeature(R.string.wird_title, null, R.drawable.ic_nav_quran, null, openWird),
        HomeFeature(R.string.search_title, null, R.drawable.ic_search, null, onOpenSearch),
    )

    ModernMadinahTheme {
        val colors = MaterialTheme.colorScheme
        Box(modifier) {
            IslamicSceneBackground(Modifier.matchParentSize())
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(bottom = BottomNavBarHeight + 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    Modifier
                        .widthIn(max = 640.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    HomeHeader(onOpenSearch, onOpenSettings)
                    ContinueReadingCard(position, currentPage, onOpenReading)
                    WirdCard(
                        state = wirdPlan,
                        todayEpochDay = todayEpochDay,
                        onStartReading = onStartWird,
                        onOpenSetup = { wirdSetupOpen = true },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    LuxSectionLabel(stringResource(R.string.madinah_study_group), Modifier.padding(start = 6.dp, top = 2.dp))
                    LuxCard(Modifier.fillMaxWidth()) {
                        Column {
                            features.forEachIndexed { i, f ->
                                FeatureRow(f)
                                if (i < features.lastIndex) {
                                    HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = colors.outlineVariant.copy(alpha = 0.7f))
                                }
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        quick.forEach { QuickTile(it, Modifier.weight(1f)) }
                    }
                }
            }
            CurvedBottomNav(
                activeTab = AppTab.Home,
                onTabChange = { if (it == AppTab.Reading) onOpenReading() else onOpenListening() },
                onIndexPress = onOpenIndex,
                onTrainingPress = onOpenTraining,
                onSettingsPress = onOpenSettings,
                modifier = Modifier.align(Alignment.BottomCenter),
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
    Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(R.string.home_title),
                color = colors.primary,
                style = MaterialTheme.typography.displaySmall,
            )
            Text(
                stringResource(R.string.madinah_home_subtitle),
                color = colors.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        LuxRoundIconButton(R.drawable.ic_search, stringResource(R.string.search_title), onSearch)
        Spacer(Modifier.size(10.dp))
        LuxRoundIconButton(R.drawable.ic_settings, stringResource(R.string.home_settings), onSettings)
    }
}

@Composable
private fun ContinueReadingCard(position: String?, page: Int, onOpenReading: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val night = LocalNightMode.current
    val cardColor = luxCardColor()
    LuxCard(Modifier.fillMaxWidth(), onClick = onOpenReading, elevation = 10.dp) {
        Column {
            Box(Modifier.fillMaxWidth().height(148.dp)) {
                Image(
                    painter = painterResource(R.drawable.home_continue_reading),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alpha = if (night) 0.55f else 1f,
                    modifier = Modifier.matchParentSize(),
                )
                Box(
                    Modifier
                        .matchParentSize()
                        .background(Brush.verticalGradient(0f to Color.Transparent, 0.55f to Color.Transparent, 1f to cardColor.copy(alpha = 1f))),
                )
                Surface(
                    shape = LuxShape.Pill,
                    color = colors.primary.copy(alpha = 0.88f),
                    contentColor = colors.onPrimary,
                    modifier = Modifier.align(Alignment.TopStart).padding(12.dp),
                ) {
                    Text(
                        stringResource(R.string.madinah_last_read),
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp, top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LuxIconTile(R.drawable.ic_nav_quran, size = 48.dp, iconSize = 24.dp)
                Spacer(Modifier.size(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.home_reading_title), style = MaterialTheme.typography.titleLarge, color = colors.onSurface)
                    Text(
                        listOfNotNull(position, stringResource(R.string.madinah_current_page, EasternArabic.format(page))).joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.size(8.dp))
                Box(
                    Modifier.size(48.dp).clip(CircleShape).background(colors.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    LuxChevron(color = colors.onPrimary, size = 22.dp)
                }
            }
        }
    }
}

@Composable
private fun FeatureRow(f: HomeFeature) {
    val colors = MaterialTheme.colorScheme
    Surface(onClick = f.action, color = Color.Transparent) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 76.dp).padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (f.art != null) {
                Image(
                    painterResource(f.art),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(56.dp).clip(RoundedCornerShape(16.dp)),
                )
            } else {
                LuxIconTile(f.icon, size = 56.dp)
            }
            Spacer(Modifier.size(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.Icon(painterResource(f.icon), null, Modifier.size(17.dp), tint = colors.primary)
                    Spacer(Modifier.size(6.dp))
                    Text(stringResource(f.title), style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                }
                f.description?.let {
                    Text(stringResource(it), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                }
            }
            LuxChevron()
        }
    }
}

@Composable
private fun QuickTile(f: HomeFeature, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    LuxCard(modifier.heightIn(min = 96.dp), onClick = f.action, shape = LuxShape.CardSmall, elevation = 4.dp) {
        Column(
            Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        ) {
            LuxIconTile(f.icon, size = 40.dp, iconSize = 20.dp)
            Text(
                stringResource(f.title),
                style = MaterialTheme.typography.labelLarge,
                color = colors.onSurface,
                maxLines = 2,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}
