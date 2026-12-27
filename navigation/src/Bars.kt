package ing.fuyaoskyrocket.ui

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import ing.fuyaoskyrocket.ui.component.*

@Composable
internal fun NavigationItems.forItems(render: @Composable (Destination, Boolean, () -> Unit, Modifier, Boolean) -> Unit) {
    items.forEach { item ->
        key(item.id) { render(item, highlighted == item.id, { request(item.id) }, itemModifier(item), active && item.enabled) }
    }
}

@Composable
fun FuyaoNavigationBar(state: NavigationItems, background: DockBackground? = null) {
    val appearance = LocalAppearance.current
    val radius = with(LocalDensity.current) {
        if (background != null) appearance.navigationBlur.coerceIn(0, 36).dp.toPx() else 0f
    }
    val effect = remember(radius) { if (radius > 0f) BlurEffect(radius, radius, TileMode.Clamp) else null }
    val modifier = background?.modifier(effect) ?: Modifier
    val color = if (background == null) AppUiTheme.palette.surface else Color.Transparent
    skin.renderNavigationBar(state, modifier, color, background == null)
}

@Composable
fun FuyaoNavigationRail(state: NavigationItems) {
    skin.renderNavigationRail(state)
}
