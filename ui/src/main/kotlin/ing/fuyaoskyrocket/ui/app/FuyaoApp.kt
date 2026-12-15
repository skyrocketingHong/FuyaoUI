package ing.fuyaoskyrocket.ui.app

import android.content.SharedPreferences
import android.net.Uri
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.twotone.Settings
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.navigation.NavBackStackEntry
import androidx.navigation.compose.*
import ing.fuyaoskyrocket.ui.*
import ing.fuyaoskyrocket.ui.R
import ing.fuyaoskyrocket.ui.component.*
import kotlinx.coroutines.launch

internal const val SettingsRoute = "settings"
internal const val AppearanceRoute = "appearance"
internal const val StylesRoute = "styles"
internal const val ColorsRoute = "colors"
internal const val MotionRoute = "motion"
internal const val GlassRoute = "glass"
internal const val AboutRoute = "about"
internal const val LicenseRoute = "licenses"
private const val MainRoute = "main"
private const val DetailRoute = "detail/{id}"
private const val Back = "back"

private fun AppPage.route() = "root/" + Uri.encode(id)

/**
 * A single app graph. The caller owns the data, the accepted business actions and
 * the set of destinations. Keep a pre-existing host graph by using FuyaoScreen instead.
 */
@Composable
fun FuyaoApp(
    store: SharedPreferences,
    catalog: ThemeCatalog = remember { ThemeCatalog() },
    defaults: Appearance = Appearance(blur = true, systemFont = false),
    glassBar: GlassBar? = null,
    app: @Composable () -> AppSpec,
) {
    FuyaoAppearanceHost(store, catalog, defaults) { appearance, change ->
        LocalActivity.current?.window?.let { FuyaoSystemBars(it) }
        var glassStyle by remember(store) { mutableStateOf(GlassStyle.read(store)) }
        CompositionLocalProvider(LocalGlassStyle provides glassStyle) {
            FuyaoThemeReveal {
                Box(Modifier.fillMaxSize().background(AppUiTheme.palette.background)) {
                    AppGraph(app(), appearance, catalog, change, store, glassBar) {
                        it.save(store)
                        glassStyle = it
                    }
                }
            }
        }
    }
}

