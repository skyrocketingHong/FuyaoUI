package ing.fuyaoskyrocket.ui

import android.app.Activity
import android.content.SharedPreferences
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen

/** Invoke before super.onCreate. The Activity's starting theme owns icon, background and post theme. */
fun Activity.FuyaoSplashScreen(): androidx.core.splashscreen.SplashScreen {
    AppIconSwitcher.prepareLaunch(this)
    return installSplashScreen()
}

enum class Accent {
    Default, Wallpaper, Indigo, Sky, Jade, Rose, Amber, Violet,
    Pink, Red, Orange, Yellow, Lime, Green, Cyan, Teal, DeepPurple, BlueGrey, Brown, Grey,
}
enum class ColorContrast(val level: Double) { Standard(0.0), Medium(0.5), High(1.0) }
enum class ColorSpecVersion(val year: Int) { V2021(2021), V2025(2025), V2026(2026) }

// InstallerX-Revived dev: a temporary restriction never changes the preferred spec.
enum class Palette {
    Tonal, Vibrant, Expressive, Neutral, Monochrome, Rainbow, FruitSalad, Fidelity, Content, Cmf;

    val supportedSpecs: List<ColorSpecVersion>
        get() = when (this) {
            Tonal, Vibrant, Expressive, Neutral -> listOf(ColorSpecVersion.V2021, ColorSpecVersion.V2025)
            Cmf -> listOf(ColorSpecVersion.V2026)
            else -> listOf(ColorSpecVersion.V2021)
        }

    fun effectiveSpec(preferred: ColorSpecVersion): ColorSpecVersion {
        val supported = supportedSpecs
        return preferred.takeIf { it in supported } ?: supported.last()
    }
}

enum class BackAnimation { Miuix, Android, Scale, Classic, Parallax, Crossfade, Lift, Disabled }
enum class DisplayMode { SYSTEM, LIGHT, DARK }

enum class FuyaoStyle(val label: String, internal val legacyKey: String, val effects: Boolean = false) {
    ECLAIR("Android 2.0 Eclair", "CLASSIC_ANDROID"),
    FROYO("Android 2.2 Froyo", "CLASSIC_ANDROID"),
    GINGERBREAD("Android 2.3 Gingerbread", "CLASSIC_ANDROID"),
    HOLO_HONEYCOMB("Android 3.0 Honeycomb", "HONEYCOMB"),
    HOLO_ICS("Android 4.0 Ice Cream Sandwich (Holo)", "HOLO"),
    HOLO_KITKAT("Android 4.4 KitKat (Holo)", "HOLO"),
    MATERIAL_LOLLIPOP("Android 5.0 Material Design", "MATERIAL"),
    MATERIAL_ROUNDED("Android 9 Material Design 2", "MATERIAL_ROUNDED"),
    MATERIAL_YOU("Android 12 Material You", "MATERIAL_YOU", true),
    MATERIAL3_EXPRESSIVE("Android 16 Material 3 Expressive", "EXPRESSIVE", true),
    MIUIX("Miuix", "MIUIX", true),
    MOCHI("Mochi", "MOCHI", true),
    MIUIX_OS4("Miuix OS4", "MIUIX", true),
}

@OptIn(ExperimentalVersionOverloading::class)
data class Appearance(
    val style: FuyaoStyle = FuyaoStyle.MATERIAL_YOU,
    val mode: DisplayMode = DisplayMode.SYSTEM,
    val systemFont: Boolean = true,
    val motion: Boolean = true,
    val blur: Boolean = false,
    val glass: Boolean = false,
    val transparentBar: Boolean = blur,
    val accent: Accent = Accent.Default,
    val palette: Palette = Palette.Tonal,
    val pureBlack: Boolean = false,
    val edgeRadius: Int = 10,
    val navigationBlur: Int = 18,
    val barOpacity: Int = 32,
    @param:IntroducedAt("27.0.0") val colorSpec: ColorSpecVersion = ColorSpecVersion.V2021,
    @param:IntroducedAt("27.0.0") val backAnimation: BackAnimation = BackAnimation.Miuix,
    @param:IntroducedAt("27.0.0") val customSeed: Int? = null,
    @param:IntroducedAt("27.0.0") val contrast: ColorContrast = ColorContrast.Standard,
    /** Toolbar lenses are independent of the navigation bar and scroll blur. */
    @param:IntroducedAt("27.0.1") val toolbarGlass: Boolean = true,
)

