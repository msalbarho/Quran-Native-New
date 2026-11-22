package com.quransunah.app.ui.index

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.VisualTransformation
import com.quransunah.app.ui.shell.GoldCornerFrame
import com.quransunah.app.ui.shell.GoldCornerFrameShape
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.graphics.Typeface
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.quransunah.app.R
import com.quransunah.app.core.uiLayoutDirection
import com.quransunah.app.core.ArabicOrdinals
import com.quransunah.app.core.EasternArabic
import com.quransunah.app.core.LanguageRegistry
import com.quransunah.app.domain.model.AyahSearchHit
import com.quransunah.app.domain.model.DivisionInfo
import com.quransunah.app.domain.model.IndexJump
import com.quransunah.app.domain.model.SajdaMarker
import com.quransunah.app.domain.model.SurahInfo
import com.quransunah.app.fonts.QcfFontManager
import com.quransunah.app.ui.mushaf.QcfGlyphText
import com.quransunah.app.ui.preview.ArabicPreviews
import com.quransunah.app.ui.preview.PreviewFixtures
import com.quransunah.app.ui.preview.PreviewTheme
import com.quransunah.app.ui.shell.ChromeTokens
import com.quransunah.app.ui.shell.TiledOrnamentBackground
import com.quransunah.app.ui.theme.LocalAppFontFamily
import com.quransunah.app.ui.theme.LocalNightMode
import com.quransunah.app.ui.theme.LocalPaperColors
import com.quransunah.app.ui.theme.LocalMadinahPicker
import com.quransunah.app.ui.theme.StarBadge
import androidx.compose.material3.Icon
import androidx.compose.ui.res.painterResource
import com.quransunah.app.ui.theme.luxCardColor
import com.quransunah.app.ui.theme.luxHairline
import androidx.compose.material3.MaterialTheme
import com.quransunah.app.ui.theme.PaperColors
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.yield

private val CardShape = GoldCornerFrameShape(14.dp)
private val ChipShape = GoldCornerFrameShape(12.dp)
private val SurahListRtlTags = setOf("ar", "ur", "fa", "fa-af", "ps")

