package ing.fuyaoskyrocket.ui.app

import android.content.SharedPreferences
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.twotone.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.*
import ing.fuyaoskyrocket.ui.*
import ing.fuyaoskyrocket.ui.R
import ing.fuyaoskyrocket.ui.component.*

/** Individual entries for an existing settings layout. Unsupported items reserve no space. */
enum class SettingsItem { Appearance, Style, Color, AppIcon, Motion, Glass, Splash, About, Licenses, Language }

/** Use inside [FuyaoSettings]. The host owns its root layout, the library owns these
 * rows and their destination pages. An item is always bound to the visible root. */
class SettingsScope internal constructor(
    private val binding: SettingsBinding,
    private val multiple: Boolean,
    private val version: String?,
    private val navigate: (String) -> Unit,
) {
    fun available(item: SettingsItem): Boolean = when (item) {
        SettingsItem.Style -> binding.catalog.styles.size > 1
        SettingsItem.Color -> binding.value.style.hasAccent
        SettingsItem.AppIcon -> binding.appIcons.size > 1
        SettingsItem.Glass -> multiple && binding.glassBar != null && binding.value.style.capabilities.backdrop
        else -> true
    }

    @Composable
    fun Item(item: SettingsItem) {
        if (!available(item)) return
        val value = binding.value
        val target = when (item) {
            SettingsItem.Appearance -> AppearanceRoute
            SettingsItem.Style -> StylesRoute
            SettingsItem.Color -> ColorsRoute
            SettingsItem.AppIcon -> AppIconRoute
            SettingsItem.Motion -> MotionRoute
            SettingsItem.Glass -> GlassRoute
            SettingsItem.About -> AboutRoute
            SettingsItem.Licenses -> LicenseRoute
            else -> null
        }
        CompositionLocalProvider(LocalRowTarget provides target) { Row(item, value) }
    }

    @Composable
    private fun Row(item: SettingsItem, value: Appearance) {
        when (item) {
            SettingsItem.Language -> FuyaoAppLanguagePreference()
            SettingsItem.Appearance -> FuyaoNavigationPreference(stringResource(R.string.fuyao_appearance),
                { navigate(AppearanceRoute) }, value.mode.label(), Icons.TwoTone.Brightness6)
            SettingsItem.Style -> FuyaoNavigationPreference(stringResource(R.string.fuyao_style),
                { navigate(StylesRoute) }, value.style.label, Icons.TwoTone.Style)
            SettingsItem.Color -> FuyaoNavigationPreference(stringResource(R.string.fuyao_accent),
                { navigate(ColorsRoute) }, accentSummary(value), Icons.TwoTone.ColorLens)
            SettingsItem.AppIcon -> {
                val context = androidx.compose.ui.platform.LocalContext.current
                val rev = binding.iconRevision()
                val activeLabel = remember(context, binding.appIcons, rev) {
                    AppIconSwitcher.active(context, binding.appIcons)?.label
                }
                FuyaoNavigationPreference(stringResource(R.string.fuyao_app_icon),
                    { navigate(AppIconRoute) }, activeLabel, Icons.TwoTone.Widgets)
            }
            SettingsItem.Motion -> if (value.style.capabilities.motion || binding.motionOptions.isNotEmpty()) {
                val title = if (multiple) R.string.fuyao_navigation_motion else R.string.fuyao_motion_only
                val motion = when {
                    !value.motion -> stringResource(R.string.fuyao_motion_disabled)
                    !value.style.capabilities.motion -> stringResource(R.string.fuyao_motion_enabled)
                    else -> stringArrayResource(R.array.fuyao_back_animations)[value.backAnimation.ordinal]
                }
                FuyaoNavigationPreference(stringResource(title), { navigate(MotionRoute) }, motion, Icons.TwoTone.Animation)
            } else MotionChoice(value, binding.change)
            SettingsItem.Glass -> FuyaoNavigationPreference(stringResource(R.string.fuyao_glass_editor),
                { navigate(GlassRoute) }, stringResource(R.string.fuyao_glass_hint), Icons.TwoTone.WaterDrop)
            SettingsItem.Splash -> FuyaoLaunchChoice(binding.store)
            SettingsItem.About -> FuyaoNavigationPreference(stringResource(R.string.fuyao_about),
                { navigate(AboutRoute) }, appVersion(version), Icons.TwoTone.Info)
            SettingsItem.Licenses -> FuyaoNavigationPreference(stringResource(R.string.fuyao_licenses),
                { navigate(LicenseRoute) }, materialIcon = Icons.TwoTone.Copyright)
        }
    }

    @Composable
    fun Group(title: String, vararg items: SettingsItem) {
        val rows = items.distinct().filter(::available)
        if (rows.isEmpty()) return
        if (rows.singleOrNull() == SettingsItem.Language && rememberAppLanguages().size < 2) return
        FuyaoSettingsGroup(title) {
            rows.forEach { item -> key(item) { Item(item) } }
        }
    }

    @Composable
    fun Personalization() = Personalization { Item(SettingsItem.Language) }

    @Composable
    private fun Personalization(language: @Composable () -> Unit) {
        FuyaoSettingsGroup(stringResource(R.string.fuyao_personalize)) {
            language()
            Item(SettingsItem.Appearance)
            Item(SettingsItem.Style)
            Item(SettingsItem.Color)
            Item(SettingsItem.AppIcon)
        }
    }

    @Composable
    fun Interaction() = Group(stringResource(R.string.fuyao_behavior),
        SettingsItem.Motion, SettingsItem.Glass, SettingsItem.Splash)

    @Composable
    fun Content() = Content { Item(SettingsItem.Language) }

    /** A host may keep its existing locale-change transaction without duplicating the row. */
    @Composable
    fun Content(language: @Composable () -> Unit) {
        Personalization(language)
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
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    catalog: ThemeCatalog = remember { ThemeCatalog() },
    defaults: Appearance = DefaultAppAppearance,
    about: About = About(),
    destinations: List<Destination> = emptyList(),
    glassBar: GlassBar? = null,
    glassButtons: GlassButtonFactory? = LocalGlassButtonFactory.current,
    appIcons: List<AppIconOption> = emptyList(),
    root: (@Composable SettingsScope.() -> Unit)? = null,
) {
    FuyaoSettings(rememberNavController(), store, modifier, onBack, catalog, defaults, about, destinations,
        glassBar, glassButtons, appIcons, root)
}

/** Supply a dedicated controller to coordinate the host dock with embedded settings details. */
@Composable
fun FuyaoSettings(
    controller: NavHostController,
    store: SharedPreferences,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    catalog: ThemeCatalog = remember { ThemeCatalog() },
    defaults: Appearance = DefaultAppAppearance,
    about: About = About(),
    destinations: List<Destination> = emptyList(),
    glassBar: GlassBar? = null,
    glassButtons: GlassButtonFactory? = LocalGlassButtonFactory.current,
    appIcons: List<AppIconOption> = emptyList(),
    root: (@Composable SettingsScope.() -> Unit)? = null,
) {
    require(destinations.all { it.id.isNotBlank() } && destinations.distinctBy { it.id }.size == destinations.size)
    CompositionLocalProvider(LocalGlassButtonFactory provides glassButtons) {
        SettingsEnvironment(store, catalog, defaults, glassBar, modifier, appIcons = appIcons) { binding ->
            val latest by rememberUpdatedState(binding)
            val currentRoot by rememberUpdatedState(root)
            val latestBack by rememberUpdatedState(onBack)
            val hasNavigation = destinations.size > 1
            PreserveSinglePageToolbarChoice(store, hasNavigation)
            FuyaoNavHost(controller, SettingsRoute) {
                fun NavBackStackEntry.request(target: String) {
                    if (controller.currentBackStackEntry !== this) return
                    if (target == Back) {
                        if (controller.previousBackStackEntry != null) controller.popBackStack() else latestBack?.invoke()
                    } else controller.navigate(target) { launchSingleTop = true }
                }
                fuyaoPage(SettingsRoute) { entry ->
                    val scope = SettingsScope(latest, hasNavigation, about.version, entry::request)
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

/** Only single-page hosts previously used the dock key for their toolbar switch.
 * Never infer a multi-page toolbar choice from a saved dock style. */
@Composable
internal fun PreserveSinglePageToolbarChoice(store: SharedPreferences, multiple: Boolean) {
    LaunchedEffect(store, multiple) {
        if (!multiple && !store.contains("liquid_glass_toolbar") && store.contains("liquid_glass_navigation_bar")) {
            store.edit().putBoolean("liquid_glass_toolbar", store.getBoolean("liquid_glass_navigation_bar", true)).apply()
        }
    }
}

internal data class SettingsBinding(
    val store: SharedPreferences, val catalog: ThemeCatalog, val value: Appearance,
    val change: (Appearance) -> Unit, val glassBar: GlassBar?, val saveGlass: (GlassStyle) -> Unit,
    val motionOptions: List<AppSection> = emptyList(),
    val appIcons: List<AppIconOption> = emptyList(),
    val iconRevision: () -> Int = { 0 },
    val onIconChanged: () -> Unit = {},
)

@Composable
internal fun SettingsEnvironment(
    store: SharedPreferences, catalog: ThemeCatalog, defaults: Appearance,
    glassBar: GlassBar?, modifier: Modifier = Modifier,
    appIcons: List<AppIconOption> = emptyList(),
    content: @Composable (SettingsBinding) -> Unit,
) {
    val iconRevision = remember { mutableIntStateOf(0) }
    FuyaoAppearanceHost(store, catalog, defaults) { value, change ->
        CompositionLocalProvider(LocalGlassStyle provides (LocalGlassStyle.current ?: GlassStyle.Default)) {
            FuyaoThemeReveal {
                Box(modifier.fillMaxSize().background(AppUiTheme.palette.background)) {
                    content(SettingsBinding(store, catalog, value, change, glassBar, { style ->
                        style.save(store)
                        change(value.copy(glass = true, transparentBar = false))
                    }, appIcons = appIcons, iconRevision = { iconRevision.intValue }, onIconChanged = { iconRevision.intValue++ }))
                }
            }
        }
    }
}

/**
 * Bind settings to a host-owned controller and appearance transaction. Install once in
 * the existing graph, then place rows from [rows] in any of its destinations. The
 * host keeps its own Back stack, authorization, persistence and focus restoration.
 * [motionOptions] adds host gestures and effects to the existing motion page. A link
 * in these sections targets a shared settings destination.
 */
@OptIn(ExperimentalVersionOverloading::class)
class SettingsPages(
    private val controller: NavHostController,
    store: SharedPreferences,
    catalog: ThemeCatalog,
    appearance: Appearance,
    onChange: (Appearance) -> Unit,
    private val destinations: List<Destination> = emptyList(),
    glassBar: GlassBar? = null,
    private val about: About = About(),
    @param:IntroducedAt("27.0.0") motionOptions: List<AppSection> = emptyList(),
    @param:IntroducedAt("27.0.1") appIcons: List<AppIconOption> = emptyList(),
) {
    private val iconRevision = mutableIntStateOf(0)
    private val binding = SettingsBinding(store, catalog, appearance, onChange, glassBar, { style ->
        style.save(store)
        onChange(appearance.copy(glass = true, transparentBar = false))
    }, motionOptions, appIcons, { iconRevision.intValue }, { iconRevision.intValue++ })

    private fun request(entry: NavBackStackEntry, route: String) {
        if (entry !== controller.currentBackStackEntry) return
        if (route == Back) controller.popBackStack()
        else controller.navigate("fuyaoui/$route") { launchSingleTop = true }
    }

    fun rows(entry: NavBackStackEntry) = SettingsScope(binding, destinations.size > 1, about.version) { request(entry, it) }

    fun install(graph: NavGraphBuilder) {
        graph.settingsDestinations(binding, destinations, about, "fuyaoui/", ::request)
    }
}

/** All entry points use the same graph, including predictive back and the editor's draft. */
internal fun NavGraphBuilder.settingsDestinations(
    binding: SettingsBinding, destinations: List<Destination>, about: About,
    prefix: String = "",
    request: (NavBackStackEntry, String) -> Unit,
) {
    val value = binding.value
    fuyaoPage(prefix + AppearanceRoute) { entry -> AppearanceSettings(value, binding.change) { request(entry, Back) } }
    fuyaoPage(prefix + StylesRoute) { entry -> StyleSettings(value, binding.catalog, binding.change) { request(entry, Back) } }
    fuyaoPage(prefix + ColorsRoute) { entry ->
        ColorSettings(value, binding.catalog, binding.store, binding.change) { request(entry, Back) }
    }
    fuyaoPage(prefix + AppIconRoute) { entry ->
        if (binding.appIcons.size > 1) {
            AppIconSettings(binding.appIcons, binding.onIconChanged) { request(entry, Back) }
        } else MissingPage { request(entry, Back) }
    }
    fuyaoPage(prefix + MotionRoute) { entry ->
        MotionSettings(binding, destinations, { request(entry, it) }) { request(entry, Back) }
    }
    fuyaoPage(prefix + GlassRoute) { entry ->
        if (destinations.size > 1 && binding.glassBar != null && value.style.capabilities.backdrop) {
            GlassEditor(value, binding.glassBar, destinations, binding.saveGlass) { request(entry, Back) }
        } else MissingPage { request(entry, Back) }
    }
    fuyaoPage(prefix + AboutRoute) { entry ->
        AboutScreen(about, binding.iconRevision(), { request(entry, Back) }) { request(entry, LicenseRoute) }
    }
    fuyaoPage(prefix + LicenseRoute) { entry ->
        Licenses(about, { request(entry, Back) }) { file ->
            request(entry, "$LicenseRoute/" + android.net.Uri.encode(file.asset))
        }
    }
    fuyaoPage(prefix + "$LicenseRoute/{asset}") { entry ->
        // A route may select an advertised notice, never an arbitrary asset path.
        val item = notices(about).firstOrNull { it.asset == entry.arguments?.getString("asset") }
        if (item == null) MissingPage { request(entry, Back) }
        else LicenseText(item) { request(entry, Back) }
    }
}
