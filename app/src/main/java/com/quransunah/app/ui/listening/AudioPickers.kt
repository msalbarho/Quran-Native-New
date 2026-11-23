package com.quransunah.app.ui.listening

import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.size
import com.quransunah.app.ui.theme.luxCard
import com.quransunah.app.ui.shell.GoldCornerFrame
import com.quransunah.app.ui.shell.GoldCornerFrameShape
import android.graphics.Typeface
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quransunah.app.R
import com.quransunah.app.core.ArabicRtl
import com.quransunah.app.core.EasternArabic
import com.quransunah.app.core.uiLayoutDirection
import com.quransunah.app.data.catalog.ReciterNames
import com.quransunah.app.data.catalog.SurahReciter
import com.quransunah.app.domain.model.SurahInfo
import com.quransunah.app.fonts.QcfFontManager
import com.quransunah.app.ui.index.RevelationPlaceArt
import com.quransunah.app.ui.index.SurahNames
import com.quransunah.app.ui.shell.ChromeTokens
import com.quransunah.app.ui.index.matchesSurahQuery
import com.quransunah.app.ui.index.revelationPlace
import com.quransunah.app.ui.mushaf.QcfGlyphText
import com.quransunah.app.ui.theme.LocalNightMode
import com.quransunah.app.ui.theme.LocalPaperColors

private val DialogShape = RoundedCornerShape(28.dp)
private val CardShape = RoundedCornerShape(18.dp)
private val Backdrop = Color(0x6B0F172A)

