package ing.fuyaoskyrocket.ui.component

import ing.fuyaoskyrocket.ui.lollipop.*
import ing.fuyaoskyrocket.ui.eclair.*
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import ing.fuyaoskyrocket.ui.legacy.LegacyFrameFace
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ing.fuyaoskyrocket.ui.holo.HoloDialogTitle
import ing.fuyaoskyrocket.ui.holo.rememberHoloDrawable
import ing.fuyaoskyrocket.ui.holo.HoloAsset
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width

/**
 * The catalog dialog's shared frame: title (era dialog title style), the 2dp
 * theme divider, and the content constrained to a share of the screen so long
 * catalogs scroll inside the window with the title staying put.
 */
@Composable
internal fun HoloChoiceDialogContent(
    title: String?,
    content: @Composable () -> Unit,
) {
    val frame = rememberHoloDrawable(HoloAsset.DialogFrame)
    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    val maxDialogWidth = minOf(configuration.screenWidthDp.dp - 16.dp, 560.dp)
    ing.fuyaoskyrocket.ui.legacy.LegacyDialogSurface(
        frame = frame,
        color = ing.fuyaoskyrocket.ui.holo.holoDialogSurfaceColor(),
        face = LegacyFrameFace.RoundOutline,
        modifier = Modifier
            .width(maxDialogWidth)
            .heightIn(max = configuration.screenHeightDp.dp * .85f),
    ) {
        if (title != null) HoloDialogTitle(title)
        Box(
            modifier = Modifier
                .weight(1f, fill = false)
                .heightIn(max = (configuration.screenHeightDp.dp * 0.75f))
                .padding(bottom = 8.dp),
        ) {
            CompositionLocalProvider(
                ing.fuyaoskyrocket.ui.holo.LocalHoloListPadding provides 16.dp,
            ) {
                content()
            }
        }
    }
}
