package com.quransunah.app.ui.study

import android.graphics.Bitmap
import android.graphics.Typeface
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.quransunah.app.core.AppLog
import com.quransunah.app.domain.model.SurahInfo
import com.quransunah.app.fonts.QcfFontManager
import com.quransunah.app.ui.mushaf.SURAH_FRAME_ASPECT
import com.quransunah.app.ui.mushaf.SurahNameFrame
import com.quransunah.app.ui.theme.LocalNightMode
import com.quransunah.app.ui.theme.LocalPaperColors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull

internal suspend fun CompletableDeferred<Bitmap?>.awaitSharePlaque(surface: String): Bitmap? {
    val plaque = withTimeoutOrNull(2_000) { await() }
    if (plaque == null) AppLog.w("ShareThemePlaque", "$surface: using the gold surah frame")
    return plaque
}

/** Capture the actual reader plaque once for the off-main-thread share renderer. */
@Composable
internal fun ShareThemePlaque(surah: SurahInfo, fonts: QcfFontManager, onCapture: (Bitmap?) -> Unit) {
    val face by produceState<Typeface?>(null, fonts) {
        value = try {
            fonts.ensureMaps()
            fonts.loadSurahTitleTypeface() ?: Typeface.DEFAULT
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            AppLog.w("ShareThemePlaque", "Unable to load the surah title typeface", error)
            Typeface.DEFAULT
        }
    }
    val titleFace = face ?: return
    val layer = rememberGraphicsLayer()
    val recorded = remember(surah, LocalPaperColors.current, LocalNightMode.current,
        LocalLayoutDirection.current, LocalDensity.current, titleFace) { CompletableDeferred<Boolean>() }
    val deliver by rememberUpdatedState(onCapture)
    LaunchedEffect(recorded) {
        if (!recorded.await()) {
            deliver(null)
            return@LaunchedEffect
        }
        val bitmap = try {
            layer.toImageBitmap().asAndroidBitmap().copy(Bitmap.Config.ARGB_8888, false).also {
                if (it == null) AppLog.w("ShareThemePlaque", "Could not copy the plaque to a software bitmap")
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            AppLog.w("ShareThemePlaque", "Could not capture the plaque", error)
            null
        }
        deliver(bitmap)
    }
    SurahNameFrame(
        surahNumber = surah.number,
        surah = surah,
        fontManager = fonts,
        titleTypeface = titleFace,
        onTap = {},
        onLongPress = {},
        modifier = Modifier.requiredSize(324.dp, (324f / SURAH_FRAME_ASPECT).dp)
            .clearAndSetSemantics {}
            .drawWithContent {
                if (!recorded.isCompleted) {
                    try {
                        layer.record { this@drawWithContent.drawContent() }
                        recorded.complete(true)
                    } catch (error: Exception) {
                        AppLog.w("ShareThemePlaque", "Could not draw the plaque", error)
                        recorded.complete(false)
                    }
                }
            },
    )
}
