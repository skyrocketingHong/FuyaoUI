package ing.fuyaoskyrocket.ui.app

import android.content.SharedPreferences
import android.os.Build
import androidx.core.content.edit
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
internal fun SettingsPage(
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
    spec: AppSpec, binding: SettingsBinding, tabs: Boolean,
    back: (() -> Unit)?, open: (String) -> Unit, navigate: (String) -> Unit,
) {
    SettingsPage(stringResource(R.string.fuyao_settings), back, tabs, spec.settings.all { it.safeToRecord }) {
        Sections(spec.settings, open)
        SettingsScope(binding, spec.hasPrimaryNavigation, navigate).Content()
    }
}

@Composable
internal fun accentSummary(value: Appearance): String {
    val names = stringArrayResource(R.array.fuyao_accent_names)
    val wallpaper = value.style.effects && Build.VERSION.SDK_INT >= 31
    val accent = when {
        value.accent == Accent.Wallpaper && !wallpaper -> Accent.Default
        value.accent == Accent.Default && wallpaper && value.style != FuyaoStyle.MIUIX -> Accent.Wallpaper
        else -> value.accent
    }
    val seed = value.customSeed?.takeIf { AppUiTheme.policy.controls == AppControlFamily.Material3 &&
        value.accent != Accent.Wallpaper }
    val name = if (seed == null) names[accent.ordinal] else "#%06X".format(seed and 0xffffff)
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
internal fun MotionSettings(binding: SettingsBinding, destinations: List<Destination>, back: () -> Unit) {
    val value = binding.value
    val change = binding.change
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
                if (value.backAnimation == BackAnimation.Scale) {
                    val labels = stringArrayResource(R.array.fuyao_exit_directions)
                    FuyaoChoicePreference(stringResource(R.string.fuyao_exit_direction), LocalExitDirection.current,
                        ExitDirection.entries.map { AppPreferenceOption(it, labels[it.ordinal]) },
                        { next, _ -> binding.store.edit { putString(BackExitKey, next.name) } }, materialIcon = Icons.TwoTone.SwapHoriz)
                }
            }
        }
        if (!multiple && LocalGlassButtonFactory.current != null &&
            Build.VERSION.SDK_INT >= 33 && androidx.compose.ui.platform.LocalView.current.isHardwareAccelerated) {
            FuyaoSettingsGroup("") {
                FuyaoSwitchPreference(stringResource(R.string.fuyao_glass_toolbar), value.glass,
                    { change(value.copy(glass = it)) }, materialIcon = Icons.TwoTone.WaterDrop)
            }
        }
        if (multiple) {
            NavigationControls(value, destinations, binding.glassBar, change)
            SettingsReveal(value.motion) {
                TabAnimationChoices(LocalTabAnimation.current) {
                    binding.store.edit { putString(TabAnimationKey, it.name) }
                }
            }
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
