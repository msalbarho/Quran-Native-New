package com.quransunah.app.ui.mushaf

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import com.quransunah.app.ui.theme.LuxGold
import com.quransunah.app.ui.theme.ModernMadinahTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.quransunah.app.R
import com.quransunah.app.core.AppConstants
import com.quransunah.app.core.EasternArabic
import com.quransunah.app.core.UiNumbers
import com.quransunah.app.ui.theme.LocalPaperColors
import com.quransunah.app.ui.theme.MadinahPickerTheme
import com.quransunah.app.ui.theme.luxCard

private val PageNumberHeight = 24.dp
private val ErrorRed = Color(0xFFB42318)

@Composable
fun PageNumberBadge(
    pageNumber: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    chromeVisible: Boolean = false,
) {
    val paper = LocalPaperColors.current
    val locale = UiNumbers.resolvedLocale()
    val label = stringResource(
        R.string.page_select_label,
        UiNumbers.format(pageNumber, locale),
    )
    ModernMadinahTheme {
    AnimatedContent(
        targetState = chromeVisible,
        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
        modifier = modifier,
        label = "pageBadge",
    ) { visible ->
        if (visible) {
            // Chrome shown: one clear pill «صفحة N من ٦٠٤» that opens page jump.
            Row(
                modifier = Modifier
                    .height(34.dp)
                    .luxCard(RoundedCornerShape(50), elevation = 6.dp, opaque = true)
                    .clickable(onClick = onClick)
                    .semantics { contentDescription = label }
                    .padding(start = 16.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = stringResource(
                        R.string.mushaf_page_of,
                        UiNumbers.format(pageNumber, locale),
                        UiNumbers.format(AppConstants.TOTAL_PAGES, locale),
                    ),
                    color = paper.darkAccent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1,
                )
                val chevron = paper.darkAccent
                Canvas(Modifier.size(width = 7.dp, height = 11.dp)) {
                    val path = Path().apply {
                        moveTo(size.width * 0.85f, size.height * 0.1f)
                        lineTo(size.width * 0.2f, size.height * 0.5f)
                        lineTo(size.width * 0.85f, size.height * 0.9f)
                    }
                    drawPath(path, chevron, style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
            }
        } else {
            // Chrome hidden: a quiet folio number between thin gold rules.
            Row(
                modifier = Modifier
                    .height(PageNumberHeight)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onClick,
                    )
                    .semantics { contentDescription = label }
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GoldRule(reverse = false)
                Text(
                    text = UiNumbers.format(pageNumber, locale),
                    color = paper.darkAccent,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                )
                GoldRule(reverse = true)
            }
        }
    }
    }
}

@Composable
private fun GoldRule(reverse: Boolean) {
    Canvas(Modifier.size(width = 22.dp, height = 6.dp)) {
        val y = size.height / 2f
        val brush = Brush.horizontalGradient(
            if (reverse) listOf(LuxGold.Line, LuxGold.Line.copy(alpha = 0f)) else listOf(LuxGold.Line.copy(alpha = 0f), LuxGold.Line),
        )
        drawLine(brush, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
        val cx = if (reverse) 1.5.dp.toPx() else size.width - 1.5.dp.toPx()
        drawCircle(LuxGold.Line, radius = 1.5.dp.toPx(), center = Offset(cx, y))
    }
}

@Composable
fun PagePickerDialog(
    pageNumber: Int,
    onDismiss: () -> Unit,
    onJump: (Int) -> Unit,
) {
    MadinahPickerTheme {
        PagePickerContent(pageNumber, onDismiss, onJump)
    }
}

@Composable
private fun PagePickerContent(pageNumber: Int, onDismiss: () -> Unit, onJump: (Int) -> Unit) {
    val paper = LocalPaperColors.current
    val focus = remember { FocusRequester() }
    var query by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val minLabel = UiNumbers.format(1, UiNumbers.resolvedLocale())
    val maxLabel = UiNumbers.format(AppConstants.TOTAL_PAGES, UiNumbers.resolvedLocale())
    val rangeError = stringResource(R.string.page_picker_out_of_range, minLabel, maxLabel)
    val emptyError = stringResource(R.string.page_picker_placeholder)

    fun tryJump() {
        val digits = EasternArabic.westernDigits(query)
        val target = digits.toIntOrNull()
        when {
            target == null -> error = emptyError
            target !in 1..AppConstants.TOTAL_PAGES -> error = rangeError
            else -> {
                onJump(target)
                onDismiss()
            }
        }
    }

    LaunchedEffect(Unit) { focus.requestFocus() }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .luxCard(RoundedCornerShape(28.dp), elevation = 12.dp, opaque = true)
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            com.quransunah.app.ui.theme.StarBadge(
                UiNumbers.format(pageNumber, UiNumbers.resolvedLocale()),
                size = 54.dp,
                selected = true,
            )
            Text(
                text = stringResource(R.string.page_picker_title),
                color = paper.textStrong,
                style = androidx.compose.material3.MaterialTheme.typography.titleLarge,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(
                    R.string.page_picker_hint,
                    UiNumbers.format(pageNumber, UiNumbers.resolvedLocale()),
                    minLabel,
                    maxLabel,
                ),
                color = paper.textMuted,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = query,
                onValueChange = {
                    query = it
                    error = null
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focus),
                shape = RoundedCornerShape(18.dp),
                singleLine = true,
                textStyle = TextStyle(
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = paper.textStrong,
                ),
                placeholder = {
                    Text(
                        text = stringResource(
                            R.string.page_picker_example,
                            UiNumbers.format(pageNumber, UiNumbers.resolvedLocale()),
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                    )
                },
                isError = error != null,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Go,
                ),
                keyboardActions = KeyboardActions(onGo = { tryJump() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = paper.accent,
                    unfocusedBorderColor = com.quransunah.app.ui.theme.LuxGold.Line.copy(alpha = 0.45f),
                    focusedContainerColor = androidx.compose.material3.MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
                    unfocusedContainerColor = androidx.compose.material3.MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
                    cursorColor = paper.accent,
                ),
            )
            if (error != null) {
                Text(
                    text = error!!,
                    color = ErrorRed,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            androidx.compose.material3.Button(
                onClick = { tryJump() },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(16.dp),
            ) {
                Text(
                    text = stringResource(R.string.page_picker_go),
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                )
            }
        }
    }
}