@Composable
fun QuranIndexPicker(
    initialTab: QuranIndexTab,
    pageNumber: Int,
    currentJuz: Int,
    currentHizb: Int,
    currentSurah: Int,
    fontManager: QcfFontManager?,
    onClose: () -> Unit,
    onSelectPage: (IndexJump) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: QuranIndexViewModel,
) {
    val ui by viewModel.uiState.collectAsStateWithLifecycle()
    var openEpoch by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        openEpoch += 1
        viewModel.resetForOpen(initialTab)
    }
    LaunchedEffect(initialTab, pageNumber, currentJuz, currentHizb, currentSurah) {
        viewModel.prepare(initialTab, pageNumber, currentJuz, currentHizb, currentSurah)
    }
    QuranIndexPickerContent(
        ui = ui,
        openEpoch = openEpoch,
        fontManager = fontManager,
        onTab = viewModel::setTab,
        onQuery = viewModel::setQuery,
        onClose = onClose,
        onSelectPage = onSelectPage,
        onSubmitQuery = {
            viewModel.resolveJump()?.let(onSelectPage)
        },
        onLoadMoreVerses = viewModel::loadMoreVerses,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranIndexPickerContent(
    ui: QuranIndexUiState,
    fontManager: QcfFontManager?,
    onTab: (QuranIndexTab) -> Unit,
    onQuery: (String) -> Unit,
    onClose: () -> Unit,
    onSelectPage: (IndexJump) -> Unit,
    onSubmitQuery: () -> Unit,
    onLoadMoreVerses: () -> Unit = {},
    modifier: Modifier = Modifier,
    openEpoch: Int = 0,
) {
    val paper = LocalPaperColors.current
    val title = stringResource(
        when (ui.tab) {
            QuranIndexTab.Surah -> R.string.index_tab_surah
            QuranIndexTab.Juz -> R.string.index_tab_juz
            QuranIndexTab.Hizb -> R.string.index_tab_hizb
            QuranIndexTab.Sajdah -> R.string.index_tab_sajdah
        },
    )
    val inspection = LocalInspectionMode.current
    var query by remember { mutableStateOf("") }
    LaunchedEffect(ui.tab) {
        query = ""
        onQuery("")
    }
    var titleTypeface by remember { mutableStateOf(fontManager?.peekSurahTitleTypeface()) }
    var juzNameTypeface by remember { mutableStateOf(fontManager?.peekJuzNameTypeface()) }
    LaunchedEffect(fontManager, inspection) {
        if (fontManager != null && !inspection) {
            titleTypeface = fontManager.loadSurahTitleTypeface() ?: fontManager.loadUthmanicTypeface()
            juzNameTypeface = fontManager.loadJuzNameTypeface()
        }
    }

    val night = LocalNightMode.current
    val fieldFill = if (night) paper.tone400.copy(alpha = 0.72f) else lerp(paper.surface, paper.chromeFill, 0.28f)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .fillMaxHeight(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides uiLayoutDirection()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    color = paper.textStrong,
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Start,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(R.string.close),
                    color = paper.textStrong,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(RoundedCornerShape(50))
                        .background(paper.tone400.copy(alpha = 0.7f))
                        .clickable(role = Role.Button, onClick = onClose)
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                )
            }
            }
            val searchInteraction = remember { MutableInteractionSource() }
            val madinahField = LocalMadinahPicker.current
            val searchColors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = paper.textStrong,
                unfocusedTextColor = paper.textPrimary,
                focusedBorderColor = paper.accent.copy(alpha = 0.7f),
                unfocusedBorderColor = paper.accent.copy(alpha = if (night) 0.34f else 0.2f),
                cursorColor = paper.accent,
                focusedContainerColor = if (madinahField) luxCardColor() else fieldFill,
                unfocusedContainerColor = if (madinahField) luxCardColor() else fieldFill,
            )
            val searchShape = if (madinahField) RoundedCornerShape(50) else RoundedCornerShape(16.dp)
            // t284: 70% of the former 56dp Material field height.
            BasicTextField(
                value = query,
                onValueChange = { next ->
                    query = next
                    onQuery(next)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
                    .height(IndexSearchFieldHeight),
                singleLine = true,
                interactionSource = searchInteraction,
                cursorBrush = SolidColor(paper.accent),
                textStyle = TextStyle(
                    color = paper.textStrong,
                    fontSize = 15.sp,
                    textAlign = TextAlign.Start,
                    textDirection = TextDirection.Rtl,
                ),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Go,
                ),
                keyboardActions = KeyboardActions(onGo = { onSubmitQuery() }),
                decorationBox = { inner ->
                    OutlinedTextFieldDefaults.DecorationBox(
                        value = query,
                        innerTextField = inner,
                        enabled = true,
                        singleLine = true,
                        visualTransformation = VisualTransformation.None,
                        interactionSource = searchInteraction,
                        colors = searchColors,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                        leadingIcon = if (madinahField) ({
                            Icon(painterResource(R.drawable.ic_search), null, Modifier.size(18.dp), tint = paper.accent)
                        }) else null,
                        container = {
                            OutlinedTextFieldDefaults.Container(
                                enabled = true,
                                isError = false,
                                interactionSource = searchInteraction,
                                colors = searchColors,
                                shape = searchShape,
                            )
                        },
                placeholder = {
                    Text(
                        text = stringResource(R.string.index_search_all),
                        color = paper.textMuted,
                        fontSize = 14.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                    )
                },
            )
            CompositionLocalProvider(LocalLayoutDirection provides uiLayoutDirection()) {
                IndexTabRow(
                    selected = ui.tab,
                    onTab = onTab,
                    modifier = Modifier.padding(top = 10.dp),
                )
            }
        }

        Box(
            modifier = Modifier.weight(1f).fillMaxWidth().clipToBounds(),
        ) {
            val languageTag = surahListLanguageTag()
            val visibleSurahs = remember(ui.surahs, query, languageTag) {
                if (query.isBlank()) ui.surahs
                else ui.surahs.filter { surah ->
                    matchesSurahQuery(
                        surah,
                        query,
                        SurahNames.localized(languageTag, surah.number),
                    )
                }
            }
            val searchBlank = query.isBlank()
            val surahTarget = remember(visibleSurahs, ui.currentSurah) {
                visibleSurahs.indexOfFirst { it.number == ui.currentSurah }
            }
            val juzTarget = remember(ui.visibleJuzSections, ui.currentJuz) {
                ui.visibleJuzSections.indexOfFirst { it.juz.number == ui.currentJuz }
            }
            val hizbTarget = remember(ui.visibleHizbSections, ui.currentHizb) {
                ui.visibleHizbSections.indexOfFirst { it.hizb.number == ui.currentHizb }
            }
            val sajdaTarget = remember(ui.visibleSajdas, ui.currentPage) {
                sajdaIndexForPage(ui.visibleSajdas, ui.currentPage)
            }
            // Recreate list state on each open / tab / target so the current
            // entry is the first visible row (React aligns active surah to top).
            val surahListState = rememberIndexAnchorState(
                openEpoch = openEpoch,
                tab = ui.tab,
                expectedTab = QuranIndexTab.Surah,
                targetIndex = surahTarget,
                itemCount = visibleSurahs.size,
                searchBlank = searchBlank,
                loaded = ui.loaded,
                inspection = inspection,
            )
            val juzListState = rememberIndexAnchorState(
                openEpoch = openEpoch,
                tab = ui.tab,
                expectedTab = QuranIndexTab.Juz,
                targetIndex = juzTarget,
                itemCount = ui.visibleJuzSections.size,
                searchBlank = searchBlank,
                loaded = ui.loaded,
                inspection = inspection,
            )
            val hizbListState = rememberIndexAnchorState(
                openEpoch = openEpoch,
                tab = ui.tab,
                expectedTab = QuranIndexTab.Hizb,
                targetIndex = hizbTarget,
                itemCount = ui.visibleHizbSections.size,
                searchBlank = searchBlank,
                loaded = ui.loaded,
                inspection = inspection,
            )
            val sajdaListState = rememberIndexAnchorState(
                openEpoch = openEpoch,
                tab = ui.tab,
                expectedTab = QuranIndexTab.Sajdah,
                targetIndex = sajdaTarget,
                itemCount = ui.visibleSajdas.size,
                searchBlank = searchBlank,
                loaded = ui.loaded,
                inspection = inspection,
            )
            LaunchedEffect(
                openEpoch,
                ui.tab,
                ui.loaded,
                searchBlank,
                inspection,
                surahTarget,
                juzTarget,
                hizbTarget,
                sajdaTarget,
                visibleSurahs.size,
                ui.visibleJuzSections.size,
                ui.visibleHizbSections.size,
                ui.visibleSajdas.size,
            ) {
                if (inspection || !ui.loaded || !searchBlank) return@LaunchedEffect
                when (ui.tab) {
                    QuranIndexTab.Surah ->
                        surahListState.scrollToIndexWhenReady(surahTarget)
                    QuranIndexTab.Juz ->
                        juzListState.scrollToIndexWhenReady(juzTarget)
                    QuranIndexTab.Hizb ->
                        hizbListState.scrollToIndexWhenReady(hizbTarget)
                    QuranIndexTab.Sajdah ->
                        sajdaListState.scrollToIndexWhenReady(sajdaTarget)
                }
            }
            if (!searchBlank) {
                UnifiedIndexResults(
                    surahs = visibleSurahs,
                    verses = ui.verseHits,
                    verseLoading = ui.verseLoading,
                    verseHasMore = ui.verseHasMore,
                    languageTag = languageTag,
                    currentSurah = ui.currentSurah,
                    fontManager = fontManager,
                    titleTypeface = titleTypeface,
                    onSelect = onSelectPage,
                    onLoadMore = onLoadMoreVerses,
                )
            } else when (ui.tab) {
                QuranIndexTab.Surah -> SurahIndexList(
                    surahs = visibleSurahs,
                    languageTag = languageTag,
                    currentSurah = ui.currentSurah,
                    fontManager = fontManager,
                    titleTypeface = titleTypeface,
                    listState = surahListState,
                    onSelect = onSelectPage,
                )
                QuranIndexTab.Juz -> JuzIndexList(
                    sections = ui.visibleJuzSections,
                    currentJuz = ui.currentJuz,
                    currentHizb = ui.currentHizb,
                    languageTag = languageTag,
                    surahName = { ui.surahName(it) },
                    fontManager = fontManager,
                    juzNameTypeface = juzNameTypeface,
                    listState = juzListState,
                    onSelect = onSelectPage,
                )
                QuranIndexTab.Hizb -> HizbIndexList(
                    sections = ui.visibleHizbSections,
                    currentHizb = ui.currentHizb,
                    currentPage = ui.currentPage,
                    languageTag = languageTag,
                    surahName = { ui.surahName(it) },
                    listState = hizbListState,
                    onSelect = onSelectPage,
                )
                QuranIndexTab.Sajdah -> SajdaIndexList(
                    sajdas = ui.visibleSajdas,
                    currentPage = ui.currentPage,
                    languageTag = languageTag,
                    surahName = { ui.surahName(it) },
                    fontManager = fontManager,
                    titleTypeface = titleTypeface,
                    listState = sajdaListState,
                    onSelect = onSelectPage,
                )
            }
        }
    }
}

