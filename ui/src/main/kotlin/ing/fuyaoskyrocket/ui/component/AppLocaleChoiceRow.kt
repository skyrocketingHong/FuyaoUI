package ing.fuyaoskyrocket.ui.component

import ui.feice.mochi.list.MochiRowLimits
import ing.fuyaoskyrocket.ui.lollipop.*
import ing.fuyaoskyrocket.ui.eclair.*
import ing.fuyaoskyrocket.ui.AppControlFamily
import ing.fuyaoskyrocket.ui.material.LocalMaterialGroup
import ing.fuyaoskyrocket.ui.material.MaterialRadioRow
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ing.fuyaoskyrocket.ui.AppComponentDefaults
import ing.fuyaoskyrocket.ui.AppLayout
import ing.fuyaoskyrocket.ui.AppSpacing
import ing.fuyaoskyrocket.ui.AppUiTheme
import ing.fuyaoskyrocket.ui.animateLayoutSize
import ing.fuyaoskyrocket.ui.holo.LocalHoloListPadding
import ing.fuyaoskyrocket.ui.holo.holoListDivider
import ing.fuyaoskyrocket.ui.holo.HoloText
import ing.fuyaoskyrocket.ui.holo.LocalHoloTextColors
import ing.fuyaoskyrocket.ui.holo.holoBackground
import ing.fuyaoskyrocket.ui.holo.holoControlState
import ing.fuyaoskyrocket.ui.holo.rememberHoloDrawable
import ing.fuyaoskyrocket.ui.holo.HoloAsset

/** The trailing selection glyph; the slot itself is the shared 48dp terminal slot. */
private val ChoiceCheckGlyphSize = 24.dp

/**
 * Single-select language choice row shared by the locale picker and the app-language
 * settings. The whole row is the radio target ([Role.RadioButton] with its selected
 * state); the trailing check is pure decoration. A dedicated [trailingAction] slot
 * (pin) keeps its own click target and semantics — the row never merges it away.
 *
 * Anatomy (round-7 028): the host places the row in the F−8 frame (4dp beyond the
 * shared 16dp foreground edge on each side) and the selected container paints to
 * the row's real edges; [contentPadding] then starts the badge/text at 16 absolute
 * with the terminal 48dp slot flush against the row's end, so the badge and the
 * 24dp check glyph each keep 12dp of clear space inside the background. The two
 * backends consume [contentPadding] exactly once each.
 */
