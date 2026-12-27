@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package ing.fuyaoskyrocket.ui.component

import ing.fuyaoskyrocket.ui.material.materialSymbolVector

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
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
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ing.fuyaoskyrocket.ui.*
import ing.fuyaoskyrocket.ui.R
import ing.fuyaoskyrocket.ui.app.*
import ing.fuyaoskyrocket.ui.legacy.*
import ing.fuyaoskyrocket.ui.mochi.MochiDestinations
import ing.fuyaoskyrocket.ui.mochi.MochiMenu
import ing.fuyaoskyrocket.ui.mochi.MochiToolbar
import ing.fuyaoskyrocket.ui.mochi.MochiWindow
import kotlinx.collections.immutable.toImmutableList
import ui.feice.mochi.basic.*
import ui.feice.mochi.basic.Text as MochiText
import ui.feice.mochi.list.LocalRowTitleModifier
import ui.feice.mochi.list.MochiListDefaults
import ui.feice.mochi.list.MochiListRow
import ui.feice.mochi.list.MochiListSection
import ui.feice.mochi.list.MochiRowLimits
import ui.feice.mochi.list.mochiListDivider
import ui.feice.mochi.shape.MochiRoundedRectangle
import ui.feice.mochi.theme.LocalContentColor as MochiContentColor
import ui.feice.mochi.theme.MochiTheme

internal object MochiRenderers : SkinRenderers {
    @Composable
    override fun errorInk() = MochiTheme.colorScheme.error

    @Composable
    override fun rowShape(token: AppShapeToken) = MochiRoundedRectangle(token.radius)

    override val finishes = GlassFinish.entries

    @Composable
    override fun toolbarGlass() = ing.fuyaoskyrocket.ui.mochi.mochiLens()

    @Composable
    override fun progressiveEdge(height: Dp, radius: Dp, strength: () -> Float) =
        ing.fuyaoskyrocket.ui.mochi.mochiEdge(height, radius, strength)

    @Composable
    override fun DirectoryFrame(index: Int, count: Int, modifier: Modifier, content: @Composable () -> Unit) {
        DirectorySurface(index, count, modifier, AppUiTheme.shapes.section.radius, 0.dp,
            AppUiTheme.palette.secondarySurface, content)
    }

    @Composable
    override fun RenderIconButton(
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
        content: @Composable () -> Unit,
    ) {
        MochiIconButton(onClick, modifier, enabled, MochiButtonStyle.Text, content = content)
    }

    @Composable
    override fun RenderTextButton(
        text: String,
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
    ) {
        MochiButton(onClick, modifier, enabled, MochiButtonStyle.Text) { MochiText(text) }
    }

    @Composable
    override fun RenderTonalButton(
        text: String,
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
    ) {
        MochiButton(onClick, modifier, enabled, MochiButtonStyle.Tonal) { MochiText(text) }
    }

    @Composable
    override fun RenderThemeActionButton(
        text: String,
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
        outlined: Boolean,
        labelModifier: Modifier,
    ) {
        MochiButton(onClick, modifier, enabled,
            if (outlined) MochiButtonStyle.Outlined else MochiButtonStyle.Filled) { MochiText(text, labelModifier) }
    }

    @Composable
    override fun RenderTonalIconButton(
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
        content: @Composable () -> Unit,
    ) {
        MochiIconButton(onClick, modifier, enabled, MochiButtonStyle.Tonal, content = content)
    }

    @Composable
    override fun RenderOutlinedIconButton(
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
        content: @Composable () -> Unit,
    ) {
        MochiIconButton(onClick, modifier, enabled, MochiButtonStyle.Outlined, content = content)
    }

    @Composable
    override fun RenderIcon(
        imageVector: ImageVector,
        contentDescription: String?,
        modifier: Modifier,
        tint: Color,
    ) {
        Image(imageVector, contentDescription, modifier,
            colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(tint.takeOrElse { MochiContentColor.current }))
    }

