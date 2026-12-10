package com.quransunah.app.ui.study


import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.graphics.Brush
import com.quransunah.app.ui.theme.luxCard
import com.quransunah.app.share.ShareMushafLayout
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MenuAnchorType
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.quransunah.app.R
import com.quransunah.app.core.uiLayoutDirection
import com.quransunah.app.core.ArabicRtl
import com.quransunah.app.core.EasternArabic
import com.quransunah.app.data.catalog.ReciterNames
import com.quransunah.app.core.SurahAyahCounts
import com.quransunah.app.domain.model.PlaybackDomain
import com.quransunah.app.domain.model.PlaybackSnapshot
import com.quransunah.app.domain.model.QuranWord
import com.quransunah.app.fonts.QcfFontManager
import com.quransunah.app.ui.mushaf.MushafAyahLine
import com.quransunah.app.ui.mushaf.UthmanicText
import com.quransunah.app.ui.mushaf.WordRecord
import com.quransunah.app.ui.preview.ArabicPreviews
import com.quransunah.app.ui.preview.PreviewFixtures
import com.quransunah.app.ui.preview.PreviewTheme
import com.quransunah.app.ui.theme.LocalNightMode
import com.quransunah.app.ui.theme.LocalPaperColors
import com.quransunah.app.ui.theme.ModernMadinahTheme
import kotlinx.coroutines.launch

private val ReciterFieldText = TextStyle(fontSize = 16.sp)

