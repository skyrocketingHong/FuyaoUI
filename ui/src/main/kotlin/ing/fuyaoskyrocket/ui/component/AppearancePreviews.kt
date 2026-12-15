package ing.fuyaoskyrocket.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.twotone.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import ing.fuyaoskyrocket.ui.*
import ing.fuyaoskyrocket.ui.R
import ing.fuyaoskyrocket.ui.material.MaterialRadioRow
import ing.fuyaoskyrocket.ui.material.settingSurface

@Composable
internal fun DisplayMode.label() = stringResource(when (this) {
    DisplayMode.SYSTEM -> R.string.fuyao_system
    DisplayMode.LIGHT -> R.string.fuyao_light
    DisplayMode.DARK -> R.string.fuyao_dark
})

// FlClash pre, theme_preview.dart: split the same scene at 70% / 30%.
private val HalfScreen = GenericShape { size, _ ->
    moveTo(size.width * .7f, 0f)
    lineTo(size.width, 0f)
    lineTo(size.width, size.height)
    lineTo(size.width * .3f, size.height)
    close()
}

/** One interactive radio row. Render actual controls in a small, input-free viewport.
 * It has its own density, semantics and backdrop scope. Never capture the application's screen. */
@Composable
internal fun PreviewChoice(
    title: String, selected: Boolean, choose: () -> Unit, summary: String? = null,
    thumbnail: @Composable () -> Unit,
) {
    val leading: @Composable () -> Unit = { LiveThumbnail(thumbnail) }
    if (AppUiTheme.policy.controls == AppControlFamily.Material3) {
        MaterialRadioRow(title, selected, choose, summary = summary, leading = leading)
    } else FuyaoChoiceRow(title, summary, selected, choose, leading = leading,
        titleMaxLines = Int.MAX_VALUE, subtitleMaxLines = Int.MAX_VALUE)
}

@Composable
internal fun LiveThumbnail(thumbnail: @Composable () -> Unit) {
    val density = LocalDensity.current.density
    val shape = RoundedCornerShape(9.dp)
    Box(Modifier.size(56.dp, 38.dp).clip(shape)
        .border(1.dp, AppUiTheme.palette.divider, shape).clearAndSetSemantics {}
        .focusProperties { canFocus = false }.consumeWindowInsets(WindowInsets.safeDrawing)) {
        CompositionLocalProvider(
            LocalDensity provides Density(density / 6.75f, fontScale = 1f),
            LocalGlassBackdrop provides null, LocalDockHeight provides 0.dp,
            LocalSystemBarsCovered provides true, LocalAppMotionEnabled provides false,
        ) { thumbnail() }
        // Win hit testing over sample switches/tabs without consuming the row tap.
        Spacer(Modifier.matchParentSize().pointerInput(Unit) {})
    }
}

@Composable
internal fun MiniControls(modifier: Modifier = Modifier, alternate: Boolean = false, underBar: Boolean = false) {
    val palette = AppUiTheme.palette
    if (alternate) {
        Column(modifier.fillMaxSize().background(palette.background)) {
            Row(Modifier.fillMaxWidth().background(palette.accent).padding(20.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                FuyaoIcon(Icons.TwoTone.ColorLens, null, Modifier.size(32.dp), palette.onAccent)
                FuyaoText(stringResource(R.string.fuyao_accent), color = palette.onAccent, style = AppUiTheme.textStyles.itemTitle)
            }
            FuyaoNavigationPreference(stringResource(R.string.fuyao_palette), {}, materialIcon = Icons.TwoTone.Style)
            FuyaoNavigationPreference(stringResource(R.string.fuyao_spec), {}, materialIcon = Icons.TwoTone.DesignServices)
        }
        return
    }
    Column(modifier.fillMaxSize().background(palette.background).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth().background(palette.secondarySurface, RoundedCornerShape(20.dp))
            .padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FuyaoIcon(Icons.TwoTone.Notifications,
                null, Modifier.size(32.dp), palette.accent)
            FuyaoText(stringResource(R.string.fuyao_appearance),
                Modifier.weight(1f), style = AppUiTheme.textStyles.itemTitle, maxLines = 1)
            FuyaoSwitch(true, null)
        }
        FuyaoSlider(.68f, {}, "", Modifier.fillMaxWidth())
        if (underBar) {
            Spacer(Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf(palette.accent, palette.selected, palette.muted).forEach { color ->
                    Spacer(Modifier.weight(1f).height(48.dp).background(color, RoundedCornerShape(20.dp)))
                }
            }
            return@Column
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val labels = listOf(R.string.fuyao_preview_auto, R.string.fuyao_light, R.string.fuyao_dark)
            labels.forEachIndexed { index, label ->
                FuyaoFilterChip(index == 0, {}, stringResource(label))
            }
        }
    }
}

@Composable
private fun ModeScreen(value: Appearance, mode: DisplayMode, modifier: Modifier = Modifier) {
    FuyaoTheme(value.copy(mode = mode, motion = false)) { MiniControls(modifier) }
}

@Composable
internal fun ModePreviews(value: Appearance, change: (Appearance) -> Unit) {
    FuyaoSettingsGroup(stringResource(R.string.fuyao_mode), Modifier.selectableGroup()) {
        DisplayMode.entries.forEach { mode ->
            PreviewChoice(mode.label(), value.mode == mode, { if (value.mode != mode) change(value.copy(mode = mode)) }) {
                if (mode == DisplayMode.SYSTEM) {
                    ModeScreen(value, DisplayMode.LIGHT)
                    ModeScreen(value, DisplayMode.DARK, Modifier.clip(HalfScreen))
                } else ModeScreen(value, mode)
            }
        }
    }
    FuyaoSettingsGroup(stringResource(R.string.fuyao_black), Modifier.selectableGroup()) {
        listOf(false, true).forEach { black ->
            val name = stringResource(if (black) R.string.fuyao_preview_black else R.string.fuyao_preview_normal)
            PreviewChoice(name, black == value.pureBlack, { if (black != value.pureBlack) change(value.copy(pureBlack = black)) }) {
                ModeScreen(value.copy(pureBlack = black), DisplayMode.DARK)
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
