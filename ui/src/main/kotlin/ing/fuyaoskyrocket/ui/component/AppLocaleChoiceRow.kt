package ing.fuyaoskyrocket.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ing.fuyaoskyrocket.ui.AppLayout
import ing.fuyaoskyrocket.ui.AppSpacing
import ing.fuyaoskyrocket.ui.AppUiTheme

/** The trailing selection glyph; the slot itself is the shared 48dp terminal slot. */
internal val ChoiceCheckGlyphSize = 24.dp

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
    skin.renderChoiceRow(title, subtitle, selected, onSelect, modifier, leading, trailingAction, contentPadding, titleMaxLines, subtitleMaxLines)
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
internal fun ChoiceTrailingSlots(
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
internal fun ChoiceCheckSlot(visible: Boolean) {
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
