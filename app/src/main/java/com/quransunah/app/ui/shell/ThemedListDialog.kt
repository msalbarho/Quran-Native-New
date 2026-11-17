package com.quransunah.app.ui.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.quransunah.app.R
import com.quransunah.app.ui.shell.ChromeTokens
import com.quransunah.app.ui.theme.LocalNightMode
import com.quransunah.app.ui.theme.LocalPaperColors
import com.quransunah.app.ui.theme.luxCard
import androidx.compose.foundation.layout.widthIn

private val DialogShape = RoundedCornerShape(28.dp)
private val ChoiceShape = RoundedCornerShape(18.dp)

@Composable
fun ThemedListDialog(
    title: String,
    onDismiss: () -> Unit,
    header: @Composable ColumnScope.() -> Unit = {},
    dismissOnOutsideTap: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    com.quransunah.app.ui.theme.MadinahPickerTheme {
    val paper = LocalPaperColors.current
    val outsideTap = if (dismissOnOutsideTap) {
        Modifier.clickable(
            interactionSource = androidx.compose.runtime.remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
            indication = null,
            onClick = onDismiss,
        )
    } else Modifier
    val swallowTap = if (dismissOnOutsideTap) {
        Modifier.clickable(
            interactionSource = androidx.compose.runtime.remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
            indication = null,
            onClick = {},
        )
    } else Modifier
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .then(outsideTap)
                .imePadding()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            val listMax = (maxHeight * 0.85f - 148.dp).coerceAtLeast(120.dp)
            Box(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .then(swallowTap)
                    .luxCard(DialogShape, elevation = 14.dp, opaque = true)
                    .clip(DialogShape),
            ) {
            com.quransunah.app.ui.theme.IslamicSceneBackground(Modifier.matchParentSize(), mosque = false)
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 10.dp)
                        .size(width = 36.dp, height = 4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(paper.textMuted.copy(alpha = 0.45f))
                        .clearAndSetSemantics { },
                )
                Text(
                    text = title,
                    color = paper.textStrong,
                    style = androidx.compose.material3.MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                )
                header()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = listMax)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    content = content,
                )
                Text(
                    text = stringResource(R.string.close),
                    color = androidx.compose.material3.MaterialTheme.colorScheme.onPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(paper.accent)
                        .clickable(role = Role.Button, onClick = onDismiss)
                        .padding(vertical = 12.dp),
                )
            }
            }
        }
    }
    }
}

@Composable
fun ThemedLanguageCard(
    mark: String,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    markSize: TextUnit,
    showCheck: Boolean = false,
) {
    val paper = LocalPaperColors.current
    val night = LocalNightMode.current
    val fill = if (active) {
        androidx.compose.material3.MaterialTheme.colorScheme.secondaryContainer
    } else {
        com.quransunah.app.ui.theme.luxCardColor()
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(ChoiceShape)
            .background(fill)
            .border(
                if (active) 1.5.dp else 1.dp,
                if (active) paper.accent else com.quransunah.app.ui.theme.LuxGold.Line.copy(alpha = if (night) 0.26f else 0.38f),
                ChoiceShape,
            )
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(text = mark, fontSize = markSize)
        Text(
            text = label,
            color = paper.textStrong,
            fontSize = 16.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (active && showCheck) {
            Text(
                text = "✓",
                color = paper.accent,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
