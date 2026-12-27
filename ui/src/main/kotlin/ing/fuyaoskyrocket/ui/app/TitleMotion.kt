package ing.fuyaoskyrocket.ui.app

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import java.util.UUID
import androidx.compose.ui.layout.ContentScale
import ing.fuyaoskyrocket.ui.motion.DetailEasing

internal class TitleHost(
    val layout: SharedTransitionScope,
    val controller: NavHostController,
    val millis: Int,
    val popMillis: Int,
)

internal const val TitleOrigin = "fuyaoui.title.origin"
private const val SourceRow = "fuyaoui.title.row"
private const val ParentTitle = "fuyaoui.title.parent"
internal val LocalTitleHost = staticCompositionLocalOf<TitleHost?> { null }
internal val LocalTitlePage = compositionLocalOf<TitlePage?> { null }
private val LocalRowTarget = compositionLocalOf<String?> { null }
private val LocalLinkHeading = compositionLocalOf { true }

internal class TitlePage(val scope: AnimatedVisibilityScope, val entry: NavBackStackEntry, val forward: Boolean) {
    val heading = entry.savedStateHandle.get<String>(SourceRow) ?: entry.id
    val parent = entry.savedStateHandle.get<String>(ParentTitle)
}

/** Secondary panes can contain navigable rows but must not register a second page heading. */
@Composable
fun UnlinkedTitle(unlinked: Boolean = true, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalLinkHeading provides (LocalLinkHeading.current && !unlinked), content = content)
}

/** Attach only the clicked row to an actual push. A dialog, rejected command, tab
 * selection or replacement must never leave an anchor for the next navigation.
 * Save tokens only, never route arguments, labels or business content. */
@Composable
fun NavigationTitleSource(onOpen: () -> Unit, content: @Composable (() -> Unit) -> Unit) {
    val controller = LocalTitleHost.current?.controller
    val page = LocalTitlePage.current
    if (controller == null || page == null) {
        content(onOpen)
        return
    }
    val row = rememberSaveable { UUID.randomUUID().toString() }
    CompositionLocalProvider(LocalRowTarget provides row) {
        content {
            if (controller.currentBackStackEntry === page.entry) {
                onOpen()
                val next = controller.currentBackStackEntry
                if (next != null && next !== page.entry && controller.previousBackStackEntry === page.entry &&
                    next.destination !is androidx.navigation.FloatingWindow) {
                    next.savedStateHandle[TitleOrigin] = page.entry.id
                    next.savedStateHandle[SourceRow] = row
                    next.savedStateHandle[ParentTitle] = page.heading
                }
            }
        }
    }
}

@Composable
fun Modifier.linkTitle(): Modifier = linkTitle(nativeRow = false)

@Composable
internal fun Modifier.linkTitle(
    heading: Boolean = false,
    back: Boolean = false,
    nativeRow: Boolean = false,
): Modifier {
    val host = LocalTitleHost.current ?: return this
    val page = LocalTitlePage.current ?: return this
    val duration = if (page.forward) host.millis else host.popMillis
    if (duration == 0) return this
    if ((back || heading) && !LocalLinkHeading.current) return this
    val key = when {
        back -> page.parent ?: return this
        heading -> page.heading
        else -> LocalRowTarget.current ?: return this
    }
    // String-only native preferences own their label. Hand off their measured
    // bounds early so trailing controls do not travel into the toolbar.
    val fade = if (nativeRow) duration / 6 else duration / 2
    return with(host.layout) {
        this@linkTitle.sharedBounds(
            rememberSharedContentState(key), page.scope,
            boundsTransform = { _, _ -> tween(duration, easing = DetailEasing) },
            resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(ContentScale.Fit),
            enter = fadeIn(tween(fade, delayMillis = if (nativeRow) duration - fade else 0)),
            exit = fadeOut(tween(fade)),
        )
    }
}
