package ing.fuyaoskyrocket.ui.mochi

import android.os.Build
import androidx.compose.runtime.Composable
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
    return GlassButtonEffect(Modifier.mochiBackdropSource(source), Modifier.mochiHostLens(source, material, dark))
}

@Composable
internal fun mochiEdge(height: Dp, radius: Dp, strength: () -> Float): Modifier? {
    if (!MochiGraphics.blur) return null
    return Modifier.mochiProgressiveBlur(MochiFadeEdges(top = height + 32.dp), radius) { strength() }
}
