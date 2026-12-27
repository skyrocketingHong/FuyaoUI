package ing.fuyaoskyrocket.ui.app

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import ing.fuyaoskyrocket.ui.motion.DetailEasing

internal class TitleHost(val layout: SharedTransitionScope, val millis: Int)
internal val LocalTitleHost = staticCompositionLocalOf<TitleHost?> { null }
internal class TitlePage(val scope: AnimatedVisibilityScope, val route: String, val source: String?)
internal val LocalTitlePage = compositionLocalOf<TitlePage?> { null }
internal val LocalRowTarget = compositionLocalOf<String?> { null }

@Composable
internal fun Modifier.linkTitle(
    target: String? = LocalRowTarget.current,
    heading: Boolean = false,
    back: Boolean = false,
    nativeRow: Boolean = false,
): Modifier {
    val host = LocalTitleHost.current ?: return this
    val page = LocalTitlePage.current ?: return this
    val key = when {
        back -> "parent" to (page.source ?: return this)
        heading -> (page.source ?: "parent") to page.route
        else -> page.route to (target ?: return this)
    }
    // String-only native preferences own their label. Hand off their measured
    // bounds early so trailing controls do not travel into the toolbar.
    val fade = if (nativeRow) host.millis / 6 else host.millis / 2
    return with(host.layout) {
        this@linkTitle.sharedBounds(
            rememberSharedContentState(key), page.scope,
            boundsTransform = { _, _ -> tween(host.millis, easing = DetailEasing) },
            resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(ContentScale.Fit),
            enter = fadeIn(tween(fade, delayMillis = if (nativeRow) host.millis - fade else 0)),
            exit = fadeOut(tween(fade)),
        )
    }
}
