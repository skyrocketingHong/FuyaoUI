@file:OptIn(top.yukonga.miuix.kmp.interfaces.ExperimentalScrollBarApi::class)

package ing.fuyaoskyrocket.ui.component

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.Close
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.*
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import ing.fuyaoskyrocket.ui.*
import ing.fuyaoskyrocket.ui.R
import ing.fuyaoskyrocket.ui.app.*
import ing.fuyaoskyrocket.ui.legacy.*
import ing.fuyaoskyrocket.ui.lollipop.*

internal object LollipopRenderers : SkinRenderers {
    @Composable
    override fun SwatchMark(symbol: AppSymbol, ink: Color) {
        CompositionLocalProvider(LocalLollipopContentColor provides ink) { AppSymbolIcon(symbol, null, tint = ink) }
    }

    @Composable
    override fun RenderIconButton(
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
        content: @Composable () -> Unit,
    ) {
        LollipopActionButton(onClick, modifier, enabled, content)
    }

    @Composable
    override fun RenderTextButton(
        text: String,
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
    ) {
        LollipopButton(text, onClick, modifier, enabled, borderless = true)
    }

    @Composable
    override fun RenderTonalButton(
        text: String,
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
    ) {
        LollipopButton(text, onClick, modifier, enabled)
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
        LollipopButton(text, onClick, modifier, enabled, labelModifier = labelModifier)
    }

    @Composable
    override fun RenderTonalIconButton(
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
        content: @Composable () -> Unit,
    ) {
        LollipopActionButton(onClick, modifier, enabled, content)
    }

    @Composable
    override fun RenderOutlinedIconButton(
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
        content: @Composable () -> Unit,
    ) {
        LollipopActionButton(onClick, modifier, enabled, content)
    }

    @Composable
    override fun RenderIcon(
        imageVector: ImageVector,
        contentDescription: String?,
        modifier: Modifier,
        tint: Color,
    ) {
        Image(imageVector, contentDescription, modifier, colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(tint.takeOrElse { LocalLollipopContentColor.current.takeOrElse { LocalLollipopColors.current.foreground } }))
    }

    @Composable
    override fun RenderAppSymbolIcon(
        symbol: AppSymbol,
        contentDescription: String?,
        modifier: Modifier,
        tint: Color,
    ) {
        LollipopSymbolIcon(symbol, contentDescription, modifier)
    }

    @Composable
    override fun RenderSwitch(
        checked: Boolean,
        onCheckedChange: ((Boolean) -> Unit)?,
        modifier: Modifier,
        enabled: Boolean,
    ) {
        LollipopSwitch(checked, onCheckedChange, modifier, enabled)
    }

    @Composable
    override fun RenderCheckbox(
        checked: Boolean,
        onCheckedChange: ((Boolean) -> Unit)?,
        modifier: Modifier,
        enabled: Boolean,
    ) {
        LollipopCheckbox(checked, onCheckedChange, modifier, enabled)
    }

    @Composable
    override fun RenderRadioButton(
        selected: Boolean,
        onClick: (() -> Unit)?,
        modifier: Modifier,
        enabled: Boolean,
    ) {
        LollipopRadioButton(selected, onClick, modifier, enabled)
    }

    @Composable
    override fun RenderCircularProgress(modifier: Modifier, strokeWidth: androidx.compose.ui.unit.Dp?) {
        LollipopProgress(modifier)
    }

    @Composable
    override fun RenderLinearProgress(modifier: Modifier) {
        LollipopProgress(modifier, horizontal = true)
    }

    @Composable
    override fun RenderDivider(modifier: Modifier) {
        LollipopDivider(modifier)
    }

    @Composable
    override fun RenderSearchField(
        query: String,
        onQueryChange: (String) -> Unit,
        placeholder: String,
        resultsEmpty: Boolean,
        modifier: Modifier,
    ) {
        LollipopSearchField(query, onQueryChange, placeholder, modifier)
    }

    @Composable
    override fun RenderScrollBar(listState: LazyListState, modifier: Modifier) {
        ing.fuyaoskyrocket.ui.lollipop.LollipopVerticalScrollBar(listState, modifier)
    }

    @Composable
    override fun RenderToolbarAction(
        icon: ImageVector,
        contentDescription: String,
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
    ) {
        LollipopActionButton(onClick, modifier, enabled) { FuyaoIcon(icon, contentDescription, Modifier.size(AppUiTheme.icons.actionSize)) }
    }

    @Composable
    override fun RenderToolbarAction(
        symbol: AppSymbol,
        contentDescription: String,
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
    ) {
        LollipopActionButton(onClick, modifier, enabled) { LollipopSymbolIcon(symbol, contentDescription) }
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
        LollipopDropdownButton(label, onClick, modifier)
    }

    @Composable
    override fun RenderAssistChip(
        onClick: () -> Unit,
        label: String,
        modifier: Modifier,
        leadingIcon: ImageVector?,
    ) {
        LollipopDropdownButton(label, onClick, modifier)
    }

