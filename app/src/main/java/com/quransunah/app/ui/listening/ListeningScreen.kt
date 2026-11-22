package com.quransunah.app.ui.listening

import kotlin.math.roundToInt
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import com.quransunah.app.ui.shell.GoldCornerFrame
import com.quransunah.app.ui.shell.GoldCornerFrameShape
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.animateFloat
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.quransunah.app.R
import com.quransunah.app.core.uiLayoutDirection
import com.quransunah.app.core.ArabicRtl
import com.quransunah.app.core.EasternArabic
import com.quransunah.app.core.formatPlaybackClock
import com.quransunah.app.data.catalog.ReciterNames
import com.quransunah.app.data.catalog.SurahReciter
import com.quransunah.app.ui.index.SurahNames
import com.quransunah.app.domain.model.PlaybackDomain
import com.quransunah.app.domain.model.SurahInfo
import com.quransunah.app.domain.model.PlaybackSnapshot
import com.quransunah.app.domain.model.SurahRepeatMode
import com.quransunah.app.fonts.QcfFontManager
import com.quransunah.app.ui.preview.ArabicPreviews
import com.quransunah.app.ui.preview.PreviewFixtures
import com.quransunah.app.ui.preview.PreviewTheme
import com.quransunah.app.ui.shell.ChromeTokens
import com.quransunah.app.ui.shell.TiledOrnamentBackground
import com.quransunah.app.ui.shell.ThemeToggle
import com.quransunah.app.ui.theme.LocalAppFontFamily
import com.quransunah.app.ui.theme.LocalDisplayFontFamily
import com.quransunah.app.ui.theme.LocalNightMode
import com.quransunah.app.ui.theme.MadinahPickerTheme
import com.quransunah.app.ui.theme.luxCard
import com.quransunah.app.ui.theme.luxHero
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LinearProgressIndicator
import com.quransunah.app.ui.theme.LocalPaperColors
import com.quransunah.app.ui.shell.glyphShadow
import com.quransunah.app.ui.theme.PaperColors

private val PickerShape = RoundedCornerShape(16.dp)
private val PlayShape = RoundedCornerShape(16.dp)

private enum class ListeningPicker {
    Surah,
    Reciter,
    DownloadFrom,
    DownloadTo,
}

@Composable
fun ListeningScreen(
    modifier: Modifier = Modifier,
    nightMode: Boolean = false,
    onThemeToggle: () -> Unit = {},
    viewModel: ListeningViewModel = hiltViewModel(),
) {
    val ui by viewModel.uiState.collectAsStateWithLifecycle()
    val playback by viewModel.playback.collectAsStateWithLifecycle()
    val sleepTimer by viewModel.sleepTimer.collectAsStateWithLifecycle()
    val inspection = LocalInspectionMode.current
    MadinahPickerTheme {
    ListeningScreenContent(
        ui = ui,
        playback = playback,
        sleepTimer = sleepTimer,
        onSleepTimer = viewModel::setSleepTimer,
        fontManager = if (inspection) null else viewModel.fontManager,
        nightMode = nightMode,
        onThemeToggle = onThemeToggle,
        onSelectReciter = viewModel::selectReciter,
        onSelectSurah = viewModel::selectSurah,
        onRetryReciters = viewModel::retryReciters,
        onDownloadFrom = viewModel::setDownloadFrom,
        onDownloadTo = viewModel::setDownloadTo,
        onDownload = viewModel::downloadRange,
        onPlaySurah = { viewModel.playOrToggle() },
        onStop = viewModel::stop,
        onPrevious = viewModel::playPreviousSurah,
        onNext = viewModel::playNextSurah,
        onSeek = viewModel::seekTo,
        onSelectRepeat = viewModel::selectRepeatMode,
        modifier = modifier,
    )
    }
}

