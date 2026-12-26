package ing.fuyaoskyrocket.ui

import androidx.compose.ui.graphics.Color
import org.junit.Assert.*
import org.junit.Test
import ui.feice.mochi.theme.*

class MochiColorsTest {
    @Test fun materialKolorLinksForAllPalettes() {
        for (style in PaletteStyle.entries) {
            val seed = Color(0xff005ea3)
            val light = lightColorScheme(seed, style)
            val dark = darkColorScheme(seed, style, contrastLevel = 0.5)
            assertFalse(light.isDark)
            assertTrue(dark.isDark)
            assertNotEquals(light.background, dark.background)
            assertEquals(Color.Black, dark.withPureBlackDark().background)
            assertNotEquals(light.primary, light.onPrimary)
        }
    }
}
