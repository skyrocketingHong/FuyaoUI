package ing.fuyaoskyrocket.ui.component

import android.view.View
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import ing.fuyaoskyrocket.ui.DockBackground
import ing.fuyaoskyrocket.ui.GlassButtonEffect
import ing.fuyaoskyrocket.ui.LocalAppearance
import ing.fuyaoskyrocket.ui.LocalViewportOverlay
import ing.fuyaoskyrocket.ui.NavigationItems
import ing.fuyaoskyrocket.ui.isDark
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.glass.glass
import top.yukonga.miuix.kmp.material.GlassDefaults
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.theme.MiuixTheme

private class PageSource(val view: View, val backdrop: Backdrop)
private val LocalPageSource = compositionLocalOf<PageSource?> { null }

@Composable
internal fun Os4Overlay(content: @Composable (Backdrop?) -> Unit) {
    val source = LocalViewportOverlay.current ?: (LocalPageSource provides null)
    CompositionLocalProvider(source, LocalViewportOverlay provides null) {
        val view = LocalView.current
        val page = LocalPageSource.current?.takeIf { it.view === view }
        CompositionLocalProvider(LocalPageSource provides null) { content(page?.backdrop) }
    }
}

/** Keep Miuix's native preferences, typography, symbols, rebound and measured title. */
@RequiresApi(33)
internal object MiuixOs4Renderers : SkinRenderers,
    ActionRenderer by MiuixRenderers,
    FoundationRenderer by MiuixRenderers,
    InputRenderer by MiuixRenderers,
    FeedbackRenderer by MiuixRenderers,
    ListRenderer by MiuixRenderers,
    ChromeRenderer by MiuixRenderers,
    PreferenceRenderer by MiuixOs4Overlays,
    OverlayRenderer by MiuixOs4Overlays,
    PageRenderer by MiuixRenderers {

    @Composable
    override fun RenderNavigationBar(state: NavigationItems, background: DockBackground?) =
        Os4NavigationBar(state, background)

    @Composable
    override fun RenderNavigationRail(state: NavigationItems) = Os4NavigationRail(state)

    @Composable
    override fun toolbarGlass(): GlassButtonEffect? {
        val view = LocalView.current
        if (!view.isHardwareAccelerated) return null
        // The shared toolbar records the approved, already blurred scroll edge.
        // A native GlassTopAppBar here would draw a second title and edge fade.
        val source = rememberLayerBackdrop(backgroundColor = MiuixTheme.colorScheme.surface)
        val page = remember(view, source) { PageSource(view, source) }
        val lens = Modifier.glass(
            backdrop = source,
            shape = GlassShape(GlassTopAppBarDefaults.ButtonSize / 2),
            style = GlassDefaults.style(LocalAppearance.current.mode.isDark()),
            material = GlassTopAppBarDefaults.buttonMaterial(),
            stroke = GlassTopAppBarDefaults.buttonStroke(),
            shading = false,
        )
        return GlassButtonEffect(Modifier.layerBackdrop(source), lens, LocalPageSource provides page)
    }
}
