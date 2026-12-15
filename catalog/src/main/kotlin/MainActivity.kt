package ing.fuyaoskyrocket.ui.catalog

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.navigation.compose.*
import ing.fuyaoskyrocket.ui.R as UiR
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import ing.fuyaoskyrocket.ui.*
import ing.fuyaoskyrocket.ui.component.*
import ing.fuyaoskyrocket.ui.glass.rememberGlassBar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray

internal data class Example(val id: String, val group: String, val title: String, val path: String, val coordinates: String,
                            val check: String, val themes: Map<String, String>, val search: String)

internal val chinese: Boolean
    @Composable get() = LocalConfiguration.current.locales[0].language == "zh"

@Composable
internal fun label(en: String, zh: String) = if (chinese) zh else en

private fun readExamples(raw: String): List<Example> {
    val entries = JSONArray(raw)
    return List(entries.length()) { index ->
        val item = entries.getJSONObject(index)
        val themes = item.getJSONObject("themes")
        val coords = item.getJSONArray("coords")
        Example(item.getString("id"), item.getString("group"), item.getString("title"), item.getString("path"),
            List(coords.length()) { coords.getString(it) }.joinToString("\n"), item.getString("check"),
            themes.keys().asSequence().associateWith { themes.getString(it) }, item.toString())
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        FuyaoSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= 29) window.isNavigationBarContrastEnforced = false
        val store = getSharedPreferences("app_theme", MODE_PRIVATE)
        val catalog = ThemeCatalog()
        setContent {
            val examples by produceState<List<Example>?>(null) {
                value = withContext(Dispatchers.IO) {
                    assets.open("components.json").bufferedReader().use { readExamples(it.readText()) }
                }
            }
            FuyaoAppearanceHost(store, catalog, defaults = Appearance(blur = true, systemFont = false)) { current, change ->
                FuyaoSystemBars(window)
                FuyaoThemeReveal {
                    Box(Modifier.fillMaxSize().background(AppUiTheme.palette.background)) {
                        examples?.let { Catalog(it, current, catalog, change) }
                    }
                }
            }
        }
    }
}

private const val Index = "index"
private const val PreviewRoute = "motion"
private const val AppearanceRoute = "theme"
private const val DetailRoute = "component/{id}"