@Composable
fun ListeningScreenContent(
    ui: ListeningUiState,
    playback: PlaybackSnapshot,
    fontManager: QcfFontManager?,
    nightMode: Boolean,
    onThemeToggle: () -> Unit,
    onSelectReciter: (SurahReciter) -> Unit,
    onSelectSurah: (Int) -> Unit,
    onRetryReciters: () -> Unit,
    onDownloadFrom: (Int) -> Unit,
    onDownloadTo: (Int) -> Unit,
    onDownload: () -> Unit,
    onPlaySurah: () -> Unit,
    onStop: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onSelectRepeat: (SurahRepeatMode) -> Unit,
    modifier: Modifier = Modifier,
    sleepTimer: com.quransunah.app.domain.model.SleepTimerState = com.quransunah.app.domain.model.SleepTimerState(),
    onSleepTimer: (com.quransunah.app.domain.model.SleepTimerMode) -> Unit = {},
) {
    val paper = LocalPaperColors.current
    val languageTag = ArabicRtl.currentTag(LocalContext.current)
    var picker by remember { mutableStateOf<ListeningPicker?>(null) }
    val surahName = listeningSurahName(ui.surahs, languageTag, ui.selectedSurah)
    val fromName = listeningSurahName(ui.surahs, languageTag, ui.downloadFrom)
    val toName = listeningSurahName(ui.surahs, languageTag, ui.downloadTo)
    val reciterName = ui.selectedReciter?.let { reciter ->
        ReciterNames.display(languageTag, reciter.id, reciter.name)
    }
    val index = ui.availableSurahs.indexOf(ui.selectedSurah)
    val currentActive = playback.domain == PlaybackDomain.SURAH &&
        playback.surah == ui.selectedSurah &&
        (ui.selectedMoshaf == null || playback.moshafId == ui.selectedMoshaf.id)
    val currentPlaying = currentActive && playback.isPlaying
    val pending = (ui.rangeTotal - ui.cachedInRange).coerceAtLeast(0)
    val allCached = ui.rangeTotal > 0 && ui.cachedInRange == ui.rangeTotal
    val progress = ui.download
    val downloading = progress?.running == true
    val downloadError = progress?.errorMessage != null
    val playEnabled = ui.selectedReciter != null && ui.selectedMoshaf != null
    val downloadLabel = when {
        progress?.running == true -> {
            val current = minOf(progress.done + 1, progress.total)
            stringResource(
                R.string.audio_downloading,
                EasternArabic.format(current),
                EasternArabic.format(progress.total),
            )
        }
        downloadError -> com.quransunah.app.ui.shell.friendlyErrorMessage(LocalContext.current, progress?.errorMessage)
        allCached -> stringResource(R.string.audio_downloaded)
        pending > 1 -> stringResource(R.string.audio_download_count, EasternArabic.format(pending))
        else -> stringResource(R.string.audio_download)
    }
    val nightFraction by androidx.compose.animation.core.animateFloatAsState(
        if (nightMode) 1f else 0f,
        androidx.compose.animation.core.tween(if (com.quransunah.app.ui.theme.rememberMotionEnabled()) 450 else 0),
        label = "glassNight",
    )
    val glass = rememberGlass(nightFraction)
    var rangeOpen by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    val sheetExpanded = rangeOpen || downloading || downloadError ||
        picker == ListeningPicker.DownloadFrom || picker == ListeningPicker.DownloadTo
    BoxWithConstraints(modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalLayoutDirection provides uiLayoutDirection(), LocalGlass provides glass) {
        val listeningScroll = rememberScrollState()
        var topH by remember { mutableStateOf(0) }
        var sheetH by remember { mutableStateOf(0) }
        val available = constraints.maxHeight
        val overflows = topH > 0 && sheetH > 0 && (topH + sheetH) > available + 2
        val allowScroll = sheetExpanded || overflows
        CompositionLocalProvider(LocalListeningScroll provides listeningScroll) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (allowScroll) Modifier.verticalScroll(listeningScroll) else Modifier.fillMaxHeight()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .onSizeChanged { topH = it.height },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
            // Tablets / landscape: keep the player a comfortable column width.
            Column(Modifier.widthIn(max = 640.dp).fillMaxWidth()) {
            if (ui.reciters.isEmpty()) {
                AudioScreenHeader(nightMode = nightMode, onThemeToggle = onThemeToggle)
                Text(
                    text = stringResource(
                        if (ui.recitersError) R.string.audio_reciters_error
                        else R.string.audio_loading_reciters,
                    ),
                    color = paper.textMuted,
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 32.dp, start = 16.dp, end = 16.dp),
                )
                if (ui.recitersError) {
                    Text(
                        text = stringResource(R.string.audio_retry),
                        color = paper.accent,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp).clickable(onClick = onRetryReciters)
                            .padding(top = 14.dp),
                    )
                }
            } else {
                ListeningHeroPlayer(
                    snapshot = playback,
                    surahNumber = ui.selectedSurah,
                    surahTitle = surahName,
                    reciterName = reciterName,
                    reciterId = ui.selectedReciter?.id,
                    repeatMode = ui.repeatMode,
                    fontManager = fontManager,
                    nightMode = nightMode,
                    onThemeToggle = onThemeToggle,
                    isCurrentTrackActive = currentActive,
                    playing = currentPlaying,
                    hasPrevious = index > 0,
                    hasNext = index >= 0 && index < ui.availableSurahs.lastIndex,
                    primaryDisabled = !playEnabled,
                    onPrimary = onPlaySurah,
                    onStop = onStop,
                    onPrevious = onPrevious,
                    onNext = onNext,
                    onSeek = onSeek,
                    onSelectRepeat = onSelectRepeat,
                )
                SleepTimerControl(sleepTimer, onSleepTimer)
            }
            }
            }
            if (!allowScroll) {
                Spacer(Modifier.weight(1f))
            } else {
                Spacer(Modifier.height(8.dp))
            }
            Column(Modifier.widthIn(max = 640.dp).fillMaxWidth().onSizeChanged { sheetH = it.height }) {
                ListeningControlSheet(
                    modifier = Modifier.fillMaxWidth(),
                    rangeOpen = rangeOpen,
                    onRangeOpenChange = { rangeOpen = it },
                    surahName = surahName,
                    reciterName = reciterName,
                    fromName = fromName,
                    toName = toName,
                    picker = picker,
                    surahEnabled = ui.availableSurahs.isNotEmpty(),
                    reciterEnabled = ui.reciters.isNotEmpty(),
                    rangeEnabled = ui.availableSurahs.isNotEmpty() && !downloading,
                    playing = currentPlaying,
                    downloadLabel = downloadLabel,
                    downloadError = downloadError,
                    allCached = allCached,
                    downloading = downloading,
                    downloadFraction = progress?.takeIf { it.running && it.total > 0 }?.let { it.done.toFloat() / it.total },
                    pending = pending,
                    downloadEnabled = ui.selectedMoshaf != null &&
                        ui.selectedReciter != null &&
                        !downloading &&
                        !allCached &&
                        pending > 0,
                    hint = buildString {
                        append(
                            if (ui.rangeTotal > 1) {
                                stringResource(
                                    R.string.audio_range_from_to,
                                    EasternArabic.format(ui.downloadFrom),
                                    EasternArabic.format(ui.downloadTo),
                                )
                            } else {
                                stringResource(R.string.audio_surah_only, EasternArabic.format(ui.selectedSurah))
                            },
                        )
                        reciterName?.let { append(" · "); append(it) }
                        if (allCached) {
                            append(" · ")
                            append(stringResource(R.string.playback_from_local))
                        } else if (ui.cachedInRange > 0) {
                            append(" · ")
                            append(
                                stringResource(
                                    R.string.audio_cached_of_total,
                                    EasternArabic.format(ui.cachedInRange),
                                    EasternArabic.format(ui.rangeTotal),
                                ),
                            )
                        }
                    },
                    onSurah = { picker = ListeningPicker.Surah },
                    onReciter = { picker = ListeningPicker.Reciter },
                    onFrom = { picker = ListeningPicker.DownloadFrom },
                    onTo = { picker = ListeningPicker.DownloadTo },
                    onDownload = onDownload,
                )
            }
            }
        }
        }
        }

        when (picker) {
            ListeningPicker.Surah, ListeningPicker.DownloadFrom, ListeningPicker.DownloadTo -> {
                val selected = when (picker) {
                    ListeningPicker.DownloadFrom -> ui.downloadFrom
                    ListeningPicker.DownloadTo -> ui.downloadTo
                    else -> ui.selectedSurah
                }
                AudioSurahPicker(
                    surahs = ui.surahs,
                    selectedSurah = selected,
                    fontManager = fontManager,
                    onClose = { picker = null },
                    onSelect = { surah ->
                        when (picker) {
                            ListeningPicker.DownloadFrom -> onDownloadFrom(surah)
                            ListeningPicker.DownloadTo -> onDownloadTo(surah)
                            else -> onSelectSurah(surah)
                        }
                        picker = null
                    },
                )
            }
            ListeningPicker.Reciter -> AudioReciterPicker(
                reciters = ui.reciters,
                selectedId = ui.selectedReciter?.id,
                onClose = { picker = null },
                onSelect = { reciter ->
                    onSelectReciter(reciter)
                    picker = null
                },
            )
            null -> Unit
        }
    }