// t284: search field and tab row are 70% of their former heights (56dp -> 39dp).
private val IndexSearchFieldHeight = 40.dp
private val IndexTabChipHeight = 33.dp

@Composable
private fun IndexTabRow(
    selected: QuranIndexTab,
    onTab: (QuranIndexTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val paper = LocalPaperColors.current
    val modern = LocalMadinahPicker.current
    val colors = MaterialTheme.colorScheme
    val night = LocalNightMode.current
    val track = if (modern) colors.surfaceVariant else if (night) paper.tone400.copy(alpha = 0.7f) else lerp(paper.surface, paper.chromeFill, 0.35f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(if (modern) RoundedCornerShape(50) else RoundedCornerShape(16.dp))
            .background(if (modern) colors.primary.copy(alpha = if (night) 0.14f else 0.07f) else track),
    ) {
        if (!modern) TiledOrnamentBackground(Modifier.matchParentSize())
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            QuranIndexTab.entries.forEach { tab ->
                val active = tab == selected
                val label = stringResource(
                    when (tab) {
                        QuranIndexTab.Surah -> R.string.index_tab_surah_short
                        QuranIndexTab.Juz -> R.string.index_tab_juz_short
                        QuranIndexTab.Hizb -> R.string.index_tab_hizb_short
                        QuranIndexTab.Sajdah -> R.string.index_tab_sajdah_short
                    },
                )
                Box(
                    modifier = Modifier.weight(1f)
                        .clip(if (modern) RoundedCornerShape(50) else ChipShape)
                        .background(if (active && modern) colors.primary else if (active) paper.accent else Color.Transparent)
                        .height(IndexTabChipHeight)
                        .selectable(selected = active, role = Role.Tab) { onTab(tab) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(text = label,
                        color = if (active && modern) colors.onPrimary else if (active) paper.pageBackground else paper.textStrong,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                        fontSize = 13.sp, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 4.dp))
                }
            }
        }
    }
}

