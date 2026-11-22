package com.quransunah.app.ui.shell

import androidx.compose.ui.graphics.luminance

import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import android.os.Build
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.core.content.res.ResourcesCompat
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.quransunah.app.R
import com.quransunah.app.core.ArabicRtl
import com.quransunah.app.core.EasternArabic
import com.quransunah.app.core.WirdPlan
import com.quransunah.app.domain.model.PlaybackDomain
import com.quransunah.app.domain.model.PlaybackProgress
import com.quransunah.app.fonts.QcfFontManager
import com.quransunah.app.ui.index.SurahNames
import com.quransunah.app.ui.theme.luxEntrance
import com.quransunah.app.ui.theme.rememberMotionEnabled
import com.quransunah.app.ui.theme.MosqueSceneBackground
import com.quransunah.app.ui.theme.SceneScrim
import com.quransunah.app.ui.theme.LuxCard
import com.quransunah.app.ui.theme.LuxChevron
import com.quransunah.app.ui.theme.LuxIconTile
import com.quransunah.app.ui.theme.ModernMadinahTheme
import com.quransunah.app.widget.calendar.AndroidGlyphMap
import kotlinx.coroutines.delay

private val HomeNavGap = 12.dp
private val HomeCardSpacing = 10.dp
private val HomeMinCardsHeight = 260.dp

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
    savedPlayback: PlaybackProgress = PlaybackProgress(),
    listeningReciterName: String? = null,
    onContinueListening: () -> Unit = onOpenListening,
    dailyAyah: com.quransunah.app.core.DailyAyah? = null,
    onDailyAyah: () -> Unit = {},
    openDailyAyahDialog: Boolean = false,
    onDailyAyahDialogOpened: () -> Unit = {},
    fontManager: QcfFontManager? = null,
    surahNames: Map<Int, String> = emptyMap(),
) {
    var wirdSetupOpen by rememberSaveable { mutableStateOf(false) }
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
    val listeningSurah = savedPlayback.takeIf {
        it.domain == PlaybackDomain.SURAH || it.domain == PlaybackDomain.AYAH
    }?.let {
        val arabic = surahNames[it.surah].orEmpty().ifEmpty {
            stringResource(R.string.surah_fallback, EasternArabic.format(it.surah))
        }
        SurahNames.displayName(
            ArabicRtl.currentTag(LocalContext.current),
            it.surah,
            arabic,
        )
    }

    ModernMadinahTheme {
        val scroll = rememberScrollState()
        val motion = rememberMotionEnabled()
        BoxWithConstraints(modifier) {
            val density = LocalDensity.current
            var headerHeight by remember { mutableStateOf(0) }
            val statusInset = WindowInsets.statusBars.getTop(density)
            val navigationInset = WindowInsets.navigationBars.getBottom(density)
            val sceneRect = com.quransunah.app.ui.theme.sceneImageRect(
                constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat(), 0.20f,
            )
            // The book's fold/stand is at 84% of the source scene height.
            val bookY = sceneRect.top + sceneRect.height * 0.84f
            val contentBottom = constraints.maxHeight - navigationInset -
                with(density) { (BottomNavBarHeight + HomeNavGap).toPx() }
            val columnHeight = with(density) { contentBottom.toDp() }
            val availableBelowHeader = (contentBottom - statusInset - headerHeight).coerceAtLeast(0f)
            val desiredGap = (bookY - statusInset - headerHeight).coerceAtLeast(0f)
            val minCards = with(density) { HomeMinCardsHeight.toPx() }
            val canFit = availableBelowHeader >= minCards
            val sceneGap = with(density) {
                if (!canFit) 0.dp
                else desiredGap.coerceAtMost((availableBelowHeader - minCards).coerceAtLeast(0f)).toDp()
            }
            MosqueSceneBackground(
                Modifier.matchParentSize(),
                scrim = SceneScrim.Home,
                anchorY = 0.20f,
                parallax = { if (motion) scroll.value.toFloat() else 0f },
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(columnHeight)
                    .statusBarsPadding()
                    .then(if (!canFit) Modifier.verticalScroll(scroll) else Modifier),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    Modifier
                        .widthIn(max = 640.dp)
                        .fillMaxWidth()
                        .then(if (canFit) Modifier.fillMaxHeight() else Modifier)
                        .padding(horizontal = 16.dp),
                ) {
                    HomeHeader(
                        onOpenSearch,
                        onOpenSavedPlaces,
                        onOpenSettings,
                        night,
                        onThemeToggle,
                        Modifier.onGloballyPositioned { headerHeight = it.size.height }.luxEntrance(0),
                    )
                    Spacer(Modifier.height(sceneGap))
                    Column(
                        modifier = if (canFit) Modifier.weight(1f) else Modifier.fillMaxWidth(),
                        verticalArrangement = if (canFit) Arrangement.SpaceBetween else Arrangement.spacedBy(HomeCardSpacing),
                    ) {
                        Box(Modifier.luxEntrance(1)) {
                            ContinueReadingCard(
                                position = position,
                                page = currentPage,
                                listeningSurah = listeningSurah,
                                listeningReciter = listeningReciterName,
                                onOpenReading = onOpenReading,
                                onContinueListening = onContinueListening,
                            )
                        }
                        Box(Modifier.luxEntrance(2)) {
                            WirdCard(
                                state = wirdPlan,
                                compact = true,
                                todayEpochDay = todayEpochDay,
                                onStartReading = onStartWird,
                                onOpenSetup = { wirdSetupOpen = true },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        Box(Modifier.fillMaxWidth().luxEntrance(3)) {
                            DailyAyahCard(
                                ayah = dailyAyah,
                                fontManager = fontManager,
                                onOpenInMushaf = onDailyAyah,
                                openDialogRequest = openDailyAyahDialog,
                                onDialogRequestHandled = onDailyAyahDialogOpened,
                                modifier = Modifier.fillMaxWidth(),
                            )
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
private fun HomeHeader(onSearch: () -> Unit, onOpenSavedPlaces: () -> Unit, onSettings: () -> Unit, night: Boolean, onThemeToggle: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    // Time-of-day greeting from the device clock only (no new data).
    val hour by produceState(java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)) {
        while (true) {
            value = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
            delay(60_000L)
        }
    }
    val morning = hour in 4..11
    val buttonBorder = com.quransunah.app.ui.theme.LuxGold.Line.copy(alpha = if (night) 0.26f else 0.40f)
    // Greeting and subtitle sit on the scene: push them to >= 4.5:1 for every palette (t249u).
    val paperBg = com.quransunah.app.ui.theme.LocalPaperColors.current.pageBackground
    val softText = remember(colors.onSurfaceVariant, night, paperBg) {
        if (night) androidx.compose.ui.graphics.Color.White
        else contrastingTint(colors.onSurfaceVariant, androidx.compose.ui.graphics.Color.Black, paperBg, start = 0.25f, minRatio = 6f)
    }
    val nightGlow = 0.70f
    val headerShadow = glyphShadow(textIsLight = night, alpha = if (night) nightGlow else 0.60f)
    Column(modifier.fillMaxWidth().padding(top = 10.dp)) {
        // Shared top-bar order (RTL): search, day/night … flexible (greeting) … saved places, settings.
        Box(Modifier.fillMaxWidth().height(56.dp)) {
            Row(
                Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(TopBarGroupSpacing),
            ) {
                TopBarIconButton(R.drawable.ic_search, stringResource(R.string.search_title), onSearch, tint = colors.primary, background = colors.surface, border = buttonBorder)
                ThemeToggleButton(
                    night = night,
                    onToggle = onThemeToggle,
                    tint = colors.primary,
                    background = colors.surface,
                    border = buttonBorder,
                )
                Spacer(Modifier.weight(1f))
                TopBarIconButton(
                    R.drawable.ic_bookmark,
                    stringResource(R.string.home_saved_places),
                    onOpenSavedPlaces,
                    tint = colors.primary,
                    background = colors.surface,
                    border = buttonBorder,
                    size = 48.dp,
                )
                SettingsGearButton(onSettings, tint = colors.primary, background = colors.surface, border = buttonBorder)
            }
            Box(
                Modifier.align(Alignment.Center).fillMaxWidth().padding(horizontal = 104.dp).height(48.dp),
                contentAlignment = Alignment.Center,
            ) {
                DecorativeGreetingGlyph(
                    if (morning) AndroidGlyphMap.GoodMorning else AndroidGlyphMap.GoodEvening,
                    color = softText,
                    shadow = headerShadow,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        HomeCalligraphicTitle(night)
        Text(
            stringResource(R.string.madinah_home_subtitle),
            color = softText,
            style = MaterialTheme.typography.bodyMedium.copy(shadow = headerShadow),
        )
    }
}

@Composable
private fun DecorativeGreetingGlyph(
    text: String,
    color: Color,
    shadow: androidx.compose.ui.graphics.Shadow,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val typeface = remember(context) {
        ResourcesCompat.getFont(context, R.font.quran_calendar_elgharib)
    }

    Canvas(modifier) {
        val face = typeface ?: return@Canvas
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            isSubpixelText = true
            this.typeface = face
            textSize = 1000f
        }
        val bounds = android.graphics.Rect()
        paint.getTextBounds(text, 0, text.length, bounds)
        val advance = paint.measureText(text)
        if (bounds.height() <= 0 || advance <= 0f || size.width <= 0f || size.height <= 0f) {
            return@Canvas
        }

        // Scale from the glyph's tight visible bounds, not its font metrics. The
        // 36dp target is 75% of the circular header-button diameter; width is the real
        // space between the two fixed button groups after the existing padding.
        val targetHeight = minOf(36.dp.toPx(), size.height)
        val scale = minOf(targetHeight / bounds.height().toFloat(), size.width / advance)
        val centerX = size.width / 2f
        val centerY = size.height / 2f
        val nativeCanvas = drawContext.canvas.nativeCanvas
        nativeCanvas.save()
        nativeCanvas.scale(scale, scale, centerX, centerY)
        paint.color = color.toArgb()
        paint.setShadowLayer(
            shadow.blurRadius / scale,
            shadow.offset.x / scale,
            shadow.offset.y / scale,
            shadow.color.toArgb(),
        )
        val x = centerX - advance / 2f
        val baseline = centerY - (bounds.top + bounds.bottom) / 2f
        nativeCanvas.drawText(text, x, baseline, paint)
        nativeCanvas.restore()
    }
}

@Composable
private fun ContinueReadingCard(
    position: String?,
    page: Int,
    listeningSurah: String?,
    listeningReciter: String?,
    onOpenReading: () -> Unit,
    onContinueListening: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    LuxCard(Modifier.fillMaxWidth(), onClick = onOpenReading, elevation = 8.dp, ornament = true) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(
                Modifier.fillMaxWidth(),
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
                Box(
                    Modifier.size(46.dp).clip(CircleShape).background(colors.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    LuxChevron(color = colors.onPrimary, size = 22.dp)
                }
            }
            if (listeningSurah != null) {
                val listenLabel = stringResource(R.string.continue_listening, listeningSurah)
                val detail = listOfNotNull(listeningSurah, listeningReciter?.takeIf { it.isNotBlank() })
                    .joinToString(" · ")
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onContinueListening)
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LuxIconTile(R.drawable.ic_headset, size = 36.dp, iconSize = 18.dp)
                    Spacer(Modifier.size(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.home_continue_listening),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onSurfaceVariant,
                        )
                        Text(
                            detail,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Box(
                        Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(colors.primary)
                            .clickable(role = Role.Button, onClick = onContinueListening)
                            .semantics { contentDescription = listenLabel },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_play_arrow),
                            contentDescription = null,
                            tint = colors.onPrimary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeCalligraphicTitle(night: Boolean) {
    val accentDark = com.quransunah.app.ui.theme.PaperPalettes.swatchGradient(
        com.quransunah.app.ui.theme.LocalPaperPaletteId.current,
    ).first
    // Follows the palette: its deep accent by day, a lighter tint of the same accent at night,
    // pushed until it clears large-text contrast (>= 4:1, above WCAG's 3:1) against the paper.
    val paper = com.quransunah.app.ui.theme.LocalPaperColors.current
    val ink = remember(accentDark, night, paper.pageBackground) {
        if (night) androidx.compose.ui.graphics.Color.White
        else contrastingTint(accentDark, androidx.compose.ui.graphics.Color.Black, paper.pageBackground, start = 0f)
    }
    CalligraphyTitle(
        tint = ink,
        glow = true,
        textIsLight = night,
        glowAlpha = if (night) 0.70f else 0.60f,
        modifier = Modifier
            // ~55 % of the former size (t257u) so Home fits on one screen; splash keeps its own size.
            .padding(vertical = 2.dp)
            .fillMaxWidth(0.51f)
            .widthIn(max = 165.dp),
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
    glow: Boolean = false,
    textIsLight: Boolean = false,
    glowAlpha: Float = 0.60f,
) {
    val label = stringResource(R.string.home_title)
    val painter = androidx.compose.ui.res.painterResource(R.drawable.title_quran_kareem)
    val intrinsic = painter.intrinsicSize
    val aspect = if (intrinsic.width > 0f && intrinsic.height > 0f) intrinsic.width / intrinsic.height else CalligraphyTitleAspect
    val sharp: @Composable (Modifier, String?) -> Unit = { mod, desc ->
        androidx.compose.foundation.Image(
            painter = painter,
            contentDescription = desc,
            colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(tint),
            contentScale = androidx.compose.ui.layout.ContentScale.Fit,
            modifier = mod,
        )
    }
    if (!glow) {
        sharp(modifier.then(Modifier.aspectRatio(aspect)), label)
        return
    }
    val glowColor = glyphGlowColor(textIsLight, glowAlpha)
    Box(modifier.then(Modifier.aspectRatio(aspect))) {
        if (Build.VERSION.SDK_INT >= 31) {
            androidx.compose.foundation.Image(
                painter = painter,
                contentDescription = null,
                colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(glowColor),
                contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(10.dp, edgeTreatment = BlurredEdgeTreatment.Unbounded),
            )
        } else {
            val offsets = listOf(
                -3 to 0, 3 to 0, 0 to -3, 0 to 3,
                -2 to -2, 2 to -2, -2 to 2, 2 to 2,
            )
            offsets.forEach { (dx, dy) ->
                androidx.compose.foundation.Image(
                    painter = painter,
                    contentDescription = null,
                    colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(glowColor.copy(alpha = glowColor.alpha * 0.45f)),
                    contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().offset(dx.dp, dy.dp),
                )
            }
        }
        sharp(Modifier.fillMaxSize(), label)
    }
}

/** Mixes [base] toward [target] from [start] until it reaches [minRatio] contrast with [background]. */
internal fun contrastingTint(
    base: androidx.compose.ui.graphics.Color,
    target: androidx.compose.ui.graphics.Color,
    background: androidx.compose.ui.graphics.Color,
    start: Float,
    minRatio: Float = 4f,
): androidx.compose.ui.graphics.Color {
    fun ratio(a: androidx.compose.ui.graphics.Color, b: androidx.compose.ui.graphics.Color): Float {
        val la = a.luminance() + 0.05f
        val lb = b.luminance() + 0.05f
        return if (la > lb) la / lb else lb / la
    }
    var t = start
    var c = androidx.compose.ui.graphics.lerp(base, target, t)
    while (ratio(c, background) < minRatio && t < 0.95f) {
        t += 0.05f
        c = androidx.compose.ui.graphics.lerp(base, target, t)
    }
    return c
}
