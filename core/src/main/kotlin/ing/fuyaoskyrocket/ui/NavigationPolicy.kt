package ing.fuyaoskyrocket.ui

enum class NavigationForm { Hidden, Tabs, Rail, Bar, Glass }

data class NavigationCapabilities(
    val form: NavigationForm,
    val glassAvailable: Boolean,
    val blurAvailable: Boolean,
)

fun navigationCapabilities(
    appearance: Appearance,
    visible: Boolean,
    wide: Boolean,
    labelsFit: Boolean,
    safeSource: Boolean,
    hardwareBlur: Boolean,
    shader: Boolean,
): NavigationCapabilities {
    val style = appearance.style
    val compactEffects = visible && !wide && style.effects && safeSource && hardwareBlur
    val glass = compactEffects && shader && labelsFit
    val form = when {
        !visible -> NavigationForm.Hidden
        !style.effects && style != FuyaoStyle.MATERIAL_ROUNDED -> NavigationForm.Tabs
        wide -> NavigationForm.Rail
        glass && appearance.glass -> NavigationForm.Glass
        else -> NavigationForm.Bar
    }
    return NavigationCapabilities(form, glass, compactEffects)
}

/** Continuous in both arguments. The bottom pixel is identical to the unfiltered content. */
fun edgeStrength(distance: Float, height: Float, y: Float): Float {
    if (height <= 0 || distance <= 0) return 0f
    val t = (1f - y / height).coerceIn(0f, 1f)
    return (distance / height).coerceIn(0f, 1f) * t * t * (3f - 2f * t)
}

fun dockPosition(x: Float, width: Float, count: Int, rtl: Boolean): Float {
    require(width > 0 && count > 0)
    val physical = (x / width * count - .5f).coerceIn(0f, (count - 1).toFloat())
    return if (rtl) count - 1 - physical else physical
}
