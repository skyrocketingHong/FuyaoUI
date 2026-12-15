package ing.fuyaoskyrocket.ui.app

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.twotone.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ing.fuyaoskyrocket.ui.*
import ing.fuyaoskyrocket.ui.GlassParameter.*
import ing.fuyaoskyrocket.ui.R
import ing.fuyaoskyrocket.ui.component.*
import ing.fuyaoskyrocket.ui.material.materialLeading
import kotlin.math.roundToInt

private val styleSaver = Saver<GlassStyle, IntArray>(save = { it.snapshot() }, restore = GlassStyle::restore)
private val clear = GlassStyle.Default.with(Opacity, 32).with(Blur, 4).with(LensAmount, 30)
private val soft = GlassStyle.Default.with(Opacity, 76).with(Blur, 22).with(LensAmount, 12).with(Dispersion, 0)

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

private fun GlassParameter.icon(): ImageVector = when (this) {
    Height -> Icons.TwoTone.Height
    Inset -> Icons.TwoTone.Padding
    Sides -> Icons.TwoTone.HorizontalDistribute
    Bottom -> Icons.TwoTone.VerticalAlignBottom
    Opacity -> Icons.TwoTone.Opacity
    Blur -> Icons.TwoTone.BlurOn
    LensHeight -> Icons.TwoTone.WidthWide
    LensAmount -> Icons.TwoTone.LensBlur
    SelectionOpacity -> Icons.TwoTone.Tonality
    SelectionHeight -> Icons.TwoTone.WidthNormal
    SelectionAmount -> Icons.TwoTone.TouchApp
    Highlight -> Icons.TwoTone.Flare
    Shadow -> Icons.TwoTone.Layers
    InnerShadow -> Icons.TwoTone.Vignette
    Stretch -> Icons.TwoTone.Swipe
    Vibrancy -> Icons.TwoTone.ColorLens
    Dispersion -> Icons.TwoTone.Gradient
}

@Composable
internal fun ParameterSlider(label: String, value: Int, range: IntRange, unit: String,
                             display: String = "$value $unit", materialIcon: ImageVector, change: (Int) -> Unit) {
    val width = range.last - range.first
    SliderSetting(label, display, materialIcon) {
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
    val saved = LocalGlassStyle.current ?: GlassStyle.Default
    var draft by rememberSaveable(stateSaver = styleSaver) { mutableStateOf(saved) }
    var previewId by rememberSaveable { mutableStateOf(destinations.first().id) }
    val preview = previewId.takeIf { id -> destinations.any { it.id == id } } ?: destinations.first().id
    var discard by rememberSaveable { mutableStateOf(false) }
    var comparing by rememberSaveable { mutableStateOf(false) }
    val close = { if (saved != draft) discard = true else back() }
    FuyaoBackHandler(draft != saved, close)
    val context = LocalContext.current
    val title = stringResource(R.string.fuyao_glass_editor)
    val presets = listOf(GlassStyle.Default, clear, soft)
    val selected = presets.indexOf(draft)
    val options = buildList {
        add(R.string.fuyao_glass_original)
        add(R.string.fuyao_glass_clear)
        add(R.string.fuyao_glass_soft)
        if (selected < 0) add(R.string.fuyao_glass_custom)
    }
    CompositionLocalProvider(
        LocalAppearance provides appearance.copy(glass = true),
        LocalGlassStyle provides if (comparing) GlassStyle.Default else draft,
    ) {
        FuyaoNavigationHost(destinations, preview, { previewId = it }, glassBar = glassBar, useRail = false) { capability ->
            SettingsScaffold(title, close, actions = {
                FuyaoTextButton(stringResource(R.string.fuyao_glass_save),
                    { save(draft); back() }, enabled = capability.glassAvailable && !comparing)
            }) { padding ->
                val direction = LocalLayoutDirection.current
                val dock = padding.calculateBottomPadding()
                val insets = PaddingValues(start = padding.calculateStartPadding(direction),
                    top = padding.calculateTopPadding(), end = padding.calculateEndPadding(direction), bottom = 12.dp)
                Column(Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxWidth().weight(1f).clipToBounds()) {
                        Centered {
                            FuyaoPage(padding = insets) {
                                FuyaoSettingsGroup("") {
                                    FuyaoChoicePreference(stringResource(R.string.fuyao_glass_preset),
                                        if (selected < 0) presets.size else selected,
                                        options.mapIndexed { i, res ->
                                            AppPreferenceOption(i, stringResource(res))
                                        }, { i, _ -> presets.getOrNull(i)?.let { draft = it; comparing = false } },
                                        materialIcon = Icons.TwoTone.Tune)
                                    FuyaoSwitchPreference(stringResource(R.string.fuyao_glass_compare), comparing,
                                        { comparing = it }, materialIcon = Icons.TwoTone.Compare,
                                        enabled = draft != GlassStyle.Default)
                                    var copied by remember(draft) { mutableStateOf(false) }
                                    FuyaoPreference(stringResource(if (copied) R.string.fuyao_glass_copied
                                        else R.string.fuyao_glass_copy), leading = materialLeading(
                                            if (copied) Icons.TwoTone.Check else Icons.TwoTone.ContentCopy),
                                        onClick = {
                                            val parameters = GlassParameter.entries.joinToString("\n") { "${it.key}=${draft[it]}" }
                                            context.getSystemService(ClipboardManager::class.java)
                                                .setPrimaryClip(ClipData.newPlainText(title, parameters))
                                            copied = true
                                        })
                                }
                                FuyaoText(stringResource(if (capability.glassAvailable)
                                    R.string.fuyao_glass_test else R.string.fuyao_glass_unavailable),
                                    Modifier.fillMaxWidth().padding(horizontal = AppUiTheme.spacing.paneOuterInset + 16.dp)
                                        .padding(bottom = 12.dp), color = AppUiTheme.palette.muted,
                                    style = AppUiTheme.textStyles.metadata)
                                controls.forEach { (heading, params) ->
                                    FuyaoSettingsGroup(stringResource(heading)) {
                                        params.forEach { param ->
                                            val change: (Int) -> Unit = { draft = draft.with(param, it); comparing = false }
                                            if (param.range.last == 1) {
                                                FuyaoSwitchPreference(param.title(), draft[param] == 1,
                                                    { change(if (it) 1 else 0) }, materialIcon = param.icon())
                                            } else {
                                                val unit = if (param in listOf(Opacity, SelectionOpacity, Highlight, Shadow, Stretch)) "%" else "dp"
                                                val display = if (param == Sides && draft[param] == 0)
                                                    stringResource(R.string.fuyao_glass_fit_labels) else "${draft[param]} $unit"
                                                ParameterSlider(param.title(), draft[param], param.range, unit,
                                                    display, param.icon(), change)
                                            }
                                        }
                                    }
                                }
                                FuyaoOutlinedButton(stringResource(R.string.fuyao_glass_reset), {
                                    draft = GlassStyle.Default
                                    comparing = false
                                }, Modifier.fillMaxWidth().padding(16.dp), enabled = draft != GlassStyle.Default || comparing)
                            }
                        }
                    }
                    GlassPreview(dock, comparing, capability.glassAvailable)
                }
            }
        }
    }
    FuyaoConfirmDialog(discard, title, stringResource(R.string.fuyao_discard),
        stringResource(R.string.fuyao_discard_action), stringResource(R.string.fuyao_cancel),
        { discard = false; back() }, { discard = false })
}

