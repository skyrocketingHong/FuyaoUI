package ing.fuyaoskyrocket.ui

import ing.fuyaoskyrocket.ui.component.delete.*
import android.content.SharedPreferences
import android.view.Window
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.material3.MaterialTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.twotone.ColorLens
import ing.fuyaoskyrocket.ui.app.*
import ing.fuyaoskyrocket.ui.component.styleChoices
import ing.fuyaoskyrocket.ui.component.FuyaoChoicePreference
import androidx.core.view.WindowCompat
import ing.fuyaoskyrocket.ui.lollipop.LocalLollipopColors

internal val DefaultAppAppearance = Appearance(blur = true, systemFont = false)

@Composable
fun FuyaoAppearanceHost(
    store: SharedPreferences,
    catalog: ThemeCatalog,
    content: @Composable (Appearance, (Appearance) -> Unit) -> Unit,
) = FuyaoAppearanceHost(store, catalog, DefaultAppAppearance, content)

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
    val effects = remember(store) { StoredEffects(store) }
    DisposableEffect(store, catalog, defaults) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { prefs, key ->
            if (!effects.refresh(key)) current = catalog.read(prefs, defaults)
        }
        store.registerOnSharedPreferenceChangeListener(listener)
        onDispose { store.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    CompositionLocalProvider(
        LocalGlassStyle provides effects.glass,
        LocalGlassFinish provides effects.finish,
        LocalTabAnimation provides effects.tabs,
        LocalDeleteMotion provides effects.deletion,
        LocalExitDirection provides effects.direction,
    ) {
        content(current) { next ->
            catalog.save(store, current, next, explicitStyle = next == current)
            current = next
        }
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
        ThemeCatalog(default = defaultStyle)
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
        catalog.styleChoices(), { style, _ -> choose(style) },
        materialIcon = Icons.TwoTone.ColorLens)
}

private data class SystemBarColors(val status: Color, val navigation: Color)

@Composable
private fun systemBarColors(): SystemBarColors = when (AppUiTheme.style) {
    FuyaoStyle.ECLAIR, FuyaoStyle.FROYO -> SystemBarColors(Color(0xffdddddd), Color.Black)
    FuyaoStyle.GINGERBREAD, FuyaoStyle.HOLO_HONEYCOMB, FuyaoStyle.HOLO_ICS,
    FuyaoStyle.HOLO_KITKAT -> SystemBarColors(Color.Black, Color.Black)
    FuyaoStyle.MATERIAL_LOLLIPOP -> SystemBarColors(LocalLollipopColors.current.primaryDark, Color.Black)
    FuyaoStyle.MATERIAL_ROUNDED -> with(androidx.compose.material.MaterialTheme.colors) {
        SystemBarColors(if (isLight) primaryVariant else surface, surface)
    }
    else -> SystemBarColors(AppUiTheme.palette.background, AppUiTheme.palette.background)
}

// The outer navigation host covers stacked tabs, rails and the whole dock. Standalone
// screens own their own system bars. Never paint a second layer inside an embedded preview.
internal val LocalSystemBarsCovered = staticCompositionLocalOf { false }

@Composable
internal fun Modifier.eraSystemBars(insets: WindowInsets = WindowInsets.safeDrawing): Modifier {
    if (AppUiTheme.style.effects || LocalSystemBarsCovered.current) return this
    val colors = systemBarColors()
    var consumed by remember { mutableStateOf(WindowInsets(0)) }
    val safe = insets.exclude(consumed)
    val bars = WindowInsets.systemBars.union(WindowInsets.displayCutout).exclude(consumed)
    return onConsumedWindowInsetsChanged { consumed = it }.drawWithContent {
        drawContent()
        // Limit protection to physical edges. The IME changes content clearance only.
        val top = minOf(safe.getTop(this), bars.getTop(this)).toFloat()
        val bottom = minOf(safe.getBottom(this), bars.getBottom(this)).toFloat()
        val left = minOf(safe.getLeft(this, layoutDirection), bars.getLeft(this, layoutDirection)).toFloat()
        val right = minOf(safe.getRight(this, layoutDirection), bars.getRight(this, layoutDirection)).toFloat()
        if (top > 0) drawRect(colors.status, size = Size(size.width, top))
        if (bottom > 0) drawRect(colors.navigation, Offset(0f, size.height - bottom), Size(size.width, bottom))
        if (left > 0) drawRect(colors.navigation, size = Size(left, size.height))
        if (right > 0) drawRect(colors.navigation, Offset(size.width - right, 0f), Size(right, size.height))
    }
}

@Composable
fun FuyaoSystemBars(window: Window) {
    val view = LocalView.current
    val colors = systemBarColors()
    SideEffect {
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = colors.status.luminance() > .18f
        controller.isAppearanceLightNavigationBars = colors.navigation.luminance() > .18f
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
            // LibChecker's enter timing on the live tree. Never snapshot media or duplicate the graph.
            alpha.animateTo(1f, tween(260, easing = AppMotion.ExpressiveEasing))
        } else {
            previous = style
            alpha.snapTo(1f)
        }
    }
    val fading by remember { derivedStateOf { alpha.value < 1f } }
    val frame = if (fading) Modifier.graphicsLayer { this.alpha = alpha.value } else Modifier
    Box(frame) { content() }
}