    @Composable
    override fun RenderAppSymbolIcon(
        symbol: AppSymbol,
        contentDescription: String?,
        modifier: Modifier,
        tint: Color,
    ) {
        FuyaoIcon(symbol.materialSymbolVector(), contentDescription,
            modifier.size(AppUiTheme.icons.actionSize), tint)
    }

    @Composable
    override fun RenderSwitch(
        checked: Boolean,
        onCheckedChange: ((Boolean) -> Unit)?,
        modifier: Modifier,
        enabled: Boolean,
    ) {
        MochiSwitch(checked, onCheckedChange, modifier, enabled)
    }

    @Composable
    override fun RenderCheckbox(
        checked: Boolean,
        onCheckedChange: ((Boolean) -> Unit)?,
        modifier: Modifier,
        enabled: Boolean,
    ) {
        MochiCheckbox(checked, onCheckedChange, modifier, enabled)
    }

    @Composable
    override fun RenderRadioButton(
        selected: Boolean,
        onClick: (() -> Unit)?,
        modifier: Modifier,
        enabled: Boolean,
    ) {
        MochiRadioButton(selected, onClick, modifier, enabled)
    }

    @Composable
    override fun RenderCircularProgress(modifier: Modifier, strokeWidth: androidx.compose.ui.unit.Dp?) {
        MochiActivityIndicator(modifier)
    }

    @Composable
    override fun RenderLinearProgress(modifier: Modifier) {
        MochiProgressBar(modifier)
    }

    @Composable
    override fun RenderText(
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
        ui.feice.mochi.basic.Text(text, modifier, color,
            style.copy(textAlign = textAlign ?: style.textAlign, fontWeight = fontWeight ?: style.fontWeight),
            maxLines, overflow, softWrap)
    }

    @Composable
    override fun RenderText(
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
        androidx.compose.foundation.text.BasicText(text, modifier,
            style.copy(color = color, textAlign = textAlign ?: style.textAlign, fontWeight = fontWeight ?: style.fontWeight),
            overflow = overflow, softWrap = softWrap, maxLines = maxLines)
    }

    @Composable
    override fun RenderDivider(modifier: Modifier) {
        ui.feice.mochi.basic.MochiHorizontalDivider(modifier)
    }

    @Composable
    override fun RenderSearchField(
        query: String,
        onQueryChange: (String) -> Unit,
        placeholder: String,
        resultsEmpty: Boolean,
        modifier: Modifier,
    ) {
        val focus = LocalFocusManager.current
        var active by remember { mutableStateOf(false) }
        SearchFeedback(query, resultsEmpty, active)
        ui.feice.mochi.basic.MochiSearchBar(query, onQueryChange,
            modifier.onFocusChanged { active = it.hasFocus }, placeholder = placeholder,
            onSearch = { focus.clearFocus() })
    }

    @Composable
    override fun RenderRefresh(
        isRefreshing: Boolean,
        onRefresh: () -> Unit,
        modifier: Modifier,
        content: @Composable () -> Unit,
    ) {
        // The caller owns the actual list and refresh lifetime. Use the shared
        // nested-scroll gesture instead of installing a second overscroll layer.
        val pull = androidx.compose.material3.pulltorefresh.rememberPullToRefreshState()
        androidx.compose.material3.pulltorefresh.PullToRefreshBox(
            isRefreshing, onRefresh, modifier, state = pull,
            indicator = {
                if (isRefreshing || pull.distanceFraction > 0f) {
                    ui.feice.mochi.basic.MochiActivityIndicator(
                        Modifier.align(androidx.compose.ui.Alignment.TopCenter).padding(12.dp),
                        reveal = if (isRefreshing) null else ({ pull.distanceFraction.coerceIn(0f, 1f) }))
                }
            }) { content() }
    }

    @Composable
    override fun RenderFilterChip(
        selected: Boolean,
        onClick: () -> Unit,
        label: String,
        modifier: Modifier,
        leadingIcon: ImageVector?,
        widthSample: String?,
    ) {
        ui.feice.mochi.basic.MochiChip(label, selected, onClick, modifier,
            leadingIcon = leadingIcon?.let { icon -> { FuyaoIcon(icon, null, Modifier.size(18.dp)) } })
    }