@Composable
private fun AppGraph(
    spec: AppSpec, appearance: Appearance, catalog: ThemeCatalog, change: (Appearance) -> Unit,
    store: SharedPreferences, glassBar: GlassBar?, saveGlass: (GlassStyle) -> Unit,
) {
    val controller = rememberNavController()
    val entries = controller.currentBackStackEntryAsState()
    val entry = entries.value
    val route = entry?.destination?.route ?: MainRoute
    val multiple = spec.hasPrimaryNavigation
    val settingsTitle = stringResource(R.string.fuyao_settings)
    val destinations = spec.pages.mapIndexed { index, page ->
        Destination(page.route(), page.title,
            page.icon ?: if (index == 0) Icons.Default.Home else Icons.AutoMirrored.Filled.List,
            classicIcon = page.classicIcon)
    } + if (multiple) listOf(Destination(SettingsRoute, settingsTitle, Icons.TwoTone.Settings,
        classicIcon = R.drawable.eclair_ic_menu_preferences)) else emptyList()
    val roots = spec.pages.associateBy { it.route() }

    // Persist the stable ID, never a transient swipe offset or an index into a changing list.
    val ids = destinations.map { it.id }
    var savedTab by rememberSaveable { mutableStateOf(ids.first()) }
    val pager = remember(ids) {
        PagerState(currentPage = ids.indexOf(savedTab).coerceAtLeast(0)) { ids.size }
    }
    var tabAnimation by remember(store) {
        val saved = store.getString("tab_animation", null)
        mutableStateOf(TabAnimation.entries.firstOrNull { it.name == saved } ?: TabAnimation.Slide)
    }
    val selected = ids[pager.settledPage]
    SideEffect { savedTab = selected }
    val root = roots[selected]
    val directoryStates = roots.keys.associateWith { id ->
        key(id) { rememberSaveable(saver = DirectoryState.Saver) { DirectoryState() } }
    }
    val lists = roots.keys.associateWith { id -> key(id) { rememberLazyListState() } }
    val selecting = root?.body is PageBody.Directory && directoryStates[selected]?.selecting == true
    val scope = key(entry, pager) { rememberCoroutineScope() }
    val motion = LocalAppMotionEnabled.current
    val effect = if (appearance.style.effects) tabAnimation else TabAnimation.Slide
    val drag = remember(scope, pager, motion, effect) { DockDrag(pager, scope, motion, effect) }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val drift = with(LocalDensity.current) { 96.dp.roundToPx() }
    val transitions = remember(appearance.style, appearance.backAnimation, motion, rtl, drift) {
        pageTransitions(appearance.style, appearance.backAnimation, motion, rtl, drift)
    }
    val activity = LocalActivity.current
    val feedback = LocalHapticFeedback.current
    val activeDetail = entry?.arguments?.getString("id")
    val current = if (route == MainRoute) root else activeDetail?.let(spec.detail)
    // A pending discard belongs to one draft and one set of possible destinations.
    val discard = current?.discard
    var pending by remember(entry, selected, ids, discard != null) { mutableStateOf<String?>(null) }
    fun go(target: String) {
        if (target == Back) {
            if (controller.previousBackStackEntry != null) controller.popBackStack() else activity?.finish()
        } else if (target in ids) {
            val index = ids.indexOf(target)
            val previous = pager.settledPage
            val settling = drag.finish(index)
            scope.launch {
                if (settling != null) settling.join()
                else if (motion) pager.animateScrollToPage(index, animationSpec = effect.spec)
                else pager.scrollToPage(index)
                // A preempted, refused or cancelled request never confirms an uncommitted tab.
                if (index != previous && pager.settledPage == index && controller.currentBackStackEntry == entry) {
                    feedback.performHapticFeedback(HapticFeedbackType.Confirm)
                }
            }
        } else if (target != route) {
            controller.navigate(target) { launchSingleTop = !target.startsWith("detail/") }
        }
    }
    // Predictive back precomposes the previous screen while the outgoing entry
    // is still current. Bind taps to that screen, and read live commands at click time.
    val latestRequest = rememberUpdatedState<(String) -> Unit> { target ->
        if (discard != null) pending = target else go(target)
    }
    fun NavBackStackEntry.request(target: String) {
        if (controller.currentBackStackEntry === this) latestRequest.value(target)
    }
    fun NavBackStackEntry.open(id: String) {
        if (id != arguments?.getString("id")) request("detail/" + Uri.encode(id))
    }
    fun NavBackStackEntry.close() = request(Back)
    NavHost(controller, startDestination = MainRoute, modifier = Modifier.fillMaxSize(),
        enterTransition = { transitions.enter },
        exitTransition = { transitions.exit },
        popEnterTransition = { transitions.restore },
        popExitTransition = { transitions.dismiss },
    ) {
        composable(MainRoute) { screen ->
            val active = screen === entries.value
            if (!multiple) {
                Screen(spec.pages.first(), directoryStates.getValue(selected), lists.getValue(selected),
                    false, active, { screen.request(SettingsRoute) }, null, screen::open, appearance, catalog)
                return@composable
            }
            // Keep the whole previous surface (including its chrome) in the predictive back preview.
            FuyaoNavigationHost(
                destinations, selected, screen::request, visible = !selecting,
                page = { pager.currentPage + pager.currentPageOffsetFraction },
                onReselect = { id -> lists[id]?.let { scroll ->
                    scope.launch { if (motion) scroll.animateScrollToItem(0) else scroll.scrollToItem(0) }
                } },
                glassBar = glassBar?.let { bar ->
                    { items, background ->
                        val enabled = active && !selecting && root?.discard == null
                        CompositionLocalProvider(LocalDockDrag provides if (enabled) drag::preview else null) {
                            bar(items, background)
                        }
                    }
                },
                tabHeader = {
                    if (root == null) FuyaoTopAppBar(settingsTitle)
                    else PageTitle(root, directoryStates.getValue(selected), null, null)
                },
            ) { capability ->
                val tabs = capability.form == NavigationForm.Tabs
                HorizontalPager(
                    state = pager,
                    modifier = Modifier.fillMaxSize(),
                    key = { ids[it] },
                    userScrollEnabled = active && !selecting && root?.discard == null,
                ) { index ->
                    val id = ids[index]
                    val safe = roots[id]?.body?.safeToRecord ?: spec.settings.all { it.safeToRecord }
                    val fade = motion && effect == TabAnimation.Fade
                    Box(Modifier.fillMaxSize().pageFrame(pager, index, fade, safe)) {
                        CompositionLocalProvider(LocalGlassBackdrop provides null) {
                            if (id == SettingsRoute) {
                                AppSettings(spec, store, appearance, tabs, catalog, change, null,
                                    glassBar != null, screen::open, screen::request)
                            } else {
                                Screen(roots.getValue(id), directoryStates.getValue(id), lists.getValue(id),
                                    tabs, active && selected == id, null, null, screen::open, appearance, catalog,
                                    inPrimaryPager = true)
                            }
                        }
                    }
                }
            }
        }
        composable(DetailRoute) { screen ->
            val id = screen.arguments?.getString("id").orEmpty()
            val page = spec.detail(id)
            if (page == null) {
                MissingPage(screen::close)
            } else {
                Screen(page, rememberSaveable(saver = DirectoryState.Saver) { DirectoryState() },
                    rememberLazyListState(), false, screen === entries.value, null, screen::close, screen::open,
                    appearance, catalog)
            }
        }
        composable(SettingsRoute) { screen ->
            AppSettings(spec, store, appearance, false, catalog, change, screen::close, false, screen::open, screen::request)
        }
        composable(AppearanceRoute) { screen ->
            AppearanceSettings(appearance, change, screen::close)
        }
        composable(StylesRoute) { screen ->
            StyleSettings(appearance, catalog, change, screen::close)
        }
        composable(ColorsRoute) { screen ->
            ColorSettings(appearance, catalog, store, change, screen::close)
        }
        composable(MotionRoute) { screen ->
            MotionSettings(appearance, change, destinations, glassBar, tabAnimation, { animation ->
                store.edit().putString("tab_animation", animation.name).apply()
                tabAnimation = animation
            }, screen::close)
        }
        composable(GlassRoute) { screen ->
            GlassEditor(appearance, glassBar, destinations, { style ->
                saveGlass(style)
                change(appearance.copy(glass = true, transparentBar = false))
            }, screen::close)
        }
        composable(AboutRoute) { screen -> AboutScreen(spec.about, screen::close) { screen.request(LicenseRoute) } }
        composable(LicenseRoute) { screen -> Licenses(spec.about.licenses, screen::close) }
    }
    val localMode = route == MainRoute && (selecting || !directoryStates[selected]?.query.isNullOrEmpty())
    FuyaoBackHandler(discard != null && !localMode) { entry?.close() }
    if (discard != null) {
        FuyaoConfirmDialog(pending != null, discard.label,
            discard.confirmation ?: stringResource(R.string.fuyao_discard), discard.label,
            stringResource(R.string.fuyao_cancel), {
                pending?.let { target ->
                    pending = null
                    if (discard.enabled && discard.busy == null) {
                        discard.run()
                        go(target)
                    }
                }
            }, { pending = null })
    }
}

