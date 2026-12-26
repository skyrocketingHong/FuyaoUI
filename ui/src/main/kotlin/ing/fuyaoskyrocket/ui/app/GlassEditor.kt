package ing.fuyaoskyrocket.ui.app

import kotlinx.collections.immutable.toImmutableList
import ui.feice.mochi.basic.MochiSegmentedControl
import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.twotone.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import ing.fuyaoskyrocket.ui.*
import ing.fuyaoskyrocket.ui.GlassParameter.*
import ing.fuyaoskyrocket.ui.R
import ing.fuyaoskyrocket.ui.component.*

private val styleSaver = Saver<GlassStyle, IntArray>(save = { it.snapshot() }, restore = GlassStyle::restore)
private val clear = GlassStyle.Default.with(Opacity, 32).with(Blur, 4).with(LensAmount, 30)
private val soft = GlassStyle.Default.with(Opacity, 76).with(Blur, 22).with(LensAmount, 12).with(Dispersion, 0)

// Prism navigation_dock.dart geometry, translated to the existing Photos optics.
private val wide = GlassStyle.Default.with(Height, 62).with(Sides, 16).with(Bottom, 0)
    .with(Opacity, 54).with(Blur, 3).with(LensHeight, 20).with(LensAmount, 30)
    .with(Highlight, 35).with(Shadow, 55).with(InnerShadow, 5)
    .with(PressGrowth, 16).with(Magnification, 16)

private val controls = listOf(
    R.string.fuyao_glass_geometry to listOf(Height, Inset, Sides, Bottom),
    R.string.fuyao_glass_material to listOf(Opacity, Blur, LensHeight, LensAmount, Vibrancy),
    R.string.fuyao_glass_indicator to listOf(SelectionOpacity, PressGrowth, Magnification, Stretch,
        SelectionHeight, SelectionAmount, Dispersion),
    R.string.fuyao_glass_lighting to listOf(Highlight, Shadow, InnerShadow),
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
    PressGrowth -> R.string.fuyao_glass_growth
    Magnification -> R.string.fuyao_glass_magnification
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
    PressGrowth -> Icons.TwoTone.ZoomOutMap
    Magnification -> Icons.TwoTone.ZoomIn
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
    val presets = listOf(GlassStyle.Default, clear, soft, wide)
    val selected = presets.indexOf(draft)
    val options = buildList {
        add(R.string.fuyao_glass_original)
        add(R.string.fuyao_glass_clear)
        add(R.string.fuyao_glass_soft)
        add(R.string.fuyao_glass_wide)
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
                val insets = PaddingValues(start = padding.calculateStartPadding(direction),
                    top = padding.calculateTopPadding(), end = padding.calculateEndPadding(direction), bottom = 12.dp)
                Column(Modifier.fillMaxSize()) {
                    val scroll = rememberScrollState()
                    Box(Modifier.fillMaxWidth().weight(1f)) {
                        Centered {
                            FuyaoPage(Modifier.previewBoundary(scroll), state = scroll, padding = insets) {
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
                                        else R.string.fuyao_glass_copy), leading = preferenceLeading(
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
                                                val unit = when (param) {
                                                    Opacity, SelectionOpacity, Highlight, Shadow, Stretch, Magnification -> "%"
                                                    else -> "dp"
                                                }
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
                    GlassPreview(comparing, insets)
                }
            }
        }
    }
    FuyaoConfirmDialog(discard, title, stringResource(R.string.fuyao_discard),
        stringResource(R.string.fuyao_discard_action), stringResource(R.string.fuyao_cancel),
        { discard = false; back() }, { discard = false })
}

/** Only fade the last part of the parameter list. The fixed card stays sharp,
 * and the last control becomes fully opaque as it reaches its resting position. */
private fun Modifier.previewBoundary(scroll: ScrollState) =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithCache {
        val reach = minOf(32.dp.toPx(), size.height).coerceAtLeast(1f)
        val fade = Brush.verticalGradient(
            listOf(Color.Transparent, Color.Black),
            startY = size.height - reach, endY = size.height,
        )
        onDrawWithContent {
            drawContent()
            val remaining = (scroll.maxValue - scroll.value).coerceAtLeast(0)
            if (remaining > 0) drawRect(fade, alpha = (remaining / reach).coerceAtMost(1f),
                blendMode = BlendMode.DstOut)
        }
    }

/** Sample the pattern alone. The card, controls and live navigation stay outside the capture. */
@Composable
private fun GlassPreview(comparing: Boolean, insets: PaddingValues) {
    var grid by rememberSaveable { mutableStateOf(false) }
    val mix by animateFloatAsState(if (grid) 1f else 0f,
        if (LocalAppMotionEnabled.current) tween(260, easing = AppMotion.ExpressiveEasing) else snap(),
        label = "Glass preview background")
    val density = LocalDensity.current
    val inset = AppUiTheme.spacing.paneOuterInset
    val material = AppUiTheme.policy.controls == AppControlFamily.Material3
    val surface = if (material) MaterialTheme.colorScheme.surfaceBright else AppUiTheme.palette.secondarySurface
    // The dock floats above this plane. Only physical window insets and the slider
    // limits set its bounds, so changing a draft never resizes the scrolling viewport.
    val bottom = WindowInsets.navigationBars.union(WindowInsets.displayCutout).asPaddingValues().calculateBottomPadding()
    val patternHeight = (Height.range.last + Bottom.range.last + 12).dp + bottom
    val radius = AppUiTheme.shapes.card.radius
    val direction = LocalLayoutDirection.current
    val start = insets.calculateStartPadding(direction)
    val end = insets.calculateEndPadding(direction)
    val room = with(density) { LocalWindowInfo.current.containerSize.height.toDp() }
    val compact = room < 420.dp * density.fontScale.coerceAtLeast(1f)
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = radius, topEnd = radius))
        .background(surface), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.widthIn(max = AppLayout.readableContentMaxWidth).fillMaxWidth()
            .padding(start = start + inset, end = end + inset)) {
            PreviewHeader(material, comparing, grid) { grid = it }
        }
        val palette = AppUiTheme.palette
        FuyaoNavigationBackdrop(Modifier.fillMaxWidth()
            .height(if (compact) minOf(patternHeight, room * .36f) else patternHeight)) {
            Spacer(Modifier.fillMaxSize().previewPattern(palette) { mix })
        }
    }
}

