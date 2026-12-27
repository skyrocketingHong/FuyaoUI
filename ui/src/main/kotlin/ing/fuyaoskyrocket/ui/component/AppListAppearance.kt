package ing.fuyaoskyrocket.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ing.fuyaoskyrocket.ui.*
import ing.fuyaoskyrocket.ui.legacy.*

/** Layout remains shared; each provider explicitly owns row selectors and dividers. */
@Composable
internal fun Modifier.appContinuousRow(state: LegacyControlState, interaction: androidx.compose.foundation.interaction.InteractionSource, activated: Boolean = false): Modifier =
    with(skin) { continuousSurface(state, interaction, activated) }

@Composable
internal fun Modifier.appListDivider(): Modifier =
    with(skin) { listDivider() }

@Composable
fun FuyaoSectionHeading(title: String, modifier: Modifier = Modifier) {
    skin.RenderSectionHeading(title, modifier)
}

/** Actions live inside the complete category background on vintage themes. */
@Composable
fun FuyaoSectionHeading(title: String, modifier: Modifier = Modifier, trailing: @Composable RowScope.() -> Unit) {
    skin.RenderSectionHeading(title, modifier, trailing)
}

@Composable
fun FuyaoDropdownButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    skin.RenderDropdownButton(text, onClick, modifier)
}

@Composable
internal fun appListContentInset(): androidx.compose.ui.unit.Dp =
    skin.appListContentInset()

@Composable
internal fun appRowPrimary(state: LegacyControlState): androidx.compose.ui.graphics.Color =
    skin.rowPrimary(state)

@Composable
internal fun appRowSecondary(state: LegacyControlState): androidx.compose.ui.graphics.Color =
    skin.rowSecondary(state)

/** Only the outside corners belong to the section. No extra card at item 17. */
@Composable
internal fun DirectorySurface(
    index: Int, count: Int, modifier: Modifier, radius: Dp, gap: Dp, color: Color, content: @Composable () -> Unit,
) {
    val first = index == 0
    val last = index == count - 1
    val top = if (first) radius else 0.dp
    val bottom = if (last) radius else 0.dp
    Box(modifier.padding(horizontal = AppUiTheme.spacing.paneOuterInset)
        .padding(bottom = if (last) 12.dp else gap)
        .clip(RoundedCornerShape(top, top, bottom, bottom)).background(color)) { content() }
}