@Composable
private fun MissingPage(back: () -> Unit) {
    FuyaoSettingsPage(stringResource(R.string.fuyao_unavailable), back) {
        FuyaoButton(stringResource(R.string.fuyao_back), back)
    }
}

@Composable
private fun PageTitle(page: AppPage, state: DirectoryState, settings: (() -> Unit)?, back: (() -> Unit)?,
                      extra: (@Composable () -> Unit)? = null) {
    val body = page.body
    val canSelect = body is PageBody.Directory && (body.selectable || body.batchAction != null)
    val actions: (@Composable RowScope.() -> Unit)? =
        if (settings == null && extra == null && !canSelect && page.actions.isEmpty()) null
        else ({
            extra?.invoke()
            page.actions.forEach { ActionEntry(it, toolbar = true) }
            if (canSelect) FuyaoToolbarAction(AppSymbol.SelectAll, stringResource(R.string.fuyao_select),
                { state.selecting = true }, enabled = body.entries.any { it.enabled })
            if (settings != null) FuyaoToolbarAction(AppSymbol.Settings, stringResource(R.string.fuyao_settings), settings)
        })
    FuyaoTopAppBar(page.title, back = back, actions = actions)
}

/** Use inside the existing FuyaoTheme when navigation and appearance already belong to the app. */
@Composable
fun FuyaoScreen(page: AppPage, onOpen: (String) -> Unit, onBack: (() -> Unit)? = null) {
    val current = LocalAppearance.current
    Screen(page, rememberSaveable(page.id, saver = DirectoryState.Saver) { DirectoryState() },
        rememberLazyListState(), false, true, null, onBack, onOpen, current,
        remember { ThemeCatalog() })
}

