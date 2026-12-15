// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 InstallerX Revived contributors
// Adapted from ScaleNavTransition.kt, NavTransitionGeometry.kt and InstallerNavContainer.kt
// at f1750a1c. AndroidX Navigation Compose still owns the stack and predictive gesture.
package ing.fuyaoskyrocket.ui.app

import android.os.Build
import android.view.RoundedCorner
import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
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

internal class ScaleHost(val controller: NavHostController, val direction: ExitDirection)
internal val LocalScaleHost = staticCompositionLocalOf<ScaleHost?> { null }

@Composable
private fun AnimatedContentScope.scaleModifier(entry: NavBackStackEntry, host: ScaleHost): Modifier {
    val current by host.controller.currentBackStackEntryAsState()
    val progress by transition.animateFloat(transitionSpec = { tween(200, easing = LinearEasing) },
        label = "Scale back") { if (it == EnterExitState.PostExit) 1f else 0f }
    // The previous entry also exits when pushing a new destination. Preserve
    // the ordinary forward animation in that case.
    if (transition.targetState != EnterExitState.PostExit || host.controller.previousBackStackEntry === entry) return Modifier
    val dispatcher = LocalNavigationEventDispatcherOwner.current?.navigationEventDispatcher
    var gesture by remember(entry) { mutableStateOf<ScaleGesture?>(null) }
    LaunchedEffect(dispatcher, entry) {
        // Observe the dispatcher that NavHost uses, without consuming a second callback.
        dispatcher?.transitionState?.collect { state ->
            val event = (state as? NavigationEventTransitionState.InProgress)?.latestEvent
            if (event != null && host.controller.currentBackStackEntry === entry) {
                gesture = ScaleGesture(event.progress, event.swipeEdge == NavigationEvent.EDGE_LEFT, event.touchY)
            }
        }
    }
    val committed = current !== entry
    val density = LocalDensity.current
    val view = LocalView.current
    val insets = view.rootWindowInsets
    val radius = remember(density, insets) {
        val px = if (Build.VERSION.SDK_INT >= 31) insets?.getRoundedCorner(RoundedCorner.POSITION_TOP_LEFT)?.radius else null
        if (px != null && px > 0) with(density) { px.toDp() } else 32.dp
    }
    return Modifier.scaleSurface(RoundedCornerShape(radius)) { w, h ->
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

internal fun NavGraphBuilder.page(route: String, content: @Composable (NavBackStackEntry) -> Unit) {
    composable(route) { entry ->
        val host = LocalScaleHost.current
        val effect = if (host == null) Modifier else scaleModifier(entry, host)
        Box(Modifier.fillMaxSize().then(effect)) { content(entry) }
    }
}
