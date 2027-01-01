package ing.fuyaoskyrocket.ui

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import ing.fuyaoskyrocket.ui.component.*

@Composable
internal fun NavigationItems.ForItems(render: @Composable (Destination, Boolean, () -> Unit, Modifier, Boolean) -> Unit) {
    items.forEach { item ->
        key(item.id) { render(item, highlighted == item.id, { request(item.id) }, itemModifier(item), active && item.enabled) }
    }
}

@Composable
fun FuyaoNavigationBar(state: NavigationItems, background: DockBackground? = null) {
    skin.RenderNavigationBar(state, background)
}

@Composable
internal fun Modifier.barBackground(background: DockBackground?): Modifier {
    if (background == null) return this
    val appearance = LocalAppearance.current
    val radius = with(LocalDensity.current) {
        appearance.navigationBlur.coerceIn(0, 36).dp.toPx()
    }
    val effect = remember(radius) { if (radius > 0f) BlurEffect(radius, radius, TileMode.Clamp) else null }
    return then(background.modifier(effect))
}

@Composable
internal fun DockBackground?.barColor() = if (this == null) AppUiTheme.palette.surface else Color.Transparent

@Composable
fun FuyaoNavigationRail(state: NavigationItems) {
    skin.RenderNavigationRail(state)
}
