package com.quransunah.app.ui.search

import com.quransunah.app.ui.shell.ornamentTiles

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.quransunah.app.R
import com.quransunah.app.core.EasternArabic
import com.quransunah.app.domain.model.AyahSearchHit
import com.quransunah.app.ui.preview.ArabicPreviews
import com.quransunah.app.ui.preview.PreviewFixtures
import com.quransunah.app.ui.preview.PreviewTheme
import androidx.compose.foundation.border
import com.quransunah.app.ui.theme.LocalPaperColors
import com.quransunah.app.ui.theme.luxCard

@Composable
fun SearchPane(
    onSelectHit: (AyahSearchHit) -> Unit,
    modifier: Modifier = Modifier,
    showTitle: Boolean = true,
    viewModel: SearchViewModel = hiltViewModel(),
) {
    val ui by viewModel.uiState.collectAsStateWithLifecycle()
    SearchPaneContent(
        ui = ui,
        showTitle = showTitle,
        onQueryChange = viewModel::setQuery,
        onClear = viewModel::clear,
        onLoadMore = viewModel::loadMore,
        onSelectHit = onSelectHit,
        modifier = modifier,
    )
}

@Composable
fun SearchPaneContent(
    ui: SearchUiState,
    showTitle: Boolean,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit,
    onLoadMore: () -> Unit,
    onSelectHit: (AyahSearchHit) -> Unit,
    modifier: Modifier = Modifier,
) {
    val paper = LocalPaperColors.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
    ) {
        if (showTitle) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                com.quransunah.app.ui.theme.LuxIconTile(R.drawable.ic_search, size = 40.dp, iconSize = 20.dp)
                androidx.compose.foundation.layout.Spacer(Modifier.size(10.dp))
                Text(
                    text = stringResource(R.string.madinah_search_title),
                    color = paper.textStrong,
                    style = androidx.compose.material3.MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        OutlinedTextField(
            value = ui.query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth().height(56.dp).testTag("mushaf-search-input"),
            textStyle = androidx.compose.material3.MaterialTheme.typography.bodyLarge.copy(fontSize = 14.sp, lineHeight = 20.sp),
            placeholder = {
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val hint = stringResource(R.string.search_placeholder)
                    val measurer = rememberTextMeasurer()
                    val density = LocalDensity.current
                    val available = with(density) { maxWidth.toPx() }
                    val hintStyle = LocalTextStyle.current.copy(fontSize = 12.sp, lineHeight = 18.sp)
                    val size = remember(hint, hintStyle, available, measurer) {
                        (48 downTo 4).firstOrNull { step ->
                            measurer.measure(hint, hintStyle.copy(fontSize = (step / 4f).sp),
                                softWrap = false).size.width <= available - 2f
                        }?.div(4f) ?: 1f
                    }
                    Text(hint, color = paper.textMuted, style = hintStyle, fontSize = size.sp,
                        maxLines = 1, softWrap = false,
                        modifier = Modifier.fillMaxWidth().testTag("mushaf-search-placeholder"))
                }
            },
            shape = RoundedCornerShape(50),
            singleLine = true,
            leadingIcon = {
                Icon(
                    painter = painterResource(R.drawable.ic_search),
                    contentDescription = null,
                    tint = paper.accent,
                    modifier = Modifier.size(20.dp).testTag("mushaf-search-icon"),
                )
            },
            trailingIcon = if (ui.query.isNotEmpty()) {
                {
                    IconButton(onClick = onClear) {
                        Icon(
                            painter = painterResource(R.drawable.ic_close),
                            contentDescription = stringResource(R.string.search_clear),
                        )
                    }
                }
            } else null,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = paper.textStrong,
                unfocusedTextColor = paper.textPrimary,
                focusedBorderColor = paper.accent,
                unfocusedBorderColor = com.quransunah.app.ui.theme.LuxGold.Line.copy(alpha = 0.45f),
                focusedContainerColor = androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerLowest,
                unfocusedContainerColor = androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerLowest,
                cursorColor = paper.accent,
            ),
        )
        Text(
            text = stringResource(R.string.search_hint),
            color = paper.textMuted,
            fontSize = 13.sp,
            lineHeight = 20.sp,
            modifier = Modifier.padding(start = 6.dp, end = 6.dp, top = 10.dp, bottom = 14.dp),
        )
        when {
            ui.loading && ui.results.isEmpty() -> {
                CircularProgressIndicator(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(24.dp),
                    color = paper.accent,
                )
            }
            ui.tooShort -> {
                Text(
                    text = stringResource(R.string.search_short_query),
                    color = paper.textMuted,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
            }
            ui.query.isNotBlank() && ui.results.isEmpty() && ui.indexed -> {
                Text(
                    text = stringResource(R.string.search_empty),
                    color = paper.textMuted,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(ui.results, key = { "${it.surah}:${it.ayah}" }) { hit ->
                        SearchHitRow(hit = hit, onClick = { onSelectHit(hit) })
                    }
                    if (ui.hasMore || ui.loadingMore) {
                        item(key = "mushaf-search-more") {
                            if (ui.hasMore && !ui.loadingMore) {
                                LaunchedEffect(ui.results.size) { onLoadMore() }
                            }
                            if (ui.loadingMore) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CircularProgressIndicator(color = paper.accent)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchHitRow(hit: AyahSearchHit, onClick: () -> Unit) {
    val paper = LocalPaperColors.current
    val snippet = highlightedSnippet(hit)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .luxCard(RoundedCornerShape(20.dp), elevation = 3.dp).ornamentTiles(RoundedCornerShape(20.dp), alpha = com.quransunah.app.ui.shell.OrnamentAlphaList)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            com.quransunah.app.ui.theme.StarBadge(EasternArabic.format(hit.ayah), size = 38.dp)
            androidx.compose.foundation.layout.Spacer(Modifier.size(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = hit.surahName.ifBlank { stringResource(R.string.surah_fallback, EasternArabic.format(hit.surah)) },
                    color = paper.textStrong,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = stringResource(
                        R.string.search_result_meta,
                        EasternArabic.format(hit.ayah),
                        EasternArabic.format(hit.juzNumber.coerceAtLeast(1)),
                    ),
                    color = paper.textLabel,
                    fontSize = 13.sp,
                )
            }
            Text(
                text = stringResource(R.string.search_page_abbr, EasternArabic.format(hit.pageNumber)),
                color = androidx.compose.material3.MaterialTheme.colorScheme.primary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(androidx.compose.material3.MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.8f))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
        androidx.compose.foundation.layout.Spacer(Modifier.height(10.dp))
        Text(
            text = snippet,
            color = paper.textPrimary,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            lineHeight = 22.sp,
        )
    }
}

@Composable
private fun highlightedSnippet(hit: AyahSearchHit) = buildAnnotatedString {
    append(hit.snippet)
    val start = hit.highlightStart
    val end = hit.highlightEnd
    if (start in 0 until hit.snippet.length && end in (start + 1)..hit.snippet.length) {
        val paper = LocalPaperColors.current
        addStyle(
            SpanStyle(
                background = paper.accentSoft.copy(alpha = 0.35f),
                fontWeight = FontWeight.Bold,
                color = paper.textStrong,
            ),
            start,
            end,
        )
    }
}

@ArabicPreviews
@Composable
private fun SearchPanePreview() {
    PreviewTheme {
        SearchPaneContent(
            ui = PreviewFixtures.searchUi,
            showTitle = true,
            onQueryChange = {},
            onClear = {},
            onLoadMore = {},
            onSelectHit = {},
        )
    }
}
