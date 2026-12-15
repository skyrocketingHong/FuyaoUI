package ing.fuyaoskyrocket.ui.catalog

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import ing.fuyaoskyrocket.ui.*
import ing.fuyaoskyrocket.ui.component.*
import kotlinx.coroutines.launch

@Composable
internal fun DetailPage(
    example: Example,
    sample: DemoState,
    appearance: Appearance,
    change: (Appearance) -> Unit,
    back: () -> Unit,
) {
    var compare by rememberSaveable { mutableStateOf(false) }
    var other by rememberSaveable { mutableStateOf(FuyaoStyle.MIUIX) }
    val primaryScroll = rememberScrollState()
    val secondaryScroll = rememberScrollState()
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= 760.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)
        FuyaoScaffold(topBar = {
            FuyaoTopAppBar(if (chinese) example.title else example.id.removePrefix("Fuyao"), back = back,
                actions = if (wide) { { FuyaoIconToggle(compare, { compare = it }, label("Compare", "对照")) } } else null)
        }) { padding ->
            // Left/right cutouts belong to the row, not to each pane. Vertical
            // insets stay inside each independent, full-height scroll viewport.
            val vertical = PaddingValues(top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding())
            val direction = androidx.compose.ui.platform.LocalLayoutDirection.current
            Row(Modifier.fillMaxSize().padding(start = padding.calculateStartPadding(direction),
                end = padding.calculateEndPadding(direction))) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.TopCenter) {
                    DetailBody(example, sample, appearance.style, primaryScroll, vertical) { change(appearance.copy(style = it)) }
                }
                if (wide && compare) {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.TopCenter) {
                        FuyaoTheme(appearance.copy(style = other)) {
                            Box(Modifier.fillMaxSize().background(AppUiTheme.palette.background), contentAlignment = Alignment.TopCenter) {
                                DetailBody(example, sample, other, secondaryScroll, vertical) { other = it }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailBody(
    example: Example, state: DemoState, style: FuyaoStyle,
    scroll: androidx.compose.foundation.ScrollState, padding: PaddingValues, select: (FuyaoStyle) -> Unit,
) {
    FuyaoPage(modifier = Modifier.widthIn(max = AppLayout.readableContentMaxWidth), state = scroll, padding = padding) {
        FuyaoChoicePreference(label("Style", "风格"), style,
            FuyaoStyle.entries.map { AppPreferenceOption(it, it.label) }, { choice, _ -> select(choice) })
        Sample(example.id, state)
        FuyaoSettingsGroup(label("Implementation", "实现信息")) {
            FuyaoInfoRow(label("Source", "源码"), example.path)
            FuyaoInfoRow(label("Dependencies", "依赖"), example.coordinates)
            FuyaoInfoRow(label("Design target", "设计目标"), example.themes.getValue(style.name))
            FuyaoInfoRow(label("Manual check · pending", "待人工验收"), example.check)
        }
        Spacer(Modifier.height(AppUiTheme.spacing.bodyVerticalPadding))
    }
}

@Composable
internal fun Preview(title: String, state: DemoState, hasTabs: Boolean) {
    val pages = rememberPagerState { 3 }
    val scope = rememberCoroutineScope()
    val motion = LocalAppMotionEnabled.current
    val labels = listOf(label("Switch", "开关"), label("Checkbox", "复选框"), label("Radio", "单选"))
    FuyaoFixedPreview(preview = {
        Column(Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))) {
            if (!hasTabs) FuyaoPageHeading(title)
            androidx.compose.foundation.lazy.LazyRow(
                contentPadding = PaddingValues(horizontal = AppUiTheme.spacing.contentInset),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(labels.size) { page ->
                    FuyaoFilterChip(pages.settledPage == page, {
                        scope.launch { if (motion) pages.animateScrollToPage(page) else pages.scrollToPage(page) }
                    }, labels[page])
                }
            }
        }
    }) {
        FuyaoPager(pages, { state.status = it }) { page ->
            var checked by rememberSaveable { mutableStateOf(listOf(0)) }
            FuyaoScaffold(topBar = { FuyaoTopAppBar(labels[page]) }, insets = WindowInsets.safeDrawing.only(
                WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)) { padding ->
                FuyaoLazyPage(padding = padding) {
                    items(64, key = { it }) { index ->
                        val text = "${labels[page]} ${index + 1}"
                        val active = index in checked
                        val update: (Boolean) -> Unit = { checked = if (it) checked + index else checked - index }
                        when (page) {
                            0 -> FuyaoSwitchPreference(text, active, update)
                            1 -> FuyaoPreference(text, onClick = { update(!active) }, trailing = { FuyaoCheckbox(active, null) })
                            else -> FuyaoChoiceRow(text, null, active, { checked = listOf(index) })
                        }
                    }
                }
            }
        }
    }
}