private fun ellipsizeReciterName(measurer: TextMeasurer, text: String, maxWidthPx: Int): String {
    if (text.isEmpty() || maxWidthPx <= 0) return text
    if (measurer.measure(text, ReciterFieldText, maxLines = 1, softWrap = false).size.width <= maxWidthPx) {
        return text
    }
    var low = 0
    var high = text.length
    var best = "…"
    while (low <= high) {
        val mid = (low + high) / 2
        val candidate = text.take(mid).trimEnd() + "…"
        val width = measurer.measure(candidate, ReciterFieldText, maxLines = 1, softWrap = false).size.width
        if (width <= maxWidthPx) {
            best = candidate
            low = mid + 1
        } else {
            high = mid - 1
        }
    }
    return best
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WordSheet(
    word: WordRecord,
    onDismiss: () -> Unit,
    onStepAyah: (WordRecord) -> Unit,
    onAyahPlaybackStarted: () -> Unit = {},
    translationTag: String? = null,
    viewModel: StudyViewModel = hiltViewModel(),
) {
    val ui by viewModel.uiState.collectAsStateWithLifecycle()
    val playback by viewModel.playback.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val inspection = LocalInspectionMode.current
    val selected = ui.word?.takeIf { it.surah == word.surah && it.ayah == word.ayah } ?: word
    var makerOpen by remember { mutableStateOf(false) }
    var imageRange by remember(word.surah, word.ayah) { mutableStateOf<IntRange?>(null) }
    var directShare by remember(word.surah, word.ayah) {
        mutableStateOf<kotlinx.coroutines.CompletableDeferred<android.graphics.Bitmap?>?>(null)
    }
    val directRequest = directShare
    LaunchedEffect(directRequest) {
        if (directRequest != null) {
            val plaque = directRequest.awaitSharePlaque("Direct image share")
            viewModel.shareImage(word.ayah, word.ayah, plaque)
            directShare = null
        }
    }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val requestClose = {
        viewModel.onDismiss()
        onDismiss()
    }

    LaunchedEffect(word.id, word.surah, word.ayah) {
        viewModel.bind(word)
    }

    val body = @Composable { contentModifier: Modifier ->
        WordSheetContent(
            word = selected,
            ayahTools = word.isAyahMarker,
            ui = ui,
            playback = playback,
            fontManager = viewModel.fontManager,
            onDismiss = requestClose,
            onPrevAyah = {
                scope.launch { viewModel.stepWord(-1)?.let(onStepAyah) }
            },
            onNextAyah = {
                scope.launch { viewModel.stepWord(1)?.let(onStepAyah) }
            },
            onSelectWord = { ayahWord ->
                viewModel.selectAyahWord(ayahWord)?.let(onStepAyah)
            },
            onPlayWord = viewModel::playWord,
            onPlayAyah = {
                viewModel.playAyah(target = selected) {
                    onAyahPlaybackStarted()
                    requestClose()
                }
            },
            onReciterMenu = viewModel::setReciterMenuOpen,
            onSelectReciter = viewModel::selectReciter,
            onOpenTafsir = viewModel::openTafsir,
            onToggleBookmark = viewModel::toggleBookmark,
            onShareImage = {
                if (directShare == null) directShare = kotlinx.coroutines.CompletableDeferred()
            },
            onShareRangeImage = { from, to -> imageRange = from..to },
            onShareText = { viewModel.shareText(translationTag) },
            onVideoFrom = viewModel::setVideoFrom,
            onVideoTo = viewModel::setVideoTo,
            onSelectVideoReciter = viewModel::selectVideoReciter,
            onShareVideo = { viewModel.prepareVideoMakerRange(word); makerOpen = true },
            modifier = contentModifier,
        )
    }

    ModernMadinahTheme {
        val colors = MaterialTheme.colorScheme
        val sheetContent: @Composable () -> Unit = {
            Box(Modifier.fillMaxWidth().fillMaxHeight(0.84f)) {
                if (directRequest != null) {
                    val surah by androidx.compose.runtime.produceState<com.quransunah.app.domain.model.SurahInfo?>(null, word.surah) {
                        value = viewModel.shareSurahInfo(word.surah)
                    }
                    surah?.let { ShareThemePlaque(it, viewModel.fontManager) { directRequest.complete(it) } }
                }
                com.quransunah.app.ui.theme.IslamicSceneBackground(Modifier.matchParentSize(), mosque = false)
                Column(Modifier.fillMaxSize()) {
                    // Handle inside the tiled area: one continuous pattern from the top edge down.
                    if (!inspection) {
                        androidx.compose.material3.BottomSheetDefaults.DragHandle(Modifier.align(Alignment.CenterHorizontally))
                    }
                    WordSheetHeader(ayahTools = word.isAyahMarker, onClose = requestClose)
                    body(Modifier.weight(1f))
                }
            }
        }
        if (inspection) {
            sheetContent()
        } else {
            ModalBottomSheet(
                onDismissRequest = requestClose,
                sheetState = sheetState,
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                containerColor = colors.background,
                contentColor = colors.onSurface,
                dragHandle = null,
                content = { sheetContent() },
            )
        }
    }

    imageRange?.let { range ->
        val surah by androidx.compose.runtime.produceState<com.quransunah.app.domain.model.SurahInfo?>(null, word.surah) {
            value = viewModel.shareSurahInfo(word.surah)
        }
        ShareImagePreviewDialog(
            surah = surah,
            fonts = viewModel.fontManager,
            range = range,
            load = viewModel::previewShareImage,
            onDismiss = { imageRange = null },
            onShare = { plaque ->
                imageRange = null
                viewModel.shareImage(range.first, range.last, plaque)
            },
        )
    }

    if (makerOpen && !inspection) VideoMaker(viewModel, ui) { makerOpen = false }

    if (ui.tafsirOpen && !inspection) {
        TafsirSheet(
            surahName = com.quransunah.app.ui.index.SurahNames.displayName(
                ArabicRtl.currentTag(LocalContext.current),
                selected.surah,
                ui.surahName,
            ).ifBlank {
                stringResource(R.string.surah_fallback, EasternArabic.format(selected.surah))
            },
            ayah = selected.ayah,
            loading = ui.tafsirLoading,
            text = ui.tafsirText,
            error = ui.tafsirError,
            bodySizeSp = ui.tafsirSizeSp,
            ayahText = ui.ayahText,
            fontManager = viewModel.fontManager,
            onDismiss = viewModel::closeTafsir,
            onRetry = viewModel::openTafsir,
        )
    }
}

@Composable
fun WordSheetContent(
    word: WordRecord,
    ui: StudyUiState,
    playback: PlaybackSnapshot,
    fontManager: QcfFontManager?,
    onDismiss: () -> Unit,
    onPrevAyah: () -> Unit,
    onNextAyah: () -> Unit,
    onSelectWord: (QuranWord) -> Unit,
    onPlayWord: () -> Unit,
    onPlayAyah: () -> Unit,
    onReciterMenu: (Boolean) -> Unit,
    onSelectReciter: (String) -> Unit,
    onOpenTafsir: () -> Unit,
    onToggleBookmark: () -> Unit,
    onShareImage: () -> Unit,
    onShareRangeImage: (Int, Int) -> Unit,
    onShareText: () -> Unit,
    onVideoFrom: (Int) -> Unit,
    onVideoTo: (Int) -> Unit,
    onSelectVideoReciter: (String) -> Unit,
    onShareVideo: () -> Unit,
    modifier: Modifier = Modifier,
    ayahTools: Boolean = false,
) {
    val paper = LocalPaperColors.current
    val colors = MaterialTheme.colorScheme
    val night = LocalNightMode.current
    val languageTag = ArabicRtl.currentTag(LocalContext.current)
    val reciterLabels = ui.reciters.map { reciter ->
        reciter.id to ReciterNames.display(languageTag, reciter.id, reciter.name)
    }
    val closeColor = colors.error
    val onAccent = colors.onPrimary
    val bodyWords = ui.ayahWords.filter { !it.isAyahMarker }
    val wordIndex = bodyWords.indexOfFirst { it.id == word.id }
    val canPrev = wordIndex > 0 || SurahAyahCounts.previous(word.surah, word.ayah) != null
    val canNext = (wordIndex >= 0 && wordIndex < bodyWords.lastIndex) ||
        SurahAyahCounts.next(word.surah, word.ayah) != null
    val wordPlaying = playback.domain == PlaybackDomain.WORD &&
        playback.wordId == word.id &&
        playback.isPlaying
    val wordActive = playback.domain == PlaybackDomain.WORD && playback.wordId == word.id
    val ayahActive = (playback.domain == PlaybackDomain.AYAH || playback.domain == PlaybackDomain.SURAH) &&
        playback.surah == word.surah &&
        playback.ayah == word.ayah
    val ayahPlaying = ayahActive && playback.isPlaying
    val maxAyah = SurahAyahCounts.ayahCount(word.surah)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 2.dp, bottom = 28.dp),
    ) {
        SheetSection {
        CompositionLocalProvider(LocalLayoutDirection provides uiLayoutDirection()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MetaChip(
                    label = stringResource(R.string.word_meta_surah),
                    // t284: the surah name («سورة الأنعام»), not its number.
                    value = com.quransunah.app.ui.index.SurahNames.localized(languageTag, word.surah)
                        ?: wordSheetSurahName(ui.surahName)
                        ?: EasternArabic.format(word.surah),
                )
                MetaChip(
                    label = stringResource(R.string.word_meta_ayah),
                    value = EasternArabic.format(word.ayah),
                )
                if (!ayahTools) MetaChip(
                    label = stringResource(R.string.word_meta_word),
                    value = EasternArabic.format(word.position),
                    highlight = true,
                )
            }
        }
        }

        if (ui.ayahWords.isNotEmpty()) {
            MushafAyahLine(
                words = ui.ayahWords,
                selectedWordId = if (ayahTools) 0 else word.id,
                pageNumber = ui.pageNumber,
                fontManager = fontManager,
                onSelectWord = onSelectWord,
                modifier = Modifier.padding(top = 2.dp),
            )
        } else {
            UthmanicText(
                text = ui.ayahText.ifBlank { word.uthmanic },
                fontManager = fontManager,
                color = if (night) paper.textStrong else Color.Black,
                fontSize = 24.2.sp, // +10% (4.3.1)
                lineHeight = 44.sp,
                maxLines = 6,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 6.dp),
            )
        }
        }

        CompositionLocalProvider(LocalLayoutDirection provides uiLayoutDirection()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 3.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!ayahTools) SheetSection {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = stringResource(R.string.word_play_word),
                    color = colors.onSurfaceVariant,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(end = 12.dp),
                )
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircleControl(
                            enabled = canNext,
                            onClick = onNextAyah,
                            background = colors.surface,
                            border = colors.primary.copy(alpha = if (night) 0.4f else 0.22f),
                            size = 48.dp,
                            contentDescription = stringResource(R.string.word_next_word),
                        ) {
                            SkipControlIcon(pointingRight = false, tint = colors.primary)
                        }
                        Spacer(Modifier.size(8.dp))
                        CircleControl(
                            enabled = true,
                            onClick = onPlayWord,
                            background = colors.primary,
                            border = Color.Transparent,
                            size = 48.dp,
                        ) {
                            Icon(
                                painter = painterResource(
                                    if (wordPlaying) R.drawable.ic_pause else R.drawable.ic_play_arrow,
                                ),
                                contentDescription = stringResource(
                                    when {
                                        wordPlaying -> R.string.word_pause_word
                                        wordActive -> R.string.word_resume_word
                                        else -> R.string.word_play_word
                                    },
                                ),
                                tint = onAccent,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                        Spacer(Modifier.size(8.dp))
                        CircleControl(
                            enabled = canPrev,
                            onClick = onPrevAyah,
                            background = colors.surface,
                            border = colors.primary.copy(alpha = if (night) 0.4f else 0.22f),
                            size = 48.dp,
                            contentDescription = stringResource(R.string.word_prev_word),
                        ) {
                            SkipControlIcon(pointingRight = true, tint = colors.primary)
                        }
                    }
                }
            }
            }

            SheetSection(title = R.string.madinah_study_group) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SheetChipButton(
                    label = stringResource(R.string.word_tafsir),
                    onClick = onOpenTafsir,
                    emphasized = ui.tafsirOpen,
                    modifier = Modifier.weight(1f),
                )
                SheetChipButton(
                    label = stringResource(if (ui.bookmarked) R.string.word_saved else R.string.word_save_ayah),
                    onClick = onToggleBookmark,
                    emphasized = ui.bookmarked,
                    modifier = Modifier.weight(1f),
                )
            }
            }

            SheetSection(title = R.string.tab_listening) {
                ReciterDropdown(
                    reciters = reciterLabels,
                    selectedId = ui.selectedReciterId,
                    expanded = ui.reciterMenuOpen,
                    onExpanded = onReciterMenu,
                    onSelect = onSelectReciter,
                    label = stringResource(R.string.audio_reciter),
                )
                AccentFillButton(
                    label = stringResource(
                        when {
                            ayahPlaying -> R.string.word_pause_ayah
                            ayahActive -> R.string.word_resume_ayah
                            else -> R.string.word_play_ayah
                        },
                    ),
                    onClick = onPlayAyah,
                    enabled = ui.surahReciters.isNotEmpty(),
                )
            }
            SheetSection(title = R.string.madinah_share_group) {
                var rangeFrom by remember(word.ayah) { mutableIntStateOf(word.ayah) }
                var rangeTo by remember(word.ayah) { mutableIntStateOf(word.ayah) }
                val imageRange = ShareMushafLayout.imageShareRange(rangeFrom, rangeTo, maxAyah)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(R.string.word_share_from_ayah), color = colors.onSurfaceVariant, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        VideoFromAyahDropdown(
                            fromAyah = rangeFrom,
                            maxAyah = maxAyah,
                            onSelect = { start ->
                                rangeFrom = start
                                rangeTo = ShareMushafLayout.imageShareRange(start, rangeTo, maxAyah).last
                            },
                            label = "",
                        )
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(R.string.word_share_to_ayah), color = colors.onSurfaceVariant, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        VideoToAyahDropdown(
                            fromAyah = rangeFrom,
                            toAyah = imageRange.last,
                            maxAyah = maxAyah,
                            onSelect = { rangeTo = ShareMushafLayout.imageShareRange(rangeFrom, it, maxAyah).last },
                            label = "",
                        )
                    }
                }
                Text(
                    stringResource(R.string.word_share_image_max),
                    color = colors.onSurfaceVariant,
                    fontSize = 11.sp,
                )
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SheetChipButton(
                        label = stringResource(
                            if (ui.sharing) R.string.word_preparing else R.string.word_share_image,
                        ),
                        onClick = { if (!ui.sharing) onShareRangeImage(imageRange.first, imageRange.last) },
                        emphasized = false,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                    SheetChipButton(
                        label = stringResource(R.string.word_share_text),
                        onClick = { if (!ui.sharing) onShareText() },
                        emphasized = false,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                    AccentFillButton(
                        label = stringResource(R.string.word_share_video),
                        onClick = onShareVideo,
                        enabled = !ui.sharing,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
            }

            if (ui.sharing) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = colors.primary,
                    trackColor = colors.surfaceVariant,
                )
            }
            ui.shareError?.let { rawError ->
                val error = when (rawError) {
                    SHARE_ERROR_NO_RECITER -> stringResource(R.string.word_choose_reader)
                    SHARE_ERROR_VIDEO_FAILED -> stringResource(R.string.word_share_video_failed)
                    else -> com.quransunah.app.ui.shell.friendlyErrorMessage(LocalContext.current, rawError)
                }
                Text(
                    error,
                    color = closeColor,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        }
    }
}

