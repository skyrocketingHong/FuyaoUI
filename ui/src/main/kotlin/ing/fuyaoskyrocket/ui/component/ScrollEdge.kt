package ing.fuyaoskyrocket.ui.component

import android.os.Build
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import ing.fuyaoskyrocket.ui.LocalAppMotionEnabled
import ing.fuyaoskyrocket.ui.LocalAppearance
import ing.fuyaoskyrocket.ui.edgeStrength
import kotlin.math.ceil

/** Keep the fixed foreground and unsafe media outside this modifier. */
@Composable
fun Modifier.FuyaoScrollEdge(height: Dp, distancePx: () -> Float, safe: Boolean = true): Modifier {
    val appearance = LocalAppearance.current
    if (!safe || Build.VERSION.SDK_INT < 31 || !LocalView.current.isHardwareAccelerated ||
        !appearance.style.effects || !height.isSpecified || height < 0.dp) return this

    // LibChecker animates the preference change, not the scroll distance. A
    // viewport below a fixed preview has zero overlap but still owns its 32 dp fade.
    val opacity = animateFloatAsState(if (appearance.blur) 1f else 0f,
        if (LocalAppMotionEnabled.current) tween(500, easing = FastOutSlowInEasing) else snap(),
        label = "ScrollEdgeVisibility")
    if (!appearance.blur && opacity.value == 0f) return this
    val radiusPx = with(LocalDensity.current) { appearance.edgeRadius.coerceIn(2, 32).dp.toPx() }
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
                val edge = ceil(height.toPx() + 32.dp.toPx()).coerceAtMost(size.height)
                val sampledHeight = ceil(edge + 3f * radiusPx).coerceAtMost(size.height).toInt()
                input.record { this@drawWithContent.drawContent() }
                band.renderEffect = native.create(0f, edge, blendIntoSurface = true).asComposeRenderEffect()
                band.record(size = IntSize(size.width.toInt(), sampledHeight)) { drawLayer(input) }
                clipRect(top = edge) { drawLayer(input) }
                clipRect(bottom = edge) {
                    if (progress == 1f) {
                        band.alpha = 1f
                        band.blendMode = BlendMode.SrcOver
                        drawLayer(band)
                    } else {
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
        val bar = height.toPx()
        // Start the transition below the measured bar. A fade confined to the
        // bar is already transparent where the first line starts scrolling under it.
        val edge = ceil(bar + 32.dp.toPx()).coerceAtMost(size.height)
        val bounds = Rect(0f, 0f, size.width, edge)
        source.record { this@drawWithContent.drawContent() }
        clipRect(top = edge) { drawLayer(source) }
        clipRect(bottom = edge) {
            drawContext.canvas.withSaveLayer(bounds, Paint()) {
                drawLayer(source)
                levels.forEachIndexed { i, layer ->
                    val (radius, effect) = blurs[i]
                    val extent = edge * (1f - i * .19f)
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
            }
        }
    }
}
