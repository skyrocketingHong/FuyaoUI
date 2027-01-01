package ing.fuyaoskyrocket.ui

/** User-facing design languages; several variants may share one rendering backend. */
enum class ThemeFamily {
    CLASSIC_ANDROID, HONEYCOMB, HOLO, MATERIAL, MATERIAL_ROUNDED, MATERIAL_YOU, EXPRESSIVE, MIUIX, MOCHI,
}



/** FuyaoStyle remains the JVM/storage identity used by existing installations. */
typealias ThemeVariant = FuyaoStyle
typealias ThemeBackend = AppControlFamily

val ThemeVariant.family: ThemeFamily
    get() = when (this) {
        ThemeVariant.ECLAIR, ThemeVariant.FROYO, ThemeVariant.GINGERBREAD -> ThemeFamily.CLASSIC_ANDROID
        ThemeVariant.HOLO_HONEYCOMB -> ThemeFamily.HONEYCOMB
        ThemeVariant.HOLO_ICS, ThemeVariant.HOLO_KITKAT -> ThemeFamily.HOLO
        ThemeVariant.MATERIAL_LOLLIPOP -> ThemeFamily.MATERIAL
        ThemeVariant.MATERIAL_ROUNDED -> ThemeFamily.MATERIAL_ROUNDED
        ThemeVariant.MATERIAL_YOU -> ThemeFamily.MATERIAL_YOU
        ThemeVariant.MATERIAL3_EXPRESSIVE -> ThemeFamily.EXPRESSIVE
        ThemeVariant.MIUIX, ThemeVariant.MIUIX_OS4 -> ThemeFamily.MIUIX
        ThemeVariant.MOCHI -> ThemeFamily.MOCHI
    }