@Composable
private fun WordSheetHeader(ayahTools: Boolean, onClose: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        com.quransunah.app.ui.theme.LuxIconTile(if (ayahTools) R.drawable.ic_nav_quran else R.drawable.ic_record_voice_over, size = 40.dp, iconSize = 20.dp)
        Spacer(Modifier.size(10.dp))
        Text(
            stringResource(if (ayahTools) R.string.madinah_ayah_tools else R.string.madinah_word_tools),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleLarge,
        )
        com.quransunah.app.ui.theme.LuxRoundIconButton(R.drawable.ic_close, stringResource(R.string.close), onClose, size = 40.dp)
    }
}

@Composable
private fun SheetSection(
    title: Int? = null,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier = Modifier.fillMaxWidth()
            // Opaque card, no second tile layer: the sheet's single pattern frames the cards
            // and the text always sits on a plain surface.
            .luxCard(shape, elevation = 3.dp, opaque = true)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        title?.let {
            com.quransunah.app.ui.theme.LuxSectionLabel(stringResource(it))
        }
        content()
    }
}

private val MetaChipHeight = 22.dp

/** «سُورَةُ الأَنْعَامِ» -> «الأَنْعَامِ»: the chip label already says «سورة». */
private fun wordSheetSurahName(name: String): String? {
    val trimmed = name.trim()
    if (trimmed.isEmpty()) return null
    val first = trimmed.substringBefore(' ')
    val bare = first.filter { it in '\u0621'..'\u064A' }
    return if (bare == "\u0633\u0648\u0631\u0629" && trimmed.contains(' ')) trimmed.substringAfter(' ').trim() else trimmed
}

