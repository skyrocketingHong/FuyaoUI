package ing.fuyaoskyrocket.ui

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.animation.ValueAnimator
import android.app.Activity
import android.content.SharedPreferences
import android.os.Bundle
import android.os.SystemClock
import android.view.View
import android.view.animation.AnimationUtils
import androidx.core.splashscreen.SplashScreen

/** Applies only to a new launch, never to a saved-state recreation or a warm resume. */
object LaunchDuration {
    const val Default = 800
    const val Maximum = 3000
    private const val Key = "splash_duration_ms"

    fun read(store: SharedPreferences) = store.getInt(Key, Default).coerceIn(0, Maximum)

    fun save(store: SharedPreferences, millis: Int) {
        store.edit().putInt(Key, millis.coerceIn(0, Maximum)).apply()
    }

    // Android reports icon start in epoch milliseconds, independently of Activity creation.
    internal fun iconRemaining(start: Long, duration: Long, now: Long): Long =
        if (start <= 0 || start > now || duration <= 0) 0L
        else remaining(duration.coerceAtMost(Maximum.toLong()).toInt(), now - start)

    internal fun remaining(millis: Int, elapsed: Long): Long =
        (millis.coerceIn(0, Maximum) - elapsed.coerceAtLeast(0L)).coerceAtLeast(0L)
}

/** Install before super.onCreate. A restored Activity keeps its page and never replays the hold. */
fun Activity.FuyaoSplashScreen(store: SharedPreferences, savedState: Bundle?): SplashScreen {
    val minimum = if (savedState == null) LaunchDuration.read(store) else 0
    val screen = FuyaoSplashScreen(minimum)
    if (minimum > 0 && store.getBoolean("motion", true) && ValueAnimator.areAnimatorsEnabled()) {
        // Animate the window supplied by AndroidX, including its actual app icon.
        // Never insert a second launch page or wait for the animation before drawing content.
        screen.setOnExitAnimationListener { provider ->
            if (isFinishing || isDestroyed || !ValueAnimator.areAnimatorsEnabled()) {
                provider.remove()
            } else {
                val remaining = LaunchDuration.iconRemaining(
                    provider.iconAnimationStartMillis, provider.iconAnimationDurationMillis,
                    System.currentTimeMillis(),
                )
                // SplashScreenView.setAlpha also fades its separate icon surface. A render
                // property animation can bypass that setter and leave the icon over the page.
                ObjectAnimator.ofPropertyValuesHolder(
                    provider.view,
                    PropertyValuesHolder.ofFloat(View.ALPHA, 0f),
                    PropertyValuesHolder.ofFloat(View.SCALE_X, 1.06f),
                    PropertyValuesHolder.ofFloat(View.SCALE_Y, 1.06f),
                ).apply {
                    startDelay = remaining
                    duration = 220L
                    interpolator = AnimationUtils.loadInterpolator(this@FuyaoSplashScreen,
                        android.R.interpolator.fast_out_slow_in)
                    addListener(object : AnimatorListenerAdapter() {
                        override fun onAnimationEnd(animation: Animator) = provider.remove()
                    })
                    start()
                }
            }
        }
    }
    return screen
}

/** Keep the system launch window until the minimum display interval has elapsed. */
fun Activity.FuyaoSplashScreen(minimumMillis: Int): SplashScreen {
    val started = SystemClock.uptimeMillis()
    return FuyaoSplashScreen().also { splash ->
        if (minimumMillis > 0) {
            splash.setKeepOnScreenCondition {
                LaunchDuration.remaining(minimumMillis, SystemClock.uptimeMillis() - started) > 0
            }
        }
    }
}