@Composable
private fun UnifiedIndexResults(
    surahs: List<SurahInfo>,
    verses: List<AyahSearchHit>,
    verseLoading: Boolean,
    verseHasMore: Boolean,
    languageTag: String,
    currentSurah: Int,
    fontManager: QcfFontManager?,
    titleTypeface: Typeface?,
    onSelect: (IndexJump) -> Unit,
    onLoadMore: () -> Unit,
) {
    val paper = LocalPaperColors.current
    val direction = if (languageTag in SurahListRtlTags) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides direction) {
        if (surahs.isEmpty() && verses.isEmpty() && !verseLoading) {
            IndexEmpty()
            return@CompositionLocalProvider
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            if (surahs.isNotEmpty()) {
                item(key = "surah-heading", contentType = "heading") {
                    IndexSectionHeading(stringResource(R.string.index_matching_surahs))
                }
                items(surahs, key = { "surah-${it.number}" }, contentType = { "surah" }) { surah ->
                    val jump = remember(surah.number, surah.startPage) { surah.toIndexJump() }
                    SurahIndexCard(
                        surah = surah,
                        languageTag = languageTag,
                        active = surah.number == currentSurah,
                        fontManager = fontManager,
                        titleTypeface = titleTypeface,
                        onClick = { onSelect(jump) },
                    )
                }
            }
            if (verses.isNotEmpty()) {
                item(key = "verse-heading", contentType = "heading") {
                    IndexSectionHeading(stringResource(R.string.index_matching_verses))
                }
                items(verses, key = { "verse-${it.surah}:${it.ayah}" }, contentType = { "verse" }) { hit ->
                    VerseHitCard(hit = hit, onClick = {
                        onSelect(
                            IndexJump(
                                pageNumber = hit.pageNumber,
                                surah = hit.surah,
                                ayah = hit.ayah,
                            ),
                        )
                    })
                }
            }
            if (verseLoading || verseHasMore) {
                item(key = "verse-more", contentType = "more") {
                    if (verseHasMore && !verseLoading) {
                        LaunchedEffect(verses.size) { onLoadMore() }
                    }
                    if (verseLoading) {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            color = paper.accent,
                            trackColor = paper.accent.copy(alpha = 0.18f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun IndexSectionHeading(text: String) {
    val paper = LocalPaperColors.current
    Text(
        text = text,
        color = paper.textMuted,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        modifier = Modifier.padding(start = 4.dp, top = 2.dp, bottom = 2.dp),
    )
}

@Composable
private fun VerseHitCard(
    hit: AyahSearchHit,
    onClick: () -> Unit,
) {
    val paper = LocalPaperColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .goldCard(paper, active = false)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = hit.surahName.ifBlank { EasternArabic.format(hit.surah) },
                color = paper.textStrong,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(R.string.index_sajdah_ayah, EasternArabic.format(hit.ayah)),
                color = paper.accent,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                maxLines = 1,
            )
        }
        Text(
            text = hit.snippet.ifBlank { hit.text },
            color = paper.textPrimary,
            fontSize = 16.sp,
            lineHeight = 26.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = TextStyle(textDirection = TextDirection.Rtl),
        )
    }
}

@Composable
private fun SurahIndexList(
    surahs: List<SurahInfo>,
    languageTag: String,
    currentSurah: Int,
    fontManager: QcfFontManager?,
    titleTypeface: Typeface?,
    onSelect: (IndexJump) -> Unit,
    listState: LazyListState,
) {
    val direction = if (languageTag in SurahListRtlTags) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides direction) {
        if (surahs.isEmpty()) {
            IndexEmpty()
            return@CompositionLocalProvider
        }
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            items(surahs, key = { it.number }, contentType = { "surah" }) { surah ->
                val jump = remember(surah.number, surah.startPage) { surah.toIndexJump() }
                SurahIndexCard(
                    surah = surah,
                    languageTag = languageTag,
                    active = surah.number == currentSurah,
                    fontManager = fontManager,
                    titleTypeface = titleTypeface,
                    onClick = { onSelect(jump) },
                )
            }
        }
    }
}

@Composable
private fun surahListLanguageTag(): String {
    val context = LocalContext.current
    return LanguageRegistry.matchTag(context.resources.configuration.locales[0])
        ?: LanguageRegistry.defaultTag()
}

@Composable
private fun SurahIndexCard(
    surah: SurahInfo,
    languageTag: String,
    active: Boolean,
    fontManager: QcfFontManager?,
    titleTypeface: Typeface?,
    onClick: () -> Unit,
) {
    val paper = LocalPaperColors.current
    val place = revelationPlace(surah.revelationType)
    val fallbackName = surah.nameArabic.removePrefix("سُورَةُ ").removePrefix("سورة ")
    val localizedName = SurahNames.displayName(languageTag, surah.number, fallbackName)
        .takeIf { it != fallbackName }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 66.dp)
            .clip(if (LocalMadinahPicker.current) RoundedCornerShape(18.dp) else CardShape)
            .goldCard(paper, active)
            .clickable(onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = EasternArabic.format(surah.number) + " · " + (localizedName ?: fallbackName)
                role = Role.Button
                onClick { onClick(); true }
            },
    ) {
        RevelationPlaceArt(
            place = place,
            modifier = Modifier.matchParentSize(),
            height = 35.2.dp,
            alignToEnd = true,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 40.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (LocalMadinahPicker.current) {
                StarBadge(EasternArabic.format(surah.number), size = 40.dp, selected = active)
                Spacer(Modifier.width(10.dp))
            } else {
                Text(
                    text = EasternArabic.format(surah.number),
                    color = paper.accent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                )
                Text(
                    text = " – ",
                    color = paper.accent.copy(alpha = 0.55f),
                    fontSize = 15.sp,
                )
            }
            if (localizedName == null) {
                QcfGlyphText(
                    ligature = fontManager?.surahNameLigature(surah.number).orEmpty(),
                    fallback = fallbackName,
                    fontManager = fontManager,
                    titleTypeface = titleTypeface,
                    color = paper.textStrong,
                    ligatureSize = 26.sp,
                    fallbackSize = 16.sp,
                    modifier = Modifier.widthIn(min = 88.dp, max = 130.dp),
                )
            } else {
                Text(
                    text = localizedName,
                    color = paper.textStrong,
                    fontSize = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(min = 88.dp, max = 130.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.index_ayahs_count, EasternArabic.format(surah.numberOfAyahs)),
                color = paper.textMuted,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun JuzIndexList(
    sections: List<JuzIndexSection>,
    currentJuz: Int,
    currentHizb: Int,
    languageTag: String,
    surahName: (Int) -> String,
    fontManager: QcfFontManager?,
    juzNameTypeface: Typeface?,
    onSelect: (IndexJump) -> Unit,
    listState: LazyListState,
) {
    if (sections.isEmpty()) {
        IndexEmpty()
        return
    }
    val direction = if (languageTag in SurahListRtlTags) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides direction) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp),
        ) {
            items(sections, key = { it.juz.id }, contentType = { "juz" }) { section ->
                JuzSectionCard(
                    section = section,
                    active = section.juz.number == currentJuz,
                    currentHizb = currentHizb,
                    languageTag = languageTag,
                    surahName = surahName,
                    fontManager = fontManager,
                    juzNameTypeface = juzNameTypeface,
                    onSelect = onSelect,
                )
            }
        }
    }
}

