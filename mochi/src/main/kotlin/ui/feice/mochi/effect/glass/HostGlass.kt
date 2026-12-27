// SPDX-License-Identifier: Apache-2.0
package ui.feice.mochi.effect.glass

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import ui.feice.mochi.theme.MochiGlass
import ui.feice.mochi.theme.MochiGlassStyle

/** Host-bound lens. Never request a window sample, merge with other surfaces
 * or activate the optional upstream liquid engine. */
public fun Modifier.mochiHostLens(backdrop: MochiBackdrop, material: MochiGlass, dark: Boolean): Modifier {
    require(!material.adaptive)
    val tint = material.tint ?: material.fallbackColor(dark)
    val thick = material.style == MochiGlassStyle.Thick
    if (Build.VERSION.SDK_INT < 33 || material.style == MochiGlassStyle.Frosted) {
        return clip(CircleShape)
            .mochiBackdropBlur(backdrop.layer, sigma = if (thick) 12.dp else 7.dp, saturation = 1.08f, padEdges = true)
            .background(tint)
    }
    return drawBackdrop(
        backdrop = backdrop.layer,
        shape = { CircleShape },
        effects = {
            padding = 24.dp.toPx()
            vibrancy()
            blur(if (thick) 8.dp.toPx() else 3.dp.toPx())
            lens(7.dp.toPx(), if (thick) 7.dp.toPx() else 10.dp.toPx(), depthEffect = true)
        },
        highlight = { Highlight(alpha = if (dark) .36f else .28f) },
        shadow = { Shadow(radius = 3.dp, color = Color.Black.copy(alpha = if (dark) .12f else .05f)) },
        onDrawSurface = { drawRect(tint) },
    )
}

/** Same-window overlays inherit only the already registered page layer. Animated
 * or merged outlines stay on the upstream opaque path until their shape settles. */
internal fun Modifier.hostOverlayMaterial(
    source: com.kyant.backdrop.Backdrop,
    material: MochiGlass,
    shape: androidx.compose.ui.graphics.Shape,
    fallback: Color,
    dynamicOutline: Boolean,
): Modifier {
    val tint = material.tint
    if (material.adaptive || dynamicOutline || tint == null || Build.VERSION.SDK_INT < 31) {
        return background(fallback, shape)
    }
    val blur = if (material.style == MochiGlassStyle.Thick) 18.dp else 12.dp
    return clip(shape).mochiBackdropBlur(source, blur, saturation = 1.05f, padEdges = true).background(tint)
}
