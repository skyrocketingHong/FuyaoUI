package ing.fuyaoskyrocket.ui

import org.junit.Assert.*
import org.junit.Test

class PolicyTest {
    @Test fun softLightIsOptInAndKeepsTheExistingDraftFormat() {
        val before = GlassStyle.Default.snapshot()
        val softer = GlassStyle.Refined
        assertEquals(19, before.size)
        assertEquals(40, GlassStyle.Default[GlassParameter.Opacity])
        assertEquals(36, softer[GlassParameter.Opacity])
        assertEquals(15, softer[GlassParameter.Magnification])
        assertEquals(GlassStyle.Default.contentHeight, softer.contentHeight)
        assertEquals(softer, GlassStyle.restore(softer.snapshot()))
        assertArrayEquals(before, GlassStyle.Default.snapshot())
    }

    @Test fun stableStylesAndFallbacks() {
        val catalog = ThemeCatalog()
        assertEquals(13, catalog.styles.size)
        assertEquals(FuyaoStyle.MOCHI, catalog.styles[11])
        assertEquals("Miuix OS4", catalog.resolve("MIUIX_OS4").label)
        assertEquals(FuyaoStyle.MIUIX_OS4, catalog.previousVariant(FuyaoStyle.MIUIX, "MIUIX_OS4"))
        assertEquals(FuyaoStyle.MATERIAL_YOU, catalog.default)
        catalog.styles.forEach { assertSame(it, catalog.resolve(it.name)) }
        val reduced = ThemeCatalog(listOf(FuyaoStyle.MIUIX), FuyaoStyle.MIUIX)
        assertEquals(FuyaoStyle.MIUIX, reduced.resolve("MOCHI"))
        assertEquals(FuyaoStyle.MOCHI, catalog.previousVariant(FuyaoStyle.MOCHI, "MIUIX"))
        assertEquals(FuyaoStyle.MIUIX, reduced.resolve("FROYO"))
        assertEquals(FuyaoStyle.MATERIAL_YOU, catalog.resolve("FUTURE"))
        assertEquals(FuyaoStyle.HOLO_KITKAT, catalog.previousVariant(FuyaoStyle.HOLO_ICS, "HOLO_KITKAT"))
        assertEquals(FuyaoStyle.FROYO, catalog.previousVariant(FuyaoStyle.ECLAIR, "FROYO"))
        assertEquals(FuyaoStyle.ECLAIR, catalog.previousVariant(FuyaoStyle.ECLAIR, "HOLO_KITKAT"))
    }

    @Test fun effectsAreIndependent() {
        fun form(style: FuyaoStyle = FuyaoStyle.MATERIAL_YOU, visible: Boolean = true, wide: Boolean = false,
                 fits: Boolean = true, safe: Boolean = true, blur: Boolean = true, shader: Boolean = true) =
            navigationCapabilities(Appearance(style = style, blur = false, glass = true),
                visible, wide, fits, safe, blur, shader).form
        assertEquals(NavigationForm.Hidden, form(visible = false, wide = true))
        FuyaoStyle.entries.take(7).forEach { assertEquals(NavigationForm.Tabs, form(it, wide = true)) }
        assertEquals(NavigationForm.Rail, form(wide = true))
        assertEquals(NavigationForm.Bar, form(FuyaoStyle.MATERIAL_ROUNDED))
        assertEquals(NavigationForm.Bar, form(safe = false))
        assertEquals(NavigationForm.Bar, form(blur = false))
        assertEquals(NavigationForm.Bar, form(shader = false))
        assertEquals(NavigationForm.Bar, form(fits = false))
        assertEquals(NavigationForm.Glass, form(FuyaoStyle.MOCHI))
        assertEquals(NavigationForm.Bar, form(FuyaoStyle.MOCHI, safe = false))
        assertEquals(NavigationForm.Rail, form(FuyaoStyle.MOCHI, wide = true))
        assertEquals(NavigationForm.Glass, form())
    }

    @Test fun previewIsMirroredOnceAndClamped() {
        assertEquals(0f, dockPosition(20f, 200f, 5, false))
        assertEquals(4f, dockPosition(20f, 200f, 5, true))
        assertEquals(1.5f, dockPosition(80f, 200f, 5, false))
        assertEquals(0f, dockPosition(250f, 200f, 5, true))
    }

    @Test fun edgeIsContinuousAtBothEnds() {
        assertEquals(0f, edgeStrength(0f, 50f, 0f))
        assertEquals(0f, edgeStrength(100f, 50f, 50f))
        assertEquals(1f, edgeStrength(100f, 50f, 0f))
        assertEquals(.25f, edgeStrength(25f, 50f, 25f))
        for (y in 0..50) assertTrue(edgeStrength(20f, 50f, y.toFloat()) >= edgeStrength(20f, 50f, y+1f))
    }
}
