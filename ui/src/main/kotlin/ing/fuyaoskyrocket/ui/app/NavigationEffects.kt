package ing.fuyaoskyrocket.ui.app

import ing.fuyaoskyrocket.ui.component.delete.*
import android.content.SharedPreferences
import androidx.activity.compose.PredictiveBackHandler
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.animation.ContentTransform
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.navigation.*
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import ing.fuyaoskyrocket.ui.*

internal const val TabAnimationKey = "tab_animation"
internal const val BackExitKey = "back_exit_direction"
val LocalTabAnimation = compositionLocalOf { TabAnimation.Slide }
internal val LocalExitDirection = compositionLocalOf { ExitDirection.Follow }

internal fun readExitDirection(store: SharedPreferences): ExitDirection {
    val saved = store.getString(BackExitKey, null)
    return ExitDirection.entries.firstOrNull { it.name == saved } ?: ExitDirection.Follow
}

/** One preference listener per appearance host, including hosts with their own graph. */
internal class StoredEffects(private val store: SharedPreferences) {
    var deletion by mutableStateOf(DeleteMotion())
        private set
    var tabs by mutableStateOf(TabAnimation.Slide)
        private set
    var direction by mutableStateOf(ExitDirection.Follow)
        private set
    var glass by mutableStateOf<GlassStyle?>(null)
        private set

    var finish by mutableStateOf(GlassFinish.Theme)
        private set

    init { refresh(null) }

    fun refresh(key: String?): Boolean {
        if (key == null || key.startsWith("delete.")) {
            deletion = DeleteMotion.read(store)
            if (key != null) return true
        }
        if (key == null || key == TabAnimationKey) {
            val saved = store.getString(TabAnimationKey, null)
            tabs = TabAnimation.entries.firstOrNull { it.name == saved } ?: TabAnimation.Slide
        }
        if (key == null || key == BackExitKey) {
            direction = readExitDirection(store)
        }
        if (key == null || key == GlassFinishKey) {
            val saved = store.getString(GlassFinishKey, null)
            finish = GlassFinish.entries.firstOrNull { it.name == saved } ?: GlassFinish.Theme
        }
        val glassKey = key?.startsWith("glass.") == true
        if (key == null || glassKey) {
            glass = if (GlassParameter.entries.any { store.contains("glass." + it.key) }) GlassStyle.read(store) else null
        }
        return glassKey || key == TabAnimationKey || key == BackExitKey
    }
}

/** Existing NavHostController and routes, with the same gesture and transition policy as FuyaoApp.
 * Use [fuyaoPage] for destinations that support the rounded predictive scale layer. */
@Composable
fun FuyaoNavHost(
    controller: NavHostController, startDestination: String, modifier: Modifier = Modifier,
    builder: NavGraphBuilder.() -> Unit,
) {
    FuyaoNavHost(controller, startDestination, modifier, transition = { _, _ -> null }, builder)
}

/** Let the host supply a paired transform for a shared element, such as a full-screen
 * preview. Null selects the normal shared transition, including predictive scale. */
@Composable
fun FuyaoNavHost(
    controller: NavHostController, startDestination: String, modifier: Modifier = Modifier,
    transition: (from: NavBackStackEntry, to: NavBackStackEntry) -> ContentTransform?,
    builder: NavGraphBuilder.() -> Unit,
) {
    val value = LocalAppearance.current
    val motion = LocalAppMotionEnabled.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val drift = with(LocalDensity.current) { 96.dp.roundToPx() }
    val transitions = remember(value.style, value.backAnimation, motion, rtl, drift) {
        pageTransitions(value.style, value.backAnimation, motion, rtl, drift)
    }
    val direction = LocalExitDirection.current
    val owner = LocalNavigationEventDispatcherOwner.current
    val current by controller.currentBackStackEntryAsState()
    val previous = controller.previousBackStackEntry
    val customBack = current?.let { from -> previous?.let { transition(from, it) } } != null
    val scale = if (!customBack && owner != null && value.style.capabilities.motion && value.backAnimation == BackAnimation.Scale && motion)
        remember(controller, direction, owner) { ScaleHost(controller, direction, owner) } else null
    PredictiveBackHandler(enabled = scale != null && current != null && controller.previousBackStackEntry != null) {
        if (scale != null) scale.forward(it) else it.collect {}
    }
    DisposableEffect(scale) { onDispose { scale?.dispose() } }
    // Preserve view-tree discovery for sheets and other separate windows.
    val dispatcher = if (scale == null) emptyArray() else arrayOf(LocalNavigationEventDispatcherOwner provides scale)
    val millis = if (LocalConfiguration.current.screenWidthDp >= 600) 340 else 500
    val titles = motion && value.style.capabilities.motion && value.backAnimation != BackAnimation.Disabled
    fun paired(to: NavBackStackEntry) = titles && to.titleKey().let {
        it.startsWith("detail/") || it in listOf(AppearanceRoute, StylesRoute, ColorsRoute, AppIconRoute,
            MotionRoute, GlassRoute, AboutRoute, LicenseRoute)
    }
    SharedTransitionLayout {
        val host = remember(this, millis, titles) { if (titles) TitleHost(this, millis) else null }
        CompositionLocalProvider(LocalTitleHost provides host, LocalTitleController provides controller,
            LocalScaleHost provides scale, *dispatcher) {
            NavHost(controller, startDestination = startDestination, modifier = modifier.fillMaxSize(),
                enterTransition = { transition(initialState, targetState)?.targetContentEnter ?: if (paired(targetState))
                    fadeIn(tween(millis / 2, delayMillis = millis / 2)) else transitions.enter },
                exitTransition = { transition(initialState, targetState)?.initialContentExit ?: if (paired(targetState))
                    fadeOut(tween(millis), targetAlpha = 1f) else transitions.exit },
                popEnterTransition = { transition(initialState, targetState)?.targetContentEnter ?: transitions.restore },
                popExitTransition = { transition(initialState, targetState)?.initialContentExit ?: transitions.dismiss },
                builder = builder)
        }
    }
}

private val LocalTitleController = staticCompositionLocalOf<NavHostController?> { null }

private fun NavBackStackEntry.titleKey(): String {
    val route = destination.route.orEmpty().removePrefix("fuyaoui/")
    return if (route == "detail/{id}") "detail/" + arguments?.getString("id") else route
}

fun NavGraphBuilder.fuyaoPage(
    route: String,
    arguments: List<NamedNavArgument> = emptyList(),
    deepLinks: List<NavDeepLink> = emptyList(),
    content: @Composable AnimatedContentScope.(NavBackStackEntry) -> Unit,
) {
    composable(route, arguments, deepLinks) { entry ->
        val host = LocalScaleHost.current
        val effect = if (host == null) Modifier else Modifier.scaleMotion(this, entry, host)
        val parent = if (host == null) emptyArray() else arrayOf(LocalNavigationEventDispatcherOwner provides host.parent)
        val controller = LocalTitleController.current
        val source = rememberSaveable(entry.id) {
            controller?.takeIf { it.currentBackStackEntry === entry }?.previousBackStackEntry?.titleKey().orEmpty()
        }
        val page = remember(entry, this) { TitlePage(this, entry.titleKey(), source.ifEmpty { null }) }
        CompositionLocalProvider(LocalTitlePage provides page, *parent) {
            Box(Modifier.fillMaxSize().then(effect)) { content(entry) }
        }
    }
}
