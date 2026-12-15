package ing.fuyaoskyrocket.ui.app

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ing.fuyaoskyrocket.ui.*
import ing.fuyaoskyrocket.ui.GlassParameter.*
import ing.fuyaoskyrocket.ui.R
import ing.fuyaoskyrocket.ui.component.*
import kotlin.math.roundToInt

private val styleSaver = Saver<GlassStyle, IntArray>(save = { it.snapshot() }, restore = GlassStyle::restore)
private val clear = GlassStyle.Original.with(Opacity, 32).with(Blur, 4).with(LensAmount, 30)
private val soft = GlassStyle.Original.with(Opacity, 76).with(Blur, 22).with(LensAmount, 12).with(Dispersion, 0)

private val controls = listOf(
    R.string.fuyao_glass_geometry to listOf(Height, Inset, Sides, Bottom),
    R.string.fuyao_glass_material to listOf(Opacity, Blur, LensHeight, LensAmount, Vibrancy),
    R.string.fuyao_glass_indicator to listOf(SelectionOpacity, SelectionHeight, SelectionAmount,
        Highlight, Shadow, InnerShadow, Stretch, Dispersion),
)

@Composable
private fun GlassParameter.title() = stringResource(when (this) {
    Height -> R.string.fuyao_glass_height
    Inset -> R.string.fuyao_glass_inset
    Sides -> R.string.fuyao_glass_sides
    Bottom -> R.string.fuyao_glass_bottom
    Opacity -> R.string.fuyao_glass_opacity
    Blur -> R.string.fuyao_glass_blur
    LensHeight -> R.string.fuyao_glass_lens_height
    LensAmount -> R.string.fuyao_glass_lens_amount
    SelectionOpacity -> R.string.fuyao_glass_selection_opacity
    SelectionHeight -> R.string.fuyao_glass_selection_height
    SelectionAmount -> R.string.fuyao_glass_selection_amount
    Highlight -> R.string.fuyao_glass_highlight
    Shadow -> R.string.fuyao_glass_shadow
    InnerShadow -> R.string.fuyao_glass_inner_shadow
    Stretch -> R.string.fuyao_glass_stretch
    Vibrancy -> R.string.fuyao_glass_vibrancy
    Dispersion -> R.string.fuyao_glass_dispersion
})

@Composable
internal fun ParameterSlider(label: String, value: Int, range: IntRange, unit: String, change: (Int) -> Unit) {
    val width = range.last - range.first
    Column(Modifier.fillMaxWidth().padding(horizontal = AppUiTheme.spacing.contentInset, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            FuyaoText(label, Modifier.weight(1f), style = AppUiTheme.textStyles.itemTitle)
            FuyaoText("$value $unit", Modifier.padding(start = 12.dp), color = AppUiTheme.palette.accent)
        }
        FuyaoSlider((value - range.first).toFloat() / width, {
            val next = (range.first + it * width).roundToInt().coerceIn(range)
            if (next != value) change(next)
        }, label, Modifier.fillMaxWidth())
    }
}

/** The preview exercises the actual bar, with a private selection and an unsaved parameter draft. */
@Composable
internal fun GlassEditor(
    appearance: Appearance, glassBar: GlassBar?, destinations: List<Destination>,
    save: (GlassStyle) -> Unit, back: () -> Unit,
) {
    val saved = LocalGlassStyle.current ?: GlassStyle.Original
    var draft by rememberSaveable(stateSaver = styleSaver) { mutableStateOf(saved) }
    var preview by rememberSaveable { mutableStateOf(destinations.first().id) }
    var discard by rememberSaveable { mutableStateOf(false) }
    var original by rememberSaveable { mutableStateOf(false) }
    val close = { if (saved != draft) discard = true else back() }
    FuyaoBackHandler(draft != saved, close)
    val context = LocalContext.current
    val title = stringResource(R.string.fuyao_glass_editor)
    val presets = listOf(GlassStyle.Original, clear, soft)
    val selected = presets.indexOf(draft)
    val options = listOf(R.string.fuyao_glass_original, R.string.fuyao_glass_clear,
        R.string.fuyao_glass_soft, R.string.fuyao_glass_custom)
    CompositionLocalProvider(
        LocalAppearance provides appearance.copy(glass = true),
        LocalGlassStyle provides if (original) GlassStyle.Original else draft,
    ) {
        FuyaoNavigationHost(destinations, preview, { preview = it }, glassBar = glassBar, useRail = false) { capability ->
            FuyaoNavigationBackdrop(Modifier.fillMaxSize()) {
                FuyaoScaffold(topBar = {
                    FuyaoTopAppBar(title, back = close, actions = {
                        FuyaoTextButton(stringResource(R.string.fuyao_glass_save),
                            { save(draft); back() }, enabled = capability.glassAvailable && !original)
                    })
                }) { padding ->
                    Centered {
                        FuyaoPage(padding = padding) {
                            FuyaoSettingsGroup("") {
                                FuyaoPreference(stringResource(if (capability.glassAvailable)
                                    R.string.fuyao_glass_test else R.string.fuyao_glass_unavailable))
                                FuyaoChoicePreference(stringResource(R.string.fuyao_glass_preset),
                                    if (selected < 0) 3 else selected,
                                    options.take(if (selected < 0) 4 else 3).mapIndexed { i, res ->
                                        AppPreferenceOption(i, stringResource(res))
                                    }, { i, _ -> presets.getOrNull(i)?.let { draft = it; original = false } })
                                FuyaoSwitchPreference(stringResource(R.string.fuyao_glass_compare), original,
                                    { original = it }, enabled = draft != GlassStyle.Original)
                                var copied by remember(draft) { mutableStateOf(false) }
                                FuyaoTextButton(stringResource(if (copied) R.string.fuyao_glass_copied
                                    else R.string.fuyao_glass_copy), {
                                    val parameters = GlassParameter.entries.joinToString("\n") { "${it.key}=${draft[it]}" }
                                    context.getSystemService(ClipboardManager::class.java)
                                        .setPrimaryClip(ClipData.newPlainText(title, parameters))
                                    copied = true
                                }, Modifier.padding(horizontal = 8.dp))
                            }
                            controls.forEach { (heading, params) ->
                                FuyaoSettingsGroup(stringResource(heading)) {
                                    params.forEach { param ->
                                        val change: (Int) -> Unit = { draft = draft.with(param, it); original = false }
                                        if (param.range.last == 1) {
                                            FuyaoSwitchPreference(param.title(), draft[param] == 1, { change(if (it) 1 else 0) })
                                        } else {
                                            val unit = if (param in listOf(Opacity, SelectionOpacity, Highlight, Shadow, Stretch)) "%" else "dp"
                                            ParameterSlider(param.title(), draft[param], param.range, unit, change)
                                        }
                                    }
                                }
                            }
                            FuyaoOutlinedButton(stringResource(R.string.fuyao_glass_reset), {
                                draft = GlassStyle.Original
                                original = false
                            }, Modifier.fillMaxWidth().padding(16.dp), enabled = draft != GlassStyle.Original)
                        }
                    }
                }
            }
        }
    }
    FuyaoConfirmDialog(discard, title, stringResource(R.string.fuyao_discard),
        stringResource(R.string.fuyao_discard_action), stringResource(R.string.fuyao_cancel),
        { discard = false; back() }, { discard = false })
}