    @Composable
    override fun RenderAssistChip(
        onClick: () -> Unit,
        label: String,
        modifier: Modifier,
        leadingIcon: ImageVector?,
    ) {
        ui.feice.mochi.basic.MochiChip(label, false, onClick, modifier,
            leadingIcon = leadingIcon?.let { icon -> { FuyaoIcon(icon, null, Modifier.size(18.dp)) } })
    }

    @Composable
    override fun RenderCard(
        modifier: Modifier,
        containerColor: Color,
        content: @Composable ColumnScope.() -> Unit,
    ) {
        MochiSurface(modifier, color = containerColor, shape = MochiRoundedRectangle(AppUiTheme.shapes.card.radius)) {
            androidx.compose.foundation.layout.Column(content = content)
        }
    }

    @Composable
    override fun RenderSurface(
        modifier: Modifier,
        shape: Shape?,
        color: Color,
        contentColor: Color,
        content: @Composable () -> Unit,
    ) {
        MochiSurface(modifier, color = color, contentColor = contentColor,
            shape = shape ?: ui.feice.mochi.theme.MochiTheme.shapes.medium) { content() }
    }

    @Composable
    override fun RenderAppPanel(
        modifier: Modifier,
        cornerRadius: Dp,
        color: Color,
        contentColor: Color,
        content: @Composable () -> Unit,
    ) {
        MochiSurface(modifier, shape = MochiRoundedRectangle(cornerRadius),
            color = color, contentColor = contentColor) { content() }
    }

    @Composable
    override fun RenderAppSectionSurface(
        role: AppSectionRole,
        modifier: Modifier,
        content: @Composable () -> Unit,
    ) {
        val warning = role == AppSectionRole.Warning
        AppPanel(modifier, color = if (warning) AppUiTheme.palette.error else AppUiTheme.palette.secondarySurface,
            contentColor = if (warning) AppUiTheme.palette.onError else AppUiTheme.palette.secondaryContent,
            content = content)
    }

    @Composable
    override fun RenderPreference(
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
    ) {
        val colors = MochiListDefaults.colors()
        MochiRowLimits(titleMaxLines, summaryMaxLines) {
            MochiListRow(title, modifier, onClick = onClick, subtitle = summary, leading = leading, trailing = trailing,
                colors = MochiListDefaults.colors(content = titleColor.takeOrElse { colors.content },
                    secondary = summaryColor.takeOrElse { colors.secondary }))
        }
    }

    @Composable
    override fun RenderSectionHeading(title: String, modifier: Modifier) {
        ui.feice.mochi.list.MochiListSectionHeader(
            title, modifier.semantics { heading() })
    }

    @Composable
    override fun RenderSettingsGroup(
        title: String,
        modifier: Modifier,
        content: @Composable ColumnScope.() -> Unit,
    ) {
        val spacing = AppUiTheme.spacing
        Column(modifier.fillMaxWidth().padding(horizontal = spacing.paneOuterInset).padding(bottom = 12.dp)) {
            // Emit each row directly so the native list can position dividers.
            MochiListSection(header = title.takeIf { it.isNotBlank() },
                animateHeight = LocalAppMotionEnabled.current && !LocalAnimatedRows.current) { content() }
        }
    }

    @Composable
    override fun RenderSwitchPreference(
        title: String,
        checked: Boolean,
        onChange: (Boolean) -> Unit,
        materialIcon: ImageVector?,
        modifier: Modifier,
        summary: String?,
        enabled: Boolean,
    ) {
        MochiListRow(title, modifier, onClick = { onChange(!checked) }, subtitle = summary,
            leading = preferenceLeading(materialIcon, enabled), enabled = enabled,
            role = Role.Switch, toggleableState = androidx.compose.ui.state.ToggleableState(checked),
            trailing = {
                Box(Modifier.clearAndSetSemantics {}) { FuyaoSwitch(checked, onChange, enabled = enabled) }
            })
    }

