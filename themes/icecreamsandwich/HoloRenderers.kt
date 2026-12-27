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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ing.fuyaoskyrocket.ui.*
import ing.fuyaoskyrocket.ui.R
import ing.fuyaoskyrocket.ui.app.*
import ing.fuyaoskyrocket.ui.holo.*
import ing.fuyaoskyrocket.ui.kitkat.KitKatChrome
import ing.fuyaoskyrocket.ui.legacy.*

internal object HoloRenderers : SkinRenderers {
    @Composable
    override fun pageSurface(): Modifier {
        val background = LocalHoloWindowBackground.current ?: return super.pageSurface()
        return Modifier.holoBackground(rememberLegacyDrawable(background))
    }

    @Composable
    override fun renderIconButton(
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
        content: @Composable () -> Unit,
    ) {
        HoloActionButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            glyph = content,
        )
    }

    @Composable
    override fun renderTextButton(
        text: String,
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
    ) {
        HoloBorderlessButton(
            text = text,
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            // The Small borderless variant is the dialog/button-bar text size.
            small = true,
        )
    }

    @Composable
    override fun renderTonalButton(
        text: String,
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
    ) {
        HoloButton(
            text = text,
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
        )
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
        HoloButton(text, onClick, modifier, enabled, labelModifier = labelModifier)
    }

    @Composable
    override fun renderTonalIconButton(
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
        content: @Composable () -> Unit,
    ) {
        HoloActionButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            glyph = content,
        )
    }

    @Composable
    override fun renderOutlinedIconButton(
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
        content: @Composable () -> Unit,
    ) {
        HoloActionButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            glyph = content,
        )
    }

    @Composable
    override fun renderIcon(
        imageVector: ImageVector,
        contentDescription: String?,
        modifier: Modifier,
        tint: Color,
    ) {
        Image(
            imageVector = imageVector,
            contentDescription = contentDescription,
            modifier = modifier,
            colorFilter = if (tint == Color.Unspecified) {
                null
            } else {
                androidx.compose.ui.graphics.ColorFilter.tint(
                    tint.takeOrElse { LocalHoloContentColor.current },
                )
            },
        )
    }

    @Composable
    override fun renderAppSymbolIcon(
        symbol: AppSymbol,
        contentDescription: String?,
        modifier: Modifier,
        tint: Color,
    ) {
        ing.fuyaoskyrocket.ui.holo.HoloSymbolIcon(
            symbol = symbol,
            contentDescription = contentDescription,
            modifier = modifier,
        )
    }

    @Composable
    override fun renderSwitch(
        checked: Boolean,
        onCheckedChange: ((Boolean) -> Unit)?,
        modifier: Modifier,
        enabled: Boolean,
    ) {
        HoloSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = modifier,
            enabled = enabled,
        )
    }

    @Composable
    override fun renderCheckbox(
        checked: Boolean,
        onCheckedChange: ((Boolean) -> Unit)?,
        modifier: Modifier,
        enabled: Boolean,
    ) {
        HoloCheckbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = modifier,
            enabled = enabled,
        )
    }

    @Composable
    override fun renderRadioButton(
        selected: Boolean,
        onClick: (() -> Unit)?,
        modifier: Modifier,
        enabled: Boolean,
    ) {
        HoloRadioButton(
            selected = selected,
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
        )
    }

    @Composable
    override fun renderCircularProgress(modifier: Modifier, strokeWidth: androidx.compose.ui.unit.Dp?) {
        HoloCircularProgress(modifier = modifier)
    }

    @Composable
    override fun renderLinearProgress(modifier: Modifier) {
        HoloLinearIndeterminateProgress(modifier = modifier)
    }

    @Composable
    override fun renderText(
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
        HoloText(
            text = text,
            modifier = modifier,
            style = style,
            color = color,
            maxLines = maxLines,
            overflow = overflow,
            textAlign = textAlign,
            fontWeight = fontWeight,
            softWrap = softWrap,
        )
    }

    @Composable
    override fun renderText(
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
        HoloText(
            text = text,
            modifier = modifier,
            style = style,
            color = color,
            maxLines = maxLines,
            overflow = overflow,
            textAlign = textAlign,
            fontWeight = fontWeight,
            softWrap = softWrap,
        )
    }

    @Composable
    override fun renderDivider(modifier: Modifier) {
        HoloDivider(modifier)
    }

    @Composable
    override fun renderSearchField(
        query: String,
        onQueryChange: (String) -> Unit,
        placeholder: String,
        resultsEmpty: Boolean,
        modifier: Modifier,
    ) {
        HoloSearchTextField(
            value = query,
            onValueChange = onQueryChange,
            hint = placeholder,
            modifier = modifier,
        )
    }

    @Composable
    override fun renderScrollBar(listState: LazyListState, modifier: Modifier) {
        ing.fuyaoskyrocket.ui.holo.HoloVerticalScrollBar(
                listState = listState,
                modifier = modifier,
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
        // Business imagery only: framework glyphs come through the symbol
            // overload so the era bitmaps render instead of a modern vector.
            ing.fuyaoskyrocket.ui.holo.HoloActionButton(
                onClick = onClick,
                modifier = modifier,
                enabled = enabled,
            ) {
                FuyaoIcon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    modifier = Modifier.size(AppUiTheme.icons.actionSize),
                )
            }
    }

    @Composable
    override fun renderToolbarAction(
        symbol: AppSymbol,
        contentDescription: String,
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
    ) {
        ing.fuyaoskyrocket.ui.holo.HoloActionButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
        ) {
            ing.fuyaoskyrocket.ui.holo.HoloSymbolIcon(
                symbol = symbol,
                contentDescription = contentDescription,
            )
        }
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
        // Holo has no chip control (round-9 C10): the label renders as a
        // borderless ICS text action with the selection state on semantics
        // only; real filter surfaces use the Holo spinner menu (042/044), whose
        // checked marks come from the era radio/checkbox assets.
        androidx.compose.foundation.layout.Box(
            modifier = modifier.semantics { this.selected = selected },
        ) {
            ing.fuyaoskyrocket.ui.holo.HoloBorderlessButton(
                text = label,
                onClick = onClick,
                small = true,
            )
        }
    }

    @Composable
    override fun renderAssistChip(
        onClick: () -> Unit,
        label: String,
        modifier: Modifier,
        leadingIcon: ImageVector?,
    ) {
        ing.fuyaoskyrocket.ui.holo.HoloBorderlessButton(
            text = label,
            onClick = onClick,
            small = true,
            modifier = modifier,
        )
    }

    @Composable
    override fun renderCard(
        modifier: Modifier,
        containerColor: Color,
        content: @Composable ColumnScope.() -> Unit,
    ) {
        HoloCard(modifier = modifier, containerColor = containerColor, content = content)
    }

    @Composable
    override fun renderSurface(
        modifier: Modifier,
        shape: Shape?,
        color: Color,
        contentColor: Color,
        content: @Composable () -> Unit,
    ) {
        HoloSurface(modifier = modifier, color = color, content = content)
    }

    @Composable
    override fun renderAppPanel(
        modifier: Modifier,
        cornerRadius: Dp,
        color: Color,
        contentColor: Color,
        content: @Composable () -> Unit,
    ) {
        HoloSurface(modifier = modifier, color = color, content = content)
    }

    @Composable
    override fun renderAppSectionSurface(
        role: AppSectionRole,
        modifier: Modifier,
        content: @Composable () -> Unit,
    ) {
        HoloSectionSurface(role = role, modifier = modifier, content = content)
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
        HoloSettingsRow(
            title = title,
            modifier = modifier,
            summary = summary,
            titleMaxLines = titleMaxLines,
            summaryMaxLines = summaryMaxLines,
            titleColor = titleColor,
            summaryColor = summaryColor,
            onClick = onClick,
            leading = leading,
            trailing = trailing,
        )
    }

    @Composable
    override fun renderSectionHeading(title: String, modifier: Modifier) {
        HoloPreferenceCategory(title, modifier)
    }

    @Composable
    override fun renderSectionHeading(
        title: String,
        modifier: Modifier,
        trailing: @Composable RowScope.() -> Unit,
    ) {
        HoloPreferenceCategory(title, modifier, trailing)
    }

    @Composable
    override fun renderDropdownButton(text: String, onClick: () -> Unit, modifier: Modifier) {
        HoloDropdownButton(text, onClick, modifier)
    }

    @Composable
    override fun renderTextFieldBody(
        value: String,
        onChange: (String) -> Unit,
        label: String,
        modifier: Modifier,
        materialIcon: ImageVector?,
    ) {
        HoloTextField(value, onChange, modifier, hintText = label,
            fieldDescription = label, imeAction = ImeAction.Done)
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
        KitKatChrome {
            HoloActionBar(modifier, navigation, actions) { HoloActionBarTitle(title) }
        }
    }

    @Composable
    override fun renderSelectionBar(
        title: String,
        onClose: () -> Unit,
        actions: @Composable RowScope.() -> Unit,
    ) {
        val exit = stringResource(R.string.fuyao_close_selection)
        KitKatChrome {
            Row(Modifier.fillMaxWidth()
                .heightIn(min = maxOf(48.dp, LocalHoloMetrics.current.actionBarHeight))
                .holoBackground(rememberHoloDrawable(HoloAsset.CabBackground)),
                verticalAlignment = Alignment.CenterVertically) {
                HoloActionButton(onClose) { HoloAssetIcon(HoloAsset.CabClose, exit) }
                HoloText(title, Modifier.weight(1f).padding(start = 4.dp),
                    style = AppUiTheme.textStyles.pageTitle, color = LocalHoloTextColors.current.primary)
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
        if (AppUiTheme.policy.picker == ing.fuyaoskyrocket.ui.AppPickerPresentation.HoneycombDialog) {
            OverlayContent {
                HoloDialog(visible, onDismiss, { onDismissFinished() }) {
                    ing.fuyaoskyrocket.ui.honeycomb.HoneycombAlertContent(
                        title, message, confirmText, onConfirm, dismissText, onDismiss,
                    )
                }
            }
            return
        }
        // The era alert: floating dialog frame, 2dp title divider, divided
        // button bar (negative left / positive right); outside/back only
        // request dismissal, the finished callback fires once after the exit.
        OverlayContent {
            HoloDialog(
                visible = visible,
                onDismiss = onDismiss,
                onDismissFinished = {
                    onDismissFinished()
                },
            ) {
                HoloAlertScaffold(
                    title = title,
                    message = message,
                    confirmText = confirmText,
                    onConfirm = onConfirm,
                    dismissText = dismissText,
                    onDismiss = onDismiss,
                )
            }
        }
    }

    @Composable
    override fun renderDropdownMenu(
        expanded: Boolean,
        onDismiss: () -> Unit,
        items: List<AppDropdownItem>,
    ) {
        OverlayContent {
            HoloMenu(
                expanded = expanded,
                onDismiss = onDismiss,
                items = items.map { item ->
                    HoloMenuItem(
                        text = item.text,
                        selected = item.selected,
                        enabled = item.enabled,
                        onClick = item.onClick,
                    )
                },
            )
        }
    }

    @Composable
    override fun appContinuousRow(
        modifier: Modifier,
        state: LegacyControlState,
        interaction: androidx.compose.foundation.interaction.InteractionSource,
        activated: Boolean,
    ): Modifier {
        return with(modifier) {
            val base = if (activated) holoBackground(rememberHoloDrawable(HoloAsset.ActivatedBackground), state) else this
            base.holoBackground(rememberHoloDrawable(HoloAsset.ItemBackground), state).holoListDivider()
        }
    }

    @Composable
    override fun appListDivider(modifier: Modifier): Modifier {
        return with(modifier) {
            holoListDivider()
        }
    }

    @Composable
    override fun appListContentInset(): androidx.compose.ui.unit.Dp {
        return LocalHoloListPadding.current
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
        HoloChoiceRow(
            title = title,
            subtitle = subtitle,
            selected = selected,
            onSelect = onSelect,
            modifier = modifier,
            leading = leading,
            trailingAction = trailingAction,
            contentPadding = PaddingValues(horizontal = LocalHoloListPadding.current),
            titleMaxLines = titleMaxLines,
            subtitleMaxLines = subtitleMaxLines,
        )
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
        if (AppUiTheme.motion.picker == AppPickerPresentation.HoneycombDialog) {
            OverlayContent {
                HoloDialog(visible, onDismiss, { if (!latestVisible) latestOnDismissFinished() }) {
                    ing.fuyaoskyrocket.ui.honeycomb.HoneycombChoiceContent(title) { content() }
                }
            }
            return
        }
        // The era presentation of every catalog picker (round-9 043 §三): a
        // floating list dialog — no drag handle, no rounded bottom sheet. The
        // public contract (visible/onDismiss/onDismissFinished) is unchanged;
        // content lists scroll inside the capped window.
        OverlayContent {
            HoloDialog(
                visible = visible,
                onDismiss = onDismiss,
                onDismissFinished = {
                    if (!latestVisible) latestOnDismissFinished()
                },
            ) {
                HoloChoiceDialogContent(title = title) {
                    content()
                }
            }
        }
    }

    @Composable
    override fun renderSnackbar(state: AppSnackbarHostState, modifier: Modifier) {
        val host = remember { HoloToastQueue() }
        LaunchedEffect(state, host) { state.present { host.show(it) } }
        HoloToastHost(host, modifier)
    }
}
