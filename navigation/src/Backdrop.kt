package ing.fuyaoskyrocket.ui

import android.view.View
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp

internal class BackdropSource(val layer: GraphicsLayer, val priority: Int) {
    var position by mutableStateOf(Offset.Unspecified)
}

internal class BackdropRegistry(val view: View) {
    val sources = mutableStateListOf<BackdropSource>()
    val drawOrder by derivedStateOf { sources.sortedBy { it.priority } }
    var recording by mutableStateOf(false)
}

internal val LocalGlassBackdrop = compositionLocalOf<BackdropRegistry?> { null }

/**
 * Opt-in only. Wrap an ordinary UI or SDR subtree. Never put a media viewport,
 * camera, exported canvas or the navigation host itself inside this scope.
 */
@Composable
fun FuyaoNavigationBackdrop(
    modifier: Modifier = Modifier,
    priority: Int = 0,
    content: @Composable () -> Unit,
) {
    val capture = modifier.FuyaoNavigationBackdrop(priority)
    CompositionLocalProvider(LocalGlassBackdrop provides null) {
        Box(capture, propagateMinConstraints = true) { content() }
    }
}

/** Use on a leaf SDR layer only. Never attach to the host, a media viewport or an export canvas. */
@Composable
fun Modifier.FuyaoNavigationBackdrop(priority: Int = 0): Modifier {
    val owner = LocalGlassBackdrop.current
    var capture: Modifier = Modifier
    if (owner != null && owner.view === LocalView.current) {
        val layer = rememberGraphicsLayer()
        val entry = remember(layer, priority) { BackdropSource(layer, priority) }
        DisposableEffect(owner, entry) {
            owner.sources.add(entry)
            onDispose { owner.sources.remove(entry) }
        }
        capture = Modifier.onGloballyPositioned { entry.position = it.positionInRoot() }
            .drawWithContent {
                if (owner.recording) {
                    layer.record { this@drawWithContent.drawContent() }
                    drawLayer(layer)
                } else drawContent()
            }
    }
    return then(capture)
}

class DockBackground internal constructor(
    private val owner: BackdropRegistry,
    private val surface: Color,
    private val opacity: () -> Float,
) {
    /** Draw only registered layers, in root coordinates, for the active dock renderer. */
    fun drawSources(scope: DrawScope, origin: Offset) = with(scope) {
        drawRect(surface)
        drawLayers(origin)
    }

    /** Native glass filters may record a smaller texture. Keep its base and animated
     * tint at texture size and downscale only the registered full-resolution layers. */
    internal fun drawBarSource(scope: DrawScope, origin: Offset, downscale: Float) = with(scope) {
        drawRect(surface)
        scale(1f / downscale, pivot = Offset.Zero) { drawLayers(origin) }
        drawRect(surface.copy(alpha = opacity()))
    }

    private fun DrawScope.drawLayers(origin: Offset) {
        if (!origin.isSpecified || !owner.recording) return
        owner.drawOrder.forEach { source ->
            if (source.position.isSpecified && !source.layer.isReleased) {
                val offset = source.position - origin
                translate(offset.x, offset.y) { drawLayer(source.layer) }
            }
        }
    }

    @Composable
    fun modifier(refraction: RenderEffect? = null): Modifier {
        val layer = rememberGraphicsLayer()
        var position by remember { mutableStateOf(Offset.Unspecified) }
        return Modifier.onGloballyPositioned { position = it.positionInRoot() }.drawWithContent {
            val origin = position
            if (origin.isSpecified && owner.recording) {
                layer.renderEffect = refraction
                layer.record { drawSources(this, origin) }
                // A RenderEffect expands the layer beyond the bar by its filter kernel.
                // Only the measured bar may composite that backdrop over the page.
                clipRect {
                    drawLayer(layer)
                    drawRect(surface.copy(alpha = opacity()))
                }
            } else drawRect(surface)
            drawContent()
        }
    }
}
