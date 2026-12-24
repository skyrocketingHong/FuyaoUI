package ing.fuyaoskyrocket.ui.catalog

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ing.fuyaoskyrocket.ui.*
import ing.fuyaoskyrocket.ui.component.*
import androidx.navigation.compose.rememberNavController
import ing.fuyaoskyrocket.ui.app.FuyaoNavHost
import ing.fuyaoskyrocket.ui.app.fuyaoPage
import ing.fuyaoskyrocket.ui.app.FuyaoSettings
import ing.fuyaoskyrocket.ui.app.SettingsItem
import kotlinx.coroutines.launch

internal class DemoState {
    var enabled by mutableStateOf(true)
    var draft by mutableStateOf("")
    var saved by mutableStateOf("")
    var fraction by mutableFloatStateOf(.5f)
    var status by mutableIntStateOf(0)
    companion object {
        val Saver = listSaver<DemoState, Any>(
            save = { listOf(it.enabled, it.draft, it.saved, it.fraction, it.status) },
            restore = { values -> DemoState().apply {
                enabled = values[0] as Boolean
                draft = values[1] as String
                saved = values[2] as String
                fraction = values[3] as Float
                status = values[4] as Int
            } },
        )
    }
}

@Composable
internal fun Sample(id: String, state: DemoState) {
    when (id.removePrefix("Fuyao")) {
        "TextPreference", "SliderPreference", "SwitchPreference", "ChoicePreference", "NavigationPreference",
        "Preference", "InfoRow", "StyleHost", "StylePreference", "ChoiceRow", "ReorderRow" ->
            FuyaoSettingsGroup("") { SampleContent(id, state) }
        else -> SampleContent(id, state)
    }
}