@Composable
private fun listeningSurahName(
    surahs: List<SurahInfo>,
    languageTag: String,
    number: Int,
): String {
    val arabic = surahs.firstOrNull { it.number == number }?.nameArabic
    if (arabic.isNullOrBlank()) {
        return stringResource(R.string.playback_surah_fallback, EasternArabic.format(number))
    }
    val stripped = arabic.removePrefix("سُورَةُ ").removePrefix("سورة ")
    return SurahNames.displayName(languageTag, number, stripped)
}

private val SheetShape = RoundedCornerShape(22.dp)

private val LocalListeningScroll = androidx.compose.runtime.staticCompositionLocalOf<androidx.compose.foundation.ScrollState?> { null }

/**
 * Places the calligraphic surah name in the sky between the two minarets, above the dome, using
 * fractions of the drawn scene image (works for any screen size or aspect). The name shrinks to fit
 * that slot. The block's height ends just under the name so the player below can sit higher
 * and the collapsed screen can fit above the navigation bar.
 */
@Composable
private fun SceneAnchoredTitle(fallbackTopGap: androidx.compose.ui.unit.Dp, content: @Composable () -> Unit) {
    val spec = com.quransunah.app.ui.theme.LocalSceneLayout.current
    val sceneOn = com.quransunah.app.ui.theme.LocalSceneBackground.current
    val scroll = LocalListeningScroll.current
    var origin by remember { mutableStateOf<androidx.compose.ui.geometry.Offset?>(null) }
    val gapPx = with(androidx.compose.ui.platform.LocalDensity.current) { fallbackTopGap.roundToPx() }
    androidx.compose.ui.layout.Layout(
        content = content,
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { coordinates ->
                val p = coordinates.positionInRoot()
                // Content coordinates (scroll-independent) so scrolling never re-places the title.
                val o = androidx.compose.ui.geometry.Offset(p.x, p.y + (scroll?.value ?: 0))
                if (o != origin) origin = o
            },
    ) { measurables, constraints ->
        val placeable = measurables.first().measure(
            androidx.compose.ui.unit.Constraints(maxWidth = androidx.compose.ui.unit.Constraints.Infinity),
        )
        val width = constraints.maxWidth
        val o = origin
        val pw = placeable.width.coerceAtLeast(1).toFloat()
        val ph = placeable.height.coerceAtLeast(1).toFloat()
        val classicHeight = gapPx + placeable.height
        if (spec == null || !sceneOn || o == null || spec.widthPx <= 0f) {
            val scale = minOf(1f, width / pw)
            layout(width, classicHeight) {
                placeable.placeWithLayer(((width - pw) / 2f).roundToInt(), gapPx) { scaleX = scale; scaleY = scale }
            }
        } else {
            val rect = com.quransunah.app.ui.theme.sceneImageRect(spec.widthPx, spec.heightPx, spec.anchorY)
            val slot = com.quransunah.app.ui.theme.sceneTitleSlot(spec.kind)
            val scale = minOf(1f, slot.maxWidth * rect.width / pw, slot.maxHeight * rect.height / ph, width / pw)
            // Horizontal centre of this full-width row equals the screen centre (equal side padding).
            val cx = width / 2f
            val half = ph * scale / 2f
            val cy = (rect.top + slot.centerY * rect.height - o.y).coerceAtLeast(half)
            // Height ends just below the title so the controls can sit higher; do not reserve the old
            // "classic" gap under the name. Day and night use the same slot, so the name stays put.
            val height = (cy + half).roundToInt().coerceAtLeast((ph * scale).roundToInt())
            layout(width, height) {
                placeable.placeWithLayer((cx - pw / 2f).roundToInt(), (cy - ph / 2f).roundToInt()) {
                    scaleX = scale
                    scaleY = scale
                }
            }
        }
    }
}

