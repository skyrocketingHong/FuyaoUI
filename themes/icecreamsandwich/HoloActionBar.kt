package ing.fuyaoskyrocket.ui.holo

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ing.fuyaoskyrocket.ui.R

/**
 * The Widget.Holo.ActionBar.Solid chrome: the ab_solid_dark_holo 9-patch
 * background at the qualifier-aware height, title 18sp bright, leading
 * navigation slot and trailing action row. The caller composes the slots; the
 * bar never draws a second title.
 */
@Composable
internal fun HoloActionBar(
    modifier: Modifier = Modifier,
    navigation: (@Composable () -> Unit)? = null,
    actions: (@Composable androidx.compose.foundation.layout.RowScope.() -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
) {
    val metrics = LocalHoloMetrics.current
    val background = rememberHoloDrawable(HoloAsset.ActionBar)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = metrics.actionBarHeight)
            .holoBackground(background),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Spacer(Modifier.width(8.dp))
        navigation?.invoke()
        Box(
            modifier = Modifier
                .weight(1f)
                .padding(start = 8.dp),
        ) {
            title?.invoke()
        }
        if (actions != null) {
            Row(content = actions)
        }
    }
}

/** The standard action bar title per TextAppearance.Holo.Widget.ActionBar.Title. */
@Composable
internal fun HoloActionBarTitle(text: String) {
    val textColors = LocalHoloTextColors.current
    HoloText(
        text = text,
        style = androidx.compose.ui.text.TextStyle(
            fontFamily = LocalHoloFontFamily.current,
            fontSize = LocalHoloMetrics.current.actionBarTitleTextSize,
        ),
        color = textColors.primary,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}
