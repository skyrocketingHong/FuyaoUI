package ing.fuyaoskyrocket.ui.app

import android.content.SharedPreferences
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.twotone.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.*
import ing.fuyaoskyrocket.ui.*
import ing.fuyaoskyrocket.ui.R
import ing.fuyaoskyrocket.ui.component.*

/** Individual entries for an existing settings layout. Unsupported items reserve no space. */
enum class SettingsItem { Appearance, Style, Color, Motion, Glass, Splash, About, Licenses }

/** Use inside [FuyaoSettings]. The host owns its root layout, the library owns these
 * rows and their destination pages. An item is always bound to the visible root. */
class SettingsScope internal constructor(
    private val binding: SettingsBinding,
    private val multiple: Boolean,
    private val navigate: (String) -> Unit,
) {
    fun available(item: SettingsItem): Boolean = when (item) {
        SettingsItem.Style -> binding.catalog.styles.size > 1
        SettingsItem.Color -> binding.value.style.hasAccent
        SettingsItem.Glass -> multiple && binding.glassBar != null && binding.value.style.effects
        else -> true
    }

    @Composable
    fun Item(item: SettingsItem) {
        if (!available(item)) return
        val value = binding.value
        when (item) {
            SettingsItem.Appearance -> FuyaoNavigationPreference(stringResource(R.string.fuyao_appearance),
                { navigate(AppearanceRoute) }, value.mode.label(), Icons.TwoTone.Brightness6)
            SettingsItem.Style -> FuyaoNavigationPreference(stringResource(R.string.fuyao_style),
                { navigate(StylesRoute) }, value.style.label, Icons.TwoTone.Style)
            SettingsItem.Color -> FuyaoNavigationPreference(stringResource(R.string.fuyao_accent),
                { navigate(ColorsRoute) }, accentSummary(value), Icons.TwoTone.ColorLens)
            SettingsItem.Motion -> if (value.style.effects) {
                val title = if (multiple) R.string.fuyao_navigation_motion else R.string.fuyao_motion_only
                val motion = if (!value.motion) stringResource(R.string.fuyao_motion_disabled)
                    else stringArrayResource(R.array.fuyao_back_animations)[value.backAnimation.ordinal]
                FuyaoNavigationPreference(stringResource(title), { navigate(MotionRoute) }, motion, Icons.TwoTone.Animation)
            } else MotionChoice(value, binding.change)
            SettingsItem.Glass -> FuyaoNavigationPreference(stringResource(R.string.fuyao_glass_editor),
                { navigate(GlassRoute) }, stringResource(R.string.fuyao_glass_hint), Icons.TwoTone.WaterDrop)
            SettingsItem.Splash -> FuyaoLaunchChoice(binding.store)
            SettingsItem.About -> FuyaoNavigationPreference(stringResource(R.string.fuyao_about),
                { navigate(AboutRoute) }, appVersion(), Icons.TwoTone.Info)
            SettingsItem.Licenses -> FuyaoNavigationPreference(stringResource(R.string.fuyao_licenses),
                { navigate(LicenseRoute) }, materialIcon = Icons.TwoTone.Copyright)
        }
    }

    @Composable
    fun Group(title: String, vararg items: SettingsItem) {
        if (items.none(::available)) return
        FuyaoSettingsGroup(title) {
            items.distinct().forEach { item -> key(item) { Item(item) } }
        }
    }

    @Composable
    fun Personalization() = Group(stringResource(R.string.fuyao_personalize),
        SettingsItem.Appearance, SettingsItem.Style, SettingsItem.Color)

    @Composable
    fun Interaction() = Group(stringResource(R.string.fuyao_behavior),
        SettingsItem.Motion, SettingsItem.Glass, SettingsItem.Splash)

    @Composable
    fun Content() {
        Personalization()
        Interaction()
        Group("", SettingsItem.About)
    }
}

/**
 * A standalone settings screen or a wrapper around the host's own settings screen.
 * Put the wrapper outside the host's scrollable. With [root], call [SettingsScope.Content],
 * [SettingsScope.Group] or [SettingsScope.Item] at the desired point inside it.
 * Supply the host's real [destinations] to enable its navigation preferences.
 */
@Composable
fun FuyaoSettings(
    store: SharedPreferences,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    catalog: ThemeCatalog = remember { ThemeCatalog() },
    defaults: Appearance = Appearance(blur = true, systemFont = false),
    about: About = About(),
    destinations: List<Destination> = emptyList(),
    glassBar: GlassBar? = null,
    glassButtons: GlassButtonFactory? = LocalGlassButtonFactory.current,
    root: (@Composable SettingsScope.() -> Unit)? = null,
) {
    require(destinations.all { it.id.isNotBlank() } && destinations.distinctBy { it.id }.size == destinations.size)
    CompositionLocalProvider(LocalGlassButtonFactory provides glassButtons) {
        SettingsEnvironment(store, catalog, defaults, glassBar, modifier) { binding ->
            val controller = rememberNavController()
            val latest by rememberUpdatedState(binding)
            val currentRoot by rememberUpdatedState(root)
            val latestBack by rememberUpdatedState(onBack)
            val hasNavigation = destinations.size > 1
            SettingsNavHost(controller, SettingsRoute, binding) {
                fun NavBackStackEntry.request(target: String) {
                    if (controller.currentBackStackEntry !== this) return
                    if (target == Back) {
                        if (controller.previousBackStackEntry != null) controller.popBackStack() else latestBack?.invoke()
                    } else controller.navigate(target) { launchSingleTop = true }
                }
                page(SettingsRoute) { entry ->
                    val scope = SettingsScope(latest, hasNavigation, entry::request)
                    val custom = currentRoot
                    if (custom == null) {
                        SettingsPage(stringResource(R.string.fuyao_settings),
                            if (latestBack != null) ({ entry.request(Back) }) else null) { scope.Content() }
                    } else scope.custom()
                }
                settingsDestinations(binding, destinations, about) { entry, target -> entry.request(target) }
            }
        }
    }
}

