package com.quransunah.app.ui.settings

import com.quransunah.app.ui.shell.ornamentTiles

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import com.quransunah.app.ui.theme.LuxGold
import com.quransunah.app.ui.theme.LuxIconTile
import com.quransunah.app.ui.theme.LuxMoonIcon
import com.quransunah.app.ui.theme.luxCard
import com.quransunah.app.ui.theme.starPath
import com.quransunah.app.ui.shell.GoldCornerFrame
import com.quransunah.app.ui.shell.GoldCornerFrameShape
import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.quransunah.app.R
import com.quransunah.app.recitation.RecitationEngines
import com.quransunah.app.recitation.ui.LicenseTextDialog
import com.quransunah.app.BuildConfig
import com.quransunah.app.core.uiLayoutDirection
import com.quransunah.app.core.AppConstants
import com.quransunah.app.core.ArabicRtl
import com.quransunah.app.fonts.QcfFontManager
import com.quransunah.app.core.EasternArabic
import com.quransunah.app.core.ReadingStats
import com.quransunah.app.core.LanguageRegistry
import com.quransunah.app.data.prefs.UserPreferences
import com.quransunah.app.data.prefs.UserSettings
import com.quransunah.app.ui.preview.ArabicPreviews
import com.quransunah.app.ui.preview.PreviewTheme
import com.quransunah.app.ui.shell.ThemedLanguageCard
import com.quransunah.app.ui.shell.ThemedListDialog
import com.quransunah.app.ui.shell.ChromeTokens
import com.quransunah.app.ui.theme.LocalNightMode
import com.quransunah.app.ui.theme.LocalPaperColors
import com.quransunah.app.ui.theme.PaperPaletteId
import com.quransunah.app.ui.theme.PaperPalettes
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.components.SingletonComponent
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import com.quransunah.app.recitation.RecitationEngineId
import com.quransunah.app.recitation.engine.ModelState

@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    onOpenUserGuide: () -> Unit = {},
) {
    val inspection = LocalInspectionMode.current
    if (inspection) {
        SettingsScreenContent(
            settings = UserSettings(nightMode = LocalNightMode.current),
            onOpenUserGuide = onOpenUserGuide,
            modifier = modifier,
        )
        return
    }
    val viewModel: SettingsViewModel = hiltViewModel()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val whisperState by viewModel.whisperState.collectAsStateWithLifecycle()
    val readingStats by viewModel.readingStats.collectAsStateWithLifecycle()
    SettingsScreenContent(
        settings = settings,
        readingStats = readingStats,
        recitation = RecitationSettingsState(
            whisperModel = whisperState,
            zipformerAvailable = viewModel.zipformerAvailable,
            whisperAvailable = viewModel.whisperAvailable,
            androidAvailable = viewModel.androidSpeechAvailable,
        ),
        onRecitationEngine = viewModel::setRecitationEngine,
        onWhisperDownload = viewModel::downloadWhisper,
        onWhisperDelete = viewModel::deleteWhisper,
        onNightMode = viewModel::setNightMode,
        onSceneBackground = viewModel::setSceneBackground,
        onFollowSystemTheme = viewModel::setFollowSystemTheme,
        onPalette = viewModel::setPalette,
        onMedinaMode = viewModel::setMedinaMode,
        onMushafFontSize = viewModel::setMushafFontSize,
        onMushafFontSizePreview = viewModel::previewMushafFontSize,
        onLanguage = { language ->
            ArabicRtl.setSelectedLanguage(context, language)
            viewModel.setLanguage(language)
            (context as? Activity)?.recreate()
        },
        onOpenUserGuide = onOpenUserGuide,
        modifier = modifier,
    )
}

