package ing.fuyaoskyrocket.ui.glass

import android.os.Build
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import ing.fuyaoskyrocket.ui.GlassBar
import ing.fuyaoskyrocket.ui.LocalGlassButtonFactory
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.*
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import ing.fuyaoskyrocket.ui.AppUiTheme
import ing.fuyaoskyrocket.ui.GlassButtonEffect

/** Prism's TonalButtonSize.bar and LiquidGlassStyle.regular, using Kyant's
 * circular lens on the same view. The icon remains a native foreground control. */
@Composable
fun rememberGlassButtonEffect(): GlassButtonEffect? {
    if (Build.VERSION.SDK_INT < 33 || !LocalView.current.isHardwareAccelerated) return null
    val palette = AppUiTheme.palette
    val dark = palette.background.luminance() < .5f
    val tint = if (dark) palette.secondarySurface.copy(alpha = .62f) else Color(0x8afdfdfd)
    val surface = rememberCanvasBackdrop { drawRect(palette.background) }
    val layer = rememberLayerBackdrop()
    val backdrop = rememberCombinedBackdrop(surface, layer)
    val button = Modifier.drawBackdrop(
        backdrop = backdrop, shape = { CircleShape },
        effects = {
            padding = 24.dp.toPx()
            vibrancy()
            blur(2.5.dp.toPx())
            // The 44 dp button has a smaller bevel than a full navigation dock.
            lens(8.dp.toPx(), 12.dp.toPx(), depthEffect = true)
        },
        highlight = { Highlight(alpha = .38f) },
        shadow = { Shadow(radius = 3.dp, color = Color.Black.copy(alpha = if (dark) .12f else .055f)) },
        onDrawSurface = { drawRect(tint) },
    )
    return GlassButtonEffect(Modifier.layerBackdrop(layer), button)
}

/** Install once outside the host graph. Each scaffold owns its button backdrop,
 * while the navigation bar records only explicitly registered SDR layers. */
@Composable
fun FuyaoGlassNavigation(content: @Composable (GlassBar?) -> Unit) {
    val bar = rememberGlassBar()
    CompositionLocalProvider(LocalGlassButtonFactory provides { rememberGlassButtonEffect() }) {
        content(bar)
    }
}
