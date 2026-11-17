package com.quransunah.app.ui.shell

import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.runtime.remember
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
import com.quransunah.app.ui.theme.luxEntrance
import com.quransunah.app.ui.theme.rememberMotionEnabled
import com.quransunah.app.ui.theme.MosqueSceneBackground
import com.quransunah.app.ui.theme.SceneScrim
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
    night: Boolean = false,
    onThemeToggle: () -> Unit = {},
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
    // Quick actions: everything that left the long Home list stays one tap away (الفهرس lives in the nav,
    // the wird is the card above).
    val quick = listOf(
        HomeFeature(R.string.home_listening_title, null, R.drawable.ic_headset, null, onOpenListening),
        HomeFeature(R.string.home_training_title, null, R.drawable.ic_training_brain, null, onOpenTraining),
        HomeFeature(R.string.home_saved_places, null, R.drawable.ic_bookmark, null, onOpenSavedPlaces),
        HomeFeature(R.string.search_title, null, R.drawable.ic_search, null, onOpenSearch),
    )

    ModernMadinahTheme {
        val scroll = rememberScrollState()
        val motion = rememberMotionEnabled()
        BoxWithConstraints(modifier) {
            val sceneGap = (maxHeight * 0.30f - 96.dp).coerceIn(12.dp, 260.dp)
            MosqueSceneBackground(
                Modifier.matchParentSize(),
                scrim = SceneScrim.Home,
                anchorY = 0.20f,
                parallax = { if (motion) scroll.value.toFloat() else 0f },
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scroll)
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
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    HomeHeader(onOpenSearch, onOpenSettings, night, onThemeToggle, Modifier.luxEntrance(0))
                    // The scene owns the top third; content starts below the mosque.
                    Spacer(Modifier.height(sceneGap))
                    Box(Modifier.luxEntrance(1)) { ContinueReadingCard(position, currentPage, onOpenReading) }
                    Box(Modifier.luxEntrance(2)) {
                    WirdCard(
                        state = wirdPlan,
                        todayEpochDay = todayEpochDay,
                        onStartReading = onStartWird,
                        onOpenSetup = { wirdSetupOpen = true },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    }
                    LuxCard(Modifier.fillMaxWidth().luxEntrance(3), elevation = 4.dp, ornament = true) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp)) {
                            quick.forEach { QuickAction(it, Modifier.weight(1f)) }
                        }
                    }
                }
            }
            CurvedBottomNav(
                activeTab = AppTab.Home,
                onTabChange = { when (it) { AppTab.Reading -> onOpenReading(); AppTab.Listening -> onOpenListening(); else -> Unit } },
                onIndexPress = onOpenIndex,
                onTrainingPress = onOpenTraining,
                onSettingsPress = onOpenSettings,
                glass = NavGlass.Light,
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
private fun HomeHeader(onSearch: () -> Unit, onSettings: () -> Unit, night: Boolean, onThemeToggle: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    // Time-of-day greeting from the device clock only (no new data).
    val morning = remember {
        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        hour in 4..11
    }
    val buttonBorder = com.quransunah.app.ui.theme.LuxGold.Line.copy(alpha = if (night) 0.26f else 0.40f)
    Column(modifier.fillMaxWidth().padding(top = 10.dp)) {
        // Shared top-bar order (RTL): day/night … flexible (greeting) … search, settings.
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(TopBarGroupSpacing),
        ) {
            ThemeToggleButton(
                night = night,
                onToggle = onThemeToggle,
                tint = colors.primary,
                background = colors.surface,
                border = buttonBorder,
            )
            Row(
                Modifier.weight(1f).padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(com.quransunah.app.ui.theme.LuxGold.Line))
                Text(
                    stringResource(if (morning) R.string.home_greeting_morning else R.string.home_greeting_evening),
                    color = colors.onSurfaceVariant,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            TopBarIconButton(R.drawable.ic_search, stringResource(R.string.search_title), onSearch, tint = colors.primary, background = colors.surface, border = buttonBorder)
            SettingsGearButton(onSettings, tint = colors.primary, background = colors.surface, border = buttonBorder)
        }
        HomeCalligraphicTitle(night)
        Text(
            stringResource(R.string.madinah_home_subtitle),
            color = colors.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun ContinueReadingCard(position: String?, page: Int, onOpenReading: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    LuxCard(Modifier.fillMaxWidth(), onClick = onOpenReading, elevation = 8.dp, ornament = true) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LuxIconTile(R.drawable.ic_nav_quran, size = 46.dp, iconSize = 23.dp)
            Spacer(Modifier.size(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.madinah_last_read),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant,
                )
                Text(stringResource(R.string.home_reading_title), style = MaterialTheme.typography.titleLarge, color = colors.onSurface)
                Text(
                    listOfNotNull(position, stringResource(R.string.madinah_current_page, EasternArabic.format(page))).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.size(8.dp))
            Box(
                Modifier.size(46.dp).clip(CircleShape).background(colors.primary),
                contentAlignment = Alignment.Center,
            ) {
                LuxChevron(color = colors.onPrimary, size = 22.dp)
            }
        }
    }
}

@Composable
private fun QuickAction(f: HomeFeature, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = f.action)
            .heightIn(min = 84.dp)
            .padding(horizontal = 2.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
    ) {
        LuxIconTile(f.icon, size = 42.dp, iconSize = 21.dp)
        Text(
            stringResource(f.title),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
            color = colors.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}

@Composable
private fun HomeCalligraphicTitle(night: Boolean) {
    val accentDark = com.quransunah.app.ui.theme.PaperPalettes.swatchGradient(
        com.quransunah.app.ui.theme.LocalPaperPaletteId.current,
    ).first
    // Deep brown/gold by day (palette accent), warm gold at night.
    val ink = if (night) com.quransunah.app.ui.theme.LuxGold.Line else accentDark
    CalligraphyTitle(
        tint = ink,
        modifier = Modifier
            .padding(vertical = 6.dp)
            .fillMaxWidth(0.92f)
            .widthIn(max = 300.dp),
    )
}

/** Fallback aspect of res/drawable/title_quran_kareem.xml (viewport 1965 × 654); the painter's own size wins. */
internal const val CalligraphyTitleAspect = 1965f / 654f

/**
 * «القرآن الكريم» in Thuluth (vector traced from the supplied artwork), tinted with [tint].
 * Width comes from [modifier]; height follows the artwork's aspect. Shared by Home and the splash.
 */
@Composable
internal fun CalligraphyTitle(
    tint: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    val label = stringResource(R.string.home_title)
    val painter = androidx.compose.ui.res.painterResource(R.drawable.title_quran_kareem)
    val intrinsic = painter.intrinsicSize
    val aspect = if (intrinsic.width > 0f && intrinsic.height > 0f) intrinsic.width / intrinsic.height else CalligraphyTitleAspect
    androidx.compose.foundation.Image(
        painter = painter,
        contentDescription = label,
        colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(tint),
        contentScale = androidx.compose.ui.layout.ContentScale.Fit,
        modifier = modifier.then(Modifier.aspectRatio(aspect)),
    )
}
