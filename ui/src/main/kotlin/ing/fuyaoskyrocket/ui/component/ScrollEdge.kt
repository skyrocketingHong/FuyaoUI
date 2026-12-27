package ing.fuyaoskyrocket.ui.component

import ing.fuyaoskyrocket.ui.capabilities
import android.os.Build
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import ing.fuyaoskyrocket.ui.LocalGlassButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.layer.CompositingStrategy
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import ing.fuyaoskyrocket.ui.rememberBlurProgress
import ing.fuyaoskyrocket.ui.LocalAppearance
import ing.fuyaoskyrocket.ui.edgeStrength
import kotlin.math.ceil

/** Opaque vintage chrome and modern chrome without a readable backdrop both
 * need a clear title area. Clip the scrolling content without sampling it. */
private fun Modifier.protectChrome(height: Dp) = if (height == 0.dp) this else drawWithContent {
    clipRect(top = height.toPx().coerceAtMost(size.height)) { this@drawWithContent.drawContent() }
}

/** Keep the fixed foreground and unsafe media outside this modifier. */
@Composable
fun Modifier.FuyaoScrollEdge(height: Dp, distancePx: () -> Float, safe: Boolean = true): Modifier {
    val appearance = LocalAppearance.current
    if (!height.isSpecified || height < 0.dp) return this
    if (!safe || Build.VERSION.SDK_INT < 31 || !LocalView.current.isHardwareAccelerated ||
        !appearance.style.capabilities.backdrop) return protectChrome(height)

    // LibChecker animates the preference change, not the scroll distance. A
    // viewport below a fixed preview has zero overlap but still owns its 32 dp fade.
    val opacity = rememberBlurProgress(appearance.blur)
    if (!appearance.blur && opacity.value == 0f) return protectChrome(height)
    val radius = appearance.edgeRadius.coerceIn(2, 32).dp
    val reach = with(LocalDensity.current) { 24.dp.toPx() }
    val edge = skin.progressiveEdge(height, radius) {
        opacity.value * edgeStrength(distancePx(), reach, 0f)
    }
    if (edge != null) return then(edge)
    val radiusPx = with(LocalDensity.current) { radius.toPx() }
    if (Build.VERSION.SDK_INT >= 33) {
        val native = remember(radiusPx) {
            try {
                ProgressiveBlurEffect(radiusPx)
            } catch (_: IllegalArgumentException) {
                null
            } catch (_: UnsupportedOperationException) {
                null
            }
        }
        if (native != null) {
            val input = rememberGraphicsLayer()
            val band = rememberGraphicsLayer()
            return drawWithContent {
                val progress = opacity.value * edgeStrength(distancePx(), 24.dp.toPx(), 0f)
                if (progress <= 0f || size.isEmpty()) {
                    drawContent()
                    return@drawWithContent
                }
                val bar = height.toPx().coerceAtMost(size.height)
                // Anchor the ramp to the toolbar, independent of the status bar,
                // cutout and expanded title height. A tall inset must not dilute it.
                // Start inside the bar so a short tab bar keeps the strongest blur
                // over its upper part and still has it at the lower edge.
                val start = (bar - minOf(bar * 0.45f, 24.dp.toPx())).coerceAtLeast(0f)
                val edge = ceil(bar + 32.dp.toPx()).coerceAtMost(size.height).coerceAtLeast(start + 1f)
                val sampledHeight = ceil(edge + 3f * radiusPx).coerceAtMost(size.height).toInt()
                input.record { this@drawWithContent.drawContent() }
                band.renderEffect = native.create(start, edge, blendIntoSurface = true).asComposeRenderEffect()
                band.record(size = IntSize(size.width.toInt(), sampledHeight)) { drawLayer(input) }
                clipRect(top = edge) { drawLayer(input) }
                clipRect(bottom = edge) {
                    if (progress == 1f) {
                        band.alpha = 1f
                        band.blendMode = BlendMode.SrcOver
                        drawLayer(band)
                    } else {
                        // Keep the sharp input through the bar as well. Clipping it
                        // away cut the top edge at the first scrolled pixel, before
                        // the blurred sample had faded in.
                        drawContext.canvas.withSaveLayer(Rect(0f, 0f, size.width, edge), Paint()) {
                            drawLayer(input)
                            drawRect(Color.Black.copy(alpha = progress), blendMode = BlendMode.DstOut)
                            band.alpha = progress
                            band.blendMode = BlendMode.Plus
                            drawLayer(band)
                        }
                    }
                }
            }
        }
    }
    // Android 12 and GPUs without a usable runtime shader.
    val source = rememberGraphicsLayer()
    val light = rememberGraphicsLayer()
    val medium = rememberGraphicsLayer()
    val strong = rememberGraphicsLayer()
    val lightMask = rememberGraphicsLayer()
    val mediumMask = rememberGraphicsLayer()
    val strongMask = rememberGraphicsLayer()
    val masks = remember(lightMask, mediumMask, strongMask) { listOf(lightMask, mediumMask, strongMask) }
    val levels = remember(light, medium, strong) { listOf(light, medium, strong) }
    val blurs = remember(radiusPx) {
        List(3) { i ->
            val radius = radiusPx * (0.2f + 0.4f * i)
            radius to BlurEffect(radius, radius, TileMode.Clamp)
        }
    }

    return drawWithContent {
        val progress = opacity.value * edgeStrength(distancePx(), 24.dp.toPx(), 0f)
        if (progress <= 0f || size.isEmpty()) {
            drawContent()
            return@drawWithContent
        }
        val bar = height.toPx().coerceAtMost(size.height)
        // Start the transition below the measured bar. A fade confined to the
        // bar is already transparent where the first line starts scrolling under it.
        // Keep the same anchor as the shader path for short tab bars.
        val start = (bar - minOf(bar * 0.45f, 24.dp.toPx())).coerceAtLeast(0f)
        val edge = ceil(bar + 32.dp.toPx()).coerceAtMost(size.height).coerceAtLeast(start + 1f)
        val bounds = Rect(0f, 0f, size.width, edge)
        source.record { this@drawWithContent.drawContent() }
        clipRect(top = edge) { drawLayer(source) }
        clipRect(bottom = edge) {
            drawContext.canvas.withSaveLayer(bounds, Paint()) {
                drawLayer(source)
                levels.forEachIndexed { i, layer ->
                    val (radius, effect) = blurs[i]
                    val extent = edge - minOf(12.dp.toPx(), edge * .19f) * i
                    val pixels = ceil(extent + 3f * radius).coerceAtMost(size.height).toInt()
                    layer.renderEffect = effect
                    layer.record(size = IntSize(size.width.toInt(), pixels)) { drawLayer(source) }
                    val fadeStart = (extent - 40.dp.toPx()).coerceAtLeast(0f)
                    val mask = Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = progress), Color.Transparent),
                        startY = fadeStart, endY = extent,
                    )
                    // Mix premultiplied pixels even when the scrolling body is transparent.
                    // No theme color or overlay is painted across the lower edge.
                    val blend = masks[i]
                    blend.compositingStrategy = CompositingStrategy.Offscreen
                    blend.blendMode = BlendMode.Plus
                    blend.record(size = IntSize(size.width.toInt(), ceil(extent).toInt())) {
                        drawLayer(layer)
                        drawRect(mask, blendMode = BlendMode.DstIn)
                    }
                    drawRect(mask, blendMode = BlendMode.DstOut)
                    drawLayer(blend)
                }
                // Match the shader's non-zero upper bound on Android 12. This is
                // an alpha mask on the sampled content, never a painted background.
                // It follows progress like the shader, so the first scrolled pixel
                // keeps the sharp content instead of dimming the top at once.
                val fade = Brush.verticalGradient(
                    listOf(Color.Black.copy(alpha = 1f - PROGRESSIVE_SURFACE_TINT_ALPHA * progress), Color.Black),
                    startY = start,
                    endY = edge,
                )
                drawRect(fade, blendMode = BlendMode.DstIn)
            }
        }
    }
}

