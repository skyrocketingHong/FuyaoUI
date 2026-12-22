// SPDX-License-Identifier: GPL-3.0-only
package ing.fuyaoskyrocket.ui.app

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.Outline
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.view.RoundedCorner
import android.view.View
import android.view.ViewOutlineProvider
import android.view.animation.LinearInterpolator
import androidx.activity.BackEventCompat
import ing.fuyaoskyrocket.ui.Appearance
import ing.fuyaoskyrocket.ui.BackAnimation
import kotlin.math.roundToInt

/** A seekable pop effect for a host that keeps its own AndroidX FragmentManager.
 * Return [animator] from onCreateAnimator. Forward stack progress and commit for
 * the touch pivot and direction. The manager alone owns back, cancellation and removal. */
class PageBackAnimator(view: View, appearance: Appearance, store: SharedPreferences, entering: Boolean) {
    private var gesture: ScaleGesture? = null
    private var committed = false

    fun progress(event: BackEventCompat) {
        gesture = ScaleGesture(event.progress, event.swipeEdge == BackEventCompat.EDGE_LEFT, event.touchY)
    }

    fun commit() { committed = true }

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
            addUpdateListener {
                val fraction = it.animatedFraction
                val amount = layer.amount(fraction, entering)
                view.translationX = (layer.x?.invoke(view.width) ?: 0) * amount
                view.translationY = if (layer.lift) view.height * amount else 0f
                view.scaleX = 1f + (layer.scale - 1f) * amount
                view.scaleY = view.scaleX
                view.alpha = layer.opacity(fraction, entering)
            }
        } else {
            duration = ScaleCommitMillis.toLong()
            val direction = readExitDirection(store)
            val previousForeground = view.foreground
            val shade = ColorDrawable(Color.TRANSPARENT)
            val previousOutline = view.outlineProvider
            val clipped = view.clipToOutline
            val radius = if (Build.VERSION.SDK_INT >= 31)
                view.rootWindowInsets?.getRoundedCorner(RoundedCorner.POSITION_TOP_LEFT)?.radius?.toFloat() else null
            val corners = object : ViewOutlineProvider() {
                override fun getOutline(v: View, outline: Outline) {
                    outline.setRoundRect(0, 0, v.width, v.height, radius ?: 32f * density)
                }
            }
            addUpdateListener {
                val touch = gesture
                val phase = it.animatedFraction
                val pose = scalePose(view.width.toFloat(), view.height.toFloat(), phase, touch,
                    committed || touch == null, direction)
                if (entering) {
                    shade.color = Color.argb((pose.shade * 255).roundToInt(), 0, 0, 0)
                    if (view.foreground !== shade) view.foreground = shade
                } else {
                    view.pivotX = pose.pivot.pivotFractionX * view.width
                    view.pivotY = pose.pivot.pivotFractionY * view.height
                    view.scaleX = pose.scale
                    view.scaleY = pose.scale
                    view.translationX = pose.x
                    view.translationY = pose.y
                    if (view.outlineProvider !== corners) {
                        view.outlineProvider = corners
                        view.clipToOutline = true
                    }
                }
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    if (view.foreground === shade) view.foreground = previousForeground
                    if (view.outlineProvider === corners) {
                        view.outlineProvider = previousOutline
                        view.clipToOutline = clipped
                        if (Build.VERSION.SDK_INT >= 28) view.resetPivot()
                    }
                }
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
