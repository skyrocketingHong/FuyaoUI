package ing.fuyaoskyrocket.ui

import android.app.Activity
import android.content.SharedPreferences
import android.os.SystemClock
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

    internal fun remaining(millis: Int, elapsed: Long): Long =
        (millis.coerceIn(0, Maximum) - elapsed.coerceAtLeast(0L)).coerceAtLeast(0L)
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
