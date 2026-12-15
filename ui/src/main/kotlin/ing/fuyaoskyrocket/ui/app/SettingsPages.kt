package ing.fuyaoskyrocket.ui.app

import android.content.SharedPreferences
import android.os.Build
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.twotone.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ing.fuyaoskyrocket.ui.*
import ing.fuyaoskyrocket.ui.R
import ing.fuyaoskyrocket.ui.component.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

@Composable
private fun SettingsPage(
    title: String,
    back: (() -> Unit)?,
    tabs: Boolean = false,
    safe: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    FuyaoScaffold(topBar = { if (!tabs) FuyaoTopAppBar(title, back = back) }) { padding ->
        Centered {
            FuyaoPage(padding = padding, safe = safe) {
                Spacer(Modifier.height(8.dp))
                content()
                Spacer(Modifier.height(AppUiTheme.spacing.bodyVerticalPadding))
            }
        }
    }
}

@Composable
internal fun AppSettings(
    spec: AppSpec, store: SharedPreferences, appearance: Appearance, tabs: Boolean,
    back: (() -> Unit)?, glass: Boolean, open: (String) -> Unit, navigate: (String) -> Unit,
) {
    val safe = spec.settings.all { it.safeToRecord }
    val layer = if (safe) Modifier.FuyaoNavigationBackdrop() else Modifier
    Box(Modifier.fillMaxSize().then(layer)) {
        SettingsPage(stringResource(R.string.fuyao_settings), back, tabs, safe) {
            Sections(spec.settings, open)
            FuyaoSettingsGroup(stringResource(R.string.fuyao_general)) {
                FuyaoNavigationPreference(stringResource(R.string.fuyao_appearance),
                    { navigate(AppearanceRoute) }, appearance.style.label, materialIcon = Icons.TwoTone.ColorLens)
                if (glass && appearance.style.effects) FuyaoNavigationPreference(
                    stringResource(R.string.fuyao_glass_editor), { navigate(GlassRoute) },
                    materialIcon = Icons.TwoTone.WaterDrop)
                FuyaoLaunchChoice(store)
            }
            FuyaoSettingsGroup("") {
                FuyaoNavigationPreference(stringResource(R.string.fuyao_about), { navigate(AboutRoute) },
                    materialIcon = Icons.TwoTone.Info)
            }
        }
    }
}

@Composable
fun FuyaoLaunchChoice(store: SharedPreferences) {
    var duration by remember(store) { mutableIntStateOf(LaunchDuration.read(store)) }
    val choices = (listOf(0, 300, 500, 800, 1000, 1500, 2000, LaunchDuration.Maximum) + duration).distinct().sorted()
    FuyaoChoicePreference(stringResource(R.string.fuyao_launch), duration,
        choices.map { AppPreferenceOption(it, if (it == 0) stringResource(R.string.fuyao_no_delay) else "$it ms") },
        { millis, _ -> LaunchDuration.save(store, millis); duration = millis }, materialIcon = Icons.TwoTone.Timer)
}

@Composable
internal fun AppearanceSettings(
    appearance: Appearance, catalog: ThemeCatalog, change: (Appearance) -> Unit,
    multiple: Boolean, glass: Boolean, back: () -> Unit,
) {
    SettingsPage(stringResource(R.string.fuyao_appearance), back) {
        DisplayOptions(appearance, change, glassAvailable = null)
        if (appearance.style.effects) {
            ColorControls(appearance, change)
            if (appearance.blur && Build.VERSION.SDK_INT >= 31) {
                FuyaoSettingsGroup("") {
                    ParameterSlider(stringResource(R.string.fuyao_edge_radius), appearance.edgeRadius, 2..32, "dp", materialIcon = Icons.TwoTone.BlurLinear) {
                        change(appearance.copy(edgeRadius = it))
                    }
                }
            }
            if (multiple) NavigationControls(appearance, glass, change)
        }
        StyleOptions(appearance, catalog) { change(appearance.copy(style = it)) }
    }
}

