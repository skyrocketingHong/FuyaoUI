// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 InstallerX Revived contributors
// Adapted from InstallerX-Revived f1750a1c ui/animation/predictiveback.
// AndroidX NavHost owns gesture progress, velocity, cancellation and commit.
package ing.fuyaoskyrocket.ui.app

import androidx.compose.animation.*
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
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
)

/** NavHost seeks the pop pair during predictive back. Do not start a separate gesture clock. */
internal fun pageTransitions(
    style: FuyaoStyle, animation: BackAnimation, motion: Boolean, rtl: Boolean, drift: Int,
): PageTransitions {
    if (!motion) return PageTransitions()
    if (animation == BackAnimation.Disabled) {
        val forward = pageTransitions(style, BackAnimation.Miuix, true, rtl, drift)
        return PageTransitions(forward.enter, forward.exit)
    }
    val sign = if (rtl) -1 else 1
    if (!style.effects) return PageTransitions(
        slideInHorizontally(tween(280)) { sign * it },
        slideOutHorizontally(tween(280)) { -sign * it / 4 },
        slideInHorizontally(tween(280)) { -sign * it / 4 },
        slideOutHorizontally(tween(280)) { sign * it },
    )

    // AOSP's 96 dp cross-activity drift, with a short delayed opening fade and a
    // progressive closing fade so the previous page remains visible while seeking.
    if (animation == BackAnimation.Android) {
        val lateral = tween<IntOffset>(450, easing = FastOutExtraSlowIn)
        return PageTransitions(
            slideInHorizontally(lateral) { sign * drift } + fadeIn(tween(83, delayMillis = 50)),
            slideOutHorizontally(lateral) { -sign * drift },
            slideInHorizontally(lateral) { -sign * drift },
            slideOutHorizontally(tween(450, easing = LinearEasing)) { sign * drift } +
                scaleOut(tween(450, easing = LinearEasing), targetScale = .9f) +
                fadeOut(tween(333, delayMillis = 95, easing = LinearEasing)),
        )
    }

    // miuix-nav 0.9.5-rc06: full-width entry, quarter-width parallax and 10% dimming.
    val enter = slideInHorizontally(tween(500, easing = MiuixNavEasing)) { sign * it }
    val exit = slideOutHorizontally(tween(500, easing = MiuixNavEasing)) { -sign * it / 4 } +
        fadeOut(tween(500, easing = MiuixNavEasing), targetAlpha = .9f)
    val settle = tween<Float>(200, easing = AppMotion.ExpressiveEasing)
    val slide = tween<IntOffset>(200, easing = AppMotion.ExpressiveEasing)
    return when (animation) {
        // The page layer seeks the scale, pivot, scrim and four corners. Hold
        // both native entries opaque through the same 200 ms transition.
        BackAnimation.Scale -> PageTransitions(
            enter, exit, fadeIn(settle, initialAlpha = 1f), fadeOut(settle, targetAlpha = 1f),
        )
        BackAnimation.Classic -> PageTransitions(
            enter, exit, slideInHorizontally(slide) { -sign * it },
            scaleOut(settle, targetScale = .9f) + fadeOut(settle),
        )
        BackAnimation.Parallax -> {
            val travel = tween<IntOffset>(360, easing = AppMotion.StateEasing)
            val seek = tween<IntOffset>(320, easing = LinearEasing)
            PageTransitions(
                slideInHorizontally(travel) { sign * drift } + fadeIn(settle),
                slideOutHorizontally(travel) { -sign * drift / 2 },
                slideInHorizontally(seek) { -sign * drift / 2 },
                slideOutHorizontally(seek) { sign * drift } + fadeOut(tween(320, easing = LinearEasing)),
            )
        }
        BackAnimation.Crossfade -> PageTransitions(
            fadeIn(tween(260)), ExitTransition.None,
            fadeIn(tween(260, easing = LinearEasing), initialAlpha = .95f),
            fadeOut(tween(260, easing = LinearEasing)),
        )
        BackAnimation.Lift -> PageTransitions(
            slideInVertically(tween(400, easing = AppMotion.StateEasing)) { it },
            scaleOut(tween(400, easing = AppMotion.StateEasing), targetScale = .96f),
            scaleIn(tween(320, easing = LinearEasing), initialScale = .96f),
            slideOutVertically(tween(320, easing = LinearEasing)) { it },
        )
        else -> PageTransitions(
            enter, exit,
            slideInHorizontally(tween(280, easing = LinearEasing)) { -sign * it / 4 } +
                fadeIn(tween(280, easing = LinearEasing), initialAlpha = .9f),
            slideOutHorizontally(tween(280, easing = LinearEasing)) { sign * it },
        )
    }
}
