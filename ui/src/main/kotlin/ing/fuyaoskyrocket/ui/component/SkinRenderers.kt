package ing.fuyaoskyrocket.ui.component

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.twotone.FontDownload
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Person
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.*
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ing.fuyaoskyrocket.ui.*
import ing.fuyaoskyrocket.ui.R
import ing.fuyaoskyrocket.ui.app.*
import ing.fuyaoskyrocket.ui.legacy.*

internal interface ActionRenderer {
    @Composable
    fun RenderIconButton(
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
        content: @Composable () -> Unit,
    )

    @Composable
    fun RenderTextButton(
        text: String,
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
    )

    @Composable
    fun RenderTonalButton(
        text: String,
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
    )

    @Composable
    fun RenderThemeActionButton(
        text: String,
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
        outlined: Boolean,
        labelModifier: Modifier,
    )

    @Composable
    fun RenderTonalIconButton(
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
        content: @Composable () -> Unit,
    )

    @Composable
    fun RenderOutlinedIconButton(
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
        content: @Composable () -> Unit,
    )

    @Composable
    fun RenderFilterChip(
        selected: Boolean,
        onClick: () -> Unit,
        label: String,
        modifier: Modifier,
        leadingIcon: ImageVector?,
        widthSample: String?,
    )

    @Composable
    fun RenderAssistChip(
        onClick: () -> Unit,
        label: String,
        modifier: Modifier,
        leadingIcon: ImageVector?,
    )
}

internal interface FoundationRenderer {
    @Composable
    fun rowShape(token: AppShapeToken): Shape = token.roundedShape()

    @Composable
    fun errorInk(): Color = AppUiTheme.palette.error

    @Composable
    fun SwatchMark(symbol: AppSymbol, ink: Color) {
        AppSymbolIcon(symbol, null, tint = ink)
    }

    @Composable
    fun vector(symbol: AppSymbol): ImageVector = ing.fuyaoskyrocket.ui.component.defaultVector(symbol)

    @Composable
    fun Modifier.settingsSurface(): Modifier = this

    @Composable
    fun RenderIcon(
        imageVector: ImageVector,
        contentDescription: String?,
        modifier: Modifier,
        tint: Color,
    )

    @Composable
    fun RenderAppSymbolIcon(
        symbol: AppSymbol,
        contentDescription: String?,
        modifier: Modifier,
        tint: Color,
    )

    @Composable
    fun RenderText(
        text: String,
        modifier: Modifier,
        style: TextStyle,
        color: Color,
        maxLines: Int,
        overflow: TextOverflow,
        textAlign: TextAlign?,
        fontWeight: FontWeight?,
        softWrap: Boolean,
    ) {
        ing.fuyaoskyrocket.ui.legacy.LegacyText(
            text, modifier, style, color, maxLines, overflow, textAlign, fontWeight, softWrap,
        )
    }

    @Composable
    fun RenderText(
        text: AnnotatedString,
        modifier: Modifier,
        style: TextStyle,
        color: Color,
        maxLines: Int,
        overflow: TextOverflow,
        textAlign: TextAlign?,
        fontWeight: FontWeight?,
        softWrap: Boolean,
    ) {
        ing.fuyaoskyrocket.ui.legacy.LegacyText(
            text, modifier, style, color, maxLines, overflow, textAlign, fontWeight, softWrap,
        )
    }

    @Composable
    fun RenderDivider(modifier: Modifier)

    @Composable
    fun RenderCard(
        modifier: Modifier,
        containerColor: Color,
        content: @Composable ColumnScope.() -> Unit,
    )

    @Composable
    fun RenderSurface(
        modifier: Modifier,
        shape: Shape?,
        color: Color,
        contentColor: Color,
        content: @Composable () -> Unit,
    )

    @Composable
    fun RenderAppPanel(
        modifier: Modifier,
        cornerRadius: Dp,
        color: Color,
        contentColor: Color,
        content: @Composable () -> Unit,
    )

    @Composable
    fun RenderAppSectionSurface(
        role: AppSectionRole,
        modifier: Modifier,
        content: @Composable () -> Unit,
    )

