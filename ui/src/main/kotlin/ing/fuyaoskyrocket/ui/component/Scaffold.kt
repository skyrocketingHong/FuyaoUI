package ing.fuyaoskyrocket.ui.component

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.TwoRowsTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ing.fuyaoskyrocket.ui.*
import ing.fuyaoskyrocket.ui.R
import ing.fuyaoskyrocket.ui.eclair.EclairTitleBar
import ing.fuyaoskyrocket.ui.eclair.EclairButton
import ing.fuyaoskyrocket.ui.eclair.eclairTextStyle
import ing.fuyaoskyrocket.ui.eclair.rememberClassicDrawable
import ing.fuyaoskyrocket.ui.legacy.legacyBackground
import ing.fuyaoskyrocket.ui.holo.*
import ing.fuyaoskyrocket.ui.kitkat.KitKatChrome
import ing.fuyaoskyrocket.ui.legacy.rememberLegacyDrawable
import ing.fuyaoskyrocket.ui.lollipop.*
import ing.fuyaoskyrocket.ui.material.MaterialBackButton
import ing.fuyaoskyrocket.ui.material.LocalMaterialGroup
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

internal val LocalAppContentPadding = staticCompositionLocalOf { PaddingValues() }

/** A dialog, popup or sheet has its own viewport and no access to the page recording. */
@Composable
internal fun OverlayContent(content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalGlassBackdrop provides null,
        LocalMaterialGroup provides false,
        LocalAppContentPadding provides PaddingValues(),
        LocalDockHeight provides 0.dp,
        content = content,
    )
}

@Composable
fun FuyaoTopAppBar(
    title: String,
    modifier: Modifier = Modifier,
    back: (() -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
) {
    val navigation: @Composable () -> Unit = {
        if (back != null) {
            if (AppUiTheme.policy.controls == AppControlFamily.Material3) MaterialBackButton(back)
            else FuyaoToolbarAction(AppSymbol.Back, stringResource(R.string.fuyao_back), back)
        }
    }
    when (AppUiTheme.policy.controls) {
        AppControlFamily.Eclair -> EclairTitleBar(title, modifier, navigation, actions)
        AppControlFamily.Holo -> KitKatChrome {
            HoloActionBar(modifier, navigation, actions) { HoloActionBarTitle(title) }
        }
        AppControlFamily.Lollipop -> LollipopToolbar(modifier, { LollipopToolbarTitle(title) }, navigation, actions ?: {})
        AppControlFamily.Material2 -> androidx.compose.material.TopAppBar(
            title = { androidx.compose.material.Text(title, maxLines = 2) }, modifier = modifier,
            navigationIcon = if (back != null) navigation else null, actions = actions ?: {}, elevation = 0.dp)
        AppControlFamily.Material3 -> androidx.compose.material3.TopAppBar(
            title = { androidx.compose.material3.Text(title, maxLines = 2) }, modifier = modifier,
            navigationIcon = navigation, actions = actions ?: {}, windowInsets = WindowInsets(0),
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent))
        AppControlFamily.Miuix -> top.yukonga.miuix.kmp.basic.SmallTopAppBar(
            title = title, modifier = modifier, navigationIcon = navigation, actions = actions ?: {},
            defaultWindowInsetsPadding = false, color = Color.Transparent)
    }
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
    val exit = stringResource(R.string.fuyao_close_selection)
    when (AppUiTheme.policy.controls) {
        AppControlFamily.Eclair -> Column(Modifier.fillMaxWidth()
            .legacyBackground(rememberClassicDrawable(R.drawable.eclair_menu_background)).padding(4.dp)) {
            FuyaoText(title, Modifier.padding(horizontal = 6.dp), style = eclairTextStyle(14), color = Color.Black)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                EclairButton(exit, onClose)
                actions()
            }
        }
        AppControlFamily.Holo -> KitKatChrome {
            Row(Modifier.fillMaxWidth()
                .heightIn(min = maxOf(48.dp, LocalHoloMetrics.current.actionBarHeight))
                .holoBackground(rememberHoloDrawable(HoloAsset.CabBackground)),
                verticalAlignment = Alignment.CenterVertically) {
                HoloActionButton(onClose) { HoloAssetIcon(HoloAsset.CabClose, exit) }
                HoloText(title, Modifier.weight(1f).padding(start = 4.dp),
                    style = AppUiTheme.textStyles.pageTitle, color = LocalHoloTextColors.current.primary)
                actions()
            }
        }
        AppControlFamily.Lollipop -> LollipopToolbar(
            title = { LollipopToolbarTitle(title) },
            navigation = { FuyaoToolbarAction(AppSymbol.Close, exit, onClose) }, actions = actions)
        else -> FuyaoTopAppBar(title, back = onClose, actions = actions)
    }
}

