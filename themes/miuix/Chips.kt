package ing.fuyaoskyrocket.ui.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import ing.fuyaoskyrocket.ui.AppMotion
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** HyperOS-style chip: a small miuix button, primary colours while selected. */
@Composable
internal fun MiuixChip(
    onClick: () -> Unit,
    label: String,
    modifier: Modifier,
    leadingIcon: ImageVector?,
    selected: Boolean,
    showLeadingIcon: Boolean = true,
    widthSample: String? = null,
) {
    // The raw miuix button swaps its colours on recomposition; only this branch
    // can be given explicit colours, so the selection crossfade lives here while
    // the native Material chip keeps its own built-in animation.
    val containerColor by animateColorAsState(
        targetValue = if (selected) {
            MiuixTheme.colorScheme.primary
        } else {
            MiuixTheme.colorScheme.secondaryVariant
        },
        animationSpec = tween(
            durationMillis = AppMotion.StateColorMillis,
            easing = AppMotion.StateEasing,
        ),
        label = "chipContainerColor",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) {
            MiuixTheme.colorScheme.onPrimary
        } else {
            MiuixTheme.colorScheme.onSecondaryVariant
        },
        animationSpec = tween(
            durationMillis = AppMotion.StateColorMillis,
            easing = AppMotion.StateEasing,
        ),
        label = "chipContentColor",
    )
    top.yukonga.miuix.kmp.basic.Button(
        onClick = onClick,
        // Expose the selection state semantically instead of only switching colours.
        modifier = modifier.semantics { this.selected = selected },
        cornerRadius = 16.dp,
        minWidth = 0.dp,
        minHeight = 32.dp,
        colors = if (selected) {
            top.yukonga.miuix.kmp.basic.ButtonDefaults.buttonColorsPrimary(
                color = containerColor,
                contentColor = contentColor,
            )
        } else {
            top.yukonga.miuix.kmp.basic.ButtonDefaults.buttonColors(
                color = containerColor,
                contentColor = contentColor,
            )
        },
        insideMargin = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
    ) {
        if (leadingIcon != null) {
            top.yukonga.miuix.kmp.basic.Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                modifier = Modifier.size(16.dp).drawFilterIndicator(showLeadingIcon),
            )
            Spacer(modifier = Modifier.width(4.dp))
        }
        val labelStyle = MiuixTheme.textStyles.body2.withTabularDigits(widthSample)
        top.yukonga.miuix.kmp.basic.Text(
            text = label,
            // miuix body2 is 14sp — the same chip label size the Material branch
            // renders through its own labelLarge.
            style = labelStyle,
            modifier = filterLabelWidth(widthSample, labelStyle),
            maxLines = 1,
        )
    }
}
