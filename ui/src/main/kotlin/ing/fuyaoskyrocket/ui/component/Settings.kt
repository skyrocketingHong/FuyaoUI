package ing.fuyaoskyrocket.ui.component

import ing.fuyaoskyrocket.ui.mochi.mochiPalette
import ing.fuyaoskyrocket.ui.mochi.mochiPalettes
import ui.feice.mochi.list.MochiListDefaults
import ui.feice.mochi.list.MochiListRow
import ui.feice.mochi.list.mochiListDivider
import ui.feice.mochi.theme.MochiTheme
import ui.feice.mochi.list.MochiListSection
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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.twotone.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import ing.fuyaoskyrocket.ui.R
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import ing.fuyaoskyrocket.ui.*
import ing.fuyaoskyrocket.ui.eclair.EclairSearchField
import ing.fuyaoskyrocket.ui.eclair.EclairFont
import ing.fuyaoskyrocket.ui.holo.HoloTextField
import ing.fuyaoskyrocket.ui.lollipop.LocalLollipopContentColor
import ing.fuyaoskyrocket.ui.lollipop.LollipopSearchField
import ing.fuyaoskyrocket.ui.material.*
import ing.fuyaoskyrocket.ui.material2.roundedColors
import top.yukonga.miuix.kmp.preference.SwitchPreference

/**
 * Give a custom row the same connected surface as its siblings in [FuyaoSettingsGroup].
 * Apply before content padding. Leaves ungrouped content and continuous lists unchanged.
 */
@Composable
fun Modifier.FuyaoSettingsSurface(): Modifier = settingSurface()

@Composable
fun FuyaoSettingsGroup(title: String, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val spacing = AppUiTheme.spacing
    val family = AppUiTheme.policy.controls
    if (family == AppControlFamily.Mochi) {
        Column(modifier.fillMaxWidth().padding(horizontal = spacing.paneOuterInset).padding(bottom = 12.dp)) {
            // Emit each row directly so the native list can position dividers.
            MochiListSection(header = title.takeIf { it.isNotBlank() },
                animateHeight = LocalAppMotionEnabled.current) { content() }
        }
        return
    }
    if (family == AppControlFamily.Material3) {
        MaterialSettingsGroup(title, modifier, content)
        return
    }
    Column(modifier.fillMaxWidth().padding(horizontal = spacing.paneOuterInset)
        .padding(bottom = if (spacing.paneOuterInset > 0.dp) 12.dp else 0.dp)) {
        if (title.isNotBlank()) FuyaoSectionHeading(title)
        when (family) {
            AppControlFamily.Miuix ->
                FuyaoCard(Modifier.fillMaxWidth(), content = content)
            else -> content()
        }
    }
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
    if (AppUiTheme.policy.controls == AppControlFamily.Material3) {
        MaterialSwitchRow(title, checked, onChange, modifier, summary, enabled, materialIcon)
        return
    }
    val submit: (Boolean) -> Unit = { if (enabled && it != checked) onChange(it) }
    if (AppUiTheme.policy.controls == AppControlFamily.Mochi) {
        MochiListRow(title, modifier, onClick = { submit(!checked) }, subtitle = summary,
            leading = preferenceLeading(materialIcon, enabled), enabled = enabled,
            role = Role.Switch, toggleableState = androidx.compose.ui.state.ToggleableState(checked),
            trailing = {
                Box(Modifier.clearAndSetSemantics {}) { FuyaoSwitch(checked, submit, enabled = enabled) }
            })
        return
    }
    if (AppUiTheme.policy.controls == AppControlFamily.Miuix) {
        SwitchPreference(title = title, summary = summary, checked = checked, enabled = enabled,
            modifier = modifier, startAction = preferenceLeading(materialIcon, enabled), onCheckedChange = submit)
        return
    }
    val role = if (AppUiTheme.policy.toggleUsesCheckbox) Role.Checkbox else Role.Switch
    FuyaoPreference(
        title, modifier.toggleable(checked, enabled, role, onValueChange = submit), summary,
        titleMaxLines = Int.MAX_VALUE, summaryMaxLines = Int.MAX_VALUE,
        trailing = {
            Box(Modifier.clearAndSetSemantics {}) {
                FuyaoSwitch(checked, submit, enabled = enabled)
            }
        },
    )
}

@Composable
fun FuyaoNavigationPreference(title: String, onOpen: () -> Unit, summary: String? = null) =
    FuyaoNavigationPreference(title, onOpen, summary, materialIcon = null)

