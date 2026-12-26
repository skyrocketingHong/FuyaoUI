package ing.fuyaoskyrocket.ui

import ing.fuyaoskyrocket.ui.mochi.MochiDestinations
import androidx.compose.foundation.layout.*
import androidx.compose.material.BottomNavigationItem
import androidx.compose.material3.NavigationBarItem
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import ing.fuyaoskyrocket.ui.component.*
import top.yukonga.miuix.kmp.basic.NavigationBar as MiBar
import top.yukonga.miuix.kmp.basic.NavigationBarItem as MiItem
import top.yukonga.miuix.kmp.basic.NavigationRail as MiRail
import top.yukonga.miuix.kmp.basic.NavigationRailItem as MiRailItem

@Composable
private fun NavigationItems.forItems(render: @Composable (Destination, Boolean, () -> Unit, Modifier, Boolean) -> Unit) {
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
    when (AppUiTheme.policy.controls) {
        AppControlFamily.Material2 -> androidx.compose.material.BottomNavigation(
            windowInsets = WindowInsets.navigationBars.only(WindowInsetsSides.Bottom),
            backgroundColor = AppUiTheme.palette.surface, contentColor = AppUiTheme.palette.surfaceContent,
            elevation = AppUiTheme.elevation.toolbar,
        ) {
            state.forItems { item, selected, click, mod, enabled ->
                BottomNavigationItem(selected, click, { FuyaoIcon(item.icon, null) },
                    modifier = mod, enabled = enabled, label = { androidx.compose.material.Text(item.label) },
                    selectedContentColor = AppUiTheme.palette.accent, unselectedContentColor = AppUiTheme.palette.muted)
            }
        }
        AppControlFamily.Mochi -> MochiDestinations(state, rail = false, modifier = modifier)
        AppControlFamily.Miuix -> MiBar(modifier, color = color, showDivider = background == null) {
            state.forItems { item, selected, click, mod, enabled ->
                MiItem(selected, click, item.icon, item.label, modifier = mod, enabled = enabled)
            }
        }
        AppControlFamily.Material3 -> if (AppUiTheme.style == FuyaoStyle.MATERIAL3_EXPRESSIVE) {
            androidx.compose.material3.ShortNavigationBar(modifier = modifier, containerColor = color) {
                state.forItems { item, selected, click, mod, enabled ->
                    androidx.compose.material3.ShortNavigationBarItem(selected, click, { FuyaoIcon(item.icon, null) },
                        label = { androidx.compose.material3.Text(item.label) }, modifier = mod, enabled = enabled)
                }
            }
        } else {
            androidx.compose.material3.NavigationBar(modifier = modifier, containerColor = color) {
                state.forItems { item, selected, click, mod, enabled ->
                    NavigationBarItem(selected, click, { FuyaoIcon(item.icon, null) },
                        label = { androidx.compose.material3.Text(item.label) }, modifier = mod, enabled = enabled)
                }
            }
        }
        else -> error("Vintage styles use top tabs")
    }
}

@Composable
fun FuyaoNavigationRail(state: NavigationItems) {
    when (AppUiTheme.policy.controls) {
        AppControlFamily.Material2 -> androidx.compose.material.NavigationRail(Modifier.safeDrawingPadding()) {
            state.forItems { item, selected, click, mod, enabled ->
                androidx.compose.material.NavigationRailItem(selected, click, { FuyaoIcon(item.icon, null) },
                    modifier = mod, enabled = enabled, label = { FuyaoText(item.label) })
            }
        }
        AppControlFamily.Mochi -> MochiDestinations(state, rail = true)
        AppControlFamily.Miuix -> MiRail {
            state.forItems { item, selected, click, mod, enabled ->
                MiRailItem(selected, click, item.icon, item.label, modifier = mod, enabled = enabled)
            }
        }
        AppControlFamily.Material3 -> androidx.compose.material3.NavigationRail {
            state.forItems { item, selected, click, mod, enabled ->
                androidx.compose.material3.NavigationRailItem(selected, click, { FuyaoIcon(item.icon, null) },
                    label = { androidx.compose.material3.Text(item.label) }, modifier = mod, enabled = enabled)
            }
        }
        else -> error("Vintage styles use top tabs")
    }
}