    @Composable
    fun defaultInk(): Color {
        return AppUiTheme.palette.foreground
    }
}

internal interface InputRenderer {
    @Composable
    fun RenderSwitch(
        checked: Boolean,
        onCheckedChange: ((Boolean) -> Unit)?,
        modifier: Modifier,
        enabled: Boolean,
    )

    @Composable
    fun RenderCheckbox(
        checked: Boolean,
        onCheckedChange: ((Boolean) -> Unit)?,
        modifier: Modifier,
        enabled: Boolean,
    )

    @Composable
    fun RenderRadioButton(
        selected: Boolean,
        onClick: (() -> Unit)?,
        modifier: Modifier,
        enabled: Boolean,
    )

    @Composable
    fun RenderSearchField(
        query: String,
        onQueryChange: (String) -> Unit,
        placeholder: String,
        resultsEmpty: Boolean,
        modifier: Modifier,
    )

    @Composable
    fun RenderRefresh(
        isRefreshing: Boolean,
        onRefresh: () -> Unit,
        modifier: Modifier,
        content: @Composable () -> Unit,
    ) {
        androidx.compose.foundation.layout.Column(modifier) {
            FuyaoTextButton(stringResource(R.string.fuyao_refresh), onRefresh, enabled = !isRefreshing)
            if (isRefreshing) FuyaoLinearProgress()
            content()
        }
    }

    @Composable
    fun RenderTextFieldBody(
        value: String,
        onChange: (String) -> Unit,
        label: String,
        modifier: Modifier,
        materialIcon: ImageVector?,
    )

    @Composable
    fun RenderTextField(
        state: TextFieldState,
        label: String,
        modifier: Modifier,
        enabled: Boolean,
        lineLimits: TextFieldLineLimits,
        keyboardOptions: KeyboardOptions,
        onKeyboardAction: KeyboardActionHandler?,
        textStyle: TextStyle,
        useLabelAsPlaceholder: Boolean,
        readOnly: Boolean,
    ) {
        val ink = textStyle.copy(color = AppUiTheme.palette.foreground)
        androidx.compose.foundation.text.BasicTextField(
            state = state, modifier = modifier.semantics { contentDescription = label },
            enabled = enabled, readOnly = readOnly, textStyle = ink, lineLimits = lineLimits, keyboardOptions = keyboardOptions,
            onKeyboardAction = onKeyboardAction, decorator = { inner ->
                Column(Modifier.fillMaxWidth().padding(8.dp)) {
                    if (label.isNotEmpty()) FuyaoText(label, style = AppUiTheme.textStyles.metadata)
                    inner()
                    FuyaoDivider()
                }
            },
        )
    }

    @Composable
    fun RenderRangeSlider(
        value: Float,
        onChange: (Float) -> Unit,
        label: String,
        modifier: Modifier,
        range: ClosedFloatingPointRange<Float>,
        steps: Int,
        enabled: Boolean,
        finish: (() -> Unit)?,
    ) {
        val control = modifier.semantics { contentDescription = label }
        Row(control) {
            val step = (range.endInclusive - range.start) / if (steps > 0) steps + 1 else 20
            fun move(delta: Float) {
                onChange((value + delta).coerceIn(range))
                finish?.invoke()
            }
            FuyaoButton("−", { move(-step) }, enabled = enabled && value > range.start)
            FuyaoButton("+", { move(step) }, enabled = enabled && value < range.endInclusive)
        }
    }