@Composable
private fun JuzSectionCard(
    section: JuzIndexSection,
    active: Boolean,
    currentHizb: Int,
    languageTag: String,
    surahName: (Int) -> String,
    fontManager: QcfFontManager?,
    juzNameTypeface: Typeface?,
    onSelect: (IndexJump) -> Unit,
) {
    val paper = LocalPaperColors.current
    val juz = section.juz
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .goldCard(paper, active),
    ) {
        JuzHeadCard(
            juz = juz,
            active = active,
            surahName = juzSurahName(languageTag, juz.surah, surahName),
            fontManager = fontManager,
            juzNameTypeface = juzNameTypeface,
            framed = false,
            onClick = { onSelect(juz.toIndexJump()) },
        )
        section.hizbs.forEach { hizb ->
            DivisionRow(
                number = hizb.number,
                title = stringResource(R.string.index_hizb_label, EasternArabic.format(hizb.number)),
                meta = divisionMeta(hizb, juzSurahName(languageTag, hizb.surah, surahName)),
                active = hizb.number == currentHizb,
                onClick = { onSelect(hizb.toIndexJump()) },
            )
        }
    }
}

private fun juzSurahName(languageTag: String, surahNumber: Int, arabicName: (Int) -> String): String {
    val arabic = arabicName(surahNumber)
        .removePrefix("سُورَةُ ")
        .removePrefix("سورة ")
    return SurahNames.displayName(languageTag, surahNumber, arabic)
        .ifBlank { EasternArabic.format(surahNumber) }
}

