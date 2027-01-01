package ing.fuyaoskyrocket.ui.miuix

import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import ing.fuyaoskyrocket.ui.LocalAppearance
import ing.fuyaoskyrocket.ui.Palette
import ing.fuyaoskyrocket.ui.ColorSpecVersion
import top.yukonga.miuix.kmp.theme.ThemeColorSpec
import ing.fuyaoskyrocket.ui.seed
import top.yukonga.miuix.kmp.theme.ThemePaletteStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.text.font.FontWeight
import ing.fuyaoskyrocket.ui.AppPalette
import ing.fuyaoskyrocket.ui.AppTextStyles
import ing.fuyaoskyrocket.ui.AppControlFamily
import ing.fuyaoskyrocket.ui.component.MiuixRenderers
import ing.fuyaoskyrocket.ui.component.SkinRenderers
import ing.fuyaoskyrocket.ui.AppUiMetrics
import ing.fuyaoskyrocket.ui.AppUiThemeValues
import ing.fuyaoskyrocket.ui.LocalAppUiTheme
import ing.fuyaoskyrocket.ui.material.ModernPresentationPolicy
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.Colors as MiuixColors
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController

/**
 * Miuix backend theme installation. Uses the controller overload because it also
 * provides the miuix LocalContentColor and LocalColorSchemeMode; the colors-only
 * overload leaves LocalContentColor at its black default, which breaks miuix icon
 * tints in dark mode. The neutral [LocalAppUiTheme] roles are derived from
 * MiuixTheme inside the composition, never cached statically.
 */
@Composable
internal fun MiuixAppTheme(
    darkTheme: Boolean,
    renderers: SkinRenderers = MiuixRenderers,
    content: @Composable () -> Unit,
) {
    val appearance = LocalAppearance.current
    val seed = appearance.accent.seed()
    val controller = remember(darkTheme, seed, appearance.palette, appearance.colorSpec) {
        ThemeController(
            // The host already resolved Light/Dark/System; do not override it.
            colorSchemeMode = when {
                seed != null && darkTheme -> ColorSchemeMode.MonetDark
                seed != null -> ColorSchemeMode.MonetLight
                darkTheme -> ColorSchemeMode.Dark
                else -> ColorSchemeMode.Light
            },
            keyColor = seed,
            colorSpec = if (appearance.palette.effectiveSpec(appearance.colorSpec) == ColorSpecVersion.V2025)
                ThemeColorSpec.Spec2025 else ThemeColorSpec.Spec2021,
            paletteStyle = when (appearance.palette) {
                Palette.Tonal -> ThemePaletteStyle.TonalSpot
                Palette.Vibrant -> ThemePaletteStyle.Vibrant
                Palette.Expressive -> ThemePaletteStyle.Expressive
                Palette.Neutral -> ThemePaletteStyle.Neutral
                Palette.Monochrome -> ThemePaletteStyle.Monochrome
                Palette.Rainbow -> ThemePaletteStyle.Rainbow
                Palette.FruitSalad -> ThemePaletteStyle.FruitSalad
                Palette.Fidelity -> ThemePaletteStyle.Fidelity
                Palette.Content -> ThemePaletteStyle.Content
                // The controller automatically uses Spec 2026 for CMF.
                Palette.Cmf -> ThemePaletteStyle.Cmf
            },
            isDark = darkTheme,
        )
    }
    MiuixTheme(controller = controller) {
        if (darkTheme && appearance.pureBlack) {
            MiuixTheme(colors = MiuixTheme.colorScheme.copy(surface = Color.Black)) {
                MiuixRoles(renderers, content)
            }
        } else MiuixRoles(renderers, content)
    }
}

@Composable
private fun MiuixRoles(renderers: SkinRenderers, content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalAppUiTheme provides AppUiThemeValues(
            palette = MiuixTheme.colorScheme.toAppPalette(),
            textStyles = miuixAppTextStyles(),
            style = LocalAppearance.current.style,
            renderers = renderers,
            metrics = AppUiMetrics.Modern.copy(listPreferredItemPaddingHorizontal = 16.dp, toolbarHeight = 50.dp, iconButtonSize = 40.dp),
            policy = ModernPresentationPolicy.copy(controls = AppControlFamily.Miuix),
        ),
    ) {
        content()
    }
}

/** Miuix source of the neutral roles, per plans/round-4/012 and round-5/020. */
internal fun MiuixColors.toAppPalette(): AppPalette = AppPalette(
    // Match miuix Scaffold and Card: surface is the page, surfaceContainer the group.
    background = surface,
    foreground = onSurface,
    surface = surface,
    surfaceContent = onSurface,
    secondarySurface = surfaceContainer,
    secondaryContent = onSurfaceContainer,
    muted = onSurfaceVariantSummary,
    accent = primary,
    onAccent = onPrimary,
    // Selection stays NEUTRAL in miuix (secondaryVariant); blue stays reserved
    // for primary actions and the selection check itself (round-5 020).
    selected = secondaryVariant,
    onSelected = onSecondaryVariant,
    quietContainer = secondaryVariant,
    quietContent = onSecondaryVariant,
    error = errorContainer,
    onError = onErrorContainer,
    divider = dividerLine,
)

@Composable
internal fun miuixAppTextStyles(): AppTextStyles {
    val textStyles = MiuixTheme.textStyles
    // Weight budget (round-5 020): titles SemiBold, body/metadata Normal, the
    // action/label role Medium — real hierarchy without forcing everything bold.
    return AppTextStyles(
        pageTitle = textStyles.title3.copy(fontWeight = FontWeight.SemiBold),
        itemTitle = textStyles.headline1.copy(fontWeight = FontWeight.SemiBold),
        body = textStyles.body2.copy(fontWeight = FontWeight.Normal),
        metadata = textStyles.footnote1.copy(fontWeight = FontWeight.Normal),
        label = textStyles.footnote1.copy(fontWeight = FontWeight.Medium),
    )
}