    @Composable
    fun RenderFormField(
        value: String,
        onValueChange: (String) -> Unit,
        modifier: Modifier,
        label: String,
        enabled: Boolean,
        maxLines: Int,
        isError: Boolean,
        supportingText: String?,
        placeholder: String?,
        suffix: String?,
        keyboardOptions: KeyboardOptions,
        keyboardActions: KeyboardActions,
        trailingIcon: (@Composable () -> Unit)?,
    ) {
        val single = maxLines == 1
        val hint = if (label.isBlank()) placeholder.orEmpty() else label
        val title = if (suffix == null) hint else "$hint ($suffix)"
        val palette = AppUiTheme.palette
        Column(modifier) {
            if (label.isNotBlank()) FuyaoText(title, style = AppUiTheme.textStyles.label, color = palette.muted)
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                BasicTextField(value, onValueChange, Modifier.weight(1f).semantics { contentDescription = hint },
                    enabled = enabled, singleLine = single, maxLines = maxLines,
                    textStyle = AppUiTheme.textStyles.body.copy(color = if (enabled) palette.foreground else palette.muted),
                    keyboardOptions = keyboardOptions, keyboardActions = keyboardActions, cursorBrush = SolidColor(palette.accent),
                    decorationBox = { inner ->
                        Box {
                            if (value.isEmpty() && placeholder != null) FuyaoText(placeholder, color = palette.muted)
                            inner()
                        }
                    })
                trailingIcon?.invoke()
            }
            FuyaoDivider()
            if (supportingText != null) FuyaoText(supportingText, Modifier.padding(top = 4.dp),
                style = AppUiTheme.textStyles.metadata, color = if (isError) AppUiTheme.errorText else palette.muted)
        }
    }
}

internal interface FeedbackRenderer {
    @Composable
    fun RenderCircularProgress(modifier: Modifier, strokeWidth: androidx.compose.ui.unit.Dp?)

    @Composable
    fun RenderLinearProgress(modifier: Modifier)

    @Composable
    fun RenderFloatingAction(label: String, onClick: () -> Unit) {
        FuyaoButton(label, onClick)
    }

    @Composable
    fun RenderBadge(count: Int) {
        val palette = AppUiTheme.palette
        FuyaoText(count.toString(), Modifier.clip(CircleShape).background(palette.accent)
            .padding(horizontal = 8.dp, vertical = 2.dp), color = palette.onAccent, style = AppUiTheme.textStyles.label)
    }

    @Composable
    fun RenderTooltip(label: String, content: @Composable () -> Unit) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            content()
            FuyaoText(label, style = AppUiTheme.textStyles.label)
        }
    }

    @Composable
    fun RenderEmptyState(message: String, action: String, onClick: () -> Unit) {
        Column(Modifier.padding(16.dp)) {
            FuyaoText(message)
            FuyaoButton(action, onClick)
        }
    }

    @Composable
    fun RenderSnackbar(state: AppSnackbarHostState, modifier: Modifier)
}

internal interface ListRenderer {
    @Composable
    fun DirectoryFrame(index: Int, count: Int, modifier: Modifier, content: @Composable () -> Unit) {
        Box(modifier) { content() }
    }

    @Composable
    fun SelectableRow(item: AppEntry, index: Int, count: Int, checked: Boolean, change: (Boolean) -> Unit) {
        FuyaoPreference(item.title, Modifier.toggleable(checked, enabled = item.enabled, role = Role.Checkbox,
            onValueChange = change), summary = item.summary, leading = preferenceLeading(item.materialIcon, item.enabled), trailing = {
            Box(Modifier.clearAndSetSemantics {}) { FuyaoCheckbox(checked, null, enabled = item.enabled) }
        })
    }

    @Composable
    fun RenderScrollBar(listState: LazyListState, modifier: Modifier) = Unit

    @Composable
    fun RenderSectionHeading(title: String, modifier: Modifier)

    @Composable
    fun RenderSectionHeading(
        title: String,
        modifier: Modifier,
        trailing: @Composable RowScope.() -> Unit,
    ) {
        Row(modifier.fillMaxWidth().padding(end = AppUiTheme.spacing.contentInset),
            verticalAlignment = Alignment.CenterVertically) {
            FuyaoSectionHeading(title, Modifier.weight(1f))
            trailing()
        }
    }

    @Composable
    fun RenderDropdownButton(text: String, onClick: () -> Unit, modifier: Modifier) {
        FuyaoButton(text, onClick, modifier)
    }

    @Composable
    fun RenderListRow(
        title: String,
        value: String?,
        onClick: () -> Unit,
        enabled: Boolean,
        groupIndex: Int,
        groupSize: Int,
        materialIcon: ImageVector?,
    ) {
        FuyaoPreference(title, if (enabled) Modifier else Modifier.semantics { disabled() },
            value, onClick = if (enabled) onClick else null)
    }

