package ing.fuyaoskyrocket.ui.app

import android.content.SharedPreferences
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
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
                    { navigate(AppearanceRoute) }, appearance.style.label)
                if (glass && appearance.style.effects) FuyaoNavigationPreference(
                    stringResource(R.string.fuyao_glass_editor), { navigate(GlassRoute) })
                FuyaoLaunchChoice(store)
            }
            FuyaoSettingsGroup("") {
                FuyaoNavigationPreference(stringResource(R.string.fuyao_about), { navigate(AboutRoute) })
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
        { millis, _ -> LaunchDuration.save(store, millis); duration = millis })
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
                    ParameterSlider(stringResource(R.string.fuyao_edge_radius), appearance.edgeRadius, 2..32, "dp") {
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
    val accents = stringArrayResource(R.array.fuyao_accent_names)
    val palettes = stringArrayResource(R.array.fuyao_palette_names)
    val available = Accent.entries.filter {
        it != Accent.Wallpaper || Build.VERSION.SDK_INT >= 31
    }
    FuyaoSettingsGroup(stringResource(R.string.fuyao_colors)) {
        val selected = value.accent.takeIf { it in available } ?: Accent.Default
        FuyaoPreference(stringResource(R.string.fuyao_accent), summary = accents[selected.ordinal])
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp)) {
            available.forEach { accent ->
                val color = accent.seed() ?: AppUiTheme.palette.accent
                Box(Modifier.size(48.dp).selectable(selected == accent, role = Role.RadioButton) {
                    change(value.copy(accent = accent))
                }.semantics { contentDescription = accents[accent.ordinal] }, contentAlignment = Alignment.Center) {
                    Box(Modifier.size(34.dp).background(color, CircleShape), contentAlignment = Alignment.Center) {
                        if (selected == accent) AppSymbolIcon(AppSymbol.Check, null,
                            tint = if (color.luminance() > .18f) Color.Black else Color.White)
                        else if (accent == Accent.Default) AppSymbolIcon(AppSymbol.Refresh, null,
                            tint = if (color.luminance() > .18f) Color.Black else Color.White)
                    }
                }
            }
        }
        if (value.accent in available && value.accent != Accent.Default) {
            FuyaoChoicePreference(stringResource(R.string.fuyao_palette), value.palette,
                Palette.entries.map { AppPreferenceOption(it, palettes[it.ordinal]) },
                { next, _ -> change(value.copy(palette = next)) })
        }
        FuyaoSwitchPreference(stringResource(R.string.fuyao_black), value.pureBlack,
            { change(value.copy(pureBlack = it)) })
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
            { next, _ -> change(value.copy(glass = next == 2, transparentBar = next == 1)) })
        if (selected == 1) {
            ParameterSlider(stringResource(R.string.fuyao_glass_blur), value.navigationBlur, 0..36, "dp") {
                change(value.copy(navigationBlur = it))
            }
            ParameterSlider(stringResource(R.string.fuyao_glass_opacity), value.barOpacity, 10..100, "%") {
                change(value.copy(barOpacity = it))
            }
        }
    }
}

@Composable
internal fun AboutScreen(about: About, back: () -> Unit, licenses: () -> Unit) {
    val context = LocalContext.current
    val pm = context.packageManager
    val info = remember(context) { pm.getPackageInfo(context.packageName, 0) }
    val icon = remember(context) { pm.getApplicationIcon(context.applicationInfo).toBitmap(192, 192).asImageBitmap() }
    SettingsPage(stringResource(R.string.fuyao_about), back) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Image(icon, null, Modifier.size(80.dp))
            FuyaoText(pm.getApplicationLabel(context.applicationInfo).toString(), style = AppUiTheme.textStyles.pageTitle)
            val code = if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else info.versionCode.toLong()
            SelectionContainer { FuyaoText("${info.versionName.orEmpty()} ($code)", color = AppUiTheme.palette.muted) }
            about.description?.let { FuyaoText(it) }
        }
        FuyaoSettingsGroup("") {
            about.author?.let { FuyaoPreference(stringResource(R.string.fuyao_author), summary = it) }
            FuyaoInfoRow(stringResource(R.string.fuyao_package), context.packageName)
            about.actions.forEach { ActionEntry(it) }
            FuyaoNavigationPreference(stringResource(R.string.fuyao_licenses), licenses)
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
                    items.forEach { file -> FuyaoNavigationPreference(file.name, { selected = file.asset }, file.source) }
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
