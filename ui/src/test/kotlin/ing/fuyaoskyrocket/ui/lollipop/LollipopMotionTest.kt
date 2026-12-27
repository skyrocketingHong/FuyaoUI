// Migrated from FuyaoLocale 7723e41.
// SPDX-License-Identifier: AGPL-3.0-only
package ing.fuyaoskyrocket.ui.lollipop

import androidx.compose.runtime.MonotonicFrameClock
import androidx.compose.ui.geometry.Offset
import ing.fuyaoskyrocket.ui.legacy.LegacyDialogTransition
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import org.junit.Assert.*
import org.junit.Test

class LollipopMotionTest {
    private class Frames : MonotonicFrameClock {
        private val frames = Channel<Long>(Channel.UNLIMITED)
        private var nanos = 0L
        override suspend fun <R> withFrameNanos(onFrame: (Long) -> R): R = onFrame(frames.receive())
        suspend fun advance(count: Int) {
            repeat(count) {
                frames.send(nanos)
                nanos += 16_000_000
                yield()
            }
        }
    }

    @Test
    fun releasingDuringEnterFinishesTheWaveWithoutAStuckPressedLayer() = runBlocking {
        val clock = Frames()
        val ripple = LollipopRippleState(Offset(4f, 10f))
        val enter = launch(clock) { ripple.enter(120f, 1f) }
        clock.advance(10)
        assertTrue(ripple.gravity.value > 0f && ripple.gravity.value < 1f)
        enter.cancelAndJoin()
        val from = ripple.gravity.value
        val exit = launch(clock) { ripple.exit(120f, 1f) }
        yield()
        assertEquals(from, ripple.gravity.value, .001f)
        clock.advance(40)
        withTimeout(2000) { exit.join() }
        assertEquals(1f, ripple.gravity.value, .001f)
        assertEquals(0f, ripple.opacity.value, .001f)
    }

    @Test
    fun quickTapBeforeTheDelayStillExitsAndDoesNotMutateTheNextRipple() = runBlocking {
        val clock = Frames()
        val first = LollipopRippleState(Offset.Zero)
        val next = LollipopRippleState(Offset(12f, 12f))
        val enter = launch(clock) { first.enter(60f, 2f) }
        clock.advance(3)
        assertEquals(0f, first.gravity.value, .001f)
        enter.cancelAndJoin()
        val exit = launch(clock) { first.exit(60f, 2f) }
        clock.advance(40)
        withTimeout(2000) { exit.join() }
        assertEquals(0f, first.opacity.value, .001f)
        assertEquals(1f, next.opacity.value, .001f)
        assertEquals(0f, next.gravity.value, .001f)
    }

    @Test
    fun material2014WindowDoesNotAcquireTheEarlierScaleAnimation() = runBlocking {
        val dialog = LegacyDialogTransition(LollipopDialogMotion)
        assertEquals(1f, dialog.scale.value)
        dialog.show(snap = true)
        dialog.hide(snap = true)
        assertFalse(dialog.mounted)
        assertEquals(1f, dialog.scale.value)
    }
}
