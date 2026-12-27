@file:OptIn(top.yukonga.miuix.kmp.interfaces.ExperimentalScrollBarApi::class)

package ing.fuyaoskyrocket.ui.component

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.*
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ing.fuyaoskyrocket.ui.*
import ing.fuyaoskyrocket.ui.R
import ing.fuyaoskyrocket.ui.app.*
import ing.fuyaoskyrocket.ui.eclair.*
import ing.fuyaoskyrocket.ui.legacy.*

internal object EclairRenderers : SkinRenderers {
    @Composable
    override fun renderIconButton(
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
        content: @Composable () -> Unit,
    ) {
        EclairButtonFrame(onClick, modifier, enabled) { content() }
    }

    @Composable
    override fun renderTextButton(
        text: String,
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
    ) {
        EclairButton(text, onClick, modifier, enabled)
    }

    @Composable
    override fun renderTonalButton(
        text: String,
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
    ) {
        EclairButton(text, onClick, modifier, enabled)
    }

    @Composable
    override fun renderThemeActionButton(
        text: String,
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
        outlined: Boolean,
        labelModifier: Modifier,
    ) {
        EclairButton(text, onClick, modifier, enabled, labelModifier = labelModifier)
    }

    @Composable
    override fun renderTonalIconButton(
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
        content: @Composable () -> Unit,
    ) {
        EclairButtonFrame(onClick, modifier, enabled) { content() }
    }

    @Composable
    override fun renderOutlinedIconButton(
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
        content: @Composable () -> Unit,
    ) {
        EclairButtonFrame(onClick, modifier, enabled) { content() }
    }

    @Composable
    override fun renderIcon(
        imageVector: ImageVector,
        contentDescription: String?,
        modifier: Modifier,
        tint: Color,
    ) {
        Image(imageVector, contentDescription, modifier, colorFilter = if (tint == Color.Unspecified) null else androidx.compose.ui.graphics.ColorFilter.tint(tint))
    }

    @Composable
    override fun renderAppSymbolIcon(
        symbol: AppSymbol,
        contentDescription: String?,
        modifier: Modifier,
        tint: Color,
    ) {
        EclairSymbolIcon(symbol, contentDescription, modifier)
    }

    @Composable
    override fun renderSwitch(
        checked: Boolean,
        onCheckedChange: ((Boolean) -> Unit)?,
        modifier: Modifier,
        enabled: Boolean,
    ) {
        EclairCheckbox(checked, onCheckedChange, modifier, enabled)
    }

    @Composable
    override fun renderCheckbox(
        checked: Boolean,
        onCheckedChange: ((Boolean) -> Unit)?,
        modifier: Modifier,
        enabled: Boolean,
    ) {
        EclairCheckbox(checked, onCheckedChange, modifier, enabled)
    }

    @Composable
    override fun renderRadioButton(
        selected: Boolean,
        onClick: (() -> Unit)?,
        modifier: Modifier,
        enabled: Boolean,
    ) {
        EclairRadioButton(selected, onClick, modifier, enabled)
    }

    @Composable
    override fun renderCircularProgress(modifier: Modifier, strokeWidth: androidx.compose.ui.unit.Dp?) {
        EclairProgress(modifier)
    }

    @Composable
    override fun renderLinearProgress(modifier: Modifier) {
        EclairProgress(modifier, horizontal = true)
    }

    @Composable
    override fun renderDivider(modifier: Modifier) {
        EclairDivider(modifier)
    }

    @Composable
    override fun renderSearchField(
        query: String,
        onQueryChange: (String) -> Unit,
        placeholder: String,
        resultsEmpty: Boolean,
        modifier: Modifier,
    ) {
        EclairSearchField(query, onQueryChange, placeholder, modifier)
    }

    @Composable
    override fun renderScrollBar(listState: LazyListState, modifier: Modifier) {
        ing.fuyaoskyrocket.ui.legacy.LegacyVerticalScrollBar(
            ing.fuyaoskyrocket.ui.eclair.rememberClassicDrawable(ing.fuyaoskyrocket.ui.R.drawable.eclair_scrollbar_handle_vertical),
            fadeDelayMillis = 300, fadeDurationMillis = 250, listState = listState, modifier = modifier,
        )
    }

    @Composable
    override fun renderToolbarAction(
        icon: ImageVector,
        contentDescription: String,
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
    ) {
        EclairToolbarButton(contentDescription, onClick, modifier, enabled)
    }

    @Composable
    override fun renderToolbarAction(
        symbol: AppSymbol,
        contentDescription: String,
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
    ) {
        EclairToolbarButton(contentDescription, onClick, modifier, enabled, symbol)
    }

    @Composable
    override fun renderFilterChip(
        selected: Boolean,
        onClick: () -> Unit,
        label: String,
        modifier: Modifier,
        leadingIcon: ImageVector?,
        widthSample: String?,
    ) {
        EclairButton(label, onClick, modifier.semantics { this.selected = selected })
    }

    @Composable
    override fun renderAssistChip(
        onClick: () -> Unit,
        label: String,
        modifier: Modifier,
        leadingIcon: ImageVector?,
    ) {
        EclairButton(label, onClick, modifier)
    }