@Composable
private fun MetaChip(
    label: String,
    value: String,
    highlight: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    // t284: 70% of the former chip height (5dp padding + 14sp line -> one tight 22dp line).
    val tight = androidx.compose.ui.text.TextStyle(
        lineHeight = 15.sp,
        lineHeightStyle = androidx.compose.ui.text.style.LineHeightStyle(
            alignment = androidx.compose.ui.text.style.LineHeightStyle.Alignment.Center,
            trim = androidx.compose.ui.text.style.LineHeightStyle.Trim.Both,
        ),
        platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false),
    )
    Row(
        modifier = Modifier
            .heightIn(min = MetaChipHeight)
            .clip(RoundedCornerShape(50))
            .background(if (highlight) colors.primary.copy(alpha = 0.12f) else colors.secondaryContainer.copy(alpha = 0.65f))
            .padding(horizontal = 11.dp, vertical = 1.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(label, color = colors.onSurfaceVariant, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, style = tight, maxLines = 1)
        Text(
            text = value,
            color = if (highlight) colors.primary else colors.onSurface,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            style = tight,
            maxLines = 1,
        )
    }
}

@Composable
private fun SkipControlIcon(
    pointingRight: Boolean,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    // Narrower than tall so the skip glyph sits lighter inside the 36dp circle.
    Canvas(modifier = modifier.size(width = 13.dp, height = 18.dp)) {
        val barWidth = size.width * 0.18f
        val barHeight = size.height * 0.72f
        val barTop = (size.height - barHeight) / 2f
        val triangle = Path()
        if (pointingRight) {
            val barLeft = size.width - barWidth
            drawRect(
                color = tint,
                topLeft = Offset(barLeft, barTop),
                size = Size(barWidth, barHeight),
            )
            triangle.moveTo(0f, barTop)
            triangle.lineTo(0f, barTop + barHeight)
            triangle.lineTo(barLeft - size.width * 0.05f, size.height / 2f)
            triangle.close()
        } else {
            drawRect(
                color = tint,
                topLeft = Offset(0f, barTop),
                size = Size(barWidth, barHeight),
            )
            triangle.moveTo(size.width, barTop)
            triangle.lineTo(size.width, barTop + barHeight)
            triangle.lineTo(barWidth + size.width * 0.05f, size.height / 2f)
            triangle.close()
        }
        drawPath(triangle, SolidColor(tint))
    }
}