/** The two fixed test surfaces make the same draft comparable at any scroll position.
 * Never sample the labels, editing controls or the bar itself. */
@Composable
private fun GlassPreview(height: Dp, comparing: Boolean, available: Boolean) {
    var grid by rememberSaveable { mutableStateOf(false) }
    val palette = AppUiTheme.palette
    val density = LocalDensity.current
    val inset = AppUiTheme.spacing.paneOuterInset
    val material = AppUiTheme.policy.controls == AppControlFamily.Material3
    val textInset = inset + if (material) 16.dp else AppUiTheme.spacing.contentInset
    val patternHeight = if (available) {
        val style = LocalGlassStyle.current ?: GlassStyle.Default
        // The real bar ends Bottom dp above navigation. Give its preview the
        // same breathing room above at the default, without masking edits below.
        val navigation = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        style[Height].dp + style[Bottom].dp + GlassStyle.Default[Bottom].dp + navigation
    } else height
    val compact = with(density) { LocalWindowInfo.current.containerSize.height.toDp() } <
        480.dp * density.fontScale.coerceAtLeast(1f)
    if (!compact && available) {
        Box(Modifier.fillMaxWidth().background(palette.surface)
            .padding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal).asPaddingValues()),
            contentAlignment = Alignment.Center) {
            Row(Modifier.widthIn(max = AppLayout.readableContentMaxWidth).fillMaxWidth()
                .padding(start = inset, end = textInset, top = 4.dp, bottom = 4.dp).heightIn(min = 48.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                // Match the native heading's start, type and baseline. Its usual
                // extra gap below belongs to a list, so balance it in this row.
                FuyaoSectionHeading(stringResource(if (comparing) R.string.fuyao_preview_default else R.string.fuyao_live_preview),
                    Modifier.weight(1f).padding(top = if (material) 8.dp else 0.dp))
                FuyaoFilterChip(!grid, { grid = false }, stringResource(R.string.fuyao_preview_colors))
                FuyaoFilterChip(grid, { grid = true }, stringResource(R.string.fuyao_preview_grid))
            }
        }
    }
    FuyaoNavigationBackdrop(Modifier.fillMaxWidth().height(patternHeight)) {
        // The enclosing scaffold has consumed these insets. The dock measurement
        // includes the system gesture area, which must stay clear of the pattern.
        Box(Modifier.fillMaxSize().background(palette.surface)
            .padding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal).asPaddingValues()),
            contentAlignment = Alignment.Center) {
            Spacer(Modifier.widthIn(max = AppLayout.readableContentMaxWidth).fillMaxSize()
                .padding(horizontal = inset)
                .clip(RoundedCornerShape(AppUiTheme.shapes.card.radius)).drawWithCache {
                    val tile = 12.dp.toPx()
                    val line = palette.surfaceContent.copy(alpha = .26f)
                    val spectrum = listOf(
                        Color(0xff646dec), Color(0xff4ba8e6), Color(0xff18bbad),
                        Color(0xffffc75a), Color(0xfff97a6d), Color(0xffab7cea),
                    ).map { lerp(palette.surface, it, .67f) }
                    onDrawBehind {
                        if (grid) {
                            drawRect(palette.secondarySurface)
                            var x = size.width / 2f % tile
                            while (x < size.width) {
                                drawLine(line, Offset(x, 0f), Offset(x, size.height), 1.dp.toPx())
                                x += tile
                            }
                            var y = size.height / 2f % tile
                            while (y < size.height) {
                                drawLine(line, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
                                y += tile
                            }
                        } else {
                            val width = size.width / spectrum.size
                            spectrum.forEachIndexed { index, color ->
                                drawRect(color, Offset(index * width, 0f), Size(width + 1f, size.height))
                            }
                            var x = -size.height
                            while (x < size.width) {
                                drawLine(Color.White.copy(alpha = .25f), Offset(x, size.height),
                                    Offset(x + size.height * .45f, 0f), 5.dp.toPx())
                                x += tile * 2f
                            }
                        }
                    }
                })
        }
    }
}
