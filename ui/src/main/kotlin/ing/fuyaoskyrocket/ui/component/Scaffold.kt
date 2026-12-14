package ing.fuyaoskyrocket.ui.component

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ing.fuyaoskyrocket.ui.*
import ing.fuyaoskyrocket.ui.R
import ing.fuyaoskyrocket.ui.eclair.EclairTitleBar
import ing.fuyaoskyrocket.ui.holo.*
import ing.fuyaoskyrocket.ui.legacy.rememberLegacyDrawable
import ing.fuyaoskyrocket.ui.lollipop.*
import top.yukonga.miuix.kmp.utils.overScrollVertical

internal val LocalAppContentPadding = staticCompositionLocalOf { PaddingValues() }

@Composable
fun FuyaoTopAppBar(
    title: String,
    modifier: Modifier = Modifier,
    back: (() -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
) {
    val navigation: @Composable () -> Unit = {
        if (back != null) FuyaoToolbarAction(AppSymbol.Back, stringResource(R.string.fuyao_back), back)
    }
    when (AppUiTheme.policy.controls) {
        AppControlFamily.Eclair -> EclairTitleBar(title, modifier, navigation, actions)
        AppControlFamily.Holo -> HoloActionBar(modifier, navigation, actions, { HoloActionBarTitle(title) })
        AppControlFamily.Lollipop -> LollipopToolbar(modifier, { LollipopToolbarTitle(title) }, navigation, actions ?: {})
        AppControlFamily.Material2 -> androidx.compose.material.TopAppBar(
            title = { androidx.compose.material.Text(title, maxLines = 2) }, modifier = modifier,
            backgroundColor = AppUiTheme.palette.surface, contentColor = AppUiTheme.palette.foreground,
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
    BackHandler(onBack = onClose)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        FuyaoToolbarAction(AppSymbol.Back, stringResource(R.string.fuyao_back), onClose)
        FuyaoSearchField(query, onChange, hint, Modifier.weight(1f))
    }
}

@Composable
fun FuyaoSelectionBar(title: String, onClose: () -> Unit, actions: @Composable RowScope.() -> Unit) {
    BackHandler(onBack = onClose)
    FuyaoTopAppBar(title, back = onClose, actions = actions)
}

/** Pass the padding into the scrollable, keeping the viewport full height. */
@Composable
fun FuyaoScaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    insets: WindowInsets = WindowInsets.safeDrawing,
    content: @Composable (PaddingValues) -> Unit,
) {
    val dock = LocalDockHeight.current
    val background = LocalHoloWindowBackground.current
    val surface = if (background != null) Modifier.holoBackground(rememberLegacyDrawable(background))
        else Modifier.background(AppUiTheme.palette.background)
    var consumed by remember { mutableStateOf(WindowInsets(0)) }
    val remaining = insets.exclude(consumed)
    SubcomposeLayout(modifier.fillMaxSize().then(surface).onConsumedWindowInsetsChanged { consumed = it }) { constraints ->
        val top = remaining.getTop(this)
        val left = remaining.getLeft(this, layoutDirection)
        val right = remaining.getRight(this, layoutDirection)
        val bar = subcompose("bar") {
            Box(Modifier.fillMaxWidth().consumeWindowInsets(insets)) { topBar() }
        }.single().measure(constraints.copy(minWidth = 0, minHeight = 0,
            maxWidth = (constraints.maxWidth - left - right).coerceAtLeast(0)))
        val padding = PaddingValues.Absolute(left.toDp(), (top + bar.height).toDp(), right.toDp(),
            maxOf(remaining.getBottom(this).toDp(), dock))
        val body = subcompose("body") {
            CompositionLocalProvider(LocalAppContentPadding provides padding) {
                Box(Modifier.fillMaxSize().consumeWindowInsets(insets)) { content(padding) }
            }
        }.single().measure(constraints)
        layout(body.width, body.height) {
            body.place(0, 0)
            bar.place(left, top)
        }
    }
}

@Composable
fun FuyaoLazyPage(
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    padding: PaddingValues = LocalAppContentPadding.current,
    safe: Boolean = true,
    content: LazyListScope.() -> Unit,
) {
    val top = padding.calculateTopPadding()
    val effect = modifier.fillMaxSize().FuyaoScrollEdge(top, {
        if (state.firstVisibleItemIndex > 0) Float.MAX_VALUE else state.firstVisibleItemScrollOffset.toFloat()
    }, safe)
    val miuix = AppUiTheme.policy.controls == AppControlFamily.Miuix
    LazyColumn(
        modifier = if (miuix) effect.overScrollVertical() else effect,
        state = state, contentPadding = padding,
        overscrollEffect = if (miuix) null else rememberOverscrollEffect(), content = content,
    )
}

@Composable
fun FuyaoPage(
    modifier: Modifier = Modifier,
    state: ScrollState = rememberScrollState(),
    padding: PaddingValues = LocalAppContentPadding.current,
    safe: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.fillMaxSize().FuyaoScrollEdge(padding.calculateTopPadding(), { state.value.toFloat() }, safe)
        .verticalScroll(state).padding(padding), content = content)
}

@Composable
fun FuyaoSettingsPage(title: String, back: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    FuyaoScaffold(topBar = { FuyaoTopAppBar(title, back = back) }) { padding ->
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
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxWidth().fillMaxHeight(.36f)) { preview() }
        Box(Modifier.weight(1f).consumeWindowInsets(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))) {
            content()
        }
    }
}
