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
import androidx.compose.material.icons.twotone.*
import androidx.compose.runtime.*
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringArrayResource
import ing.fuyaoskyrocket.ui.R as UiR
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ing.fuyaoskyrocket.ui.*
import ing.fuyaoskyrocket.ui.component.*
import androidx.navigation.compose.rememberNavController
import ing.fuyaoskyrocket.ui.app.FuyaoNavHost
import ing.fuyaoskyrocket.ui.app.fuyaoPage
import kotlinx.coroutines.launch
import androidx.compose.foundation.text.input.TextFieldState
import ing.fuyaoskyrocket.ui.app.*
import kotlinx.coroutines.delay

/** Local state belongs to this example and pane, never to the activity or a preference store. */
@Composable
internal fun Sample(id: String) {
    var checked by rememberSaveable { mutableStateOf(true) }
    var draft by rememberSaveable { mutableStateOf("") }
    var progress by rememberSaveable { mutableFloatStateOf(.5f) }
    var index by rememberSaveable { mutableIntStateOf(0) }
    var open by remember { mutableStateOf(false) }
    val close = { open = false }
    val toggle = { checked = !checked }
    val show = { open = true }
    val save = label("Save", "保存")
    val cancel = label("Cancel", "取消")
    val title = label("Weekend walk", "周末徒步")
    val notification = label("Notifications", "通知")
    val times = listOf(label("At the event", "活动开始时"), label("10 minutes before", "提前 10 分钟"),
        label("30 minutes before", "提前 30 分钟"))
    val status = label("Selected", "已选")
    val inset = AppUiTheme.spacing.contentInset
    val flush = id in setOf("Preferences", "Rows", "Languages", "Scrolling", "Appearance", "Reminder",
        "Launch", "Toolbar", "Navigation", "Glass", "Back", "About", "Adaptive", "Choices", "Switches", "Sliders")
    Column(Modifier.fillMaxWidth().padding(horizontal = if (flush) 0.dp else inset, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        when (id) {
            "Typography" -> {
                FuyaoPageHeading(title)
                FuyaoSectionHeading(notification)
                FuyaoText(times[1])
            }
            "Symbols" -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                FuyaoIcon(Icons.Default.Notifications, notification)
                FuyaoStatusLabel(label("Active", "已启用"), true)
                FuyaoBadge(12)
            }
            "Surfaces" -> {
                FuyaoSurface(Modifier.fillMaxWidth()) { FuyaoText(title, Modifier.padding(16.dp)) }
                FuyaoDivider()
                FuyaoCard(Modifier.fillMaxWidth()) { FuyaoText(notification, Modifier.padding(16.dp)) }
            }
            "Buttons" -> {
                var busy by rememberSaveable { mutableStateOf(false) }
                val record: (Int) -> Unit = { index = it }
                val labels = listOf(save, label("Save a copy", "另存副本"), label("Reset", "重置"), cancel)
                FuyaoButton(labels[0], { record(0) }, enabled = checked, busyLabel = if (busy) label("Saving", "保存中") else null)
                FuyaoTonalButton(labels[1], { record(1) }, enabled = checked)
                FuyaoOutlinedButton(labels[2], { record(2) }, enabled = checked)
                FuyaoTextButton(labels[3], { record(3) }, enabled = checked)
                FuyaoText("$status  ${labels[index]}")
                FuyaoSwitchPreference(label("Enabled", "启用"), checked, { checked = it })
                FuyaoSwitchPreference(label("Busy", "加载中"), busy, { busy = it })
            }
            "IconButtons" -> FlowRow {
                FuyaoIconButton(toggle) { AppSymbolIcon(AppSymbol.Add, label("Add", "添加")) }
                FuyaoTonalIconButton(toggle) { AppSymbolIcon(AppSymbol.Check, save) }
                FuyaoOutlinedIconButton(toggle) { AppSymbolIcon(AppSymbol.Info, label("Info", "信息")) }
                FuyaoIconToggle(checked, { checked = it }, label("Pin", "置顶"))
            }
            "Fields" -> {
                FuyaoTextField(draft, { draft = it }, title)
                FuyaoFormField(draft, { draft = it }, Modifier.fillMaxWidth(), label = label("Event", "活动名称"),
                    maxLines = 3, supportingText = label("Up to 32 characters", "最多 32 个字符"), isError = draft.length > 32)
                FuyaoSettingsGroup("") { FuyaoTextPreference(label("Name", "名称"), draft) { draft = it } }
            }
            "Password" -> {
                // Do not save, mirror, log or register the text as a backdrop.
                val password = remember { TextFieldState() }
                FuyaoPasswordField(password, label("Sample password", "示例密码"))
                FuyaoTextButton(label("Clear", "清除"), { password.edit { replace(0, length, "") } })
            }
            "Search" -> {
                val hint = label("Search events", "搜索活动")
                FuyaoSearchTopBar(draft, { draft = it }, hint) { draft = "" }
                FuyaoSearchClear(draft) { draft = it }
            }
            "Switches" -> FuyaoSettingsGroup("") {
                FuyaoPreference(notification, trailing = { FuyaoSwitch(checked, { checked = it }) })
                FuyaoSwitchPreference(label("Sound", "提示音"), checked, { checked = it }, materialIcon = Icons.Default.Notifications)
            }
            "Choices" -> {
                FuyaoSettingsGroup(label("Remind me", "提醒时间")) {
                    times.forEachIndexed { i, text ->
                        FuyaoChoiceRow(text, null, index == i, { index = i })
                    }
                    FuyaoChoicePreference(notification, times, index, { index = it })
                }
                Row(Modifier.padding(horizontal = inset), verticalAlignment = Alignment.CenterVertically) {
                    FuyaoCheckbox(checked, { checked = it })
                    FuyaoText(label("Vibrate", "振动"))
                    FuyaoRadioButton(index == 0, { index = 0 })
                    FuyaoText(times[0], Modifier.weight(1f))
                }
            }
            "Sliders" -> {
                val volume = label("Volume", "音量")
                FuyaoSlider(progress, { progress = it }, volume, Modifier.fillMaxWidth().padding(horizontal = inset))
                FuyaoSettingsGroup("") { FuyaoSliderPreference(volume, progress) { progress = it } }
            }
            "Chips" -> FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FuyaoFilterChip(checked, toggle, label("Upcoming", "即将开始"))
                FuyaoAssistChip({ checked = false }, label("Clear filter", "清除筛选"))
            }
            "Menu" -> Box {
                FuyaoDropdownButton(times[index], show)
                FuyaoDropdownMenu(open, close, times.mapIndexed { i, text ->
                    AppDropdownItem(text, i == index) { index = i; close() }
                })
            }
            "Rows" -> {
                var rows by rememberSaveable { mutableStateOf(arrayListOf(0, 1, 2)) }
                FuyaoListRow(title, times[rows.first()], toggle, materialIcon = Icons.Default.Notifications)
                FuyaoPreference(label("Details", "详情"), trailing = { FuyaoRowAffordance(checked) }, onClick = toggle)
                var deleted by rememberSaveable { mutableStateOf<Int?>(null) }
                val visible = rows.filterNot { it == deleted }
                val exits = rememberDeleteEffects(visible)
                Column(Modifier.deleteViewport(exits)) {
                    if (deleted != null) FuyaoTextButton(label("Undo", "撤销"), { deleted = null })
                    visible.forEach { item ->
                        key(item) {
                            FuyaoPreference(times[item], Modifier.deleteRow(exits, item), trailing = {
                                FuyaoIconButton({
                                    exits.capture(item)
                                    deleted = item
                                }, enabled = deleted == null) {
                                    AppSymbolIcon(AppSymbol.Delete, label("Delete", "删除"))
                                }
                            })
                        }
                    }
                }
                FuyaoReorderGroup {
                    rows.forEachIndexed { i, item ->
                        key(item) {
                            FuyaoReorderRow(times[item], times[item], label("Move up", "上移"), label("Move down", "下移"),
                                i > 0, i < rows.lastIndex) { delta ->
                                rows = ArrayList(rows).apply { add(i + delta, removeAt(i)) }
                            }
                        }
                    }
                }
            }
            "Preferences" -> FuyaoSettingsGroup(notification) {
                FuyaoPreference(title, summary = times[index])
                FuyaoNavigationPreference(label("Remind me", "提醒时间"), show)
                Row(Modifier.fillMaxWidth().FuyaoSettingsSurface().padding(12.dp)) {
                    FuyaoTonalButton(label("Reset", "重置"), { index = 0 })
                }
                FuyaoDialog(open, close, title = notification) {
                    times.forEachIndexed { i, text -> FuyaoChoiceRow(text, null, index == i, { index = i; close() }) }
                }
            }
            "Languages" -> {
                var choice by rememberSaveable { mutableStateOf<String?>(null) }
                val languages = listOf("zh-CN", "en", "ja", "pt-BR")
                FuyaoSettingsGroup("") { FuyaoAppLanguagePreference(languages, choice, showRegionFlags = true) { choice = it } }
                FlowRow(Modifier.padding(horizontal = inset), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    languages.forEach { FuyaoLocaleBadge(it, true, false) }
                }
            }
            "Values" -> {
                val values = listOf(ValueItem("sRGB", "64, 128, 192"), ValueItem("Hex", "#4080C0"),
                    ValueItem("CSS", "rgb(64 128 192 / 100%)", true))
                FuyaoColorSample(androidx.compose.ui.graphics.Color(0xff4080c0), "sRGB", "#4080C0", Modifier)
                FuyaoInfoRow("Hex", "#4080C0")
                FuyaoValueTable(values, Modifier)
                FuyaoButton(label("View values", "查看参数"), show)
                FuyaoValueSheet(open, close, "sRGB", values)
            }
            "Dialogs" -> {
                FuyaoButton(label("Edit", "编辑"), { index = 0; show() })
                FuyaoOutlinedButton(label("Delete", "删除"), { index = 1; show() })
                FuyaoDialog(open && index == 0, close, title = title) {
                    FuyaoTextField(draft, { draft = it }, label("Name", "名称"))
                    FuyaoButton(save, close)
                }
                FuyaoConfirmDialog(open && index == 1, title, label("Delete this example?", "删除此示例内容？"),
                    label("Delete", "删除"), cancel, { draft = ""; close() }, close)
            }
            "Sheets" -> {
                FuyaoButton(label("Short sheet", "短面板"), { index = 0; show() })
                FuyaoTonalButton(label("Long sheet", "滚动面板"), { index = 1; show() })
                FuyaoBottomSheet(open && index == 0, close, title = title) { FuyaoTextButton(cancel, close) }
                FuyaoScrollableSheet(open && index == 1, close, title = title) { padding ->
                    FuyaoLazyPage(padding = padding) {
                        items(24) { i -> FuyaoPreference("$title ${i + 1}", onClick = close) }
                        item { FuyaoTextButton(cancel, close) }
                    }
                }
            }
            "Feedback" -> {
                val snackbar = rememberAppSnackbarHostState()
                val scope = rememberCoroutineScope()
                val haptics = FuyaoHaptics()
                FuyaoTooltip(notification) {
                    FuyaoIconButton({ haptics(); scope.launch { snackbar.showSnackbar(title) } }) {
                        FuyaoIcon(Icons.Default.Notifications, notification)
                    }
                }
                FuyaoSnackbar(snackbar)
            }
            "Progress" -> {
                FuyaoCircularProgress()
                FuyaoLinearProgress()
                FuyaoLoading(label("Loading events", "正在加载活动"))
            }
            "States" -> {
                if (checked) FuyaoEmptyState(label("No events", "暂无活动"), label("Load", "加载"), toggle)
                else FuyaoErrorState(label("Could not load events", "活动加载失败"), label("Retry", "重试"), toggle)
            }
            "Launch" -> {
                val context = LocalContext.current
                var duration by rememberSaveable { mutableIntStateOf(LaunchDuration.read(context.getSharedPreferences("app_theme", 0))) }
                FuyaoSettingsGroup("") { FuyaoLaunchChoice(duration) { duration = it } }
            }
            "Appearance" -> {
                val host = LocalAppearance.current
                var preview by remember(host) { mutableStateOf(host) }
                FuyaoTheme(preview) {
                    FuyaoThemeReveal { FuyaoAppearancePage(preview, remember { ThemeCatalog() }, { preview = it }) }
                }
            }
            "Toolbar" -> {
                if (checked) FuyaoTopAppBar(title, actions = {
                    FuyaoToolbarAction(AppSymbol.SelectAll, label("Select", "选择"), toggle)
                }) else FuyaoSelectionBar(status, toggle) { FuyaoTextButton(save, toggle) }
                FuyaoFloatingAction(label("Add", "添加"), toggle)
            }
            "Scrolling" -> ScrollSample(false)
            "Adaptive" -> ScrollSample(true)
            "Back" -> BackSample()
            "Navigation" -> NavigationSample(false)
            "Glass" -> NavigationSample(true)
            "Reminder" -> ReminderSample()
            "About" -> {
                val context = LocalContext.current
                val version = remember(context) { context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty() }
                FuyaoAboutPage(context.applicationInfo.loadLabel(context.packageManager).toString(), version, "Apache 2.0", show)
                FuyaoScrollableSheet(open, close, title = "Apache License") { padding ->
                    FuyaoPage(padding = padding) { FuyaoLicensePage("Gradle", "https://gradle.org", license()) }
                }
            }
            else -> error("Unregistered showcase: $id")
        }
    }
}

