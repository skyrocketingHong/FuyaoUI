package ing.fuyaoskyrocket.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.LocalIndication
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.compositeOver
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
import ing.fuyaoskyrocket.ui.component.MiuixOs4AppTheme

/** Null preserves the host blur switch for low-level navigation integrations. */
val LocalGlassStyle = compositionLocalOf<GlassStyle?> { null }
/** Overrides are scoped to the host or an individual Catalog pane. */
enum class GlassFinish { Theme, Fuyao, Regular, Thick, Frosted }
val LocalGlassFinish = compositionLocalOf { GlassFinish.Theme }
internal const val GlassFinishKey = "glass.mochi_toolbar_finish"

private val LocalInTheme = staticCompositionLocalOf { false }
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
    val nested = LocalInTheme.current
    val dark = appearance.mode.isDark()
    val stableContent = rememberUpdatedState(content)
    val page = remember { movableContentOf { stableContent.value() } }
    // Native controls are rendered by their own backend. A workspace can also host
    // Material fields, dialogs or custom content reading the ambient foreground.
    // Keep that content inside the same movable group across style changes.
    val body: @Composable () -> Unit = {
        if (AppUiTheme.policy.controls == AppControlFamily.Material3) page()
        else WorkspaceColors(dark, page)
    }
    CompositionLocalProvider(
        LocalInTheme provides true,
        LocalAppearance provides appearance,
        LocalViewportOverlay provides null,
        LocalGlassButton provides null,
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
            FuyaoStyle.MOCHI -> ing.fuyaoskyrocket.ui.mochi.MochiAppTheme(dark, body)
            FuyaoStyle.MIUIX -> MiuixAppTheme(dark, content = body)
            FuyaoStyle.MIUIX_OS4 -> MiuixOs4AppTheme(dark, nested, body)
        }
    }
}

@Composable
private fun WorkspaceColors(dark: Boolean, content: @Composable () -> Unit) {
    val palette = AppUiTheme.palette
    val indication = LocalIndication.current
    val colors = remember(dark, palette) {
        val base = if (dark) darkColorScheme() else lightColorScheme()
        with(palette) {
            val panel = secondarySurface.compositeOver(background)
            base.copy(
                background = background, onBackground = foreground,
                surface = surface.compositeOver(background), onSurface = surfaceContent,
                surfaceVariant = panel, onSurfaceVariant = muted,
                surfaceContainerLowest = background, surfaceContainerLow = panel,
                surfaceContainer = panel, surfaceContainerHigh = panel, surfaceContainerHighest = panel,
                primary = accent, onPrimary = onAccent, surfaceTint = accent,
                primaryContainer = selected.compositeOver(background), onPrimaryContainer = onSelected,
                secondaryContainer = selected.compositeOver(background), onSecondaryContainer = onSelected,
                outlineVariant = divider,
            )
        }
    }
    MaterialTheme(colorScheme = colors) {
        // Preserve the era's pressed state and ripple.
        CompositionLocalProvider(LocalIndication provides indication,
            LocalContentColor provides palette.foreground, content = content)
    }
}
