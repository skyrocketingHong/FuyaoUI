package ing.fuyaoskyrocket.ui.mochi

import androidx.compose.runtime.*
import ing.fuyaoskyrocket.ui.*
import ing.fuyaoskyrocket.ui.material.ModernPresentationPolicy
import ui.feice.mochi.anim.LocalMochiReduceMotion
import ui.feice.mochi.list.MochiListDefaults
import ui.feice.mochi.theme.*

internal val mochiPalettes = mapOf(
    Palette.Tonal to PaletteStyle.TonalSpot,
    Palette.Vibrant to PaletteStyle.Vibrant,
    Palette.Expressive to PaletteStyle.Expressive,
    Palette.Neutral to PaletteStyle.Neutral,
    Palette.Fidelity to PaletteStyle.Fidelity,
    Palette.Content to PaletteStyle.Content,
)

internal val Appearance.mochiPalette get() = palette.takeIf { it in mochiPalettes } ?: Palette.Tonal

@Composable
internal fun MochiAppTheme(dark: Boolean, content: @Composable () -> Unit) {
    val appearance = LocalAppearance.current
    val seed = appearance.accent.seed() ?: DefaultKeyColor
    val style = mochiPalettes.getValue(appearance.mochiPalette)
    val contrast = appearance.contrast.level
    val scheme = remember(seed, dark, style, contrast, appearance.pureBlack) {
        if (dark) darkColorScheme(seed, style, contrast, appearance.pureBlack)
        else lightColorScheme(seed, style, contrast)
    }
    val motion = LocalAppMotionEnabled.current
    CompositionLocalProvider(LocalMochiReduceMotion provides if (motion) null else true) {
        // Window colour mode, system bars, scroll edge and glass belong to FuyaoUI.
        MochiHostTheme(scheme, defaultTextStyles(), defaultShapes(), materials = MochiMaterials(scrollEdge = null)) {
            val rows = MochiListDefaults.colors()
            val text = MochiTheme.textStyles
            val values = remember(scheme, rows, text) {
                AppUiThemeValues(
                    palette = with(scheme) {
                        AppPalette(
                            background = background, foreground = onBackground,
                            surface = surface, surfaceContent = onSurface,
                            secondarySurface = rows.container, secondaryContent = rows.content,
                            muted = rows.secondary, accent = primary, onAccent = onPrimary,
                            selected = primaryContainer, onSelected = onPrimaryContainer,
                            quietContainer = surfaceContainerHigh, quietContent = onSurfaceVariant,
                            error = errorContainer, onError = onErrorContainer, divider = rows.divider,
                        )
                    },
                    textStyles = with(text) { AppTextStyles(navTitle, titleMedium, bodyLarge, bodyMedium, labelLarge) },
                    style = FuyaoStyle.MOCHI,
                    metrics = AppUiMetrics.Modern.copy(listPreferredItemPaddingHorizontal = MochiListDefaults.RowPadding),
                    policy = ModernPresentationPolicy.copy(controls = AppControlFamily.Mochi),
                )
            }
            CompositionLocalProvider(LocalAppUiTheme provides values, content = content)
        }
    }
}
