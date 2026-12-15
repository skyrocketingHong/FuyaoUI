package ing.fuyaoskyrocket.ui.glass

import android.os.Build
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import ing.fuyaoskyrocket.ui.*
import ing.fuyaoskyrocket.ui.component.FuyaoIcon
import ing.fuyaoskyrocket.ui.component.FuyaoText
import ing.fuyaoskyrocket.ui.glass.photos.LiquidBottomTab
import ing.fuyaoskyrocket.ui.glass.photos.LiquidBottomTabs
import ing.fuyaoskyrocket.ui.glass.photos.LocalLiquidBottomTabVisualCopy

private class SafeBackdrop(private val background: DockBackground) : Backdrop {
    override val isCoordinatesDependent = true

    override fun DrawScope.drawBackdrop(
        density: Density,
        coordinates: LayoutCoordinates?,
        layerBlock: (GraphicsLayerScope.() -> Unit)?,
    ) {
        val origin = coordinates?.takeIf { it.isAttached }?.positionInRoot() ?: Offset.Unspecified
        background.drawSources(this, origin)
    }
}

@Composable
fun rememberGlassBar(): GlassBar? {
    if (Build.VERSION.SDK_INT < 33 || !LocalView.current.isHardwareAccelerated) return null
    return { state, background -> FuyaoLiquidGlassBar(state, background) }
}

/** The Photos component owns all drawing, drag physics, hit testing and visual copies. */
@Composable
fun FuyaoLiquidGlassBar(state: NavigationItems, background: DockBackground) {
    val selected = state.items.indexOfFirst { it.id == state.selected }
    if (selected < 0) return
    val source = remember(background) { SafeBackdrop(background) }
    val palette = AppUiTheme.palette
    val colors = MaterialTheme.colorScheme.copy(
        primary = palette.accent, surface = palette.surface, surfaceContainer = palette.secondarySurface,
    )
    val style = LocalGlassStyle.current ?: GlassStyle.Original
    Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(
        start = style[GlassParameter.Sides].dp, end = style[GlassParameter.Sides].dp,
        top = 8.dp, bottom = style[GlassParameter.Bottom].dp),
        contentAlignment = Alignment.Center) {
        MaterialTheme(colorScheme = colors) {
            key(state.items.map { it.id }) {
                LiquidBottomTabs(
                    selectedTabIndex = selected,
                    onTabSelected = { index ->
                        state.items.getOrNull(index)?.takeIf { state.active && it.enabled }?.let { state.request(it.id) }
                    },
                    backdrop = source,
                    tabsCount = state.items.size,
                    modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth().selectableGroup(),
                    blurEnabled = LocalGlassStyle.current != null || LocalAppearance.current.blur,
                    enabled = state.active && state.items[selected].enabled,
                    pagePosition = state.page,
                ) {
                    state.items.forEach { item ->
                        val visible = !LocalLiquidBottomTabVisualCopy.current
                        val ink = if (item.enabled) palette.foreground else palette.muted
                        LiquidBottomTab(
                            onClick = { state.request(item.id) },
                            selected = item.id == state.selected,
                            enabled = state.active && item.enabled,
                            modifier = if (visible) state.itemModifier(item) else Modifier,
                        ) {
                            FuyaoIcon(item.icon, null, Modifier.size(24.dp), tint = ink)
                            FuyaoText(item.label, style = AppUiTheme.textStyles.label, color = ink,
                                textAlign = TextAlign.Center, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}
