package com.quransunah.app.ui.shell

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.quransunah.app.R
import com.quransunah.app.core.DailyAyah
import com.quransunah.app.core.WirdPlan
import com.quransunah.app.data.catalog.SurahReciter
import com.quransunah.app.domain.model.AyahRef
import com.quransunah.app.domain.model.PlaybackDomain
import com.quransunah.app.domain.model.PlaybackProgress
import com.quransunah.app.domain.model.PlaybackSnapshot
import com.quransunah.app.domain.model.SleepTimerMode
import com.quransunah.app.domain.model.SleepTimerState
import com.quransunah.app.ui.listening.ListeningScreenContent
import com.quransunah.app.ui.listening.ListeningUiState
import com.quransunah.app.ui.theme.HolyQuranTheme
import com.quransunah.app.ui.theme.PaperPaletteId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HomeListeningLayoutTest {
    @get:Rule val compose = createComposeRule()

    private fun label(id: Int) = InstrumentationRegistry.getInstrumentation().targetContext.getString(id)

    @Test fun fullVerseCanScrollAboveFixedNavigationWithOrWithoutAPlan() {
        val verse = "فَإِنَّ مَعَ الْعُسْرِ يُسْرًا"
        val ayah = DailyAyah(AyahRef(94, 5), verse, "", emptyList(), "الشرح", 596, 0)
        var plan by mutableStateOf<WirdPlan.State?>(null)
        var night by mutableStateOf(false)
        var width by mutableStateOf(320)
        compose.setContent {
            HolyQuranTheme(PaperPaletteId.Green, night) {
                HomeScreen(
                    currentSurah = "البقرة", currentSurahNumber = 2, currentAyah = 142, currentPage = 22,
                    onOpenReading = {}, onOpenTraining = {}, onOpenListening = {}, onOpenIndex = {},
                    onOpenSavedPlaces = {}, onOpenSettings = {}, onOpenSearch = {},
                    wirdPlan = plan, todayEpochDay = 102, onStartWird = {}, onSaveWird = {}, onRemoveWird = {},
                    modifier = Modifier.size(width.dp, 520.dp), night = night,
                    savedPlayback = PlaybackProgress(domain = PlaybackDomain.SURAH),
                    listeningReciterName = "Reciter", dailyAyah = ayah,
                )
            }
        }

        for (dark in listOf(false, true)) {
            for (state in listOf(null, WirdPlan.State(20, 0, 100), WirdPlan.State(30, 3, 100), WirdPlan.State(60, 3, 100))) {
                compose.runOnIdle { night = dark; width = if (dark) 360 else 320; plan = state }
                when {
                    state == null -> compose.onNodeWithText(label(R.string.wird_setup_button)).assertExists()
                    state.todayDone(102) -> compose.onNodeWithText(label(R.string.wird_today_done)).assertExists()
                    else -> {
                        val behind = InstrumentationRegistry.getInstrumentation().targetContext.getString(
                            R.string.wird_behind, com.quransunah.app.core.EasternArabic.format(state.scheduleDelta(102)),
                        )
                        compose.onNodeWithText(behind).assertExists()
                        compose.onNodeWithText(label(R.string.wird_start_reading)).assertExists()
                    }
                }
                val nav = compose.onNodeWithText(label(R.string.tab_home), useUnmergedTree = true)
                nav.assertIsDisplayed()
                val before = nav.fetchSemanticsNode().boundsInRoot
                compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)).assertExists()
                val verseNode = compose.onNodeWithText(verse, useUnmergedTree = true)
                verseNode.performScrollTo().assertIsDisplayed()
                assertTrue(verseNode.fetchSemanticsNode().boundsInRoot.bottom < before.top)
                assertEquals(before, nav.fetchSemanticsNode().boundsInRoot)
            }
        }
    }

    @Test fun timerAndSelectionStayAdjacentInBothThemesAndTimerStates() {
        val reciter = SurahReciter(1, "Reciter", null, emptyList())
        var timer by mutableStateOf(SleepTimerMode.OFF)
        var night by mutableStateOf(false)
        var height by mutableStateOf(740)
        compose.setContent {
            HolyQuranTheme(PaperPaletteId.Green, night) {
                Box(Modifier.size(320.dp, height.dp)) {
                    ListeningScreenContent(
                        ui = ListeningUiState(reciters = listOf(reciter), selectedReciter = reciter, availableSurahs = listOf(1)),
                        playback = PlaybackSnapshot(), fontManager = null, nightMode = night,
                        onThemeToggle = {}, onSelectReciter = {}, onSelectSurah = {}, onRetryReciters = {},
                        onDownloadFrom = {}, onDownloadTo = {}, onDownload = {}, onPlaySurah = {}, onStop = {},
                        onPrevious = {}, onNext = {}, onSeek = {}, onSelectRepeat = {}, sleepTimer = SleepTimerState(timer),
                    )
                }
            }
        }
        for (dark in listOf(false, true)) for (mode in listOf(SleepTimerMode.OFF, SleepTimerMode.MINUTES_15)) {
            compose.runOnIdle { night = dark; timer = mode; height = 740 }
            val timerLabel = label(R.string.sleep_timer) + " · " +
                label(if (mode == SleepTimerMode.OFF) R.string.sleep_off else R.string.sleep_15)
            val timerText = compose.onNodeWithText(timerLabel)
            val choices = compose.onNodeWithText(label(R.string.audio_choose_download_surahs), useUnmergedTree = true)
            timerText.assertIsDisplayed()
            choices.performScrollTo().assertIsDisplayed()
            assertTrue(choices.fetchSemanticsNode().boundsInRoot.top > timerText.fetchSemanticsNode().boundsInRoot.bottom)
            compose.runOnIdle { height = 440 }
            choices.performScrollTo().assertIsDisplayed()
        }
    }
}