/** For existing keyed lists with their own layout, drag targets or sticky rows.
 * Apply once to the list, outside its scrolling content and below its fixed actions. */
@Composable
fun Modifier.FuyaoScrollEdge(height: Dp, state: LazyListState, safe: Boolean = true): Modifier {
    return viewportEdge(height, safe) {
        if (state.firstVisibleItemIndex > 0) Float.MAX_VALUE else state.firstVisibleItemScrollOffset.toFloat()
    }
}

@Composable
fun Modifier.FuyaoScrollEdge(height: Dp, state: ScrollState, safe: Boolean = true): Modifier =
    viewportEdge(height, safe) { state.value.toFloat() }

@Composable
private fun Modifier.viewportEdge(height: Dp, safe: Boolean, distance: () -> Float): Modifier {
    val source = if (safe) LocalGlassButton.current?.source ?: Modifier else Modifier
    // A short Miuix page can move under the toolbar while its logical scroll
    // position stays at zero. Follow the actual damped displacement through rebound.
    val offset = remember { mutableFloatStateOf(0f) }
    // Record the finished scroll edge so the lens cannot reveal the sharp layer beneath it.
    return then(source)
        .FuyaoScrollEdge(height, { distance() - offset.floatValue }, safe)
        .verticalFeedback { offset.floatValue = it }
}
