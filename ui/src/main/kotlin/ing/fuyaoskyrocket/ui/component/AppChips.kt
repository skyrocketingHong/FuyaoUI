package ing.fuyaoskyrocket.ui.component

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer

/**
 * Theme-aware chips for the filter and sort controls. The Miuix style renders
 * chip-sized miuix buttons (its design language has no separate chip control), and
 * Material You keeps the Material 3 chips.
 */

@Composable
fun FuyaoFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    widthSample: String? = null,
) {
    skin.RenderFilterChip(selected, onClick, label, modifier, leadingIcon, widthSample)
}

@Composable
fun FuyaoAssistChip(
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
) {
    skin.RenderAssistChip(onClick, label, modifier, leadingIcon)
}

internal fun Modifier.drawFilterIndicator(visible: Boolean): Modifier = drawWithContent {
    if (visible) drawContent()
}

internal fun TextStyle.withTabularDigits(widthSample: String?): TextStyle =
    if (widthSample == null) this else copy(fontFeatureSettings = "tnum")

@Composable
internal fun filterLabelWidth(sample: String?, style: TextStyle): Modifier {
    if (sample == null) return Modifier
    val width = rememberTextMeasurer().measure(
        text = AnnotatedString(sample),
        style = style,
        maxLines = 1,
        softWrap = false,
    ).size.width
    return Modifier.widthIn(min = with(LocalDensity.current) { width.toDp() })
}