    @Composable
    fun Modifier.continuousSurface(
        state: LegacyControlState,
        interaction: androidx.compose.foundation.interaction.InteractionSource,
        activated: Boolean,
    ): Modifier {
        return error("Continuous row requested by a modern provider")
    }

    @Composable
    fun Modifier.listDivider(): Modifier {
        return this
    }

    @Composable
    fun appListContentInset(): androidx.compose.ui.unit.Dp {
        return AppLayout.contentFrameMargin
    }

    @Composable
    fun RenderChoiceRow(
        title: String,
        subtitle: String?,
        selected: Boolean,
        onSelect: () -> Unit,
        modifier: Modifier,
        leading: (@Composable () -> Unit)?,
        trailingAction: (@Composable () -> Unit)?,
        contentPadding: PaddingValues,
        titleMaxLines: Int,
        subtitleMaxLines: Int,
    )

    @Composable
    fun rowPrimary(state: LegacyControlState): Color {
        return AppUiTheme.palette.foreground
    }

    @Composable
    fun rowSecondary(state: LegacyControlState): Color {
        return AppUiTheme.palette.muted
    }

    val segmented: Boolean get() = false

    @Composable
    fun sectionGap(): Dp = 0.dp

    @Composable
    fun ForwardIcon() = AppSymbolIcon(AppSymbol.Forward, null)

    @Composable
    fun choiceInset(): Dp = AppUiTheme.spacing.contentInset
}

internal interface ChromeRenderer {
    val finishes: List<GlassFinish> get() = emptyList()

    @Composable
    fun toolbarGlass(): GlassButtonEffect? = null

    @Composable
    fun progressiveEdge(height: Dp, radius: Dp, strength: () -> Float): Modifier? = null

    @Composable
    fun dockSurface(): Color = AppUiTheme.palette.secondarySurface

    @Composable
    fun RenderToolbarAction(
        icon: ImageVector,
        contentDescription: String,
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
    ) {
        ToolbarButton(onClick, modifier, enabled) {
                FuyaoIcon(icon, contentDescription, Modifier.size(AppUiTheme.icons.actionSize))
            }
    }

    @Composable
    fun RenderToolbarAction(
        symbol: AppSymbol,
        contentDescription: String,
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
    ) {
        ToolbarButton(onClick, modifier, enabled) {
                AppSymbolIcon(symbol, contentDescription, Modifier.size(AppUiTheme.icons.actionSize))
            }
    }

    @Composable
    fun RenderTopAppBar(
        title: String,
        modifier: Modifier,
        back: (() -> Unit)?,
        actions: (@Composable RowScope.() -> Unit)?,
        titleModifier: Modifier,
        backModifier: Modifier,
    )

    @Composable
    fun RenderSelectionBar(
        title: String,
        onClose: () -> Unit,
        actions: @Composable RowScope.() -> Unit,
    ) {
        FuyaoTopAppBar(title, back = onClose, actions = actions)
    }

    @Composable
    fun RenderNavigationBar(
        state: NavigationItems,
        modifier: Modifier,
        color: Color,
        divider: Boolean,
    ) {
        error("Vintage styles use top tabs")
    }

    @Composable
    fun RenderNavigationRail(state: NavigationItems) {
        error("Vintage styles use top tabs")
    }

    @Composable
    fun RenderTabs(
        titles: List<String>,
        selected: Int,
        select: (Int) -> Unit,
        modifier: Modifier,
    ) {
        Row(modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            titles.forEachIndexed { index, title ->
                FuyaoFilterChip(selected == index, { select(index) }, title)
            }
        }
    }

    val rebound: Boolean get() = false

    @Composable
    fun RenderCollapsingActions(
        back: (() -> Unit)?,
        backModifier: Modifier,
        trailing: @Composable RowScope.() -> Unit,
    ) {
        error("A fixed title cannot collapse")
    }

    @Composable
    fun titleMetrics(): TitleMetrics {
        error("A fixed title has no expanded metrics")
    }

    @Composable
    fun PreviewPicker(
        labels: List<String>,
        selected: Int,
        narrow: Boolean,
        change: (Boolean) -> Unit,
    ) {
        FuyaoTabs(labels, selected, { change(it == 1) })
    }
}

