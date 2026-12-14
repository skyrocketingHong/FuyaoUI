package ing.fuyaoskyrocket.ui.component

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.*
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import ing.fuyaoskyrocket.ui.LocalAppearance
import ing.fuyaoskyrocket.ui.edgeStrength
import kotlin.math.ceil

/** Attach only to a safe scrolling body. The title and any fixed preview stay outside this layer. */
@Composable
fun Modifier.FuyaoScrollEdge(height: Dp, distancePx: () -> Float, safe: Boolean = true): Modifier {
    val appearance = LocalAppearance.current
    if (!safe || Build.VERSION.SDK_INT < 31 || !LocalView.current.isHardwareAccelerated ||
        !appearance.style.effects || !appearance.blur || height <= 0.dp) return this
    val source = rememberGraphicsLayer()
    val blurred = rememberGraphicsLayer()
    val masked = rememberGraphicsLayer()
    return drawWithContent {
        val edge = height.toPx().coerceAtMost(size.height)
        val intensity = edgeStrength(distancePx(), edge, 0f)
        if (intensity == 0f || size.isEmpty()) {
            drawContent()
        } else {
            val radius = 18.dp.toPx() * intensity
            val extent = IntSize(size.width.toInt(), ceil(edge + radius * 3).toInt().coerceAtMost(size.height.toInt()))
            source.record { this@drawWithContent.drawContent() }
            val transition = ceil(edge).coerceAtMost(size.height)
            clipRect(top = transition) { drawLayer(source) }
            val stops = List(17) { i -> Color.Black.copy(alpha = edgeStrength(intensity, 1f, i / 16f)) }
            val mask = Brush.verticalGradient(stops, endY = edge)
            blurred.renderEffect = BlurEffect(radius, radius, TileMode.Clamp)
            blurred.record(size = extent) { drawLayer(source) }
            masked.compositingStrategy = androidx.compose.ui.graphics.layer.CompositingStrategy.Offscreen
            masked.record(size = IntSize(extent.width, ceil(edge).toInt())) {
                drawLayer(blurred)
                drawRect(mask, blendMode = BlendMode.DstIn)
            }
            // Remove exactly the fraction we replace. Transparent text must not leave a sharp ghost.
            masked.blendMode = BlendMode.Plus
            clipRect(bottom = transition) {
                drawContext.canvas.withSaveLayer(Rect(Offset.Zero, size), Paint()) {
                    drawLayer(source)
                    drawRect(mask, blendMode = BlendMode.DstOut)
                    drawLayer(masked)
                }
            }
        }
    }
}
