@file:OptIn(top.yukonga.miuix.kmp.interfaces.ExperimentalScrollBarApi::class)

package ing.fuyaoskyrocket.ui.component

import androidx.compose.foundation.*
import androidx.compose.foundation.shape.GenericShape
import top.yukonga.miuix.kmp.squircle.addSquircleRect
import top.yukonga.miuix.kmp.squircle.isSquircleEnabled
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.twotone.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ing.fuyaoskyrocket.ui.*
import ing.fuyaoskyrocket.ui.app.*
import ing.fuyaoskyrocket.ui.legacy.*
import ing.fuyaoskyrocket.ui.miuix.MiuixDivider
import ing.fuyaoskyrocket.ui.miuix.MiuixPreferenceIcon
import ing.fuyaoskyrocket.ui.miuix.MiuixText
import ing.fuyaoskyrocket.ui.miuix.miuixSymbolVector
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.BasicComponentDefaults
import top.yukonga.miuix.kmp.basic.NavigationBar as MiBar
import top.yukonga.miuix.kmp.basic.NavigationBarItem as MiItem
import top.yukonga.miuix.kmp.basic.NavigationRail as MiRail
import top.yukonga.miuix.kmp.basic.NavigationRailItem as MiRailItem
import top.yukonga.miuix.kmp.basic.SearchBarDefaults as MiuixSearchBarDefaults
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.*
import top.yukonga.miuix.kmp.layout.BottomSheetDefaults
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.squircle.squircleBorder
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.LocalContentColor as MiuixLocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal object MiuixRenderers : SkinRenderers {
    @Composable
    override fun errorInk() = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.error

    @Composable
    override fun rowShape(token: AppShapeToken): Shape {
        if (!isSquircleEnabled()) return token.roundedShape()
        val radius = with(LocalDensity.current) { token.radius.toPx() }
        return remember(radius) {
            GenericShape { size, _ -> addSquircleRect(size.width, size.height, radius) }
        }
    }

    @Composable
    override fun vector(symbol: AppSymbol) = symbol.miuixSymbolVector()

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
        // miuix IconButton neither paints a background nor dims its content when
        // disabled; publish the resolved foreground through the miuix content
        // colour so its own Icon tints (and any miuix child) dim with the state.
        val contentColor = if (enabled) {
            MiuixTheme.colorScheme.onSurface
        } else {
            MiuixTheme.colorScheme.disabledOnSecondaryVariant
        }
        CompositionLocalProvider(
            MiuixLocalContentColor provides contentColor,
        ) {
            top.yukonga.miuix.kmp.basic.IconButton(
                onClick = onClick,
                modifier = modifier,
                enabled = enabled,
                content = content,
            )
        }
    }

    @Composable
    override fun RenderTextButton(
        text: String,
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
    ) {
        // miuix TextButton defaults to a filled surface, not a bare text
        // button; map it to a transparent background with the primary text
        // colour so the hierarchy matches the Material 3 TextButton.
        top.yukonga.miuix.kmp.basic.TextButton(
            text = text,
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.textButtonColors(
                color = Color.Transparent,
                disabledColor = Color.Transparent,
                textColor = MiuixTheme.colorScheme.primary,
                disabledTextColor = MiuixTheme.colorScheme.disabledOnSecondaryVariant,
            ),
        )
    }

    @Composable
    override fun RenderTonalButton(
        text: String,
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
    ) {
        top.yukonga.miuix.kmp.basic.Button(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.buttonColors(),
        ) {
            top.yukonga.miuix.kmp.basic.Text(text = text, textAlign = TextAlign.Center)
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
        val colors = MiuixTheme.colorScheme
        top.yukonga.miuix.kmp.basic.Button(
            onClick = onClick,
            modifier = if (outlined) modifier.squircleBorder(
                width = 1.dp,
                color = colors.dividerLine,
                cornerRadius = top.yukonga.miuix.kmp.basic.ButtonDefaults.CornerRadius,
            ) else modifier,
            enabled = enabled,
            colors = if (outlined) top.yukonga.miuix.kmp.basic.ButtonDefaults.buttonColors(
                color = Color.Transparent,
                disabledColor = Color.Transparent,
                contentColor = colors.onSurface,
                disabledContentColor = colors.disabledOnSecondaryVariant,
            ) else top.yukonga.miuix.kmp.basic.ButtonDefaults.buttonColorsPrimary(),
        ) {
            top.yukonga.miuix.kmp.basic.Text(text, modifier = labelModifier, textAlign = TextAlign.Center)
        }
    }

    @Composable
    override fun RenderTonalIconButton(
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
        content: @Composable () -> Unit,
    ) {
        val backgroundColor = if (enabled) {
            MiuixTheme.colorScheme.secondaryContainer
        } else {
            MiuixTheme.colorScheme.disabledSecondaryVariant
        }
        val contentColor = if (enabled) {
            MiuixTheme.colorScheme.onSecondaryContainer
        } else {
            MiuixTheme.colorScheme.disabledOnSecondaryVariant
        }
        CompositionLocalProvider(
            MiuixLocalContentColor provides contentColor,
        ) {
            top.yukonga.miuix.kmp.basic.IconButton(
                onClick = onClick,
                // 48dp round container: one size for both the visible circle and
                // its touch target, keeping miuix's native press and disabled colours.
                modifier = modifier,
                enabled = enabled,
                minWidth = 48.dp,
                minHeight = 48.dp,
                cornerRadius = 24.dp,
                backgroundColor = backgroundColor,
                content = content,
            )
        }
    }

    @Composable
    override fun RenderOutlinedIconButton(
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
        content: @Composable () -> Unit,
    ) {
        val cornerRadius = 24.dp
        val contentColor = if (enabled) {
            MiuixTheme.colorScheme.onSurface
        } else {
            MiuixTheme.colorScheme.disabledOnSecondaryVariant
        }
        CompositionLocalProvider(
            MiuixLocalContentColor provides contentColor,
        ) {
            top.yukonga.miuix.kmp.basic.IconButton(
                onClick = onClick,
                modifier = modifier.squircleBorder(
                    width = 1.dp,
                    color = MiuixTheme.colorScheme.dividerLine,
                    cornerRadius = cornerRadius,
                ),
                enabled = enabled,
                minWidth = 48.dp,
                minHeight = 48.dp,
                cornerRadius = cornerRadius,
                backgroundColor = Color.Transparent,
                content = content,
            )
        }
    }

    @Composable
    override fun RenderIcon(
        imageVector: ImageVector,
        contentDescription: String?,
        modifier: Modifier,
        tint: Color,
    ) {
        if (tint == Color.Unspecified) {
            top.yukonga.miuix.kmp.basic.Icon(
                imageVector = imageVector,
                contentDescription = contentDescription,
                modifier = modifier,
            )
        } else {
            top.yukonga.miuix.kmp.basic.Icon(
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
            top.yukonga.miuix.kmp.basic.Icon(
                imageVector = symbol.miuixSymbolVector(),
                contentDescription = contentDescription,
                modifier = modifier.size(24.dp),
            )
        } else {
            top.yukonga.miuix.kmp.basic.Icon(
                imageVector = symbol.miuixSymbolVector(),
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
        // miuix Switch accepts a nullable callback and installs no toggleable for
        // null, so read-only rows keep passing null through instead of an empty
        // lambda that would swallow the click meant for the whole row.
        top.yukonga.miuix.kmp.basic.Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = modifier,
            enabled = enabled,
        )
    }

    @Composable
    override fun RenderCheckbox(
        checked: Boolean,
        onCheckedChange: ((Boolean) -> Unit)?,
        modifier: Modifier,
        enabled: Boolean,
    ) {
        // miuix Checkbox only reports clicks; toggle the current state instead of
        // always reporting true. A null callback stays null (no toggleable).
        top.yukonga.miuix.kmp.basic.Checkbox(
            state = androidx.compose.ui.state.ToggleableState(checked),
            onClick = onCheckedChange?.let { callback -> { callback(!checked) } },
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
        top.yukonga.miuix.kmp.basic.RadioButton(
            selected = selected,
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
        )
    }

    @Composable
    override fun RenderCircularProgress(modifier: Modifier, strokeWidth: androidx.compose.ui.unit.Dp?) {
        top.yukonga.miuix.kmp.basic.CircularProgressIndicator(
            modifier = modifier,
            strokeWidth = strokeWidth
                ?: top.yukonga.miuix.kmp.basic.ProgressIndicatorDefaults.DefaultCircularProgressIndicatorStrokeWidth,
        )
    }

    @Composable
    override fun RenderLinearProgress(modifier: Modifier) {
        top.yukonga.miuix.kmp.basic.LinearProgressIndicator(modifier = modifier)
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
        MiuixText(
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
        MiuixText(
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
        MiuixDivider(modifier)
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
        top.yukonga.miuix.kmp.basic.SearchBar(
            insideMargin = androidx.compose.ui.unit.DpSize.Zero,
            inputField = {
                top.yukonga.miuix.kmp.basic.InputField(
                    query = query,
                    onQueryChange = onQueryChange,
                    onSearch = {},
                    expanded = false,
                    onExpandedChange = {},
                    label = placeholder,
                    interactionSource = input,
                    leadingIcon = {
                        top.yukonga.miuix.kmp.basic.Icon(
                            imageVector = MiuixIcons.Symbol.Search.toImageVector(),
                            contentDescription = null, tint = MiuixTheme.colorScheme.onSurfaceContainerHigh,
                            modifier = Modifier.padding(start = MiuixSearchBarDefaults.LeadingIconStartPadding,
                                end = MiuixSearchBarDefaults.LeadingIconEndPadding)
                                .size(20.dp).searchResultFeedback(query, resultsEmpty, input),
                        )
                    },
                    trailingIcon = { MiuixSearchClearAction(query, onQueryChange) },
                )
            },
            expanded = false,
            onExpandedChange = {},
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
        top.yukonga.miuix.kmp.basic.PullToRefresh(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = modifier,
            content = content,
        )
    }

    @Composable
    override fun RenderScrollBar(listState: LazyListState, modifier: Modifier) {
        top.yukonga.miuix.kmp.basic.VerticalScrollBar(
            adapter = top.yukonga.miuix.kmp.basic.rememberScrollBarAdapter(
                scrollState = listState,
            ),
            modifier = modifier,
        )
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
        MiuixChip(
            onClick = onClick,
            label = label,
            modifier = modifier,
            leadingIcon = leadingIcon,
            selected = selected,
            showLeadingIcon = selected,
            widthSample = widthSample,
        )
    }

    @Composable
    override fun RenderAssistChip(
        onClick: () -> Unit,
        label: String,
        modifier: Modifier,
        leadingIcon: ImageVector?,
    ) {
        MiuixChip(
            onClick = onClick,
            label = label,
            modifier = modifier,
            leadingIcon = leadingIcon,
            selected = false,
        )
    }

    @Composable
    override fun RenderCard(
        modifier: Modifier,
        containerColor: Color,
        content: @Composable ColumnScope.() -> Unit,
    ) {
        top.yukonga.miuix.kmp.basic.Card(
            modifier = modifier,
            insideMargin = PaddingValues(0.dp),
            colors = top.yukonga.miuix.kmp.basic.CardDefaults.defaultColors(
                color = containerColor,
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
        top.yukonga.miuix.kmp.basic.Surface(
            modifier = modifier,
            shape = shape ?: top.yukonga.miuix.kmp.basic.SurfaceDefaults.Shape,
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
        top.yukonga.miuix.kmp.basic.Card(
            modifier = modifier,
            cornerRadius = cornerRadius,
            insideMargin = PaddingValues(0.dp),
            colors = top.yukonga.miuix.kmp.basic.CardDefaults.defaultColors(
                color = color,
                contentColor = contentColor,
            ),
        ) {
            Box(propagateMinConstraints = true) {
                content()
            }
        }
    }

    @Composable
    override fun RenderAppSectionSurface(
        role: AppSectionRole,
        modifier: Modifier,
        content: @Composable () -> Unit,
    ) {
        val colors = when (role) {
            AppSectionRole.Group,
            AppSectionRole.Info,
            -> top.yukonga.miuix.kmp.basic.CardDefaults.defaultColors()

            AppSectionRole.Warning -> top.yukonga.miuix.kmp.basic.CardDefaults.defaultColors(
                color = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.errorContainer,
                contentColor = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.onErrorContainer,
            )
        }
        top.yukonga.miuix.kmp.basic.Card(
            modifier = modifier,
            insideMargin = PaddingValues(0.dp),
            colors = colors,
        ) {
            Box(propagateMinConstraints = true) {
                content()
            }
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
        // The text overload of BasicComponent cannot limit line counts, so the
        // content-slot overload hosts miuix Text with the shared text roles.
        val resolvedTitleColor = if (titleColor == Color.Unspecified) {
            MiuixTheme.colorScheme.onSurface
        } else {
            titleColor
        }
        val resolvedSummaryColor = if (summaryColor == Color.Unspecified) {
            MiuixTheme.colorScheme.onSurfaceVariantSummary
        } else {
            summaryColor
        }
        top.yukonga.miuix.kmp.basic.BasicComponent(
            modifier = modifier,
            insideMargin = androidx.compose.foundation.layout.PaddingValues(
                horizontal = 16.dp, vertical = androidx.compose.ui.unit.Dp(16f)),
            startAction = leading,
            endActions = if (trailing != null) {
                { trailing() }
            } else {
                null
            },
            onClick = onClick,
        ) {
            top.yukonga.miuix.kmp.basic.Text(
                text = title,
                style = AppComponentDefaults.titleStyle(),
                color = resolvedTitleColor,
                maxLines = titleMaxLines,
                overflow = TextOverflow.Ellipsis,
            )
            if (summary != null) {
                top.yukonga.miuix.kmp.basic.Text(
                    text = summary,
                    style = AppComponentDefaults.bodyStyle(),
                    color = resolvedSummaryColor,
                    maxLines = summaryMaxLines,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }

    @Composable
    override fun RenderSectionHeading(title: String, modifier: Modifier) {
        top.yukonga.miuix.kmp.basic.SmallTitle(
            title, modifier.semantics { heading() },
            insideMargin = androidx.compose.foundation.layout.PaddingValues(
                horizontal = AppUiTheme.spacing.contentInset, vertical = 8.dp),
        )
    }

    @Composable
    override fun RenderSettingsGroup(
        title: String,
        modifier: Modifier,
        content: @Composable ColumnScope.() -> Unit,
    ) {
        val spacing = AppUiTheme.spacing
        Column(modifier.fillMaxWidth().padding(horizontal = spacing.paneOuterInset)
            .padding(bottom = if (spacing.paneOuterInset > 0.dp) 12.dp else 0.dp)) {
            if (title.isNotBlank()) FuyaoSectionHeading(title)
            FuyaoCard(Modifier.fillMaxWidth(), content = content)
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
        SwitchPreference(title = title, summary = summary, checked = checked, enabled = enabled,
            modifier = modifier, startAction = preferenceLeading(materialIcon, enabled), onCheckedChange = onChange)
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

    // Adapted from ArrowPreference.kt and Component.kt, Miuix 0.9.5-rc06 (5c732e1).
    // Copyright 2025, compose-miuix-ui contributors. SPDX-License-Identifier: Apache-2.0
    // ArrowPreference accepts only a String. Use its BasicComponent content slot so
    // the text alone moves while the native row keeps the click, ripple and semantics.
    @Composable
    private fun NavigationRow(
        title: String, summary: String?, icon: ImageVector?, enabled: Boolean, onClick: () -> Unit,
    ) {
        BasicComponent(
            startAction = preferenceLeading(icon, enabled),
            endActions = {
                val colors = MiuixTheme.colorScheme
                val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
                Image(
                    painter = rememberSymbolPainter(MiuixIcons.Symbol.Next, weight = SymbolWeights.Light),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(if (enabled) colors.onSurfaceVariantActions else colors.disabledOnSecondaryVariant),
                    modifier = Modifier.size(10.dp, 16.dp).align(Alignment.CenterVertically)
                        .wrapContentSize(unbounded = true).size(12.dp, 32.dp)
                        .then(if (rtl) Modifier.graphicsLayer { scaleX = -1f } else Modifier),
                )
            },
            onClick = onClick,
            enabled = enabled,
        ) {
            val titleColors = BasicComponentDefaults.titleColor()
            top.yukonga.miuix.kmp.basic.Text(
                text = title,
                modifier = Modifier.linkTitle(),
                fontSize = MiuixTheme.textStyles.headline1.fontSize,
                fontWeight = FontWeight.Medium,
                color = if (enabled) titleColors.color else titleColors.disabledColor,
            )
            if (summary != null) {
                val colors = BasicComponentDefaults.summaryColor()
                top.yukonga.miuix.kmp.basic.Text(
                    text = summary,
                    fontSize = MiuixTheme.textStyles.body2.fontSize,
                    color = if (enabled) colors.color else colors.disabledColor,
                )
            }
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
        top.yukonga.miuix.kmp.basic.TextField(
            value = value, onValueChange = onChange, modifier = modifier, label = label,
            leadingIcon = preferenceLeading(materialIcon), singleLine = true)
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
        top.yukonga.miuix.kmp.basic.TextField(
            state = state, modifier = modifier, label = label, enabled = enabled, readOnly = readOnly, textStyle = ink,
            keyboardOptions = keyboardOptions, onKeyboardAction = onKeyboardAction, lineLimits = lineLimits,
            useLabelAsPlaceholder = useLabelAsPlaceholder,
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
        top.yukonga.miuix.kmp.basic.Slider(value, onChange, control, enabled,
            valueRange = range, steps = steps, onValueChangeFinished = finish)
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
    @OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
    override fun RenderTopAppBar(
        title: String,
        modifier: Modifier,
        back: (() -> Unit)?,
        actions: (@Composable RowScope.() -> Unit)?,
        titleModifier: Modifier,
        backModifier: Modifier,
    ) {
        // SmallTopAppBar only accepts a String. Use its native actions and the
        // same measured title as the expanded layout, pinned in the compact pose.
        CollapsingTopBar(title, back, actions, null, modifier, titleModifier, backModifier)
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
        top.yukonga.miuix.kmp.window.WindowDialog(
            show = show, title = title, summary = summary, onDismissRequest = onDismissRequest,
            onDismissFinished = onDismissFinished,
        ) { OverlayContent(content) }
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
        // The miuix window owns its mounting: it keeps the window alive until the
        // exit animation ends, cancels that exit when show turns true again, and
        // skips onDismissFinished for a cancelled close.
        top.yukonga.miuix.kmp.window.WindowDialog(
            show = visible,
            title = title,
            summary = message,
            onDismissRequest = onDismiss,
            onDismissFinished = {
                onDismissFinished()
            },
        ) {
            // The dialog lives in its own window; see FuyaoBottomSheet for why
            // the glass backdrop is cleared here.
            OverlayContent {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = AppSpacing.lg),
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                ) {
                    if (dismissText != null) {
                        FuyaoTonalButton(
                            text = dismissText,
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    FuyaoButton(
                        text = confirmText,
                        onClick = onConfirm,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }

    @Composable
    override fun RenderDropdownMenu(
        expanded: Boolean,
        onDismiss: () -> Unit,
        items: List<AppDropdownItem>,
    ) {
        top.yukonga.miuix.kmp.window.WindowListPopup(
            show = expanded,
            onDismissRequest = onDismiss,
        ) {
            // The popup lives in its own window; see FuyaoBottomSheet for why
            // the glass backdrop is cleared here.
            OverlayContent {
                top.yukonga.miuix.kmp.basic.ListPopupColumn {
                    items.forEachIndexed { index, item ->
                        androidx.compose.runtime.key(index) {
                            Box(if (item.enabled) Modifier else Modifier
                                .alpha(.38f).clearAndSetSemantics {
                                    contentDescription = item.text
                                    disabled()
                                }) {
                            top.yukonga.miuix.kmp.basic.DropdownImpl(
                                text = item.text,
                                optionSize = items.size,
                                isSelected = item.selected,
                                index = index,
                            ) {
                                if (item.enabled) item.onClick()
                            }
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    override fun leading(icon: ImageVector, enabled: Boolean): (@Composable () -> Unit)? {
        return { MiuixPreferenceIcon(icon, enabled) }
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
            top.yukonga.miuix.kmp.basic.TextField(
                value = value, onValueChange = onValueChange, modifier = Modifier.fillMaxWidth(), enabled = enabled,
                label = title, useLabelAsPlaceholder = label.isBlank(), singleLine = single, maxLines = maxLines,
                keyboardOptions = keyboardOptions, keyboardActions = keyboardActions, trailingIcon = trailingIcon,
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
            // Native layout container; the click/semantics stay on the shared
            // selectable above so both themes expose exactly one radio target.
            top.yukonga.miuix.kmp.basic.BasicComponent(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = if (subtitle == null) 52.dp else AppLayout.localeChoiceRowMinHeight),
                startAction = if (leading != null) {
                    // BasicComponent spaces its leading slot 8dp from the text;
                    // the extra 4dp here matches the Material branch's 12dp gap.
                    {
                        Box(modifier = Modifier.padding(end = AppSpacing.xs)) {
                            leading()
                        }
                    }
                } else {
                    null
                },
                endActions = {
                    ChoiceTrailingSlots(selected, trailingAction, gap = 0.dp)
                },
                insideMargin = contentPadding,
            ) {
                top.yukonga.miuix.kmp.basic.Text(
                    text = title,
                    style = AppComponentDefaults.titleStyle(),
                    color = contentColor,
                    maxLines = titleMaxLines,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle != null) {
                    top.yukonga.miuix.kmp.basic.Text(
                        text = subtitle,
                        style = AppComponentDefaults.metadataStyle(),
                        color = subtitleColor,
                        maxLines = subtitleMaxLines,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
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
        // The miuix window owns its mounting: it keeps the window alive until the
        // exit animation ends, cancels that exit when show turns true again, and
        // skips onDismissFinished for a cancelled close.
        top.yukonga.miuix.kmp.window.WindowBottomSheet(
            show = visible,
            modifier = if (scrollable) modifier.windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Top)) else modifier,
            defaultWindowInsetsPadding = !scrollable,
            title = title,
            onDismissRequest = onDismiss,
            onDismissFinished = {
                if (!latestVisible) latestOnDismissFinished()
            },
            // Round-7 029: no host-level horizontal inset — the native default
            // 24dp stacked with the content's own 16/4 frame margins into a
            // 40dp double inset. The content frames itself; only the (zero)
            // vertical default is kept verbatim.
            insideMargin = DpSize(0.dp, BottomSheetDefaults.insideMargin.height),
            content = {
                // The sheet lives in its own window; see the Material branch below.
                OverlayContent {
                    content()
                }
            },
        )
    }

    override val inlineChoiceLimit = Int.MAX_VALUE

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
        // Our scaffold owns insets and navigation, but it is not a miuix popup host.
        // WindowDropdownPreference also works inside sheets and embedded pages.
        top.yukonga.miuix.kmp.preference.WindowDropdownPreference(
            title = title, items = labels, selectedIndex = selected,
            modifier = modifier.focusRequester(trigger), startAction = preferenceLeading(materialIcon),
            onSelectedIndexChange = { index ->
                if (index != selected) choose(index, trigger)
            },
        )
    }

    @Composable
    override fun RenderNavigationBar(
        state: NavigationItems,
        modifier: Modifier,
        color: Color,
        divider: Boolean,
    ) {
        MiBar(modifier, color = color, showDivider = divider) {
            state.ForItems { item, selected, click, mod, enabled ->
                MiItem(selected, click, item.icon, item.label, modifier = mod, enabled = enabled)
            }
        }
    }

    @Composable
    override fun RenderNavigationRail(state: NavigationItems) {
        MiRail {
            state.ForItems { item, selected, click, mod, enabled ->
                MiRailItem(selected, click, item.icon, item.label, modifier = mod, enabled = enabled)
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
        val measure = rememberTextMeasurer()
        val type = AppUiTheme.textStyles.itemTitle
        val density = LocalDensity.current
        val minimum = remember(measure, type, density, titles) {
            val widest = titles.maxOf { measure.measure(it, type, softWrap = false).size.width }
            with(density) { (widest.toDp() + 28.dp).coerceAtLeast(72.dp) }
        }
        top.yukonga.miuix.kmp.basic.TabRow(
            tabs = titles, selectedTabIndex = selected, onTabSelected = select,
            modifier = modifier.fillMaxWidth().padding(vertical = 4.dp), minWidth = minimum,
            maxWidth = maxOf(minimum, 192.dp), height = 40.dp * density.fontScale.coerceAtLeast(1f),
        )
    }

    @Composable
    override fun RenderSnackbar(state: AppSnackbarHostState, modifier: Modifier) {
        val host = remember { top.yukonga.miuix.kmp.basic.SnackbarHostState() }
        LaunchedEffect(state, host) { state.present { host.showSnackbar(it) } }
        top.yukonga.miuix.kmp.basic.SnackbarHost(host, modifier)
    }

    @Composable
    override fun SliderIcon(icon: ImageVector?) {
        preferenceLeading(icon)?.invoke()
    }

    @Composable
    override fun RenderInfo(icon: ImageVector?, text: @Composable () -> Unit) {
        if (icon == null) super.RenderInfo(icon, text)
        else top.yukonga.miuix.kmp.basic.BasicComponent(startAction = preferenceLeading(icon)) { text() }
    }

    override val rebound = true

    @Composable
    override fun RenderCollapsingActions(
        back: (() -> Unit)?,
        backModifier: Modifier,
        trailing: @Composable RowScope.() -> Unit,
    ) {
        SmallTopAppBar("", defaultWindowInsetsPadding = false, color = Color.Transparent,
            navigationIconPadding = 14.dp, navigationIcon = { if (back != null) Box(backModifier) { MiuixBackButton(back) } },
            actions = trailing)
    }

    @Composable
    override fun titleMetrics(): TitleMetrics {
        return TitleMetrics(AppUiTheme.textStyles.pageTitle.copy(fontSize = 32.sp, lineHeight = 40.sp, fontWeight = FontWeight.Medium), 20.sp, 28.dp, 76.dp)
    }

    @Composable
    override fun PreviewPicker(
        labels: List<String>,
        selected: Int,
        narrow: Boolean,
        change: (Boolean) -> Unit,
    ) {
        top.yukonga.miuix.kmp.basic.TabRow(
            tabs = labels, selectedTabIndex = selected, onTabSelected = { change(it == 1) },
            modifier = Modifier.width(if (narrow) 136.dp else 156.dp), minWidth = 56.dp,
            height = 36.dp, itemSpacing = 4.dp,
        )
    }

    @Composable
    override fun AboutPage(app: Identity, title: String, back: () -> Unit) {
        MiuixAbout(app, title, back)
    }

    @Composable
    override fun IdentityHeader(app: Identity) {
        MiuixIdentity(app, Modifier.padding(vertical = 24.dp)) { 0f }
    }
}
