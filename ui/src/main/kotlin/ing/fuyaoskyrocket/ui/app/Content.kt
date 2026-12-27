package ing.fuyaoskyrocket.ui.app

import androidx.compose.animation.core.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.input.InputMode
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.toggleable
import kotlinx.coroutines.launch
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.twotone.ColorLens
import androidx.compose.material.icons.twotone.Info
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import ing.fuyaoskyrocket.ui.*
import ing.fuyaoskyrocket.ui.R
import ing.fuyaoskyrocket.ui.component.*

@Composable
internal fun ActionEntry(action: AppAction, toolbar: Boolean = false) {
    ActionHandler(action) { enabled, click ->
        if (toolbar) {
            if (action.image != null) FuyaoToolbarAction(action.image, action.label, click, enabled = enabled)
            else FuyaoToolbarAction(action.icon, action.label, click, enabled = enabled)
        } else {
            FuyaoButton(action.label, click, Modifier.padding(horizontal = AppUiTheme.spacing.contentInset, vertical = 8.dp),
                enabled = enabled, busyLabel = action.busy)
        }
    }
}

@Composable
internal fun ActionHandler(action: AppAction, content: @Composable (Boolean, () -> Unit) -> Unit) {
    var asking by rememberSaveable { mutableStateOf(false) }
    val enabled = action.enabled && action.busy == null
    val click = { if (enabled) { if (action.confirmation == null) action.run() else asking = true } }
    content(enabled, click)
    if (action.confirmation != null) {
        FuyaoConfirmDialog(asking && enabled, action.label, action.confirmation, action.label,
            stringResource(R.string.fuyao_cancel), onAccept = {
                asking = false
                if (enabled) action.run()
            }, onDismiss = { asking = false })
    }
}

@Composable
internal fun Sections(sections: List<AppSection>, open: (String) -> Unit) {
    sections.forEach { section ->
        if (section.rows.isEmpty()) return@forEach
        key(section.rows.first().id) {
            var expanded by rememberSaveable { mutableStateOf(!section.collapsible) }
            if (section.collapsible) {
                FuyaoSettingsGroup("") {
                    val status = stringResource(if (expanded) R.string.fuyao_expanded else R.string.fuyao_collapsed)
                    FuyaoPreference(section.title, Modifier.semantics { stateDescription = status },
                        leading = preferenceLeading(Icons.TwoTone.Info),
                        onClick = { expanded = !expanded }, trailing = { DisclosureArrow(expanded) })
                    DisclosureContent(expanded) { SectionRows(section, open) }
                }
            } else if (section.title.isEmpty() && section.rows.singleOrNull() is AppRow.Custom) {
                SectionRows(section, open)
            } else FuyaoSettingsGroup(section.title) { SectionRows(section, open) }
        }
    }
}

@Composable
private fun SectionRows(section: AppSection, open: (String) -> Unit) {
    section.rows.forEach { row ->
        key(row.id) { RenderRow(row, open) }
    }
}

@Composable
private fun RenderRow(row: AppRow, open: (String) -> Unit) {
    when (row) {
        is AppRow.Check -> FuyaoPreference(row.title, Modifier.toggleable(row.checked, role = Role.Checkbox,
            onValueChange = row.change), leading = preferenceLeading(row.materialIcon), trailing = {
            Box(Modifier.clearAndSetSemantics {}) { FuyaoCheckbox(row.checked, null) }
        })
        is AppRow.Radio -> skin.RadioRow(row.title, null, row.selected, row.choose, Modifier, preferenceLeading(row.materialIcon))
        is AppRow.Toggle -> FuyaoSwitchPreference(row.title, row.checked, row.change,
            summary = row.summary, enabled = row.enabled, materialIcon = row.materialIcon)
        is AppRow.Choice -> FuyaoChoicePreference(row.title, row.selected, row.options,
            { v, _ -> row.change(v) }, materialIcon = row.materialIcon)
        is AppRow.Field -> {
            TextPreference(row.title, row.value, row.change, row.materialIcon)
            row.error?.let { reason ->
                FuyaoText(reason, Modifier.padding(horizontal = AppUiTheme.spacing.contentInset)
                    .semantics { error(reason) }, color = AppUiTheme.errorText)
            }
        }
        is AppRow.Slider -> SliderPreference(row.title, row.fraction.coerceIn(0f, 1f), row.change, row.materialIcon)
        is AppRow.Link -> FuyaoNavigationPreference(row.title, { open(row.target) }, row.summary, row.materialIcon)
        is AppRow.Info -> if (row.technical) skin.TechnicalRow(row.title, row.value, row.materialIcon)
            else FuyaoPreference(row.title, summary = row.value, summaryMaxLines = Int.MAX_VALUE, leading = preferenceLeading(row.materialIcon))
        is AppRow.Button -> ActionEntry(row.action)
        is AppRow.Custom -> row.content()
    }
}

