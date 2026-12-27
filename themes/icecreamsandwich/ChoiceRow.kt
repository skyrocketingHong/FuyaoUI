package ing.fuyaoskyrocket.ui.component

import ing.fuyaoskyrocket.ui.lollipop.*
import ing.fuyaoskyrocket.ui.eclair.*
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ing.fuyaoskyrocket.ui.AppLayout
import ing.fuyaoskyrocket.ui.AppSpacing
import ing.fuyaoskyrocket.ui.AppUiTheme
import ing.fuyaoskyrocket.ui.holo.holoListDivider
import ing.fuyaoskyrocket.ui.holo.HoloText
import ing.fuyaoskyrocket.ui.holo.LocalHoloTextColors
import ing.fuyaoskyrocket.ui.holo.holoBackground
import ing.fuyaoskyrocket.ui.holo.holoControlState
import ing.fuyaoskyrocket.ui.holo.rememberHoloDrawable
import ing.fuyaoskyrocket.ui.holo.HoloAsset

/**
 * The Holo single-choice row: a full-width list-selector row with the era
 * radio indicator on the trailing edge (the radio is the state decoration;
 * the whole row stays the single selectable target), caller-supplied badge
 * and text, and an independent trailing action slot. No modern rounded
 * selected container, no trailing check glyph — selection is the radio.
 */
@Composable
internal fun HoloChoiceRow(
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
