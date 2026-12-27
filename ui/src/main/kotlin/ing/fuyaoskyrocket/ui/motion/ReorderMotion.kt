// Adapted from FuyaoLocale 7723e41.
// SPDX-License-Identifier: AGPL-3.0-only
package ing.fuyaoskyrocket.ui.motion

import androidx.compose.animation.core.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import ing.fuyaoskyrocket.ui.AppMotion

/** The app supplies its real draft position and velocity; a new grab cancels the caller's job. */
suspend fun reorderScale(from: Float, lifted: Boolean, update: (Float) -> Unit) {
    val target = if (lifted) .82f else 1f
    if (from != target) animate(from, target, animationSpec = tween(150, easing = AppMotion.StateEasing)) { value, _ ->
        update(value)
    }
}

suspend fun settleReorder(
    from: Offset, target: Offset, initialVelocity: Offset, update: (position: Offset, velocity: Offset) -> Unit,
) {
    Animatable(from, Offset.VectorConverter).animateTo(
        targetValue = target,
        animationSpec = spring(
            dampingRatio = AppMotion.ReturnDampingRatio, stiffness = AppMotion.ReturnStiffness,
            visibilityThreshold = Offset(AppMotion.PixelThreshold, AppMotion.PixelThreshold),
        ),
        initialVelocity = initialVelocity,
    ) { update(value, velocity) }
}

fun Modifier.reorderOverlay(position: () -> Offset, pivot: () -> Offset, scale: () -> Float) = graphicsLayer {
    val grab = pivot()
    transformOrigin = TransformOrigin(grab.x / size.width.coerceAtLeast(1f), grab.y / size.height.coerceAtLeast(1f))
    val point = position()
    translationX = point.x
    translationY = point.y
    val factor = scale()
    scaleX = factor
    scaleY = factor
}