@Composable
private fun PreviewHeader(material: Boolean, comparing: Boolean, grid: Boolean, change: (Boolean) -> Unit) {
    val labels = listOf(stringResource(R.string.fuyao_preview_colors), stringResource(R.string.fuyao_preview_grid))
    val selected = if (grid) 1 else 0
    val end = if (material) 16.dp else AppUiTheme.spacing.contentInset
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val narrow = maxWidth < 336.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)
        Row(Modifier.fillMaxWidth().padding(end = end, top = 4.dp, bottom = 4.dp).heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically) {
            FuyaoSectionHeading(stringResource(if (comparing) R.string.fuyao_preview_default else R.string.fuyao_live_preview),
                Modifier.weight(1f).padding(top = if (material) 6.dp else 0.dp))
            if (material) {
                SingleChoiceSegmentedButtonRow {
                    labels.forEachIndexed { index, name ->
                        SegmentedButton(selected = index == selected, onClick = { change(index == 1) },
                            shape = SegmentedButtonDefaults.itemShape(index, labels.size),
                            contentPadding = PaddingValues(horizontal = 12.dp), icon = {}) {
                            if (narrow) FuyaoIcon(if (index == 0) Icons.TwoTone.ColorLens else Icons.TwoTone.GridView,
                                name, Modifier.size(20.dp))
                            else Text(name, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            } else if (AppUiTheme.policy.controls == AppControlFamily.Mochi) {
                MochiSegmentedControl(selected, { change(it == 1) }, labels.toImmutableList(),
                    Modifier.width(if (narrow) 144.dp else 180.dp))
            } else {
                top.yukonga.miuix.kmp.basic.TabRow(
                    tabs = labels, selectedTabIndex = selected, onTabSelected = { change(it == 1) },
                    modifier = Modifier.width(if (narrow) 136.dp else 156.dp), minWidth = 56.dp,
                    height = 36.dp, itemSpacing = 4.dp,
                )
            }
        }
    }
}

/** Soft color transitions reveal tint while the fine lines expose changes in refraction. */
private fun Modifier.previewPattern(palette: AppPalette, gridFraction: () -> Float) = drawWithCache {
    val tile = 12.dp.toPx()
    val spectrum = Brush.horizontalGradient(listOf(
        Color(0xff6382ec), Color(0xff42c6dc), Color(0xff64cdab),
        Color(0xffffcf75), Color(0xfffc8985), Color(0xffa07ce8),
    ).map { lerp(palette.surface, it, .72f) })
    onDrawBehind {
        val grid = gridFraction()
        if (grid < 1f) {
            drawRect(spectrum)
            var x = -size.height
            while (x < size.width) {
                drawLine(Color.White.copy(alpha = .22f), Offset(x, size.height),
                    Offset(x + size.height * .55f, 0f), 3.dp.toPx())
                x += tile * 2
            }
        }
        if (grid > 0f) {
            drawRect(palette.secondarySurface, alpha = grid)
            val line = palette.surfaceContent.copy(alpha = .21f * grid)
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
        }
    }
}