@Composable
private fun SampleContent(id: String, state: DemoState) {
    val title = label("Preview", "预览")
    val save = label("Save", "保存")
    val cancel = label("Cancel", "取消")
    val loading = label("Loading", "加载中")
    val toggle = { state.enabled = !state.enabled }
    val haptics = FuyaoHaptics()
    val scope = rememberCoroutineScope()
    var open by remember(id) { mutableStateOf(false) }
    val show = { open = true }
    val close = { open = false }
    val checked = state.enabled
    val onChange: (Boolean) -> Unit = { state.enabled = it }
    val icon: @Composable () -> Unit = { AppSymbolIcon(if (checked) AppSymbol.Check else AppSymbol.Add, title) }
    val component = id.removePrefix("Fuyao")
    val spacing = AppUiTheme.spacing
    // Full rows, windows, groups and page samples already own their content edges.
    val standalone = component in setOf(
        "Text", "Icon", "Badge", "StatusLabel", "Button", "TonalButton", "OutlinedButton", "TextButton",
        "IconButton", "TonalIconButton", "OutlinedIconButton", "IconToggle", "ToolbarAction", "Switch",
        "Checkbox", "RadioButton", "FilterChip", "AssistChip", "DropdownMenu", "DropdownButton",
        "Dialog", "ConfirmDialog", "BackHandler", "BottomSheet", "Tooltip", "Snackbar", "Haptics",
        "CircularProgress", "LinearProgress", "AdaptiveLayout", "Refresh",
    )
    val frame = if (standalone) Modifier.padding(horizontal = spacing.contentInset, vertical = 12.dp) else Modifier
    Column(Modifier.fillMaxWidth().then(frame), verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = if (standalone) Alignment.CenterHorizontally else Alignment.Start) {
        when (component) {
            "Text" -> FuyaoText(title)
            "Icon" -> FuyaoIcon(Icons.Default.Settings, title)
            "Surface" -> FuyaoSurface(Modifier.fillMaxWidth()) { FuyaoText(title, Modifier.padding(spacing.contentInset)) }
            "Card" -> FuyaoCard(Modifier.fillMaxWidth().padding(horizontal = spacing.paneOuterInset)) {
                FuyaoText(title, Modifier.padding(spacing.contentInset))
            }
            "Divider" -> FuyaoDivider()
            "StatusLabel" -> FuyaoStatusLabel(title, checked)
            "Badge" -> FuyaoBadge(128)
            "Button" -> FuyaoButton(title, toggle)
            "TonalButton" -> FuyaoTonalButton(title, toggle)
            "OutlinedButton" -> FuyaoOutlinedButton(title, toggle)
            "TextButton" -> FuyaoTextButton(title, toggle)
            "IconButton" -> FuyaoIconButton(toggle, content = icon)
            "TonalIconButton" -> FuyaoTonalIconButton(toggle, content = icon)
            "OutlinedIconButton" -> FuyaoOutlinedIconButton(toggle, content = icon)
            "IconToggle" -> FuyaoIconToggle(checked, onChange, title)
            "ToolbarAction" -> FuyaoToolbarAction(AppSymbol.Settings, title, toggle)
            "FloatingAction" -> FuyaoFloatingAction(title, toggle)
            "TextField", "TextPreference" -> {
                FuyaoTextPreference(title, state.draft) { state.draft = it }
                Column(Modifier.padding(horizontal = spacing.contentInset)) {
                    FuyaoButton(save, { state.saved = state.draft }, enabled = state.draft != state.saved)
                    if (state.saved.isNotBlank()) FuyaoText(state.saved)
                }
            }
            "SearchField", "SearchClear", "SearchTopBar" -> FuyaoSearchTopBar(
                state.draft, { state.draft = it }, title, { state.draft = "" })
            "Switch" -> FuyaoSwitch(checked, onChange)
            "Checkbox" -> FuyaoCheckbox(checked, onChange)
            "RadioButton" -> Row {
                FuyaoRadioButton(checked, { onChange(true) })
                FuyaoRadioButton(!checked, { onChange(false) })
            }
            "Slider", "SliderPreference" -> FuyaoSliderPreference(title, state.fraction) { state.fraction = it }
            "FilterChip" -> FuyaoFilterChip(checked, toggle, title)
            "AssistChip" -> FuyaoAssistChip(toggle, title)
            "DropdownMenu", "DropdownButton" -> Box {
                FuyaoDropdownButton(title, show)
                FuyaoDropdownMenu(open, close, listOf(AppDropdownItem(title, checked) { toggle(); close() }))
            }
            "TopAppBar" -> FuyaoTopAppBar(title)
            "SelectionBar" -> FuyaoSelectionBar(title, toggle) { FuyaoTextButton(save, toggle) }
            "PageHeading" -> FuyaoPageHeading(title)
            "SectionHeading" -> FuyaoSectionHeading(title)
            "ChoiceRow" -> FuyaoChoiceRow(title, null, checked, toggle)
            "ReorderRow" -> FuyaoReorderRow("$title ${state.status + 1}", title, label("Up", "上移"),
                label("Down", "下移"), state.status > 0, state.status < 2) { state.status += it }
            "RowAffordance", "ListRow" -> FuyaoListRow(title, state.saved, toggle, materialIcon = componentIcon(id))
            "Preference" -> FuyaoPreference(title, onClick = toggle, leading = {
                AppSymbolIcon(AppSymbol.Settings, null)
            })
            "NavigationPreference" -> FuyaoNavigationPreference(title, toggle, materialIcon = componentIcon(id))
            "InfoRow" -> FuyaoInfoRow(title, id)
            "AboutPage" -> {
                val context = LocalContext.current
                val version = remember(context) {
                    context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
                }
                FuyaoAboutPage(context.applicationInfo.loadLabel(context.packageManager).toString(), version, "Apache 2.0", show)
                FuyaoScrollableSheet(open, close, title = "Apache License") { padding ->
                    FuyaoPage(padding = padding) { FuyaoLicensePage("Gradle", "https://gradle.org", license()) }
                }
            }
            "LicensePage" -> FuyaoLicensePage("Android", "https://www.apache.org/licenses/LICENSE-2.0", license())
            "Dialog", "ConfirmDialog", "BackHandler" -> {
                FuyaoButton(title, show)
                FuyaoConfirmDialog(open, title, state.draft, save, cancel, { state.saved = state.draft; close() }, close)
            }
            "AppLanguagePreference" -> {
                var choice by rememberSaveable { mutableStateOf<String?>(null) }
                FuyaoSettingsGroup("") {
                    FuyaoAppLanguagePreference(listOf("zh-CN", "en", "ja", "pt-BR"), choice) { choice = it }
                }
            }
            "LocaleBadge" -> Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf("zh-CN", "en", "ja", "pt-BR").forEach { tag -> FuyaoLocaleBadge(tag, true, false) }
            }
            "FormField" -> FuyaoFormField(state.draft, { state.draft = it }, Modifier.fillMaxWidth().padding(16.dp),
                label = title, maxLines = 3, supportingText = label("Up to 32 characters", "最多 32 个字符"),
                isError = state.draft.length > 32)
            "ColorSample" -> FuyaoColorSample(AppUiTheme.palette.accent, title,
                label("Accent color", "主题色"), Modifier.padding(16.dp))
            "ValueTable", "ValueSheet" -> {
                val values = listOf(
                    ValueItem("sRGB", "64, 128, 192"), ValueItem("Hex", "#4080C0"),
                    ValueItem("CSS", "rgb(64 128 192 / 100%)", true),
                )
                if (component == "ValueSheet") {
                    FuyaoButton(title, show)
                    FuyaoValueSheet(open, close, title, values)
                } else FuyaoValueTable(values, Modifier.padding(16.dp))
            }
            "SheetViewport", "ScrollableSheet" -> {
                FuyaoButton(title, show)
                FuyaoScrollableSheet(open, close, title) { padding ->
                    FuyaoLazyPage(padding = padding) {
                        items(24) { i -> FuyaoPreference("$title ${i + 1}") }
                        item { FuyaoTextButton(cancel, close) }
                    }
                }
            }
            "BottomSheet" -> {
                FuyaoButton(title, show)
                FuyaoBottomSheet(open, close, title = title) { FuyaoTextButton(cancel, close) }
            }
            "Tooltip" -> FuyaoTooltip(title) { FuyaoIconButton(toggle, content = icon) }
            "Snackbar" -> {
                val snackbar = rememberAppSnackbarHostState()
                FuyaoButton(title, { scope.launch { snackbar.showSnackbar(title) } })
                FuyaoSnackbar(snackbar)
            }
            "CircularProgress" -> FuyaoCircularProgress()
            "LinearProgress" -> FuyaoLinearProgress()
            "Loading" -> FuyaoLoading(loading)
            "EmptyState" -> FuyaoEmptyState(title, save, toggle)
            "ErrorState" -> FuyaoErrorState(label("Sample error", "示例错误"), label("Retry", "重试"), toggle)
            "Haptics" -> FuyaoButton(title, haptics)
            "Refresh" -> FuyaoRefresh(false, toggle) { FuyaoButton(label("Refresh", "刷新"), toggle) }
            "SwitchPreference" -> FuyaoSwitchPreference(title, checked, onChange, materialIcon = componentIcon(id))
            "SettingsSurface" -> FuyaoSettingsGroup(title) {
                FuyaoSwitchPreference(title, checked, onChange, materialIcon = componentIcon(id))
                Row(Modifier.fillMaxWidth().FuyaoSettingsSurface().padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    FuyaoTonalButton(label("Reset", "重置"), { state.draft = state.saved }, Modifier.weight(1f), checked)
                    FuyaoButton(save, { state.saved = state.draft }, Modifier.weight(1f), checked)
                }
                FuyaoTextPreference(save, state.draft) { state.draft = it }
            }
            "SettingsGroup" -> FuyaoSettingsGroup(title) {
                FuyaoSwitchPreference(title, checked, onChange, materialIcon = componentIcon(id))
                FuyaoTextPreference(save, state.draft) { state.draft = it }
            }
            "ChoicePreference" -> FuyaoChoicePreference(title, checked,
                listOf(AppPreferenceOption(true, save), AppPreferenceOption(false, cancel)), { value, _ -> onChange(value) }, materialIcon = componentIcon(id))
            "StyleHost", "StylePreference" -> FuyaoInfoRow(title, "FuyaoStyleHost\nFuyaoStylePreference")
            "NavHost" -> {
                val controller = rememberNavController()
                val next = label("Open details", "打开详情")
                val detail = label("Details", "详情")
                FuyaoNavHost(controller, "list", Modifier.height(360.dp).consumeWindowInsets(WindowInsets.safeDrawing)) {
                    fuyaoPage("list") {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            FuyaoButton(next, { controller.navigate("detail") { launchSingleTop = true } })
                        }
                    }
                    fuyaoPage("detail") {
                        FuyaoSettingsPage(detail, { controller.popBackStack() }) {
                            FuyaoInfoRow(title, "FuyaoNavHost")
                        }
                    }
                }
            }
            "Settings" -> {
                val context = LocalContext.current
                val host = LocalAppearance.current
                val store = remember(context, host.style) {
                    context.getSharedPreferences("settings_demo_" + host.style.name, 0)
                }
                val catalog = remember(host.style) { ThemeCatalog(default = host.style) }
                FuyaoSettings(store, modifier = Modifier.fillMaxWidth().height(480.dp)
                    .consumeWindowInsets(WindowInsets.safeDrawing), catalog = catalog, defaults = host) {
                    FuyaoSettingsPage(label("Sample settings", "设置示例")) {
                        Personalization()
                        Group(label("Startup", "启动"), SettingsItem.Splash, SettingsItem.Motion)
                        Group("", SettingsItem.About)
                    }
                }
            }
            "App", "Screen" -> FuyaoSettingsGroup(title) {
                FuyaoSwitchPreference(label("Notifications", "通知"), checked, onChange, materialIcon = Icons.Filled.Notifications)
                FuyaoTextPreference(label("Name", "名称"), state.draft) { state.draft = it }
            }
            "SystemBars" -> {
                val density = androidx.compose.ui.platform.LocalDensity.current
                FuyaoSettingsGroup(title) {
                    FuyaoPreference(label("Status bar", "状态栏"),
                        summary = with(density) { WindowInsets.statusBars.getTop(this).toDp().value.toInt().toString() + " dp" })
                    FuyaoPreference(label("Navigation bar", "导航栏"),
                        summary = with(density) { WindowInsets.navigationBars.getBottom(this).toDp().value.toInt().toString() + " dp" })
                }
            }
            "Theme", "ThemeReveal", "Motion", "AppearanceHost", "AppearancePage" -> {
                val host = LocalAppearance.current
                var preview by remember(host) { mutableStateOf(host) }
                FuyaoTheme(preview) {
                    FuyaoThemeReveal { FuyaoAppearancePage(preview, remember { ThemeCatalog() }, { preview = it }) }
                }
            }
            "AdaptiveLayout" -> FuyaoAdaptiveLayout(checked,
                { FuyaoButton(title, toggle) }, { FuyaoOutlinedButton(cancel, toggle) })
            "Scaffold", "FixedPreview", "ScrollBar", "ScrollEdge", "Page", "LazyPage", "SettingsPage" -> {
                val scroll = rememberLazyListState()
                Box(Modifier.height(360.dp).fillMaxWidth().consumeWindowInsets(WindowInsets.safeDrawing)) {
                    val body: @Composable () -> Unit = {
                        FuyaoScaffold(topBar = { FuyaoTopAppBar(title) }, insets = WindowInsets(0)) { padding ->
                            if (component == "Page" || component == "SettingsPage") {
                                FuyaoPage(padding = padding) {
                                    repeat(12) { i -> FuyaoSwitchPreference("$title ${i+1}", checked, onChange) }
                                }
                            } else {
                                FuyaoLazyPage(state = scroll, padding = padding) {
                                    items(30) { i -> FuyaoListRow("$title ${i+1}", null, toggle) }
                                }
                                FuyaoScrollBar(scroll, Modifier.align(Alignment.CenterEnd))
                            }
                        }
                    }
                    if (component == "FixedPreview") FuyaoFixedPreview({ FuyaoPageHeading(title) }, body)
                    else body()
                }
            }
            "NavigationHost", "NavigationBar", "NavigationRail", "Tabs", "Pager", "NavigationIndicator",
            "GlassNavigation", "LiquidGlassBar", "NavigationBackdrop", "DockGeometry", "DockGesture" -> NavigationSample(id)
            else -> error("Unregistered example: $id")
        }
    }
}

