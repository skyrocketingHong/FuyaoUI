// SPDX-License-Identifier: AGPL-3.0-only
// Adapted from the FuyaoPhotos MaterialKolor palette at 99238790.
package ing.fuyaoskyrocket.ui.material

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.materialkolor.dynamiccolor.ColorSpec
import com.materialkolor.dynamiccolor.DynamicScheme
import com.materialkolor.hct.Hct
import com.materialkolor.scheme.*
import ing.fuyaoskyrocket.ui.ColorContrast
import ing.fuyaoskyrocket.ui.Palette
import ing.fuyaoskyrocket.ui.ColorSpecVersion

internal val DefaultMaterialSeed = Color(0xff6750a4)

internal fun seededColors(
    seed: Int, dark: Boolean, palette: Palette, preferred: ColorSpecVersion,
    contrast: ColorContrast = ColorContrast.Standard,
): ColorScheme {
    val hct = Hct.fromInt(seed)
    val spec = when (palette.effectiveSpec(preferred)) {
        ColorSpecVersion.V2021 -> ColorSpec.SpecVersion.SPEC_2021
        ColorSpecVersion.V2025 -> ColorSpec.SpecVersion.SPEC_2025
        ColorSpecVersion.V2026 -> ColorSpec.SpecVersion.SPEC_2026
    }
    val scheme = when (palette) {
        Palette.Tonal -> SchemeTonalSpot(hct, dark, contrast.level, spec)
        Palette.Neutral -> SchemeNeutral(hct, dark, contrast.level, spec)
        Palette.Vibrant -> SchemeVibrant(hct, dark, contrast.level, spec)
        Palette.Expressive -> SchemeExpressive(hct, dark, contrast.level, spec)
        Palette.Monochrome -> SchemeMonochrome(hct, dark, contrast.level, spec)
        Palette.Rainbow -> SchemeRainbow(hct, dark, contrast.level, spec)
        Palette.FruitSalad -> SchemeFruitSalad(hct, dark, contrast.level, spec)
        Palette.Fidelity -> SchemeFidelity(hct, dark, contrast.level, spec)
        Palette.Content -> SchemeContent(hct, dark, contrast.level, spec)
        Palette.Cmf -> SchemeCmf(hct, dark, contrast.level, spec)
    }
    return scheme.composeColors()
}

private fun DynamicScheme.composeColors() = lightColorScheme(
    primary = Color(primary), onPrimary = Color(onPrimary), primaryContainer = Color(primaryContainer),
    onPrimaryContainer = Color(onPrimaryContainer), inversePrimary = Color(inversePrimary),
    secondary = Color(secondary), onSecondary = Color(onSecondary), secondaryContainer = Color(secondaryContainer),
    onSecondaryContainer = Color(onSecondaryContainer),
    tertiary = Color(tertiary), onTertiary = Color(onTertiary), tertiaryContainer = Color(tertiaryContainer),
    onTertiaryContainer = Color(onTertiaryContainer),
    background = Color(background), onBackground = Color(onBackground),
    surface = Color(surface), onSurface = Color(onSurface), surfaceVariant = Color(surfaceVariant),
    onSurfaceVariant = Color(onSurfaceVariant), surfaceTint = Color(primary),
    inverseSurface = Color(inverseSurface), inverseOnSurface = Color(inverseOnSurface),
    error = Color(error), onError = Color(onError), errorContainer = Color(errorContainer), onErrorContainer = Color(onErrorContainer),
    outline = Color(outline), outlineVariant = Color(outlineVariant), scrim = Color(scrim),
    surfaceBright = Color(surfaceBright), surfaceDim = Color(surfaceDim),
    surfaceContainer = Color(surfaceContainer), surfaceContainerHigh = Color(surfaceContainerHigh),
    surfaceContainerHighest = Color(surfaceContainerHighest), surfaceContainerLow = Color(surfaceContainerLow),
    surfaceContainerLowest = Color(surfaceContainerLowest),
    primaryFixed = Color(primaryFixed), primaryFixedDim = Color(primaryFixedDim),
    onPrimaryFixed = Color(onPrimaryFixed), onPrimaryFixedVariant = Color(onPrimaryFixedVariant),
    secondaryFixed = Color(secondaryFixed), secondaryFixedDim = Color(secondaryFixedDim),
    onSecondaryFixed = Color(onSecondaryFixed), onSecondaryFixedVariant = Color(onSecondaryFixedVariant),
    tertiaryFixed = Color(tertiaryFixed), tertiaryFixedDim = Color(tertiaryFixedDim),
    onTertiaryFixed = Color(onTertiaryFixed), onTertiaryFixedVariant = Color(onTertiaryFixedVariant),
)

internal fun ColorScheme.withBlackSurfaces(dark: Boolean, enabled: Boolean): ColorScheme =
    if (dark && enabled) copy(background = Color.Black, surface = Color.Black, surfaceDim = Color.Black,
        surfaceContainer = Color.Black, surfaceContainerLowest = Color.Black)
    else this