@Composable
private fun ScrollSample(pinned: Boolean) {
    val scroll = rememberLazyListState()
    val title = label("Collection", "收藏")
    var refreshing by remember { mutableStateOf(false) }
    var revision by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(refreshing) {
        if (refreshing) { delay(650); revision++; refreshing = false }
    }
    val body: @Composable () -> Unit = {
        FuyaoScaffold(topBar = { FuyaoTopAppBar(title, titleModifier = Modifier, fixed = pinned) }, insets = WindowInsets(0)) { padding ->
            Box(Modifier.fillMaxSize()) {
                FuyaoRefresh(refreshing, { refreshing = true }) {
                    FuyaoLazyPage(state = scroll, padding = padding) {
                        items(50) { i -> FuyaoListRow("$title ${i + 1 + revision}", null, { refreshing = true }) }
                    }
                }
                FuyaoScrollBar(scroll, Modifier.align(Alignment.CenterEnd))
            }
        }
    }
    BoxWithConstraints(Modifier.height(360.dp).fillMaxWidth().consumeWindowInsets(WindowInsets.safeDrawing)) {
        if (pinned) {
            val preview: @Composable () -> Unit = {
                FuyaoColorSample(AppUiTheme.palette.accent, title, label("Pinned", "固定预览"), Modifier.padding(12.dp))
            }
            val wide = maxWidth >= 750.dp * androidx.compose.ui.platform.LocalDensity.current.fontScale.coerceAtLeast(1f)
            FuyaoAdaptiveLayout(true, preview, { if (wide) body() else FuyaoFixedPreview(preview, body) })
        } else body()
    }
}

