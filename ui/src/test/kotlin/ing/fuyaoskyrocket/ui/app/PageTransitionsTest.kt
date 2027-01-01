package ing.fuyaoskyrocket.ui.app

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import ing.fuyaoskyrocket.ui.BackAnimation
import ing.fuyaoskyrocket.ui.FuyaoStyle
import ing.fuyaoskyrocket.ui.miuix.MiuixNavEasing
import org.junit.Assert.*
import org.junit.Test

class PageTransitionsTest {
    @Test fun destinationDelaysItsBodyOnlyForMatchedLabels() {
        assertEquals(0f, titlePageAlpha(.5f, matched = true), 0f)
        assertTrue(titlePageAlpha(.5f, matched = false) > 0f)
        for (matched in listOf(true, false)) {
            val frames = (0..100).map { titlePageAlpha(it / 100f, matched) }
            assertEquals(0f, frames.first(), 0f)
            assertEquals(1f, frames.last(), 0f)
            assertTrue(frames.zipWithNext().all { (a, b) -> b >= a })
        }
    }

    @Test fun reducedMotionClearsBothSidesOfEveryTransition() {
        for (animation in BackAnimation.entries) for (rtl in listOf(false, true)) {
            val still = pageTransitions(FuyaoStyle.MATERIAL_YOU, animation, false, rtl, 96)
            assertEquals(EnterTransition.None, still.enter)
            assertEquals(ExitTransition.None, still.exit)
            assertEquals(EnterTransition.None, still.restore)
            assertEquals(ExitTransition.None, still.dismiss)
            val active = pageTransitions(FuyaoStyle.MATERIAL_YOU, animation, true, rtl, 96)
            assertNotEquals(EnterTransition.None, active.enter)
            if (animation == BackAnimation.Disabled) {
                assertEquals(EnterTransition.None, active.restore)
                assertEquals(ExitTransition.None, active.dismiss)
            } else {
                assertNotEquals(EnterTransition.None, active.restore)
                assertNotEquals(ExitTransition.None, active.dismiss)
            }
        }
    }

    @Test fun fragmentAndComposePathsSeekAndRestoreBothLayers() {
        for (sign in listOf(-1, 1)) for (animation in BackAnimation.entries) {
            val path = popPath(FuyaoStyle.MATERIAL_YOU, animation, sign, 96)
            if (animation == BackAnimation.Disabled || animation == BackAnimation.Scale) {
                assertNull(path)
                continue
            }
            val pair = requireNotNull(path)
            assertEquals(pair.previous.millis, pair.current.millis)
            assertEquals(1f, pair.current.opacity(0f, false), .001f)
            assertEquals(1f, pair.previous.opacity(1f, true), .001f)
            assertEquals(0f, pair.current.amount(0f, false), .001f)
            assertEquals(0f, pair.previous.amount(1f, true), .001f)
            assertNotEquals(EnterTransition.None, pair.previous.restore())
            assertNotEquals(ExitTransition.None, pair.current.dismiss())
        }
        val android = requireNotNull(popPath(FuyaoStyle.MATERIAL_YOU, BackAnimation.Android, -1, 96))
        assertEquals(-96, android.current.x?.invoke(480))
        assertEquals(1f, android.current.opacity(.2f, false), .001f)
        assertEquals(0f, android.current.opacity(1f, false), .001f)
        val lift = requireNotNull(popPath(FuyaoStyle.MATERIAL_YOU, BackAnimation.Lift, 1, 96))
        assertTrue(lift.current.lift)
        assertEquals(.96f, lift.previous.scale)
    }

    @Test fun titleNeverExtendsTheSelectedBackGesture() {
        for (animation in BackAnimation.entries) {
            val expected = popPath(FuyaoStyle.MATERIAL_YOU, animation, 1, 96)?.current?.millis ?: 0
            for (style in listOf(FuyaoStyle.MATERIAL_YOU, FuyaoStyle.MATERIAL3_EXPRESSIVE,
                FuyaoStyle.MIUIX, FuyaoStyle.MIUIX_OS4, FuyaoStyle.MOCHI)) {
                assertEquals(expected, pageTransitions(style, animation, true, false, 96).titlePopMillis)
                assertEquals(0, pageTransitions(style, animation, false, false, 96).titlePopMillis)
            }
        }
    }

    @Test fun easingCanBeSoughtForwardAndBackwardWithoutRinging() {
        for (curve in listOf(MiuixNavEasing, FastOutExtraSlowIn)) {
            val values = (0..1000).map { curve.transform(it / 1000f) }
            assertEquals(0f, values.first(), .001f)
            assertEquals(1f, values.last(), .001f)
            assertTrue(values.all { it in 0f..1f })
            assertTrue(values.zipWithNext().all { (a, b) -> b + 1e-5f >= a })
        }
        assertEquals(.4f, FastOutExtraSlowIn.transform(.166666f), .001f)
    }
}
