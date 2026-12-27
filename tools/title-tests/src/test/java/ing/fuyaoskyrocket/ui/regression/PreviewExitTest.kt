package ing.fuyaoskyrocket.ui.regression

import android.content.Context
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import ing.fuyaoskyrocket.ui.FuyaoAppearanceHost
import ing.fuyaoskyrocket.ui.ThemeCatalog
import ing.fuyaoskyrocket.ui.component.DeleteEffects
import ing.fuyaoskyrocket.ui.component.deleteViewport
import ing.fuyaoskyrocket.ui.component.rememberDeleteEffects
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "en-rUS-w411dp-h890dp-mdpi")
class PreviewExitTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val keys = mutableStateOf(listOf("current", "second"))
    private lateinit var effects: DeleteEffects
    private var bounds = Rect.Zero

    private fun launch(style: String, motion: Boolean = true) {
        val prefs = rule.activity.getSharedPreferences("preview-test", Context.MODE_PRIVATE)
        prefs.edit().putString("delete.style", style).putBoolean("motion", motion).apply()
        rule.mainClock.autoAdvance = false
        rule.setContent {
            FuyaoAppearanceHost(prefs, ThemeCatalog()) { _, _ ->
                val current = rememberDeleteEffects(keys.value)
                SideEffect { effects = current }
                Box(Modifier.fillMaxSize().deleteViewport(current).onGloballyPositioned {
                    bounds = it.boundsInWindow().deflate(24f)
                })
            }
        }
        repeat(3) { rule.mainClock.advanceTimeByFrame() }
        rule.waitForIdle()
        check(!bounds.isEmpty)
    }

    @Test fun offNeverRequestsPixels() {
        launch("Off")
        rule.runOnIdle {
            effects.capturePreview("current", bounds) { throw AssertionError("Capture while disabled") }
            check(!effects.removing)
        }
    }

    @Test fun appMotionOffNeverRequestsPixels() {
        launch("Peel", motion = false)
        rule.runOnIdle {
            effects.capturePreview("current", bounds) { throw AssertionError("Capture while disabled") }
            check(!effects.removing)
        }
    }

    @Test fun visibleCopySurvivesOnlyUntilExitOrRestore() {
        launch("Blocks")
        var captures = 0
        rule.runOnIdle {
            effects.capturePreview("stale", bounds) { captures++; null }
            effects.capturePreview("current", Rect.Zero) { captures++; null }
            effects.capturePreview("current", bounds) { null }
            check(captures == 0 && !effects.removing)
            effects.capturePreview("current", bounds) {
                captures++
                Bitmap.createBitmap(32, 48, Bitmap.Config.ARGB_8888)
            }
            check(captures == 1 && effects.removing)
            keys.value = emptyList()
        }
        rule.mainClock.advanceTimeBy(64)
        rule.runOnIdle {
            check(effects.removing)
            keys.value = listOf("current")
        }
        rule.mainClock.advanceTimeBy(64)
        rule.runOnIdle { check(!effects.removing) }
    }
}
