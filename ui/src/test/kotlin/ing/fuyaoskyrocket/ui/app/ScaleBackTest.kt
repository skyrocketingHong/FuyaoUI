package ing.fuyaoskyrocket.ui.app

import org.junit.Assert.*
import org.junit.Test

class ScaleBackTest {
    @Test fun dragShrinksAtTheFingerWithoutSlidingAndSnapsBothEdges() {
        for (left in listOf(true, false)) {
            var previous = 1f
            for (i in 0..100) {
                val progress = i / 100f
                val frame = scalePose(1200f, 2608f, progress, ScaleGesture(progress, left, 1564.8f),
                    committed = false, ExitDirection.Follow)
                assertTrue(frame.scale <= previous && frame.scale >= .85f)
                assertEquals(if (left) .8f else .2f, frame.pivot.pivotFractionX)
                assertEquals(.6f, frame.pivot.pivotFractionY, .0001f)
                assertEquals(0f, frame.x, .501f)
                assertEquals(0f, frame.y, .501f)
                assertEquals(.5f, frame.shade)
                previous = frame.scale
            }
            assertEquals(.85f, previous)
        }
    }

    @Test fun aFullLengthGestureStillReservesTheEntireSlideOut() {
        for (release in listOf(.04f, .4f, .75f, .99f, 1f)) {
            val gesture = ScaleGesture(release, false, 1200f)
            val start = release * ScaleSeekLimit
            assertEquals(release, scaleProgress(start, release, false), .0001f)
            val positions = (0..20).map { frame ->
                val phase = start + (1f - ScaleSeekLimit) * frame / 20f
                val progress = scaleProgress(phase, release, true)
                scalePose(1200f, 2608f, progress, gesture, true, ExitDirection.Follow)
            }
            assertEquals(0f, positions.first().x, .51f)
            assertEquals(-1200f, positions.last().x, .51f)
            assertTrue(positions.zipWithNext().all { (a, b) -> b.x <= a.x + 1f && b.shade <= a.shade })
            assertTrue(positions.map { it.x }.distinct().size > 12)
        }
    }

    @Test fun handoffKeepsTheReleasePoseAndExitsOnlyInTheChosenDirection() {
        for (left in listOf(true, false)) for (direction in ExitDirection.entries) {
            val gesture = ScaleGesture(.37f, left, if (left) -10f else 3000f)
            fun pose(progress: Float, committed: Boolean) =
                scalePose(1080f, 2340f, progress, gesture, committed, direction)
            val handoff = pose(gesture.progress, false)
            assertEquals(if (left) .1f else .9f, handoff.pivot.pivotFractionY)
            assertEquals(handoff, pose(gesture.progress, true))
            val end = pose(1f, true)
            val toRight = direction == ExitDirection.Right || direction == ExitDirection.Follow && left
            assertEquals(if (toRight) 1080f else -1080f, end.x, .501f)
            assertEquals(.85f, end.scale)
            assertEquals(0f, end.shade)
            val cancelled = pose(0f, false)
            assertEquals(1f, cancelled.scale)
            assertEquals(0f, cancelled.x, .001f)
            assertEquals(0f, cancelled.y, .001f)
        }
    }
}
