package ing.fuyaoskyrocket.ui.component

import org.junit.Assert.assertEquals
import org.junit.Test

class ReorderRowTest {
    private val rows = listOf(
        ReorderSlot(8f, 48f), ReorderSlot(58f, 72f), ReorderSlot(132f, 52f), ReorderSlot(186f, 44f)
    )

    @Test fun crossingNeighboursUsesMeasuredCentresIncludingGaps() {
        assertEquals(0, reorderDestination(rows, 0, 37.9f))
        assertEquals(1, reorderDestination(rows, 0, 38f))
        assertEquals(2, reorderDestination(rows, 0, 102f))
        assertEquals(3, reorderDestination(rows, 0, 160f))
        assertEquals(0, reorderDestination(rows, 3, -160f))
        assertEquals(3, reorderDestination(rows, 3, -27.9f))
        assertEquals(2, reorderDestination(rows, 3, -28f))
    }

    @Test fun reversingBeforeReleaseRestoresTheOriginalTarget() {
        assertEquals(listOf(3, 2, 1, 1, 0, 1), listOf(150f, 35f, 4f, -4f, -30f, 0f).map {
            reorderDestination(rows, 1, it)
        })
        assertEquals(100f, reorderTravel(rows, 1, 3), 0f)
        assertEquals(-128f, reorderTravel(rows, 3, 1), 0f)
        assertEquals(0f, reorderTravel(rows, 1, 1), 0f)
    }

    @Test fun edgeSpeedRespectsInsetsAndShortViewports() {
        fun step(y: Float) = reorderScroll(y, 80f, 420f, 48f, 12f)
        assertEquals(-12f, step(30f), .001f)
        assertEquals(-6f, step(104f), .001f)
        assertEquals(0f, step(210f), .001f)
        assertEquals(6f, step(396f), .001f)
        assertEquals(12f, step(480f), .001f)
        assertEquals(0f, reorderScroll(100f, 80f, 120f, 48f, 12f), .001f)
        assertEquals(0f, reorderScroll(100f, 80f, 80f, 48f, 12f), .001f)
    }
}
