package ing.fuyaoskyrocket.ui.component

import androidx.compose.runtime.Composable
import ing.fuyaoskyrocket.ui.AppControlFamily
import ing.fuyaoskyrocket.ui.LocalAppUiTheme

/** The only association between the public compatibility enum and component renderers. */
internal fun renderersFor(family: AppControlFamily): SkinRenderers = when (family) {
    AppControlFamily.Eclair -> EclairRenderers
    AppControlFamily.Holo -> HoloRenderers
    AppControlFamily.Lollipop -> LollipopRenderers
    AppControlFamily.Material2 -> Material2Renderers
    AppControlFamily.Material3 -> Material3Renderers
    AppControlFamily.Miuix -> MiuixRenderers
    AppControlFamily.Mochi -> MochiRenderers
}

internal val skin: SkinRenderers
    @Composable get() = LocalAppUiTheme.current.renderers

internal val DefaultControlFamily = AppControlFamily.Material3