/**
 * Player palette over the mosque scene. Night: white ink and smoked glass on the dusk scene.
 * Day: the theme's dark ink and frosted paper glass on the day scene. Animated between both.
 */
@androidx.compose.runtime.Immutable
private data class GlassColors(
    val ink: Color,
    val muted: Color,
    val fill: Color,
    val border: Color,
    val divider: Color,
    val track: Color,
    val smoke: Color,
    val chip: Color,
    val halo: Color,
    val field: Color,
    val fieldOpen: Color,
    val progress: Color = Color.White,
)

private val LocalGlass = androidx.compose.runtime.compositionLocalOf {
    GlassColors(
        Color.White, Color.White.copy(alpha = 0.70f), Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.16f),
        Color.White.copy(alpha = 0.12f), Color.White.copy(alpha = 0.40f), Color.Black.copy(alpha = 0.24f),
        Color.White.copy(alpha = 0.92f), Color.White, Color.Black.copy(alpha = 0.20f), Color.White.copy(alpha = 0.20f),
            progress = Color(0xFFF3D58E),
    )
}

/** Glass colours for [night] (1 = night, 0 = day; fractions crossfade). */
@Composable
private fun rememberGlass(nightFraction: Float): GlassColors {
    val paper = LocalPaperColors.current
    val accentDark = com.quransunah.app.ui.theme.PaperPalettes.swatchGradient(
        com.quransunah.app.ui.theme.LocalPaperPaletteId.current,
    ).first
    val night = LocalGlass.current.let {
        GlassColors(
            Color.White, Color.White.copy(alpha = 0.86f), Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.16f),
            Color.White.copy(alpha = 0.12f), Color.White.copy(alpha = 0.40f), Color.Black.copy(alpha = 0.24f),
            Color.White.copy(alpha = 0.92f), Color.White, Color.Black.copy(alpha = 0.20f), Color.White.copy(alpha = 0.20f),
            progress = Color(0xFFF3D58E),
        )
    }
    // Deeper ink and a near-opaque muted tone keep times/labels >= 4.5:1 over the bright scene (t249u).
    val ink = androidx.compose.ui.graphics.lerp(accentDark, Color.Black, 0.5f)
    val day = GlassColors(
        ink = ink,
        muted = ink.copy(alpha = 0.90f),
        fill = Color.White.copy(alpha = 0.62f),
        border = accentDark.copy(alpha = 0.22f),
        divider = accentDark.copy(alpha = 0.14f),
        track = accentDark.copy(alpha = 0.34f),
        smoke = Color.White.copy(alpha = 0.55f),
        chip = accentDark.copy(alpha = 0.16f),
        halo = accentDark,
        field = Color.White.copy(alpha = 0.55f),
        fieldOpen = accentDark.copy(alpha = 0.12f),
        progress = androidx.compose.ui.graphics.lerp(accentDark, Color.Black, 0.15f),
    )
    val t = nightFraction.coerceIn(0f, 1f)
    fun m(a: Color, b: Color) = androidx.compose.ui.graphics.lerp(a, b, t)
    return GlassColors(
        m(day.ink, night.ink), m(day.muted, night.muted), m(day.fill, night.fill), m(day.border, night.border),
        m(day.divider, night.divider), m(day.track, night.track), m(day.smoke, night.smoke), m(day.chip, night.chip),
        m(day.halo, night.halo), m(day.field, night.field), m(day.fieldOpen, night.fieldOpen),
        m(day.progress, night.progress),
    )
}

