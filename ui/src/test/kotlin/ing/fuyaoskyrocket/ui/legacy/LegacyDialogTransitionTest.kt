// Migrated from FuyaoLocale 7723e41.
// SPDX-License-Identifier: AGPL-3.0-only
package ing.fuyaoskyrocket.ui.legacy

import androidx.compose.animation.core.LinearEasing
import androidx.compose.runtime.MonotonicFrameClock
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import org.junit.Assert.*
import org.junit.Test

class LegacyDialogTransitionTest {
    private val motion = LegacyDialogMotion(150, 150, LinearEasing, LinearEasing)

    @Test
    fun reducedMotionStillMountsClosesAndConsumesOneCompletedExit() = runBlocking {
        val transition = LegacyDialogTransition(motion)
        assertFalse(transition.mounted)
        assertFalse(transition.wasShown)
        transition.show(snap = true)
        assertTrue(transition.mounted)
        assertEquals(1f, transition.alpha.value)
        transition.hide(snap = true)
        assertFalse(transition.mounted)
        assertTrue(transition.wasShown)
        transition.consumeWasShown()
        assertFalse(transition.wasShown)
    }

    @Test
    fun cancelledExitKeepsTheWindowForReentry() = runBlocking {
        val frames = Channel<Long>()
        val clock = object : MonotonicFrameClock {
            override suspend fun <R> withFrameNanos(onFrame: (Long) -> R): R = onFrame(frames.receive())
        }
        val transition = LegacyDialogTransition(motion)
        transition.show(snap = true)
        val exit = launch(clock) { transition.hide(snap = false) }
        yield()
        assertTrue(exit.isActive)
        exit.cancelAndJoin()
        assertTrue(transition.mounted)
        transition.show(snap = true)
        assertTrue(transition.wasShown)
        assertEquals(1f, transition.scale.value)
        assertEquals(1f, transition.alpha.value)
    }
}