@Composable
private fun BackSample() {
    val controller = rememberNavController()
    val titles = listOf(label("Details", "详情"), label("Options", "选项"))
    FuyaoNavHost(controller, "list", Modifier.height(320.dp).consumeWindowInsets(WindowInsets.safeDrawing)) {
        fuyaoPage("list") {
            FuyaoSettingsPage(label("Settings", "设置")) {
                FuyaoSettingsGroup("") {
                    titles.forEachIndexed { index, title ->
                        FuyaoNavigationPreference(title, { controller.navigate("sample/$index") })
                    }
                }
            }
        }
        fuyaoPage("sample/{index}") { entry ->
            val index = entry.arguments?.getString("index")?.toIntOrNull() ?: 0
            var selecting by rememberSaveable { mutableStateOf(false) }
            FuyaoBackHandler(selecting) { selecting = false }
            FuyaoSettingsPage(titles[index], { if (selecting) selecting = false else controller.popBackStack() }) {
                FuyaoSettingsGroup("") {
                    if (index == 0) FuyaoNavigationPreference(titles[1], { controller.navigate("sample/1") })
                    FuyaoSwitchPreference(label("Selection mode", "多选模式"), selecting, { selecting = it })
                }
            }
        }
    }
}

@Composable
private fun license(): String {
    val context = LocalContext.current
    return remember(context) { context.assets.open("fuyaoui/Apache-2.0.txt").bufferedReader().use { it.readText() } }
}

