package ing.fuyaoskyrocket.ui.component

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import ing.fuyaoskyrocket.ui.app.linkTitle
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ing.fuyaoskyrocket.ui.*
import ing.fuyaoskyrocket.ui.R
import ing.fuyaoskyrocket.ui.material.LocalMaterialGroup
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

internal val LocalAppContentPadding = compositionLocalOf { PaddingValues() }

/** A dialog, popup or sheet has its own viewport and no access to the page recording. */
@Composable
internal fun OverlayContent(content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalGlassBackdrop provides null,
        LocalViewportOverlay provides null,
        LocalGlassButtonFactory provides null,
        LocalGlassButton provides null,
        LocalMaterialGroup provides false,
        LocalAppContentPadding provides PaddingValues(),
        LocalDockHeight provides 0.dp,
        content = content,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FuyaoTopAppBar(
    title: String,
    modifier: Modifier = Modifier,
    back: (() -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
) = FuyaoTopAppBar(title, modifier, back, actions, Modifier)

/** Attach shared-title and keyboard focus modifiers to the actual endpoints. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FuyaoTopAppBar(
    title: String,
    modifier: Modifier = Modifier,
    back: (() -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
    titleModifier: Modifier,
    backModifier: Modifier = Modifier,
    fixed: Boolean = false,
) {
    val behavior = if (fixed) null else LocalTitleScroll.current
    if (behavior != null && AppUiTheme.capabilities.collapsingTitle) {
        CollapsingTopBar(title, back, actions, behavior, modifier, titleModifier.linkTitle(heading = true), backModifier.linkTitle(back = true))
        return
    }
    skin.RenderTopAppBar(title, modifier, back, actions, titleModifier.linkTitle(heading = true), backModifier.linkTitle(back = true))
}

@Composable
fun FuyaoSearchTopBar(query: String, onChange: (String) -> Unit, hint: String, onClose: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        FuyaoToolbarAction(AppSymbol.Back, stringResource(R.string.fuyao_back), onClose)
        FuyaoSearchField(query, onChange, hint, Modifier.weight(1f))
    }
}

@Composable
fun FuyaoSelectionBar(title: String, onClose: () -> Unit, actions: @Composable RowScope.() -> Unit) {
    skin.RenderSelectionBar(title, onClose, actions)
}

/** Pass the padding into the scrollable, keeping the viewport full height. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FuyaoScaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    insets: WindowInsets = WindowInsets.safeDrawing,
    bottomBar: (@Composable () -> Unit)? = null,
    content: @Composable (PaddingValues) -> Unit,
) = FuyaoScaffold(true, modifier, topBar, insets, bottomBar, content)

/** One toolbar and one approved scroll source per scaffold. Use false for media,
 * side-by-side independent viewports and unrecordable content. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FuyaoScaffold(
    safeToRecord: Boolean,
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    insets: WindowInsets = WindowInsets.safeDrawing,
    bottomBar: (@Composable () -> Unit)? = null,
    content: @Composable (PaddingValues) -> Unit,
) {
    PageGlass(safeToRecord) {
        ScaffoldLayout(modifier, topBar, insets, bottomBar, content)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ScaffoldLayout(
    modifier: Modifier,
    topBar: @Composable () -> Unit,
    insets: WindowInsets,
    bottomBar: (@Composable () -> Unit)?,
    content: @Composable (PaddingValues) -> Unit,
    sheet: Boolean = false,
) {
    val density = LocalDensity.current
    val room = with(density) { LocalWindowInfo.current.containerSize.height.toDp() }
    val flexible = AppUiTheme.capabilities.collapsingTitle && LocalAppMotionEnabled.current &&
        room >= 480.dp * density.fontScale.coerceAtLeast(1f)
    // Empty and contextual bars have zero travel. Only the title in this
    // scaffold can activate its own scroll range.
    val scroll = if (flexible) {
        val state = rememberTopAppBarState(initialHeightOffsetLimit = 0f)
        // Miuix rebound consumes unhandled post-scroll deltas. Expand during
        // pre-scroll so even a slow drag on a short page reaches the title.
        if (skin.rebound)
            TopAppBarDefaults.enterAlwaysScrollBehavior(state)
        else TopAppBarDefaults.exitUntilCollapsedScrollBehavior(state)
    } else null
    val frame = if (scroll == null) modifier else modifier.nestedScroll(scroll.nestedScrollConnection)
    val dock = LocalDockHeight.current
    val surface = with(skin) { Modifier.pageSurface() }
    var consumed by remember { mutableStateOf(WindowInsets(0)) }
    val remaining = insets.exclude(consumed)
    // Native sheets own their surface and may wrap a short list. Only the scrolling
    // body receives the bar height and bottom inset. Nothing clips its viewport.
    val size = if (sheet) Modifier.fillMaxWidth() else Modifier.fillMaxSize()
    val viewport = if (sheet) frame.then(size) else frame.then(size).eraSystemBars(insets).then(surface)
    SubcomposeLayout(viewport.onConsumedWindowInsetsChanged { consumed = it }) { constraints ->
        val top = remaining.getTop(this)
        val left = remaining.getLeft(this, layoutDirection)
        val right = remaining.getRight(this, layoutDirection)
        val bar = subcompose("bar") {
            CompositionLocalProvider(LocalTitleScroll provides scroll) {
                Box(Modifier.fillMaxWidth().consumeWindowInsets(insets)) { topBar() }
            }
        }.single().measure(constraints.copy(minWidth = 0, minHeight = 0,
            maxWidth = (constraints.maxWidth - left - right).coerceAtLeast(0)))
        val bottom = remaining.getBottom(this)
        val panel = subcompose("panel") {
            if (bottomBar != null) CompositionLocalProvider(LocalGlassButton provides null) {
                Box(Modifier.fillMaxWidth().consumeWindowInsets(insets)) { bottomBar() }
            }
        }.singleOrNull()?.measure(constraints.copy(minWidth = 0, minHeight = 0,
            maxWidth = (constraints.maxWidth - left - right).coerceAtLeast(0)))
        val padding = PaddingValues.Absolute(left.toDp(), (top + bar.height).toDp(), right.toDp(),
            maxOf((bottom + (panel?.height ?: 0)).toDp(), dock))
        val body = subcompose("body") {
            CompositionLocalProvider(LocalAppContentPadding provides padding) {
                Box(size.consumeWindowInsets(insets)) { content(padding) }
            }
        }.single().measure(constraints)
        layout(body.width, body.height) {
            body.place(0, 0)
            bar.place(left, top)
            panel?.place(left, body.height - bottom - panel.height)
        }
    }
}

// Match InstallerX and Keyboard: the haptic node sees the residual fling after
// miuix rebound. Attach once to each actual viewport, never to a scaffold or blur layer.
@Composable
internal fun Modifier.verticalFeedback(onOffsetChanged: ((Float) -> Unit)? = null): Modifier {
    val feedback = scrollEndHaptic()
    return if (skin.rebound && LocalAppMotionEnabled.current)
        feedback.overScrollVertical(onOffsetChanged = onOffsetChanged) else feedback
}

@Composable
internal fun pageOverscrollEffect(): OverscrollEffect? =
    if (skin.rebound || !LocalAppMotionEnabled.current) null
    else rememberOverscrollEffect()

@Composable
internal fun Modifier.pageVerticalScroll(state: ScrollState): Modifier =
    verticalFeedback().verticalScroll(state, overscrollEffect = pageOverscrollEffect())

@Composable
fun FuyaoLazyPage(
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    padding: PaddingValues = LocalAppContentPadding.current,
    safe: Boolean = true,
    content: LazyListScope.() -> Unit,
) {
    val top = padding.calculateTopPadding()
    val effect = modifier.fillMaxSize().FuyaoScrollEdge(top, state, safe)
    CompositionLocalProvider(viewportOverlay(safe), LocalGlassButton provides null) {
        LazyColumn(
            modifier = effect,
            state = state, contentPadding = padding,
            overscrollEffect = pageOverscrollEffect(), content = content,
        )
    }
}

@Composable
fun FuyaoPage(
    modifier: Modifier = Modifier,
    state: ScrollState = rememberScrollState(),
    padding: PaddingValues = LocalAppContentPadding.current,
    safe: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val viewport = modifier.fillMaxSize().FuyaoScrollEdge(padding.calculateTopPadding(), state, safe)
        .verticalScroll(state, overscrollEffect = pageOverscrollEffect()).padding(padding)
    CompositionLocalProvider(viewportOverlay(safe), LocalGlassButton provides null) { Column(viewport, content = content) }
}

@Composable
internal fun SettingsScaffold(
    title: String, back: (() -> Unit)?, tabs: Boolean = false, safe: Boolean = true,
    actions: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable (PaddingValues) -> Unit,
) {
    FuyaoScaffold(
        safeToRecord = safe && !tabs && (back != null || actions != null),
        topBar = { if (!tabs) FuyaoTopAppBar(title, back = back, actions = actions) },
        content = content,
    )
}

@Composable
fun FuyaoSettingsPage(title: String, back: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    ing.fuyaoskyrocket.ui.app.SettingsPage(title, back, content = content)
}

@Composable
fun FuyaoPageHeading(text: String) {
    FuyaoText(text, Modifier.padding(16.dp).semantics { heading() }, style = AppUiTheme.textStyles.pageTitle)
}

/** Hosts may supply the measured vertical separating feature, relative to the panel. */
@Composable
fun FuyaoAdaptiveLayout(
    showDetail: Boolean,
    list: @Composable () -> Unit,
    detail: @Composable () -> Unit,
    hinge: ClosedRange<Dp>? = null,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val split = hinge?.start ?: (maxWidth * .4f)
        val end = hinge?.endInclusive ?: split
        val minPane = 300.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)
        if (split >= minPane && maxWidth - end >= minPane && end >= split) {
            Row {
                Box(Modifier.width(split)) { list() }
                Spacer(Modifier.width(end - split))
                Box(Modifier.weight(1f)) { detail() }
            }
        } else if (showDetail) detail() else list()
    }
}

@Composable
fun FuyaoFixedPreview(preview: @Composable () -> Unit, content: @Composable () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val limit = maxHeight * .45f
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxWidth().heightIn(max = limit)) { preview() }
            Box(Modifier.weight(1f).consumeWindowInsets(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))) {
                content()
            }
        }
    }
}