@Composable
fun FuyaoNavigationPreference(title: String, onOpen: () -> Unit, summary: String? = null, materialIcon: ImageVector?) {
    if (AppUiTheme.policy.controls == AppControlFamily.Material3) {
        MaterialPreference(title, summary = summary, onClick = onOpen, leading = materialLeading(materialIcon),
            trailing = { MaterialForwardIcon() })
    } else if (AppUiTheme.policy.controls == AppControlFamily.Mochi) {
        MochiListRow(title, onClick = onOpen, subtitle = summary, leading = preferenceLeading(materialIcon), chevron = true)
    } else if (AppUiTheme.policy.controls == AppControlFamily.Miuix) {
        top.yukonga.miuix.kmp.preference.ArrowPreference(title = title, summary = summary,
            startAction = preferenceLeading(materialIcon), onClick = onOpen)
    } else {
        FuyaoPreference(title, summary = summary, onClick = onOpen,
            trailing = { AppSymbolIcon(AppSymbol.Forward, null) })
    }
}

@Composable
fun FuyaoTextField(value: String, onChange: (String) -> Unit, label: String, modifier: Modifier = Modifier) =
    TextFieldBody(value, onChange, label, modifier, null)

@Composable
private fun TextFieldBody(value: String, onChange: (String) -> Unit, label: String, modifier: Modifier,
                          materialIcon: ImageVector?) {
    when (AppUiTheme.policy.controls) {
        AppControlFamily.Eclair -> EclairSearchField(value, onChange, label, modifier, ImeAction.Done)
        AppControlFamily.Lollipop -> LollipopSearchField(value, onChange, label, modifier, imeAction = ImeAction.Done)
        AppControlFamily.Holo -> HoloTextField(value, onChange, modifier, hintText = label,
            fieldDescription = label, imeAction = ImeAction.Done)
        AppControlFamily.Material2 -> androidx.compose.material.OutlinedTextField(
            value, onChange, modifier, label = { FuyaoText(label) }, singleLine = true)
        AppControlFamily.Material3 -> androidx.compose.material3.OutlinedTextField(
            value, onChange, modifier, label = { Text(label) },
            leadingIcon = materialLeading(materialIcon), singleLine = true)
        AppControlFamily.Mochi -> ui.feice.mochi.basic.MochiTextField(value, onChange,
            modifier.semantics { contentDescription = label }, placeholder = label, leading = preferenceLeading(materialIcon))
        AppControlFamily.Miuix -> top.yukonga.miuix.kmp.basic.TextField(
            value = value, onValueChange = onChange, modifier = modifier, label = label,
            leadingIcon = preferenceLeading(materialIcon), singleLine = true)
    }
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
    val ink = textStyle.copy(color = AppUiTheme.palette.foreground)
    when (AppUiTheme.policy.controls) {
        AppControlFamily.Material3 -> androidx.compose.material3.OutlinedTextField(
            state = state, modifier = modifier, enabled = enabled, readOnly = readOnly, textStyle = ink,
            label = if (label.isEmpty()) null else ({ Text(label) }),
            keyboardOptions = keyboardOptions, onKeyboardAction = onKeyboardAction, lineLimits = lineLimits,
        )
        AppControlFamily.Miuix -> top.yukonga.miuix.kmp.basic.TextField(
            state = state, modifier = modifier, label = label, enabled = enabled, readOnly = readOnly, textStyle = ink,
            keyboardOptions = keyboardOptions, onKeyboardAction = onKeyboardAction, lineLimits = lineLimits,
            useLabelAsPlaceholder = useLabelAsPlaceholder,
        )
        else -> androidx.compose.foundation.text.BasicTextField(
            state = state, modifier = modifier.semantics { contentDescription = label },
            enabled = enabled, readOnly = readOnly, textStyle = ink, lineLimits = lineLimits, keyboardOptions = keyboardOptions,
            onKeyboardAction = onKeyboardAction, decorator = { inner ->
                if (AppUiTheme.policy.controls == AppControlFamily.Mochi) {
                    ui.feice.mochi.basic.MochiSurface(Modifier.fillMaxWidth(),
                        color = AppUiTheme.palette.secondarySurface) {
                        Column(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(12.dp)) {
                            if (label.isNotEmpty() && (!useLabelAsPlaceholder || state.text.isEmpty()))
                                FuyaoText(label, style = AppUiTheme.textStyles.metadata, color = AppUiTheme.palette.muted)
                            inner()
                        }
                    }
                } else Column(Modifier.fillMaxWidth().padding(8.dp)) {
                    if (label.isNotEmpty()) FuyaoText(label, style = AppUiTheme.textStyles.metadata)
                    inner()
                    FuyaoDivider()
                }
            },
        )
    }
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
    val control = modifier.semantics { contentDescription = label }
    when (AppUiTheme.policy.controls) {
        AppControlFamily.Material3 -> {
            val state = androidx.compose.material3.rememberSliderState(value, steps, range)
            state.value = value
            androidx.compose.material3.Slider(state, onChange, control, enabled, onValueChangeFinished = finish)
        }
        AppControlFamily.Material2 -> androidx.compose.material.Slider(value, onChange, control, enabled,
            valueRange = range, steps = steps, onValueChangeFinished = finish)
        AppControlFamily.Mochi -> ui.feice.mochi.basic.MochiSlider(value, onChange, control, enabled,
            valueRange = range, steps = steps, onValueChangeFinished = finish)
        AppControlFamily.Miuix -> top.yukonga.miuix.kmp.basic.Slider(value, onChange, control, enabled,
            valueRange = range, steps = steps, onValueChangeFinished = finish)
        else -> Row(control) {
            val step = (range.endInclusive - range.start) / if (steps > 0) steps + 1 else 20
            fun move(delta: Float) {
                onChange((value + delta).coerceIn(range))
                finish?.invoke()
            }
            FuyaoButton("−", { move(-step) }, enabled = enabled && value > range.start)
            FuyaoButton("+", { move(step) }, enabled = enabled && value < range.endInclusive)
        }
    }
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
    if (AppUiTheme.policy.controls == AppControlFamily.Mochi && width <= 36 && display == "$value $unit") {
        MochiListRow(label, leading = preferenceLeading(materialIcon), trailing = {
            ui.feice.mochi.basic.MochiStepper(value, change, range = range,
                modifier = Modifier.semantics { contentDescription = label }, format = { "$it $unit" })
        })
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
    val family = AppUiTheme.policy.controls
    val material = family == AppControlFamily.Material3
    val mochi = family == AppControlFamily.Mochi
    val inset = when {
        mochi -> MochiListDefaults.RowPadding
        material -> 16.dp
        else -> AppUiTheme.spacing.contentInset
    }
    val titleInset = if (mochi) mochiTitleInset(materialIcon) else inset
    val divider = if (mochi) Modifier.mochiListDivider(titleInset) else Modifier
    Column(divider.fillMaxWidth().settingSurface().padding(horizontal = inset)
        .padding(top = 16.dp, bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (mochi) MochiListDefaults.SymbolGap else 12.dp)) {
            if (mochi && materialIcon != null) {
                Box(Modifier.width(mochiSymbolWidth()), contentAlignment = Alignment.Center) {
                    preferenceLeading(materialIcon)?.invoke()
                }
            }
            if (family == AppControlFamily.Miuix) preferenceLeading(materialIcon)?.invoke()
            if (material && materialIcon != null) androidx.compose.material3.Icon(
                materialIcon, null, Modifier.size(24.dp),
                tint = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
            FuyaoText(title, Modifier.weight(1f).alignByBaseline(),
                style = if (mochi) MochiTheme.textStyles.body else AppUiTheme.textStyles.itemTitle)
            val target = if (edit == null) Modifier else Modifier.clickable(role = Role.Button, onClick = edit)
                .padding(vertical = 12.dp, horizontal = 4.dp)
            // A localized value can be longer than its title. Let it wrap before
            // the unweighted value takes all available space from the title.
            val value = if (mochi) Modifier.layout { measurable, constraints ->
                val child = measurable.measure(constraints.copy(maxWidth = constraints.maxWidth / 2))
                layout(child.width, child.height) { child.placeRelative(0, 0) }
            } else Modifier
            FuyaoText(display, Modifier.alignByBaseline().then(value).then(target), color = AppUiTheme.palette.accent,
                style = AppUiTheme.textStyles.body.copy(fontFamily = FontFamily.Monospace))
            actions?.invoke(this)
        }
        Box(Modifier.fillMaxWidth().heightIn(min = 48.dp), contentAlignment = Alignment.Center) { slider() }
    }
}

@Composable
fun FuyaoTextPreference(title: String, value: String, onChange: (String) -> Unit) =
    TextPreference(title, value, onChange, null)

@Composable
internal fun TextPreference(title: String, value: String, onChange: (String) -> Unit, materialIcon: ImageVector?) {
    TextFieldBody(value, onChange, title, Modifier.fillMaxWidth().settingSurface()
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
    if (icon != null && AppUiTheme.policy.controls == AppControlFamily.Miuix) {
        top.yukonga.miuix.kmp.basic.BasicComponent(startAction = preferenceLeading(icon)) { text() }
    } else {
        Column(Modifier.fillMaxWidth().settingSurface().padding(horizontal = AppUiTheme.spacing.contentInset, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)) { text() }
    }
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
            if (value.style.effects) FuyaoSwitchPreference(stringResource(R.string.fuyao_glass), value.glass,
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

/** Presentation only. Style identity, preference keys and source directories stay flat. */
internal val FuyaoStyle.sectionTitle: Int get() = when (this) {
    FuyaoStyle.ECLAIR, FuyaoStyle.FROYO, FuyaoStyle.GINGERBREAD -> R.string.fuyao_styles_classic
    FuyaoStyle.HOLO_HONEYCOMB, FuyaoStyle.HOLO_ICS, FuyaoStyle.HOLO_KITKAT -> R.string.fuyao_styles_holo
    FuyaoStyle.MATERIAL_LOLLIPOP, FuyaoStyle.MATERIAL_ROUNDED -> R.string.fuyao_styles_material
    FuyaoStyle.MATERIAL_YOU, FuyaoStyle.MATERIAL3_EXPRESSIVE -> R.string.fuyao_styles_modern
    FuyaoStyle.MOCHI -> R.string.fuyao_styles_mochi
    FuyaoStyle.MIUIX -> R.string.fuyao_styles_miuix
}

@Composable
fun ThemeCatalog.styleChoices(): List<AppPreferenceOption<FuyaoStyle>> {
    val group = styles.size > 3 && styles.any { it.sectionTitle != styles.first().sectionTitle }
    return styles.map { AppPreferenceOption(it, it.label, section = if (group) stringResource(it.sectionTitle) else null) }
}

@Composable
internal fun StyleOptions(value: Appearance, catalog: ThemeCatalog, onStyle: (FuyaoStyle) -> Unit) {
    Column(Modifier.fillMaxWidth().selectableGroup()) {
        catalog.styles.groupBy { it.sectionTitle }.forEach { (title, styles) ->
            FuyaoSettingsGroup(stringResource(title)) {
                styles.forEach { style ->
                    if (AppUiTheme.policy.controls == AppControlFamily.Material3) {
                        MaterialRadioRow(style.label, value.style == style, { onStyle(style) })
                    } else {
                        FuyaoChoiceRow(style.label, null, value.style == style, { onStyle(style) },
                            titleMaxLines = Int.MAX_VALUE)
                    }
                }
            }
        }
    }
}

@Composable
internal fun DisplayOptions(value: Appearance, onChange: (Appearance) -> Unit) {
    if (value.style.effects) ModePreviews(value, onChange)
    else FuyaoSettingsGroup("") { ModeChoice(value, onChange) }
    if (value.style.effects) {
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

internal val FuyaoStyle.hasAccent: Boolean
    get() = effects || this == FuyaoStyle.MATERIAL_LOLLIPOP || this == FuyaoStyle.MATERIAL_ROUNDED

@Composable
internal fun ColorOptions(value: Appearance, onChange: (Appearance) -> Unit, previousAccent: () -> Accent) {
    if (!value.style.hasAccent) return
    val material = AppUiTheme.policy.controls == AppControlFamily.Material3
    val dynamic = Build.VERSION.SDK_INT >= 31 && (value.accent == Accent.Wallpaper || value.accent == Accent.Default && value.customSeed == null)
    if (value.style.effects) {
        FuyaoSettingsGroup(stringResource(R.string.fuyao_color_roles)) { ColorRoles() }
    }
    if (material && Build.VERSION.SDK_INT >= 31) {
        FuyaoSettingsGroup(stringResource(R.string.fuyao_color_source)) {
            FuyaoSwitchPreference(stringResource(R.string.fuyao_dynamic), dynamic, {
                onChange(value.copy(accent = if (it) Accent.Wallpaper else previousAccent()))
            }, materialIcon = Icons.TwoTone.InvertColors, summary = stringResource(R.string.fuyao_dynamic_hint))
        }
    }
    val mochi = value.style == FuyaoStyle.MOCHI
    if (value.style.effects && (material || mochi || value.accent != Accent.Default)) {
        FuyaoSettingsGroup(stringResource(R.string.fuyao_colors)) {
            PaletteChoices(value, onChange)
            if (material || mochi) {
                val labels = stringArrayResource(R.array.fuyao_contrasts)
                FuyaoChoicePreference(stringResource(R.string.fuyao_contrast), value.contrast,
                    ColorContrast.entries.map { AppPreferenceOption(it, labels[it.ordinal]) },
                    { next, _ -> onChange(value.copy(contrast = next)) }, materialIcon = Icons.TwoTone.Contrast)
            }
        }
        if (!mochi) FuyaoText(stringResource(R.string.fuyao_spec_info),
            Modifier.fillMaxWidth().padding(horizontal = AppUiTheme.spacing.paneOuterInset + 16.dp).padding(bottom = 12.dp),
            color = AppUiTheme.palette.muted, style = AppUiTheme.textStyles.metadata)
    }
    if (material) {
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
        val accents = Accent.entries.filter { it != Accent.Wallpaper || value.style.effects && Build.VERSION.SDK_INT >= 31 }
        FuyaoSettingsGroup(stringResource(R.string.fuyao_color_source)) {
            AccentOptions(value.accent, accents) {
                onChange(value.copy(accent = it, customSeed = if (mochi) value.customSeed else null))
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
    Row(Modifier.fillMaxWidth().settingSurface().padding(horizontal = 16.dp, vertical = 12.dp),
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
    val mochi = value.style == FuyaoStyle.MOCHI
    val available = if (mochi) mochiPalettes.keys else Palette.entries
    ChoicePreference(stringResource(R.string.fuyao_palette), if (mochi) value.mochiPalette else value.palette,
        available.map { AppPreferenceOption(it, palettes[it.ordinal], notes[it.ordinal]) },
        { next, _ -> onChange(value.copy(palette = next)) }) { palette ->
        FuyaoTheme(value.copy(palette = palette, motion = false)) { MiniControls() }
    }
    if (mochi) return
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
        value.style in setOf(FuyaoStyle.HOLO_ICS, FuyaoStyle.HOLO_KITKAT, FuyaoStyle.MATERIAL_LOLLIPOP) -> "Roboto"
        else -> "Droid Sans"
    }
    val title = stringResource(R.string.fuyao_font)
    val hint = stringResource(R.string.fuyao_font_fallback)
    val sample = stringResource(R.string.fuyao_font_sample, fontLabel)
    val sampleStyle = AppUiTheme.textStyles.body.copy(fontFamily = sampleFamily)
    val fontChange: (Boolean) -> Unit = { onChange(value.copy(systemFont = it)) }
    if (AppUiTheme.policy.controls == AppControlFamily.Material3) {
        MaterialSwitchRow(title, value.systemFont, fontChange, Modifier, hint, true, Icons.TwoTone.FontDownload) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(hint, style = AppUiTheme.textStyles.body)
                Text(sample, style = sampleStyle)
            }
        }
    } else {
        FuyaoSwitchPreference(title, value.systemFont, fontChange, Icons.TwoTone.FontDownload, summary = hint)
        FuyaoText(sample, Modifier.fillMaxWidth().padding(horizontal = AppUiTheme.spacing.contentInset)
            .padding(bottom = 12.dp), style = sampleStyle, color = AppUiTheme.palette.muted)
    }
}

@Composable
internal fun AccentOptions(current: Accent, available: List<Accent>, choose: (Accent) -> Unit) {
    val names = stringArrayResource(R.array.fuyao_accent_names)
    val selected = current.takeIf { it in available } ?: Accent.Default
    val family = AppUiTheme.policy.controls
    val shape = if (family == AppControlFamily.Lollipop) AppUiTheme.shapes.card.roundedShape() else CircleShape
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
                        val color = when (family) {
                            AppControlFamily.Mochi -> accent.seed() ?: ui.feice.mochi.theme.DefaultKeyColor
                            AppControlFamily.Lollipop -> accent.materialTones()?.primary ?: colorResource(R.color.material_classic_primary)
                            AppControlFamily.Material2 -> {
                                val dark = !androidx.compose.material.MaterialTheme.colors.isLight
                                remember(accent, dark) { accent.roundedColors(dark).primary }
                            }
                            else -> accent.seed() ?: if (selected == Accent.Default) AppUiTheme.palette.accent
                                else AppUiTheme.palette.quietContainer
                        }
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
