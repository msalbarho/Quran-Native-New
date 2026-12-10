package com.quransunah.app.share

import android.graphics.Bitmap
import android.media.MediaExtractor
import android.media.MediaFormat
import androidx.activity.ComponentActivity
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.quransunah.app.R
import com.quransunah.app.data.catalog.ReciterCatalog
import com.quransunah.app.domain.model.SurahInfo
import com.quransunah.app.ui.theme.HolyQuranTheme
import com.quransunah.app.ui.theme.PaperPaletteId
import com.quransunah.app.ui.study.ShareImagePreviewDialog
import com.quransunah.app.fonts.QcfFontManager
import com.quransunah.app.fonts.QpcV4Glyphs
import java.io.File
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** App-only exporter smoke test; launches no activity and never invokes a share intent. */
@RunWith(AndroidJUnit4::class)
class VideoMakerExportInstrumentedTest {
    @Test fun ornamentalSurahFramePreviews() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val fonts = QcfFontManager(context, QpcV4Glyphs(context))
        val exporter = AyahShareExporter(context, fonts, ReciterCatalog(context))
        val output = File(context.getExternalFilesDir(null), "surah-frame-previews").apply { mkdirs() }
        for (legacy in listOf(-1, 0, 1, 2, 3, 4, 12, 14)) {
            assertEquals(VideoSurahFrame.AppTheme, VideoSurahFrame.fromId(legacy))
        }
        for ((surah, name, verse) in listOf(
            Triple(1, "الفاتحة", "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ"),
            Triple(3, "آل عمران", "الم"),
        )) {
            val content = AyahShareContent(
                surah, name, 1, 1,
                listOf(AyahShareVerse(1, if (surah == 1) 1 else 50, "", verse)),
            )
            for (frame in VideoSurahFrame.entries.filter { it.drawable != null }) {
                val options = VideoMakerOptions(titleFrame = frame.id, marker = false)
                val preview = exporter.makerPreview(content, options)
                File(output, "${frame.name.lowercase()}-$surah.png").outputStream().use {
                    assertTrue(preview.compress(Bitmap.CompressFormat.PNG, 100, it))
                }
            }
        }
    }

    @Test fun fatihaCleanVideoAndWordTint() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val glyphs = QpcV4Glyphs(context)
        val fonts = QcfFontManager(context, glyphs)
        val exporter = AyahShareExporter(context, fonts, ReciterCatalog(context))
        fun qcf(ids: IntRange) = ids.mapNotNull { glyphs.forWord(it) }.joinToString(" ")
        val content = AyahShareContent(1, "سُورَةُ الفَاتِحَةِ", 1, 3, listOf(
            AyahShareVerse(1, 1, qcf(1..4), "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ", englishTranslation = "In the name of Allah, the Most Compassionate, the Most Merciful."),
            AyahShareVerse(2, 1, qcf(6..9), "الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ", englishTranslation = "All praise is for Allah, Lord of all worlds."),
            AyahShareVerse(3, 1, qcf(11..12), "الرَّحْمَٰنِ الرَّحِيمِ", englishTranslation = "The Most Compassionate, the Most Merciful.")
        ))
        val options = VideoMakerOptions(translation = true, backgrounds = ShareBackgrounds.FILES.take(3))
        val evidence = File(context.getExternalFilesDir(null), "vm-inline-v3").apply { mkdirs() }
        val nativeFace = fonts.loadUthmanicTypeface()!!
        val nativePaint = android.graphics.Paint().apply { typeface = nativeFace }
        for (number in 1..286) assertTrue("native Hafs marker $number missing", nativePaint.hasGlyph(HafsAyahMarker.glyph(number)))
        for (number in listOf(1,7,99,286)) {
            val marker = exporter.markerPreview(number)
            File(evidence, "marker-a-$number.png").outputStream().use { marker.compress(Bitmap.CompressFormat.PNG,100,it) }
            marker.recycle()
        }
        val sharedImage = exporter.shareImagePreview(content)
        File(evidence, "marker-share-image.png").outputStream().use { sharedImage.compress(Bitmap.CompressFormat.PNG,100,it) }
        var bluePixels=0
        for(y in 450 until 1450)for(x in 0 until sharedImage.width){
            val c=sharedImage.getPixel(x,y);val r=android.graphics.Color.red(c);val g=android.graphics.Color.green(c);val b=android.graphics.Color.blue(c)
            if(b>r+35 && b>g+15 && b>100)bluePixels++
        }
        assertEquals("white text must persist after each inline marker",0,bluePixels)
        sharedImage.recycle()
        val modeNames=listOf("progress","cumulative","underline")
        modeNames.forEachIndexed { mode,name ->
            for(frame in 0..8) {
                val image=exporter.makerPreview(content,options.copy(trackingMode=mode),frame/3+1,(frame%3)/2f)
                File(evidence,"mode-$name-${frame.toString().padStart(3,'0')}.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG,100,it) }
                image.recycle()
            }
        }
        for((name,colour) in listOf("gold" to 0xFFD4B06A.toInt(),"white" to -1,"green" to 0xFF4CAF50.toInt())) {
            val image=exporter.markerPreview(286,colour)
            File(evidence,"marker-colour-$name.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG,100,it) };image.recycle()
        }
        val dragged=exporter.makerPreview(content,options.copy(ayahX=.6f,ayahY=.56f,titleX=.56f,titleY=.25f),2,.6f)
        File(evidence,"mode-dragged.png").outputStream().use { dragged.compress(Bitmap.CompressFormat.PNG,100,it) };dragged.recycle()
        for((frame,time) in listOf(9800000L,10000000L,10200000L).withIndex()) {
            val image=exporter.makerPreview(content,options,2,.5f,time,30000000L)
            File(evidence,"background-crossfade-$frame.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG,100,it) };image.recycle()
        }
        val styledImage=exporter.makeMakerImage(content,options)
        styledImage.copyTo(File(evidence,"marker-branded-image.jpg"),overwrite=true)
        val a = exporter.makerPreview(content, options, 1)
        val b = exporter.makerPreview(content, options, 2)
        var different = 0
        for (y in 300 until 650) for (x in 0 until a.width) if (a.getPixel(x,y) != b.getPixel(x,y)) different++
        assertTrue("word tint must move between adjacent words, changed pixels=$different", different > 20)
        a.compress(Bitmap.CompressFormat.PNG, 100, File(evidence, "word1.png").outputStream())
        b.compress(Bitmap.CompressFormat.PNG, 100, File(evidence, "word2.png").outputStream())
        a.recycle(); b.recycle()
        val report = StringBuilder("wordTintChangedPixels=$different\n")
        for (reciter in (InstrumentationRegistry.getArguments().getString("makerReciter")?.let { listOf(it) } ?: listOf("123", "92"))) {
            val file = exporter.makeVideo(content, reciter, options)
            val extractor = MediaExtractor()
            try {
                extractor.setDataSource(file.absolutePath)
                val format = (0 until extractor.trackCount).map { extractor.getTrackFormat(it) }
                    .first { it.getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true }
                assertEquals("audio/mp4a-latm", format.getString(MediaFormat.KEY_MIME))
                assertEquals(44100, format.getInteger(MediaFormat.KEY_SAMPLE_RATE))
                assertEquals(2, format.getInteger(MediaFormat.KEY_CHANNEL_COUNT))
                report.append("reciter=$reciter audio=$format file=${file.name}\n")
            } finally { extractor.release() }
            report.append("reciter=$reciter " + File(context.cacheDir, "share/last-maker-sync.txt").readText())
            val timeline = File(context.cacheDir, "share/last-maker-timeline.json")
            timeline.copyTo(File(evidence, "timeline-$reciter-v3.json"), overwrite = true)
            File(context.cacheDir, "share/maker-selection.wav").copyTo(File(evidence, "selection-$reciter-v3.wav"), overwrite = true)
            val saved = exporter.saveMakerVideo(file)
            report.append("saved=$saved\n")
            File(evidence, "export-$reciter-v3.mp4").outputStream().use { dest -> file.inputStream().use { it.copyTo(dest) } }
        }
        File(evidence, "report-v3.txt").writeText(report.toString())
    }
    @Test fun inlineMarkerWrappingAndArabicProjectBranding() = runBlocking {
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        val fonts=QcfFontManager(context,QpcV4Glyphs(context));fonts.ensureMaps()
        val face=fonts.loadUthmanicTypeface()!!
        val exporter=AyahShareExporter(context,fonts,ReciterCatalog(context))
        assertEquals("القرآن الكريم",exporter.arabicBrandingName())
        assertEquals("القرآن الكريم - تلاوة واستماع",exporter.promotionalWatermarkLabel())
        val icon=context.assets.open("share-brand/icon.jpg").use { it.readBytes() }
        val digest=java.security.MessageDigest.getInstance("SHA-256").digest(icon).joinToString(""){"%02x".format(it)}
        assertEquals("22504a6f8b1e2090757a6d93b2e116f679837cbebf389e4a07c6fd4a035a1df5",digest)
        val verses=listOf("بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ","الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ","الرَّحْمَٰنِ الرَّحِيمِ")
        for(width in listOf(190,230,310)) {
            val text=android.text.SpannableStringBuilder()
            val markers=mutableListOf<Pair<Int,Int>>()
            verses.forEachIndexed { index,verse ->
                val start=text.length; text.append(verse)
                val lastWord=verse.substringAfterLast(' ')
                val lastWordStart=start+verse.lastIndexOf(' ')+1
                val marker=HafsAyahMarker.appendInline(text,face,index+1,0xFFD4B06A.toInt(),lastWord)
                markers+=lastWordStart to marker
                if(index<verses.lastIndex)text.append(" ")
            }
            val paint=android.text.TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { typeface=face;textSize=43f }
            val layout=android.text.StaticLayout.Builder.obtain(text,0,text.length,paint,width)
                .setTextDirection(android.text.TextDirectionHeuristics.RTL).setAlignment(android.text.Layout.Alignment.ALIGN_CENTER)
                .setHyphenationFrequency(android.text.Layout.HYPHENATION_FREQUENCY_NONE).setLineSpacing(0f,1.45f).build()
            assertTrue("must exercise multi-line layout",layout.lineCount>1)
            markers.forEach { (lastWord,marker) ->
                assertEquals("marker must stay with its final word at width $width",layout.getLineForOffset(lastWord),layout.getLineForOffset(marker))
                val markerPath=android.graphics.Path();val markerBounds=android.graphics.RectF()
                layout.getSelectionPath(marker,marker+1,markerPath);markerPath.computeBounds(markerBounds,true)
                val wordPath=android.graphics.Path();val wordBounds=android.graphics.RectF()
                layout.getSelectionPath(lastWord,marker-2,wordPath);wordPath.computeBounds(wordBounds,true)
                assertTrue("RTL end marker must be LEFT of the last word",markerBounds.right<=wordBounds.left+1f)
                assertTrue("marker outside layout",markerBounds.left>=-1f && markerBounds.right<=width+1f)
            }
        }
    }
}

@RunWith(AndroidJUnit4::class)
class ThemePlaqueShareInstrumentedTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun alFatihah() = capture(
        SurahInfo(1, "الفاتحة", 7, "meccan", 1),
        "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ", "al-fatihah",
    )

    @Test fun aliImran() = capture(SurahInfo(3, "آل عمران", 200, "medinan", 50), "الم", "ali-imran")

    @Test fun missingPlaqueStillRendersImageAndAllVideoFrames() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val fonts = QcfFontManager(context, QpcV4Glyphs(context))
        val exporter = AyahShareExporter(context, fonts, ReciterCatalog(context))
        val content = AyahShareContent(1, "", 1, 1, listOf(AyahShareVerse(1, 1, "", "\u0627\u0644\u062d\u0645\u062f \u0644\u0644\u0647")))
        runBlocking {
            val gold = exporter.makerPreview(content, VideoMakerOptions(titleFrame = VideoSurahFrame.Gold.id))
            val fallback = exporter.makerPreview(content, VideoMakerOptions())
            assertTrue(gold.sameAs(fallback))
            for (frame in VideoSurahFrame.entries.filter { it.drawable != null && it != VideoSurahFrame.Gold }) {
                assertFalse(gold.sameAs(exporter.makerPreview(content, VideoMakerOptions(titleFrame = frame.id))))
            }
        }
        val selected = AtomicReference<Boolean?>()
        compose.setContent {
            HolyQuranTheme(PaperPaletteId.Green, nightMode = false) {
                ShareImagePreviewDialog(
                    range = 1..1, surah = null, fonts = fonts,
                    load = { _, _, plaque -> exporter.shareImagePreview(content.copy(themePlaque = plaque)) },
                    onDismiss = {}, onShare = { selected.set(it == null) },
                )
            }
        }
        val title = compose.activity.getString(R.string.madinah_image_title)
        compose.waitUntil(10_000) {
            compose.onAllNodes(androidx.compose.ui.test.hasContentDescription(title)).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText(compose.activity.getString(R.string.word_share_image)).performClick()
        assertEquals(true, selected.get())
    }

    private fun capture(surah: SurahInfo, verse: String, filename: String) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val output = File(context.getExternalFilesDir(null), "theme-plaque-share").apply { mkdirs() }
        val fonts = QcfFontManager(context, QpcV4Glyphs(context))
        val exporter = AyahShareExporter(context, fonts, ReciterCatalog(context))
        val content = AyahShareContent(
            surah.number, surah.nameArabic, 1, 1,
            listOf(AyahShareVerse(1, surah.startPage, "", verse)),
        )
        val palette = mutableStateOf(PaperPaletteId.Purple)
        val shared = AtomicReference<File?>()
        val rendered = AtomicReference<Pair<PaperPaletteId, Bitmap>?>()
        compose.setContent {
            val theme = palette.value
            HolyQuranTheme(theme, nightMode = false) {
                val scope = rememberCoroutineScope()
                ShareImagePreviewDialog(
                    range = 1..1,
                    surah = surah,
                    fonts = fonts,
                    load = { _, _, plaque ->
                        exporter.shareImagePreview(content.copy(themePlaque = plaque)).also {
                            if (plaque != null) rendered.set(theme to plaque)
                        }
                    },
                    onDismiss = {},
                    onShare = { plaque ->
                        scope.launch { shared.set(exporter.makeShareImage(content.copy(themePlaque = plaque))) }
                    },
                )
            }
        }
        assertEquals(VideoSurahFrame.AppTheme.id, VideoMakerOptions().titleFrame)
        var previousPlaque: Bitmap? = null
        for (theme in listOf(PaperPaletteId.Purple, PaperPaletteId.Green)) {
            compose.runOnIdle { palette.value = theme }
            val title = compose.activity.getString(R.string.madinah_image_title)
            compose.waitUntil(30_000) {
                rendered.get()?.first == theme &&
                    compose.onAllNodes(androidx.compose.ui.test.hasContentDescription(title)).fetchSemanticsNodes().isNotEmpty()
            }
            compose.waitForIdle()
            val plaque = checkNotNull(rendered.get()).second
            assertFalse(previousPlaque?.sameAs(plaque) == true)
            assertTrue((plaque.getPixel(plaque.width / 4, plaque.height / 2) ushr 24) != 0)
            previousPlaque = plaque
            val suffix = theme.name.lowercase()
            val screenshot = checkNotNull(instrumentation.uiAutomation.takeScreenshot())
            File(output, "image-$filename-$suffix.png").outputStream().use { assertTrue(screenshot.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            screenshot.recycle()
            shared.set(null)
            compose.onNodeWithText(compose.activity.getString(R.string.word_share_image)).performClick()
            compose.waitUntil(30_000) { shared.get() != null }
            requireNotNull(shared.get()).copyTo(File(output, "image-$filename-$suffix.jpg"), overwrite = true)
            runBlocking {
                val choices = if (theme == PaperPaletteId.Purple) VideoSurahFrame.entries else listOf(VideoSurahFrame.AppTheme)
                for (frame in choices) {
                    val bitmap = exporter.makerPreview(
                        content.copy(themePlaque = plaque),
                        VideoMakerOptions(titleFrame = frame.id),
                    )
                    File(output, "video-$filename-${frame.name.lowercase()}-$suffix.png").outputStream().use {
                        assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
                    }
                }
            }
        }
    }
}