@Composable
fun FuyaoChoiceRow(
    title: String,
    subtitle: String?,
    selected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    trailingAction: (@Composable () -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(
        start = AppUiTheme.spacing.contentInset,
        top = if (subtitle == null) AppSpacing.xs else AppSpacing.md,
        end = (AppUiTheme.spacing.contentInset - 12.dp).coerceAtLeast(0.dp),
        bottom = if (subtitle == null) AppSpacing.xs else AppSpacing.md,
    ),
    titleMaxLines: Int = 2,
    subtitleMaxLines: Int = 2,
) {
    if (AppUiTheme.policy.controls == AppControlFamily.Mochi) {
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
        return
    }
    if (AppUiTheme.policy.controls == AppControlFamily.Material3 && LocalMaterialGroup.current && trailingAction == null) {
        MaterialRadioRow(title, selected, onSelect, modifier, subtitle, leading, titleMaxLines, subtitleMaxLines)
        return
    }
    if (AppUiTheme.policy.controls == AppControlFamily.Material2) {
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
        return
    }
    if (AppUiTheme.policy.controls == AppControlFamily.Lollipop) {
        LollipopChoiceRow(title, subtitle, selected, onSelect, modifier, leading, trailingAction, titleMaxLines, subtitleMaxLines)
        return
    }
    if (AppUiTheme.policy.controls == AppControlFamily.Eclair) {
        EclairChoiceRow(title, subtitle, selected, onSelect, modifier, leading, trailingAction, titleMaxLines, subtitleMaxLines)
        return
    }
    if (AppUiTheme.policy.controls == AppControlFamily.Holo) {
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
        if (AppUiTheme.policy.controls == AppControlFamily.Miuix) {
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
        } else {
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
}

/**
 * The right-side slots (round-5 019-A3, round-7 028). The terminal slot is a
 * unified 48dp flush with the row's end edge; the decorative check glyph is 24dp
 * centred inside it. A row without a pin keeps that space at both selection
 * states so its title does not reflow. A row with a pin retains the same pin
 * button as the check expands into the terminal slot, then reclaims the space
 * when unchecked.
 */
@Composable
private fun ChoiceTrailingSlots(
    selected: Boolean,
    trailingAction: (@Composable () -> Unit)?,
    gap: Dp,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Spacer(Modifier.width(gap))
        if (trailingAction == null) {
            ChoiceCheckSlot(selected)
        } else {
            Box(
                modifier = Modifier.size(AppLayout.appListSelectionSlotWidth),
                contentAlignment = Alignment.Center,
            ) {
                trailingAction()
            }
            AppSelectionSlot(selected) { ChoiceCheckSlot(visible = true) }
        }
    }
}

@Composable
private fun ChoiceCheckSlot(visible: Boolean) {
    Box(Modifier.size(AppLayout.appListSelectionSlotWidth), contentAlignment = Alignment.Center) {
        if (visible) {
            FuyaoIcon(
                imageVector = AppSymbolVector(AppSymbol.Check),
                contentDescription = null,
                modifier = Modifier.size(ChoiceCheckGlyphSize),
            )
        }
    }
}

/**
 * The Holo single-choice row: a full-width list-selector row with the era
 * radio indicator on the trailing edge (the radio is the state decoration;
 * the whole row stays the single selectable target), caller-supplied badge
 * and text, and an independent trailing action slot. No modern rounded
 * selected container, no trailing check glyph — selection is the radio.
 */
@Composable
private fun HoloChoiceRow(
    title: String,
    subtitle: String?,
    selected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    trailingAction: (@Composable () -> Unit)? = null,
    contentPadding: PaddingValues,
    titleMaxLines: Int,
    subtitleMaxLines: Int,
) {
    val metrics = ing.fuyaoskyrocket.ui.AppUiTheme.metrics
    val textColors = LocalHoloTextColors.current
    val drawable = rememberHoloDrawable(HoloAsset.ItemBackground)
    val interaction = androidx.compose.runtime.remember {
        androidx.compose.foundation.interaction.MutableInteractionSource()
    }
    val controlState = holoControlState(interaction, selected = selected)

    androidx.compose.foundation.layout.Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = if (subtitle == null) metrics.listPreferredItemHeightSmall else metrics.listPreferredItemHeight)
            .holoBackground(drawable, controlState)
            .holoListDivider()
            .selectable(
                selected = selected,
                interactionSource = interaction,
                indication = null,
                role = Role.RadioButton,
                onClick = onSelect,
            )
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
            Spacer(Modifier.width(AppSpacing.sm))
        }
        Column(
            modifier = Modifier.weight(1f).padding(vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.xs),
        ) {
            HoloText(
                text = title,
                style = ing.fuyaoskyrocket.ui.AppUiTheme.textStyles.itemTitle,
                color = textColors.primary,
                maxLines = titleMaxLines,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                HoloText(
                    text = subtitle,
                    style = ing.fuyaoskyrocket.ui.AppUiTheme.textStyles.metadata,
                    color = if (selected) textColors.primary else textColors.secondary,
                    maxLines = subtitleMaxLines,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailingAction != null) {
            Box(
                modifier = Modifier.size(AppLayout.appListSelectionSlotWidth),
                contentAlignment = Alignment.Center,
            ) {
                trailingAction()
            }
        }
        ing.fuyaoskyrocket.ui.holo.HoloRadioButton(
            selected = selected,
            onClick = null,
            modifier = Modifier.size(48.dp),
            interactionSource = interaction,
        )
    }
}
