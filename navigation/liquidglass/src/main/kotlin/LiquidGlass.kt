package ing.fuyaoskyrocket.ui.glass

import android.os.Build
import android.view.HapticFeedbackConstants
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
    val view = LocalView.current
    val source = remember(background) { SafeBackdrop(background) }
    val palette = AppUiTheme.palette
    val style = LocalGlassStyle.current ?: GlassStyle.Default
    if (state.glassWidth <= (style[GlassParameter.Inset] * 2).dp) return
    val container = if (AppUiTheme.policy.controls == AppControlFamily.Material3)
        MaterialTheme.colorScheme.surfaceContainer else palette.secondarySurface
    val colors = MaterialTheme.colorScheme.copy(
        primary = palette.accent, surface = palette.surface, surfaceContainer = container,
    )
    Box(Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
        .padding(vertical = style[GlassParameter.Bottom].dp),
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
                    modifier = Modifier.width(state.glassWidth).selectableGroup(),
                    blurEnabled = LocalGlassStyle.current != null || LocalAppearance.current.blur,
                    enabled = state.active && state.items[selected].enabled,
                    pagePosition = state.page,
                ) {
                    state.items.forEach { item ->
                        val visible = !LocalLiquidBottomTabVisualCopy.current
                        val ink = if (item.enabled) palette.surfaceContent.copy(alpha = if (visible) .86f else 1f) else palette.muted
                        LiquidBottomTab(
                            onClick = {
                                // This path is only a tap. Drag releases use onTabSelected above.
                                if (state.page == null && item.id != state.selected && view.hasWindowFocus()) {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                }
                                state.request(item.id)
                            },
                            selected = item.id == state.selected,
                            enabled = state.active && item.enabled,
                            modifier = if (visible) state.itemModifier(item) else Modifier,
                        ) {
                            FuyaoIcon(item.icon, null, Modifier.size(26.dp), tint = ink)
                            FuyaoText(item.label, style = state.glassLabelStyle, color = ink,
                                textAlign = TextAlign.Center, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}
