@file:OptIn(androidx.compose.material.ExperimentalMaterialApi::class)

package ing.fuyaoskyrocket.ui.component

import ing.fuyaoskyrocket.ui.material.materialSymbolVector

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.BottomNavigationItem
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.*
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ing.fuyaoskyrocket.ui.*
import ing.fuyaoskyrocket.ui.R
import ing.fuyaoskyrocket.ui.app.*
import ing.fuyaoskyrocket.ui.legacy.*
import ing.fuyaoskyrocket.ui.material2.roundedColors

internal object Material2Renderers : SkinRenderers {
    @Composable
    override fun errorInk() = androidx.compose.material.MaterialTheme.colors.error

    @Composable
    override fun RenderIconButton(
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
        content: @Composable () -> Unit,
    ) {
        androidx.compose.material.IconButton(onClick = onClick, modifier = modifier, enabled = enabled, content = content)
    }

    @Composable
    override fun RenderTextButton(
        text: String,
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
    ) {
        androidx.compose.material.TextButton(onClick = onClick, modifier = modifier, enabled = enabled) { androidx.compose.material.Text(text, textAlign = TextAlign.Center) }
    }

    @Composable
    override fun RenderTonalButton(
        text: String,
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
    ) {
        androidx.compose.material.Button(onClick = onClick, modifier = modifier, enabled = enabled,
            colors = androidx.compose.material.ButtonDefaults.buttonColors(
                backgroundColor = AppUiTheme.palette.quietContainer, contentColor = AppUiTheme.palette.foreground,
            )) { androidx.compose.material.Text(text, textAlign = TextAlign.Center) }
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
        if (outlined) {
            androidx.compose.material.OutlinedButton(onClick, modifier, enabled) {
                androidx.compose.material.Text(text, modifier = labelModifier, textAlign = TextAlign.Center)
            }
        } else {
            androidx.compose.material.Button(onClick, modifier, enabled) {
                androidx.compose.material.Text(text, modifier = labelModifier, textAlign = TextAlign.Center)
            }
        }
    }

    @Composable
    override fun RenderTonalIconButton(
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
        content: @Composable () -> Unit,
    ) {
        ing.fuyaoskyrocket.ui.material2.RoundedIconButton(onClick, modifier, enabled, outlined = false, content)
    }

    @Composable
    override fun RenderOutlinedIconButton(
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
        content: @Composable () -> Unit,
    ) {
        ing.fuyaoskyrocket.ui.material2.RoundedIconButton(onClick, modifier, enabled, outlined = true, content)
    }

    @Composable
    override fun RenderIcon(
        imageVector: ImageVector,
        contentDescription: String?,
        modifier: Modifier,
        tint: Color,
    ) {
        androidx.compose.material.Icon(imageVector = imageVector, contentDescription = contentDescription, modifier = modifier,
            tint = tint.takeOrElse { androidx.compose.material.LocalContentColor.current.copy(alpha = androidx.compose.material.LocalContentAlpha.current) })
    }

    @Composable
    override fun RenderAppSymbolIcon(
        symbol: AppSymbol,
        contentDescription: String?,
        modifier: Modifier,
        tint: Color,
    ) {
        androidx.compose.material.Icon(imageVector = symbol.materialSymbolVector(), contentDescription = contentDescription,
            modifier = modifier.size(AppUiTheme.icons.actionSize),
            tint = tint.takeOrElse { androidx.compose.material.LocalContentColor.current.copy(alpha = androidx.compose.material.LocalContentAlpha.current) })
    }

    @Composable
    override fun RenderSwitch(
        checked: Boolean,
        onCheckedChange: ((Boolean) -> Unit)?,
        modifier: Modifier,
        enabled: Boolean,
    ) {
        androidx.compose.material.Switch(checked = checked, onCheckedChange = onCheckedChange, modifier = modifier, enabled = enabled)
    }

    @Composable
    override fun RenderCheckbox(
        checked: Boolean,
        onCheckedChange: ((Boolean) -> Unit)?,
        modifier: Modifier,
        enabled: Boolean,
    ) {
        androidx.compose.material.Checkbox(checked = checked, onCheckedChange = onCheckedChange, modifier = modifier, enabled = enabled)
    }