    @Composable
    override fun renderCard(
        modifier: Modifier,
        containerColor: Color,
        content: @Composable ColumnScope.() -> Unit,
    ) {
        androidx.compose.foundation.layout.Column(modifier = modifier, content = content)
    }

    @Composable
    override fun renderSurface(
        modifier: Modifier,
        shape: Shape?,
        color: Color,
        contentColor: Color,
        content: @Composable () -> Unit,
    ) {
        Box(modifier = modifier, propagateMinConstraints = true) { content() }
    }

    @Composable
    override fun renderAppPanel(
        modifier: Modifier,
        cornerRadius: Dp,
        color: Color,
        contentColor: Color,
        content: @Composable () -> Unit,
    ) {
        Box(modifier = modifier, propagateMinConstraints = true) { content() }
    }

    @Composable
    override fun renderAppSectionSurface(
        role: AppSectionRole,
        modifier: Modifier,
        content: @Composable () -> Unit,
    ) {
        Box(modifier = modifier, propagateMinConstraints = true) { content() }
    }

    @Composable
    override fun renderPreference(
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
        EclairSettingsRow(title, modifier, summary, titleMaxLines, summaryMaxLines, titleColor, summaryColor, onClick, leading, trailing)
    }

    @Composable
    override fun renderSectionHeading(title: String, modifier: Modifier) {
        EclairCategory(title, modifier)
    }

    @Composable
    override fun renderSectionHeading(
        title: String,
        modifier: Modifier,
        trailing: @Composable RowScope.() -> Unit,
    ) {
        EclairCategory(title, modifier, trailing)
    }

    @Composable
    override fun renderDropdownButton(text: String, onClick: () -> Unit, modifier: Modifier) {
        EclairDropdownButton(text, onClick, modifier)
    }

    @Composable
    override fun renderTextFieldBody(
        value: String,
        onChange: (String) -> Unit,
        label: String,
        modifier: Modifier,
        materialIcon: ImageVector?,
    ) {
        EclairSearchField(value, onChange, label, modifier, ImeAction.Done)
    }

    @Composable
    override fun renderTopAppBar(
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
        EclairTitleBar(title, modifier, navigation, actions)
    }

    @Composable
    override fun renderSelectionBar(
        title: String,
        onClose: () -> Unit,
        actions: @Composable RowScope.() -> Unit,
    ) {
        val exit = stringResource(R.string.fuyao_close_selection)
        Column(Modifier.fillMaxWidth()
            .legacyBackground(rememberClassicDrawable(R.drawable.eclair_menu_background)).padding(4.dp)) {
            FuyaoText(title, Modifier.padding(horizontal = 6.dp), style = eclairTextStyle(14), color = Color.Black)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                EclairButton(exit, onClose)
                actions()
            }
        }
    }

    @Composable
    override fun renderDialog(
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
            EclairDialog(visible, onDismiss, { onDismissFinished() }) {
                EclairAlertContent(title, message, confirmText, onConfirm, dismissText, onDismiss)
            }
        }
    }

    @Composable
    override fun renderDropdownMenu(
        expanded: Boolean,
        onDismiss: () -> Unit,
        items: List<AppDropdownItem>,
    ) {
        OverlayContent { EclairMenu(expanded, onDismiss, items) }
    }

    @Composable
    override fun appContinuousRow(
        modifier: Modifier,
        state: LegacyControlState,
        interaction: androidx.compose.foundation.interaction.InteractionSource,
        activated: Boolean,
    ): Modifier {
        return with(modifier) {
            legacyBackground(rememberClassicDrawable(R.drawable.eclair_list_selector_background), state).eclairListDivider()
        }
    }

    @Composable
    override fun appListDivider(modifier: Modifier): Modifier {
        return with(modifier) {
            eclairListDivider()
        }
    }

    @Composable
    override fun appListContentInset(): androidx.compose.ui.unit.Dp {
        return AppUiTheme.metrics.listPreferredItemPaddingHorizontal
    }

    @Composable
    override fun renderChoiceRow(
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
        EclairChoiceRow(title, subtitle, selected, onSelect, modifier, leading, trailingAction, titleMaxLines, subtitleMaxLines)
    }

    @Composable
    override fun renderSheet(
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
            EclairDialog(visible, onDismiss, { if (!latestVisible) latestOnDismissFinished() }) {
                EclairChoiceContent(title) { content() }
            }
        }
    }

    @Composable
    override fun renderSnackbar(state: AppSnackbarHostState, modifier: Modifier) {
        val host = remember { ing.fuyaoskyrocket.ui.legacy.LegacyMessageQueue() }
        LaunchedEffect(state, host) { state.present { host.show(it) } }
        EclairToastHost(host, modifier)
    }

    @Composable
    override fun rowPrimary(state: LegacyControlState): Color {
        return eclairColor(
                if (LocalEclairColors.current.dark) R.color.eclair_primary_text_dark else R.color.eclair_primary_text_light, state,
            )
    }

    @Composable
    override fun rowSecondary(state: LegacyControlState): Color {
        return eclairColor(
                if (LocalEclairColors.current.dark) R.color.eclair_secondary_text_dark else R.color.eclair_secondary_text_light, state,
            )
    }
}
