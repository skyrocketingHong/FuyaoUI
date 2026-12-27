package ing.fuyaoskyrocket.ui.component

import ing.fuyaoskyrocket.ui.component.delete.*
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.IntSize
import org.junit.Assert.*
import org.junit.Test

class DeleteMotionTest {
    @Test fun previewMustBeVisibleInItsViewport() {
        val viewport = IntSize(300, 600)
        assertTrue(Rect(0f, 40f, 300f, 400f).fitsPreview(viewport))
        assertTrue(Rect(-.5f, 0f, 300.5f, 600f).fitsPreview(viewport))
        assertFalse(Rect(-100f, 0f, 200f, 600f).fitsPreview(viewport))
        assertFalse(Rect(0f, 0f, 300f, 602f).fitsPreview(viewport))
        assertFalse(Rect(0f, 0f, Float.NaN, 10f).fitsPreview(viewport))
        assertFalse(Rect.Zero.fitsPreview(viewport))
        assertFalse(Rect(0f, 0f, 1f, 1f).fitsPreview(IntSize.Zero))
    }

    @Test fun boundsAndFallbacks() {
        val defaults = DeleteMotion()
        assertEquals(Exit.Blocks, defaults.resolve(true, false, 2, 26))
        assertEquals(Exit.Fade, defaults.resolve(true, false, 3, 37))
        for (exit in listOf(Exit.Burn, Exit.Plume, Exit.Peel, Exit.Blocks)) {
            val choice = defaults.copy(exit = exit)
            assertEquals(exit, choice.resolve(true, false, 0, 33))
            assertEquals(if (exit.fire) Exit.Fade else exit, choice.resolve(true, false, 0, 32))
            assertEquals(Exit.Fade, choice.resolve(true, true, 0, 33))
            assertEquals(Exit.Fade, choice.resolve(false, false, 0, 33))
            assertEquals(0f, gapProgress((exit.close - 1) / 1000f, exit.close))
            assertEquals(1f, gapProgress(exit.millis / 1000f, exit.close))
        }
        assertEquals(Exit.Off, defaults.copy(exit = Exit.Off).resolve(false, true, 4, 26))
    }
}