@Composable
private fun NavigationSample(glass: Boolean) {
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
    val selectTab = rememberTabSelection(pager)
    FuyaoSwitchPreference(label("Use pager", "左右翻页"), paged, {
        if (it) pager.requestScrollToPage(selected)
        paged = it
    })
    FuyaoSwitchPreference(label("SDR source", "登记 SDR 背景"), safe, { safe = it })
    FuyaoSwitchPreference(label("Show navigation", "显示导航"), visible, { visible = it })
    val appearance = LocalAppearance.current
    var background by rememberSaveable { mutableIntStateOf(0) }
    var refined by rememberSaveable { mutableStateOf(true) }
    var blur by rememberSaveable { mutableStateOf(appearance.blur) }
    var toolbar by rememberSaveable { mutableStateOf(true) }
    var finish by rememberSaveable { mutableStateOf(GlassFinish.Theme) }
    val finishes = AppUiTheme.glassFinishes
    if (glass) {
        FuyaoSettingsGroup("") {
            FuyaoChoicePreference(label("Background", "背景"), listOf(label("Text", "文字列表"),
                label("Grid", "网格"), label("Colors", "色块"), label("Gradient", "渐变色")), background, { background = it })
            FuyaoSwitchPreference(label("Progressive blur", "渐进式模糊"), blur, { blur = it })
            FuyaoSwitchPreference(label("Toolbar lenses", "顶部玻璃按钮"), toolbar, { toolbar = it })
            if (toolbar && finishes.isNotEmpty() && android.os.Build.VERSION.SDK_INT >= 33) {
                val names = stringArrayResource(UiR.array.fuyao_glass_finishes)
                FuyaoChoicePreference(label("Lens material", "镜片材质"), finish,
                    finishes.map { AppPreferenceOption(it, names[it.ordinal]) }, { next, _ -> finish = next })
            }
            FuyaoSwitchPreference(label("Soft light dock", "柔光底栏"), refined, { refined = it })
        }
    }
    var rail by rememberSaveable { mutableStateOf(false) }
    if (!glass) FuyaoSwitchPreference(label("Use sidebar", "使用侧栏"), rail, { rail = it })
    val preview = appearance.copy(glass = glass, transparentBar = false, blur = blur, toolbarGlass = toolbar)
    CompositionLocalProvider(
        LocalGlassStyle provides if (refined) GlassStyle.Refined else GlassStyle.Default,
        LocalGlassFinish provides if (finish in finishes) finish else GlassFinish.Theme,
        LocalAppearance provides preview,
    ) {
        ing.fuyaoskyrocket.ui.glass.FuyaoGlassNavigation { bar ->
            val frame = Modifier.height(340.dp).consumeWindowInsets(WindowInsets.safeDrawing)
            @Composable fun panel(index: Int, capability: NavigationCapabilities) {
                if (glass) {
                    val list = rememberLazyListState()
                    var reversed by rememberSaveable { mutableStateOf(false) }
                    FuyaoScaffold(safeToRecord = safe, insets = WindowInsets(0),
                        topBar = {
                            FuyaoTopAppBar(entries[index].label, back = {
                                if (index == 0) scope.launch { list.scrollToItem(0) }
                                else if (!paged) selected = index - 1
                                else selectTab(index - 1)
                            }, actions = {
                                FuyaoToolbarAction(AppSymbol.Sort, label("Reverse order", "反转顺序"), { reversed = !reversed })
                            })
                        }) { padding ->
                        val material = when {
                            !visible -> label("Hidden", "已隐藏")
                            capability.form == NavigationForm.Tabs -> label("Top tabs", "顶部标签")
                            capability.form == NavigationForm.Rail -> label("Sidebar", "侧栏")
                            capability.form == NavigationForm.Glass -> label("Liquid glass", "液态玻璃")
                            !safe -> label("Standard, no background", "普通导航，未登记背景")
                            bar == null -> label("Standard, device limit", "普通导航，设备不支持折射")
                            else -> label("Standard, style or width", "普通导航，风格或宽度受限")
                        }
                        FuyaoLazyPage(state = list, padding = padding, safe = safe) {
                            item("overlays") {
                                var choice by rememberSaveable { mutableIntStateOf(0) }
                                var overlay by remember { mutableIntStateOf(0) }
                                val close = { overlay = 0 }
                                val title = label("Overlay", "浮层")
                                FuyaoSettingsGroup("") {
                                    FuyaoChoicePreference(title, listOf(label("Confirmation", "确认框"),
                                        label("Sheet", "半屏面板")), choice, { choice = it })
                                    FuyaoNavigationPreference(label("Open overlay", "打开浮层"), { overlay = choice + 1 })
                                }
                                FuyaoConfirmDialog(overlay == 1, title, material, label("Done", "完成"),
                                    label("Cancel", "取消"), close, close)
                                FuyaoBottomSheet(overlay == 2, close, title = title) {
                                    FuyaoInfoRow(label("Navigation", "导航"), material)
                                    FuyaoButton(label("Done", "完成"), close)
                                }
                            }
                            items(16) { i ->
                                val order = if (reversed) 16 - i else i + 1
                                Box(Modifier.fillMaxWidth().heightIn(min = 72.dp).testPattern(background, order),
                                    contentAlignment = Alignment.Center) {
                                    FuyaoText("$material ($order/16)")
                                }
                            }
                        }
                    }
                } else Box(Modifier.fillMaxSize()) {
                    Column {
                        FuyaoTabs(entries.map { it.label }, index, { next ->
                            if (paged) selectTab(next) else selected = next
                        })
                        FuyaoPageHeading(entries[index].label)
                    }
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

/** A local example of an event reminder. None of these controls write preferences. */
@Composable
private fun ReminderSample() {
    var sound by rememberSaveable { mutableStateOf(true) }
    var vibration by rememberSaveable { mutableStateOf(true) }
    var volume by rememberSaveable { mutableFloatStateOf(.6f) }
    var selected by rememberSaveable { mutableIntStateOf(1) }
    var details by rememberSaveable { mutableStateOf(true) }
    var location by rememberSaveable { mutableStateOf(false) }
    val times = listOf(label("At the event", "活动开始时"), label("10 minutes before", "提前 10 分钟"),
        label("30 minutes before", "提前 30 分钟"))
    val summary = listOfNotNull(
        times[selected], if (location) label("Lakeside trail", "湖畔步道") else null,
        if (sound) label("Volume", "音量") + " ${(volume * 100).toInt()}%" else null,
        if (vibration) label("Vibrate", "振动") else null,
    ).joinToString(label(", ", "，"))
    val form = PageBody.Form(sections = listOf(
        AppSection(label("Sample reminder", "提醒示例"), listOf(
            AppRow.Info("notification", if (details) label("Weekend walk", "周末徒步") else label("Upcoming event", "活动提醒"),
                summary, materialIcon = Icons.TwoTone.NotificationsActive),
        )),
        AppSection(label("Sound and vibration", "声音与振动"), buildList {
            add(AppRow.Toggle("sound", label("Sound", "提示音"), sound, materialIcon = Icons.TwoTone.MusicNote) { sound = it })
            if (sound) add(AppRow.Slider("volume", label("Volume", "音量"), volume, Icons.TwoTone.VolumeUp) { volume = it })
            add(AppRow.Toggle("vibrate", label("Vibrate", "振动"), vibration, materialIcon = Icons.TwoTone.Vibration) { vibration = it })
        }),
        AppSection(label("Show in notification", "通知内容"), listOf(
            AppRow.Check("details", label("Event name", "活动名称"), details, Icons.TwoTone.Event) { details = it },
            AppRow.Check("location", label("Location", "地点"), location, Icons.TwoTone.Place) { location = it },
        )),
        AppSection(label("Remind me", "提醒时间"), times.mapIndexed { index, title ->
            AppRow.Radio("time-$index", title, index == selected) { selected = index }
        }),
    ))
    Box(Modifier.fillMaxWidth().height(420.dp).consumeWindowInsets(WindowInsets.safeDrawing)) {
        FuyaoScreen(AppPage("reminder", label("Reminders", "活动提醒"), form), onOpen = {})
    }
}

/** Synthetic colors only. Draw behind the label so the dock and the top
 * lens receive the same approved scene without recording one another. */
private fun Modifier.testPattern(mode: Int, row: Int): Modifier = drawBehind {
    val colors = listOf(Color(0xff3b82f6), Color(0xff14b8a6), Color(0xfff59e0b), Color(0xffe55075))
    when (mode) {
        1 -> {
            val step = 12.dp.toPx()
            var x = 0f
            while (x < size.width) {
                drawLine(Color.Gray, Offset(x, 0f), Offset(x, size.height), alpha = .35f)
                x += step
            }
            var y = 0f
            while (y < size.height) {
                drawLine(Color.Gray, Offset(0f, y), Offset(size.width, y), alpha = .35f)
                y += step
            }
        }
        2 -> drawRect(colors[row % colors.size], alpha = .42f)
        3 -> drawRect(Brush.horizontalGradient(colors), alpha = .45f)
    }
}
