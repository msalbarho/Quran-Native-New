package com.quransunah.app.media.auto

import com.quransunah.app.core.LanguageRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoPresentationTest {
    private val isolateOrEmbed = Regex("[\u2066\u2067\u2068\u2069\u202A\u202B\u202C]")

    @Test
    fun surahTitleUsesUnvocalizedLabelAndLtrNumberPrefix() {
        val title = AutoPresentation.surahTitle(1, "سُورَةُ الفَاتِحَةِ")
        assertEquals("\u200E01. سورة الفاتحة", title)
        assertFalse(title.contains("سورة 1"))
        assertFalse(isolateOrEmbed.containsMatchIn(title))
    }

    @Test
    fun nowPlayingSurahTitleDoesNotReversePaddedDigits() {
        val title = AutoPresentation.nowPlayingSurahTitle("ar", 2, null)
        assertTrue(title.startsWith("\u200E02."))
        assertFalse(title.contains("20"))
        assertTrue(title.contains("سورة البقرة"))
        assertEquals("02", firstDigitRun(title))
    }

    @Test
    fun nowPlayingAyahTitleKeepsThreeDigitOrder() {
        val ayah1 = AutoPresentation.nowPlayingAyahTitle("ar", 1, null, 1)
        val ayah25 = AutoPresentation.nowPlayingAyahTitle("ar", 2, null, 25)
        assertEquals("001", firstDigitRun(ayah1))
        assertEquals("025", firstDigitRun(ayah25))
        assertFalse(ayah1.contains("100"))
        assertFalse(ayah25.contains("520"))
        assertTrue(ayah1.contains("سورة الفاتحة"))
        assertTrue(ayah25.contains("سورة البقرة"))
        assertFalse(isolateOrEmbed.containsMatchIn(ayah1))
        assertFalse(isolateOrEmbed.containsMatchIn(ayah25))
    }

    @Test
    fun ltrLanguagesUseLocalizedSurahNames() {
        val english = AutoPresentation.nowPlayingSurahTitle("en", 1, "سورة الفاتحة")
        assertTrue(english.contains("Al-Fatihah"))
        assertTrue(english.startsWith("\u200E01."))
        val englishBaqara = AutoPresentation.browseTitle(2, "en", null)
        assertTrue(englishBaqara.contains("Al-Baqarah"))
        assertEquals("02", Regex("\\d+").find(englishBaqara)?.value)
    }

    @Test
    fun rtlLanguagesUseCanonicalArabicSurahNames() {
        for (tag in listOf("ar", "ur", "fa", "fa-af", "ps", "ku")) {
            val title = AutoPresentation.sessionSurahLabel(tag, 1, null)
            assertEquals("سورة الفاتحة", title)
            assertTrue(LanguageRegistry.isRtl(tag))
        }
        assertFalse(LanguageRegistry.isRtl("en"))
        assertFalse(LanguageRegistry.isRtl("de"))
        assertFalse(LanguageRegistry.isRtl("tr"))
        assertTrue(LanguageRegistry.isRtl("fa-IR"))
    }

    @Test
    fun surahLabelFallsBackToBundledNames() {
        assertEquals("سورة الفاتحة", AutoPresentation.surahLabel(1, null))
        assertEquals("سورة البقرة", AutoPresentation.surahLabel(2, ""))
        assertEquals("سورة الناس", AutoPresentation.surahLabel(114, null))
    }

    @Test
    fun bundledCatalogHasAllSurahs() {
        assertEquals(114, (1..114).count { SurahArabicNames.shortName(it) != null })
        assertEquals("الفاتحة", SurahArabicNames.shortName(1))
        assertEquals("سورة الفاتحة", SurahArabicNames.label(1))
    }

    @Test
    fun surahSubtitleDoesNotUseIsolateCharacters() {
        val subtitle = AutoPresentation.surahSubtitle("Meccan", 7)
        assertFalse(isolateOrEmbed.containsMatchIn(subtitle))
        assertTrue(subtitle.contains("7"))
        assertTrue(subtitle.contains("مكية") || subtitle.contains("آية"))
    }

    private fun firstDigitRun(text: String): String =
        Regex("\\d+").find(text)?.value ?: ""
}