@Composable
fun AudioSurahPicker(
    surahs: List<SurahInfo>,
    selectedSurah: Int,
    fontManager: QcfFontManager?,
    onClose: () -> Unit,
    onSelect: (Int) -> Unit,
) {
    val paper = LocalPaperColors.current
    val inspection = LocalInspectionMode.current
    val languageTag = ArabicRtl.currentTag(LocalContext.current)
    var query by remember { mutableStateOf("") }
    var titleTypeface by remember { mutableStateOf(fontManager?.peekSurahTitleTypeface()) }
    val filtered = remember(surahs, query, languageTag) {
        surahs.filter { surah ->
            matchesSurahQuery(surah, query, SurahNames.localized(languageTag, surah.number))
        }
    }
    val listState = rememberLazyListState()
    LaunchedEffect(fontManager, inspection) {
        if (fontManager != null && !inspection) {
            titleTypeface = fontManager.loadSurahTitleTypeface() ?: fontManager.loadUthmanicTypeface()
        }
    }
    LaunchedEffect(selectedSurah, filtered.size, inspection) {
        if (inspection) return@LaunchedEffect
        val index = filtered.indexOfFirst { it.number == selectedSurah }
        if (index >= 0) listState.scrollToItem(index)
    }
    val jump = {
        val digits = EasternArabic.westernDigits(query)
        val target = digits.toIntOrNull()
        val available = surahs.map { it.number }.toSet()
        when {
            target != null && target in 1..114 && available.contains(target) -> onSelect(target)
            filtered.size == 1 -> onSelect(filtered.first().number)
        }
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Backdrop)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClose,
                ),
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .widthIn(max = 600.dp)
                .heightIn(max = 576.dp)
                .luxCard(DialogShape, elevation = 14.dp, opaque = true)
                .clip(DialogShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides uiLayoutDirection()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 12.dp, top = 14.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.audio_choose_surah),
                    color = paper.textStrong,
                    style = androidx.compose.material3.MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(R.string.close),
                    color = paper.textStrong,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(androidx.compose.material3.MaterialTheme.colorScheme.secondaryContainer)
                        .clickable(onClick = onClose)
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                )
            }
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                placeholder = {
                    Text(stringResource(R.string.audio_search_surah), color = paper.textMuted, fontSize = 14.sp)
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { jump() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = paper.textStrong,
                    unfocusedTextColor = paper.textPrimary,
                    focusedBorderColor = paper.darkAccent,
                    unfocusedBorderColor = com.quransunah.app.ui.theme.LuxGold.Line.copy(alpha = 0.45f),
                    cursorColor = paper.accent,
                    focusedContainerColor = androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerLowest,
                    unfocusedContainerColor = androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerLowest,
                ),
                leadingIcon = {
                    androidx.compose.material3.Icon(
                        androidx.compose.ui.res.painterResource(R.drawable.ic_search),
                        contentDescription = null,
                        tint = paper.accent,
                        modifier = Modifier.size(20.dp),
                    )
                },
                shape = RoundedCornerShape(50),
            )
            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(stringResource(R.string.index_empty), color = paper.textMuted, fontSize = 15.sp)
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    items(filtered, key = { it.number }, contentType = { "surah" }) { surah ->
                        AudioSurahCard(
                            surah = surah,
                            languageTag = languageTag,
                            active = surah.number == selectedSurah,
                            fontManager = fontManager,
                            titleTypeface = titleTypeface,
                            onClick = { onSelect(surah.number) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AudioSurahCard(
    surah: SurahInfo,
    languageTag: String,
    active: Boolean,
    fontManager: QcfFontManager?,
    titleTypeface: Typeface?,
    onClick: () -> Unit,
) {
    val paper = LocalPaperColors.current
    val night = LocalNightMode.current
    val place = revelationPlace(surah.revelationType)
    val fallbackName = surah.nameArabic.removePrefix("سُورَةُ ").removePrefix("سورة ")
    val localizedName = SurahNames.localized(languageTag, surah.number)
    CompositionLocalProvider(LocalLayoutDirection provides uiLayoutDirection()) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(CardShape)
            .background(if (active) androidx.compose.material3.MaterialTheme.colorScheme.secondaryContainer else com.quransunah.app.ui.theme.luxCardColor())
            .border(if (active) 1.5.dp else 1.dp, if (active) paper.accent else com.quransunah.app.ui.theme.LuxGold.Line.copy(alpha = if (night) 0.26f else 0.38f), CardShape)
            .clickable(onClick = onClick),
    ) {
        if (place != null) {
            RevelationPlaceArt(
                place = place,
                modifier = Modifier.matchParentSize(),
                alignToEnd = true,
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 40.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            com.quransunah.app.ui.theme.StarBadge(EasternArabic.format(surah.number), size = 36.dp, selected = active)
            Spacer(Modifier.width(10.dp))
            if (localizedName == null) {
                QcfGlyphText(
                    ligature = fontManager?.surahNameLigature(surah.number).orEmpty(),
                    fallback = fallbackName,
                    fontManager = fontManager,
                    titleTypeface = titleTypeface,
                    color = if (night) Color.White else paper.textStrong,
                    ligatureSize = 26.sp,
                    fallbackSize = 16.sp,
                    modifier = Modifier.widthIn(min = 88.dp, max = 160.dp),
                )
            } else {
                Text(
                    text = localizedName,
                    color = if (night) Color.White else paper.textStrong,
                    fontSize = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(min = 88.dp, max = 160.dp),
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
}

@Composable
fun AudioReciterPicker(
    reciters: List<SurahReciter>,
    selectedId: Int?,
    onClose: () -> Unit,
    onSelect: (SurahReciter) -> Unit,
) {
    val paper = LocalPaperColors.current
    val languageTag = ArabicRtl.currentTag(LocalContext.current)
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Backdrop)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClose,
                ),
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                // t306: the card's bottom edge stops at the top of the main bottom nav (system bar inset +
                // nav footprint), so nothing sits behind the bar; the list scrolls inside the bounded card.
                .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                .padding(bottom = com.quransunah.app.ui.shell.BottomNavBarHeight)
                .padding(start = 12.dp, top = 12.dp, end = 12.dp)
                .widthIn(max = 600.dp)
                .heightIn(max = 448.dp)
                .luxCard(DialogShape, elevation = 14.dp, opaque = true)
                .clip(DialogShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 15.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.audio_choose_reciter),
                    color = paper.textStrong,
                    style = androidx.compose.material3.MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                )
                com.quransunah.app.ui.theme.LuxRoundIconButton(R.drawable.ic_close, stringResource(R.string.close), onClose, size = 40.dp)
            }
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                contentPadding = PaddingValues(7.dp),
            ) {
                items(reciters, key = { it.id }, contentType = { "reciter" }) { reciter ->
                    val selected = reciter.id == selectedId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (selected) androidx.compose.material3.MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
                            .heightIn(min = 48.dp)
                            .selectable(selected, role = Role.RadioButton) { onSelect(reciter) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = ReciterNames.display(languageTag, reciter.id, reciter.name),
                            color = paper.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (selected) {
                            Text(
                                text = "✓",
                                color = paper.accent,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }
}