@Composable
fun SettingsScreenContent(
    settings: UserSettings,
    modifier: Modifier = Modifier,
    onNightMode: (Boolean) -> Unit = {},
    onSceneBackground: (Boolean) -> Unit = {},
    onFollowSystemTheme: (Boolean) -> Unit = {},
    onPalette: (PaperPaletteId) -> Unit = {},
    onMedinaMode: (Boolean) -> Unit = {},
    onMushafFontSize: (Float) -> Unit = {},
    onMushafFontSizePreview: (Float) -> Unit = {},
    onLanguage: (String?) -> Unit = {},
    onOpenUserGuide: () -> Unit = {},
    recitation: RecitationSettingsState = RecitationSettingsState(),
    readingStats: ReadingStats = ReadingStats(),
    onRecitationEngine: (RecitationEngineId) -> Unit = {},
    onWhisperDownload: () -> Unit = {},
    onWhisperDelete: () -> Unit = {},
) {
    val paper = LocalPaperColors.current
    var aboutOpen by remember { mutableStateOf(false) }
    var whatsNewOpen by remember { mutableStateOf(false) }
    CompositionLocalProvider(LocalLayoutDirection provides uiLayoutDirection()) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SettingsSection(title = stringResource(R.string.settings_appearance), icon = SectionIconMoon) {
            SegmentedTwoOptions(
                firstLabel = stringResource(R.string.settings_theme_light),
                secondLabel = stringResource(R.string.settings_theme_dark),
                // Shows what is on screen (also while following the system theme).
                firstSelected = !LocalNightMode.current,
                onFirst = { onNightMode(false) },
                onSecond = { onNightMode(true) },
                compact = true,
            )
            SettingSwitchRow(
                title = stringResource(R.string.settings_follow_system_theme),
                hint = stringResource(R.string.settings_follow_system_theme_hint),
                enabled = settings.followSystemTheme,
                onChange = onFollowSystemTheme,
            )
            SceneBackgroundRow(enabled = settings.sceneBackground, onChange = onSceneBackground)
        }
        SettingsSection(title = stringResource(R.string.settings_language), icon = R.drawable.ic_record_voice_over) {
            LanguageSettingRow(selected = settings.appLanguage, onSelect = onLanguage)
        }
        SettingsSection(title = stringResource(R.string.settings_app_color), icon = SectionIconStar) {
            PaletteChoiceGrid(
                selected = settings.palette,
                onPalette = onPalette,
            )
            Text(
                text = stringResource(R.string.settings_selected_palette, stringResource(settings.palette.paletteLabelRes())),
                color = paper.textMuted,
                fontSize = 14.sp,
                modifier = Modifier.padding(top = 3.dp),
            )
        }
        SettingsSection(title = stringResource(R.string.settings_page_display), icon = R.drawable.ic_nav_quran) {
            SegmentedTwoOptions(
                firstLabel = stringResource(R.string.settings_pages_madina),
                secondLabel = stringResource(R.string.settings_pages_text),
                firstSelected = settings.medinaMode,
                onFirst = { onMedinaMode(true) },
                onSecond = { onMedinaMode(false) },

                compact = true,
            )
        }
        SettingsSection(title = stringResource(R.string.settings_font_size), icon = R.drawable.ic_format_list_bulleted) {
            if (settings.medinaMode) {
                Text(
                    text = stringResource(R.string.settings_font_size_hint),
                    color = paper.textMuted,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 18.sp,
                )
            } else {
                FontSizeSlider(
                    size = settings.textSizeSp,
                    min = AppConstants.TEXT_MUSHAF_MIN_SP,
                    max = AppConstants.TEXT_MUSHAF_MAX_SP,
                    onPreview = onMushafFontSizePreview,
                    onCommit = onMushafFontSize,
                )
            }
        }
        SettingsSection(title = stringResource(R.string.settings_recitation_engine), icon = R.drawable.ic_training_brain) {
            RecitationEngineSettings(
                selected = settings.recitationEngine,
                state = recitation,
                onSelect = onRecitationEngine,
                onWhisperDownload = onWhisperDownload,
                onWhisperDelete = onWhisperDelete,
            )
        }
        DailyWirdSetting()
        ReadingStatsSetting(readingStats)
        CompactSettingsLink(stringResource(R.string.whats_new), { whatsNewOpen = true }, modifier = Modifier.fillMaxWidth())
        HorizontalDivider(
            modifier = Modifier.padding(top = 12.dp, bottom = 8.dp),
            color = paper.tone500.copy(alpha = 0.72f),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CompactSettingsLink(
                stringResource(R.string.settings_user_guide_button),
                onOpenUserGuide,
                modifier = Modifier.weight(1f),
            )
            CompactSettingsLink(
                stringResource(R.string.settings_about_button),
                { aboutOpen = true },
                modifier = Modifier.weight(1f),
            )
        }
    }
    }
    if (whatsNewOpen) com.quransunah.app.ui.shell.WhatsNewDialog { whatsNewOpen = false }
    if (aboutOpen) {
        AboutAppDialog(onClose = { aboutOpen = false })
    }
}

