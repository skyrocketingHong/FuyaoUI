// SPDX-License-Identifier: LGPL-2.1-or-later
// SPDX-FileCopyrightText: Copyright 2021-2025 Fcitx5 for Android Contributors
// Adapted from FuyaoKeyboard 64c3da2f. The keyboard owns input, geometry and view attachment.
package ing.fuyaoskyrocket.ui.motion

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.animation.TimeInterpolator
import android.animation.ValueAnimator
import android.os.SystemClock
import android.transition.Slide
import android.transition.TransitionManager
import android.transition.TransitionSet
import android.transition.TransitionValues
import android.transition.Visibility
import android.view.View
import android.view.ViewGroup
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.PathInterpolator
import android.widget.ViewAnimator
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import ing.fuyaoskyrocket.ui.activeWhile
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt

/** The input window has its own motion preference and no activity navigation controller. */
object InputMotion {
    private val exit = PathInterpolator(.3f, 0f, .8f, .15f)
    private val enter = PathInterpolator(.05f, .7f, .1f, 1f)
    private val standard = PathInterpolator(.2f, 0f, 0f, 1f)
    private fun View.px(dp: Float) = resources.displayMetrics.density * dp

    fun cancel(view: View) = view.animate().cancel()

    fun moveIndicator(view: View, x: Float, animate: Boolean) {
        cancel(view)
        if (animate) view.animate().translationX(x).setDuration(180L).setInterpolator(standard).start()
        else view.translationX = x
    }

    fun rotateIcon(view: View, angle: Float, animate: Boolean) {
        cancel(view)
        if (animate && view.rotation != angle) {
            view.animate().rotation(angle).setDuration(200L).setInterpolator(enter).start()
        } else view.rotation = angle
    }

    fun showBar(previous: View?, next: View, expanding: Boolean, animate: Boolean) {
        previous?.let(::cancel)
        cancel(next)
        if (!animate) {
            next.alpha = 1f
            next.scaleX = 1f
            next.scaleY = 1f
            return
        }
        if (next.alpha == 1f) {
            next.alpha = 0f
            next.scaleX = if (expanding) .97f else 1f
            next.scaleY = next.scaleX
        }
        next.animate().alpha(1f).scaleX(1f).scaleY(1f)
            .setDuration(if (expanding) 220L else 110L)
            .setInterpolator(if (expanding) enter else standard).start()
    }

    fun switchRow(container: ViewAnimator, index: Int, closing: Boolean, animate: Boolean) {
        val old = container.currentView ?: return
        val next = container.getChildAt(index)
        val target = if (closing) old else next
        val shift = container.px(if (container.layoutDirection == View.LAYOUT_DIRECTION_RTL) 12f else -12f)
        cancel(old)
        cancel(next)
        if (!animate) {
            container.displayedChild = index
            next.alpha = 1f
            next.translationX = 0f
            return
        }
        if (!closing && target !== old) {
            target.alpha = 0f
            target.translationX = shift
            container.displayedChild = index
        }
        target.animate().alpha(if (closing) 0f else 1f).translationX(if (closing) shift else 0f)
            .setDuration(if (closing) 120L else 180L).setInterpolator(standard)
            .withEndAction { if (closing) container.displayedChild = index }.start()
    }

    fun slideRows(parent: ViewGroup, incoming: View, outgoing: View, inGravity: Int, outGravity: Int) {
        fun slide(view: View, gravity: Int) = Slide(gravity).apply {
            duration = 180L
            interpolator = standard
            addTarget(view)
        }
        TransitionManager.beginDelayedTransition(parent, TransitionSet()
            .addTransition(slide(incoming, inGravity)).addTransition(slide(outgoing, outGravity)))
    }

    fun changePanels(parent: ViewGroup, incoming: View?, outgoing: View?) {
        if (incoming == null && outgoing == null) return
        val set = TransitionSet()
        if (incoming != null) set.addTransition(PanelTransition(true).addTarget(incoming))
        if (outgoing != null) set.addTransition(PanelTransition(false).addTarget(outgoing))
        TransitionManager.beginDelayedTransition(parent, set)
    }

    private class PanelTransition(appearing: Boolean) : Visibility() {
        init {
            mode = if (appearing) MODE_IN else MODE_OUT
            duration = if (appearing) 180L else 120L
            interpolator = if (appearing) enter else standard
        }

        override fun onAppear(parent: ViewGroup, view: View, start: TransitionValues?, end: TransitionValues?) =
            move(view, true)

        override fun onDisappear(parent: ViewGroup, view: View, start: TransitionValues?, end: TransitionValues?) =
            move(view, false)

        private fun move(view: View, appearing: Boolean): Animator {
            val distance = view.px(16f)
            if (appearing) {
                view.alpha = 0f
                view.translationY = distance
            }
            return ObjectAnimator.ofPropertyValuesHolder(view,
                PropertyValuesHolder.ofFloat(View.ALPHA, if (appearing) 1f else 0f),
                PropertyValuesHolder.ofFloat(View.TRANSLATION_Y, if (appearing) 0f else distance),
            ).apply {
                addListener(object : AnimatorListenerAdapter() {
                    override fun onAnimationEnd(animation: Animator) {
                        view.alpha = 1f
                        view.translationY = 0f
                    }
                })
            }
        }
    }