@Composable
private fun JuzHeadCard(
    juz: DivisionInfo,
    active: Boolean,
    surahName: String,
    fontManager: QcfFontManager?,
    juzNameTypeface: Typeface?,
    onClick: () -> Unit,
    framed: Boolean = true,
) {
    val paper = LocalPaperColors.current
    val opening = ArabicOrdinals.juzOpeningName(juz.number)
    val fallback = stringResource(R.string.index_juz_opening_fallback, opening)
    val boxModifier = if (framed) {
        Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .goldCard(paper, active)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp)
    } else {
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp)
    }
    Column(modifier = if (framed) Modifier else Modifier.fillMaxWidth()) {
    Box(modifier = boxModifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NumberBadge(number = juz.number, active = active)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                QcfGlyphText(
                    ligature = fontManager?.juzOpeningLigature(juz.number).orEmpty(),
                    fallback = fallback,
                    fontManager = fontManager,
                    titleTypeface = juzNameTypeface,
                    color = paper.textStrong,
                    ligatureSize = 19.5.sp,
                    fallbackSize = 17.sp,
                    preferLigature = true,
                )
                Text(
                    text = stringResource(
                        R.string.index_juz_start_meta,
                        EasternArabic.format(juz.ayah),
                        surahName,
                    ),
                    color = paper.textMuted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            PageChip(pageNumber = juz.pageNumber, labeled = true)
        }
    }
        if (!framed) {
            HorizontalDivider(color = paper.darkAccent.copy(alpha = 0.22f))
        }
    }
}

@Composable
private fun HizbIndexList(
    sections: List<HizbIndexSection>,
    currentHizb: Int,
    currentPage: Int,
    languageTag: String,
    surahName: (Int) -> String,
    onSelect: (IndexJump) -> Unit,
    listState: LazyListState,
) {
    if (sections.isEmpty()) {
        IndexEmpty()
        return
    }
    val direction = if (languageTag in SurahListRtlTags) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides direction) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(sections, key = { it.hizb.id }, contentType = { "hizb" }) { section ->
                HizbSectionCard(
                    section = section,
                    activeHizb = section.hizb.number == currentHizb,
                    currentPage = currentPage,
                    languageTag = languageTag,
                    surahName = surahName,
                    onSelect = onSelect,
                )
            }
        }
    }
}

@Composable
private fun SajdaIndexList(
    sajdas: List<SajdaMarker>,
    currentPage: Int,
    languageTag: String,
    surahName: (Int) -> String,
    fontManager: QcfFontManager?,
    titleTypeface: Typeface?,
    onSelect: (IndexJump) -> Unit,
    listState: LazyListState,
) {
    if (sajdas.isEmpty()) {
        IndexEmpty()
        return
    }
    val activeSajdaNumber = remember(sajdas, currentPage) {
        sajdas.getOrNull(sajdaIndexForPage(sajdas, currentPage))?.number
    }
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        items(sajdas, key = { it.number }, contentType = { "sajda" }) { marker ->
            val jump = remember(marker.number, marker.pageNumber) { marker.toIndexJump() }
            SajdaIndexCard(
                marker = marker,
                languageTag = languageTag,
                active = marker.number == activeSajdaNumber,
                surahName = surahName(marker.startSurah),
                fontManager = fontManager,
                titleTypeface = titleTypeface,
                onClick = { onSelect(jump) },
            )
        }
    }
}

@Composable
private fun SajdaIndexCard(
    marker: SajdaMarker,
    languageTag: String,
    active: Boolean,
    surahName: String,
    fontManager: QcfFontManager?,
    titleTypeface: Typeface?,
    onClick: () -> Unit,
) {
    val paper = LocalPaperColors.current
    val fallbackName = surahName.removePrefix("سُورَةُ ").removePrefix("سورة ")
    val localizedName = SurahNames.localized(languageTag, marker.startSurah)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 66.dp)
            .clip(if (LocalMadinahPicker.current) RoundedCornerShape(18.dp) else CardShape)
            .goldCard(paper, active)
            .clickable(onClick = onClick),
    ) {
        if (!LocalMadinahPicker.current) TiledOrnamentBackground(Modifier.matchParentSize())
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NumberBadge(number = marker.number, active = active)
            Spacer(Modifier.width(8.dp))
            if (localizedName == null) {
                QcfGlyphText(
                    ligature = fontManager?.surahNameLigature(marker.startSurah).orEmpty(),
                    fallback = fallbackName.ifBlank { EasternArabic.format(marker.startSurah) },
                    fontManager = fontManager,
                    titleTypeface = titleTypeface,
                    color = paper.textStrong,
                    ligatureSize = 24.sp,
                    fallbackSize = 16.sp,
                    modifier = Modifier.widthIn(min = 72.dp, max = 130.dp),
                )
            } else {
                Text(
                    text = localizedName,
                    color = paper.textStrong,
                    fontSize = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(min = 72.dp, max = 130.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.Start,
            ) {
                Text(
                    text = stringResource(
                        R.string.index_sajdah_ayah,
                        EasternArabic.format(marker.startAyah),
                    ),
                    color = paper.textMuted,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(
                        if (marker.required) R.string.index_sajdah_required else R.string.index_sajdah_recommended,
                    ),
                    color = paper.darkAccent,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp,
                    maxLines = 1,
                )
            }
            PageChip(pageNumber = marker.pageNumber, labeled = true)
        }
    }
}