@Composable
private fun SceneBackgroundRow(enabled: Boolean, onChange: (Boolean) -> Unit) {
    SettingSwitchRow(
        title = stringResource(R.string.settings_scene_background),
        hint = stringResource(R.string.settings_scene_background_hint),
        enabled = enabled,
        onChange = onChange,
    )
}

/** Title + hint + switch; the whole row is one 48dp+ toggle with a spoken state. */
@Composable
internal fun SettingSwitchRow(title: String, hint: String, enabled: Boolean, onChange: (Boolean) -> Unit) {
    val paper = LocalPaperColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .clip(RoundedCornerShape(16.dp))
            .toggleable(value = enabled, role = Role.Switch, onValueChange = onChange)
            .heightIn(min = 48.dp)
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                color = paper.textStrong,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = hint,
                color = paper.textMuted,
                fontSize = 12.sp,
                lineHeight = 16.sp,
            )
        }
        Switch(
            checked = enabled,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = paper.darkAccent,
                checkedBorderColor = paper.darkAccent,
                uncheckedThumbColor = paper.textMuted,
                uncheckedTrackColor = paper.surface,
                uncheckedBorderColor = paper.tone500,
            ),
        )
    }
}

@Composable
private fun LanguageSettingRow(selected: String?, onSelect: (String?) -> Unit) {
    var dialogOpen by remember { mutableStateOf(false) }
    val paper = LocalPaperColors.current
    val selectedLanguage = selected?.let { LanguageRegistry.byTag(it) }
    val currentLabel = if (selectedLanguage == null) {
        stringResource(R.string.settings_language_system)
    } else {
        selectedLanguage.nativeName
    }
    val currentMark = selectedLanguage?.flag ?: DEVICE_LANGUAGE_ICON
    val night = LocalNightMode.current
    val rowShape = RoundedCornerShape(16.dp)
    val rowFill = if (night) paper.tone400 else lerp(paper.surface, paper.chromeFill, 0.28f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(rowShape)
            .background(rowFill)
            .border(1.dp, paper.tone500, rowShape)
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button) { dialogOpen = true }
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(text = currentMark, fontSize = 14.sp)
        Text(
            text = currentLabel,
            color = paper.textStrong,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
        )
    }
    if (dialogOpen) {
        LanguagePickerDialog(
            selected = selected,
            onSelect = { tag ->
                dialogOpen = false
                onSelect(tag)
            },
            onDismiss = { dialogOpen = false },
        )
    }
}

