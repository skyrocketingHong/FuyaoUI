package ing.fuyaoskyrocket.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import ing.fuyaoskyrocket.ui.AppUiTheme

/**
 * Theme-neutral text primitive. Business screens render text through this
 * dispatcher (plus [AppUiTheme] roles) instead of a specific control library;
 * dispatch follows the style of the provider that is actually rendering —
 * never a global preference guess — and is exhaustive over [FuyaoStyle].
 */
@Composable
fun FuyaoText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = AppUiTheme.textStyles.body,
    color: Color = appDefaultTextColor(),
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    textAlign: TextAlign? = null,
    fontWeight: FontWeight? = null,
    softWrap: Boolean = true,
) {
    skin.RenderText(text, modifier, style, color, maxLines, overflow, textAlign, fontWeight, softWrap)
}

/**
 * Rich-text variant. The [AnnotatedString] is forwarded as-is to keep span
 * styles (for example search-match highlights); it must never be flattened to
 * a plain String.
 */
@Composable
fun FuyaoText(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    style: TextStyle = AppUiTheme.textStyles.body,
    color: Color = appDefaultTextColor(),
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    textAlign: TextAlign? = null,
    fontWeight: FontWeight? = null,
    softWrap: Boolean = true,
) {
    skin.RenderText(text, modifier, style, color, maxLines, overflow, textAlign, fontWeight, softWrap)
}

/**
 * Theme-neutral full-width divider line on the active backend's divider
 * treatment (miuix dividerLine / Material outlineVariant / the Holo
 * list_divider 9-patch).
 */
@Composable
fun FuyaoDivider(modifier: Modifier = Modifier) {
    skin.RenderDivider(modifier)
}

@Composable
private fun appDefaultTextColor(): Color = skin.defaultInk()
