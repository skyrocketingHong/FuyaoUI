@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package ing.fuyaoskyrocket.ui.component

import androidx.compose.foundation.*
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.twotone.GridView
import androidx.compose.material.icons.twotone.FontDownload
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.twotone.ColorLens
import androidx.compose.material.icons.twotone.Info
import androidx.compose.material3.*
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import androidx.navigationevent.NavigationEventDispatcherOwner
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import androidx.navigationevent.findViewTreeNavigationEventDispatcherOwner
import ing.fuyaoskyrocket.ui.*
import ing.fuyaoskyrocket.ui.R
import ing.fuyaoskyrocket.ui.app.*
import ing.fuyaoskyrocket.ui.legacy.*
import ing.fuyaoskyrocket.ui.material.*
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.layout.BottomSheetDefaults

internal fun defaultVector(symbol: AppSymbol) = symbol.materialSymbolVector()

internal object Material3Renderers : SkinRenderers {
    @Composable
    override fun errorInk() = androidx.compose.material3.MaterialTheme.colorScheme.error

    @Composable
    override fun sectionGap() = ListItemDefaults.SegmentedGap

    @Composable
    override fun ForwardIcon() = MaterialForwardIcon()

    @Composable
    override fun choiceInset() = ChoiceSheetOuterInset +
        ListItemDefaults.ContentPadding.calculateStartPadding(LocalLayoutDirection.current)

    @Composable
    override fun dockSurface() = MaterialTheme.colorScheme.surfaceContainer

    @Composable
    override fun Modifier.settingsSurface() = settingSurface()

    @Composable
    override fun DirectoryFrame(index: Int, count: Int, modifier: Modifier, content: @Composable () -> Unit) {
        if (AppUiTheme.capabilities.cards) {
            CompositionLocalProvider(LocalMaterialGroup provides true) {
                DirectorySurface(index, count, modifier, 16.dp, ListItemDefaults.SegmentedGap, Color.Transparent, content)
            }
        } else Box(modifier) { content() }
    }

    @Composable
    override fun SelectableRow(item: AppEntry, index: Int, count: Int, checked: Boolean, change: (Boolean) -> Unit) {
        MaterialDirectoryRow(item.title, item.summary, item.enabled, index, count, item.materialIcon, checked) {
            change(!checked)
        }
    }

