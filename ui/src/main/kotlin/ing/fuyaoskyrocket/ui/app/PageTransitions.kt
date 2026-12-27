// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 InstallerX Revived contributors
// Adapted from InstallerX-Revived f1750a1c ui/animation/predictiveback.
// AndroidX NavHost owns gesture progress, velocity, cancellation and commit.
package ing.fuyaoskyrocket.ui.app

import ing.fuyaoskyrocket.ui.capabilities
import androidx.compose.animation.*
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.IntOffset
import ing.fuyaoskyrocket.ui.AppMotion
import ing.fuyaoskyrocket.ui.BackAnimation
import ing.fuyaoskyrocket.ui.FuyaoStyle
import ing.fuyaoskyrocket.ui.miuix.MiuixNavEasing

internal val FastOutExtraSlowIn: Easing = run {
    val knotX = .166666f
    val knotY = .4f
    val first = CubicBezierEasing(.05f / knotX, 0f, .133333f / knotX, .06f / knotY)
    val second = CubicBezierEasing(
        (.208333f - knotX) / (1f - knotX), (.82f - knotY) / (1f - knotY),
        (.25f - knotX) / (1f - knotX), 1f,
    )
    Easing { fraction ->
        if (fraction < knotX) knotY * first.transform(fraction / knotX)
        else knotY + (1f - knotY) * second.transform((fraction - knotX) / (1f - knotX))
    }
}

internal class PageTransitions(
    val enter: EnterTransition = EnterTransition.None,
    val exit: ExitTransition = ExitTransition.None,
    val restore: EnterTransition = EnterTransition.None,
    val dismiss: ExitTransition = ExitTransition.None,
    // A shared title must not extend a seekable pop. Scale clips the entire
    // outgoing surface, so its title stays on that surface instead of an overlay.
    val titlePopMillis: Int = 0,
)

// Compose and FragmentManager seek the same pair of paths, in opposite directions
// for restore (the page underneath) and dismiss (the outgoing page).
internal class PopLayer(
    val millis: Int,
    val easing: Easing = LinearEasing,
    val x: ((Int) -> Int)? = null,
    val lift: Boolean = false,
    val scale: Float = 1f,
    val alpha: Float = 1f,
    val fadeMillis: Int = millis,
    val delay: Int = 0,
) {
    private val travel get() = tween<IntOffset>(millis, easing = easing)
    private val zoom get() = tween<Float>(millis, easing = easing)
    private val fade get() = tween<Float>(fadeMillis, delay, easing)

    fun restore(): EnterTransition {
        var effect = EnterTransition.None
        if (x != null) effect += slideInHorizontally(travel, x)
        if (scale != 1f) effect += scaleIn(zoom, initialScale = scale)
        if (alpha != 1f) effect += fadeIn(fade, initialAlpha = alpha)
        return effect
    }

    fun dismiss(): ExitTransition {
        var effect = ExitTransition.None
        if (x != null) effect += slideOutHorizontally(travel, x)
        if (lift) effect += slideOutVertically(travel) { it }
        if (scale != 1f) effect += scaleOut(zoom, targetScale = scale)
        if (alpha != 1f) effect += fadeOut(fade, targetAlpha = alpha)
        return effect
    }
}

internal class PopPath(val previous: PopLayer, val current: PopLayer)

internal fun popPath(style: FuyaoStyle, animation: BackAnimation, sign: Int, drift: Int): PopPath? {
    if (animation == BackAnimation.Disabled) return null
    if (!style.capabilities.motion) return PopPath(
        PopLayer(280, FastOutSlowInEasing, x = { -sign * it / 4 }),
        PopLayer(280, FastOutSlowInEasing, x = { sign * it }),
    )
    return when (animation) {
        BackAnimation.Android -> PopPath(
            PopLayer(450, FastOutExtraSlowIn, x = { -sign * drift }),
            PopLayer(450, x = { sign * drift }, scale = .9f, alpha = 0f, fadeMillis = 333, delay = 95),
        )
        BackAnimation.Classic -> PopPath(
            PopLayer(200, AppMotion.ExpressiveEasing, x = { -sign * it }),
            PopLayer(200, AppMotion.ExpressiveEasing, scale = .9f, alpha = 0f),
        )
        BackAnimation.Parallax -> PopPath(
            PopLayer(320, x = { -sign * drift / 2 }),
            PopLayer(320, x = { sign * drift }, alpha = 0f),
        )
        BackAnimation.Crossfade -> PopPath(PopLayer(260, alpha = .95f), PopLayer(260, alpha = 0f))
        BackAnimation.Lift -> PopPath(PopLayer(320, scale = .96f), PopLayer(320, lift = true))
        BackAnimation.Miuix -> PopPath(
            PopLayer(280, x = { -sign * it / 4 }, alpha = .9f),
            PopLayer(280, x = { sign * it }),
        )
        BackAnimation.Scale, BackAnimation.Disabled -> null
    }
}

/** NavHost seeks the pop pair during predictive back. Do not start a separate gesture clock. */
internal fun pageTransitions(
    style: FuyaoStyle, animation: BackAnimation, motion: Boolean, rtl: Boolean, drift: Int,
): PageTransitions {
    if (!motion) return PageTransitions()
    val sign = if (rtl) -1 else 1
    val path = popPath(style, animation, sign, drift)
    val scale = style.capabilities.motion && animation == BackAnimation.Scale
    val settle = tween<Float>(ScaleCommitMillis, easing = AppMotion.ExpressiveEasing)
    // Scale owns its own geometry. Keep both native entries opaque during the handoff.
    fun pair(enter: EnterTransition, exit: ExitTransition) = PageTransitions(
        enter, exit,
        if (scale) fadeIn(settle, initialAlpha = 1f) else path?.previous?.restore() ?: EnterTransition.None,
        if (scale) fadeOut(settle, targetAlpha = 1f) else path?.current?.dismiss() ?: ExitTransition.None,
        path?.current?.millis ?: 0,
    )
    if (!style.capabilities.motion) return pair(
        slideInHorizontally(tween(280)) { sign * it },
        slideOutHorizontally(tween(280)) { -sign * it / 4 },
    )
    return when (animation) {
        // AOSP's 96 dp cross-activity drift, with a short delayed opening fade.
        BackAnimation.Android -> {
            val lateral = tween<IntOffset>(450, easing = FastOutExtraSlowIn)
            pair(slideInHorizontally(lateral) { sign * drift } + fadeIn(tween(83, delayMillis = 50)),
                slideOutHorizontally(lateral) { -sign * drift })
        }
        BackAnimation.Parallax -> {
            val travel = tween<IntOffset>(360, easing = AppMotion.StateEasing)
            pair(slideInHorizontally(travel) { sign * drift } + fadeIn(settle),
                slideOutHorizontally(travel) { -sign * drift / 2 })
        }
        BackAnimation.Crossfade -> pair(fadeIn(tween(260)), ExitTransition.None)
        BackAnimation.Lift -> pair(
            slideInVertically(tween(400, easing = AppMotion.StateEasing)) { it },
            scaleOut(tween(400, easing = AppMotion.StateEasing), targetScale = .96f),
        )
        // miuix-nav 0.9.5-rc06: full-width entry, quarter-width parallax and 10% dimming.
        else -> pair(
            slideInHorizontally(tween(500, easing = MiuixNavEasing)) { sign * it },
            slideOutHorizontally(tween(500, easing = MiuixNavEasing)) { -sign * it / 4 } +
                fadeOut(tween(500, easing = MiuixNavEasing), targetAlpha = .9f),
        )
    }
}