@Composable
private fun LanguagePickerDialog(
    selected: String?,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val paper = LocalPaperColors.current
    var query by remember { mutableStateOf("") }
    val deviceLabel = stringResource(R.string.settings_language_system)
    val filtered = remember(query) {
        val q = query.trim().lowercase()
        if (q.isBlank()) LanguageRegistry.sortedEntries
        else LanguageRegistry.sortedEntries.filter { entry ->
            entry.nativeName.lowercase().contains(q) ||
                entry.displayName.lowercase().contains(q) ||
                entry.tag.lowercase().contains(q)
        }
    }
    val showDevice = query.isBlank() || deviceLabel.lowercase().contains(query.trim().lowercase())
    val night = LocalNightMode.current
    val fieldShape = RoundedCornerShape(14.dp)
    val fieldFill = if (night) paper.tone400.copy(alpha = 0.72f) else lerp(paper.surface, paper.chromeFill, 0.28f)
    CompositionLocalProvider(LocalLayoutDirection provides uiLayoutDirection()) {
        ThemedListDialog(
            title = stringResource(R.string.settings_choose_language),
            onDismiss = onDismiss,
            header = {
                androidx.compose.foundation.text.BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = TextStyle(
                        color = paper.textStrong,
                        fontSize = 16.sp,
                    ),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(paper.accent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                        .padding(bottom = 4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                        .border(1.dp, com.quransunah.app.ui.theme.LuxGold.Line.copy(alpha = if (night) 0.34f else 0.45f), RoundedCornerShape(50))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    decorationBox = { inner ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            androidx.compose.material3.Icon(
                                painter = androidx.compose.ui.res.painterResource(R.drawable.ic_search),
                                contentDescription = null,
                                tint = paper.accent,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.size(10.dp))
                            Box(Modifier.weight(1f)) {
                                if (query.isEmpty()) {
                                    Text(
                                        text = stringResource(R.string.settings_search_language),
                                        color = paper.textMuted,
                                        fontSize = 15.sp,
                                        maxLines = 1,
                                    )
                                }
                                inner()
                            }
                        }
                    },
                )
            },
        ) {
            if (!showDevice && filtered.isEmpty()) {
                Text(
                    text = stringResource(R.string.settings_no_languages),
                    color = paper.textMuted,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(vertical = 7.dp),
                )
            }
            if (showDevice) {
                ThemedLanguageCard(
                    mark = DEVICE_LANGUAGE_ICON,
                    label = deviceLabel,
                    active = selected == null,
                    onClick = { onSelect(null) },
                    markSize = 15.sp,
                    showCheck = true,
                )
            }
            filtered.forEach { entry ->
                ThemedLanguageCard(
                    mark = entry.flag,
                    label = entry.nativeName,
                    active = selected.equals(entry.tag, ignoreCase = true),
                    onClick = { onSelect(entry.tag) },
                    markSize = 15.sp,
                    showCheck = true,
                )
            }
        }
    }
}

private const val DEVICE_LANGUAGE_ICON = "📱"

private fun PaperPaletteId.paletteLabelRes(): Int = when (this) {
    PaperPaletteId.White -> R.string.settings_palette_white
    PaperPaletteId.Beige -> R.string.settings_palette_beige
    PaperPaletteId.Blue -> R.string.settings_palette_blue
    PaperPaletteId.Green -> R.string.settings_palette_green
    PaperPaletteId.Purple -> R.string.settings_palette_purple
    PaperPaletteId.Rose -> R.string.settings_palette_rose
    PaperPaletteId.Teal -> R.string.settings_palette_teal
    PaperPaletteId.Amber -> R.string.settings_palette_amber
}