class ThemeCatalog(
    available: Collection<FuyaoStyle> = FuyaoStyle.entries,
    val default: FuyaoStyle = FuyaoStyle.MATERIAL_YOU,
) {
    val styles = FuyaoStyle.entries.filter { it in available }
    init { require(default in styles) }

    fun resolve(raw: String?) = styles.firstOrNull { it.name == raw } ?: default

    fun previousVariant(style: FuyaoStyle, raw: String?) =
        styles.firstOrNull { it.legacyKey == style.legacyKey && it.name == raw } ?: style

    fun previousVariant(style: FuyaoStyle, store: SharedPreferences) =
        previousVariant(style, store.getString("last_variant." + style.legacyKey, null))

    fun previousManualAccent(store: SharedPreferences): Accent {
        val raw = store.getString("last_manual_accent", null)
        return Accent.entries.firstOrNull { it.name == raw && it != Accent.Default && it != Accent.Wallpaper }
            ?: Accent.Indigo
    }

    fun read(store: SharedPreferences) = read(store, Appearance())

    fun read(store: SharedPreferences, defaults: Appearance) = Appearance(
        style = resolve(store.getString("style", null)),
        mode = DisplayMode.entries.firstOrNull { it.name == store.getString("color_mode", null) } ?: defaults.mode,
        systemFont = store.getBoolean("system_font_for_retro", defaults.systemFont),
        motion = store.getBoolean("motion", defaults.motion),
        blur = store.getBoolean("more_blur", defaults.blur),
        glass = store.getBoolean("liquid_glass_navigation_bar", defaults.glass),
        toolbarGlass = store.getBoolean("liquid_glass_toolbar", defaults.toolbarGlass),
        transparentBar = store.getBoolean("transparent_navigation", store.getBoolean("more_blur", defaults.transparentBar)),
        accent = Accent.entries.firstOrNull { it.name == store.getString("accent", null) } ?: defaults.accent,
        palette = Palette.entries.firstOrNull { it.name == store.getString("palette", null) } ?: defaults.palette,
        pureBlack = store.getBoolean("pure_black", defaults.pureBlack),
        edgeRadius = store.getInt("edge_radius", defaults.edgeRadius).coerceIn(2, 32),
        navigationBlur = store.getInt("navigation_blur", defaults.navigationBlur).coerceIn(0, 36),
        barOpacity = store.getInt("bar_opacity", defaults.barOpacity).coerceIn(10, 100),
        colorSpec = ColorSpecVersion.entries.firstOrNull { it.name == store.getString("color_spec", null) }
            ?: defaults.colorSpec,
        // Zero remembers an explicit return to a preset even if the app supplied a custom default.
        customSeed = store.getInt("material_seed", defaults.customSeed ?: 0).takeIf { it ushr 24 == 255 },
        contrast = ColorContrast.entries.firstOrNull { it.name == store.getString("material_contrast", null) }
            ?: defaults.contrast,
        backAnimation = BackAnimation.entries.firstOrNull { it.name == store.getString("back_animation", null) }
            ?: defaults.backAnimation,
    )

    /** Only write explicit changes. Unavailable styles and future preference values survive unrelated edits. */
    fun save(store: SharedPreferences, before: Appearance, after: Appearance, explicitStyle: Boolean = false) {
        require(after.style in styles)
        val editor = store.edit()
        if (explicitStyle || before.style != after.style) {
            val old = store.getString("style", null)
            FuyaoStyle.entries.firstOrNull { it.name == old }?.let {
                editor.putString("last_variant." + it.legacyKey, it.name)
            }
            editor.putString("style", after.style.name)
            editor.putString("last_variant." + after.style.legacyKey, after.style.name)
        }
        if (before.mode != after.mode) editor.putString("color_mode", after.mode.name)
        if (before.systemFont != after.systemFont) editor.putBoolean("system_font_for_retro", after.systemFont)
        if (before.motion != after.motion) editor.putBoolean("motion", after.motion)
        if (before.blur != after.blur) editor.putBoolean("more_blur", after.blur)
        if (before.glass != after.glass) editor.putBoolean("liquid_glass_navigation_bar", after.glass)
        if (before.toolbarGlass != after.toolbarGlass) editor.putBoolean("liquid_glass_toolbar", after.toolbarGlass)
        if (before.transparentBar != after.transparentBar || before.blur != after.blur) {
            editor.putBoolean("transparent_navigation", after.transparentBar)
        }
        if (before.accent != after.accent) {
            if (after.accent == Accent.Wallpaper && before.accent != Accent.Default) {
                editor.putString("last_manual_accent", before.accent.name)
            }
            editor.putString("accent", after.accent.name)
        }
        if (before.customSeed != after.customSeed) {
            editor.putInt("material_seed", after.customSeed?.or(0xff000000.toInt()) ?: 0)
        }
        if (before.contrast != after.contrast) editor.putString("material_contrast", after.contrast.name)
        if (before.backAnimation != after.backAnimation) editor.putString("back_animation", after.backAnimation.name)
        if (before.colorSpec != after.colorSpec) editor.putString("color_spec", after.colorSpec.name)
        if (before.palette != after.palette) editor.putString("palette", after.palette.name)
        if (before.pureBlack != after.pureBlack) editor.putBoolean("pure_black", after.pureBlack)
        if (before.edgeRadius != after.edgeRadius) editor.putInt("edge_radius", after.edgeRadius.coerceIn(2, 32))
        if (before.navigationBlur != after.navigationBlur) editor.putInt("navigation_blur", after.navigationBlur.coerceIn(0, 36))
        if (before.barOpacity != after.barOpacity) editor.putInt("bar_opacity", after.barOpacity.coerceIn(10, 100))
        editor.apply()
    }
}