@Composable
private fun CircleControl(
    enabled: Boolean,
    onClick: () -> Unit,
    background: Color,
    size: Dp,
    contentDescription: String? = null,
    border: Color = Color.Transparent,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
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
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .then(
                if (contentDescription != null) {
                    Modifier.semantics { this.contentDescription = contentDescription }
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun SheetChipButton(
    label: String,
    onClick: () -> Unit,
    emphasized: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(16.dp)
    val border = if (emphasized) colors.primary else Color.Transparent
    val fill = if (emphasized) colors.primary.copy(alpha = 0.16f) else colors.secondaryContainer.copy(alpha = 0.75f)
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .defaultMinSize(minHeight = 48.dp)
            .clip(shape)
            .border(1.dp, border, shape)
            .background(fill)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = colors.onSecondaryContainer,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = TextStyle(
                textAlign = TextAlign.Center,
                lineHeightStyle = LineHeightStyle(
                    alignment = LineHeightStyle.Alignment.Center,
                    trim = LineHeightStyle.Trim.Both,
                ),
                platformStyle = PlatformTextStyle(includeFontPadding = false),
            ),
        )
    }
}

private val SelectorFieldHeight = 48.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CompactSelectorField(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    trailingIcon: @Composable (() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val layoutDirection = LocalLayoutDirection.current
    val fieldDirection = if (layoutDirection == LayoutDirection.Ltr) TextDirection.Ltr else TextDirection.Rtl
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = colors.onSurface,
        unfocusedTextColor = colors.onSurface,
        focusedBorderColor = colors.primary,
        unfocusedBorderColor = colors.outlineVariant,
    )
    BasicTextField(
        value = value,
        onValueChange = {},
        readOnly = true,
        singleLine = true,
        textStyle = LocalTextStyle.current.copy(
            color = colors.onSurface,
            textAlign = TextAlign.Start,
            textDirection = fieldDirection,
        ),
        interactionSource = interaction,
        modifier = modifier
            .height(SelectorFieldHeight)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        decorationBox = { inner ->
            OutlinedTextFieldDefaults.DecorationBox(
                value = value,
                visualTransformation = VisualTransformation.None,
                innerTextField = inner,
                label = {
                    Text(
                        label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Start,
                        style = LocalTextStyle.current.copy(textDirection = fieldDirection),
                    )
                },
                trailingIcon = trailingIcon,
                singleLine = true,
                enabled = true,
                isError = false,
                interactionSource = interaction,
                colors = fieldColors,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
            )
        },
    )
}

@Composable
private fun AccentFillButton(
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .heightIn(min = 50.dp)
            .defaultMinSize(minHeight = 50.dp)
            .clip(shape)
            .background(
                if (enabled) Brush.horizontalGradient(listOf(colors.primary, androidx.compose.ui.graphics.lerp(colors.primary, colors.secondary, 0.35f)))
                else androidx.compose.ui.graphics.SolidColor(colors.primary.copy(alpha = 0.45f)),
            )
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = colors.onPrimary,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            textAlign = TextAlign.Center,
            style = TextStyle(
                textAlign = TextAlign.Center,
                lineHeightStyle = LineHeightStyle(
                    alignment = LineHeightStyle.Alignment.Center,
                    trim = LineHeightStyle.Trim.Both,
                ),
                platformStyle = PlatformTextStyle(includeFontPadding = false),
            ),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReciterDropdown(
    reciters: List<Pair<String, String>>,
    selectedId: String,
    expanded: Boolean,
    onExpanded: (Boolean) -> Unit,
    onSelect: (String) -> Unit,
    label: String = "",
) {
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    var fieldWidth by remember { mutableIntStateOf(0) }
    var localExpanded by remember(expanded, selectedId) { mutableStateOf(expanded) }
    val selected = reciters.firstOrNull { it.first == selectedId }?.second
        ?: reciters.firstOrNull()?.second.orEmpty()
    val textWidth = (fieldWidth - with(density) { 72.dp.toPx() }).toInt().coerceAtLeast(0)
    val shown = remember(selected, textWidth) {
        ellipsizeReciterName(measurer, selected, textWidth)
    }
    val resolvedLabel = label.ifBlank { stringResource(R.string.word_choose_reader) }
    ExposedDropdownMenuBox(
        expanded = localExpanded,
        onExpandedChange = {
            localExpanded = it
            onExpanded(it)
        },
        modifier = Modifier.fillMaxWidth(),
    ) {
        CompactSelectorField(
            value = shown,
            label = resolvedLabel,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = localExpanded) },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
                .onGloballyPositioned { fieldWidth = it.size.width },
        )
        ExposedDropdownMenu(expanded = localExpanded, onDismissRequest = {
            localExpanded = false
            onExpanded(false)
        }) {
            reciters.forEach { reciter ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = reciter.second,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Start,
                        )
                    },
                    onClick = {
                        onSelect(reciter.first)
                        localExpanded = false
                        onExpanded(false)
                    },
                )
            }
        }
    }
}

