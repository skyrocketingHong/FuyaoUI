package ing.fuyaoskyrocket.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.twotone.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ing.fuyaoskyrocket.ui.*
import ing.fuyaoskyrocket.ui.R
import ing.fuyaoskyrocket.ui.material.settingSurface

@Composable
internal fun DisplayMode.label() = stringResource(when (this) {
    DisplayMode.SYSTEM -> R.string.fuyao_system
    DisplayMode.LIGHT -> R.string.fuyao_light
    DisplayMode.DARK -> R.string.fuyao_dark
})

private val HalfScreen = GenericShape { size, _ ->
    moveTo(0f, 0f)
    lineTo(size.width, 0f)
    lineTo(0f, size.height)
    close()
}

/** FlClash's mode thumbnails, rendered with the real theme's roles. No window capture. */
@Composable
private fun MiniScreen(appearance: Appearance, mode: DisplayMode, modifier: Modifier = Modifier) {
    FuyaoTheme(appearance.copy(mode = mode, motion = false)) {
        val colors = AppUiTheme.palette
        Column(modifier.fillMaxSize().background(colors.background).padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                FuyaoIcon(if (mode == DisplayMode.LIGHT) Icons.TwoTone.LightMode else Icons.TwoTone.DarkMode,
                    null, Modifier.size(16.dp), colors.accent)
                Spacer(Modifier.fillMaxWidth(.7f).height(5.dp).background(colors.foreground, CircleShape))
            }
            Column(Modifier.fillMaxWidth().background(colors.secondarySurface, RoundedCornerShape(7.dp))
                .padding(6.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Spacer(Modifier.fillMaxWidth(.8f).height(4.dp).background(colors.secondaryContent, CircleShape))
                Spacer(Modifier.fillMaxWidth(.52f).height(3.dp).background(colors.muted, CircleShape))
            }
            Spacer(Modifier.align(Alignment.End).size(27.dp, 10.dp).background(colors.accent, CircleShape))
        }
    }
}

@Composable
internal fun ModePreviews(value: Appearance, change: (Appearance) -> Unit) {
    FuyaoSettingsGroup(stringResource(R.string.fuyao_mode)) {
        Row(Modifier.fillMaxWidth().settingSurface().selectableGroup().padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            DisplayMode.entries.forEach { mode ->
                val selected = mode == value.mode
                val accent = AppUiTheme.palette.accent
                val name = mode.label()
                Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp))
                    .selectable(selected, role = Role.RadioButton) {
                        if (!selected) change(value.copy(mode = mode))
                    }.semantics(mergeDescendants = true) { contentDescription = name }.padding(5.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    val shape = RoundedCornerShape(12.dp)
                    Box(Modifier.fillMaxWidth().height(84.dp).clip(shape)
                        .border(if (selected) 2.dp else 1.dp, if (selected) accent else AppUiTheme.palette.divider, shape)
                        .clearAndSetSemantics {}) {
                        if (mode == DisplayMode.SYSTEM) {
                            MiniScreen(value, DisplayMode.DARK)
                            MiniScreen(value, DisplayMode.LIGHT, Modifier.clip(HalfScreen))
                        } else MiniScreen(value, mode)
                        if (selected) FuyaoIcon(Icons.TwoTone.Check, null,
                            Modifier.align(Alignment.BottomEnd).padding(5.dp).size(20.dp)
                                .background(accent, CircleShape).padding(3.dp), AppUiTheme.palette.onAccent)
                    }
                    FuyaoText(if (mode == DisplayMode.SYSTEM) stringResource(R.string.fuyao_preview_auto) else name,
                        Modifier.clearAndSetSemantics {}, textAlign = TextAlign.Center,
                        color = if (selected) accent else AppUiTheme.palette.surfaceContent,
                        style = AppUiTheme.textStyles.label)
                }
            }
        }
    }
}

/** Live samples use matching foreground/background pairs including pure black. */
@Composable
internal fun ColorRoles() {
    val palette = AppUiTheme.palette
    val roles = listOf(
        Triple(palette.accent, palette.onAccent, Icons.TwoTone.ColorLens),
        Triple(palette.selected, palette.onSelected, Icons.TwoTone.Check),
        Triple(palette.quietContainer, palette.quietContent, Icons.TwoTone.Notifications),
        Triple(palette.secondarySurface, palette.secondaryContent, Icons.TwoTone.Star),
    )
    Row(Modifier.fillMaxWidth().settingSurface().padding(16.dp).clearAndSetSemantics {},
        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        roles.forEach { (surface, ink, icon) ->
            Box(Modifier.weight(1f).height(56.dp).background(surface, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center) {
                FuyaoIcon(icon, null, Modifier.size(24.dp), ink)
            }
        }
    }
}
