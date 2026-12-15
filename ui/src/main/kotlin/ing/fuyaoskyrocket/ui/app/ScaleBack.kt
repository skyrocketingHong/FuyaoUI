// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 InstallerX Revived contributors
// Adapted from ScaleNavTransition.kt, NavTransitionGeometry.kt and InstallerNavContainer.kt
// at f1750a1c. AndroidX Navigation Compose still owns the stack and predictive gesture.
package ing.fuyaoskyrocket.ui.app

import android.os.Build
import android.view.RoundedCorner
import androidx.activity.BackEventCompat
import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventDispatcherOwner
import androidx.navigationevent.NavigationEventInput
import kotlinx.coroutines.flow.Flow
import ing.fuyaoskyrocket.ui.AppMotion
import kotlin.math.roundToInt

internal enum class ExitDirection { Follow, Right, Left }
internal data class ScaleGesture(val progress: Float, val left: Boolean, val touchY: Float)
internal data class ScalePose(val scale: Float, val pivot: TransformOrigin, val x: Float, val y: Float, val shade: Float)

private val GestureCurve = CubicBezierEasing(.1f, .1f, 0f, 1f)

private fun snapEdge(value: Float, scale: Float, extent: Float, pivot: Float): Float {
    val edge = extent * pivot * (1f - scale)
    return (value + edge).roundToInt() - edge
}

/** Drag only scales. Translation starts at the release frame, without a jump in scale. */
internal fun scalePose(
    width: Float, height: Float, progress: Float, gesture: ScaleGesture?,
    committed: Boolean, direction: ExitDirection,
): ScalePose {
    val fraction = progress.coerceIn(0f, 1f)
    val release = gesture?.progress?.coerceIn(0f, .99f) ?: 0f
    val post = when {
        !committed -> 0f
        gesture == null -> AppMotion.ExpressiveEasing.transform(fraction)
        else -> FastOutSlowInEasing.transform(((fraction - release) / (1f - release)).coerceIn(0f, 1f))
    }
    val drag = GestureCurve.transform(if (committed) release else fraction)
    val raw = 1f - .15f * (drag + (1f - drag) * post)
    val scale = if (width > 0f) (raw * width).roundToInt() / width else raw
    val pivotX = if (gesture?.left == true) .8f else .2f
    val pivotY = if (gesture != null && height > 0f) (gesture.touchY / height).coerceIn(.1f, .9f) else .5f
    val sign = when (direction) {
        ExitDirection.Follow -> if (gesture?.left == true) 1f else -1f
        ExitDirection.Right -> 1f
        ExitDirection.Left -> -1f
    }
    return ScalePose(scale, TransformOrigin(pivotX, pivotY),
        snapEdge(sign * width * post, scale, width, pivotX), snapEdge(0f, scale, height, pivotY),
        .5f * (1f - post))
}

// SeekableTransitionState gives animateTo only (1 - fraction) of the duration.
// Reserve the second half for the full 200 ms commit, even at 100% finger travel.
internal const val ScaleCommitMillis = 200
internal const val ScaleSeekLimit = .5f

internal fun scaleProgress(phase: Float, release: Float, committed: Boolean): Float {
    if (!committed) return (phase / ScaleSeekLimit).coerceIn(0f, 1f)
    val start = release.coerceIn(0f, .99f)
    val post = ((phase - release * ScaleSeekLimit) / (1f - ScaleSeekLimit)).coerceIn(0f, 1f)
    return start + (1f - start) * post
}

/** Local input for NavHost alone. Content handlers remain on the original dispatcher,
 * preserving the priority of dialogs, search, selection and dirty editors. */
internal class ScaleHost(
    val controller: NavHostController, val direction: ExitDirection, val parent: NavigationEventDispatcherOwner,
) : NavigationEventInput(), NavigationEventDispatcherOwner {
    override val navigationEventDispatcher = NavigationEventDispatcher()
    private var attached = true
    private var forwarding = false
    var source: NavBackStackEntry? = null
        private set
    var gesture by mutableStateOf<ScaleGesture?>(null)
        private set
    init { navigationEventDispatcher.addInput(this) }

    suspend fun forward(events: Flow<BackEventCompat>) {
        val entry = controller.currentBackStackEntry
        var started = false
        var completed = false
        forwarding = true
        try {
            events.collect { event ->
                if (attached && entry != null && controller.currentBackStackEntry === entry) {
                    val progress = event.progress.coerceIn(0f, 1f)
                    val next = NavigationEvent(swipeEdge = event.swipeEdge, touchX = event.touchX,
                        touchY = event.touchY, progress = progress * ScaleSeekLimit)
                    if (!started) {
                        source = entry
                        dispatchOnBackStarted(next)
                        started = true
                    }
                    gesture = ScaleGesture(progress, event.swipeEdge == NavigationEvent.EDGE_LEFT, event.touchY)
                    dispatchOnBackProgressed(next)
                }
            }
            if (attached && entry != null && controller.currentBackStackEntry === entry) {
                if (!started) {
                    source = null
                    gesture = null
                }
                dispatchOnBackCompleted()
                completed = true
            }
        } finally {
            forwarding = false
            if (started && !completed && attached) dispatchOnBackCancelled()
        }
    }

    fun clearIfResting(entry: NavBackStackEntry) {
        if (!forwarding && source === entry) {
            source = null
            gesture = null
        }
    }

    fun dispose() {
        attached = false
        navigationEventDispatcher.dispose()
    }
}

internal val LocalScaleHost = staticCompositionLocalOf<ScaleHost?> { null }

@Composable
internal fun Modifier.scaleMotion(
    scope: AnimatedContentScope, entry: NavBackStackEntry, host: ScaleHost,
): Modifier {
    val current by host.controller.currentBackStackEntryAsState()
    val touch = host.source === entry && host.gesture != null
    val phase by scope.transition.animateFloat(transitionSpec = {
        tween(if (touch) ScaleCommitMillis * 2 else ScaleCommitMillis, easing = LinearEasing)
    }, label = "Scale back") { if (it == EnterExitState.PostExit) 1f else 0f }
    val exiting = scope.transition.targetState == EnterExitState.PostExit &&
        host.controller.previousBackStackEntry !== entry
    DisposableEffect(entry, host) { onDispose { host.clearIfResting(entry) } }
    if (!exiting) {
        SideEffect { host.clearIfResting(entry) }
        return this
    }
    val committed = current !== entry
    val density = LocalDensity.current
    val view = LocalView.current
    val insets = view.rootWindowInsets
    val radius = remember(density, insets) {
        val px = if (Build.VERSION.SDK_INT >= 31) insets?.getRoundedCorner(RoundedCorner.POSITION_TOP_LEFT)?.radius else null
        if (px != null && px > 0) with(density) { px.toDp() } else 32.dp
    }
    return scaleSurface(RoundedCornerShape(radius)) { w, h ->
        val gesture = host.gesture?.takeIf { host.source === entry }
        val progress = if (gesture != null) scaleProgress(phase, gesture.progress, committed) else phase
        scalePose(w, h, progress, gesture, committed, host.direction)
    }
}

internal fun Modifier.scaleSurface(
    corners: RoundedCornerShape, pose: (Float, Float) -> ScalePose,
) = drawBehind {
    drawRect(Color.Black, alpha = pose(size.width, size.height).shade)
}.graphicsLayer {
    val frame = pose(size.width, size.height)
    transformOrigin = frame.pivot
    scaleX = frame.scale
    scaleY = frame.scale
    translationX = frame.x
    translationY = frame.y
    shape = corners
    clip = true
}
