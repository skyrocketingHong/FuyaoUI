package ing.fuyaoskyrocket.ui.app

import android.content.SharedPreferences
import android.os.Build
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.twotone.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.stringArrayResource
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
    SettingsScaffold(title, back, tabs, safe) { padding ->
        Centered {
            FuyaoPage(padding = padding, safe = safe) {
                if (AppUiTheme.policy.controls != AppControlFamily.Material3) Spacer(Modifier.height(8.dp))
                content()
                Spacer(Modifier.height(AppUiTheme.spacing.bodyVerticalPadding))
            }
        }
    }
}

@Composable
internal fun AppSettings(
    spec: AppSpec, store: SharedPreferences, appearance: Appearance, tabs: Boolean,
    catalog: ThemeCatalog, change: (Appearance) -> Unit,
    back: (() -> Unit)?, glass: Boolean, open: (String) -> Unit, navigate: (String) -> Unit,
) {
    val safe = spec.settings.all { it.safeToRecord }
    SettingsPage(stringResource(R.string.fuyao_settings), back, tabs, safe) {
        Sections(spec.settings, open)
        FuyaoSettingsGroup(stringResource(R.string.fuyao_personalize)) {
            FuyaoNavigationPreference(stringResource(R.string.fuyao_appearance),
                { navigate(AppearanceRoute) }, appearance.mode.label(), materialIcon = Icons.TwoTone.Brightness6)
            if (catalog.styles.size > 1) FuyaoNavigationPreference(stringResource(R.string.fuyao_style),
                { navigate(StylesRoute) }, appearance.style.label, materialIcon = Icons.TwoTone.Style)
            if (appearance.style.hasAccent) FuyaoNavigationPreference(stringResource(R.string.fuyao_accent),
                { navigate(ColorsRoute) }, accentSummary(appearance), materialIcon = Icons.TwoTone.ColorLens)
        }
        FuyaoSettingsGroup(stringResource(R.string.fuyao_behavior)) {
            if (appearance.style.effects) {
                val title = if (spec.hasPrimaryNavigation) R.string.fuyao_navigation_motion else R.string.fuyao_motion_only
                val motion = if (!appearance.motion) stringResource(R.string.fuyao_motion_disabled)
                    else stringArrayResource(R.array.fuyao_back_animations)[appearance.backAnimation.ordinal]
                FuyaoNavigationPreference(stringResource(title), { navigate(MotionRoute) },
                    motion, materialIcon = Icons.TwoTone.Animation)
                if (glass) FuyaoNavigationPreference(stringResource(R.string.fuyao_glass_editor),
                    { navigate(GlassRoute) }, stringResource(R.string.fuyao_glass_hint),
                    materialIcon = Icons.TwoTone.WaterDrop)
            } else MotionChoice(appearance, change)
            FuyaoLaunchChoice(store)
        }
        FuyaoSettingsGroup("") {
            FuyaoNavigationPreference(stringResource(R.string.fuyao_about), { navigate(AboutRoute) },
                appVersion(), materialIcon = Icons.TwoTone.Info)
        }
    }
}

@Composable
private fun accentSummary(value: Appearance): String {
    val names = stringArrayResource(R.array.fuyao_accent_names)
    val wallpaper = value.style.effects && Build.VERSION.SDK_INT >= 31
    val accent = when {
        value.accent == Accent.Wallpaper && !wallpaper -> Accent.Default
        value.accent == Accent.Default && wallpaper && value.style != FuyaoStyle.MIUIX -> Accent.Wallpaper
        else -> value.accent
    }
    val name = names[accent.ordinal]
    if (!value.style.effects || value.style == FuyaoStyle.MIUIX && accent == Accent.Default) return name
    return name + " · " + stringArrayResource(R.array.fuyao_palette_names)[value.palette.ordinal]
}

@Composable
fun FuyaoLaunchChoice(store: SharedPreferences) {
    var duration by remember(store) { mutableIntStateOf(LaunchDuration.read(store)) }
    FuyaoLaunchChoice(duration) { millis ->
        LaunchDuration.save(store, millis)
        duration = millis
    }
}

@Composable
fun FuyaoLaunchChoice(duration: Int, onChange: (Int) -> Unit) {
    val choices = (listOf(0, 300, 500, 800, 1000, 1500, 2000, LaunchDuration.Maximum) + duration).distinct().sorted()
    FuyaoChoicePreference(stringResource(R.string.fuyao_launch), duration,
        choices.map { AppPreferenceOption(it, if (it == 0) stringResource(R.string.fuyao_no_delay) else "$it ms") },
        { millis, _ -> onChange(millis) }, materialIcon = Icons.TwoTone.Timer)
}

