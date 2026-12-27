package ing.fuyaoskyrocket.ui.component

import android.os.Build
import kotlin.math.roundToInt
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.BasicSecureTextField
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.twotone.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import ing.fuyaoskyrocket.ui.R
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import ing.fuyaoskyrocket.ui.*
import ing.fuyaoskyrocket.ui.eclair.EclairFont
import ing.fuyaoskyrocket.ui.lollipop.LocalLollipopContentColor
import ing.fuyaoskyrocket.ui.material.*

/**
 * Give a custom row the same connected surface as its siblings in [FuyaoSettingsGroup].
 * Apply before content padding. Leaves ungrouped content and continuous lists unchanged.
 */
@Composable
fun Modifier.FuyaoSettingsSurface(): Modifier = skin.settingsSurface(this)

@Composable
fun FuyaoSettingsGroup(title: String, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    skin.renderSettingsGroup(title, modifier, content)
}

@Composable
fun FuyaoSwitchPreference(
    title: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    enabled: Boolean = true,
) = FuyaoSwitchPreference(title, checked, onChange, null, modifier, summary, enabled)

@Composable
fun FuyaoSwitchPreference(
    title: String, checked: Boolean, onChange: (Boolean) -> Unit, materialIcon: ImageVector?,
    modifier: Modifier = Modifier, summary: String? = null, enabled: Boolean = true,
) {
    val submit: (Boolean) -> Unit = { if (enabled && it != checked) onChange(it) }
    skin.renderSwitchPreference(title, checked, submit, materialIcon, modifier, summary, enabled)
}

@Composable
fun FuyaoNavigationPreference(title: String, onOpen: () -> Unit, summary: String? = null) =
    FuyaoNavigationPreference(title, onOpen, summary, materialIcon = null)

@Composable
fun FuyaoNavigationPreference(title: String, onOpen: () -> Unit, summary: String? = null, materialIcon: ImageVector?) {
    skin.renderNavigationPreference(title, onOpen, summary, materialIcon)
}

@Composable
fun FuyaoTextField(value: String, onChange: (String) -> Unit, label: String, modifier: Modifier = Modifier) =
    TextFieldBody(value, onChange, label, modifier, null)

@Composable
private fun TextFieldBody(value: String, onChange: (String) -> Unit, label: String, modifier: Modifier,
                          materialIcon: ImageVector?) {
    skin.renderTextFieldBody(value, onChange, label, modifier, materialIcon)
}

/** Keep the editor state and IME composition with the caller across appearance changes. */
@Composable
fun FuyaoTextField(
    state: TextFieldState, label: String, modifier: Modifier = Modifier, enabled: Boolean = true,
    lineLimits: TextFieldLineLimits = TextFieldLineLimits.SingleLine,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default, onKeyboardAction: KeyboardActionHandler? = null,
    textStyle: TextStyle = AppUiTheme.textStyles.body, useLabelAsPlaceholder: Boolean = false,
    readOnly: Boolean = false,
) {
    skin.renderTextField(state, label, modifier, enabled, lineLimits, keyboardOptions, onKeyboardAction, textStyle, useLabelAsPlaceholder, readOnly)
}

/** The caller owns a non-saveable draft. Never expose cleartext to selection or previews. */
@Composable
fun FuyaoPasswordField(
    state: TextFieldState,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val ink = AppUiTheme.palette.foreground
    BasicSecureTextField(
        state = state,
        modifier = modifier.semantics { contentDescription = label },
        enabled = enabled,
        textStyle = AppUiTheme.textStyles.body.copy(color = ink),
        cursorBrush = androidx.compose.ui.graphics.SolidColor(ink),
        textObfuscationMode = TextObfuscationMode.Hidden,
        decorator = { inner ->
            Column(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FuyaoText(label, style = AppUiTheme.textStyles.metadata)
                inner()
                FuyaoDivider()
            }
        },
    )
}

@Composable
fun FuyaoSlider(value: Float, onChange: (Float) -> Unit, label: String, modifier: Modifier = Modifier) =
    RangeSlider(value, onChange, label, modifier, 0f..1f, 0, true, null)

@Composable
private fun RangeSlider(value: Float, onChange: (Float) -> Unit, label: String, modifier: Modifier,
                        range: ClosedFloatingPointRange<Float>, steps: Int, enabled: Boolean, finish: (() -> Unit)?) {
    require(range.start < range.endInclusive && steps >= 0)
    skin.renderRangeSlider(value, onChange, label, modifier, range, steps, enabled, finish)
}

