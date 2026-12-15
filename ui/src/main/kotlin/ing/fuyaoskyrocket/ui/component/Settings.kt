package ing.fuyaoskyrocket.ui.component

import android.os.Build
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import ing.fuyaoskyrocket.ui.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import ing.fuyaoskyrocket.ui.*
import ing.fuyaoskyrocket.ui.eclair.EclairSearchField
import ing.fuyaoskyrocket.ui.eclair.EclairFont
import ing.fuyaoskyrocket.ui.holo.HoloTextField
import ing.fuyaoskyrocket.ui.lollipop.LollipopSearchField
import top.yukonga.miuix.kmp.preference.SwitchPreference

@Composable
fun FuyaoSettingsGroup(title: String, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val spacing = AppUiTheme.spacing
    val family = AppUiTheme.policy.controls
    Column(modifier.fillMaxWidth().padding(horizontal = spacing.paneOuterInset)
        .padding(bottom = if (spacing.paneOuterInset > 0.dp) 8.dp else 0.dp)) {
        if (title.isNotBlank()) FuyaoSectionHeading(title)
        when (family) {
            AppControlFamily.Material3, AppControlFamily.Miuix ->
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
) {
    val submit: (Boolean) -> Unit = { if (enabled && it != checked) onChange(it) }
    if (AppUiTheme.policy.controls == AppControlFamily.Miuix) {
        SwitchPreference(title = title, summary = summary, checked = checked, enabled = enabled,
            modifier = modifier, onCheckedChange = submit)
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
fun FuyaoNavigationPreference(title: String, onOpen: () -> Unit, summary: String? = null) {
    if (AppUiTheme.policy.controls == AppControlFamily.Miuix) {
        top.yukonga.miuix.kmp.preference.ArrowPreference(title = title, summary = summary, onClick = onOpen)
    } else {
        FuyaoPreference(title, summary = summary, onClick = onOpen,
            trailing = { AppSymbolIcon(AppSymbol.Forward, null) })
    }
}

@Composable
fun FuyaoTextField(value: String, onChange: (String) -> Unit, label: String, modifier: Modifier = Modifier) {
    when (AppUiTheme.policy.controls) {
        AppControlFamily.Eclair -> EclairSearchField(value, onChange, label, modifier, ImeAction.Done)
        AppControlFamily.Lollipop -> LollipopSearchField(value, onChange, label, modifier, imeAction = ImeAction.Done)
        AppControlFamily.Holo -> HoloTextField(value, onChange, modifier, hintText = label,
            fieldDescription = label, imeAction = ImeAction.Done)
        AppControlFamily.Material2 -> androidx.compose.material.OutlinedTextField(
            value, onChange, modifier, label = { FuyaoText(label) }, singleLine = true)
        AppControlFamily.Material3 -> androidx.compose.material3.OutlinedTextField(
            value, onChange, modifier, label = { FuyaoText(label) }, singleLine = true)
        AppControlFamily.Miuix -> top.yukonga.miuix.kmp.basic.TextField(
            value = value, onValueChange = onChange, modifier = modifier, label = label, singleLine = true)
    }
}

@Composable
fun FuyaoSlider(value: Float, onChange: (Float) -> Unit, label: String, modifier: Modifier = Modifier) {
    val control = modifier.semantics { contentDescription = label }
    when (AppUiTheme.policy.controls) {
        AppControlFamily.Material3 -> androidx.compose.material3.Slider(value, onChange, control)
        AppControlFamily.Material2 -> androidx.compose.material.Slider(value, onChange, control)
        AppControlFamily.Miuix -> top.yukonga.miuix.kmp.basic.Slider(value, onChange, control)
        else -> Row(control) {
            FuyaoButton("−", { onChange((value - .05f).coerceAtLeast(0f)) }, enabled = value > 0)
            FuyaoButton("+", { onChange((value + .05f).coerceAtMost(1f)) }, enabled = value < 1)
        }
    }
}

@Composable
fun FuyaoSliderPreference(title: String, value: Float, onChange: (Float) -> Unit) {
    Column(Modifier.padding(horizontal = AppUiTheme.spacing.contentInset, vertical = 8.dp)) {
        FuyaoText("$title  ${(value * 100).toInt()}%")
        FuyaoSlider(value, onChange, title)
    }
}

@Composable
fun FuyaoTextPreference(title: String, value: String, onChange: (String) -> Unit) {
    FuyaoTextField(value, onChange, title, Modifier.fillMaxWidth().padding(horizontal = AppUiTheme.spacing.contentInset, vertical = 12.dp))
}

@Composable
fun FuyaoInfoRow(title: String, value: String) {
    Column(Modifier.fillMaxWidth().padding(horizontal = AppUiTheme.spacing.contentInset, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)) {
        FuyaoText(title, style = AppUiTheme.textStyles.itemTitle)
        SelectionContainer {
            FuyaoText(value, style = AppUiTheme.textStyles.body.copy(fontFamily = FontFamily.Monospace))
        }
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
    DisplayOptions(value, onChange, glassAvailable)
    StyleOptions(value, catalog, onStyle)
}

@Composable
internal fun StyleOptions(value: Appearance, catalog: ThemeCatalog, onStyle: (FuyaoStyle) -> Unit) {
    FuyaoSettingsGroup(stringResource(R.string.fuyao_style)) {
        catalog.styles.forEach { style ->
            FuyaoChoiceRow(style.label, null, value.style == style, { onStyle(style) },
                titleMaxLines = Int.MAX_VALUE)
        }
    }
}

@Composable
internal fun DisplayOptions(value: Appearance, onChange: (Appearance) -> Unit, glassAvailable: Boolean?) {
    FuyaoSettingsGroup(stringResource(R.string.fuyao_display)) {
        val names = listOf(R.string.fuyao_system, R.string.fuyao_light, R.string.fuyao_dark)
        FuyaoChoicePreference(stringResource(R.string.fuyao_mode), value.mode,
            DisplayMode.entries.map { AppPreferenceOption(it, stringResource(names[it.ordinal])) },
            { mode, _ -> onChange(value.copy(mode = mode)) })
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
        FuyaoSwitchPreference(stringResource(R.string.fuyao_font), value.systemFont,
            { onChange(value.copy(systemFont = it)) },
            summary = stringResource(R.string.fuyao_font_fallback))
        FuyaoText(stringResource(R.string.fuyao_font_sample, fontLabel), Modifier.fillMaxWidth()
            .padding(horizontal = AppUiTheme.spacing.contentInset).padding(bottom = 12.dp),
            style = AppUiTheme.textStyles.body.copy(fontFamily = sampleFamily),
            color = AppUiTheme.palette.muted)
        FuyaoSwitchPreference(stringResource(R.string.fuyao_motion), value.motion,
            { onChange(value.copy(motion = it)) })
        FuyaoSwitchPreference(stringResource(R.string.fuyao_blur), value.blur,
            { onChange(value.copy(blur = it)) }, enabled = value.style.effects && Build.VERSION.SDK_INT >= 31)
        if (glassAvailable != null) FuyaoSwitchPreference(stringResource(R.string.fuyao_glass), value.glass,
            { onChange(value.copy(glass = it)) }, enabled = value.style.effects && glassAvailable)
    }
}