@Composable
private fun VideoFromAyahDropdown(
    fromAyah: Int,
    maxAyah: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    label: String = stringResource(R.string.audio_range_from),
) {
    // Start may go back up to (range max - 1) ayahs before the long-pressed ayah, so the
    // selected range can still contain it; the "to" list then follows the chosen start.
    val options = remember(maxAyah, fromAyah) {

        // every ayah of the surah; the "to" list then offers from..from+9

        ((1..maxAyah.coerceAtLeast(1)).toList() + fromAyah).distinct().sorted()

    }
    AyahNumberDropdown(
        value = fromAyah,
        label = label,
        options = options,
        onSelect = onSelect,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AyahNumberDropdown(
    value: Int,
    label: String,
    options: List<Int>,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val menuScroll = rememberScrollState()
    val itemPx = with(LocalDensity.current) { 48.dp.toPx() }
    LaunchedEffect(expanded) {
        // open the list positioned on the current ayah (a couple of rows above it stay visible)
        if (expanded) {
            val index = options.indexOf(value).coerceAtLeast(0)
            menuScroll.scrollTo(((index - 2).coerceAtLeast(0) * itemPx).toInt())
        }
    }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier,
    ) {
        CompactSelectorField(
            value = EasternArabic.format(value),
            label = label,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth(),
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            scrollState = menuScroll,
        ) {
            options.forEach { ayah ->
                val selected = ayah == value
                DropdownMenuItem(
                    text = {
                        Text(
                            EasternArabic.format(ayah),
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        )
                    },
                    modifier = if (selected) {
                        Modifier.background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                    } else {
                        Modifier
                    },
                    onClick = {
                        onSelect(ayah)
                        expanded = false
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VideoToAyahDropdown(
    fromAyah: Int,
    toAyah: Int,
    maxAyah: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    label: String = stringResource(R.string.audio_range_to),
) {
    val options = remember(fromAyah, maxAyah) {
        val start = fromAyah.coerceIn(1, maxAyah.coerceAtLeast(1))
        val firstNext = (start + 1).coerceAtMost(maxAyah.coerceAtLeast(1))
        val end = (start + ShareMushafLayout.IMAGE_SHARE_MAX_AYAT - 1)
            .coerceAtMost(maxAyah.coerceAtLeast(1))
        val following = if (firstNext <= end && firstNext != start) {
            (firstNext..end).toList()
        } else {
            emptyList()
        }
        (listOf(start) + following).distinct()
    }
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier,
    ) {
        CompactSelectorField(
            value = EasternArabic.format(toAyah),
            label = label,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth(),
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            options.forEach { ayah ->
                DropdownMenuItem(
                    text = { Text(EasternArabic.format(ayah)) },
                    onClick = {
                        onSelect(ayah)
                        expanded = false
                    },
                )
            }
        }
    }
}

@ArabicPreviews
@Composable
private fun WordSheetPreview() {
    PreviewTheme {
        ModernMadinahTheme {
            WordSheetContent(
                word = PreviewFixtures.word,
                ui = PreviewFixtures.studyUi,
                playback = PreviewFixtures.playback,
                fontManager = null,
                onDismiss = {},
                onPrevAyah = {},
                onNextAyah = {},
                onSelectWord = {},
                onPlayWord = {},
                onPlayAyah = {},
                onReciterMenu = {},
                onSelectReciter = {},
                onOpenTafsir = {},
                onToggleBookmark = {},
                onShareImage = {},
                onShareRangeImage = { _, _ -> },
                onShareText = {},
                onVideoFrom = {},
                onVideoTo = {},
                onSelectVideoReciter = {},
                onShareVideo = {},
            )
        }
    }
}
