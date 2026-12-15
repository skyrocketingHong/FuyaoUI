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
    val appearance = LocalAppearance.current
    val effect = if (enabled && appearance.style.effects && appearance.glass)
        LocalGlassButtonFactory.current?.invoke() else null
    CompositionLocalProvider(LocalGlassButton provides effect, content = content)
}
