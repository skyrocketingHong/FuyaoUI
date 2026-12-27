package ing.fuyaoskyrocket.ui.component

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Alignment
import ing.fuyaoskyrocket.ui.toolbarLens
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

/**
 * Toolbar icon button: a 48×48dp touch slot with a 24dp icon and an optional
 * 44dp lens, shared by the modern styles so title-row actions keep one
 * geometry. Unlike [FuyaoIconButton] it takes the icon directly — the
 * description is required so every toolbar action stays labelled for
 * accessibility.
 *
 * The Holo backend ignores the vector: named framework glyphs must use the
 * [symbol overload][FuyaoToolbarAction] so the era bitmaps render; a raw
 * vector reaches Holo only as explicitly-declared business imagery.
 */
@Composable
fun FuyaoToolbarAction(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    skin.renderToolbarAction(icon, contentDescription, onClick, modifier, enabled)
}

/**
 * The named-symbol toolbar action: 48dp slot, 24dp glyph on the modern
 * backends; the imported era bitmap inside the Widget.Holo.ActionButton
 * chrome (action-bar-height visual, ≥48dp hit area) under Holo.
 */
@Composable
fun FuyaoToolbarAction(
    symbol: AppSymbol,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    skin.renderToolbarAction(symbol, contentDescription, onClick, modifier, enabled)
}

@Composable
internal fun ToolbarButton(
    onClick: () -> Unit, modifier: Modifier, enabled: Boolean, icon: @Composable () -> Unit,
) {
    val lens = toolbarLens(enabled)
    FuyaoIconButton(onClick, modifier.size(48.dp), enabled) {
        if (lens == null) icon()
        else Box(Modifier.size(44.dp).then(lens), contentAlignment = Alignment.Center) { icon() }
    }
}
