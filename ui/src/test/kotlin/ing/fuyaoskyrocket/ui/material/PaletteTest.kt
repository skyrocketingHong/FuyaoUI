package ing.fuyaoskyrocket.ui.material

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.compositeOver
import ing.fuyaoskyrocket.ui.Accent
import ing.fuyaoskyrocket.ui.presetSeed
import ing.fuyaoskyrocket.ui.ColorSpecVersion
import ing.fuyaoskyrocket.ui.Palette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PaletteTest {
    @Test fun everyPaletteAndPreferredSpecProducesReadablePairsInBothModes() {
        for (palette in Palette.entries) for (preferred in ColorSpecVersion.entries) {
            for (seed in Accent.entries.mapNotNull { it.presetSeed() }) for (dark in listOf(false, true)) {
                val scheme = seededColors(seed.toArgb(), dark, palette, preferred)
                val expected = seededColors(seed.toArgb(), dark, palette, palette.effectiveSpec(preferred))
                assertEquals(expected.primary, scheme.primary)
                for ((background, foreground) in listOf(
                    scheme.primary to scheme.onPrimary,
                    scheme.primaryContainer to scheme.onPrimaryContainer,
                    scheme.surfaceBright to scheme.onSurface,
                    scheme.surfaceContainer to scheme.onSurface,
                    scheme.surfaceContainer to scheme.primary,
                    scheme.surfaceBright to supportingInk(scheme.onSurface, scheme.surfaceBright).compositeOver(scheme.surfaceBright),
                    scheme.primaryContainer to supportingInk(scheme.onPrimaryContainer, scheme.primaryContainer).compositeOver(scheme.primaryContainer),
                )) {
                    val ratio = contrast(background, foreground)
                    assertTrue("$palette $preferred seed=$seed dark=$dark bg=$background fg=$foreground contrast=$ratio", ratio >= 4.5f)
                }
            }
        }
    }

    private fun contrast(a: Color, b: Color): Float {
        val x = a.luminance() + .05f
        val y = b.luminance() + .05f
        return maxOf(x, y) / minOf(x, y)
    }
}