@Composable
private fun PaletteChoiceGrid(
    selected: PaperPaletteId,
    onPalette: (PaperPaletteId) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns = if (maxWidth >= 520.dp) 8 else if (maxWidth >= 250.dp) 4 else 3
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            PaperPaletteId.entries.chunked(columns).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    row.forEach { id ->
                        val (start, end) = PaperPalettes.swatchGradient(id)
                        PaletteOption(
                            label = stringResource(id.paletteLabelRes()),
                            start = start,
                            end = end,
                            active = id == selected,
                            onClick = { onPalette(id) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(columns - row.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
internal fun PaletteOption(
    label: String,
    start: Color,
    end: Color,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val paper = LocalPaperColors.current
    val night = LocalNightMode.current
    val ring = if (active) MaterialTheme.colorScheme.primary else LuxGold.Line.copy(alpha = if (night) 0.3f else 0.45f)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(50.dp)
                .border(if (active) 2.dp else 1.dp, ring, CircleShape)
                .padding(4.dp)
                .shadow(if (active) 4.dp else 1.dp, CircleShape, clip = false)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(start, end))),
            contentAlignment = Alignment.Center,
        ) {
            if (active) {
                Text(
                    text = "✓",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                )
            }
        }
        Text(
            text = label,
            color = if (active) MaterialTheme.colorScheme.primary else paper.textStrong,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

private const val SectionIconMoon = -1
private const val SectionIconStar = -2

@Composable
private fun SettingsSection(
    title: String,
    icon: Int? = null,
    content: @Composable () -> Unit,
) {
    val paper = LocalPaperColors.current
    Column(
        modifier = Modifier.fillMaxWidth()
            .luxCard(RoundedCornerShape(22.dp), elevation = 4.dp).ornamentTiles(RoundedCornerShape(22.dp))
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.Start,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            when (icon) {
                null -> Unit
                SectionIconMoon -> SectionGlyph { LuxMoonIcon(MaterialTheme.colorScheme.primary) }
                SectionIconStar -> SectionGlyph {
                    val c = MaterialTheme.colorScheme.primary
                    androidx.compose.foundation.Canvas(Modifier.size(18.dp)) {
                        drawPath(starPath(center, size.minDimension / 2, size.minDimension / 2 * 0.6f), c)
                    }
                }
                else -> LuxIconTile(icon, size = 34.dp, iconSize = 18.dp)
            }
            if (icon != null) Spacer(Modifier.size(10.dp))
            Text(
                text = title,
                color = paper.textStrong,
                style = MaterialTheme.typography.titleMedium,
            )
        }
        content()
    }
}

@Composable
private fun SectionGlyph(content: @Composable () -> Unit) {
    Box(
        Modifier.size(34.dp).background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f), RoundedCornerShape(11.dp)),
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
private fun SegmentedTwoOptions(
    firstLabel: String,
    secondLabel: String,
    firstSelected: Boolean,
    onFirst: () -> Unit,
    onSecond: () -> Unit,
    compact: Boolean = false,
) {
    val paper = LocalPaperColors.current
    val night = LocalNightMode.current
    val shape = RoundedCornerShape(50)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.primary.copy(alpha = if (night) 0.14f else 0.07f))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        SegmentedOption(
            label = firstLabel,
            selected = firstSelected,
            onClick = onFirst,

            compact = compact,
            modifier = Modifier.weight(1f),
        )
        SegmentedOption(
            label = secondLabel,
            selected = !firstSelected,
            onClick = onSecond,

            compact = compact,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun SegmentedOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val paper = LocalPaperColors.current
    val shape = RoundedCornerShape(50)
    Text(
        text = label,
        color = if (selected) MaterialTheme.colorScheme.onPrimary else paper.textStrong,
        fontSize = MushafOptionFont,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
        style = TextStyle(
            fontSize = MushafOptionFont,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            lineHeight = MushafOptionLine,
            lineHeightStyle = LineHeightStyle(
                alignment = LineHeightStyle.Alignment.Center,
                trim = LineHeightStyle.Trim.Both,
            ),
            platformStyle = PlatformTextStyle(includeFontPadding = false),
        ),
        modifier = modifier
            .clip(shape)
            .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = if (compact) 8.dp else 10.dp, vertical = if (compact) 6.dp else 8.dp)
            .wrapContentHeight(align = Alignment.CenterVertically),
    )
}

private val MushafOptionFont = 14.sp
private val MushafOptionLine = 20.sp

@Composable
private fun FontSizeSlider(
    size: Float,
    min: Float,
    max: Float,
    onPreview: (Float) -> Unit,
    onCommit: (Float) -> Unit,
) {
    val paper = LocalPaperColors.current
    var local by remember { mutableFloatStateOf(size.coerceIn(min, max)) }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.settings_font_px, EasternArabic.formatDecimal(local)),
            color = paper.textStrong,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
        )
        Slider(
            value = local,
            onValueChange = { raw ->
                local = raw
                onPreview(raw)
            },
            onValueChangeFinished = { onCommit(local) },
            valueRange = min..max,
            colors = SliderDefaults.colors(
                thumbColor = paper.accent,
                activeTrackColor = paper.accent,
                inactiveTrackColor = paper.tone500,
            ),
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(stringResource(R.string.settings_font_small), color = paper.textMuted, fontSize = 14.sp)
            Text(stringResource(R.string.settings_font_large), color = paper.textMuted, fontSize = 14.sp)
        }
        TextMushafSizePreview(sizeSp = local)
    }
}

private const val TEXT_MUSHAF_PREVIEW = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ"

