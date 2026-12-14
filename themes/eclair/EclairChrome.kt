package ing.fuyaoskyrocket.ui.eclair

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.zIndex
import ing.fuyaoskyrocket.ui.R
import ing.fuyaoskyrocket.ui.legacy.*

/** Compact classic title strip with its menu anchored at the trailing edge. */
@Composable
internal fun EclairTitleBar(
    title: String, modifier: Modifier = Modifier, navigation: @Composable () -> Unit = {},
    actions: (@Composable RowScope.() -> Unit)? = null,
) {
    var menuOpen by remember { mutableStateOf(false) }
    BackHandler(menuOpen) { menuOpen = false }
    Row(modifier.fillMaxWidth().heightIn(min = 48.dp)
        .legacyBackground(rememberClassicDrawable(R.drawable.eclair_title_bar))
        .padding(start = 6.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        navigation()
        BasicText(title, Modifier.weight(1f).padding(horizontal = 6.dp, vertical = 6.dp),
            style = eclairTextStyle(14, true).copy(color = Color.White,
                shadow = Shadow(Color.Black, Offset.Zero, 2.75f)), maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (actions != null) {
            Box {
                EclairButton(stringResource(R.string.fuyao_menu), { menuOpen = !menuOpen })
                if (menuOpen) {
                    val configuration = LocalConfiguration.current
                    Popup(alignment = Alignment.TopEnd, onDismissRequest = { menuOpen = false },
                        properties = PopupProperties(focusable = true)) {
                        LegacyDialogSurface(rememberClassicDrawable(R.drawable.eclair_menu_background), classicMenuFace,
                            Modifier.widthIn(min = 196.dp, max = minOf(360.dp, configuration.screenWidthDp.dp - 24.dp))
                                .heightIn(max = configuration.screenHeightDp.dp * .7f), face = LegacyFrameFace.ArtworkEdges) {
                            CompositionLocalProvider(LocalEclairMenuContent provides true,
                                LocalEclairMenuDismiss provides { menuOpen = false }) {
                                FlowRow(Modifier.fillMaxWidth().padding(4.dp), content = actions)
                            }
                        }
                    }
                }
            }
        }
    }
}