internal interface PreferenceRenderer {
    @Composable
    fun RenderPreference(
        title: String,
        modifier: Modifier,
        summary: String?,
        titleMaxLines: Int,
        summaryMaxLines: Int,
        titleColor: Color,
        summaryColor: Color,
        onClick: (() -> Unit)?,
        leading: (@Composable () -> Unit)?,
        trailing: (@Composable () -> Unit)?,
    )

    @Composable
    fun RenderSettingsGroup(
        title: String,
        modifier: Modifier,
        content: @Composable ColumnScope.() -> Unit,
    ) {
        val spacing = AppUiTheme.spacing
        Column(modifier.fillMaxWidth().padding(horizontal = spacing.paneOuterInset)
            .padding(bottom = if (spacing.paneOuterInset > 0.dp) 12.dp else 0.dp)) {
            if (title.isNotBlank()) FuyaoSectionHeading(title)
            content()
        }
    }

    @Composable
    fun RenderSwitchPreference(
        title: String,
        checked: Boolean,
        onChange: (Boolean) -> Unit,
        materialIcon: ImageVector?,
        modifier: Modifier,
        summary: String?,
        enabled: Boolean,
    ) {
        val role = if (AppUiTheme.policy.toggleUsesCheckbox) Role.Checkbox else Role.Switch
        FuyaoPreference(
            title, modifier.toggleable(checked, enabled, role, onValueChange = onChange), summary,
            titleMaxLines = Int.MAX_VALUE, summaryMaxLines = Int.MAX_VALUE,
            trailing = {
                Box(Modifier.clearAndSetSemantics {}) {
                    FuyaoSwitch(checked, onChange, enabled = enabled)
                }
            },
        )
    }

    @Composable
    fun RenderNavigationPreference(
        title: String,
        onOpen: () -> Unit,
        summary: String?,
        materialIcon: ImageVector?,
    ) {
        FuyaoPreference(title, summary = summary, onClick = onOpen,
            trailing = { AppSymbolIcon(AppSymbol.Forward, null) })
    }

    @Composable
    fun leading(icon: ImageVector, enabled: Boolean): (@Composable () -> Unit)? {
        return null
    }

    val inlineChoiceLimit: Int get() = 0

    @Composable
    fun RenderInlineChoice(
        title: String,
        labels: List<String>,
        selected: Int,
        modifier: Modifier,
        materialIcon: ImageVector?,
        choose: (Int, FocusRequester) -> Unit,
    ) {
        error("Inline picker unavailable")
    }

    val stepperLimit: Int get() = 0

    @Composable
    fun RenderStepper(
        label: String,
        value: Int,
        range: IntRange,
        unit: String,
        materialIcon: ImageVector,
        change: (Int) -> Unit,
    ) {
        error("Stepper unavailable")
    }

    @Composable
    fun SliderFrame(icon: ImageVector?, content: @Composable (Dp, Dp, TextStyle) -> Unit) {
        content(AppUiTheme.spacing.contentInset, 12.dp, AppUiTheme.textStyles.itemTitle)
    }

    @Composable
    fun SliderIcon(icon: ImageVector?) = Unit

    @Composable
    fun RenderInfo(icon: ImageVector?, text: @Composable () -> Unit) {
        Column(Modifier.fillMaxWidth().FuyaoSettingsSurface().padding(horizontal = AppUiTheme.spacing.contentInset, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)) { text() }
    }

    @Composable
    fun FontSample(
        title: String,
        checked: Boolean,
        fontChange: (Boolean) -> Unit,
        hint: String,
        sample: String,
        sampleStyle: TextStyle,
    ) {
        FuyaoSwitchPreference(title, checked, fontChange, Icons.TwoTone.FontDownload, summary = hint)
        FuyaoText(sample, Modifier.fillMaxWidth().padding(horizontal = AppUiTheme.spacing.contentInset)
            .padding(bottom = 12.dp), style = sampleStyle, color = AppUiTheme.palette.muted)
    }

    @Composable
    fun swatch(accent: Accent, selected: Accent): Color {
        return accent.seed() ?: if (selected == Accent.Default) AppUiTheme.palette.accent
            else AppUiTheme.palette.quietContainer
    }