/** Share the measured label, editable value and native track. Only the host commits a draft. */
@Composable
fun FuyaoSliderPreference(
    title: String, value: Float, display: String, onChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>, steps: Int = 0, enabled: Boolean = true,
    onValueChangeFinished: (() -> Unit)? = null, onEdit: (() -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
) {
    SliderSetting(title, display, null, onEdit?.takeIf { enabled }, actions) {
        RangeSlider(value, onChange, title, Modifier.fillMaxWidth(), valueRange, steps, enabled, onValueChangeFinished)
    }
}

@Composable
fun FuyaoSliderPreference(title: String, value: Float, onChange: (Float) -> Unit) =
    SliderPreference(title, value, onChange, null)

@Composable
internal fun SliderPreference(title: String, value: Float, onChange: (Float) -> Unit, materialIcon: ImageVector?) {
    SliderSetting(title, "${(value * 100).toInt()}%", materialIcon) {
        FuyaoSlider(value, onChange, title, Modifier.fillMaxWidth())
    }
}

@Composable
internal fun ParameterSlider(label: String, value: Int, range: IntRange, unit: String,
                             display: String = "$value $unit", materialIcon: ImageVector, change: (Int) -> Unit) {
    val width = range.last - range.first
    require(width > 0)
    if (width <= skin.stepperLimit && display == "$value $unit") {
        skin.renderStepper(label, value, range, unit, materialIcon, change)
        return
    }
    SliderSetting(label, display, materialIcon) {
        FuyaoSlider((value - range.first).toFloat() / width, {
            val next = (range.first + it * width).roundToInt().coerceIn(range)
            if (next != value) change(next)
        }, label, Modifier.fillMaxWidth())
    }
}

/** Align the label and value on their baselines and center the native track in
 * its own touch slot. In miuix the painted track is only 28 dp high. */
@Composable
internal fun SliderSetting(
    title: String, display: String, materialIcon: ImageVector?,
    edit: (() -> Unit)? = null, actions: (@Composable RowScope.() -> Unit)? = null,
    slider: @Composable () -> Unit,
) {
    skin.sliderFrame(materialIcon) { inset, gap, style ->
        Column(Modifier.fillMaxWidth().FuyaoSettingsSurface().padding(horizontal = inset)
            .padding(top = 16.dp, bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(gap)) {
                skin.sliderIcon(materialIcon)
                FuyaoText(title, Modifier.weight(1f).alignByBaseline(), style = style)
                val target = if (edit == null) Modifier else Modifier.clickable(role = Role.Button, onClick = edit)
                    .padding(vertical = 12.dp, horizontal = 4.dp)
                // A localized value can be longer than its title. Let it wrap before
                // the unweighted value takes all available space from the title.
                val value = Modifier.layout { measurable, constraints ->
                    val child = measurable.measure(constraints.copy(maxWidth = constraints.maxWidth / 2))
                    layout(child.width, child.height) { child.placeRelative(0, 0) }
                }
                FuyaoText(display, Modifier.alignByBaseline().then(value).then(target), color = AppUiTheme.palette.accent,
                    style = AppUiTheme.textStyles.body.copy(fontFamily = FontFamily.Monospace))
                actions?.invoke(this)
            }
            Box(Modifier.fillMaxWidth().heightIn(min = 48.dp), contentAlignment = Alignment.Center) { slider() }
        }
    }
}

@Composable
fun FuyaoTextPreference(title: String, value: String, onChange: (String) -> Unit) =
    TextPreference(title, value, onChange, null)

@Composable
internal fun TextPreference(title: String, value: String, onChange: (String) -> Unit, materialIcon: ImageVector?) {
    TextFieldBody(value, onChange, title, Modifier.fillMaxWidth().FuyaoSettingsSurface()
        .padding(horizontal = AppUiTheme.spacing.contentInset, vertical = 12.dp), materialIcon)
}

@Composable
fun FuyaoInfoRow(title: String, value: String) = InfoRow(title, value, null)

@Composable
internal fun InfoRow(title: String, value: String, icon: ImageVector?) {
    val text: @Composable () -> Unit = {
        FuyaoText(title, style = AppUiTheme.textStyles.itemTitle)
        SelectionContainer {
            FuyaoText(value, style = AppUiTheme.textStyles.body.copy(fontFamily = FontFamily.Monospace))
        }
    }
    skin.renderInfo(icon, text)
}

@Composable
fun FuyaoAppearancePage(
    value: Appearance,
    catalog: ThemeCatalog,
    onChange: (Appearance) -> Unit,
    glassAvailable: Boolean = false,
    onStyle: (FuyaoStyle) -> Unit = { onChange(value.copy(style = it)) },
) {
    var manual by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(Accent.Indigo) }
    // A page must emit one container even when its caller is a transition Box.
    Column(Modifier.fillMaxWidth()) {
        DisplayOptions(value, onChange)
        FuyaoSettingsGroup(stringResource(R.string.fuyao_transitions)) {
            MotionChoice(value, onChange)
            if (value.style.capabilities.backdrop) FuyaoSwitchPreference(stringResource(R.string.fuyao_glass), value.glass,
                { onChange(value.copy(glass = it)) }, materialIcon = Icons.TwoTone.WaterDrop, enabled = glassAvailable)
        }
        ColorOptions(value, { next ->
            if (next.accent == Accent.Wallpaper && value.accent != Accent.Wallpaper && value.accent != Accent.Default) {
                manual = value.accent
            }
            onChange(next)
        }) { manual }
        StyleOptions(value, catalog, onStyle)
    }
}

