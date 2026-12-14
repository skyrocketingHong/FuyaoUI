package ing.fuyaoskyrocket.ui

import android.app.Activity
import android.content.SharedPreferences
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen

/** Invoke before super.onCreate. The Activity's starting theme owns icon, background and post theme. */
fun Activity.FuyaoSplashScreen() = installSplashScreen()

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
    MIUIX("miuix", "MIUIX", true),
}

data class Appearance(
    val style: FuyaoStyle = FuyaoStyle.MATERIAL_YOU,
    val mode: DisplayMode = DisplayMode.SYSTEM,
    val systemFont: Boolean = true,
    val motion: Boolean = true,
    val blur: Boolean = false,
    val glass: Boolean = false,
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

    fun read(store: SharedPreferences) = read(store, Appearance())

    fun read(store: SharedPreferences, defaults: Appearance) = Appearance(
        style = resolve(store.getString("style", null)),
        mode = DisplayMode.entries.firstOrNull { it.name == store.getString("color_mode", null) } ?: defaults.mode,
        systemFont = store.getBoolean("system_font_for_retro", defaults.systemFont),
        motion = store.getBoolean("motion", defaults.motion),
        blur = store.getBoolean("more_blur", defaults.blur),
        glass = store.getBoolean("liquid_glass_navigation_bar", defaults.glass),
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
        editor.apply()
    }
}