@Composable
private fun TextMushafSizePreview(sizeSp: Float) {
    val paper = LocalPaperColors.current
    val context = LocalContext.current
    val inspection = LocalInspectionMode.current
    val fontManager = remember(context, inspection) {
        if (inspection) {
            null
        } else {
            EntryPointAccessors.fromApplication(
                context.applicationContext,
                SettingsFontEntryPoint::class.java,
            ).qcfFontManager()
        }
    }
    var uthmanicFace by remember(fontManager) {
        mutableStateOf(fontManager?.peekUthmanicTypeface())
    }
    LaunchedEffect(fontManager) {
        if (fontManager != null && uthmanicFace == null) {
            uthmanicFace = fontManager.loadUthmanicTypeface()
        }
    }
    val family = uthmanicFace?.let { FontFamily(it) } ?: FontFamily.Serif
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Text(
            text = TEXT_MUSHAF_PREVIEW,
            color = paper.textStrong,
            fontFamily = family,
            fontSize = sizeSp.sp,
            lineHeight = (sizeSp * 1.75f).sp,
            textAlign = TextAlign.Center,
            style = TextStyle(textDirection = TextDirection.Rtl),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@EntryPoint
@InstallIn(SingletonComponent::class)
interface SettingsFontEntryPoint {
    fun qcfFontManager(): QcfFontManager
}

@Composable
private fun AboutAppDialog(onClose: () -> Unit) {
    val paper = LocalPaperColors.current
    var license by remember { mutableStateOf<Pair<String, String>?>(null) }
    val context = LocalContext.current
    val email = stringResource(R.string.settings_contact_email)
    val githubUrl = stringResource(R.string.settings_about_github_url)
    val privacyUrl = stringResource(R.string.settings_about_privacy_url)
    val displayedVersionName = BuildConfig.VERSION_NAME
    Dialog(onDismissRequest = onClose) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .luxCard(RoundedCornerShape(28.dp), elevation = 14.dp, opaque = true)
                .clip(RoundedCornerShape(28.dp)),
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides uiLayoutDirection()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 12.dp, top = 14.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.settings_about_title),
                    color = paper.textStrong,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(R.string.close),
                    color = paper.textStrong,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.secondaryContainer)
                        .clickable(onClick = onClose)
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                )
            }
            }
            val bodyDirection = uiLayoutDirection()
            val bodyScript = if (bodyDirection == LayoutDirection.Ltr) TextDirection.Ltr else TextDirection.Rtl
            CompositionLocalProvider(LocalLayoutDirection provides bodyDirection) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.Start,
            ) {
                Text(stringResource(R.string.settings_about_p1), color = paper.textPrimary, fontSize = 15.sp, lineHeight = 24.sp, textAlign = TextAlign.Start, style = TextStyle(textDirection = bodyScript))
                Text(stringResource(R.string.settings_about_p2), color = paper.textPrimary, fontSize = 15.sp, lineHeight = 24.sp, textAlign = TextAlign.Start, style = TextStyle(textDirection = bodyScript))
                Text(stringResource(R.string.settings_about_p3), color = paper.textStrong, fontSize = 15.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Start, style = TextStyle(textDirection = bodyScript))
                Text(stringResource(R.string.settings_about_audio_kfgqpc), color = paper.textPrimary, fontSize = 14.sp, lineHeight = 22.sp, textAlign = TextAlign.Start, style = TextStyle(textDirection = bodyScript))
                HorizontalDivider(color = paper.tone500.copy(alpha = 0.45f))
                Text(
                    text = stringResource(R.string.settings_about_open_source_title),
                    color = paper.textStrong,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Start,
                    style = TextStyle(textDirection = bodyScript),
                )
                Text(
                    text = stringResource(R.string.settings_about_open_source_text),
                    color = paper.textPrimary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    textAlign = TextAlign.Start,
                    style = TextStyle(textDirection = bodyScript),
                )
                Text(
                    text = stringResource(R.string.settings_about_github),
                    color = paper.accent,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Start,
                    style = TextStyle(textDirection = bodyScript),
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable {
                            runCatching {
                                context.startActivity(
                                    Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse(githubUrl),
                                    ),
                                )
                            }
                        }
                        .padding(vertical = 4.dp),
                )
                Text(
                    text = stringResource(
                        R.string.settings_app_version,
                        BuildConfig.VERSION_CODE,
                        displayedVersionName,
                    ),
                    color = paper.textStrong,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Start,
                    style = TextStyle(textDirection = bodyScript),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$email")),
                                )
                            }
                        }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(text = "✉️", fontSize = 16.sp)
                    Text(
                        text = stringResource(R.string.settings_about_contact, email),
                        color = paper.accent,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Start,
                        style = TextStyle(textDirection = bodyScript),
                    )
                }
                Text(
                    text = stringResource(R.string.settings_about_privacy),
                    color = paper.accent,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Start,
                    style = TextStyle(textDirection = bodyScript),
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable {
                            runCatching {
                                context.startActivity(
                                    Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse(privacyUrl),
                                    ),
                                )
                            }
                        }
                        .padding(vertical = 4.dp),
                )
                val modelTitle = stringResource(R.string.recitation_license_model)
                val sherpaTitle = stringResource(R.string.recitation_license_sherpa)
                AboutTextLink(modelTitle, bodyScript) { license = modelTitle to RecitationEngines.ZIPFORMER_LICENSE_ASSET }
                AboutTextLink(sherpaTitle, bodyScript) { license = sherpaTitle to RecitationEngines.SHERPA_LICENSE_ASSET }
            }
        }
        }
    }
    license?.let { (title, asset) -> LicenseTextDialog(title, asset) { license = null } }
}

