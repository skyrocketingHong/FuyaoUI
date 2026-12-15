package ing.fuyaoskyrocket.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import ing.fuyaoskyrocket.ui.LocalAppMotionEnabled
import kotlinx.coroutines.launch

internal fun switchDragFraction(start: Float, delta: Float, travel: Float, rtl: Boolean): Float =
    if (travel <= 0f) start else (start + delta / travel * if (rtl) -1f else 1f).coerceIn(0f, 1f)

/** Continuous movement belongs to the control; only release submits a boolean change. */
@Stable
internal class SwitchDragState(initialChecked: Boolean) {
    val position = Animatable(if (initialChecked) 1f else 0f)
    var dragging by mutableStateOf(false)
    // Keep the finger-driven preview through release or cancellation, until the
    // controlled value is reached. A plain tap stays on the native component.
    var showingDrag by mutableStateOf(false)
    var draggedFraction by mutableFloatStateOf(position.value)
    val fraction: Float get() = if (dragging) draggedFraction else position.value
}

@Composable
internal fun rememberSwitchDragState(checked: Boolean, animationSpec: FiniteAnimationSpec<Float> = tween(180)): SwitchDragState {
    val state = remember { SwitchDragState(checked) }
    val motion = LocalAppMotionEnabled.current
    LaunchedEffect(checked, state.dragging, motion) {
        if (!state.dragging) {
            val target = if (checked) 1f else 0f
            if (motion) state.position.animateTo(target, animationSpec) else state.position.snapTo(target)
            state.showingDrag = false
        }
    }
    return state
}

@Composable
internal fun Modifier.switchDrag(
    state: SwitchDragState,
    checked: Boolean,
    enabled: Boolean,
    travel: Float,
    rtl: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
): Modifier {
    val interactive = enabled && onCheckedChange != null
    val canCommit by rememberUpdatedState(interactive)
    val latestChecked by rememberUpdatedState(checked)
    val callback by rememberUpdatedState(onCheckedChange)
    val scope = rememberCoroutineScope()
    DisposableEffect(state, interactive, travel, rtl) {
        onDispose { state.dragging = false }
    }
    return if (!interactive) this else pointerInput(state, travel, rtl) {
        detectHorizontalDragGestures(
            onDragStart = {
                state.draggedFraction = state.position.value
                state.showingDrag = true
                state.dragging = true
            },
            onHorizontalDrag = { change, delta ->
                change.consume()
                state.draggedFraction = switchDragFraction(state.draggedFraction, delta, travel, rtl)
            },
            onDragEnd = {
                val target = state.draggedFraction >= .5f
                scope.launch {
                    state.position.snapTo(state.draggedFraction)
                    if (canCommit && state.dragging && target != latestChecked) callback?.invoke(target)
                    state.dragging = false
                }
            },
            onDragCancel = {
                scope.launch {
                    state.position.snapTo(state.draggedFraction)
                    state.dragging = false
                }
            },
        )
    }
}