@Composable
private fun ColorControls(value: Appearance, change: (Appearance) -> Unit) {
    val palettes = stringArrayResource(R.array.fuyao_palette_names)
    val available = Accent.entries.filter {
        it != Accent.Wallpaper || Build.VERSION.SDK_INT >= 31
    }
    FuyaoSettingsGroup(stringResource(R.string.fuyao_colors)) {
        AccentOptions(value.accent, available) { change(value.copy(accent = it)) }
        if (value.accent in available && value.accent != Accent.Default) {
            FuyaoChoicePreference(stringResource(R.string.fuyao_palette), value.palette,
                Palette.entries.map { AppPreferenceOption(it, palettes[it.ordinal]) },
                { next, _ -> change(value.copy(palette = next)) }, materialIcon = Icons.TwoTone.Style)
        }
        FuyaoSwitchPreference(stringResource(R.string.fuyao_black), value.pureBlack,
            { change(value.copy(pureBlack = it)) }, materialIcon = Icons.TwoTone.Contrast,
            summary = stringResource(R.string.fuyao_black_hint))
    }
}

@Composable
private fun NavigationControls(value: Appearance, glass: Boolean, change: (Appearance) -> Unit) {
    val options = buildList {
        add(AppPreferenceOption(0, stringResource(R.string.fuyao_native)))
        if (Build.VERSION.SDK_INT >= 31) add(AppPreferenceOption(1, stringResource(R.string.fuyao_transparent)))
        if (glass) add(AppPreferenceOption(2, stringResource(R.string.fuyao_glass_style)))
    }
    if (options.size < 2) return
    val selected = when {
        value.glass && glass -> 2
        value.transparentBar -> 1
        else -> 0
    }
    FuyaoSettingsGroup(stringResource(R.string.fuyao_navigation)) {
        FuyaoChoicePreference(stringResource(R.string.fuyao_bar), selected, options,
            { next, _ -> change(value.copy(glass = next == 2, transparentBar = next == 1)) },
            materialIcon = Icons.TwoTone.Dock)
        if (selected == 1) {
            ParameterSlider(stringResource(R.string.fuyao_glass_blur), value.navigationBlur, 0..36, "dp", materialIcon = Icons.TwoTone.BlurOn) {
                change(value.copy(navigationBlur = it))
            }
            ParameterSlider(stringResource(R.string.fuyao_glass_opacity), value.barOpacity, 10..100, "%", materialIcon = Icons.TwoTone.Opacity) {
                change(value.copy(barOpacity = it))
            }
        }
    }
}

@Composable
internal fun Licenses(extra: List<License>, back: () -> Unit) {
    val items = remember(extra) {
        extra + listOf(
            License("FuyaoUI", "NOTICE", "fuyaoui/NOTICE"),
            License("Fuyao Locale", "AGPL-3.0-only", "fuyaoui/FuyaoLocale-AGPL-3.0.txt"),
            License("Fuyao Locale", "NOTICE", "fuyaoui/FuyaoLocale-NOTICE"),
            License("AndroidX · AOSP · LibChecker · Kyant", "Apache-2.0", "fuyaoui/Apache-2.0.txt"),
            License("MaterialKolor", "MIT", "fuyaoui/MaterialKolor-LICENSE"),
            License("Material Color Utilities", "Apache-2.0", "fuyaoui/MaterialColorUtilities-LICENSE"),
            License("InstallerX Revived", "GPL-3.0-only", "fuyaoui/InstallerX-Revived-GPL-3.0.txt"),
        )
    }
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    val item = items.firstOrNull { it.asset == selected }
    val close: () -> Unit = { if (selected == null) back() else selected = null }
    FuyaoBackHandler(item != null, close)
    key(item?.asset) {
        SettingsPage(item?.name ?: stringResource(R.string.fuyao_licenses), close) {
            if (item == null) {
                FuyaoSettingsGroup("") {
                    items.forEach { file -> FuyaoNavigationPreference(file.name, { selected = file.asset }, file.source,
                        materialIcon = Icons.TwoTone.Copyright) }
                }
            } else {
                val context = LocalContext.current
                val error = stringResource(R.string.fuyao_license_error)
                val text by produceState<String?>(null, item.asset) {
                    value = withContext(Dispatchers.IO) {
                        try { context.assets.open(item.asset).bufferedReader().use { it.readText() } }
                        catch (_: IOException) { error }
                    }
                }
                text?.let { FuyaoInfoRow(item.source, it) } ?: FuyaoCircularProgress()
            }
        }
    }
}
