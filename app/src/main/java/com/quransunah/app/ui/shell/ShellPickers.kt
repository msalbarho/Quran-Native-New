package com.quransunah.app.ui.shell

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quransunah.app.R
import com.quransunah.app.core.uiLayoutDirection
import com.quransunah.app.domain.model.AyahRef
import com.quransunah.app.domain.model.IndexJump
import com.quransunah.app.domain.model.ReadingBookmark
import com.quransunah.app.fonts.QcfFontManager
import com.quransunah.app.ui.bookmarks.BookmarksScreen
import com.quransunah.app.ui.index.QuranIndexPicker
import com.quransunah.app.ui.index.QuranIndexTab
import com.quransunah.app.ui.index.QuranIndexViewModel
import com.quransunah.app.ui.memorization.MemorizationScreen
import com.quransunah.app.ui.settings.SettingsScreen
import com.quransunah.app.ui.training.TrainingHistoryScreen
import com.quransunah.app.ui.theme.LocalNightMode
import com.quransunah.app.ui.theme.LocalPaperColors
import com.quransunah.app.ui.theme.LocalMadinahPicker
import com.quransunah.app.ui.theme.MadinahPickerTheme

private val PickerBackdrop = Color(0x6B0F172A)
private val SidePanelShape = GoldCornerFrameShape(ChromeTokens.SidePanelCorner)
private val SettingsModalShape = RoundedCornerShape(24.dp)
private val SettingsSheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
private val IndexModalShape = GoldCornerFrameShape(20.dp)

@Composable
fun ShellPickerHost(
    picker: ShellPicker,
    indexTab: QuranIndexTab,
    pageNumber: Int,
    currentJuz: Int,
    currentHizb: Int,
    currentSurah: Int,
    fontManager: QcfFontManager?,
    preferredAyah: AyahRef?,
    indexViewModel: QuranIndexViewModel,
    onClose: () -> Unit,
    onSelectIndexPage: (IndexJump) -> Unit,
    onJumpBookmark: (ReadingBookmark) -> Unit,
    onStartReading: () -> Unit,
    onResumeTraining: (surah: Int, ayah: Int, pageNumber: Int) -> Unit = { _, _, _ -> },
    onOpenUserGuide: () -> Unit = {},
) {
    if (picker == ShellPicker.None) return
    BackHandler(onBack = onClose)

    when (picker) {
        ShellPicker.Index -> MadinahPickerTheme {
            IndexModal(onClose = onClose) {
                QuranIndexPicker(
                    initialTab = indexTab,
                    pageNumber = pageNumber,
                    currentJuz = currentJuz,
                    currentHizb = currentHizb,
                    currentSurah = currentSurah,
                    fontManager = fontManager,
                    onClose = onClose,
                    onSelectPage = onSelectIndexPage,
                    viewModel = indexViewModel,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                )
            }
        }
        ShellPicker.LastPosition -> MadinahPickerTheme {
            CenteredPickerCard(
                title = stringResource(R.string.last_position_title),
                onClose = onClose,
                minHeight = 420.dp,
                maxHeight = 640.dp,
            ) {
                BookmarksScreen(
                    pageNumber = pageNumber,
                    preferredAyah = preferredAyah,
                    fontManager = fontManager,
                    onJump = onJumpBookmark,
                    onStartReading = onStartReading,
                    showTitle = false,
                    modifier = Modifier.fillMaxWidth().weight(1f),
                )
            }
        }
        ShellPicker.Progress -> MadinahPickerTheme {
            CenteredPickerCard(
                title = stringResource(R.string.training_progress_summary),
                onClose = onClose,
                minHeight = 560.dp,
                maxHeight = 760.dp,
            ) {
                MemorizationScreen(
                    fontManager = fontManager,
                    onJump = { item ->
                        onJumpBookmark(
                            ReadingBookmark(
                                id = item.id,
                                surah = item.surah,
                                ayah = item.ayah,
                                pageNumber = item.pageNumber,
                                wordId = 0,
                                wordIndex = 0,
                                ayahText = item.ayahText,
                                savedAt = item.updatedAt,
                            ),
                        )
                    },
                    onStartReading = onStartReading,
                    modifier = Modifier.fillMaxWidth().weight(1f),
                )
            }
        }
        ShellPicker.TrainingHistory -> MadinahPickerTheme {
            CenteredPickerCard(
                title = stringResource(R.string.training_log),
                onClose = onClose,
                minHeight = 560.dp,
                maxHeight = 760.dp,
            ) {
                TrainingHistoryScreen(
                    onResume = onResumeTraining,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                )
            }
        }
        ShellPicker.Settings -> MadinahPickerTheme {
            SettingsSideSheet(onClose = onClose, onOpenUserGuide = onOpenUserGuide)
        }
        ShellPicker.None -> Unit
    }
}

