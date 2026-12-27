package ing.fuyaoskyrocket.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Theme-aware settings row. The Miuix style renders the native miuix
 * [top.yukonga.miuix.kmp.basic.BasicComponent] content-slot overload with
 * theme-aware text for title and summary; the other styles keep the Material 3
 * list item. Both styles honour the same line limits and explicit colours.
 */
@Composable
fun FuyaoPreference(
    title: String,
    modifier: Modifier = Modifier,
    summary: String? = null,
    titleMaxLines: Int = Int.MAX_VALUE,
    summaryMaxLines: Int = Int.MAX_VALUE,
    titleColor: Color = Color.Unspecified,
    summaryColor: Color = Color.Unspecified,
    onClick: (() -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    skin.renderPreference(title, modifier, summary, titleMaxLines, summaryMaxLines, titleColor, summaryColor, onClick, leading, trailing)
}

@Composable
internal fun preferenceLeading(icon: ImageVector?, enabled: Boolean = true): (@Composable () -> Unit)? =
    if (icon == null) null else skin.leading(icon, enabled)