/** Plain clickable text, same look as the privacy-policy / GitHub links. */
@Composable
private fun AboutTextLink(label: String, direction: TextDirection, onClick: () -> Unit) {
    Text(
        text = label,
        color = LocalPaperColors.current.accent,
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.Start,
        style = TextStyle(textDirection = direction),
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
    )
}

/** Low-emphasis row for the guide / about entries at the end of Settings. */
@Composable
internal fun CompactSettingsLink(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val paper = LocalPaperColors.current
    val shape = RoundedCornerShape(10.dp)
    Text(
        text = label,
        color = MaterialTheme.colorScheme.primary,
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.Center,
        style = TextStyle(
            textAlign = TextAlign.Center,
            lineHeightStyle = LineHeightStyle(
                alignment = LineHeightStyle.Alignment.Center,
                trim = LineHeightStyle.Trim.Both,
            ),
            platformStyle = PlatformTextStyle(includeFontPadding = false),
        ),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .luxCard(RoundedCornerShape(18.dp), elevation = 3.dp).ornamentTiles(RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 10.dp)
            .wrapContentHeight(align = Alignment.CenterVertically),
    )
}

@ArabicPreviews
@Composable
private fun SettingsScreenPreview() {
    PreviewTheme {
        SettingsScreenContent(
            settings = UserSettings(nightMode = LocalNightMode.current),
        )
    }
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferences: UserPreferences,
    private val engines: RecitationEngines,
) : ViewModel() {
    val whisperState: StateFlow<ModelState> get() = engines.whisperModels.state
    val zipformerAvailable: Boolean get() = engines.isAvailable(RecitationEngineId.ZIPFORMER)
    val whisperAvailable: Boolean get() = engines.isAvailable(RecitationEngineId.WHISPER)
    val androidSpeechAvailable: Boolean get() = engines.isAvailable(RecitationEngineId.ANDROID)

    fun setRecitationEngine(engine: RecitationEngineId) {
        viewModelScope.launch { preferences.setRecitationEngine(engine) }
    }

    fun downloadWhisper() {
        viewModelScope.launch { engines.whisperModels.download() }
    }

    fun deleteWhisper() {
        engines.whisperModels.delete()
    }

    val readingStats = preferences.readingStats.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        ReadingStats(),
    )

    val settings: StateFlow<UserSettings> = preferences.settings.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        UserSettings(),
    )

    fun setNightMode(night: Boolean) {
        viewModelScope.launch { preferences.setNightModeExplicit(night) }
    }

    fun setFollowSystemTheme(follow: Boolean) {
        viewModelScope.launch { preferences.setFollowSystemTheme(follow) }
    }

    fun setSceneBackground(enabled: Boolean) {
        viewModelScope.launch { preferences.setSceneBackground(enabled) }
    }

    fun setPalette(id: PaperPaletteId) {
        viewModelScope.launch { preferences.setPalette(id) }
    }

    fun setMedinaMode(medina: Boolean) {
        viewModelScope.launch { preferences.setMedinaMode(medina) }
    }

    fun previewMushafFontSize(size: Float) {
        preferences.previewTextSize(size)
    }

    fun setMushafFontSize(size: Float) {
        viewModelScope.launch { preferences.setTextSize(size) }
    }

    fun setLanguage(languageTag: String?) {
        viewModelScope.launch { preferences.setAppLanguage(languageTag) }
    }
}
