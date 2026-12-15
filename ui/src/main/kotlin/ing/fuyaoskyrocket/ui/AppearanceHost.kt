package ing.fuyaoskyrocket.ui

import android.content.SharedPreferences
import android.view.Window
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.material3.MaterialTheme
import ing.fuyaoskyrocket.ui.component.AppPreferenceOption
import ing.fuyaoskyrocket.ui.component.FuyaoChoicePreference
import androidx.core.view.WindowCompat

@Composable
fun FuyaoAppearanceHost(
    store: SharedPreferences,
    catalog: ThemeCatalog,
    content: @Composable (Appearance, (Appearance) -> Unit) -> Unit,
) = FuyaoAppearanceHost(store, catalog, Appearance(), content)

@Composable
fun FuyaoAppearanceHost(
    store: SharedPreferences,
    catalog: ThemeCatalog,
    defaults: Appearance,
    content: @Composable (Appearance, (Appearance) -> Unit) -> Unit,
) {
    StoredAppearance(store, catalog, defaults) { value, change ->
        FuyaoTheme(value) { content(value, change) }
    }
}

@Composable
private fun StoredAppearance(
    store: SharedPreferences,
    catalog: ThemeCatalog,
    defaults: Appearance,
    content: @Composable (Appearance, (Appearance) -> Unit) -> Unit,
) {
    var current by remember(store, catalog, defaults) { mutableStateOf(catalog.read(store, defaults)) }
    DisposableEffect(store, catalog, defaults) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { prefs, _ -> current = catalog.read(prefs, defaults) }
        store.registerOnSharedPreferenceChangeListener(listener)
        onDispose { store.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    content(current) { next ->
        catalog.save(store, current, next, explicitStyle = next == current)
        current = next
    }
}

private val LocalStyleSelection = compositionLocalOf<Pair<ThemeCatalog, (FuyaoStyle) -> Unit>?> { null }

/** For existing apps whose model owns display mode, Material colors and effect preferences. */
@Composable
fun FuyaoStyleHost(
    mode: DisplayMode = DisplayMode.SYSTEM,
    blur: Boolean = true,
    glass: Boolean = false,
    defaultStyle: FuyaoStyle = FuyaoStyle.MATERIAL_YOU,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val store = remember(context) { context.getSharedPreferences("app_theme", 0) }
    val catalog = remember(defaultStyle) {
        ThemeCatalog(listOf(FuyaoStyle.MATERIAL_YOU, FuyaoStyle.MIUIX), defaultStyle)
    }
    StoredAppearance(store, catalog, Appearance()) { value, change ->
        val choose: (FuyaoStyle) -> Unit = { change(value.copy(style = it)) }
        CompositionLocalProvider(LocalStyleSelection provides (catalog to choose)) {
            FuyaoTheme(value.copy(mode = mode, blur = blur, glass = glass, transparentBar = blur),
                materialColors = MaterialTheme.colorScheme, content = content)
        }
    }
}

@Composable
fun FuyaoStylePreference() {
    val (catalog, choose) = checkNotNull(LocalStyleSelection.current) { "Wrap this host in FuyaoStyleHost" }
    FuyaoChoicePreference(stringResource(R.string.fuyao_style), LocalAppearance.current.style,
        catalog.styles.map { AppPreferenceOption(it, it.label) }, { style, _ -> choose(style) })
}

@Composable
fun FuyaoSystemBars(window: Window) {
    val view = LocalView.current
    val light = AppUiTheme.palette.background.luminance() > .4f
    SideEffect {
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = light
        controller.isAppearanceLightNavigationBars = light
    }
}

@Composable
fun FuyaoThemeReveal(content: @Composable () -> Unit) {
    val style = LocalAppearance.current.style
    val motion = LocalAppMotionEnabled.current
    val alpha = remember { Animatable(1f) }
    var previous by remember { mutableStateOf(style) }
    LaunchedEffect(style, motion) {
        if (previous != style && motion) {
            previous = style
            if (alpha.value == 1f) alpha.snapTo(.72f)
            alpha.animateTo(1f, tween(180))
        } else {
            previous = style
            alpha.snapTo(1f)
        }
    }
    Box(Modifier.graphicsLayer { this.alpha = alpha.value }) { content() }
}