@Composable
internal fun FormBody(
    form: PageBody.Form, padding: PaddingValues, wide: Boolean, compare: Boolean,
    open: (String) -> Unit, appearance: Appearance, catalog: ThemeCatalog,
) {
    var left by rememberSaveable { mutableStateOf(appearance.style) }
    var right by rememberSaveable {
        mutableStateOf(catalog.styles.lastOrNull { it != appearance.style } ?: appearance.style)
    }
    val primary = rememberScrollState()
    val secondary = rememberScrollState()
    val direction = androidx.compose.ui.platform.LocalLayoutDirection.current
    val vertical = PaddingValues(top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding())
    val panel: @Composable (FuyaoStyle, androidx.compose.foundation.ScrollState, (FuyaoStyle) -> Unit) -> Unit =
        { requested, scroll, choose ->
            val style = if (form.compareStyles && requested in catalog.styles) requested else appearance.style
            Centered {
                FuyaoPage(state = scroll, padding = vertical, safe = form.safeToRecord) {
                    if (form.compareStyles) {
                        StyleChoice(style, catalog, choose)
                        // The heading and metadata belong to the host. Only this viewport
                        // changes style, keeping the same outer alignment as its siblings.
                        if (form.details != null) {
                            FuyaoSectionHeading(stringResource(R.string.fuyao_preview_local),
                                Modifier.padding(horizontal = AppUiTheme.spacing.paneOuterInset))
                        }
                        FuyaoTheme(appearance.copy(style = style)) {
                            val colors = AppUiTheme.palette
                            val tint = if (style == appearance.style && style.capabilities.cards && form.details != null)
                                androidx.compose.ui.graphics.lerp(colors.background, colors.accent, .075f)
                            else colors.background
                            Column(Modifier.fillMaxWidth().background(tint)
                                .heightIn(min = 96.dp).padding(vertical = if (form.details != null) 8.dp else 0.dp),
                                verticalArrangement = Arrangement.Center) {
                                Sections(form.sections, open)
                            }
                        }
                    } else Sections(form.sections, open)
                    form.details?.invoke(style)?.takeIf { it.isNotEmpty() }?.let { rows ->
                        FuyaoSettingsGroup(stringResource(R.string.fuyao_implementation)) {
                            rows.forEach { row -> key(row.id) { RenderRow(row, open) } }
                        }
                    }
                    Spacer(Modifier.height(AppUiTheme.spacing.bodyVerticalPadding))
                }
            }
        }
    val target = if (wide && compare && form.compareStyles) 1f else 0f
    val fraction = remember(wide) { Animatable(target) }
    val motion = LocalAppMotionEnabled.current
    val duration = if (LocalInputModeManager.current.inputMode == InputMode.Keyboard) 110 else 220
    LaunchedEffect(target, fraction, motion) {
        if (motion) fraction.animateTo(target, tween(duration, easing = EaseInOut)) else fraction.snapTo(target)
    }
    BoxWithConstraints(Modifier.fillMaxSize().padding(start = padding.calculateStartPadding(direction),
        end = padding.calculateEndPadding(direction))) {
        val gap = AppUiTheme.spacing.paneGap
        val half = (maxWidth - gap) / 2
        val reveal = fraction.value
        Box(Modifier.width(maxWidth - (half + gap) * reveal)) { panel(left, primary) { left = it } }
        if (reveal > 0f) {
            Box(Modifier.align(Alignment.TopEnd).width(half).activeWhile(target == 1f)
                .graphicsLayer {
                    translationX = size.width * (1f - reveal) * if (direction == androidx.compose.ui.unit.LayoutDirection.Rtl) -1 else 1
                    alpha = (reveal * 2f - 1f).coerceIn(0f, 1f)
                }) { panel(right, secondary) { right = it } }
        }
    }
}

@Composable
internal fun Centered(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Box(Modifier.widthIn(max = AppLayout.readableContentMaxWidth).fillMaxWidth()) { content() }
    }
}

@Composable
internal fun StyleChoice(style: FuyaoStyle, catalog: ThemeCatalog, choose: (FuyaoStyle) -> Unit) {
    FuyaoSettingsGroup("") {
        FuyaoChoicePreference(stringResource(R.string.fuyao_preview_style), style,
            catalog.styleChoices(), { next, _ -> choose(next) },
            materialIcon = Icons.TwoTone.ColorLens)
    }
}

@Composable
internal fun TabPanels(body: PageBody.Tabs, padding: PaddingValues, open: (String) -> Unit, swipeEnabled: Boolean) {
    val pages = rememberPagerState { body.panels.size }
    val scope = rememberCoroutineScope()
    val motion = LocalAppMotionEnabled.current
    val direction = androidx.compose.ui.platform.LocalLayoutDirection.current
    val inset = AppUiTheme.spacing.contentInset
    Column(Modifier.fillMaxSize().padding(start = padding.calculateStartPadding(direction),
        end = padding.calculateEndPadding(direction), top = padding.calculateTopPadding())) {
        val animation = LocalTabAnimation.current
        FuyaoTabs(body.panels.map { it.title }, pages.currentPage, { index ->
            scope.launch {
                if (motion) pages.animateScrollToPage(index, animationSpec = animation.spec)
                else pages.scrollToPage(index)
            }
        }, Modifier.padding(horizontal = inset, vertical = 8.dp))
        // Nested horizontal pagers would consume a swipe intended for the next primary destination.
        FollowTabDrag(pages)
        HorizontalPager(state = pages, userScrollEnabled = swipeEnabled) { page ->
            val panel = body.panels[page]
            val fade = motion && AppUiTheme.capabilities.motion && animation == TabAnimation.Fade
            FuyaoLazyPage(Modifier.pageFrame(pages, page, fade, record = false),
                padding = PaddingValues(bottom = padding.calculateBottomPadding()), safe = panel.safeToRecord) {
                items(panel.rows, key = { it.id }) { row -> RenderRow(row, open) }
            }
        }
    }
}
