package ing.fuyaoskyrocket.ui

import ing.fuyaoskyrocket.ui.app.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import ing.fuyaoskyrocket.ui.component.*
import ing.fuyaoskyrocket.ui.eclair.*
import ing.fuyaoskyrocket.ui.holo.*
import ing.fuyaoskyrocket.ui.legacy.*
import ing.fuyaoskyrocket.ui.lollipop.*

@Composable
internal fun EraTabs(state: NavigationItems) {
    val family = AppUiTheme.policy.navigation
    val stacked = when (family) {
        AppNavigationPresentation.ActionBarTabs -> Modifier.holoBackground(rememberHoloDrawable(HoloAsset.ActionBarStacked))
        AppNavigationPresentation.ToolbarTabs -> Modifier.background(LocalLollipopColors.current.primary)
        else -> Modifier.background(AppUiTheme.palette.background)
    }
    val classic = family == AppNavigationPresentation.ClassicTabs
    val holo = family == AppNavigationPresentation.ActionBarTabs
    val inset = when {
        classic -> 6.dp
        holo -> LocalHoloMetrics.current.actionBarTabPaddingHorizontal
        else -> 16.dp
    }
    BoxWithConstraints(Modifier.fillMaxWidth().then(stacked)) {
        val minimum = maxOf(if (classic) 80.dp else 88.dp, maxWidth / state.items.size.coerceAtLeast(1))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).selectableGroup()) {
            state.items.forEach { item ->
                key(item.id) {
                    val selected = state.highlighted == item.id
                    val input = remember { MutableInteractionSource() }
                    val enabled = state.active && item.enabled
                    val control = legacyControlState(input, enabled, selected = selected)
                    val face = when (family) {
                        AppNavigationPresentation.ActionBarTabs -> Modifier.holoBackground(rememberHoloDrawable(HoloAsset.TabIndicator), control)
                        AppNavigationPresentation.ToolbarTabs -> Modifier.legacyBackground(
                            rememberLollipopDrawable(R.drawable.lollipop_tab_indicator_material, control), control)
                        else -> Modifier.legacyBackground(rememberClassicDrawable(R.drawable.eclair_tab_indicator),
                            control.copy(focused = selected || control.focused))
                    }
                    val indication = if (family == AppNavigationPresentation.ToolbarTabs) LocalIndication.current else null
                    Column(
                        Modifier.widthIn(min = minimum).heightIn(min = maxOf(48.dp, AppUiTheme.metrics.tabHeight))
                            .then(face).selectable(state.selected == item.id, input, indication, enabled, Role.Tab) { state.request(item.id) }
                            .then(state.itemModifier(item)).revealSelectedTab(selected)
                            .padding(horizontal = inset, vertical = if (classic) 3.dp else 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                    ) {
                        when {
                            classic -> {
                                val icon = item.classicIcon
                                if (icon == null) FuyaoIcon(item.icon, null)
                                else Box(Modifier.size(AppUiTheme.icons.tabSize).legacyDrawable(rememberClassicDrawable(icon),
                                    boundsMode = LegacyDrawableBounds.Fit, alignment = Alignment.Center))
                                FuyaoText(item.label, style = eclairTextStyle(14), softWrap = false,
                                    color = eclairColor(R.color.eclair_tab_indicator_text, control))
                            }
                            holo -> {
                                val metrics = LocalHoloMetrics.current
                                HoloText(item.label, style = TextStyle(
                                    fontFamily = LocalHoloFontFamily.current, fontSize = metrics.actionBarTabTextSize),
                                    fontWeight = if (metrics.actionBarTabBold) FontWeight.Bold else FontWeight.Normal,
                                    color = LocalHoloTextColors.current.primary, softWrap = false)
                            }
                            else -> FuyaoText(item.label.uppercase(LocalConfiguration.current.locales[0]),
                                style = lollipopTextStyle(12, FontWeight.Bold), color = Color.White, softWrap = false)
                        }
                    }
                }
            }
        }
    }
}
