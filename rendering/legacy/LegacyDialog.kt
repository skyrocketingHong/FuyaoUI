package ing.fuyaoskyrocket.ui.legacy

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import ing.fuyaoskyrocket.ui.LocalAppMotionEnabled
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch


internal data class LegacyDialogMotion(
    val scaleDurationMillis: Int,
    val alphaDurationMillis: Int,
    val scaleEasing: androidx.compose.animation.core.Easing,
    val alphaEasing: androidx.compose.animation.core.Easing,
    val hiddenScale: Float = 0.9f,
)

internal class LegacyDialogTransition(private val motion: LegacyDialogMotion) {
    var mounted by mutableStateOf(false)
        private set
    var wasShown by mutableStateOf(false)
        private set
    val scale = Animatable(motion.hiddenScale)
    val alpha = Animatable(0f)

    suspend fun show(snap: Boolean) {
        if (snap) {
            animate(visible = true, snap = true)
        }
        wasShown = true
        mounted = true
        if (!snap) animate(visible = true, snap = false)
    }

    suspend fun hide(snap: Boolean) {
        animate(visible = false, snap = snap)
        mounted = false
    }

    private suspend fun animate(visible: Boolean, snap: Boolean) {
        val targetScale = if (visible) 1f else motion.hiddenScale
        val targetAlpha = if (visible) 1f else 0f
        if (snap) {
            scale.snapTo(targetScale)
            alpha.snapTo(targetAlpha)
        } else {
            coroutineScope {
                launch {
                    scale.animateTo(targetScale, tweenEasing(motion.scaleEasing, motion.scaleDurationMillis))
                }
                alpha.animateTo(targetAlpha, tweenEasing(motion.alphaEasing, motion.alphaDurationMillis))
            }
        }
    }

    /** Consumed by the finished-callback guard: one notification per real exit. */
    fun consumeWasShown() {
        wasShown = false
    }
}

private fun <T> tweenEasing(easing: androidx.compose.animation.core.Easing, ms: Int) =
    androidx.compose.animation.core.tween<T>(durationMillis = ms, easing = easing)

/** Shared mounting and cancellation mechanics; each era supplies its own motion and content. */
@Composable
internal fun LegacyDialogWindow(
    motion: LegacyDialogMotion,
    visible: Boolean,
    onDismiss: () -> Unit,
    onDismissFinished: () -> Unit = {},
    modifier: Modifier = Modifier,
    usePlatformDefaultWidth: Boolean = false,
    content: @Composable () -> Unit,
) {
    val transition = remember(motion) { LegacyDialogTransition(motion) }
    val motionEnabled = LocalAppMotionEnabled.current
    val latestVisible by rememberUpdatedState(visible)
    val latestOnDismissFinished by rememberUpdatedState(onDismissFinished)

    LaunchedEffect(transition, visible, motionEnabled) {
        if (visible) {
            transition.show(snap = !motionEnabled)
        } else if (transition.mounted) {
            transition.hide(snap = !motionEnabled)
            // Fires exactly once per real exit: only when a previous show
            // happened and the request is still false after the animation.
            if (transition.wasShown && !latestVisible) {
                transition.consumeWasShown()
                latestOnDismissFinished()
            }
        }
    }

    if (transition.mounted && (visible || motionEnabled)) {
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(
                dismissOnClickOutside = true,
                usePlatformDefaultWidth = usePlatformDefaultWidth,
            ),
        ) {
            Box(
                modifier = modifier
                    .graphicsLayer {
                        scaleX = transition.scale.value
                        scaleY = transition.scale.value
                        this.alpha = transition.alpha.value
                    },
            ) {
                content()
            }
        }
    }
}
