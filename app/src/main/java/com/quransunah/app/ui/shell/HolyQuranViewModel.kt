package com.quransunah.app.ui.shell

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quransunah.app.core.AppConstants
import com.quransunah.app.core.SurahAyahCounts
import com.quransunah.app.data.prefs.UserPreferences
import com.quransunah.app.data.prefs.UserSettings
import com.quransunah.app.domain.model.AyahRef
import com.quransunah.app.domain.model.AyahSearchHit
import com.quransunah.app.domain.model.IndexJump
import com.quransunah.app.domain.model.MushafPage
import com.quransunah.app.domain.repository.TranslationRepository
import com.quransunah.app.domain.model.PlaybackDomain
import com.quransunah.app.domain.model.PlaybackSnapshot
import com.quransunah.app.domain.model.ReadingBookmark
import com.quransunah.app.domain.repository.AudioPlayerRepository
import com.quransunah.app.domain.repository.MushafRepository
import com.quransunah.app.domain.model.SurahInfo
import com.quransunah.app.fonts.QcfFontManager
import com.quransunah.app.hydration.HydrationGate
import com.quransunah.app.hydration.HydrationState
import com.quransunah.app.ui.index.QuranIndexTab
import com.quransunah.app.ui.mushaf.MeaningSlot
import com.quransunah.app.ui.mushaf.WordRecord
import com.quransunah.app.ui.mushaf.meaningDisplayGlyphs
import com.quransunah.app.ui.mushaf.meaningReadingOrder
import com.quransunah.app.ui.mushaf.toWordRecord
import com.quransunah.app.ui.theme.PaperPaletteId
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppTab(val route: String) {
    Home("home"),
    Reading("reading"),
    Listening("listening"),
    Training("training"),
    ;

    companion object {
        fun fromStored(route: String): AppTab = when (route) {
            Home.route -> Home
            Listening.route, "audio" -> Listening
            Training.route -> Training
            else -> Reading
        }
    }
}

enum class ShellPicker {
    None,
    Index,
    LastPosition,
    Progress,
    TrainingHistory,
    Settings,
}

enum class StudyOverlay {
    None,
    Meaning,
    WordSheet,
}

data class ReadingHighlight(
    val wordId: Int? = null,
    val ayah: AyahRef? = null,
)

/** One block of the current Mushaf page in reading order. */
sealed class MeaningEntry {
    data class Surah(val number: Int) : MeaningEntry()
    data object Bismillah : MeaningEntry()
    data class Ayah(
        val surah: Int,
        val ayah: Int,
        /** Unicode Hafs text with tashkeel. Glyphs stay display-only. */
        val arabic: String,
        val glyphs: List<String>,
        val markerGlyph: String,
        val translation: String?,
    ) : MeaningEntry()
}

