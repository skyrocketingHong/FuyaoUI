package ing.fuyaoskyrocket.ui.app

import org.junit.Assert.*
import org.junit.Test

class TabCrossingsTest {
    @Test fun restorationTapsAndGlassPreviewsDoNotProduceBodyTicks() {
        val tabs = TabCrossings()
        assertFalse(tabs.moved(2, false))
        assertFalse(tabs.moved(3, true))
        assertFalse(tabs.moved(2, false))
    }

    @Test fun followsTheFingerAndFlingWithoutASecondTickAtRest() {
        val tabs = TabCrossings()
        tabs.start(0)
        assertFalse(tabs.moved(0, true))
        assertTrue(tabs.moved(1, true))
        assertFalse(tabs.moved(1, true))
        assertTrue(tabs.moved(0, true))
        tabs.release(true)
        assertTrue(tabs.moved(1, true))
        assertFalse(tabs.moved(1, false))
        assertFalse(tabs.moved(3, true))
        tabs.start(3)
        tabs.cancel()
        assertFalse(tabs.moved(2, false))
    }
}