@Composable
private fun license(): String {
    val context = LocalContext.current
    return remember(context) { context.assets.open("fuyaoui/Apache-2.0.txt").bufferedReader().use { it.readText() } }
}

@Composable
private fun NavigationSample(id: String) {
    val entries = listOf(
        Destination("0", label("Home", "主页"), Icons.Default.Home),
        Destination("1", label("List", "列表"), Icons.AutoMirrored.Filled.List),
        Destination("2", label("Settings", "设置"), Icons.Default.Settings),
    )
    var paged by rememberSaveable { mutableStateOf(true) }
    var safe by rememberSaveable { mutableStateOf(true) }
    var visible by rememberSaveable { mutableStateOf(true) }
    var selected by rememberSaveable { mutableIntStateOf(0) }
    val pager = rememberPagerState(initialPage = selected) { entries.size }
    val scope = rememberCoroutineScope()
    val motion = LocalAppMotionEnabled.current
    FuyaoSwitchPreference(label("Use pager", "左右翻页"), paged, {
        if (it) pager.requestScrollToPage(selected)
        paged = it
    })
    FuyaoSwitchPreference(label("SDR source", "登记 SDR 背景"), safe, { safe = it })
    FuyaoSwitchPreference(label("Show navigation", "显示导航"), visible, { visible = it })
    val appearance = LocalAppearance.current
    val preview = appearance.copy(glass = id !in listOf("FuyaoNavigationBar", "FuyaoNavigationRail"))
    FuyaoTheme(preview) {
        ing.fuyaoskyrocket.ui.glass.FuyaoGlassNavigation { bar ->
            val frame = Modifier.height(340.dp).consumeWindowInsets(WindowInsets.safeDrawing)
            val rail = id == "FuyaoNavigationRail"
            @Composable fun panel(index: Int, capability: NavigationCapabilities) {
                if (id == "FuyaoGlassNavigation") {
                    val list = rememberLazyListState()
                    var reversed by rememberSaveable { mutableStateOf(false) }
                    FuyaoScaffold(safeToRecord = safe, insets = WindowInsets(0),
                        topBar = {
                            FuyaoTopAppBar(entries[index].label, back = {
                                if (index == 0) scope.launch { list.scrollToItem(0) }
                                else if (!paged) selected = index - 1
                                else scope.launch {
                                    if (motion) pager.animateScrollToPage(index - 1, animationSpec = AppMotion.TabScroll)
                                    else pager.scrollToPage(index - 1)
                                }
                            }, actions = {
                                FuyaoToolbarAction(AppSymbol.Sort, label("Reverse order", "反转顺序"), { reversed = !reversed })
                            })
                        }) { padding ->
                        FuyaoLazyPage(state = list, padding = padding, safe = safe) {
                            items(12) { i -> FuyaoInfoRow(entries[index].label, "${capability.form} (${if (reversed) 12 - i else i + 1}/12)") }
                        }
                    }
                } else Box(Modifier.fillMaxSize()) {
                    FuyaoPageHeading(entries[index].label)
                    FuyaoText(capability.form.name, Modifier.align(Alignment.Center))
                }
            }
            if (paged) {
                SideEffect { selected = pager.settledPage }
                FuyaoNavigationHost(entries, pager, frame, visible = visible,
                    glassBar = bar, useRail = rail, safeToRecord = { safe }) { index, capability ->
                    panel(index, capability)
                }
            } else FuyaoNavigationHost(entries, selected.toString(), { selected = it.toInt() }, frame,
                visible = visible, glassBar = bar, useRail = rail) { capability ->
                Box(if (safe) Modifier.FuyaoNavigationBackdrop() else Modifier) {
                    panel(selected, capability)
                }
            }
        }
    }
}