@HiltViewModel
class HolyQuranViewModel @Inject constructor(
    private val hydrationGate: HydrationGate,
    private val preferences: UserPreferences,
    private val mushafRepository: MushafRepository,
    private val translationRepository: TranslationRepository,
    val audioPlayer: AudioPlayerRepository,
    val fontManager: QcfFontManager,
    private val bookmarks: com.quransunah.app.domain.repository.BookmarkRepository,
) : ViewModel() {

    private val _headerQuarter = MutableStateFlow<List<com.quransunah.app.domain.model.DivisionInfo>>(emptyList())
    val headerQuarters = _headerQuarter.asStateFlow()

    val hydration: StateFlow<HydrationState> = hydrationGate.state
    val playback: StateFlow<PlaybackSnapshot> = audioPlayer.snapshot
    /** System dark theme, reported by the UI; used only when "follow system" is on. */
    private val systemDark = MutableStateFlow(false)
    fun onSystemDarkChanged(dark: Boolean) { systemDark.value = dark }

    val settings: StateFlow<UserSettings> = combine(preferences.settings, systemDark) { stored, dark ->
        if (stored.followSystemTheme) stored.copy(nightMode = dark) else stored
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        UserSettings(),
    )

    /**
     * Null until DataStore emits, so a returning user does not see the guide
     * flash from the default [UserSettings.onboardingDone] value.
     */
    val onboardingDone: StateFlow<Boolean?> = preferences.settings
        .map { it.onboardingDone }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /**
     * One post-onboarding permission sequence per ViewModel, so rotation does not
     * open the system dialogs again. Reset only when the ViewModel is cleared.
     */
    var postOnboardingPromptsDispatched: Boolean = false
    var postOnboardingPermissionRequestOpen: Boolean = false
    var postOnboardingBatteryPromptPending: Boolean = false
    val textSizeSp: StateFlow<Float> = preferences.textSizeSp.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        AppConstants.TEXT_MUSHAF_DEFAULT_SP,
    )

    val lastSeenVersion = preferences.lastSeenVersion.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    fun markVersionSeen() { viewModelScope.launch { preferences.markVersionSeen(com.quransunah.app.BuildConfig.VERSION_CODE) } }
    val dailyAyah = kotlinx.coroutines.flow.flow<com.quransunah.app.core.DailyAyah?> {
        var previous: Long? = null
        while (kotlinx.coroutines.currentCoroutineContext().isActive) {
            val day = com.quransunah.app.core.localEpochDay()
            if (day != previous) {
                hydration.first { it is HydrationState.Ready }
                val value = runCatching { withContext(Dispatchers.IO) {
                    loadHomeDailyAyah(day)
                } }.getOrNull()
                emit(value)
                if (value != null) previous = day
            }
            delay(60_000)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    private val _bookmarkEvents = kotlinx.coroutines.flow.MutableSharedFlow<Int>(extraBufferCapacity = 1)
    val bookmarkEvents = _bookmarkEvents.asSharedFlow()

    val savedPlayback = preferences.playbackProgress.stateIn(viewModelScope, SharingStarted.Eagerly, com.quransunah.app.domain.model.PlaybackProgress())
    val readingStats = preferences.readingStats.stateIn(viewModelScope, SharingStarted.Eagerly, com.quransunah.app.core.ReadingStats())
    private val _searchWordId = MutableStateFlow<Int?>(null)
    private var searchHighlightJob: Job? = null

    private suspend fun loadHomeDailyAyah(day: Long): com.quransunah.app.core.DailyAyah {
        val ref = com.quransunah.app.core.dailyAyahRef(day)
        val words = mushafRepository.getAyahWords(ref.surah, ref.ayah).sortedBy { it.wordIndex }
        val bodyText = words.filterNot { it.isAyahMarker }.joinToString(" ") { it.textHafs }
        val glyphWords = words.map { it.textLigature }.filter { it.isNotBlank() }
        val surahName = mushafRepository.getSurahs().firstOrNull { it.number == ref.surah }?.nameArabic.orEmpty()
        return com.quransunah.app.core.DailyAyah(
            ref,
            bodyText,
            glyphWords.joinToString(""),
            glyphWords,
            surahName,
            mushafRepository.getPageForAyah(ref.surah, ref.ayah),
            day,
        )
    }

    fun openLastReading() {
        viewModelScope.launch { jumpToPageNumber(preferences.settings.first().lastPage) }
    }

    fun continueListening() {
        val progress = savedPlayback.value
        if (progress.domain != PlaybackDomain.SURAH && progress.domain != PlaybackDomain.AYAH) return
        viewModelScope.launch {
            if (progress.domain == PlaybackDomain.SURAH) {
                val reciter = progress.reciterId?.toIntOrNull() ?: settings.value.lastReciterId
                preferences.setLastReciterId(reciter)
                preferences.setLastListeningSurah(progress.surah)
                selectTab(AppTab.Listening)
            } else {
                jumpToAyah(progress.surah, progress.ayah.coerceAtLeast(1),
                    mushafRepository.getPageForAyah(progress.surah, progress.ayah.coerceAtLeast(1)))
            }
            val current = playback.value
            val same = current.domain == progress.domain && current.surah == progress.surah &&
                (progress.domain != PlaybackDomain.SURAH || current.moshafId == progress.moshafId) &&
                (progress.domain != PlaybackDomain.AYAH || current.reciterId == progress.reciterId && current.ayah == progress.ayah)
            if (same && current.durationMs > 0) { audioPlayer.resume(); return@launch }
            val result = when (progress.domain) {
                PlaybackDomain.SURAH -> audioPlayer.playSurah(
                    progress.reciterId?.toIntOrNull() ?: settings.value.lastReciterId,
                    progress.moshafId ?: return@launch, progress.surah,
                    startAyah = if (progress.positionMs > 0) 1 else progress.ayah.coerceAtLeast(1))
                PlaybackDomain.AYAH -> audioPlayer.playAyah(progress.reciterId ?: settings.value.lastAyahReciterId,
                    progress.surah, progress.ayah.coerceAtLeast(1))
                else -> return@launch
            }
            if (result.isSuccess) audioPlayer.seekTo(progress.positionMs)
        }
    }

    val wirdPlan: StateFlow<com.quransunah.app.core.WirdPlan.State?> = preferences.wirdPlan
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun todayEpochDay(): Long {
        val now = System.currentTimeMillis()
        return (now + java.util.TimeZone.getDefault().getOffset(now)) / 86_400_000L
    }

    fun startWirdPlan(days: Int) {
        viewModelScope.launch { preferences.startWirdPlan(days, todayEpochDay()) }
    }

    fun clearWirdPlan() {
        viewModelScope.launch { preferences.clearWirdPlan() }
    }

    fun openTodayWird() {
        val range = wirdPlan.value?.current ?: return
        jumpToIndexPage(IndexJump(pageNumber = range.first))
    }

    /** Ticks off today's wird when the reader reaches its last page in the Mushaf. */
    private fun checkWirdProgress(page: Int) {
        if (_tab.value != AppTab.Reading) return
        val plan = wirdPlan.value ?: return
        val next = com.quransunah.app.core.WirdPlan.completedAfterVisit(plan, page)
        if (next != plan.completed) {
            viewModelScope.launch { preferences.setWirdCompleted(next) }
        }
    }

    private val _currentPage = MutableStateFlow(1)
    val currentPage: StateFlow<Int> = _currentPage.asStateFlow()

    private val _pageCache = MutableStateFlow<Map<Int, MushafPage>>(emptyMap())
    val pageCache: StateFlow<Map<Int, MushafPage>> = _pageCache.asStateFlow()

    private val _page = MutableStateFlow<MushafPage?>(null)
    val page: StateFlow<MushafPage?> = _page.asStateFlow()

    private val _meaningsByPage = MutableStateFlow<Map<Int, List<MeaningEntry>>>(emptyMap())
    val meaningsByPage: StateFlow<Map<Int, List<MeaningEntry>>> = _meaningsByPage.asStateFlow()

    private val meaningsJobs = mutableMapOf<Int, Job>()
    private var meaningsLocale: String? = null

    private val _selectedWord = MutableStateFlow<WordRecord?>(null)
    val selectedWord: StateFlow<WordRecord?> = _selectedWord.asStateFlow()

    private val _overlay = MutableStateFlow(StudyOverlay.None)
    val overlay: StateFlow<StudyOverlay> = _overlay.asStateFlow()

    private val _searchOpen = MutableStateFlow(false)
    val searchOpen: StateFlow<Boolean> = _searchOpen.asStateFlow()

    private val _jumpHighlight = MutableStateFlow<AyahRef?>(null)
    val jumpHighlight: StateFlow<AyahRef?> = _jumpHighlight.asStateFlow()

    /**
     * Highlight used by the mushaf pager. Distinct from [playback] so 250ms
     * position ticks do not redraw every Medina page.
     */
    val mushafHighlight: StateFlow<ReadingHighlight> = combine(
        playback,
        _jumpHighlight,
        _selectedWord,
        _overlay,
        _searchWordId,
    ) { snap, jump, word, overlay, searchWord ->
        highlightFrom(snap, jump, word, overlay).let { if (searchWord != null && jump != null) it.copy(wordId = searchWord) else it }
    }.distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, ReadingHighlight())

    private val _pendingPagerPage = MutableStateFlow<Int?>(null)
    val pendingPagerPage: StateFlow<Int?> = _pendingPagerPage.asStateFlow()

    private val _chromeVisible = MutableStateFlow(true)
    val chromeVisible: StateFlow<Boolean> = _chromeVisible.asStateFlow()

    private val _surahsByNumber = MutableStateFlow<Map<Int, SurahInfo>>(emptyMap())
    val surahsByNumber: StateFlow<Map<Int, SurahInfo>> = _surahsByNumber.asStateFlow()

    private val _tab = MutableStateFlow(AppTab.Home)
    val tab: StateFlow<AppTab> = _tab.asStateFlow()

    private val _picker = MutableStateFlow(ShellPicker.None)
    val picker: StateFlow<ShellPicker> = _picker.asStateFlow()

    private val _indexTab = MutableStateFlow(QuranIndexTab.Surah)
    val indexTab: StateFlow<QuranIndexTab> = _indexTab.asStateFlow()

    private var highlightJob: Job? = null
    private val pageLoadJobs = HashMap<Int, Job>()
    private var followAudio = true
    private var lastPlaybackSessionKey: String? = null
    private var lastFollowedAyahKey: String? = null

    init {
        viewModelScope.launch {
            val restored = preferences.settings.first()
            _currentPage.value = restored.lastPage
            launch(Dispatchers.IO) {
                runCatching {
                    fontManager.ensureMaps()
                    fontManager.loadPageTypeface(_currentPage.value)
                    fontManager.loadSurahTitleTypeface()
                }
            }
            runCatching { hydrationGate.hydrate() }
            if (hydration.value is HydrationState.Ready) {
                ensurePage(_currentPage.value)
                ensurePage(_currentPage.value - 1)
                ensurePage(_currentPage.value + 1)
                audioPlayer.warmup()
                launch(Dispatchers.IO) {
                    loadChromeCatalog()
                }
            }
        }
        viewModelScope.launch {
            audioPlayer.snapshot.collect { snapshot -> followPlaybackIfNeeded(snapshot) }
        }
    }

    fun retryHydration() {
        viewModelScope.launch {
            runCatching { hydrationGate.retry() }
            if (hydration.value is HydrationState.Ready) {
                ensurePage(_currentPage.value)
                launch(Dispatchers.IO) {
                    loadChromeCatalog()
                }
            }
        }
    }

    fun selectTab(tab: AppTab) {
        val previousTab = _tab.value
        _tab.value = tab
        closePicker()
        if (tab == AppTab.Listening || tab == AppTab.Training) {
            _chromeVisible.value = true
        }
        if (tab != AppTab.Reading) {
            closeStudyOverlays()
        }
        if (tab != AppTab.Home) {
            viewModelScope.launch { preferences.setLastTab(tab.route) }
        }
        if (tab == AppTab.Reading) {
            lastFollowedAyahKey = null
            if (previousTab != AppTab.Training) {
                followPlaybackIfNeeded(playback.value)
            } else {
                followAudio = false
            }
        }
    }

    fun openIndexPicker(tab: QuranIndexTab = QuranIndexTab.Surah) {
        _searchOpen.value = false
        closeStudyOverlays()
        _tab.value = AppTab.Reading
        _chromeVisible.value = true
        _indexTab.value = tab
        _picker.value = ShellPicker.Index
        viewModelScope.launch { preferences.setLastTab(AppTab.Reading.route) }
    }

    fun jumpToIndexPage(jump: IndexJump) {
        followAudio = false
        closeSearch()
        closePicker()
        closeStudyOverlays()
        _tab.value = AppTab.Reading
        _chromeVisible.value = true
        val clamped = jump.pageNumber.coerceIn(1, AppConstants.TOTAL_PAGES)
        val cached = _pageCache.value[clamped]
        if (cached != null) {
            _page.value = cached
            _currentPage.value = clamped
            _pendingPagerPage.value = clamped
            viewModelScope.launch(Dispatchers.Default) {
                preferences.setLastPage(clamped)
                ensurePage(clamped)
                ensurePage(clamped - 1)
                ensurePage(clamped + 1)
                ensurePage(clamped - 2)
                ensurePage(clamped + 2)
                prunePageCache(clamped)
            }
        } else {
            viewModelScope.launch(Dispatchers.Default) {
                launch(Dispatchers.IO) {
                    runCatching { fontManager.loadPageTypeface(clamped) }
                }
                ensurePage(clamped)
                _currentPage.value = clamped
                _pendingPagerPage.value = clamped
                preferences.setLastPage(clamped)
                ensurePage(clamped - 1)
                ensurePage(clamped + 1)
                prunePageCache(clamped)
            }
        }
        if (jump.hasAyah) {
            val ref = AyahRef(jump.surah, jump.ayah)
            _jumpHighlight.value = ref
            highlightJob?.cancel()
            highlightJob = viewModelScope.launch {
                delay(AppConstants.AYAH_JUMP_HIGHLIGHT_MS)
                if (_jumpHighlight.value == ref) {
                    _jumpHighlight.value = null
                }
            }
        }
        viewModelScope.launch { preferences.setLastTab(AppTab.Reading.route) }
    }

    fun openLastPositionPicker() {
        _searchOpen.value = false
        _picker.value = ShellPicker.LastPosition
    }

    internal fun openTrainingPicker(picker: ShellPicker) {
        require(picker == ShellPicker.Progress || picker == ShellPicker.TrainingHistory)
        _picker.value = picker
    }

    fun openSettingsPicker() {
        _searchOpen.value = false
        _picker.value = ShellPicker.Settings
    }

    fun markReadingHintDone() {
        viewModelScope.launch { preferences.setReadingHintDone() }
    }

    fun completeOnboarding() {
        viewModelScope.launch { preferences.setOnboardingDone(true) }
    }

    fun closePicker() {
        _picker.value = ShellPicker.None
    }

    fun toggleChrome() {
        if (_tab.value == AppTab.Listening) return
        if (_overlay.value != StudyOverlay.None) {
            closeStudyOverlays()
            return
        }
        _chromeVisible.value = !_chromeVisible.value
    }

    fun goToPage(pageNumber: Int) {
        val clamped = pageNumber.coerceIn(1, AppConstants.TOTAL_PAGES)
        _currentPage.value = clamped
        checkWirdProgress(clamped)
        val cached = _pageCache.value[clamped]
        if (cached != null) _page.value = cached
        viewModelScope.launch(Dispatchers.Default) {
            preferences.setLastPage(clamped)
            ensurePage(clamped)
            ensurePage(clamped - 1)
            ensurePage(clamped + 1)
            prunePageCache(clamped)
        }
    }

    fun ensurePageLoaded(pageNumber: Int) {
        val clamped = pageNumber.coerceIn(1, AppConstants.TOTAL_PAGES)
        if (_pageCache.value.containsKey(clamped)) return
        if (pageLoadJobs[clamped]?.isActive == true) return
        pageLoadJobs[clamped] = viewModelScope.launch(Dispatchers.Default) {
            ensurePage(clamped)
        }.also { job ->
            job.invokeOnCompletion { pageLoadJobs.remove(clamped) }
        }
    }

    fun consumePendingPagerPage() {
        _pendingPagerPage.value = null
    }

    fun onUserPagerSettled(pageNumber: Int) {
        if (_pendingPagerPage.value != null) return
        val clamped = pageNumber.coerceIn(1, AppConstants.TOTAL_PAGES)
        if (clamped != _currentPage.value) {
            followAudio = false
        }
        goToPage(clamped)
    }

    fun setTranslationLanguage(languageTag: String) {
        viewModelScope.launch {
            preferences.setTranslationLanguage(languageTag)
        }
    }

    /**
     * Loads translations for the ayahs that appear on [page].
     * The mushaf page number stays the shared position.
     */
    fun loadPageMeanings(page: MushafPage, locale: String) {
        if (meaningsLocale != locale) {
            meaningsLocale = locale
            meaningsJobs.values.forEach { it.cancel() }
            meaningsJobs.clear()
            _meaningsByPage.value = emptyMap()
        }
        val requested = page.pageNumber
        if (_meaningsByPage.value.containsKey(requested)) return
        if (meaningsJobs[requested]?.isActive == true) return
        meaningsJobs[requested] = viewModelScope.launch(Dispatchers.IO) {
            val rows = meaningReadingOrder(page.lines).map { slot ->
                when (slot) {
                    is MeaningSlot.Surah -> MeaningEntry.Surah(slot.number)
                    MeaningSlot.Bismillah -> MeaningEntry.Bismillah
                    is MeaningSlot.Ayah -> {
                        val words = runCatching {
                            mushafRepository.getAyahWords(slot.surah, slot.ayah)
                        }.getOrDefault(emptyList())
                        val ordered = words.sortedBy { it.wordIndex }
                        val records = ordered.map { it.toWordRecord() }
                        val painted = meaningDisplayGlyphs(records) { word ->
                            fontManager.displayText(word, requested)
                        }
                        val arabic = ordered
                            .filter { !it.isAyahMarker }
                            .joinToString(" ") { it.textHafs.trim() }
                            .replace(Regex("\\s+"), " ")
                            .trim()
                        MeaningEntry.Ayah(
                            surah = slot.surah,
                            ayah = slot.ayah,
                            arabic = arabic,
                            glyphs = painted.glyphs,
                            markerGlyph = painted.marker,
                            translation = translationRepository.getAyahTranslation(locale, slot.surah, slot.ayah),
                        )
                    }
                }
            }
            if (!isActive || meaningsLocale != locale) return@launch
            _meaningsByPage.update { current ->
                (current + (requested to rows)).filterKeys { kotlin.math.abs(it - requested) <= 3 }
            }
        }
    }

    fun openSearch() {
        _searchOpen.value = true
    }

    fun closeSearch() {
        _searchOpen.value = false
    }

    fun onWordShortTap(word: WordRecord) {
        if (word.meaning.isNullOrBlank()) return
        closePicker()
        _selectedWord.value = word
        _overlay.value = StudyOverlay.Meaning
    }

    fun onMushafWordTap(word: WordRecord) {
        // Word pronunciation is a WordSheet action only. A leftover WORD
        // playback domain must never turn page taps into playWord/seekToWord.
        if (!word.meaning.isNullOrBlank()) {
            onWordShortTap(word)
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val meaning = runCatching { mushafRepository.meaningForWord(word.id) }.getOrNull()
            if (!meaning.isNullOrBlank()) {
                onWordShortTap(word.copy(meaning = meaning))
            } else {
                toggleChrome()
            }
        }
    }

    fun startFollowingPlayback() {
        followAudio = true
        lastFollowedAyahKey = null
        followPlaybackIfNeeded(playback.value)
    }

    fun skipPlaybackVerse(delta: Int) {
        val snap = playback.value
        if (snap.domain != PlaybackDomain.SURAH && snap.domain != PlaybackDomain.AYAH) return
        val surah = snap.surah ?: return
        val ayah = snap.ayah?.takeIf { it > 0 } ?: 1
        val target = if (delta > 0) {
            SurahAyahCounts.next(surah, ayah)
        } else {
            SurahAyahCounts.previous(surah, ayah)
        } ?: return
        followAudio = true
        lastFollowedAyahKey = null
        viewModelScope.launch { audioPlayer.seekToAyah(target.first, target.second) }
    }

    fun onWordLongPress(word: WordRecord) {
        if (word.isAyahMarker) {
            viewModelScope.launch {
                val saved = runCatching {
                    withContext(Dispatchers.IO) {
                        val words = mushafRepository.getAyahWords(word.surah, word.ayah).filterNot { it.isAyahMarker }.sortedBy { it.wordIndex }
                        val first = words.firstOrNull() ?: error("No ayah words")
                        bookmarks.save(ReadingBookmark(ReadingBookmark.idFor(word.surah, word.ayah), word.surah, word.ayah,
                            mushafRepository.getPageForAyah(word.surah, word.ayah), first.id, first.wordIndex,
                            words.joinToString(" ") { it.textHafs }, System.currentTimeMillis()))
                    }
                }
                _bookmarkEvents.emit(if (saved.isSuccess) com.quransunah.app.R.string.bookmark_saved_hint else com.quransunah.app.R.string.bookmark_save_failed)
            }
            return
        }
        closePicker()
        _selectedWord.value = word
        _overlay.value = StudyOverlay.WordSheet
        _chromeVisible.value = true
    }

    fun closeStudyOverlays() {
        endWordPronunciationContext()
        _overlay.value = StudyOverlay.None
        _selectedWord.value = null
    }

    /**
     * Drops transient "لفظ الكلمة" state: selected word + WORD-domain playback.
     * Surah/ayah recitation is left running.
     */
    private fun endWordPronunciationContext() {
        if (playback.value.domain == PlaybackDomain.WORD) {
            audioPlayer.stop()
        }
    }

    fun jumpToSearchHit(hit: AyahSearchHit) {
        closeSearch()
        closePicker()
        closeStudyOverlays()
        jumpToAyah(hit.surah, hit.ayah, hit.pageNumber)
        val ref = AyahRef(hit.surah, hit.ayah)
        searchHighlightJob = viewModelScope.launch {
            val id = withContext(Dispatchers.IO) {
                val words = mushafRepository.getAyahWords(hit.surah, hit.ayah).filterNot { it.isAyahMarker }.sortedBy { it.wordIndex }
                com.quransunah.app.core.SearchWordMatch.find(words, hit)
            }
            if (_jumpHighlight.value != ref) return@launch
            _searchWordId.value = id
            if (id != null) {
                val targetPage = pageContainingWord(hit.surah, hit.ayah, id)
                if (_jumpHighlight.value == ref) {
                    _pendingPagerPage.value = targetPage
                    goToPage(targetPage)
                }
            }
        }
    }

    fun jumpToBookmark(bookmark: ReadingBookmark) {
        closePicker()
        closeStudyOverlays()
        jumpToAyah(bookmark.surah, bookmark.ayah, bookmark.pageNumber)
    }

    suspend fun trainingBodyWords(surah: Int, ayah: Int) =
        mushafRepository.getAyahWords(surah, ayah).filter { !it.isAyahMarker }

    /**
     * Words of one ayah (strictly this surah:ayah, ayah-end marker included) with the mushaf page whose V4 font
     * draws each word. Only AYAH lines are scanned: BASMALLAH lines are filled with Al-Fatiha 1:1's words on every
     * page, so they must never be used to resolve a word's page.
     */
    suspend fun trainingAyahPageWords(surah: Int, ayah: Int): List<Pair<Int, com.quransunah.app.domain.model.QuranWord>> {
        val ayahWords = mushafRepository.getAyahWords(surah, ayah).sortedBy { it.id }
        if (ayahWords.isEmpty()) return emptyList()
        val wanted = ayahWords.map { it.id }.toSet()
        val pageOf = HashMap<Int, Int>()
        val pageWord = HashMap<Int, com.quransunah.app.domain.model.QuranWord>()
        val start = trainingAyahPage(surah, ayah)
        for (page in start..(start + 2).coerceAtMost(AppConstants.TOTAL_PAGES)) {
            ensurePage(page)
            _pageCache.value[page]?.lines.orEmpty()
                .filter { it.lineType == com.quransunah.app.domain.model.LineType.AYAH }
                .flatMap { it.words }
                .filter { it.id in wanted && it.surah == surah && it.ayah == ayah }
                .forEach { w -> if (pageOf.putIfAbsent(w.id, page) == null) pageWord[w.id] = w }
            if (pageOf.size == wanted.size) break
        }
        return ayahWords.map { w -> (pageOf[w.id] ?: start) to (pageWord[w.id] ?: w) }
    }

    suspend fun trainingWordsFromAyah(surah: Int, ayah: Int) = withContext(Dispatchers.IO) {
        mushafRepository.getTrainingWordsFromAyah(surah, ayah)
    }

    suspend fun trainingWordsBetweenAyahs(from: Pair<Int, Int>, to: Pair<Int, Int>) = withContext(Dispatchers.IO) {
        mushafRepository.getTrainingWordsBetweenAyahs(from.first, from.second, to.first, to.second)
    }

    suspend fun trainingAyahPage(surah: Int, ayah: Int): Int =
        mushafRepository.getPageForAyah(surah, ayah).coerceIn(1, AppConstants.TOTAL_PAGES)

    /** Page that actually draws [wordId], including a verse that continues past its start page. */
    suspend fun pageContainingWord(surah: Int, ayah: Int, wordId: Int): Int {
        val start = mushafRepository.getPageForAyah(surah, ayah).coerceIn(1, AppConstants.TOTAL_PAGES)
        val last = (start + 3).coerceAtMost(AppConstants.TOTAL_PAGES)
        for (page in start..last) {
            ensurePage(page)
            val loaded = _pageCache.value[page] ?: continue
            if (loaded.lines.any { line -> line.words.any { it.id == wordId } }) return page
        }
        return start
    }

    /** Opens an ayah without leaving Reading or Training, and without a new player. */
    fun showAyahKeepingTab(pageNumber: Int) {
        if (_tab.value != AppTab.Reading && _tab.value != AppTab.Training) return
        followAudio = false
        val clamped = pageNumber.coerceIn(1, AppConstants.TOTAL_PAGES)
        _pendingPagerPage.value = clamped
        goToPage(clamped)
    }

    fun jumpToPageNumber(page: Int) {
        if (_tab.value != AppTab.Reading && _tab.value != AppTab.Training) {
            selectTab(AppTab.Reading)
        }
        followAudio = false
        _chromeVisible.value = true
        val clamped = page.coerceIn(1, AppConstants.TOTAL_PAGES)
        _pendingPagerPage.value = clamped
        goToPage(clamped)
    }

    fun jumpToAyah(surah: Int, ayah: Int, pageNumber: Int) {
        searchHighlightJob?.cancel()
        _searchWordId.value = null
        selectTab(AppTab.Reading)
        followAudio = false
        _chromeVisible.value = true
        val clamped = pageNumber.coerceIn(1, AppConstants.TOTAL_PAGES)
        _pendingPagerPage.value = clamped
        goToPage(clamped)
        val ref = AyahRef(surah, ayah)
        _jumpHighlight.value = ref
        highlightJob?.cancel()
        highlightJob = viewModelScope.launch {
            delay(AppConstants.AYAH_JUMP_HIGHLIGHT_MS)
            if (_jumpHighlight.value == ref) {
                _jumpHighlight.value = null
            }
        }
    }

    fun openWordSheet(word: WordRecord) {
        _selectedWord.value = word
        _overlay.value = StudyOverlay.WordSheet
        viewModelScope.launch {
            val page = mushafRepository.getPageForAyah(word.surah, word.ayah)
            if (page != _currentPage.value) {
                _pendingPagerPage.value = page
                goToPage(page)
            }
        }
    }

    private fun highlightFrom(
        playback: PlaybackSnapshot,
        jump: AyahRef?,
        selectedWord: WordRecord?,
        overlay: StudyOverlay,
    ): ReadingHighlight {
        val audioAyah = when (playback.domain) {
            PlaybackDomain.AYAH, PlaybackDomain.SURAH -> {
                val surah = playback.surah
                val ayah = playback.ayah
                if (surah != null && ayah != null && ayah > 0) AyahRef(surah, ayah) else null
            }
            else -> null
        }
        val sheetWord = selectedWord.takeIf { overlay != StudyOverlay.None }
        return ReadingHighlight(
            wordId = playback.wordId.takeIf { playback.domain == PlaybackDomain.WORD }
                ?: sheetWord?.id,
            ayah = jump ?: audioAyah ?: sheetWord?.let { AyahRef(it.surah, it.ayah) },
        )
    }

    private fun followPlaybackIfNeeded(snapshot: PlaybackSnapshot) {
        val sessionKey = when (snapshot.domain) {
            PlaybackDomain.SURAH -> "s:${snapshot.moshafId}"
            PlaybackDomain.AYAH -> "a:${snapshot.reciterId}"
            PlaybackDomain.WORD -> "w"
            PlaybackDomain.IDLE -> null
        }
        if (sessionKey != lastPlaybackSessionKey) {
            lastPlaybackSessionKey = sessionKey
            lastFollowedAyahKey = null
            if (sessionKey != null) followAudio = true
        }
        if (!followAudio || (_tab.value != AppTab.Reading && _tab.value != AppTab.Training)) return
        if (snapshot.domain == PlaybackDomain.IDLE) return
        val surah = snapshot.surah ?: return
        val ayah = when (snapshot.domain) {
            PlaybackDomain.SURAH -> snapshot.ayah?.takeIf { it > 0 } ?: 1
            else -> snapshot.ayah?.takeIf { it > 0 } ?: return
        }
        val key = "${snapshot.domain}:$surah:$ayah"
        if (key == lastFollowedAyahKey) return
        lastFollowedAyahKey = key
        viewModelScope.launch {
            val page = mushafRepository.getPageForAyah(surah, ayah)
            if (!followAudio || (_tab.value != AppTab.Reading && _tab.value != AppTab.Training)) return@launch
            if (page != _currentPage.value) {
                _pendingPagerPage.value = page
                goToPage(page)
            }
        }
    }

    fun setPalette(id: PaperPaletteId) {
        viewModelScope.launch { preferences.setPalette(id) }
    }

    fun toggleNightMode() {
        viewModelScope.launch {
            // While following the system, flip what is shown and switch to an explicit choice.
            if (settings.value.followSystemTheme) preferences.setNightModeExplicit(!settings.value.nightMode)
            else preferences.toggleNightMode()
        }
    }

    fun setNightMode(night: Boolean) {
        viewModelScope.launch { preferences.setNightModeExplicit(night) }
    }

    fun setFollowSystemTheme(follow: Boolean) {
        viewModelScope.launch { preferences.setFollowSystemTheme(follow) }
    }

    fun toggleTajweedColors() {
        viewModelScope.launch { preferences.toggleTajweedColors() }
    }

    fun setMedinaMode(medina: Boolean) {
        viewModelScope.launch { preferences.setMedinaMode(medina) }
    }

    private suspend fun ensurePage(pageNumber: Int) {
        val clamped = pageNumber.coerceIn(1, AppConstants.TOTAL_PAGES)
        val cached = _pageCache.value[clamped]
        if (cached != null) {
            if (clamped == _currentPage.value) _page.value = cached
            return
        }
        runCatching { mushafRepository.getPage(clamped) }
            .onSuccess { loaded ->
                _pageCache.update { current ->
                    val next = current + (clamped to loaded)
                    if (next.size <= AppConstants.PAGE_DATA_CACHE_SIZE) {
                        next
                    } else {
                        pruneKeys(next, _currentPage.value, clamped)
                    }
                }
                if (clamped == _currentPage.value) {
                    _page.value = loaded
                }
            }
    }

    private suspend fun loadChromeCatalog() {
        runCatching { mushafRepository.prefetchHeavyData() }
        runCatching {
            _surahsByNumber.value = mushafRepository.getSurahs().associateBy { it.number }
        }
        runCatching { mushafRepository.getDivisions() }
        runCatching { _headerQuarter.value = mushafRepository.getQuarters() }
        runCatching { mushafRepository.getSajdas() }
        applyMarkersToCache()
    }

    private fun applyMarkersToCache() {
        _pageCache.update { current ->
            current.mapValues { (_, page) -> mushafRepository.overlayMarkers(page) }
        }
        _page.value = _page.value?.let { mushafRepository.overlayMarkers(it) }
    }

    private fun prunePageCache(center: Int) {
        _pageCache.update { current ->
            if (current.size <= AppConstants.PAGE_DATA_CACHE_SIZE) current
            else pruneKeys(current, center, center)
        }
        val keep = pruneKeepRange(center)
        val extra = _pageCache.value.keys
        val stale = pageLoadJobs.keys.filter { it !in extra && it !in keep }
        for (page in stale) {
            pageLoadJobs.remove(page)?.cancel()
        }
    }

    private fun pruneKeepRange(center: Int): IntRange =
        (center - AppConstants.PAGE_CACHE_RADIUS)..(center + AppConstants.PAGE_CACHE_RADIUS)

    private fun pruneKeys(
        current: Map<Int, MushafPage>,
        center: Int,
        required: Int,
    ): Map<Int, MushafPage> {
        val radius = pruneKeepRange(center)
        val extras = current.keys
            .filter { it !in radius && it != required }
            .sortedBy { kotlin.math.abs(it - center) }
        val reserved = current.keys.count { it in radius || it == required }
        val budget = (AppConstants.PAGE_DATA_CACHE_SIZE - reserved).coerceAtLeast(0)
        val extraKeep = extras.take(budget).toSet()
        return current.filterKeys { it in radius || it == required || it in extraKeep }
    }

    override fun onCleared() {
        meaningsJobs.values.forEach { it.cancel() }
        meaningsJobs.clear()
        pageLoadJobs.values.forEach { it.cancel() }
        pageLoadJobs.clear()
        _pageCache.value = emptyMap()
        super.onCleared()
    }
}