@Composable
private fun HizbSectionCard(
    section: HizbIndexSection,
    activeHizb: Boolean,
    currentPage: Int,
    languageTag: String,
    surahName: (Int) -> String,
    onSelect: (IndexJump) -> Unit,
) {
    val paper = LocalPaperColors.current
    val activeDivisionId = remember(section.hizb.id, section.quarters, currentPage) {
        activeDivisionIdForPage(section.hizb, section.quarters, currentPage)
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .goldCard(paper, activeHizb),
    ) {
        if (!LocalMadinahPicker.current) TiledOrnamentBackground(Modifier.matchParentSize())
        Column(Modifier.fillMaxWidth()) {
        DivisionRow(
            number = section.hizb.number,
            title = stringResource(R.string.index_hizb_label, EasternArabic.format(section.hizb.number)),
            meta = hizbEntryMeta(section.hizb, juzSurahName(languageTag, section.hizb.surah, surahName)),
            active = section.hizb.id == activeDivisionId,
            onClick = { onSelect(section.hizb.toIndexJump()) },
        )
        section.quarters.forEach { quarter ->
            DivisionRow(
                number = quarter.number,
                title = hizbQuarterTitle(quarter, section.hizb.number),
                meta = hizbEntryMeta(quarter, juzSurahName(languageTag, quarter.surah, surahName)),
                active = quarter.id == activeDivisionId,
                compact = true,
                onClick = { onSelect(quarter.toIndexJump()) },
            )
        }
        }
    }
}

@Composable
private fun hizbQuarterTitle(quarter: DivisionInfo, hizbNumber: Int): String {
    val number = quarter.parentNumber.takeIf { it > 0 } ?: hizbNumber
    val label = stringResource(R.string.index_hizb_label, EasternArabic.format(number))
    val fraction = quarterFractionSymbol(quarter)
    return if (fraction == null) label else "$fraction $label"
}

/** Maps an existing quarter label to ¼, ½, or ¾. Does not translate the label. */
private fun quarterFractionSymbol(quarter: DivisionInfo): String? {
    val name = quarter.name
    return when {
        name.contains("ثلاثة أرباع") || name.contains("ثلاث أرباع") -> "¾"
        name.contains("نصف") -> "½"
        name.contains("ربع") -> "¼"
        else -> when (quarter.number % 4) {
            2 -> "¼"
            3 -> "½"
            0 -> "¾"
            else -> null
        }
    }
}

@Composable
private fun hizbEntryMeta(entry: DivisionInfo, surahName: String): String {
    val name = surahName.ifBlank { EasternArabic.format(entry.surah) }
    val page = stringResource(R.string.index_page_label, EasternArabic.format(entry.pageNumber))
    val ayah = stringResource(R.string.index_sajdah_ayah, EasternArabic.format(entry.ayah))
    return "$page · $name · $ayah"
}

@Composable
private fun DivisionRow(
    number: Int,
    title: String,
    meta: String,
    active: Boolean,
    onClick: () -> Unit,
    compact: Boolean = false,
) {
    val paper = LocalPaperColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (active) {
                    Modifier.background(paper.accent.copy(alpha = 0.09f))
                } else {
                    Modifier
                },
            )
            .clickable(onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(
                start = if (compact) 18.dp else 10.dp,
                end = 10.dp,
                top = if (compact) 8.dp else 10.dp,
                bottom = if (compact) 8.dp else 10.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        NumberBadge(number = number, active = active, compact = compact)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = if (active) paper.accent else paper.textStrong,
                fontWeight = FontWeight.Bold,
                fontFamily = LocalAppFontFamily.current,
                fontSize = if (compact) 13.sp else 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = meta,
                color = paper.textMuted,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun NumberBadge(number: Int, active: Boolean, compact: Boolean = false) {
    if (LocalMadinahPicker.current) {
        StarBadge(EasternArabic.format(number), size = if (compact) 26.dp else 38.dp, selected = active)
        return
    }
    val paper = LocalPaperColors.current
    val size = if (compact) 22.dp else 32.dp
    Box(
        modifier = Modifier
            .size(size)
            .clip(GoldCornerFrameShape(6.dp))
            .background(if (active) paper.darkAccent.copy(alpha = 0.22f) else paper.tone400.copy(alpha = 0.55f))
            .border(ChromeTokens.GoldStroke, ChromeTokens.Gold, GoldCornerFrameShape(6.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = EasternArabic.format(number),
            color = if (active) paper.darkAccent else paper.accent,
            fontWeight = FontWeight.ExtraBold,
            fontSize = if (compact) 10.sp else 13.sp,
        )
    }
}

@Composable
private fun PageChip(pageNumber: Int, labeled: Boolean = false) {
    val paper = LocalPaperColors.current
    val text = if (labeled) {
        stringResource(R.string.index_page_label, EasternArabic.format(pageNumber))
    } else {
        EasternArabic.format(pageNumber)
    }
    if (LocalMadinahPicker.current) {
        Text(
            text = text,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            style = MaterialTheme.typography.labelMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.8f))
                .padding(horizontal = 10.dp, vertical = 4.dp),
        )
        return
    }
    Text(
        text = text,
        color = paper.accent,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .clip(GoldCornerFrameShape(5.dp))
            .background(paper.tone400.copy(alpha = 0.5f))
            .border(ChromeTokens.GoldStroke, ChromeTokens.Gold, GoldCornerFrameShape(5.dp))
            .padding(horizontal = 7.dp, vertical = 4.dp),
    )
}

@Composable
private fun IndexEmpty() {
    val paper = LocalPaperColors.current
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            text = stringResource(R.string.index_empty),
            color = paper.textMuted,
            fontSize = 15.sp,
        )
    }
}

