package ing.fuyaoskyrocket.ui

import kotlinx.collections.immutable.toImmutableList
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import ing.fuyaoskyrocket.ui.app.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import android.os.Build
import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.*
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.annotation.DrawableRes
import androidx.compose.ui.unit.offset
import ing.fuyaoskyrocket.ui.component.*
import ing.fuyaoskyrocket.ui.eclair.*
import ing.fuyaoskyrocket.ui.holo.*
import ing.fuyaoskyrocket.ui.kitkat.KitKatChrome
import ing.fuyaoskyrocket.ui.legacy.*
import ing.fuyaoskyrocket.ui.lollipop.*
import kotlin.math.roundToInt

data class Destination(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val enabled: Boolean = true,
    @param:DrawableRes val classicIcon: Int? = null,
)

class NavigationItems internal constructor(
    val items: List<Destination>,
    val selected: String,
    val page: (() -> Float)?,
    val active: Boolean,
    val request: (String) -> Unit,
    val reselect: ((String) -> Unit)?,
    val glassLabelStyle: TextStyle,
    val glassWidth: Dp,
) {
    // Only the face follows a swipe. Accessibility and actions use the committed destination.
    internal val highlighted by derivedStateOf {
        page?.invoke()?.takeIf { it.isFinite() }?.let { position ->
            items.getOrNull(position.roundToInt())?.takeIf { it.enabled }?.id
        } ?: selected
    }

    @Composable
    fun itemModifier(item: Destination): Modifier {
        val action = reselect
        val label = stringResource(R.string.fuyao_top)
        return Modifier.semantics {
            selected = this@NavigationItems.selected == item.id
            if (active && action != null && this@NavigationItems.selected == item.id && item.enabled) {
                customActions = listOf(CustomAccessibilityAction(label) { action(item.id); true })
            }
        }
    }
}

typealias GlassBar = @Composable (NavigationItems, DockBackground) -> Unit

