package com.quransunah.app.media.auto

import com.quransunah.app.core.LanguageRegistry
import com.quransunah.app.ui.index.SurahNames
import java.util.Locale

object AutoPresentation {
    /**
     * Left-to-right mark. Preferred over isolate/embed characters (LRI/RLI/PDI,
     * LRE/RLE/PDF), which many Bluetooth car displays render as empty boxes
     * and which some head units ignore while still reversing digit runs.
     */
    const val LRM = "\u200E"

    /** Arabic combining marks (tashkeel) + tatweel. */
    private val tashkeel = Regex("[\\u064B-\\u065F\\u0670\\u0640]")

    /** Prefix [LRM] so the metadata paragraph direction is LTR. */
    fun rtlLabel(text: String): String {
        if (text.isEmpty() || text.startsWith(LRM)) return text
        return "$LRM$text"
    }

    fun paddedSurahNumber(surahNumber: Int): String =
        String.format(Locale.US, "%02d", surahNumber)

    fun paddedAyahNumber(ayahNumber: Int): String =
        String.format(Locale.US, "%03d", ayahNumber)

    /** Western digits wrapped so a following RTL name does not reorder them. */
    fun ltrDigits(digits: String): String = "$LRM$digits$LRM"

    /**
     * Name used in media-session metadata.
     * RTL app languages (Arabic, Urdu, Persian, Dari, Pashto, Kurdish, …)
     * use the canonical Arabic label. LTR languages use the localized name
     * when the app has one, otherwise the same Arabic fallback.
     */
    fun sessionSurahLabel(languageTag: String?, surahNumber: Int, nameArabic: String?): String {
        if (LanguageRegistry.isRtl(languageTag)) {
            return surahLabel(surahNumber, nameArabic)
        }
        return SurahNames.localized(languageTag, surahNumber)
            ?: surahLabel(surahNumber, nameArabic)
    }

    /**
     * Now-playing / notification / Auto title for a surah.
     * The number sits in an LTR prefix (`01. …`) so a head unit that treats
     * the whole field as RTL does not display `10` instead of `01`.
     */
    fun nowPlayingSurahTitle(languageTag: String?, surahNumber: Int, nameArabic: String?): String {
        val label = sessionSurahLabel(languageTag, surahNumber, nameArabic)
        return "$LRM${paddedSurahNumber(surahNumber)}. $label"
    }

    /**
     * Now-playing title for an ayah. Three-digit LTR prefix so `025` is not
     * shown as `520` on head units that reverse RTL runs wholesale.
     */
    fun nowPlayingAyahTitle(
        languageTag: String?,
        surahNumber: Int,
        nameArabic: String?,
        ayahNumber: Int,
    ): String {
        val label = sessionSurahLabel(languageTag, surahNumber, nameArabic)
        return "$LRM${paddedAyahNumber(ayahNumber)} · $label"
    }

    /**
     * Auto / notification title: `01. سورة الفاتحة` (unvocalized, stable).
     */
    fun surahTitle(surahNumber: Int, nameArabic: String): String =
        nowPlayingSurahTitle("ar", surahNumber, nameArabic)

    /**
     * Auto browse title. Same number-safe layout as now-playing.
     */
    fun browseTitle(surahNumber: Int, languageTag: String, nameArabic: String?): String =
        nowPlayingSurahTitle(languageTag, surahNumber, nameArabic)

    /**
     * Display label `سورة الفاتحة`. Prefers a cleaned DB name, then the bundled
     * short-name table, and never emits `سورة 1` when a known name exists.
     */
    fun surahLabel(surahNumber: Int, nameArabic: String?): String {
        if (!nameArabic.isNullOrBlank()) {
            val cleaned = cleanSurahLabel(nameArabic)
            val body = cleaned.removePrefix("سورة").trim()
            if (body.isNotBlank()) return "سورة $body"
        }
        SurahArabicNames.label(surahNumber)?.let { return it }
        val short = SurahArabicNames.shortName(surahNumber)
        if (short != null) return "سورة $short"
        return "سورة $surahNumber"
    }

    fun cleanSurahLabel(nameArabic: String): String {
        val stripped = nameArabic.replace(tashkeel, "").trim()
        val body = stripped.removePrefix("سورة").trim().ifBlank { stripped }
        return if (body.startsWith("سورة")) body else "سورة $body"
    }

    fun surahSubtitle(revelationType: String, ayahCount: Int): String {
        val revelation = revelationLabel(revelationType)
        val count = ltrDigits(String.format(Locale.US, "%d", ayahCount))
        val verses = "$count ${ayahWord(ayahCount)}"
        return rtlLabel("$revelation • $verses")
    }

    fun revelationLabel(raw: String): String {
        val normalized = raw.trim().lowercase(Locale.ROOT)
        return when {
            normalized.contains("medin") || normalized.contains("مدن") -> "مدنية"
            normalized.contains("mecc") || normalized.contains("makk") || normalized.contains("مك") -> "مكية"
            raw.isBlank() -> "—"
            else -> raw
        }
    }

    fun ayahWord(count: Int): String {
        val mod100 = count % 100
        return when {
            count == 2 || mod100 == 2 -> "آيتان"
            mod100 in 3..10 -> "آيات"
            else -> "آية"
        }
    }
}