@Composable
private fun Screen(
    page: AppPage, state: DirectoryState, list: LazyListState, tabs: Boolean, active: Boolean,
    settings: (() -> Unit)?, back: (() -> Unit)?, open: (String) -> Unit, appearance: Appearance,
    catalog: ThemeCatalog,
    inPrimaryPager: Boolean = false,
) {
    val body = page.body
    val selecting = body is PageBody.Directory && state.selecting
    FuyaoBackHandler(active && body is PageBody.Directory && (selecting || state.query.isNotEmpty())) {
        if (selecting) state.close() else state.query = ""
    }
    val classic = AppUiTheme.policy.controls == AppControlFamily.Eclair
    val selection: @Composable () -> Unit = {
        if (body is PageBody.Directory) SelectionBar(state, body)
    }
    val capture = if (body.safeToRecord) Modifier.FuyaoNavigationBackdrop() else Modifier
    BoxWithConstraints(Modifier.fillMaxSize().then(capture)) {
        val wide = maxWidth >= 760.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)
        var compare by rememberSaveable { mutableStateOf(false) }
        val compareAction: (@Composable () -> Unit)? =
            if (wide && body is PageBody.Form && body.compareStyles && catalog.styles.size > 1) ({
                FuyaoIconToggle(compare, { compare = it }, stringResource(R.string.fuyao_compare))
            }) else null
        FuyaoScaffold(topBar = {
            when {
                selecting && !classic -> selection()
                selecting -> FuyaoTopAppBar(page.title)
                !tabs -> PageTitle(page, state, settings, back, compareAction)
            }
        }, bottomBar = if (selecting && classic) selection else null) { padding ->
            when (body) {
                is PageBody.Directory -> Directory(body, state, list, padding, open)
                is PageBody.Form -> FormBody(body, padding, wide && compare, open, appearance, catalog)
                is PageBody.Tabs -> Centered { TabPanels(body, padding, open, swipeEnabled = !inPrimaryPager) }
                is PageBody.Workspace -> body.content(padding)
                else -> Centered {
                    FuyaoPage(padding = padding) {
                        when (body) {
                            is PageBody.Loading -> FuyaoLoading(body.message)
                            is PageBody.Empty -> { FuyaoText(body.message, Modifier.padding(16.dp)); ActionEntry(body.action) }
                            is PageBody.Error -> { FuyaoText(body.message, Modifier.padding(16.dp)); ActionEntry(body.retry) }
                        }
                    }
                }
            }
        }
    }
}
