package ing.fuyaoskyrocket.ui.glass

import androidx.compose.runtime.Composable
import ing.fuyaoskyrocket.ui.GlassBar
import ing.fuyaoskyrocket.ui.GlassButtonFactory
import ing.fuyaoskyrocket.ui.app.FuyaoActivity

/** Same application contract, with the optional Photos glass implementation linked. */
abstract class FuyaoGlassActivity : FuyaoActivity() {
    final override val glassButtons: GlassButtonFactory = { rememberGlassButtonEffect() }

    @Composable
    final override fun glassBar(): GlassBar? = rememberGlassBar()
}