@Composable
private fun Catalog(examples: List<Example>, appearance: Appearance, catalog: ThemeCatalog, change: (Appearance) -> Unit) {
    val navigation = rememberNavController()
    val entry by navigation.currentBackStackEntryAsState()
    val route = entry?.destination?.route ?: Index
    val entries = listOf(
        Destination(Index, label("Library", "组件"), Icons.AutoMirrored.Filled.List,
            classicIcon = UiR.drawable.eclair_ic_menu_manage),
        Destination(PreviewRoute, label("Preview", "预览"), Icons.Default.PlayArrow,
            classicIcon = UiR.drawable.eclair_ic_menu_view),
        Destination(AppearanceRoute, label("Appearance", "外观"), Icons.Default.Settings,
            classicIcon = UiR.drawable.eclair_ic_menu_preferences),
    )
    val library = rememberSaveable(saver = LibraryState.Saver) { LibraryState() }
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val sample = rememberSaveable(saver = DemoState.Saver) { DemoState() }
    val motion = LocalAppMotionEnabled.current
    val direction = if (LocalLayoutDirection.current == LayoutDirection.Ltr) 1 else -1
    val pendingChanges = remember { mutableStateListOf<String>() }
    val context = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(Unit) {
        val changed = withContext(Dispatchers.IO) {
            runCatching { context.assets.open("affected.txt").bufferedReader().use { it.readLines() } }.getOrDefault(emptyList())
        }
        pendingChanges.addAll(changed)
    }
    val visible = remember(examples, pendingChanges.size, appearance.style, library.query, library.filter) {
        examples.filter { example ->
            val rendering = example.themes.getValue(appearance.style.name)
            example.search.contains(library.query, ignoreCase = true) && when (library.filter) {
                1 -> example.id in pendingChanges
                2 -> listOf("替代", "关闭", "不适用").any { it in rendering }
                else -> true // No device acceptances are recorded initially.
            }
        }
    }
    val titleBar: @Composable () -> Unit = {
        when (route) {
            Index -> LibraryTitle(library, visible)
            PreviewRoute -> FuyaoTopAppBar(entries[1].label)
            AppearanceRoute -> FuyaoTopAppBar(entries[2].label)
        }
    }
    FuyaoNavigationHost(
        entries, route, { destination ->
            if (destination == Index) navigation.popBackStack(Index, inclusive = false)
            else navigation.navigate(destination) {
                popUpTo(Index) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        },
        visible = route != DetailRoute && !library.selecting,
        onReselect = { if (it == Index) scope.launch {
            if (motion) list.animateScrollToItem(0) else list.scrollToItem(0)
        } },
        glassBar = rememberGlassBar(),
        tabHeader = titleBar,
    ) { capabilities ->
        val tabs = capabilities.form == NavigationForm.Tabs
        FuyaoNavigationBackdrop(Modifier.fillMaxSize()) {
            // NavHost owns the seekable predictive transition and cancellation. The
            // underlying entry remains composed with its original list and draft.
            NavHost(navigation, startDestination = Index, modifier = Modifier.fillMaxSize(),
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
                composable(Index) {
                    LibraryPage(library, visible, list, tabs, route == Index) { item ->
                        if (navigation.currentDestination?.route == Index) {
                            navigation.navigate("component/" + item.id) { launchSingleTop = true }
                        }
                    }
                }
                composable(PreviewRoute) { Preview(entries[1].label, sample, tabs) }
                composable(AppearanceRoute) {
                    FuyaoScaffold(topBar = { if (!tabs) FuyaoTopAppBar(entries.last().label) }) { padding ->
                        FuyaoPage(padding = padding) {
                            FuyaoAppearancePage(appearance, catalog, change, capabilities.glassAvailable)
                        }
                    }
                }
                composable(DetailRoute) { page ->
                    val current = examples.firstOrNull { it.id == page.arguments?.getString("id") }
                    if (current == null) {
                        LaunchedEffect(page) { navigation.popBackStack() }
                    } else {
                        DetailPage(current, sample, appearance, change) {
                            if (navigation.currentBackStackEntry == page) navigation.popBackStack()
                        }
                    }
                }
            }
        }
    }
}

private class LibraryState {
    var query by mutableStateOf("")
    var filter by mutableIntStateOf(0)
    var selecting by mutableStateOf(false)
    var selected by mutableStateOf(listOf<String>())

    fun closeSelection() {
        selected = emptyList()
        selecting = false
    }

    companion object {
        val Saver = androidx.compose.runtime.saveable.listSaver<LibraryState, Any>(
            save = { listOf(it.query, it.filter, it.selecting) + it.selected },
            restore = { values -> LibraryState().apply {
                query = values[0] as String
                filter = values[1] as Int
                selecting = values[2] as Boolean
                selected = values.drop(3).map { it as String }
            } }
        )
    }
}

@Composable
private fun LibraryTitle(state: LibraryState, entries: List<Example>) {
    FuyaoTopAppBar("FuyaoUI", actions = {
        FuyaoToolbarAction(AppSymbol.Check, label("Select", "选择"), {
            state.selecting = true
        }, enabled = entries.isNotEmpty())
    })
}

@Composable
private fun LibraryPage(
    state: LibraryState, entries: List<Example>, list: LazyListState, tabs: Boolean, active: Boolean, open: (Example) -> Unit,
) {
    FuyaoBackHandler(active && (state.selecting || state.query.isNotEmpty())) {
        if (state.selecting) state.closeSelection() else state.query = ""
    }
    val classic = AppUiTheme.policy.controls == AppControlFamily.Eclair
    val selection: @Composable () -> Unit = {
        val all = state.selected.size == entries.size && entries.isNotEmpty()
        val select = if (all) label("Clear selection", "清空选择") else label("Select all", "全选")
        FuyaoSelectionBar(label("${state.selected.size} selected", "已选 ${state.selected.size} 项"), state::closeSelection) {
            val toggleAll = { state.selected = if (all) emptyList() else entries.map { it.id } }
            if (classic) FuyaoButton(select, toggleAll)
            else FuyaoToolbarAction(if (all) AppSymbol.Close else AppSymbol.SelectAll, select, toggleAll)
        }
    }
    FuyaoScaffold(
        topBar = {
            when {
                state.selecting && !classic -> selection()
                state.selecting -> FuyaoTopAppBar("FuyaoUI")
                !tabs -> LibraryTitle(state, entries)
            }
        },
        bottomBar = if (state.selecting && classic) selection else null,
    ) { padding ->
        val grouped = remember(entries) { entries.groupBy { it.group } }
        val groupedCards = AppUiTheme.policy.controls == AppControlFamily.Miuix
        val modern = AppUiTheme.style == FuyaoStyle.MATERIAL_YOU
        val localized = chinese
        FuyaoLazyPage(state = list, padding = padding) {
            if (!state.selecting) item("query") { LibraryFilter(state) }
            if (entries.isEmpty()) item("empty") {
                FuyaoEmptyState(label("No matches", "没有匹配项"), label("Reset", "重置")) {
                    state.query = ""
                    state.filter = 0
                }
            }
            grouped.forEach { (group, items) ->
                val title = if (localized) group else groupNames[group] ?: group
                if (groupedCards || modern) {
                    item("group-$group") {
                        FuyaoSettingsGroup(title) {
                            items.forEachIndexed { i, item ->
                                key(item.id) { LibraryRow(item, i, items.size, state, open) }
                            }
                        }
                    }
                } else {
                    item("heading-$group") { FuyaoSectionHeading(title) }
                    itemsIndexed(items, key = { _, item -> item.id }) { i, item ->
                        LibraryRow(item, i, items.size, state, open)
                    }
                }
            }
        }
    }
}

private val groupNames = mapOf(
    "主题" to "Theme", "基础" to "Basics", "操作" to "Actions", "输入" to "Input",
    "页面" to "Pages", "导航" to "Navigation", "玻璃" to "Glass", "设置" to "Settings",
    "弹层" to "Overlays", "反馈" to "Feedback",
)

@Composable
private fun LibraryRow(item: Example, index: Int, count: Int, state: LibraryState, open: (Example) -> Unit) {
    val title = if (chinese) item.title else item.id.removePrefix("Fuyao")
    val value = if (chinese) item.id else item.path.substringAfterLast('/')
    if (!state.selecting) {
        FuyaoListRow(title, value, { open(item) }, groupIndex = index, groupSize = count)
    } else {
        val checked = item.id in state.selected
        FuyaoPreference(title, Modifier.toggleable(checked, role = Role.Checkbox) {
            state.selected = if (it) state.selected + item.id else state.selected - item.id
        }, summary = value, trailing = {
            Box(Modifier.clearAndSetSemantics {}) { FuyaoCheckbox(checked, null) }
        })
    }
}

@Composable
private fun LibraryFilter(state: LibraryState) {
    val filters = listOf(label("All", "全部"), label("Updates", "受更新影响"),
        label("Alternatives", "替代与关闭"), label("Pending QA", "待验收"))
    val spacing = AppUiTheme.spacing
    val vintage = AppUiTheme.policy.continuousLists
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = spacing.contentInset, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            FuyaoSearchField(state.query, { state.query = it }, label("Search components", "搜索组件"),
                Modifier.weight(1f))
            if (vintage) FuyaoSearchClear(state.query) { state.query = it }
        }
        when {
            AppUiTheme.components.filters == FilterPresentation.Dropdown -> {
                var expanded by remember { mutableStateOf(false) }
                Box(Modifier.padding(horizontal = spacing.contentInset)) {
                    FuyaoDropdownButton(filters[state.filter], { expanded = true })
                    FuyaoDropdownMenu(expanded, { expanded = false }, filters.mapIndexed { index, text ->
                        AppDropdownItem(text, state.filter == index) { expanded = false; state.filter = index }
                    })
                }
            }
            AppUiTheme.policy.controls == AppControlFamily.Miuix ->
                FuyaoChoicePreference(label("Filter", "筛选"), state.filter,
                    filters.mapIndexed { i, text -> AppPreferenceOption(i, text) }, { i, _ -> state.filter = i })
            else -> Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = spacing.contentInset),
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                filters.forEachIndexed { index, text -> FuyaoFilterChip(state.filter == index, { state.filter = index }, text) }
            }
        }
    }
}