    @Composable
    override fun RenderNavigationPreference(
        title: String,
        onOpen: () -> Unit,
        summary: String?,
        materialIcon: ImageVector?,
    ) {
        NavigationRow(title, summary, materialIcon, true, onOpen)
    }

    @Composable
    private fun NavigationRow(
        title: String, summary: String?, icon: ImageVector?, enabled: Boolean, onClick: () -> Unit,
    ) {
        CompositionLocalProvider(LocalRowTitleModifier provides Modifier.linkTitle()) {
            MochiListRow(title, subtitle = summary, enabled = enabled, chevron = true,
                leading = preferenceLeading(icon, enabled), onClick = onClick)
        }
    }

    @Composable
    override fun RenderTextFieldBody(
        value: String,
        onChange: (String) -> Unit,
        label: String,
        modifier: Modifier,
        materialIcon: ImageVector?,
    ) {
        ui.feice.mochi.basic.MochiTextField(value, onChange,
            modifier.semantics { contentDescription = label }, placeholder = label, leading = preferenceLeading(materialIcon))
    }

    @Composable
    override fun RenderTextField(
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
                ui.feice.mochi.basic.MochiSurface(Modifier.fillMaxWidth(),
                    color = AppUiTheme.palette.secondarySurface) {
                    Column(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(12.dp)) {
                        if (label.isNotEmpty() && (!useLabelAsPlaceholder || state.text.isEmpty()))
                            FuyaoText(label, style = AppUiTheme.textStyles.metadata, color = AppUiTheme.palette.muted)
                        inner()
                    }
                }
            },
        )
    }

    @Composable
    override fun RenderRangeSlider(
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
        ui.feice.mochi.basic.MochiSlider(value, onChange, control, enabled,
            valueRange = range, steps = steps, onValueChangeFinished = finish)
    }

    @Composable
    override fun RenderBadge(count: Int) {
        ui.feice.mochi.basic.MochiBadge(count.toString())
    }

    @Composable
    override fun RenderListRow(
        title: String,
        value: String?,
        onClick: () -> Unit,
        enabled: Boolean,
        groupIndex: Int,
        groupSize: Int,
        materialIcon: ImageVector?,
    ) {
        NavigationRow(title, value, materialIcon, enabled, onClick)
    }

    @Composable
    override fun RenderTooltip(label: String, content: @Composable () -> Unit) {
        ui.feice.mochi.basic.MochiTooltip(label, content = content)
    }

    @Composable
    override fun RenderEmptyState(message: String, action: String, onClick: () -> Unit) {
        ui.feice.mochi.basic.MochiEmptyState(message, Modifier.padding(16.dp),
            action = { FuyaoButton(action, onClick) })
    }

    @Composable
    override fun RenderTopAppBar(
        title: String,
        modifier: Modifier,
        back: (() -> Unit)?,
        actions: (@Composable RowScope.() -> Unit)?,
        titleModifier: Modifier,
        backModifier: Modifier,
    ) {
        ing.fuyaoskyrocket.ui.mochi.MochiToolbar(
            modifier, back, backModifier, actions, title, titleModifier)
    }

    @Composable
    override fun RenderDialog(
        show: Boolean,
        onDismissRequest: () -> Unit,
        title: String?,
        summary: String?,
        onDismissFinished: () -> Unit,
        content: @Composable () -> Unit,
    ) {
        MochiWindow(show, onDismissRequest, title, summary, onDismissFinished, content = content)
    }

    @Composable
    override fun RenderDialog(
        visible: Boolean,
        title: String,
        message: String,
        confirmText: String,
        onConfirm: () -> Unit,
        dismissText: String?,
        onDismiss: () -> Unit,
        onDismissFinished: () -> Unit,
    ) {
        MochiWindow(visible, onDismiss, title, message, onDismissFinished,
            confirmText, onConfirm, dismissText)
    }

    @Composable
    override fun RenderDropdownMenu(
        expanded: Boolean,
        onDismiss: () -> Unit,
        items: List<AppDropdownItem>,
    ) {
        if (items.isNotEmpty()) MochiMenu(expanded, items, onDismiss)
    }

    @Composable
    override fun defaultInk(): Color {
        return ui.feice.mochi.theme.LocalContentColor.current
    }

    @Composable
    override fun leading(icon: ImageVector, enabled: Boolean): (@Composable () -> Unit)? {
        return { FuyaoIcon(icon, null, tint = AppUiTheme.palette.accent) }
    }

    @Composable
    override fun RenderFormField(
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
            if (label.isNotBlank()) FuyaoText(title, style = AppUiTheme.textStyles.label)
            ui.feice.mochi.basic.MochiTextField(value, onValueChange,
                Modifier.fillMaxWidth().semantics { contentDescription = hint }, enabled = enabled,
                placeholder = placeholder ?: hint, singleLine = single, maxLines = maxLines,
                error = if (isError) supportingText.orEmpty() else null,
                keyboardOptions = keyboardOptions, keyboardActions = keyboardActions,
                trailing = trailingIcon)
            if (supportingText != null && !isError) FuyaoText(supportingText, Modifier.padding(top = 4.dp),
                style = AppUiTheme.textStyles.metadata, color = if (isError) AppUiTheme.errorText else palette.muted)
        }
    }

    @Composable
    override fun RenderChoiceRow(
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
    ) {
        MochiRowLimits(titleMaxLines, subtitleMaxLines) {
            ui.feice.mochi.list.MochiListRow(title, modifier, subtitle = subtitle, onClick = onSelect,
                leading = leading, selected = selected, role = Role.RadioButton,
                leadingStyle = ui.feice.mochi.list.MochiListLeadingStyle.Tile, leadingSize = 56.dp,
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        trailingAction?.invoke()
                        FuyaoRadioButton(selected, null)
                    }
                })
        }
    }

    @Composable
    override fun RenderSheet(
        visible: Boolean,
        onDismiss: () -> Unit,
        modifier: Modifier,
        title: String?,
        onDismissFinished: () -> Unit,
        scrollable: Boolean,
        content: @Composable () -> Unit,
    ) {
        ing.fuyaoskyrocket.ui.mochi.MochiPanel(visible, onDismiss, modifier, title, onDismissFinished, scrollable, content)
    }

    override val inlineChoiceLimit = 6

    @Composable
    override fun RenderInlineChoice(
        title: String,
        labels: List<String>,
        selected: Int,
        modifier: Modifier,
        materialIcon: ImageVector?,
        choose: (Int, FocusRequester) -> Unit,
    ) {
        val trigger = remember { FocusRequester() }
        var expanded by remember { mutableStateOf(false) }
        val index = selected
        val inset = mochiTitleInset(materialIcon)
        BoxWithConstraints(modifier.fillMaxWidth().mochiListDivider(inset)) {
            val value = labels[index]
            val body = MochiTheme.textStyles.body
            val measurer = rememberTextMeasurer()
            val density = LocalDensity.current
            fun width(text: String) = with(density) {
                measurer.measure(text, style = body, softWrap = false).size.width.toDp()
            }
            // Native trailing values are single-line and capped at 168 dp.
            val valueWidth = width(value)
            val stacked = valueWidth > 168.dp ||
                inset + width(title) + MochiListDefaults.SymbolGap + valueWidth + MochiListDefaults.RowPadding > maxWidth
            ing.fuyaoskyrocket.ui.mochi.MochiOverlayMaterial {
                MochiDropdown(expanded, { expanded = it }, labels.map { MochiItem(it) }.toImmutableList(),
                    onItemClick = { i ->
                        expanded = false
                        if (i != index) choose(i, trigger)
                    }, selectedIndex = index, modifier = Modifier.fillMaxWidth().focusRequester(trigger),
                    buttonPadding = PaddingValues(0.dp)) {
                    // One interactive anchor. Let the non-clickable native row own all content insets.
                    Box(Modifier.weight(1f)) {
                        MochiListRow(title, leading = preferenceLeading(materialIcon),
                            value = value.takeUnless { stacked }, subtitle = value.takeIf { stacked })
                    }
                }
            }
        }
    }

    @Composable
    override fun RenderNavigationBar(
        state: NavigationItems,
        modifier: Modifier,
        color: Color,
        divider: Boolean,
    ) {
        MochiDestinations(state, rail = false, modifier = modifier)
    }

    @Composable
    override fun RenderNavigationRail(state: NavigationItems) {
        MochiDestinations(state, rail = true)
    }

    @Composable
    override fun RenderTabs(
        titles: List<String>,
        selected: Int,
        select: (Int) -> Unit,
        modifier: Modifier,
    ) {
        ui.feice.mochi.basic.MochiTabRow(
            titles.toImmutableList(), selected, select, modifier, scrollable = true)
    }

    @Composable
    override fun RenderSnackbar(state: AppSnackbarHostState, modifier: Modifier) {
        val host = rememberMochiToastState()
        LaunchedEffect(state, host) { state.present { host.enqueue(it) } }
        DisposableEffect(host) { onDispose { host.dismiss() } }
        OverlayContent { MochiToastHost(host, modifier) }
    }

    override val stepperLimit = 36

    @Composable
    override fun RenderStepper(
        label: String,
        value: Int,
        range: IntRange,
        unit: String,
        materialIcon: ImageVector,
        change: (Int) -> Unit,
    ) {
        MochiListRow(label, leading = preferenceLeading(materialIcon), trailing = {
            ui.feice.mochi.basic.MochiStepper(value, change, range = range,
                modifier = Modifier.semantics { contentDescription = label }, format = { "$it $unit" })
        })
    }

    @Composable
    override fun SliderFrame(icon: ImageVector?, content: @Composable (Dp, Dp, TextStyle) -> Unit) {
        Box(Modifier.fillMaxWidth().mochiListDivider(mochiTitleInset(icon))) {
            content(MochiListDefaults.RowPadding, MochiListDefaults.SymbolGap, MochiTheme.textStyles.body)
        }
    }

    @Composable
    override fun SliderIcon(icon: ImageVector?) {
        if (icon != null) Box(Modifier.width(mochiSymbolWidth()), contentAlignment = Alignment.Center) {
            preferenceLeading(icon)?.invoke()
        }
    }

    @Composable
    override fun swatch(accent: Accent, selected: Accent): Color {
        return accent.seed() ?: ui.feice.mochi.theme.DefaultKeyColor
    }

    @Composable
    override fun RenderCollapsingActions(
        back: (() -> Unit)?,
        backModifier: Modifier,
        trailing: @Composable RowScope.() -> Unit,
    ) {
        MochiToolbar(Modifier, back, backModifier, trailing)
    }

    @Composable
    override fun titleMetrics(): TitleMetrics {
        return TitleMetrics(MochiTheme.textStyles.largeTitle, MochiTheme.textStyles.navTitle.fontSize, 16.dp, 64.dp)
    }

    @Composable
    override fun PreviewPicker(
        labels: List<String>,
        selected: Int,
        narrow: Boolean,
        change: (Boolean) -> Unit,
    ) {
        MochiSegmentedControl(selected, { change(it == 1) }, labels.toImmutableList(),
            Modifier.width(if (narrow) 144.dp else 180.dp))
    }

    @Composable
    override fun IdentityHeader(app: Identity) {
        FuyaoSettingsGroup("") {
            ui.feice.mochi.list.MochiListRow(app.name, subtitle = app.about.description,
                leading = { app.Logo(40.dp) }, leadingSize = 40.dp,
                leadingStyle = ui.feice.mochi.list.MochiListLeadingStyle.Tile)
            FuyaoInfoRow(stringResource(R.string.fuyao_version), app.version)
        }
    }
}
