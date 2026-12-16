// SPDX-License-Identifier: Apache-2.0
// Adapted from Kyant0/AndroidLiquidGlass 1.0.6; see assets/licenses.
package ing.fuyaoskyrocket.ui.glass.photos

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalDragOrCancellation
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import ing.fuyaoskyrocket.ui.AppMotion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign

internal class DampedDragAnimation(
    private val scope: CoroutineScope,
    initialIndex: Int,
    private val lastIndex: Int,
    private val tabWidth: Float,
    private val inset: Float,
    private val isLtr: Boolean,
    private val animationsEnabled: Boolean,
    private val selection: () -> Int,
    private val page: () -> Float?,
    private val onCrossTab: () -> Unit,
    private val onSelect: (Int) -> Unit,
    private val onPreview: ((Float?) -> Unit)? = null,
    private val pressedScale: Float = 78f / 56f,
) {
    private val effectProgress = Animatable(0f)
    private val horizontalScale = Animatable(1f)
    private val verticalScale = Animatable(1f)
    private var panelTravel by mutableFloatStateOf(0f)
    private var settleJob: Job? = null
    private var effectJob: Job? = null
    private var targetIndex = initialIndex
    private var dragging by androidx.compose.runtime.mutableStateOf(false)
    private var dragPosition = initialIndex.toFloat()
    private var feedbackIndex = initialIndex
    private val direction = if (isLtr) 1f else -1f
    private val lastPosition = lastIndex.toFloat()

    private var animatedValue by mutableFloatStateOf(initialIndex.toFloat())
    private var pagerOffset by mutableFloatStateOf(0f)
    private fun pageValue() = page()?.takeIf { it.isFinite() }?.coerceIn(0f, lastPosition)
    // During release the finger and the page have different coordinates. Decay
    // only that difference. The page remains authoritative, including rejection.
    val value: Float
        get() = if (dragging) animatedValue else pageValue()?.let {
            (it + pagerOffset).coerceIn(-MaxDisplayedOvershoot, lastPosition + MaxDisplayedOvershoot)
        } ?: animatedValue
    var velocity by mutableFloatStateOf(0f)
        private set
    val pressProgress: Float get() = effectProgress.value.coerceIn(0f, 1f)
    val scaleX: Float get() = horizontalScale.value
    val scaleY: Float get() = verticalScale.value
    val panelOffset: Float get() {
        val width = (lastIndex + 1) * tabWidth + 2 * inset
        if (width <= 0f || !animationsEnabled) return 0f
        val fraction = (panelTravel / width).coerceIn(-1f, 1f)
        return fraction.sign * EaseOut.transform(abs(fraction))
    }

    val modifier: Modifier = Modifier.pointerInput(this) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val logicalX = if (isLtr) down.position.x else size.width - down.position.x
            if (tabWidth <= 0f || logicalX !in inset..(size.width - inset)) return@awaitEachGesture
            val touched = ((logicalX - inset) / tabWidth).toInt().coerceIn(0, lastIndex)

            // Lift on contact. Only a horizontal drag takes the tap away from the tab.
            press(true)
            if (animationsEnabled && touched != value.roundToInt()) {
                // Travel to the pressed cell even before slop. Selectable still owns
                // a plain tap, including a keyboard or accessibility activation.
                beginDrag()
                val origin = value
                settleJob = scope.launch {
                    animate(origin, touched.toFloat(), animationSpec = spring(1f, 1000f)) { frame, _ ->
                        animatedValue = frame
                    }
                }
            }
            try {
                val tracker = VelocityTracker()
                tracker.addPosition(down.uptimeMillis, down.position)
                var overSlop = 0f
                val start = awaitHorizontalTouchSlopOrCancellation(down.id) { change, delta ->
                    overSlop = delta
                    change.consume()
                } ?: return@awaitEachGesture
                tracker.addPosition(start.uptimeMillis, start.position)
                beginDrag(touched)
                dragBy(overSlop)
                var pointer = start.id
                while (dragging) {
                    val change = awaitHorizontalDragOrCancellation(pointer) ?: break
                    if (!dragging) break
                    if (change.id != pointer) tracker.resetTracking()
                    tracker.addPosition(change.uptimeMillis, change.position)
                    if (change.changedToUpIgnoreConsumed()) {
                        finishDrag(tracker.calculateVelocity().x * direction / tabWidth)
                        break
                    }
                    val speed = tracker.calculateVelocity().x * direction / tabWidth
                    velocity = if (speed.isFinite()) speed / lastIndex.coerceAtLeast(1) else 0f
                    dragBy(change.positionChange().x)
                    change.consume()
                    pointer = change.id
                }
            } finally {
                cancelDrag()
                press(false)
            }
        }
    }

    fun select(index: Int) {
        if (index == targetIndex) return
        settleTo(index, velocity, pressOnStart = pageValue() == null)
    }

    fun dispose() {
        if (dragging) onPreview?.invoke(null)
        dragging = false
        settleJob?.cancel()
        effectJob?.cancel()
    }

    fun cancelDrag() {
        if (dragging) settleTo(selection(), 0f)
    }

    fun beginDrag(touched: Int? = null) {
        settleJob?.cancel()
        // The lens can already be over the pressed tab before touch slop is
        // crossed. Start feedback at the page the user is actually leaving.
        feedbackIndex = pageValue()?.roundToInt() ?: selection()
        animatedValue = value
        pagerOffset = 0f
        dragging = true
        velocity = 0f
        dragPosition = if (touched != null && touched != value.roundToInt()) touched.toFloat()
            else value.coerceIn(0f, lastPosition)
    }

    fun dragBy(delta: Float) {
        dragPosition = (dragPosition + delta * direction / tabWidth).coerceIn(0f, lastPosition)
        followTab(dragPosition.roundToInt())
        if (animationsEnabled) panelTravel += delta
        animatedValue = dragPosition
        onPreview?.invoke(animatedValue)
    }

    private fun followTab(index: Int) {
        if (index == feedbackIndex) return
        feedbackIndex = index
        // A guarded pager with no live preview owns feedback on acceptance.
        if (onPreview != null || pageValue() == null) onCrossTab()
    }

    fun finishDrag(releaseVelocity: Float) {
        val limitedVelocity = if (releaseVelocity.isFinite()) {
            releaseVelocity.coerceIn(-MaxSettleVelocity, MaxSettleVelocity)
        } else 0f
        val travel = (limitedVelocity * ProjectionSeconds).coerceIn(-.5f, .5f)
        val index = (dragPosition + travel).roundToInt().coerceIn(0, lastIndex)
        // A disabled item or a refused route must settle back to the committed tab.
        if (index != selection()) {
            // A quick fling can select the next tab before the finger crosses its midpoint.
            followTab(index)
            onSelect(index)
        }
        settleTo(selection(), limitedVelocity)
    }

    private fun settleTo(index: Int, releaseVelocity: Float, pressOnStart: Boolean = false) {
        val origin = value
        if (dragging) onPreview?.invoke(null)
        val currentPage = pageValue()
        dragging = false
        targetIndex = index
        settleJob?.cancel()
        if (!animationsEnabled) {
            pagerOffset = 0f
            animatedValue = index.toFloat()
            return
        }
        if (currentPage != null) {
            velocity = 0f
            pagerOffset = origin - currentPage
            if (abs(pagerOffset) < .001f) {
                pagerOffset = 0f
                return
            }
            settleJob = scope.launch {
                animate(pagerOffset, 0f, animationSpec = AppMotion.TabScroll) { delta, _ ->
                    pagerOffset = delta
                }
            }
            return
        }
        pagerOffset = 0f
        if (pressOnStart) press(true)
        settleJob = scope.launch {
            animate(
                initialValue = origin,
                targetValue = index.toFloat(),
                initialVelocity = releaseVelocity,
                animationSpec = spring(dampingRatio = 1f, stiffness = 1000f, visibilityThreshold = .001f),
            ) { frame, speed ->
                animatedValue = frame.coerceIn(-MaxDisplayedOvershoot, lastPosition + MaxDisplayedOvershoot)
                velocity = speed
            }
            animatedValue = index.toFloat()
            velocity = 0f
            if (pressOnStart) press(false)
        }
    }

    fun press(down: Boolean) {
        if (!animationsEnabled) return
        effectJob?.cancel()
        effectJob = scope.launch {
            // InstallerX-Revived dev, FloatingBottomBar and DampedDragAnimation.
            val scale = if (down) pressedScale else 1f
            launch { effectProgress.animateTo(if (down) 1f else 0f, spring(1f, 1000f, .001f)) }
            launch { horizontalScale.animateTo(scale, spring(.6f, 250f, .001f)) }
            launch { verticalScale.animateTo(scale, spring(.7f, 250f, .001f)) }
            if (!down && panelTravel != 0f) {
                animate(panelTravel, 0f, animationSpec = spring(1f, 300f, .5f)) { x, _ -> panelTravel = x }
            }
        }
    }

    private companion object {
        const val MaxDisplayedOvershoot = .1f
        const val MaxSettleVelocity = 12f
        const val ProjectionSeconds = .10f
    }
}