@Composable
private fun Modifier.goldCard(paper: PaperColors, active: Boolean): Modifier {
    if (LocalMadinahPicker.current) {
        val colors = MaterialTheme.colorScheme
        val shape = RoundedCornerShape(18.dp)
        return background(if (active) colors.secondaryContainer else luxCardColor(), shape)
            .border(if (active) androidx.compose.foundation.BorderStroke(1.4.dp, colors.primary) else luxHairline(), shape)
    }
    return this
        .background(paper.pageBody.copy(alpha = if (active) 0.92f else 0.58f), CardShape)
        .border(if (active) 1.1.dp else ChromeTokens.GoldStroke, ChromeTokens.Gold, CardShape)
}

@Composable
private fun rememberIndexAnchorState(
    openEpoch: Int,
    tab: QuranIndexTab,
    expectedTab: QuranIndexTab,
    targetIndex: Int,
    itemCount: Int,
    searchBlank: Boolean,
    loaded: Boolean,
    inspection: Boolean,
): LazyListState {
    val initial = when {
        inspection -> 0
        !loaded || !searchBlank || tab != expectedTab || itemCount <= 0 -> 0
        targetIndex in 0 until itemCount -> targetIndex
        else -> 0
    }
    return remember(openEpoch, expectedTab, tab, initial, itemCount, searchBlank, loaded) {
        LazyListState(firstVisibleItemIndex = initial)
    }
}

private suspend fun LazyListState.scrollToIndexWhenReady(index: Int) {
    if (index < 0) return
    // Wait until LazyColumn has composed enough items, then pin the row to top
    // (matches React SurahListGrid align-active-to-top).
    snapshotFlow { layoutInfo.totalItemsCount }
        .first { count -> count > index }
    scrollToItem(index)
    yield()
    if (firstVisibleItemIndex != index) {
        scrollToItem(index)
    }
}

/** Last sajda at or before [page], else first upcoming; -1 if empty. */
internal fun sajdaIndexForPage(sajdas: List<SajdaMarker>, page: Int): Int {
    if (sajdas.isEmpty()) return -1
    val exact = sajdas.indexOfFirst { it.pageNumber == page }
    if (exact >= 0) return exact
    var best = -1
    for (i in sajdas.indices) {
        if (sajdas[i].pageNumber <= page) best = i
    }
    return if (best >= 0) best else 0
}

/** Active hizb or quarter marker for [page] within one hizb section. */
internal fun activeDivisionIdForPage(
    hizb: DivisionInfo,
    quarters: List<DivisionInfo>,
    page: Int,
): Int {
    val markers = buildList {
        add(hizb)
        addAll(quarters)
    }
    return markers
        .filter { it.pageNumber <= page }
        .maxWithOrNull(compareBy({ it.pageNumber }, { it.number }))
        ?.id
        ?: hizb.id
}

@Composable
private fun divisionMeta(entry: DivisionInfo, surahName: String): String {
    val name = surahName.ifBlank { EasternArabic.format(entry.surah) }
    return stringResource(
        R.string.index_page_meta,
        EasternArabic.format(entry.pageNumber),
        name,
        EasternArabic.format(entry.ayah),
    )
}

@ArabicPreviews
@Composable
private fun QuranIndexPickerPreview() {
    PreviewTheme {
        QuranIndexPickerContent(
            ui = PreviewFixtures.indexUi,
            fontManager = null,
            onTab = {},
            onQuery = {},
            onClose = {},
            onSelectPage = {},
            onSubmitQuery = {},
            modifier = Modifier.height(560.dp),
        )
    }
}