@Composable
fun ThemeCatalog.styleChoices(): List<AppPreferenceOption<FuyaoStyle>> {
    val group = styles.size > 3 && styles.any { it.sectionTitle != styles.first().sectionTitle }
    return styles.map { style ->
        AppPreferenceOption(style, style.label, summary = stringResource(style.descriptionRes),
            section = if (group) stringResource(style.sectionTitle) else null)
    }
}

@Composable
internal fun StyleOptions(value: Appearance, catalog: ThemeCatalog, onStyle: (FuyaoStyle) -> Unit) {
    Column(Modifier.fillMaxWidth().selectableGroup()) {
        catalog.styles.groupBy { it.sectionTitle }.forEach { (title, styles) ->
            FuyaoSettingsGroup(stringResource(title)) {
                styles.forEach { style ->
                    skin.radioRow(style.label, stringResource(style.descriptionRes), value.style == style,
                        { onStyle(style) }, Modifier, null)
                }
            }
        }
    }
}

@Composable
internal fun DisplayOptions(value: Appearance, onChange: (Appearance) -> Unit) {
    if (value.style.capabilities.displayPreviews) ModePreviews(value, onChange)
    else FuyaoSettingsGroup("") { ModeChoice(value, onChange) }
    if (value.style.capabilities.backdrop) {
        FuyaoSettingsGroup(stringResource(R.string.fuyao_edge_title)) {
            BlurChoice(value, onChange)
            val showBlur = value.blur && Build.VERSION.SDK_INT >= 31
            DisclosureContent(showBlur) {
                ParameterSlider(
                    stringResource(R.string.fuyao_edge_radius), value.edgeRadius, 2..32, "dp",
                    materialIcon = Icons.TwoTone.BlurLinear,
                ) { if (showBlur) onChange(value.copy(edgeRadius = it)) }
            }
        }
    }
    FuyaoSettingsGroup(stringResource(R.string.fuyao_font_title)) { FontChoice(value, onChange) }
}

