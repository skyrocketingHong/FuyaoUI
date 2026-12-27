// Adapted from FuyaoLocale 7723e41.
// SPDX-License-Identifier: AGPL-3.0-only
package ing.fuyaoskyrocket.ui.motion

import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.dp
import ing.fuyaoskyrocket.ui.AppMotion
import ing.fuyaoskyrocket.ui.AppUiTheme
import ing.fuyaoskyrocket.ui.LocalAppMotionEnabled
import ing.fuyaoskyrocket.ui.activeWhile
import kotlin.math.roundToInt

/** Keep the host dock out until the panel has handed back its measured space. */
@Stable
class SelectionPanelMotion internal constructor(
    val mounted: Boolean,
    val interactive: Boolean,
    internal val progress: () -> Float,
) {
    fun panel(modifier: Modifier = Modifier) = modifier.clipToBounds().layout { measurable, constraints ->
        val panel = measurable.measure(constraints)
        val height = (panel.height * progress()).roundToInt().coerceIn(constraints.minHeight, constraints.maxHeight)
        layout(panel.width, height) { panel.placeRelative(0, 0) }
    }.graphicsLayer {
        val fraction = progress()
        alpha = fraction
        translationY = 8.dp.toPx() * (1f - fraction)
    }.activeWhile(interactive)
}

@Composable
fun rememberSelectionPanelMotion(visible: Boolean): SelectionPanelMotion {
    val motion = LocalAppMotionEnabled.current
    val state = remember { MutableTransitionState(false) }
    state.targetState = visible
    val transition = rememberTransition(state, label = "Selection panel")
    val duration = if (motion) AppUiTheme.motion.batchEnterMillis else 0
    val animated by transition.animateFloat(
        transitionSpec = { tween(duration, easing = AppMotion.StateEasing) },
        label = "Selection panel progress",
    ) { if (it) 1f else 0f }
    val interactive by remember(visible, motion, transition) { derivedStateOf { visible && (!motion || animated >= .5f) } }
    return SelectionPanelMotion(visible || (motion && (state.currentState || !state.isIdle)), interactive) {
        if (motion) animated else if (visible) 1f else 0f
    }
}

/** Keep the button measured and remove its input immediately when work starts. */
@Composable
fun BusySwap(
    busy: Boolean, modifier: Modifier = Modifier,
    action: @Composable () -> Unit, progress: @Composable () -> Unit,
) {
    val fraction by motionValue(if (busy) 1f else 0f)
    Box(modifier, contentAlignment = Alignment.Center) {
        Box(Modifier.graphicsLayer { alpha = 1f - fraction }.activeWhile(!busy)) { action() }
        if (busy || fraction > .01f) {
            Box(Modifier.graphicsLayer { alpha = fraction }.activeWhile(busy)) { progress() }
        }
    }
}