/** The host owns the route. Preview coordinates never change selected semantics. */
@Composable
fun FuyaoNavigationHost(
    destinations: List<Destination>,
    selected: String,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier,
    visible: Boolean = true,
    page: (() -> Float)? = null,
    onReselect: ((String) -> Unit)? = null,
    glassBar: GlassBar? = null,
    useRail: Boolean? = null,
    onRailWidth: (Int) -> Unit = {},
    tabHeader: (@Composable () -> Unit)? = null,
    content: @Composable (NavigationCapabilities) -> Unit,
) {
    require(destinations.all { it.id.isNotBlank() } && destinations.distinctBy { it.id }.size == destinations.size)
    require(!visible || destinations.isEmpty() || destinations.any { it.id == selected })
    val view = LocalView.current
    val registry = remember(view) { BackdropRegistry(view) }
    val appearance = LocalAppearance.current
    val motion = LocalAppMotionEnabled.current
    val colors = AppUiTheme.palette
    val glass = LocalGlassStyle.current ?: GlassStyle.Default
    val labelStyle = AppUiTheme.textStyles.label.copy(
        fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Medium, letterSpacing = .05.sp,
    )
    val measure = rememberTextMeasurer()
    val density = LocalDensity.current
    val horizontal = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)
    val direction = LocalLayoutDirection.current
    val tapTimeout = LocalViewConfiguration.current.doubleTapTimeoutMillis
    var lastTap by remember { mutableStateOf<Pair<String, Long>?>(null) }
    val latestRequest by rememberUpdatedState(onNavigate)
    val latestReselect by rememberUpdatedState(onReselect)
    BoxWithConstraints(modifier.fillMaxSize().eraSystemBars()) {
        val width = constraints.maxWidth - horizontal.getLeft(density, direction) - horizontal.getRight(density, direction)
        val labels = remember(destinations, labelStyle, measure, density) {
            destinations.map { measure.measure(it.label, labelStyle, maxLines = 1).size }
        }
        // InstallerX uses equal-width tabs sized to their widest label. A manual margin stretches the bar.
        val (glassWidth, fits) = with(density) {
            val sides = glass[GlassParameter.Sides]
            val inset = 2 * glass[GlassParameter.Inset].dp.roundToPx()
            val available = (width - 2 * sides.dp.roundToPx()).coerceIn(0, 600.dp.roundToPx())
            val minimum = maxOf(if (sides == 0) 76.dp.roundToPx() else 48.dp.roundToPx(),
                (labels.maxOfOrNull { it.width } ?: 0) + 12.dp.roundToPx())
            val required = minimum * destinations.size + inset
            val maxLabel = (glass.contentHeight - 28).dp.roundToPx()
            val barWidth = if (sides == 0) minOf(required, available) else available
            barWidth.toDp() to (required <= available && labels.all { it.height <= maxLabel })
        }
        val eligible = visible && destinations.isNotEmpty()
        val wide = useRail ?: (width >= with(density) { 600.dp.roundToPx() })
        val supported = Build.VERSION.SDK_INT >= 31 && view.isHardwareAccelerated
        val shader = Build.VERSION.SDK_INT >= 33 && glassBar != null
        // Page coordinates change on every horizontal frame. Only source availability
        // affects layout. Keep the moving coordinates in the draw phase.
        val ready by remember(registry) { derivedStateOf { registry.sources.any { it.position.isSpecified } } }
        val capabilities = navigationCapabilities(appearance, eligible, wide, fits, ready, supported, shader)
        // A source's position is only known after layout. Measure an inert fallback on that
        // first pass. Commit the real dock immediately once the host and its sources are placed.
        var placed by remember(registry, eligible, wide) { mutableStateOf(false) }
        val form = capabilities.form
        val measuring = !placed && !ready && form == NavigationForm.Bar && appearance.glass &&
            appearance.style.effects && supported && shader && fits
        val target = form.takeIf { it == NavigationForm.Bar || it == NavigationForm.Glass }
        // A restored content tree may move directly from a Material dock to
        // a classic TabWidget. Never call a departing renderer in the new family.
        val supportsDock = appearance.style.effects || appearance.style == FuyaoStyle.MATERIAL_ROUNDED
        var shown by remember(supportsDock, measuring) { mutableStateOf(target) }
        val progress = remember(supportsDock, measuring) { Animatable(if (target == null) 0f else 1f) }
        LaunchedEffect(target, motion, progress) {
            if (!motion) {
                shown = target
                progress.snapTo(if (target == null) 0f else 1f)
            } else {
                if (target != shown && shown != null) progress.animateTo(0f, tween(180))
                shown = target
                if (shown != null) progress.animateTo(1f, tween(220))
            }
        }
        val active = shown == target && eligible && !measuring
        val dock = shown
        val blur = rememberBlurProgress(appearance.transparentBar)
        val blending by remember(blur) { derivedStateOf { blur.value > 0f } }
        val recording = supported && (dock == NavigationForm.Glass ||
            dock == NavigationForm.Bar && capabilities.blurAvailable && appearance.barOpacity < 100 &&
                (appearance.transparentBar || blending))
        SideEffect { registry.recording = recording }
        val state = NavigationItems(destinations, selected, page, active, { id ->
            val index = destinations.indexOfFirst { it.id == id && it.enabled }
            if (active && index >= 0) {
                val now = SystemClock.uptimeMillis()
                val prior = lastTap
                // During a swipe the committed tab can still be the origin. Tapping it
                // reverses the motion instead of treating the gesture as a double tap.
                val returning = page?.invoke()?.let { it.isFinite() && it != index.toFloat() } == true
                if (id != selected || returning) {
                    // A controlled bar without a pager has no page animation to observe.
                    // Its glass renderer distinguishes taps from drag releases itself.
                    if (page == null && form != NavigationForm.Glass) view.tabTick()
                    latestRequest(id)
                } else if (prior?.first == id && now - prior.second <= tapTimeout) latestReselect?.invoke(id)
                lastTap = id to now
            }
        }, onReselect, labelStyle, glassWidth)
        val opacity = appearance.barOpacity.coerceIn(10, 100) / 100f
        val background = remember(registry, colors.surface, opacity, blur) {
            DockBackground(registry, colors.surface) { 1f - (1f - opacity) * blur.value }
        }
        val placement = if (measuring) Modifier.onGloballyPositioned { placed = true } else Modifier
        SubcomposeLayout(Modifier.fillMaxSize().then(placement)) { bounds ->
            val loose = bounds.copy(minWidth = 0, minHeight = 0)
            val rail = subcompose("rail") {
                if (form == NavigationForm.Rail) Box(Modifier.onSizeChanged { onRailWidth(it.width) }) { FuyaoNavigationRail(state) }
            }.singleOrNull()?.measure(loose)
            val railWidth = rail?.width ?: 0
            val tabs = subcompose("tabs") {
                if (form == NavigationForm.Tabs) {
                    Column(Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.safeDrawing.only(
                        WindowInsetsSides.Top + WindowInsetsSides.Horizontal))) {
                        tabHeader?.invoke()
                        KitKatChrome { FuyaoTabs(state) }
                    }
                }
            }.singleOrNull()?.measure(loose)
            val tabsHeight = tabs?.height ?: 0
            val bottom = subcompose("dock") {
                if (dock != null && destinations.any { it.id == selected }) {
                    Box(Modifier.fillMaxWidth().graphicsLayer {
                        translationY = size.height * (1 - progress.value)
                        alpha = if (measuring) 0f else progress.value
                    }.activeWhile(active).windowInsetsPadding(horizontal)) {
                        if (dock == NavigationForm.Glass && glassBar != null) glassBar(state, background)
                        else FuyaoNavigationBar(state, if (recording) background else null)
                    }
                }
            }.singleOrNull()?.measure(loose)
            val contentBounds = bounds.offset(-railWidth, -tabsHeight)
            val body = subcompose("body") {
                val safeRegistry = if (appearance.style.effects && supported && ((!wide && eligible) || dock != null)) registry else null
                CompositionLocalProvider(LocalSystemBarsCovered provides true,
                    LocalDockHeight provides (bottom?.height ?: 0).toDp(),
                    LocalGlassBackdrop provides safeRegistry) {
                    val consumed = if (tabsHeight > 0) WindowInsets.safeDrawing.only(WindowInsetsSides.Top) else WindowInsets(0)
                    Box(Modifier.fillMaxSize().consumeWindowInsets(consumed)) { content(capabilities) }
                }
            }.single().measure(contentBounds)
            layout(bounds.maxWidth, bounds.maxHeight) {
                body.placeRelative(railWidth, tabsHeight)
                rail?.placeRelative(0, 0)
                tabs?.placeRelative(0, 0)
                bottom?.placeRelative(0, bounds.maxHeight - bottom.height)
            }
        }
    }
}