@Composable
internal fun ColorOptions(value: Appearance, onChange: (Appearance) -> Unit, previousAccent: () -> Accent) {
    if (!value.style.hasAccent) return
    val customSeed = value.style.capabilities.customSeed
    val dynamic = Build.VERSION.SDK_INT >= 31 && (value.accent == Accent.Wallpaper || value.accent == Accent.Default && value.customSeed == null)
    if (value.style.capabilities.dynamicColor) {
        FuyaoSettingsGroup(stringResource(R.string.fuyao_color_roles)) { ColorRoles() }
    }
    if (customSeed && Build.VERSION.SDK_INT >= 31) {
        FuyaoSettingsGroup(stringResource(R.string.fuyao_color_source)) {
            FuyaoSwitchPreference(stringResource(R.string.fuyao_dynamic), dynamic, {
                onChange(value.copy(accent = if (it) Accent.Wallpaper else previousAccent()))
            }, materialIcon = Icons.TwoTone.InvertColors, summary = stringResource(R.string.fuyao_dynamic_hint))
        }
    }
    val fixedSpec = value.style.capabilities.fixedPaletteSpec
    if (value.style.capabilities.dynamicColor && (customSeed || fixedSpec || value.accent != Accent.Default)) {
        FuyaoSettingsGroup(stringResource(R.string.fuyao_colors)) {
            PaletteChoices(value, onChange)
            if (customSeed || fixedSpec) {
                val labels = stringArrayResource(R.array.fuyao_contrasts)
                FuyaoChoicePreference(stringResource(R.string.fuyao_contrast), value.contrast,
                    ColorContrast.entries.map { AppPreferenceOption(it, labels[it.ordinal]) },
                    { next, _ -> onChange(value.copy(contrast = next)) }, materialIcon = Icons.TwoTone.Contrast)
            }
        }
        if (!fixedSpec) FuyaoText(stringResource(R.string.fuyao_spec_info),
            Modifier.fillMaxWidth().padding(horizontal = AppUiTheme.spacing.paneOuterInset + 16.dp).padding(bottom = 12.dp),
            color = AppUiTheme.palette.muted, style = AppUiTheme.textStyles.metadata)
    }
    if (customSeed) {
        SettingsReveal(!dynamic) {
            FuyaoSettingsGroup(stringResource(R.string.fuyao_accent)) {
                val preview = if (dynamic) value.copy(accent = previousAccent()) else value
                MaterialSwatches(preview, enabled = !dynamic) { onChange(value.copy(accent = it, customSeed = null)) }
                CustomSeed(value.customSeed, enabled = !dynamic) { seed ->
                    onChange(value.copy(accent = Accent.Default, customSeed = seed))
                }
            }
        }
    } else {
        val accents = Accent.entries.filter { it != Accent.Wallpaper || value.style.capabilities.dynamicColor && Build.VERSION.SDK_INT >= 31 }
        FuyaoSettingsGroup(stringResource(R.string.fuyao_color_source)) {
            AccentOptions(value.accent, accents) {
                onChange(value.copy(accent = it, customSeed = if (fixedSpec) value.customSeed else null))
            }
        }
    }
}

@Composable
private fun CustomSeed(seed: Int?, enabled: Boolean, apply: (Int) -> Unit) {
    val initial = seed?.let { "%06X".format(it and 0xffffff) }.orEmpty()
    var draft by rememberSaveable(initial) { mutableStateOf(initial) }
    val hex = draft.trim().removePrefix("#")
    val rgb = if (hex.length == 6 && hex.all { it in "0123456789abcdefABCDEF" }) hex.toInt(16) else null
    Row(Modifier.fillMaxWidth().FuyaoSettingsSurface().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        FuyaoTextField(draft, { if (it.length <= 7) draft = it }, stringResource(R.string.fuyao_custom_seed),
            Modifier.weight(1f))
        FuyaoTextButton(stringResource(R.string.fuyao_glass_save),
            { rgb?.let { apply(0xff000000.toInt() or it) } }, enabled = enabled && rgb != null && !hex.equals(initial, true))
    }
}

@Composable
internal fun MotionChoice(value: Appearance, onChange: (Appearance) -> Unit) {
    FuyaoSwitchPreference(stringResource(R.string.fuyao_motion), value.motion,
        { onChange(value.copy(motion = it)) }, materialIcon = Icons.TwoTone.Animation)
}

@Composable
private fun ModeChoice(value: Appearance, onChange: (Appearance) -> Unit) {
    FuyaoChoicePreference(stringResource(R.string.fuyao_mode), value.mode,
        DisplayMode.entries.map { AppPreferenceOption(it, it.label()) },
        { mode, _ -> onChange(value.copy(mode = mode)) }, materialIcon = Icons.Default.DarkMode)
}

@Composable
private fun BlurChoice(value: Appearance, onChange: (Appearance) -> Unit) {
    FuyaoSwitchPreference(stringResource(R.string.fuyao_blur), value.blur,
        { onChange(value.copy(blur = it)) }, materialIcon = Icons.TwoTone.BlurOn,
        summary = stringResource(if (Build.VERSION.SDK_INT >= 31) R.string.fuyao_blur_hint else R.string.fuyao_blur_unsupported),
        enabled = Build.VERSION.SDK_INT >= 31)
}

