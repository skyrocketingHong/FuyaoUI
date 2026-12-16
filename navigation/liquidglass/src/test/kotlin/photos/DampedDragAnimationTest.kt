package ing.fuyaoskyrocket.ui.glass.photos

import androidx.compose.runtime.BroadcastFrameClock
import ing.fuyaoskyrocket.ui.AppMotion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import org.junit.Assert.*
import org.junit.Test

class DampedDragAnimationTest {
    private class Gesture(ltr: Boolean = true, motion: Boolean = true) {
        val clock = BroadcastFrameClock()
        val scope = CoroutineScope(Dispatchers.Unconfined + clock)
        var selected = 0
        var page = 0f
        var ticks = 0
        val requests = mutableListOf<Int>()
        val previews = mutableListOf<Float?>()
        val bar = DampedDragAnimation(scope, 0, 2, 100f, 4f, ltr, motion,
            { selected }, { page }, { ticks++ }, { requests.add(it) }, { previews.add(it) })

        fun frame(millis: Int) = clock.sendFrame(millis * 1_000_000L)
    }

    @Test fun primaryDragPreviewsOnlyRealPagesAndAlwaysEndsOnCancellationOrDisposal() {
        with(Gesture()) {
            bar.beginDrag()
            bar.dragBy(-20f)
            bar.dragBy(130f)
            bar.dragBy(100f)
            bar.cancelDrag()
            assertEquals(4, previews.size)
            assertArrayEquals(floatArrayOf(0f, 1.3f, 2f), previews.filterNotNull().toFloatArray(), .001f)
            assertTrue(bar.panelOffset in 0f..1f)
            assertNull(previews.last())
            bar.beginDrag()
            bar.dragBy(-12f)
            bar.dispose()
            assertNull(previews.last())
            assertTrue(requests.isEmpty())
            scope.cancel()
        }
    }

    @Test fun aPressOnAnotherCellTicksOnlyOnceWhenItBecomesADrag() {
        with(Gesture()) {
            bar.beginDrag()
            bar.cancelDrag()
            assertEquals(0, ticks)
            bar.beginDrag(touched = 2)
            bar.dragBy(-4f)
            assertEquals(1, ticks)
            bar.dragBy(-16f)
            bar.finishDrag(0f)
            assertEquals(listOf(2), requests)
            assertEquals(1, ticks)
            scope.cancel()
        }
    }

    @Test fun quickFlingTicksAtProjectionAndReturningAcrossTheSameCellTicksImmediately() {
        with(Gesture()) {
            bar.beginDrag()
            bar.dragBy(32f)
            assertEquals(0, ticks)
            bar.finishDrag(3f)
            assertEquals(listOf(1), requests)
            assertEquals(1, ticks)
            page = 1f
            selected = 1
            bar.select(1)
            frame(0)
            frame(700)
            bar.beginDrag()
            bar.dragBy(61f)
            assertEquals(2, ticks)
            bar.dragBy(-35f)
            assertEquals(3, ticks)
            bar.finishDrag(0f)
            assertEquals(listOf(1), requests)
            assertEquals(3, ticks)
            scope.cancel()
        }
    }

    @Test fun releaseTracksThePagerWithoutJumpingToTheOldSelection() {
        with(Gesture()) {
            bar.beginDrag()
            bar.dragBy(40f)
            assertEquals(0, ticks)
            bar.dragBy(35f)
            bar.dragBy(5f)
            assertEquals(1, ticks)
            bar.finishDrag(0f)
            assertEquals(listOf(1), requests)
            assertEquals(.8f, bar.value, .001f)
            val duration = AppMotion.TabScroll.durationMillis
            for (t in 0..duration step 10) {
                page = AppMotion.TabScroll.easing.transform(t.toFloat() / duration)
                frame(t)
                assertEquals(.8f + .2f * page, bar.value, .003f)
            }
            selected = 1
            bar.select(1)
            assertEquals(1f, bar.value, .001f)
            bar.dispose()
            scope.cancel()
        }
    }

    @Test fun cancellationAndRejectionReturnWithoutASecondRequest() {
        with(Gesture()) {
            bar.beginDrag()
            bar.dragBy(120f)
            bar.cancelDrag()
            frame(0)
            frame(70)
            val grabbed = bar.value
            assertTrue(grabbed > 0f && grabbed < 1.2f)
            bar.beginDrag()
            assertEquals(grabbed, bar.value, .001f)
            bar.dragBy(-20f)
            assertTrue(bar.value < grabbed)
            bar.cancelDrag()
            frame(100)
            frame(700)
            assertEquals(0f, bar.value, .001f)
            assertTrue(requests.isEmpty())
            bar.beginDrag()
            bar.dragBy(150f)
            bar.finishDrag(0f)
            frame(750)
            frame(1350)
            assertEquals(0f, bar.value, .001f)
            assertEquals(listOf(2), requests)
            bar.dispose()
            scope.cancel()
        }
    }

    @Test fun stationaryPressLiftsBeforeDragAndReleasesWithoutNavigation() {
        with(Gesture()) {
            bar.press(true)
            frame(0)
            frame(60)
            assertTrue(bar.pressProgress > 0f)
            frame(800)
            assertEquals(1f, bar.pressProgress, .001f)
            assertEquals(78f / 56f, bar.scaleX, .001f)
            assertEquals(78f / 56f, bar.scaleY, .001f)
            assertEquals(0f, bar.value, 0f)
            bar.press(false)
            frame(850)
            frame(1700)
            assertEquals(0f, bar.pressProgress, .001f)
            assertEquals(1f, bar.scaleX, .001f)
            assertEquals(1f, bar.scaleY, .001f)
            assertTrue(requests.isEmpty())
            assertEquals(0, ticks)
            scope.cancel()
        }
    }

    @Test fun rtlAndReducedMotionFollowTheFingerButOnlyReleaseRequestsSelection() {
        with(Gesture(ltr = false, motion = false)) {
            bar.press(true)
            bar.beginDrag()
            bar.dragBy(-75f)
            assertEquals(.75f, bar.value, .001f)
            assertTrue(requests.isEmpty())
            bar.dragBy(-200f)
            bar.dragBy(-20f)
            assertEquals(2, ticks)
            bar.finishDrag(Float.NaN)
            assertEquals(listOf(2), requests)
            assertEquals(0f, bar.value, .001f)
            selected = 2
            page = 2f
            bar.select(2)
            assertEquals(2f, bar.value, .001f)
            assertEquals(0f, bar.pressProgress, .001f)
            scope.cancel()
        }
    }
}
