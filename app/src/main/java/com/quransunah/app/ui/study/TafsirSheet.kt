package com.quransunah.app.ui.study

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
) {
    ModernMadinahTheme {
        val colors = MaterialTheme.colorScheme
        val shape = RoundedCornerShape(24.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(shape)
                .background(colors.surface)
                .border(1.dp, colors.outlineVariant, shape),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surfaceVariant)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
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
                    fontFamily = LocalDisplayFontFamily.current,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onDismiss) {
                    Icon(painterResource(R.drawable.ic_close), stringResource(R.string.close), tint = colors.primary)
                }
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
                        modifier = Modifier.fillMaxWidth(),
                    )
                    HorizontalDivider(Modifier.padding(vertical = 12.dp), color = colors.outlineVariant)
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
                        Text(
                            text = error,
                            color = colors.primary,
                            modifier = Modifier.padding(12.dp),
                            textAlign = TextAlign.Center,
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
