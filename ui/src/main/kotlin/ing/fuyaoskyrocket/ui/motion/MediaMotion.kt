// Adapted from FuyaoPhotos ba4ceaa, Android navigation, save progress and secondary panels.
// SPDX-License-Identifier: AGPL-3.0-only
package ing.fuyaoskyrocket.ui.motion

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalConfiguration
import ing.fuyaoskyrocket.ui.AppMotion
import ing.fuyaoskyrocket.ui.LocalAppMotionEnabled
import ing.fuyaoskyrocket.ui.LocalAppearance
import ing.fuyaoskyrocket.ui.activeWhile
import ing.fuyaoskyrocket.ui.app.LocalTabAnimation
import ing.fuyaoskyrocket.ui.app.LocalTitleHost
import ing.fuyaoskyrocket.ui.app.LocalTitlePage
import ing.fuyaoskyrocket.ui.app.TabAnimation
import ing.fuyaoskyrocket.ui.capabilities

private data class MediaKey(val value: Any)

/** Pair eligible views inside a FuyaoNavHost. A pop always belongs to the selected back effect. */
@Composable
fun Modifier.mediaAnchor(key: Any): Modifier {
    val host = LocalTitleHost.current ?: return this
    val page = LocalTitlePage.current ?: return this
    if (!page.forward) return this
    return with(host.layout) {
        this@mediaAnchor.sharedElement(
            rememberSharedContentState(MediaKey(key)), page.scope,
            boundsTransform = { _, _ -> tween(host.millis, easing = DetailEasing) },
        )
    }
}

@Composable
internal fun sharedMotionMillis(): Int = if (LocalConfiguration.current.screenWidthDp >= 600) 340 else 500

/** Use for a forward route with matching media anchors. Return null for all other routes. */
@Composable
fun mediaEnter(): ContentTransform? {
    val value = LocalAppearance.current
    if (!LocalAppMotionEnabled.current || !value.style.capabilities.motion) return null
    val duration = sharedMotionMillis()
    return remember(duration) {
        fadeIn(tween(duration / 2, delayMillis = duration / 2)) togetherWith
            fadeOut(tween(duration * 3 / 10))
    }
}

/** Tap-only secondary panels. Exiting controls remain drawable but cannot keep input or focus. */
@Composable
fun <T> MotionPanel(
    value: T, modifier: Modifier = Modifier, tabIndex: ((T) -> Int)? = null,
    content: @Composable (T, Boolean) -> Unit,
) {
    val motion = LocalAppMotionEnabled.current
    val style = if (LocalAppearance.current.style.capabilities.motion) LocalTabAnimation.current else TabAnimation.Slide
    val duration = if (tabIndex == null) AppMotion.StateColorMillis else style.spec.durationMillis
    AnimatedContent(value, modifier.clipToBounds(), transitionSpec = {
        val effect = when {
            !motion -> EnterTransition.None togetherWith ExitTransition.None
            tabIndex != null && style == TabAnimation.Slide -> {
                val direction = if (tabIndex(targetState) > tabIndex(initialState))
                    AnimatedContentTransitionScope.SlideDirection.Start else AnimatedContentTransitionScope.SlideDirection.End
                val spec = tween<androidx.compose.ui.unit.IntOffset>(duration, easing = style.spec.easing)
                slideIntoContainer(direction, spec) togetherWith slideOutOfContainer(direction, spec)
            }
            else -> fadeIn(tween(duration)) togetherWith fadeOut(tween(duration))
        }
        effect.using(null)
    }, label = "Panel") { item ->
        val active = item == value
        Box(Modifier.activeWhile(active), propagateMinConstraints = true) { content(item, active) }
    }
}

/** Discrete control changes only. Live gestures and continuous input retain their native values. */
@Composable
fun motionValue(target: Float): State<Float> = animateFloatAsState(
    target, if (LocalAppMotionEnabled.current) tween(AppMotion.BarVisibilityMillis, easing = AppMotion.ExpressiveEasing)
    else snap(), label = "Control",
)

/** Reset the ring immediately when an operation stops or the next operation starts. */
@Composable
fun motionProgress(value: Float, running: Boolean = true): State<Float> {
    val target = value.coerceIn(0f, 1f)
    val enabled = running && LocalAppMotionEnabled.current
    val progress = remember(enabled) { Animatable(target) }
    LaunchedEffect(progress, target) {
        if (enabled && target > progress.value) {
            progress.animateTo(target, tween(AppMotion.BarVisibilityMillis, easing = LinearOutSlowInEasing))
        } else progress.snapTo(target)
    }
    return progress.asState()
}

/** The caller owns cancellation and converts the fraction to its domain coordinates. */
suspend fun runControlMotion(enabled: Boolean, update: (Float) -> Unit) {
    if (enabled) animate(0f, 1f, animationSpec = tween(AppMotion.BarVisibilityMillis, easing = AppMotion.ExpressiveEasing)) {
        fraction, _ -> update(fraction)
    } else update(1f)
}
