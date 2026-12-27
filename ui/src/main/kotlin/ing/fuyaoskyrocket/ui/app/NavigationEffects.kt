package ing.fuyaoskyrocket.ui.app

import ing.fuyaoskyrocket.ui.component.delete.*
import android.content.SharedPreferences
import android.content.pm.ApplicationInfo
import androidx.compose.ui.platform.LocalContext
import androidx.activity.compose.PredictiveBackHandler
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import ing.fuyaoskyrocket.ui.motion.sharedMotionMillis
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

private val LocalActiveEntry = compositionLocalOf<State<NavBackStackEntry?>?> { null }
internal val LocalPageInteractive = compositionLocalOf { true }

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

/** Optional shared-element entrance. All pops, including predictive gestures, use the
 * selected back effect. Disabling app or system motion also suppresses custom entrances. */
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
    val current = controller.currentBackStackEntryAsState()
    val scale = if (owner != null && value.style.capabilities.motion && value.backAnimation == BackAnimation.Scale && motion)
        remember(controller, direction, owner) { ScaleHost(controller, direction, owner) } else null
    PredictiveBackHandler(enabled = scale != null && current.value != null && controller.previousBackStackEntry != null) {
        if (scale != null) scale.forward(it) else it.collect {}
    }
    DisposableEffect(scale) { onDispose { scale?.dispose() } }
    // Preserve view-tree discovery for sheets and other separate windows.
    val dispatcher = if (scale == null) emptyArray() else arrayOf(LocalNavigationEventDispatcherOwner provides scale)
    val millis = sharedMotionMillis()
    val titles = motion && value.style.capabilities.motion
    val debug = LocalContext.current.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
    fun candidate(from: NavBackStackEntry, to: NavBackStackEntry) = titles && to.hasTitleFrom(from)
    SharedTransitionLayout {
        val host = remember(this, controller, millis, titles, transitions.titlePopMillis, debug) {
            if (titles) TitleHost(this, controller, millis, transitions.titlePopMillis, debug) else null
        }
        CompositionLocalProvider(LocalTitleHost provides host, LocalScaleHost provides scale,
            LocalActiveEntry provides current, *dispatcher) {
            NavHost(controller, startDestination = startDestination, modifier = modifier.fillMaxSize(),
                enterTransition = {
                    if (!motion) EnterTransition.None
                    else transition(initialState, targetState)?.targetContentEnter
                        ?: if (candidate(initialState, targetState)) EnterTransition.None
                        else transitions.enter
                },
                exitTransition = {
                    if (!motion) ExitTransition.None
                    else transition(initialState, targetState)?.initialContentExit
                        ?: if (candidate(initialState, targetState)) fadeOut(tween(millis), targetAlpha = 1f)
                        else transitions.exit
                },
                popEnterTransition = { transitions.restore },
                popExitTransition = { transitions.dismiss },
                builder = builder)
        }
    }
}

fun NavGraphBuilder.fuyaoPage(
    route: String,
    arguments: List<NamedNavArgument> = emptyList(),
    deepLinks: List<NavDeepLink> = emptyList(),
    content: @Composable AnimatedContentScope.(NavBackStackEntry) -> Unit,
) {
    composable(route, arguments, deepLinks) { entry -> PageContent(entry, content) }
}

@Composable
internal fun AnimatedContentScope.PageContent(
    entry: NavBackStackEntry,
    content: @Composable AnimatedContentScope.(NavBackStackEntry) -> Unit,
) {
    val scale = LocalScaleHost.current
    val effect = if (scale == null) Modifier else Modifier.scaleMotion(this, entry, scale)
    val parent = if (scale == null) emptyArray() else arrayOf(LocalNavigationEventDispatcherOwner provides scale.parent)
    val host = LocalTitleHost.current
    val top = LocalActiveEntry.current?.value
    val active = LocalPageInteractive.current && (top == null || top === entry)
    val page = if (host == null) null else {
        // A restored entry is also the current destination after a toolbar pop.
        // Keep its incoming title on the pop clock until it has fully settled.
        var seen by rememberSaveable(entry.id) { mutableStateOf(false) }
        val forward = when (transition.targetState) {
            EnterExitState.PostExit -> host.controller.previousBackStackEntry === entry
            EnterExitState.PreEnter -> false
            // Navigation updates its top before AnimatedContent switches the old
            // page to PostExit. Keep the still-visible source mounted across that
            // frame, including styles with no separate pop overlay (Scale/Off).
            EnterExitState.Visible -> transition.currentState == EnterExitState.Visible ||
                (!seen && host.controller.currentBackStackEntry === entry)
        }
        if (!seen && transition.currentState == EnterExitState.Visible) SideEffect { seen = true }
        remember(entry, this, forward) { TitlePage(this, entry, forward) }
    }
    val surface = if (page != null && host != null) effect.titleEntrance(page, host) else effect
    CompositionLocalProvider(LocalTitlePage provides page, LocalPageInteractive provides active, *parent) {
        Box(Modifier.fillMaxSize().then(surface).activeWhile(active)) { content(entry) }
    }
}