@Composable
fun FuyaoTabs(state: NavigationItems) {
    val family = AppUiTheme.policy.controls
    val stacked = when (family) {
        AppControlFamily.Holo -> Modifier.holoBackground(rememberHoloDrawable(HoloAsset.ActionBarStacked))
        AppControlFamily.Lollipop -> Modifier.background(LocalLollipopColors.current.primary)
        else -> Modifier.background(AppUiTheme.palette.background)
    }
    val classic = family == AppControlFamily.Eclair
    val holo = family == AppControlFamily.Holo
    val inset = when {
        classic -> 6.dp
        holo -> LocalHoloMetrics.current.actionBarTabPaddingHorizontal
        else -> 16.dp
    }
    BoxWithConstraints(Modifier.fillMaxWidth().then(stacked)) {
        val minimum = maxOf(if (classic) 80.dp else 88.dp, maxWidth / state.items.size.coerceAtLeast(1))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).selectableGroup()) {
            state.items.forEach { item ->
                key(item.id) {
                    val selected = state.highlighted == item.id
                    val input = remember { MutableInteractionSource() }
                    val enabled = state.active && item.enabled
                    val control = legacyControlState(input, enabled, selected = selected)
                    val face = when (family) {
                        AppControlFamily.Holo -> Modifier.holoBackground(rememberHoloDrawable(HoloAsset.TabIndicator), control)
                        AppControlFamily.Lollipop -> Modifier.legacyBackground(
                            rememberLollipopDrawable(R.drawable.lollipop_tab_indicator_material, control), control)
                        else -> Modifier.legacyBackground(rememberClassicDrawable(R.drawable.eclair_tab_indicator),
                            control.copy(focused = selected || control.focused))
                    }
                    val indication = if (family == AppControlFamily.Lollipop) LocalIndication.current else null
                    Column(
                        Modifier.widthIn(min = minimum).heightIn(min = maxOf(48.dp, AppUiTheme.metrics.tabHeight))
                            .then(face).selectable(state.selected == item.id, input, indication, enabled, Role.Tab) { state.request(item.id) }
                            .then(state.itemModifier(item)).revealSelectedTab(selected)
                            .padding(horizontal = inset, vertical = if (classic) 3.dp else 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                    ) {
                        when {
                            classic -> {
                                val icon = item.classicIcon
                                if (icon == null) FuyaoIcon(item.icon, null)
                                else Box(Modifier.size(AppUiTheme.icons.tabSize).legacyDrawable(rememberClassicDrawable(icon),
                                    boundsMode = LegacyDrawableBounds.Fit, alignment = Alignment.Center))
                                FuyaoText(item.label, style = eclairTextStyle(14), softWrap = false,
                                    color = eclairColor(R.color.eclair_tab_indicator_text, control))
                            }
                            holo -> {
                                val metrics = LocalHoloMetrics.current
                                HoloText(item.label, style = TextStyle(
                                    fontFamily = LocalHoloFontFamily.current, fontSize = metrics.actionBarTabTextSize),
                                    fontWeight = if (metrics.actionBarTabBold) FontWeight.Bold else FontWeight.Normal,
                                    color = LocalHoloTextColors.current.primary, softWrap = false)
                            }
                            else -> FuyaoText(item.label.uppercase(LocalConfiguration.current.locales[0]),
                                style = lollipopTextStyle(12, FontWeight.Bold), color = Color.White, softWrap = false)
                        }
                    }
                }
            }
        }
    }
}