    @Composable
    override fun RenderIconButton(
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
        content: @Composable () -> Unit,
    ) {
        if (AppUiTheme.motion.feedback == ing.fuyaoskyrocket.ui.TouchFeedback.ShapeMorph) {
            ExpressiveIconButton(onClick, modifier, enabled, content)
        } else androidx.compose.material3.IconButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            content = content,
        )
    }

    @Composable
    override fun RenderTextButton(
        text: String,
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
    ) {
        if (AppUiTheme.motion.feedback == ing.fuyaoskyrocket.ui.TouchFeedback.ShapeMorph) {
            ExpressiveButton(text, onClick, modifier, enabled, ExpressiveButtonKind.Text)
        } else androidx.compose.material3.TextButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
        ) {
            Text(text = text, textAlign = TextAlign.Center)
        }
    }

    @Composable
    override fun RenderTonalButton(
        text: String,
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
    ) {
        if (AppUiTheme.motion.feedback == ing.fuyaoskyrocket.ui.TouchFeedback.ShapeMorph) {
            ExpressiveButton(text, onClick, modifier, enabled, ExpressiveButtonKind.Tonal)
        } else androidx.compose.material3.FilledTonalButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
        ) {
            Text(text = text, textAlign = TextAlign.Center)
        }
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
        if (AppUiTheme.motion.feedback == ing.fuyaoskyrocket.ui.TouchFeedback.ShapeMorph) {
            ExpressiveButton(
                text, onClick, modifier, enabled,
                if (outlined) ExpressiveButtonKind.Outlined else ExpressiveButtonKind.Filled,
                labelModifier,
            )
        } else if (outlined) {
            androidx.compose.material3.OutlinedButton(onClick, modifier, enabled) {
                Text(text, modifier = labelModifier, textAlign = TextAlign.Center)
            }
        } else {
            androidx.compose.material3.Button(onClick, modifier, enabled) {
                Text(text, modifier = labelModifier, textAlign = TextAlign.Center)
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
        androidx.compose.material3.FilledTonalIconButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            content = content,
        )
    }

    @Composable
    override fun RenderOutlinedIconButton(
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
        content: @Composable () -> Unit,
    ) {
        androidx.compose.material3.OutlinedIconButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            content = content,
        )
    }

    @Composable
    override fun RenderIcon(
        imageVector: ImageVector,
        contentDescription: String?,
        modifier: Modifier,
        tint: Color,
    ) {
        if (tint == Color.Unspecified) {
            androidx.compose.material3.Icon(
                imageVector = imageVector,
                contentDescription = contentDescription,
                modifier = modifier,
            )
        } else {
            androidx.compose.material3.Icon(
                imageVector = imageVector,
                contentDescription = contentDescription,
                modifier = modifier,
                tint = tint,
            )
        }
    }

    @Composable
    override fun RenderAppSymbolIcon(
        symbol: AppSymbol,
        contentDescription: String?,
        modifier: Modifier,
        tint: Color,
    ) {
        if (tint == Color.Unspecified) {
            androidx.compose.material3.Icon(
                imageVector = symbol.materialSymbolVector(),
                contentDescription = contentDescription,
                modifier = modifier.size(24.dp),
            )
        } else {
            androidx.compose.material3.Icon(
                imageVector = symbol.materialSymbolVector(),
                contentDescription = contentDescription,
                modifier = modifier.size(24.dp),
                tint = tint,
            )
        }
    }

    @Composable
    override fun RenderSwitch(
        checked: Boolean,
        onCheckedChange: ((Boolean) -> Unit)?,
        modifier: Modifier,
        enabled: Boolean,
    ) {
        ing.fuyaoskyrocket.ui.material.DraggableMaterialSwitch(
            checked, onCheckedChange, modifier, enabled,
        )
    }

    @Composable
    override fun RenderCheckbox(
        checked: Boolean,
        onCheckedChange: ((Boolean) -> Unit)?,
        modifier: Modifier,
        enabled: Boolean,
    ) {
        androidx.compose.material3.Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = modifier,
            enabled = enabled,
        )
    }

    @Composable
    override fun RenderRadioButton(
        selected: Boolean,
        onClick: (() -> Unit)?,
        modifier: Modifier,
        enabled: Boolean,
    ) {
        androidx.compose.material3.RadioButton(
            selected = selected,
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
        )
    }

    @Composable
    override fun RenderCircularProgress(modifier: Modifier, strokeWidth: androidx.compose.ui.unit.Dp?) {
        if (AppUiTheme.motion.feedback == ing.fuyaoskyrocket.ui.TouchFeedback.ShapeMorph) {
                androidx.compose.material3.LoadingIndicator(modifier = modifier)
            } else if (strokeWidth != null) {
                androidx.compose.material3.CircularProgressIndicator(
                    modifier = modifier,
                    strokeWidth = strokeWidth,
                )
            } else {
                androidx.compose.material3.CircularProgressIndicator(modifier = modifier)
            }
    }

    @Composable
    override fun RenderLinearProgress(modifier: Modifier) {
        androidx.compose.material3.LinearProgressIndicator(modifier = modifier)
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
        MaterialText(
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
        MaterialText(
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
    override fun RenderDivider(modifier: Modifier) {
        MaterialDivider(modifier)
    }

    @Composable
    override fun RenderSearchField(
        query: String,
        onQueryChange: (String) -> Unit,
        placeholder: String,
        resultsEmpty: Boolean,
        modifier: Modifier,
    ) {
        val input = remember { MutableInteractionSource() }
        SearchBar(
            inputField = {
                SearchBarDefaults.InputField(
                    query = query,
                    onQueryChange = onQueryChange,
                    onSearch = { onQueryChange(it) },
                    expanded = false,
                    onExpandedChange = {},
                    enabled = true,
                    placeholder = { Text(placeholder) },
                    interactionSource = input,
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null,
                            modifier = Modifier.searchResultFeedback(query, resultsEmpty, input))
                    },
                    trailingIcon = {
                        MaterialSearchClearAction(query, onQueryChange)
                    },
                )
            },
            expanded = false,
            onExpandedChange = {},
            // Scaffold and TopAppBar own the system inset; applying it again here
            // recreates the empty strip that used to appear above the search field.
            windowInsets = WindowInsets(0, 0, 0, 0),
            modifier = modifier,
        ) {}
    }

    @Composable
    override fun RenderRefresh(
        isRefreshing: Boolean,
        onRefresh: () -> Unit,
        modifier: Modifier,
        content: @Composable () -> Unit,
    ) {
        androidx.compose.material3.pulltorefresh.PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = modifier,
        ) {
            content()
        }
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
        androidx.compose.material3.FilterChip(
            selected = selected,
            onClick = onClick,
            label = {
                val style = androidx.compose.material3.LocalTextStyle.current.withTabularDigits(widthSample)
                Text(label, modifier = filterLabelWidth(widthSample, style), style = style)
            },
            leadingIcon = if (leadingIcon != null) {
                {
                    androidx.compose.material3.Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp).drawFilterIndicator(selected),
                    )
                }
            } else {
                null
            },
            modifier = modifier,
        )
    }

    @Composable
    override fun RenderAssistChip(
        onClick: () -> Unit,
        label: String,
        modifier: Modifier,
        leadingIcon: ImageVector?,
    ) {
        androidx.compose.material3.AssistChip(
            onClick = onClick,
            label = { Text(label) },
            leadingIcon = if (leadingIcon != null) {
                {
                    androidx.compose.material3.Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                }
            } else {
                null
            },
            modifier = modifier,
        )
    }

    @Composable
    override fun RenderCard(
        modifier: Modifier,
        containerColor: Color,
        content: @Composable ColumnScope.() -> Unit,
    ) {
        androidx.compose.material3.Card(
            modifier = modifier,
            shape = RoundedCornerShape(AppUiTheme.shapes.card.radius),
            colors = androidx.compose.material3.CardDefaults.cardColors(
                containerColor = containerColor,
            ),
            content = content,
        )
    }

    @Composable
    override fun RenderSurface(
        modifier: Modifier,
        shape: Shape?,
        color: Color,
        contentColor: Color,
        content: @Composable () -> Unit,
    ) {
        androidx.compose.material3.Surface(
            modifier = modifier,
            shape = shape ?: RoundedCornerShape(AppUiTheme.shapes.card.radius),
            color = color,
            contentColor = contentColor,
            content = content,
        )
    }

    @Composable
    override fun RenderAppPanel(
        modifier: Modifier,
        cornerRadius: Dp,
        color: Color,
        contentColor: Color,
        content: @Composable () -> Unit,
    ) {
        androidx.compose.material3.Surface(
            modifier = modifier,
            shape = RoundedCornerShape(cornerRadius),
            color = color,
            contentColor = contentColor,
        ) {
            content()
        }
    }

    @Composable
    override fun RenderAppSectionSurface(
        role: AppSectionRole,
        modifier: Modifier,
        content: @Composable () -> Unit,
    ) {
        val scheme = androidx.compose.material3.MaterialTheme.colorScheme
        val (container, contentColor) = when (role) {
            AppSectionRole.Group -> scheme.surfaceContainerLow to scheme.onSurface
            AppSectionRole.Info -> scheme.surfaceContainer to scheme.onSurface
            AppSectionRole.Warning -> scheme.errorContainer to scheme.onErrorContainer
        }
        androidx.compose.material3.Surface(
            modifier = modifier,
            shape = RoundedCornerShape(AppComponentDefaults.sectionCornerRadius),
            color = container,
            contentColor = contentColor,
        ) {
            content()
        }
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
        MaterialPreference(title, modifier, summary, titleMaxLines, summaryMaxLines, titleColor, summaryColor,
            onClick, leading, trailing)
    }

    @Composable
    override fun RenderSectionHeading(title: String, modifier: Modifier) {
        androidx.compose.material3.Text(title,
            modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 10.dp).semantics { heading() },
            style = androidx.compose.material3.MaterialTheme.typography.titleSmall,
            color = androidx.compose.material3.MaterialTheme.colorScheme.primary)
    }

    @Composable
    override fun RenderSettingsGroup(
        title: String,
        modifier: Modifier,
        content: @Composable ColumnScope.() -> Unit,
    ) {
        MaterialSettingsGroup(title, modifier, content)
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
        MaterialSwitchRow(title, checked, onChange, modifier, summary, enabled, materialIcon)
    }

    @Composable
    override fun RenderNavigationPreference(
        title: String,
        onOpen: () -> Unit,
        summary: String?,
        materialIcon: ImageVector?,
    ) {
        MaterialPreference(title, summary = summary, onClick = onOpen, leading = materialLeading(materialIcon),
            trailing = { MaterialForwardIcon() })
    }

    @Composable
    override fun RenderTextFieldBody(
        value: String,
        onChange: (String) -> Unit,
        label: String,
        modifier: Modifier,
        materialIcon: ImageVector?,
    ) {
        androidx.compose.material3.OutlinedTextField(
            value, onChange, modifier, label = { Text(label) },
            leadingIcon = materialLeading(materialIcon), singleLine = true)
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
        androidx.compose.material3.OutlinedTextField(
            state = state, modifier = modifier, enabled = enabled, readOnly = readOnly, textStyle = ink,
            label = if (label.isEmpty()) null else ({ Text(label) }),
            keyboardOptions = keyboardOptions, onKeyboardAction = onKeyboardAction, lineLimits = lineLimits,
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
        val state = androidx.compose.material3.rememberSliderState(value, steps, range)
        state.value = value
        androidx.compose.material3.Slider(state, onChange, control, enabled, onValueChangeFinished = finish)
    }

    @Composable
    override fun RenderFloatingAction(label: String, onClick: () -> Unit) {
        ExtendedFloatingActionButton(onClick) { Text(label) }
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
        MaterialDirectoryRow(title, value, enabled, groupIndex, groupSize, materialIcon, null, onClick)
    }

    @Composable
    override fun RenderTooltip(label: String, content: @Composable () -> Unit) {
        TooltipBox(TooltipDefaults.rememberPlainTooltipPositionProvider(),
            tooltip = { PlainTooltip { Text(label) } }, state = rememberTooltipState(), content = content)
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
            if (back != null) Box(backModifier) { MaterialBackButton(back) }
        }
        androidx.compose.material3.TopAppBar(
            title = { androidx.compose.material3.Text(title, modifier = titleModifier, maxLines = 2) }, modifier = modifier,
            navigationIcon = navigation, actions = actions ?: {}, windowInsets = WindowInsets(0),
            expandedHeight = if (back == null) 48.dp else 56.dp,
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent))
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
        AfterDismiss(show, onDismissFinished)
        if (show) androidx.compose.material3.BasicAlertDialog(onDismissRequest = onDismissRequest) {
            OverlayContent {
                androidx.compose.material3.Surface(
                    shape = androidx.compose.material3.MaterialTheme.shapes.extraLarge,
                    color = androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Column(Modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        if (title != null) FuyaoText(title, style = androidx.compose.material3.MaterialTheme.typography.headlineSmall)
                        if (summary != null) FuyaoText(summary, color = AppUiTheme.palette.muted)
                        content()
                    }
                }
            }
        }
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
                AlertDialog(
                    title = { Text(text = title) },
                    text = { Text(text = message) },
                    onDismissRequest = onDismiss,
                    confirmButton = {
                        androidx.compose.material3.TextButton(onClick = onConfirm) {
                            Text(text = confirmText)
                        }
                    },
                    dismissButton = dismissText?.let { label ->
                        {
                            androidx.compose.material3.TextButton(onClick = onDismiss) {
                                Text(text = label)
                            }
                        }
                    },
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
            androidx.compose.material3.DropdownMenu(
                expanded = expanded,
                onDismissRequest = onDismiss,
            ) {
                items.forEach { item ->
                    androidx.compose.material3.DropdownMenuItem(
                        text = { Text(text = item.text) },
                        onClick = item.onClick,
                        enabled = item.enabled,
                        trailingIcon = if (item.selected) {
                            {
                                androidx.compose.material3.Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = null,
                                )
                            }
                        } else {
                            null
                        },
                    )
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
        androidx.compose.material3.OutlinedTextField(
            value, onValueChange, modifier, enabled = enabled, singleLine = single, maxLines = maxLines,
            keyboardOptions = keyboardOptions, keyboardActions = keyboardActions, isError = isError,
            label = label.takeIf(String::isNotBlank)?.let { { androidx.compose.material3.Text(it) } },
            placeholder = placeholder?.let { { androidx.compose.material3.Text(it) } },
            suffix = suffix?.let { { androidx.compose.material3.Text(it) } },
            supportingText = supportingText?.let { { androidx.compose.material3.Text(it) } },
            trailingIcon = trailingIcon,
        )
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
        if (LocalMaterialGroup.current && trailingAction == null) {
            MaterialRadioRow(title, selected, onSelect, modifier, subtitle, leading, titleMaxLines, subtitleMaxLines)
            return
        }
        val palette = AppUiTheme.palette
        val containerColor = if (selected) {
            palette.selected
        } else {
            Color.Transparent
        }
        val contentColor = if (selected) {
            palette.onSelected
        } else {
            palette.surfaceContent
        }
        val subtitleColor = if (selected) {
            palette.onSelected
        } else {
            palette.muted
        }
        // Selection and press feedback use the same boundary in both states.
        val rowShape = AppComponentDefaults.rowShape

        Box(
            modifier = modifier
                .fillMaxWidth()
                .clip(rowShape)
                .background(containerColor)
                .animateLayoutSize()
                .selectable(
                    selected = selected,
                    role = Role.RadioButton,
                    onClick = onSelect,
                ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = if (subtitle == null) 52.dp else AppLayout.localeChoiceRowMinHeight)
                    .padding(contentPadding),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (leading != null) {
                    Box(
                        modifier = Modifier.size(AppLayout.localeBadgeSize),
                        contentAlignment = Alignment.Center,
                    ) {
                        leading()
                    }
                    Spacer(Modifier.width(AppSpacing.md))
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.xs),
                ) {
                    FuyaoText(
                        text = title,
                        style = AppComponentDefaults.titleStyle(),
                        color = contentColor,
                        maxLines = titleMaxLines,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (subtitle != null) {
                        FuyaoText(
                            text = subtitle,
                            style = AppComponentDefaults.metadataStyle(),
                            color = subtitleColor,
                            maxLines = subtitleMaxLines,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                ChoiceTrailingSlots(selected, trailingAction, gap = AppSpacing.md)
            }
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
        val latestVisible by rememberUpdatedState(visible)
        val latestOnDismissFinished by rememberUpdatedState(onDismissFinished)
        // mounted=false: the Material sheet window is not composed at all.
        // visible=false with mounted=true: the native sheet plays its exit.
        var mounted by remember { mutableStateOf(false) }
        // A fresh mount is auto-shown by ModalBottomSheet itself once its anchors
        // exist; track it so the coordinator does not stack a competing show job.
        var justMounted by remember { mutableStateOf(false) }
        val sheetState = androidx.compose.material3.rememberModalBottomSheetState(
            skipPartiallyExpanded = true,
        )
        // Drives the sheet towards the requested visibility. This job may be
        // cancelled when a native dismiss path (scrim tap, swipe, back) or a user
        // drag takes over the sheet state's drag mutex; releasing the window is
        // owned by the observer below, which survives that cancellation.
        LaunchedEffect(visible, mounted) {
            when {
                !mounted -> {
                    if (visible) {
                        justMounted = true
                        mounted = true
                    }
                }
                visible -> {
                    if (justMounted) {
                        justMounted = false
                    } else {
                        // A reopen after a dismiss: the native auto-show effect has
                        // already run for this mount and will not fire again.
                        sheetState.show()
                    }
                }
                else -> {
                    justMounted = false
                    sheetState.hide()
                }
            }
        }
        // Releases the window exactly once after the sheet settles hidden while
        // unwanted, regardless of which coroutine animated it there.
        LaunchedEffect(mounted) {
            if (!mounted) return@LaunchedEffect
            snapshotFlow {
                SheetSettlePhase(
                    hidden = sheetState.currentValue == SheetValue.Hidden,
                    animating = sheetState.isAnimationRunning,
                    wanted = latestVisible,
                )
            }.collect { phase ->
                if (!phase.wanted && !phase.animating) {
                    if (phase.hidden) {
                        if (!latestVisible) {
                            mounted = false
                            latestOnDismissFinished()
                        }
                    } else {
                        // Settled expanded although the parent asked to close (a
                        // gesture took over mid-exit): honour the parent's intent.
                        launch { sheetState.hide() }
                    }
                }
            }
        }
        if (mounted) {
            // A scoped page dispatcher survives across the dialog composition. Bind the
            // whole Material sheet (including its predictive handler) to its own window.
            var dialogOwner by remember { mutableStateOf<NavigationEventDispatcherOwner?>(null) }
            val dispatcher = dialogOwner?.let { arrayOf(LocalNavigationEventDispatcherOwner provides it) }
                ?: emptyArray()
            CompositionLocalProvider(*dispatcher) {
                androidx.compose.material3.ModalBottomSheet(
                    onDismissRequest = onDismiss,
                    modifier = modifier,
                    sheetState = sheetState,
                    contentWindowInsets = {
                        if (scrollable) WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                        else androidx.compose.material3.BottomSheetDefaults.modalWindowInsets
                    },
                ) {
                    val owner = LocalView.current.findViewTreeNavigationEventDispatcherOwner()
                    if (owner != null && owner !== LocalNavigationEventDispatcherOwner.current) {
                        SideEffect { dialogOwner = owner }
                    }
                    OverlayContent {
                        if (title != null) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    // Match the horizontal inset of the sheet's row content.
                                    .padding(
                                        start = choiceSheetTextInset(),
                                        end = choiceSheetTextInset(),
                                        bottom = AppSpacing.lg,
                                    ),
                            )
                        }
                        content()
                    }
                }
            }
        }
    }

    @Composable
    override fun RenderNavigationBar(state: NavigationItems, background: DockBackground?) {
        val modifier = Modifier.barBackground(background)
        val color = background.barColor()
        if (AppUiTheme.motion.feedback == TouchFeedback.ShapeMorph) {
            androidx.compose.material3.ShortNavigationBar(modifier = modifier, containerColor = color) {
                state.ForItems { item, selected, click, mod, enabled ->
                    androidx.compose.material3.ShortNavigationBarItem(selected, click, { FuyaoIcon(item.icon, null) },
                        label = { androidx.compose.material3.Text(item.label) }, modifier = mod, enabled = enabled)
                }
            }
        } else {
            androidx.compose.material3.NavigationBar(modifier = modifier, containerColor = color) {
                state.ForItems { item, selected, click, mod, enabled ->
                    NavigationBarItem(selected, click, { FuyaoIcon(item.icon, null) },
                        label = { androidx.compose.material3.Text(item.label) }, modifier = mod, enabled = enabled)
                }
            }
        }
    }

    @Composable
    override fun RenderNavigationRail(state: NavigationItems) {
        androidx.compose.material3.NavigationRail {
            state.ForItems { item, selected, click, mod, enabled ->
                androidx.compose.material3.NavigationRailItem(selected, click, { FuyaoIcon(item.icon, null) },
                    label = { androidx.compose.material3.Text(item.label) }, modifier = mod, enabled = enabled)
            }
        }
    }

    @Composable
    override fun RenderTabs(
        titles: List<String>,
        selected: Int,
        select: (Int) -> Unit,
        modifier: Modifier,
    ) {
        androidx.compose.material3.SecondaryScrollableTabRow(
            selectedTabIndex = selected, modifier = modifier.fillMaxWidth(),
            edgePadding = 0.dp, divider = {}, containerColor = Color.Transparent,
        ) {
            titles.forEachIndexed { index, title ->
                androidx.compose.material3.Tab(
                    selected = selected == index, onClick = { select(index) },
                    text = { FuyaoText(title, maxLines = 1, style = AppUiTheme.textStyles.label,
                        color = if (index == selected) AppUiTheme.palette.accent else AppUiTheme.palette.muted) },
                )
            }
        }
    }

    @Composable
    override fun RenderSnackbar(state: AppSnackbarHostState, modifier: Modifier) {
        val host = remember { androidx.compose.material3.SnackbarHostState() }
        LaunchedEffect(state, host) { state.present { host.showSnackbar(it) } }
        androidx.compose.material3.SnackbarHost(host, modifier)
    }

    @Composable
    override fun SliderFrame(icon: ImageVector?, content: @Composable (Dp, Dp, TextStyle) -> Unit) {
        content(16.dp, 12.dp, AppUiTheme.textStyles.itemTitle)
    }

    @Composable
    override fun SliderIcon(icon: ImageVector?) {
        materialLeading(icon)?.invoke()
    }

    @Composable
    override fun FontSample(
        title: String,
        checked: Boolean,
        fontChange: (Boolean) -> Unit,
        hint: String,
        sample: String,
        sampleStyle: TextStyle,
    ) {
        MaterialSwitchRow(title, checked, fontChange, Modifier, hint, true, Icons.TwoTone.FontDownload) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(hint, style = AppUiTheme.textStyles.body)
                Text(sample, style = sampleStyle)
            }
        }
    }

    @Composable
    override fun RadioRow(
        title: String,
        summary: String?,
        selected: Boolean,
        choose: () -> Unit,
        modifier: Modifier,
        leading: (@Composable () -> Unit)?,
    ) {
        MaterialRadioRow(title, selected, choose, modifier, summary, leading)
    }

    override val segmented = true

    @Composable
    override fun RenderCollapsingActions(
        back: (() -> Unit)?,
        backModifier: Modifier,
        trailing: @Composable RowScope.() -> Unit,
    ) {
        TopAppBar(
            title = {}, windowInsets = WindowInsets(0),
            expandedHeight = if (back == null) 48.dp else 56.dp,
            navigationIcon = { if (back != null) Box(backModifier) { MaterialBackButton(back) } }, actions = trailing,
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        )
    }

    @Composable
    override fun titleMetrics(): TitleMetrics {
        return TitleMetrics(MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Medium), MaterialTheme.typography.titleLarge.fontSize, 32.dp, 76.dp)
    }

    @Composable
    override fun TechnicalRow(title: String, value: String, icon: ImageVector?) {
        MaterialPreference(title, leading = preferenceLeading(icon), supporting = {
            SelectionContainer {
                Text(value, style = AppUiTheme.textStyles.body, fontFamily = FontFamily.Monospace)
            }
        })
    }

    @Composable
    override fun PreviewPicker(
        labels: List<String>,
        selected: Int,
        narrow: Boolean,
        change: (Boolean) -> Unit,
    ) {
        SingleChoiceSegmentedButtonRow {
            labels.forEachIndexed { index, name ->
                SegmentedButton(selected = index == selected, onClick = { change(index == 1) },
                    shape = SegmentedButtonDefaults.itemShape(index, labels.size),
                    contentPadding = PaddingValues(horizontal = 12.dp), icon = {}) {
                    if (narrow) FuyaoIcon(if (index == 0) Icons.TwoTone.ColorLens else Icons.TwoTone.GridView,
                        name, Modifier.size(20.dp))
                    else Text(name, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }

    @Composable
    override fun AboutInformation(
        app: Identity,
        actions: List<AppAction>,
        title: String,
        author: String?,
        summary: String?,
    ) {
        val colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceBright)
        val facts = listOfNotNull(
            author?.let { Triple(stringResource(R.string.fuyao_author), it, Icons.Outlined.Person) },
            app.packageName?.let { Triple(stringResource(R.string.fuyao_package), it, Icons.Outlined.Code) },
        )
        val size = facts.size + actions.size
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
            Text(title, Modifier.padding(start = 16.dp, top = 8.dp, bottom = 16.dp).semantics { heading() },
                style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            facts.forEachIndexed { index, (name, value, icon) ->
                SegmentedListItem(
                    shapes = ListItemDefaults.segmentedShapes(index, size), colors = colors,
                    leadingContent = { Icon(icon, null) },
                    supportingContent = {
                        SelectionContainer {
                            Text(value, style = MaterialTheme.typography.bodyMedium,
                                fontFamily = if (value == app.packageName) FontFamily.Monospace else null)
                        }
                    },
                ) { Text(name, style = MaterialTheme.typography.titleMedium) }
            }
            actions.forEachIndexed { index, action ->
                ActionHandler(action) { enabled, click ->
                    val subtitle = action.busy ?: summary.takeIf { index == actions.lastIndex }
                    NavigationTitleSource(click) { open ->
                        SegmentedListItem(
                            onClick = open, enabled = enabled, colors = colors,
                            shapes = ListItemDefaults.segmentedShapes(index + facts.size, size),
                            leadingContent = { Icon(action.image ?: AppSymbolVector(action.icon), null) },
                            supportingContent = subtitle?.let { { Text(it, style = MaterialTheme.typography.bodyMedium) } },
                            trailingContent = { FuyaoRowAffordance(true) },
                        ) { Text(action.label, Modifier.linkTitle(), style = MaterialTheme.typography.titleMedium) }
                    }
                }
            }
        }
    }

    @Composable
    override fun AboutPage(app: Identity, title: String, back: () -> Unit) {
        MaterialAbout(app, title, back)
    }

    @Composable
    override fun IdentityHeader(app: Identity) {
        FluidStatusCard(app)
    }

    @Composable
    override fun leading(icon: ImageVector, enabled: Boolean): (@Composable () -> Unit)? = materialLeading(icon)
}
