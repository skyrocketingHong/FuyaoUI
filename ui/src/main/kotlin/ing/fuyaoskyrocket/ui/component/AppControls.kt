package ing.fuyaoskyrocket.ui.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import ing.fuyaoskyrocket.ui.AppUiTheme

/** Controlled components forward presentation to the nearest installed skin. */
@Composable
fun FuyaoIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    skin.RenderIconButton(onClick, modifier, enabled, content)
}

@Composable
fun FuyaoTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    skin.RenderTextButton(text, onClick, modifier, enabled)
}

@Composable
fun FuyaoButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    busyLabel: String? = null,
) {
    AppActionButton(text, onClick, modifier, enabled, busyLabel, outlined = false)
}

/** Filled tonal button; miuix maps it to the secondary filled colours, Holo to the standard button. */
@Composable
fun FuyaoTonalButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    skin.RenderTonalButton(text, onClick, modifier, enabled)
}

/** Outlined button; miuix renders a transparent button with a squircle border, Holo the standard button. */
@Composable
fun FuyaoOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    busyLabel: String? = null,
) {
    AppActionButton(text, onClick, modifier, enabled, busyLabel, outlined = true)
}

@Composable
private fun AppActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    busyLabel: String?,
    outlined: Boolean,
) {
    if (busyLabel == null) {
        ThemeActionButton(text, onClick, modifier, enabled, outlined, labelModifier = Modifier)
    } else {
        Box(modifier, propagateMinConstraints = true) {
            ThemeActionButton(
                text = text,
                onClick = onClick,
                modifier = Modifier.semantics {
                    stateDescription = busyLabel
                    liveRegion = LiveRegionMode.Polite
                },
                enabled = false,
                outlined = outlined,
                // Keep the localized label's normal measurement and accessible name.
                labelModifier = Modifier.drawWithContent {},
            )
            Box(Modifier.matchParentSize(), contentAlignment = Alignment.Center) {
                FuyaoCircularProgress(
                    Modifier.size(18.dp).clearAndSetSemantics {},
                    strokeWidth = 2.dp,
                )
            }
        }
    }
}

@Composable
private fun ThemeActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    outlined: Boolean,
    labelModifier: Modifier,
) {
    skin.RenderThemeActionButton(text, onClick, modifier, enabled, outlined, labelModifier)
}

/** Filled tonal icon button; miuix paints the secondary-container squircle, Holo a plain action button. */
@Composable
fun FuyaoTonalIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    skin.RenderTonalIconButton(onClick, modifier, enabled, content)
}

/** Outlined icon button; miuix renders a transparent squircle with a border, Holo a plain action button. */
@Composable
fun FuyaoOutlinedIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    skin.RenderOutlinedIconButton(onClick, modifier, enabled, content)
}

/**
 * Theme-aware icon. Business vector imagery renders through the active
 * backend's native icon control; framework NAMED glyphs must go through
 * [AppSymbolIcon] instead so the Holo backend can resolve its era bitmaps.
 */
@Composable
fun FuyaoIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified,
) {
    skin.RenderIcon(imageVector, contentDescription, modifier, tint)
}

/**
 * The named-symbol icon entry: each backend resolves the symbol to its native
 * asset — Material vectors, miuix glyphs, or the imported AOSP bitmaps under
 * Holo (which apply no tint: they are pre-coloured era assets).
 */
@Composable
fun AppSymbolIcon(
    symbol: AppSymbol,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    /** Modern-backend tint; the pre-coloured era bitmaps ignore it. */
    tint: Color = Color.Unspecified,
) {
    skin.RenderAppSymbolIcon(symbol, contentDescription, modifier, tint)
}

@Composable
fun FuyaoSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    if (AppUiTheme.policy.toggleUsesCheckbox) {
        FuyaoCheckbox(checked, onCheckedChange, modifier, enabled)
        return
    }
    skin.RenderSwitch(checked, onCheckedChange, modifier, enabled)
}

@Composable
fun FuyaoCheckbox(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    skin.RenderCheckbox(checked, onCheckedChange, modifier, enabled)
}

@Composable
fun FuyaoRadioButton(
    selected: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    skin.RenderRadioButton(selected, onClick, modifier, enabled)
}

@Composable
fun FuyaoCircularProgress(
    modifier: Modifier = Modifier,
    strokeWidth: androidx.compose.ui.unit.Dp? = null,
) {
    skin.RenderCircularProgress(modifier, strokeWidth)
}

@Composable
fun FuyaoLinearProgress(
    modifier: Modifier = Modifier,
) {
    skin.RenderLinearProgress(modifier)
}
