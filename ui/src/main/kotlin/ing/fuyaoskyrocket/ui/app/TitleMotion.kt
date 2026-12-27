package ing.fuyaoskyrocket.ui.app

import android.os.Bundle
import android.util.Log
import androidx.compose.animation.*
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.core.os.bundleOf
import androidx.navigation.FloatingWindow
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavHostController
import ing.fuyaoskyrocket.ui.motion.DetailEasing
import java.util.UUID

internal class TitleHost(
    val layout: SharedTransitionScope,
    val controller: NavHostController,
    val millis: Int,
    val popMillis: Int,
    val debug: Boolean,
)

private const val TitleLink = "fuyaoui.title.link"
internal val LocalTitleHost = staticCompositionLocalOf<TitleHost?> { null }
internal val LocalTitlePage = compositionLocalOf<TitlePage?> { null }
private val LocalRowTarget = compositionLocalOf<RowTitle?> { null }
private val LocalLinkHeading = compositionLocalOf { true }

private class RowTitle(val key: String) {
    var coordinates: LayoutCoordinates? = null
}

internal fun NavBackStackEntry.hasTitleFrom(previous: NavBackStackEntry): Boolean =
    savedStateHandle.get<Bundle>(TitleLink)?.getString("from") == previous.id

internal class TitlePage(val scope: AnimatedVisibilityScope, val entry: NavBackStackEntry, val forward: Boolean) {
    private val link = entry.savedStateHandle.get<Bundle>(TitleLink)
    val heading = link?.getString("row") ?: entry.id
    val parent = link?.getString("parent")
    var target by mutableStateOf<SharedTransitionScope.SharedContentState?>(null)
}

/** Secondary panes can contain navigable rows but must not register a second page heading. */
@Composable
fun UnlinkedTitle(unlinked: Boolean = true, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalLinkHeading provides (LocalLinkHeading.current && !unlinked), content = content)
}

/** Listen only for this click. Navigation dispatches the new destination before
 * publishing its entry to Compose. Rejections, replacements and external intents
 * leave no pending source, even when the callback throws. */
private fun TitleHost.open(page: TitlePage, row: RowTitle, onOpen: () -> Unit) {
    if (controller.currentBackStackEntry !== page.entry) return
    val bounds = row.coordinates?.takeIf { it.isAttached }?.boundsInRoot()
    if (bounds == null || bounds.isEmpty) {
        if (debug) Log.d("FuyaoTitle", "fallback=no_visible_label")
        onOpen()
        return
    }
    val listener = NavController.OnDestinationChangedListener { nav, _, _ ->
        val next = nav.currentBackStackEntry ?: return@OnDestinationChangedListener
        if (next !== page.entry && nav.previousBackStackEntry === page.entry && next.destination !is FloatingWindow) {
            // Only opaque tokens survive process recreation. Do not persist text or coordinates.
            next.savedStateHandle[TitleLink] = bundleOf(
                "from" to page.entry.id, "row" to row.key, "parent" to page.heading,
            )
            if (debug) Log.d("FuyaoTitle", "source=$bounds")
        }
    }
    controller.addOnDestinationChangedListener(listener)
    try {
        onOpen()
    } finally {
        controller.removeOnDestinationChangedListener(listener)
    }
}

@Composable
fun NavigationTitleSource(onOpen: () -> Unit, content: @Composable (() -> Unit) -> Unit) {
    val host = LocalTitleHost.current
    val page = LocalTitlePage.current
    if (host == null || page == null) {
        content(onOpen)
        return
    }
    val key = rememberSaveable { UUID.randomUUID().toString() }
    val row = remember(key) { RowTitle(key) }
    CompositionLocalProvider(LocalRowTarget provides row) {
        content { host.open(page, row, onOpen) }
    }
}

/** A source token is just a candidate. Delay the body only if the two actual labels
 * matched in the same layout. With no heading, use a regular full-page crossfade. */
internal fun titlePageAlpha(progress: Float, matched: Boolean): Float {
    val fraction = if (matched) 2f * progress - 1f else progress
    return FastOutSlowInEasing.transform(fraction.coerceIn(0f, 1f))
}

@Composable
internal fun Modifier.titleEntrance(page: TitlePage, host: TitleHost): Modifier {
    if (!page.forward || page.parent == null || page.scope.transition.currentState != EnterExitState.PreEnter) return this
    val progress by page.scope.transition.animateFloat(transitionSpec = {
        if (initialState == EnterExitState.PreEnter) tween(host.millis, easing = LinearEasing) else snap()
    }, label = "Title entrance") { if (it == EnterExitState.PreEnter) 0f else 1f }
    if (host.debug) LaunchedEffect(page) {
        snapshotFlow { (progress * 4).toInt() to (page.target?.isMatchFound == true) }.collect { (step, match) ->
            Log.d("FuyaoTitle", "progress=${step * 25}% matched=$match" +
                if (!match && step > 0) " fallback=unmatched_label" else "")
        }
    }
    return graphicsLayer { alpha = titlePageAlpha(progress, page.target?.isMatchFound == true) }
}

@Composable
fun Modifier.linkTitle(): Modifier = linkTitle(heading = false, back = false)

@Composable
internal fun Modifier.linkTitle(heading: Boolean = false, back: Boolean = false): Modifier {
    val host = LocalTitleHost.current ?: return this
    val page = LocalTitlePage.current ?: return this
    val duration = if (page.forward) host.millis else host.popMillis
    if (duration == 0 || (back || heading) && !LocalLinkHeading.current) return this
    val row = if (heading || back) null else LocalRowTarget.current ?: return this
    val key = when {
        back -> page.parent ?: return this
        heading -> page.heading
        else -> requireNotNull(row).key
    }
    return with(host.layout) {
        val state = rememberSharedContentState(key)
        if (heading && page.parent != null) DisposableEffect(page, state) {
            page.target = state
            onDispose { if (page.target === state) page.target = null }
        }
        val label = if (row != null) this@linkTitle.onGloballyPositioned { row.coordinates = it }
            else this@linkTitle
        // The incoming heading supplies the single moving glyph layer. Keep both
        // native endpoints visible if the other endpoint is absent.
        val single = page.forward && (row != null || heading && page.parent != null)
        val shared = label.sharedBounds(
            state, page.scope,
            boundsTransform = { start, end ->
                if (host.debug && heading && page.forward) {
                    Log.d("FuyaoTitle", "matched=true start=$start end=$end durationMs=$duration")
                }
                tween(duration, easing = DetailEasing)
            },
            resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(ContentScale.Fit, Alignment.CenterStart),
            enter = if (single) EnterTransition.None else fadeIn(tween(duration / 2)),
            exit = if (row != null && single) ExitTransition.None else fadeOut(tween(duration / 2)),
        )
        if (row == null || !single) shared else shared.drawWithContent {
            if (!state.isMatchFound || !isTransitionActive ||
                page.scope.transition.targetState == EnterExitState.Visible) drawContent()
        }
    }
}
