// SPDX-License-Identifier: GPL-3.0-only
package ing.fuyaoskyrocket.ui.app

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.Outline
import android.graphics.drawable.ColorDrawable
import android.view.RoundedCorner
import android.view.View
import android.view.ViewOutlineProvider
import android.view.animation.LinearInterpolator
import androidx.annotation.RequiresApi
import ing.fuyaoskyrocket.ui.Appearance
import ing.fuyaoskyrocket.ui.BackAnimation
import kotlin.math.roundToInt

/** A seekable pop effect for a host that keeps its own AndroidX FragmentManager.
 * Return [animator] from onCreateAnimator. Only the manager seeks, reverses,
 * and removes the views. The two pages retain the same drag until they settle. */
@RequiresApi(36)
class PageBackAnimator(
    view: View, appearance: Appearance, store: SharedPreferences, entering: Boolean, input: PageBackInput?,
) {
    private val drag = input?.drag
    private var restore: (() -> Unit)? = null

    /** Once this page resumes the FragmentManager has settled or cancelled the pop.
     * A cancelled special effect may never deliver its child's terminal frame. */
    fun onPageResumed() {
        restore?.invoke()
        restore = null
    }

    val animator: Animator = ValueAnimator.ofFloat(0f, 1f).apply {
        interpolator = LinearInterpolator()
        val sign = if (view.layoutDirection == View.LAYOUT_DIRECTION_RTL) -1 else 1
        val density = view.resources.displayMetrics.density
        val path = popPath(appearance.style, appearance.backAnimation, sign, (96 * density).roundToInt())
        if (!appearance.motion || !ValueAnimator.areAnimatorsEnabled() || appearance.backAnimation == BackAnimation.Disabled) {
            // FragmentManager seeks between 1 and duration - 1 even for a disabled transition.
            duration = 2
        } else if (path != null) {
            val layer = if (entering) path.previous else path.current
            duration = layer.millis.toLong()
            restore = {
                view.translationX = 0f
                view.translationY = 0f
                view.scaleX = 1f
                view.scaleY = 1f
                view.alpha = 1f
            }
            addUpdateListener {
                if (restore == null) return@addUpdateListener
                val fraction = it.animatedFraction
                val amount = layer.amount(fraction, entering)
                view.translationX = (layer.x?.invoke(view.width) ?: 0) * amount
                view.translationY = if (layer.lift) view.height * amount else 0f
                view.scaleX = 1f + (layer.scale - 1f) * amount
                view.scaleY = view.scaleX
                view.alpha = layer.opacity(fraction, entering)
            }
        } else {
            duration = if (drag == null) ScaleCommitMillis.toLong() else ScaleCommitMillis * 2L
            val direction = readExitDirection(store)
            val previousForeground = view.foreground
            val shade = ColorDrawable(Color.TRANSPARENT)
            val previousOutline = view.outlineProvider
            val clipped = view.clipToOutline
            val radius = view.rootWindowInsets?.getRoundedCorner(RoundedCorner.POSITION_TOP_LEFT)?.radius?.toFloat()
            val corners = object : ViewOutlineProvider() {
                override fun getOutline(v: View, outline: Outline) {
                    outline.setRoundRect(0, 0, v.width, v.height, radius ?: 32f * density)
                }
            }
            fun releaseSurface() {
                if (view.foreground === shade) view.foreground = previousForeground
                if (view.outlineProvider === corners) {
                    view.outlineProvider = previousOutline
                    view.clipToOutline = clipped
                    view.resetPivot()
                }
            }
            restore = {
                releaseSurface()
                if (!entering) {
                    view.scaleX = 1f
                    view.scaleY = 1f
                    view.translationX = 0f
                    view.translationY = 0f
                    view.resetPivot()
                }
            }
            addUpdateListener {
                if (restore == null) return@addUpdateListener
                val touch = drag?.touch
                val committed = drag?.committed ?: true
                val phase = if (touch == null) it.animatedFraction
                    else scaleProgress(it.animatedFraction, touch.progress, committed)
                val pose = scalePose(view.width.toFloat(), view.height.toFloat(), phase, touch, committed, direction)
                if (entering) {
                    shade.color = Color.argb((pose.shade * 255).roundToInt(), 0, 0, 0)
                    if (pose.shade == 0f) releaseSurface()
                    else if (view.foreground !== shade) view.foreground = shade
                } else {
                    view.pivotX = pose.pivot.pivotFractionX * view.width
                    view.pivotY = pose.pivot.pivotFractionY * view.height
                    view.scaleX = pose.scale
                    view.scaleY = pose.scale
                    view.translationX = pose.x
                    view.translationY = pose.y
                    // FragmentManager clamps the first and last seek frames to 1 ms.
                    if (it.animatedFraction * duration <= 1f) releaseSurface()
                    else if (view.outlineProvider !== corners) {
                        view.outlineProvider = corners
                        view.clipToOutline = true
                    }
                }
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) = releaseSurface()
            })
        }
    }
}

internal fun PopLayer.amount(fraction: Float, entering: Boolean): Float {
    val elapsed = easing.transform(fraction)
    return if (entering) 1f - elapsed else elapsed
}

internal fun PopLayer.opacity(fraction: Float, entering: Boolean): Float {
    val fade = ((fraction * millis - delay) / fadeMillis).coerceIn(0f, 1f)
    return 1f + (alpha - 1f) * amount(fade, entering)
}