    @Composable
    override fun RenderCard(
        modifier: Modifier,
        containerColor: Color,
        content: @Composable ColumnScope.() -> Unit,
    ) {
        LollipopSurface(modifier, containerColor, AppUiTheme.palette.surfaceContent, elevation = AppUiTheme.elevation.card) {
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
        LollipopSurface(modifier, color, contentColor, shape ?: RoundedCornerShape(AppUiTheme.shapes.card.radius), content = content)
    }

    @Composable
    override fun RenderAppPanel(
        modifier: Modifier,
        cornerRadius: Dp,
        color: Color,
        contentColor: Color,
        content: @Composable () -> Unit,
    ) {
        LollipopSurface(modifier, color, contentColor, RoundedCornerShape(cornerRadius), AppUiTheme.elevation.section, content)
    }

    @Composable
    override fun RenderAppSectionSurface(
        role: AppSectionRole,
        modifier: Modifier,
        content: @Composable () -> Unit,
    ) {
        val warning = role == AppSectionRole.Warning
        LollipopSurface(modifier, if (warning) AppUiTheme.palette.error else AppUiTheme.palette.secondarySurface,
            if (warning) AppUiTheme.palette.onError else AppUiTheme.palette.surfaceContent,
            shape = RoundedCornerShape(AppUiTheme.shapes.section.radius), elevation = AppUiTheme.elevation.section, content = content)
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
        LollipopSettingsRow(title, modifier, summary, titleMaxLines, summaryMaxLines, titleColor, summaryColor, onClick, leading, trailing)
    }

    @Composable
    override fun RenderSectionHeading(title: String, modifier: Modifier) {
        LollipopCategory(title, modifier)
    }

    @Composable
    override fun RenderDropdownButton(text: String, onClick: () -> Unit, modifier: Modifier) {
        LollipopDropdownButton(text, onClick, modifier)
    }

    @Composable
    override fun RenderTextFieldBody(
        value: String,
        onChange: (String) -> Unit,
        label: String,
        modifier: Modifier,
        materialIcon: ImageVector?,
    ) {
        LollipopSearchField(value, onChange, label, modifier, imeAction = ImeAction.Done)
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
        LollipopToolbar(modifier, { LollipopToolbarTitle(title) }, navigation, actions ?: {})
    }

    @Composable
    override fun RenderSelectionBar(
        title: String,
        onClose: () -> Unit,
        actions: @Composable RowScope.() -> Unit,
    ) {
        val exit = stringResource(R.string.fuyao_close_selection)
        LollipopToolbar(
            title = { LollipopToolbarTitle(title) },
            navigation = { FuyaoToolbarAction(AppSymbol.Close, exit, onClose) }, actions = actions)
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
        OverlayContent {
            LollipopDialog(visible, onDismiss, { onDismissFinished() }) {
                LollipopAlertContent(title, message, confirmText, onConfirm, dismissText, onDismiss)
            }
        }
    }

    @Composable
    override fun RenderDropdownMenu(
        expanded: Boolean,
        onDismiss: () -> Unit,
        items: List<AppDropdownItem>,
    ) {
        OverlayContent { LollipopMenu(expanded, onDismiss, items) }
    }

    @Composable
    override fun defaultInk(): Color {
        return LocalLollipopContentColor.current.takeOrElse { AppUiTheme.palette.foreground }
    }

    @Composable
    override fun Modifier.continuousSurface(
        state: LegacyControlState,
        interaction: androidx.compose.foundation.interaction.InteractionSource,
        activated: Boolean,
    ): Modifier {
        return run {
            val base = if (activated && state.activated) this.then(Modifier.background(AppUiTheme.palette.selected)) else this
            base.indication(interaction, LollipopRipple(LocalLollipopColors.current.ripple)).lollipopListDivider()
        }
    }

    @Composable
    override fun Modifier.listDivider(): Modifier {
        return lollipopListDivider()
    }

    @Composable
    override fun appListContentInset(): androidx.compose.ui.unit.Dp {
        return AppUiTheme.metrics.listPreferredItemPaddingHorizontal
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
        LollipopChoiceRow(title, subtitle, selected, onSelect, modifier, leading, trailingAction, titleMaxLines, subtitleMaxLines)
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
        val latestVisible by rememberUpdatedState(visible)
        val latestOnDismissFinished by rememberUpdatedState(onDismissFinished)
        OverlayContent {
            LollipopDialog(visible, onDismiss, { if (!latestVisible) latestOnDismissFinished() }) {
                LollipopChoiceContent(title) { content() }
            }
        }
    }

    @Composable
    override fun RenderSnackbar(state: AppSnackbarHostState, modifier: Modifier) {
        val host = remember { ing.fuyaoskyrocket.ui.legacy.LegacyMessageQueue() }
        LaunchedEffect(state, host) { state.present { host.show(it) } }
        LollipopToastHost(host, modifier)
    }

    @Composable
    override fun swatch(accent: Accent, selected: Accent): Color {
        return accent.materialTones()?.primary ?: colorResource(R.color.material_classic_primary)
    }

    @Composable
    override fun swatchShape(): Shape {
        return AppUiTheme.shapes.card.roundedShape()
    }
}
