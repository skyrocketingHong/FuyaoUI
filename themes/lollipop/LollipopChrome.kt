package ing.fuyaoskyrocket.ui.lollipop

import androidx.compose.foundation.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import ing.fuyaoskyrocket.ui.R
import ing.fuyaoskyrocket.ui.legacy.*
import java.util.Locale

@Composable
internal fun LollipopToolbar(modifier: Modifier = Modifier, title: @Composable () -> Unit,
    navigation: @Composable () -> Unit = {}, actions: @Composable RowScope.() -> Unit = {}) {
    CompositionLocalProvider(LocalLollipopContentColor provides Color.White) {
    Row(modifier.fillMaxWidth().heightIn(min = dimensionResource(R.dimen.lollipop_action_bar_default_height_material))
        .background(LocalLollipopColors.current.primary), verticalAlignment = Alignment.CenterVertically) {
        navigation()
        Box(Modifier.weight(1f).padding(start = 16.dp)) { title() }
        Row(verticalAlignment = Alignment.CenterVertically, content = actions)
    }
    }
}

@Composable
internal fun LollipopToolbarTitle(title: String) {
    BasicText(title, style = lollipopTextStyle(20, FontWeight.Medium).copy(color = Color.White),
        maxLines = 2, overflow = TextOverflow.Ellipsis)
}
