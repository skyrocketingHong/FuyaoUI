package ing.fuyaoskyrocket.ui.mochi

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ing.fuyaoskyrocket.ui.*
import ing.fuyaoskyrocket.ui.R
import ing.fuyaoskyrocket.ui.component.*
import kotlinx.collections.immutable.toImmutableList
import ui.feice.mochi.basic.*
import ui.feice.mochi.navigation.MochiNavigationRail
import ui.feice.mochi.navigation.MochiNavigationRailDefaults
import ui.feice.mochi.theme.MochiTheme
import ui.feice.mochi.utils.MochiHapticProfile

@Composable
internal fun MochiToolbar(
    modifier: Modifier, back: (() -> Unit)?, backModifier: Modifier,
    actions: (@Composable RowScope.() -> Unit)?, title: String? = null, titleModifier: Modifier = Modifier,
) {
    Row(modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically) {
        if (back != null) FuyaoToolbarAction(AppSymbol.Back, stringResource(R.string.fuyao_back), back, backModifier)
        if (title == null) Spacer(Modifier.weight(1f))
        else FuyaoText(title, titleModifier.weight(1f).padding(horizontal = 8.dp).semantics { heading() },
            style = MochiTheme.textStyles.navTitle, maxLines = 2, overflow = TextOverflow.Ellipsis)
        actions?.invoke(this)
    }
}

@Composable
internal fun MochiDestinations(state: NavigationItems, rail: Boolean, modifier: Modifier = Modifier) {
    val items = state.items
    if (items.isEmpty()) return
    val tabs = remember(items) { items.map { MochiTabItem(it.label, it.icon) }.toImmutableList() }
    val index = items.indexOfFirst { it.id == state.selected }
    if (index < 0) return
    val select: (Int) -> Unit = { i -> items.getOrNull(i)?.let { if (state.active && it.enabled) state.request(it.id) } }
    val inset = modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(
        if (rail) WindowInsetsSides.Vertical + WindowInsetsSides.Start else WindowInsetsSides.Bottom))
    // 0.7.0 only exposes a group-wide enabled flag and conflates visual and
    // accessibility selection. Keep the host contract when either differs.
    if (items.any { !it.enabled } || state.reselect != null || state.page != null) {
        val bounds = remember(items, rail) { mutableStateMapOf<Int, Rect>() }
        val shape = MochiTheme.shapes.large
        val fill = AppUiTheme.palette.selected
        val motion = LocalAppMotionEnabled.current
        val indicator = Modifier.drawBehind {
            val page = state.page?.invoke()?.takeIf { motion && it.isFinite() }
                ?.coerceIn(0f, items.lastIndex.toFloat()) ?: index.toFloat()
            val i = page.toInt()
            val a = bounds[i] ?: return@drawBehind
            val b = bounds[i + 1] ?: a
            val t = page - i
            val stretch = t * (1f - t) * .55f
            val rect = lerp(a, b, t).let {
                if (rail) it.inflateAxis(0f, stretch * it.height)
                else it.inflateAxis(stretch * it.width, 0f)
            }
            translate(rect.left, rect.top) { drawOutline(shape.createOutline(rect.size, layoutDirection, this), fill) }
        }
        val cells: @Composable (Modifier) -> Unit = { cell ->
            items.forEachIndexed { i, item ->
                key(item.id) {
                    val active = state.highlighted == item.id
                    val ink = if (active) AppUiTheme.palette.onSelected else AppUiTheme.palette.foreground
                    MochiSurface(cell.onGloballyPositioned {
                        bounds[i] = Rect(it.positionInParent(), it.size.toSize())
                    }.then(state.itemModifier(item)).selectable(
                        selected = i == index, enabled = state.active && item.enabled, role = Role.Tab,
                        onClick = { select(i) }),
                        shape = MochiTheme.shapes.large, enabled = state.active && item.enabled,
                        color = Color.Transparent, contentColor = ink) {
                        Column(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            FuyaoIcon(item.icon, null, Modifier.size(24.dp), ink)
                            FuyaoText(item.label, style = MochiTheme.textStyles.labelMedium, maxLines = 2,
                                overflow = TextOverflow.Ellipsis, color = ink)
                        }
                    }
                }
            }
        }
        if (rail) Column(inset.width(96.dp).then(indicator).selectableGroup()) { cells(Modifier.fillMaxWidth()) }
        else Row(inset.fillMaxWidth().padding(6.dp).then(indicator).selectableGroup()) { cells(Modifier.weight(1f)) }
    } else if (rail) {
        MochiNavigationRail(tabs, index, select, inset, enabled = state.active,
            behavior = MochiNavigationRailDefaults.behavior().copy(hapticProfile = MochiHapticProfile.Off))
    } else {
        MochiTabBar(index, select, tabs, modifier, enabled = state.active, material = null, backdrop = null,
            behavior = MochiTabBarDefaults.behavior(hapticProfile = MochiHapticProfile.Off))
    }
}


private fun Rect.inflateAxis(x: Float, y: Float) = Rect(left - x, top - y, right + x, bottom + y)
