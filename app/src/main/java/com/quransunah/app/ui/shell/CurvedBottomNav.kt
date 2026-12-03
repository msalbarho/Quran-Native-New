package com.quransunah.app.ui.shell

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.quransunah.app.R
import com.quransunah.app.ui.preview.ArabicPreviews
import com.quransunah.app.ui.preview.PreviewTheme
import com.quransunah.app.ui.theme.LocalNightMode
import com.quransunah.app.ui.theme.LocalPaperColors
import com.quransunah.app.ui.theme.ModernMadinahTheme
import com.quransunah.app.ui.theme.luxCard

/** Total footprint of the floating nav above the system bar (bar + bottom gap). */
val BottomNavBarHeight = 62.dp
internal val BottomNavBottomGap = 8.dp

/** Nav surface over illustrated backgrounds: Off = opaque card, Light = translucent paper, Dark = smoked glass. */
enum class NavGlass { Off, Light, Dark }

private data class NavItemSpec(
    val icon: Int,
    val label: Int,
    val action: () -> Unit,
    val selected: Boolean = false,
)

@Composable
fun CurvedBottomNav(
    activeTab: AppTab,
    onTabChange: (AppTab) -> Unit,
    onIndexPress: () -> Unit,
    onTrainingPress: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onSettingsPress: () -> Unit = {},
    modifier: Modifier = Modifier,
    glass: NavGlass = NavGlass.Off,
) {
    val items = listOf(
        NavItemSpec(R.drawable.ic_home, R.string.tab_home, { onTabChange(AppTab.Home) }, activeTab == AppTab.Home),
        NavItemSpec(R.drawable.ic_format_list_bulleted, R.string.tab_index, onIndexPress),
        NavItemSpec(R.drawable.ic_nav_quran, R.string.tab_reading_short, { onTabChange(AppTab.Reading) }, activeTab == AppTab.Reading),
        NavItemSpec(R.drawable.ic_headset, R.string.tab_listening, { onTabChange(AppTab.Listening) }, activeTab == AppTab.Listening),
        NavItemSpec(R.drawable.ic_memorization_book, R.string.training_tab, onTrainingPress, activeTab == AppTab.Training),
        // Settings moved to the top bars (gear on Home, Mushaf, Listening, Index and Training).
    )

    ModernMadinahTheme {
        // Floating pill nav: 54dp bar + 8dp gap above the system bar = [BottomNavBarHeight] footprint.
        Box(
            modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 12.dp, end = 12.dp, bottom = BottomNavBottomGap),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Row(
                Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .height(BottomNavBarHeight - BottomNavBottomGap)
                    .then(navSurface(glass))
                    .padding(horizontal = 4.dp, vertical = 5.dp)
                    .selectableGroup(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEach { item ->
                    MadinahNavigationItem(item, Modifier.weight(1f).fillMaxHeight(), dark = glass == NavGlass.Dark)
                }
            }
        }
    }
}

/**
 * Glass is a translucent fill + hairline (no live backdrop blur: Compose cannot blur what is behind a
 * view, and under the nav the scene is already a soft scrim, so the alpha glass reads the same on
 * every API level).
 */
@Composable
private fun navSurface(glass: NavGlass): Modifier {
    val shape = RoundedCornerShape(22.dp)
    val night = LocalNightMode.current
    return when (glass) {
        NavGlass.Off -> Modifier.luxCard(shape = shape, elevation = 10.dp, opaque = true)
        NavGlass.Light -> {
            val fill = MaterialTheme.colorScheme.surface.copy(alpha = if (night) 0.66f else 0.74f)
            Modifier
                .shadow(8.dp, shape, clip = false, ambientColor = Color.Black.copy(alpha = 0.18f), spotColor = Color.Black.copy(alpha = 0.18f))
                .background(fill, shape)
                .border(com.quransunah.app.ui.theme.luxHairline(), shape)
        }
        NavGlass.Dark -> Modifier
            .shadow(8.dp, shape, clip = false, ambientColor = Color.Black.copy(alpha = 0.3f), spotColor = Color.Black.copy(alpha = 0.3f))
            .background(Color(0xFF14100C).copy(alpha = 0.46f), shape)
            .border(1.dp, Color.White.copy(alpha = 0.16f), shape)
    }
}

@Composable
private fun MadinahNavigationItem(item: NavItemSpec, modifier: Modifier, dark: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    val indicator by animateColorAsState(
        if (!item.selected) Color.Transparent else if (dark) Color.White.copy(alpha = 0.18f) else colors.secondaryContainer,
        animationSpec = tween(200),
        label = "navigation indicator",
    )
    val tint by animateColorAsState(
        if (dark) (if (item.selected) Color.White else Color.White.copy(alpha = 0.72f))
        else if (item.selected) colors.primary else colors.onSurfaceVariant,
        animationSpec = tween(200),
        label = "navigation tint",
    )
    Column(
        modifier
            .padding(horizontal = 2.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(indicator)
            .selectable(selected = item.selected, onClick = item.action, role = Role.Tab),
        verticalArrangement = Arrangement.spacedBy(1.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(painterResource(item.icon), null, Modifier.size(21.dp), tint = tint)
        // Label shrinks a little on narrow screens so six tabs always fit on one line.
        Text(
            stringResource(item.label),
            modifier = Modifier.padding(horizontal = 2.dp),
            color = tint,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (item.selected) FontWeight.Bold else FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun BoxScope.BottomNavMosqueEnd(alignStart: Boolean) {
    val paper = LocalPaperColors.current
    val night = LocalNightMode.current
    val sideWidth = BottomNavBarHeight * 1.68f
    val outerIsLeft = alignStart == (LocalLayoutDirection.current == LayoutDirection.Ltr)
    Box(
        modifier = Modifier
            .align(if (alignStart) Alignment.CenterStart else Alignment.CenterEnd)
            .width(sideWidth)
            .fillMaxHeight()
            .clipToBounds(),
    ) {
        Image(
            painter = painterResource(R.drawable.surah_mosque_silhouette),
            contentDescription = null,
            alignment = if (alignStart) Alignment.CenterStart else Alignment.CenterEnd,
            contentScale = ContentScale.Crop,
            colorFilter = ColorFilter.tint(paper.accent, BlendMode.SrcIn),
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = 1.24f
                    scaleY = 1.24f
                    transformOrigin = TransformOrigin(
                        pivotFractionX = if (outerIsLeft) 0f else 1f,
                        pivotFractionY = 0.5f,
                    )
                    alpha = if (night) 0.28f else 0.22f
                },
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.horizontalGradient(
                        colorStops = if (alignStart) {
                            arrayOf(
                                0f to Color.Transparent,
                                0.62f to Color.Transparent,
                                1f to paper.chromeFill,
                            )
                        } else {
                            arrayOf(
                                0f to paper.chromeFill,
                                0.38f to Color.Transparent,
                                1f to Color.Transparent,
                            )
                        },
                    ),
                ),
        )
    }
}

@ArabicPreviews
@Composable
private fun CurvedBottomNavPreview() {
    PreviewTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(LocalPaperColors.current.pageBackground),
            contentAlignment = Alignment.BottomCenter,
        ) {
            CurvedBottomNav(
                activeTab = AppTab.Reading,
                onTabChange = {},
                onIndexPress = {},
                onTrainingPress = {},
                onSettingsPress = {},
            )
        }
    }
}
