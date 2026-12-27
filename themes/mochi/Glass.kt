package ing.fuyaoskyrocket.ui.mochi

import android.os.Build
import androidx.compose.runtime.*
import ui.feice.mochi.effect.glass.LocalMochiBackdrop
import ui.feice.mochi.effect.glass.MochiBackdrop
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ing.fuyaoskyrocket.ui.*
import ui.feice.mochi.effect.glass.mochiBackdropSource
import ui.feice.mochi.effect.glass.mochiHostLens
import ui.feice.mochi.effect.glass.rememberMochiBackdrop
import ui.feice.mochi.effect.mask.MochiFadeEdges
import ui.feice.mochi.effect.mask.mochiProgressiveBlur
import ui.feice.mochi.theme.*

/** Each viewport supplies its own finished edge. No ambient backdrop is
 * published to body controls, other panes, popups or separate windows. */
@Composable
internal fun mochiLens(): GlassButtonEffect? {
    if (Build.VERSION.SDK_INT < 31 || !LocalView.current.isHardwareAccelerated ||
        !MochiGraphics.blur || (Build.VERSION.SDK_INT >= 33 && LocalGlassFinish.current == GlassFinish.Fuyao)) return null
    val dark = MochiTheme.colorScheme.isDark
    val style = when (LocalGlassFinish.current) {
        GlassFinish.Thick -> MochiGlassStyle.Thick
        GlassFinish.Frosted -> MochiGlassStyle.Frosted
        else -> MochiGlassStyle.Regular
    }
    val alpha = when (style) {
        MochiGlassStyle.Thick -> if (dark) .77f else .72f
        MochiGlassStyle.Frosted -> if (dark) .62f else .56f
        MochiGlassStyle.Regular -> if (dark) .53f else .43f
    }
    val palette = AppUiTheme.palette
    val material = MochiGlass(style, palette.surface.copy(alpha = alpha), adaptive = false, fallback = palette.surface)
    val source = rememberMochiBackdrop(palette.background)
    val view = LocalView.current
    val page = remember(view, source) { PageSource(view, source) }
    return GlassButtonEffect(Modifier.mochiBackdropSource(source), Modifier.mochiHostLens(source, material, dark),
        LocalPageSource provides page)
}

@Composable
internal fun mochiEdge(height: Dp, radius: Dp, strength: () -> Float): Modifier? {
    if (!MochiGraphics.blur) return null
    return Modifier.mochiProgressiveBlur(MochiFadeEdges(top = height + 32.dp), radius) { strength() }
}

private class PageSource(val view: android.view.View, val source: MochiBackdrop)
private val LocalPageSource = compositionLocalOf<PageSource?> { null }

/** Only Mochi in-window overlays get this scope. A popup, nested overlay
 * or an independently themed preview never inherits its parent's capture. */
@Composable
internal fun MochiOverlayMaterial(content: @Composable () -> Unit) {
    val binding = LocalViewportOverlay.current ?: (LocalPageSource provides null)
    CompositionLocalProvider(binding, LocalViewportOverlay provides null) {
        ProvideOverlaySource(content)
    }
}

@Composable
private fun ProvideOverlaySource(content: @Composable () -> Unit) {
    val view = LocalView.current
    val source = LocalPageSource.current?.takeIf { it.view === view }?.source
    val palette = AppUiTheme.palette
    val dark = MochiTheme.colorScheme.isDark
    val materials = remember(source, palette, dark) {
        if (source == null) MochiMaterials(scrollEdge = null)
        else {
            val thick = MochiGlass(MochiGlassStyle.Thick, palette.surface.copy(alpha = if (dark) .82f else .76f),
                adaptive = false, fallback = palette.surface)
            val sheet = MochiGlass(MochiGlassStyle.Frosted, palette.surface.copy(alpha = if (dark) .76f else .68f),
                adaptive = false, fallback = palette.surface)
            MochiMaterials(scrollEdge = null, menu = thick, alert = thick, sheet = sheet)
        }
    }
    CompositionLocalProvider(LocalPageSource provides null, LocalMochiBackdrop provides source) {
        MochiMaterialsScope(materials, content)
    }
}