    @Composable
    override fun RenderRadioButton(
        selected: Boolean,
        onClick: (() -> Unit)?,
        modifier: Modifier,
        enabled: Boolean,
    ) {
        androidx.compose.material.RadioButton(selected = selected, onClick = onClick, modifier = modifier, enabled = enabled)
    }

    @Composable
    override fun RenderCircularProgress(modifier: Modifier, strokeWidth: androidx.compose.ui.unit.Dp?) {
        androidx.compose.material.CircularProgressIndicator(modifier = modifier,
            strokeWidth = strokeWidth ?: androidx.compose.material.ProgressIndicatorDefaults.StrokeWidth)
    }

    @Composable
    override fun RenderLinearProgress(modifier: Modifier) {
        androidx.compose.material.LinearProgressIndicator(modifier = modifier)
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
        androidx.compose.material.Text(
            text = text, modifier = modifier, style = style, color = color, maxLines = maxLines,
            overflow = overflow, textAlign = textAlign, fontWeight = fontWeight, softWrap = softWrap,
        )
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
        androidx.compose.material.Text(
            text = text, modifier = modifier, style = style, color = color, maxLines = maxLines,
            overflow = overflow, textAlign = textAlign, fontWeight = fontWeight, softWrap = softWrap,
        )
    }

    @Composable
    override fun RenderDivider(modifier: Modifier) {
        androidx.compose.material.Divider(modifier, color = AppUiTheme.palette.divider)
    }

    @Composable
    override fun RenderSearchField(
        query: String,
        onQueryChange: (String) -> Unit,
        placeholder: String,
        resultsEmpty: Boolean,
        modifier: Modifier,
    ) {
        ing.fuyaoskyrocket.ui.material2.RoundedSearchField(query, onQueryChange, placeholder, modifier)
    }

    @Composable
    override fun RenderRefresh(
        isRefreshing: Boolean,
        onRefresh: () -> Unit,
        modifier: Modifier,
        content: @Composable () -> Unit,
    ) {
        ing.fuyaoskyrocket.ui.material2.RoundedPullToRefresh(isRefreshing, onRefresh, modifier, content)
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
        androidx.compose.material.FilterChip(selected, onClick, modifier,
            leadingIcon = leadingIcon?.let { icon ->
                { androidx.compose.material.Icon(icon, null, Modifier.size(18.dp).drawFilterIndicator(selected)) }
            },
            selectedIcon = null,
        ) {
            val style = androidx.compose.material.LocalTextStyle.current.withTabularDigits(widthSample)
            androidx.compose.material.Text(label, modifier = filterLabelWidth(widthSample, style), style = style)
        }
    }

    @Composable
    override fun RenderAssistChip(
        onClick: () -> Unit,
        label: String,
        modifier: Modifier,
        leadingIcon: ImageVector?,
    ) {
        androidx.compose.material.Chip(onClick, modifier,
            leadingIcon = leadingIcon?.let { icon -> { androidx.compose.material.Icon(icon, null, Modifier.size(18.dp)) } },
        ) { androidx.compose.material.Text(label) }
    }

    @Composable
    override fun RenderCard(
        modifier: Modifier,
        containerColor: Color,
        content: @Composable ColumnScope.() -> Unit,
    ) {
        androidx.compose.material.Card(modifier = modifier,
            shape = RoundedCornerShape(AppUiTheme.shapes.card.radius), backgroundColor = containerColor,
            elevation = AppUiTheme.elevation.card) { androidx.compose.foundation.layout.Column(content = content) }
    }

    @Composable
    override fun RenderSurface(
        modifier: Modifier,
        shape: Shape?,
        color: Color,
        contentColor: Color,
        content: @Composable () -> Unit,
    ) {
        androidx.compose.material.Surface(modifier = modifier,
            shape = shape ?: RoundedCornerShape(AppUiTheme.shapes.section.radius),
            color = color, contentColor = contentColor, content = content)
    }

    @Composable
    override fun RenderAppPanel(
        modifier: Modifier,
        cornerRadius: Dp,
        color: Color,
        contentColor: Color,
        content: @Composable () -> Unit,
    ) {
        androidx.compose.material.Surface(modifier = modifier,
            shape = RoundedCornerShape(cornerRadius), color = color, contentColor = contentColor,
            elevation = AppUiTheme.elevation.section, content = content)
    }

