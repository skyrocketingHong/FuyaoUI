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
    var current by remember(store, catalog, defaults) { mutableStateOf(catalog.read(store, defaults)) }
    DisposableEffect(store, catalog, defaults) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { prefs, _ -> current = catalog.read(prefs, defaults) }
        store.registerOnSharedPreferenceChangeListener(listener)
        onDispose { store.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    FuyaoTheme(current) {
        content(current) { next ->
            catalog.save(store, current, next, explicitStyle = next == current)
            current = next
        }
    }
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
