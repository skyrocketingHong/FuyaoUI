package ing.fuyaoskyrocket.ui.app

import android.content.SharedPreferences
import android.content.Context
import ing.fuyaoskyrocket.ui.component.fuyaoLanguageContext
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import ing.fuyaoskyrocket.ui.*

/** A standard app supplies a reactive description and business callbacks only. */
abstract class FuyaoActivity : ComponentActivity() {
    protected open val appearanceStore: SharedPreferences by lazy { getSharedPreferences("app_theme", MODE_PRIVATE) }
    protected open val themes = ThemeCatalog()
    protected open val initialAppearance = DefaultAppAppearance
    @Composable protected open fun glassBar(): GlassBar? = null
    protected open val glassButtons: GlassButtonFactory? = null
    @Composable protected abstract fun app(): AppSpec

    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(newBase.fuyaoLanguageContext())

    override fun onCreate(savedInstanceState: Bundle?) {
        FuyaoSplashScreen(if (savedInstanceState == null) LaunchDuration.read(appearanceStore) else 0)
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= 29) window.isNavigationBarContrastEnforced = false
        setContent {
            CompositionLocalProvider(LocalGlassButtonFactory provides glassButtons) {
                FuyaoApp(appearanceStore, themes, initialAppearance, glassBar()) { app() }
            }
        }
    }
}
