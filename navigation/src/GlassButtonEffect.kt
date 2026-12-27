package ing.fuyaoskyrocket.ui

import androidx.compose.runtime.*
import androidx.compose.ui.Modifier

/** Each page owns a fresh pair. Only its approved scrolling body supplies the backdrop. */
class GlassButtonEffect(val source: Modifier, val button: Modifier)
typealias GlassButtonFactory = @Composable () -> GlassButtonEffect?

val LocalGlassButtonFactory = staticCompositionLocalOf<GlassButtonFactory?> { null }
internal val LocalGlassButton = staticCompositionLocalOf<GlassButtonEffect?> { null }

@Composable
internal fun PageGlass(enabled: Boolean, content: @Composable () -> Unit) {
    val effect = if (enabled) rememberToolbarEffect() else null
    CompositionLocalProvider(LocalGlassButton provides effect, content = content)
}

@Composable
private fun rememberToolbarEffect(): GlassButtonEffect? {
    val appearance = LocalAppearance.current
    if (!appearance.style.capabilities.backdrop || !appearance.toolbarGlass) return null
    return LocalGlassButtonFactory.current?.invoke()
}

/** A toolbar can render a lens even when the viewport is private or fixed.
 * Only the page-level effect registers a backdrop. The fallback uses just
 * the button modifier, leaving the preview, media or log outside the source. */
@Composable
internal fun toolbarLens(): Modifier? =
    (LocalGlassButton.current ?: rememberToolbarEffect())?.button
