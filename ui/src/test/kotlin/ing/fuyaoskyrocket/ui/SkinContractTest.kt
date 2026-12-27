package ing.fuyaoskyrocket.ui

import ing.fuyaoskyrocket.ui.component.renderersFor
import org.junit.Assert.*
import org.junit.Test

class SkinContractTest {
    @Test fun installedRenderersAreDistinctAndOnlyMochiOffersMaterialOverrides() {
        val renderers = AppControlFamily.entries.associateWith(::renderersFor)
        assertEquals(renderers.size, renderers.values.toSet().size)
        for ((family, renderer) in renderers) {
            if (family == AppControlFamily.Mochi) assertEquals(GlassFinish.entries, renderer.finishes)
            else assertTrue(renderer.finishes.isEmpty())
        }
    }

    @Test fun everySkinSupportsTheNavigationFormSelectedByTheHost() {
        for (style in ThemeCatalog().styles) {
            val options = style.capabilities
            val appearance = Appearance(style = style, glass = true)
            fun form(wide: Boolean, safe: Boolean) = navigationCapabilities(
                appearance, visible = true, wide = wide, labelsFit = true,
                safeSource = safe, hardwareBlur = true, shader = true,
            ).form
            assertEquals(style.name, options.dock, form(wide = true, safe = false) == NavigationForm.Rail)
            assertEquals(style.name, options.backdrop, form(wide = false, safe = true) == NavigationForm.Glass)
            assertNotEquals(style.name, NavigationForm.Glass, form(wide = false, safe = false))
        }
    }

    @Test fun unsupportedPalettesDoNotReplaceTheRequestedValue() {
        val value = Appearance(style = FuyaoStyle.MOCHI, palette = Palette.Cmf)
        assertEquals(Palette.Tonal, value.effectivePalette)
        assertEquals(Palette.Cmf, value.palette)
        assertEquals(Palette.Cmf, value.copy(style = FuyaoStyle.MATERIAL_YOU).effectivePalette)
    }
}
