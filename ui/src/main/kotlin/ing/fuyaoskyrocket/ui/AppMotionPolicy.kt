// Ported from skyrocketingHong/FuyaoPhotos at eaf3172, ui/theme/PhotoMotion.kt.
// SPDX-License-Identifier: AGPL-3.0-only
package ing.fuyaoskyrocket.ui

import android.animation.ValueAnimator
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.foundation.focusGroup
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

val LocalAppMotionEnabled = staticCompositionLocalOf { true }

// LibChecker BlurCoordinatorLayout: fade a preference change, never delay the user's scroll.
@Composable
internal fun rememberBlurProgress(enabled: Boolean): State<Float> =
    animateFloatAsState(if (enabled) 1f else 0f,
        if (LocalAppMotionEnabled.current) tween(500, easing = FastOutSlowInEasing) else snap(),
        label = "BlurVisibility")

@Composable
fun Modifier.animateLayoutSize(alignment: Alignment = Alignment.TopStart): Modifier =
    if (LocalAppMotionEnabled.current) {
        animateContentSize(
            animationSpec = tween(AppMotion.BarVisibilityMillis, easing = AppMotion.StateEasing),
            alignment = alignment,
        )
    } else {
        this
    }

@Composable
fun rememberSystemMotionEnabled(): Boolean {
    val resolver = LocalContext.current.contentResolver
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var enabled by remember { mutableStateOf(ValueAnimator.areAnimatorsEnabled()) }
    DisposableEffect(resolver, lifecycle) {
        fun refresh() { enabled = ValueAnimator.areAnimatorsEnabled() }
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) = refresh()
        }
        val lifecycleObserver = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refresh()
        }
        resolver.registerContentObserver(Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE), false, observer)
        lifecycle.addObserver(lifecycleObserver)
        refresh()
        onDispose {
            resolver.unregisterContentObserver(observer)
            lifecycle.removeObserver(lifecycleObserver)
        }
    }
    return enabled
}

/** Keep an outgoing surface drawable without leaving live actions under the finger. */
fun Modifier.activeWhile(visible: Boolean): Modifier =
    if (visible) this else clearAndSetSemantics {}
        .focusProperties {
            canFocus = false
            onEnter = { cancelFocusChange() }
        }
        .focusGroup()
        .onPreviewKeyEvent { true }
        .pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
            }
        }