/** A secondary, scrollable set of peer pages. The caller supplies a single pager state. */
@Composable
fun FuyaoTabs(
    titles: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier,
) {
    require(selected in titles.indices)
    val view = LocalView.current
    val select: (Int) -> Unit = { index ->
        if (index in titles.indices && index != selected) {
            view.tabTick()
            onSelect(index)
        }
    }
    when (AppUiTheme.policy.controls) {
        AppControlFamily.Mochi -> ui.feice.mochi.basic.MochiTabRow(
            titles.toImmutableList(), selected, select, modifier, scrollable = true)
        AppControlFamily.Material3 -> androidx.compose.material3.SecondaryScrollableTabRow(
            selectedTabIndex = selected, modifier = modifier.fillMaxWidth(),
            edgePadding = 0.dp, divider = {}, containerColor = Color.Transparent,
        ) {
            titles.forEachIndexed { index, title ->
                androidx.compose.material3.Tab(
                    selected = selected == index, onClick = { select(index) },
                    text = { FuyaoText(title, maxLines = 1, style = AppUiTheme.textStyles.label,
                        color = if (index == selected) AppUiTheme.palette.accent else AppUiTheme.palette.muted) },
                )
            }
        }
        AppControlFamily.Miuix -> {
            val measure = rememberTextMeasurer()
            val type = AppUiTheme.textStyles.itemTitle
            val density = LocalDensity.current
            val minimum = remember(measure, type, density, titles) {
                val widest = titles.maxOf { measure.measure(it, type, softWrap = false).size.width }
                with(density) { (widest.toDp() + 28.dp).coerceAtLeast(72.dp) }
            }
            top.yukonga.miuix.kmp.basic.TabRow(
                tabs = titles, selectedTabIndex = selected, onTabSelected = select,
                modifier = modifier.fillMaxWidth().padding(vertical = 4.dp), minWidth = minimum,
                maxWidth = maxOf(minimum, 192.dp), height = 40.dp * density.fontScale.coerceAtLeast(1f),
            )
        }
        else -> Row(modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            titles.forEachIndexed { index, title ->
                FuyaoFilterChip(selected == index, { select(index) }, title)
            }
        }
    }
}

/**
 * Mount at most one additional neighbour per idle frame. The caller opts in
 * only for cheap, side-effect-free pages. Dropping the limit (e.g. opening a
 * photo) takes effect immediately, even mid-gesture or in the background.
 */