@Composable
internal fun IndexModal(
    onClose: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val paper = LocalPaperColors.current
    val closeLabel = stringResource(R.string.close)
    val modern = LocalMadinahPicker.current
    val shape = if (modern) RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 0.dp, bottomEnd = 0.dp) else IndexModalShape
    Box(Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(PickerBackdrop)
                .semantics { contentDescription = closeLabel }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClose,
                ),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
        ) {
            Box(
                modifier = Modifier
                    .align(if (modern) Alignment.BottomCenter else Alignment.Center)
                    .then(if (modern) Modifier.widthIn(max = 760.dp).fillMaxWidth().fillMaxHeight(0.94f) else Modifier.fillMaxWidth(0.92f).fillMaxHeight(0.85f))
                    .shadow(if (modern) 16.dp else 8.dp, shape)
                    .clip(shape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                paper.chromeFill,
                                paper.pageBody,
                                paper.pageBackground,
                            ),
                        ),
                    )
                    .border(if (modern) com.quransunah.app.ui.theme.luxHairline() else androidx.compose.foundation.BorderStroke(1.dp, ChromeTokens.Gold), shape)
                    .pointerInput(Unit) { detectTapGestures(onTap = {}) },
            ) {
                if (modern) com.quransunah.app.ui.theme.MosqueSceneBackground(Modifier.matchParentSize(), scrim = com.quransunah.app.ui.theme.SceneScrim.Sheet, anchorY = 0.10f, fallbackMosque = false)
                if (!modern) TiledOrnamentBackground(Modifier.matchParentSize())
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 10.dp)
                            .size(width = 36.dp, height = 4.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(paper.textMuted.copy(alpha = 0.45f))
                            .clearAndSetSemantics { },
                    )
                    content()
                }
            }
        }
    }
}

@Composable
private fun CenteredPickerCard(
    title: String?,
    onClose: () -> Unit,
    minHeight: Dp? = null,
    maxHeight: Dp? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val paper = LocalPaperColors.current
    val closeLabel = stringResource(R.string.close)
    val modern = LocalMadinahPicker.current
    val shape = if (modern) RoundedCornerShape(28.dp) else SidePanelShape
    Box(Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(PickerBackdrop)
                .semantics { contentDescription = closeLabel }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClose,
                ),
        )
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(16.dp)
                .widthIn(max = 384.dp)
                .fillMaxWidth()
                .then(
                    when {
                        minHeight != null && maxHeight != null -> Modifier.heightIn(min = minHeight, max = maxHeight)
                        minHeight != null -> Modifier.heightIn(min = minHeight)
                        maxHeight != null -> Modifier.heightIn(max = maxHeight)
                        else -> Modifier
                    },
                )
                .shadow(if (modern) 14.dp else 18.dp, shape)
                .clip(shape)
                .background(if (modern) paper.tone100 else paper.pageBody)
                .border(if (modern) com.quransunah.app.ui.theme.luxHairline() else androidx.compose.foundation.BorderStroke(1.dp, ChromeTokens.Gold), shape)
                .pointerInput(Unit) { detectTapGestures(onTap = {}) },
        ) {
            if (title != null) {
                PickerHeader(title = title, onClose = onClose)
            }
            content()
        }
    }
}

@Composable
private fun SettingsSideSheet(
    onClose: () -> Unit,
    onOpenUserGuide: () -> Unit,
) {
    val paper = LocalPaperColors.current
    val closeLabel = stringResource(R.string.close)
    var open by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { open = true }
    Box(Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(PickerBackdrop)
                .semantics { contentDescription = closeLabel }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClose,
                ),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(top = 8.dp),
        ) {
            AnimatedVisibility(
                visible = open,
                enter = fadeIn() + androidx.compose.animation.slideInVertically { it / 6 },
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
                    .fillMaxHeight(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .shadow(16.dp, SettingsSheetShape)
                        .clip(SettingsSheetShape)
                        .background(paper.pageBackground)
                        .border(com.quransunah.app.ui.theme.luxHairline(), SettingsSheetShape)
                        .pointerInput(Unit) { detectTapGestures(onTap = {}) },
                ) {
                    com.quransunah.app.ui.theme.MosqueSceneBackground(Modifier.matchParentSize(), scrim = com.quransunah.app.ui.theme.SceneScrim.Sheet, anchorY = 0.10f)
                    Column(Modifier.fillMaxSize()) {
                        SettingsPickerHeader(onClose = onClose)
                        SettingsScreen(
                            onOpenUserGuide = onOpenUserGuide,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsPickerHeader(onClose: () -> Unit) {
    val paper = LocalPaperColors.current
    val direction = uiLayoutDirection()
    CompositionLocalProvider(LocalLayoutDirection provides direction) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 6.dp)
                    .size(width = 36.dp, height = 4.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(paper.textMuted.copy(alpha = 0.45f))
                    .clearAndSetSemantics { },
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            ) {
                Text(
                    text = stringResource(R.string.tab_settings),
                    color = paper.textStrong,
                    style = androidx.compose.material3.MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 72.dp)
                        .semantics { heading() },
                )
                SettingsCloseLabel(
                    color = paper.textStrong,
                    onClose = onClose,
                    modifier = Modifier.align(Alignment.CenterEnd),
                )
            }
            HorizontalDivider(Modifier.padding(horizontal = 20.dp), color = paper.tone500.copy(alpha = 0.5f))
        }
    }
}

@Composable
private fun SettingsCloseLabel(
    color: Color,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Text(
        text = stringResource(R.string.close),
        color = color,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        textAlign = TextAlign.Center,
        modifier = modifier
            .padding(4.dp)
            .defaultMinSize(minWidth = 48.dp, minHeight = 40.dp)
            .clip(RoundedCornerShape(50))
            .background(LocalPaperColors.current.tone400.copy(alpha = 0.7f))
            .clickable(role = Role.Button, onClick = onClose)
            .padding(horizontal = 14.dp, vertical = 9.dp),
    )
}

@Composable
private fun PickerHeader(title: String, onClose: () -> Unit) {
    val paper = LocalPaperColors.current
    val closeColor = if (LocalNightMode.current) Color.White else Color.Black
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            color = paper.textStrong,
            fontWeight = FontWeight.Bold,
            fontSize = 17.sp,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = stringResource(R.string.close),
            color = closeColor,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(paper.tone400.copy(alpha = 0.7f))
                .heightIn(min = 48.dp).clickable(onClick = onClose)
                .padding(horizontal = 14.dp, vertical = 8.dp),
        )
    }
}