    @Composable
    override fun RenderAppSectionSurface(
        role: AppSectionRole,
        modifier: Modifier,
        content: @Composable () -> Unit,
    ) {
        val warning = role == AppSectionRole.Warning
        androidx.compose.material.Surface(modifier = modifier,
            shape = RoundedCornerShape(AppUiTheme.shapes.section.radius),
            color = if (warning) AppUiTheme.palette.error else AppUiTheme.palette.secondarySurface,
            contentColor = if (warning) AppUiTheme.palette.onError else AppUiTheme.palette.foreground,
            elevation = AppUiTheme.elevation.section, content = content)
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
        androidx.compose.material.ListItem(
            modifier = (if (onClick != null) modifier.clickable(onClick = onClick) else modifier)
                .padding(horizontal = (AppUiTheme.spacing.contentInset - 16.dp).coerceAtLeast(0.dp)),
            icon = leading, trailing = trailing, singleLineSecondaryText = summaryMaxLines == 1,
            text = { androidx.compose.material.Text(title, style = AppUiTheme.textStyles.itemTitle,
                color = if (titleColor == Color.Unspecified) AppUiTheme.palette.foreground else titleColor,
                maxLines = titleMaxLines, overflow = TextOverflow.Ellipsis) },
            secondaryText = summary?.let { text -> { androidx.compose.material.Text(text,
                style = AppUiTheme.textStyles.body,
                color = if (summaryColor == Color.Unspecified) AppUiTheme.palette.muted else summaryColor,
                maxLines = summaryMaxLines, overflow = TextOverflow.Ellipsis) } },
        )
    }

    @Composable
    override fun RenderSectionHeading(title: String, modifier: Modifier) {
        FuyaoText(title,
            modifier.padding(horizontal = AppUiTheme.spacing.contentInset, vertical = AppSpacing.sm).semantics { heading() },
            style = AppUiTheme.textStyles.label, color = AppUiTheme.palette.muted)
    }

    @Composable
    override fun RenderTextFieldBody(
        value: String,
        onChange: (String) -> Unit,
        label: String,
        modifier: Modifier,
        materialIcon: ImageVector?,
    ) {
        androidx.compose.material.OutlinedTextField(
            value, onChange, modifier, label = { FuyaoText(label) }, singleLine = true)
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
        androidx.compose.material.Slider(value, onChange, control, enabled,
            valueRange = range, steps = steps, onValueChangeFinished = finish)
    }

    @Composable
    override fun RenderFloatingAction(label: String, onClick: () -> Unit) {
        androidx.compose.material.ExtendedFloatingActionButton(
            text = { androidx.compose.material.Text(label) }, onClick = onClick)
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
        val navigation: @Composable () -> Unit = {
            if (back != null) Box(backModifier) { FuyaoToolbarAction(AppSymbol.Back, stringResource(R.string.fuyao_back), back) }
        }
        androidx.compose.material.TopAppBar(
            title = { androidx.compose.material.Text(title, maxLines = 2) }, modifier = modifier,
            navigationIcon = if (back != null) navigation else null, actions = actions ?: {}, elevation = 0.dp)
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
        // The Material alert dialog has no dismiss-finished callback: the window
        // is removed the moment visible turns false, so notify once from an effect
        // after the recomposition that dropped it. The gate keeps a dialog that
        // was never shown silent.
        AfterDismiss(visible, onDismissFinished)
        if (visible) {
            // Dialogs render in their own window; see FuyaoBottomSheet for why the glass
            // backdrop is cleared here.
            OverlayContent {
                androidx.compose.material.AlertDialog(
                    onDismissRequest = onDismiss,
                    title = { androidx.compose.material.Text(title) },
                    text = { androidx.compose.material.Text(message) },
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(AppUiTheme.shapes.dialog.radius),
                    confirmButton = { androidx.compose.material.TextButton(onClick = onConfirm) { androidx.compose.material.Text(confirmText) } },
                    dismissButton = dismissText?.let { label -> { androidx.compose.material.TextButton(onClick = onDismiss) { androidx.compose.material.Text(label) } } },
                )
            }
        }
    }