/** Pass the padding into the scrollable, keeping the viewport full height. */
@Composable
fun FuyaoScaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    insets: WindowInsets = WindowInsets.safeDrawing,
    bottomBar: (@Composable () -> Unit)? = null,
    content: @Composable (PaddingValues) -> Unit,
) {
    val dock = LocalDockHeight.current
    val background = LocalHoloWindowBackground.current
    val surface = if (background != null) Modifier.holoBackground(rememberLegacyDrawable(background))
        else Modifier.background(AppUiTheme.palette.background)
    var consumed by remember { mutableStateOf(WindowInsets(0)) }
    val remaining = insets.exclude(consumed)
    SubcomposeLayout(modifier.fillMaxSize().eraSystemBars(insets).then(surface).onConsumedWindowInsetsChanged { consumed = it }) { constraints ->
        val top = remaining.getTop(this)
        val left = remaining.getLeft(this, layoutDirection)
        val right = remaining.getRight(this, layoutDirection)
        val bar = subcompose("bar") {
            Box(Modifier.fillMaxWidth().consumeWindowInsets(insets)) { topBar() }
        }.single().measure(constraints.copy(minWidth = 0, minHeight = 0,
            maxWidth = (constraints.maxWidth - left - right).coerceAtLeast(0)))
        val bottom = remaining.getBottom(this)
        val panel = subcompose("panel") {
            if (bottomBar != null) Box(Modifier.fillMaxWidth().consumeWindowInsets(insets)) { bottomBar() }
        }.singleOrNull()?.measure(constraints.copy(minWidth = 0, minHeight = 0,
            maxWidth = (constraints.maxWidth - left - right).coerceAtLeast(0)))
        val padding = PaddingValues.Absolute(left.toDp(), (top + bar.height).toDp(), right.toDp(),
            maxOf((bottom + (panel?.height ?: 0)).toDp(), dock))
        val body = subcompose("body") {
            CompositionLocalProvider(LocalAppContentPadding provides padding) {
                Box(Modifier.fillMaxSize().consumeWindowInsets(insets)) { content(padding) }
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
internal fun Modifier.verticalFeedback(): Modifier {
    val feedback = scrollEndHaptic()
    return if (AppUiTheme.policy.controls == AppControlFamily.Miuix && LocalAppMotionEnabled.current)
        feedback.overScrollVertical() else feedback
}

@Composable
internal fun pageOverscrollEffect(): OverscrollEffect? =
    if (AppUiTheme.policy.controls == AppControlFamily.Miuix || !LocalAppMotionEnabled.current) null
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
    val effect = modifier.fillMaxSize().lazyScrollEdge(top, state, safe)
    LazyColumn(
        modifier = effect.verticalFeedback(),
        state = state, contentPadding = padding,
        overscrollEffect = pageOverscrollEffect(), content = content,
    )
}

@Composable
internal fun Modifier.lazyScrollEdge(height: Dp, state: LazyListState, safe: Boolean = true) =
    FuyaoScrollEdge(height, {
        if (state.firstVisibleItemIndex > 0) Float.MAX_VALUE else state.firstVisibleItemScrollOffset.toFloat()
    }, safe)

@Composable
fun FuyaoPage(
    modifier: Modifier = Modifier,
    state: ScrollState = rememberScrollState(),
    padding: PaddingValues = LocalAppContentPadding.current,
    safe: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.fillMaxSize().FuyaoScrollEdge(padding.calculateTopPadding(), { state.value.toFloat() }, safe)
        .pageVerticalScroll(state).padding(padding), content = content)
}

/** InstallerX settings and About share the same two-row top bar. The scaffold
 * measures its current height, so the blur follows collapse without moving the title layer. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SettingsScaffold(
    title: String, back: (() -> Unit)?, tabs: Boolean = false,
    actions: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable (PaddingValues) -> Unit,
) {
    val density = LocalDensity.current
    val room = with(density) { LocalWindowInfo.current.containerSize.height.toDp() }
    val flexible = !tabs && back != null && AppUiTheme.policy.controls == AppControlFamily.Material3 &&
        LocalAppMotionEnabled.current && room >= 480.dp * density.fontScale.coerceAtLeast(1f)
    val scroll = if (flexible) TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState()) else null
    FuyaoScaffold(
        modifier = if (scroll == null) Modifier else Modifier.nestedScroll(scroll.nestedScrollConnection),
        topBar = {
            if (scroll != null) {
                val start = if (LocalLayoutDirection.current == LayoutDirection.Ltr) 0f else 1f
                TwoRowsTopAppBar(
                    expandedHeight = TopAppBarDefaults.LargeFlexibleAppBarWithoutSubtitleExpandedHeight,
                    title = { expanded ->
                        if (expanded) {
                            // The native bottom row clips its top while collapsing. Fit the
                            // full glyph box into the remaining height, anchored on its baseline side.
                            Text(title, Modifier.graphicsLayer {
                                val available = scroll.state.heightOffset - scroll.state.heightOffsetLimit
                                val fit = (available / size.height.coerceAtLeast(1f)).coerceIn(0f, 1f)
                                transformOrigin = TransformOrigin(start, 1f)
                                scaleX = fit
                                scaleY = fit
                                alpha = ((fit - .35f) / .4f).coerceIn(0f, 1f)
                            }.padding(bottom = 12.dp), maxLines = 2, overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.headlineLarge)
                        } else Text(title, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    },
                    windowInsets = WindowInsets(0), scrollBehavior = scroll,
                    navigationIcon = { if (back != null) MaterialBackButton(back) },
                    actions = actions ?: {},
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent, scrolledContainerColor = Color.Transparent),
                )
            } else if (!tabs) FuyaoTopAppBar(title, back = back, actions = actions)
        },
        content = content,
    )
}

@Composable
fun FuyaoSettingsPage(title: String, back: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    SettingsScaffold(title, back) { padding ->
        FuyaoPage(padding = padding, content = content)
    }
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