@Composable
internal fun AppearanceSettings(appearance: Appearance, change: (Appearance) -> Unit, back: () -> Unit) {
    SettingsPage(stringResource(R.string.fuyao_appearance), back) { DisplayOptions(appearance, change) }
}

@Composable
internal fun StyleSettings(value: Appearance, catalog: ThemeCatalog, change: (Appearance) -> Unit, back: () -> Unit) {
    SettingsPage(stringResource(R.string.fuyao_style), back) {
        StyleOptions(value, catalog) { change(value.copy(style = it)) }
    }
}

@Composable
internal fun ColorSettings(
    value: Appearance, catalog: ThemeCatalog, store: SharedPreferences, change: (Appearance) -> Unit, back: () -> Unit,
) {
    SettingsPage(stringResource(R.string.fuyao_accent), back) {
        ColorOptions(value, change) { catalog.previousManualAccent(store) }
    }
}

@Composable
internal fun MotionSettings(
    value: Appearance, change: (Appearance) -> Unit, destinations: List<Destination>, glass: GlassBar?,
    tabAnimation: TabAnimation, setTabAnimation: (TabAnimation) -> Unit, back: () -> Unit,
) {
    val multiple = destinations.size > 1
    val heading = if (multiple) R.string.fuyao_navigation_motion else R.string.fuyao_motion_only
    SettingsPage(stringResource(heading), back) {
        FuyaoSettingsGroup(stringResource(R.string.fuyao_transitions)) {
            MotionChoice(value, change)
            DisclosureContent(value.motion) {
                val names = stringArrayResource(R.array.fuyao_back_animations)
                val hints = stringArrayResource(R.array.fuyao_transition_hints)
                val title = stringResource(if (Build.VERSION.SDK_INT >= 34) R.string.fuyao_predictive_animation
                    else R.string.fuyao_back_animation)
                ChoicePreference(title, value.backAnimation, BackAnimation.entries.map {
                    AppPreferenceOption(it, names[it.ordinal], hints[it.ordinal])
                }, { option, _ -> change(value.copy(backAnimation = option)) }) { animation ->
                    BackPreview(value.style, animation)
                }
            }
        }
        if (multiple) {
            NavigationControls(value, destinations, glass, change)
            SettingsReveal(value.motion) { TabAnimationChoices(tabAnimation, setTabAnimation) }
        }
    }
}

@Composable
private fun NavigationControls(
    value: Appearance, destinations: List<Destination>, glass: GlassBar?, change: (Appearance) -> Unit,
) {
    val options = buildList {
        add(AppPreferenceOption(0, stringResource(R.string.fuyao_native)))
        if (Build.VERSION.SDK_INT >= 31) add(AppPreferenceOption(1, stringResource(R.string.fuyao_transparent)))
        if (glass != null) add(AppPreferenceOption(2, stringResource(R.string.fuyao_glass_style)))
    }
    if (options.size < 2) return
    val selected = when {
        value.glass && glass != null -> 2
        value.transparentBar -> 1
        else -> 0
    }
    FuyaoSettingsGroup(stringResource(R.string.fuyao_bar), Modifier.selectableGroup()) {
        options.forEach { option ->
            val candidate = value.copy(glass = option.value == 2, transparentBar = option.value == 1)
            PreviewChoice(option.title, selected == option.value, {
                if (option.value != selected) change(candidate)
            }) {
                // Use the installed renderer, the real destinations and the current optical settings.
                CompositionLocalProvider(LocalAppearance provides candidate) {
                    FuyaoNavigationHost(destinations, destinations.first().id, {}, useRail = false, glassBar = glass) {
                        FuyaoNavigationBackdrop(Modifier.fillMaxSize()) { MiniControls(underBar = true) }
                    }
                }
            }
        }
        DisclosureContent(selected == 1) {
            ParameterSlider(stringResource(R.string.fuyao_glass_blur), value.navigationBlur, 0..36, "dp",
                materialIcon = Icons.TwoTone.BlurOn) {
                if (selected == 1) change(value.copy(navigationBlur = it))
            }
            ParameterSlider(stringResource(R.string.fuyao_glass_opacity), value.barOpacity, 10..100, "%",
                materialIcon = Icons.TwoTone.Opacity) {
                if (selected == 1) change(value.copy(barOpacity = it))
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