    @Composable
    override fun RenderDropdownMenu(
        expanded: Boolean,
        onDismiss: () -> Unit,
        items: List<AppDropdownItem>,
    ) {
        OverlayContent {
            androidx.compose.material.DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
                items.forEach { item ->
                    androidx.compose.material.DropdownMenuItem(onClick = item.onClick, enabled = item.enabled) {
                        androidx.compose.material.Text(item.text, Modifier.weight(1f))
                        if (item.selected) androidx.compose.material.Icon(Icons.Outlined.Check, null)
                    }
                }
            }
        }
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
            androidx.compose.material.OutlinedTextField(
                value, onValueChange, Modifier.fillMaxWidth(), enabled = enabled, singleLine = single, maxLines = maxLines,
                keyboardOptions = keyboardOptions, keyboardActions = keyboardActions, isError = isError,
                label = label.takeIf(String::isNotBlank)?.let { { androidx.compose.material.Text(title) } },
                placeholder = placeholder?.let { { androidx.compose.material.Text(it) } }, trailingIcon = trailingIcon,
            )
            if (supportingText != null) FuyaoText(supportingText, Modifier.padding(top = 4.dp),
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
        FuyaoPreference(
            title = title,
            modifier = modifier.selectable(selected, role = Role.RadioButton, onClick = onSelect),
            summary = subtitle,
            titleMaxLines = titleMaxLines,
            summaryMaxLines = subtitleMaxLines,
            leading = leading,
            trailing = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    trailingAction?.invoke()
                    FuyaoRadioButton(selected, onClick = null)
                }
            },
        )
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
        ing.fuyaoskyrocket.ui.material2.RoundedModalSheet(
            visible, onDismiss, modifier, title, onDismissFinished, scrollable, content,
        )
    }

    @Composable
    override fun RenderNavigationBar(
        state: NavigationItems,
        modifier: Modifier,
        color: Color,
        divider: Boolean,
    ) {
        androidx.compose.material.BottomNavigation(
            windowInsets = WindowInsets.navigationBars.only(WindowInsetsSides.Bottom),
            backgroundColor = AppUiTheme.palette.surface, contentColor = AppUiTheme.palette.surfaceContent,
            elevation = AppUiTheme.elevation.toolbar,
        ) {
            state.ForItems { item, selected, click, mod, enabled ->
                BottomNavigationItem(selected, click, { FuyaoIcon(item.icon, null) },
                    modifier = mod, enabled = enabled, label = { androidx.compose.material.Text(item.label) },
                    selectedContentColor = AppUiTheme.palette.accent, unselectedContentColor = AppUiTheme.palette.muted)
            }
        }
    }

    @Composable
    override fun RenderNavigationRail(state: NavigationItems) {
        androidx.compose.material.NavigationRail(Modifier.safeDrawingPadding()) {
            state.ForItems { item, selected, click, mod, enabled ->
                androidx.compose.material.NavigationRailItem(selected, click, { FuyaoIcon(item.icon, null) },
                    modifier = mod, enabled = enabled, label = { FuyaoText(item.label) })
            }
        }
    }

    @Composable
    override fun RenderSnackbar(state: AppSnackbarHostState, modifier: Modifier) {
        val host = remember { androidx.compose.material.SnackbarHostState() }
        LaunchedEffect(state, host) { state.present { host.showSnackbar(it) } }
        androidx.compose.material.SnackbarHost(host, modifier)
    }

    @Composable
    override fun swatch(accent: Accent, selected: Accent): Color {
        val dark = !androidx.compose.material.MaterialTheme.colors.isLight
        return remember(accent, dark) { accent.roundedColors(dark).primary }
    }

    @Composable
    override fun IdentityHeader(app: Identity) {
        Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            app.Logo(72.dp)
            FuyaoText(app.name, style = AppUiTheme.textStyles.pageTitle, textAlign = TextAlign.Center)
            SelectionContainer { FuyaoText(app.version, color = AppUiTheme.palette.muted,
                style = AppUiTheme.textStyles.body.copy(fontFamily = FontFamily.Monospace)) }
            app.about.description?.let { FuyaoText(it, textAlign = TextAlign.Center) }
        }
        FuyaoDivider()
    }
}