internal class SettingsBinding(
    val store: SharedPreferences, val catalog: ThemeCatalog, val value: Appearance,
    val change: (Appearance) -> Unit, val glassBar: GlassBar?, val saveGlass: (GlassStyle) -> Unit,
    val tabAnimation: TabAnimation, val setTabAnimation: (TabAnimation) -> Unit,
    val exitDirection: ExitDirection, val setDirection: (ExitDirection) -> Unit,
)

@Composable
internal fun SettingsEnvironment(
    store: SharedPreferences, catalog: ThemeCatalog, defaults: Appearance,
    glassBar: GlassBar?, modifier: Modifier = Modifier, content: @Composable (SettingsBinding) -> Unit,
) {
    FuyaoAppearanceHost(store, catalog, defaults) { value, change ->
        var glassStyle by remember(store) { mutableStateOf(GlassStyle.read(store)) }
        var tabAnimation by remember(store) {
            val saved = store.getString("tab_animation", null)
            mutableStateOf(TabAnimation.entries.firstOrNull { it.name == saved } ?: TabAnimation.Slide)
        }
        var direction by remember(store) {
            val saved = store.getString("back_exit_direction", null)
            mutableStateOf(ExitDirection.entries.firstOrNull { it.name == saved } ?: ExitDirection.Follow)
        }
        CompositionLocalProvider(LocalGlassStyle provides glassStyle) {
            FuyaoThemeReveal {
                Box(modifier.fillMaxSize().background(AppUiTheme.palette.background)) {
                    content(SettingsBinding(store, catalog, value, change, glassBar, { style ->
                        style.save(store)
                        glassStyle = style
                        change(value.copy(glass = true, transparentBar = false))
                    }, tabAnimation, { animation ->
                        store.edit().putString("tab_animation", animation.name).apply()
                        tabAnimation = animation
                    }, direction, { next ->
                        store.edit().putString("back_exit_direction", next.name).apply()
                        direction = next
                    }))
                }
            }
        }
    }
}

@Composable
internal fun rememberPageTransitions(value: Appearance): PageTransitions {
    val motion = LocalAppMotionEnabled.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val drift = with(LocalDensity.current) { 96.dp.roundToPx() }
    return remember(value.style, value.backAnimation, motion, rtl, drift) {
        pageTransitions(value.style, value.backAnimation, motion, rtl, drift)
    }
}

@Composable
internal fun SettingsNavHost(
    controller: NavHostController, start: String, binding: SettingsBinding,
    graph: NavGraphBuilder.() -> Unit,
) {
    val value = binding.value
    val transitions = rememberPageTransitions(value)
    val scale = if (value.style.effects && value.backAnimation == BackAnimation.Scale && LocalAppMotionEnabled.current)
        remember(controller, binding.exitDirection) { ScaleHost(controller, binding.exitDirection) } else null
    CompositionLocalProvider(LocalScaleHost provides scale) {
        NavHost(controller, startDestination = start, modifier = Modifier.fillMaxSize(),
            enterTransition = { transitions.enter }, exitTransition = { transitions.exit },
            popEnterTransition = { transitions.restore }, popExitTransition = { transitions.dismiss },
            builder = graph)
    }
}

/** Both entry points use the same graph, including predictive back and the editor's draft. */
internal fun NavGraphBuilder.settingsDestinations(
    binding: SettingsBinding, destinations: List<Destination>, about: About,
    request: (NavBackStackEntry, String) -> Unit,
) {
    val value = binding.value
    page(AppearanceRoute) { entry -> AppearanceSettings(value, binding.change) { request(entry, Back) } }
    page(StylesRoute) { entry -> StyleSettings(value, binding.catalog, binding.change) { request(entry, Back) } }
    page(ColorsRoute) { entry ->
        ColorSettings(value, binding.catalog, binding.store, binding.change) { request(entry, Back) }
    }
    page(MotionRoute) { entry ->
        MotionSettings(binding, destinations) { request(entry, Back) }
    }
    page(GlassRoute) { entry ->
        if (destinations.size > 1 && binding.glassBar != null && value.style.effects) {
            GlassEditor(value, binding.glassBar, destinations, binding.saveGlass) { request(entry, Back) }
        } else MissingPage { request(entry, Back) }
    }
    page(AboutRoute) { entry ->
        AboutScreen(about, { request(entry, Back) }) { request(entry, LicenseRoute) }
    }
    page(LicenseRoute) { entry -> Licenses(about.licenses) { request(entry, Back) } }
}