private object Glass {
    val Ink: Color @Composable @androidx.compose.runtime.ReadOnlyComposable get() = LocalGlass.current.ink
    val Muted: Color @Composable @androidx.compose.runtime.ReadOnlyComposable get() = LocalGlass.current.muted
    val Fill: Color @Composable @androidx.compose.runtime.ReadOnlyComposable get() = LocalGlass.current.fill
    val Border: Color @Composable @androidx.compose.runtime.ReadOnlyComposable get() = LocalGlass.current.border
    val Divider: Color @Composable @androidx.compose.runtime.ReadOnlyComposable get() = LocalGlass.current.divider
    val Track: Color @Composable @androidx.compose.runtime.ReadOnlyComposable get() = LocalGlass.current.track
    val Smoke: Color @Composable @androidx.compose.runtime.ReadOnlyComposable get() = LocalGlass.current.smoke
    val Chip: Color @Composable @androidx.compose.runtime.ReadOnlyComposable get() = LocalGlass.current.chip
    val Halo: Color @Composable @androidx.compose.runtime.ReadOnlyComposable get() = LocalGlass.current.halo
    val Field: Color @Composable @androidx.compose.runtime.ReadOnlyComposable get() = LocalGlass.current.field
    val Progress: Color @Composable @androidx.compose.runtime.ReadOnlyComposable get() = LocalGlass.current.progress
    val FieldOpen: Color @Composable @androidx.compose.runtime.ReadOnlyComposable get() = LocalGlass.current.fieldOpen
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun ListeningHeroPlayer(
    snapshot: PlaybackSnapshot,
    surahNumber: Int,
    surahTitle: String,
    reciterName: String?,
    reciterId: Int?,
    repeatMode: SurahRepeatMode,
    fontManager: QcfFontManager?,
    nightMode: Boolean,
    onThemeToggle: () -> Unit,
    isCurrentTrackActive: Boolean,
    playing: Boolean,
    hasPrevious: Boolean,
    hasNext: Boolean,
    primaryDisabled: Boolean,
    onPrimary: () -> Unit,
    onStop: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onSelectRepeat: (SurahRepeatMode) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val duration = if (isCurrentTrackActive) snapshot.durationMs.coerceAtLeast(0L) else 0L
    val idle = snapshot.domain == PlaybackDomain.IDLE
    val buffering = snapshot.isBuffering
    var dragging by remember { mutableFloatStateOf(-1f) }
    val progress = if (dragging >= 0f) {
        dragging
    } else if (duration > 0L) {
        (snapshot.positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val screenH = LocalConfiguration.current.screenHeightDp
    AudioScreenHeader(nightMode, onThemeToggle)
    // Without the scene, a modest gap keeps the title off the header.
    val titleGap = (screenH * 0.08f).dp.coerceIn(16.dp, 96.dp)
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // Calligraphic surah name crossfades (with a soft rise) when the surah changes.
        val titleShadow = glyphShadow(nightMode)
        SceneAnchoredTitle(fallbackTopGap = titleGap) {
        androidx.compose.animation.AnimatedContent(
            targetState = surahNumber to surahTitle,
            transitionSpec = {
                (androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(420)) +
                    androidx.compose.animation.slideInVertically(androidx.compose.animation.core.tween(420)) { it / 6 })
                    .togetherWith(androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(240)))
            },
            contentKey = { it.first },
            label = "surahName",
        ) { (number, title) ->
            SurahLigatureText(
                surahNumber = number,
                fontManager = fontManager,
                color = Glass.Ink,
                fallback = title,
                fontSize = 46.sp,
                shadow = titleShadow,
            )
        }
        }
        reciterName?.let { name ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ReciterAvatar(reciterId, name)
                Text(name, color = Glass.Ink, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (isCurrentTrackActive) snapshot.ayah?.let {
            Text(
                stringResource(R.string.word_meta_ayah) + " " + EasternArabic.format(it),
                color = Glass.Muted,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        snapshot.errorMessage?.let {
            com.quransunah.app.ui.shell.OfflineErrorState(
                message = com.quransunah.app.ui.shell.friendlyErrorMessage(LocalContext.current, it),
                onRetry = onPrimary,
                color = Color.White,
            )
        }
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 18.dp, end = 18.dp, top = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Slider(
            value = progress,
            onValueChange = { dragging = it },
            onValueChangeFinished = {
                if (duration > 0L && dragging >= 0f) {
                    onSeek((dragging * duration).toLong())
                }
                dragging = -1f
            },
            enabled = !idle && !buffering && duration > 0L,
            thumb = { GlowThumb() },
            colors = SliderDefaults.colors(
                thumbColor = Glass.Progress,
                activeTrackColor = Glass.Progress,
                inactiveTrackColor = Glass.Track,
                disabledThumbColor = Glass.Progress.copy(alpha = 0.7f),
                disabledActiveTrackColor = Glass.Progress.copy(alpha = 0.6f),
                disabledInactiveTrackColor = Glass.Track,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            modifier = Modifier.fillMaxWidth().offset(y = (-6).dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = formatPlaybackClock(if (dragging >= 0f) (dragging * duration).toLong() else if (isCurrentTrackActive) snapshot.positionMs else 0L),
                color = Glass.Muted,
                fontFamily = LocalAppFontFamily.current,
                fontSize = 12.sp,
            )
            Text(
                text = formatPlaybackClock(duration),
                color = Glass.Muted,
                fontFamily = LocalAppFontFamily.current,
                fontSize = 12.sp,
            )
        }
        Spacer(Modifier.height(4.dp))
        ListeningTransport(
            playing = playing,
            buffering = buffering && isCurrentTrackActive,
            previousEnabled = hasPrevious && !buffering,
            nextEnabled = hasNext && !buffering,
            primaryEnabled = !primaryDisabled && !buffering,
            stopEnabled = !idle,
            onPrevious = onPrevious,
            onPrimary = onPrimary,
            onNext = onNext,
            onStop = onStop,
        )
        Spacer(Modifier.height(8.dp))
        ListeningRepeatModes(
            selected = repeatMode,
            onSelect = onSelectRepeat,
        )
    }
}

@Composable
private fun GlowThumb() {
    // Clear thumb: soft glow, solid progress-coloured disc and a contrasting ring.
    Box(Modifier.size(30.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(30.dp)
                .background(
                    Brush.radialGradient(listOf(Glass.Halo.copy(alpha = 0.50f), Glass.Halo.copy(alpha = 0f))),
                    CircleShape,
                ),
        )
        Box(
            Modifier
                .size(18.dp)
                .shadow(3.dp, CircleShape)
                .background(Glass.Progress, CircleShape)
                .border(2.dp, if (LocalNightMode.current) Color.White else Color.White.copy(alpha = 0.95f), CircleShape),
        )
    }
}

@Composable
private fun ReciterAvatar(reciterId: Int?, name: String) {
    val photo = reciterId?.let { com.quransunah.app.media.AudioArtwork.reciterDrawable(it) } ?: 0
    Box(
        Modifier
            .size(40.dp)
            .border(
                2.dp,
                Brush.sweepGradient(
                    listOf(
                        com.quransunah.app.ui.theme.LuxGold.Soft,
                        com.quransunah.app.ui.theme.LuxGold.Line,
                        Color(0xFFF6E7C1),
                        com.quransunah.app.ui.theme.LuxGold.Line,
                        com.quransunah.app.ui.theme.LuxGold.Soft,
                    ),
                ),
                CircleShape,
            )
            .padding(3.dp)
            .clip(CircleShape)
            .background(Glass.Fill),
        contentAlignment = Alignment.Center,
    ) {
        if (photo != 0) {
            Image(
                painterResource(photo),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize().clip(CircleShape),
            )
        } else {
            Text(name.trim().take(1), color = Glass.Ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
    }
}

/** t284: smaller than the former 78dp, still clearly larger than the 52dp side controls. */
private val ListeningPlaySize = 66.dp

@Composable
private fun ListeningTransport(
    playing: Boolean,
    buffering: Boolean,
    previousEnabled: Boolean,
    nextEnabled: Boolean,
    primaryEnabled: Boolean,
    stopEnabled: Boolean,
    onPrevious: () -> Unit,
    onPrimary: () -> Unit,
    onNext: () -> Unit,
    onStop: () -> Unit,
) {
    val accentDark = com.quransunah.app.ui.theme.PaperPalettes.swatchGradient(
        com.quransunah.app.ui.theme.LocalPaperPaletteId.current,
    ).first
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val previousIcon = if (rtl) R.drawable.ic_skip_next else R.drawable.ic_skip_previous
    val nextIcon = if (rtl) R.drawable.ic_skip_previous else R.drawable.ic_skip_next
    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HeroCircleButton(onClick = onPrevious, enabled = previousEnabled, size = 52.dp, background = Glass.Fill.copy(alpha = 0.14f), border = Glass.Border) {
            Icon(painterResource(previousIcon), stringResource(R.string.audio_prev_surah), tint = Glass.Ink, modifier = Modifier.size(24.dp))
        }
        Box(contentAlignment = Alignment.Center) {
        // Soft breathing halo while a recitation plays (motion preference respected).
        if (playing && com.quransunah.app.ui.theme.rememberMotionEnabled()) {
            val halo = androidx.compose.animation.core.rememberInfiniteTransition(label = "halo")
            val pulse by halo.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                    androidx.compose.animation.core.tween(2200, easing = androidx.compose.animation.core.FastOutSlowInEasing),
                ),
                label = "haloPulse",
            )
            Box(
                Modifier
                    .size(ListeningPlaySize)
                    .graphicsLayer {
                        val sc = 1f + 0.32f * pulse
                        scaleX = sc
                        scaleY = sc
                        alpha = 0.45f * (1f - pulse)
                    }
                    .background(Glass.Halo, CircleShape),
            )
        }
        HeroCircleButton(
            onClick = onPrimary,
            enabled = primaryEnabled,
            size = ListeningPlaySize,
            background = Color.White,
            border = Color.Transparent,
            modifier = Modifier.shadow(14.dp, CircleShape, clip = false, ambientColor = Color.Black.copy(alpha = 0.5f), spotColor = Color.Black.copy(alpha = 0.5f)),
        ) {
            androidx.compose.animation.AnimatedContent(
                targetState = if (buffering) 2 else if (playing) 1 else 0,
                transitionSpec = {
                    (androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(220)) +
                        androidx.compose.animation.scaleIn(androidx.compose.animation.core.tween(260), initialScale = 0.6f))
                        .togetherWith(
                            androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(160)) +
                                androidx.compose.animation.scaleOut(androidx.compose.animation.core.tween(160), targetScale = 0.6f),
                        )
                },
                label = "playMorph",
            ) { state ->
                when (state) {
                    2 -> CircularProgressIndicator(modifier = Modifier.size(24.dp), color = accentDark, strokeWidth = 2.4.dp)
                    else -> Icon(
                        painter = painterResource(if (state == 1) R.drawable.ic_pause else R.drawable.ic_play_arrow),
                        contentDescription = stringResource(if (state == 1) R.string.audio_pause else R.string.audio_play),
                        tint = accentDark,
                        modifier = Modifier.size(31.dp),
                    )
                }
            }
        }
        }
        HeroCircleButton(onClick = onNext, enabled = nextEnabled, size = 52.dp, background = Glass.Fill.copy(alpha = 0.14f), border = Glass.Border) {
            Icon(painterResource(nextIcon), stringResource(R.string.audio_next_surah), tint = Glass.Ink, modifier = Modifier.size(24.dp))
        }
        HeroCircleButton(onClick = onStop, enabled = stopEnabled, size = 52.dp, background = Glass.Fill.copy(alpha = 0.14f), border = Glass.Border) {
            Icon(painterResource(R.drawable.ic_stop), stringResource(R.string.audio_stop), tint = Glass.Ink, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun HeroCircleButton(
    onClick: () -> Unit,
    enabled: Boolean,
    size: androidx.compose.ui.unit.Dp,
    background: Color,
    border: Color,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .size(size)
            .alpha(if (enabled) 1f else 0.38f)
            .clip(CircleShape)
            .background(background)
            .then(
                if (border == Color.Transparent) {
                    Modifier
                } else {
                    Modifier.border(1.dp, border, CircleShape)
                },
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/** Segmented control: three repeat modes in one smoked track; the selected one is a white chip. */
@Composable
private fun ListeningRepeatModes(
    selected: SurahRepeatMode,
    onSelect: (SurahRepeatMode) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Glass.Smoke)
            .border(1.dp, Glass.Border, RoundedCornerShape(16.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        RepeatModeButton(
            icon = R.drawable.ic_repeat,
            label = stringResource(R.string.audio_repeat_all),
            selected = selected == SurahRepeatMode.REMAINING,
            onClick = { onSelect(SurahRepeatMode.REMAINING) },
            modifier = Modifier.weight(1f),
        )
        RepeatModeButton(
            icon = R.drawable.ic_repeat_one,
            label = stringResource(R.string.audio_repeat_one),
            selected = selected == SurahRepeatMode.ONE,
            onClick = { onSelect(SurahRepeatMode.ONE) },
            modifier = Modifier.weight(1f),
        )
        RepeatModeButton(
            icon = R.drawable.ic_play_once,
            label = stringResource(R.string.audio_repeat_off),
            selected = selected == SurahRepeatMode.OFF,
            onClick = { onSelect(SurahRepeatMode.OFF) },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun RepeatModeButton(
    icon: Int,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accentDark = com.quransunah.app.ui.theme.PaperPalettes.swatchGradient(
        com.quransunah.app.ui.theme.LocalPaperPaletteId.current,
    ).first
    val mark = if (selected) accentDark else Glass.Ink.copy(alpha = 0.78f)
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(if (selected) Color.White.copy(alpha = 0.92f) else Color.Transparent)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = mark,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = label,
            color = mark,
            fontFamily = LocalAppFontFamily.current,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            fontSize = 12.sp,
            lineHeight = 14.sp,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** One glass card: السورة / القارئ rows and the download-range row (expands in place). */
@Composable
private fun ListeningControlSheet(
    modifier: Modifier = Modifier,
    rangeOpen: Boolean,
    onRangeOpenChange: (Boolean) -> Unit,
    surahName: String,
    reciterName: String?,
    fromName: String,
    toName: String,
    picker: ListeningPicker?,
    surahEnabled: Boolean,
    reciterEnabled: Boolean,
    rangeEnabled: Boolean,
    playing: Boolean,
    downloadLabel: String,
    downloadError: Boolean,
    allCached: Boolean,
    downloading: Boolean,
    downloadFraction: Float?,
    pending: Int,
    downloadEnabled: Boolean,
    hint: String,
    onSurah: () -> Unit,
    onReciter: () -> Unit,
    onFrom: () -> Unit,
    onTo: () -> Unit,
    onDownload: () -> Unit,
) {
    val expanded = rangeOpen || downloading || downloadError ||
        picker == ListeningPicker.DownloadFrom || picker == ListeningPicker.DownloadTo
    val errorRed = MaterialTheme.colorScheme.error
    val downloadBg = when {
        downloadError -> errorRed.copy(alpha = 0.22f)
        allCached -> Glass.Fill
        else -> Color.White.copy(alpha = 0.92f)
    }
    val accentDark = com.quransunah.app.ui.theme.PaperPalettes.swatchGradient(
        com.quransunah.app.ui.theme.LocalPaperPaletteId.current,
    ).first
    val downloadColor = when {
        downloadError -> Color.White
        allCached -> Glass.Ink
        else -> accentDark
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 0.dp)
            .clip(SheetShape)
            .background(Glass.Fill)
            .border(1.dp, Glass.Border, SheetShape),
    ) {
        PickerRow(
            icon = R.drawable.ic_nav_quran,
            label = stringResource(R.string.audio_surah),
            value = surahName,
            open = picker == ListeningPicker.Surah,
            playing = playing,
            enabled = surahEnabled,
            onClick = onSurah,
        )
        androidx.compose.material3.HorizontalDivider(color = Glass.Divider)
        PickerRow(
            icon = R.drawable.ic_record_voice_over,
            label = stringResource(R.string.audio_reciter),
            value = reciterName ?: "—",
            open = picker == ListeningPicker.Reciter,
            playing = false,
            enabled = reciterEnabled,
            onClick = onReciter,
        )
        androidx.compose.material3.HorizontalDivider(color = Glass.Divider)
        PickerRow(
            icon = R.drawable.ic_download,
            label = null,
            value = stringResource(R.string.audio_choose_download_surahs),
            open = expanded,
            playing = false,
            enabled = true,
            onClick = { onRangeOpenChange(!rangeOpen) },
            chevronDown = expanded,
        )
        androidx.compose.animation.AnimatedVisibility(visible = expanded) {
            Column(
                Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    if (maxWidth < 300.dp) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            RangePickerButton(stringResource(R.string.audio_range_from), fromName, picker == ListeningPicker.DownloadFrom, rangeEnabled, onFrom)
                            RangePickerButton(stringResource(R.string.audio_range_to), toName, picker == ListeningPicker.DownloadTo, rangeEnabled, onTo)
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            RangePickerButton(stringResource(R.string.audio_range_from), fromName, picker == ListeningPicker.DownloadFrom, rangeEnabled, onFrom, Modifier.weight(1f))
                            RangePickerButton(stringResource(R.string.audio_range_to), toName, picker == ListeningPicker.DownloadTo, rangeEnabled, onTo, Modifier.weight(1f))
                        }
                    }
                }
                Text(
                    text = downloadLabel,
                    color = downloadColor,
                    fontFamily = LocalAppFontFamily.current,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (downloading || (!allCached && pending <= 0)) 0.65f else 1f)
                        .clip(PlayShape)
                        .background(downloadBg)
                        .border(1.dp, if (downloadError) errorRed else Glass.Border, PlayShape)
                        .clickable(enabled = downloadEnabled, onClick = onDownload)
                        .padding(vertical = 12.dp, horizontal = 16.dp),
                )
                downloadFraction?.let {
                    LinearProgressIndicator(
                        progress = { it.coerceIn(0f, 1f) },
                        color = Glass.Ink,
                        trackColor = Glass.Track,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Text(
                    text = hint,
                    color = Glass.Muted,
                    fontFamily = LocalAppFontFamily.current,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun AudioScreenHeader(nightMode: Boolean, onThemeToggle: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 14.dp, top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(com.quransunah.app.ui.shell.TopBarGroupSpacing),
    ) {
        // Shared top-bar order (RTL): day/night … flexible (title) … settings.
        com.quransunah.app.ui.shell.ThemeToggleButton(
            night = nightMode,
            onToggle = onThemeToggle,
            tint = Glass.Ink,
            background = Glass.Fill,
            border = Glass.Border,
        )
        Row(
            Modifier.weight(1f).padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(painterResource(R.drawable.ic_headset), null, tint = Glass.Ink, modifier = Modifier.size(com.quransunah.app.ui.shell.TopBarIconSize))
            Text(
                text = stringResource(R.string.madinah_listening_title),
                color = Glass.Ink,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
            )
        }
        com.quransunah.app.ui.shell.LocalOpenSettings.current?.let { openSettings ->
            com.quransunah.app.ui.shell.SettingsGearButton(
                openSettings,
                tint = Glass.Ink,
                background = Glass.Fill,
                border = Glass.Border,
            )
        }
    }
}

private val SelectorCardHeight = 52.dp

@Composable
private fun PickerRow(
    icon: Int,
    label: String?,
    value: String,
    open: Boolean,
    playing: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    chevronDown: Boolean = false,
) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.5f)
            .clickable(enabled = enabled, onClick = onClick)
            .heightIn(min = SelectorCardHeight)
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(painterResource(icon), null, tint = Glass.Muted, modifier = Modifier.size(20.dp))
        if (label != null) {
            Text(
                text = label,
                color = Glass.Muted,
                fontFamily = LocalAppFontFamily.current,
                fontSize = 13.sp,
            )
        }
        Text(
            text = value,
            color = Glass.Ink,
            fontFamily = LocalAppFontFamily.current,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (playing) {
            Box(Modifier.size(7.dp).clip(CircleShape).background(com.quransunah.app.ui.theme.LuxGold.Soft))
        }
        Text(
            text = "›",
            color = Glass.Muted,
            fontSize = 22.sp,
            modifier = Modifier.graphicsLayer {
                rotationZ = if (chevronDown) 90f else 0f
                scaleX = if (rtl && !chevronDown) -1f else 1f
            },
        )
    }
}

@Composable
private fun RangePickerButton(
    label: String,
    value: String,
    open: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            color = Glass.Muted,
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 4.dp),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (enabled) 1f else 0.5f)
                .clip(RoundedCornerShape(14.dp))
                .background(if (open) Glass.FieldOpen else Glass.Field)
                .border(1.dp, Glass.Border, RoundedCornerShape(14.dp))
                .clickable(enabled = enabled, onClick = onClick)
                .height(46.dp)
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = value,
                color = Glass.Ink,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@ArabicPreviews
@Composable
private fun ListeningScreenPreview() {
    PreviewTheme {
        ListeningScreenContent(
            ui = PreviewFixtures.listeningUi,
            playback = PreviewFixtures.playback,
            fontManager = null,
            nightMode = false,
            onThemeToggle = {},
            onSelectReciter = {},
            onSelectSurah = {},
            onRetryReciters = {},
            onDownloadFrom = {},
            onDownloadTo = {},
            onDownload = {},
            onPlaySurah = {},
            onStop = {},
            onPrevious = {},
            onNext = {},
            onSeek = {},
            onSelectRepeat = {},
        )
    }
}

@Composable
private fun SleepTimerControl(
    state: com.quransunah.app.domain.model.SleepTimerState,
    onSelect: (com.quransunah.app.domain.model.SleepTimerMode) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val modes = com.quransunah.app.domain.model.SleepTimerMode.entries
    val labels = listOf(R.string.sleep_off, R.string.sleep_15, R.string.sleep_30, R.string.sleep_60, R.string.sleep_surah)
    androidx.compose.material3.TextButton(onClick = { open = true }, modifier = Modifier.heightIn(min = 48.dp)) {
        Text(stringResource(R.string.sleep_timer) + " · " + stringResource(labels[modes.indexOf(state.mode)]), color = Glass.Ink)
    }
    if (open) com.quransunah.app.ui.shell.ThemedListDialog(
        title = stringResource(R.string.sleep_timer), onDismiss = { open = false },
    ) {
        modes.forEachIndexed { index, _ ->
            androidx.compose.material3.TextButton(
                onClick = { onSelect(modes[index]); open = false },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).semantics { selected = state.mode == modes[index] },
            ) { Text(stringResource(labels[index])) }
        }
    }
}