@Composable
private fun warmPageCount(state: PagerState, requested: Int): Int {
    if (requested <= 0) return 0
    val context = LocalContext.current
    val lowRam = remember(context) {
        context.getSystemService(android.app.ActivityManager::class.java)?.isLowRamDevice != false
    }
    if (lowRam) return 0
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val limit = minOf(requested, (state.pageCount - 1).coerceAtLeast(0))
    var ready by remember(state, limit) { mutableIntStateOf(0) }
    LaunchedEffect(lifecycle, state, limit) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (ready < limit) {
                snapshotFlow { state.isScrollInProgress }.first { !it }
                withFrameNanos { }
                if (!state.isScrollInProgress) ready++
            }
        }
    }
    return ready
}

/**
 * Primary pages for a host with its own business graph. The pager is the only source of
 * selection. A non-null [intercept] owns tab requests while a draft needs confirmation.
 * Recording is opt-in. Media workspaces may register individual safe layers instead.
 */
@Composable
fun FuyaoNavigationHost(
    destinations: List<Destination>,
    state: PagerState,
    modifier: Modifier = Modifier,
    visible: Boolean = true,
    userScrollEnabled: Boolean = true,
    glassBar: GlassBar? = null,
    useRail: Boolean? = null,
    onRailWidth: (Int) -> Unit = {},
    tabHeader: (@Composable () -> Unit)? = null,
    onReselect: ((String) -> Unit)? = null,
    intercept: ((String) -> Unit)? = null,
    safeToRecord: (String) -> Boolean = { false },
    beyondViewportPageCount: Int = 0,
    content: @Composable (Int, NavigationCapabilities) -> Unit,
) {
    require(destinations.isNotEmpty() && destinations.size == state.pageCount)
    val motion = LocalAppMotionEnabled.current
    val animation = if (AppUiTheme.style.effects) LocalTabAnimation.current else TabAnimation.Slide
    val view = LocalView.current
    FollowTabDrag(state)
    val draggable = userScrollEnabled && intercept == null && destinations.all { it.enabled }
    val scope = key(state) { rememberCoroutineScope() }
    val drag = remember(state, motion, animation) { DockDrag(state, scope, motion, animation) }
    DisposableEffect(drag, draggable, visible) { onDispose { drag.preview(null) } }
    val preview = remember(drag) { drag::preview }
    val selected = destinations[state.settledPage].id
    FuyaoNavigationHost(
        destinations = destinations, selected = selected, modifier = modifier, visible = visible,
        page = { state.currentPage + state.currentPageOffsetFraction }, onReselect = onReselect,
        onNavigate = intercept ?: { id ->
            val index = destinations.indexOfFirst { it.id == id }
            val settling = drag.finish(index)
            // The glass drag already reports crossings in pointer coordinates.
            // For a tap give feedback in the same input dispatch as the page request.
            if (settling == null && (!state.isScrollInProgress || state.targetPage != index)) {
                view.tabTick()
                scope.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) {
                    if (motion) state.animateScrollToPage(index, animationSpec = animation.spec)
                    else state.scrollToPage(index)
                }
            }
            Unit
        },
        glassBar = glassBar?.let { bar ->
            { items, background ->
                CompositionLocalProvider(LocalDockDrag provides if (draggable && visible) preview else null) {
                    bar(items, background)
                }
            }
        },
        useRail = useRail, onRailWidth = onRailWidth, tabHeader = tabHeader,
    ) { capabilities ->
        HorizontalPager(
            state, Modifier.fillMaxSize(), key = { destinations[it].id }, userScrollEnabled = draggable,
            beyondViewportPageCount = warmPageCount(state, beyondViewportPageCount),
        ) { index ->
            val capture = safeToRecord(destinations[index].id)
            val fade = motion && animation == TabAnimation.Fade
            Box(Modifier.fillMaxSize().pageFrame(state, index, fade, capture)) {
                // A complete registered page must not record its children a second time.
                val registry = if (capture) null else LocalGlassBackdrop.current
                CompositionLocalProvider(LocalGlassBackdrop provides registry) { content(index, capabilities) }
            }
        }
    }
}
