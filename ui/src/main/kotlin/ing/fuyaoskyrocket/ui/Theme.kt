package ing.fuyaoskyrocket.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.*
import androidx.compose.ui.unit.dp
import ing.fuyaoskyrocket.ui.eclair.EclairAppTheme
import ing.fuyaoskyrocket.ui.holo.HoloAppTheme
import ing.fuyaoskyrocket.ui.honeycomb.HoneycombAppTheme
import ing.fuyaoskyrocket.ui.kitkat.KitKatAppTheme
import ing.fuyaoskyrocket.ui.lollipop.LollipopAppTheme
import ing.fuyaoskyrocket.ui.material.MaterialAppTheme
import ing.fuyaoskyrocket.ui.material2.RoundedMaterialTheme
import ing.fuyaoskyrocket.ui.miuix.MiuixAppTheme

/** Null preserves the host blur switch for low-level navigation integrations. */
val LocalGlassStyle = compositionLocalOf<GlassStyle?> { null }
val LocalAppearance = compositionLocalOf { Appearance() }
val LocalDockHeight = compositionLocalOf { 0.dp }

@Composable internal fun glassNavigationBarClearance() = LocalDockHeight.current
@Composable internal fun isGlassNavigationBarVisible() = LocalDockHeight.current > 0.dp

@Composable
internal fun DisplayMode.isDark(): Boolean = when (this) {
    DisplayMode.SYSTEM -> isSystemInDarkTheme()
    DisplayMode.DARK -> true
    DisplayMode.LIGHT -> false
}

@Composable
fun FuyaoTheme(appearance: Appearance, materialColors: androidx.compose.material3.ColorScheme? = null, content: @Composable () -> Unit) {
    val dark = appearance.mode.isDark()
    val stableContent = rememberUpdatedState(content)
    val body = remember { movableContentOf { stableContent.value() } }
    CompositionLocalProvider(
        LocalAppearance provides appearance,
        LocalAppMotionEnabled provides (appearance.motion && rememberSystemMotionEnabled()),
    ) {
        when (appearance.style) {
            FuyaoStyle.ECLAIR -> EclairAppTheme(dark, era = FuyaoStyle.ECLAIR, content = body)
            FuyaoStyle.FROYO -> FroyoTheme(dark, body)
            FuyaoStyle.GINGERBREAD -> GingerbreadTheme(dark, body)
            FuyaoStyle.HOLO_HONEYCOMB -> HoneycombAppTheme(dark, body)
            FuyaoStyle.HOLO_ICS -> HoloAppTheme(dark, body)
            FuyaoStyle.HOLO_KITKAT -> KitKatAppTheme(dark, body)
            FuyaoStyle.MATERIAL_LOLLIPOP -> LollipopAppTheme(dark, body)
            FuyaoStyle.MATERIAL_ROUNDED -> RoundedMaterialTheme(dark, body)
            FuyaoStyle.MATERIAL_YOU -> MaterialAppTheme(dark, colors = materialColors, content = body)
            FuyaoStyle.MATERIAL3_EXPRESSIVE -> MaterialAppTheme(dark, expressive = true, colors = materialColors, content = body)
            FuyaoStyle.MIUIX -> MiuixAppTheme(dark, body)
        }
    }
}
