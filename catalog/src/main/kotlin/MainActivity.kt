package ing.fuyaoskyrocket.ui.catalog

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.rememberPagerState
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

internal data class Example(val id: String, val title: String, val path: String, val coordinates: String,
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
        Example(item.getString("id"), item.getString("title"), item.getString("path"),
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
                    FuyaoSurface(Modifier.fillMaxSize(), color = AppUiTheme.palette.background) {
                        examples?.let { Catalog(it, current, catalog, change) }
                    }
                }
            }
        }
    }
}

@Composable
private fun Catalog(examples: List<Example>, appearance: Appearance, catalog: ThemeCatalog, change: (Appearance) -> Unit) {
    val entries = listOf(
        Destination("index", label("Library", "组件"), Icons.AutoMirrored.Filled.List),
        Destination("motion", label("Preview", "预览"), Icons.Default.PlayArrow),
        Destination("theme", label("Appearance", "外观"), Icons.Default.Settings),
    )
    var route by rememberSaveable { mutableStateOf("index") }
    var detail by rememberSaveable { mutableStateOf<String?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableIntStateOf(0) }
    var compare by rememberSaveable { mutableStateOf(false) }
    var other by rememberSaveable { mutableStateOf(FuyaoStyle.MIUIX) }
    var selected by rememberSaveable { mutableStateOf(listOf<String>()) }
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val current = examples.find { it.id == detail }
    val sample = rememberSaveable(saver = DemoState.Saver) { DemoState() }
    val pendingChanges = remember { mutableStateListOf<String>() }
    val context = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(Unit) {
        val changed = withContext(Dispatchers.IO) {
            runCatching { context.assets.open("affected.txt").bufferedReader().use { it.readLines() } }.getOrDefault(emptyList())
        }
        pendingChanges.addAll(changed)
    }
    FuyaoBackHandler(route != "index" || current != null || selected.isNotEmpty() || query.isNotEmpty()) {
        when {
            current != null -> detail = null
            route != "index" -> route = "index"
            selected.isNotEmpty() -> selected = emptyList()
            else -> query = ""
        }
    }
    FuyaoNavigationHost(
        entries, route, { route = it }, visible = current == null && selected.isEmpty(),
        onReselect = { if (it == "index") scope.launch { list.animateScrollToItem(0) } },
        glassBar = rememberGlassBar(),
    ) { capabilities ->
        FuyaoNavigationBackdrop(Modifier.fillMaxSize()) {
            when {
                current != null -> {
                    BoxWithConstraints {
                        val wide = maxWidth >= 760.dp
                        FuyaoScaffold(topBar = {
                            FuyaoTopAppBar(current.id.removePrefix("Fuyao"), back = { detail = null },
                                actions = if (wide) { { FuyaoIconToggle(compare, { compare = it }, label("Compare", "对照")) } } else null)
                        }) { padding ->
                            Row(Modifier.fillMaxSize()) {
                                Box(Modifier.weight(1f)) {
                                    Detail(current, sample, appearance.style, padding) { change(appearance.copy(style = it)) }
                                }
                                if (wide && compare) {
                                    Box(Modifier.weight(1f)) {
                                        FuyaoTheme(appearance.copy(style = other)) {
                                            FuyaoSurface(Modifier.fillMaxSize()) {
                                                Detail(current, sample, other, padding) { other = it }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                route == "theme" -> FuyaoSettingsPage(entries.last().label) {
                    FuyaoAppearancePage(appearance, catalog, change, capabilities.glassAvailable)
                }
                route == "motion" -> Preview(entries[1].label, sample)
                else -> {
                    val filters = listOf(label("All", "全部"), label("Updates", "受更新影响"),
                        label("Alternatives", "替代与关闭"), label("Pending QA", "待验收"))
                    val visible = examples.filter { example ->
                        val rendering = example.themes.getValue(appearance.style.name)
                        example.search.contains(query, ignoreCase = true) && when (filter) {
                            1 -> example.id in pendingChanges
                            2 -> listOf("替代", "关闭", "不适用").any { it in rendering }
                            else -> true // No device acceptances are recorded initially.
                        }
                    }
                    FuyaoScaffold(topBar = {
                        if (selected.isNotEmpty()) {
                            FuyaoSelectionBar(selected.size.toString(), { selected = emptyList() }) {
                                FuyaoToolbarAction(AppSymbol.SelectAll, label("Select all", "全选"), { selected = visible.map { it.id } })
                            }
                        } else FuyaoTopAppBar("FuyaoUI", actions = {
                            FuyaoToolbarAction(AppSymbol.Check, label("Select", "选择"), {
                                visible.firstOrNull()?.let { selected = listOf(it.id) }
                            }, enabled = visible.isNotEmpty())
                        })
                    }) { padding ->
                        FuyaoLazyPage(state = list, padding = padding) {
                            item("query") {
                                FuyaoSearchField(query, { query = it }, label("Search components or dependencies", "搜索组件或依赖"),
                                    Modifier.fillMaxWidth().padding(horizontal = 12.dp))
                                FuyaoChoicePreference(label("Filter", "筛选"), filter,
                                    filters.mapIndexed { i, text -> AppPreferenceOption(i, text) }, { i, _ -> filter = i })
                            }
                            if (visible.isEmpty()) item("empty") {
                                FuyaoEmptyState(label("No matches", "没有匹配项"), label("Reset", "重置")) {
                                    query = ""
                                    filter = 0
                                }
                            }
                            items(visible, key = { it.id }) { entry ->
                                val summary = if (chinese) entry.title else entry.path.substringAfterLast('/')
                                if (selected.isEmpty()) FuyaoListRow(entry.id, summary, { detail = entry.id })
                                else FuyaoChoiceRow(entry.id, summary, entry.id in selected, {
                                    selected = if (entry.id in selected) selected - entry.id else selected + entry.id
                                })
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Detail(example: Example, state: DemoState, style: FuyaoStyle, padding: PaddingValues, select: (FuyaoStyle) -> Unit) {
    FuyaoPage(padding = padding) {
        FuyaoChoicePreference(label("Style", "风格"), style,
            FuyaoStyle.entries.map { AppPreferenceOption(it, it.label) }, { choice, _ -> select(choice) })
        FuyaoSettingsGroup(if (chinese) example.title else example.id) {
            Sample(example.id, state)
        }
        FuyaoInfoRow(label("Source", "源码"), example.path)
        FuyaoInfoRow(label("Dependencies", "依赖"), example.coordinates)
        FuyaoInfoRow(label("Design target", "设计目标"), example.themes.getValue(style.name))
        FuyaoInfoRow(label("Manual check · pending", "待人工验收"), example.check)
    }
}

@Composable
private fun Preview(title: String, state: DemoState) {
    val pages = rememberPagerState { 3 }
    val scope = rememberCoroutineScope()
    FuyaoFixedPreview(preview = {
        Column(Modifier.safeDrawingPadding()) {
            FuyaoPageHeading(title)
            Row(Modifier.padding(horizontal = 12.dp)) {
                repeat(3) { page ->
                    FuyaoFilterChip(pages.settledPage == page, { scope.launch { pages.animateScrollToPage(page) } }, (page + 1).toString())
                }
            }
        }
    }) {
        FuyaoPager(pages, { state.status = it }) { page ->
            FuyaoScaffold(topBar = { FuyaoTopAppBar("${page + 1} / 3") }, insets = WindowInsets.safeDrawing.only(
                WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)) { padding ->
                FuyaoLazyPage(padding = padding) {
                    items(64, key = { it }) { index ->
                        FuyaoSwitchPreference("$title ${index + 1}", state.enabled, { state.enabled = it })
                    }
                }
            }
        }
    }
}
