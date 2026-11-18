package com.quransunah.app.ui.study

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import com.quransunah.app.ui.theme.luxCard
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.quransunah.app.R
import com.quransunah.app.fonts.QcfFontManager
import com.quransunah.app.ui.mushaf.UthmanicText
import com.quransunah.app.ui.theme.ModernMadinahTheme
import com.quransunah.app.core.EasternArabic
import com.quransunah.app.ui.preview.ArabicPreviews
import com.quransunah.app.ui.preview.PreviewTheme
import com.quransunah.app.ui.theme.LocalAppFontFamily
import com.quransunah.app.ui.theme.LocalDisplayFontFamily

@Composable
fun TafsirSheet(
    surahName: String,
    ayah: Int,
    loading: Boolean,
    text: String?,
    error: String?,
    onDismiss: () -> Unit,
    bodySizeSp: Float = 17f,
    ayahText: String = "",
    fontManager: QcfFontManager? = null,
    onRetry: (() -> Unit)? = null,
) {
    val inspection = LocalInspectionMode.current
    if (inspection) {
        TafsirSheetContent(
            surahName = surahName,
            ayah = ayah,
            loading = loading,
            text = text,
            error = error,
            onDismiss = onDismiss,
            bodySizeSp = bodySizeSp,
            ayahText = ayahText,
            fontManager = fontManager,
            onRetry = onRetry,
        )
        return
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        TafsirSheetContent(
            surahName = surahName,
            ayah = ayah,
            loading = loading,
            text = text,
            error = error,
            onDismiss = onDismiss,
            bodySizeSp = bodySizeSp,
            ayahText = ayahText,
            fontManager = fontManager,
            onRetry = onRetry,
        )
    }
}

@Composable
fun TafsirSheetContent(
    surahName: String,
    ayah: Int,
    loading: Boolean,
    text: String?,
    error: String?,
    onDismiss: () -> Unit,
    bodySizeSp: Float = 17f,
    ayahText: String = "",
    fontManager: QcfFontManager? = null,
    onRetry: (() -> Unit)? = null,
) {
    ModernMadinahTheme {
        val colors = MaterialTheme.colorScheme
        val shape = RoundedCornerShape(28.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .luxCard(shape, elevation = 12.dp, opaque = true)
                .clip(shape),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(
                        R.string.tafsir_title_with_ref,
                        surahName,
                        EasternArabic.format(ayah),
                    ),
                    color = colors.onSurface,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f).padding(start = 10.dp),
                )
                com.quransunah.app.ui.theme.LuxRoundIconButton(R.drawable.ic_close, stringResource(R.string.close), onDismiss, size = 40.dp)
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 16.dp)
                    .padding(bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (ayahText.isNotBlank()) {
                    UthmanicText(
                        text = ayahText,
                        fontManager = fontManager,
                        color = colors.primary,
                        fontSize = 23.sp,
                        lineHeight = 40.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colors.secondaryContainer.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                            .border(1.dp, com.quransunah.app.ui.theme.LuxGold.Line.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                    )
                    Spacer(Modifier.height(14.dp))
                }
                when {
                    loading -> {
                        CircularProgressIndicator(
                            modifier = Modifier.padding(24.dp),
                            color = colors.primary,
                        )
                        Text(
                            text = stringResource(R.string.tafsir_loading),
                            color = colors.onSurfaceVariant,
                        )
                    }
                    !error.isNullOrBlank() && text.isNullOrBlank() -> {
                        com.quransunah.app.ui.shell.OfflineErrorState(
                            message = com.quransunah.app.ui.shell.friendlyErrorMessage(androidx.compose.ui.platform.LocalContext.current, error),
                            onRetry = onRetry,
                        )
                    }
                    text.isNullOrBlank() -> {
                        Text(
                            text = stringResource(R.string.tafsir_empty),
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp),
                            textAlign = TextAlign.Center,
                        )
                    }
                    else -> {
                        Text(
                            text = text,
                            color = colors.onSurface,
                            fontFamily = LocalAppFontFamily.current,
                            fontSize = bodySizeSp.sp,
                            lineHeight = (bodySizeSp * 1.75f).sp,
                            textAlign = TextAlign.Right,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@ArabicPreviews
@Composable
private fun TafsirSheetPreview() {
    PreviewTheme {
        TafsirSheetContent(
            surahName = "البقرة",
            ayah = 255,
            loading = false,
            text = "الله لا إله إلا هو الحي القيوم، لا تأخذه سنة ولا نوم، وهو القائم على كل نفس بما كسبت.",
            error = null,
            onDismiss = {},
        )
    }
}
