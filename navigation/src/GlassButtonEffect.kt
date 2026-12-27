package ing.fuyaoskyrocket.ui

import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput

/** Each page owns a fresh pair. Only its approved scrolling body supplies the backdrop. */
class GlassButtonEffect internal constructor(
    val source: Modifier,
    val button: Modifier,
    internal val overlay: ProvidedValue<*>?,
) {
    constructor(source: Modifier, button: Modifier) : this(source, button, null)
}

// A nested, unapproved viewport must explicitly shadow its parent.
internal val LocalViewportOverlay = compositionLocalOf<ProvidedValue<*>?> { null }

@Composable
internal fun viewportOverlay(safe: Boolean) =
    LocalViewportOverlay provides LocalGlassButton.current?.overlay?.takeIf { safe }

typealias GlassButtonFactory = @Composable () -> GlassButtonEffect?

val LocalGlassButtonFactory = staticCompositionLocalOf<GlassButtonFactory?> { null }
internal val LocalGlassButton = staticCompositionLocalOf<GlassButtonEffect?> { null }

@Composable
internal fun PageGlass(enabled: Boolean, content: @Composable () -> Unit) {
    val effect = if (enabled) rememberToolbarEffect(allowSource = true) else null
    CompositionLocalProvider(LocalGlassButton provides effect, LocalViewportOverlay provides null, content = content)
}

@Composable
private fun rememberToolbarEffect(allowSource: Boolean = false): GlassButtonEffect? {
    val appearance = LocalAppearance.current
    if (!appearance.style.capabilities.backdrop || !appearance.toolbarGlass) return null
    val factory = LocalGlassButtonFactory.current ?: return null
    // Only a viewport with explicit consent can install a sampled skin lens.
    if (allowSource) LocalAppUiTheme.current.renderers.toolbarGlass()?.let { return it }
    return factory()
}

/** A toolbar can render a lens even when the viewport is private or fixed.
 * Only the page-level effect registers a backdrop. The fallback uses just
 * the button modifier, leaving the preview, media or log outside the source. */
@Composable
internal fun toolbarLens(enabled: Boolean = true): Modifier? {
    val face = (LocalGlassButton.current ?: rememberToolbarEffect())?.button ?: return null
    if (!enabled || !LocalAppMotionEnabled.current) return face

    // Observe the native button's pointer stream. No extra click handler, semantics or haptic.
    var pressed by remember { mutableStateOf(false) }
    var origin by remember { mutableStateOf(Offset.Zero) }
    val light by animateFloatAsState(if (pressed) 1f else 0f, tween(if (pressed) 100 else 180), label = "Lens")
    return Modifier.pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            origin = down.position
            pressed = true
            try {
                while (true) {
                    val touch = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
                    if (!touch.pressed || touch.position.x !in 0f..size.width.toFloat() ||
                        touch.position.y !in 0f..size.height.toFloat()) break
                    origin = touch.position
                }
            } finally {
                pressed = false
            }
        }
    }.graphicsLayer {
        scaleX = 1f + .035f * light
        scaleY = scaleX
    }.then(face).drawWithContent {
        if (light > 0f && !size.isEmpty()) {
            drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = .16f), Color.Transparent),
                center = origin, radius = size.minDimension * .75f), alpha = light)
        }
        drawContent()
    }
}