    fun prepareMenu(view: View, animate: Boolean) {
        cancel(view)
        view.alpha = if (animate) 0f else 1f
        view.scaleX = if (animate) .88f else 1f
        view.scaleY = view.scaleX
    }

    fun showMenu(view: View) {
        view.animate().alpha(1f).scaleX(1f).scaleY(1f).setInterpolator(enter).setDuration(190L).start()
    }

    fun hideMenu(view: View, complete: () -> Unit) {
        view.animate().alpha(0f).scaleX(.92f).scaleY(.92f)
            .setInterpolator(exit).setDuration(130L).withEndAction { complete() }.start()
    }

    fun showOptions(view: View) {
        cancel(view)
        view.scaleX = .9f
        view.scaleY = .9f
        view.alpha = 0f
        view.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(120L).setInterpolator(enter).start()
    }

    fun showPreview(view: View, collapsed: Float, resume: Boolean, animate: Boolean) {
        cancel(view)
        if (!resume || !animate) {
            view.alpha = 1f
            view.scaleX = if (animate) collapsed else 1f
            view.scaleY = if (animate) .72f else 1f
            view.translationY = if (animate) view.px(6f) else 0f
        }
        if (animate) view.animate().alpha(1f).scaleX(1f).scaleY(1f).translationY(0f)
            .setInterpolator(standard).setDuration(60L).start()
    }

    fun changePreviewLabel(view: View) {
        cancel(view)
        view.scaleX = .92f
        view.scaleY = .92f
        view.animate().scaleX(1f).scaleY(1f).setDuration(70L).setInterpolator(standard).start()
    }

    /** Return the pending task so a second press can cancel it without dismissing its new owner. */
    fun dismissPreview(view: View, collapsed: Float, classic: Boolean, shownAt: Long, done: () -> Unit): Runnable {
        val task = Runnable {
            if (classic) done() else view.animate().alpha(0f).scaleX(collapsed).scaleY(.72f)
                .translationY(view.px(6f)).setDuration(70L).setInterpolator(standard).withEndAction { done() }.start()
        }
        val delay = if (classic) (100L - (SystemClock.uptimeMillis() - shownAt)).coerceAtLeast(0) else 45L
        view.postDelayed(task, delay)
        return task
    }

    fun blinkCursor(cursor: View, enabled: () -> Boolean): Runnable {
        val blink = object : Runnable {
            override fun run() {
                if (!enabled()) {
                    cursor.alpha = 1f
                    return
                }
                cursor.alpha = 1f - cursor.alpha
                cursor.postDelayed(this, 500L)
            }
        }
        cursor.alpha = 1f
        if (enabled()) cursor.postDelayed(blink, 500L)
        return blink
    }

    // Return unstarted animators. The owner must register each handle before even a synchronous end.
    fun candidates(
        progress: Float, open: Boolean, velocity: Float, height: Int, render: (Float) -> Unit, done: () -> Unit,
    ): Animator = progressAnimator(progress, if (open) 1f else 0f,
        260L - (abs(velocity) / height.coerceAtLeast(1) * 10).toLong().coerceAtMost(40), enter, render, done)

    fun preedit(
        progress: Float, visible: Boolean, integrated: Boolean, render: (Float) -> Unit, done: () -> Unit,
    ): Animator = progressAnimator(progress, if (visible) 1f else 0f, if (visible) 150L else 110L,
        if (integrated) AccelerateDecelerateInterpolator() else standard, render, done)

    fun toolbarShape(pressed: Boolean, morphing: Boolean, render: (Float) -> Unit): Animator {
        val millis = when {
            morphing -> 200L
            pressed -> 110L
            else -> 135L
        }
        val easing = if (pressed && !morphing) standard else TimeInterpolator(::toolbarSpring)
        return progressAnimator(0f, 1f, millis, easing, render)
    }

    private fun progressAnimator(
        from: Float, to: Float, millis: Long, easing: TimeInterpolator,
        render: (Float) -> Unit, done: (() -> Unit)? = null,
    ): Animator = ValueAnimator.ofFloat(from, to).apply {
        duration = millis
        interpolator = easing
        addUpdateListener { render(it.animatedValue as Float) }
        if (done != null) addListener(object : AnimatorListenerAdapter() {
            private var cancelled = false
            override fun onAnimationCancel(animation: Animator) { cancelled = true }
            override fun onAnimationEnd(animation: Animator) { if (!cancelled) done() }
        })
    }
}

/** Spatial response of the Expressive input toolbar. Pure for host geometry tests. */
fun toolbarSpring(fraction: Float): Float {
    if (fraction <= 0f || fraction >= 1f) return fraction.coerceIn(0f, 1f)
    val damping = .92f.toDouble()
    val phase = 2 * PI * .95f
    val frequency = sqrt(1 - damping * damping)
    fun response(t: Double): Double {
        val a = t * phase
        return 1 - exp(-damping * a) * (cos(frequency * a) + damping / frequency * sin(frequency * a))
    }
    return (response(fraction.toDouble()) / response(1.0)).toFloat()
}

@Composable
fun InputMenuContent(confirming: Boolean, motion: Boolean, content: @Composable (Boolean) -> Unit) {
    Crossfade(confirming, animationSpec = tween(if (motion) 140 else 0), label = "Menu actions") { deleting ->
        Box(Modifier.activeWhile(deleting == confirming)) { content(deleting) }
    }
}