    @Composable
    fun swatchShape(): Shape {
        return CircleShape
    }

    @Composable
    fun RadioRow(
        title: String,
        summary: String?,
        selected: Boolean,
        choose: () -> Unit,
        modifier: Modifier,
        leading: (@Composable () -> Unit)?,
    ) {
        FuyaoChoiceRow(title, summary, selected, choose, modifier, leading = leading,
            titleMaxLines = Int.MAX_VALUE, subtitleMaxLines = Int.MAX_VALUE)
    }

    @Composable
    fun TechnicalRow(title: String, value: String, icon: ImageVector?) {
        InfoRow(title, value, icon)
    }
}

internal interface OverlayRenderer {
    @Composable
    fun RenderDialog(
        show: Boolean,
        onDismissRequest: () -> Unit,
        title: String?,
        summary: String?,
        onDismissFinished: () -> Unit,
        content: @Composable () -> Unit,
    ) {
        FuyaoBottomSheet(show, onDismissRequest, title = title, onDismissFinished = onDismissFinished) {
            Column(Modifier.fillMaxWidth().padding(AppUiTheme.spacing.contentInset)) {
                if (summary != null) FuyaoText(summary, color = AppUiTheme.palette.muted)
                content()
            }
        }
    }

    @Composable
    fun RenderDialog(
        visible: Boolean,
        title: String,
        message: String,
        confirmText: String,
        onConfirm: () -> Unit,
        dismissText: String?,
        onDismiss: () -> Unit,
        onDismissFinished: () -> Unit,
    )

    @Composable
    fun RenderDropdownMenu(
        expanded: Boolean,
        onDismiss: () -> Unit,
        items: List<AppDropdownItem>,
    )

    @Composable
    fun RenderSheet(
        visible: Boolean,
        onDismiss: () -> Unit,
        modifier: Modifier,
        title: String?,
        onDismissFinished: () -> Unit,
        scrollable: Boolean,
        content: @Composable () -> Unit,
    )
}

internal interface PageRenderer {
    @Composable
    fun Modifier.pageSurface(): Modifier = background(AppUiTheme.palette.background)

    @Composable
    fun AboutInformation(
        app: Identity,
        actions: List<AppAction>,
        title: String,
        author: String?,
        summary: String?,
    ) {
        FuyaoSettingsGroup(title) {
            if (AppUiTheme.policy.continuousLists) {
                Box(Modifier.appListDivider()) { FuyaoInfoRow(stringResource(R.string.fuyao_version), app.version) }
            }
            author?.let { FuyaoPreference(stringResource(R.string.fuyao_author), summary = it,
                leading = preferenceLeading(Icons.Outlined.Person)) }
            app.packageName?.let {
                Box(Modifier.appListDivider()) { InfoRow(stringResource(R.string.fuyao_package), it, Icons.Outlined.Code) }
            }
            actions.forEachIndexed { index, action ->
                ActionHandler(action) { enabled, click ->
                    val subtitle = action.busy ?: summary.takeIf { index == actions.lastIndex }
                    FuyaoListRow(action.label, subtitle, click, enabled,
                        materialIcon = action.image ?: AppSymbolVector(action.icon))
                }
            }
        }
    }

    @Composable
    fun AboutPage(app: Identity, title: String, back: () -> Unit) {
        FuyaoScaffold(topBar = { FuyaoTopAppBar(title, back = back) }) { padding ->
            Centered { FuyaoPage(padding = padding, safe = app.about.sections.all { it.safeToRecord }) { AboutContent(app) } }
        }
    }

    @Composable
    fun IdentityHeader(app: Identity) {
        // The original rows supply era-specific icon slots, type, separators and padding.
        FuyaoPreference(app.name, summary = app.about.description, leading = { app.Logo(AppUiTheme.icons.heroSize) })
    }
}

internal interface SkinRenderers :
    ActionRenderer,
    FoundationRenderer,
    InputRenderer,
    FeedbackRenderer,
    ListRenderer,
    ChromeRenderer,
    PreferenceRenderer,
    OverlayRenderer,
    PageRenderer