@Composable
private fun PaletteChoices(value: Appearance, onChange: (Appearance) -> Unit) {
    val palettes = stringArrayResource(R.array.fuyao_palette_names)
    val notes = stringArrayResource(R.array.fuyao_palette_notes)
    val versions = stringArrayResource(R.array.fuyao_spec_notes)
    val fixedSpec = value.style.capabilities.fixedPaletteSpec
    val available = value.style.availablePalettes
    ChoicePreference(stringResource(R.string.fuyao_palette), value.effectivePalette,
        available.map { AppPreferenceOption(it, palettes[it.ordinal], notes[it.ordinal]) },
        { next, _ -> onChange(value.copy(palette = next)) }) { palette ->
        FuyaoTheme(value.copy(palette = palette, motion = false)) { MiniControls() }
    }
    if (fixedSpec) return
    val specs = value.palette.supportedSpecs
    val effective = value.palette.effectiveSpec(value.colorSpec)
    val title = stringResource(R.string.fuyao_spec)
    if (specs.size == 1) {
        val hint = stringResource(R.string.fuyao_spec_only, effective.year.toString()) + " " + versions[effective.ordinal]
        val leading: @Composable () -> Unit = { LiveThumbnail { MiniControls() } }
        FuyaoPreference(title, Modifier.semantics { disabled() }, summary = hint,
            summaryMaxLines = Int.MAX_VALUE, leading = leading)
    } else {
        ChoicePreference(title, effective, specs.map {
            AppPreferenceOption(it, stringResource(R.string.fuyao_spec_year, it.year.toString()), versions[it.ordinal])
        }, { next, _ -> onChange(value.copy(colorSpec = next)) }) { spec ->
            FuyaoTheme(value.copy(colorSpec = spec, motion = false)) { MiniControls() }
        }
    }
}

@Composable
private fun FontChoice(value: Appearance, onChange: (Appearance) -> Unit) {
    val vintage = AppUiTheme.policy.continuousLists
    val sampleFamily = when {
        value.systemFont -> FontFamily.Default
        vintage -> AppUiTheme.textStyles.itemTitle.fontFamily
        else -> EclairFont
    }
    val fontLabel = when {
        value.systemFont -> stringResource(R.string.fuyao_font_system)
        value.style.capabilities.roboto -> "Roboto"
        else -> "Droid Sans"
    }
    val title = stringResource(R.string.fuyao_font)
    val hint = stringResource(R.string.fuyao_font_fallback)
    val sample = stringResource(R.string.fuyao_font_sample, fontLabel)
    val sampleStyle = AppUiTheme.textStyles.body.copy(fontFamily = sampleFamily)
    val fontChange: (Boolean) -> Unit = { onChange(value.copy(systemFont = it)) }
    skin.fontSample(title, value.systemFont, fontChange, hint, sample, sampleStyle)
}

@Composable
internal fun AccentOptions(current: Accent, available: List<Accent>, choose: (Accent) -> Unit) {
    val names = stringArrayResource(R.array.fuyao_accent_names)
    val selected = current.takeIf { it in available } ?: Accent.Default
    val shape = skin.swatchShape()
    FuyaoPreference(stringResource(R.string.fuyao_accent), summary = names[selected.ordinal])
    // Balance the rows, including the last row, without shrinking the hit targets.
    BoxWithConstraints(Modifier.fillMaxWidth().selectableGroup()
        .padding(horizontal = (AppUiTheme.spacing.contentInset - 7.dp).coerceAtLeast(0.dp))
        .padding(bottom = 12.dp)) {
        val capacity = (maxWidth / 48.dp).toInt().coerceAtLeast(1)
        val rows = (available.size + capacity - 1) / capacity
        val columns = (available.size + rows - 1) / rows
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            available.chunked(columns).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    row.forEach { accent ->
                        val color = skin.swatch(accent, selected)
                        Box(Modifier.size(48.dp).selectable(selected == accent, role = Role.RadioButton) {
                            if (current != accent) choose(accent)
                        }.semantics { contentDescription = names[accent.ordinal] }, contentAlignment = Alignment.Center) {
                            Box(Modifier.size(34.dp).background(color, shape), contentAlignment = Alignment.Center) {
                                if (accent == selected || accent == Accent.Default) {
                                    val ink = if (color.luminance() > .18f) Color.Black else Color.White
                                    CompositionLocalProvider(LocalLollipopContentColor provides ink) {
                                        AppSymbolIcon(if (accent == selected) AppSymbol.Check else AppSymbol.Refresh, null, tint = ink)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
