package ing.fuyaoskyrocket.ui.app

import android.content.SharedPreferences
import android.net.Uri
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.*
import ing.fuyaoskyrocket.ui.*
import ing.fuyaoskyrocket.ui.R
import ing.fuyaoskyrocket.ui.component.*
import kotlinx.coroutines.launch

internal const val SettingsRoute = "settings"
internal const val AppearanceRoute = "appearance"
internal const val GlassRoute = "glass"
internal const val AboutRoute = "about"
internal const val LicenseRoute = "licenses"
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
    val entry by controller.currentBackStackEntryAsState()
    val home = spec.pages.first().route()
    val route = entry?.destination?.route ?: home
    val multiple = spec.hasPrimaryNavigation
    val settingsTitle = stringResource(R.string.fuyao_settings)
    val destinations = spec.pages.mapIndexed { index, page ->
        Destination(page.route(), page.title,
            page.icon ?: if (index == 0) Icons.Default.Home else Icons.AutoMirrored.Filled.List,
            classicIcon = page.classicIcon)
    } + Destination(SettingsRoute, settingsTitle, Icons.Filled.Settings,
        classicIcon = R.drawable.eclair_ic_menu_preferences)
    val roots = spec.pages.associateBy { it.route() }
    val root = roots[route]
    val directoryStates = roots.keys.associateWith { id ->
        key(id) { rememberSaveable(saver = DirectoryState.Saver) { DirectoryState() } }
    }
    val lists = roots.keys.associateWith { id -> key(id) { rememberLazyListState() } }
    val selecting = root?.body is PageBody.Directory && directoryStates[route]?.selecting == true
    val scope = rememberCoroutineScope()
    val motion = LocalAppMotionEnabled.current
    val direction = if (LocalLayoutDirection.current == LayoutDirection.Ltr) 1 else -1
    val activity = LocalActivity.current
    var pending by remember(entry) { mutableStateOf<String?>(null) }
    val current = root ?: entry?.arguments?.getString("id")?.let(spec.detail)
    val activeDetail = entry?.arguments?.getString("id")
    fun go(target: String) {
        if (target == Back) {
            if (controller.previousBackStackEntry != null) controller.popBackStack() else activity?.finish()
        } else if (target == home) {
            controller.popBackStack(home, inclusive = false)
        } else if (target != route) {
            controller.navigate(target) {
                if (target in roots || multiple && target == SettingsRoute) {
                    popUpTo(home) { saveState = true }
                    restoreState = true
                }
                launchSingleTop = !target.startsWith("detail/")
            }
        }
    }
    fun request(target: String) {
        if (controller.currentBackStackEntry != entry) return
        if (current?.discard != null) pending = target else go(target)
    }
    val open: (String) -> Unit = { id ->
        if (id != activeDetail) request("detail/" + Uri.encode(id))
    }
    val settings: (() -> Unit)? = if (multiple) null else ({ request(SettingsRoute) })
    val back: () -> Unit = { request(Back) }
    val directBack: () -> Unit = {
        if (controller.currentBackStackEntry == entry) controller.popBackStack()
    }
    val isMain = multiple && destinations.any { it.id == route }
    FuyaoNavigationHost(
        destinations, route, ::request, visible = isMain && !selecting,
        onReselect = { id -> lists[id]?.let { scroll ->
            scope.launch { if (motion) scroll.animateScrollToItem(0) else scroll.scrollToItem(0) }
        } },
        glassBar = glassBar,
        tabHeader = {
            if (root == null) FuyaoTopAppBar(settingsTitle)
            else PageTitle(root, directoryStates.getValue(route), null, null)
        },
    ) { capability ->
        val tabs = capability.form == NavigationForm.Tabs
        NavHost(controller, startDestination = home, modifier = Modifier.fillMaxSize(),
            enterTransition = {
                if (motion) slideInHorizontally(tween(280)) { it * direction } else EnterTransition.None
            },
            exitTransition = {
                if (motion) slideOutHorizontally(tween(280)) { -it * direction / 4 } else ExitTransition.None
            },
            popEnterTransition = {
                if (motion) slideInHorizontally(tween(280)) { -it * direction / 4 } else EnterTransition.None
            },
            popExitTransition = {
                if (motion) slideOutHorizontally(tween(280)) { it * direction } else ExitTransition.None
            },
        ) {
            roots.forEach { (id, page) ->
                composable(id) { screen ->
                    Screen(page, directoryStates.getValue(id), lists.getValue(id), tabs, screen == entry,
                        settings, null, open, appearance, catalog, change)
                }
            }
            composable(DetailRoute) { screen ->
                val id = screen.arguments?.getString("id").orEmpty()
                val page = spec.detail(id)
                if (page == null) {
                    MissingPage(directBack)
                } else {
                    Screen(page, rememberSaveable(saver = DirectoryState.Saver) { DirectoryState() },
                        rememberLazyListState(), false, screen == entry, null, back, open, appearance, catalog, change)
                }
            }
            composable(SettingsRoute) {
                AppSettings(spec, store, appearance, tabs, if (multiple) null else directBack,
                    multiple && glassBar != null, open, ::request)
            }
            composable(AppearanceRoute) {
                AppearanceSettings(appearance, catalog, change, multiple, glassBar != null, directBack)
            }
            composable(GlassRoute) {
                GlassEditor(appearance, glassBar, destinations, { style ->
                    saveGlass(style)
                    change(appearance.copy(glass = true, transparentBar = false))
                }, directBack)
            }
            composable(AboutRoute) { AboutScreen(spec.about, directBack) { request(LicenseRoute) } }
            composable(LicenseRoute) { Licenses(spec.about.licenses, directBack) }
        }
    }
    val discard = current?.discard
    FuyaoBackHandler(discard != null && !selecting && directoryStates[route]?.query.isNullOrEmpty(), back)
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
                { state.selecting = true }, enabled = (body as PageBody.Directory).entries.any { it.enabled })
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
        remember { ThemeCatalog() }, null)
}

@Composable
private fun Screen(
    page: AppPage, state: DirectoryState, list: LazyListState, tabs: Boolean, active: Boolean,
    settings: (() -> Unit)?, back: (() -> Unit)?, open: (String) -> Unit, appearance: Appearance,
    catalog: ThemeCatalog, change: ((Appearance) -> Unit)?,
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
            if (wide && body is PageBody.Form && body.compareStyles && change != null) ({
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
                is PageBody.Form -> FormBody(body, padding, wide && compare, open, appearance, catalog, change)
                is PageBody.Tabs -> Centered { TabPanels(body, padding, open) }
                is PageBody.Workspace -> body.content(padding)
                else -> Centered {
                    FuyaoPage(padding = padding) {
                        when (body) {
                            is PageBody.Loading -> FuyaoLoading(body.message)
                            is PageBody.Empty -> { FuyaoText(body.message, Modifier.padding(16.dp)); ActionEntry(body.action) }
                            is PageBody.Error -> { FuyaoText(body.message, Modifier.padding(16.dp)); ActionEntry(body.retry) }
                            else -> Unit
                        }
                    }
                }
            }
        }
    }
}
